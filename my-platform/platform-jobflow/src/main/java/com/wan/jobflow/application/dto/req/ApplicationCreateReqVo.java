package com.wan.jobflow.application.dto.req;

import com.wan.jobflow.application.enums.ApplyChannel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * POST /api/jobflow/applications 요청. postingId 와 newPosting 중 하나만 보낸다. (서비스가 확인)
 * <p>제출 문서(versionIds)는 V4 에서 추가한다.
 */
public record ApplicationCreateReqVo(
	Long postingId,
	@Valid NewPostingReqVo newPosting,
	@NotNull LocalDate appliedDate,
	ApplyChannel channel,
	@Size(max = 5000) String memo
	) {
}
