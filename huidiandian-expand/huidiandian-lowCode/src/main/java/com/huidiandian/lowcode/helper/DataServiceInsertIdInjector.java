package com.huidiandian.lowcode.helper;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * INSERT 语句自动注入雪花主键。
 * 业务表 id 为 BIGINT 主键且无 AUTO_INCREMENT，必须由应用侧生成。
 */
public final class DataServiceInsertIdInjector {

    private static final Logger log = LoggerFactory.getLogger(DataServiceInsertIdInjector.class);

    private DataServiceInsertIdInjector() {
    }

    /**
     * 三种写法分别处理：
     * <ol>
     *   <li>SQL 已含 :id 占位符 → 只补参数值</li>
     *   <li>INSERT ... VALUES → 注入 id 列和 :id 占位符</li>
     *   <li>INSERT ... SELECT → 用 ROW_NUMBER + 基础雪花 ID 为每行生成唯一主键</li>
     * </ol>
     *
     * @param sql    原始 SQL
     * @param params 参数 Map（会写入 id / snowflakeBase）
     * @return 可能改写后的 SQL
     */
    public static String injectIfNeeded(String sql, Map<String, Object> params) {
        if (StringUtils.isEmpty(sql) || params == null) {
            return sql;
        }
        String lowSql = sql.trim().toLowerCase();
        if (!lowSql.startsWith("insert")) {
            return sql;
        }

        // 排除 uuid_short()
        if (lowSql.contains("uuid_short()")) {
            return sql;
        }

        // 情况 1：SQL 已包含 :id 占位符，只补参数值
        if (Pattern.compile("(?<!:):id\\b").matcher(sql).find()) {
            Object existing = params.get("id");
            if (existing == null || StringUtils.isEmpty(String.valueOf(existing))) {
                params.put("id", IdUtils.getSnowflakeId());
            }
            return sql;
        }

        // 情况 2：INSERT ... VALUES 语法
        int valuesIdx = lowSql.indexOf(" values ");
        if (valuesIdx >= 0) {
            Long snowflakeId = IdUtils.getSnowflakeId();
            // 列列表括号在 VALUES 之前：INSERT INTO t (col1, col2) VALUES (...)
            int colOpen = sql.lastIndexOf('(', valuesIdx);
            if (colOpen < 0) {
                log.warn("INSERT 语句未找到列列表括号，跳过主键自动注入");
                return sql;
            }
            int valOpen = sql.indexOf('(', valuesIdx);
            if (valOpen < 0) {
                log.warn("INSERT 语句未找到值列表括号，跳过主键自动注入");
                return sql;
            }
            // 列清单已含 id 则不再注入，避免重复
            int colClose = sql.indexOf(')', colOpen);
            if (colClose > colOpen) {
                String colList = sql.substring(colOpen + 1, colClose);
                if (Pattern.compile("(?i)\\bid\\b").matcher(colList).find()) {
                    log.warn("INSERT 列清单已含 id 但 VALUES 无 :id，跳过主键自动注入");
                    return sql;
                }
            }
            // 从后往前插入避免偏移量计算
            StringBuilder sb = new StringBuilder(sql);
            sb.insert(valOpen + 1, " :id,");
            sb.insert(colOpen + 1, " id,");
            params.put("id", snowflakeId);
            log.debug("INSERT VALUES 自动注入主键 id={}", snowflakeId);
            return sb.toString();
        }

        // 情况 3：INSERT ... SELECT 语法（无 VALUES 子句）
        int selectIdx = lowSql.indexOf(" select ", lowSql.indexOf("insert") + 6);
        if (selectIdx < 0) {
            log.warn("INSERT 语句未使用 :id 且非 VALUES/SELECT 语法，跳过主键自动注入。SQL 前100字符: {}",
                    sql.substring(0, Math.min(100, sql.length())));
            return sql;
        }

        // 3a) 往列列表注入 id 列
        int colListEnd = sql.lastIndexOf(')', selectIdx);
        if (colListEnd > 0 && sql.charAt(colListEnd - 1) != '(') {
            int colListStart = sql.lastIndexOf('(', colListEnd);
            if (colListStart >= 0) {
                sql = sql.substring(0, colListStart + 1) + " id," + sql.substring(colListStart + 1);
                selectIdx += " id,".length();
            }
        }

        // 3b) 往 SELECT 列表首位注入雪花 ID 表达式
        Long snowflakeBase = IdUtils.getSnowflakeId();
        int selectKeywordEnd = selectIdx + " select ".length();
        sql = sql.substring(0, selectKeywordEnd)
                + ":snowflakeBase + ROW_NUMBER() OVER (ORDER BY (SELECT NULL)), "
                + sql.substring(selectKeywordEnd);

        params.put("snowflakeBase", snowflakeBase);
        log.debug("INSERT SELECT 自动注入主键基础值={}", snowflakeBase);
        return sql;
    }
}
