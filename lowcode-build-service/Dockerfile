# 独立容器构建（不依赖 huidiandian-ui 容器 / 同机源码）。
# 解包所需 .vue 已 vendored 在 ./components/lowCode（UI 组件变更后执行 npm run sync-components）。
#
#   docker build -t lowcode-build-service .
#   或：docker compose up -d --build
FROM node:20-slim

WORKDIR /app

COPY package*.json ./
RUN npm install --production

COPY . .

RUN test -f components/lowCode/LcList.vue \
  && test -f components/lowCode/createLcListRuntime.js \
  && test -f components/lowCode/createLcFormRuntime.js \
  || (echo "ERROR: missing components/lowCode. Run on monorepo machine: npm run sync-components" && exit 1)

EXPOSE 3000

ENV NODE_ENV=production
ENV PORT=3000
# 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
ENV BUILD_SECRET_TOKEN=CHANGE_ME_BUILD_SERVICE_TOKEN
ENV LOWCODE_COMPONENTS_DIR=/app/components/lowCode

CMD ["node", "server.js"]
