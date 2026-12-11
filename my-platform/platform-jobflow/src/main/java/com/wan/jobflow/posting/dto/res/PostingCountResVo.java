package com.wan.jobflow.posting.dto.res;

import com.wan.jobflow.posting.mapper.PostingCountRow;

/** 공고 목록 탭 개수. 키가 PostingStatusFilter 와 같다. */
public record PostingCountResVo(
	long all,
	long interest,
	long applied,
	long closed
) {

	public static PostingCountResVo from(PostingCountRow row) {
		return new PostingCountResVo(row.allCount(), row.interestCount(), row.appliedCount(), row.closedCount());
	}
}
