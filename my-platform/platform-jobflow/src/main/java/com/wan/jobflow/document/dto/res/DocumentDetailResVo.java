package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.enums.DocType;
import com.wan.jobflow.document.mapper.DocumentRow;

import java.time.LocalDateTime;
import java.util.List;

/** 문서 상세 (S41). 버전 목록은 최신부터, 본문 없이 */
public record DocumentDetailResVo(
	Long documentId,
	DocType docType,
	String title,
	boolean archived,
	LocalDateTime createdAt,
	LocalDateTime updatedAt,
	List<VersionListItemResVo> versions
) {

	public static DocumentDetailResVo from(DocumentRow row, List<VersionListItemResVo> versions) {
		return new DocumentDetailResVo(
			row.documentId(),
			row.docType(),
			row.title(),
			row.archivedAt() != null,
			row.createdAt(),
			row.updatedAt(),
			versions
		);
	}
}
