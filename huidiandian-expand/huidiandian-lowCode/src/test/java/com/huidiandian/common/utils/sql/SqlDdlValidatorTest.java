package com.huidiandian.common.utils.sql;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;

/**
 * SqlDdlValidator 单元测试：覆盖标识符、列类型、注释的白名单规则。
 */
class SqlDdlValidatorTest {

    @Test
    void validateIdentifier_acceptsLegalNames() {
        assertDoesNotThrow(() -> SqlDdlValidator.validateIdentifier("phone_number", "字段物理名称"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateIdentifier("a", "字段物理名称"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateIdentifier("col_1", "字段物理名称"));
    }

    @Test
    void validateIdentifier_rejectsUppercase() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateIdentifier("PhoneNumber", "字段物理名称"));
        assertTrue(ex.getMessage().contains("不合法"));
    }

    @Test
    void validateIdentifier_rejectsDigitStart() {
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateIdentifier("1col", "字段物理名称"));
    }

    @Test
    void validateIdentifier_rejectsHyphenAndSpace() {
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateIdentifier("col-name", "字段物理名称"));
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateIdentifier("col name", "字段物理名称"));
    }

    @Test
    void validateIdentifier_rejectsTooLong() {
        String name65 = "a" + "b".repeat(64);
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateIdentifier(name65, "字段物理名称"));
    }

    @Test
    void validateIdentifier_rejectsInjectionPayload() {
        assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateIdentifier("a`; DROP TABLE sys_user; --", "字段物理名称"));
    }

    @Test
    void validateIdentifier_rejectsEmpty() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateIdentifier("", "字段物理名称"));
        assertTrue(ex.getMessage().contains("不能为空"));
    }

    @Test
    void validateColumnType_acceptsLegalTypes() {
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("varchar(255)"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("BIGINT"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("text"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("tinyint(1)"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("decimal(10,2)"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("json"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType("longblob"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType(null));
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnType(""));
    }

    @Test
    void validateColumnType_rejectsIllegalTypes() {
        assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateColumnType("varchar(255); DROP TABLE t"));
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateColumnType("enum('a','b')"));
        assertThrows(ServiceException.class, () -> SqlDdlValidator.validateColumnType("varchar(99999)"));
    }

    @Test
    void validateComment_acceptsLegalComments() {
        assertDoesNotThrow(() -> SqlDdlValidator.validateComment("客户名称", "字段名称"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateComment("备注（含括号）", "字段名称"));
        assertDoesNotThrow(() -> SqlDdlValidator.validateComment(null, "字段名称"));
    }

    @Test
    void validateComment_rejectsQuote() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateComment("客户's名称", "字段名称"));
        assertTrue(ex.getMessage().contains("不能包含"));
    }

    @Test
    void validateComment_rejectsTooLong() {
        String comment256 = "字".repeat(256);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateComment(comment256, "字段名称"));
        assertTrue(ex.getMessage().contains("长度不能超过"));
    }

    @Test
    void validateColumnDdl_rejectsEmptyType() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> SqlDdlValidator.validateColumnDdl("lc_demo", "col_a", null, "测试"));
        assertTrue(ex.getMessage().contains("字段类型不能为空"));
    }

    @Test
    void validateColumnDdl_acceptsLegalParams() {
        assertDoesNotThrow(() -> SqlDdlValidator.validateColumnDdl("lc_demo", "col_a", "VARCHAR(255)", "测试字段"));
    }
}
