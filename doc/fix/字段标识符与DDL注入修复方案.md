# 低代码字段标识符与 DDL 注入风险修复方案

| 项 | 内容 |
|---|---|
| 缺陷编号 | 建议：`LC-DDL-001`（待分配） |
| 所属模块 | `huidiandian-expand/huidiandian-lowCode`（表单引擎·字段维护） |
| 缺陷等级 | **高**（可导致任意数据表结构被破坏） |
| 缺陷类型 | 输入校验缺失 / SQL（DDL）注入 |
| 影响版本 | 当前 dev 分支 |
| 修复影响面 | 后端 4 个文件 + 1 个新建文件；前端无需改动；**不影响存量数据（已实测）** |

---

## 1. 缺陷概述

表单引擎的字段维护接口在保存字段时，会把字段的**物理名称、字段类型、字段描述**直接拼接进 DDL 语句执行。前端虽有正则校验（`^[a-z][a-z0-9_]*$`），但**后端完全没有校验**，任何绕过前端的请求（Postman、脚本、篡改请求）都能写入非法标识符。

由于 DDL 使用 MyBatis 的 `${}` 直接拼接（而非 `#{}` 参数化），攻击者可通过构造字段名或字段类型**闭合反引号后追加任意 DDL**，最严重的后果是删除/篡改任意数据表。

---

## 2. 缺陷定位

### 2.1 调用链

```
新增字段  POST /api/lc/model/column
          → SysLcModelServiceImpl.insertModelColumn      :267 校验入口（仅校验关联搜索条件）
                                                        :348/:351 → executeAddColumnDdl → addPhysicalColumn
          （启用 MQ 时）ModelDdlConsumer:42             → executeAddColumnDdl → addPhysicalColumn
修改字段  PUT  /api/lc/model/column
          → SysLcModelServiceImpl.updateModelColumn     :361 校验入口（同上）
                                                        :369 → modifyPhysicalColumnTypeIfNeeded
                                                        :431 countColumnData（SELECT 拼接）
                                                        :440 modifyPhysicalColumn（MODIFY 拼接）
删除字段  DELETE /api/lc/model/column/{id}
          → SysLcModelServiceImpl.removeModelColumn     :567 dropPhysicalColumn（DROP 拼接）
新增表单  POST /api/lc/model/table
          → SysLcModelServiceImpl.insertModelTable      :134-208 → createPhysicalTable（CREATE 拼接）
```

### 2.2 注入面清单

| # | 文件:行 | 语句 | 危险参数 | 现状 |
|---|---|---|---|---|
| 1 | `SysLcModelColumnMapper.xml:204` | `ALTER TABLE \`${tableName}\` ADD COLUMN \`${columnName}\` ${columnType} COMMENT '${columnComment}'` | 表名、列名、类型、注释 | 全部未校验 |
| 2 | `SysLcModelColumnMapper.xml:227` | `ALTER TABLE \`${tableName}\` DROP COLUMN \`${columnName}\`` | 表名、列名 | 全部未校验 |
| 3 | `SysLcModelColumnMapper.xml:232` | `SELECT COUNT(1) FROM \`${tableName}\` WHERE \`${columnName}\` IS NOT NULL` | 表名、列名 | 全部未校验 |
| 4 | `SysLcModelColumnMapper.xml:237` | `ALTER TABLE \`${tableName}\` MODIFY COLUMN \`${columnName}\` ${columnType} COMMENT '${columnComment}'` | 表名、列名、类型、注释 | 全部未校验 |
| 5 | `SysLcModelTableMapper.xml:137` | `CREATE TABLE \`${tableName}\` (...)` | 表名 | 未校验（同表 `COMMENT=#{tableComment}` 已参数化，可作对照） |

### 2.3 现有校验的实际覆盖范围

`SysLcModelServiceImpl.validateModelColumn`（:1294-1301）当前只做了一件事：

```java
private void validateModelColumn(SysLcModelColumn modelColumn) {
    if ("input-relate".equals(modelColumn.getComponentType())
            && ("part_fill".equals(modelColumn.getRelateType()))) {
        if (StringUtils.isEmpty(modelColumn.getRelateSearch())) {
            throw new ServiceException("部分填写或快速添加模式下，必须配置搜索条件（填写字段配置词）");
        }
    }
}
```

**没有**任何标识符、类型、注释的合法性校验。前端 `column.vue:329-332` 的 `^[a-z][a-z0-9_]*$` 是唯一防线，而后端接口本身没有其它鉴权前置（字段接口仅校验 `lowcode:column:*` 权限，拥有该权限的用户即可绕过前端）。

---

## 3. 风险评估

| 维度 | 评估 |
|---|---|
| 可利用性 | **高**。任何能调用字段保存接口的账号（拥有 `lowcode:column:add/edit` 权限）或能伪造该请求的攻击者均可利用 |
| 影响范围 | `ALTER TABLE` / `DROP COLUMN` 可被替换为任意 DDL：删表、删列、改列、跨表操作（取决于数据库账号权限） |
| 数据损失 | 物理删除不可恢复（除备份外） |
| 检测难度 | 中。DDL 无审计日志，事后难以定位操作人 |
| 当前是否已被利用 | 未发现被利用痕迹（存量数据 100% 合规，见第 4 节），属**未爆发的存量风险** |

补充：`columnComment` 用 `'${...}'` 单引号包裹且未转义，即使不构成注入，正常业务中输入英文单引号（如"客户's 名称"）也会造成 SQL 语法错误。

---

## 4. 存量数据体检（修复前必做，已在本机 `nlqp2t` 库执行）

校验规则必须与存量数据兼容，否则会导致历史字段无法编辑。实测结果：

| 体检项 | 结果 | 结论 |
|---|---|---|
| `column_name` 符合 `^[a-z][a-z0-9_]*$` | **841 / 841 全部合规**，不合规 0 条 | 新增校验不会影响存量字段 |
| `table_name` 符合同一规则 | 38 个模型**全部合规**，不合规 0 条 | 同上 |
| `column_comment` 含单引号或反斜杠 | **0 条** | 增加注释字符限制不影响存量数据 |
| 列名/表名最大长度 | 21 / 21 字符（MySQL 上限 64） | 长度限制安全 |
| 同表同列名重复 | 0 条 | 无历史脏数据 |
| `column_type` 实际取值 | 21 种：`varchar(255)`、`bigint`、`datetime`、`char(1)`、`VARCHAR(32)`、`VARCHAR(1000)`、`text`、`varchar(64)`、`varchar(100)`、`varchar(50)`、`varchar(20)`、`int`、`varchar(500)`、`varchar(30)`、`varchar(11)`、`tinyint(1)`、`json`、`varchar(200)`、`longblob`、`varchar(2)`、`varchar(128)` | 类型白名单必须覆盖以上全部（含大小写混用） |

体检 SQL（可复用于其它环境）：

```sql
-- 标识符合规性
SELECT COUNT(*) total,
       SUM(column_name REGEXP '^[a-z][a-z0-9_]*$') ok,
       SUM(NOT (column_name REGEXP '^[a-z][a-z0-9_]*$')) bad
FROM sys_lc_model_column WHERE del_flag = '0';

SELECT COUNT(*) total,
       SUM(NOT (table_name REGEXP '^[a-z][a-z0-9_]*$')) bad
FROM sys_lc_model_table WHERE del_flag = '0';

-- 注释中的危险字符
SELECT COUNT(*) FROM sys_lc_model_column
WHERE del_flag = '0' AND (column_comment LIKE '%''%' OR column_comment LIKE '%\\%');

-- 类型取值全量（用于确认白名单覆盖）
SELECT column_type, COUNT(*) c FROM sys_lc_model_column WHERE del_flag = '0'
GROUP BY column_type ORDER BY c DESC;
```

---

## 5. 修复方案

### 5.1 总体思路（分层防御）

```
① Controller 层（可选）  实体注解 + @Validated        ← 第一道，仅拦 HTTP 入口
② Service 层（必须）     validateModelColumn 扩展     ← 主防线，覆盖新增/修改/批量保存
③ MQ 消费层（必须）      execute*Ddl 内二次校验        ← 防消息伪造/重放，MQ 路径绕过 Controller
④ Mapper 层（纵深）      注释改 #{} 参数化 + 类型白名单 ← 最小化拼接面
⑤ 运维层（可选）         数据库账号权限收敛 + DDL 审计日志
```

核心原则：**只要进入 DDL 拼接，标识符必须是白名单正则匹配过的值，类型必须在枚举白名单内，注释不得含引号/反斜杠/分号/反引号。**

### 5.2 校验规则定义

| 对象 | 规则 | 依据 |
|---|---|---|
| 表名 / 列名 | `^[a-z][a-z0-9_]{0,63}$` | 与前端正则一致，增加 64 长度上限（MySQL 标识符上限）；存量为 21 字符 |
| 列类型 | 类型名白名单 + 可选 `(长度[,精度])`，大小写不敏感 | 覆盖存量 21 种取值；排除 `enum(...)`、`set(...)` 等可嵌入字面量的类型 |
| 注释 | 长度 ≤255，且**禁止** `'` `"` `\` `;` `` ` `` | 库列为 `varchar(255)`；禁用字符可从根上消除字面量闭合风险 |

### 5.3 代码补丁

#### P1 新增校验工具类

新建 `huidiandian-common/src/main/java/com/huidiandian/common/utils/sql/SqlDdlValidator.java`（与既有 `SqlUtil` 同包，符合公共工具归置约定）：

```java
package com.huidiandian.common.utils.sql;

import java.util.regex.Pattern;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码 DDL 参数校验工具
 * <p>
 * 低代码建表/改表语句由 MyBatis 以 ${} 直接拼接生成，标识符、字段类型、注释
 * 必须在拼接前完成白名单校验，避免 DDL 注入。
 *
 * @author 平台组
 */
public class SqlDdlValidator {

    /** 合法标识符：小写字母开头，仅含小写字母、数字、下划线，长度不超过 64（MySQL 标识符上限） */
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,63}$");

    /** 合法列类型：类型名 + 可选长度/精度，大小写不敏感 */
    private static final Pattern COLUMN_TYPE_PATTERN = Pattern.compile(
            "^(?i)(tinyint|smallint|mediumint|int|integer|bigint|decimal|numeric|float|double|"
                    + "char|varchar|tinytext|text|mediumtext|longtext|json|"
                    + "date|datetime|timestamp|time|year|blob|tinyblob|mediumblob|longblob)"
                    + "(\\([0-9]{1,4}(,[0-9]{1,2})?\\))?$");

    /** 注释中禁止出现的字符：引号、反斜杠、反引号、分号会破坏 SQL 字面量或语句边界 */
    private static final Pattern FORBIDDEN_COMMENT_PATTERN = Pattern.compile("['\"\\\\;`]");

    /** 注释最大长度，与 sys_lc_model_column.column_comment 的 varchar(255) 对齐 */
    private static final int MAX_COMMENT_LENGTH = 255;

    private SqlDdlValidator() {
    }

    /**
     * 校验表名/列名等 SQL 标识符
     *
     * @param identifier 待校验标识符
     * @param label      用于提示的业务名称，如"字段物理名称"
     */
    public static void validateIdentifier(String identifier, String label) {
        if (StringUtils.isEmpty(identifier)) {
            throw new ServiceException(label + "不能为空");
        }
        if (!IDENTIFIER_PATTERN.matcher(identifier).matches()) {
            throw new ServiceException(label + "不合法：只允许小写字母开头，由小写字母、数字、下划线组成，且不超过 64 个字符");
        }
    }

    /**
     * 校验物理列类型
     *
     * @param columnType 列类型，如 varchar(255)、BIGINT
     */
    public static void validateColumnType(String columnType) {
        // 允许为空：insertModelColumn / updateModelColumn 存在"类型为空则兜底 VARCHAR(255)"的历史逻辑，
        // 此处只校验非空值的合法性，避免破坏既有兜底行为
        if (StringUtils.isEmpty(columnType)) {
            return;
        }
        if (!COLUMN_TYPE_PATTERN.matcher(columnType.trim()).matches()) {
            throw new ServiceException("字段类型不合法：" + columnType);
        }
    }

    /**
     * 校验字段注释（将写入 DDL 的 COMMENT 子句）
     *
     * @param comment 注释内容
     * @param label   用于提示的业务名称
     */
    public static void validateComment(String comment, String label) {
        if (StringUtils.isEmpty(comment)) {
            return;
        }
        if (comment.length() > MAX_COMMENT_LENGTH) {
            throw new ServiceException(label + "长度不能超过 " + MAX_COMMENT_LENGTH + " 个字符");
        }
        if (FORBIDDEN_COMMENT_PATTERN.matcher(comment).find()) {
            throw new ServiceException(label + "不能包含引号、反斜杠、分号或反引号");
        }
    }

    /**
     * 一次性校验列相关 DDL 参数
     *
     * @param tableName     物理表名
     * @param columnName    物理列名
     * @param columnType    列类型
     * @param columnComment 列注释
     */
    public static void validateColumnDdl(String tableName, String columnName, String columnType, String columnComment) {
        validateIdentifier(tableName, "物理表名");
        validateIdentifier(columnName, "字段物理名称");
        // 即将执行 DDL，此时类型必须已确定（上游为空时已兜底为 VARCHAR(255)）
        if (StringUtils.isEmpty(columnType)) {
            throw new ServiceException("字段类型不能为空");
        }
        validateColumnType(columnType);
        validateComment(columnComment, "字段名称");
    }
}
```

#### P2 扩展 Service 校验入口（主防线）

`SysLcModelServiceImpl.java:1294`，把 `validateModelColumn` 扩展为包含 DDL 参数校验（该方法是 `insertModelColumn:267` 与 `updateModelColumn:361` 的公共入口，一处修改即覆盖新增/修改/批量保存）：

```java
    private void validateModelColumn(SysLcModelColumn modelColumn) {
        // ① 标识符与类型校验：防止 DDL 注入（${} 直接拼接）
        SqlDdlValidator.validateIdentifier(modelColumn.getColumnName(), "字段物理名称");
        SqlDdlValidator.validateColumnType(modelColumn.getColumnType());
        SqlDdlValidator.validateComment(modelColumn.getColumnComment(), "字段名称");

        // ② 关联字段业务校验（原有逻辑）
        if ("input-relate".equals(modelColumn.getComponentType())
                && ("part_fill".equals(modelColumn.getRelateType()))) {
            if (StringUtils.isEmpty(modelColumn.getRelateSearch())) {
                throw new ServiceException("部分填写或快速添加模式下，必须配置搜索条件（填写字段配置词）");
            }
        }
    }
```

顶部新增 import：

```java
import com.huidiandian.common.utils.sql.SqlDdlValidator;
```

> **顺序与空值注意事项（务必遵守，否则会误伤既有流程）**
>
> 1. `insertModelColumn:299-301` 存在"`columnType` 为空则兜底 `VARCHAR(255)`"的逻辑，且位于 `validateModelColumn:267` **之后**。因此 `validateColumnType` 必须**允许空值**（仅校验非空值），否则 AI 批量保存等不传类型的场景会被拦截。
> 2. `updateModelColumn:367` 会调用 `normalizeColumnTypeByOptionType` 纠正物理类型（文本选项强制 `VARCHAR(255)`），该步骤同样在校验之后；其产出（`VARCHAR(255)` 或字典 `lc_component_to_mysql_type` 的类型）都在白名单内，不会与新校验冲突。
> 3. 仅在"即将执行 DDL"的路径（P4 的 `execute*Ddl`）要求类型非空 —— 见 `validateColumnDdl`。

#### P3 表名校验（新增表单）

`SysLcModelServiceImpl.insertModelTable`（:134-208）在确定最终 `tableName` 之后、执行建表之前插入一行校验：

```java
        // 物理表名可能来自前端手工输入，执行 DDL 前必须校验
        SqlDdlValidator.validateIdentifier(table.getTableName(), "物理表名");
        SqlDdlValidator.validateComment(table.getTableComment(), "模型描述");
```

（位置建议：紧邻现有"元数据表名唯一校验 `:143-146`"与"物理表存在性校验 `:148-151`"之后，保持校验集中。）

#### P4 MQ 消费路径二次校验（防消息伪造）

`SysLcModelServiceImpl.java:1308-1316`，两个 `execute*Ddl` 方法都对入参独立校验，避免依赖上游：

```java
    @Override
    public void executeCreateTableDdl(String tableName, String tableComment) {
        SqlDdlValidator.validateIdentifier(tableName, "物理表名");
        SqlDdlValidator.validateComment(tableComment, "模型描述");
        sysLcModelTableMapper.createPhysicalTable(tableName, tableComment);
    }

    @Override
    public void executeAddColumnDdl(String tableName, String columnName, String columnType, String columnComment) {
        SqlDdlValidator.validateColumnDdl(tableName, columnName, columnType, columnComment);
        sysLcModelColumnMapper.addPhysicalColumn(tableName, columnName, columnType, columnComment);
    }
```

同步在 `removeModelColumn`（:567 之前）与 `modifyPhysicalColumnTypeIfNeeded`（:440 之前）补一行：

```java
        SqlDdlValidator.validateIdentifier(table.getTableName(), "物理表名");
        SqlDdlValidator.validateIdentifier(columnName, "字段物理名称");
```

#### P5 Mapper 层注释参数化（纵深防御）

`SysLcModelColumnMapper.xml` 三处把注释由 `${}` 改为 `#{}`（与 `SysLcModelTableMapper.xml:150` 的 `COMMENT=#{tableComment}` 写法一致，该写法已在生产验证可用）：

```xml
    <!-- 物理新增列 -->
    <update id="addPhysicalColumn">
        ALTER TABLE `${tableName}` ADD COLUMN `${columnName}` ${columnType} COMMENT #{columnComment}
    </update>

    <!-- 物理修改列类型 -->
    <update id="modifyPhysicalColumn">
        ALTER TABLE `${tableName}` MODIFY COLUMN `${columnName}` ${columnType} COMMENT #{columnComment}
    </update>
```

说明：

- `${tableName}` / `${columnName}` / `${columnType}` **不能**参数化（标识符与类型不是值），只能依靠 P1~P4 的白名单校验，这正是 P1 存在的意义。
- 若目标环境开启了服务端预处理（`useServerPrepStmts=true`）导致 DDL 不接受占位符，则保留 `${columnComment}` 原写法 — 此时由 P2 的"注释禁用引号/反斜杠"兜底，同样不存在注入面。两种写法择一即可，**不可两者都不做**。

### 5.4 可选加固（建议同批次或后续迭代）

1. **Controller 层注解校验**：`SysLcModelColumn.columnName` 增加 `@Pattern(regexp = "^[a-z][a-z0-9_]{0,63}$", message = "字段物理名称不合法")`，接口加 `@Validated`，实现快速失败与统一错误响应（注意：MQ 路径不经过 Controller，②③ 仍必须保留）。
2. **DDL 审计日志**：`execute*Ddl` 内记录操作人（`SecurityUtils.getUsername()`）、表名、列名、SQL 摘要到操作日志，便于事后追溯。
3. **数据库账号权限收敛**：低代码业务库账号不应具备跨库 DDL 权限（如 `DROP` 其它 schema），把破坏面限制在业务库内。
4. **前端体验对齐**：后端报错信息已与前端正则一致，可在前端保存前提示"物理名称只允许小写字母/数字/下划线"，减少无谓往返。

---

## 6. 验证方案

### 6.1 单元测试用例（`SqlDdlValidatorTest`）

| 用例 | 输入 | 期望 |
|---|---|---|
| 合法列名 | `phone_number`、`a`、`col_1` | 通过 |
| 大写字母 | `PhoneNumber` | 抛异常 |
| 数字开头 | `1col` | 抛异常 |
| 含连字符/空格 | `col-name`、`col name` | 抛异常 |
| 超长 | 65 字符 | 抛异常 |
| 注入载荷 | `` a`; DROP TABLE sys_user; -- `` | 抛异常 |
| 合法类型 | `varchar(255)`、`BIGINT`、`text`、`tinyint(1)`、`decimal(10,2)`、`json`、`longblob` | 通过 |
| 非法类型 | `varchar(255); DROP TABLE t`、`enum('a','b')`、`varchar(99999)` | 抛异常 |
| 合法注释 | `客户名称`、`备注（含括号）` | 通过 |
| 注释含单引号 | `客户's名称` | 抛异常 |
| 注释超长 | 256 字符 | 抛异常 |

### 6.2 接口级回归用例（绕过前端直接调用，务必执行）

```bash
# 1) 非法列名（注入载荷）→ 期望业务异常，数据库无任何变化
curl -X POST "$HOST/api/lc/model/column" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"tableId":<ID>,"columnName":"a`; DROP TABLE sys_user; --","columnComment":"x","componentType":"input","columnType":"varchar(255)"}'

# 2) 非法类型 → 期望业务异常
curl -X POST "$HOST/api/lc/model/column" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"tableId":<ID>,"columnName":"test_col","columnComment":"x","componentType":"input","columnType":"varchar(9); DROP TABLE t"}'

# 3) 注释含单引号 → 期望业务异常
... -d '{"columnName":"test_col2","columnComment":"it'"'"'s name",...}'

# 4) 正常新增 → 期望成功，且 physical 列被创建
... -d '{"columnName":"test_col3","columnComment":"测试字段","componentType":"input","columnType":"varchar(255)",...}'

# 5) 正常修改类型 / 正常删除 → 期望成功
```

验证后清理：删除测试字段（逻辑删除 + 物理删除各验证一次）。

### 6.3 存量兼容验证

1. 修复上线前执行第 4 节体检 SQL，确认三项不合规计数均为 0（本机结果：0 / 0 / 0）。
2. 上线后随机打开 2~3 个表单进入字段维护页，逐条触发一次"修改保存"，确认历史字段不被新校验拦截。
3. 回归字段维护全流程：新增字段 → 修改开关 → 拖拽排序 → 修改类型 → 删除字段 → 可视化页保存所有配置。

---

## 7. 发布、回滚与工作量

| 项 | 说明 |
|---|---|
| 变更文件 | 新增 `SqlDdlValidator.java`；修改 `SysLcModelServiceImpl.java`（4 处）、`SysLcModelColumnMapper.xml`（2 处）；（可选）`SysLcModelColumn.java`、Controller |
| 数据库变更 | **无**（不涉及表结构、字典、数据订正） |
| 兼容性 | 存量数据 100% 合规（第 4 节实测），正常业务路径不受影响；仅拦截原本"非法但能执行"的请求 |
| 回滚方式 | 代码回滚即可。校验失败只抛 `ServiceException`，不产生数据副作用，无中间态需要清理 |
| 灰度建议 | 可先在测试环境全量验证 6.2 用例，再与字段维护相关的其它改动合并发布 |
| 预估工作量 | 后端 0.5 人日（含单测）+ 测试 0.5 人日 |
| 验收标准 | 6.1 全部用例通过；6.2 中 1~3 号载荷被拒绝且数据库无变化，4~5 号正常成功；6.3 回归通过 |

---

## 8. 附：本方案发现过程中确认的关联事实

1. 前端已有同规则正则（`column.vue:329-332`，`^[a-z][a-z0-9_]*$`），后端补校验后两端规则一致，不会出现"前端能填、后端拒绝"的错配。
2. `SysLcModelTableMapper.xml:150` 的 `COMMENT=#{tableComment}` 已参数化，说明本项目 DDL 使用 `#{}` 可行（P5 有先例可依）。
3. `SysLcModelColumnMapper.xml:158-159` 的"物理表存在性检查"使用了 `#{}` 参数化，可作为标识符校验的替代思路参考（但不能替代白名单，因为 DDL 本身仍需拼接）。
4. 同类风险也存在于表单管理页的"多选删除"（前端传多个 ID、后端 `@PathVariable Long id`），属独立缺陷，不在本方案范围内，建议单独立项。
