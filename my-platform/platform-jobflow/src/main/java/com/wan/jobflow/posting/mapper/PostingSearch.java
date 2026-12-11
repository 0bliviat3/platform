package com.wan.jobflow.posting.mapper;

import com.wan.jobflow.posting.enums.PostingSort;
import com.wan.jobflow.posting.enums.PostingStatusFilter;

/** 목록 조건. offset 은 서비스가 (page - 1) * size 로 계산한다. */
public record PostingSearch(
	long memberId,
	String q,
	PostingStatusFilter status,
	PostingSort sort,
	int offset,
	int size
) {
}
