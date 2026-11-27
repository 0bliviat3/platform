#!/usr/bin/env bash
# 서버에 올릴 배포 파일을 PC 에서 만든다. (Git Bash 또는 Linux)
# 사용법: tools/package.sh <이름> [api|web|all]   (안 적으면 all)
#
# 결과는 platform-devdoc/dist/ 에 생긴다. (git 에 넣지 않음)
#   api: platform-<이름>.jar               my-platform 에서 ./gradlew :platform-<이름>:bootJar
#   web: <이름>-web-<날짜시각>.tar.gz      my-platform-web 에서 npm run build -w <이름> 후 standalone 결과물을 압축
# 서버로 올린 뒤: platformctl deploy <이름> <파일>
#
# 서버가 직접 빌드할 수 있게 되면(CI 등) 이 스크립트는 없앤다.
set -euo pipefail

TOOLS_DIR="$(cd "$(dirname "$0")" && pwd)"
DEVDOC_DIR="$(cd "$TOOLS_DIR/../../.." && pwd)"          # platform-devdoc
ROOT_DIR="$(cd "$DEVDOC_DIR/.." && pwd)"                 # my-platform, my-platform-web 이 있는 곳
BACKEND_DIR="${BACKEND_DIR:-$ROOT_DIR/my-platform}"
FRONTEND_DIR="${FRONTEND_DIR:-$ROOT_DIR/my-platform-web}"
DIST_DIR="$DEVDOC_DIR/dist"

NAME="${1:-}"
WHAT="${2:-all}"
[[ "$NAME" =~ ^[a-z][a-z0-9]*$ ]] || { sed -n '2,10p' "$0"; exit 1; }
case "$WHAT" in api|web|all) ;; *) echo "api, web, all 중 하나: $WHAT" >&2; exit 1 ;; esac

mkdir -p "$DIST_DIR"

package_api() {
	[[ -d "$BACKEND_DIR/platform-$NAME" ]] || { echo "백엔드 모듈이 없습니다: $BACKEND_DIR/platform-$NAME" >&2; exit 1; }
	echo "== api: :platform-$NAME:bootJar =="
	( cd "$BACKEND_DIR" && ./gradlew ":platform-$NAME:bootJar" )
	cp "$BACKEND_DIR/platform-$NAME/build/libs/platform-$NAME.jar" "$DIST_DIR/"
	echo "-> $DIST_DIR/platform-$NAME.jar"
}

package_web() {
	local app="$FRONTEND_DIR/apps/$NAME" stage out
	[[ -d "$app" ]] || { echo "화면 앱이 없습니다: $app" >&2; exit 1; }
	grep -q 'output: "standalone"' "$app/next.config.ts" \
		|| { echo "next.config.ts 에 output: \"standalone\" 이 없습니다: $app/next.config.ts" >&2; exit 1; }

	echo "== web: npm run build -w $NAME =="
	( cd "$FRONTEND_DIR" && npm run build -w "$NAME" )

	# standalone 에는 서버 실행 파일만 있다. 정적 파일(.next/static, public)은 직접 옆에 넣어 줘야 한다.
	stage="$(mktemp -d)"
	trap 'rm -rf "$stage"' RETURN
	cp -r "$app/.next/standalone/." "$stage/"
	mkdir -p "$stage/apps/$NAME/.next"
	cp -r "$app/.next/static" "$stage/apps/$NAME/.next/static"
	if [[ -d "$app/public" ]]; then
		cp -r "$app/public" "$stage/apps/$NAME/public"
	fi
	[[ -f "$stage/apps/$NAME/server.js" ]] || { echo "standalone 결과에 apps/$NAME/server.js 가 없습니다" >&2; exit 1; }

	out="$DIST_DIR/$NAME-web-$(date +%Y%m%d-%H%M%S).tar.gz"
	tar -czf "$out" -C "$stage" .
	echo "-> $out"
}

case "$WHAT" in
	api) package_api ;;
	web) package_web ;;
	all) package_api; package_web ;;
esac
