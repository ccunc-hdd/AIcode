# base-ry 项目结构文档

## 1. 项目概述
`base-ry` (慧点点智能开发平台) 是一个基于 Spring Boot + Vue.js 的现代化低代码与 AI 驱动的管理平台。项目架构参考了 RuoYi-Vue (若依管理系统)，但在原有基础上深度集成了低代码生成、工作流引擎、AI 赋能及多种拓展模块。

---

## 2. 核心架构与技术栈

### 2.1 后端技术栈 (Java)
- **核心框架**: Spring Boot 3.5.8
- **持久层**: MyBatis (配合 Spring Boot Starter)
- **数据库**: MySQL 8.2.0, Druid (阿里数据库连接池)
- **权限管理**: Spring Security (集成 JWT Token)
- **定时任务**: Quartz
- **工具库**: Fastjson2, Apache POI, Commons-IO, Oshi
- **文档**: SpringDoc (OpenAPI 3)
- **工作流**: Warm-Flow 1.8.4
- **报表**: 积木报表 (JimuReport)

### 2.2 前端技术栈 (JavaScript)
- **基础框架**: Vue 2.x / Vue 3.x (兼容不同场景)
- **构建工具**: Vite (用于低代码构建服务)
- **状态管理**: Vuex
- **UI 组件库**: Element UI / Element Plus
- **低代码服务**: Node.js (Vite + Fastify/Express)

---

## 3. 项目目录结构

### 3.1 总体结构概览
```text
base-ry/
├── huidiandian-admin/        # 后端入口：配置、控制器、启动类 (主服务)
├── huidiandian-common/       # 通用工具模块：常量、异常、核心基础类
├── huidiandian-framework/    # 核心框架集成：Security、Config、Interceptor
├── huidiandian-system/       # 系统管理：用户、角色、菜单、岗位、字典等
├── huidiandian-quartz/       # 定时任务管理模块
├── huidiandian-expand/       # 业务拓展父模块 (聚合层)
│   ├── huidiandian-ai/       # AI 赋能模块：Prompt 管理、模型接入
│   ├── huidiandian-file/     # 文件管理模块：OSS、本地文件上传下载
│   ├── huidiandian-lowCode/  # 低代码平台：元数据管理、动态渲染服务
│   ├── huidiandian-flow/     # 工作流集成模块 (Warm-Flow)
│   └── huidiandian-sync/     # 数据同步与集成工具
├── huidiandian-ui/           # 前端应用：基于 Vue 的管理后台界面
├── lowcode-build-service/    # 低代码构建服务：Node.js 编写的远程构建工具
├── doc/                      # 项目文档：涉及产品需求、设计、使用手册
├── bin/                      # 指令脚本：编译、运行及部署脚本
└── pom.xml                   # Maven 父工程配置
```

### 3.2 关键模块详解

#### 后端核心模块
- **huidiandian-admin**: 作为 Spring Boot 应用的入口，负责汇总所有子模块的依赖并启动 Web 服务。
- **huidiandian-framework**: 提供了切面编程 (AOP)、多数据源支持、权限拦截器及日志过滤器。
- **huidiandian-lowCode**: 该项目的核心竞争力所在，支持通过界面配置生成模型、页面及关联逻辑。

#### 拓展服务模块
- **huidiandian-ai**: 实现了与大模型的对接逻辑，用于实现智能助手、AI 自动纠错及数据分析等功能。
- **huidiandian-flow**: 集成了轻量级工作流 Warm-Flow，支持可视化流程图设计、节点任务流转等复杂业务逻辑。

#### 工具与持续集成
- **lowcode-build-service**: 独立运行的 Node.js 微服务，基于 Vite 技术栈，用于动态接收前端 DSL (领域特定语言) 并实时构建出可运行的 JavaScript 模块，解决传统低代码平台难以实现热更新与模块隔离的问题。

---

## 4. 开发规范建议
- **编码规范**: 遵循《阿里巴巴Java开发手册》，确保代码的可读性、性能及安全性。
- **Git 分支管理**: 使用功能驱动开发模式，主分支 (master) 保持稳定，开发在 feature/* 命名分支进行。
- **SQL 规范**: 建议使用 MyBatis 管理 SQL 脚本，避免硬编码 SQL，多表查询时需优化索引以提升系统并发性能。

---

## 5. 项目运行指南
1. **环境准备**: Java 17+, Node.js 16+, MySQL 8.0+, Redis (可选)。
2. **数据库初始化**: 运行 `sql/` 下的初始化脚本。
3. **启动服务**: 
   - 启动后端：运行 `huidiandian-admin` 的启动类。
   - 启动低代码构建服务：在 `lowcode-build-service` 执行 `npm run dev`。
   - 启动前端：在 `huidiandian-ui` 执行 `npm run dev`。

---

## 6. 低代码组件映射 (Low-code Components)

`huidiandian-ui/src/utils/sfcGenerator.js` 定义了低代码平台中字段组件标识与 Vue UI 组件的映射关系，支持编辑模式与只读模式的自动转换。

| 组件标识 (Component) | 功能描述 | 编辑模式组件 | 只读模式展示 |
| :--- | :--- | :--- | :--- |
| `input` | 单行文本输入 | `el-input` | `span` (原样展示) |
| `textarea` | 多行文本输入 | `el-input type="textarea"` | `div` (保留换行) |
| `input-number` | 数字输入 | `el-input-number` | `span` |
| `select` | 下拉框选择 | `el-select` | `span` (通过 `getLabel` 回显文本) |
| `cascader` | 级联选择器 | `el-cascader` | `span` (通过 `getLabel` 回显文本) |
| `tree-select` | 树形下拉选择 | `el-tree-select` | `span` (通过 `getLabel` 回显文本) |
| `radio` | 单选按钮组 | `el-radio-group` | `span` (通过 `getLabel` 回显文本) |
| `checkbox` | 单个复选框 | `el-checkbox` | `el-checkbox` (禁用状态) |
| `checkbox-group` | 多选按钮组 | `el-checkbox-group` | `span` (通过 `getLabel` 回显文本) |
| `switch` | 开关组件 | `el-switch` | `el-switch` (禁用状态) |
| `date-picker` | 日期选择器 | `el-date-picker` | `span` |
| `time-picker` | 时间选择器 | `el-time-picker` | `span` |
| `time-select` | 时间点选择器 | `el-time-select` | `span` |
| `rate` | 评分组件 | `el-rate` | `el-rate` (禁用状态) |
| `slider` | 滑块组件 | `el-slider` | `el-slider` (禁用状态) |
| `color-picker` | 颜色选择器 | `el-color-picker` | `el-color-picker` (禁用状态) |
| `transfer` | 穿梭框 | `el-transfer` | `div` (通过 `getLabel` 回显文本) |
| `editor` | 富文本编辑器 | `Editor` | `div` (通过 `v-html` 渲染) |
| `code-editor` | 代码编辑器 | `MonacoEditor` | `MonacoEditor` (只读模式) |
| `input-relate` | 关联模型选择 | `RelatedField` | `RelatedField` (禁用状态) |
| `image-upload` | 图片上传 | `image-upload` | `image-upload` (禁用状态) |
| `upload` | 文件上传 | `file-upload` | `file-upload` (禁用状态) |
| `city-select` | 城市选择器 | `city-select` | `city-select` (禁用状态) |
| `map` | 地图/坐标选择 | `map-select` | `map-select` (禁用状态) |
| `default` | 默认兜底 | `el-input` | `span` |

---
最后更新时间：2026-03-30
