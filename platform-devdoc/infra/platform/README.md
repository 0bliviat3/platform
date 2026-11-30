# 플랫폼 서버 구축 순서

Linux 서버(Ubuntu 기준) 한 대에 DB, Redis, 뒷단 Nginx, 서비스(API, 웹), 로그 검색(ELK)을 Docker 로 올린다.
이 순서대로 하면 서버가 만들어진다. 서버를 다시 만들 때도 같은 순서를 따른다.

```
infra/platform/
  compose/
    docker-compose.yml        DB, Redis, 뒷단 Nginx (기반)
    docker-compose.elk.yml    Elasticsearch, Kibana, Filebeat (따로 올리고 내림)
    services/<이름>.yml       서비스별 컨테이너 (tools/new-service.sh 가 만듦)
    nginx/conf.d/             뒷단 Nginx 규칙 (platform.conf + services/<이름>.conf)
    filebeat/, elasticsearch/ 로그 수집 설정, 보관 기간과 저장 방식
    *.env.example             서버 비밀 값 파일의 항목 이름 (값 없음)
  docker/api, docker/web      배포용 Dockerfile (모든 서비스 공통)
  scripts/                    platformctl.sh(명령 모음), common.sh(공통 설정), deploy.sh, rollback.sh, elkctl.sh
  templates/                  new-service.sh 가 쓰는 틀
  tools/                      PC 에서 실행: new-service.sh(서비스 등록), package.sh(배포 파일 만들기)
```

## 요청이 오는 길

```
사용자 -> 앞단 Nginx (기존 서버: 서브도메인, 인증서)       예) lab.도메인 -> 서버:10500
       -> 서버 10500: 뒷단 Nginx (platform-nginx, compose/nginx/conf.d)
            /api/<서비스>/  -> platform-<서비스>-api-<blue|green>
            /<서비스>       -> platform-<서비스>-web-<blue|green>
            /kibana/        -> platform-kibana :5601  (내부망에서만)
```

- 서버 밖으로 여는 포트는 **10500(뒷단 Nginx) 하나**다. DB 3306 은 `127.0.0.1` 에만 열고, API·웹·Kibana 컨테이너는 포트를 열지 않고 `platform-net` 안에서 컨테이너 이름으로 받는다.
- 서비스는 **경로 접두사 하나**를 가진다. (`/api/<서비스>/`, `/<서비스>`) 서비스 안에서 API 가 늘어도 Nginx 규칙은 늘지 않는다. `/actuator` 는 이 경로 밖이라 외부에서 닿지 않는다.
- 플랫폼 전체를 서브도메인 하나(`lab.도메인`) 아래에 둔다. 그래야 화면과 API 가 같은 도메인이 되어 템플릿의 `basePath`, `/api` 호출, 쿠키 세션이 그대로 동작한다.
- 앞단 Nginx 는 `X-Forwarded-For` 와 `X-Forwarded-Proto` 를 넘겨야 한다. `/kibana/` 의 내부망 제한이 실제 접속 IP 로 판단하기 때문이다.

## 0. 사전 확인 (서버에서, 아무것도 바꾸지 않음)

```bash
lsb_release -a | grep -E "Description|Codename"
sudo -l                              # sudo 가능 여부
df -h                                # 디스크 여유 (/data 에 DB 와 로그가 쌓인다)
free -h                              # 메모리 (ELK 까지 올리면 서비스 외에 약 3.5GB)
docker version && docker compose version   # compose 2.24 이상 (env_file 의 required 옵션)
```

Docker 가 없으면 공식 문서(docs.docker.com 의 Ubuntu 설치)대로 저장소를 등록해 설치한다.
(원본 프로젝트는 외부 접속이 막힌 서버라서 `.deb` 와 이미지 tar 를 해시로 검증해 반입했다. 이 서버는 인터넷이 되므로 `docker compose` 가 이미지를 직접 받는다.)

## 1. 저장소를 받고 기반 서비스 기동

compose 파일을 **저장소에서 바로** 쓰므로 복사가 없고, 서버에서 실행하는 파일이 곧 커밋된 파일이다.

```bash
sudo mkdir -p /opt/platform && sudo chown $USER: /opt/platform
git clone <저장소 주소> /opt/platform/repo
echo "alias platformctl='bash /opt/platform/repo/platform-devdoc/infra/platform/scripts/platformctl.sh'" >> ~/.bashrc
source ~/.bashrc

platformctl init     # 폴더, 비밀 값 파일(platform.env), 서비스별 색 파일 생성 (이미 있으면 건드리지 않음)
#                      platform.env 의 ALLOWED_ORIGINS 에 화면 주소를 채운다 (예: https://lab.도메인). 비어 있으면 서비스가 시작하지 않는다
platformctl up       # DB, Redis, 뒷단 Nginx 기동
platformctl check    # 상태, DB 문자셋(utf8mb4), Redis 응답 확인
```

- `bash` 로 실행하므로 실행 권한 문제가 없다.
- 비밀 값 파일은 저장소 밖(`/opt/platform/config/`)에 있고 권한 600 이다. 값은 화면에 출력되지 않는다. 서버가 망가질 때를 대비해 **안전한 곳에 사본**을 둔다.
- **값은 세 종류로 나눠 둔다.** 비밀 값은 `config/*.env`(서버에만), 공통 설정(경로, 컨테이너 이름)은 `scripts/common.sh`(저장소), 서버마다 다른 값은 `/opt/platform/config/platformctl.conf`(선택, 있으면 공통 설정을 덮어씀)에 둔다.

## 2. 서비스 등록 (PC)

서비스 하나 = 백엔드 모듈(`platform-<이름>`) + 화면 앱(`apps/<이름>`) + 서버 등록. 셋 다 같은 이름과 포트를 쓴다.

```bash
cd my-platform      && tools/new-domain.sh memo --port 10510
cd my-platform-web  && tools/new-app.sh memo --title "메모" --port 10610 --api-port 10510
cd platform-devdoc/infra/platform && tools/new-service.sh memo --api-port 10510   # 웹은 +100 = 10610
```

`new-service.sh` 가 `compose/services/memo.yml` 과 `compose/nginx/conf.d/services/memo.conf` 를 만든다. 커밋하고 push 한다.

서버:

```bash
platformctl update   # 저장소 받기
platformctl init     # 새 서비스의 비밀 값 파일(빈 파일)과 색 파일(blue) 생성
platformctl nginx    # 새 규칙 검사 후 reload
platformctl db memo  # DB 'memo', 계정 'memo_app' 생성 -> MEMO_DB_URL/USERNAME/PASSWORD 를 services/memo.env 에 넣음
```

서비스에 DB 외의 설정이 있으면(`application-example.yml` 의 이름들) `/opt/platform/config/services/<이름>.env` 에 `이름=값` 으로 직접 추가한다. 비밀 값은 화면과 명령 기록에 남지 않게 `read -rsp` 로 입력해서 넣는다.

## 3. 앱 배포 (API, 웹)

둘 다 **blue/green** 이다. 반대 색에 새 버전을 띄우고, 응답을 확인한 뒤 Nginx 가 보는 색을 바꾼다. 실패하면 Nginx 를 바꾸지 않아서 서비스 중인 색은 그대로다. (원리와 주의점: [docs/blue-green.md](../../docs/blue-green.md))

PC 에서 배포 파일을 만든다.

```bash
platform-devdoc/infra/platform/tools/package.sh memo          # api 와 web 둘 다 (api 만: ... memo api)
# -> platform-devdoc/dist/platform-memo.jar, memo-web-<날짜시각>.tar.gz
scp platform-devdoc/dist/* <서버>:/opt/platform/upload/
```

서버:

```bash
platformctl deploy memo /opt/platform/upload/platform-memo.jar [태그]       # .jar 는 API
platformctl deploy memo /opt/platform/upload/memo-web-<날짜시각>.tar.gz     # .tar.gz 는 웹
platformctl status                 # 서비스별 운영 중인 색과 색별 버전
platformctl rollback memo          # 문제가 보이면 직전으로 (웹은 rollback memo web)
```

- 태그를 안 적으면 날짜시각이다. 이미지는 버전 태그와 색 태그(`blue`, `green`)를 같이 갖고, 버전 태그는 이름별로 최근 5개만 남긴다.
- 롤백은 **직전 한 번**만 된다. **DB 변경은 되돌려지지 않는다.**
- 배포와 롤백은 잠금 파일로 동시에 하나만 돈다. 기록은 `/opt/platform/deploy-history.log` 에 쌓인다.
- API 건강 확인은 `/actuator/health` 가 `UP` 인지 본다. DB 에 못 붙으면 `DOWN` 이라 전환하지 않는다.
- 화면 확인: `http://<서버>:10500/memo` (앞단을 연결했으면 `https://lab.도메인/memo`)

## 4. 로그 검색 (ELK)

Elasticsearch, Kibana, Filebeat 를 `compose/docker-compose.elk.yml` 로 따로 올리고 내린다. 화면은 `http://<서버>:10500/kibana/` 이고 내부망에서만 열린다.

```bash
sysctl vm.max_map_count          # 262144 이상이어야 Elasticsearch 가 뜬다
# 작으면: echo 'vm.max_map_count=262144' | sudo tee /etc/sysctl.d/99-elasticsearch.conf && sudo sysctl --system
platformctl elk init             # 데이터 폴더와 /opt/platform/config/elk.env 생성 (처음 한 번)
platformctl elk up               # Elasticsearch -> 계정·보관 기간 설정 -> Kibana -> Filebeat
platformctl elk ps               # 상태와 메모리 사용량
```

- 처음 로그인은 계정 `elastic`, 비밀번호는 `elk.env` 의 `ELASTIC_PASSWORD` 다. `elastic` 은 최고 관리자라서, 로그인한 뒤 **개인 계정을 만들어** 평소에는 그것을 쓴다. (Stack Management > Users)
- 뒷단 Nginx 까지는 `http` 라서 비밀번호가 암호화되지 않고 전달된다. 내부망에서만 쓰고, 다른 곳의 비밀번호를 다시 쓰지 않는다.
- `ELASTIC_PASSWORD` 는 처음 만들 때만 적용된다. 이후에는 파일을 바꿔도 비밀번호가 바뀌지 않는다.
- Kibana 에서 처음 한 번 Data View 를 만든다: Stack Management > Data Views > Create. 이름과 index pattern 은 `platform-logs`, timestamp 는 `@timestamp`.

### 로그 수집 (Filebeat)

뒷단 Nginx 와 서비스(API, 웹)의 Docker 로그를 모아 `platform-logs` 에 저장하고, 30일이 지나면 지운다.

- 수집 대상은 `platform_service` 라벨이 붙은 컨테이너다. DB, Redis, ELK 자신은 모으지 않는다.
- 라벨과 로그 설정은 **컨테이너를 새로 만들 때** 적용된다. Nginx 는 `platformctl up`, 서비스는 `deploy` 때 적용된다.
- 설정 위치: 수집은 `compose/filebeat/filebeat.yml`, 보관 기간·저장 방식·전송 계정 권한은 `compose/elasticsearch/*.json`. 바꾼 뒤에는 `platformctl update` 다음에 `platformctl elk up`.
- 저장 방식(`index-template.json`)의 변경은 **새로 만드는 인덱스부터** 적용된다. 바로 적용하려면 `platformctl elk rollover`.
- Filebeat 는 root 로 실행하고 `/var/lib/docker/containers` 를 읽기 전용으로 연결한다. 이 폴더에는 컨테이너 설정(환경 변수의 비밀번호 포함)도 있으므로, 읽는 경로를 로그 파일로만 둔다.

검색에 쓰는 항목과 예시는 [docs/logging.md](../../docs/logging.md) 에 있다.

## 언제 무엇을 하나

| 바꾼 것 | 서버에서 할 일 |
| --- | --- |
| 앱(API 또는 웹) 새 버전 | `platformctl deploy <서비스> <파일>` 만. `update` 는 필요 없다 |
| 서비스 추가 (`new-service.sh`) | `update` -> `init` -> `nginx` -> `db <서비스>` -> `deploy` |
| 스크립트(`scripts/`) | `platformctl update` |
| `docker-compose.yml` (DB, Redis, Nginx) | `platformctl update` 다음에 `platformctl up` |
| `services/<서비스>.yml` (메모리, 환경변수 등) | `platformctl update` 다음에 그 서비스를 `deploy` (컨테이너를 새로 만들 때 적용) |
| Nginx 규칙(`compose/nginx/conf.d`) | `platformctl update` 다음에 `platformctl nginx` (검사에 실패하면 reload 하지 않는다) |
| Filebeat, 보관 기간, 저장 방식 | `platformctl update` 다음에 `platformctl elk up` (저장 방식은 + `elk rollover`) |
| 서비스 비밀 값(`config/services/*.env`) | 그 서비스를 `deploy` (환경 변수는 컨테이너를 새로 만들 때 읽는다) |
| 배포 후 문제 발견 | `platformctl rollback <서비스>` (웹은 `rollback <서비스> web`) |

## 명령 모음

```
platformctl init | update | up | down | ps | status | check | nginx
platformctl logs db|redis|nginx           platformctl logs <서비스> [api|web]   (운영 중인 색)
platformctl db <서비스>
platformctl deploy <서비스> <jar|tar.gz> [태그]       platformctl rollback <서비스> [api|web]
platformctl elk init | up | rollover | down | ps | logs <elasticsearch|kibana|filebeat>
```

`down` 은 컨테이너만 내리고 `/data/platform` 의 데이터는 지우지 않는다. ELK 가 떠 있으면 `platform-net` 은 사용 중이라 지워지지 않는다. ELK 는 `platformctl elk down` 으로 내린다.

## 진행 예정

- `backup.sh`: DB 덤프, 비밀 값 파일 사본. **복구 리허설**까지 해 봐야 백업이다.
- 앞단 Nginx 연결 (`lab.도메인` -> 10500), 로그인(oauth2-proxy) 연결 후 외부 공개. 연결 전에는 서버의 API 가 모두 401 이다 (`docs/auth.md`)
- CI(GitHub Actions 등)에서 jar 와 웹 압축을 만들면 `tools/package.sh` 를 없앤다
