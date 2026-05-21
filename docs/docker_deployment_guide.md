# 慧点点微前端与 SSO 架构 Docker & Docker Compose 生产部署指南

本指南专为**不使用面板工具（如 1Panel）**，直接使用原生 **Docker** 与 **Docker Compose** 在纯净 Linux（如 CentOS / Ubuntu）服务器上实施集群部署的场景编写。

该方案将主前端、子前端、主后端、子后端以及共享 Redis 统一编排在同一个 Docker 虚拟子网内，实现零跨域同域路由与进程级别自愈守护。

---

## 1. 宿主机部署目录规范

在宿主机（服务器）上，创建统一的部署根目录 `/opt/huidiandian-deploy/`。完整的存储结构如下：

```text
/opt/huidiandian-deploy/
├── docker-compose.yml             # Docker Compose 多容器编排描述文件
├── nginx/                         # Nginx 静态网关配置目录
│   ├── conf.d/
│   │   └── default.conf           # Nginx 路由与反代配置文件
│   └── html/                      # 前端静态资源解压目录
│       ├── assets/                # 主应用 JS/CSS 静态资源
│       ├── index.html             # 主应用入口 HTML
│       └── sub-crm/               # CRM 子应用静态资源文件夹
│           ├── assets/            # 子应用资源 (包含 remoteEntry.js)
│           └── index.html         # 子应用入口 HTML
├── main-backend/                  # 主应用后端包目录
│   ├── Dockerfile                 # 主后端镜像构建描述文件
│   ├── huidiandian-admin.jar      # 主后端 JAR 包
│   └── application.yml            # 主后端生产配置文件 (连接共享 Redis)
└── crm-backend/                   # CRM 子应用后端包目录
    ├── Dockerfile                 # 子后端镜像构建描述文件
    ├── huidiandian-crm.jar        # 子后端 JAR 包
    └── application.yml            # 子后端生产配置文件 (连接共享 Redis)
```

---

## 2. 后端 Dockerfile 编写规范

主应用后端与子应用后端均基于 **`eclipse-temurin:17-jre-alpine`** 基础镜像构建，以保证镜像体积轻量（约 150MB）且运行环境完全一致。

在 `./main-backend/Dockerfile` 与 `./crm-backend/Dockerfile` 中写入以下内容：

```dockerfile
# 阶段一：使用轻量级 JRE 运行时环境
FROM eclipse-temurin:17-jre-alpine

# 设置工作目录
WORKDIR /app

# 安装时区支持与中文字体 (Alpine 默认是 UTC 时间)
RUN apk add --no-cache tzdata \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone

# 复制 Jar 包与配置文件到容器
COPY *.jar /app/app.jar
COPY application.yml /app/application.yml

# JVM 优化参数配置 (针对微服务小内存占用做了 G1 回收器优化和 UTF-8 强制编码)
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:+UseStringDeduplication -Dfile.encoding=UTF-8"

# 映射端口
EXPOSE 8080

# 运行容器
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
```

---

## 3. Nginx 纯 Docker 网关配置 (`default.conf`)

此文件位于宿主机的 `./nginx/conf.d/default.conf`。它直接利用 Docker 内部的 **DNS 容器名解析服务** 进行网络分发，完全避开了物理 IP 变动带来的不便。

```nginx
# ========================================================
# 慧点点同域子路径 Docker 容器内部 Nginx 整合反代配置
# ========================================================

server {
    listen 80;
    server_name localhost; # 生产环境可替换为具体对外绑定域名

    # 字符编码配置
    charset utf-8;

    # 1. 主应用前端静态文件及 History 路由兜底
    location / {
        root   /usr/share/nginx/html;
        index  index.html index.htm;
        try_files $uri $uri/ /index.html;
    }

    # 2. CRM子应用前端静态文件及 History 路由兜底
    location /sub-crm/ {
        alias  /usr/share/nginx/html/sub-crm/;
        index  index.html index.htm;
        try_files $uri $uri/ /sub-crm/index.html;
    }

    # 3. 主后端服务反代 (代理到主后端容器 main-backend)
    location /prod-api/ {
        # ⚠️ 容器间通信直接写容器服务名：main-backend
        proxy_pass http://main-backend:8080/; 
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # 针对 WebSocket 的支持
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # 4. CRM子系统后端反代 (代理到子后端容器 crm-backend，自动剥离前缀)
    location /prod-api/crm/ {
        # ⚠️ 依据 Nginx 规则，尾部的 "/" 能够保证在转发时自动将前缀 "/prod-api/crm/" 剔除
        proxy_pass http://crm-backend:8080/; 
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}
```

---

## 4. 多容器统一编排描述 (`docker-compose.yml`)

创建宿主机主目录下的 `/opt/huidiandian-deploy/docker-compose.yml`，对 Redis、主后端、子后端、Nginx 网关进行一键组合和限制：

```yaml
version: '3.8'

services:
  # ========================================================
  # 1. 共享 Redis 服务 (用于主/子后端共享登录态 Session)
  # ========================================================
  shared-redis:
    image: redis:7.0-alpine
    container_name: shared-redis
    restart: always
    command: redis-server --requirepass huidiandian123
    ports:
      - "6379:6379"
    networks:
      - hdd-network
    deploy:
      resources:
        limits:
          memory: 512M

  # ========================================================
  # 2. 主系统后端服务 (Spring Boot)
  # ========================================================
  main-backend:
    build:
      context: ./main-backend
      dockerfile: Dockerfile
    container_name: main-backend
    restart: always
    depends_on:
      - shared-redis
    volumes:
      - ./main-backend/logs:/app/logs # 持久化日志到宿主机
    networks:
      - hdd-network
    deploy:
      resources:
        limits:
          memory: 1536M # 资源配额限制，防止内存泄漏冲垮物理机

  # ========================================================
  # 3. CRM 子系统后端服务 (Spring Boot)
  # ========================================================
  crm-backend:
    build:
      context: ./crm-backend
      dockerfile: Dockerfile
    container_name: crm-backend
    restart: always
    depends_on:
      - shared-redis
    volumes:
      - ./crm-backend/logs:/app/logs # 持久化日志到宿主机
    networks:
      - hdd-network
    deploy:
      resources:
        limits:
          memory: 1536M

  # ========================================================
  # 4. 统一 Nginx 网关容器
  # ========================================================
  nginx-gateway:
    image: nginx:1.24-alpine
    container_name: nginx-gateway
    restart: always
    depends_on:
      - main-backend
      - crm-backend
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx/conf.d:/etc/nginx/conf.d:ro            # 挂载代理配置文件
      - ./nginx/html:/usr/share/nginx/html:ro           # 挂载主、子前端静态网页包
      - ./nginx/logs:/var/log/nginx                     # 挂载网关访问日志
    networks:
      - hdd-network
    deploy:
      resources:
        limits:
          memory: 256M

# ========================================================
# 内部桥接子网声明
# ========================================================
networks:
  hdd-network:
    driver: bridge
```

---

## 5. 极速部署实操指令集

在 Linux 服务器端，请依次在终端执行以下指令完成微前端闭环的一键安装部署：

### 步骤一：创建宿主机文件夹与配置文件
```bash
# 1. 创建部署根目录及子应用目录
mkdir -p /opt/huidiandian-deploy/{nginx/conf.d,nginx/html/sub-crm,main-backend,crm-backend}

# 2. 依次将前端打包 dist 文件、后端 JAR 和配置，上传至对应上述的宿主机目录中。
```

### 步骤二：构建后端 Docker 镜像
```bash
# 导航到部署根目录
cd /opt/huidiandian-deploy

# 一键构建两个后端 Jar 的自定义 Docker 镜像
docker compose build
```

### 步骤三：一键拉起整个应用集群
```bash
# 在后台启动所有服务 (-d 为后台运行)
docker compose up -d

# 检查所有容器的运行状态
docker compose ps
```
如果看到 `shared-redis`、`main-backend`、`crm-backend`、`nginx-gateway` 均处于 **Up (running)** 状态，说明部署成功。

### 步骤四：日常维护与日志查看命令
```bash
# 查看所有服务的合并日志输出
docker compose logs -f --tail=100

# 单独查看 CRM 子应用后端的实时日志 (方便调试报错)
docker compose logs -f crm-backend

# 重启某一个特定的容器（比如更新了 CRM 配置文件）
docker compose restart crm-backend

# 优雅关闭并清理整个部署集群
docker compose down
```
