package com.wan.jobflow.document.mapper;

import com.wan.jobflow.document.enums.DocType;

import java.time.LocalDateTime;

/** S40 목록 한 줄. 본문은 읽지 않는다. */
public record DocumentListRow(
	Long documentId,
	DocType docType,
	String title,
	Long latestVersionId,
	int latestVersionNo,
	/** 최신 버전을 만들었거나 덮어쓴 시각. 목록 정렬 기준 */
	LocalDateTime latestUpdatedAt,
	/** 이 문서의 버전을 하나라도 쓴 지원 수 */
	long usedCount,
	LocalDateTime createdAt
) {
}
