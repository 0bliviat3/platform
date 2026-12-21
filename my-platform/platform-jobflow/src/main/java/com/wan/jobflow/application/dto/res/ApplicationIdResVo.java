package com.wan.jobflow.application.dto.res;

/** POST /applications 응답. 화면은 이 ID 로 지원 상세(S22)로 이동한다. */
public record ApplicationIdResVo(
	long applicationId
) {
}
