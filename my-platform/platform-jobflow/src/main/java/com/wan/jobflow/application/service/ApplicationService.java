package com.wan.jobflow.application.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.CommonErrorCode;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.activity.service.ActivityService;
import com.wan.jobflow.activity.service.ChangedFields;
import com.wan.jobflow.application.dto.req.ApplicationCreateReqVo;
import com.wan.jobflow.application.dto.req.ApplicationUpdateReqVo;
import com.wan.jobflow.application.dto.res.ApplicationCountResVo;
import com.wan.jobflow.application.dto.res.ApplicationDetailResVo;
import com.wan.jobflow.application.dto.res.ApplicationListItemResVo;
import com.wan.jobflow.application.enums.ApplicationSort;
import com.wan.jobflow.application.enums.ApplicationStatusFilter;
import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.application.mapper.ApplicationMapper;
import com.wan.jobflow.application.mapper.ApplicationParam;
import com.wan.jobflow.application.mapper.ApplicationRow;
import com.wan.jobflow.application.mapper.ApplicationSearch;
import com.wan.jobflow.application.mapper.StageMapper;
import com.wan.jobflow.application.mapper.StageParam;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.common.util.SqlLike;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.mapper.PostingMapper;
import com.wan.jobflow.posting.service.PostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 지원 (S20, S21, S22). 모든 메소드는 컨트롤러가 MemberService.resolve 로 얻은 memberId 를 받는다.
 * <p>남의 지원은 없는 지원과 똑같이 APPLICATION_NOT_FOUND (404) 로 답한다.
 */
@Service
@RequiredArgsConstructor
public class ApplicationService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_PAGE = 10_000;

	private final ApplicationMapper applicationMapper;
	private final StageMapper stageMapper;
	private final PostingMapper postingMapper;
	private final PostingService postingService;
	private final ActivityService activityService;

	@Transactional(readOnly = true)
	public PageResVo<ApplicationListItemResVo, ApplicationCountResVo> list(
		long memberId, String q, ApplicationStatusFilter status, ApplicationSort sort, int page, int size) {
		int safePage = Math.clamp(page, 1, MAX_PAGE);
		int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
		String keyword = SqlLike.escape(q);
		ApplicationSearch search = new ApplicationSearch(
			memberId, keyword, status, sort, (safePage - 1) * safePage, safeSize);

		List<ApplicationListItemResVo> items = applicationMapper.findList(search).stream()
			.map(ApplicationListItemResVo::from).toList();
		long total = applicationMapper.countList(search);
		ApplicationCountResVo counts = ApplicationCountResVo.from(applicationMapper.countByStatus(memberId, keyword));
		return new PageResVo<>(items, safePage, safeSize, total, counts);
	}

	@Transactional(readOnly = true)
	public ApplicationDetailResVo detail(long memberId, long applicationId) {
		ApplicationRow row = getOwned(memberId, applicationId);
		return ApplicationDetailResVo.from(row, stageMapper.findByApplicationId(memberId, applicationId));
	}

	/**
	 * 지원 등록 (F3, S21). 지원, 지원완료 단계, 기록을 한 트랜잭션에서 저장한다. (기획서 "지킬 규칙")
	 * <p>newPosting 이면 공고부터 만든다. 그 공고의 기록(공고 등록)도 같은 트랜잭션에 들어간다.
	 *
	 * @return 새 지원 ID
	 */
	@Transactional
	public long create(long memberId, ApplicationCreateReqVo req) {
		long postingId = resolvePosting(memberId, req);

		if (applicationMapper.findIdByPostingId(memberId, postingId) != null) {
			throw new BusinessException(JobflowErrorCode.APPLICATION_ALREADY_EXISTS);
		}

		ApplicationParam param = new ApplicationParam();
		param.setMemberId(memberId);
		param.setPostingId(postingId);
		param.setAppliedDate(req.appliedDate());
		param.setChannel(req.channel());
		param.setMemo(normalize(req.memo()));

		try {
			applicationMapper.insert(param);
		} catch (DuplicateKeyException e) {
			// 같은 공고에 동시에 지원하면 확인을 통과한 둘 중 하나가 UK_APPLICATION_POSTING 에 걸린다.
			throw new BusinessException(JobflowErrorCode.APPLICATION_ALREADY_EXISTS);
		}

		long applicationId = param.getApplicationId();

		StageParam applied = new StageParam();
		applied.setMemberId(memberId);
		applied.setApplicationId(applicationId);
		applied.setStageType(StageType.APPLIED);
		applied.setSortOrder(1);
		applied.setResult(StageResult.PENDING);
		stageMapper.insert(applied);

		activityService.record(
			memberId, ActivityTarget.APPLICATION, applicationId, postingId, ActivityAction.CREATED, null);

		return applicationId;
	}

	@Transactional
	public void update(long memberId, long applicationId, ApplicationUpdateReqVo req) {
		ApplicationRow before = getOwned(memberId, applicationId);
		ApplicationParam param = new ApplicationParam();
		param.setApplicationId(applicationId);
		param.setMemberId(memberId);
		param.setPostingId(before.postingId());
		param.setAppliedDate(req.appliedDate());
		param.setChannel(req.channel());
		param.setMemo(normalize(req.memo()));

		ChangedFields changed = new ChangedFields()
			.compare("APPLIED_DATE", before.appliedDate(), param.getAppliedDate())
			.compare("CHANNEL", before.channel(), param.getChannel())
			.compare("MEMO", before.memo(), param.getMemo());

		if (changed.isEmpty()) {
			return;
		}
		applicationMapper.update(param);
		activityService.record(
			memberId, ActivityTarget.APPLICATION, applicationId, before.postingId(), ActivityAction.UPDATED, changed);
	}

	/** 삭제. 전형 단계를 먼저 지운다 (FK RESTRICT). 공고는 남으므로 S12 에 "지원 삭제" 기록을 남긴다. */
	@Transactional
	public void delete(long memberId, long applicationId) {
		ApplicationRow row = getOwned(memberId, applicationId);
		stageMapper.deleteByApplicationId(memberId, applicationId);
		applicationMapper.delete(memberId, applicationId);
		activityService.record(
			memberId, ActivityTarget.APPLICATION, applicationId, row.postingId(), ActivityAction.DELETED, null);
	}

	private long resolvePosting(long memberId, ApplicationCreateReqVo req) {
		if ((req.postingId() == null) == (req.newPosting() == null)) {
			throw new BusinessException(CommonErrorCode.INVALID_REQUEST, "공고를 고르거나 회사명과 직무를 입력해 주세요.");
		}
		if (req.newPosting() != null) {
			PostingSaveReqVo posting = new PostingSaveReqVo(
				req.newPosting().companyName(),
				req.newPosting().jobTitle(),
				null,
				null,
				null,
				null,
				null,
				null
			);
			return postingService.create(memberId, posting);
		}
		if (postingMapper.findById(memberId, req.postingId()) == null) {
			throw new BusinessException(JobflowErrorCode.POSTING_NOT_FOUND);
		}
		return req.postingId();
	}

	private ApplicationRow getOwned(long memberId, long applicationId) {
		ApplicationRow row = applicationMapper.findById(memberId, applicationId);
		if (row == null) {
			throw new BusinessException(JobflowErrorCode.APPLICATION_NOT_FOUND);
		}
		return row;
	}

	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

}
