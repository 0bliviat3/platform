package com.wan.core.db;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * DB 호출 로그 설정. (application.yml 의 wan.db-log)
 *
 * @param maskedNames 값을 가릴 파라미터 이름 (개인정보 등). Mapper XML 의 #{...} 이름에서 마지막 부분이 같으면 가린다. (대소문자 무시)
 *                    예) memo 는 #{memo}, #{req.memo} 를 가리고 #{stageMemo} 는 가리지 않는다.
 *                    비밀값(password, token 등)은 설정하지 않아도 항상 가린다.
 */
@ConfigurationProperties(prefix = "wan.db-log")
public record DbLogProperties(
	@DefaultValue
	List<String> maskedNames
) {
}
