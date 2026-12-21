package com.wan.jobflow.application.dto.res;

import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.application.mapper.StageRow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** 전형 단계 한 줄 (S22 타임라인) */
public record StageResVo(
	Long stageId,
	StageType stageType,
	String stageName,
	int sortOrder,
	LocalDate scheduledDate,
	LocalTime scheduledTime,
	String location,
	StageResult result,
	String memo,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

	public static StageResVo from(StageRow row) {
		return new StageResVo(
			row.stageId(),
			row.stageType(),
			row.stageName(),
			row.sortOrder(),
			row.scheduledDate(),
			row.scheduledTime(),
			row.location(),
			row.result(),
			row.memo(),
			row.createdAt(),
			row.updatedAt()
		);
	}
}
