package com.wan.jobflow.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 테스트용 MariaDB. 서버(compose)와 같은 버전을 쓴다. 버전에 따라 트랜잭션 동작이 다르다. (11.6 부터 snapshot isolation)
 * <p>{@code @ServiceConnection} 이 DB 주소와 계정을 설정에 넣고, 앱이 시작될 때 Flyway 가 V 파일을 적용한다.
 * <p>Spring 이 테스트 사이에 컨텍스트를 재사용하므로 한 번 실행에 컨테이너 하나만 뜬다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	MariaDBContainer mariaDb() {
		return new MariaDBContainer(DockerImageName.parse("mariadb:11.8.9"))
			.withEnv("TZ", "Asia/Seoul");
	}

}
