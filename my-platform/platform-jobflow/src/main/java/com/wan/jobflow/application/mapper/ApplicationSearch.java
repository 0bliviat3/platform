package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.ApplicationSort;
import com.wan.jobflow.application.enums.ApplicationStatusFilter;

/** 목록 조건. offset 은 서비스가 (page - 1) * size 로 계산한다. */
public record ApplicationSearch(
	long memberId,
	String q,
	ApplicationStatusFilter status,
	ApplicationSort sort,
	int offset,
	int size
) {
}
