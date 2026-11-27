#!/bin/bash
# 플랫폼 서버 스크립트가 함께 쓰는 공통 설정과 도우미 함수.
# 직접 실행하지 않고 다른 스크립트가 읽어 들인다(source):
#   . "$(dirname "${BASH_SOURCE[0]}")/common.sh"
#
# 값은 세 종류로 나눠 둔다 (infra/platform/README.md 참고)
#   비밀 값        -> $PLATFORM_ENV, $SERVICE_ENV_DIR/<서비스>.env  (서버에만 있음, 권한 600, git 에 넣지 않음)
#   공통 설정      -> 이 파일                                       (비밀 아님, git 에 포함)
#   서버별 설정    -> $PLATFORM_LOCAL_CONF                          (서버에만 있는 선택 파일, 이 파일의 값을 덮어씀)
#
# 값이 정해지는 우선순위(높은 것이 이김): platformctl.conf > 환경변수 > 이 파일의 기본값

# --- 저장소 위치 계산 ---------------------------------------------------------
# BASH_SOURCE[0] 은 이 파일 자신의 경로다. 절대경로로 바꿔서 어느 폴더에서 실행해도 맞게 한다.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"                       # .../infra/platform
REPO_DIR="$(git -C "$INFRA_DIR" rev-parse --show-toplevel)"     # git 저장소 최상위 (저장소 밖이면 여기서 실패)
COMPOSE_DIR="$INFRA_DIR/compose"
COMPOSE_FILE="$COMPOSE_DIR/docker-compose.yml"                  # 서버에 복사하지 않고 저장소의 파일을 직접 쓴다
SERVICES_DIR="$COMPOSE_DIR/services"                            # 서비스별 compose 파일 (tools/new-service.sh 가 만듦)

# --- 공통 설정 (${변수:-기본값} : 환경변수가 이미 있으면 그 값, 없으면 기본값) ---
PLATFORM_HOME="${PLATFORM_HOME:-/opt/platform}"                 # 이 도구의 설정과 기록 위치
PLATFORM_DATA="${PLATFORM_DATA:-/data/platform}"                # DB, Redis, 로그 데이터 (가능하면 별도 디스크)
PLATFORM_ENV="${PLATFORM_ENV:-$PLATFORM_HOME/config/platform.env}"           # 공통 비밀 값 (DB root, Redis)
SERVICE_ENV_DIR="${SERVICE_ENV_DIR:-$PLATFORM_HOME/config/services}"         # 서비스별 비밀 값 (<서비스>.env)
PLATFORM_LOCAL_CONF="${PLATFORM_LOCAL_CONF:-$PLATFORM_HOME/config/platformctl.conf}"   # 서버별 설정 (선택)
DEPLOYED_LOG="${DEPLOYED_LOG:-$PLATFORM_HOME/deployed.log}"     # 서버에 반영한 커밋 기록 (update)
DEPLOY_HISTORY="${DEPLOY_HISTORY:-$PLATFORM_HOME/deploy-history.log}"        # 배포와 롤백 기록
NGINX_ACTIVE_DIR="${NGINX_ACTIVE_DIR:-$PLATFORM_HOME/nginx/active}"          # 서비스별 "지금 운영 중인 색" 파일
LOCK_FILE="${LOCK_FILE:-$PLATFORM_HOME/deploy.lock}"            # 배포와 롤백이 동시에 돌지 않게 하는 잠금 파일
KEEP_VERSIONS="${KEEP_VERSIONS:-5}"                             # 이미지 버전 태그를 몇 개까지 남길지

NGINX_CONTAINER="${NGINX_CONTAINER:-platform-nginx}"
DB_CONTAINER="${DB_CONTAINER:-platform-db}"
REDIS_CONTAINER="${REDIS_CONTAINER:-platform-redis}"
DB_DATA_UID="${DB_DATA_UID:-999}"                               # MariaDB 컨테이너 안의 mysql 사용자 번호
REDIS_DATA_UID="${REDIS_DATA_UID:-999}"                         # Redis 컨테이너 안의 redis 사용자 번호

# 로그 검색(ELK). 서비스와 파일을 따로 둔다 (elkctl.sh 가 씀)
ELK_COMPOSE_FILE="$COMPOSE_DIR/docker-compose.elk.yml"
ELK_ENV="${ELK_ENV:-$PLATFORM_HOME/config/elk.env}"             # ELK 비밀 값 파일
ES_DATA_UID="${ES_DATA_UID:-1000}"                              # Elasticsearch 컨테이너 안의 사용자 번호

# --- 서버별 설정 (있을 때만) --------------------------------------------------
# 마지막에 읽으므로 위의 값을 덮어쓴다.
if [ -f "$PLATFORM_LOCAL_CONF" ]; then
  # shellcheck disable=SC1090
  . "$PLATFORM_LOCAL_CONF"
fi

# --- compose -----------------------------------------------------------------
# 기반 파일과 서비스 파일(services/*.yml)을 모두 넘긴다. dc ps 는 docker compose -f ... -f ... ps 와 같다.
# sudo 는 환경변수를 넘기지 않으므로 compose 파일이 쓰는 경로 변수는 env 로 직접 넘긴다.
dc() {
  local files=(-f "$COMPOSE_FILE") f
  for f in "$SERVICES_DIR"/*.yml; do
    [ -e "$f" ] && files+=(-f "$f")
  done
  sudo env PLATFORM_HOME="$PLATFORM_HOME" PLATFORM_DATA="$PLATFORM_DATA" \
    docker compose "${files[@]}" --env-file "$PLATFORM_ENV" "$@"
}

# 환경 파일이 없으면 안내하고 종료 (compose 가 알아보기 힘든 오류를 내기 전에 먼저 막는다)
need_env() {
  if [ ! -f "$PLATFORM_ENV" ]; then
    echo "env file not found: $PLATFORM_ENV  (run: platformctl init)" >&2
    exit 1
  fi
}

# --- 서비스 -------------------------------------------------------------------
# 등록된 서비스 이름을 한 줄에 하나씩 출력한다 (services/<이름>.yml 의 이름)
service_names() {
  local f
  for f in "$SERVICES_DIR"/*.yml; do
    [ -e "$f" ] && basename "$f" .yml
  done
  return 0
}

# 서비스 이름이 올바르고 등록되어 있는지 확인한다.  사용: need_service <이름>
need_service() {
  local name="${1:-}"
  if [[ ! "$name" =~ ^[a-z][a-z0-9]*$ ]]; then
    echo "invalid service name: '$name' (lowercase letters and digits)" >&2
    exit 1
  fi
  if [ ! -f "$SERVICES_DIR/$name.yml" ]; then
    echo "service not found: $SERVICES_DIR/$name.yml  (create it with tools/new-service.sh, then platformctl update)" >&2
    exit 1
  fi
}

# 종류(api 또는 web)를 확인한다.  사용: need_kind <종류>
need_kind() {
  case "${1:-}" in
    api|web) ;;
    *) echo "unknown kind: '${1:-}' (use api or web)" >&2; exit 1 ;;
  esac
}

# 컨테이너 이름.  사용: container_name <서비스> <api|web> <색>   ->  platform-memo-api-blue
container_name() { echo "platform-$1-$2-$3"; }

# 반대 색.  사용: other_color <색>
other_color() {
  if [ "$1" = "blue" ]; then echo "green"; else echo "blue"; fi
}

# --- 배포 잠금 -----------------------------------------------------------------
# 배포와 롤백이 동시에 실행되면 색이 꼬인다. 잠금을 잡지 못하면 바로 종료한다.
# 잠금은 스크립트가 끝나면(정상이든 실패든) 자동으로 풀린다.
take_lock() {
  exec 9>>"$LOCK_FILE"
  if ! flock -n 9; then
    echo "another deploy or rollback is running (lock: $LOCK_FILE)" >&2
    exit 1
  fi
}

# --- blue/green 도우미 (deploy.sh, rollback.sh 가 함께 씀) ----------------------
# 뒷단 Nginx 가 떠 있어야 전환과 건강 확인을 할 수 있다
need_nginx() {
  local running
  running="$(sudo docker inspect -f '{{.State.Running}}' "$NGINX_CONTAINER" 2>/dev/null || true)"
  if [ "$running" != "true" ]; then
    echo "$NGINX_CONTAINER is not running (run: platformctl up)" >&2
    exit 1
  fi
}

# "지금 운영 중인 색" 파일 경로.  사용: active_file <서비스> <api|web>
active_file() { echo "$NGINX_ACTIVE_DIR/$1-$2.conf"; }

# "지금 운영 중인 색" 파일에 들어가는 한 줄.  사용: active_line <서비스> <api|web> <색>
#   예) set $memo_api_upstream platform-memo-api-blue;
active_line() { printf 'set $%s_%s_upstream platform-%s-%s-%s;\n' "$1" "$2" "$1" "$2" "$3"; }

# 지금 운영 중인 색(blue 또는 green)을 출력한다.  사용: current_color <서비스> <api|web>
current_color() {
  local svc="$1" kind="$2" file name
  file="$(active_file "$svc" "$kind")"
  if [ ! -f "$file" ]; then
    echo "active file not found: $file (run: platformctl init)" >&2
    return 1
  fi
  name="$(grep -oE "platform-$svc-$kind-(blue|green)" "$file" | head -1 || true)"
  if [ -z "$name" ]; then
    echo "cannot read current color from $file" >&2
    return 1
  fi
  echo "${name#platform-$svc-$kind-}"   # 앞의 'platform-<서비스>-<종류>-' 를 떼면 색만 남는다
}

# 주소가 응답할 때까지 기다린다. 성공 0, 시간 초과 1.  사용: wait_url <주소> <최대 초> [응답에 있어야 할 글자]
# Nginx 컨테이너 안에서 호출한다 (Nginx 에서 대상까지의 네트워크 경로도 함께 확인됨).
# wget 은 2xx 응답일 때만 성공하므로, 글자를 안 주면 "정상 응답이 오는가"만 본다.
wait_url() {
  local url="$1" timeout="$2" pattern="${3:-}" waited=0 response
  echo "waiting for $url (max ${timeout}s) ..."
  while [ "$waited" -lt "$timeout" ]; do
    if response="$(sudo docker exec "$NGINX_CONTAINER" wget -qO- "$url" 2>/dev/null)"; then
      if [ -z "$pattern" ] || echo "$response" | grep -q "$pattern"; then
        echo "healthy after ${waited}s"
        return 0
      fi
    fi
    sleep 3
    waited=$((waited + 3))
  done
  return 1
}

# 컨테이너가 건강해질 때까지 기다린다.  사용: wait_healthy <서비스> <api|web> <색> [최대 초]
#   api: /actuator/health 가 UP (DB 연결까지 확인된다).   web: 화면 주소(/<서비스>)가 정상 응답.
# 포트는 컨테이너의 라벨(platform_port, services/<서비스>.yml)에서 읽는다.
wait_healthy() {
  local svc="$1" kind="$2" color="$3" timeout="${4:-120}" name port
  name="$(container_name "$svc" "$kind" "$color")"
  port="$(sudo docker inspect -f '{{index .Config.Labels "platform_port"}}' "$name" 2>/dev/null || true)"
  if [ -z "$port" ]; then
    echo "cannot read port label (platform_port) of $name" >&2
    return 1
  fi
  case "$kind" in
    api) wait_url "http://$name:$port/actuator/health" "$timeout" '"status":"UP"' ;;
    web) wait_url "http://$name:$port/$svc" "$timeout" ;;
  esac
}

# 컨테이너가 쓰는 이미지의 버전(deploy.sh 가 붙인 라벨 platform.version)을 출력한다.
# 컨테이너가 없으면 -, 라벨이 없는 이미지는 unknown.   사용: container_version <컨테이너 이름>
container_version() {
  local image version
  if ! image="$(sudo docker inspect -f '{{.Image}}' "$1" 2>/dev/null)"; then
    echo "-"
    return 0
  fi
  version="$(sudo docker image inspect -f '{{index .Config.Labels "platform.version"}}' "$image" 2>/dev/null || true)"
  echo "${version:-unknown}"
}

# Nginx 설정을 검사하고 reload 한다. 검사에 실패하면 1 (reload 하지 않음)
nginx_reload() {
  sudo docker exec "$NGINX_CONTAINER" nginx -t || return 1
  sudo docker exec "$NGINX_CONTAINER" nginx -s reload     # 접속을 끊지 않고 새 설정을 적용
}

# Nginx 가 보는 색을 바꾸고 reload 한다. 실패하면 파일을 원래대로 되돌리고 1 을 돌려준다.
# 사용: switch_nginx <서비스> <api|web> <색>
switch_nginx() {
  local svc="$1" kind="$2" color="$3" file old_content
  file="$(active_file "$svc" "$kind")"
  old_content="$(cat "$file")"
  active_line "$svc" "$kind" "$color" > "$file"
  if ! nginx_reload; then
    printf '%s\n' "$old_content" > "$file"   # 파일과 실제 운영 색이 어긋나지 않게 되돌린다
    return 1
  fi
}

# 오래된 버전 태그 이미지를 지운다. 만든 시각이 최신인 KEEP_VERSIONS 개만 남긴다.
# 사용: prune_old_versions <이미지 이름>   (예: platform-memo-api)
# blue, green 이름표는 대상이 아니다 (실행 중인 컨테이너와 롤백이 쓰는 이름표).
# rmi 는 "이름표 떼기"라서, 같은 이미지를 blue/green 이 가리키고 있으면 이미지 자체는 지워지지 않는다.
prune_old_versions() {
  local repo="$1" old tag
  old="$(sudo docker images "$repo" --format '{{.CreatedAt}}|{{.Tag}}' \
          | sort -r | cut -d'|' -f2 \
          | grep -vE '^(blue|green|<none>)$' \
          | tail -n +"$((KEEP_VERSIONS + 1))" || true)"
  for tag in $old; do
    sudo docker rmi "$repo:$tag" >/dev/null 2>&1 && echo "removed old image: $repo:$tag" || true
  done
}
