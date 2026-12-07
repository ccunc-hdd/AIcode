# 慧点点智能开发平台 (HuiDianDian) - 现代化低代码与 AI 驱动管理平台

`base-ry` (慧点点智能开发平台) 是一个基于 Spring Boot + Vue.js 的现代化管理平台。项目深度集成了低代码生成、工作流引擎、AI 赋能及多业务拓展模块。

---

## 🚀 各应用启动方式 (Quick Start)

### 1. 后端主服务 (Java/Spring Boot)
后端基于 Spring Boot 3.5.8 架构，所有的业务逻辑与配置汇总于 `huidiandian-admin` 模块。

*   **编译项目**: 
    ```bash
    mvn clean install -DskipTests
    ```
*   **运行主程序**: 
    找到 `huidiandian-admin` 模块下的 `com.huidiandian.HuiDianDianApplication.java` 类，直接运行 `main` 方法启动。
*   **默认配置**: 
    - 端口: `8080` (可在 `application.yml` 修改)
    - 文档地址: `http://localhost:8080/swagger-ui/index.html`

### 2. 前端应用 (Vue/Vite)
前端包含所有的管理后台界面，位于 `huidiandian-ui` 目录。

*   **进入目录**: 
    ```bash
    cd huidiandian-ui
    ```
*   **安装依赖**: 
    ```bash
    npm install
    ```
*   **启动调试**: 
    ```bash
    npm run dev
    ```
*   **访问地址**: `http://localhost:1024` (默认配置)

### 3. 低代码构建服务 (Node.js/Vite)
此服务是独立运行的微服务，用于动态构建低代码页面，位于 `lowcode-build-service` 目录。

*   **进入目录**: 
    ```bash
    cd lowcode-build-service
    ```
*   **安装依赖**: 
    ```bash
    npm install
    ```
*   **启动服务**: 
    ```bash
    npm run dev
    ```
*   **功能描述**: 负责接收前端 DSL 实时构建 JS 模块，支持页面热重载与模块依赖隔离。

### 4. 消息队列服务 (RocketMQ)
项目中异步任务（如微应用创建时的数据库初始化）依赖 RocketMQ。

*   **启动 NameServer**:
    ```bash
    # 进入 RocketMQ 安装目录
    nohup sh bin/mqnamesrv &
    ```
*   **启动 Broker**:
    ```bash
    nohup sh bin/mqbroker -n localhost:9876 autoCreateTopicEnable=true &
    ```
*   **Docker 启动注意事项 (推荐方案)**:
    针对 Mac/Windows 上的 Docker Desktop 环境，建议使用以下命令在单容器内启动全套服务，并解决地址映射导致的应用连接失败问题：
    ```bash
    # 强制 Broker 注册为 127.0.0.1 并启动
    docker run -d --name rmq-standalone \
      -p 9876:9876 -p 10911:10911 -p 10909:10909 \
      apache/rocketmq:5.1.4 \
      sh -c "sh mqnamesrv & sleep 5 && echo 'brokerIP1=127.0.0.1' > /tmp/broker.conf && sh mqbroker -n localhost:9876 -c /tmp/broker.conf autoCreateTopicEnable=true"
    ```
*   **核心注意事项**: 
    - **端口占用**: 请确保宿主机端口 `9876`, `10911`, `10909` 未被占用。
    - **地址映射**: 若使用 Docker 启动，必须设置 `brokerIP1=127.0.0.1`。
    - **JVM 调优**: 本机 IDE 调试建议添加启动参数 `-Dcom.rocketmq.sendMessageWithVIPChannel=false` 以避免连接到错误的 VIP 端口。

---

## 🛠 开发环境要求
- **JDK**: 17+ (推荐使用 Amazon Corretto 或 OpenJDK)
- **Node.js**: 16+ (建议使用 v18.x)
- **Maven**: 3.6+
- **MySQL**: 8.0+ (需先执行 `sql/` 下的初始化脚本)
- **Redis**: (可选) 用于提高系统性能和缓存管理
- **RocketMQ**: 4.x/5.x (用于异步任务处理，默认端口 9876)

---

## 📂 项目结构概览

```text
base-ry (慧点点智能开发平台)
├── huidiandian-admin           # 后端主服务入口 (Spring Boot 启动器)
├── huidiandian-framework       # 框架核心配置与底座 (数据源、安全过滤、AOP、拦截器等)
├── huidiandian-system          # 系统核心管理 (用户、角色、部门、菜单、日志等权限管理)
├── huidiandian-common          # 通用核心工具包 (常量、异常、核心工具类、基类)
├── huidiandian-quartz          # 定时任务调度管理 (Quartz 定时任务配置与执行)
├── huidiandian-starter         # 统一聚合起步依赖 (All-in-One Aggregator Starter)
├── huidiandian-expand          # 业务拓展模块组件包
│   ├── huidiandian-lowCode     # 低代码动态页面与数据建模核心服务
│   ├── huidiandian-ai          # AI 智能体赋能服务 (AI 聊天、AI 写作等)
│   ├── huidiandian-flow        # 工作流引擎与业务流程管理 (Flowable)
│   ├── huidiandian-file        # 统一文件中心与文件存储服务
│   ├── huidiandian-business    # 核心业务拓展服务
│   ├── huidiandian-sync        # 异构系统与多数据库数据同步服务
│   ├── huidiandian-sysIntro    # 系统引导介绍与新手欢迎模块
│   └── huidiandian-thirdparty  # 第三方开放接口对接服务
├── huidiandian-ui              # 前端管理系统 (Vue 3 + Vite + Pinia + Element Plus)
└── lowcode-build-service       # 低代码远程构建服务 (Node.js/Vite 实时编译打包服务)
```

### 📦 模块职责详解

*   **`huidiandian-admin`** (后端入口): 包含 Spring Boot 启动类 `HuiDianDianApplication`、接口路由及全局配置文件。
*   **`huidiandian-framework`** (底座支撑): 负责核心框架配置，包括 Druid 多数据源切换、Spring Security 安全认证、MyBatis-Plus、Redis 缓存与全局异常捕获等。
*   **`huidiandian-system`** (权限核心): 系统的骨架部分，管理组织架构、菜单权限、字典数据、系统参数、操作日志等。
*   **`huidiandian-common`** (公共包): 不依赖其他业务模块，包含纯工具类、全局通用异常定义、常量类以及基础核心类。
*   **`huidiandian-quartz`** (定时任务): 集成 Quartz 调度器，支持通过管理后台动态添加、修改、暂停、恢复或立即执行定时任务。
*   **`huidiandian-starter`** (起步依赖): 统一聚合模块，自动装配引入各拓展模块依赖，实现敏捷的一键式全功能引入。
*   **`huidiandian-expand`** (业务拓展): 核心功能包，承载平台最核心的差异化竞争力：
    *   `huidiandian-lowCode`: 支撑低代码拖拽式设计及动态渲染。
    *   `huidiandian-ai`: 提供多大模型接入及写作/聊天引擎。
    *   `huidiandian-flow`: 工作流组件，支持审批流及流程定制。
    *   `huidiandian-file`: 存储抽象层，支持本地/本地OSS/阿里云/腾讯云等多存储源。
*   **`huidiandian-ui`** (管理后台前端): 极速的单页面应用前端，配套低代码页面可视化编辑器、工作流设计器与 AI 交互窗口。
*   **`lowcode-build-service`** (远程构建服务): 独立轻量级 Node 服务，负责低代码页面生成后的实时打包与构建，实现前后端低代码闭环。



---

## 🤖 AI 开发者增强能力 (AI Skills)
本项目配套了丰富的 AI 智能体开发技能，可在 `.agent/skills` 下找到各技能的具体定义。

### 🎨 前端与 UI/UX 设计
*   **frontend-design / web-artifacts-builder**: 创建极具现代感、高质量的前端和 Web 产物（可用于 Dashboard、React / Vue 组件等，包含现代设计规范）。
*   **ui-ux-pro-max / theme-factory / web-design-guidelines**: UI/UX 设计专家组，提供色彩、字体配对、图表设计指南和无障碍性及 Web 设计规范审核。
*   **canvas-design / algorithmic-art**: 用于创造算法艺术画或者海报设计。

### 🐞 开发与测试
*   **brainstorming**: 任何复杂功能实现前的头脑风暴与需求调研。
*   **writing-plans / executing-plans**: 编写实现方案并按步骤稳妥执行。
*   **test-driven-development (TDD)**: 测试驱动开发，在编写核心逻辑前优先建立测试用例。
*   **systematic-debugging**: 遭遇系统 Bug、测试失败或疑难杂症时进行系统性排错。
*   **webapp-testing**: 利用 Playwright 对本地 Web 应用进行真实浏览器交互的 E2E 验证和测试。
*   **verification-before-completion**: 完成修改提交前的严格自我审核，要求必须有运行证据。

### 🤖 智能体与高阶 AI 架构
*   **superpowers / skill-creator / writing-skills**: 教您如何查找、使用和自己创建新的 Agent 专属技能 (Skills)。
*   **multi-agent-patterns / dispatching-parallel-agents / subagent-driven-development**: 设计多智能体系统（如群组架构、监督者模式）、并行调度任务或利用子智能体驱动开发。
*   **memory-systems / bdi-mental-states**: 设计跨会话的记忆系统、知识图谱或 BDI (信念-渴望-意图) 认知架构。
*   **context-fundamentals / context-optimization / context-compression**: 专门用来优化 Agent 长窗口上下文 (Tokens)、提升回答准度和节约成本。
*   **hosted-agents / mcp-builder**: 构建沙盒托管智能体（如代码执行环境）或者 MCP (Model Context Protocol) 工具服务器。

### 📄 文档、办公与协作
*   **docx / xlsx / pptx / pdf**: 读取、生成或深度解析以及修改各种 Office 和 PDF 专业文档格式。
*   **doc-coauthoring / internal-comms**: 与您协同编写高质量的技术说明文档、项目方案或公司内部通告（如邮件、进度汇报）。
*   **brand-guidelines**: 应用特定的品牌色彩与设计基调。
*   **slack-gif-creator**: 专门为 Slack 工作流创建表情和动图。

### ⚖️ 评价与代码审查
*   **requesting-code-review / receiving-code-review**: 向专家请求代码 Review 或者在收到他人 Review 修改意见后进行技术层面的自我审查与确认。
*   **evaluation / advanced-evaluation**: 实现 LLM 作为裁判 (LLM-as-judge)、自动评估指标等高级模型效果评估。

---
最后更新时间：2026-04-09