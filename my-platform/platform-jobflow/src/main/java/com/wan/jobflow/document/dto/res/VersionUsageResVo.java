package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.mapper.VersionUsageRow;

import java.time.LocalDate;

/** 이 버전을 쓴 지원. 화면은 applicationId 로 지원 상세(S22)로 이동한다. */
public record VersionUsageResVo(
	Long applicationId,
	Long postingId,
	String companyName,
	String jobTitle,
	LocalDate appliedDate
) {

	public static VersionUsageResVo from(VersionUsageRow row) {
		return  new VersionUsageResVo(
			row.applicationId(),
			row.postingId(),
			row.companyName(),
			row.jobTitle(),
			row.appliedDate()
		);
	}
}
