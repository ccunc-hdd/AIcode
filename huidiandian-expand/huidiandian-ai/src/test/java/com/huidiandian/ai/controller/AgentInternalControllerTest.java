package com.huidiandian.ai.controller;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;

/**
 * Agent 内部接口令牌校验测试。
 *
 * @author huidiandian
 */
class AgentInternalControllerTest {

    private AgentInternalController controller;

    @BeforeEach
    void setUp() throws Exception {
        controller = new AgentInternalController();
        setField(controller, "internalToken", "test-internal-token");
    }

    @Test
    void acceptsMatchingToken() {
        assertDoesNotThrow(() -> controller.checkToken("test-internal-token"));
    }

    @Test
    void rejectsMissingOrWrongToken() {
        assertThrows(ServiceException.class, () -> controller.checkToken(null));
        assertThrows(ServiceException.class, () -> controller.checkToken("wrong-token"));
    }

    @Test
    void disablesEndpointWhenTokenIsNotConfigured() throws Exception {
        setField(controller, "internalToken", "");
        assertThrows(ServiceException.class, () -> controller.checkToken(""));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
