package com.wan.jobflow.posting.mapper;

import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 상세 (GET /postings/{id}). 메모까지 */
public record PostingRow(
	Long postingId,
	String companyName,
	String jobTitle,
	String url,
	String careerText,
	EmploymentType employmentType,
	LocalDate deadlineDate,
	PostingSource source,
	String memo,
	LocalDateTime archivedAt,
	LocalDateTime createdAt,
	LocalDateTime updatedAt,
	boolean applied
) {
}
