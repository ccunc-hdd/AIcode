# Linux 服务器全容器化 AI Agent 部署方案

> 适用场景：Linux 服务器（有 Docker）/ 内网环境 / DeepSeek API / 所有工具独立 Docker 容器

---

## 背景与目标

当前低代码平台的"AI 一键编写"和"静态转动态"功能在线推理效果较差，原因是：
- 单次 LLM 推理缺乏工具调用能力
- 上下文窗口有限，无法读取完整源码和元数据
- 无法执行多步骤验证循环

**目标**：在服务器上部署一套完整的 AI Agent 环境，将用户发起的 AI 编写需求转发给服务器端 Agent，Agent 在完整工具链下（读源码 → 查数据库 → 生成代码 → 写文件 → Git 提交）完成任务，质量等同本地开发。

---

## 总体架构

```
                    ┌──────────────────────────────────────────┐
                    │            Nginx 反向代理（80/443）          │
                    └──────┬───────────┬───────────┬───────────┘
                           │           │           │
              ┌────────────▼──┐  ┌─────▼──────┐  ┌▼────────────┐
              │ Java 后端 8080 │  │ 前端 Vue 80 │  │ Gitea 3100  │
              └────────────┬──┘  └────────────┘  └─────────────┘
                           │ 触发 AI 任务（HTTP）
              ┌────────────▼──────────────────────────────────┐
              │           OpenClaw Gateway（18789）              │
              │        任务调度 / HTTP 接收 / 回调管理              │
              └────────────────┬──────────────────────────────┘
                               │
              ┌────────────────▼──────────────────────────────┐
              │           OpenHands Agent（3000）               │
              │     AI Coding / 读写源码 / 执行 SQL / Git         │
              └────────────────┬──────────────────────────────┘
                               │
              ┌────────────────▼──────────────────────────────┐
              │           LiteLLM Proxy（4000）                 │
              │         统一 LLM 路由 → DeepSeek API             │
              └───────────────────────────────────────────────┘

              ┌────────────┐   ┌────────────────────────────┐
              │  Redis（6379）│   │  workspace-data（共享 Volume）│
              └────────────┘   └────────────────────────────┘
```

---

## 容器服务清单

| # | 服务名 | 镜像 | 宿主机端口 | 职责 |
|---|--------|------|-----------|------|
| 1 | `nginx` | nginx:alpine | 80 / 443 | 反向代理，统一入口 |
| 2 | `litellm` | ghcr.io/berriai/litellm | 4000 | LLM 路由代理，对接 DeepSeek |
| 3 | `redis` | redis:7-alpine | 6379 | 任务队列 + 状态缓存 |
| 4 | `gitea` | gitea/gitea | 3100 / 2222 | 私有 Git 仓库，管理源码 |
| 5 | `openhands` | all-hands-ai/openhands | 3000 | AI Coding Agent，实际执行编写 |
| 6 | `openclaw` | openclaw/gateway | 18789 | 任务网关，接收 Java 后端 HTTP 调用 |
| 7 | `workspace-init` | alpine/git | — | 一次性容器，初始化/更新源码 |

---

## docker-compose.yml

```yaml
version: '3.8'

networks:
  ai-agent-net:
    driver: bridge
    name: ai-agent-net

volumes:
  gitea-data:
  redis-data:
  litellm-data:
  openhands-state:
  workspace-data:       # 所有 Agent 容器共享的源码工作区

services:

  # ─────────────────────────────────────────────
  # 1. Nginx 反向代理
  # ─────────────────────────────────────────────
  nginx:
    image: nginx:alpine
    container_name: nginx-proxy
    restart: unless-stopped
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./config/nginx/nginx.conf:/etc/nginx/nginx.conf:ro
    networks:
      - ai-agent-net
    depends_on:
      - openhands
      - openclaw
      - gitea

  # ─────────────────────────────────────────────
  # 2. LiteLLM 代理（内网访问 DeepSeek 的关键）
  # ─────────────────────────────────────────────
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
      - litellm-data:/app/data
    command: ["--config", "/app/config.yaml", "--port", "4000"]
    networks:
      - ai-agent-net
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:4000/health"]
      interval: 30s
      timeout: 10s
      retries: 3

  # ─────────────────────────────────────────────
  # 3. Redis（任务队列 + 状态缓存）
  # ─────────────────────────────────────────────
  redis:
    image: redis:7-alpine
    container_name: redis
    restart: unless-stopped
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    command: redis-server --requirepass ${REDIS_PASSWORD} --appendonly yes
    networks:
      - ai-agent-net
    healthcheck:
      test: ["CMD", "redis-cli", "--no-auth-warning", "-a", "${REDIS_PASSWORD}", "ping"]
      interval: 10s
      timeout: 5s
      retries: 3

  # ─────────────────────────────────────────────
  # 4. Gitea 私有 Git 仓库
  # ─────────────────────────────────────────────
  gitea:
    image: gitea/gitea:latest
    container_name: gitea
    restart: unless-stopped
    ports:
      - "3100:3000"
      - "2222:22"
    environment:
      - GITEA__database__DB_TYPE=sqlite3
      - GITEA__server__DOMAIN=${SERVER_IP}
      - GITEA__server__HTTP_PORT=3000
      - GITEA__server__ROOT_URL=http://${SERVER_IP}:3100
      - GITEA__security__SECRET_KEY=${GITEA_SECRET_KEY}
    volumes:
      - gitea-data:/data
    networks:
      - ai-agent-net

  # ─────────────────────────────────────────────
  # 5. OpenHands AI Coding Agent（核心执行引擎）
  # ─────────────────────────────────────────────
  openhands:
    image: docker.all-hands.dev/all-hands-ai/openhands:latest
    container_name: openhands
    restart: unless-stopped
    ports:
      - "3000:3000"
    environment:
      - LLM_MODEL=deepseek/deepseek-chat
      - LLM_BASE_URL=http://litellm:4000
      - LLM_API_KEY=${LITELLM_MASTER_KEY}
      - WORKSPACE_BASE=/workspace
      - SANDBOX_TYPE=local
      - MAX_BUDGET_PER_TASK=10.0
    volumes:
      - /var/run/docker.sock:/var/run/docker.sock
      - workspace-data:/workspace
      - openhands-state:/.openhands-state
    networks:
      - ai-agent-net
    depends_on:
      litellm:
        condition: service_healthy
      redis:
        condition: service_healthy

  # ─────────────────────────────────────────────
  # 6. OpenClaw 任务网关
  # ─────────────────────────────────────────────
  openclaw:
    image: openclaw/gateway:latest
    container_name: openclaw
    restart: unless-stopped
    ports:
      - "18789:18789"
    environment:
      - OPENCLAW_GATEWAY_TOKEN=${OPENCLAW_GATEWAY_TOKEN}
      - LLM_BASE_URL=http://litellm:4000
      - LLM_API_KEY=${LITELLM_MASTER_KEY}
      - LLM_MODEL=deepseek-chat
      - HEADLESS=true
      - NO_SANDBOX=true
      - REDIS_URL=redis://:${REDIS_PASSWORD}@redis:6379
    volumes:
      - ./config/openclaw:/root/.openclaw
      - workspace-data:/workspace
    networks:
      - ai-agent-net
    depends_on:
      - litellm
      - redis

  # ─────────────────────────────────────────────
  # 7. 源码初始化（一次性容器）
  # ─────────────────────────────────────────────
  workspace-init:
    image: alpine/git
    container_name: workspace-init
    environment:
      - GIT_REPO_URL=${GIT_REPO_URL}
      - GIT_TOKEN=${GIT_ACCESS_TOKEN}
    volumes:
      - workspace-data:/workspace
    command: >
      sh -c "
        if [ ! -d '/workspace/base-ry/.git' ]; then
          git clone http://oauth2:$$GIT_TOKEN@$$GIT_REPO_URL /workspace/base-ry &&
          echo '源码克隆完成'
        else
          cd /workspace/base-ry && git pull &&
          echo '源码更新完成'
        fi
      "
    networks:
      - ai-agent-net
    depends_on:
      - gitea
```

---

## 配置文件

### config/litellm_config.yaml

```yaml
model_list:
  - model_name: deepseek-chat
    litellm_params:
      model: deepseek/deepseek-chat
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600
      stream_timeout: 600

  - model_name: deepseek-reasoner
    litellm_params:
      model: deepseek/deepseek-reasoner
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

general_settings:
  master_key: os.environ/LITELLM_MASTER_KEY
  allowed_ips: ["0.0.0.0/0"]
```

### config/nginx/nginx.conf

```nginx
events { worker_connections 1024; }

http {
    upstream openhands { server openhands:3000; }
    upstream openclaw  { server openclaw:18789; }
    upstream gitea     { server gitea:3000; }

    server {
        listen 80;
        server_name openhands.local;
        location / {
            proxy_pass http://openhands;
            proxy_http_version 1.1;
            proxy_set_header Upgrade $http_upgrade;
            proxy_set_header Connection "upgrade";
            proxy_set_header Host $host;
        }
    }

    server {
        listen 80;
        server_name git.local;
        location / { proxy_pass http://gitea; }
    }
}
```

### .env

```bash
# DeepSeek API Key
DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx

# LiteLLM 内部 Key（各容器调用 LiteLLM 使用）
LITELLM_MASTER_KEY=sk-litellm-internal-2024

# OpenClaw 网关认证 Token（Java 后端调用时携带）
OPENCLAW_GATEWAY_TOKEN=your-secure-gateway-token

# Redis 密码
REDIS_PASSWORD=your-redis-password

# Gitea
GITEA_SECRET_KEY=your-gitea-secret-key
GIT_REPO_URL=gitea:3000/your-org/base-ry.git
GIT_ACCESS_TOKEN=your-gitea-access-token

# 服务器内网 IP
SERVER_IP=192.168.1.100

# Java 后端回调地址（Agent 完成后通知）
CALLBACK_URL=http://java-backend:8080/api/agent/callback
```

---

## Java 后端集成

### 触发任务（调用 OpenClaw）

```java
/**
 * AI Agent 任务触发服务
 */
@Service
public class AgentTaskService {

    @Value("${agent.openclaw.url}")
    private String openClawUrl;

    @Value("${agent.openclaw.token}")
    private String openClawToken;

    private final RestTemplate restTemplate;

    public AgentTaskService(RestTemplateBuilder builder) {
        // Agent 任务耗时较长，超时设置为 10 分钟
        this.restTemplate = builder
            .setConnectTimeout(Duration.ofSeconds(10))
            .setReadTimeout(Duration.ofMinutes(10))
            .build();
    }

    /**
     * 触发一键编写任务
     */
    public void triggerOneClickWrite(String pageCode, String pageTitle, String requirement) {
        String prompt = String.format("""
            请在 /workspace/base-ry 项目中执行一键编写任务。

            页面编码：%s
            页面标题：%s
            需求描述：%s

            执行步骤请参考：/workspace/base-ry/.agent/skills/vue-one-click-write/SKILL.md
            完成后请执行 git commit，并调用回调接口通知结果。
            """, pageCode, pageTitle, requirement);
        sendToOpenClaw(prompt);
    }

    /**
     * 触发静态转动态任务
     */
    public void triggerStaticToDynamic(String vuePath) {
        String prompt = String.format("""
            请在 /workspace/base-ry 项目中执行静态转动态任务。

            目标文件：%s

            执行步骤请参考：/workspace/base-ry/.agent/skills/vue-static-to-data-service/SKILL.md
            完成后请执行 git commit，并调用回调接口通知结果。
            """, vuePath);
        sendToOpenClaw(prompt);
    }

    private void sendToOpenClaw(String message) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(openClawToken);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(Map.of("message", message), headers);
        restTemplate.postForObject(
            openClawUrl + "/api/sessions/main/messages",
            entity,
            Map.class
        );
    }
}
```

### 接收回调并推送 WebSocket

```java
/**
 * Agent 执行结果回调接口
 */
@RestController
@RequestMapping("/api/agent")
public class AgentCallbackController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * 接收 Agent 完成回调，推送给前端用户
     */
    @PostMapping("/callback")
    public ResponseEntity<Void> callback(@RequestBody AgentCallbackDto dto) {
        messagingTemplate.convertAndSend(
            "/topic/agent-result/" + dto.getPageCode(),
            dto
        );
        return ResponseEntity.ok().build();
    }
}
```

---

## 部署步骤

```bash
# 1. 创建目录结构
mkdir -p /opt/ai-agent/config/{nginx,openclaw}
cd /opt/ai-agent

# 2. 上传以下文件到 /opt/ai-agent/
#    - docker-compose.yml
#    - .env
#    - config/litellm_config.yaml
#    - config/nginx/nginx.conf

# 3. 初始化源码（将 base-ry 推送到 Gitea 后执行）
docker compose run --rm workspace-init

# 4. 启动全部服务
docker compose up -d

# 5. 验证各服务健康状态
docker compose ps
curl http://localhost:4000/health                              # LiteLLM
curl http://localhost:3000/api/health                          # OpenHands
curl -H "Authorization: Bearer $OPENCLAW_GATEWAY_TOKEN" \
     http://localhost:18789/api/sessions                        # OpenClaw

# 6. 端到端测试（发一个简单任务）
curl -X POST http://localhost:18789/api/sessions/main/messages \
  -H "Authorization: Bearer your-secure-gateway-token" \
  -H "Content-Type: application/json" \
  -d '{"message": "列出 /workspace/base-ry/.agent/skills 下的所有技能"}'
```

---

## 端口与访问说明

| 服务 | 地址 | 说明 |
|------|------|------|
| OpenHands Web UI | `http://服务器IP:3000` | 可视化查看 Agent 执行过程 |
| OpenClaw 网关 | `http://服务器IP:18789` | Java 后端 HTTP 调用入口 |
| Gitea 仓库 | `http://服务器IP:3100` | 源码管理，查看 Agent 提交 |
| LiteLLM | `http://服务器IP:4000` | LLM 代理，仅内部访问 |
| Redis | `服务器IP:6379` | 仅内部访问 |

---

## 内网 + 无公网场景处理

若服务器完全内网，无法访问 `api.deepseek.com`：

```
方案A（推荐）：公网机器部署 LiteLLM 做中转
  - 在有公网的机器（如本地 Mac）部署 LiteLLM
  - 内网服务器 LLM_BASE_URL=http://公网机器IP:4000
  - 内网服务器只需单向访问公网 LiteLLM，无需开放入站

方案B：内网 HTTP 代理
  - 配置 HTTP_PROXY / HTTPS_PROXY 环境变量
  - 通过内网代理服务器转发 DeepSeek 请求

方案C：本地模型（完全离线）
  - 部署 Ollama + DeepSeek-R1 蒸馏版
  - 需要 GPU 服务器（至少 24GB 显存）
  - litellm_config.yaml 的 api_base 改为 http://ollama:11434
```

---

## 与现有在线模式的对比

| 对比维度 | 当前在线模式 | 服务器 Agent 模式 |
|---------|------------|----------------|
| **代码质量** | 单次推理，质量一般 | 多步骤 Agent 循环，质量高 |
| **上下文** | 有限 token 窗口 | 完整源码 + 数据库元数据 |
| **Skill 复用** | 需在 prompt 里塞内容 | 直接读取 .agent/skills/ 文件 |
| **SQL 执行** | 后端中转 | Agent 直接执行 |
| **验证能力** | 无法验证 | 可运行 npm build / 截图验证 |
| **成本** | 每次调大模型 | DeepSeek API 极便宜 |
| **并发** | 高并发 | 单 session，需扩展 |
