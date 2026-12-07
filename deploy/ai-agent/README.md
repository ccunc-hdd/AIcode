# AI Agent 部署（LiteLLM + 1Panel Redis）

本目录为仓库内的部署产物，对应方案文档 `doc/server_ai_agent_deploy_plan.md`。生产环境可将本目录内容拷贝至服务器（如 `/opt/ai-agent`）后部署。

Compose 只常驻 LiteLLM。Redis 使用 1Panel 自带实例，由 Java 通过 `AGENT_REDIS_*` 直连。Claude Code 工作镜像单独构建，由 Java 为每轮任务通过 `docker run --rm` 创建一次性容器，不通过 Compose 常驻。

## 联网环境部署

```bash
cd deploy/ai-agent   # 或服务器上的 /opt/ai-agent

# 1. 准备环境变量
cp .env.example .env
# 编辑 .env，填入真实密钥、令牌与连接信息；不要提交 .env

# 2. 构建工作容器镜像
docker build -t claude-code-worker:latest ./claude-code

# 3. 确认 1Panel Redis 已启动，并在 .env 填好 AGENT_REDIS_HOST/PORT/PASSWORD
# 4. 启动 LiteLLM 并创建会话命名卷
docker compose up -d
```

## 任务运行模型

每轮任务必须使用：

- 独立宿主机工作区：Java 从 `HOST_SOURCE_PATH` 只读源码模板复制到 `${AGENT_WORKSPACE_ROOT}/{taskId}`，仅将该副本挂载到 `/workspace/base-ry`。
- 一次性容器：以 `docker run --rm --name claude-agent-{taskId}` 启动，任务结束即删除，不共享可写源码。
- 持久会话卷：将 `ai-agent-claude-sessions` 挂载到 `/home/node/.claude`。首轮使用 `--session-id`，续轮新建容器和工作区并使用 `--resume`。
- 环境注入：通过 `--env-file "${AGENT_ENV_FILE}"` 注入模型、数据库和回调配置，并额外注入当前任务的 `AGENT_TASK_ID`。

等价挂载和网络参数如下；完整 CLI 参数由 Java 调度器组装：

```bash
docker run --rm \
  --name "claude-agent-${taskId}" \
  --network ai-agent-net \
  --add-host host.docker.internal:host-gateway \
  --env-file /opt/ai-agent/.env \
  -e "AGENT_TASK_ID=${taskId}" \
  -w /workspace/base-ry \
  -v "/data/ai-agent/workspaces/${taskId}:/workspace/base-ry" \
  -v "ai-agent-claude-sessions:/home/node/.claude" \
  claude-code-worker:latest \
  claude -p "<由前端传入的完整提示词>" --session-id "<UUID>" \
  --output-format stream-json --verbose --dangerously-skip-permissions
```

不要直接把公共源码目录挂入工作容器，也不要用 `docker exec` 驱动一个常驻 Claude Code 容器。

## 密钥与权限前置条件

- `.env.example` 只提供占位符。真实 `.env` 必须仅存在于部署环境，限制文件读取权限，不得提交、打包进镜像或写入日志。
- `LITELLM_MASTER_KEY` 必须与任务容器使用的 `ANTHROPIC_API_KEY`、`ANTHROPIC_AUTH_TOKEN` 一致。
- `AGENT_REDIS_HOST` / `AGENT_REDIS_PORT` / `AGENT_REDIS_PASSWORD` 必须指向 1Panel Redis 实际对外地址与密码。
- `AGENT_INTERNAL_TOKEN` 必须是随机高强度令牌，并与 Java 的 `agent.internal.token` 一致；内部回调接口还必须在网关侧仅允许任务容器网段访问，见下节。
- 数据库账号必须为专用可写账号：按目标库授予读取表结构所需权限，写权限仅收敛到 `sys_lc_page_source`、`sys_lc_data_service`、`sys_lc_component` 等低代码元数据表，不授予 `DROP`、`ALTER`、`GRANT`。
- Java 进程必须可读源码模板、可读写 `AGENT_WORKSPACE_ROOT`，并具备调用 Docker 的权限。工作区应在任务结束后清理。
- 业务权限：执行 `sql/add_agent_task_permission.sql`，并为非 admin 角色勾选 `lowcode:agent:submit`；否则前端提交会返回 403。
- `--dangerously-skip-permissions` 仅允许在上述隔离、最小数据库权限和提示词审计条件全部满足时启用。

## 内部回调接口网段限制（Nginx 强制项）

`/api/agent/internal/**` 只供任务容器内的 `ask_user.py` 调用，是匿名接口，仅靠 `X-Agent-Internal-Token` 鉴权。
网段限制是运维边界，必须在 Nginx 上完成：Java 侧不解析 `X-Forwarded-For` 做 IP 白名单，因为代理头可被伪造。
上线前必须把下面的 location 加入对外站点配置，否则该接口等价于全网可达。

```nginx
# 仅允许 Docker 任务容器网段（ai-agent-net）与本机回环访问内部回调接口
location ^~ /api/agent/internal/ {
    allow 127.0.0.1;
    allow 172.17.0.0/16;   # 按 `docker network inspect ai-agent-net` 的实际 Subnet 调整
    deny  all;

    proxy_pass http://127.0.0.1:8080;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_read_timeout 3900s;
}
```

校验方式：从容器外部直接 `curl` 该路径必须返回 403，从任务容器内调用必须正常返回。

```bash
curl -i -X POST https://<对外域名>/api/agent/internal/ask   # 期望 403
```

## 离线 / 内网部署

### 联网机器——打包

```bash
cd deploy/ai-agent   # 或 /opt/ai-agent

docker build -t claude-code-worker:latest ./claude-code
docker compose pull litellm

docker save \
  ghcr.io/berriai/litellm:main-latest \
  claude-code-worker:latest \
  -o ai-agent-images.tar

tar czf ai-agent-offline.tar.gz \
  ai-agent-images.tar \
  docker-compose.yml \
  .env \
  config/ \
  claude-code/
```

归档中的 `.env` 含真实密钥时必须使用受控加密传输和最小访问权限。

### 内网服务器——部署

```bash
mkdir -p /opt/ai-agent
tar xzf ai-agent-offline.tar.gz -C /opt/ai-agent
cd /opt/ai-agent

docker load -i ai-agent-images.tar
# 按内网实际值修改 .env（地址、密码、令牌等）
docker compose up -d
```

## 健康检查

```bash
docker compose ps
curl http://localhost:4000/health/liveliness               # LiteLLM（/health 需带 master key，直连返回 401）
docker run --rm claude-code-worker:latest claude --version
docker run --rm claude-code-worker:latest python3 -c "import pymysql; print(pymysql.__version__)"
docker run --rm claude-code-worker:latest python3 -c "import requests; print(requests.__version__)"
# Redis（1Panel 实例；密码与 .env 中 AGENT_REDIS_PASSWORD 一致）
redis-cli -h "$AGENT_REDIS_HOST" -p "$AGENT_REDIS_PORT" --no-auth-warning -a "$AGENT_REDIS_PASSWORD" ping
```

模型路由和数据库读写验证会使用真实密钥并访问外部系统，只能在准备好受控测试凭据后执行；未通过前不得上线。

## 已知约束

- **工作容器以 `node` 用户运行**：Claude Code 拒绝 root 身份下的 `--dangerously-skip-permissions`。
- **`ANTHROPIC_BASE_URL` 必须指向 LiteLLM 根路径**：做协议转换的是 `/v1/messages`；`/anthropic/*` 是透传到 `api.anthropic.com` 的 passthrough 端点，填错会得到 `invalid x-api-key`。
- **`-p` 配合 `--output-format stream-json` 必须加 `--verbose`**，否则 CLI 直接报错退出。
- **会话卷需定期清理**：`ai-agent-claude-sessions` 没有内建过期策略，多轮历史会持续累积。建议每天凌晨清理 30 天前缓存：

```bash
(crontab -l 2>/dev/null; echo "0 4 * * * docker run --rm -v ai-agent-claude-sessions:/home/node/.claude claude-code-worker:latest find /home/node/.claude/projects -type f -mtime +30 -delete >/dev/null 2>&1") | crontab -
```

## 目录说明

- `docker-compose.yml`：LiteLLM 与 `claude_sessions` 命名卷（Redis 由 1Panel 提供）。
- `config/litellm_config.yaml`：LiteLLM 官方模型 ID 与代理重试配置。
- `.env.example`：仅含占位符的环境变量模板。
- `claude-code/Dockerfile`：一次性工作容器镜像。
- `claude-code/ask_user.py`：任务容器向 Java 内部接口提问并轮询答案的交互工具。
