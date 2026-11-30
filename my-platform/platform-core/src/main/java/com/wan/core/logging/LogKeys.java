package com.wan.core.logging;

/**
 * 요청 하나를 처리하는 동안 모든 로그에 함께 남기는 값의 이름. MDC 에 넣고 뺄 때 쓴다.
 * <p>로그 검색(Kibana)의 항목 이름이 되므로 바꾸면 검색 방법도 바뀐다.
 * <p>사용처: RequestContextFilter, 서비스가 직접 사용자를 알게 됐을 때(인증 없이 열린 경로)
 */
public final class LogKeys {

	/** 로그인한 사용자 ID (게이트웨이가 넘긴 사용자 헤더) */
	public static final String USER_ID = "userId";

	/** 요청 하나를 구분하는 값. 같은 요청에서 나온 로그는 같은 값을 갖는다. */
	public static final String REQUEST_ID = "requestId";

	private LogKeys() {
	}
}
