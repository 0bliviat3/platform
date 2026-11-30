package com.wan.core.logging;

import com.wan.core.security.AuthenticatedUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 요청의 사용자 ID(userId)와 요청 ID(requestId)를 MDC 에 넣는다. MDC 에 있는 값은 그 요청을 처리하며 남기는 모든 로그에 함께 찍힌다.
 * <p>인증이 끝난 뒤에 실행되어야 사용자를 알 수 있으므로, 보안 필터 구성에서 인증 필터 다음에 넣는다.
 * <p>요청이 끝나면 반드시 지운다. 서버는 스레드를 다시 쓰므로, 남아 있으면 다음 요청의 로그에 이전 사용자의 ID 가 찍힌다.
 * <p>사용처: SecurityConfiguration (core 의 기본 보안 구성)
 */
@NullMarked
public class RequestContextFilter extends OncePerRequestFilter {

	/** 요청 ID 를 주고받는 헤더. 앞의 Nginx 가 넣어 주고, 응답에도 실어서 브라우저에서 확인해 로그를 찾을 수 있게 한다. */
	private static final String REQUEST_ID_HEADER = "X-Request-ID";

	/** 받아들이는 요청 ID 형식. 밖에서 온 값을 그대로 로그에 쓰지 않도록 제한한다. */
	private static final Pattern REQUEST_ID_PATTERN = Pattern.compile("[A-Za-z0-9-]{8,64}");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
		throws ServletException, IOException {
		String requestId = requestIdOf(request.getHeader(REQUEST_ID_HEADER));
		try {
			MDC.put(LogKeys.REQUEST_ID, requestId);
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
				MDC.put(LogKeys.USER_ID, user.getId());
			}
			response.setHeader(REQUEST_ID_HEADER, requestId);
			filterChain.doFilter(request, response);
		} finally {
			MDC.remove(LogKeys.REQUEST_ID);
			MDC.remove(LogKeys.USER_ID); // 서비스가 직접 넣은 값도 여기서 지운다.
		}
	}

	/** 받은 값이 형식에 맞으면 그대로 쓰고, 없거나 이상하면 새로 만든다. (로컬처럼 Nginx 가 없는 환경) */
	private static String requestIdOf(@Nullable String header) {
		if (header != null && REQUEST_ID_PATTERN.matcher(header).matches()) {
			return header;
		}
		return UUID.randomUUID().toString().replace("-", "");
	}
}
