package com.wan.jobflow.application.enums;

/** 지원 목록 정렬 */
public enum ApplicationSort {
	/** 지원일 최신순 */
	LATEST,
	/** 다음 일정이 가까운 순. 일정 없는 지원은 뒤로 */
	NEXT_SCHEDULE;
}
