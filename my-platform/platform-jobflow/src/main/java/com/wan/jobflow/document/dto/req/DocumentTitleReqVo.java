package com.wan.jobflow.document.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PUT /api/jobflow/documents/{documentId} 요청. 이름만 바꾼다. */
public record DocumentTitleReqVo(
	@NotBlank @Size(max = 200) String title
) {
}
