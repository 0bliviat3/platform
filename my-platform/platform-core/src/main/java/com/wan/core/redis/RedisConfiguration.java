package com.wan.core.redis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Redis 공통 구성. Redis 의존성을 추가한 서비스에서만 켜진다. (연결 설정은 Spring Boot 기본 설정 {@code spring.data.redis} 를 쓴다)
 * <p>Redis 를 쓰려면 서비스의 build.gradle.kts 에 {@code spring-boot-starter-data-redis} 를 추가하고 접속 값을 환경변수로 받는다.
 * 쓰지 않는 서비스에는 Redis 라이브러리도 설정도 들어가지 않는다. (DB 드라이버를 서비스가 고르는 것과 같은 방식)
 * <p>사용처: CoreAutoConfiguration
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "org.springframework.data.redis.core.StringRedisTemplate")
public class RedisConfiguration {

	/** 키 앞에 붙는 이름. 설정 {@code wan.redis.key-prefix} 로 바꿀 수 있고, 생략하면 서비스 이름이다. */
	@Bean
	RedisKeys redisKeys(@Value("${wan.redis.key-prefix:${spring.application.name:app}}") String prefix) {
		return new RedisKeys(prefix);
	}
}
