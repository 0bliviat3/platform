package com.wan.core.logging;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 요청 하나에서 DB 를 몇 번, 얼마 동안, 무엇을 불렀는지 모은 값. 요청 완료 로그 한 줄에 요약으로 남긴다.
 * <p>DB 호출 로그가 호출할 때마다 {@link #add} 로 쌓고, 요청 로그가 요청이 끝날 때 {@link #of} 로 읽는다.
 * 값은 요청 객체에 보관하므로 요청이 끝나면 함께 사라진다. 다른 요청과 섞이지 않고, 따로 지울 필요가 없다.
 * <p>요청 밖의 DB 호출(배치, 별도 스레드)은 모으지 않는다.
 * <p>사용처: DbCallLogInterceptor, RequestLogInterceptor
 */
public final class DbCallSummary {

	private static final String ATTRIBUTE = DbCallSummary.class.getName();

	/** 요약에 남기는 호출 이름의 최대 개수 (서로 다른 이름 기준) */
	private static final int MAX_CALL_NAMES = 20;

	private int count;
	private long totalMs;
	private final Set<String> calls = new LinkedHashSet<>(); // 같은 이름은 한 번만, 처음 부른 순서대로

	private DbCallSummary() {
	}

	/**
	 * 지금 처리 중인 요청에 DB 호출 한 건을 더한다. 요청 밖에서 부르면 아무것도 하지 않는다.
	 *
	 * @param call      프로시저 이름. 직접 작성한 쿼리는 Mapper 이름
	 * @param elapsedMs 걸린 시간(밀리초)
	 */
	public static void add(String call, long elapsedMs) {
		RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
		if (attributes == null) {
			return;
		}
		DbCallSummary summary = (DbCallSummary) attributes.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
		if (summary == null) {
			summary = new DbCallSummary();
			attributes.setAttribute(ATTRIBUTE, summary, RequestAttributes.SCOPE_REQUEST);
		}
		summary.count++;
		summary.totalMs += elapsedMs;
		if (summary.calls.size() < MAX_CALL_NAMES) {
			summary.calls.add(call);
		}
	}

	/** 요청에 쌓인 요약. DB 를 부르지 않았으면 0건인 요약 */
	static DbCallSummary of(HttpServletRequest request) {
		return request.getAttribute(ATTRIBUTE) instanceof DbCallSummary summary ? summary : new DbCallSummary();
	}

	int count() {
		return count;
	}

	long totalMs() {
		return totalMs;
	}

	List<String> calls() {
		return List.copyOf(calls);
	}
}
