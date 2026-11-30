# platform-devdoc (서버·배포·운영 문서)

`my-platform`(백엔드)과 `my-platform-web`(프론트)으로 만든 서비스를 **서버에 올리고 운영하는** 설정과 설명이다.
앱 코드에는 없는 것들: 서버 구성, 무중단 배포, 롤백, 로그 수집과 검색.

```
platform-devdoc/
  infra/               서버 구성과 배포 설정             -> infra/README.md
    platform/          플랫폼 서버 한 대의 구축 순서와 설정  -> infra/platform/README.md
  docs/
    blue-green.md      무중단 배포의 원리와 주의점
    logging.md         로그 항목 설계, 검색 예시, core 의 로그 구현
    auth.md            인증 설계 (게이트웨이 헤더 방식), oauth2-proxy 붙이기
  dist/                tools/package.sh 가 만든 배포 파일 (git 에 넣지 않음)
```

## 세 폴더의 관계

| 폴더 | 내용 | 질문 |
| --- | --- | --- |
| `my-platform`, `my-platform-web` | 앱 코드 | 무엇을 만드나 |
| `platform-devdoc/infra` | 서버 구성과 배포 | 어떻게 띄우나 |
| `platform-devdoc/docs` | 설계 설명 | 왜 그렇게 했나 |

원칙은 **"비밀 값과 서버 상태 말고는 전부 git 에"** 다. 서버가 망가져도 이 저장소와 비밀 값 사본만으로 다시 만들 수 있어야 한다.

## 서비스 하나가 서버에 올라가기까지

```
PC   my-platform      tools/new-domain.sh memo --port 10510             백엔드 모듈
     my-platform-web  tools/new-app.sh memo --title "메모" --port 10610 --api-port 10510
     platform-devdoc  infra/platform/tools/new-service.sh memo --api-port 10510   서버 등록 (compose, Nginx 규칙)
     커밋, push
서버 platformctl update -> init -> nginx -> db memo                     처음 한 번
PC   infra/platform/tools/package.sh memo                               jar, 웹 압축 -> 서버로 복사
서버 platformctl deploy memo <jar>, platformctl deploy memo <tar.gz>     blue/green 배포
     platformctl status | rollback memo | elk up                        확인, 되돌리기, 로그 검색
```

자세한 순서는 [infra/platform/README.md](infra/platform/README.md) 에 있다.

## 원본 프로젝트와 다른 점

이 폴더는 원본 프로젝트의 서버 설정(서비스 하나 전용)을 학습용 템플릿에 맞게 바꾼 것이다.

| 원본 | 여기 |
| --- | --- |
| 서비스 하나 전용 (이름이 스크립트에 고정) | 서비스 이름을 인자로 받는다. `new-service.sh` 로 서비스마다 compose 와 Nginx 규칙을 만든다 |
| API 배포(deploy.sh)와 웹 배포(deploy-web.sh)가 따로 | `deploy.sh` 하나. 파일 종류(.jar / .tar.gz)로 구분한다 |
| 외부 접속이 막힌 서버: `.deb`, 이미지 tar 를 해시로 검증해 반입 | 인터넷이 되는 서버를 가정하고 반입 절차를 뺐다 |
| 웹 빌드는 PowerShell 스크립트 | `tools/package.sh` (bash: Git Bash, Linux 둘 다) |
| Nginx 규칙 파일 하나를 연결 -> 바꾸면 컨테이너 재시작 | 폴더째 연결 -> `platformctl nginx` 로 검사 후 reload (중단 없음) |
| 배포 잠금 없음 | `flock` 으로 배포와 롤백이 동시에 돌지 않게 |
| 서비스마다 자기 로그인과 토큰(JWT) | 앞단 한 곳에서 로그인(oauth2-proxy), 앱은 헤더로 사용자를 받는다 (`docs/auth.md`) |
| Jenkins 컨테이너 | 뺐다 (CI 는 나중에 정한다) |
