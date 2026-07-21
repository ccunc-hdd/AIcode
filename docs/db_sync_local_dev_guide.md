# 测试环境数据库同步至本地开发环境指南 (base-ry 项目)

本指南针对 **base-ry (惠点点智能开发平台)** 项目实际结构定制，指导如何在测试服务器/生产服务器实施子系统后，将服务器数据库导出并导入到本地环境，以支持后续本地二次定制开发。同时包含了在线生成页面代码存放位置说明及在线编译服务的使用操作。

---

## 📋 整体操作流程概览

```mermaid
graph TD
    A[第一步：测试服务器数据库导出] --> B[第二步：备份本地数据库]
    B --> C[第三步：本地数据库导入]
    C --> D[第四步：配置修改与子库直连适配]
    D --> E[第五步：在线生成代码放置与编译服务运行]
    E --> F[第六步：启动后端与前端进行验证]
```

---

## 1. 测试服务器数据导出 (mysqldump)

`base-ry` 项目基于 **MySQL**（阿里的 Druid 数据源管理），如果仅针对具体实施的子系统数据库（如 `db_nfrifj` 或 `base-ry`）进行导出：

### 1.1 执行导出命令
登录测试服务器终端（通过 SSH），执行 `mysqldump` 导出目标子系统数据库（含表结构、数据、存储过程与触发器）：

```bash
# 导出子系统数据库（以 db_nfrifj 为例，如果是整库填 base-ry）
mysqldump -u root -p db_nfrifj \
  --default-character-set=utf8mb4 \
  --hex-blob \
  --routines \
  --triggers \
  --events > /tmp/sub_app_test_backup_$(date +%Y%m%d).sql
```

> 💡 **参数说明**：
> - `--default-character-set=utf8mb4`：确保低代码页面配置及中文内容不乱码。
> - `--routines --triggers --events`：确保存储过程与定时事件完整导出。
> - `--hex-blob`：防止图片/文件二进制字段乱码。

### 1.2 下载 SQL 文件到本地
在本地终端（Git Bash / PowerShell）中使用 `scp` 或 SFTP 工具下载导出的备份文件：

```bash
# 格式：scp root@<服务器IP>:<远程路径> <本地路径>
scp root@192.168.1.100:/tmp/sub_app_test_backup_20260721.sql C:/dev_backups/
```

---

## 2. 本地数据库备份 (Local Backup)

在覆盖本地环境前，备份本地当前运行的数据库：

```bash
# Windows PowerShell 或 Cmd
mysqldump -u root -p db_nfrifj > C:/dev_backups/local_old_backup.sql
```

---

## 3. 本地环境导入 (Import)

### 方法 1：MySQL 命令行导入（推荐）
1. 登录本地 MySQL：
   ```bash
   mysql -u root -p
   ```
2. 执行重建与导入：
   ```sql
   -- 1. 创建/重建目标子库 (如 db_nfrifj)
   DROP DATABASE IF EXISTS `db_nfrifj`;
   CREATE DATABASE `db_nfrifj` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
   USE `db_nfrifj`;

   -- 2. 导入测试环境 SQL 文件
   SOURCE C:/dev_backups/sub_app_test_backup_20260721.sql;
   ```

### 方法 2：Navicat / DBeaver 导入
1. 打开客户端连接本地 MySQL。
2. 右键新建/选择目标数据库 `db_nfrifj` &rarr; 点击 **运行 SQL 文件**。
3. 选择下载的 `sub_app_test_backup_20260721.sql`，编码选择 `utf8mb4` 并执行。

---

## 4. 本地项目配置与子应用数据库直连方案

项目原架构采用“主库校验+多数据源动态切库”机制（`DynamicAppDataSourceInterceptor`）。在本地开发场景下，若您**只导入了子应用数据库（未同步主库）**，可直接通过**修改主数据源直连子库**的方式快速跑通本地开发：

### 4.1 配置文件定位
配置文件位于子模块 `huidiandian-admin` 目录下：
- [application.yml](file:///c:/projects/base-ry/huidiandian-admin/src/main/resources/application.yml) （全局主配置）
- [application-druid.yml](file:///c:/projects/base-ry/huidiandian-admin/src/main/resources/application-druid.yml) （Druid 数据源配置）

### 4.2 本地“直连子应用数据库”方案配置（推荐 ⭐）
打开 `huidiandian-admin/src/main/resources/application-druid.yml`，将 `master` 主数据源的 URL **直接指向导入的子应用数据库名称**（如 `db_nfrifj`）：

```yaml
spring:
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    druid:
      master:
        # 💡 本地开发直连：直接将 master url 改为导入的子应用数据库名 (如 db_nfrifj)
        url: jdbc:mysql://localhost:3306/db_nfrifj?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
        username: root
        password: root
```

> 💡 **原理说明**：
> 将 `master` 主数据源直接配置为子应用数据库后，系统默认的所有 DAO/MyBatis 操作均会直接落入该子库中。即使没有触发动态数据源切换，也能保证本地二次开发正常读写子应用的数据表。

### 4.3 清理本地 Redis 缓存
`base-ry` 框架（如低代码组件、菜单权限、系统字典）高度依赖 Redis 缓存，导入新库后需清理旧缓存：

```bash
redis-cli -h 127.0.0.1 -p 6379 flushall
```

---

## 5. 在线生成的页面代码存放位置与在线编译服务说明

在 `base-ry` 低代码/AI 平台中，测试服务器在线生成的页面代码（Vue SFC 源码）与打包后的编译产物存放规则如下：

### 5.1 在线生成页面代码的存放位置

#### 1. 数据库持久化存储 (主存储)
测试服务器在线生成或通过 AI Agent 转换的所有页面 Vue SFC 源代码，持久化保存在数据库的表中：
- **`sys_lc_page_source`**：存储低代码页面的 Vue 源代码 (`vue_source`)、组件 JSON 定义与页面元数据。
- **`sys_lc_data_service`**：存储静态转动态的接口定义与 SQL 数据映射。

#### 2. 本地/服务器磁盘编译产物路径 (物理存储)
在线编译服务（`lowcode-build-service`）编译打包生成的 JS/CSS 静态产物存放位置：
- **常规路径**：`huidiandian-ui/public/modules/<category>/<pageCode>/` 
- **带应用 ID 路径**：`huidiandian-ui/public/modules/<appId>/<category>/<pageCode>/`
- **构建制品缓存**：`huidiandian-ui/public/modules/.artifacts/<artifactId>/`

> 💡 **二次开发说明**：若需在本地直接修改在线生成的页面，既可以从数据库 `sys_lc_page_source` 表导出 Vue 源码修改，也可以在本地 `huidiandian-ui/src/components/lowCode/` 或 `public/modules/` 中新建/修改组件。

---

### 5.2 在线编译服务 (`lowcode-build-service`) 使用说明

`lowcode-build-service` 是一个基于 Node.js/Express + Vite 构建的即时在线编译服务（运行在 `3000` 端口），负责将后端传来的在线 Vue SFC 源码转换为前端可动态加载的 JavaScript 模块。

#### 1. 服务启动方式
- **本地启动服务**：
  ```bash
  cd lowcode-build-service
  npm install
  node server.js
  ```
  *服务成功启动后监听 `http://localhost:3000`。*

- **服务器 Docker 启动**：
  ```bash
  cd lowcode-build-service
  docker-compose up -d
  ```

#### 2. Java 后端与在线编译服务的配置绑定
Java 后端通过 `application.yml` 中的配置与在线编译服务打通：
```yaml
huidiandian:
  # 动态页面编译服务地址
  buildServiceUrl: http://localhost:3000/build
  # 编译服务安全 Token
  buildServiceToken: HC_LOWCODE_SECURE_TOKEN_2026
```

#### 3. 核心 API 接口与命令行工具使用

| 接口 / 命令 | 功能说明 | 适用场景 |
| :--- | :--- | :--- |
| `POST /validate` | Vue SFC 语法与 AST 格式校验 | 在线编辑保存前语法检查 |
| `POST /unpack-components` | 自动解包拆分 `lc-*` 组件 | AI Agent 优化低代码结构 |
| `POST /build` | 编译 Vue SFC 并打包输出 JS 产物 | 页面发布与动态渲染 |
| `node build.js --appId=xxx` | 命令行离线编译指定子应用所有页面 | 本地批量重新打包子应用 |

---

## 6. 本地服务启动与二次开发规范

### 6.1 启动服务验证
1. **启动在线编译服务**：在 `lowcode-build-service` 目录运行 `node server.js`。
2. **启动后端**：运行 `huidiandian-admin` 模块下的 `com.huidiandian.HuiDianDianApplication`。
3. **启动前端**：进入 `huidiandian-ui` 目录，执行 `npm run dev`。
4. **功能验证**：
   - 登录系统检查用户权限。
   - 验证低代码列表/表单数据（如 `sys_lc_data_service` 业务表及界面配置）。

### 6.2 后续二次开发规范
> [!IMPORTANT]
> **增量 SQL 管理规范**：本地二次开发期间产生的所有数据库结构调整（`CREATE TABLE`、`ALTER TABLE`）或增量初始化数据（`INSERT`），请务必在项目根目录的 [sql/](file:///c:/projects/base-ry/sql) 文件夹下新增对应的 `.sql` 脚本，严禁直接去测试/生产服务器手动修改数据库！
