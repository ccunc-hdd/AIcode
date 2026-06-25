# 应用套件（Suite）终版技术设计方案

---

## 1. 方案设计前提与核心原则

为了支撑系统在多租户、多应用场景下的高效运转，本设计方案严格遵循以下核心物理运行约束及架构原则：

*   **在线运行与 XML 物理固化**：应用套件均在线上运行，所有子应用共享同一套已编译的后端服务（JVM）与 MyBatis Mapper XML 映射文件。**XML 中的 SQL 语句（包括表名，如 `lc_kq_record`）已经固化，安装或运行时绝不能动态修改**。
*   **物理数据源隔离**：系统采用 **动态多数据源（Multi-DataSource）** 架构。每个子应用拥有独立的物理数据库（Schema），在运行期通过数据源拦截器动态路由。
*   **统一套件格式（混合型套件）**：底层数据模型不再拆分“低代码套件”、“源代码套件”与“混合套件”，**全部统一抽象为一种格式——“混合型套件（Hybrid Suite）”**。
    *   *只有低代码*：套件结构中的源码包相对路径为空。
    *   *只有源代码*：套件结构中的低代码元数据 JSON 为空。
    *   *混合模式*：源码包与低代码元数据均非空。
*   **前端体验归一，不作区分**：在子应用上架打包和下载安装的页面中，前端对用户完全屏蔽技术实现细节，仅提供统一的“功能套件”概念。
*   **极度强化的后端校验机制（Enforced Backend Validation）**：因为前端不区分套件的技术形态，所有的依赖自检、安全审查、表名及 SQL 完整性校验均**强制交由后端的打包校验引擎执行**，确保打包上架的套件在目标子应用中 100% 可行。

---

## 2. 系统生命周期与业务架构

应用套件的生命周期包括：**子应用研发与野生重构 -> 打包自检上报 -> 主应用审核发布 -> 子应用订阅下载安装 -> 更新升级与分级卸载**。

```mermaid
sequenceDiagram
    autonumber
    actor Dev as 子应用A 管理员
    participant SubBackendA as 子应用A 后端
    participant OSS as 对象存储 (OSS)
    participant MasterBackend as 主应用后端
    actor Admin as 主应用系统管理员
    actor UserB as 子应用B 管理员
    participant SubBackendB as 子应用B 后端

    Note over Dev, SubBackendA: 阶段一：子应用研发与野生重构
    Dev ->> SubBackendA: 发起“野生低代码功能”一键套件化重构申请
    SubBackendA ->> SubBackendA: 物理表 RENAME & 元数据、数据服务 SQL、Vue 源码表名一键正则替换
    
    Note over Dev, SubBackendA: 阶段二：打包自检与上架申请
    Dev ->> SubBackendA: 勾选核心模型/菜单，点击“上架申请”
    SubBackendA ->> SubBackendA: 后端校验引擎启动：命名空间、依赖完整性、MyBatis XML 扫描
    SubBackendA ->> OSS: 上传前端 Vue 物理源码包 (front_package.zip) 及物理建表 DDL
    OSS -->> SubBackendA: 返回 OSS 下载连接
    SubBackendA ->> MasterBackend: 调用上架 API (applyUpload)，传送元数据拓扑及包连接
    
    Note over MasterBackend, Admin: 阶段三：主应用审核与市场发布
    MasterBackend ->> MasterBackend: 存入审核库 (状态=待审核)；执行所有权校验与安全过滤
    Admin ->> MasterBackend: 审核内容无误，点击“同意发布”
    MasterBackend ->> MasterBackend: 更新状态为已发布，上架套件市场
    
    Note over UserB, SubBackendB: 阶段四：子应用订阅下载与安装执行
    UserB ->> SubBackendB: 套件市场订阅，点击“下载安装”
    SubBackendB ->> SubBackendB: 前置冲突预检：校验物理表名是否在当前 Schema 被自建表占用
    SubBackendB ->> SubBackendB: 切换至子应用B对应的数据源 (tenantDataSource)
    SubBackendB ->> SubBackendB: 执行物理 DDL SQL + 导入原始雪花 ID 元数据配置
    SubBackendB ->> SubBackendB: 解压 Vue 物理源码包覆盖至子应用B对应的物理前端路径
    SubBackendB ->> SubBackendB: 刷新本地缓存与菜单，完成安装
```

---

## 3. 数据库模型定义

为持久化管理套件及其各租户（子应用）的安装情况，在系统库中设计以下三张核心控制表。

### 3.1 套件主表 `sys_suite`
```sql
CREATE TABLE `sys_suite` (
  `id` bigint(20) NOT NULL COMMENT '套件ID，雪花ID',
  `suite_code` varchar(64) NOT NULL COMMENT '套件唯一编码（例如: suite_attendance）',
  `suite_name` varchar(128) NOT NULL COMMENT '套件名称',
  `suite_type` char(1) DEFAULT '0' COMMENT '套件类型：0混合型（统一格式）',
  `description` varchar(512) DEFAULT NULL COMMENT '套件描述',
  `icon` varchar(255) DEFAULT NULL COMMENT '展示图标',
  `owner_sub_app` varchar(64) DEFAULT NULL COMMENT '套件的最初研发子应用ID',
  `status` char(1) DEFAULT '0' COMMENT '套件状态：0草稿/待审核，1已发布，2下线',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标识：0正常，2删除',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_suite_code` (`suite_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用套件主表';
```

### 3.2 套件版本表 `sys_suite_version`

> [!NOTE]
> 新增 `metadata_path` 字段（优化项二）：将低代码元数据大 JSON（含 `vue_source` 等大文本）剥离出数据库，改为上传至 OSS 并存储下载路径，避免 `text` 字段无限膨胀。`suite_metadata` 仅保留轻量级结构描述信息。

```sql
CREATE TABLE `sys_suite_version` (
  `id` bigint(20) NOT NULL COMMENT '版本ID，雪花ID',
  `suite_id` bigint(20) NOT NULL COMMENT '关联套件表ID',
  `version_num` varchar(32) NOT NULL COMMENT '版本号（规范使用语义化版本，如 v1.0.0）',
  `front_package_path` varchar(512) DEFAULT NULL COMMENT '源码物理文件：前端Vue源码包存储路径（OSS路径）',
  `db_script_path` varchar(512) NOT NULL COMMENT '数据库SQL脚本：包含表DDL的SQL存储路径（OSS路径）',
  `metadata_path` varchar(512) DEFAULT NULL COMMENT '低代码元数据大JSON文件（含vue_source等大字段）的OSS存储路径；安装时下载到内存后反序列化执行',
  `suite_metadata` varchar(2048) DEFAULT NULL COMMENT '轻量结构描述（如模型ID、页面编码列表等）；不包含大文本内容',
  `dependencies` varchar(512) DEFAULT NULL COMMENT '存储依赖的其他套件编码列表（JSON 数组格式，如 ["kq","salary"]）',
  `release_note` varchar(1024) DEFAULT NULL COMMENT '当前版本更新日志说明',
  `status` char(1) DEFAULT '0' COMMENT '状态：0正常可用，1已失效',
  `create_by` varchar(64) DEFAULT NULL COMMENT '发布人',
  `create_time` datetime DEFAULT NULL COMMENT '发布时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_suite_ver` (`suite_id`, `version_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套件版本明细表';
```

### 3.3 子应用套件关联安装表 `sys_suite_sub_app`
```sql
CREATE TABLE `sys_suite_sub_app` (
  `id` bigint(20) NOT NULL COMMENT '安装ID，雪花ID',
  `sub_app_id` varchar(64) NOT NULL COMMENT '子应用唯一标识（对应动态数据源 Key / 租户ID）',
  `suite_id` bigint(20) NOT NULL COMMENT '关联套件ID',
  `current_version` varchar(32) NOT NULL COMMENT '当前正在运行的版本号',
  `install_status` char(1) DEFAULT '0' COMMENT '安装状态：0未安装，1安装中，2已安装，3安装失败',
  `error_message` text DEFAULT NULL COMMENT '物理安装/执行SQL报错时的异常堆栈记录',
  `install_time` datetime DEFAULT NULL COMMENT '首次安装成功时间',
  `update_time` datetime DEFAULT NULL COMMENT '最近更新升级时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_sub_suite` (`sub_app_id`, `suite_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子应用套件关联安装表';
```

---

## 4. 后端级联依赖解析与强校验引擎

为保证前端零区分的简洁体验，并防范依赖漏包与安全性风险，后端打包时必须执行以下强校验逻辑。

### 4.1 强校验三大核心模块
1.  **命名空间强约束**：
    *   无论是导出的物理表 DDL，还是低代码表元数据的表名，或者 Mapper XML 中写死的表名，所有属于套件范畴的表名，**必须以该套件编码 `lc_[suiteCode]_` 为前缀**。
    *   非本套件编码前缀的物理表（且非系统内置公共表），一律视为非法，拦截打包。
2.  **数据服务 SQL 与 XML 静态表名扫描（AST 语法树解析）**：
    *   使用 Druid SQL Parser 读取物理 `MyBatis Mapper XML` 映射文件以及低代码 `sys_lc_data_service` 中的全部 SQL。
    *   抽取所有涉及的表名，执行**三级分类处理策略**：
        *   *系统公共表*（如 `sys_user`, `sys_dept`）：忽略，安装时直接引用本地 Schema。
        *   *套件内部表*（符合 `lc_[suiteCode]_` 前缀）：自动级联拉入本次打包清单。
        *   *外部自定义表*（如考勤 SQL 关联了薪酬表的 `lc_salary_sheet`）：**检查是否在 `dependencies` 中显式配置**。若未配置，拦截打包并强警告。
3.  **模型外键依赖关联自检**：
    *   扫描字段元数据 `sys_lc_model_column` 中的 `relate` 配置，如果关联了外部表且未在 `dependencies` 声明依赖，直接拦截打包。

### 4.2 后端打包强校验 Java 伪代码实现
```java
package com.huidiandian.lowcode.validator;

import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.util.DbType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class SuitePackValidator {

    /**
     * 执行套件打包前的全方位强校验
     */
    public void validatePackScope(SuitePackRequest request, SysLcModelTable modelTable, 
                                  List<SysLcModelColumn> columns, List<SysLcDataService> dataServices) {
        String suiteCode = request.getSuiteCode();
        String expectedPrefix = "lc_" + suiteCode + "_";
        List<String> errorLogs = new ArrayList<>();

        // 1. 校验模型物理表命名空间
        if (!modelTable.getTableName().startsWith(expectedPrefix)) {
            errorLogs.add(String.format("物理表名 [%s] 命名空间非法：必须以 [%s] 开头！", 
                    modelTable.getTableName(), expectedPrefix));
        }

        // 2. 校验模型列属性 (relate关联表)
        for (SysLcModelColumn col : columns) {
            String relateTable = col.getRelate();
            if ("relate".equalsIgnoreCase(col.getComponentType()) && Objects.nonNull(relateTable)) {
                if (!isSystemTable(relateTable) && !relateTable.startsWith(expectedPrefix)) {
                    if (!isDependencyDeclared(relateTable, request.getDependencies())) {
                        errorLogs.add(String.format("列 [%s] 关联了外部表 [%s]，但未在依赖列表中声明此表所属套件！", 
                                col.getColumnName(), relateTable));
                    }
                }
            }
        }

        // 3. 校验数据服务 SQL 表名引用 (基于 Druid AST 解析)
        for (SysLcDataService ds : dataServices) {
            try {
                List<String> sqlTables = SQLUtils.getTables(ds.getExecuteSql(), DbType.mysql);
                for (String table : sqlTables) {
                    if (!isSystemTable(table) && !table.startsWith(expectedPrefix)) {
                        if (!isDependencyDeclared(table, request.getDependencies())) {
                            errorLogs.add(String.format("数据服务 SQL [%s] 关联了外部表 [%s]，但未声明对此套件的依赖！", 
                                    ds.getServiceCode(), table));
                        }
                    }
                }
            } catch (Exception e) {
                errorLogs.add("数据服务 SQL 解析语法错误，SQL: " + ds.getExecuteSql());
            }
        }

        // 4. 汇总抛出错误
        if (!errorLogs.isEmpty()) {
            throw new ServiceException("【套件打包校验失败】:\n" + String.join("\n", errorLogs));
        }
    }

    private boolean isSystemTable(String tableName) {
        return tableName.startsWith("sys_") || tableName.startsWith("gen_") || "ry_config".equalsIgnoreCase(tableName);
    }

    /**
     * 优化项一：改为直接前缀匹配，避免 split 解析时遇到含下划线的套件编码（如 leave_mgr）导致逻辑错误。
     * dependencies 中存储套件编码（如 "kq", "salary"），对应物理前缀为 "lc_kq_", "lc_salary_"。
     */
    private boolean isDependencyDeclared(String tableName, List<String> declaredDependencies) {
        if (Objects.isNull(declaredDependencies) || declaredDependencies.isEmpty()) {
            return false;
        }
        return declaredDependencies.stream()
                .anyMatch(dep -> tableName.startsWith("lc_" + dep + "_"));
    }
}
```

---

## 5. 子应用下载安装与无损升级流程

### 5.1 物理表名完全不变的运行期多数据源路由
由于 Mapper XML 中的表名是固定的，因此下载时，各子应用在**各自独立的物理数据库（Schema）中创建完全同名（如 `lc_kq_record`）的物理表**。
*   在运行期，当子应用 B 调用此功能时，动态数据源路由切到子应用 B 独立的 DB，直接执行 XML 里的 SQL。
*   各子应用 Schema 相互物理隔离，**相同的表名绝对不会发生交叉冲突**。

### 5.2 雪花 ID 全局保留与 JVM 缓存命名空间隔离
子应用在下载安装元数据时，**完全不需要进行任何雪花 ID 的修改和重映射**。所有的原始雪花 ID 直接原封不动执行 SQL 插入目标库（多 DB 下物理隔离主键，完全没有主键冲突）。
*   **内存隔离方案**：为防范 JVM 运行期全局内存缓存覆盖，系统底层所有的低代码页面、模型缓存，全部以 **`DataSourceKey`（当前动态数据源 Key）作为最外层的命名空间**进行多租户逻辑区隔：
    $$\text{Cache Map: } \text{DataSourceKey (子应用ID)} \rightarrow \left( \text{MetaId} \rightarrow \text{MetadataConfig} \right)$$
*   **重大收益**：
    *   **极度简化安装逻辑**：子应用下载安装套件执行 SQL 时，免去了庞大的 AST 重写和外键重写开销，原始 SQL 直接原样运行。
    *   **源码引用零改写**：源码 Vue 文件或 Java 文件中如果硬编码引用了低代码页面 ID（如 `<lc-form :model-id="180123456" />`），该 ID 在子应用中可以直接合法运行并准确定位本库数据。

### 5.3 物理安装流水线

> [!IMPORTANT]
> **优化项三（幂等性保护）**：`sys_suite_sub_app.install_status = '1'` 时前端安装按钮置灰；元数据导入全部使用 `REPLACE INTO`，防止网络超时重试造成重复数据。

1.  **前置冲突预检 (Pre-flight Check)**：
    *   系统解析套件中包含的所有物理表名列表。
    *   检索当前子应用 Schema（`INFORMATION_SCHEMA.TABLES`），校验表名是否已存在：
        *   **已存在且属于本套件历史版本**：走升级流程，执行增量 DDL。
        *   **已存在但不属于本套件**（用户自建同名表）：强行拦截安装并报错，防止覆盖本地数据。
    *   **依赖前置校验**：读取 `dependencies` 字段，检查当前子应用是否已安装所有依赖套件；若未安装，拦截并提示先安装依赖套件。
2.  **物理 DDL 执行**：
    *   更新 `sys_suite_sub_app.install_status = '1'`（安装中）。
    *   切换数据源至子应用：`DynamicDataSourceContextHolder.push(tenantDataSource)`。
    *   顺序执行 SQL 脚本，创建业务物理表（脚本统一使用 `CREATE TABLE IF NOT EXISTS`）。
3.  **元数据导入**：
    *   从 OSS 下载 `metadata_path` 对应的大 JSON 元数据文件到内存，反序列化后执行。
    *   对模型表、字段表、页面表、通用树节点、数据服务等，全部使用 `REPLACE INTO` 幂等写入。
4.  **前端页面物理复制**：
    *   若 `front_package_path` 非空，解压 `front_package.zip`。
    *   **优化项四（路径配置化）**：Java 后端从系统参数表动态读取前端根路径，拼接目标写入路径：
        ```java
        // 从 sys_config 读取，键名: suite.frontend.root.path
        // 示例值: /srv/app/crm-web/src/views/pc
        String frontendRoot = configService.selectConfigByKey("suite.frontend.root.path");
        String targetPath = frontendRoot + "/" + suiteCode + "/";
        FileUtils.copyDirectory(unzippedSrcDir, new File(targetPath));
        ```
    *   各子应用在 `sys_config` 中独立维护各自的前端根路径，互不干扰。
5.  **缓存刷新**：
    *   清空当前子应用对应数据源 Key 的菜单缓存、路由注册缓存与低代码元数据缓存，使新套件功能即时生效。
    *   更新 `sys_suite_sub_app.install_status = '2'`（已安装），写入 `install_time`。

### 5.4 升级更新与分级卸载
1.  **升级 DDL 增量执行**：
    *   主应用发布新版套件时，自动比对并输出增量 SQL（`ALTER TABLE ...`）。
    *   子应用升级时，在本地数据源下依次执行该增量 DDL 脚本。由于主键 ID 保持不变，低代码元数据通过 `REPLACE INTO` 直接平滑覆盖更新。
2.  **定制化页面升级保护（优化项五）**：
    *   `sys_lc_page_source` 表增加 `is_customized char(1)` 字段（默认 `'0'`，`'1'` 表示用户已定制）。
    *   子应用管理员可在低代码编辑器中将某个页面标记为"已定制"（`is_customized = '1'`）。
    *   套件升级导入元数据时，**跳过所有 `is_customized = '1'` 的页面**，只覆盖标准未定制页面，防止用户二次改动丢失。
    *   ```sql
        ALTER TABLE `sys_lc_page_source`
          ADD COLUMN `is_customized` char(1) DEFAULT '0'
          COMMENT '是否已被子应用定制：0随套件升级覆盖，1已定制不自动覆盖' AFTER `vue_source`;
        ```
3.  **前端代码升级与回滚**：
    *   覆盖前，自动将前端原视图文件夹重命名为 `[folder_name]_bak_[timestamp]`。若出错，自动还原前端包并执行数据库 DML 事务回滚，保持高可用性。
4.  **分级卸载**：
    *   *软卸载（隐藏模式，默认）*：逻辑隐藏菜单，删除 `sys_lc_page_registry` 路由，逻辑停用模型（`del_flag = '2'`）。**绝对不删除物理业务表与数据**。
    *   *硬卸载（彻底清除）*：输入密码二次确认。物理 `DROP TABLE`，物理清理库内全部元数据配置，并删除前端物理文件夹下的全部源码文件。

---

## 6. 野生低代码功能向标准套件平滑转化重构引擎

针对功能创建初期未做套件前缀规划的“野生低代码功能”，系统在打包上架阶段提供 **“一键套件化重构向导”**（注：源码套件表名本身固定，无需重命名重构）。为了确保重构后系统在运行期不发生接口调用失败、字段筛选失效或关联分类树数据丢失的问题，重构引擎在执行表名替换时采取了以下全链路级联重写机制：

1.  **定义套件编码**：
    *   弹窗录入套件名称和 `SuiteCode`（如 `kq`）。
2.  **物理表一键重命名**：
    *   数据库层面执行 DDL，将物理表重命名为规范的前缀表名：
        ```sql
        RENAME TABLE lc_attendance TO lc_kq_attendance;
        ```
3.  **元数据表名与字段级联更新**：
    *   更新 `sys_lc_model_table` 表中对应的 `table_name` 为新表名。
    *   **字段关联引用更新**：如果系统中其他低代码模型的字段（如相关字段组件）关联了本表，其在 `sys_lc_model_column` 表中的 `relate` 字段（如旧值 `lc_attendance`）必须执行 SQL 批量级联更新为 `lc_kq_attendance`，防止字段筛选与关联数据配置失效。
4.  **关联通用分类树节点（sys_category_tree）的级联更新**：
    *   在系统底层，远程下拉、级联选择等数据类组件对应的可选项分类树存放在 `sys_category_tree` 表中，以 `[tableName]_[columnName]`（如 `lc_attendance_category_id`）作为 `category_type` 进行分类维护。
    *   重构引擎必须批量执行 SQL 级联更新该表中的所有关联树节点分类类型标识：
        ```sql
        UPDATE sys_category_tree 
        SET category_type = REPLACE(category_type, 'lc_attendance_', 'lc_kq_attendance_')
        WHERE category_type LIKE 'lc_attendance_%';
        ```
    *   若分类树中模块根节点 `node_name` 对应的是旧表名，也需同步修改为新模块名称或新表名。
5.  **页面端 API 接口与 Vue 源码的精准正则替换**：
    *   **Vue 源码属性重写**：低代码页面（如 `sys_lc_page_source.vue_source`）会通过表名作为核心属性请求接口（如 `<lc-list table-name="lc_attendance">` 或是 `:model-name="lc_attendance"`）。重构引擎将通过正则引擎对前端 Vue 页面源码进行全文检索，精准替换为新表名：
        *   正则匹配模式一：`\b(table-name|model-name)="lc_attendance"` 替换为 `"$1=\"lc_kq_attendance\""`
        *   正则匹配模式二：`\b(tableName|modelName)\s*[:=]\s*['"]lc_attendance['"]` 替换为匹配格式对应的新表名。
    *   **数据服务 SQL 替换**：扫描关联的 `sys_lc_data_service`，使用 Druid SQL AST 解析器或正则替换，将 SQL 脚本（如 `SELECT * FROM lc_attendance`）中的旧表名自动替换为 `lc_kq_attendance`。
6.  **本地生命周期绑定**：
    *   在当前子应用本地自动生成套件记录并标记其为“**已安装 v1.0.0 的套件源头**”。这保证了该子系统后续能够顺畅地接收来自市场的更新。



---

## 7. 套件访问权限控制（优化项六）

套件市场默认对所有子应用公开（`visibility = '0'`）。若需限制内部私有套件的订阅范围，通过以下机制控制：

| visibility 值 | 含义 | 生效逻辑 |
|:--|:--|:--|
| `'0'` 公开 | 所有子应用均可见并下载 | 无需额外配置 |
| `'1'` 私有 | 仅 `owner_sub_app` 所在子应用可见 | 安装接口校验当前登录子应用 ID |
| `'2'` 白名单 | 仅白名单内的子应用可见并下载 | JOIN `sys_suite_allowed_apps` 做授权校验 |

**后端校验切入点**：套件市场列表查询接口（`listSuiteMarket`）增加 `visibility` 过滤条件；白名单模式时 JOIN `sys_suite_allowed_apps` 做鉴权。

---

## 8. 设计优化项汇总（审查结论）

以下为设计评审中发现并已写入方案的 6 项优化，供开发阶段逐一对照落地：

| # | 问题描述 | 风险 | 解决方案 | 涉及章节 |
|:--|:--|:--|:--|:--|
| 1 | `isDependencyDeclared` 用 `split` 反解套件编码，含下划线编码时逻辑错误 | 🔴 高 | 改为 `startsWith("lc_dep_")` 直接前缀匹配 | §4.2 |
| 2 | `suite_metadata text` 存大 JSON，多版本后数据库无限膨胀 | 🟡 中 | 新增 `metadata_path`，大 JSON 剥离上传 OSS | §3.2 |
| 3 | 安装无幂等保护，超时重试产生重复元数据 | 🟡 中 | 全量 `REPLACE INTO`，安装中时前端按钮置灰 | §5.3 |
| 4 | 前端目标路径写死，无法适应各子应用不同部署结构 | 🔴 高 | `sys_config` 表 key `suite.frontend.root.path` 动态配置 | §5.3 |
| 5 | 套件升级覆盖元数据，丢失子应用用户的二次定制内容 | 🟡 中 | `sys_lc_page_source.is_customized` 标记跳过定制页 | §5.4 |
| 6 | 套件市场无访问控制，内部套件对外暴露 | 🟢 低 | `visibility` 字段 + `sys_suite_allowed_apps` 白名单表 | §3.1、§7 |
