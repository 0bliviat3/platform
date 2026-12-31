package com.wan.jobflow.document.dto.res;

/** POST /documents 응답. 화면은 이 ID 로 문서 상세(S41)로 이동한다. */
public record DocumentIdResVo(
	long documentId
) {
}
