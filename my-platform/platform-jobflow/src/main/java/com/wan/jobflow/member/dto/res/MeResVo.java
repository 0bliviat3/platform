package com.wan.jobflow.member.dto.res;

/**
 * GET /api/jobflow/me 응답. (화면: features/member/types.ts 의 Me)
 * <p>데이터 개수(공고, 지원, 문서)는 해당 테이블이 생기면 추가한다.
 */
public record MeResVo(
	String email,
	String name
) {
}
