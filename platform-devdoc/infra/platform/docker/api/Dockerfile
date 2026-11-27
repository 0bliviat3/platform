# 서비스 API 배포용 이미지. scripts/deploy.sh 가 임시 폴더에 jar(app.jar)와 이 파일만 모아서 빌드한다.
# 모든 서비스가 같은 파일을 쓴다. (포트, 설정은 compose 의 환경변수로 받는다)
#
# 원래 Dockerfile 은 앱 저장소에 두는 것이 맞다. (소스와 같이 변하기 때문이다)
# 여기 있는 이유: 서버가 jar 만 받아서 이미지를 만들기 때문. 서버(CI)가 앱 저장소에서 직접 빌드하게 되면 합친다.
FROM eclipse-temurin:21.0.13_9-jre

# 앱이 자기 버전과 색을 알 수 있게 환경변수로 넣는다. (deploy.sh 가 --build-arg 로 넘김)
ARG APP_VERSION=unknown
ARG APP_COLOR=unknown
ENV PLATFORM_APP_VERSION=$APP_VERSION \
	PLATFORM_APP_COLOR=$APP_COLOR

# root 가 아닌 사용자로 실행한다
RUN useradd --system --uid 10001 --no-create-home app
WORKDIR /app
COPY --chown=app:app app.jar app.jar
USER app

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
