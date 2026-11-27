# infra

플랫폼 서비스의 **서버 구성과 배포 설정**이다. (앱 코드는 `../my-platform`, `../my-platform-web` 에 있다)
서버를 처음부터 다시 만들 때, 서비스를 추가할 때의 기준이다.

```
infra/
  platform/              플랫폼 서버 (서버 한 대)
    README.md            서버 구축 순서와 배포 방법 (이 순서대로 하면 서버가 만들어진다)
    compose/             docker-compose.yml(기반), docker-compose.elk.yml(로그), services/(서비스별), Nginx 규칙, 환경 파일 예시(이름만)
    scripts/             platformctl.sh(명령 모음), common.sh(공통 설정), deploy.sh, rollback.sh, elkctl.sh
    docker/              배포용 Dockerfile (api, web)
    templates/           새 서비스 등록용 틀
    tools/               PC 에서 실행: new-service.sh(서비스 등록), package.sh(배포 파일 만들기)
```

서버가 늘면 `infra/<서버 이름>/` 을 같은 구조로 추가한다. (예: 운영서버와 개발서버를 나눌 때)

## 이 폴더의 규칙

- 여기에는 **서버에서 컨테이너를 어떻게 띄울지** 정하는 설정을 둔다. 로컬 개발에서만 쓰는 설정은 앱 프로젝트 안에 둔다.
- 앱 이미지의 Dockerfile 은 원래 앱 저장소에 두는 것이 맞다. (소스와 같이 변하기 때문이다)
  지금은 서버가 jar 와 웹 압축 파일만 받아 이미지를 만들기 때문에 `docker/` 에 둔다. CI 가 앱 저장소에서 직접 이미지를 만들게 되면 합친다.
- 비밀 값, 큰 바이너리(jar, 압축 파일, 이미지)는 넣지 않는다. 비밀 값은 서버의 `/opt/platform/config/` 에만 있고, 저장소에는 항목 이름(`*.env.example`)만 둔다.
- 서버 상태(지금 운영 중인 색, 배포 기록)는 git 에 넣지 않는다. 서버의 `/opt/platform/` 에 있다.
- 서버에서 저장소의 파일을 고치지 않는다. 고칠 것은 PC 에서 커밋하고 서버는 `platformctl update` 로 받는다. (`git pull --ff-only` 라서 서버에서 고친 흔적이 있으면 멈춘다)
- 이미지 이름표는 정확한 버전으로 고정한다. (`latest` 금지)
