# 로그 설계

여러 서비스의 로그를 한 곳(Elasticsearch)에 모아 검색한다. 목적은 두 가지다.

1. **요청 하나를 끝까지 따라가기**: Nginx -> API -> DB 를 `requestId` 하나로 묶어 본다.
2. **느린 곳 찾기**: 느린 API, 느린 DB 호출(슬로우 쿼리)을 숫자 항목으로 검색하고 집계한다.

둘 다 로그가 **글자가 아니라 항목(필드)** 으로 저장되어야 가능하다. `"820 ms"` 라는 글자는 검색만 되지만,
`elapsedMs: 820` 이라는 숫자 항목은 `elapsedMs >= 1000`, 평균, 상위 10개 같은 계산이 된다. ELK 를 쓰는 이유가 이 집계다.

## 흐름

```
Nginx   접속 로그를 JSON 한 줄로 (compose/nginx/conf.d/platform.conf 의 log_format)
API     LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs  -> Spring Boot 가 JSON 한 줄로 (services/<서비스>.yml)
웹      글자 그대로 (Next.js)
  └─ Docker 로그 파일 ─▶ Filebeat (JSON 이면 풀어서 항목으로) ─▶ Elasticsearch platform-logs ─▶ Kibana
```

앱은 표준 출력에 쓰기만 한다. 수집은 서버(Filebeat)가 하므로 서비스 코드는 수집 방법을 모른다.

## 항목

| 항목 | 뜻 | 남기는 곳 | 상태 |
| --- | --- | --- | --- |
| `service.name`, `service.type` | 서비스 이름(memo), 종류(api, web, nginx) | 전부 (Filebeat 가 라벨로 채움) | 있음 |
| `log.level`, `log.logger`, `error.*` | 로그 레벨, 남긴 클래스, 예외 내용 | API (ECS 형식) | 있음 |
| `requestId` | 요청 하나를 구분하는 값. 같으면 같은 요청 | Nginx, API (`RequestContextFilter`) | 있음 |
| `method`, `path`, `status`, `handler` | 요청 방식, 경로, 응답 코드, 호출된 컨트롤러 | Nginx, API 요청 완료 로그 | 있음 |
| `requestSec`, `upstreamSec`, `upstream`, `clientIp`, `domain` | 전체 시간(초), 뒤쪽 서버 응답 시간(초), 전달한 컨테이너, 접속 IP, 도메인 | Nginx | 있음 |
| `elapsedMs` | 걸린 시간(밀리초). 요청 로그는 처리 시간, DB 로그는 DB 호출 시간 | API | 있음 |
| `userId` | 로그인 사용자 (게이트웨이의 사용자 헤더, [auth.md](auth.md)) | API | 있음 (로그인을 붙인 뒤 채워진다) |
| `dbCount`, `dbMs`, `dbCalls` | 그 요청의 DB 호출 수, 호출 시간의 합, 부른 프로시저 또는 Mapper 목록 | API 요청 완료 로그 | 있음 |
| `mapper`, `spName`, `params`, `rows`, `success` | Mapper 메소드, 프로시저 이름(CALL 일 때), 넘긴 값(비밀값 가림), 결과 건수, 성공 여부 | API 의 DB 로그 (`DbCallLogInterceptor`) | 있음 |

저장 방식(타입)은 `infra/platform/compose/elasticsearch/index-template.json` 에 정해 두었다. 숫자 항목은 숫자로 저장되어 집계된다.

## 검색 예시 (Kibana Discover, KQL)

```
service.name : "memo"                         메모 서비스의 모든 로그
service.type : "nginx" and status >= 500      서버 오류 응답
requestSec >= 1                               1초 넘게 걸린 요청 (Nginx 기준)
log.level : "ERROR"                           API 오류
requestId : "..."                             요청 하나의 흐름 (Nginx -> API -> DB)
mapper : * and elapsedMs >= 1000              느린 DB 호출
dbCalls : "NoteMapper.findAll"                특정 Mapper 를 부른 요청
userId : "..."                                그 사람이 한 일
```

요청 한 건을 자세히 볼 때는 그 줄을 펼쳐 `requestId` 에 필터를 추가하고, 검색창의 이전 검색어를 지운다.

**Discover 화면 저장**: 왼쪽 항목 목록에서 `service.name`, `message`, `status`, `elapsedMs`, `dbCount`, `dbMs` 의 `+` 를 눌러 열로 추가하고,
위쪽의 Save 로 `API 요청 목록` 이라는 이름으로 저장한다. 다음부터는 Open 에서 불러온다.

## core 의 구현

모두 `my-platform/platform-core` 에 있다. 서비스 코드는 아무것도 하지 않아도 core 를 의존하는 모든 서비스가 같은 항목을 남긴다.
Spring Boot 의 ECS 형식은 **MDC 값과 `addKeyValue` 로 넣은 값을 JSON 항목으로 함께 쓴다.**

| 클래스 | 남기는 것 |
| --- | --- |
| `logging/RequestContextFilter` | MDC `requestId`(Nginx 의 `X-Request-ID`, 형식이 이상하거나 없으면 새로 만든다), `userId`. 응답 헤더에도 `X-Request-ID` 를 싣는다. 요청이 끝나면 MDC 를 지운다 |
| `logging/RequestLogInterceptor` | 요청 완료 한 줄: `← 200 GET /api/memo/notes (12 ms, DB 2건 5 ms)` + `method`, `path`, `handler`, `status`, `elapsedMs`, `dbCount`, `dbMs`, `dbCalls`. 들어올 때의 줄(→)은 DEBUG |
| `db/DbCallLogInterceptor` | MyBatis 호출마다 한 줄: `DB NoteMapper.findAll 12 ms rows=11 [ownerId=alice]`. 1초 이상이거나 실패하면 WARN |
| `logging/DbCallSummary` | 요청 하나의 DB 호출 수, 시간 합, 이름 목록(최대 20개)을 모아 요청 완료 줄에 넘긴다 |
| `db/QuietDbLog` | 반복 호출이 많은 Mapper 메서드에 붙이면 성공 로그가 DEBUG 로 내려간다. (느리거나 실패하면 그대로 WARN) |

- 로컬 콘솔에서는 줄마다 `[req=... user=...]` 가 붙는다. (`application.yml` 의 `logging.pattern.correlation`)
- DB 로그의 값은 이름에 password, token, secret 같은 말이 들어가면 `****` 로 가린다. **비밀값을 넘기는 파라미터는 이름을 그렇게 짓는다.**
- 값 하나는 200자, 한 줄 전체는 2000자에서 자른다.

## 주의

- 로그에는 개인정보와 비밀 값이 섞이기 쉽다. 쿼리 문자열, 요청 본문, 헤더는 남기지 않는 것이 기본이다. (`RequestLogInterceptor` 의 원칙)
- Nginx 접속 로그는 상태 점검과 성공한 화면 파일(`/<서비스>/_next/`) 요청을 남기지 않는다. (`platform.conf` 의 `$loggable`)
- Kibana 계정은 필요한 사람에게만 준다. 로그 전체가 보이는 화면이다.
- 보관 기간은 30일(`ilm-policy.json`)이다. 디스크가 넉넉하면 늘린다.
- 외부에 열린 서버라면 Nginx 로그로 보안 대시보드를 만들 수 있다: 요청이 많은 `clientIp`, 404 가 많은 `path`(스캔 시도), 401 급증.
  IP 의 국가 정보까지 보려면 `ingest.geoip.downloader.enabled` 를 켜고 ingest pipeline 을 추가한다. (확장 과제)
