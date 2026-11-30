package com.wan.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;

/**
 * 게이트웨이 헤더 인증. 로그인은 앱이 하지 않는다. 앞단 Nginx 가 oauth2-proxy 로 로그인을 확인하고, 확인된 사용자를 헤더로 넘긴다.
 * <pre>
 * 브라우저 -> Nginx --(auth_request)--> oauth2-proxy : 로그인 확인
 *          -> Nginx --(X-Auth-Request-User, X-Auth-Request-Groups, X-Gateway-Secret)--> 앱
 * </pre>
 * <p>헤더는 누구나 직접 붙여 보낼 수 있다. 그래서 <b>비밀 헤더</b>가 맞을 때만 사용자 헤더를 믿는다.
 * 비밀 값은 Nginx 와 앱만 안다. 앱 포트에 직접 붙은 요청은 비밀 값을 모르므로 로그인하지 않은 것으로 처리된다.
 * <p>비밀 헤더가 틀리거나 사용자 헤더가 없으면 아무것도 하지 않는다. (뒤의 권한 검사가 401 로 막는다)
 * <p>사용처: {@link SecurityConfiguration} (게이트웨이 인증 모드)
 */
class GatewayAuthenticationFilter extends OncePerRequestFilter {

	private final SecurityProperties.Gateway gateway;
	private final byte[] secret;

	GatewayAuthenticationFilter(SecurityProperties.Gateway gateway) {
		this.gateway = gateway;
		this.secret = gateway.secret().getBytes(StandardCharsets.UTF_8);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain)
		throws ServletException, IOException {
		String userId = request.getHeader(gateway.userHeader());
		if (trusted(request.getHeader(gateway.secretHeader())) && userId != null && !userId.isBlank()) {
			List<String> roles = split(request.getHeader(gateway.groupsHeader()));
			AuthenticatedUser user = new AuthenticatedUser(userId.trim(), blankToNull(request.getHeader(gateway.emailHeader())), roles);
			PreAuthenticatedAuthenticationToken authentication = new PreAuthenticatedAuthenticationToken(user, null,
				roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
			SecurityContextHolder.getContext().setAuthentication(authentication);
		}
		chain.doFilter(request, response);
	}

	/** 비밀 헤더 비교. 걸린 시간으로 값을 짐작하지 못하게 길이와 상관없이 같은 방식으로 비교한다. */
	private boolean trusted(String header) {
		return header != null && MessageDigest.isEqual(secret, header.getBytes(StandardCharsets.UTF_8));
	}

	/** oauth2-proxy 는 그룹을 쉼표로 이어서 보낸다. 예) admin,family */
	private static List<String> split(String header) {
		if (header == null || header.isBlank()) {
			return List.of();
		}
		return Arrays.stream(header.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
