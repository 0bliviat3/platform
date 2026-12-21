package com.wan.jobflow.application.dto.res;

import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.application.mapper.ApplicationListRow;

import java.time.LocalDate;

/** 지원 목록 한 줄 (S20) */
public record ApplicationListItemResVo(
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

	public static ApplicationListItemResVo from (ApplicationListRow row) {
		return new ApplicationListItemResVo(
			row.applicationId(),
			row.postingId(),
			row.companyName(),
			row.jobTitle(),
			row.appliedDate(),
			row.channel(),
			row.postingArchived(),
			row.currentStageType(),
			row.currentStageName(),
			row.nextScheduleDate(),
			row.status()
		);
	}
}
