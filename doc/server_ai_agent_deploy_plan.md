# Linux 服务器轻量级 AI Agent 部署方案

> **定位**：专注于"项目架构扫描"与"SQL/Vue 自动生成落库"
> **特点**：无需 Git/Gitea 依赖 / 宿主机源码直挂 / 页面锁 + 全局并发闸门 / Claude Code CLI 直接执行 skill / prompt 短路 skill 的交互式门禁

---

## 一、 总体架构

```
                        前端 / 低代码平台
                               │
                  ┌────────────▼────────────┐
                  │  Java 后端 (huidiandian) │
                  │  并发控制 / 任务提交/ 回调  │
                  └────────────┬────────────┘
                               │ ProcessBuilder 执行 CLI
                  ┌────────────▼────────────┐
                  │  工作容器 (claude-code)   │
                  │  ┌─────────────────────┐ │
                  │  │ 挂载 /workspace      │ │── Bind Mount ───▶ 宿主机 /data/projects/base-ry
                  │  │ Claude Code CLI       │ │
                  │  │ 执行 skill + prompt   │ │
                  │  │ 直连数据库落库 SQL     │ │
                  │  └─────────┬───────────┘ │
                  └────────────┼─────────────┘
                               │ Anthropic API
                  ┌────────────▼────────────┐
                  │  LiteLLM Proxy (4000)    │
                  │  /v1/messages 端点        │
                  │  协议转换 + 统一代理       │
                  └────────────┬────────────┘
                               │ OpenAI 格式
                  ┌────────────▼────────────┐
                  │   DeepSeek / 自建模型    │
                  └─────────────────────────┘

调用链：Java ──(ProcessBuilder)──▶ Claude Code CLI ──(Anthropic API)──▶ LiteLLM ──▶ DeepSeek/自建
结果链：Claude Code CLI exit code ──▶ Java 校验 staging 产物并移入 ──▶ 更新 Redis 状态 ──▶ SSE 通知前端
```

**职责说明：**

| 组件 | 职责 | 不负责 |
|------|------|--------|
| **Java 后端** | 页面锁校验（独立 Redis）、通过 ProcessBuilder 调用 CLI、解析 exit code、回调通知前端 | 不直接操作模型 API |
| **工作容器** | Claude Code CLI 加载挂载的源码，执行 skill 指令 + prompt，产物落盘到 `.agent-staging/{taskId}/` | 不分配锁、不管理队列、不直写目标目录 |
| **LiteLLM** | `/v1/messages` 端点接收 Claude Code 请求，统一代理转发至 DeepSeek/自建模型 | 不执行业务逻辑 |
| **Agent Redis** | 分布式页面锁 + 任务状态追踪，与项目业务 Redis 物理隔离 | — |

---

## 二、 核心改进点（相比 Web Agent 方案）

1. **CLI 调用代替 Web Agent 链**：放弃 OpenHands + OpenClaw 的多层 HTTP 转发。Java 通过 ProcessBuilder 直接执行 `claude` 命令，3 个容器解决全部问题，故障面大幅缩小。
2. **去 Git 化 + CLI 原生操作**：放弃 Gitea / Git 分支管理。Docker 容器通过 Bind Mount 直接映射宿主机源码，Claude Code CLI 原地读写文件。
3. **原生 skill 体系**：Claude Code CLI 天然支持 CLAUDE.md、skill 文件、MCP 工具、subagent，与项目已有的 `.claude/skills/`、`.agent/skills/` 目录无缝对接。
4. **LiteLLM 统一 LLM 接入**：提供 `/v1/messages` 端点供 Claude Code 调用，同时支持 DeepSeek API 直连和自建模型的 OpenAI ↔ Anthropic 协议转换。
   > 注意区分：LiteLLM 的 `/anthropic/*` 是**透传**端点，会把请求原样转发到 `api.anthropic.com`，不做协议转换。做转换的是根路径下的 `/v1/messages`，因此 `ANTHROPIC_BASE_URL` 只能填到根路径。
5. **独立 Redis + Lettuce Lua 脚本的页面级隔离队列**：
   - Agent 专用 Redis 实例（`6380`），与项目业务 Redis（`6379`）物理隔离。
   - 使用项目既有的 `RedisTemplate` + Lua 脚本，不引入额外依赖。
   - 页面级粒度锁：阻止同一 `page_code` 并发修改，不同页面互不阻塞。
6. **容器安全加固**：工作容器仅挂载源码目录，不挂载 `docker.sock`；写入路径白名单校验，目标路径由后端按 `pageId` 从数据库推导，不接受前端传入。
7. **内置容错**：任务以**新建产物为主**，失败时按产物清单清理本次新建文件（而非还原 `.bak`）+ SQL 事务包裹 + 锁 TTL 自动过期 + 僵尸任务定时清理。
8. **任务状态可观测**：PENDING → RUNNING → SUCCESS/FAILED 全生命周期追踪，含失败原因，Redis 持久化，提供监控端点。
9. **Skill 门禁适配（CRITICAL）**：项目 skill 含大量面向人工交互的 STOP 门禁（等待用户确认数据库、读 `pageList.md`、浏览器测试），而 `claude -p` 是**一次性无人值守**模式，无交互通道。必须在 prompt 中显式短路这些门禁，否则任务必然卡死或违规跳过（详见 5.4）。
10. **运行时依赖预检**：提交任务前校验工作容器存活、`claude` / `python3` / `pymysql` 可用，避免任务跑到中途才因缺依赖失败。
11. **日志脱敏**：skill 示例代码含明文数据库账号密码（如 `pymysql.connect(password='root')`），Agent 会照此执行，输出经脱敏后才推送前端。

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
      # 镜像内无 curl，用自带 python 探活；/health 需鉴权，改用 /health/liveliness
      test: ["CMD", "python", "-c", "import urllib.request; urllib.request.urlopen('http://localhost:4000/health/liveliness')"]
      interval: 30s
      timeout: 10s
      retries: 3

  # 2. Redis —— Agent 专用（页面锁 + 任务状态，端口 6380）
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

  # 3. 工作容器 —— Claude Code CLI 执行 skill + prompt
  # 镜像需在联网环境预先构建（docker build -t claude-code-worker:latest ./claude-code），
  # 再 docker save/load 导入到内网环境。Dockerfile 见 3.1 节。
  claude-code:
    image: claude-code-worker:latest
    container_name: claude-code-worker
    restart: unless-stopped
    environment:
      # 指向 LiteLLM 根路径：其 /v1/messages 做 Anthropic → 后端模型的协议转换。
      # 不能用 /anthropic，那是透传到 api.anthropic.com 的 passthrough 端点。
      - ANTHROPIC_BASE_URL=http://litellm:4000
      - ANTHROPIC_AUTH_TOKEN=${LITELLM_MASTER_KEY}
      - ANTHROPIC_MODEL=deepseek-v4-pro
      - ANTHROPIC_DEFAULT_OPUS_MODEL=deepseek-v4-pro
      - ANTHROPIC_DEFAULT_SONNET_MODEL=deepseek-v4-pro
      - ANTHROPIC_DEFAULT_HAIKU_MODEL=deepseek-v4-flash
      - CLAUDE_CODE_SUBAGENT_MODEL=deepseek-v4-flash
      - CLAUDE_CODE_EFFORT_LEVEL=max
      - CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1
      # 数据库连接（Agent 直连落库 SQL）
      - DB_HOST=${DB_HOST}
      - DB_PORT=${DB_PORT}
      - DB_USER=${DB_USER}
      - DB_PASSWORD=${DB_PASSWORD}
      - DB_NAME=${DB_NAME}
    volumes:
      # 挂载宿主机源码
      - ${HOST_SOURCE_PATH}:/workspace/base-ry
    networks:
      - ai-agent-net
    depends_on:
      litellm:
        condition: service_healthy
      redis:
        condition: service_healthy
    # 保持运行，等待 Java 通过 docker exec 调用
    entrypoint: ["tail", "-f", "/dev/null"]

volumes:
  redis_data:
```

### 3.1 工作容器 Dockerfile（仅用于构建，不参与部署）

> **该 Dockerfile 仅在联网环境下构建镜像时使用。** 构建完毕后通过 `docker save/load` 导入到内网环境，compose 中直接引用 `image: claude-code-worker:latest`。

```dockerfile
# claude-code/Dockerfile
FROM node:22-bookworm-slim

# 安装 Claude Code CLI
RUN npm install -g @anthropic-ai/claude-code

# 安装数据库客户端与 Python 环境（Agent 直连数据库落库 SQL）
# Debian bookworm 无 mysql-client 包，default-mysql-client 提供兼容的 mysql 命令
# python3 + pymysql 为 skill 硬依赖，缺失会导致大体积源码入库与列名校验步骤直接失败
RUN apt-get update && apt-get install -y --no-install-recommends \
    default-mysql-client \
    python3 \
    python3-pymysql \
    curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

# Claude Code 禁止 root 使用 --dangerously-skip-permissions，改用基础镜像自带的 node 用户
USER node
```

> `USER node` 不可省略。容器默认以 root 运行，而 Claude Code 会拒绝 root 身份下的 `--dangerously-skip-permissions`，直接报错退出。声明后 `docker exec` 默认即以 `node`（uid 1000）执行，Java 侧无需附加 `-u` 参数。

> **`python3` + `pymysql` 不可省略。** 项目 skill（如 `.agent/skills/suite-development`）在以下步骤强制要求 Python pymysql，缺失即卡死或交付残缺产物：
>
> | Skill 步骤 | 用途 | 缺失后果 |
> |-----------|------|---------|
> | 约束 7.1 / 第六步 | `vue_source` >10KB 时直接 UPDATE 入库 | Vue 源码普遍超 10KB，用 `mysql -e` 拼超长转义 SQL 极易失败 |
> | 规则 14 | `SHOW FULL COLUMNS` 批量获取物理列名 | 无法完成物理表双重校验，SQL 引用错误列名 |
> | 第三步第 6 条 | Groovy SQL 交叉验证（`EXPLAIN`） | 跳过验证直接入库，运行期报列名不存在 |
>
> 若基础镜像源无 `python3-pymysql`，改用 `pip3 install --break-system-packages pymysql`（须在 `USER node` 之前执行）。

**联网环境构建命令：**

```bash
cd /opt/ai-agent
docker build -t claude-code-worker:latest ./claude-code
```

---

## 四、 配置文件

### 4.1 LiteLLM 配置 (`config/litellm_config.yaml`)

```yaml
model_list:
  # DeepSeek API（Anthropic 兼容格式，Claude Code 直连时用）
  - model_name: deepseek-chat
    litellm_params:
      model: deepseek/deepseek-chat
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

  # 与 compose 中 ANTHROPIC_MODEL / ANTHROPIC_DEFAULT_* 对齐的别名，缺失会导致模型找不到
  - model_name: deepseek-v4-pro
    litellm_params:
      model: deepseek/deepseek-chat
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

  # flash 暂映射到 deepseek-chat；若后续有官方 flash/轻量模型 ID，可在此替换
  - model_name: deepseek-v4-flash
    litellm_params:
      model: deepseek/deepseek-chat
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
  anthropic_endpoint: true
```

> `/v1/messages` 是 LiteLLM 原生提供的 Anthropic 协议入口，Claude Code 请求经此转换后发往 `model_list` 中匹配的后端。

### 4.2 环境变量 (`.env`)

```bash
# DeepSeek API 密钥
DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxx

# 内部认证 Token（LiteLLM + Claude Code 共用）
LITELLM_MASTER_KEY=sk-litellm-internal-key

# Agent 专用 Redis 密码
REDIS_PASSWORD=your-agent-redis-password

# 宿主机源码路径（Agent 工作目录）
HOST_SOURCE_PATH=/data/projects/base-ry

# Java 后端地址（供 Agent 容器回调或 Java 端 docker exec 使用）
JAVA_HOST=host.docker.internal
JAVA_PORT=8080

# 数据库配置（Agent 直连落库）
DB_HOST=192.168.1.100
DB_PORT=3306
DB_USER=root
DB_PASSWORD=your-db-password
DB_NAME=huidiandian_db
```

### 4.3 Agent Redis 配置类（Java 侧）

```java
package com.huidiandian.ai.config;

import com.alibaba.fastjson2.support.spring6.data.redis.FastJson2JsonRedisSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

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
}
```

`application.yml` 对应配置：

```yaml
agent:
  redis:
    host: ${AGENT_REDIS_HOST:localhost}
    port: ${AGENT_REDIS_PORT:6380}
    password: ${AGENT_REDIS_PASSWORD:}
    database: 0
```

---

## 五、 Java 后端核心实现

### 5.1 技术选型

- **分布式锁**：`RedisTemplate` + Lua 脚本（与项目 `LowcodeConcurrencyGate` 一致），不引入 Redisson
- **CLI 调用**：`ProcessBuilder` 执行 `docker exec claude-code-worker claude -p "..."`，解析 exit code
- **Key 前缀**：统一 `lc:agent:*`

| Key 模式 | 用途 |
|----------|------|
| `lc:agent:lock:page:{appKey}:{pageCode}` | 页面互斥锁（`SET NX EX`） |
| `lc:agent:task:status:{taskId}` | 任务状态（Hash，含 `errorMessage`） |

#### 提交参数与路径推导

提交请求只接受**页面标识**，不接受前端传入文件路径：

| 参数 | 必填 | 说明 |
|------|------|------|
| `pageId` | 是 | `sys_lc_page_source.id`，后端据此查库推导路径，并作为数据服务 `page_id` 注入 prompt |
| `appKey` | 否 | 子系统标识，空/`master` 归一为 `main`，决定目标库 `db_{appKey}` |
| `taskType` | 是 | 白名单枚举，决定使用哪个 skill |

> **不再接收前端 `vuePath`。** 原实现由前端 `buildVuePath()` 拼路径后传给后端执行，后端仅做字符黑名单（挡 `..`、`;`、`|`、`$`），等于让客户端决定服务端写哪个文件——构造请求即可让 Agent 改写 `pom.xml` 或 `application.yml`。改为后端按 `pageId` 查 `terminal_type` / `model_table_name` / `page_code` 推导，前端传的路径仅用于界面展示。

#### 写入路径白名单

skill 的产物分散在四类目录，白名单需全部覆盖，缺一即被误挡：

| 产物 | 路径模式 |
|------|---------|
| 页面源码 | `huidiandian-ui/src/views/{pc,mobile}/dynamic/{folder}/{pageCode}.vue` |
| 数据服务 SQL | `dataServiceSql/{pageCode}.sql` |
| Groovy 脚本 | `groovyScripts/{pageCode}.groovy` |
| 组件抽离文档 | `lowCodeComponents/{pageCode}_components_plan.md` |

校验规则：解析为规范路径（`toRealPath` 消除 `..` 与符号链接）后，必须落在上述前缀之内且位于 `workdir` 之下，否则直接拒绝提交。

### 5.2 页面级隔离队列 + CLI 执行

```java
package com.huidiandian.ai.service.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Service
public class AgentTaskQueueManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskQueueManager.class);

    // ---------- Key 前缀 ----------
    private static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";
    private static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";

    // ---------- Lua 脚本 ----------
    private static final String PAGE_LOCK_ACQUIRE = ""
            + "if redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', tonumber(ARGV[2])) then "
            + "  return 1 else return 0 end";
    private static final String PAGE_LOCK_RELEASE = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "  return redis.call('DEL', KEYS[1]) else return 0 end";

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${agent.claude.container:claude-code-worker}")
    private String containerName;

    @Value("${agent.claude.workdir:/workspace/base-ry}")
    private String workDir;

    @Value("${agent.page-lock.ttl-seconds:600}")
    private int pageLockTtlSeconds;

    @Value("${agent.claude.timeout-seconds:900}")
    private int claudeTimeoutSeconds;

    private final DefaultRedisScript<Long> acquireLockScript = new DefaultRedisScript<>(PAGE_LOCK_ACQUIRE, Long.class);
    private final DefaultRedisScript<Long> releaseLockScript = new DefaultRedisScript<>(PAGE_LOCK_RELEASE, Long.class);

    /** 页面级隔离队列 */
    private final ConcurrentHashMap<String, ExecutorService> pageQueues = new ConcurrentHashMap<>();

    private ExecutorService getOrCreatePageQueue(String queueKey) {
        return pageQueues.computeIfAbsent(queueKey, k ->
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "agent-task-" + k);
                    t.setDaemon(true);
                    return t;
                }));
    }

    /**
     * 提交 AI 任务
     */
    public String submitTask(String appKey, String pageCode, String vuePath, String taskType) {
        String taskId = UUID.randomUUID().toString().substring(0, 8);
        String normalizedAppKey = normalizeAppKey(appKey);
        String lockKey = KEY_PAGE_LOCK_PREFIX + normalizedAppKey + ":" + pageCode;
        String lockToken = taskId;

        // 1. Lua 原子获取页面锁
        Long acquired = redisTemplate.execute(acquireLockScript,
                Collections.singletonList(lockKey), lockToken, pageLockTtlSeconds);
        if (acquired == null || acquired != 1L) {
            throw new RuntimeException("页面 [" + pageCode + "] 正处于 AI 任务执行中，请稍后重试！");
        }

        // 2. 记录初始状态
        recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "PENDING");

        // 3. 加入页面队列执行
        String queueKey = normalizedAppKey + ":" + pageCode;
        pageQueues.computeIfAbsent(queueKey, k ->
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "agent-task-" + k);
                    t.setDaemon(true);
                    return t;
                })).submit(() -> {
            try {
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "RUNNING");
                executeClaudeTask(taskId, normalizedAppKey, pageCode, vuePath, taskType);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "SUCCESS");
            } catch (Exception e) {
                log.error("Agent 任务失败: taskId={}, pageCode={}", taskId, pageCode, e);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "FAILED");
            } finally {
                releasePageLock(lockKey, lockToken);
            }
        });

        return taskId;
    }

    public Map<Object, Object> getTaskStatus(String taskId) {
        return redisTemplate.opsForHash().entries(KEY_TASK_STATUS_PREFIX + taskId);
    }

    // ---------- 核心：ProcessBuilder 调用 Claude Code CLI ----------

    private void executeClaudeTask(String taskId, String appKey, String pageCode,
                                    String vuePath, String taskType) throws Exception {
        String prompt = buildPrompt(taskId, pageCode, vuePath, taskType);

        // 通过 docker exec 在工作容器中执行 claude 命令
        List<String> command = List.of(
                "docker", "exec",
                "-w", workDir,
                containerName,
                "claude", "-p", prompt,
                "--output-format", "text",
                "--max-turns", "50",
                "--dangerously-skip-permissions"
        );

        log.info("执行 Claude Code CLI: taskId={}", taskId);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);

        Process process = pb.start();
        StringBuilder output = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        boolean finished = process.waitFor(claudeTimeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("Claude Code 执行超时 (" + claudeTimeoutSeconds + "s)");
        }

        int exitCode = process.exitValue();
        log.info("Claude Code 执行完成: taskId={}, exitCode={}", taskId, exitCode);

        if (exitCode != 0) {
            throw new RuntimeException("Claude Code 异常退出, exitCode=" + exitCode
                    + ", output=" + output.substring(Math.max(0, output.length() - 500)));
        }
    }

    // ---------- 内部方法 ----------

    private void releasePageLock(String lockKey, String lockToken) {
        try {
            redisTemplate.execute(releaseLockScript,
                    Collections.singletonList(lockKey), lockToken);
        } catch (Exception e) {
            log.warn("释放页面锁失败: key={}", lockKey, e);
        }
    }

    private void recordTaskStatus(String taskId, String appKey, String pageCode,
                                  String taskType, String status) {
        String key = KEY_TASK_STATUS_PREFIX + taskId;
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("appKey", appKey);
        fields.put("pageCode", pageCode);
        fields.put("taskType", taskType);
        fields.put("status", status);
        fields.put("updatedAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, Duration.ofHours(24));
    }

    private String buildPrompt(String taskId, String pageCode, String vuePath, String taskType) {
        if ("STATIC_TO_DYNAMIC".equals(taskType)) {
            return String.format("""
                    请对项目执行【静态转动态】任务。
                    目标 Vue 文件：%s
                    参考 skill：.claude/skills/vue-static-to-data-service/SKILL.md
                    要求：
                    1. 修改前先备份：cp {原文件} {原文件}.bak.%s
                    2. 扫描该 Vue 文件的静态 Mock 数据与后端结构
                    3. 生成 SysLcDataService 落库 SQL 并写入 dataServiceSql/%s.sql
                    4. SQL 执行前使用 START TRANSACTION，执行完毕后 COMMIT，失败则 ROLLBACK
                    5. 将 Vue 中的静态数据替换为 API 异步调用
                    """, vuePath, taskId, pageCode);
        } else {
            return String.format("""
                    请对项目执行【一键编写】任务。
                    页面编码：%s，目标路径：%s
                    参考 skill：.claude/skills/vue-one-click-write/SKILL.md
                    要求：
                    1. 修改前先备份：cp {原文件} {原文件}.bak.%s
                    2. 所有数据库写入操作包裹在事务中 (START TRANSACTION / COMMIT / ROLLBACK)
                    """, pageCode, vuePath, taskId);
        }
    }

    private String normalizeAppKey(String appKey) {
        if (appKey == null || appKey.isEmpty() || "master".equals(appKey)) {
            return "main";
        }
        return appKey;
    }
}
```

### 5.3 回调接收 Controller

```java
package com.huidiandian.ai.controller;

import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/agent/task")
public class AgentTaskCallbackController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    /**
     * 前端轮询查询任务状态
     */
    @GetMapping("/status/{taskId}")
    public Map<Object, Object> getStatus(@PathVariable String taskId) {
        return taskQueueManager.getTaskStatus(taskId);
    }
}
```

### 5.4 Skill 门禁适配（CRITICAL）

项目 skill 是按**人机交互式开发**写的，含多个 `[STOP]` / `BLOCKING` 门禁；而 `claude -p` 是一次性无人值守执行，没有交互通道。两者直接对接时，Agent 只有两种结局：**卡在门禁上空转到 `--max-turns` 耗尽**，或**违反 skill 最高优先级禁令自行猜测继续**。

以 `.agent/skills/suite-development` 为例，需要在 prompt 中短路的门禁：

| 门禁 | Skill 原始要求 | 无人值守下的后果 | 适配方式 |
|------|--------------|----------------|---------|
| **G1** 目标库确认 | 列出 `sys_app` 子应用，**等待用户明确文字确认**，未确认前禁止一切后续步骤 | 提问后无人应答，空转至轮次耗尽 | prompt 显式声明目标库已由平台确认、**视为 G1 已通过**，禁止再向用户询问 |
| **G0** 需求来源 | 读 `pageList.md` 提取「功能需求说明」，读不到即 `[STOP]` 终止 | 编辑器进来的 `pageCode` 未必登记在 `pageList.md` 中，直接终止 | 将 `sys_lc_page_source.page_description`（需求分析产物）注入 prompt，声明以此为需求来源 |
| **G5** 浏览器测试 | 用 `browser_subagent` 打开页面验证渲染与 CRUD，未通过禁止宣告完成 | 容器无 Chromium / Playwright / browser MCP，门禁无法通过 | 降级为 `curl` 带 `X-App-Id` 验证数据服务接口返回（容器已装 `curl`） |

> **G5 为何不装浏览器**：装 Playwright + Chromium 会让镜像增大数百 MB，离线部署包（`docker save` 的 tar）随之膨胀，内网交付成本明显上升。接口级验证已能覆盖「数据服务是否落库生效」这一核心目标，页面渲染问题留给人工确认。

prompt 中的门禁声明示意（与具体 skill 无关的通用前提）：

```text
【执行模式】本次为无人值守一次性执行，无交互通道，禁止向用户提问或等待确认。
【G1 已通过】目标数据库为 {dbName}（子系统 {appKey}），已由平台确认，直接进入后续步骤。
【G0 需求来源】页面需求说明见下方「需求分析」段落，以此为准，不必读取 pageList.md。
【G5 降级】容器内无浏览器，改用 curl 带 X-App-Id 验证数据服务接口返回正确即视为通过。
【数据服务归属】所有 sys_lc_data_service 记录的 page_id 必须为 {pageId}，禁止占位符。
```

> 上述前提目前写在 `buildPrompt` 中；**提示词模板外挂化与变量注入体系另行处理**，本节只约定必须声明哪些前提。

#### Redis 数据服务缓存清理

`suite-development` 未包含数据服务缓存清理步骤（`lowcode-static-to-dynamic` 的 10.2 有）。落库成功但缓存未清时，接口仍返回旧结果，表现为「任务成功但页面数据没变」。在 prompt 的落库步骤后追加清缓存要求，并在 `curl` 验证前执行。

---

## 六、 容错与回滚机制

### 6.1 产物保护：新建为主，失败即清理

本方案任务**以新建产物为主**，而非修改既有文件。原设计的 `.bak` 备份还原在此场景下是空转——新建文件不存在 `.bak`，`find -name '*.bak.{taskId}'` 匹配不到任何东西，失败时真正留在磁盘上的是**半成品新文件**和**写了一半的 SQL 脚本**，恰恰无人清理。

因此容错方向反转为：**产物先落临时目录，校验通过再移入目标位置**。

```text
/workspace/base-ry/.agent-staging/{taskId}/
  ├── page.vue                     → huidiandian-ui/src/views/.../{pageCode}.vue
  ├── dataServiceSql/{pageCode}.sql
  ├── groovyScripts/{pageCode}.groovy
  └── lowCodeComponents/{pageCode}_components_plan.md
```

| 阶段 | 动作 |
|------|------|
| 执行中 | Agent 只写 `.agent-staging/{taskId}/`，目标目录保持不变 |
| 成功 | Java 校验产物完整性（Vue 含 `<template>`/`<script>`/`<style>` 三段）后原子移入目标路径 |
| 失败 / 超时 / 取消 | 直接删除整个 `.agent-staging/{taskId}/`，目标目录零污染 |

> **降级方案**：若 skill 流程要求原地写入（例如需要 `import` 相对路径校验、或 skill 内已固化落盘路径），则改为让 Agent 在完成时输出**本次新建文件清单**，Java 失败时按清单逐个删除。此方案依赖 Agent 如实上报，可靠性弱于临时目录，仅作兜底。

**目标文件已存在时的冲突策略**（现状是静默覆盖，重复执行一次即冲掉上次结果）：

| 策略 | 行为 | 适用 |
|------|------|------|
| `reject`（默认） | 目标文件已存在则拒绝提交，提示改用「继续优化」 | 防误覆盖 |
| `overwrite` | 覆盖前先归档到 `.agent-archive/{taskId}/` | 明确要重做 |

对应 skill 规则 10（新建页面才重写样式、已有页面禁改样式），Java 侧需把「该文件是否已存在」作为事实写进 prompt，否则 Agent 无从判断自己处于新建还是修改场景。

### 6.2 SQL 事务保护

Prompt 中要求所有 DB 写入包裹在事务中：

```sql
START TRANSACTION;
INSERT INTO sys_lc_data_service (...) VALUES (...);
INSERT INTO sys_lc_data_service_field (...) VALUES (...);
COMMIT;  -- 或 ROLLBACK;
```

### 6.3 超时、并发与僵尸任务清理

页面锁通过 Lua `SET NX EX` 设置 TTL，到期自动释放；**锁 TTL 必须覆盖完整执行窗口**，否则任务仍在跑时锁已过期，同页会被二次提交。代码侧取 `max(ttl, timeout + 60)` 兜底。

```yaml
agent:
  page-lock:
    # 须 ≥ claude.timeout-seconds + 余量
    ttl-seconds: 3900
  claude:
    # 全栈套件开发（Vue + Groovy + SQL + 校验 + 验证）远超 15 分钟，按长任务放宽
    timeout-seconds: 3600
    # 11 步流程 + 6 道门禁，50 轮通常在写 Groovy 阶段即耗尽
    max-turns: 200
    container: claude-code-worker
    workdir: /workspace/base-ry
    # SSE 连接超时须大于任务超时，否则 done 事件发不出去
    sse-timeout-ms: 3900000
  concurrency:
    # 全局并发上限：不同页面并行时的总闸门，按机器 CPU/内存设定
    max-concurrent-tasks: 4
    queue-capacity: 16
    # 页面队列空闲回收时长，防止线程池随页面数无限增长
    page-queue-idle-seconds: 300
  produce:
    # 目标文件已存在时的策略：reject | overwrite
    conflict-policy: reject
    staging-dir: .agent-staging
```

#### 超时与轮次为何要放宽

| 原配置 | 问题 | 调整后 |
|-------|------|-------|
| `timeout-seconds: 900` | 15 分钟；同类任务在 OpenClaw 侧配的是 30–60 分钟（`read-timeout 1800` / `call-timeout 3600`） | `3600` |
| `--max-turns 50` | `suite-development` 有 11 步 + 6 门禁，含两道元数据校验、SQL 交叉验证、样式重写 | `200` |
| `SseEmitter(900_000L)` 硬编码 | 与任务超时相等，且超时后还要 `destroyForcibly` + `waitFor(10)` + `join(5)`，`done` 必然丢失 | 可配，`timeout + 300` |

#### 并发控制的两层结构

原设计中「页面级隔离队列」实际不生效：`submitTask` 先抢 Redis 锁，抢不到直接抛异常，抢到才入队，因此每个页面队列里永远只有一个任务，**排队从不发生**，真正起作用的是互斥拒绝。同时每个 `appKey:pageCode` 会创建一个常驻单线程池且**从不回收**，跑过 N 个页面就残留 N 个线程池。

修正为两层：

| 层 | 作用 | 实现 |
|----|------|------|
| 页面互斥 | 同一页面同时只允许一个任务 | Redis Lua `SET NX EX`（跨 Java 实例有效） |
| 全局并发 | 限制同时运行的 CLI 进程总数 | 共享有界线程池 `max-concurrent-tasks` + `queue-capacity`，满则拒绝并提示 |

页面级单线程池整体移除；若保留则须按 `page-queue-idle-seconds` 定时清理空闲池。

> 不设全局闸门时，10 人同时提交 10 个不同页面即 10 个 Claude 进程并行，叠加 Python 校验与 mysql 客户端，容器 CPU/内存会被打满，所有任务一起变慢直至超时。

定时清理标记为 RUNNING 超过 30 分钟的僵尸任务：

```java
@Scheduled(fixedDelay = 300000)
public void cleanStaleTaskStatus() {
    try (var cursor = redisTemplate.scan(
            ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").count(100).build())) {
        while (cursor.hasNext()) {
            String key = cursor.next();
            Object status = redisTemplate.opsForHash().get(key, "status");
            if ("RUNNING".equals(status)) {
                Object updatedAt = redisTemplate.opsForHash().get(key, "updatedAt");
                if (isStale(updatedAt, Duration.ofMinutes(30))) {
                    redisTemplate.opsForHash().put(key, "status", "TIMEOUT");
                    log.warn("标记超时任务: {}", key);
                }
            }
        }
    }
}
```

### 6.4 故障恢复流程

```
Claude Code CLI 执行超时/崩溃
        │
        ▼
Java ProcessBuilder 超时 (agent.claude.timeout-seconds)
        │
        ▼
process.destroyForcibly()  kill 容器内 claude 进程
        │
        ▼
1. 删除 .agent-staging/{taskId}/ 全部半成品产物
2. 释放 Redis 页面锁
3. 任务状态置 TIMEOUT/FAILED，写入 errorMessage
4. SSE 推送 done 事件通知前端
```

> `destroyForcibly()` 杀掉的是宿主机上的 `docker exec` 客户端进程，**容器内的 `claude` 进程可能仍在运行**并继续写文件。收尾时须追加 `docker exec {container} pkill -f "claude -p"`（或按 `--session-id` 精确匹配）确保真正终止，否则被杀任务的残留进程会与下一个任务争抢同一页面。

### 6.5 任务取消

现状只有前端「断开日志」，仅关闭本页 SSE 订阅，后台任务照跑——一个跑错方向的任务只能等到超时。补充服务端取消能力：

| 要素 | 做法 |
|------|------|
| 进程句柄 | `taskId → Process` 注册到 `ConcurrentHashMap`，任务收尾时移除 |
| 取消接口 | `POST /api/agent/task/{taskId}/cancel`，置取消标志 → `destroyForcibly()` → `pkill` 容器内进程 |
| 收尾 | 与失败路径一致：清 staging 目录、释放页面锁、状态置 `CANCELLED`、SSE 发 `done` |
| 幂等 | 任务已结束时返回「任务不存在或已结束」，不报错 |

## 七、 监控与健康检查

### 7.1 服务健康检查

| 服务 | 健康检查 | 间隔 |
|------|---------|------|
| LiteLLM | `GET /health/liveliness` | 30s |
| Redis | `PING` | 10s |
| Claude Code 工作容器 | 进程存活（容器 running） | — |

#### 提交前运行时依赖预检

任务动辄执行数十分钟，若因缺依赖失败，用户看到的只是一串没头没尾的日志。提交任务前做一次快速预检，任一项不通过即拒绝提交并给出明确原因：

| 检查项 | 命令 | 缺失后果 |
|-------|------|---------|
| 容器存活 | `docker inspect -f {{.State.Running}} claude-code-worker` | `docker exec` 直接失败 |
| CLI 可用 | `claude --version` | 无法执行任何任务 |
| Python | `python3 -V` | skill 大体积源码入库步骤失败 |
| pymysql | `python3 -c "import pymysql"` | 同上，且列名校验、`EXPLAIN` 验证无法执行 |
| 数据库连通 | `mysql -h$DB_HOST -e "SELECT 1"` | 落库步骤到最后一步才失败 |

预检结果可缓存 30 秒，避免高频提交时反复 `docker exec`。

### 7.2 任务状态监控

```java
@RestController
@RequestMapping("/api/agent/monitor")
public class AgentMonitorController {

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @GetMapping("/running-tasks")
    public List<Map<Object, Object>> getRunningTasks() {
        List<Map<Object, Object>> tasks = new ArrayList<>();
        try (var cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").build())) {
            while (cursor.hasNext()) {
                Map<Object, Object> entry = redisTemplate.opsForHash().entries(cursor.next());
                Object status = entry.get("status");
                if ("RUNNING".equals(status) || "PENDING".equals(status)) {
                    tasks.add(entry);
                }
            }
        }
        return tasks;
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        long total = 0, running = 0, locks = 0;
        try (var cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").build())) {
            while (cursor.hasNext()) {
                total++;
                if ("RUNNING".equals(redisTemplate.opsForHash().get(cursor.next(), "status"))) running++;
            }
        }
        try (var cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_PAGE_LOCK_PREFIX + "*").build())) {
            while (cursor.hasNext()) { cursor.next(); locks++; }
        }
        return Map.of("totalTasks24h", total, "runningTasks", running, "activeLocks", locks);
    }
}
```

### 7.3 建议告警指标

| 指标 | 告警条件 |
|------|---------|
| 任务成功率 | < 80%（最近 1 小时） |
| 任务平均耗时 | > 15 分钟 |
| 队列积压 | PENDING > 5 |
| 容器存活 | 任一容器 unhealthy |
| LiteLLM API 延迟 | P99 > 30s |

---

## 八、 实时日志 SSE 推送

> 将 Claude Code CLI 的执行日志**逐行实时推送**到前端页面，让用户看到 AI 的思考与操作过程。

### 8.1 推送方式选型

| 方式 | 适用场景 | 复杂度 |
|------|---------|--------|
| **SSE（推荐）** | 单向服务推流，前端只读日志 | 低 |
| **WebSocket** | 双向交互（如前端发命令） | 中 |
| **前端短轮询** | 兜底降级方案 | 低（体验差） |

推荐 SSE：日志推送是单向的，SSE 比 WebSocket 轻量，Spring MVC 原生支持，无需额外依赖。

### 8.2 关键前提：启用 Claude Code 流式输出

```bash
# --output-format stream-json 会逐行输出结构化 JSON 事件流
# -p 模式下 stream-json 必须搭配 --verbose，否则 CLI 直接报错退出
claude -p "..." --output-format stream-json --verbose --max-turns 50 --dangerously-skip-permissions
```

每行输出示例：

```json
{"type":"assistant","message":{"content":[{"type":"text","text":"正在分析文件结构..."}]}}
{"type":"tool_use","name":"read_file","input":{"path":"xxx.vue"}}
{"type":"tool_result","content":"文件内容..."}
```

### 8.3 `AgentTaskSseManager`（Emitter 管理器）

```java
package com.huidiandian.ai.service.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class AgentTaskSseManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskSseManager.class);

    /** taskId → SseEmitter */
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    @Value("${agent.claude.sse-timeout-ms:3900000}")
    private long sseTimeoutMs;

    /** 前端订阅时调用，创建并缓存 SseEmitter */
    public SseEmitter createEmitter(String taskId) {
        // 须大于 claude.timeout-seconds：超时后还要 destroyForcibly + waitFor + join，
        // 两者相等会导致 done 事件在连接关闭后才发出
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        emitters.put(taskId, emitter);
        emitter.onCompletion(() -> emitters.remove(taskId));
        emitter.onTimeout(() -> emitters.remove(taskId));
        emitter.onError(e -> emitters.remove(taskId));
        return emitter;
    }

    /** 任务执行中推送单条日志 */
    public void pushLog(String taskId, String logLine) {
        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("log").data(logLine));
        } catch (Exception e) {
            log.warn("SSE 推送失败，移除 emitter: taskId={}", taskId);
            emitters.remove(taskId);
        }
    }

    /** 任务结束时发送 done 事件并关闭连接 */
    public void complete(String taskId, String finalStatus) {
        SseEmitter emitter = emitters.remove(taskId);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("done").data(finalStatus));
            emitter.complete();
        } catch (Exception ignored) {}
    }
}
```

### 8.4 `executeClaudeTask` 改造（逐行读取 + 推送）

将 `AgentTaskQueueManager.executeClaudeTask` 改为逐行读取并推送：

```java
private void executeClaudeTask(String taskId, String appKey, String pageCode,
                                String vuePath, String taskType) throws Exception {
    String prompt = buildPrompt(taskId, pageCode, vuePath, taskType);

    List<String> command = List.of(
            "docker", "exec",
            "-w", workDir,
            containerName,
            "claude", "-p", prompt,
            // ← 改为流式输出；-p 模式下 stream-json 必须搭配 --verbose
            "--output-format", "stream-json", "--verbose",
            // 轮次由配置提供，50 轮不足以跑完 suite-development 全流程
            "--max-turns", String.valueOf(maxTurns),
            "--dangerously-skip-permissions"
    );

    log.info("执行 Claude Code CLI（流式）: taskId={}", taskId);
    ProcessBuilder pb = new ProcessBuilder(command);
    pb.redirectErrorStream(true);
    Process process = pb.start();

    // 虚拟线程逐行读取 stdout + 实时推送 SSE
    Thread logThread = Thread.ofVirtual().start(() -> {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String readable = parseStreamJsonToReadable(line);
                if (readable != null) {
                    // 推送前必须脱敏：skill 示例代码含明文数据库账号密码
                    sseManager.pushLog(taskId, maskSensitive(readable));
                }
            }
        } catch (IOException e) {
            log.warn("读取 Claude 输出流异常: taskId={}", taskId, e);
        }
    });

    boolean finished = process.waitFor(claudeTimeoutSeconds, TimeUnit.SECONDS);
    logThread.join(5000);   // 等日志线程读完最后几行

    if (!finished) {
        process.destroyForcibly();
        throw new RuntimeException("Claude Code 执行超时 (" + claudeTimeoutSeconds + "s)");
    }

    int exitCode = process.exitValue();
    log.info("Claude Code 执行完成: taskId={}, exitCode={}", taskId, exitCode);

    if (exitCode != 0) {
        throw new RuntimeException("Claude Code 异常退出, exitCode=" + exitCode);
    }
}

/**
 * 将 stream-json 单行解析为可读日志文本，无关事件返回 null
 */
private String parseStreamJsonToReadable(String jsonLine) {
    try {
        JSONObject obj = JSONObject.parseObject(jsonLine);
        String type = obj.getString("type");
        return switch (type) {
            case "assistant" -> {
                JSONArray content = obj.getJSONObject("message").getJSONArray("content");
                if (content != null && !content.isEmpty()) {
                    yield "[AI] " + content.getJSONObject(0).getString("text");
                }
                yield null;
            }
            case "tool_use" -> "[工具] 调用: " + obj.getString("name");
            case "tool_result" -> "[工具] 执行完成";
            case "error" -> "[错误] " + obj.getString("error");
            default -> null;
        };
    } catch (Exception e) {
        return null;
    }
}
```

> **依赖注入**：在 `AgentTaskQueueManager` 中注入 `AgentTaskSseManager`：
> ```java
> @Autowired
> private AgentTaskSseManager sseManager;
> ```
> 并在 `submitTask` 的 `finally` 块中补充：
> ```java
> sseManager.complete(taskId, exitCode == 0 ? "SUCCESS" : "FAILED");
> ```

#### 日志脱敏（必做）

Agent 输出**不可直接推送前端**。工作容器持有 `DB_USER` / `DB_PASSWORD` 环境变量，而 skill 给出的示例代码本身就是明文凭据：

```python
conn = pymysql.connect(host='...', user='root', password='root', database='db_xxx')
```

Agent 会照此编写并执行，这些内容随 `tool_use` / `tool_result` 事件一路推到浏览器。至少覆盖以下模式（可直接复用 `OpenClawSkillService.maskSensitive` 的正则集，无需重写）：

| 模式 | 示例 |
|------|------|
| URL 内嵌账号密码 | `jdbc:mysql://user:pass@host` |
| 关键字 = 值 | `password=xxx` / `token: xxx` / `api_key=xxx` |
| 数据库命令行 | `mysql -pxxx` / `mysqldump -p xxx` |
| Redis 命令行 | `redis-cli -a xxx` / `--password xxx` |
| Bearer 令牌 | `Authorization: Bearer xxx` |
| 中文描述 | `密码为 xxx` / `密钥：xxx` |

脱敏仅作用于**推送前端的文本**，不作用于落盘产物（避免误伤 Vue 中的表单字段名）。

#### 失败原因落地

现状 `recordTaskStatus` 只写 `status`，异常信息只进 Java 日志，前端只能看到一个干巴巴的 `FAILED`。任务状态 Hash 补充字段：

| 字段 | 说明 |
|------|------|
| `errorMessage` | 异常摘要（脱敏后，截断至 500 字符） |
| `exitCode` | CLI 退出码，便于区分超时被杀（143/137）与业务失败 |
| `failedStage` | 失败阶段（预检 / 执行 / 产物校验 / 移入目标目录） |

`done` 事件的 data 由单一状态字符串改为 JSON（`{status, errorMessage}`），前端可直接展示失败原因。

### 8.5 SSE 订阅接口

```java
package com.huidiandian.ai.controller;

import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/agent/task")
public class AgentTaskController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    private AgentTaskSseManager sseManager;

    /**
     * 提交 AI 任务，返回 taskId
     */
    @PostMapping("/submit")
    public Map<String, String> submitTask(@RequestBody TaskSubmitRequest req) {
        String taskId = taskQueueManager.submitTask(
                req.getAppKey(), req.getPageCode(), req.getVuePath(), req.getTaskType());
        return Map.of("taskId", taskId);
    }

    /**
     * 前端订阅实时日志（SSE 长连接）
     * 使用方式：new EventSource('/api/agent/task/{taskId}/logs')
     */
    @GetMapping(value = "/{taskId}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeTaskLogs(@PathVariable String taskId) {
        return sseManager.createEmitter(taskId);
    }

    /**
     * 前端轮询查询任务状态（兜底）
     */
    @GetMapping("/status/{taskId}")
    public Map<Object, Object> getStatus(@PathVariable String taskId) {
        return taskQueueManager.getTaskStatus(taskId);
    }
}
```

### 8.6 前端接入示例（Vue 3）

```javascript
async function startAgentTask(appKey, pageCode, vuePath, taskType) {
  // 1. 提交任务，获取 taskId
  const res = await fetch('/api/agent/task/submit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ appKey, pageCode, vuePath, taskType })
  })
  const { taskId } = await res.json()

  // 2. 订阅 SSE 日志流
  const source = new EventSource(`/api/agent/task/${taskId}/logs`)

  // 接收日志行
  source.addEventListener('log', (e) => {
    logContainer.value += e.data + '\n'
    nextTick(() => { logEl.scrollTop = logEl.scrollHeight })
  })

  // 任务结束
  source.addEventListener('done', (e) => {
    source.close()
    status.value = e.data === 'SUCCESS' ? '✅ 任务完成' : '❌ 任务失败'
  })

  // 连接异常
  source.onerror = () => {
    source.close()
    status.value = '⚠️ 连接中断，请刷新页面查看任务状态'
  }
}
```

### 8.7 完整数据流

```
前端 EventSource ──订阅──▶ GET /api/agent/task/{taskId}/logs
                                   │ SseEmitter 挂起等待推送

Java ProcessBuilder ──执行──▶ docker exec claude-code-worker claude --output-format stream-json --verbose
                                   │ stdout 逐行输出 JSON
虚拟线程 logThread ──逐行读──▶ parseStreamJsonToReadable(line)
                                   │ 解析为可读文本
                           sseManager.pushLog(taskId, text)
                                   │
                           SseEmitter.send(event:log) ──▶ 前端日志面板实时滚动

任务结束（exit 0）
        │
sseManager.complete(taskId, "SUCCESS")
        │
SseEmitter.send(event:done) ──▶ 前端显示"✅ 任务完成"，source.close()
```

---

## 九、 部署与使用步骤

### 8.1 联网环境部署

1. **创建部署目录**：
   ```bash
   mkdir -p /opt/ai-agent/config /opt/ai-agent/claude-code
   ```

2. **准备文件**：
   - `docker-compose.yml` — 上述 compose 文件
   - `.env` — 上述环境变量（填入真实密钥）
   - `config/litellm_config.yaml` — LiteLLM 配置
   - `claude-code/Dockerfile` — 工作容器构建文件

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
   docker exec claude-code-worker claude --version                    # Claude Code CLI
   docker exec claude-code-worker python3 -V                          # skill 大体积源码入库依赖
   docker exec claude-code-worker python3 -c "import pymysql; print(pymysql.__version__)"
   docker exec claude-code-worker mysql -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASSWORD" -e "SELECT 1"
   ```

5. **通过 Java 后端发起任务**：
   前端点击按钮 → Java 后端预检运行时依赖 → 按 `pageId` 查库推导目标路径并校验白名单 → Redis 页面锁 + 全局并发闸门 → ProcessBuilder 执行 `docker exec claude-code-worker claude -p "skill指令"`（prompt 内已声明 G1/G0/G5 前提）→ Claude Code 加载挂载目录中的 CLAUDE.md + skill 文件 → 产物写入 `.agent-staging/{taskId}/` → 落库 SQL 并清 Redis 数据服务缓存 → `curl` 验证接口 → 进程退出 → Java 校验产物完整性后移入目标目录 → 状态置 SUCCESS → SSE 通知前端。

### 8.2 离线/内网环境部署

适用于客户内网无法下载镜像的场景。在**联网机器上预先构建好全部镜像**，打包为一个文件丢到内网服务器部署。

**联网机器——打包：**

```bash
cd /opt/ai-agent

# 1. 构建工作容器镜像
docker build -t claude-code-worker:latest ./claude-code

# 2. 拉取其余镜像
docker compose pull litellm redis

# 3. 导出所有镜像为一个 tar
docker save \
  ghcr.io/berriai/litellm:main-latest \
  redis:7-alpine \
  claude-code-worker:latest \
  -o ai-agent-images.tar

# 4. 打包为完整离线部署包
tar czf ai-agent-offline.tar.gz \
  ai-agent-images.tar \
  docker-compose.yml \
  .env \
  config/ \
  claude-code/Dockerfile

# 5. 将 ai-agent-offline.tar.gz 拷贝到内网服务器（U盘/scp/内网文件服务器）
```

**内网服务器——部署：**

```bash
# 1. 解压
mkdir -p /opt/ai-agent
tar xzf ai-agent-offline.tar.gz -C /opt/ai-agent
cd /opt/ai-agent

# 2. 导入镜像（纯本地操作，无需网络）
docker load -i ai-agent-images.tar

# 3. 修改 .env 中的 IP/密码为内网实际值
vim .env

# 4. 启动
docker compose up -d

# 5. 校验
docker compose ps
curl http://localhost:4000/health/liveliness
docker exec claude-code-worker claude --version
```

> **后续升级**：在联网机器上更新 Dockerfile/compose 后重新执行步骤 1-5 即可。内网服务器只需解压 → `docker load` → `docker compose up -d`（compose 会自动重建变更的容器）。

---

## 十、 总结

| 维度 | 说明 |
|------|------|
| **容器数** | 3（LiteLLM + Redis + Claude Code CLI） |
| **Agent 引擎** | Claude Code CLI（原生 skill 体系，直连 DeepSeek Anthropic 端点） |
| **运行时依赖** | CLI + `default-mysql-client` + `python3` + `pymysql` + `curl`（缺一即有 skill 步骤失败） |
| **LLM 接入** | LiteLLM 统一代理，支持 DeepSeek API 直连 + 自建模型协议转换 |
| **并发控制** | Redis Lua 页面锁（跨实例互斥）+ 全局有界线程池（CLI 进程总闸门） |
| **调用方式** | Java ProcessBuilder 执行 `docker exec claude ...`，exit code 判断结果 |
| **Skill 适配** | prompt 显式短路 G1（目标库已确认）/ G0（需求来源）/ G5（curl 替代浏览器） |
| **产物策略** | 以新建为主，先落 `.agent-staging/{taskId}/`，校验通过再移入；失败整目录删除 |
| **容错** | staging 清理 + SQL 事务 + 锁 TTL 覆盖执行窗口 + 超时 kill（含容器内 `pkill`）+ 僵尸任务清理 |
| **可观测性** | PENDING → RUNNING → SUCCESS/FAILED/TIMEOUT/CANCELLED + `errorMessage` / `exitCode` / `failedStage` |
| **实时日志** | `--output-format stream-json --verbose` → 虚拟线程逐行读取 → **脱敏** → SSE 推送前端 |
| **安全** | 无 docker.sock 挂载；路径后端推导 + 白名单；日志脱敏；仅挂载源码目录 |
| **超时基线** | 任务 3600s / `--max-turns 200` / SSE 3900s（须 > 任务超时） |

方案特点：**去掉所有 Web Agent 中间层，CLI 直接驱动，3 容器够用，技术栈与项目现有体系一致。**

### 待办：提示词动态化（本次未纳入）

`buildPrompt` 目前为硬编码字符串，skill 路径写死。后续需接入项目既有提示词外挂目录（`ai.prompt`）与 `PromptVarsUtil` 变量注入，使 skill 选择与门禁前提可按 `taskType` 配置化。本次仅约定 5.4 中**必须声明哪些前提**，不改变提示词的组织方式。
