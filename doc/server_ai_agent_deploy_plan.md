# Linux 服务器轻量级 AI Agent 部署方案

> **定位**：专注于“项目架构扫描”与“SQL/Vue 自动生成落库”  
> **特点**：无需 Git/Gitea 依赖 / 宿主机源码直挂 / 基于队列与页面锁解决并发 / 支持内网与 DeepSeek API

---

## 一、 总体架构

```
                           前端 / 低代码平台
                                  │
                     ┌────────────▼────────────┐
                     │  Java 后端 (huidiandian-ai)  │
                     │  并发控制 / 任务提交 / 结果回调 │
                     └────────────┬────────────┘
                                  │ HTTP (Redis 页面锁)
                     ┌────────────▼────────────┐
                     │   OpenClaw Gateway (18789)  │
                     │   ┌─────────────────────┐ │
                     │   │ 任务路由 & 状态管理    │ │
                     │   │ 回调通知 → Java 后端  │ │
                     │   └─────────┬───────────┘ │
                     └─────────────┼─────────────┘
                                  │ 转发任务指令
                     ┌────────────▼────────────┐
                     │   OpenHands Agent (3000)  │
                     │   ┌─────────────────────┐ │
                     │   │ • 直接读写宿主机源码    │ │
                     │   │ • 架构扫描 / 改 Vue    │ │
                     │   │ • 生成 SQL → 直连 DB   │ │
                     │   │ • 执行结果原路回调      │ │
                     │   └─────────┬───────────┘ │
                     └─────────────┼─────────────┘
                                  │ LLM API 调用
                     ┌────────────▼────────────┐
                     │   LiteLLM Proxy (4000)    │
                     │   统一转发 → DeepSeek API  │
                     └──────────────────────────┘

调用链：Java 后端 ──(带锁)──▶ OpenClaw ──(转发)──▶ OpenHands ──(LLM)──▶ LiteLLM ──▶ DeepSeek
结果链：OpenHands ──(完成)──▶ OpenClaw ──(WebSocket 回调)──▶ Java 后端 ──▶ 前端
```

**职责说明：**

| 组件 | 职责 | 不负责 |
|------|------|--------|
| **Java 后端** | 页面锁校验（复用项目 Redis）、任务入队、结果回调通知前端 | 不直接操作 Agent 容器 |
| **OpenClaw Gateway** | 接收任务 HTTP 请求、路由到 OpenHands、管理任务状态、接收执行结果并回调 Java | 不执行任何文件/代码操作 |
| **OpenHands Agent** | 扫描源码、修改 Vue 文件、生成 SQL、直连数据库落库 | 不分配锁、不管理队列 |
| **LiteLLM** | 统一代理 LLM 请求，处理超时重试、速率限制 | 不执行业务逻辑 |
| **项目 Redis（复用）** | 分布式页面锁 + 任务状态追踪（与项目现有登录/缓存/限流共用同一实例） | — |

---

## 二、 核心改进点（相比传统方案）

1. **去 Git 化，直接挂载宿主机源码**：放弃 Gitea / Git 复杂分支管理，Docker 容器通过 Bind Mount 直接映射服务器宿主机的源码目录（`/data/projects/base-ry`），Agent 修改后实时落盘生效。
2. **OpenClaw + OpenHands 分层解耦**：OpenClaw 仅做任务路由与状态管理，不执行任何代码操作；OpenHands 专注代码编写与 SQL 执行，职责清晰，便于独立升级和故障隔离。
3. **复用项目 Redis，基于 Lettuce + Lua 脚本的页面级隔离队列**：
   - **不新增 Redis 容器**：锁与任务状态全部写入项目已有的 Redis 实例（与登录 Session、缓存、限流共用）。
   - **技术栈统一**：使用项目既有的 `RedisTemplate<Object, Object>` + Lua 脚本（与 `LowcodeConcurrencyGate` 相同模式），不引入 Redisson 额外依赖。
   - **页面级粒度锁**：阻止对同一个 `page_code` 的并发修改。
   - **每页面独立单线程队列**：不同页面之间互不阻塞，同一页面的多次提交串行执行。
4. **容器安全加固**：移除 `docker.sock` 挂载，OpenHands 使用 `local` sandbox 模式直接操作挂载目录，不获取宿主机 Docker 控制权。
5. **内置容错与回滚**：文件修改前自动创建 `.bak` 备份，SQL 执行包裹在事务中，任务失败时自动还原。
6. **任务状态可观测**：每个任务具备 `PENDING → RUNNING → SUCCESS/FAILED` 状态追踪，通过 Redis 持久化并可查询。

---

## 三、 完整 Docker Compose 配置 (`docker-compose.yml`)

```yaml
networks:
  ai-agent-net:
    driver: bridge
    name: ai-agent-net

services:

  # 1. LiteLLM 统一代理 (解决内网连通性与 DeepSeek 超时控制)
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
      test: ["CMD", "curl", "-f", "http://localhost:4000/health"]
      interval: 30s
      timeout: 10s
      retries: 3

  # 2. OpenHands AI Agent (执行架构扫描、SQL生成与数据库写入)
  # ⚠️ 不挂载 docker.sock，使用 local sandbox 直接操作挂载的源码目录
  openhands:
    image: docker.all-hands.dev/all-hands-ai/openhands:0.49
    container_name: openhands-agent
    restart: unless-stopped
    ports:
      - "3000:3000"
    environment:
      - LLM_MODEL=deepseek/deepseek-chat
      - LLM_BASE_URL=http://litellm:4000
      - LLM_API_KEY=${LITELLM_MASTER_KEY}
      - WORKSPACE_BASE=/workspace
      - SANDBOX_TYPE=local
      - RUN_AS_OPENHANDS=true
      # 数据库连接 (Agent 自动执行落库 SQL)
      - DB_HOST=${DB_HOST}
      - DB_PORT=${DB_PORT}
      - DB_USER=${DB_USER}
      - DB_PASSWORD=${DB_PASSWORD}
      - DB_NAME=${DB_NAME}
    volumes:
      # ⭐ 直接挂载宿主机源码目录
      - ${HOST_SOURCE_PATH}:/workspace/base-ry
    networks:
      - ai-agent-net
    depends_on:
      litellm:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:3000/api/health"]
      interval: 30s
      timeout: 10s
      retries: 3

  # 3. OpenClaw 任务网关 (接收 Java 后端 HTTP 触发，路由给 OpenHands)
  openclaw:
    image: openclaw/gateway:latest
    container_name: openclaw-gateway
    restart: unless-stopped
    ports:
      - "18789:18789"
    environment:
      - OPENCLAW_GATEWAY_TOKEN=${OPENCLAW_GATEWAY_TOKEN}
      - LLM_BASE_URL=http://litellm:4000
      - LLM_API_KEY=${LITELLM_MASTER_KEY}
      - LLM_MODEL=deepseek-chat
      - HEADLESS=true
      # OpenHands 回调地址
      - OPENHANDS_API_URL=http://openhands:3000
      # Java 后端结果回调地址
      - CALLBACK_URL=http://host.docker.internal:${JAVA_PORT}/api/agent/task/callback
    volumes:
      - ./config/openclaw:/root/.openclaw
    networks:
      - ai-agent-net
    depends_on:
      litellm:
        condition: service_healthy
      openhands:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:18789/health"]
      interval: 30s
      timeout: 10s
      retries: 3
```

> **关于 Redis**：不单独部署 Redis 容器。复用项目已有的 Redis 实例（项目已使用 Lettuce + Lua 脚本实现分布式并发控制，参见 `LowcodeConcurrencyGate`、`LowcodeAgentAdmissionService`）。Agent 容器通过 `host.docker.internal` 访问宿主机的 Java 后端，锁与队列逻辑全部在 Java 侧完成。

---

## 四、 配置文件示例

### 1. `config/litellm_config.yaml`

```yaml
model_list:
  - model_name: deepseek-chat
    litellm_params:
      model: deepseek/deepseek-chat
      api_key: os.environ/DEEPSEEK_API_KEY
      api_base: https://api.deepseek.com
      timeout: 600

general_settings:
  master_key: os.environ/LITELLM_MASTER_KEY
```

### 2. `.env`

```bash
# DeepSeek 密钥
DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxx

# 内部认证 Token
LITELLM_MASTER_KEY=sk-litellm-internal-key
OPENCLAW_GATEWAY_TOKEN=your-secure-gateway-token

# 宿主机源码路径 (宿主机上的真实目录)
HOST_SOURCE_PATH=/data/projects/base-ry

# Java 后端端口 (OpenClaw 任务完成后的回调地址)
JAVA_PORT=8080

# 数据库配置 (用于 Agent 自动落库)
DB_HOST=192.168.1.100
DB_PORT=3306
DB_USER=root
DB_PASSWORD=your-db-password
DB_NAME=huidiandian_db
```

> **Redis 配置**：无需在此处配置。Agent 锁与状态管理复用项目已有的 Redis（`application.yml` 的 `spring.data.redis`），通过 `RedisTemplate<Object, Object>` Bean 操作。关键前缀为 `lc:agent:*`，与现有低代码并发控制保持一致。

---

## 五、 Java 后端并发控制与任务提交实现

### 5.1 技术选型：复用项目现有技术栈

**不引入 Redisson**，使用项目已有的 `RedisTemplate<Object, Object>` + Lua 脚本实现分布式页面锁，与 `LowcodeConcurrencyGate` 和 `LowcodeAgentAdmissionService` 保持一致。

**Key 命名规范**（统一在 `lc:agent:*` 前缀下）：

| Key 模式 | 用途 |
|----------|------|
| `lc:agent:lock:page:{appKey}:{pageCode}` | 页面互斥锁（`SET NX EX`） |
| `lc:agent:task:status:{taskId}` | 任务状态追踪（Hash） |
| `lc:agent:active:page:{appKey}:{pageCode}` | 页面活跃 Agent 计数（可选监控） |

> **与现有 Key 的关系**：项目的 `LowcodeAgentAdmissionService` 使用 `lc:agent:global:active`、`lc:agent:app:`、`lc:agent:lock:` 前缀。Agent 部署锁使用独立的 `lc:agent:lock:page:` 子前缀，与现有模板锁 (`lc:agent:lock:{appKey}:{templateId}`) 互不冲突。

### 5.2 页面级隔离队列设计

```
                        submitTask(appKey, pageCode)
                                │
                ┌───────────────▼────────────────┐
                │   pageQueues (ConcurrentHashMap) │
                │                                  │
                │  "appA:page1" ──▶ SingleThread   │──▶ OpenClaw
                │  "appA:page2" ──▶ SingleThread   │──▶ OpenClaw
                │  "appB:page1" ──▶ SingleThread   │──▶ OpenClaw
                └──────────────────────────────────┘
```

### 5.3 核心代码

```java
package com.huidiandian.ai.service.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class AgentTaskQueueManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskQueueManager.class);

    // ---------- Key 前缀（与项目 lc:agent:* 体系一致）---------- 
    private static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";
    private static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";

    // ---------- Lua 脚本：页面锁获取 ----------
    // KEYS[1] = 锁 Key, ARGV[1] = lockToken, ARGV[2] = TTL 秒
    private static final String PAGE_LOCK_ACQUIRE_SCRIPT = ""
            + "if redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', tonumber(ARGV[2])) then "
            + "  return 1 "
            + "else "
            + "  return 0 "
            + "end";

    // ---------- Lua 脚本：页面锁释放（验证 lockToken 后删除）----------
    // KEYS[1] = 锁 Key, ARGV[1] = lockToken
    private static final String PAGE_LOCK_RELEASE_SCRIPT = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "  return redis.call('DEL', KEYS[1]) "
            + "else "
            + "  return 0 "
            + "end";

    @Autowired
    private RedisTemplate<Object, Object> redisTemplate;

    @Value("${agent.openclaw.url:http://localhost:18789}")
    private String openClawUrl;

    @Value("${agent.openclaw.token}")
    private String openClawToken;

    @Value("${agent.page-lock.ttl-seconds:600}")
    private int pageLockTtlSeconds;

    private final DefaultRedisScript<Long> acquireLockScript =
            new DefaultRedisScript<>(PAGE_LOCK_ACQUIRE_SCRIPT, Long.class);
    private final DefaultRedisScript<Long> releaseLockScript =
            new DefaultRedisScript<>(PAGE_LOCK_RELEASE_SCRIPT, Long.class);

    private final WebClient webClient = WebClient.builder()
            .defaultHeader("Content-Type", "application/json")
            .build();

    /**
     * 页面级隔离队列：key = "appKey:pageCode", value = 该页面的单线程执行器
     */
    private final ConcurrentHashMap<String, ExecutorService> pageQueues = new ConcurrentHashMap<>();

    private ExecutorService getOrCreatePageQueue(String queueKey) {
        return pageQueues.computeIfAbsent(queueKey, k -> Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "agent-task-" + k);
            t.setDaemon(true);
            return t;
        }));
    }

    /**
     * 提交 AI 任务
     *
     * @param appKey   应用标识
     * @param pageCode 页面编码
     * @param vuePath  Vue 文件路径
     * @param taskType 任务类型（STATIC_TO_DYNAMIC / ONE_CLICK_WRITE）
     * @return 任务 ID，用于后续查询状态
     */
    public String submitTask(String appKey, String pageCode, String vuePath, String taskType) {
        String taskId = UUID.randomUUID().toString().substring(0, 8);
        String normalizedAppKey = normalizeAppKey(appKey);
        String lockKey = KEY_PAGE_LOCK_PREFIX + normalizedAppKey + ":" + pageCode;
        String lockToken = taskId;  // 使用 taskId 作为锁持有者标识

        // 1. 使用 Lua 脚本原子获取页面锁
        Long acquired = redisTemplate.execute(acquireLockScript,
                Collections.singletonList(lockKey),
                lockToken, pageLockTtlSeconds);
        if (acquired == null || acquired != 1L) {
            throw new RuntimeException("页面 [" + pageCode + "] 正处于 AI 任务执行中，请稍后重试！");
        }

        // 2. 记录任务初始状态
        recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "PENDING");

        // 3. 加入该页面的专属队列
        String queueKey = normalizedAppKey + ":" + pageCode;
        ExecutorService pageQueue = getOrCreatePageQueue(queueKey);
        pageQueue.submit(() -> {
            try {
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "RUNNING");
                executeAgentTask(taskId, normalizedAppKey, pageCode, vuePath, taskType);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "SUCCESS");
            } catch (Exception e) {
                log.error("Agent 任务执行失败: taskId={}, pageCode={}", taskId, pageCode, e);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "FAILED");
            } finally {
                // 4. 释放页面锁（Lua 脚本验证 lockToken 后删除）
                releasePageLock(lockKey, lockToken);
            }
        });

        return taskId;
    }

    /**
     * 查询任务状态（从 Redis Hash 读取）
     */
    public Map<Object, Object> getTaskStatus(String taskId) {
        return redisTemplate.opsForHash().entries(KEY_TASK_STATUS_PREFIX + taskId);
    }

    /**
     * 强制释放页面锁（管理员操作或超时清理）
     */
    public boolean forceReleasePageLock(String appKey, String pageCode) {
        String lockKey = KEY_PAGE_LOCK_PREFIX + normalizeAppKey(appKey) + ":" + pageCode;
        try {
            Boolean deleted = redisTemplate.delete(lockKey);
            log.info("强制释放 Agent 页面锁: key={}, deleted={}", lockKey, deleted);
            return Boolean.TRUE.equals(deleted);
        } catch (Exception e) {
            log.warn("强制释放 Agent 页面锁失败: {}", e.getMessage());
            return false;
        }
    }

    // ---------- 内部方法 ----------

    private void releasePageLock(String lockKey, String lockToken) {
        try {
            redisTemplate.execute(releaseLockScript,
                    Collections.singletonList(lockKey), lockToken);
        } catch (Exception e) {
            log.warn("释放页面锁失败: key={}, {}", lockKey, e.getMessage());
        }
    }

    private void recordTaskStatus(String taskId, String appKey, String pageCode,
                                  String taskType, String status) {
        String statusKey = KEY_TASK_STATUS_PREFIX + taskId;
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("appKey", appKey);
        fields.put("pageCode", pageCode);
        fields.put("taskType", taskType);
        fields.put("status", status);
        fields.put("updatedAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(statusKey, fields);
        redisTemplate.expire(statusKey, Duration.ofHours(24));
    }

    private void executeAgentTask(String taskId, String appKey, String pageCode,
                                  String vuePath, String taskType) {
        String prompt = buildPrompt(pageCode, vuePath, taskType);
        String callbackUrl = "/api/agent/task/callback?taskId=" + taskId;

        Map<String, Object> payload = Map.of(
                "message", prompt,
                "taskId", taskId,
                "taskType", taskType,
                "appKey", appKey,
                "callbackUrl", callbackUrl
        );

        webClient.post()
                .uri(openClawUrl + "/api/tasks")
                .headers(h -> h.setBearerAuth(openClawToken))
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> status != HttpStatus.ACCEPTED,
                        response -> Mono.error(new RuntimeException(
                                "OpenClaw 返回异常: " + response.statusCode())))
                .bodyToMono(Map.class)
                .block(Duration.ofSeconds(30));
    }

    private String buildPrompt(String pageCode, String vuePath, String taskType) {
        if ("STATIC_TO_DYNAMIC".equals(taskType)) {
            return String.format("""
                    请对项目执行【静态转动态】任务：
                    目标 Vue 文件：/workspace/base-ry/%s
                    参考规则：/workspace/base-ry/.agent/skills/vue-static-to-data-service/SKILL.md
                    要求：
                    1. 修改前先备份：cp {原文件} {原文件}.bak.{taskId}
                    2. 扫描该 Vue 文件的静态 Mock 数据与后端结构；
                    3. 生成 SysLcDataService 落库 SQL 并写入 /workspace/base-ry/dataServiceSql/%s.sql；
                    4. SQL 执行前使用 START TRANSACTION，执行完毕后 COMMIT，失败则 ROLLBACK；
                    5. 将 Vue 中的静态数据替换为 API 异步调用。
                    """, vuePath, pageCode);
        } else {
            return String.format("""
                    请对项目执行【一键编写】任务：
                    页面编码：%s，目标路径：%s
                    参考规则：/workspace/base-ry/.agent/skills/vue-one-click-write/SKILL.md
                    要求：
                    1. 修改前先备份目标文件：cp {原文件} {原文件}.bak.{taskId}
                    2. 所有数据库写入操作包裹在事务中 (START TRANSACTION / COMMIT / ROLLBACK)
                    """, pageCode, vuePath);
        }
    }

    /**
     * appKey 标准化（与 LowcodeAgentAdmissionService 一致）
     */
    private String normalizeAppKey(String appKey) {
        if (appKey == null || appKey.isEmpty() || "master".equals(appKey)) {
            return "main";
        }
        return appKey;
    }
}
```

### 5.4 回调接收 Controller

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
     * OpenClaw 任务完成后回调此接口
     */
    @PostMapping("/callback")
    public void onTaskComplete(@RequestParam String taskId, @RequestBody Map<String, Object> result) {
        // 状态已由 OpenClaw 通过 WebSocket 推送前端，此处做最终确认
        // 可选：发送站内信/邮件通知用户任务完成
    }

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

Agent 每次修改文件前，在 prompt 中要求先创建备份：

```bash
# Agent 执行修改前的标准操作
cp /workspace/base-ry/huidiandian-ui/src/views/order/list.vue \
   /workspace/base-ry/huidiandian-ui/src/views/order/list.vue.bak.${taskId}
```

如果任务失败，Java 后端回调处理中执行还原：

```java
@PostMapping("/callback")
public void onTaskComplete(@RequestParam String taskId, @RequestBody Map<String, Object> result) {
    if ("FAILED".equals(result.get("status"))) {
        // 还原被修改的文件
        restoreBackupFiles(taskId);
    }
}

private void restoreBackupFiles(String taskId) {
    // 查找所有 .bak.{taskId} 文件，还原为原始文件名
    // 执行: find /data/projects/base-ry -name "*.bak.{taskId}" -exec sh -c 'mv "$1" "${1%.bak.*}"' _ {} \;
}
```

### 6.2 SQL 事务保护

Agent 直连数据库执行的所有写入操作必须包裹在事务中：

```sql
START TRANSACTION;

INSERT INTO sys_lc_data_service (...) VALUES (...);
INSERT INTO sys_lc_data_service_field (...) VALUES (...);
-- ... 更多 DML 操作 ...

-- 校验：确认受影响行数符合预期
SELECT ROW_COUNT();

-- 全部通过则提交，任何异常则回滚
COMMIT;
-- 或 ROLLBACK;
```

Java 后端回调接口也可做二次校验：

```java
// 在 callback 中校验 SQL 落库结果
if ("SUCCESS".equals(result.get("status"))) {
    String pageCode = result.get("pageCode").toString();
    verifyDataServiceIntegrity(pageCode);
}
```

### 6.3 锁超时保护

页面锁通过 Lua `SET NX EX` 设置 TTL（默认 600 秒），到期自动释放，防止死锁。

```java
// application.yml 配置
agent:
  page-lock:
    ttl-seconds: 600    # 页面锁最大持锁时间
```

定时任务清理僵尸状态（状态为 RUNNING 超过 30 分钟且锁已释放的任务）：

```java
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;

@Scheduled(fixedDelay = 300000)  // 每 5 分钟
public void cleanStaleTaskStatus() {
    String pattern = KEY_TASK_STATUS_PREFIX + "*";
    try (Cursor<String> cursor = redisTemplate.scan(
            ScanOptions.scanOptions().match(pattern).count(100).build())) {
        while (cursor.hasNext()) {
            String statusKey = cursor.next();
            Object status = redisTemplate.opsForHash().get(statusKey, "status");
            if ("RUNNING".equals(status)) {
                Object updatedAt = redisTemplate.opsForHash().get(statusKey, "updatedAt");
                if (isStale(updatedAt, Duration.ofMinutes(30))) {
                    redisTemplate.opsForHash().put(statusKey, "status", "TIMEOUT");
                    log.warn("标记超时任务: {}", statusKey);
                }
            }
        }
    }
}
```

> **与 Redisson 看门狗的区别**：Lua `SET NX EX` 是固定 TTL，不会自动续期。长任务（超过 10 分钟）建议在 Agent 执行期间周期性刷新锁 TTL，或者调大 `agent.page-lock.ttl-seconds`。

### 6.4 故障恢复流程

```
Agent 任务执行中崩溃
        │
        ▼
OpenClaw 检测超时 (默认 15 分钟无响应)
        │
        ├──▶ 回调 Java /api/agent/task/callback?status=TIMEOUT
        │
        ▼
Java 后端:
  1. 查找 .bak 备份文件 → 还原
  2. 释放 Redis 锁
  3. 更新任务状态为 FAILED
  4. WebSocket 通知前端：任务失败，文件已还原
```

---

## 七、 监控与健康检查

### 7.1 服务健康检查

Docker Compose 中已配置各容器健康检查：

| 服务 | 健康检查端点 | 检查间隔 |
|------|-------------|---------|
| LiteLLM | `GET /health` | 30s |
| OpenHands | `GET /api/health` | 30s |
| OpenClaw | `GET /health` | 30s |
| Redis（项目复用） | 由项目现有监控保障 | — |

### 7.2 任务状态监控端点

```java
package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/agent/monitor")
public class AgentMonitorController {

    private static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";
    private static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";

    @Autowired
    private RedisTemplate<Object, Object> redisTemplate;

    /**
     * 获取所有正在执行中的任务列表
     */
    @GetMapping("/running-tasks")
    public List<Map<Object, Object>> getRunningTasks() {
        List<Map<Object, Object>> tasks = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(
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

    /**
     * 获取当前持有的页面锁列表
     */
    @GetMapping("/active-locks")
    public List<String> getActiveLocks() {
        List<String> locks = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_PAGE_LOCK_PREFIX + "*").build())) {
            while (cursor.hasNext()) {
                locks.add(cursor.next());
            }
        }
        return locks;
    }

    /**
     * 统计信息
     */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        long total = 0;
        long running = 0;
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").build())) {
            while (cursor.hasNext()) {
                total++;
                Object status = redisTemplate.opsForHash().get(cursor.next(), "status");
                if ("RUNNING".equals(status)) {
                    running++;
                }
            }
        }
        long activeLocks = 0;
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_PAGE_LOCK_PREFIX + "*").build())) {
            while (cursor.hasNext()) {
                cursor.next();
                activeLocks++;
            }
        }
        return Map.of(
                "totalTasks24h", total,
                "runningTasks", running,
                "activeLocks", activeLocks
        );
    }
}
```

### 7.3 建议接入的监控指标

| 指标 | 来源 | 告警条件 |
|------|------|---------|
| 任务成功率 | Redis task:status 统计 | < 80% 最近 1 小时 |
| 任务平均耗时 | `PENDING → SUCCESS` 时间差 | > 10 分钟 |
| 队列积压数量 | `PENDING` 状态任务数 | > 5 |
| 容器存活 | Docker healthcheck | 任一容器 unhealthy |
| LiteLLM API 延迟 | LiteLLM `/health/metrics` | P99 > 30s |

---

## 八、 部署与使用步骤

1. **部署配置**：
   在服务器 `/opt/ai-agent/` 创建上述 `docker-compose.yml`、`.env` 以及 `config/litellm_config.yaml`。
2. **启动容器**：
   ```bash
   cd /opt/ai-agent
   docker compose up -d
   ```
3. **校验服务**：
   ```bash
   docker compose ps
   # 验证 LiteLLM 连通性
   curl http://localhost:4000/health
   ```
4. **通过 Java 后端发起 AI 任务**：
   前端点击"静态转动态" → 后端 API 校验 Redis 锁并入该页面队列 → 通过 WebClient 发送任务至 OpenClaw (`POST /api/tasks`) → OpenClaw 转发给 OpenHands → Agent 扫描服务器 `/data/projects/base-ry` 下的 Vue 文件 → 修改前自动备份 → 生成 SQL 并包裹在事务中执行落库 → 任务完成通过 WebSocket 回调通知前端。

---

## 九、 总结

方案经过完善后：
- **去掉 Git / Gitea**：极大简化运维成本，修改直接落在真实文件上。
- **OpenClaw + OpenHands 分层解耦**：网关路由与代码执行职责分离，便于独立升级和故障隔离。
- **复用项目 Redis**：不新增 Redis 容器，锁与状态全部写入项目现有 Redis 实例（与登录 Session、缓存、限流共用）。使用项目既有的 Lettuce + Lua 脚本，不引入 Redisson 额外依赖，与 `LowcodeConcurrencyGate` 技术栈统一。
- **页面级隔离队列保护**：Lua 脚本原子获取页面锁，不同页面之间互不阻塞，每个页面独立单线程队列保证磁盘改动互不干扰。
- **安全加固**：移除 `docker.sock` 挂载，使用 `local` sandbox 模式，减少攻击面。
- **内置容错**：文件修改自动备份 + SQL 事务包裹 + 锁 TTL 自动过期 + 僵尸任务定时清理。
- **可观测性**：任务全生命周期状态追踪（PENDING → RUNNING → SUCCESS/FAILED），提供监控端点和告警指标。
- **目标极其聚焦**：全面适配项目架构扫描、Vue 改写与 SQL 自动生成落库。
