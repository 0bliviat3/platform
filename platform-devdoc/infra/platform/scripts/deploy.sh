#!/bin/bash
# 서비스 무중단 배포 (blue/green). 보통 platformctl deploy <서비스> <파일> [태그] 로 실행한다.
#
# 파일 종류로 API 인지 웹인지 정한다
#   *.jar             API   (PC: ./gradlew :platform-<서비스>:bootJar, 또는 tools/package.sh)
#   *.tar.gz, *.tgz   웹    (PC: tools/package.sh <서비스> web 이 만든 Next.js standalone 압축)
#
# 하는 일
#   1. 지금 운영 중인 색(blue/green)을 Nginx 의 색 파일에서 읽고, 반대 색을 대상으로 정한다
#   2. 파일로 이미지(platform-<서비스>-<종류>:<태그>, :<대상 색>)를 만든다
#   3. 대상 색 컨테이너를 새 이미지로 띄우고, 건강해질 때까지 기다린다 (이때 사용자는 이전 색을 계속 쓴다)
#   4. 건강하면 Nginx 가 대상 색을 보게 바꾸고 reload (접속이 끊기지 않음)
#   5. 이전 색 컨테이너를 멈춘다 (지우지 않음: 문제 시 rollback.sh 로 되돌릴 수 있게)
# 어느 단계에서든 실패하면 Nginx 는 바꾸지 않아서 운영 중인 색은 그대로다.
set -euo pipefail

# shellcheck source=common.sh
. "$(dirname "${BASH_SOURCE[0]}")/common.sh"


# ==============================================================================
# 입력 확인
# ==============================================================================
SERVICE="${1:?usage: deploy.sh <service> <jar|tar.gz> [tag]}"
ARTIFACT="${2:?usage: deploy.sh <service> <jar|tar.gz> [tag]}"
TAG="${3:-$(date +%Y%m%d-%H%M%S)}"        # 태그를 안 적으면 날짜와 시각 (예: 20261127-153000)

case "$ARTIFACT" in
  *.jar)          KIND="api"; DEFAULT_TIMEOUT=120 ;;
  *.tar.gz|*.tgz) KIND="web"; DEFAULT_TIMEOUT=60 ;;
  *) echo "unknown file type: $ARTIFACT (use .jar for api, .tar.gz for web)" >&2; exit 1 ;;
esac
HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-$DEFAULT_TIMEOUT}"   # 건강해질 때까지 기다리는 최대 시간(초)

if [ ! -f "$ARTIFACT" ]; then
  echo "file not found: $ARTIFACT" >&2
  exit 1
fi

# 태그는 명령과 이미지 이름에 들어가므로 안전한 글자만 받는다
if [[ ! "$TAG" =~ ^[A-Za-z0-9._-]+$ ]]; then
  echo "invalid tag (use letters, digits, . _ -): $TAG" >&2
  exit 1
fi

need_env
need_service "$SERVICE"
need_nginx
take_lock

if [ "$KIND" = "api" ] && [ ! -f "$SERVICE_ENV_DIR/$SERVICE.env" ]; then
  echo "service env file not found: $SERVICE_ENV_DIR/$SERVICE.env  (run: platformctl db $SERVICE, or platformctl init)" >&2
  exit 1
fi

IMAGE="platform-$SERVICE-$KIND"


# ==============================================================================
# 1. 지금 색과 대상 색
# ==============================================================================
CURRENT="$(current_color "$SERVICE" "$KIND")"
TARGET="$(other_color "$CURRENT")"
TARGET_NAME="$(container_name "$SERVICE" "$KIND" "$TARGET")"
CURRENT_NAME="$(container_name "$SERVICE" "$KIND" "$CURRENT")"

echo "service=$SERVICE kind=$KIND current=$CURRENT target=$TARGET tag=$TAG"


# 실패했을 때 쓰는 정리 함수: 대상 색만 멈추고 종료한다 (이전 색은 계속 서비스 중)
abort_target() {
  echo "deploy failed: stopping $TARGET. $CURRENT keeps serving." >&2
  sudo docker logs --tail 50 "$TARGET_NAME" >&2 || true
  sudo docker stop "$TARGET_NAME" >/dev/null 2>&1 || true
  exit 1
}


# ==============================================================================
# 2. 이미지 만들기
# ==============================================================================
# 임시 폴더에 파일과 Dockerfile 만 모아서 빌드한다 (스크립트가 끝나면 폴더는 지워짐)
BUILD_DIR="$(mktemp -d)"
trap 'rm -rf "$BUILD_DIR"' EXIT

if [ "$KIND" = "api" ]; then
  cp "$ARTIFACT" "$BUILD_DIR/app.jar"
else
  mkdir "$BUILD_DIR/standalone"
  tar -xzf "$ARTIFACT" -C "$BUILD_DIR/standalone"
  # 압축 파일이 이 서비스의 것인지 확인한다 (실행 파일이 있어야 함)
  if [ ! -f "$BUILD_DIR/standalone/apps/$SERVICE/server.js" ]; then
    echo "invalid archive: apps/$SERVICE/server.js not found inside $ARTIFACT" >&2
    exit 1
  fi
fi
cp "$INFRA_DIR/docker/$KIND/Dockerfile" "$BUILD_DIR/Dockerfile"

# 이름표를 두 개 붙인다: 이력용 버전 태그, compose 가 쓰는 색 태그
# 라벨(platform.version)은 이미지 안에 버전을 적어 둔다. platformctl status 가 이것을 읽는다.
sudo docker build \
  --label "platform.version=$TAG" \
  --build-arg "APP_VERSION=$TAG" \
  --build-arg "APP_COLOR=$TARGET" \
  --build-arg "APP_NAME=$SERVICE" \
  -t "$IMAGE:$TAG" -t "$IMAGE:$TARGET" \
  "$BUILD_DIR"


# ==============================================================================
# 3. 대상 색 기동과 건강 확인
# ==============================================================================
# --no-deps        : DB 같은 다른 컨테이너는 건드리지 않는다
# --force-recreate : 같은 이름표(:<색>)라도 새 이미지로 컨테이너를 새로 만든다
dc up -d --force-recreate --no-deps "$SERVICE-$KIND-$TARGET"

if ! wait_healthy "$SERVICE" "$KIND" "$TARGET" "$HEALTH_TIMEOUT"; then
  abort_target
fi


# ==============================================================================
# 4. Nginx 전환
# ==============================================================================
if ! switch_nginx "$SERVICE" "$KIND" "$TARGET"; then
  abort_target
fi
echo "switched: $CURRENT -> $TARGET"


# ==============================================================================
# 5. 이전 색 멈춤, 기록
# ==============================================================================
# docker stop 은 앱에 종료 신호를 보내고 stop_grace_period(compose) 만큼 기다린다.
# 그 사이 앱은 처리 중이던 요청을 마친다. (graceful shutdown)
sudo docker stop "$CURRENT_NAME" >/dev/null 2>&1 || true

echo "$(date -Is) deploy service=$SERVICE kind=$KIND tag=$TAG active=$TARGET previous=$CURRENT" >> "$DEPLOY_HISTORY"

# 오래된 버전 태그 정리 (최근 KEEP_VERSIONS 개만 남김, blue/green 은 건드리지 않음)
prune_old_versions "$IMAGE"

echo "done. $SERVICE $KIND active=$TARGET tag=$TAG (previous $CURRENT is stopped, not removed)"
