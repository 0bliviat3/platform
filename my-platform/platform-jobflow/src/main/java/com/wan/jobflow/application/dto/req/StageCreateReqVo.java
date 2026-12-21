package com.wan.jobflow.application.dto.req;

import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** POST /api/jobflow/applications/{applicationId}/stages 요청. result 를 비우면 PENDING. */
public record StageCreateReqVo(
	@NotNull StageType stageType,
	@Size(max = 100) String stageName,
	LocalDate scheduledDate,
	LocalTime scheduledTime,
	@Size(max = 500) String location,
	StageResult result,
	@Size(max = 5000) String memo
) {
}
