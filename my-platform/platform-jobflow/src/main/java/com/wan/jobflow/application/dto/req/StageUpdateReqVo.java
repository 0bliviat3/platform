package com.wan.jobflow.application.dto.req;

import com.wan.jobflow.application.enums.StageResult;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** PUT /api/jobflow/applications/{applicationId}/stages/{stageId} 요청. 종류와 순서는 바꾸지 않는다. */
public record StageUpdateReqVo(
	@Size(max = 100) String stageName,
	LocalDate scheduledDate,
	LocalTime scheduledTime,
	@Size(max = 500) String location,
	StageResult result,
	@Size(max = 5000) String memo
) {
}
