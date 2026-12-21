package com.wan.jobflow.posting.mapper;

import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 목록 한 줄. 메모는 목록에 필요 없으니 읽지 않는다. */
public record PostingListRow(
	Long postingId,
	String companyName,
	String jobTitle,
	String url,
	EmploymentType employmentType,
	LocalDate deadlineDate,
	PostingSource source,
	LocalDateTime createdAt,
	boolean applied
) {
}
