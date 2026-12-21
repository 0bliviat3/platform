package com.wan.jobflow.application.mapper;

/** 탭 개수 */
public record ApplicationCountRow(
	long allCount,
	long activeCount,
	long passedCount,
	long failedCount,
	long withdrawnCount
) {
}
