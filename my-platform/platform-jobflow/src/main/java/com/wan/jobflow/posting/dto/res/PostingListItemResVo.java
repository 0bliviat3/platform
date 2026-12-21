package com.wan.jobflow.posting.dto.res;

import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;
import com.wan.jobflow.posting.enums.PostingStatus;
import com.wan.jobflow.posting.mapper.PostingListRow;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 공고 목록 한 줄 (S10). (화면: features/posting/types.ts 의 PostingListItem) */
public record PostingListItemResVo(
	Long postingId,
	String companyName,
	String jobTitle,
	String url,
	EmploymentType employmentType,
	LocalDate deadlineDate,
	PostingSource source,
	PostingStatus status,
	LocalDateTime createdAt
) {

	public static PostingListItemResVo from(PostingListRow row, LocalDate today) {
		return new PostingListItemResVo(
			row.postingId(),
			row.companyName(),
			row.jobTitle(),
			row.url(),
			row.employmentType(),
			row.deadlineDate(),
			row.source(),
			PostingStatus.of(row.applied(), row.deadlineDate(), today),
			row.createdAt());
	}

}
