package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.mapper.VersionListRow;

import java.time.LocalDateTime;

/** S41 버전 목록 한 줄. 본문은 없다. */
public record VersionListItemResVo(
	Long versionId,
	int versionNo,
	long usedCount,
	/** 덮어쓸 수 있는가. 최신이면서 아직 어느 지원에도 쓰이지 않은 버전만 true */
	boolean editable,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static VersionListItemResVo from(VersionListRow row, int latestVersionNo) {
		return new VersionListItemResVo(
			row.versionId(),
			row.versionNo(),
			row.usedCount(),
			row.versionNo() == latestVersionNo && row.usedCount() == 0,
			row.createdAt(),
			row.updatedAt()
		);
	}
}
