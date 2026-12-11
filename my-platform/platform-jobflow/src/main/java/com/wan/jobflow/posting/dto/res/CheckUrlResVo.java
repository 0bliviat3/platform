package com.wan.jobflow.posting.dto.res;

/** GET /postings/check-url 응답. 이미 있으면 화면이 그 공고로 이동을 안내한다. */
public record CheckUrlResVo(
	boolean exists,
	Long postingId
) {
}
