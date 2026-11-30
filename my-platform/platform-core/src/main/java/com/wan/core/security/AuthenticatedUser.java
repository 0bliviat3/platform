package com.wan.core.security;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.CommonErrorCode;
import lombok.Value;

import java.util.List;

/**
 * 지금 요청을 보낸 로그인 사용자. 게이트웨이(oauth2-proxy)가 확인해서 넘긴 헤더로 만든다. ({@link GatewayAuthenticationFilter})
 * <p>컨트롤러마다 헤더에서 같은 값을 꺼내는 코드를 반복하지 않도록 한 곳에 모았다.
 * <p>사용처: 로그인 사용자 정보가 필요한 각 서비스의 컨트롤러
 *
 * <pre>{@code
 * public CommonResponse<...> list(@AuthenticationPrincipal AuthenticatedUser user) {
 *     String owner = AuthenticatedUser.required(user).getId();
 *     ...
 * }
 * }</pre>
 */
@Value
public class AuthenticatedUser {

	/** 사용자 ID (게이트웨이의 사용자 헤더) */
	String id;
	/** 이메일 (없으면 null) */
	String email;
	/** 그룹 이름 목록 (게이트웨이의 그룹 헤더. 없으면 빈 목록). 권한 이름은 앞에 {@code ROLE_} 을 붙여 만든다. */
	List<String> roles;

	/**
	 * 로그인 사용자가 꼭 있어야 하는 곳에서 쓴다.
	 *
	 * @param user {@code @AuthenticationPrincipal} 로 받은 값 (로그인하지 않았으면 null)
	 * @return 로그인 사용자
	 * @throws BusinessException 로그인하지 않았으면 (UNAUTHORIZED). 예: local 의 전체 허용 모드
	 */
	public static AuthenticatedUser required(AuthenticatedUser user) {
		if (user == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		return user;
	}

	/** @return 이 역할(그룹)을 가졌으면 true */
	public boolean hasRole(String role) {
		return roles.contains(role);
	}
}
