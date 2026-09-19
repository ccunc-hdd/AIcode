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
