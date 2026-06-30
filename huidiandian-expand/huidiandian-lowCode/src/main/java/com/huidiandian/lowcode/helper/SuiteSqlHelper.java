package com.huidiandian.lowcode.helper;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 低代码套件 SQL 解析与执行辅助工具类
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
public class SuiteSqlHelper {

    private static final Logger log = LoggerFactory.getLogger(SuiteSqlHelper.class);

    /**
     * 拆分 DDL 脚本：逐字符扫描，跳过单行注释(--)与多行注释(斜杠星星)、字符串字面量、单引号字符串，
     * 只在语句外的分号处切分，避免注释内或字符串内的分号被误切。
     *
     * @param ddlSql 原始 DDL SQL 字符串
     * @return 拆分后的 SQL 语句列表
     */
    public static List<String> splitSqlStatements(String ddlSql) {
        List<String> statements = new ArrayList<>();
        if (ddlSql == null || ddlSql.isEmpty()) {
            return statements;
        }
        StringBuilder current = new StringBuilder();
        int len = ddlSql.length();
        int i = 0;
        while (i < len) {
            char ch = ddlSql.charAt(i);
            // 多行注释
            if (ch == '/' && i + 1 < len && ddlSql.charAt(i + 1) == '*') {
                int end = ddlSql.indexOf("*/", i + 2);
                if (end < 0) {
                    i = len;
                } else {
                    i = end + 2;
                }
                continue;
            }
            // 单行注释
            if (ch == '-' && i + 1 < len && ddlSql.charAt(i + 1) == '-') {
                int nl = ddlSql.indexOf('\n', i + 2);
                if (nl < 0) {
                    i = len;
                } else {
                    current.append(ddlSql, i, nl);
                    i = nl;
                }
                continue;
            }
            // 反引号/双引号包裹的标识符
            if (ch == '`' || ch == '"') {
                char quote = ch;
                current.append(ch);
                i++;
                while (i < len) {
                    char c = ddlSql.charAt(i);
                    current.append(c);
                    if (c == '\\' && i + 1 < len) {
                        current.append(ddlSql.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (c == quote) {
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            // 单引号字符串
            if (ch == '\'') {
                current.append(ch);
                i++;
                while (i < len) {
                    char c = ddlSql.charAt(i);
                    current.append(c);
                    if (c == '\\' && i + 1 < len) {
                        current.append(ddlSql.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (c == '\'') {
                        // 处理 SQL 标准的 '' 转义
                        if (i + 1 < len && ddlSql.charAt(i + 1) == '\'') {
                            current.append('\'');
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            // 语句分界
            if (ch == ';') {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
                i++;
                continue;
            }
            current.append(ch);
            i++;
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }

    /**
     * 执行 DDL 语句物理建表，并支持发生异常时事务软回滚（MySQL DDL 隐式提交，需显式 DROP）
     *
     * @param ddlSql       物理建表 DDL
     * @param jdbcTemplate 租户数据库连接模板
     * @return 本次物理创建成功的表名列表
     */
    public static List<String> executeDdlWithRollback(String ddlSql, JdbcTemplate jdbcTemplate) {
        List<String> createdTables = new ArrayList<>();
        List<String> statements = splitSqlStatements(ddlSql);
        try {
            for (String stmt : statements) {
                String upper = stmt.toUpperCase();
                if (upper.startsWith("CREATE TABLE")) {
                    String tName = extractTableNameFromCreate(stmt);
                    if (tName != null) {
                        createdTables.add(tName);
                    }
                }
                jdbcTemplate.execute(stmt);
            }
        } catch (Exception e) {
            log.error("DDL 执行失败，开始回滚已建物理表: {}", createdTables, e);
            Set<String> failedRollbackTables = rollbackCreatedTables(createdTables, jdbcTemplate);
            if (!failedRollbackTables.isEmpty()) {
                log.error("严重警告：以下物理表回滚失败，需人工清理: {}", failedRollbackTables);
                throw new ServiceException(String.format(
                        "执行物理建表DDL失败: %s。【残留表需人工清理: %s】",
                        e.getMessage(), String.join(",", failedRollbackTables)))
                        .setDetailMessage(e.getMessage());
            }
            throw new ServiceException("执行物理建表DDL失败: " + e.getMessage()).setDetailMessage(e.getMessage());
        }
        return createdTables;
    }

    /**
     * 从 CREATE TABLE [IF NOT EXISTS] `table_name` 语句中提取表名
     *
     * @param stmt SQL 语句
     * @return 表名
     */
    public static String extractTableNameFromCreate(String stmt) {
        if (stmt == null) {
            return null;
        }
        String[] tokens = stmt.split("\\s+");
        for (int k = 0; k < tokens.length - 1; k++) {
            if ("TABLE".equalsIgnoreCase(tokens[k])) {
                String next = tokens[k + 1];
                if ("IF".equalsIgnoreCase(next)) {
                    // CREATE TABLE IF NOT EXISTS `xxx`
                    for (int m = k + 2; m < tokens.length; m++) {
                        String t = tokens[m];
                        if (!"NOT".equalsIgnoreCase(t) && !"EXISTS".equalsIgnoreCase(t)) {
                            return stripQuotes(t);
                        }
                    }
                    return null;
                }
                return stripQuotes(next);
            }
        }
        return null;
    }

    /**
     * 过滤名称包裹字符（反引号、引号）
     *
     * @param name 带有包裹字符的名称
     * @return 过滤后的名称
     */
    public static String stripQuotes(String name) {
        if (name == null) {
            return null;
        }
        String t = name.trim();
        if (t.length() >= 2 && (t.charAt(0) == '`' && t.charAt(t.length() - 1) == '`'
                || t.charAt(0) == '"' && t.charAt(t.length() - 1) == '"')) {
            return t.substring(1, t.length() - 1);
        }
        // 去掉尾部括号或分号残留
        int paren = t.indexOf('(');
        if (paren > 0) {
            t = t.substring(0, paren);
        }
        return t.trim();
    }

    /**
     * 清理已经物理创建出的表。逆序 DROP，避免外键依赖顺序错误
     * 内置最多 3 次重试（间隔 1s / 2s / 4s），返回最终仍无法删除的表名集合
     *
     * @param createdTables 待清理表名列表
     * @param jdbcTemplate  租户数据库连接模板
     * @return 清理失败的表集合
     */
    public static Set<String> rollbackCreatedTables(List<String> createdTables, JdbcTemplate jdbcTemplate) {
        Set<String> failedTables = new LinkedHashSet<>();
        if (createdTables == null || createdTables.isEmpty()) {
            return failedTables;
        }
        List<String> reversed = new ArrayList<>(createdTables);
        Collections.reverse(reversed);
        for (String tName : reversed) {
            boolean dropped = false;
            String safeName = tName.replace("`", "");
            for (int attempt = 0; attempt < 3; attempt++) {
                try {
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + safeName + "`");
                    log.warn("DDL 回滚：清理已建物理表 [{}] (第{}次尝试成功)", tName, attempt + 1);
                    dropped = true;
                    break;
                } catch (Exception dropEx) {
                    if (attempt < 2) {
                        long delayMs = (long) Math.pow(2, attempt) * 1000L;
                        log.warn("DDL 回滚清理表 [{}] 第{}次失败，{}ms后重试: {}",
                                tName, attempt + 1, delayMs, dropEx.getMessage());
                        try {
                            Thread.sleep(delayMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    } else {
                        log.error("DDL 回滚清理表 [{}] 3次重试均失败，最终错误: {}", tName, dropEx.getMessage());
                    }
                }
            }
            if (!dropped) {
                failedTables.add(safeName);
            }
        }
        return failedTables;
    }

    /**
     * 降级建表逻辑：当 SHOW CREATE TABLE 不可用时，从已拉取的字段列元数据生成完整的建表语句。
     * 至少保证 id / del_flag 两个核心字段存在。
     *
     * @param tName            物理表名
     * @param tableId          表模型ID
     * @param tableNameMapping 表名映射
     * @param columnList       字段列元数据
     * @return 降级建表的 DDL 字符串
     */
    public static String buildFallbackCreateTable(String tName, Long tableId, Map<String, String> tableNameMapping,
                                                    List<SysLcModelColumn> columnList) {
        StringBuilder ddl = new StringBuilder();
        ddl.append("CREATE TABLE IF NOT EXISTS `").append(tName).append("` (\n");
        ddl.append("  `id` BIGINT NOT NULL PRIMARY KEY COMMENT '主键',\n");

        for (SysLcModelColumn col : columnList) {
            if (col.getTableId() != null && col.getTableId().equals(tableId)
                    && col.getColumnName() != null && !"id".equalsIgnoreCase(col.getColumnName())
                    && !"del_flag".equalsIgnoreCase(col.getColumnName())) {
                String colType = col.getColumnType();
                if (colType == null || colType.trim().isEmpty()) {
                    colType = "VARCHAR(255)";
                }
                String nullable = (col.getIsRequired() != null && col.getIsRequired() == 1) ? " NOT NULL" : "";
                String comment = (col.getColumnComment() != null && !col.getColumnComment().isEmpty())
                        ? " COMMENT '" + col.getColumnComment().replace("'", "''") + "'"
                        : "";
                ddl.append("  `").append(col.getColumnName()).append("` ").append(colType).append(nullable).append(comment).append(",\n");
            }
        }

        ddl.append("  `del_flag` CHAR(1) DEFAULT '0' COMMENT '删除标志'\n");
        ddl.append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;\n");

        String ddlStr = ddl.toString();
        if (tableNameMapping != null && !tableNameMapping.isEmpty()) {
            List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
            sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));
            for (Map.Entry<String, String> entry : sortedMapping) {
                ddlStr = ddlStr.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
            }
        }
        return ddlStr + "\n";
    }

    /**
     * 通用批量 REPLACE INTO 写入数据库元数据
     *
     * @param tableName    表名
     * @param rows         数据行 Map 列表
     * @param jdbcTemplate 数据库连接模板
     */
    public static void replaceIntoTable(String tableName, List<Map<String, Object>> rows, JdbcTemplate jdbcTemplate) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (Map<String, Object> row : rows) {
            StringBuilder sql = new StringBuilder("REPLACE INTO `").append(tableName).append("` (");
            StringBuilder values = new StringBuilder("VALUES (");
            List<Object> args = new ArrayList<>();
            int i = 0;
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                if (i > 0) {
                    sql.append(", ");
                    values.append(", ");
                }
                sql.append("`").append(entry.getKey()).append("`");
                values.append("?");
                args.add(entry.getValue());
                i++;
            }
            sql.append(") ").append(values).append(")");
            jdbcTemplate.update(sql.toString(), args.toArray());
        }
    }

    /**
     * 将 ID 列表转为逗号分隔字符串
     *
     * @param list ID列表
     * @return 逗号分隔的字符串
     */
    public static String listToCsv(List<Long> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
