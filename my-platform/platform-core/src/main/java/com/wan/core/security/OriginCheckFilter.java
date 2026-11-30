package com.wan.core.security;

import com.wan.core.exception.CommonErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 다른 사이트에서 몰래 보내는 요청(CSRF)을 막는 검사.
 * <p>브라우저는 POST 같은 요청에 {@code Origin} 헤더(요청을 보낸 페이지의 주소)를 항상 붙인다. 데이터를 바꾸는 요청에서
 * 이 주소가 허용 목록에 없으면 거절한다. 같은 도메인의 다른 하위 주소에서 온 요청도 막는다.
 * <p>{@code Origin} 이 없는 요청(curl 같은 브라우저 밖의 도구)은 로그인 쿠키를 자동으로 보내지 않으므로 통과시킨다.
 * 조회(GET 등)는 검사하지 않는다. 그래서 데이터를 바꾸는 API 는 GET 으로 만들지 않는다.
 * <p>사용처: {@link SecurityConfiguration} (게이트웨이 인증 모드)
 */
class OriginCheckFilter extends OncePerRequestFilter {

	private static final Set<String> READ_ONLY_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

	private final Set<String> allowedOrigins;

	/**
	 * @param allowedOrigins 허용하는 주소 목록 (예: https://memo.example.com). 대소문자와 끝의 / 는 구분하지 않는다.
	 */
	OriginCheckFilter(List<String> allowedOrigins) {
		this.allowedOrigins = allowedOrigins.stream()
			.map(OriginCheckFilter::normalize)
			.collect(Collectors.toUnmodifiableSet());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain)
		throws ServletException, IOException {
		String origin = request.getHeader("Origin");
		boolean changesData = !READ_ONLY_METHODS.contains(request.getMethod());
		if (changesData && origin != null && !allowedOrigins.contains(normalize(origin))) {
			SecurityConfiguration.writeError(response, CommonErrorCode.FORBIDDEN);
			return;
		}
		chain.doFilter(request, response);
	}

	private static String normalize(String origin) {
		String value = origin.trim().toLowerCase(Locale.ROOT);
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}
}
