package com.wan.core.logging;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * API 요청 로그. 요청이 끝날 때 한 줄을 남겨서 어느 컨트롤러가 호출됐는지, 얼마나 걸렸는지, DB 를 얼마나 썼는지 보이게 한다.
 * 요청이 들어올 때의 줄은 DEBUG 라서 DEBUG 를 켠 환경(로컬)에서만 보인다.
 * <pre>
 * → POST /api/memo/notes [NoteController.create]      (DEBUG)
 * ← 200 POST /api/memo/notes (820 ms, DB 2건 35 ms)
 * </pre>
 * <p>완료 줄에는 DB 호출 요약(dbCount: 호출 수, dbMs: 시간 합, dbCalls: 부른 프로시저 또는 Mapper 이름)이 함께 남는다.
 * 호출마다의 값과 시간은 {@link com.wan.core.db.DbCallLogInterceptor} 의 로그에 있다.
 * <p>요청에 대해 남기는 것은 메소드, 경로, 호출된 컨트롤러, 상태, 걸린 시간, DB 요약뿐이다.
 * 쿼리 문자열, 헤더, 본문, 파일 이름은 남기지 않는다. (주소 뒤의 값이나 본문에 비밀값·개인정보가 들어 있을 수 있다)
 * <p>사용처: 모든 도메인의 컨트롤러 호출 (core 자동 구성이 등록)
 */
@Slf4j
@NullMarked
public class RequestLogInterceptor implements HandlerInterceptor {

	private static final String STARTED_AT = RequestLogInterceptor.class.getName() + ".startedAt";

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (handler instanceof HandlerMethod method) {
			request.setAttribute(STARTED_AT, System.nanoTime());
			log.atDebug()
				.addKeyValue("method", request.getMethod())
				.addKeyValue("path", request.getRequestURI())
				.addKeyValue("handler", name(method))
				.log("→ {} {} [{}]", request.getMethod(), request.getRequestURI(), name(method));
		}
		return true;
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
		@Nullable Exception ex) {
		if (!(handler instanceof HandlerMethod method) || !(request.getAttribute(STARTED_AT) instanceof Long startedAt)) {
			return;
		}
		long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
		int status = response.getStatus();
		// 예외는 공통 예외 처리기가 상태로 바꿔 기록하므로, 여기서는 상태로만 구분한다.
		LoggingEventBuilder event = status >= 400 ? log.atWarn() : log.atInfo();
		DbCallSummary db = DbCallSummary.of(request);
		event = event.addKeyValue("method", request.getMethod())
			.addKeyValue("path", request.getRequestURI())
			.addKeyValue("handler", name(method))
			.addKeyValue("status", status)
			.addKeyValue("elapsedMs", elapsedMs)
			.addKeyValue("dbCount", db.count())
			.addKeyValue("dbMs", db.totalMs());
		if (db.count() > 0) {
			event = event.addKeyValue("dbCalls", db.calls());
		}
		event.log("← {} {} {} ({} ms, DB {}건 {} ms)", status, request.getMethod(), request.getRequestURI(), elapsedMs,
			db.count(), db.totalMs());
	}

	/** 호출된 컨트롤러 이름. 예) NoteController.create */
	private static String name(HandlerMethod method) {
		return method.getBeanType().getSimpleName() + "." + method.getMethod().getName();
	}
}
