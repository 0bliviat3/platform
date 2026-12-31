package com.wan.jobflow.document.mapper;

import java.time.LocalDateTime;

/** S41 버전 목록 한 줄. 본문은 버전 하나를 볼 때만 읽는다. */
public record VersionListRow(
	Long versionId,
	int versionNo,
	/** 이 버전을 쓴 지원 수. 0 보다 크면 읽기 전용 */
	long usedCount,
	LocalDateTime createdAt,
	/** 덮어쓴 시각. 덮어쓰지 않았으면 createdAt 과 같다 */
	LocalDateTime updatedAt
) {
}
