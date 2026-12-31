package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.mapper.VersionRow;

import java.time.LocalDateTime;
import java.util.List;

/** 버전 하나 (S41 본문). 본문을 내려주는 유일한 응답이다. */
public record VersionDetailResVo(
	Long versionId,
	int versionNo,
	String content,
	boolean latest,
	/** 덮어쓸 수 있는가. latest 이면서 applications 가 비었을 때만 true */
	boolean editable,
	LocalDateTime createdAt,
	LocalDateTime updatedAt,
	List<VersionUsageResVo> applications
) {

	public static VersionDetailResVo from(VersionRow row, int latestVersionNo, List<VersionUsageResVo> applications) {
		boolean latest = row.versionNo() == latestVersionNo;
		return new VersionDetailResVo(
			row.versionId(),
			row.versionNo(),
			row.content(),
			latest,
			latest && applications.isEmpty(),
			row.createdAt(),
			row.updatedAt(),
			applications
		);
	}
}
