package com.wan.core.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 보안 설정. (application.yml 의 wan.security)
 * <p>{@code gateway} 를 설정한 서비스만 게이트웨이 헤더 인증을 쓴다. 설정하지 않으면 헬스체크만 열린다.
 * <p>비밀 헤더 값은 비밀값이다. 로그나 응답에 싣지 않으며 {@link #toString()} 에서도 가린다.
 *
 * @param open           true 면 모든 요청을 허용한다. (local 프로파일 전용. 인증을 시험할 때는 false)
 * @param publicPaths    로그인 없이 호출할 수 있는 경로. 헬스체크 경로는 항상 열려 있다.
 * @param allowedOrigins 데이터를 바꾸는 요청(POST 등)을 허용하는 화면 주소 목록. 게이트웨이 인증 모드에서는 반드시 있어야 한다.
 * @param gateway        게이트웨이 헤더 설정 (없으면 null)
 */
@Validated
@ConfigurationProperties(prefix = "wan.security")
public record SecurityProperties(
	@DefaultValue("false")
	boolean open,
	@DefaultValue
	List<String> publicPaths,
	@DefaultValue
	List<String> allowedOrigins,
	Gateway gateway,
	LocalUser localUser
) {

	/**
	 * 게이트웨이(Nginx + oauth2-proxy)가 넘기는 헤더 설정. 헤더 이름은 oauth2-proxy 의 기본값이다.
	 *
	 * @param secret       Nginx 가 붙이는 비밀 헤더의 값 (32바이트 이상. Nginx 설정과 같은 값)
	 * @param secretHeader 비밀 헤더 이름
	 * @param userHeader   사용자 ID 헤더 이름
	 * @param emailHeader  이메일 헤더 이름
	 * @param groupsHeader 그룹(역할) 헤더 이름. 값은 쉼표로 이어진 목록
	 */
	public record Gateway(
		String secret,
		@DefaultValue("X-Gateway-Secret")
		String secretHeader,
		@DefaultValue("X-Auth-Request-User")
		String userHeader,
		@DefaultValue("X-Auth-Request-Email")
		String emailHeader,
		@DefaultValue("X-Auth-Request-Groups")
		String groupsHeader
	) {

		/** 비밀 값이 채워지지 않았거나 짧으면 시작할 때 바로 막는다. */
		public Gateway {
			if (secret == null || secret.isBlank() || secret.contains("${")) {
				throw new IllegalStateException("wan.security.gateway.secret 에 연결된 환경변수가 설정되지 않았습니다.");
			}
			if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
				throw new IllegalStateException("wan.security.gateway.secret 은 32바이트 이상이어야 합니다.");
			}
		}

		/** 비밀 값이 로그에 남지 않게 직접 만든다. */
		@Override
		public String toString() {
			return "Gateway[secret=****, secretHeader=" + secretHeader + ", userHeader=" + userHeader
				+ ", emailHeader=" + emailHeader + ", groupsHeader=" + groupsHeader + "]";
		}
	}

	/**
	 * local 전체 허용 모드({@code open=true})에서 모든 요청을 이 사용자로 로그인한 것으로 본다.
	 * open 이 false 면 쓰이지 않는다. open 은 local 프로파일에서만 켜지므로 서버에서는 쓰일 수 없다.
	 *
	 * @param id    사용자 ID (게이트웨이의 사용자 헤더 자리)
	 * @param email 이메일 (없으면 null)
	 * @param roles 그룹 이름 목록
	 */
	public record LocalUser(
		String id,
		String email,
		@DefaultValue
		List<String> roles
	) {

		public LocalUser {
			if (id == null || id.isBlank()) {
				throw new IllegalStateException("wan.security.local-user.id 가 비어 있습니다.");
			}
		}
	}
}
