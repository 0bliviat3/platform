package com.wan.jobflow.document.mapper;

import com.wan.jobflow.document.enums.DocType;

import java.time.LocalDateTime;

public record DocumentRow(
	Long documentId,
	DocType docType,
	String title,
	/** 보관하지 않았으면 null */
	LocalDateTime archivedAt,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
}
