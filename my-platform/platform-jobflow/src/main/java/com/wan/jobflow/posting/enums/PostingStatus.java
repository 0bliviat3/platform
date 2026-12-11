package com.wan.jobflow.posting.enums;

import java.time.LocalDate;

/** 계산한 공고 상태. 저장하지 않는다. (기획서 "저장하지 않고 계산하는 값") */
public enum PostingStatus {
	INTEREST, APPLIED, CLOSED;

	/**
	 * 마감일로 상태를 정한다. V3 에서 지원 여부를 받아 APPLIED 를 가장 먼저 판단한다.
	 *
	 * @param deadlineDate 마감일. null 이면 상시
	 * @param today        오늘 (목록 전체가 같은 날짜로 판단하도록 밖에서 받는다)
	 */
	public static PostingStatus of(LocalDate deadlineDate, LocalDate today) {
		return deadlineDate != null && deadlineDate.isBefore(today) ? CLOSED : INTEREST;
	}
}
