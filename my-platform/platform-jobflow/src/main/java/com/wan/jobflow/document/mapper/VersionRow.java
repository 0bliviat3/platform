package com.wan.jobflow.document.mapper;

import java.time.LocalDateTime;

/** 버전 하나. 본문(content)이 들어 있다. */
public record VersionRow(
	Long versionId,
	int versionNo,
	String content,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
}
