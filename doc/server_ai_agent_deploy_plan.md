# Linux 服务器轻量级 AI Agent 部署方案（多轮对话与交互增强版）

> **定位**：专注于"项目架构扫描"、"SQL/Vue 自动生成落库"与**"多轮连续对话/增量微调修改"**。
> **特点**：无需 Git/Gitea 依赖 / 每任务一次性容器 + 独立工作区 / 页面互斥锁 + 全局并发闸门 / 原生 Session 多轮对话与追问微调 / 显式阶段标记进度 / 前端交互式选择与确认 / **skill 与提示词由前端动态传入** / 变更前快照 + 失败补偿 + 兜底清缓存 / 日志脱敏与回放

---

## 一、 总体架构

```
                        前端 / 低代码平台
           (6阶段进度条 / 实时终端日志 / 交互选择弹窗 / 多轮对话输入框)
                                │ ▲
                     SSE (推流) │ │ HTTP (提交 / 追问继续对话 / 回复选择)
                                ▼ │
                   ┌─────────────────────────┐
                   │  Java 后端 (huidiandian) │
                   │  并发控制 / 状态机 / 交互桥接 │
                   │  会话管理 / 提示词透传    │
                   │  前置快照 / 失败补偿 / 清缓存 │──▶ 业务库 (sys_lc_*)
                   └────────────┬────────────┘
                                │ ProcessBuilder (docker run --rm)
                   ┌────────────▼────────────┐
                   │  一次性任务容器 (Claude Code)│
                   │  ┌─────────────────────┐ │
                   │  │ 独立 /workspace      │ │── Bind Mount ───▶ /data/ai-agent/workspaces/{taskId}
                   │  │ 挂载 /home/node/.claude│├── Volume ───────▶ 会话 Session 历史持久化
                   │  │ Claude Code CLI      │ │
                   │  │ 交互工具 ask_user.py  │ │── HTTP 回调 ───▶ Java 交互中转
                   │  │ 按 skill 自行落库 SQL │ │── 直连业务库 ───▶ sys_lc_page_source 等
                   │  └─────────┬───────────┘ │
                   └────────────┼─────────────┘
                                │ Anthropic API
                   ┌────────────▼────────────┐
                   │  LiteLLM Proxy (4000)   │
                   │  /v1/messages 端点       │
                   │  协议转换 + 统一代理      │
                   └────────────┬────────────┘
                                │ DeepSeek OpenAI 兼容面（或自建模型）
                   ┌────────────▼────────────┐
                   │ deepseek-v4-pro / flash  │
                   └─────────────────────────┘

数据流链：
1. 初始构建流：前端提交 **skill 与完整提示词** ──▶ Java 生成 sessionId (UUID)、复制只读源码模板到任务独立工作区并对页面现状做前置快照 ──▶ `docker run --rm` 启动一次性容器，CLI 首轮执行 (`--session-id`) ──▶ Agent 按 skill 流程自行落库 ──▶ Java 兜底清数据服务缓存并删除任务工作区；失败则先用快照补偿回写。
2. 持续对话流：任务完成后前端处于可输入状态 ──▶ 用户输入追问/微调指令 ("增加姓名列宽度" / "添加导出按钮") ──▶ Java 为本轮创建新的独立工作区，用同一 sessionId 以 `--resume` 启动新的一次性容器 ──▶ CLI 从持久化会话卷继承上下文并增量落库 ──▶ 同上兜底、补偿与工作区清理。
3. 进度与日志：CLI stream-json ──▶ Java 虚拟线程解析 ──▶ SSE (event: log / progress / message) ──▶ 前端步骤条与聊天消息面板。
4. 交互式确认：CLI 遇到分支决策调用 ask_user ──▶ Java 状态置 WAITING ──▶ SSE (event: question) ──▶ 前端弹窗选择 ──▶ 回传唤醒 Agent。
```

**职责分工：**

| 组件 | 核心职责 | 边界约束 |
|------|---------|---------|
| **Java 后端** | 页面互斥锁（Redis）、**存活 CLI 许可**、Session 生命周期与多轮对话路由、**前端提示词透传与审计留痕**、`stream-json` 进度/日志解析脱敏、人机交互状态机桥接、**任务前快照 / 失败补偿回写 / 兜底清数据服务缓存** | 不直接调用大模型底层接口；**不解释也不改写业务提示词** |
| **一次性任务容器** | Claude Code CLI 在任务独立工作区加载源码与 Skill、基于持久化 Session 执行初始生成与多轮增量修改、按所选 skill 的既有流程直连业务库落库（`sys_lc_page_source` / `sys_lc_data_service` 等）、通过 `ask_user.py` 向 Java 提出交互选择 | 容器退出即删除；任务工作区不回写源码模板，数据库是低代码产物的唯一持久化出口 |
| **LiteLLM** | 提供 `/v1/messages` 兼容端点，将 Claude Code 请求协议转换为 DeepSeek / 自建大模型接口 | 不处理业务逻辑 |
| **Agent Redis** | 页面互斥锁、任务/会话状态持久化、交互等待信号量、日志历史与多轮消息记录 | 独立端口（6380），与业务 Redis 物理隔离 |

---

## 二、 核心改进点与功能特性

1. **支持原生 Session 多轮连续对话（Follow-up & Incremental Tweaks）**：
   - 首次生成完成后，前端界面不关闭，直接进入**多轮追问微调模式**。
   - 用户可继续输入：“增加一个查询重置按钮”、“把手机号校验改为国际区号支持”、“将表格第一列设为固定列”；
   - 后端首轮用 `--session-id <UUID>` 建会话、续轮用 `--resume <同一 UUID>` 恢复上一轮对话与修改意图；每轮工作区是新副本，因此续轮按首轮提示词协议先从低代码数据库重读当前页面源码，不依赖上一轮磁盘文件。**两个参数不可互换，详见 5.1**。
2. **可视化进度追踪（Progress Tracking）**：
   - 将 AI 任务抽象为 6 个核心阶段（准备、模型扫描、服务构建、Vue 编写、落库验证、缓存收尾）。
   - 前端提示词模板要求 Agent 在关键节点输出 `[[STAGE:n/6]]`；Java 只解析合法标记并强制阶段单调递增，不再根据普通中文或 SQL 关键词猜测。
3. **前端交互式确认与选择（Interactive Q&A）**：
   - 支持 Agent 在遇到关键决策（如选择目标库、覆盖已有文件、确认字段映射）时通过 `ask_user` 工具挂起。
   - Java 状态机转入 `WAITING_USER_INPUT`，前端通过 SSE 收到 `event: question` 自动弹出单选/多选/确认卡片，用户提交后唤醒 Agent 继续执行。
   - 提示词由前端传入，**`ask_user.py` 的调用说明也须由前端提示词自行声明**（Java 只负责通过 `docker run -e` 注入 `AGENT_TASK_ID`，不再拼接任何业务提示词）。
4. **CLI 调用代替 Web Agent 链**：彻底放弃 OpenHands / OpenClaw 等重量级多层代理，Java 通过 `ProcessBuilder` 直接执行 `docker run --rm`；常驻层只有 LiteLLM 与 Redis，工作容器按任务创建和销毁。
5. **去 Git 化 + 本地 Skill 体系**：每轮从宿主机源码模板复制独立工作区，无缝兼容项目现有的 `.agent/skills/`（如 `suite-development`、`vue-one-click-write`），并发任务互不修改同一份磁盘文件。
6. **健壮的全局并发与防死锁控制**：
   - 页面层：Redis Lua 分布式互斥锁（防止同一页面并发修改）。
   - 全局层：`max-cli-tasks` 存活 CLI 许可（含 `WAITING_USER_INPUT`）；线程池只跑生命周期，不等于并发闸门。
7. **精确进程查杀（Kill 隔离）**：
   - 容器名固定为 `claude-agent-{taskId}`；取消或超时执行 `docker rm -f`，只终止并删除当前任务容器，无需在共享容器内用 `pkill` 猜进程。
8. **变更前快照 + 失败补偿 + 兜底清缓存（替代"原子落盘"）**：
   - **本方案不承诺原子性**。skill 与提示词由前端动态传入，`vue-one-click-write` / `suite-development` / `lowcode-static-to-dynamic` 三个 skill 均把"SQL 自动执行入库"写成了 G4 硬门禁，Agent 必须自己落库，Java 无法在事务里包住它。
   - 因此改为**逻辑补偿**：任务开始前 Java 对 `sys_lc_page_source.vue_source` 与该页面关联的 `sys_lc_data_service` 整行做快照；失败/超时/取消时按快照回写、删除本次新增记录，并清一次数据服务缓存。
   - 落库成功后 Java **兜底清理 `lcDataServiceCode` 缓存**——容器内既没有 `redis-cli` 也没有业务 Redis 地址，skill 里写的清缓存命令在容器中根本执行不了，不兜底就会出现"任务成功但页面数据没变"（详见第六章）。
9. **流式日志脱敏与断线回放**：
   - 对数据库密码、Token、内嵌密码正则脱敏后推向前端；Redis 保留最近历史日志，前端刷新断线自动回放。

---

## 三、 完整 Docker Compose 配置 (`docker-compose.yml`)

```yaml
networks:
  ai-agent-net:
    driver: bridge
    name: ai-agent-net

services:

  # 1. LiteLLM —— LLM 统一代理 + Anthropic ↔ OpenAI 协议转换
  litellm:
    image: ghcr.io/berriai/litellm:main-latest
    container_name: litellm-proxy
    restart: unless-stopped
    ports:
      - "4000:4000"
    environment:
      - DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY}
      - LITELLM_MASTER_KEY=${LITELLM_MASTER_KEY}
    volumes:
      - ./config/litellm_config.yaml:/app/config.yaml:ro
    networks:
      - ai-agent-net
    healthcheck:
      test: ["CMD", "python", "-c", "import urllib.request; urllib.request.urlopen('http://localhost:4000/health/liveliness')"]
      interval: 30s
      timeout: 10s
      retries: 3

  # 2. Redis —— Agent 专用（页面锁 + 状态 + 会话管理，端口 6380）
  redis:
    image: redis:7-alpine
    container_name: redis-agent
    restart: unless-stopped
    ports:
      - "6380:6379"
    command: redis-server --requirepass ${REDIS_PASSWORD} --appendonly yes
    volumes:
      - redis_data:/data
    networks:
      - ai-agent-net
    healthcheck:
      test: ["CMD", "redis-cli", "--no-auth-warning", "-a", "${REDIS_PASSWORD}", "ping"]
      interval: 10s
      timeout: 5s
      retries: 3

volumes:
  redis_data:
  claude_sessions:
    name: ai-agent-claude-sessions
```

> Compose 只维护 LiteLLM、Redis 两个常驻服务和 `claude_sessions` 持久卷。Claude Code 镜像单独构建，Java 每轮用 `docker run --rm --name claude-agent-{taskId}` 加入 `ai-agent-net`；任务独立工作区挂到 `/workspace/base-ry`，会话卷挂到 `/home/node/.claude`。

### 3.1 工作容器 Dockerfile 与交互脚本

```dockerfile
# claude-code/Dockerfile
FROM node:22-bookworm-slim

# 安装 Claude Code CLI
RUN npm install -g @anthropic-ai/claude-code

# 安装 Python 及依赖、MySQL 客户端
RUN apt-get update && apt-get install -y --no-install-recommends \
    default-mysql-client \
    python3 \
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
```

#### 容器内通用交互工具脚本 (`claude-code/ask_user.py`)

```python
#!/usr/bin/env python3
# /opt/tools/ask_user.py
import sys
import os
import json
import time
import argparse
import requests

def parse_options(options_str):
    if not options_str:
        return []
    options_str = options_str.strip()
    # 1. 尝试直接标准 JSON 解析
    try:
        res = json.loads(options_str)
        if isinstance(res, list):
            return res
    except Exception:
        pass

    # 2. 尝试单引号替换为双引号解析
    if options_str.startswith("[") and options_str.endswith("]"):
        try:
            fixed = options_str.replace("'", '"')
            res = json.loads(fixed)
            if isinstance(res, list):
                return res
        except Exception:
            pass
        options_str = options_str[1:-1]

    # 3. 回退为按逗号拆分并剥离两侧引号
    return [opt.strip().strip("'").strip('"') for opt in options_str.split(",") if opt.strip()]

def main():
    parser = argparse.ArgumentParser(description="向前端用户提出确认或选择")
    # taskId 由 Java 侧 docker run -e AGENT_TASK_ID 注入，提示词中无需再传
    parser.add_argument("--task-id", default=os.environ.get("AGENT_TASK_ID", ""), help="任务 ID")
    parser.add_argument("--question", required=True, help="问题内容")
    parser.add_argument("--type", default="select", choices=["select", "multi_select", "confirm", "text"], help="问题类型")
    parser.add_argument("--options", default="[]", help="选项列表 (JSON 格式或逗号分隔)")
    parser.add_argument("--timeout", type=int, default=300, help="等待超时时间(秒)")
    args = parser.parse_args()

    if not args.task_id:
        print("Error: 缺少 AGENT_TASK_ID 环境变量或 --task-id 参数", file=sys.stderr)
        sys.exit(1)

    backend_url = os.environ.get("JAVA_BACKEND_URL", "http://host.docker.internal:8080")
    ask_api = f"{backend_url}/api/agent/internal/ask"
    # 内部接口共享令牌：容器启动时由 compose 注入，缺失即视为配置错误直接失败
    token = os.environ.get("AGENT_INTERNAL_TOKEN", "")
    if not token:
        print("Error: 缺少 AGENT_INTERNAL_TOKEN 环境变量", file=sys.stderr)
        sys.exit(1)
    headers = {"X-Agent-Internal-Token": token}

    payload = {
        "taskId": args.task_id,
        "question": args.question,
        "type": args.type,
        "options": parse_options(args.options),
        "timeoutSeconds": args.timeout
    }

    try:
        resp = requests.post(ask_api, json=payload, headers=headers, timeout=10)
        res_data = resp.json()
        if res_data.get("code") != 200:
            print(f"Error: {res_data.get('msg')}", file=sys.stderr)
            sys.exit(1)

        question_id = res_data["data"]["questionId"]
        poll_api = f"{backend_url}/api/agent/internal/answer/{args.task_id}/{question_id}"

        start_time = time.time()
        while time.time() - start_time < args.timeout:
            ans_resp = requests.get(poll_api, headers=headers, timeout=10).json()
            if ans_resp.get("code") == 200 and ans_resp.get("data") is not None:
                print(json.dumps(ans_resp["data"], ensure_ascii=False))
                sys.exit(0)
            time.sleep(2)

        print("Error: 等待用户输入超时", file=sys.stderr)
        sys.exit(2)
    except Exception as e:
        print(f"交互异常: {str(e)}", file=sys.stderr)
        sys.exit(1)

if __name__ == "__main__":
    main()
```

---

## 四、 配置文件

### 4.1 LiteLLM 配置 (`config/litellm_config.yaml`)

```yaml
model_list:
  # DeepSeek 官方模型 ID（2026-04 起）；legacy deepseek-chat 将于 2026-07-24 退役，勿再回指
  - model_name: deepseek-v4-pro
    litellm_params:
      model: deepseek/deepseek-v4-pro
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

  - model_name: deepseek-v4-flash
    litellm_params:
      model: deepseek/deepseek-v4-flash
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

  # 自建模型示例（通过 LiteLLM 做 OpenAI → Anthropic 协议转换）
  # - model_name: local-qwen
  #   litellm_params:
  #     model: openai/qwen3.5-coder
  #     api_base: http://192.168.1.200:8000/v1
  #     api_key: not-needed
  #     timeout: 600

general_settings:
  master_key: os.environ/LITELLM_MASTER_KEY

router_settings:
  num_retries: 3
  retry_after: 5
  timeout: 600
```

> `/v1/messages` 是 LiteLLM 内建的 Anthropic Messages 入口，不依赖未证实的 `anthropic_endpoint` 开关。`model_name` 必须与 Claude Code 发出的模型字符串一致，这里直接使用 DeepSeek 官方 ID，不再造一层假别名。
>
> 已按官方文档配置：`ANTHROPIC_MODEL` / `ANTHROPIC_DEFAULT_*` / `CLAUDE_CODE_EFFORT_LEVEL`。**本仓库未做运行时验收**的是：Claude Code → LiteLLM → DeepSeek V4 的端到端对话，以及 `EFFORT_LEVEL` 经代理后对 DeepSeek thinking effort（low/high/max）是否真正透传。
### 4.2 环境变量 (`.env`)

```bash
# DeepSeek API 密钥
DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxx

# 内部认证 Token（LiteLLM + Claude Code 共用）
LITELLM_MASTER_KEY=sk-litellm-internal-key

# 以下变量由 docker run --env-file 注入每个一次性任务容器
ANTHROPIC_BASE_URL=http://litellm:4000
ANTHROPIC_API_KEY=sk-litellm-internal-key
ANTHROPIC_AUTH_TOKEN=sk-litellm-internal-key
ANTHROPIC_MODEL=deepseek-v4-flash
ANTHROPIC_DEFAULT_OPUS_MODEL=deepseek-v4-flash
ANTHROPIC_DEFAULT_SONNET_MODEL=deepseek-v4-flash
ANTHROPIC_DEFAULT_HAIKU_MODEL=deepseek-v4-flash
CLAUDE_CODE_SUBAGENT_MODEL=deepseek-v4-flash
# CLI 官方支持；经 LiteLLM 到达 DeepSeek 后是否映射到 thinking effort 需部署自检
CLAUDE_CODE_EFFORT_LEVEL=medium
CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1

# Agent 专用 Redis 密码
REDIS_PASSWORD=your-agent-redis-password

# 宿主机只读源码模板；每轮复制后再交给 Agent
HOST_SOURCE_PATH=/data/projects/base-ry

# 每任务独立工作区根目录（Java 进程必须可读写）
AGENT_WORKSPACE_ROOT=/data/ai-agent/workspaces

# docker run 读取的环境文件绝对路径
AGENT_ENV_FILE=/opt/ai-agent/.env

# Claude Code 任务镜像与网络
AGENT_CLAUDE_IMAGE=claude-code-worker:latest
AGENT_DOCKER_NETWORK=ai-agent-net

# Java 后端地址（供一次性任务容器回调）
JAVA_HOST=host.docker.internal
JAVA_PORT=8080
JAVA_BACKEND_URL=http://host.docker.internal:8080

# 容器内交互脚本回调 Java 内部接口的共享令牌（与 application.yml 的 agent.internal.token 一致）
AGENT_INTERNAL_TOKEN=please-change-me-32bytes-random

# 数据库配置（Agent 按 skill 流程自行落库，需可写账号）
DB_HOST=192.168.1.100
DB_PORT=3306
DB_USER=agent_writer
DB_PASSWORD=your-db-password
DB_NAME=huidiandian_db
```

账号授权示例——**权限收敛到低代码元数据表**，避免提示词失控时波及业务数据表：

```sql
CREATE USER 'agent_writer'@'%' IDENTIFIED BY 'your-db-password';
-- 读：需要扫描物理表结构与字段白名单
GRANT SELECT, SHOW VIEW ON huidiandian_db.* TO 'agent_writer'@'%';
-- 写：只给低代码元数据表，且不给 DROP / ALTER / GRANT
GRANT INSERT, UPDATE, DELETE ON huidiandian_db.sys_lc_page_source TO 'agent_writer'@'%';
GRANT INSERT, UPDATE, DELETE ON huidiandian_db.sys_lc_data_service TO 'agent_writer'@'%';
GRANT INSERT, UPDATE, DELETE ON huidiandian_db.sys_lc_component TO 'agent_writer'@'%';
```

> 子应用是独立物理库（`db_{appKey}`），需按同样方式对每个目标库授权。

### 4.3 Agent Redis 配置类（Java 侧）

```java
package com.huidiandian.ai.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.alibaba.fastjson2.support.spring6.data.redis.FastJson2JsonRedisSerializer;

@Configuration
public class AgentRedisConfig {

    @Value("${agent.redis.host:localhost}")
    private String host;

    @Value("${agent.redis.port:6380}")
    private int port;

    @Value("${agent.redis.password:}")
    private String password;

    @Value("${agent.redis.database:0}")
    private int database;

    @Bean(name = "agentRedisConnectionFactory")
    public LettuceConnectionFactory agentRedisConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(host, port);
        config.setDatabase(database);
        if (password != null && !password.isEmpty()) {
            config.setPassword(RedisPassword.of(password));
        }
        return new LettuceConnectionFactory(config);
    }

    /**
     * 业务读写用（Hash 结构存任务与会话元信息）
     */
    @Bean(name = "agentRedisTemplate")
    public RedisTemplate<String, Object> agentRedisTemplate(
            @Qualifier("agentRedisConnectionFactory") RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        FastJson2JsonRedisSerializer<Object> valueSerializer = new FastJson2JsonRedisSerializer<>(Object.class);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 页面锁 Lua 脚本专用：ARGV 必须是纯字符串。
     * <p>
     * 用 agentRedisTemplate 执行 Lua 会把 ARGV 按 FastJson 序列化成带引号的 JSON，
     * 导致 tonumber(ARGV[2]) 拿到 nil、释放锁时 GET == ARGV[1] 永不相等（锁只能靠 TTL 自然过期）。
     */
    @Bean(name = "agentStringRedisTemplate")
    public StringRedisTemplate agentStringRedisTemplate(
            @Qualifier("agentRedisConnectionFactory") RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }
}
```

### 4.4 `application.yml` Agent 配置

```yaml
agent:
  redis:
    host: ${AGENT_REDIS_HOST:localhost}
    port: ${AGENT_REDIS_PORT:6380}
    password: ${AGENT_REDIS_PASSWORD:}
    database: 0
  internal:
    # 与容器 AGENT_INTERNAL_TOKEN 一致，供 ask_user.py 回调鉴权
    token: ${AGENT_INTERNAL_TOKEN:}
  page-lock:
    # 须 ≥ claude.timeout-seconds + 余量
    ttl-seconds: 3900
  claude:
    image: ${AGENT_CLAUDE_IMAGE:claude-code-worker:latest}
    network: ${AGENT_DOCKER_NETWORK:ai-agent-net}
    env-file: ${AGENT_ENV_FILE:/opt/ai-agent/.env}
    session-volume: ai-agent-claude-sessions
    workdir: /workspace/base-ry
    workspace-root: ${AGENT_WORKSPACE_ROOT:/data/ai-agent/workspaces}
    host-source-path: ${HOST_SOURCE_PATH:/data/projects/base-ry}
    # 全栈套件开发（Vue + Groovy + SQL + 校验 + 验证）远超 15 分钟，按长任务放宽
    timeout-seconds: 3600
    # 11 步流程 + 6 道门禁，50 轮通常在写 Groovy 阶段即耗尽
    max-turns: 200
    # SSE 连接超时须大于任务超时，否则 done 事件发不出去
    sse-timeout-ms: 3900000
  concurrency:
    # 存活 CLI 许可：RUNNING 与 WAITING_USER_INPUT 都占配额（容器未退出就不释放）
    max-cli-tasks: 4
    # 生命周期线程池；可略大于 max-cli-tasks，但真正闸门是 CLI 许可
    max-running-tasks: 8
    queue-capacity: 16
    # 仅监控告警，不用于多开新 CLI
    waiting-alert-minutes: 10
  snapshot:
    # 变更前快照目录（位于宿主机源码目录下，已加入 .gitignore）
    dir: .agent-snapshot
    # 快照保留天数：失败已自动补偿，保留副本仅供人工复核与二次回滚
    retain-days: 3
```

---

## 五、 Java 后端多轮对话与调度实现（符合《阿里巴巴 Java 开发手册》）

### 5.1 会话参数约定：`--session-id` 建会话，`--resume` 续会话

这是多轮方案唯一不能写错的地方。Claude Code 的两个参数**语义不同且不可互换**：

| 场景 | 参数 | 说明 |
|------|------|------|
| 首轮（建会话） | `--session-id <UUID>` | 由 Java 指定 ID，便于把任务、产物、会话三者绑定 |
| 续轮（追问微调） | `--resume <同一 UUID>` | 加载磁盘上的会话历史继续对话 |

约束条件：

1. **必须是标准 UUID**：`UUID.randomUUID().toString()` 原样使用，不能截断、不能加 `sess_` 前缀，否则 CLI 直接报参数非法。
2. **同一 ID 不能二次 `--session-id`**：第二次传会报 `Error: Session ID <uuid> is already in use.`（[claude-code#5524](https://github.com/anthropics/claude-code/issues/5524)），这是最容易踩的坑。
3. **两个参数不能同时传**。
4. **只有真正产生过一轮对话的会话才能 resume**：首轮在模型返回前就失败时磁盘上没有会话文件，`--resume` 会一直报 `No conversation found`。因此 Redis 会话元信息里记 `firstTurnDone` 标记，只有该标记为 `true` 才放行 followup，否则提示用户重新发起任务。
5. **会话历史落在命名卷**：`ai-agent-claude-sessions:/home/node/.claude`，每轮一次性容器销毁后仍可 resume；但该卷无过期策略，需纳入运维清理（见第九章）。

### 5.2 多轮任务调度管理器 (`AgentTaskQueueManager.java`)

```java
package com.huidiandian.ai.service.agent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.service.agent.helper.AgentSnapshotHelper;
import com.huidiandian.ai.service.agent.helper.AgentWorkspaceHelper;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;

/**
 * Agent 任务调度、多轮对话与执行管理器
 *
 * @author huidiandian
 */
@Service
public class AgentTaskQueueManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskQueueManager.class);

    public static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";
    public static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";
    public static final String KEY_SESSION_INFO_PREFIX = "lc:agent:session:info:";
    public static final String KEY_TASK_QUESTION_PREFIX = "lc:agent:task:question:";
    public static final String KEY_TASK_ANSWER_PREFIX = "lc:agent:task:answer:";
    /** 提示词审计留痕 */
    public static final String KEY_TASK_PROMPT_PREFIX = "lc:agent:task:prompt:";

    /** 前端传入提示词的长度上限 */
    private static final int MAX_PROMPT_LENGTH = 20000;

    /** 只接受前端模板约定的显式阶段标记；1、6 由 Java 生命周期控制 */
    private static final Pattern STAGE_PATTERN = Pattern.compile("\\[\\[STAGE:([2-5])/6]]");

    private static final String PAGE_LOCK_ACQUIRE = ""
            + "if redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', tonumber(ARGV[2])) then "
            + "  return 1 else return 0 end";

    private static final String PAGE_LOCK_RELEASE = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "  return redis.call('DEL', KEYS[1]) else return 0 end";

    private final DefaultRedisScript<Long> acquireLockScript = new DefaultRedisScript<>(PAGE_LOCK_ACQUIRE, Long.class);
    private final DefaultRedisScript<Long> releaseLockScript = new DefaultRedisScript<>(PAGE_LOCK_RELEASE, Long.class);

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    /** Lua 脚本专用：ARGV 必须为纯字符串，不能走 JSON 序列化 */
    @Autowired
    @Qualifier("agentStringRedisTemplate")
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private AgentTaskSseManager sseManager;

    @Autowired
    private AgentSnapshotHelper snapshotHelper;

    @Autowired
    private AgentWorkspaceHelper workspaceHelper;

    @Value("${agent.claude.image:claude-code-worker:latest}")
    private String claudeImage;

    @Value("${agent.claude.network:ai-agent-net}")
    private String dockerNetwork;

    @Value("${agent.claude.env-file:/opt/ai-agent/.env}")
    private String envFile;

    @Value("${agent.claude.session-volume:ai-agent-claude-sessions}")
    private String sessionVolume;

    @Value("${agent.claude.workdir:/workspace/base-ry}")
    private String workDir;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    @Value("${agent.page-lock.ttl-seconds:3900}")
    private int pageLockTtlSeconds;

    @Value("${agent.claude.timeout-seconds:3600}")
    private int claudeTimeoutSeconds;

    @Value("${agent.claude.max-turns:200}")
    private int maxTurns;

    /** 全局有界线程池（跑生命周期；真正并发闸门是 cliPermits） */
    private final ThreadPoolExecutor globalExecutor;

    /** taskId -> Process 句柄映射 */
    private final ConcurrentHashMap<String, Process> runningProcesses = new ConcurrentHashMap<>();

    /**
     * 存活 CLI 许可：RUNNING 与 WAITING_USER_INPUT 都占用。
     * 等人回答时容器仍在，释放许可会超卖内存/会话卷/工作区。
     */
    private final Semaphore cliPermits;
    private final Set<String> holdingCliPermit = ConcurrentHashMap.newKeySet();

    /** 每任务阶段与跨文本块的短尾缓冲 */
    private final ConcurrentHashMap<String, Integer> taskStages = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> stageTextTails = new ConcurrentHashMap<>();

    public AgentTaskQueueManager(
            @Value("${agent.concurrency.max-cli-tasks:4}") int maxCliTasks,
            @Value("${agent.concurrency.max-running-tasks:8}") int maxRunningTasks,
            @Value("${agent.concurrency.queue-capacity:16}") int queueCapacity) {
        this.cliPermits = new Semaphore(maxCliTasks, true);
        this.globalExecutor = new ThreadPoolExecutor(
                maxRunningTasks,
                maxRunningTasks,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                new CustomizableThreadFactory("agent-worker-"),
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    /**
     * 1. 发起初始任务（创建会话 Session）
     * <p>
     * 提示词由前端整段传入，本方法不做任何业务语义加工，只负责调度、留痕与页面互斥。
     */
    public Map<String, String> submitTask(AgentTaskSubmitRequest req) {
        validateSubmitParams(req);

        String taskId = UUID.randomUUID().toString().substring(0, 8);
        // Claude Code 要求 session-id 为标准 UUID，禁止截断或加前缀（见 5.1）
        String sessionId = UUID.randomUUID().toString();
        String appKey = normalizeAppKey(req.getAppKey());
        String pageCode = req.getPageCode();
        String lockKey = KEY_PAGE_LOCK_PREFIX + appKey + ":" + pageCode;
        int effectiveLockTtl = Math.max(pageLockTtlSeconds, claudeTimeoutSeconds + 120);

        // 抢占页面锁
        Long acquired = stringRedisTemplate.execute(acquireLockScript, Collections.singletonList(lockKey),
                taskId, String.valueOf(effectiveLockTtl));
        if (acquired == null || acquired != 1L) {
            throw new ServiceException("页面 [" + pageCode + "] 正在被处理中，请稍候！");
        }

        List<String> componentCodes = normalizeComponentCodes(req.getComponentCodes());
        saveSessionMeta(sessionId, appKey, pageCode, req.getSkillCode(), componentCodes);
        recordTaskStatus(taskId, sessionId, appKey, pageCode, req.getSkillCode(), "PENDING", null, null);
        // 提示词全文留痕：前端可传任意指令，出问题后必须能回溯是谁让 Agent 做了什么
        recordPromptAudit(taskId, sessionId, req);
        sseManager.pushProgress(taskId, 1, 6, "任务已排队", 5, "等待工作线程调度...");

        TaskContext ctx = new TaskContext(taskId, sessionId, appKey, pageCode,
                req.getSkillCode(), req.getPrompt(), componentCodes, lockKey, false);
        try {
            globalExecutor.submit(() -> executeTaskLifecycle(ctx));
        } catch (RejectedExecutionException ree) {
            releasePageLock(lockKey, taskId);
            recordTaskStatus(taskId, sessionId, appKey, pageCode, req.getSkillCode(), "FAILED", "系统繁忙，队列已满", 1);
            throw new ServiceException("当前 AI 任务过多，请稍后重试！");
        }

        return Map.of("taskId", taskId, "sessionId", sessionId);
    }

    /**
     * 任务上下文：参数超过 3 个改用对象承载（《阿里巴巴 Java 开发手册》）
     *
     * @param prompt 首轮为前端完整提示词，续轮为用户追问原文，两者都不加工
     */
    private record TaskContext(String taskId, String sessionId, String appKey, String pageCode,
                               String skillCode, String prompt, List<String> componentCodes,
                               String lockKey, boolean followup) {
    }

    /**
     * 2. 多轮继续对话 / 追问微调（复用 Session）
     */
    public String submitFollowup(String sessionId, String followUpMessage) {
        if (StringUtils.isEmpty(sessionId) || StringUtils.isEmpty(followUpMessage)) {
            throw new ServiceException("sessionId 和追问指令不能为空");
        }

        Map<Object, Object> sessionMeta = redisTemplate.opsForHash().entries(KEY_SESSION_INFO_PREFIX + sessionId);
        if (sessionMeta.isEmpty()) {
            throw new ServiceException("会话不存在或已过期，请重新创建任务！");
        }

        // 首轮未产生过对话时磁盘上没有会话文件，--resume 必然失败，此处提前拦截
        if (!Boolean.parseBoolean(String.valueOf(sessionMeta.get("firstTurnDone")))) {
            throw new ServiceException("上一轮任务未成功建立会话，无法继续追问，请重新发起任务！");
        }

        String appKey = (String) sessionMeta.get("appKey");
        String pageCode = (String) sessionMeta.get("pageCode");
        String skillCode = (String) sessionMeta.get("skillCode");
        List<String> componentCodes = JSON.parseArray(
                String.valueOf(sessionMeta.getOrDefault("componentCodes", "[]")), String.class);

        String taskId = UUID.randomUUID().toString().substring(0, 8);
        String lockKey = KEY_PAGE_LOCK_PREFIX + appKey + ":" + pageCode;
        int effectiveLockTtl = Math.max(pageLockTtlSeconds, claudeTimeoutSeconds + 120);

        Long acquired = stringRedisTemplate.execute(acquireLockScript, Collections.singletonList(lockKey),
                taskId, String.valueOf(effectiveLockTtl));
        if (acquired == null || acquired != 1L) {
            throw new ServiceException("当前页面仍在执行中，请等待上一轮完成！");
        }

        recordTaskStatus(taskId, sessionId, appKey, pageCode, skillCode, "RUNNING", null, null);
        sseManager.pushLog(taskId, "[用户追问] " + followUpMessage);

        TaskContext ctx = new TaskContext(taskId, sessionId, appKey, pageCode,
                skillCode, followUpMessage, componentCodes, lockKey, true);
        try {
            globalExecutor.submit(() -> executeTaskLifecycle(ctx));
        } catch (RejectedExecutionException ree) {
            releasePageLock(lockKey, taskId);
            recordTaskStatus(taskId, sessionId, appKey, pageCode, skillCode, "FAILED", "系统繁忙，队列已满", 1);
            throw new ServiceException("AI 任务队列已满，请稍后重试！");
        }

        return taskId;
    }

    private void executeTaskLifecycle(TaskContext ctx) {
        String taskId = ctx.taskId();
        String finalStatus = "FAILED";
        String errorMsg = null;
        boolean snapshotTaken = false;
        try {
            cliPermits.acquire();
            holdingCliPermit.add(taskId);

            // 排队阶段若已被取消，直接退出释放资源，不启动容器
            boolean cancelRequested = Boolean.parseBoolean(String.valueOf(
                    redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "cancelRequested")));
            if (cancelRequested) {
                finalStatus = "CANCELLED";
                recordTaskStatus(taskId, ctx.sessionId(), ctx.appKey(), ctx.pageCode(), ctx.skillCode(), "CANCELLED", "任务在排队阶段已被取消", 0);
                return;
            }

            recordTaskStatus(taskId, ctx.sessionId(), ctx.appKey(), ctx.pageCode(), ctx.skillCode(), "RUNNING", null, null);

            // 源码目录只作为模板；每轮复制独立工作区，容器退出后删除，不回写公共文件
            workspaceHelper.prepare(taskId);

            // Agent 会按 skill 流程自行落库，执行前先对页面现状做快照，失败时才有东西可回写
            sseManager.pushProgress(taskId, 1, 6, "变更前快照", 10, "正在快照页面源码与关联数据服务...");
            snapshotHelper.capture(ctx.appKey(), ctx.pageCode(), ctx.componentCodes(), taskId);
            snapshotTaken = true;

            executeClaudeProcess(ctx);

            // 容器内没有 redis-cli 与业务 Redis 地址，skill 写的清缓存命令执行不了，此处兜底
            sseManager.pushProgress(taskId, 6, 6, "缓存清理与收尾", 95, "正在清理数据服务缓存...");
            snapshotHelper.evictPageDataServiceCache(ctx.appKey(), ctx.pageCode());

            recordTaskStatus(taskId, ctx.sessionId(), ctx.appKey(), ctx.pageCode(), ctx.skillCode(), "SUCCESS", null, 0);
            sseManager.pushProgress(taskId, 6, 6, "任务已完成", 100,
                    ctx.followup() ? "微调修改已生效！" : "页面生成与落库完成！");
            finalStatus = "SUCCESS";
        } catch (Exception e) {
            log.error("AI 任务执行失败: taskId={}, sessionId={}, pageCode={}", taskId, ctx.sessionId(), ctx.pageCode(), e);
            errorMsg = e.getMessage() != null ? e.getMessage() : "未知异常";
            if (snapshotTaken) {
                // 补偿回写：撤销 Agent 已提交的落库改动，并清一次缓存
                snapshotHelper.restore(ctx.appKey(), ctx.pageCode(), ctx.componentCodes(), taskId);
            }
            boolean cancelRequested = Boolean.parseBoolean(String.valueOf(
                    redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "cancelRequested")));
            finalStatus = cancelRequested ? "CANCELLED"
                    : (e instanceof TimeoutException ? "TIMEOUT" : "FAILED");
            recordTaskStatus(taskId, ctx.sessionId(), ctx.appKey(), ctx.pageCode(),
                    ctx.skillCode(), finalStatus, errorMsg, -1);
        } finally {
            runningProcesses.remove(taskId);
            taskStages.remove(taskId);
            stageTextTails.remove(taskId);
            releaseExecutionSlot(taskId);
            try {
                workspaceHelper.cleanup(taskId);
            } catch (Exception e) {
                log.warn("清理任务工作区失败: taskId={}", taskId, e);
            }
            releasePageLock(ctx.lockKey(), taskId);
            sseManager.complete(taskId, finalStatus, errorMsg);
        }
    }

    private void executeClaudeProcess(TaskContext ctx) throws Exception {
        String taskId = ctx.taskId();
        String sessionId = ctx.sessionId();

        String taskContainer = taskContainerName(taskId);
        Path taskWorkspace = Path.of(workspaceRoot, taskId);
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm",
                "--name", taskContainer,
                "--network", dockerNetwork,
                "--add-host", "host.docker.internal:host-gateway",
                "--env-file", envFile,
                "-e", "AGENT_TASK_ID=" + taskId,
                "-w", workDir,
                "-v", taskWorkspace + ":" + workDir,
                "-v", sessionVolume + ":/home/node/.claude",
                claudeImage,
                "claude", "-p", ctx.prompt()));
        // 首轮建会话用 --session-id，续轮必须换成 --resume，两者不可互换也不可同传（见 5.1）
        command.addAll(ctx.followup()
                ? List.of("--resume", sessionId)
                : List.of("--session-id", sessionId));
        command.addAll(List.of(
                "--output-format", "stream-json", "--verbose",
                "--max-turns", String.valueOf(maxTurns),
                "--dangerously-skip-permissions"));

        log.info("执行 Claude CLI [followup={}]: taskId={}, sessionId={}", ctx.followup(), taskId, sessionId);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        runningProcesses.put(taskId, process);

        Thread logThread = Thread.ofVirtual().start(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    processStreamLine(taskId, line);
                }
            } catch (Exception e) {
                log.warn("读取输出流结束: taskId={}", taskId);
            }
        });

        boolean finished = process.waitFor(claudeTimeoutSeconds, TimeUnit.SECONDS);
        logThread.join(5000);

        if (!finished) {
            killTaskContainer(taskId, process);
            throw new TimeoutException("执行超时 (" + claudeTimeoutSeconds + "s)，已终止");
        }

        int exitCode = process.exitValue();
        log.info("Claude 进程退出: taskId={}, exitCode={}", taskId, exitCode);
        if (exitCode != 0) {
            throw new RuntimeException("Claude Code 异常退出 (exitCode=" + exitCode + ")");
        }
    }

    /** 精确终止并删除当前任务的一次性容器。 */
    public void killTaskContainer(String taskId, Process process) {
        try {
            ProcessBuilder pb = new ProcessBuilder("docker", "rm", "-f", taskContainerName(taskId));
            pb.start().waitFor(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("终止任务容器异常: taskId={}", taskId, e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private String taskContainerName(String taskId) {
        return "claude-agent-" + taskId;
    }

    /**
     * 手动取消：支持排队中与运行中任务。
     * 先置取消标记，若进程存活则精确杀容器，收尾统一由 executeTaskLifecycle 的 finally 完成。
     */
    public void cancelTask(String taskId) {
        redisTemplate.opsForHash().put(KEY_TASK_STATUS_PREFIX + taskId, "cancelRequested", "true");
        sseManager.pushLog(taskId, "[系统] 已收到取消请求，正在终止任务...");
        Process process = runningProcesses.get(taskId);
        if (process != null) {
            killTaskContainer(taskId, process);
        }
    }

    /**
     * 容器销毁钩子：服务重启或停止时清理所有存活任务容器，杜绝孤儿容器
     */
    @PreDestroy
    public void destroy() {
        log.info("AgentTaskQueueManager 正在关闭，清理存活任务容器...");
        for (Map.Entry<String, Process> entry : runningProcesses.entrySet()) {
            killTaskContainer(entry.getKey(), entry.getValue());
        }
        globalExecutor.shutdownNow();
    }

    private void processStreamLine(String taskId, String jsonLine) {
        try {
            JSONObject obj = JSONObject.parseObject(jsonLine);
            String type = obj.getString("type");
            if (type == null) {
                return;
            }

            switch (type) {
                // tool_use / tool_result 不是顶层事件，而是 assistant/user 消息 content 里的 block 类型
                case "assistant" -> handleMessageBlocks(taskId, obj, true);
                case "user" -> handleMessageBlocks(taskId, obj, false);
                case "result" -> {
                    // 收到 result 说明会话已在磁盘落地，之后才允许 --resume 续聊（见 5.1）
                    markFirstTurnDone(obj.getString("session_id"));
                    if (obj.getBooleanValue("is_error")) {
                        sseManager.pushLog(taskId, "[错误] " + maskSensitive(obj.getString("result")));
                    }
                }
                case "error" -> sseManager.pushLog(taskId, "[错误] " + obj.getString("error"));
                default -> {
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void handleMessageBlocks(String taskId, JSONObject obj, boolean parseStage) {
        JSONObject message = obj.getJSONObject("message");
        if (message == null) {
            return;
        }
        JSONArray content = message.getJSONArray("content");
        if (content == null || content.isEmpty()) {
            return;
        }
        for (int i = 0; i < content.size(); i++) {
            JSONObject block = content.getJSONObject(i);
            if (block == null) {
                continue;
            }
            String blockType = block.getString("type");
            if ("text".equals(blockType)) {
                String text = block.getString("text");
                if (StringUtils.isNotEmpty(text)) {
                    // 只认 assistant 文本中的阶段标记，避免用户追问粘贴 [[STAGE:...]] 误推进度
                    String visibleText = parseStage ? parseStageProgress(taskId, text) : text;
                    if (StringUtils.isNotEmpty(visibleText)) {
                        sseManager.pushLog(taskId, (parseStage ? "[AI] " : "[用户] ") + maskSensitive(visibleText));
                    }
                }
            } else if ("tool_use".equals(blockType)) {
                sseManager.pushLog(taskId, "[工具] 调用: " + block.getString("name"));
            } else if ("tool_result".equals(blockType)) {
                sseManager.pushLog(taskId, "[工具] 执行完毕"
                        + (block.getBooleanValue("is_error") ? "（失败）" : ""));
            }
        }
    }

    private void markFirstTurnDone(String sessionId) {
        if (StringUtils.isEmpty(sessionId)) {
            return;
        }
        redisTemplate.opsForHash().put(KEY_SESSION_INFO_PREFIX + sessionId, "firstTurnDone", "true");
    }

    /**
     * 只认 [[STAGE:n/6]]，并强制单调递增。保留短尾以兼容标记跨 text block 的情况。
     * 阶段标记只是 UI 信号，不参与成功判定或安全决策。
     */
    private synchronized String parseStageProgress(String taskId, String text) {
        String combined = stageTextTails.getOrDefault(taskId, "") + text;
        Matcher matcher = STAGE_PATTERN.matcher(combined);
        int acceptedStage = taskStages.getOrDefault(taskId, 1);
        while (matcher.find()) {
            acceptedStage = Math.max(acceptedStage, Integer.parseInt(matcher.group(1)));
        }
        int previousStage = taskStages.getOrDefault(taskId, 1);
        if (acceptedStage > previousStage) {
            taskStages.put(taskId, acceptedStage);
            pushStageProgress(taskId, acceptedStage);
        }
        stageTextTails.put(taskId, combined.substring(Math.max(0, combined.length() - 32)));
        return STAGE_PATTERN.matcher(text).replaceAll("").trim();
    }

    private void pushStageProgress(String taskId, int stage) {
        switch (stage) {
            case 2 -> sseManager.pushProgress(taskId, 2, 6, "数据模型扫描", 30,
                    "正在获取物理表结构与白名单...");
            case 3 -> sseManager.pushProgress(taskId, 3, 6, "构建数据服务", 50,
                    "正在生成数据服务配置与查询 SQL...");
            case 4 -> sseManager.pushProgress(taskId, 4, 6, "编写 Vue 视图", 70,
                    "正在生成 Element Plus 页面结构与交互...");
            case 5 -> sseManager.pushProgress(taskId, 5, 6, "落库与验证", 85,
                    "正在执行 SQL 并验证接口返回...");
            default -> {
            }
        }
    }

    public String maskSensitive(String text) {
        if (text == null) {
            return null;
        }
        return text.replaceAll("(?i)(password|pwd|token|secret|key)[=:\\s]+['\"]?([^'\"\\s]+)['\"]?", "$1=******")
                   .replaceAll("mysql\\s+-p\\S+", "mysql -p******");
    }

    private void saveSessionMeta(String sessionId, String appKey, String pageCode, String skillCode,
                                 List<String> componentCodes) {
        String key = KEY_SESSION_INFO_PREFIX + sessionId;
        Map<String, String> meta = Map.of(
                "sessionId", sessionId,
                "appKey", appKey,
                "pageCode", pageCode,
                "skillCode", skillCode,
                "componentCodes", JSON.toJSONString(componentCodes),
                "firstTurnDone", "false",
                "createdAt", Instant.now().toString()
        );
        redisTemplate.opsForHash().putAll(key, meta);
        redisTemplate.expire(key, Duration.ofDays(7));
    }

    /**
     * 提示词审计留痕：前端可传任意指令且容器带 --dangerously-skip-permissions，
     * 必须留下"谁、用哪个 skill、下了什么指令"的完整记录，否则事故无法定责与复盘。
     */
    private void recordPromptAudit(String taskId, String sessionId, AgentTaskSubmitRequest req) {
        String key = KEY_TASK_PROMPT_PREFIX + taskId;
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("sessionId", sessionId);
        fields.put("skillCode", req.getSkillCode());
        fields.put("pageCode", req.getPageCode());
        fields.put("componentCodes", JSON.toJSONString(normalizeComponentCodes(req.getComponentCodes())));
        fields.put("prompt", req.getPrompt());
        String operator = currentOperator();
        fields.put("operator", operator);
        fields.put("createdAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, Duration.ofDays(7));
        log.info("Agent 任务提示词留痕: taskId={}, operator={}, skillCode={}, promptLength={}",
                taskId, operator, req.getSkillCode(), req.getPrompt().length());
    }

    private String currentOperator() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "unknown";
        }
    }

    private void recordTaskStatus(String taskId, String sessionId, String appKey, String pageCode,
                                  String skillCode, String status, String errorMsg, Integer exitCode) {
        String key = KEY_TASK_STATUS_PREFIX + taskId;
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("sessionId", sessionId);
        fields.put("appKey", appKey);
        fields.put("pageCode", pageCode);
        fields.put("skillCode", skillCode);
        fields.put("status", status);
        if (errorMsg != null) {
            fields.put("errorMessage", errorMsg.length() > 500 ? errorMsg.substring(0, 500) : errorMsg);
        }
        if (exitCode != null) {
            fields.put("exitCode", String.valueOf(exitCode));
        }
        fields.put("updatedAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, Duration.ofHours(24));
    }

    /**
     * 交互等待只改状态标签，不释放存活 CLI 许可。
     * mid-tool 长轮询期间容器仍在，让出许可会超卖并发。
     */
    public void markWaiting(String taskId) {
        if (!holdingCliPermit.contains(taskId)) {
            throw new ServiceException("任务不在可交互的运行状态");
        }
    }

    private void releaseExecutionSlot(String taskId) {
        if (holdingCliPermit.remove(taskId)) {
            cliPermits.release();
        }
    }

    private void releasePageLock(String lockKey, String lockToken) {
        try {
            stringRedisTemplate.execute(releaseLockScript, Collections.singletonList(lockKey), lockToken);
        } catch (Exception e) {
            log.warn("释放页面锁失败: key={}", lockKey, e);
        }
    }

    /**
     * 提示词由前端传入，此处只做长度与页面标识校验，不校验内容语义。
     * <p>
     * prompt 以 ProcessBuilder 参数形式传给 CLI（不经 shell），无需担心命令注入；
     * 但过长的提示词会拖垮上下文与 token 成本，因此设上限。
     */
    private void validateSubmitParams(AgentTaskSubmitRequest req) {
        String pageCode = req.getPageCode();
        if (StringUtils.isEmpty(pageCode) || !pageCode.matches("[A-Za-z0-9_-]+")) {
            throw new ServiceException("pageCode 参数非法；接口只接受单个页面编码");
        }
        if (StringUtils.isEmpty(req.getSkillCode())) {
            throw new ServiceException("skillCode 不能为空");
        }
        if (StringUtils.isEmpty(req.getPrompt())) {
            throw new ServiceException("提示词不能为空");
        }
        if (req.getPrompt().length() > MAX_PROMPT_LENGTH) {
            throw new ServiceException("提示词长度超过上限 " + MAX_PROMPT_LENGTH + " 字符");
        }
        List<String> componentCodes = normalizeComponentCodes(req.getComponentCodes());
        if (componentCodes.size() > 50
                || componentCodes.stream().anyMatch(code -> !code.matches("[A-Za-z][A-Za-z0-9_-]{0,127}"))) {
            throw new ServiceException("componentCodes 参数非法或超过 50 个");
        }
        if ("suite-development".equals(req.getSkillCode()) && componentCodes.isEmpty()) {
            throw new ServiceException("suite-development 必须预声明 componentCodes，禁止无补偿范围执行");
        }
    }

    private boolean isStale(Object updatedAt, Duration threshold) {
        if (updatedAt == null) {
            return false;
        }
        try {
            Instant instant = Instant.parse(String.valueOf(updatedAt));
            return Duration.between(instant, Instant.now()).compareTo(threshold) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String normalizeAppKey(String appKey) {
        return (appKey == null || appKey.isEmpty() || "master".equals(appKey)) ? "main" : appKey;
    }

    private List<String> normalizeComponentCodes(List<String> componentCodes) {
        if (componentCodes == null) {
            return List.of();
        }
        return componentCodes.stream()
                .filter(StringUtils::isNotEmpty)
                .map(String::trim)
                .distinct()
                .toList();
    }

    // 僵尸任务定时清理见 8.3
}
```

#### 5.2.1 每任务独立工作区 (`AgentWorkspaceHelper.java`)

源码目录只作为**只读模板**。每轮任务先复制到 `${AGENT_WORKSPACE_ROOT}/{taskId}`，容器仅挂载该副本；成功产物必须按 skill 约定写入低代码元数据表，任务结束后副本统一删除。这样既不依赖 Git，也不会让并发任务改写同一个 `pageList.md` 或同目录组件。

```java
package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;

/**
 * 一次性任务工作区管理器。
 *
 * @author huidiandian
 */
@Component
public class AgentWorkspaceHelper {

    /** 排除与 Agent 编码生成无关的重型构建/缓存目录，大幅降低工作区复制耗时与磁盘 I/O */
    private static final Set<String> EXCLUDED_DIRS = Set.of(
            ".git",
            ".agent-snapshot",
            "node_modules",
            "target",        // Java 编译产物目录（体积巨大，严禁复制）
            "dist",          // 前端构建产物
            ".idea",         // IDE 配置
            ".vscode",
            ".settings",
            ".scratch",      // 临时草稿
            "logs"           // 运行日志
    );

    @Value("${agent.claude.host-source-path:/data/projects/base-ry}")
    private String sourcePath;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    public void prepare(String taskId) {
        validateTaskId(taskId);
        Path source = Path.of(sourcePath).toAbsolutePath().normalize();
        Path target = taskPath(taskId);
        try {
            cleanup(taskId);
            Files.createDirectories(target);
            Files.walkFileTree(source, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    Path relative = source.relativize(dir);
                    if (!relative.toString().isEmpty()
                            && EXCLUDED_DIRS.contains(relative.getFileName().toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    Path targetDir = target.resolve(relative);
                    Files.createDirectories(targetDir);
                    grantContainerWrite(targetDir);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Path targetFile = target.resolve(source.relativize(file));
                    Files.copy(file, targetFile,
                            StandardCopyOption.REPLACE_EXISTING);
                    grantContainerWrite(targetFile);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            try {
                cleanup(taskId);
            } catch (Exception ignored) {
                // 保留原始复制失败原因
            }
            throw new ServiceException("创建任务独立工作区失败: " + e.getMessage());
        }
    }

    public void cleanup(String taskId) {
        validateTaskId(taskId);
        Path target = taskPath(taskId);
        if (!Files.exists(target)) {
            return;
        }
        try {
            Files.walkFileTree(target, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new ServiceException("清理任务工作区失败: " + e.getMessage());
        }
    }

    private Path taskPath(String taskId) {
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path target = root.resolve(taskId).normalize();
        if (!target.startsWith(root)) {
            throw new ServiceException("任务工作区路径越界");
        }
        return target;
    }

    /**
     * 镜像默认以 node(1000) 运行，而 Java 服务 UID 未必相同。
     * 工作区是任务私有且结束即删，因此仅对该副本开放容器写权限，源码模板权限不变。
     */
    private void grantContainerWrite(Path path) throws IOException {
        try {
            Set<PosixFilePermission> permissions = EnumSet.copyOf(Files.getPosixFilePermissions(path));
            permissions.add(PosixFilePermission.OTHERS_WRITE);
            if (Files.isDirectory(path)) {
                permissions.add(PosixFilePermission.OTHERS_EXECUTE);
            }
            Files.setPosixFilePermissions(path, permissions);
        } catch (UnsupportedOperationException ignored) {
            // Linux 部署环境支持 POSIX 权限；本地非 POSIX 文件系统仅用于文档示例调试
        }
    }

    private void validateTaskId(String taskId) {
        if (taskId == null || !taskId.matches("[0-9a-f]{8}")) {
            throw new ServiceException("taskId 参数非法");
        }
    }
}
```

> 若项目很大，生产环境可把逐文件复制替换为同文件系统的 reflink 快照（如 `cp -a --reflink=auto`），但安全边界不变：容器只能写任务副本，不能写源码模板。`node_modules` 不复制；如 skill 确需构建前端，应把依赖放进镜像或使用只读依赖缓存卷。

---

### 5.3 SSE 管理器扩展 (`AgentTaskSseManager.java`)

项目里已有 `AgentTaskSseManager`，但只支持 `log` 事件与"纯字符串"的 `done`。多轮方案还需要 `progress` / `question` 两类事件，且 `done` 要带失败原因。改造要点只有两处：

1. **缓冲从"日志行"升级为"事件"**：原来只缓冲日志字符串，刷新页面后进度条与待答问题会丢；改为缓冲 `(事件名, JSON 数据)`，订阅时按序回放。
2. **`complete` 增加 `errorMessage`**，`done` 事件体改为 JSON（前端 `JSON.parse(e.data)` 读 `status` / `errorMessage`）。

```java
package com.huidiandian.ai.service.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;

/**
 * Agent 任务 SSE Emitter 管理器（支持 log / progress / question / done 四类事件）。
 * <p>
 * 通过内存事件缓冲解决「任务已开始推送、前端尚未订阅」的竞态：订阅时回放缓冲，
 * 若任务已结束则立即补发 done。
 *
 * @author huidiandian
 */
@Component
public class AgentTaskSseManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskSseManager.class);

    /** 单任务最大缓冲事件数，防止异常长输出撑爆堆内存 */
    private static final int MAX_BUFFER_EVENTS = 2000;

    /** 任务结束后无人订阅时，缓冲保留时长 */
    private static final long ORPHAN_BUFFER_TTL_MINUTES = 10L;

    /** taskId → SseEmitter */
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /** taskId → 已产生但可能尚未送达前端的事件 */
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEvent>> eventBuffers = new ConcurrentHashMap<>();

    /** taskId → 终态事件体，供晚到的订阅者补发 done */
    private final ConcurrentHashMap<String, String> completedPayload = new ConcurrentHashMap<>();

    /** SSE 连接超时须大于任务超时，否则 done 事件发不出去 */
    @Value("${agent.claude.sse-timeout-ms:3900000}")
    private long sseTimeoutMs;

    private record SseEvent(String name, String data) {
    }

    public SseEmitter createEmitter(String taskId) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        SseEmitter previous = emitters.put(taskId, emitter);
        if (previous != null) {
            try {
                previous.complete();
            } catch (Exception ignored) {
                // 旧连接可能已关闭
            }
        }
        emitter.onCompletion(() -> emitters.remove(taskId, emitter));
        emitter.onTimeout(() -> emitters.remove(taskId, emitter));
        emitter.onError(e -> emitters.remove(taskId, emitter));

        List<SseEvent> buffered = eventBuffers.getOrDefault(taskId, new CopyOnWriteArrayList<>());
        for (SseEvent event : new ArrayList<>(buffered)) {
            try {
                emitter.send(SseEmitter.event().name(event.name()).data(event.data()));
            } catch (Exception e) {
                log.warn("SSE 回放事件失败: taskId={}", taskId);
                emitters.remove(taskId, emitter);
                return emitter;
            }
        }

        String donePayload = completedPayload.get(taskId);
        if (donePayload != null) {
            try {
                emitter.send(SseEmitter.event().name("done").data(donePayload));
                emitter.complete();
            } catch (Exception ignored) {
                // 客户端已断开时忽略
            } finally {
                emitters.remove(taskId, emitter);
                cleanupBuffers(taskId);
            }
        }
        return emitter;
    }

    public void pushLog(String taskId, String logLine) {
        push(taskId, new SseEvent("log", logLine));
    }

    /**
     * 推送阶段进度
     */
    public void pushProgress(String taskId, int currentStage, int totalStage,
                             String stageName, int progressPercent, String detail) {
        String data = JSON.toJSONString(Map.of(
                "currentStage", currentStage,
                "totalStage", totalStage,
                "stageName", stageName,
                "progressPercent", progressPercent,
                "detail", detail));
        push(taskId, new SseEvent("progress", data));
    }

    /**
     * 推送人机交互问题，前端据此弹出选择卡片
     */
    public void pushQuestion(String taskId, String questionId, String question,
                             String type, List<Object> options, int timeoutSeconds) {
        String data = JSON.toJSONString(Map.of(
                "questionId", questionId,
                "question", question,
                "type", type == null ? "select" : type,
                "options", options == null ? List.of() : options,
                "timeoutSeconds", timeoutSeconds));
        push(taskId, new SseEvent("question", data));
    }

    /**
     * 任务结束：发送 done（含失败原因）并关闭连接
     */
    public void complete(String taskId, String finalStatus, String errorMessage) {
        Map<String, String> payload = new HashMap<>();
        payload.put("status", finalStatus);
        if (errorMessage != null) {
            payload.put("errorMessage", errorMessage);
        }
        String data = JSON.toJSONString(payload);
        completedPayload.put(taskId, data);

        SseEmitter emitter = emitters.remove(taskId);
        if (emitter == null) {
            // 前端尚未订阅：保留缓冲供晚到订阅，超时后清理防泄漏
            CompletableFuture.delayedExecutor(ORPHAN_BUFFER_TTL_MINUTES, TimeUnit.MINUTES)
                    .execute(() -> {
                        if (!emitters.containsKey(taskId)) {
                            cleanupBuffers(taskId);
                        }
                    });
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("done").data(data));
            emitter.complete();
        } catch (Exception ignored) {
            // 客户端已断开时忽略
        } finally {
            cleanupBuffers(taskId);
        }
    }

    /**
     * 丢弃未被订阅消费的缓冲（僵尸任务清理时调用，防止堆内存泄漏）
     */
    public void discard(String taskId) {
        emitters.remove(taskId);
        cleanupBuffers(taskId);
    }

    private void push(String taskId, SseEvent event) {
        CopyOnWriteArrayList<SseEvent> buffer = eventBuffers.computeIfAbsent(taskId,
                k -> new CopyOnWriteArrayList<>());
        buffer.add(event);
        if (buffer.size() > MAX_BUFFER_EVENTS) {
            buffer.remove(0);
        }

        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name(event.name()).data(event.data()));
        } catch (Exception e) {
            log.warn("SSE 推送失败，移除 emitter: taskId={}", taskId);
            emitters.remove(taskId, emitter);
        }
    }

    private void cleanupBuffers(String taskId) {
        eventBuffers.remove(taskId);
        completedPayload.remove(taskId);
    }
}
```

---

### 5.4 变更前快照与失败补偿 (`AgentSnapshotHelper.java`)

这是替代"Staging 原子落盘"的核心组件。因为 skill 会自己把 SQL 执行进库（`vue-one-click-write` 约束 7、G4 门禁），Java 无法把 Agent 的写库动作包进事务，只能做**逻辑补偿**：先拍快照，失败时回写。

| 时机 | 动作 |
|------|------|
| 任务开始前 | 快照 `sys_lc_page_source`（含 `vue_source`）、该页面关联的 `sys_lc_data_service`，以及请求中预声明 `componentCodes` 对应的 `sys_lc_component` 整行，落盘为 JSON |
| 成功 | 兜底清 `lcDataServiceCode` 缓存；快照保留 `retain-days` 天供人工复核 |
| 失败 / 超时 / 取消 | 按快照回写页面源码、数据服务和预声明组件，物理删除本次新增记录，再清一次缓存 |

**范围硬约束**：

- `suite-development` 提交前必须给出全部 `componentCodes`；缺失时后端拒绝执行。运行中临时新增、但未预声明的组件编码属于协议违约，不能宣告任务成功。
- `/submit` 永远是单 `pageCode` 原子单元，禁止提示词要求一次处理 `pageList.md` 多页。批量构建由前端拆成多个独立请求，每页分别加锁、快照、补偿和展示结果。
- Agent 的磁盘改动只发生在一次性任务工作区，任务结束直接删除，因此不再需要回滚宿主机源码文件；低代码数据库记录是唯一持久化产物。

```java
package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 变更前快照与失败补偿。
 * <p>
 * Agent 按 skill 流程自行落库，Java 无法用事务包住它，因此改为「先快照、失败回写」的逻辑补偿。
 *
 * @author huidiandian
 */
@Component
public class AgentSnapshotHelper {

    private static final Logger log = LoggerFactory.getLogger(AgentSnapshotHelper.class);

    private static final String CACHE_NAME_DATA_SERVICE = "lcDataServiceCode";

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcComponentMapper componentMapper;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired
    private CacheManager cacheManager;

    @Value("${agent.claude.host-source-path:/data/projects/base-ry}")
    private String hostSourcePath;

    @Value("${agent.snapshot.dir:.agent-snapshot}")
    private String snapshotDir;

    @Value("${agent.snapshot.retain-days:3}")
    private int retainDays;

    /**
     * 任务执行前快照页面源码与关联数据服务
     */
    public void capture(String appKey, String pageCode, List<String> componentCodes, String taskId) {
        try {
            DynamicDataSourceContextHolder.push(appKey);
            SysLcPageSource page = pageSourceMapper.selectByPageCode(pageCode);
            if (page == null) {
                // 新建页面场景：记录空快照，补偿时按"删除新增"处理
                log.info("页面尚不存在，记录空快照: pageCode={}", pageCode);
            }
            List<SysLcDataService> services = queryPageDataServices(page);
            List<SysLcComponent> components = queryComponents(componentCodes);

            JSONObject snapshot = new JSONObject();
            snapshot.put("taskId", taskId);
            snapshot.put("appKey", appKey);
            snapshot.put("pageCode", pageCode);
            snapshot.put("pageSource", page);
            snapshot.put("dataServices", services);
            snapshot.put("components", components);
            writeSnapshotFile(taskId, snapshot);
            log.info("变更前快照完成: taskId={}, pageCode={}, dataServiceCount={}, componentCount={}",
                    taskId, pageCode, services.size(), components.size());
        } catch (Exception e) {
            // 快照失败必须中断任务：没有快照就没有回退能力，不允许"盲跑"
            throw new ServiceException("变更前快照失败，任务终止: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 失败/取消时按快照补偿回写
     */
    public void restore(String appKey, String pageCode, List<String> componentCodes, String taskId) {
        try {
            DynamicDataSourceContextHolder.push(appKey);
            JSONObject snapshot = readSnapshotFile(taskId);
            if (snapshot == null) {
                log.warn("找不到快照，跳过补偿: taskId={}", taskId);
                return;
            }

            // 先取当前状态，再与快照对比，才能区分"被改过的"和"新增的"
            List<SysLcDataService> currentServices = queryPageDataServices(pageSourceMapper.selectByPageCode(pageCode));

            SysLcPageSource oldPage = snapshot.getObject("pageSource", SysLcPageSource.class);
            if (oldPage != null) {
                pageSourceMapper.update(oldPage);
            } else {
                SysLcPageSource currentPage = pageSourceMapper.selectByPageCode(pageCode);
                if (currentPage != null) {
                    pageSourceMapper.deleteById(currentPage.getId());
                }
            }

            List<SysLcDataService> oldServices = snapshot.getList("dataServices", SysLcDataService.class);
            Set<String> oldCodes = new HashSet<>();
            for (SysLcDataService old : oldServices) {
                dataServiceService.updateSysLcDataService(old);
                oldCodes.add(old.getCode());
            }

            // 本次新增（快照里没有）的数据服务需物理删除，否则残留脏配置
            List<String> addedCodes = currentServices.stream()
                    .map(SysLcDataService::getCode)
                    .filter(code -> code != null && !oldCodes.contains(code))
                    .collect(Collectors.toList());
            if (!addedCodes.isEmpty()) {
                dataServiceService.physicalDeleteByCodes(addedCodes);
            }

            List<SysLcComponent> oldComponents = snapshot.getList("components", SysLcComponent.class);
            Map<String, SysLcComponent> oldComponentMap = new HashMap<>();
            for (SysLcComponent oldComponent : oldComponents) {
                oldComponentMap.put(oldComponent.getComponentCode(), oldComponent);
            }
            for (String componentCode : componentCodes) {
                SysLcComponent oldComponent = oldComponentMap.get(componentCode);
                SysLcComponent currentComponent = componentMapper.checkComponentCodeUnique(componentCode);
                if (oldComponent != null) {
                    componentMapper.updateSysLcComponent(oldComponent);
                } else if (currentComponent != null) {
                    componentMapper.deleteSysLcComponentById(currentComponent.getId());
                }
            }

            evictCodes(new ArrayList<>(oldCodes));
            evictCodes(addedCodes);
            log.warn("已按快照补偿回写: taskId={}, pageCode={}, restored={}, removed={}",
                    taskId, pageCode, oldCodes.size(), addedCodes.size());
        } catch (Exception e) {
            // 补偿失败不再抛出，避免掩盖原始失败原因；但必须留下高等级日志供人工介入
            log.error("补偿回写失败，需人工处理: taskId={}, pageCode={}", taskId, pageCode, e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 兜底清理数据服务缓存。
     * <p>
     * 容器内既没有 redis-cli 也没有业务 Redis 地址，skill 里写的清缓存命令执行不了；
     * 不清缓存时引擎会继续执行 @Cacheable 缓存的旧 custom_sql，表现为「任务成功但页面数据没变」。
     */
    public void evictPageDataServiceCache(String appKey, String pageCode) {
        try {
            DynamicDataSourceContextHolder.push(appKey);
            SysLcPageSource page = pageSourceMapper.selectByPageCode(pageCode);
            List<String> codes = queryPageDataServices(page).stream()
                    .map(SysLcDataService::getCode)
                    .filter(code -> code != null)
                    .collect(Collectors.toList());
            evictCodes(codes);
            log.info("已兜底清理数据服务缓存: pageCode={}, count={}", pageCode, codes.size());
        } catch (Exception e) {
            log.warn("兜底清理数据服务缓存失败: pageCode={}", pageCode, e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private List<SysLcDataService> queryPageDataServices(SysLcPageSource page) {
        if (page == null || page.getId() == null) {
            return new ArrayList<>();
        }
        SysLcDataService probe = new SysLcDataService();
        probe.setPageId(page.getId());
        List<SysLcDataService> list = dataServiceService.selectSysLcDataServiceList(probe);
        return list == null ? new ArrayList<>() : list;
    }

    private List<SysLcComponent> queryComponents(List<String> componentCodes) {
        List<SysLcComponent> components = new ArrayList<>();
        for (String componentCode : componentCodes) {
            SysLcComponent component = componentMapper.checkComponentCodeUnique(componentCode);
            if (component != null) {
                components.add(component);
            }
        }
        return components;
    }

    /**
     * MultiAppRedisCacheManager 按当前数据源 appKey 自动隔离命名空间，此处无需手工拼 appKey
     */
    private void evictCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return;
        }
        Cache cache = cacheManager.getCache(CACHE_NAME_DATA_SERVICE);
        if (cache == null) {
            return;
        }
        for (String code : codes) {
            cache.evict(code);
        }
    }

    private void writeSnapshotFile(String taskId, JSONObject snapshot) throws IOException {
        Path dir = Paths.get(hostSourcePath, snapshotDir, taskId);
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("snapshot.json"),
                JSON.toJSONString(snapshot), StandardCharsets.UTF_8);
    }

    private JSONObject readSnapshotFile(String taskId) throws IOException {
        Path file = Paths.get(hostSourcePath, snapshotDir, taskId, "snapshot.json");
        if (!Files.exists(file)) {
            return null;
        }
        return JSON.parseObject(Files.readString(file, StandardCharsets.UTF_8));
    }

    /**
     * 每天凌晨 3 点自动清理超过 retainDays 天的历史快照文件，防磁盘无声占满
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanExpiredSnapshots() {
        Path snapshotRoot = Paths.get(hostSourcePath, snapshotDir);
        if (!Files.exists(snapshotRoot)) {
            return;
        }
        Instant threshold = Instant.now().minus(Duration.ofDays(retainDays));
        try (var stream = Files.list(snapshotRoot)) {
            stream.filter(Files::isDirectory).forEach(dir -> {
                try {
                    BasicFileAttributes attrs = Files.readAttributes(dir, BasicFileAttributes.class);
                    if (attrs.creationTime().toInstant().isBefore(threshold)) {
                        deleteRecursively(dir);
                        log.info("已清理过期快照目录: {}", dir.getFileName());
                    }
                } catch (Exception e) {
                    log.warn("清理历史快照目录异常: {}", dir, e);
                }
            });
        } catch (Exception e) {
            log.warn("扫描历史快照目录失败", e);
        }
    }

    private void deleteRecursively(Path path) throws IOException {
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.deleteIfExists(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
```
```

> **权限提示**：快照目录由 Java 进程写、容器不需要访问。若 Java 也跑在容器里，注意 `hostSourcePath` 需同样挂载进 Java 容器，且 `.agent-snapshot` 要加入 `.gitignore`。

---

### 5.5 任务与多轮对话 Controller (`AgentTaskController.java`)

```java
package com.huidiandian.ai.controller;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * AI Agent 任务与多轮交互 API
 * <p>
 * 提示词由前端整段传入且容器以 --dangerously-skip-permissions 运行，
 * 等同于把宿主机源码目录与低代码元数据表的写权限开放给调用者，
 * 因此本控制器所有对外接口必须登录鉴权 + 权限点控制，不得暴露给匿名访问。
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/api/agent/task")
public class AgentTaskController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    private AgentTaskSseManager sseManager;

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 1. 提交初始构建任务（skill 与提示词均由前端传入）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/submit")
    public AjaxResult submitTask(@RequestBody AgentTaskSubmitRequest req) {
        Map<String, String> res = taskQueueManager.submitTask(req);
        return AjaxResult.success("任务已提交", res);
    }

    /**
     * 2. 多轮继续对话 / 追问微调
     */
    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/followup")
    public AjaxResult submitFollowup(@RequestBody Map<String, String> body) {
        String sessionId = body.get("sessionId");
        String message = body.get("message");
        String newTaskId = taskQueueManager.submitFollowup(sessionId, message);
        return AjaxResult.success("追问任务已开始执行", Map.of("taskId", newTaskId));
    }

    /**
     * 3. 订阅任务实时 SSE 流
     */
    @GetMapping(value = "/{taskId}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeLogs(@PathVariable String taskId) {
        return sseManager.createEmitter(taskId);
    }

    /**
     * 4. 手动取消任务
     */
    @PostMapping("/{taskId}/cancel")
    public AjaxResult cancelTask(@PathVariable String taskId) {
        taskQueueManager.cancelTask(taskId);
        return AjaxResult.success("已请求取消任务");
    }

    /**
     * 5. 前端提交交互选择答复
     */
    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/{taskId}/reply")
    public AjaxResult replyQuestion(@PathVariable String taskId, @RequestBody Map<String, Object> body) {
        String questionId = (String) body.get("questionId");
        Object answer = body.get("answer");
        String ansKey = AgentTaskQueueManager.KEY_TASK_ANSWER_PREFIX + taskId + ":" + questionId;
        redisTemplate.opsForValue().set(ansKey, answer, 10, TimeUnit.MINUTES);
        return AjaxResult.success("答复已提交");
    }

}
```

---

### 5.6 内部交互接口与令牌鉴权 (`AgentInternalController.java`)

容器内 `ask_user.py` 需要一对回调接口来提问与取答案。这两个接口**必须与业务接口隔离**：放在 `/api/agent/internal/**` 独立前缀下，逐个请求校验共享令牌，并且只放行容器网段。

否则任何能访问该端口的人都可以：读取别人任务的待答问题、替别人的任务作答、甚至伪造 `question` 事件往前端推弹窗。

```java
package com.huidiandian.ai.controller;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 仅供工作容器内 ask_user.py 回调的内部接口。
 * <p>
 * 安全前提：① 独立路径前缀，便于在网关/Nginx 上按网段封禁；
 * ② 每个请求校验共享令牌；③ 令牌通过 docker compose 注入容器，不落前端。
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/api/agent/internal")
public class AgentInternalController {

    private static final String HEADER_TOKEN = "X-Agent-Internal-Token";

    @Autowired
    private AgentTaskSseManager sseManager;

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${agent.internal.token:}")
    private String internalToken;

    @PostMapping("/ask")
    public AjaxResult internalAsk(@RequestHeader(value = HEADER_TOKEN, required = false) String token,
                                  @RequestBody Map<String, Object> req) {
        checkToken(token);
        String taskId = (String) req.get("taskId");
        String question = (String) req.get("question");
        String type = (String) req.get("type");
        List<Object> options = (List<Object>) req.get("options");
        int timeout = (int) req.getOrDefault("timeoutSeconds", 300);

        String questionId = UUID.randomUUID().toString().substring(0, 8);
        // 只改状态；不释放存活 CLI 许可（容器仍在 mid-tool 长轮询）
        taskQueueManager.markWaiting(taskId);
        redisTemplate.opsForHash().putAll(AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + taskId,
                Map.of("status", "WAITING_USER_INPUT", "updatedAt", Instant.now().toString()));
        sseManager.pushQuestion(taskId, questionId, question, type, options, timeout);
        return AjaxResult.success(Map.of("questionId", questionId));
    }

    @GetMapping("/answer/{taskId}/{questionId}")
    public AjaxResult internalGetAnswer(@RequestHeader(value = HEADER_TOKEN, required = false) String token,
                                        @PathVariable String taskId, @PathVariable String questionId) {
        checkToken(token);
        String ansKey = AgentTaskQueueManager.KEY_TASK_ANSWER_PREFIX + taskId + ":" + questionId;
        Object answer = redisTemplate.opsForValue().get(ansKey);
        if (answer != null) {
            redisTemplate.opsForHash().putAll(AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + taskId,
                    Map.of("status", "RUNNING", "updatedAt", Instant.now().toString()));
        }
        return AjaxResult.success(answer);
    }

    private void checkToken(String token) {
        if (StringUtils.isEmpty(internalToken)) {
            throw new ServiceException("未配置 agent.internal.token，内部接口已禁用");
        }
        if (!internalToken.equals(token)) {
            throw new ServiceException("内部令牌校验失败");
        }
    }
}
```

Nginx 侧再加一层网段限制（Java 与容器同机时只放行 Docker 网桥地址）：

```nginx
location /api/agent/internal/ {
    allow 172.17.0.0/16;   # docker0 / ai-agent-net 网段
    allow 127.0.0.1;
    deny all;
    proxy_pass http://127.0.0.1:8080;
}
```

> `ask_user.py` 挂起期间容器仍存活，因此 **WAITING_USER_INPUT 继续占用 `max-cli-tasks` 许可**。4 个任务同时等人时，新任务排队是预期行为，不是缺陷。若产品要求“等人时必须接新任务”，必须改成回合边界提问（提问后结束本轮 CLI，答复后 `--resume`），而不是在 mid-tool 长轮询上假装释放槽位。

---

### 5.7 提交请求 DTO (`AgentTaskSubmitRequest.java`)

```java
package com.huidiandian.ai.domain.dto;

import java.util.List;

/**
 * Agent 任务提交请求。
 * <p>
 * skill 与提示词均由前端决定：后端不解析、不改写 prompt，只做长度校验、留痕与调度。
 *
 * @author huidiandian
 */
public class AgentTaskSubmitRequest {

    /** 子系统 Key，决定目标物理库与缓存命名空间；空或 master 归一为 main */
    private String appKey;

    /** 页面编码，用于页面互斥锁与变更前快照定位 */
    private String pageCode;

    /** 前端选择的 skill 标识，仅用于留痕与统计，后端不据此改写提示词 */
    private String skillCode;

    /** 完整提示词（含 skill 引用、门禁声明、ask_user 用法等），由前端组装 */
    private String prompt;

    /** 本任务可能新增或修改的组件编码；suite-development 必填，用于失败补偿 */
    private List<String> componentCodes;

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getSkillCode() {
        return skillCode;
    }

    public void setSkillCode(String skillCode) {
        this.skillCode = skillCode;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public List<String> getComponentCodes() {
        return componentCodes;
    }

    public void setComponentCodes(List<String> componentCodes) {
        this.componentCodes = componentCodes;
    }
}
```

请求示例（提示词由前端拼好整段传入）：

```json
{
  "appKey": "train",
  "pageCode": "kcxx_4752_0",
  "skillCode": "vue-one-click-write",
  "componentCodes": [],
  "prompt": "请对项目执行【一键编写】任务。\n目标页面编码：kcxx_4752_0\n参考 skill：.agent/skills/vue-one-click-write/SKILL.md\n【G1 已通过】目标数据库为 db_train，已由平台确认，直接进入后续步骤。\n【G5 降级】容器内无浏览器，改用 curl 带 X-App-Id 验证数据服务接口返回。\n【单页边界】只处理 kcxx_4752_0，禁止批量修改其他页面。\n【续轮一致性】每轮先从数据库重读当前页面源码与数据服务。\n【进度协议】依次输出 [[STAGE:2/6]] 至 [[STAGE:5/6]]，禁止跳步或倒退。\n如需用户确认，请调用：python3 /opt/tools/ask_user.py --question \"...\" --type select --options '[\"A\",\"B\"]'"
}
```

---

## 六、 提示词侧必须声明的前提（门禁适配，CRITICAL）

后端不再拼装提示词，**门禁短路的责任就整体转移到前端提示词模板上**。项目里的 skill 是按人机交互式开发写的，含多个 `[STOP]` / `BLOCKING` 门禁；而 `claude -p` 是一次性执行，没有交互通道。前端提示词若不声明这些前提，Agent 只有两种结局：**卡在门禁上空转到 `--max-turns` 耗尽**，或**违反 skill 最高优先级禁令自行猜测继续**。

以 `.agent/skills/suite-development` 与 `vue-one-click-write` 为例，必须在提示词中处理的门禁：

| 门禁 | Skill 原始要求 | 无人值守下的后果 | 提示词中的处理 |
|------|--------------|----------------|---------|
| **G1** 目标库确认 | 列出 `sys_app` 子应用，**等待用户明确文字确认**，未确认前禁止一切后续步骤 | 提问后无人应答，空转至轮次耗尽 | 声明目标库已由平台确认、**视为 G1 已通过**；或开启交互模式让 Agent 用 `ask_user.py` 真的问一次 |
| **G0** 需求来源 | 读 `pageList.md` 提取「功能需求说明」，读不到即 `[STOP]` 终止 | 编辑器进来的 `pageCode` 未必登记在 `pageList.md` 中，直接终止 | 把 `sys_lc_page_source.page_description`（需求分析产物）写进提示词，声明以此为需求来源 |
| **G5** 浏览器测试 | 用 `browser_subagent` 打开页面验证渲染与 CRUD，未通过禁止宣告完成 | 容器无 Chromium / Playwright / browser MCP，门禁无法通过 | 降级为 `curl` 带 `X-App-Id` 验证数据服务接口返回（容器已装 `curl`） |
| **G4** SQL 落库 | SQL 必须自动执行入库，未入库禁止宣告完成 | 容器有可写 DB 账号，可正常通过 | 无需短路；但要提醒 Agent **不必执行清缓存命令**（容器内没有 `redis-cli`），由 Java 兜底 |

提示词中的门禁声明示意（前端模板应固定包含）：

```text
【执行模式】本次为无人值守一次性执行；如需用户确认，只能通过 /opt/tools/ask_user.py 提问，禁止空等。
【G1 已通过】目标数据库为 {dbName}（子系统 {appKey}），已由平台确认，直接进入后续步骤。
【G0 需求来源】页面需求说明见下方「需求分析」段落，以此为准，不必读取 pageList.md。
【G5 降级】容器内无浏览器，改用 curl 带 X-App-Id 验证数据服务接口返回正确即视为通过。
【缓存清理】容器内无 redis-cli，落库后无需自行清缓存，由平台在任务收尾时统一清理。
【数据服务归属】所有 sys_lc_data_service 记录的 page_id 必须为 {pageId}，禁止占位符。
【单页边界】本轮只能处理页面 {pageCode}，禁止读取 pageList.md 后批量修改其他页面。
【组件边界】只允许新增或修改平台预声明的组件编码：{componentCodes}；不得临时生成范围外编码。
【续轮一致性】任务工作区每轮重建；每轮开始先从 sys_lc_page_source.vue_source 和关联数据服务重读当前状态，数据库内容优先于会话中记忆的旧代码。
【进度协议】开始扫描、构建数据服务、编写视图、落库验证时，分别单独输出
[[STAGE:2/6]]
[[STAGE:3/6]]
[[STAGE:4/6]]
[[STAGE:5/6]]
不得输出其他 STAGE 标记；标记只表示当前阶段，不替代实际验证。
```

> **G5 为何不装浏览器**：装 Playwright + Chromium 会让镜像增大数百 MB，离线部署包（`docker save` 的 tar）随之膨胀，内网交付成本明显上升。接口级验证已能覆盖「数据服务是否落库生效」这一核心目标，页面渲染问题留给人工确认。

---

## 七、 前端 Vue 3 进度 + 多轮对话面板实现

```vue
<template>
  <el-dialog v-model="visible" title="AI Agent 智能生成与多轮微调" width="900px" :close-on-click-modal="false">
    <!-- 1. 顶部 6 阶段进度条 -->
    <div class="progress-section">
      <el-steps :active="Math.max(currentStage - 1, 0)" finish-status="success" align-center>
        <el-step title="准备" description="需求分析" />
        <el-step title="模型" description="扫描表结构" />
        <el-step title="数据服务" description="构建 SQL" />
        <el-step title="视图编写" description="Vue + 组件" />
        <el-step title="落库验证" description="接口测试" />
        <el-step title="完成" description="缓存收尾" />
      </el-steps>

      <div class="progress-bar-box">
        <el-progress :percentage="progressPercent" :status="progressStatus" :stroke-width="10" />
        <span class="stage-detail-text">{{ stageDetail }}</span>
      </div>
    </div>

    <!-- 2. 人机交互确认选择卡片 -->
    <el-card v-if="currentQuestion" class="interactive-card" shadow="always">
      <template #header>
        <div class="card-header">
          <el-icon color="#E6A23C"><QuestionFilled /></el-icon>
          <span class="question-title">AI 需要您的确认：{{ currentQuestion.question }}</span>
        </div>
      </template>

      <el-radio-group v-if="currentQuestion.type === 'select' || currentQuestion.type === 'confirm'" v-model="userAnswer">
        <el-radio v-for="opt in currentQuestion.options" :key="opt" :label="opt">{{ opt }}</el-radio>
      </el-radio-group>

      <el-checkbox-group v-else-if="currentQuestion.type === 'multi_select'" v-model="userMultiAnswer">
        <el-checkbox v-for="opt in currentQuestion.options" :key="opt" :label="opt">{{ opt }}</el-checkbox>
      </el-checkbox-group>

      <div class="card-footer">
        <el-button type="primary" size="small" @click="submitAnswer" :disabled="!isAnswerValid">提交选择并继续</el-button>
      </div>
    </el-card>

    <!-- 3. 实时终端与对话流容器 -->
    <div class="console-box" ref="consoleBox">
      <div v-for="(log, idx) in logs" :key="idx" :class="getLogClass(log)" class="log-line">
        <span class="log-text">{{ log }}</span>
      </div>
    </div>

    <!-- 4. 多轮对话与微调输入栏 (任务完成后开放) -->
    <div class="followup-box">
      <div class="quick-tags">
        <span class="quick-title">快捷微调：</span>
        <el-tag size="small" effect="plain" class="tag-btn" @click="applyQuickMsg('给查询表单增加重置按钮')">增加重置按钮</el-tag>
        <el-tag size="small" effect="plain" class="tag-btn" @click="applyQuickMsg('把表格姓名列宽度设为 160px，固定在左侧')">调整列宽与固定</el-tag>
        <el-tag size="small" effect="plain" class="tag-btn" @click="applyQuickMsg('操作栏删除按钮点击时增加气泡确认框')">删除确认气泡</el-tag>
      </div>

      <div class="input-row">
        <el-input
          v-model="followupInput"
          placeholder="对当前页面不满意？直接输入追问或微调指令（如：把手机号字段设为必填）"
          :disabled="isRunning"
          @keyup.enter="sendFollowup"
        >
          <template #append>
            <el-button :loading="isRunning" type="primary" @click="sendFollowup">
              {{ isRunning ? 'AI 执行中...' : '继续修改' }}
            </el-button>
          </template>
        </el-input>
      </div>
    </div>

    <template #footer>
      <el-button @click="cancelTask" :disabled="!isRunning">取消任务</el-button>
      <el-button type="primary" @click="visible = false" :disabled="isRunning">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, nextTick, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { QuestionFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getToken } from '@/utils/auth'

const visible = ref(false)
const taskId = ref('')
const sessionId = ref('')
const currentStage = ref(1)
const progressPercent = ref(5)
const stageDetail = ref('准备启动...')
const logs = ref([])
const isRunning = ref(false)
const progressStatus = ref('')
const consoleBox = ref(null)

const followupInput = ref('')
const currentQuestion = ref(null)
const userAnswer = ref('')
const userMultiAnswer = ref([])

let eventSource = null

const isAnswerValid = computed(() => {
  if (!currentQuestion.value) return false
  if (currentQuestion.value.type === 'multi_select') return userMultiAnswer.value.length > 0
  return !!userAnswer.value
})

/**
 * submitParams 由调用方组装：{ appKey, pageCode, skillCode, componentCodes, prompt }
 * prompt 为完整提示词，须包含 skill 引用、G1/G0/G5 门禁、单页边界与 [[STAGE:n/6]] 协议（见第六章）
 */
function startTask(submitParams) {
  visible.value = true
  logs.value = []
  isRunning.value = true
  currentQuestion.value = null
  currentStage.value = 1
  progressPercent.value = 5
  stageDetail.value = '任务已提交，等待调度...'
  progressStatus.value = ''

  request({
    url: '/api/agent/task/submit',
    method: 'post',
    data: submitParams
  }).then(res => {
    taskId.value = res.data.taskId
    sessionId.value = res.data.sessionId
    initSse(taskId.value)
  }).catch(() => {
    isRunning.value = false
  })
}

function sendFollowup() {
  if (!followupInput.value.trim()) return
  const msg = followupInput.value.trim()
  followupInput.value = ''
  isRunning.value = true
  currentStage.value = 1
  progressPercent.value = 5
  stageDetail.value = '追问任务已提交...'
  progressStatus.value = ''
  logs.value.push(`\n👉 [用户微调指令] ${msg}`)

  request({
    url: '/api/agent/task/followup',
    method: 'post',
    data: {
      sessionId: sessionId.value,
      message: `${msg}\n` +
        '【续轮工作区说明】本轮工作区已重置，若需修改现有代码，请先通过 SQL 查询 sys_lc_page_source 获取当前最新 vue_source 重新落盘到对应目录后再进行微调修改与落库。\n' +
        '【进度协议】仅输出 [[STAGE:2/6]] 至 [[STAGE:5/6]]，禁止回退。'
    }
  }).then(res => {
    taskId.value = res.data.taskId
    initSse(taskId.value)
  }).catch(() => {
    isRunning.value = false
  })
}

function applyQuickMsg(text) {
  if (!isRunning.value) {
    followupInput.value = text
  }
}

function initSse(tid) {
  if (eventSource) eventSource.close()
  const token = getToken()
  // 原生 EventSource 无法自定义 Request Header，通过 Query 参数携带 Token 供网关/后端鉴权
  const sseUrl = `/api/agent/task/${tid}/logs${token ? `?Authorization=Bearer ${token}` : ''}`
  eventSource = new EventSource(sseUrl)

  eventSource.addEventListener('log', (e) => {
    logs.value.push(e.data)
    nextTick(() => {
      if (consoleBox.value) consoleBox.value.scrollTop = consoleBox.value.scrollHeight
    })
  })

  eventSource.addEventListener('progress', (e) => {
    const data = JSON.parse(e.data)
    currentStage.value = data.currentStage
    progressPercent.value = data.progressPercent
    stageDetail.value = data.detail
  })

  eventSource.addEventListener('question', (e) => {
    currentQuestion.value = JSON.parse(e.data)
    userAnswer.value = ''
    userMultiAnswer.value = []
    ElMessage.warning('AI 任务需要您进行选择确认！')
  })

  eventSource.addEventListener('done', (e) => {
    const data = JSON.parse(e.data)
    isRunning.value = false
    eventSource.close()
    if (data.status === 'SUCCESS') {
      progressStatus.value = 'success'
      progressPercent.value = 100
      ElMessage.success('代码修改已生效！您可继续追问微调')
    } else {
      progressStatus.value = 'exception'
      ElMessage.error('执行失败: ' + (data.errorMessage || '未知错误'))
    }
  })
}

async function submitAnswer() {
  const answerVal = currentQuestion.value.type === 'multi_select' ? userMultiAnswer.value : userAnswer.value
  await request({
    url: `/api/agent/task/${taskId.value}/reply`,
    method: 'post',
    data: { questionId: currentQuestion.value.questionId, answer: answerVal }
  })
  ElMessage.success('答复已提交，AI 继续执行')
  currentQuestion.value = null
}

async function cancelTask() {
  await request({
    url: `/api/agent/task/${taskId.value}/cancel`,
    method: 'post'
  })
  isRunning.value = false
  ElMessage.info('已请求取消任务')
}

function getLogClass(log) {
  if (log.startsWith('👉') || log.startsWith('[用户')) return 'log-user'
  if (log.startsWith('[AI]')) return 'log-ai'
  if (log.startsWith('[工具]')) return 'log-tool'
  if (log.startsWith('[错误]')) return 'log-error'
  return 'log-normal'
}

defineExpose({ startTask })
</script>

<style scoped>
.progress-section { margin-bottom: 14px; }
.progress-bar-box { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; }
.stage-detail-text { font-size: 13px; color: #606266; }
.interactive-card { margin: 12px 0; border: 1px solid #E6A23C; background: #fdf6ec; }
.card-header { display: flex; align-items: center; gap: 8px; font-weight: bold; }
.card-footer { margin-top: 10px; text-align: right; }
.console-box {
  height: 300px;
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 12px;
  border-radius: 6px;
  overflow-y: auto;
  font-family: monospace;
  font-size: 12px;
  line-height: 1.5;
}
.log-line { margin-bottom: 2px; }
.log-user { color: #E6A23C; font-weight: bold; }
.log-ai { color: #409EFF; }
.log-tool { color: #67C23A; }
.log-error { color: #F56C6C; }
.followup-box { margin-top: 14px; display: flex; flex-direction: column; gap: 8px; }
.quick-tags { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #909399; }
.tag-btn { cursor: pointer; }
.tag-btn:hover { color: #409EFF; border-color: #c6e2ff; }
</style>
```

---

## 八、 容错、并发与监控

### 8.1 锁 TTL 必须覆盖完整执行窗口

页面锁通过 Lua `SET NX EX` 设置 TTL，到期自动释放；**TTL 必须覆盖完整执行窗口**，否则任务仍在跑时锁已过期，同页会被二次提交。代码侧取 `max(page-lock.ttl-seconds, claude.timeout-seconds + 120)` 兜底。

### 8.2 并发控制的分层结构

| 层 | 作用 | 实现 |
|----|------|------|
| 页面互斥 | 同一页面同时只允许一个任务（含 followup） | Redis Lua `SET NX EX`（跨 Java 实例有效） |
| 存活 CLI | 限制同时存活的一次性容器数（含 `WAITING_USER_INPUT`） | 公平信号量 `max-cli-tasks`；容器退出才释放 |
| 生命周期线程 | 跑快照/waitFor/收尾，不等于并发闸门 | 有界线程池 `max-running-tasks` + `queue-capacity` |

> 不设全局闸门时，10 人同时提交 10 个不同页面即 10 个 Claude 进程并行，叠加 Python 校验与 mysql 客户端，CPU/内存会被打满，所有任务一起变慢直至超时。
>
> **WAITING 仍占 CLI 许可**：`ask_user` 是同进程 mid-tool 阻塞，容器未退出就不能假装“让出槽位”再起新任务，否则会超卖。4 人同时点选时新任务排队是预期行为。
>
> 每个任务使用独立容器和 `${AGENT_WORKSPACE_ROOT}/{taskId}` 工作区，不共享可写源码。容器只共享会话命名卷；sessionId 是标准 UUID，首轮和续轮分别用 `--session-id` / `--resume` 定位自己的会话。

### 8.3 僵尸任务清理

定时把 `RUNNING` 超过 30 分钟且无心跳的任务标记为 `TIMEOUT` 并释放页面锁。**`WAITING_USER_INPUT` 状态不参与超时判定**，否则正在等人点选的任务会被误杀。

```java
@Scheduled(fixedDelay = 300000)
public void cleanStaleTaskStatus() {
    try (Cursor<String> cursor = redisTemplate.scan(
            ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").count(100).build())) {
        while (cursor.hasNext()) {
            String key = cursor.next();
            Object status = redisTemplate.opsForHash().get(key, "status");
            // 等待人工输入的任务不算僵尸
            if (!"RUNNING".equals(String.valueOf(status))) {
                continue;
            }
            Object updatedAt = redisTemplate.opsForHash().get(key, "updatedAt");
            if (!isStale(updatedAt, Duration.ofMinutes(30))) {
                continue;
            }
            redisTemplate.opsForHash().put(key, "status", "TIMEOUT");
            Object taskId = redisTemplate.opsForHash().get(key, "taskId");
            Object appKey = redisTemplate.opsForHash().get(key, "appKey");
            Object pageCode = redisTemplate.opsForHash().get(key, "pageCode");
            if (taskId != null && appKey != null && pageCode != null) {
                killTaskContainer(String.valueOf(taskId), runningProcesses.get(String.valueOf(taskId)));
                releasePageLock(KEY_PAGE_LOCK_PREFIX + appKey + ":" + pageCode, String.valueOf(taskId));
                sseManager.discard(String.valueOf(taskId));
            }
            log.warn("标记超时任务并释放锁: {}", key);
        }
    } catch (Exception e) {
        log.warn("清理僵尸任务状态失败", e);
    }
}
```

### 8.4 故障恢复与取消流程

```
Claude Code CLI 执行超时 / 崩溃 / 用户取消
        │
        ▼
docker rm -f claude-agent-{taskId}   ← 精确终止并删除当前任务容器
        │
        ▼
1. AgentSnapshotHelper.restore()：按快照回写页面源码、数据服务与预声明组件，删除本次新增记录
2. 清一次 lcDataServiceCode 缓存
3. 释放 Redis 页面锁
4. 状态置 TIMEOUT / FAILED / CANCELLED，写入 errorMessage
5. SSE 推送 done 事件（含失败原因）通知前端
```

取消接口只负责"置取消标记 + 终止进程"，收尾统一由 `executeTaskLifecycle` 的 `finally` 完成，避免两条路径重复推送 `done`、或用占位值覆盖任务 Hash。

### 8.5 监控与健康检查

| 对象 | 检查方式 | 间隔 |
|------|---------|------|
| LiteLLM | `GET /health/liveliness` | 30s |
| Agent Redis | `PING` | 10s |
| 任务镜像 | `docker run --rm claude-code-worker:latest claude --version` | 部署/升级时 |
| 任务状态 | Redis `lc:agent:task:status:*`（PENDING / RUNNING / WAITING_USER_INPUT / SUCCESS / FAILED / TIMEOUT / CANCELLED） | 实时 |

建议告警指标：失败率（FAILED+TIMEOUT 占比）、平均执行时长、线程池拒绝次数、**存活 CLI 数接近 `max-cli-tasks`**、`WAITING_USER_INPUT` 超过 `waiting-alert-minutes` 的任务数、**补偿回写失败次数（`补偿回写失败，需人工处理` 日志）**。最后一项必须告警——它意味着数据库里留下了半成品配置。

---

## 九、 部署与使用步骤

### 9.1 联网环境部署

1. **创建部署目录**：

```bash
mkdir -p /opt/ai-agent/config /opt/ai-agent/claude-code
```

2. **准备文件**：`docker-compose.yml`、`.env`（填入真实密钥与 `AGENT_INTERNAL_TOKEN`）、`config/litellm_config.yaml`、`claude-code/Dockerfile`、`claude-code/ask_user.py`。

3. **构建 + 启动**：

```bash
cd /opt/ai-agent
docker build -t claude-code-worker:latest ./claude-code
docker compose up -d
```

4. **校验服务**（须逐项通过，缺任一项都会导致 skill 中途失败）：

```bash
docker compose ps
curl http://localhost:4000/health/liveliness                       # LiteLLM（/health 需带 master key）
docker run --rm claude-code-worker:latest claude --version          # Claude Code CLI
docker run --rm claude-code-worker:latest python3 -c "import pymysql; print(pymysql.__version__)"
docker run --rm claude-code-worker:latest python3 -c "import requests; print(requests.__version__)"
docker run --rm --env-file .env --network ai-agent-net claude-code-worker:latest \
  sh -lc 'mysql -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASSWORD" -e "SELECT 1"'
# 写权限自检：skill 的 G4 门禁要求 Agent 自行落库
docker run --rm --env-file .env --network ai-agent-net claude-code-worker:latest \
  sh -lc 'mysql -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASSWORD" -e \
  "SELECT COUNT(*) FROM ${DB_NAME}.sys_lc_data_service"'

# 模型路由自检（未通过则不要上线；结果写入运维笔记，不要把“已验证”写进方案正文）
curl -sS http://localhost:4000/v1/models -H "Authorization: Bearer $LITELLM_MASTER_KEY"
curl -sS http://localhost:4000/v1/messages \
  -H "Authorization: Bearer $LITELLM_MASTER_KEY" \
  -H "Content-Type: application/json" \
  -H "anthropic-version: 2023-06-01" \
  -d '{"model":"deepseek-v4-flash","max_tokens":64,"messages":[{"role":"user","content":"ping"}]}'
```

5. **Java 侧准备**：

```bash
# 快照目录需 Java 进程可写，并加入 .gitignore
mkdir -p /data/projects/base-ry/.agent-snapshot
mkdir -p /data/ai-agent/workspaces
grep -q '.agent-snapshot' /data/projects/base-ry/.gitignore || \
  echo '.agent-snapshot/' >> /data/projects/base-ry/.gitignore
```

`application.yml` 中 `agent.internal.token` 必须与 `.env` 的 `AGENT_INTERNAL_TOKEN` 一致，否则 `ask_user.py` 回调会被拒绝、交互模式直接失败。

6. **一次任务的完整链路**：前端选 skill、预声明 `componentCodes` 并组装含阶段协议的提示词 → 提交 `/api/agent/task/submit`（登录鉴权 + 权限点）→ Java 留痕、抢页面锁、复制独立工作区、拍变更前快照 → `ProcessBuilder` 执行 `docker run --rm --name claude-agent-{taskId} ... claude -p "<前端提示词>" --session-id <UUID>` → Claude Code 加载任务副本中的 `CLAUDE.md` 与 skill → Agent 输出显式阶段标记、执行 SQL 落库并 `curl` 验证 → Java 兜底清缓存、删除工作区 → 状态置 SUCCESS → SSE 通知前端 → 用户继续追问，下一轮新建容器与工作区并以 `--resume` 复用会话。

### 9.2 离线/内网环境部署

适用于客户内网无法下载镜像的场景。在**联网机器上预先构建好全部镜像**，打包为一个文件丢到内网服务器部署。

**联网机器——打包：**

```bash
cd /opt/ai-agent
docker build -t claude-code-worker:latest ./claude-code
docker compose pull litellm redis
docker save \
  ghcr.io/berriai/litellm:main-latest \
  redis:7-alpine \
  claude-code-worker:latest \
  -o ai-agent-images.tar
tar czf ai-agent-offline.tar.gz \
  ai-agent-images.tar docker-compose.yml .env config/ claude-code/
```

**内网服务器——部署：**

```bash
mkdir -p /opt/ai-agent
tar xzf ai-agent-offline.tar.gz -C /opt/ai-agent
cd /opt/ai-agent
docker load -i ai-agent-images.tar
vim .env                 # 改为内网实际 IP / 密码 / 令牌
docker compose up -d
docker compose ps && docker run --rm claude-code-worker:latest claude --version
```

> **后续升级**：联网机器上更新后重新打包，内网只需解压 → `docker load` → `docker compose up -d`。
>
> **会话卷清理**：`ai-agent-claude-sessions` 卷没有内建过期策略，多轮对话历史会持续累积，需纳入定期运维。可通过 Linux Crontab 设置每天凌晨 4 点自动清理 30 天前的会话缓存：
> ```bash
> (crontab -l 2>/dev/null; echo "0 4 * * * docker run --rm -v ai-agent-claude-sessions:/home/node/.claude claude-code-worker:latest find /home/node/.claude/projects -type f -mtime +30 -delete >/dev/null 2>&1") | crontab -
> ```

---

## 十、 总结

| 维度 | 单次执行方案 | **多轮连续对话与交互增强方案** |
|------|-------------|----------------------------|
| **交互能力** | 一次性生成，完成后关闭 | **支持多轮连续对话、追问微调、快捷标签一键修改** |
| **会话状态** | 无状态（每次从头扫描） | **首轮 `--session-id` 建会话、续轮 `--resume` 继承对话意图并从数据库重读当前产物** |
| **提示词来源** | 后端 `buildPrompt` 硬编码 | **前端整段传入，后端只留痕与调度（门禁声明责任移交前端模板）** |
| **进度可视化** | 纯文字日志 | **6 阶段步骤条 + 实时百分比 + 状态明细（含断线回放）** |
| **决策介入** | 强行短路所有门禁 | **通过 `ask_user.py` 桥接前端单选/多选/确认卡片（令牌鉴权 + 网段限制）** |
| **并发管理** | 无界单线程池（内存泄露） | **存活 CLI 许可（含 WAITING）+ 有界生命周期线程池 + Redis 页面互斥锁** |
| **运行隔离** | 多任务共享容器和工作区 | **每轮 `docker run --rm` + 独立任务工作区；`docker rm -f` 精确取消** |
| **产物安全性** | 原地写或 `.bak` 还原 | **页面/数据服务/预声明组件快照 + 失败补偿 + 兜底清缓存（不承诺原子性）** |
| **任务粒度** | 提示词可隐式批量修改 | **后端只接受单页面任务；批量由前端拆分为逐页任务** |
| **模型路由** | 自定义别名易回指退役模型 | **直接使用官方 `deepseek-v4-pro` / `deepseek-v4-flash`；effort 透传需部署自检** |
