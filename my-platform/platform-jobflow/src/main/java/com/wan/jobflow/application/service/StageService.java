package com.wan.jobflow.application.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.CommonErrorCode;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.activity.service.ActivityService;
import com.wan.jobflow.activity.service.ChangedFields;
import com.wan.jobflow.application.dto.req.StageCreateReqVo;
import com.wan.jobflow.application.dto.req.StageUpdateReqVo;
import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.application.mapper.ApplicationMapper;
import com.wan.jobflow.application.mapper.StageMapper;
import com.wan.jobflow.application.mapper.StageParam;
import com.wan.jobflow.application.mapper.StageRow;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 전형 단계 (S22). 모든 메소드는 지원 행을 먼저 잠근다. 같은 지원의 단계 작업은 하나씩 처리된다.
 * <p>단계 기록은 공고 ID 를 함께 남겨 S12 기록 카드에도 나온다.
 */
@Service
@RequiredArgsConstructor
public class StageService {

	private final ApplicationMapper applicationMapper;
	private final StageMapper stageMapper;
	private final ActivityService activityService;

	/** @return 새 단계 ID */
	@Transactional
	public long create(long memberId, long applicationId, StageCreateReqVo req) {
		long postingId = lockApplication(memberId, applicationId);
		if (req.stageType() == StageType.APPLIED) {
			throw new BusinessException(CommonErrorCode.INVALID_REQUEST, "지원완료 단계는 지원을 등록할 때 자동으로 생깁니다.");
		}
		if (stageMapper.existsFinal(memberId, applicationId)) {
			throw new BusinessException(JobflowErrorCode.STAGE_FINAL_EXISTS);
		}
		StageResult result = req.result() == null ? StageResult.PENDING : req.result();
		checkRules(req.stageType(), req.scheduledDate(), req.scheduledTime(), result);

		StageParam param = new StageParam();
		param.setMemberId(memberId);
		param.setApplicationId(applicationId);
		param.setStageType(req.stageType());
		param.setStageName(normalize(req.stageName()));
		param.setSortOrder(stageMapper.nextSortOrder(memberId, applicationId));
		param.setScheduledDate(req.scheduledDate());
		param.setScheduledTime(req.scheduledTime());
		param.setLocation(normalize(req.location()));
		param.setResult(result);
		param.setMemo(normalize(req.memo()));
		stageMapper.insert(param);

		activityService.record(memberId, ActivityTarget.STAGE, param.getStageId(), postingId, ActivityAction.CREATED, null);
		return param.getStageId();
	}

	/** 결과가 바뀌면 RESULT_SET, 그 밖은 UPDATED 로 기록한다. */
	@Transactional
	public void update(long memberId, long applicationId, long stageId, StageUpdateReqVo req) {
		long postingId = lockApplication(memberId, applicationId);
		StageRow before = getOwned(memberId, applicationId, stageId);
		StageResult result = req.result() == null ? StageResult.PENDING : req.result();
		checkRules(before.stageType(), req.scheduledDate(), req.scheduledTime(), result);

		StageParam param = new StageParam();
		param.setStageId(stageId);
		param.setMemberId(memberId);
		param.setApplicationId(applicationId);
		param.setStageName(normalize(req.stageName()));
		param.setScheduledDate(req.scheduledDate());
		param.setScheduledTime(req.scheduledTime());
		param.setLocation(normalize(req.location()));
		param.setResult(result);
		param.setMemo(normalize(req.memo()));

		ChangedFields changed = new ChangedFields()
			.compare("STAGE_NAME", before.stageName(), param.getStageName())
			.compare("SCHEDULED_DATE", before.scheduledDate(), param.getScheduledDate())
			.compare("SCHEDULED_TIME", before.scheduledTime(), param.getScheduledTime())
			.compare("LOCATION", before.location(), param.getLocation())
			.compare("RESULT", before.result(), param.getResult())
			.compare("MEMO", before.memo(), param.getMemo());

		if (changed.isEmpty()) {
			return;
		}
		if (stageMapper.update(param) == 0) {
			throw new BusinessException(JobflowErrorCode.STAGE_NOT_FOUND);
		}
		ActivityAction action = before.result() != result ? ActivityAction.RESULT_SET : ActivityAction.UPDATED;
		activityService.record(memberId, ActivityTarget.STAGE, stageId, postingId, action, changed);
	}

	@Transactional
	public void delete(long memberId, long applicationId, long stageId) {
		long postingId = lockApplication(memberId, applicationId);
		StageRow row = getOwned(memberId, applicationId, stageId);
		if (row.stageType() == StageType.APPLIED) {
			throw new BusinessException(JobflowErrorCode.STAGE_APPLIED_LOCKED);
		}
		stageMapper.delete(memberId, applicationId, stageId);
		activityService.record(memberId, ActivityTarget.STAGE, stageId, postingId, ActivityAction.DELETED, null);
	}

	/** DB CHECK (CK_STAGE_TIME, CK_STAGE_WITHDRAWN) 와 같은 규칙. 먼저 확인해야 500 이 아니라 400 이 된다. */
	private static void checkRules(StageType type, LocalDate date, LocalTime time, StageResult result) {
		if (time != null && date == null) {
			throw new BusinessException(CommonErrorCode.INVALID_REQUEST, "시간은 날짜와 함께 입력해 주세요.");
		}
		if (result == StageResult.WITHDRAWN && type != StageType.FINAL) {
			throw new BusinessException(JobflowErrorCode.STAGE_WITHDRAWN_NOT_FINAL);
		}
	}

	/** 잠금은 트랜잭션의 첫 조회여야 한다. 그래야 뒤의 조회가 앞 요청이 저장한 단계를 본다. */
	private long lockApplication(long memberId, long applicationId) {
		Long postingId = applicationMapper.lockPostingId(memberId, applicationId);
		if (postingId == null) {
			throw new BusinessException(JobflowErrorCode.APPLICATION_NOT_FOUND);
		}
		return postingId;
	}

	private StageRow getOwned(long memberId, long applicationId, long stageId) {
		StageRow row = stageMapper.findById(memberId, applicationId, stageId);
		if (row == null) {
			throw new BusinessException(JobflowErrorCode.STAGE_NOT_FOUND);
		}
		return row;
	}

	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

}
