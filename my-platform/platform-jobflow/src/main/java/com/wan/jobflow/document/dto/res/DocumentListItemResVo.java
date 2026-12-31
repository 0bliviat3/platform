package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.enums.DocType;
import com.wan.jobflow.document.mapper.DocumentListRow;

import java.time.LocalDateTime;

/** S40 목록 한 줄 */
public record DocumentListItemResVo(
	Long documentId,
	DocType docType,
	String title,
	Long latestVersionId,
	int latestVersionNo,
	LocalDateTime latestUpdatedAt,
	long usedCount,
	LocalDateTime createdAt
) {

	public static DocumentListItemResVo from(DocumentListRow row) {
		return new DocumentListItemResVo(
			row.documentId(),
			row.docType(),
			row.title(),
			row.latestVersionId(),
			row.latestVersionNo(),
			row.latestUpdatedAt(),
			row.usedCount(),
			row.createdAt()
		);
	}
}
