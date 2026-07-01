# 🛠️ 低代码平台自定义组件开发指南

低代码平台支持通过在线上传组件 `.zip` 压缩包的方式导入和激活自定义组件。组件可以包含前端 Vue 代码、专属数据库初始化 DDL 脚本，以及支持沙箱安全隔离的 Groovy 后端业务脚本，实现灵活的前后端联动能力。

---

## 一、组件包物理目录结构

组件 Zip 包解包后，根目录下必须严格遵守以下文件结构和命名规范：

```text
📦 demo_custom_component.zip (包名可自定义，内部文件命名固定)
 ┣ 📜 manifest.json     # [必须] 组件元数据配置文件
 ┣ 📜 index.vue          # [必须] 前端主渲染 Vue 页面源码
 ┣ 📜 backend.groovy     # [可选] 后端业务逻辑 Groovy 脚本
 ┗ 📜 init.sql           # [可选] 专属数据库初始化 DDL 脚本
```

> ⚠️ **注意**：压缩时，请**直接选中这 4 个文件进行压缩**，不要将它们放在一个子文件夹中再对子文件夹压缩，否则会导致系统解压读取 manifest.json 时报文件不存在错误。

---

## 二、核心配置文件规范

### 1. 描述文件 `manifest.json`
用于注册和描述组件的元信息：
```json
{
  "componentCode": "demo_custom_component",    // 组件唯一标签编码 (英文字符，格式自定)
  "componentName": "示例自定义组件",            // 组件的中文名称
  "category": "advanced",                       // 组件分类: layout(布局), basic(输入), data(展示), advanced(业务/高级)
  "description": "这是前后端联动的低代码自定义组件", // 简要介绍说明
  "icon": "Star",                               // 关联的 Element Plus 图标类名
  "backendType": "GROOVY"                       // 后端脚本类型: GROOVY 或 NONE
}
```

### 2. 前端主文件 `index.vue`
* 支持使用 `Vue 3` 和 `Element Plus` 语法。
* **统一调用网关**：前端可通过 `request` 请求将动作转发到绑定的后端脚本方法，网关路径规则为：
  `POST /api/lc/component/execute/{componentCode}/{actionName}`

### 3. 后端脚本 `backend.groovy`
* **类命名规范**：必须定义为 `class [componentCode]Script`。
* **方法签名规范**：暴露给前端调用的方法必须为 `Object methodName(Map<String, Object> params)`，接收一个 `Map` 参数并返回对象（推荐返回 `Map` 键值对）。
* **Spring 容器整合**：可以使用 `com.huidiandian.common.utils.spring.SpringUtils.getBean(Bean.class)` 获取系统内的任意 Spring Bean（如 `JdbcTemplate`）来读写数据库。
* **安全限制**：沙箱环境禁止引入 `System`、`Runtime`、`ProcessBuilder` 等敏感类，否则无法通过编译。

### 4. 专属表初始化 `init.sql`
* 编写标准的 SQL DDL 建表脚本。
* 当组件被租户/子应用首次“启用激活”时，系统会自动在子应用对应的物理数据库中执行本 SQL，完成表结构的无感初始化。

---

## 三、Demo 资产位置与打包说明

我们已经在当前项目目录下为您创建了标准的示例组件代码。

### 1. 示例组件各文件路径
您可以直接在当前工作区查看这 4 个示例文件以作参考：
* 📋 **元数据定义**：[manifest.json](file:///c:/projects/base-ry/docs/demo/custom-component-demo/manifest.json)
* 🎨 **前端主页面**：[index.vue](file:///c:/projects/base-ry/docs/demo/custom-component-demo/index.vue)
* ☕ **后端 Groovy 脚本**：[backend.groovy](file:///c:/projects/base-ry/docs/demo/custom-component-demo/backend.groovy)
* 🗄️ **数据库表结构 DDL**：[init.sql](file:///c:/projects/base-ry/docs/demo/custom-component-demo/init.sql)

### 2. 本地快速打包打包命令
在 Windows 环境下，您可以打开 PowerShell 终端，切换到 Demo 所在目录，运行以下命令将其一键打包为标准 zip 包：

```powershell
# 切换到示例目录
cd c:\projects\base-ry\docs\demo\custom-component-demo\
# 压缩根目录下所有文件至上级目录的 demo_custom_component.zip
Compress-Archive -Path * -DestinationPath ..\demo_custom_component.zip -Force
```

打包完成后，您可以直接在管理页面工具栏中点击 **“导入组件”** 按钮，选择上传 `c:\projects\base-ry\docs\demo\demo_custom_component.zip` 进行测试导入。
