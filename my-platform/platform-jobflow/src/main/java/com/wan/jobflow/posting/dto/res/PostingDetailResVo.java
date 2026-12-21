package com.wan.jobflow.posting.dto.res;

import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;
import com.wan.jobflow.posting.enums.PostingStatus;
import com.wan.jobflow.posting.mapper.PostingRow;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 공고 상세 (S12). (화면: features/posting/types.ts 의 PostingDetail) */
public record PostingDetailResVo(
	Long postingId,
	String companyName,
	String jobTitle,
	String url,
	String careerText,
	EmploymentType employmentType,
	LocalDate deadlineDate,
	PostingSource source,
	String memo,
	PostingStatus status,
	boolean archived,
	Long applicationId,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static PostingDetailResVo from(PostingRow row, Long applicationId, LocalDate today) {
		return new PostingDetailResVo(
			row.postingId(),
			row.companyName(),
			row.jobTitle(),
			row.url(),
			row.careerText(),
			row.employmentType(),
			row.deadlineDate(),
			row.source(),
			row.memo(),
			PostingStatus.of(row.applied(), row.deadlineDate(), today),
			row.archivedAt() != null,
			applicationId,
			row.createdAt(),
			row.updatedAt());
	}
}
