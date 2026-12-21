package com.wan.jobflow.application.dto.req;

import com.wan.jobflow.application.enums.ApplyChannel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** PUT /api/jobflow/applications/{applicationId} 요청. 공고는 바꾸지 않는다. */
public record ApplicationUpdateReqVo(
	@NotNull LocalDate appliedDate,
	ApplyChannel channel,
	@Size(max = 5000) String memo
) {
}
