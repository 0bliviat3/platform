package com.wan.jobflow.activity.mapper;

import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;

import java.time.LocalDateTime;

public record ActivityRow(
	Long activityId,
	ActivityTarget targetType,
	Long targetId,
	ActivityAction action,
	String changedFields,
	LocalDateTime createdAt
) {
}
