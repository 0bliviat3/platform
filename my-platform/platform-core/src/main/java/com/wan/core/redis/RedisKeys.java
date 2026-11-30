package com.wan.core.redis;

import lombok.RequiredArgsConstructor;

/**
 * Redis 키 이름 규칙. 서비스들이 Redis 서버 하나를 같이 쓰므로, 키 앞에 서비스 이름을 붙여 서로 겹치지 않게 한다.
 * <p>예: 서비스 이름이 memo 이고 {@code of("lock", "abc")} 를 부르면 {@code memo:lock:abc} 가 된다.
 * <p>사용처: Redis 를 쓰는 서비스의 저장 코드 (잠금, 캐시, 실패 횟수 등)
 */
@RequiredArgsConstructor
public class RedisKeys {

	private final String prefix;

	/**
	 * @param parts 키를 이루는 부분들 (용도, 대상 ID 순서로 쓴다)
	 * @return 서비스 이름이 앞에 붙은 키
	 */
	public String of(String... parts) {
		return prefix + ":" + String.join(":", parts);
	}
}
