# 慧点点微前端架构：单独修改与二次开发子应用操作指南

在 `base-ry` (惠点点智能开发平台) 的架构中，系统采用了 **“主应用 (Host) + 多个独立子应用 (Sub-Apps)”** 的微前端架构（通过 Vite 模块联邦 `Vite Module Federation` 与 `huidiandian-starter` 聚合）：

- **前端架构**：主前端在 `huidiandian-ui`（挂载各子应用/低代码模块）；子应用也可以是独立打出的静态模块/远程组件（存放在 `huidiandian-ui/public/modules/<app_id>`）。
- **后端架构**：主应用后台在 `huidiandian-admin`，子应用通过引入 `huidiandian-starter` 独立运行，也可独立数据源/独立端口。

如果你需要**单独修改某个子应用**，完整的开发、调试、编译与部署处理流程如下：

---

## 📋 单独修改子应用的处理流程概览

```mermaid
graph TD
    A[1. 本地代码与独立库准备] --> B[2. 本地独立启动子应用前端/后端]
    B --> C[3. 调试跨域/SSO免登与功能修改]
    C --> D[4. 单独打包子应用前端/后端]
    D --> E[5. 独立增量更新与热部署]
```

---

## 一、 本地单独开发调试子应用

当你只需要修改某个子应用（例如 `sub-crm` 或自制的子系统 `w97evw`）时，**不需要每次都重新编译主应用**。

### 1. 后端单独开发与运行
1. **独立配置文件**：子应用后端拥有独立的端口（如主应用 `8080`，子应用 `8081`）。
2. **独立启动**：直接运行该子应用的 Spring Boot 入口（通过 `huidiandian-starter` 构建），只连接该子应用对应的数据库（如 `db_nfrifj`）或主库的扩展表。
3. **隔离请求头 `X-App-Id`**：
   在 Postman 或前端调用时，带上子应用专属请求头：
   ```http
   X-App-Id: sub-crm
   ```

### 2. 前端单独开发与热更新 (Dev Mode)
若子应用是一个独立的前端工程（支持 Vite Module Federation）：

1. **暴露远程模块 (Exposes)**：
   在子应用的 `vite.config.js` 中确认暴露的组件与路径：
   ```javascript
   federation({
     name: 'sub_app_crm',
     filename: 'remoteEntry.js',
     exposes: {
       './CrmDashboard': './src/views/dashboard/index.vue' // 暴露给主应用的组件
     },
     shared: ['vue', 'vue-router', 'pinia']
   })
   ```
2. **本地主应用关联子应用 Dev 端口**：
   修改主应用 `huidiandian-ui` 的 `vite.config.js`（或 `.env.development`）：
   ```javascript
   remotes: {
     // 本地开发时，指向单独运行的子应用 Vite 开发服务器端口（如 5001）
     sub_app_crm: 'http://localhost:5001/assets/remoteEntry.js'
   }
   ```
3. **启动子应用**：在子应用目录下运行 `npm run dev`，改动代码时将享受**极速 HMR 热更新**，主应用无需重新打包。

---

## 二、 低代码/内置子应用 (`public/modules/`) 的修改处理

如果子系统是通过系统内部的**低代码平台 / AI 部署生成的子应用**（存放在 `huidiandian-ui/public/modules/<app_id>`）：

### 1. 修改低代码 Vue SFC 组件 / 配置
1. 直接在本地 `huidiandian-ui/public/modules/<app_id>/` 目录下修改目标 Vue 文件或 `manifest.json`。
2. 或在数据库 `sys_lc_data_service` / `sys_lc_page_source` 中更新对应的页面配置与源码。

### 2. 重新编译生成子应用产物
在 `lowcode-build-service` 服务中运行构建脚本，重新打出子应用模块产物：
```bash
cd lowcode-build-service
# 重新构建指定的子应用
node build.js --appId=<sub_app_id>
```
重新构建后，产物会自动刷新至 `huidiandian-ui/public/modules/<sub_app_id>/`。

---

## 三、 单独打包与增量部署 (Production Deploy)

微前端的最大优势是**独立部署**：修改了子应用，**完全不需要重新打包主应用**。

### 1. 子应用前端单独打包与发布
1. **单独打包**：在子应用前端工程中执行 `npm run build`。
2. **产物替换**：
   将打出的 `dist` 静态资源直接上传到服务器对应子应用的存放路径。
   - **同域子路径模式**（推荐）：上传至服务器 `/www/sites/app.huidiandian.com/index/sub-crm/`。
   - **内置模块模式**：覆盖上传至服务器 `huidiandian-ui/public/modules/<sub_app_id>/`。

### 2. 子应用后端单独打包与部署 (1Panel / Supervisor)
1. **单独 Maven 打包**：
   ```bash
   mvn clean package -pl huidiandian-sub-crm -am -DskipTests
   ```
2. **独立守护重启**：
   在服务器使用 1Panel 或 Supervisor 命令行，**仅重启修改的子应用服务**，主服务和其他子应用不受任何影响：
   ```bash
   # 仅重启 CRM 子应用后端进程，主系统 8080 不受影响
   supervisorctl restart hdd-group:huidiandian-crm
   ```

---

## 四、 独占修改的避坑指南与最佳实践

> [!IMPORTANT]
> **1. Nginx 反向代理前缀隔离**  
> 每个单独修改的子应用在后端接口转发上必须配置独立的网关前缀（例如 `/prod-api/crm/` 转发给 `8081` 端口），避免与主应用接口重名冲突。

> [!WARNING]
> **2. 依赖共享版本一致性 (Shared Dependencies)**  
> 模块联邦中主应用与子应用共享了 `vue`、`pinia`、`element-plus` 等依赖。单独修改子应用时，**切勿随意升级子应用的 Vue 或 Element-Plus 大版本**，需保持与主应用依赖版本兼容。

> [!TIP]
> **3. 数据库修改隔离**  
> 如果单独修改子应用时涉及数据库表结构变更，请在 `sql/` 目录下专门建立子应用独立的更新脚本（如 `sql/update_sub_crm_20260721.sql`），便于单独记录与测试服增量执行。
