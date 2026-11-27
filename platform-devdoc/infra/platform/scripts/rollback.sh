#!/bin/bash
# 직전 배포로 되돌린다. 보통 platformctl rollback <서비스> [api|web] 으로 실행한다. (종류를 안 적으면 api)
#
# deploy.sh 가 이전 색 컨테이너를 지우지 않고 멈춰만 두므로, 그것을 다시 시작해서 되돌린다.
#   1. 지금 운영 중인 색의 반대 색(= 직전에 쓰던 색)을 다시 시작한다
#   2. 건강해질 때까지 기다린다
#   3. Nginx 가 그 색을 보게 바꾼다
#   4. 지금까지 운영하던(문제가 있던) 색을 멈춘다
# 되돌릴 수 있는 것은 "바로 직전" 한 번뿐이다. (다음 배포가 멈춰 둔 색의 이미지를 덮어쓰므로)
# 롤백을 한 번 더 하면 다시 원래 색으로 돌아온다. (색 뒤집기)
# DB 변경은 되돌려지지 않는다. (docs/blue-green.md 의 "DB 는 한 벌" 참고)
# 실패하면 Nginx 는 바꾸지 않아서 지금 운영 중인 색은 그대로다.
set -euo pipefail

# shellcheck source=common.sh
. "$(dirname "${BASH_SOURCE[0]}")/common.sh"

SERVICE="${1:?usage: rollback.sh <service> [api|web]}"
KIND="${2:-api}"
HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-120}"   # 건강해질 때까지 기다리는 최대 시간(초)

need_env
need_service "$SERVICE"
need_kind "$KIND"
need_nginx
take_lock


# ==============================================================================
# 1. 지금 색과 되돌아갈 색
# ==============================================================================
CURRENT="$(current_color "$SERVICE" "$KIND")"
PREVIOUS="$(other_color "$CURRENT")"
PREVIOUS_NAME="$(container_name "$SERVICE" "$KIND" "$PREVIOUS")"
CURRENT_NAME="$(container_name "$SERVICE" "$KIND" "$CURRENT")"

# 되돌아갈 색 컨테이너가 남아 있어야 한다 (한 번만 배포했으면 없음)
if ! sudo docker inspect "$PREVIOUS_NAME" >/dev/null 2>&1; then
  echo "nothing to roll back to: container $PREVIOUS_NAME does not exist" >&2
  exit 1
fi

echo "service=$SERVICE kind=$KIND current=$CURRENT rollback-to=$PREVIOUS"


# 실패했을 때 쓰는 정리 함수: 되돌아가려던 색만 멈추고 종료한다 (지금 색은 계속 서비스 중)
abort_rollback() {
  echo "rollback failed: stopping $PREVIOUS. $CURRENT keeps serving." >&2
  sudo docker logs --tail 50 "$PREVIOUS_NAME" >&2 || true
  sudo docker stop "$PREVIOUS_NAME" >/dev/null 2>&1 || true
  exit 1
}


# ==============================================================================
# 2. 이전 색 다시 시작과 건강 확인
# ==============================================================================
# 지우고 새로 만드는 게 아니라, 멈춰 있던 컨테이너를 그대로 다시 시작한다 (--force-recreate 없음)
dc up -d --no-deps "$SERVICE-$KIND-$PREVIOUS"

if ! wait_healthy "$SERVICE" "$KIND" "$PREVIOUS" "$HEALTH_TIMEOUT"; then
  abort_rollback
fi


# ==============================================================================
# 3. Nginx 전환
# ==============================================================================
if ! switch_nginx "$SERVICE" "$KIND" "$PREVIOUS"; then
  abort_rollback
fi
echo "switched: $CURRENT -> $PREVIOUS"


# ==============================================================================
# 4. 문제가 있던 색 멈춤, 기록
# ==============================================================================
sudo docker stop "$CURRENT_NAME" >/dev/null 2>&1 || true

echo "$(date -Is) rollback service=$SERVICE kind=$KIND active=$PREVIOUS from=$CURRENT" >> "$DEPLOY_HISTORY"
echo "done. $SERVICE $KIND active=$PREVIOUS ($CURRENT is stopped, not removed)"
