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

/**
 * local 전체 허용 모드에서 모든 요청을 설정한 가짜 사용자로 로그인시킨다.
 * <p>게이트웨이가 없는 로컬에서도 {@code @AuthenticationPrincipal AuthenticatedUser} 를 쓰는 코드를 그대로 실행하기 위해 둔다.
 * <p>사용처: {@link SecurityConfiguration} (open 모드 + {@code wan.security.local-user} 가 있을 때)
 */
class LocalUserFilter extends OncePerRequestFilter {

	private final SecurityProperties.LocalUser localUser;

	LocalUserFilter(SecurityProperties.LocalUser localUser) {
		this.localUser = localUser;
	}

	@Override
	protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
									@NonNull FilterChain chain) throws ServletException, IOException {
		AuthenticatedUser user = new AuthenticatedUser(localUser.id(), localUser.email(), localUser.roles());
		PreAuthenticatedAuthenticationToken authentication = new PreAuthenticatedAuthenticationToken(user, null,
			localUser.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
		SecurityContextHolder.getContext().setAuthentication(authentication);
		chain.doFilter(request, response);
	}
}
