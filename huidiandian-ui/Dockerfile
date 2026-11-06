# 慧点点平台前端镜像（Vite 多阶段构建 → Nginx 托管）
# ---- 构建阶段 ----
FROM node:20-alpine AS builder

WORKDIR /app

# 使用国内 npm 镜像加速依赖安装
RUN npm config set registry https://registry.npmmirror.com

# 先拷贝依赖描述文件，利用 Docker 层缓存
COPY package.json package-lock.json ./

# 必须安装完整依赖（含 vite 等 devDependencies），不能裁剪
RUN npm ci

# 拷贝源码并构建（.dockerignore 已排除 node_modules/dist）
COPY . .
RUN npm run build

# ---- 运行阶段 ----
FROM nginx:alpine

ENV TZ=Asia/Shanghai

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
