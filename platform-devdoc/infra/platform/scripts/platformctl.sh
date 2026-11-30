#!/bin/bash
# 플랫폼 서버 관리 스크립트. git 으로 받은 저장소 안에서 실행한다:
#   bash infra/platform/scripts/platformctl.sh <명령>
# 평소에는 별칭으로 친다: alias platformctl='bash <클론한 경로>/infra/platform/scripts/platformctl.sh'
#
# 명령
#   init                 폴더, 비밀 값 파일, 서비스별 색 파일 생성 (이미 있는 것은 건드리지 않음)
#   update               git pull(빨리감기만) 후 반영한 커밋을 기록
#   up [compose 서비스]   인자 없이: DB, Redis, Nginx 기동. 이름을 주면 그것만 (예: up memo-api-blue)
#   down                 모든 컨테이너 종료와 삭제 (/data/platform 의 데이터는 남음)
#   ps                   컨테이너 상태 (멈춘 것 포함)
#   status               서비스별 운영 중인 색, 색별 버전과 상태
#   check                상태, DB 문자셋, Redis 응답 확인
#   logs <대상> [api|web] db, redis, nginx 또는 서비스 이름(운영 중인 색)의 로그를 계속 보기
#   nginx                Nginx 규칙 검사 후 reload (규칙을 바꿨거나 서비스를 추가한 뒤)
#   db <서비스>          서비스용 DB 와 계정을 만들고 접속 정보를 서비스 env 파일에 넣는다 (MariaDB)
#   deploy <서비스> <jar|tar.gz> [태그]   blue/green 무중단 배포 (deploy.sh 참고)
#   rollback <서비스> [api|web]          직전 배포로 되돌림 (rollback.sh 참고)
#   elk <명령>           로그 검색(ELK) 관리: init, up, rollover, down, ps, logs (elkctl.sh 참고)
#
# 경로와 이름은 common.sh 에 있다. (환경변수 또는 platformctl.conf 로 덮어쓸 수 있음)
set -euo pipefail   # 명령 실패 시 즉시 종료, 정의되지 않은 변수 사용 시 오류, 파이프 중간 실패도 실패

# shellcheck source=common.sh
. "$(dirname "${BASH_SOURCE[0]}")/common.sh"

usage() {
  cat <<'USAGE'
usage: platformctl <command>
  init                    create folders, secret files and color files (existing files are never touched)
  update                  git pull (fast-forward only) and record the deployed commit
  up [svc...]             start db, redis and nginx, or only the named compose services
  down                    stop and remove all containers (data is kept)
  ps                      show container status (including stopped ones)
  status                  show active color, version and state per service
  check                   show status, db character set, redis ping
  logs <target> [kind]    follow logs: db, redis, nginx, or <service> [api|web] (active color)
  nginx                   test nginx rules and reload
  db <service>            create a database and account for the service (MariaDB)
  deploy <service> <file> [tag]   blue/green deploy (.jar = api, .tar.gz = web)
  rollback <service> [api|web]    switch back to the previous color
  elk <cmd>               manage log search (ELK): init, up, rollover, down, ps, logs
USAGE
}

# 소유자만 읽을 수 있는 빈 파일을 만든다 (이미 있으면 건드리지 않음).  사용: make_secret_file <경로>
make_secret_file() {
  if [ ! -f "$1" ]; then
    ( umask 077; : > "$1" )   # umask 는 괄호 안에서만 적용
    echo "created (owner only): $1"
  fi
}

# 폴더, 비밀 값 파일, 서비스별 색 파일 생성. 여러 번 실행해도 된다. (서비스를 추가한 뒤에도 실행)
cmd_init() {
  local svc kind file
  sudo mkdir -p "$PLATFORM_DATA/db" "$PLATFORM_DATA/redis" \
    "$PLATFORM_HOME/config" "$SERVICE_ENV_DIR" "$NGINX_ACTIVE_DIR"
  sudo chown "$DB_DATA_UID:$DB_DATA_UID" "$PLATFORM_DATA/db"         # DB 컨테이너가 이 폴더에 쓸 수 있게
  sudo chown "$REDIS_DATA_UID:$REDIS_DATA_UID" "$PLATFORM_DATA/redis"
  sudo chown -R "$(id -un)": "$PLATFORM_HOME"                         # 내 계정이 설정과 기록을 만들 수 있게

  # 공통 비밀 값: 없을 때만 임의의 값으로 만든다. 값은 화면에 출력하지 않는다.
  if [ -f "$PLATFORM_ENV" ]; then
    echo "env file already exists: left untouched ($PLATFORM_ENV)"
  else
    (
      umask 077
      printf 'DB_ROOT_PASSWORD=%s\nREDIS_PASSWORD=%s\n' \
        "$(openssl rand -hex 16)" "$(openssl rand -hex 16)" > "$PLATFORM_ENV"
    )
    echo "env file created (values are not shown): $PLATFORM_ENV"
    echo "keep a copy of the values in a safe place now."
  fi
  # 나중에 추가된 항목: 이미 만든 env 파일에도 없으면 더한다. (기존 값은 건드리지 않는다)
  if ! grep -q '^GATEWAY_SECRET=' "$PLATFORM_ENV"; then
    printf 'GATEWAY_SECRET=%s\n' "$(openssl rand -hex 32)" >> "$PLATFORM_ENV"
    echo "GATEWAY_SECRET added to $PLATFORM_ENV (value not shown)"
  fi
  if ! grep -q '^ALLOWED_ORIGINS=' "$PLATFORM_ENV"; then
    printf 'ALLOWED_ORIGINS=\n' >> "$PLATFORM_ENV"
    echo "ALLOWED_ORIGINS added to $PLATFORM_ENV: fill in the screen address (e.g. https://platform.example.com)"
  fi
  chmod 600 "$PLATFORM_ENV"

  # 서비스마다: 비밀 값 파일(빈 파일)과 "지금 운영 중인 색" 파일(blue). 이미 있으면 건드리지 않는다.
  for svc in $(service_names); do
    make_secret_file "$SERVICE_ENV_DIR/$svc.env"
    for kind in api web; do
      file="$(active_file "$svc" "$kind")"
      if [ ! -f "$file" ]; then
        active_line "$svc" "$kind" blue > "$file"
        echo "color file created (blue): $file"
      fi
    done
  done
  ls -l "$PLATFORM_ENV" "$SERVICE_ENV_DIR"
}

# 저장소를 최신으로 받고 어느 커밋을 반영했는지 기록 (재시작은 하지 않음)
cmd_update() {
  git -C "$REPO_DIR" pull --ff-only   # 서버에서 파일을 고쳐 어긋났다면 여기서 멈춘다
  local rev
  rev="$(git -C "$REPO_DIR" rev-parse --short HEAD)"
  echo "$(date -Is) $rev" >> "$DEPLOYED_LOG"
  echo "now at commit $rev (recorded in $DEPLOYED_LOG)"
  echo "note: update does not restart anything. see the README table (what to run after a change)."
}

# 인자가 없으면 profiles 가 없는 서비스(DB, Redis, Nginx)만 올라간다.
# 서비스 컨테이너(profiles 가 있음)는 이름을 줘야 뜬다. 보통은 deploy 가 띄운다.
cmd_up()   { need_env; dc up -d "$@"; dc ps; }
cmd_down() { need_env; dc --profile "*" down; }       # 모든 컨테이너. /data 의 데이터는 그대로
cmd_ps()   { need_env; dc --profile "*" ps -a; }       # -a: 멈춘 컨테이너(쉬고 있는 색)도 보여 준다

cmd_logs() {
  need_env
  local target="${1:?target required (db, redis, nginx or a service name)}" kind="${2:-api}" color
  case "$target" in
    db|redis|nginx) dc logs -f --tail=100 "$target" ;;
    *)
      need_service "$target"
      need_kind "$kind"
      color="$(current_color "$target" "$kind")"
      sudo docker logs -f --tail=100 "$(container_name "$target" "$kind" "$color")"
      ;;
  esac
}

# 서비스별 운영 중인 색, 색별 버전과 상태
# 버전은 컨테이너가 쓰는 이미지에 deploy.sh 가 붙여 둔 라벨(platform.version)에서 읽는다.
cmd_status() {
  need_env
  local svc kind active color name state version mark found=0

  for svc in $(service_names); do
    found=1
    for kind in api web; do
      # 읽기에 실패해도 status 는 계속 진행한다 (|| 뒤가 실행됨)
      active="$(current_color "$svc" "$kind" 2>/dev/null)" || active="unknown"
      echo "$svc $kind (active: $active)"
      for color in blue green; do
        name="$(container_name "$svc" "$kind" "$color")"
        state="$(sudo docker inspect -f '{{.State.Status}}' "$name" 2>/dev/null || echo "none")"
        version="$(container_version "$name")"
        mark=""
        if [ "$color" = "$active" ]; then
          mark="   <- serving"
        fi
        printf '  %-6s : %-8s version=%s%s\n' "$color" "$state" "$version" "$mark"
      done
    done
  done
  if [ "$found" -eq 0 ]; then
    echo "(no services: create one with tools/new-service.sh)"
  fi

  echo "others"
  for name in "$NGINX_CONTAINER" "$DB_CONTAINER" "$REDIS_CONTAINER"; do
    state="$(sudo docker inspect -f '{{.State.Status}}' "$name" 2>/dev/null || echo "none")"
    printf '  %-16s : %s\n' "$name" "$state"
  done
}

# 상태, DB 문자셋, Redis 응답 확인
cmd_check() {
  need_env
  dc ps
  echo "== db character set =="
  # sh -c '...' 가 작은따옴표라서 $MARIADB_ROOT_PASSWORD 는 컨테이너 안에서 풀린다 (화면에 비밀번호가 안 나옴)
  sudo docker exec -i "$DB_CONTAINER" sh -c 'mariadb -uroot -p"$MARIADB_ROOT_PASSWORD"' <<'SQL'
SHOW VARIABLES WHERE Variable_name IN ('character_set_server','collation_server');
SQL
  echo "== redis =="
  sudo docker exec "$REDIS_CONTAINER" sh -c 'REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli ping'
}

# Nginx 규칙 검사 후 reload. 색 파일이 없는 서비스가 있으면 검사가 실패하므로 init 을 먼저 안내한다.
cmd_nginx() {
  local svc kind
  for svc in $(service_names); do
    for kind in api web; do
      if [ ! -f "$(active_file "$svc" "$kind")" ]; then
        echo "color file missing for $svc $kind (run: platformctl init)" >&2
        exit 1
      fi
    done
  done
  if nginx_reload; then
    echo "nginx reloaded"
  else
    echo "nginx rules have errors: not reloaded (the running rules are unchanged)" >&2
    exit 1
  fi
}

# 서비스용 DB 와 계정을 만들고, 접속 정보를 서비스 env 파일에 넣는다. (MariaDB 기준)
# 변수 이름은 my-platform 템플릿(application.yml)의 이름과 같다: <서비스 대문자>_DB_URL, _DB_USERNAME, _DB_PASSWORD
cmd_db() {
  need_env
  local svc="${1:?service name required}" upper user password env_file
  need_service "$svc"
  upper="${svc^^}"
  user="${svc}_app"
  env_file="$SERVICE_ENV_DIR/$svc.env"
  make_secret_file "$env_file"

  if grep -q "^${upper}_DB_PASSWORD=" "$env_file"; then
    echo "${upper}_DB_PASSWORD already exists in $env_file: left untouched"
    return 0
  fi

  password="$(openssl rand -hex 16)"
  # SQL 은 표준 입력으로 넘긴다. (명령 인자로 넘기면 비밀번호가 프로세스 목록에 보인다)
  printf "CREATE DATABASE IF NOT EXISTS \`%s\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '%s'@'%%' IDENTIFIED BY '%s';
GRANT ALL PRIVILEGES ON \`%s\`.* TO '%s'@'%%';
FLUSH PRIVILEGES;
" "$svc" "$user" "$password" "$svc" "$user" \
    | sudo docker exec -i "$DB_CONTAINER" sh -c 'mariadb -uroot -p"$MARIADB_ROOT_PASSWORD"'

  printf '%s_DB_URL=jdbc:mariadb://%s:3306/%s\n%s_DB_USERNAME=%s\n%s_DB_PASSWORD=%s\n' \
    "$upper" "$DB_CONTAINER" "$svc" "$upper" "$user" "$upper" "$password" >> "$env_file"
  echo "database '$svc' and user '$user' ready. values added to $env_file (not shown)"
}

# 첫 번째 인자($1)로 실행할 함수를 고른다
case "${1:-}" in
  init)     cmd_init ;;
  update)   cmd_update ;;
  up)       shift; cmd_up "$@" ;;
  down)     cmd_down ;;
  ps)       cmd_ps ;;
  status)   cmd_status ;;
  check)    cmd_check ;;
  logs)     shift; cmd_logs "$@" ;;
  nginx)    cmd_nginx ;;
  db)       shift; cmd_db "$@" ;;
  deploy)   shift; bash "$SCRIPT_DIR/deploy.sh" "$@" ;;
  rollback) shift; bash "$SCRIPT_DIR/rollback.sh" "$@" ;;
  elk)      shift; bash "$SCRIPT_DIR/elkctl.sh" "$@" ;;
  *)        usage; exit 1 ;;
esac
