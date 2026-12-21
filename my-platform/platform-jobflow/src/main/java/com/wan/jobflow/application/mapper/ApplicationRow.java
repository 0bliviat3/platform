package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplyChannel;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 상세 (S22). 전형 단계는 StageMapper 로 따로 읽는다. */
public record ApplicationRow(
	Long applicationId,
	Long postingId,
	String companyName,
	String jobTitle,
	String url,
	boolean postingArchived,
	LocalDate appliedDate,
	ApplyChannel channel,
	String memo,
	ApplicationStatus status,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
}
