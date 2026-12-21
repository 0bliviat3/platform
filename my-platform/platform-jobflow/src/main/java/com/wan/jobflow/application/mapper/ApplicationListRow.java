package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.enums.StageType;

import java.time.LocalDate;

/** 목록 한 줄 (S20). 메모는 읽지 않는다. */
public record ApplicationListRow(
	Long applicationId,
	Long postingId,
	String companyName,
	String jobTitle,
	LocalDate appliedDate,
	ApplyChannel channel,
	boolean postingArchived,
	StageType currentStageType,
	String currentStageName,
	LocalDate nextScheduleDate,
	ApplicationStatus status
) {
}
