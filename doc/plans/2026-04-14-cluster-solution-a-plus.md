# 惠点点智能开发平台 — A+ 进阶版集群方案（优化版）

> **版本**：v2.0 | **更新**：2026-04-14  
> **适用范围**：惠点点 `base-ry` 主应用 + lowCode/AI/File/Sync 扩展模块

---

## 一、方案背景与核心挑战

### 1.1 技术现状

| 组件 | 当前状态 | 集群化风险 |
|---|---|---|
| Spring Boot 应用 | 单实例运行 | 单点故障 |
| Quartz 定时任务 | **内存模式**（`ScheduleConfig.java` 已注释） | 多节点重复执行 |
| 低代码构建产物 | 写入本地磁盘（`huidiandian.profile`） | 节点间文件不一致 |
| AI PromptSync | RocketMQ Consumer（`CLUSTERING` 模式） | 仅一个节点收到消息 |
| Redis | 单机直连 | 主节点宕机服务中断 |
| MySQL 从库 | 配置骨架存在但 `enabled: false` | 读压力全压主库 |
| Nginx | 单实例前置 | 入口单点 |

### 1.2 改造目标

- **消除全链路单点**：入口层、应用层、存储层、数据层均不存在单点。
- **解决状态一致性**：多节点下 Quartz、低代码静态资源、AI 提示词保持一致。
- **最小化改造侵入性**：充分复用已有框架能力，改动以配置为主，代码改动最少。

---

## 二、整体架构图

```mermaid
graph TD
    User((用户)) --> VIP["🌐 VIP: x.x.x.100\nKeepalived 管理"]

    subgraph "接入层 High Availability LB"
        VIP --> NginxM["Nginx Master\n(Keepalived Primary)"]
        VIP -.-> NginxB["Nginx Backup\n(Keepalived Secondary)"]
        NginxM --> NodeA["App Node A\n:8080"]
        NginxM --> NodeB["App Node B\n:8080"]
    end

    subgraph "应用层 Stateless App Cluster"
        NodeA & NodeB --> RMQ["RocketMQ 集群\n2Master-2Slave"]
        RMQ -->|BROADCASTING 广播| NodeA
        RMQ -->|BROADCASTING 广播| NodeB
    end

    subgraph "存储层 Shared Storage"
        NodeA & NodeB --> NFS["NFS / 对象存储\n共享 uploadPath"]
    end

    subgraph "数据层 Middleware HA"
        NodeA & NodeB --> MySQLM["MySQL Master\n(写)"]
        MySQLM -->|主从同步| MySQLSlave["MySQL Slave\n(读)"]
        NodeA & NodeB --> RedisSentinel["Redis Sentinel\n1Master + 2Replica + 3Sentinel"]
        NodeA & NodeB --> QuartzDB["QRTZ_* 表\n(共享 MySQL 集群锁)"]
    end
```

---

## 三、分层改造详细方案

### 3.1 接入层 — Nginx + Keepalived 双机热备

**架构**：两台 Nginx 服务器共享同一个 VIP，通过 `Keepalived` VRRP 协议选举主备。主节点宕机，VIP 在 ≤2 秒内漂移至备节点。

**集群版 Nginx 配置** (`/etc/nginx/conf.d/huidiandian.conf`)：

```nginx
upstream huidiandian_backend {
    # 轮询策略，无需 sticky session（Token 存 Redis 已无状态）
    server 192.168.1.11:8080 max_fails=3 fail_timeout=30s;
    server 192.168.1.12:8080 max_fails=3 fail_timeout=30s;

    # 连接保活，减少握手开销
    keepalive 32;
}

server {
    listen 80;
    server_name your-domain.com;

    # 静态资源（前端 dist）
    root /workspace/dist;
    index index.html;

    # 启用 gzip 压缩提高加载速度
    gzip on;
    gzip_types text/plain application/javascript application/x-javascript text/css application/xml;

    location / {
        try_files $uri $uri/ /index.html;
    }

    # 低代码通过 NFS 共享的静态构建产物，开启强缓存
    location /modules/ {
        alias /mnt/nfs/huidiandian/modules/;
        expires 30d;
        add_header Cache-Control "public, no-transform";
    }

    # 后端 API 代理
    location /api/ {
        proxy_pass http://huidiandian_backend;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;

        # 节点故障自动重试（非幂等接口慎用）
        proxy_next_upstream error timeout http_502 http_503;
        proxy_next_upstream_tries 2;
        proxy_connect_timeout 5s;
        proxy_read_timeout 120s;   # 兼顾 AI 长响应流
    }

    # 健康检查端点
    location /api/health {
        proxy_pass http://huidiandian_backend/monitor/health;
    }
}
```

**Keepalived 核心配置** (`/etc/keepalived/keepalived.conf`，主节点)：

```conf
vrrp_script chk_nginx {
    script "/bin/bash -c 'systemctl is-active nginx || exit 1'"
    interval 2
    weight -20
}

vrrp_instance VI_1 {
    state MASTER
    interface eth0
    virtual_router_id 51
    priority 100          # 备节点设为 80
    advert_int 1
    authentication {
        auth_type PASS
        auth_pass hdd2026
    }
    virtual_ipaddress {
        192.168.1.100/24
    }
    track_script {
        chk_nginx
    }
}
```

---

### 3.2 应用层 — 核心一致性问题与解法

#### 3.2.1 低代码构建产物同步（关键改造）

**问题根源**：`lowcode-build-service` 编译后的 JS/CSS 文件写入**单机本地磁盘**，其他节点的 Nginx 无法访问。

**解决方案**：将 `huidiandian.profile` 路径统一挂载到 NFS（或支持 NFSv4 的 NAS）。

```
# 所有应用节点执行
mount -t nfs 192.168.1.30:/exports/huidiandian /mnt/nfs/huidiandian
echo "192.168.1.30:/exports/huidiandian /mnt/nfs/huidiandian nfs defaults,_netdev 0 0" >> /etc/fstab
```

`PagePublishConsumer.java` **无需代码改动**——消费者在 NFS 上执行 `executePublish()`，所有节点通过共享目录天然读取到最新产物，MQ 消息仍为异步触发链路。

#### 3.2.2 AI 提示词广播同步（Consumer 模式修改）

**问题根源**：`PromptSyncConsumer` 使用默认 `CLUSTERING` 模式，同一 Group 内只有一个节点消费消息，其余节点的内存缓存不会更新。

**改造**：在 `@RocketMQMessageListener` 注解中添加 `messageModel` 参数，切换为广播模式。

```java
// 文件：PromptSyncConsumer.java
@RocketMQMessageListener(
    topic = "${huidiandian.mq.promptSyncTopic:ai_prompt_sync}",
    consumerGroup = "ai_prompt_sync_group_${spring.application.instance-id:default}",
    // ⬇ 关键改动：改为广播模式，所有节点均收到消息
    messageModel = MessageModel.BROADCASTING
)
public class PromptSyncConsumer implements RocketMQListener<PromptSyncDTO> { ... }
```

> **注意**：广播模式下 RocketMQ **不追踪消费进度**（offset），节点重启后会重新消费部分历史消息。`executeSync()` 中的"先删后插"逻辑已保证幂等性，无需额外处理。

#### 3.2.3 Quartz 定时任务集群化（启用已注释代码）

**问题根源**：`ScheduleConfig.java` 已注释，多节点均以**内存模式**独立运行，导致定时任务**多节点重复执行**。

**改造**：取消 `ScheduleConfig.java` 注释，启用 JDBC JobStore 集群模式。所有节点竞争数据库锁（`QRTZ_LOCKS` 表），确保同一时刻只有一个节点执行任务。

```java
// 恢复注释：ScheduleConfig.java  
@Configuration
public class ScheduleConfig {
    @Bean
    public SchedulerFactoryBean schedulerFactoryBean(DataSource dataSource) {
        // ... 原有代码 ...
        prop.put("org.quartz.jobStore.isClustered", "true");          // 启用集群
        prop.put("org.quartz.jobStore.clusterCheckinInterval", "15000");
        prop.put("org.quartz.scheduler.instanceId", "AUTO");           // 自动生成节点 ID
        // ...
    }
}
```

同时需在 `application.yml` 中明确指定 Quartz 使用与应用相同的 DataSource（防止与动态多租户数据源冲突）。

#### 3.2.4 WarmFlow 雪花算法 (Snowflake) 冲突预防

**潜在风险**：WarmFlow 在 `application.yml` 中配置了 `key_type: SnowId19` 进行工作流相关的 ID 生成。集群环境下，如果多个 Java 进程初始化了相同的 Worker ID 和 Datacenter ID，在极高并发下可能会产生 ID 冲突。

**解决方案**：如果框架支持通过环境变量设置 worker-id，则在启动脚本或 Docker `docker-compose.yml` 中为不同节点注入不同标识（例如节点 A: `WORKER_ID=1`，节点 B: `WORKER_ID=2`），或在代码层初始化 Snowflake 参数时结合当前机器 IP 末段进行注册。

---

### 3.3 共享存储层 — NFS 方案

| 存储类型 | 挂载目录 | 说明 |
|---|---|---|
| 用户上传文件 | `/mnt/nfs/huidiandian/uploadPath` | 对应 `huidiandian.profile` |
| 低代码构建产物 | `/mnt/nfs/huidiandian/modules` | 对应各租户编译输出 |
| 积木报表模板 | `/mnt/nfs/huidiandian/jmreport` | 如有独立挂载需求 |

> **替代方案**：若服务器在云端，可直接使用云厂商**对象存储（OSS/MinIO）**代替 NFS，并在文件上传控制器 `SysFileUploadController.java` 中切换存储驱动，性能和可用性更优。

---

### 3.4 数据层 — 中间件高可用改造

#### 3.4.1 MySQL 主从配置（启用现有骨架）

`application-druid.yml` 中已有从库配置骨架，只需填写从库信息并开启开关：

```yaml
spring:
  datasource:
    druid:
      master:
        url: jdbc:mysql://192.168.1.40:3306/base-ry?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
        username: root
        password: ${DB_MASTER_PASSWORD}
      slave:
        # ⬇ 开启从库
        enabled: true
        url: jdbc:mysql://192.168.1.41:3306/base-ry?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
        username: readonly_user
        password: ${DB_SLAVE_PASSWORD}
```

> **多租户注意**：平台使用动态数据源（`DynamicDataSourceContextHolder`），从库路由仅对主库（`master`）路由生效，各子应用（`push(appKey)`）的数据源需独立配置主从。

#### 3.4.2 Redis 哨兵模式

```yaml
# application.yml
spring:
  data:
    redis:
      # 删除原单机 host/port 配置，改用哨兵
      sentinel:
        master: mymaster
        nodes:
          - 192.168.1.50:26379
          - 192.168.1.51:26379
          - 192.168.1.52:26379
      password: ${REDIS_PASSWORD:}
      timeout: 10s
      lettuce:
        pool:
          min-idle: 0
          max-idle: 16
          max-active: 32
          max-wait: -1ms
```

Spring Data Redis + Lettuce 客户端会自动与 Sentinel 通信，发现新主节点并重连，**业务代码无需任何改动**。

#### 3.4.3 RocketMQ 双 Master 集群

```yaml
# application.yml
rocketmq:
  enabled: true
  name-server: 192.168.1.60:9876;192.168.1.61:9876
  producer:
    group: huidiandian_app_producer_group
    send-message-timeout: 3000
    retry-times-when-send-failed: 3
```

RocketMQ Broker 采用 `2m-2s-async` 部署模式（2 个 Master + 2 个 Slave，异步复制）。至少一个 Master 存活即可正常接收消息。

---

## 四、关键配置（完整 application.yml 修改汇总）

```yaml
huidiandian:
  # 指向 NFS 挂载共享路径（所有节点保持一致）
  profile: /mnt/nfs/huidiandian/uploadPath
  mq:
    topic: huidiandian_app_topic
    tag: app_creation
    pagePublishTopic: lc_page_publish
    promptSyncTopic: ai_prompt_sync

rocketmq:
  enabled: true
  name-server: 192.168.1.60:9876;192.168.1.61:9876
  producer:
    group: huidiandian_app_producer_group

spring:
  data:
    redis:
      sentinel:
        master: mymaster
        nodes: 192.168.1.50:26379,192.168.1.51:26379,192.168.1.52:26379
      password: ${REDIS_PASSWORD:}
      lettuce:
        pool:
          max-active: 32
```

---

## 五、改造优先级与实施路线图

```mermaid
gantt
    title 集群改造实施路线
    dateFormat  YYYY-MM-DD
    section 第一阶段：基础高可用
    MySQL 主从配置      :done,    a1, 2026-04-15, 2d
    Redis 哨兵模式      :done,    a2, 2026-04-15, 2d
    section 第二阶段：存储统一
    NFS 搭建与挂载      :active,  b1, 2026-04-17, 2d
    profile 路径切换    :         b2, 2026-04-18, 1d
    section 第三阶段：应用一致性
    Quartz 集群开启     :         c1, 2026-04-19, 1d
    PromptSync 广播模式 :         c2, 2026-04-19, 1d
    section 第四阶段：接入层
    RocketMQ 集群部署   :         d1, 2026-04-20, 2d
    Nginx + Keepalived  :         d2, 2026-04-21, 2d
    联调与压测          :         d3, 2026-04-23, 3d
```

---

## 六、运维标准化规范

### 6.1 健康检查

Nginx 定期向每个节点的以下接口发送探活请求：

```
GET /monitor/health       → HTTP 200 = 正常
GET /actuator/health      → {"status":"UP"} = 正常
```

### 6.2 优雅停机（滚动升级）

```bash
# 1. 从 Nginx upstream 摘除目标节点（改为 down 状态）
# 2. 等待当前请求处理完（建议 60s）
# 3. 发送 SIGTERM 给 Java 进程（Spring Boot 优雅退出）
# 4. 更新 JAR 包并重启
# 5. 健康检查通过后，恢复 Nginx upstream
```

在 `application.yml` 中开启 Spring Boot 优雅停机：

```yaml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 60s
```

### 6.3 日志聚合

建议引入轻量级 `Loki + Grafana` 方案替代 ELK（资源占用更低），通过在日志格式中统一打印 `traceId` 追踪跨节点请求链路。

```yaml
logging:
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{traceId}] %logger{36} - %msg%n"
```

---

## 七、集群化后风险项一览

| 风险项 | 描述 | 缓解措施 |
| --- | --- | --- |
| Quartz 重复执行 | 未开启集群模式的多节点 | 启用 `ScheduleConfig.java`（见 3.2.3） |
| PromptSync 漏消费 | `CLUSTERING` 模式只有一节点消费 | 切换 `BROADCASTING`（见 3.2.2） |
| 文件路径不一致 | 各节点 profile 指向本地磁盘 | 统一 NFS 挂载（见 3.3） |
| 多租户 DDL 并发 | `ModelDdlConsumer` 跨节点同时执行 DDL | DDL 消息保持 `CLUSTERING`，只需单节点执行 |
| Redis 主从切换延迟 | Sentinel 选主约 10～30s | 客户端配置 retry；对缓存穿透做本地 fallback |
| Snowflake ID 碰撞 | WarmFlow (SnowId19) 多机器分配到相同 Worker ID | 为各节点分配不同的 WorkerID 环境变量或自研 IP 哈希分配器（见 3.2.4）|

> [!IMPORTANT]
> `ModelDdlConsumer`（模型 DDL 变更消费者）**不应**切换为广播模式，DDL 只需执行一次。一致性由数据库主从同步保证。

> [!WARNING]
> 开启 Quartz 集群模式前，必须先确认数据库中存在 `QRTZ_*` 系列表（约 11 张）。若为初次迁移，需从 Quartz 官方 SQL 脚本手动创建。
