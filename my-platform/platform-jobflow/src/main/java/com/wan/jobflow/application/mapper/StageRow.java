package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record StageRow(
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
}
