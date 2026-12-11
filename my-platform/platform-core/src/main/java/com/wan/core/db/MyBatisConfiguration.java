package com.wan.core.db;

import org.mybatis.spring.boot.autoconfigure.ConfigurationCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 기본 구성. EMP_CODE 컬럼을 empCode 로 자동 매핑한다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DbLogProperties.class)
public class MyBatisConfiguration {

	@Bean
	ConfigurationCustomizer coreMyBatisCustomizer() {
		return configuration -> configuration.setMapUnderscoreToCamelCase(true);
	}

	/** DB 호출 로그. MyBatis 자동 구성이 Interceptor 빈을 찾아 적용한다. */
	@Bean
	DbCallLogInterceptor dbCallLogInterceptor(DbLogProperties properties) {
		return new DbCallLogInterceptor(properties.maskedNames());
	}
}
