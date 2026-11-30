# 인증 설계 (게이트웨이 헤더 방식)

로그인은 앱이 하지 않는다. 앞단 Nginx 가 로그인 확인 도구(oauth2-proxy)에 물어보고, 확인된 사용자를 **헤더**로 앱에 넘긴다.
앱(platform-core)은 그 헤더를 믿을 수 있을 때만 사용자로 받아들인다.

원본 프로젝트는 서비스마다 자기 로그인 화면과 토큰(JWT)을 둔다. 여기서는 서비스와 오픈소스 화면(Kibana 등)을
**입구 한 곳에서 한 번 로그인**으로 묶기 위해 이 방식을 쓴다. core 의 나머지 구조(모드 구분, Origin 검사, 권한 판단 자리, 401/403 응답)는 원본과 같다.

## 흐름

```
브라우저 ── /memo/... /api/memo/... ──▶ Nginx
                                         │ auth_request /oauth2/auth ──▶ oauth2-proxy : 로그인 쿠키 확인
                                         │   ├ 202 : 사용자 이름, 이메일, 그룹을 응답 헤더로 돌려준다
                                         │   └ 401 : 화면 요청은 로그인 화면으로, API 요청은 401 그대로
                                         ▼
                        앱 ◀── X-Gateway-Secret, X-Auth-Request-User, -Email, -Groups
```

| 헤더 | 넣는 곳 | 뜻 |
| --- | --- | --- |
| `X-Gateway-Secret` | Nginx (platform.conf) | Nginx 와 앱만 아는 값. 이 값이 맞을 때만 아래 헤더를 믿는다 |
| `X-Auth-Request-User` | oauth2-proxy -> Nginx | 사용자 ID. 로그의 `userId` 가 된다 |
| `X-Auth-Request-Email` | oauth2-proxy -> Nginx | 이메일 |
| `X-Auth-Request-Groups` | oauth2-proxy -> Nginx | 그룹 목록(쉼표). 앱에서 `ROLE_<그룹>` 권한이 된다 |

## 왜 비밀 헤더가 필요한가

헤더는 누구나 붙여 보낼 수 있다. 막는 장치는 두 겹이다.

1. **Nginx 가 사용자 헤더를 항상 덮어쓴다.** 브라우저가 `X-Auth-Request-User: admin` 을 보내도 Nginx 는 oauth2-proxy 가 준 값(없으면 빈 값)으로 바꿔 보낸다.
2. **앱은 비밀 헤더가 맞을 때만 사용자 헤더를 믿는다.** Nginx 를 거치지 않고 앱 포트에 직접 붙은 요청은 비밀 값을 모르므로 로그인하지 않은 것이 된다.

둘 중 하나만 있으면 다른 쪽이 뚫렸을 때 그대로 사칭된다. 그래서 둘 다 둔다.

## 앱 쪽 (platform-core)

| 설정 (`wan.security`) | 값 | 뜻 |
| --- | --- | --- |
| `open` | local 에서만 `true` | 전부 허용. 다른 프로파일에서 켜면 앱이 시작되지 않는다 |
| `gateway.secret` | `${GATEWAY_SECRET}` | 비밀 헤더 값 (32바이트 이상). 비어 있으면 시작하지 않는다 |
| `allowed-origins` | `${ALLOWED_ORIGINS}` | 데이터를 바꾸는 요청(POST 등)을 받는 화면 주소. 다른 사이트에서 몰래 보낸 요청(CSRF)을 막는다 |
| `public-paths` | 서비스가 정함 | 로그인 없이 열 API. 헬스체크는 항상 열려 있다 |

- 컨트롤러에서는 `@AuthenticationPrincipal AuthenticatedUser user` 로 받는다. 꼭 있어야 하면 `AuthenticatedUser.required(user)`.
- 역할별 API 권한은 서비스가 `AuthorizationManager<RequestAuthorizationContext>` 빈을 등록해서 정한다. 등록하지 않으면 로그인만 확인한다.
- 인증 실패는 401, 권한 없음과 허용하지 않은 Origin 은 403 을 공통 응답 형식(`{success:false, code, message}`)으로 돌려준다.
- 로컬에서 인증을 시험하려면 `application-local.yml` 의 `open` 을 `false` 로 바꾸고 헤더를 직접 붙인다.

```bash
curl -H "X-Gateway-Secret: local-gateway-secret-0123456789abcdef" -H "X-Auth-Request-User: alice" \
     -H "X-Auth-Request-Groups: admin" http://localhost:10510/api/memo/notes
```

## 화면 쪽 (my-platform-web)

- 화면은 로그인을 모른다. 쿠키는 같은 도메인이라 자동으로 실린다.
- API 가 401 을 주면(로그인 만료) `shared/auth/GatewaySession.tsx` 가 화면을 새로 연다. 그러면 Nginx 가 로그인 화면으로 보내고, 로그인 후 같은 화면으로 돌아온다.

## 서버 쪽 (이 저장소)

| 파일 | 하는 일 |
| --- | --- |
| `compose/platform.env.example` | `GATEWAY_SECRET`(init 이 만든다), `ALLOWED_ORIGINS`(직접 채운다) |
| `compose/nginx/templates/gateway.conf.template` | 컨테이너가 시작할 때 비밀 값을 넣어 `/etc/nginx/gateway.conf` 를 만든다 |
| `compose/nginx/conf.d/platform.conf` | 비밀 헤더를 붙이고, 사용자 헤더를 항상 덮어쓴다 |
| `templates/service.yml` | 앱 컨테이너에 `GATEWAY_SECRET`, `ALLOWED_ORIGINS` 를 넘긴다 |

값을 바꾼 뒤에는 `platformctl up` 으로 Nginx 를 다시 만들고, 서비스는 다시 배포한다. (`platformctl nginx` 의 reload 로는 비밀 값이 바뀌지 않는다)

## 남은 일: oauth2-proxy 붙이기

지금은 비밀 헤더만 붙고 사용자 헤더는 항상 비어 있다. **그래서 서버에서는 헬스체크 말고 모든 API 가 401 이다.**
로그인 제공자(Google, GitHub, Keycloak 등)를 정한 뒤 아래를 추가한다.

1. compose 에 oauth2-proxy 컨테이너 (세션은 Redis, 쿠키 도메인은 화면 도메인, `--set-xauthrequest=true`)
2. platform.conf 에 oauth2-proxy 경로

```nginx
location /oauth2/ {
	proxy_pass http://platform-oauth2-proxy:4180;
}
location = /oauth2/auth {
	internal;
	proxy_pass http://platform-oauth2-proxy:4180;
	proxy_pass_request_body off;
	proxy_set_header Content-Length "";
}
```

3. 서비스 규칙(`templates/nginx-service.conf`)의 두 location 에 로그인 확인과 헤더 채우기

```nginx
auth_request /oauth2/auth;
auth_request_set $auth_user   $upstream_http_x_auth_request_user;
auth_request_set $auth_email  $upstream_http_x_auth_request_email;
auth_request_set $auth_groups $upstream_http_x_auth_request_groups;
error_page 401 = @login;      # 화면 location 에만. API 는 401 을 그대로 돌려준다 (화면이 새로 열어 로그인으로 보낸다)
```

```nginx
location @login {
	return 302 /oauth2/start?rd=$scheme://$host$request_uri;
}
```
