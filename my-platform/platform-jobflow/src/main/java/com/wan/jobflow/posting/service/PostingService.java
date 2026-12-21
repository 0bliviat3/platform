package com.wan.jobflow.posting.service;

import com.wan.core.exception.BusinessException;
import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.service.ActivityService;
import com.wan.jobflow.activity.service.ChangedFields;
import com.wan.jobflow.application.mapper.ApplicationMapper;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.common.util.SqlLike;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.dto.res.CheckUrlResVo;
import com.wan.jobflow.posting.dto.res.PostingCountResVo;
import com.wan.jobflow.posting.dto.res.PostingDetailResVo;
import com.wan.jobflow.posting.dto.res.PostingListItemResVo;
import com.wan.jobflow.posting.enums.PostingSort;
import com.wan.jobflow.posting.enums.PostingStatusFilter;
import com.wan.jobflow.posting.mapper.PostingMapper;
import com.wan.jobflow.posting.mapper.PostingParam;
import com.wan.jobflow.posting.mapper.PostingRow;
import com.wan.jobflow.posting.mapper.PostingSearch;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 공고 (S10, S11, S12). 모든 메소드는 컨트롤러가 MemberService.resolve 로 얻은 memberId 를 받는다.
 * <p>남의 공고는 없는 공고와 똑같이 POSTING_NOT_FOUND (404) 로 답한다.
 */
@Service
@RequiredArgsConstructor
public class PostingService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_PAGE = 10_000;
	private static final int ACTIVITY_LIMIT = 20;

	private final PostingMapper postingMapper;
	private final ActivityService activityService;
	private final ApplicationMapper applicationMapper;

	@Transactional(readOnly = true)
	public PageResVo<PostingListItemResVo, PostingCountResVo> list(
		long memberId, String q, PostingStatusFilter status, PostingSort sort, int page, int size) {
		int safePage = Math.clamp(page, 1, MAX_PAGE);
		int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
		String keyword = SqlLike.escape(q);
		PostingSearch search = new PostingSearch(
			memberId, keyword, status, sort, (safePage - 1) * safeSize, safeSize);

		LocalDate today = LocalDate.now();
		List<PostingListItemResVo> items = postingMapper.findList(search).stream()
			.map(row -> PostingListItemResVo.from(row, today)).toList();
		long total = postingMapper.countList(search);
		PostingCountResVo counts = PostingCountResVo.from(postingMapper.countByStatus(memberId, keyword));
		return new PageResVo<>(items, safePage, safeSize, total, counts);
	}

	public CheckUrlResVo checkUrl(long memberId, String url) {
		String normalized = normalize(url);
		Long postingId = normalized == null ? null : postingMapper.findIdByUrl(memberId, normalized);
		return new CheckUrlResVo(postingId != null, postingId);
	}

	@Transactional(readOnly = true)
	public PostingDetailResVo detail(long memberId, long postingId) {
		PostingRow row = getOwned(memberId, postingId);
		Long applicationId = applicationMapper.findIdByPostingId(memberId, postingId);
		return PostingDetailResVo.from(row, applicationId, LocalDate.now());
	}

	/** @return 새 공고 ID */
	@Transactional
	public long create(long memberId, PostingSaveReqVo req) {
		PostingParam param = toParam(memberId, null, req);
		if (param.getUrl() != null && postingMapper.findIdByUrl(memberId, param.getUrl()) != null) {
			throw new BusinessException(JobflowErrorCode.POSTING_URL_DUPLICATED);
		}
		insert(param);

		activityService.recordPosting(memberId, param.getPostingId(), ActivityAction.CREATED, null);
		return param.getPostingId();
	}

	@Transactional
	public void update(long memberId, long postingId, PostingSaveReqVo req) {
		PostingRow before = getOwned(memberId, postingId);
		PostingParam param = toParam(memberId, postingId, req);
		ChangedFields changed = new ChangedFields()
			.compare("COMPANY_NAME", before.companyName(), param.getCompanyName())
			.compare("JOB_TITLE", before.jobTitle(), param.getJobTitle())
			.compare("URL", before.url(), param.getUrl())
			.compare("CAREER_TEXT", before.careerText(), param.getCareerText())
			.compare("EMPLOYMENT_TYPE", before.employmentType(), param.getEmploymentType())
			.compare("DEADLINE_DATE", before.deadlineDate(), param.getDeadlineDate())
			.compare("SOURCE", before.source(), param.getSource())
			.compare("MEMO", before.memo(), param.getMemo());
		if (changed.isEmpty()) {
			return; // 저장 버튼만 누른 경우. 쓰기와 기록 없이 끝낸다.
		}
		// URL 이 바뀌었는데 그 URL 을 쓰는 공고가 있으면, 그것은 반드시 다른 공고다.
		if (changed.contains("URL") && param.getUrl() != null
			&& postingMapper.findIdByUrl(memberId, param.getUrl()) != null) {
			throw new BusinessException(JobflowErrorCode.POSTING_URL_DUPLICATED);
		}
		try {
			postingMapper.update(param);
		} catch (DuplicateKeyException e) {
			throw new BusinessException(JobflowErrorCode.POSTING_URL_DUPLICATED);
		}
		activityService.recordPosting(memberId, postingId, ActivityAction.UPDATED, changed);
	}

	/** 보관. 이미 보관한 공고면 아무것도 하지 않는다 (기록도 한 번만). */
	@Transactional
	public void archive(long memberId, long postingId) {
		if (getOwned(memberId, postingId).archivedAt() != null) {
			return;
		}
		postingMapper.archive(memberId, postingId);
		activityService.recordPosting(memberId, postingId, ActivityAction.ARCHIVED, null);
	}

	/** 삭제. 공고의 기록도 같이 지운다. (볼 화면이 없어진다) */
	@Transactional
	public void delete(long memberId, long postingId) {
		getOwned(memberId, postingId);

		if (applicationMapper.findIdByPostingId(memberId, postingId) != null) {
			throw new BusinessException(JobflowErrorCode.POSTING_HAS_APPLICATION);
		}

		activityService.deleteByPosting(memberId, postingId);
		postingMapper.delete(memberId, postingId);
	}

	/** S12 기록 카드. 최근 20건 */
	@Transactional(readOnly = true)
	public List<ActivityResVo> activities(long memberId, long postingId) {
		getOwned(memberId, postingId); // 남의 공고면 빈 목록이 아니라 404
		return activityService.findByPosting(memberId, postingId, ACTIVITY_LIMIT);
	}

	private PostingRow getOwned(long memberId, long postingId) {
		PostingRow row = postingMapper.findById(memberId, postingId);
		if (row == null) {
			throw new BusinessException(JobflowErrorCode.POSTING_NOT_FOUND);
		}
		return row;
	}

	/** 같은 URL 을 동시에 등록하면 확인을 통과한 둘 중 하나가 유일키에 걸린다. */
	private void insert(PostingParam param) {
		try {
			postingMapper.insert(param);
		} catch (DuplicateKeyException e) {
			throw new BusinessException(JobflowErrorCode.POSTING_URL_DUPLICATED);
		}
	}

	private static PostingParam toParam(long memberId, Long postingId, PostingSaveReqVo req) {
		PostingParam param = new PostingParam();
		param.setPostingId(postingId);
		param.setMemberId(memberId);

		param.setCompanyName(req.companyName().strip());
		param.setJobTitle(req.jobTitle().strip());
		param.setUrl(normalize(req.url()));
		param.setCareerText(normalize(req.careerText()));
		param.setEmploymentType(req.employmentType());
		param.setDeadlineDate(req.deadlineDate());
		param.setSource(req.source());
		param.setMemo(normalize(req.memo()));
		return param;
	}

	/** 앞뒤 공백을 빼고, 비면 null. "" 와 null 이 섞이면 수정 비교와 URL 중복 확인이 틀린다. */
	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
