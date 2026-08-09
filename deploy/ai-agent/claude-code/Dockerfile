# claude-code/Dockerfile
FROM node:22-bookworm-slim

# 安装 Claude Code CLI
RUN npm install -g @anthropic-ai/claude-code

# 安装数据库客户端（Agent 直连数据库落库 SQL）
# Debian bookworm 无 mysql-client 包，default-mysql-client 提供兼容的 mysql 命令
RUN apt-get update && apt-get install -y --no-install-recommends \
    default-mysql-client \
    curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

# Claude Code 禁止 root 使用 --dangerously-skip-permissions，改用基础镜像自带的 node 用户
USER node
