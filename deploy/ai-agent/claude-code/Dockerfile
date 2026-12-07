# claude-code/Dockerfile
FROM node:22-bookworm-slim

# 安装 Claude Code CLI
RUN npm install -g @anthropic-ai/claude-code

# 安装 Python 及依赖、MySQL 客户端（apt 走国内镜像，避免 deb.debian.org 不可达）
RUN sed -i 's/deb.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list.d/debian.sources \
    && sed -i 's/security.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list.d/debian.sources \
    && apt-get update && apt-get install -y --no-install-recommends \
    default-mysql-client \
    python3 \
    python3-pip \
    python3-pymysql \
    python3-requests \
    curl \
    && rm -rf /var/lib/apt/lists/*

# 创建工具目录并放入 ask_user 交互脚本
WORKDIR /opt/tools
COPY ask_user.py /opt/tools/ask_user.py
RUN chmod +x /opt/tools/ask_user.py

# 切换为 node 用户并预置配置，跳过首次使用引导与条款提示
USER node
RUN mkdir -p /home/node/.claude && \
    echo '{"hasCompletedOnboarding": true, "theme": "dark", "telemetry": false}' > /home/node/.claude.json

WORKDIR /workspace/base-ry
