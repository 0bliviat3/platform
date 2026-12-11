plugins {
	id("wan.boot-app-conventions")
}

dependencies {
	runtimeOnly(libs.mariadb.jdbc)
	implementation(libs.spring.boot.starter.flyway)
	// MySQL·MariaDB 지원. 없으면 시작할 때 "Unsupported Database" 로 실패한다.
	runtimeOnly(libs.flyway.mysql)
	// 테스트마다 실제 MariaDB 를 컨테이너로 띄운다. (Docker 필요)
	testImplementation(libs.spring.boot.testcontainers)
	testImplementation(libs.testcontainers.mariadb)
}
