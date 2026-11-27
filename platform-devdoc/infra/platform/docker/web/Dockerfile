# 서비스 화면(Next.js) 배포용 이미지. scripts/deploy.sh 가 임시 폴더에 standalone 결과물과 이 파일만 모아서 빌드한다.
# standalone 결과물: tools/package.sh 가 PC 에서 만든 <이름>-web-<태그>.tar.gz 의 내용
#   (next build 가 실행에 필요한 최소 파일만 모은 것. 서버에서 npm install 을 하지 않는다)
FROM node:24.22.3-slim

ARG APP_NAME
ENV NODE_ENV=production

WORKDIR /app
COPY --chown=node:node standalone/ ./
USER node

# 모노레포라서 실행 파일은 apps/<이름>/server.js 에 있다
WORKDIR /app/apps/${APP_NAME}
CMD ["node", "server.js"]
