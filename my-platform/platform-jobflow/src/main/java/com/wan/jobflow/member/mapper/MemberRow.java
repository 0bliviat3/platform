package com.wan.jobflow.member.mapper;

import java.time.LocalDateTime;

/** MEMBER 조회 결과 */
public record MemberRow(
		Long memberId,
		String email,
		String name,
		LocalDateTime lastLoginAt
) {
}
