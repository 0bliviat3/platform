package com.wan.jobflow.document.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 새 버전 저장(POST .../versions)과 덮어쓰기(PUT .../versions/{versionNo}) 요청 */
public record VersionContentReqVo(
	@NotBlank @Size(max = 50_000) String content
) {
}
