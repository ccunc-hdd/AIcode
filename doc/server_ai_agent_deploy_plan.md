# Linux 服务器轻量级 AI Agent 部署方案

> **定位**：专注于"项目架构扫描"与"SQL/Vue 自动生成落库"
> **特点**：无需 Git/Gitea 依赖 / 宿主机源码直挂 / 页面锁 + 隔离队列解决并发 / Claude Code CLI 直接执行 skill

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
结果链：Claude Code CLI exit code ──▶ Java 轮询文件变更 ──▶ 更新 Redis 状态 ──▶ WebSocket 通知前端
```

**职责说明：**

| 组件 | 职责 | 不负责 |
|------|------|--------|
| **Java 后端** | 页面锁校验（独立 Redis）、通过 ProcessBuilder 调用 CLI、解析 exit code、回调通知前端 | 不直接操作模型 API |
| **工作容器** | Claude Code CLI 加载挂载的源码，执行 skill 指令 + prompt，生成代码/SQL 直接落盘 | 不分配锁、不管理队列 |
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
6. **容器安全加固**：工作容器仅挂载源码目录，不挂载 `docker.sock`。
7. **内置容错**：文件修改自动 `.bak` 备份 + SQL 事务包裹 + 锁 TTL 自动过期 + 僵尸任务定时清理。
8. **任务状态可观测**：PENDING → RUNNING → SUCCESS/FAILED 全生命周期追踪，Redis 持久化，提供监控端点。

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

# 安装数据库客户端（Agent 直连数据库落库 SQL）
# Debian bookworm 无 mysql-client 包，default-mysql-client 提供兼容的 mysql 命令
RUN apt-get update && apt-get install -y --no-install-recommends \
    default-mysql-client \
    curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

# Claude Code 禁止 root 使用 --dangerously-skip-permissions，改用基础镜像自带的 node 用户
USER node
```

> `USER node` 不可省略。容器默认以 root 运行，而 Claude Code 会拒绝 root 身份下的 `--dangerously-skip-permissions`，直接报错退出。声明后 `docker exec` 默认即以 `node`（uid 1000）执行，Java 侧无需附加 `-u` 参数。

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
| `lc:agent:task:status:{taskId}` | 任务状态（Hash） |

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

---

## 六、 容错与回滚机制

### 6.1 文件修改保护

Agent prompt 中要求修改前创建备份：

```bash
cp original.vue original.vue.bak.{taskId}
```

任务失败时 Java 侧还原：

```java
// 在 executeClaudeTask catch 块中
private void restoreBackup(String taskId) {
    // docker exec claude-code-worker sh -c \
    //   "find /workspace -name '*.bak.{taskId}' -exec sh -c 'mv \"$1\" \"${1%.bak.*}\"' _ {} \;"
}
```

### 6.2 SQL 事务保护

Prompt 中要求所有 DB 写入包裹在事务中：

```sql
START TRANSACTION;
INSERT INTO sys_lc_data_service (...) VALUES (...);
INSERT INTO sys_lc_data_service_field (...) VALUES (...);
COMMIT;  -- 或 ROLLBACK;
```

### 6.3 锁超时与僵尸任务清理

页面锁通过 Lua `SET NX EX` 设置 TTL（默认 600 秒），到期自动释放。

```yaml
agent:
  page-lock:
    ttl-seconds: 600
  claude:
    timeout-seconds: 900       # Claude Code 单次执行超时
    container: claude-code-worker
    workdir: /workspace/base-ry
```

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
Java ProcessBuilder 超时 (15 分钟)
        │
        ▼
process.destroyForcibly()  kill 容器内 claude 进程
        │
        ▼
1. 查找 .bak 备份文件 → 还原
2. 释放 Redis 页面锁
3. 更新任务状态为 TIMEOUT/FAILED
4. WebSocket 通知前端
```

---

## 七、 监控与健康检查

### 7.1 服务健康检查

| 服务 | 健康检查 | 间隔 |
|------|---------|------|
| LiteLLM | `GET /health` | 30s |
| Redis | `PING` | 10s |
| Claude Code 工作容器 | 进程存活（容器 running） | — |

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

    /** 前端订阅时调用，创建并缓存 SseEmitter */
    public SseEmitter createEmitter(String taskId) {
        // 超时时间与 Claude Code 最长执行时间保持一致（900 秒）
        SseEmitter emitter = new SseEmitter(900_000L);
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
            "--max-turns", "50",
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
                    sseManager.pushLog(taskId, readable);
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

4. **校验服务**：
   ```bash
   docker compose ps
   curl http://localhost:4000/health/liveliness               # LiteLLM（/health 需带 master key）
   docker exec claude-code-worker claude --version            # Claude Code CLI
   ```

5. **通过 Java 后端发起任务**：
   前端点击"静态转动态" → Java 后端 Redis 页面锁校验 → 进入页面队列 → ProcessBuilder 执行 `docker exec claude-code-worker claude -p "skill指令"` → Claude Code 加载挂载目录中的 CLAUDE.md + skill 文件 → 修改 Vue 文件（自动备份）→ 生成 SQL 并在事务中落库 → 进程退出 → Java 检查 exit code → WebSocket 通知前端。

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
| **LLM 接入** | LiteLLM 统一代理，支持 DeepSeek API 直连 + 自建模型协议转换 |
| **并发控制** | Agent 专用 Redis（6380）+ Lua 脚本页面锁 + 页面级隔离队列 |
| **调用方式** | Java ProcessBuilder 执行 `docker exec claude ...`，exit code 判断结果 |
| **容错** | .bak 备份还原 + SQL 事务 + 锁 TTL 自动过期 + 超时 kill + 僵尸任务清理 |
| **可观测性** | 任务 PENDING → RUNNING → SUCCESS/FAILED 状态追踪 + 监控 API |
| **实时日志** | `--output-format stream-json --verbose` → 虚拟线程逐行读取 → SSE 推送前端 |
| **安全** | 无 docker.sock 挂载，工作容器仅挂载源码目录 |

方案特点：**去掉所有 Web Agent 中间层，CLI 直接驱动，3 容器够用，技术栈与项目现有体系一致。**
