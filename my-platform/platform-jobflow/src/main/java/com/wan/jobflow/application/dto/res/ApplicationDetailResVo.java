package com.wan.jobflow.application.dto.res;

import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.mapper.ApplicationRow;
import com.wan.jobflow.application.mapper.StageRow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 지원 상세 (S22). 공고 요약과 전형 단계를 함께 내려 준다. */
public record ApplicationDetailResVo(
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
	List<StageResVo> stages,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static ApplicationDetailResVo from(ApplicationRow row, List<StageRow> stages) {
		return new ApplicationDetailResVo(
			row.applicationId(),
			row.postingId(),
			row.companyName(),
			row.jobTitle(),
			row.url(),
			row.postingArchived(),
			row.appliedDate(),
			row.channel(),
			row.memo(),
			row.status(),
			stages.stream().map(StageResVo::from).toList(),
			row.createdAt(),
			row.updatedAt()
		);
	}
}
