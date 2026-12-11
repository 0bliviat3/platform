package com.wan.jobflow.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * DB 를 쓰는 통합 테스트. 앱 전체를 띄우고 DB 는 Testcontainers 의 MariaDB 를 쓴다. (로컬 DB 를 건드리지 않는다)
 * <p>local 프로필의 설정(가짜 로그인 사용자 등)을 그대로 쓰고, DB 연결만 컨테이너로 바뀐다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@ActiveProfiles("local")
@Import(TestcontainersConfiguration.class)
public @interface JobflowIntegrationTest {
}
