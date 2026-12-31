package com.wan.jobflow.document.dto.res;

/** POST /documents/{documentId}/versions 응답. 화면은 새 버전을 연다. */
public record VersionNoResVo(
	int versionNo
) {
}
