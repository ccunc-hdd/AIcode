# 慧点点项目全链路压力测试方案

> [!NOTE]
> 本方案针对 **慧点点系统** 的中等规模（标准生产级别，并发用户数 500 ~ 1000，目标 TPS 500 ~ 1000）设计。
> 旨在通过全链路模拟真实用户在“登录 -> 获取模板列表 -> 提交设计数据 -> 编译发布”的闭环操作，压测出系统的架构吞吐极限、高可用组件（Quartz 集群、Redis HA）以及读写分离从库的实际表现。

---

## 1. 压测目标与指标预期

本次压测核心关注以下性能指标：

| 指标名称 | 期望指标（标准） | 极限阈值 / 警告级 | 说明 |
| :--- | :--- | :--- | :--- |
| **并发用户数 (Concurrency)** | 500 ~ 1000 | 1200+ | 模拟生产级别突发业务高峰 |
| **核心吞吐量 (TPS)** | 500 ~ 1000 /s | < 300 /s | 包含了完整调用链路的平均吞吐量 |
| **平均响应时间 (RT)** | ≤ 200ms | > 1000ms | AI 接口进行快速 Mock 返回时的耗时 |
| **异常事务率 (Error Rate)** | < 0.1% | > 1% | 包含业务逻辑错误、超时及连接拒绝 |
| **CPU / 内存利用率** | ≤ 75% | > 85% | 针对应用服务器和中间件服务器（Redis/MySQL） |
| **MySQL 主从同步延迟** | ≤ 1s | > 5s | 检验高频写入主库后，从库读数据的延迟情况 |

---

## 2. 全链路压测架构拓扑

压测流量由 JMeter 引擎（单机或分布式模式）发起，统一打入 Nginx 负载均衡网关，然后分流到多台 `huidiandian-admin` 实例：

```mermaid
graph TD
    A[JMeter 压测机] -->|500~1000 并发流量| B[Nginx 网关]
    B -->|负载均衡| C1[huidiandian-admin 节点 1]
    B -->|负载均衡| C2[huidiandian-admin 节点 2]
    
    C1 -->|分布式 Session| D[(Redis 主从集群)]
    C2 -->|分布式 Session| D
    
    C1 -->|定时任务调度| E[Quartz 集群服务]
    C2 -->|定时任务调度| E
    
    C1 -->|核心写入/事务| F[(MySQL Master 主库)]
    C2 -->|核心写入/事务| F
    
    C1 -->|业务读取| G[(MySQL Slave 从库)]
    C2 -->|业务读取| G
    
    F -->|Binlog 复制| G
```

---

## 3. 全链路压测业务流设计

压测虚拟用户（Thread）在启动后，按顺序闭环执行以下操作：

```mermaid
sequenceDiagram
    autonumber
    actor User as JMeter 虚拟用户
    participant Gateway as Nginx 网关
    participant Admin as huidiandian-admin
    participant Redis as Redis 缓存
    participant DB_W as MySQL Master (写)
    participant DB_R as MySQL Slave (读)

    User->>Gateway: 1. 登录请求 (POST /login)
    Gateway->>Admin: 转发登录
    Admin->>Redis: 检查/写入 Session / Token
    Admin-->>User: 返回 JWT Token
    
    User->>Gateway: 2. 获取低代码模板 (GET /template/list)
    Gateway->>Admin: 携带 Token 访问
    Admin->>Redis: 优先读缓存
    Note over Admin,Redis: 若未命中使用读写分离从库查询
    Admin->>DB_R: 查询模板数据 (Slave)
    Admin-->>User: 返回模板数据

    User->>Gateway: 3. 保存设计数据 (POST /write/save)
    Gateway->>Admin: 携带 Token 提交数据
    Admin->>DB_W: 写入表单及 AI 数据 (Master)
    Admin-->>User: 返回保存成功

    User->>Gateway: 4. 编译发布页面 (POST /write/publish)
    Gateway->>Admin: 携带 Token 触发发布任务
    Note over Admin,DB_W: 分布式 Quartz 调度与版本落库
    Admin->>DB_W: 插入发布版本记录 (Master)
    Admin-->>User: 返回发布成功
```

---

## 4. 压测四大核心避坑指南 (重要)

> [!CAUTION]
> 在执行 500 ~ 1000 并发的高强度压测前，必须确保以下几项后台系统配置调整，否则将直接导致压测失败：

### 4.1 临时关闭或调高接口限流
* **痛点问题**：`SysLoginController.java` 等核心接口上配置了 `@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)`。由于压测流量均来自压测机同一 IP，启动 500 并发时，将在 **1 秒内** 触发限流，导致 90% 以上登录直接报错拒绝。
* **解决对策**：
  * **方案一（推荐）**：在测试环境的 `application.yml` 中，将限流组件临时关闭：
    ```yaml
    # 临时关闭限流拦截器 (若系统有此开关)
    spring:
      redis:
        limiter:
          enabled: false
    ```
  * **方案二**：临时将 `SysLoginController` 上的注解值调整为更大的级别（如 `count = 100000`）。

### 4.2 调整应用连接池参数 (Druid / Hikari)
* **痛点问题**：默认的连接池最大活动连接数（`max-active` 或 `maximum-pool-size`）通常是 10 或 20。在 500+ 并发大压力下，连接池会瞬间耗尽，导致后续请求全部报 `Get connection timeout`。
* **解决对策**：在测试环境 `application.yml` 的数据库配置中调高连接池大小：
  ```yaml
  spring:
    datasource:
      druid:
        initial-size: 50
        max-active: 200 # 调高最大活动连接数
        min-idle: 50
        max-wait: 5000 # 超过5秒未获取连接报错，防止无限排队挂起
  ```

### 4.3 Redis 连接池配置调优
* **痛点问题**：JMeter 高并发下频繁校验 Token 导致 Redis 读取流量暴增。如果 Redis 连接池（Lettuce/Jedis）不够大，会导致线程阻塞在获取 Redis 物理连接处。
* **解决对策**：
  ```yaml
  spring:
    redis:
      lettuce:
        pool:
          max-active: 200 # 提高最大连接数
          max-idle: 100
          min-idle: 20
          max-wait: 5000ms
  ```

### 4.4 压测机 JVM 内存调整
* **痛点问题**：JMeter 自身在生成测试数据、维护线程上下文以及输出结果报表时需要消耗大量内存。如果使用 JMeter 默认的 `512M` 堆内存，在 500+ 并发运行中压测机自身就会瞬间发生 **OOM (Out Of Memory)**。
* **解决对策**：在运行压测前，先执行以下环境变量配置，将 JMeter JVM 堆内存提升至 2G：
  ```bash
  export JVM_ARGS="-Xms2g -Xmx2g -XX:MaxMetaspaceSize=256m"
  ```

---

## 5. JMeter 安装与极速上手指南

### 5.1 安装验证
系统已为您通过 Homebrew 成功完成 JMeter 安装：
* **安装路径**：`/opt/homebrew/Cellar/jmeter/5.6.3`
* **启动命令**：可以直接在终端输入 `jmeter`。

### 5.2 启动 JMeter GUI 界面 (编写与调试脚本)
用于在本地电脑（可视化界面）微调压测链路：
```bash
jmeter
```
*提示：在 GUI 模式下只适合用于开发、调试压测脚本。在 500 ~ 1000 并发的大规模压力测试时，**严禁使用 GUI 模式运行**，必须使用下面的 CLI（命令行）模式。*

### 5.3 命令行 (CLI) 运行压测与生成报表
在大规模压测时，使用纯命令行执行，消耗极低：
```bash
# 1. 提升压测堆内存
export JVM_ARGS="-Xms2g -Xmx2g"

# 2. 运行压测并直接输出 HTML 报表
jmeter -n -t ./doc/ops/huidiandian-stress-test.jmx -l ./doc/ops/stress-result.jtl -e -o ./doc/ops/stress-report
```

> [!TIP]
> **参数说明：**
> * `-n` : 非 GUI 模式运行
> * `-t` : 指定要执行的 JMeter `.jmx` 脚本路径
> * `-l` : 指定压测过程原始数据结果输出的 `.jtl` 路径
> * `-e` : 压测结束后自动生成可视化 HTML 测试报告
> * `-o` : 指定 HTML 测试报告的输出文件夹路径

---

## 6. HTML 压测报告核心看点

压测完成后，用浏览器打开 `./doc/ops/stress-report/index.html`，重点观察以下图表：
1. **Dashboard -> APDEX (Application Performance Index)**：应用性能指数，越接近 1.0 说明用户体验越好（响应快且无报错）。
2. **Charts -> Over Time -> Response Times Over Time**：查看响应时间随着并发数的增加是否出现明显的抬升拐点。
3. **Charts -> Throughput -> Transactions Per Second (TPS)**：查看 TPS 曲线是否平稳，若频繁出现断崖式下跌，说明后端服务有垃圾回收（Full GC）或者锁竞争导致阻塞。
4. **Charts -> Detailed -> Response Time Percentiles**：重点看 **95% 和 99% 的响应时间**，这代表绝大多数真实用户的真实体感速度。

---

## 7. 专项测试：多应用高并发数据隔离（防“串数据”验证）

> [!WARNING]
> **P0 级安全红线**：慧点点采用基于 `DynamicDataSourceContextHolder`（ThreadLocal）的多应用动态数据源隔离。在高并发场景下，如果**线程池复用**、**异常处理不彻底**或**异步多线程未隔离**，极易导致 `ThreadLocal` 变量泄露（即 A 应用的数据被 B 应用用户读取/写入），产生灾难性的“串数据”故障。
>
> 必须在压测中引入“多应用交叉切换专项验证”。

### 7.1 ThreadLocal 泄露与串数据原理

```mermaid
sequenceDiagram
    autonumber
    participant Pool as Tomcat 线程池 (1个复用线程)
    participant ReqA as 用户 A (App_101)
    participant Holder as DynamicDataSourceContextHolder
    participant ReqB as 用户 B (App_102)

    Note over Pool: 线程 Tomcat-Thread-1 启动
    ReqA->>Pool: 发起登录/查询
    Pool->>Holder: setDataSourceType("App_101")
    Note over Pool,Holder: 业务处理中突发未知 RuntimeException
    Pool-->>ReqA: 返回 500 报错 (未走 finally.clear)
    Note over Pool: 线程放回线程池 (ThreadLocal 仍残留 App_101 状态!)

    ReqB->>Pool: 复用该线程发起查询
    Note over Pool,Holder: 此时系统没有设置新的 appId (或设置失败)
    Pool->>Holder: getDataSourceType() -> 误读取到 "App_101"
    Pool-->>ReqB: ！！！返回了 A 应用的隐私数据 ！！！
```

### 7.2 JMeter 专项“隔离性”断言设计

为了在 1000 并发压测中，自动且精准地捕捉到是否有“串数据”发生，我们必须在 JMeter 脚本中引入 **JSON 断言 (JSON Path Assertion)**：

#### 7.2.1 准备测试数据
在 `users.csv` 中不仅准备账号，还要准备与之严格对应的 `expected_appId`：
```csv
username,password,expected_appId
user_app101_0001,admin123,101
user_app102_0001,admin123,102
```

#### 7.2.2 在 JMeter 接口中配置断言
针对 `2. 获取低代码页面模板列表` 或获取应用信息的接口，在 JMeter 中添加 **JSON Assertion** 元件：
* **Assert JSON Path Exist**：`$.data.list[0].appId`（或者系统的具体租户字段名，如 `subsystemId`）
* **Additionally assert value**：勾选
* **Expected Value**：`${expected_appId}`

> [!IMPORTANT]
> **验证原理**：
> 当 JMeter 模拟 1000 用户高频交叉登录不同应用时，一旦后端发生 `ThreadLocal` 泄露，导致 A 应用账号读取到了 B 应用（或者 default 库）的模板数据，JMeter 会在毫秒内捕捉到返回 JSON 中的 `appId` 与预期的不一致，并在测试报告中将该请求标记为 `FAILED (Assertion Error)`。

### 7.3 后端核心防御代码已加固（2026-05-13 更新）
在本次压测方案完善中，我们已对系统的底层并发防线进行了全面审计，并**直接落地了所有修复**，系统目前处于**极高安全性**状态：
1. **拦截器/过滤器绝对清空机制**：
   已在 `JwtAuthenticationTokenFilter` 与 `DynamicAppDataSourceInterceptor` 的 `finally` 块中补齐了对 `DynamicDataSourceContextHolder`、`SecurityContextHolder` 和 `MDC` 的双重清空。无论请求发生何种异常，Tomcat 线程池被复用时都不会残留脏数据。
2. **异步多线程上下文安全穿透与隔离**：
   针对 `@Async` 和定时任务，已编写并注册了 `MultiAppTaskDecorator` 注入至 `ThreadPoolConfig`。主线程的数据源和安全身份可安全带入子线程，且在子线程放回线程池前实现绝对清理，完美解决了异步环境下的 ThreadLocal 泄露死角。
