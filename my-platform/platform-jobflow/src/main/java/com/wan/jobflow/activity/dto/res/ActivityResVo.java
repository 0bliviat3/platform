package com.wan.jobflow.activity.dto.res;

import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.activity.mapper.ActivityRow;

import java.time.LocalDateTime;
import java.util.List;

/** 기록 한 줄 (S12 기록 카드). 화면이 컬럼 이름을 "마감일 수정" 같은 글로 바꾼다. */
public record ActivityResVo(
	Long activityId,
	ActivityTarget targetType,
	Long targetId,
	ActivityAction action,
	List<String> changedFields,
	LocalDateTime createdAt
) {

	public static ActivityResVo from(ActivityRow row) {
		List<String> fields = row.changedFields() == null ? List.of() : List.of(row.changedFields().split(","));
		return new ActivityResVo(
			row.activityId(),
			row.targetType(),
			row.targetId(),
			row.action(),
			fields,
			row.createdAt());
	}
}
