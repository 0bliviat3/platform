package com.wan.common.enums;

import java.util.Optional;

/**
 * DB 에 저장되는 값(공통코드의 CODE_VALUE1)을 가진 enum 의 규약.
 * <p>코드값 enum 은 모두 이 인터페이스를 구현하고, 저장 값은 {@link #value()} 로 꺼낸다.
 * <p>사용처: 직원 상태, 로그인 결과 등 DB 에 코드값으로 저장되는 모든 enum
 */
public interface CodeEnum {

	/** @return DB 에 저장되는 값 */
	String value();

	/**
	 * DB 에서 읽은 값이 이 enum 항목의 값과 같은지 확인한다.
	 *
	 * @param dbValue DB 에서 읽은 값
	 * @return 같으면 true (null 이면 false)
	 */
	default boolean is(String dbValue) {
		return value().equals(dbValue);
	}

	/**
	 * DB 에서 읽은 값으로 enum 항목을 찾는다.
	 *
	 * @param type    찾을 enum 종류
	 * @param dbValue DB 에서 읽은 값
	 * @return 항목. 같은 값이 없으면 빈 값
	 */
	static <E extends Enum<E> & CodeEnum> Optional<E> find(Class<E> type, String dbValue) {
		for (E item : type.getEnumConstants()) {
			if (item.is(dbValue)) {
				return Optional.of(item);
			}
		}
		return Optional.empty();
	}
}
