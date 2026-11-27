#!/bin/bash
# 로그 검색(ELK) 관리 스크립트. 보통은 platformctl elk <명령> 으로 실행한다.
#
# 명령
#   init       데이터 폴더와 환경 파일 생성. 이미 있는 값은 건드리지 않고, 없는 항목만 추가한다
#   up         Elasticsearch -> 계정과 보관 기간 설정 -> Kibana -> Filebeat 순서로 띄운다
#   rollover   새 인덱스를 바로 만든다 (저장 방식(index-template.json)을 바꾼 뒤, 다음 날을 기다리지 않고 적용)
#   down       컨테이너 종료와 삭제 (/data/platform 의 데이터는 남음)
#   ps         컨테이너 상태와 메모리 사용량
#   logs <s>   서비스(elasticsearch, kibana, filebeat)의 로그를 계속 보기
#
# 경로와 이름은 common.sh 에 있다.
set -euo pipefail

# shellcheck source=common.sh
. "$(dirname "${BASH_SOURCE[0]}")/common.sh"

HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-180}"   # Elasticsearch 가 건강해질 때까지 기다리는 최대 시간(초)
ES_CONTAINER="platform-elasticsearch"

usage() {
  cat <<'USAGE'
usage: platformctl elk <command>
  init       create data folders and the env file (existing values are kept, missing keys are added)
  up         start elasticsearch, set accounts and retention, start kibana and filebeat
  rollover   start a new backing index now (applies index template changes)
  down       stop and remove containers (data is kept)
  ps         show container status and memory usage
  logs <s>   follow logs of a service (elasticsearch, kibana or filebeat)
USAGE
}

dc_elk() {
  sudo env PLATFORM_HOME="$PLATFORM_HOME" PLATFORM_DATA="$PLATFORM_DATA" \
    docker compose -f "$ELK_COMPOSE_FILE" --env-file "$ELK_ENV" "$@"
}

need_elk_env() {
  if [ ! -f "$ELK_ENV" ]; then
    echo "env file not found: $ELK_ENV  (run: platformctl elk init)" >&2
    exit 1
  fi
}

# 환경 파일에 항목이 없을 때만 임의의 값을 만들어 추가한다.  사용: add_env_key <이름> <바이트 수>
add_env_key() {
  if ! grep -q "^$1=" "$ELK_ENV"; then
    printf '%s=%s\n' "$1" "$(openssl rand -hex "$2")" >> "$ELK_ENV"
    echo "added (value is not shown): $1"
  fi
}

cmd_init() {
  sudo mkdir -p "$PLATFORM_DATA/elasticsearch" "$PLATFORM_DATA/filebeat" "$(dirname "$ELK_ENV")"
  sudo chown "$ES_DATA_UID:$ES_DATA_UID" "$PLATFORM_DATA/elasticsearch"   # 컨테이너가 이 폴더에 쓸 수 있게
  if [ ! -f "$ELK_ENV" ]; then
    ( umask 077; : > "$ELK_ENV" )   # 소유자만 읽을 수 있는 빈 파일 (umask 는 괄호 안에서만 적용)
    echo "env file created: $ELK_ENV"
  fi
  add_env_key ELASTIC_PASSWORD 16
  add_env_key KIBANA_SYSTEM_PASSWORD 16
  add_env_key FILEBEAT_WRITER_PASSWORD 16
  add_env_key KIBANA_SECURITY_KEY 32
  add_env_key KIBANA_SAVEDOBJECTS_KEY 32
  chmod 600 "$ELK_ENV"
  echo "keep a copy of the values in a safe place."
  ls -l "$ELK_ENV"

  # Elasticsearch 는 이 값이 작으면 시작하지 않는다
  local count
  count="$(sysctl -n vm.max_map_count 2>/dev/null || echo 0)"
  if [ "$count" -lt 262144 ]; then
    echo "warning: vm.max_map_count is $count (needs 262144 or more). see infra/platform/README.md" >&2
  fi
}

# Elasticsearch 의 헬스체크가 healthy 가 될 때까지 기다린다. 성공 0, 시간 초과 1.
wait_elasticsearch() {
  local waited=0 state
  echo "waiting for $ES_CONTAINER (max ${HEALTH_TIMEOUT}s) ..."
  while [ "$waited" -lt "$HEALTH_TIMEOUT" ]; do
    state="$(sudo docker inspect -f '{{.State.Health.Status}}' "$ES_CONTAINER" 2>/dev/null || echo "none")"
    if [ "$state" = "healthy" ]; then
      echo "healthy after ${waited}s"
      return 0
    fi
    sleep 5
    waited=$((waited + 5))
  done
  return 1
}

# kibana_system 은 Elasticsearch 에 원래 있는 계정이고, 비밀번호는 API 로 정해야 한다.
# 작은따옴표 안의 $변수는 컨테이너 안에서 풀린다 (화면과 서버의 명령 기록에 비밀번호가 안 나옴).
# 같은 값을 다시 설정해도 문제가 없어서 up 때마다 실행한다.
set_kibana_password() {
  sudo docker exec "$ES_CONTAINER" sh -c \
    'curl -sf -u "elastic:$ELASTIC_PASSWORD" -H "Content-Type: application/json" -X POST http://localhost:9200/_security/user/kibana_system/_password -d "{\"password\":\"$KIBANA_SYSTEM_PASSWORD\"}"' \
    > /dev/null
}

# Elasticsearch API 를 elastic 계정으로 호출한다.  사용: es_call <방법> <API 경로> [JSON 파일]
es_call() {
  local method="$1" api="$2" file="${3:-}" response
  if [ -n "$file" ]; then
    response="$(sudo docker exec -i "$ES_CONTAINER" sh -c \
      'curl -sS --fail-with-body -u "elastic:$ELASTIC_PASSWORD" -H "Content-Type: application/json" -X "$1" "http://localhost:9200/$2" --data-binary @-' \
      sh "$method" "$api" < "$file")" || { echo "failed: $method $api" >&2; echo "$response" >&2; return 1; }
  else
    response="$(sudo docker exec "$ES_CONTAINER" sh -c \
      'curl -sS --fail-with-body -u "elastic:$ELASTIC_PASSWORD" -X "$1" "http://localhost:9200/$2"' \
      sh "$method" "$api")" || { echo "failed: $method $api" >&2; echo "$response" >&2; return 1; }
  fi
  echo "applied: $method $api"
}

# Filebeat 가 로그를 보낼 때 쓰는 계정. 같은 값으로 다시 실행해도 문제가 없다.
set_filebeat_user() {
  sudo docker exec "$ES_CONTAINER" sh -c \
    'curl -sf -u "elastic:$ELASTIC_PASSWORD" -H "Content-Type: application/json" -X PUT http://localhost:9200/_security/user/platform_filebeat -d "{\"password\":\"$FILEBEAT_WRITER_PASSWORD\",\"roles\":[\"platform_filebeat\"]}"' \
    > /dev/null
}

# 로그 저장 설정: 보관 기간(ILM) -> 저장 방식(인덱스 템플릿) -> 전송 계정의 권한과 계정. 여러 번 실행해도 된다.
setup_log_storage() {
  local dir="$COMPOSE_DIR/elasticsearch"
  es_call PUT "_ilm/policy/platform-logs"        "$dir/ilm-policy.json"     || return 1
  es_call PUT "_index_template/platform-logs"    "$dir/index-template.json" || return 1
  es_call PUT "_security/role/platform_filebeat" "$dir/filebeat-role.json"  || return 1
  set_filebeat_user || { echo "failed to set the platform_filebeat user" >&2; return 1; }
  echo "applied: platform_filebeat user"
}

cmd_up() {
  need_elk_env
  need_nginx   # platform-net 네트워크와 /kibana 경로를 쓰려면 기반 서비스가 먼저 떠 있어야 한다

  dc_elk up -d elasticsearch
  if ! wait_elasticsearch; then
    echo "elasticsearch is not healthy. check: platformctl elk logs elasticsearch" >&2
    exit 1
  fi

  if ! set_kibana_password; then
    echo "failed to set the kibana_system password" >&2
    exit 1
  fi

  if ! setup_log_storage; then   # Filebeat 가 보내기 전에 있어야 한다
    exit 1
  fi

  dc_elk up -d kibana
  # filebeat.yml 은 내용만 바뀌면 compose 가 알아채지 못하므로 항상 새로 만든다. 읽은 위치는 /data/platform/filebeat 에 남는다.
  dc_elk up -d --force-recreate --no-deps filebeat
  dc_elk ps
  echo "kibana takes about a minute to be ready. open: http://<server>:10500/kibana/"
}

# 데이터 스트림의 새 인덱스를 지금 만든다. 바뀐 저장 방식은 새 인덱스부터 적용되기 때문이다.
cmd_rollover() {
  need_elk_env
  es_call POST "platform-logs/_rollover"
}

cmd_down() { need_elk_env; dc_elk down; }

cmd_ps() {
  need_elk_env
  dc_elk ps -a
  sudo docker stats --no-stream --format 'table {{.Name}}\t{{.MemUsage}}\t{{.CPUPerc}}' \
    $(sudo docker ps --filter 'name=platform-elasticsearch' --filter 'name=platform-kibana' --filter 'name=platform-filebeat' -q) 2>/dev/null || true
}

cmd_logs() { need_elk_env; dc_elk logs -f --tail=100 "${1:?service name required (elasticsearch, kibana or filebeat)}"; }

case "${1:-}" in
  init)     cmd_init ;;
  up)       cmd_up ;;
  rollover) cmd_rollover ;;
  down)     cmd_down ;;
  ps)       cmd_ps ;;
  logs)     shift; cmd_logs "$@" ;;
  *)        usage; exit 1 ;;
esac
