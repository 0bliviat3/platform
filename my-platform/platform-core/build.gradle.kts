plugins {
	id("wan.library-conventions")
}

// platform-core: Spring 기반 인프라 (db, 공통 응답·예외, 보안 기본, 로그)
// 모든 서비스가 반드시 사용하며, DB 드라이버는 서비스가 고른다. (MariaDB / PostgreSQL) Redis 도 쓰는 서비스만 고른다.
dependencies {
	api(project(":platform-common"))
	api("org.springframework.boot:spring-boot-starter-webmvc")
	api("org.springframework.boot:spring-boot-starter-validation")
	api("org.springframework.boot:spring-boot-starter-actuator")
	api("org.springframework.boot:spring-boot-starter-security")
	api(libs.mybatis.spring.boot.starter)
	// Redis. 서비스가 쓰려면 자기 build.gradle.kts 에 같은 의존성을 추가한다. (core 는 컴파일에만 쓰고 모든 서비스에 넣지 않는다)
	compileOnly("org.springframework.boot:spring-boot-starter-data-redis")
}
