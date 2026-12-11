package com.wan.jobflow.posting.dto.res;

/** POST /postings 응답. 화면은 이 ID 로 상세 화면(S12)으로 이동한다. */
public record PostingIdResVo(
	long postingId
) {
}
