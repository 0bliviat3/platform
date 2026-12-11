package com.wan.jobflow.posting.mapper;

/** 목록 탭 개수 */
public record PostingCountRow(
	long allCount,
	long interestCount,
	long appliedCount,
	long closedCount
) {
}
