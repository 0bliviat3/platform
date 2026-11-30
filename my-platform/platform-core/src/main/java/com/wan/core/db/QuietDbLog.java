package com.wan.core.db;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 한 작업에서 아주 여러 번 부르는 Mapper 메서드에 붙인다. 성공한 호출의 DB 로그를 DEBUG 로 낮춘다.
 * <p>느리거나 실패한 호출은 그대로 WARN 으로 남고, 요청 완료 로그의 DB 호출 수와 시간에도 그대로 들어간다.
 * 붙인 쪽은 몇 건을 처리했는지 요약 로그를 직접 남긴다.
 * <p>사용처: 일괄 저장, 동기화처럼 건별 호출이 많은 Mapper 메서드
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface QuietDbLog {
}
