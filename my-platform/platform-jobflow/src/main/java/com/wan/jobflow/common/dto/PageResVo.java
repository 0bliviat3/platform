package com.wan.jobflow.common.dto;

import java.util.List;

/**
 * 목록 응답. 기획서 12번 공통 규칙 { items, page, size, total, counts }
 *
 * @param <T> 목록 한 줄의 타입
 * @param <C> 탭 개수의 타입 (목록마다 탭이 다르다)
 */
public record PageResVo<T, C>(
	List<T> items,
	int page,
	int size,
	long total,
	C counts
) {
}
