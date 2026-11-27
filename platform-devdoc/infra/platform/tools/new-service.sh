#!/usr/bin/env bash
# 서비스 하나를 서버 배포 대상으로 등록한다. (PC 에서 실행하고 커밋한다)
# 사용법: tools/new-service.sh <이름> --api-port <포트> [--web-port <포트>]
#   이름: my-platform 의 서비스(platform-<이름>)와 my-platform-web 의 앱(apps/<이름>)과 같은 이름
#   API 포트: new-domain.sh 의 --port 와 같은 값 (application.yml 의 server.port)
#   웹 포트: new-app.sh 의 --port 와 같은 값. 안 적으면 API 포트 + 100
#   예) tools/new-service.sh memo --api-port 10510            # 웹 10610
#
# 만드는 것 (templates/ 의 틀을 복사해 이름과 포트를 채운다)
#   compose/services/<이름>.yml                API, 웹 컨테이너 (각각 blue/green)
#   compose/nginx/conf.d/services/<이름>.conf  /api/<이름>/, /<이름> 경로 규칙
set -euo pipefail

INFRA_DIR="$(cd "$(dirname "$0")/.." && pwd)"
NAME="${1:-}"
[[ -n "$NAME" ]] || { sed -n '2,7p' "$0"; exit 1; }
shift

API_PORT=""
WEB_PORT=""
while [[ $# -gt 0 ]]; do
	case "$1" in
		--api-port) API_PORT="$2"; shift 2 ;;
		--web-port) WEB_PORT="$2"; shift 2 ;;
		*) echo "알 수 없는 옵션: $1" >&2; exit 1 ;;
	esac
done

[[ "$NAME" =~ ^[a-z][a-z0-9]*$ ]] || { echo "이름은 소문자 영문/숫자만 가능합니다: $NAME" >&2; exit 1; }
# Nginx 가 이미 쓰는 경로와 겹치는 이름은 막는다
case "$NAME" in
	api|kibana|nginx) echo "예약된 이름이라 쓸 수 없습니다: $NAME" >&2; exit 1 ;;
esac
[[ "$API_PORT" =~ ^[0-9]{4,5}$ ]] || { echo "--api-port 가 필요합니다. (4~5자리 숫자)" >&2; exit 1; }
WEB_PORT="${WEB_PORT:-$((API_PORT + 100))}"
[[ "$WEB_PORT" =~ ^[0-9]{4,5}$ ]] || { echo "--web-port 는 4~5자리 숫자여야 합니다: $WEB_PORT" >&2; exit 1; }

COMPOSE_OUT="$INFRA_DIR/compose/services/$NAME.yml"
NGINX_OUT="$INFRA_DIR/compose/nginx/conf.d/services/$NAME.conf"
for f in "$COMPOSE_OUT" "$NGINX_OUT"; do
	[[ ! -e "$f" ]] || { echo "이미 존재합니다: $f" >&2; exit 1; }
done

# 다른 서비스와 포트가 겹치는지 확인한다
if grep -qsE "platform_port: \"($API_PORT|$WEB_PORT)\"" "$INFRA_DIR"/compose/services/*.yml; then
	echo "다른 서비스가 이미 쓰는 포트입니다: $API_PORT 또는 $WEB_PORT" >&2
	exit 1
fi

fill() {
	sed -e "s|__NAME__|$NAME|g" -e "s|__API_PORT__|$API_PORT|g" -e "s|__WEB_PORT__|$WEB_PORT|g" "$1"
}
fill "$INFRA_DIR/templates/service.yml" > "$COMPOSE_OUT"
fill "$INFRA_DIR/templates/nginx-service.conf" > "$NGINX_OUT"

echo "생성 완료: $NAME (API $API_PORT, 웹 $WEB_PORT)"
echo "  $COMPOSE_OUT"
echo "  $NGINX_OUT"
echo "다음: 커밋, push -> 서버에서 platformctl update -> platformctl init -> platformctl nginx -> platformctl db $NAME"
