package com.wan.jobflow.document.dto.req;

import com.wan.jobflow.document.enums.DocType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** POST /api/jobflow/documents 요청. 문서와 v1 을 함께 만든다. */
public record DocumentCreateReqVo(
	@NotNull DocType docType,
	@NotBlank @Size(max = 200) String title,
	@NotBlank @Size(max = 50_000) String content
) {
}
