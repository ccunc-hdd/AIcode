package com.huidiandian.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport.SplitResult;

class VisitorRegisterMappingSupportTest {

    @Test
    void pageCodeRejectsInvalid() {
        assertThrows(ServiceException.class, () -> VisitorRegisterMappingSupport.validatePageCode("A_bc"));
        assertThrows(ServiceException.class, () -> VisitorRegisterMappingSupport.validatePageCode("1abc"));
        assertThrows(ServiceException.class, () -> VisitorRegisterMappingSupport.validatePageCode("a"));
        VisitorRegisterMappingSupport.validatePageCode("partner_apply");
    }

    @Test
    void validateRejectsUserNameSync() {
        String json = "{"
                + "\"mappings\":[{"
                + "\"formKey\":\"title\",\"userField\":\"userName\",\"bizColumn\":\"title\","
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":true"
                + "},{"
                + "\"formKey\":\"password\",\"userField\":\"password\","
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":false"
                + "}]}";
        assertThrows(ServiceException.class,
                () -> VisitorRegisterMappingSupport.validateFieldMapping(json, true));
    }

    @Test
    void validateUserOnlyRequiresAccountFields() {
        String incomplete = "{"
                + "\"mappings\":[{"
                + "\"formKey\":\"username\",\"userField\":\"userName\","
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":false"
                + "}]}";
        assertThrows(ServiceException.class,
                () -> VisitorRegisterMappingSupport.validateFieldMapping(incomplete, false));

        String ok = "{"
                + "\"mappings\":["
                + "{\"formKey\":\"username\",\"userField\":\"userName\",\"writeOnRegister\":true},"
                + "{\"formKey\":\"password\",\"userField\":\"password\",\"writeOnRegister\":true}"
                + "]}";
        VisitorRegisterMappingSupport.validateFieldMapping(ok, false);
    }

    @Test
    void normalizeUserOnlyClearsBizColumns() {
        String json = "{"
                + "\"mappings\":[{"
                + "\"formKey\":\"title\",\"userField\":\"nickName\",\"bizColumn\":\"title\","
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":true"
                + "}]}";
        String normalized = VisitorRegisterMappingSupport.normalizeUserOnlyMapping(json);
        JSONObject root = VisitorRegisterMappingSupport.parseMappingRoot(normalized);
        JSONObject m = root.getJSONArray("mappings").getJSONObject(0);
        assertTrue(m.getString("bizColumn") == null || m.getString("bizColumn").isEmpty());
        assertFalse(Boolean.TRUE.equals(m.getBoolean("syncOnBizUpdate")));
    }

    @Test
    void splitFormValuesWritesUserAndBiz() {
        String json = "{"
                + "\"userLinkColumn\":\"user_id\","
                + "\"mappings\":["
                + "{\"formKey\":\"title\",\"userField\":\"nickName\",\"bizColumn\":\"title\","
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":true},"
                + "{\"formKey\":\"password\",\"userField\":\"password\",\"bizColumn\":null,"
                + "\"writeOnRegister\":true,\"syncOnBizUpdate\":false}"
                + "]}";
        JSONObject root = VisitorRegisterMappingSupport.parseMappingRoot(json);
        Map<String, Object> form = new HashMap<>();
        form.put("title", "张三");
        form.put("password", "123456");
        SplitResult split = VisitorRegisterMappingSupport.splitFormValues(root, form);
        assertEquals("张三", split.getUserValues().get("nickName"));
        assertEquals("123456", split.getUserValues().get("password"));
        assertEquals("张三", split.getBizValues().get("title"));
        assertFalse(split.getBizValues().containsKey("password"));
        assertTrue(VisitorRegisterMappingSupport.listSyncOnBizUpdate(root).size() == 1);
    }

    @Test
    void resolvePhonenumberFromMapping() {
        String json = "{"
                + "\"mappings\":[{"
                + "\"formKey\":\"mobile\",\"userField\":\"phonenumber\","
                + "\"writeOnRegister\":true"
                + "}]}";
        JSONObject root = VisitorRegisterMappingSupport.parseMappingRoot(json);
        Map<String, Object> form = new HashMap<>();
        form.put("mobile", "13800138000");
        assertEquals("13800138000", VisitorRegisterMappingSupport.resolvePhonenumber(root, form));
    }
}
