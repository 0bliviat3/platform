package com.wan.jobflow.common.util;

/** LIKE 검색어. */
public final class SqlLike {

	private SqlLike() {
	}

	/**
	 * 앞뒤 공백을 빼고, \ % _ 를 글자 그대로 찾도록 \ 를 붙인다. (MariaDB LIKE 의 기본 이스케이프 문자는 \)
	 *
	 * @return 비었으면 null (조건 없이 조회)
	 */
	public static String escape(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return null;
		}
		return keyword.strip()
			.replace("\\", "\\\\")
			.replace("%", "\\%")
			.replace("_", "\\_");
	}

}
