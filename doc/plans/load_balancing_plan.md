# 惠点点智能开发平台 —— 负载均衡集群部署实施方案

> **文档版本**：v1.2.0  
> **更新时间**：2026-04-14  
> **适用版本**：`huidiandian-admin v1.0.0`  
> **技术架构**：Spring Boot 3 / Vue 3 / Druid 多数据源 / RocketMQ / Redis

---

## 1. 背景与目标

平台当前为单机部署，存在单点故障风险，且无法水平扩展以应对高并发场景。本方案通过引入 Nginx 负载均衡 + 共享基础设施的方式将应用扩展为**无状态集群**，目标如下：

| 目标 | 具体描述 |
| :--- | :--- |
| **高可用** | 单节点宕机不影响服务，Nginx 自动摘除故障节点 |
| **水平扩展** | 可按需扩展后台 `huidiandian-admin` 节点数量 |
| **数据一致性** | 用户 Session、低代码编译产物、文件上传在所有节点间强一致 |
| **业务连续性** | 低代码发布、AI Prompt 变更可在集群内自动广播同步 |

---

## 2. 总体架构

```mermaid
graph TD
    Client[客户端 / 浏览器] --> Nginx[Nginx 接入层]

    subgraph Backend_Cluster [后台无状态集群]
        NodeA["hdd-admin-1 :8080"]
        NodeB["hdd-admin-2 :8080"]
    end

    Nginx -- "轮询/IP哈希" --> NodeA
    Nginx -- "轮询/IP哈希" --> NodeB

    subgraph Shared [共享基础设施]
        Redis[(Redis\nSession & 缓存)]
        MySQL[(MySQL\n业务数据 & 多租户)]
        Storage["共享存储\nNAS/MinIO/OSS"]
        MQ[(RocketMQ\n节点广播同步)]
        BuildSvc["lowcode-build-service\n:3000 (单实例或对等集群)"]
    end

    NodeA --> Redis
    NodeA --> MySQL
    NodeA --> Storage
    NodeA --> MQ
    NodeA --> BuildSvc
    
    NodeB --> Redis
    NodeB --> MySQL
    NodeB --> Storage
    NodeB --> MQ
    NodeB --> BuildSvc

    Nginx -- "/modules/ 静态目录" --> Storage
```

---

## 3. 集群化改造的核心问题 (必看 💣)

### 3.1 会话（Token）共享 ✅ 已天然支持

**分析**：系统已采用基于 Redis 的无状态 Token 设计，`RedisConfig.java` 中定制了 `RedisTemplate` 与 `MultiAppRedisCacheManager`，Token 本身不依赖本机内存。

**结论**：无需修改任何代码，直接确保所有节点连接**同一个 Redis 实例（或集群）**即可。

> [!WARNING]
> `MultiAppRedisCacheManager` 使用 `appKey` 作为 Cache Key 前缀实现多应用隔离。若 Redis 地址不一致，会导致各节点缓存完全独立，产生**脏数据**。

---

### 3.2 低代码编译产物共享 (`/modules/**`) ⚠️ 需重点改造

**分析**：发布流程调用 `lowcode-build-service` 编译后，生成的 JS 文件保存在**本地文件系统**。若前端请求被打到另一台后台节点，会出现 **`Failed to fetch dynamically imported module`** 404 错误。

**解决方案**：
- **方案 A（共享 NAS/NFS，推荐）**：在所有节点 and 构建服务端挂载同一个 NAS 网络卷。配置 `huidiandian.profile` 指向该挂载路径。修改 `lowcode-build-service/build.js` 将 `distDir` 输出到对应目录。
- **方案 B（MinIO）**：利用对象存储存储编译产物，Nginx 将 `/modules/` 请求转发至 MinIO 端口。

---

### 3.3 跨节点业务广播同步 ⚠️ 必须启用 RocketMQ

**分析**：低代码发布时更新页面和生成路由菜单，以及 AI Prompt 同步时，如果只在单个节点执行，其他节点的系统内存/缓存将不知道已被修改。
**解决方案**：必须启用 RocketMQ，同时确保消费者是**广播模式**。

> [!CAUTION]
> 必须修改 `PromptSyncConsumer.java` 与 `PagePublishConsumer.java` 的注解（默认为集群模式，这意味着仅一个节点会更新）：
> ```java
> @RocketMQMessageListener(
>     topic = "...", 
>     consumerGroup = "...",
>     messageModel = MessageModel.BROADCASTING  // ← 改为广播模式
> )
> ```

---

### 3.4 雪花算法 (Snowflake) ID 冲突风险 💣 致命漏洞

**分析**：目前 `IdUtils.java` 中雪花生成器为硬编码 `private static Snowflake snowflake = new Snowflake(1, 1);`，这意味着集群中每台机器都会分配相同的 `workerId` 和 `datacenterId`。高并发下，不同机器由于系统时钟一致，必然会生成相同的 ID，导致**主键重复报错**。

**改造方案**：
通过 Redis 的自增（或者环境变量参数）给每个实例分配不同的机器标示。
```java
// 修改 IdUtils 初始化逻辑示例 (利用环境变量或容器IP最后一位)
long workerId = getWorkerIdFromEnvOrRedis();
private static Snowflake snowflake = new Snowflake(workerId, 1);
```

---

### 3.5 定时任务 (Quartz) 集群重复执行风险 💣 致命漏洞

**分析**：在 `ScheduleConfig.java` 中，Quartz 的集群化 JDBC 配置因为支持单机部署被**整段注销**（默认回退走内存 RAMJobStore）。这将导致集群环境下，`RyTask` 和 `SysFileTask` 等定时任务在每个后台节点上**同时触发并重复执行相同逻辑**，严重时可能引起业务错乱或死锁。

**改造方案**：
在生产环境中**必须解除** `ScheduleConfig.java` 中相关的集群配置注释，并确保数据库层面拥有 `QRTZ_*` 相关锁表，或者改用基于 Redis 的分布式锁（Redisson + `@Scheduled`）来保证某个时刻任务仅在一台机器上执行。

---

## 4. Nginx 完整配置示例

```nginx
# /etc/nginx/conf.d/huidiandian.conf

# 后端集群
upstream hdd_backend {
    server 192.168.1.10:8080;
    server 192.168.1.11:8080;
    keepalive 32;
}

server {
    listen 80;
    server_name portal.huidiandian.com;

    # ① 前端 Vue3 静态资源
    location / {
        root /data/huidiandian/ui/dist;
        try_files $uri $uri/ /index.html;
        expires -1;
    }

    # ② 系统后台接口
    location /prod-api/ {
        proxy_pass http://hdd_backend/;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_set_header Host $http_host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        
        # EventStream / SSE 流式响应（AI 模块必需）
        proxy_buffering off;
        proxy_cache off;
        proxy_read_timeout 300s;
    }

    # ③ 低代码编译产物 & ④ 文件上传访问 (直接 alias 指向 NAS 的共享目录)
    location /modules/ {
        alias /data/huidiandian/shared/modules/;
        add_header Access-Control-Allow-Origin *;
    }
    location /profile/ {
        alias /data/huidiandian/shared/;
    }
}
```

---

## 5. 改造执行 Checklist (交付标准)

| # | 检查模块 | 核心改造项 | 文件位置 | 优先级 |
|:--|:---|:---|:---|:---:|
| 1 | **ID 生成** | `IdUtils.java` 中雪花算法 `workerId` 改为动态获取或环境注入以防止冲突。 | `IdUtils.java` | 🔴 紧急 |
| 2 | **定时任务** | Quartz `ScheduleConfig.java` 恢复集成，开启 `isClustered=true` 及数据源配置。 | `ScheduleConfig.java` | 🔴 紧急 |
| 3 | **缓存机制** | 修改 `application.yml` 的 Redis 为独立共享高可用 Redis 地址。 | `application.yml` | 🔴 高 |
| 4 | **低码构建** | 修改 `build.js` 将产物存放至 Nginx 挂载目录或远端存储。 | `build.js` | 🔴 高 |
| 5 | **消息分发** | `PagePublishConsumer` / `PromptSyncConsumer` 增加 `BROADCASTING` 广播配置。 | `*Consumer.java` | 🔴 高 |
| 6 | **前端转发** | Nginx 中的 `/modules/` 和 `/profile/` 映射到集群共享的静态目录。 | `nginx.conf` | 🟠 中 |
