package com.wan.jobflow.document.mapper;

import java.time.LocalDate;

/** 이 버전을 쓴 지원. S41 에서 지원 상세로 이동한다. */
public record VersionUsageRow(
	Long applicationId,
	Long postingId,
	String companyName,
	String jobTitle,
	LocalDate appliedDate
) {
}
