package com.wan.core.security;

import com.wan.core.exception.CommonErrorCode;
import com.wan.core.exception.ErrorCode;
import com.wan.core.logging.RequestContextFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 보안 기본 구성. 도메인이 SecurityFilterChain 을 직접 정의하면 이 구성은 물러난다.
 * <p>세 가지 모드가 있다.
 * <ul>
 *   <li>{@code wan.security.open=true} (local 프로파일만 가능): 모든 요청을 허용한다. 다른 프로파일에서 켜면 시작되지 않는다.</li>
 *   <li>게이트웨이 설정({@code wan.security.gateway})이 있는 서비스: 앞단(Nginx + oauth2-proxy)이 넘긴 사용자 헤더로 인증한다.
 *       비밀 헤더가 맞는 요청만 믿는다. ({@link GatewayAuthenticationFilter}) 세션은 만들지 않는다.
 *       헬스체크와 {@code wan.security.public-paths} 만 로그인 없이 열리고 나머지는 인증이 필요하다.
 *       데이터를 바꾸는 요청(POST 등)은 {@code wan.security.allowed-origins} 의 화면 주소에서 온 것만 받는다.</li>
 *   <li>그 외: 헬스체크만 열고 나머지는 막는다.</li>
 * </ul>
 * <p>역할별 API 권한 검사는 서비스가 추가한다. 게이트웨이의 그룹 헤더 값이 {@code ROLE_...} 권한이 된다.
 * 서비스가 {@code AuthorizationManager<RequestAuthorizationContext>} 빈을 등록하면, 로그인 없이 열린 경로를 뺀 모든 요청을
 * 그 빈이 허용 여부를 판단한다. (등록하지 않으면 로그인만 확인한다)
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfiguration {

	/** 항상 로그인 없이 열려 있는 경로 */
	private static final List<String> HEALTH_PATHS = List.of("/actuator/health/**", "/actuator/info", "/api/health");

	/** Boot 가 임시 계정(user + 로그에 찍히는 비밀번호)을 만들지 못하게 빈 사용자 저장소를 둔다. */
	@Bean
	@ConditionalOnMissingBean(UserDetailsService.class)
	InMemoryUserDetailsManager emptyUserDetailsService() {
		return new InMemoryUserDetailsManager();
	}

	@Bean
	@ConditionalOnMissingBean(SecurityFilterChain.class)
	SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http, SecurityProperties properties,
		ObjectProvider<AuthorizationManager<RequestAuthorizationContext>> apiAuthorization,
		Environment environment) throws Exception {
		// 로그에 사용자 ID 와 요청 ID 를 남긴다. 사용자를 알 수 있도록 인증 필터 다음 순서에 둔다. (모든 모드 공통)
		http.addFilterAfter(new RequestContextFilter(), AnonymousAuthenticationFilter.class)
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((request, response, e) -> writeError(response, CommonErrorCode.UNAUTHORIZED))
				.accessDeniedHandler((request, response, e) -> writeError(response, CommonErrorCode.FORBIDDEN)));

		if (properties.open()) {
			// 환경변수 하나로 운영 서버가 무인증이 되는 것을 막는다. 전체 허용은 local 프로파일에서만 켤 수 있다.
			if (!environment.acceptsProfiles(Profiles.of("local"))) {
				throw new IllegalStateException("wan.security.open=true 는 local 프로파일에서만 쓸 수 있습니다.");
			}
			// 가짜 사용자를 설정했으면 모든 요청을 그 사용자로 로그인시킨다. (게이트웨이 필터와 같은 자리)
			if (properties.localUser() != null) {
				http.addFilterBefore(new LocalUserFilter(properties.localUser()), AnonymousAuthenticationFilter.class);
			}
			http.csrf(AbstractHttpConfigurer::disable)
				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
			return http.build();
		}

		SecurityProperties.Gateway gateway = properties.gateway();
		if (gateway == null) {
			http.authorizeHttpRequests(auth -> auth
				.requestMatchers(HEALTH_PATHS.toArray(String[]::new)).permitAll()
				.anyRequest().authenticated());
			return http.build();
		}

		List<String> allowedOrigins = properties.allowedOrigins();
		if (allowedOrigins.isEmpty() || allowedOrigins.stream().anyMatch(origin -> origin.isBlank() || origin.contains("${"))) {
			throw new IllegalStateException("wan.security.allowed-origins 에 연결된 환경변수가 설정되지 않았습니다.");
		}
		List<String> publicPaths = new ArrayList<>(HEALTH_PATHS);
		publicPaths.addAll(properties.publicPaths());
		http
			// 로그인 쿠키(oauth2-proxy)는 SameSite=Lax 라서 다른 사이트에서 오는 POST 에는 실리지 않는다. 그래서 CSRF 토큰은 쓰지 않는다.
			.csrf(AbstractHttpConfigurer::disable)
			// 대신 데이터를 바꾸는 요청은 허용한 화면 주소(Origin)에서 온 것만 받는다.
			.addFilterBefore(new OriginCheckFilter(allowedOrigins), AnonymousAuthenticationFilter.class)
			.addFilterBefore(new GatewayAuthenticationFilter(gateway), AnonymousAuthenticationFilter.class)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> {
				auth.requestMatchers(publicPaths.toArray(String[]::new)).permitAll();
				// 서비스가 API 권한 판단 방식을 등록했으면 그것으로 검사하고, 없으면 로그인만 확인한다.
				AuthorizationManager<RequestAuthorizationContext> manager = apiAuthorization.getIfAvailable();
				if (manager != null) {
					auth.anyRequest().access(manager);
				} else {
					auth.anyRequest().authenticated();
				}
			});
		return http.build();
	}

	/** 공통 응답 형식의 오류를 직접 쓴다. (필터 단계의 오류는 공통 예외 처리기까지 오지 않는다. 메시지에 따옴표가 없다.) */
	static void writeError(HttpServletResponse response, ErrorCode code) throws IOException {
		response.setStatus(code.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write("{\"success\":false,\"code\":\"" + code.code() + "\",\"message\":\""
			+ code.message() + "\",\"data\":null}");
	}
}
