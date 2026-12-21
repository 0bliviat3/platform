package com.wan.jobflow.application.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 공고 없이 지원부터 기록할 때 만들 공고. (기획서 결정 1: 지원은 반드시 공고에 연결) */
public record NewPostingReqVo(
	@NotBlank @Size(max = 100) String companyName,
	@NotBlank @Size(max = 200) String jobTitle
) {
}
