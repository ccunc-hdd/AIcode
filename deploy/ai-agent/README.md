# AI Agent 部署（LiteLLM + Redis + Claude Code）

本目录为仓库内的部署产物，对应方案文档 `doc/server_ai_agent_deploy_plan.md`。生产环境可将本目录内容拷贝至服务器（如 `/opt/ai-agent`）后部署。

> **注意**：`.env` 中的 `HOST_SOURCE_PATH` 必须指向宿主机上的 **base-ry 源码根目录**，容器内挂载为 `/workspace/base-ry`。

## 联网环境部署

```bash
cd deploy/ai-agent   # 或服务器上的 /opt/ai-agent

# 1. 准备环境变量
cp .env.example .env
# 编辑 .env，填入真实密钥与 HOST_SOURCE_PATH / DB_* 等

# 2. 构建工作容器镜像
docker build -t claude-code-worker:latest ./claude-code

# 3. 启动
docker compose up -d
```

## 本地开发

本地若已用一个**无密码**的 Redis 占着 6380（Java 侧 `agent.redis.password` 默认为空，与 compose 的 `--requirepass` 对不上），可只起另外两个服务：

```bash
docker compose up -d litellm
docker compose up -d --no-deps claude-code   # --no-deps 跳过 compose 内置的 redis 依赖
```

`.env` 中的 `HOST_SOURCE_PATH` 填本机源码路径，`DB_HOST` 填 `host.docker.internal` 走宿主机数据库。

## 离线 / 内网部署

### 联网机器——打包

```bash
cd deploy/ai-agent   # 或 /opt/ai-agent

docker build -t claude-code-worker:latest ./claude-code
docker compose pull litellm redis

docker save \
  ghcr.io/berriai/litellm:main-latest \
  redis:7-alpine \
  claude-code-worker:latest \
  -o ai-agent-images.tar

tar czf ai-agent-offline.tar.gz \
  ai-agent-images.tar \
  docker-compose.yml \
  .env \
  config/ \
  claude-code/Dockerfile
```

将 `ai-agent-offline.tar.gz` 拷贝到内网服务器。

### 内网服务器——部署

```bash
mkdir -p /opt/ai-agent
tar xzf ai-agent-offline.tar.gz -C /opt/ai-agent
cd /opt/ai-agent

docker load -i ai-agent-images.tar
# 按内网实际值修改 .env（IP、密码、HOST_SOURCE_PATH 等）
docker compose up -d
```

## 健康检查

```bash
docker compose ps
curl http://localhost:4000/health/liveliness               # LiteLLM（/health 需带 master key，直连返回 401）
docker exec claude-code-worker claude --version            # Claude Code CLI
# Redis（需与 .env 中 REDIS_PASSWORD 一致）
docker exec redis-agent redis-cli --no-auth-warning -a "$REDIS_PASSWORD" ping
```

端到端验证（会真实调用一次模型）：

```bash
docker exec -w /workspace/base-ry claude-code-worker \
  claude -p "只回复两个字：正常" \
  --output-format stream-json --verbose \
  --max-turns 1 --dangerously-skip-permissions
```

## 已知约束

- **工作容器以 `node` 用户运行**：Claude Code 拒绝 root 身份下的 `--dangerously-skip-permissions`，故 Dockerfile 末尾声明了 `USER node`，`docker exec` 默认即以该用户执行。
- **`ANTHROPIC_BASE_URL` 必须指向 LiteLLM 根路径**：做协议转换的是 `/v1/messages`；`/anthropic/*` 是透传到 `api.anthropic.com` 的 passthrough 端点，填错会得到 `invalid x-api-key`。
- **`-p` 配合 `--output-format stream-json` 必须加 `--verbose`**，否则 CLI 直接报错退出。

## 目录说明

| 路径 | 说明 |
|------|------|
| `docker-compose.yml` | LiteLLM / Redis(6380) / claude-code |
| `config/litellm_config.yaml` | LiteLLM 模型与 `/anthropic` 端点 |
| `.env.example` | 环境变量模板（复制为 `.env`） |
| `claude-code/Dockerfile` | 工作容器镜像构建（仅构建用） |
