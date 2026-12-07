package com.huidiandian.thirdparty.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;

class ChuanglanSmsClientTest {

    private final ChuanglanSmsClient client = new ChuanglanSmsClient();

    @Test
    void parseAccount_ok() {
        ChuanglanSmsAccount account = ChuanglanSmsAccount.parse(
                "{\"username\":\"N1\",\"password\":\"p1\",\"templateId\":\"T1\",\"signature\":\"【测】\"}");
        assertEquals("N1", account.getUsername());
        assertEquals("p1", account.getPassword());
        assertEquals("T1", account.getTemplateId());
        assertEquals("【测】", account.getSignature());
        assertEquals(ChuanglanSmsAccount.DEFAULT_API_URL, account.getApiUrl());
    }

    @Test
    void parseAccount_acceptsAccountAlias() {
        ChuanglanSmsAccount account = ChuanglanSmsAccount.parse(
                "{\"account\":\"N2\",\"password\":\"p2\"}");
        assertEquals("N2", account.getUsername());
    }

    @Test
    void parseAccount_requiresPassword() {
        assertThrows(ServiceException.class,
                () -> ChuanglanSmsAccount.parse("{\"username\":\"N1\"}"));
    }

    @Test
    void buildRequestBody_putsTemplateParamJsonAsString() {
        ChuanglanSmsAccount account = ChuanglanSmsAccount.parse(
                "{\"username\":\"N1\",\"password\":\"p1\",\"signature\":\"【测】\"}");
        Map<String, String> params = new LinkedHashMap<>();
        params.put("param1", "123456");

        JSONObject body = client.buildRequestBody(account, "13800138000", "T100", params);

        assertEquals("N1", body.getString("account"));
        assertEquals("p1", body.getString("password"));
        assertEquals("13800138000", body.getString("phoneNumbers"));
        assertEquals("T100", body.getString("templateId"));
        assertEquals("【测】", body.getString("signature"));
        assertTrue(body.getString("nonce").length() >= 32);
        assertTrue(body.getString("timestamp").matches("\\d{10}"));
        // 必须是 JSON 数组字符串，而不是嵌套数组
        Object raw = body.get("templateParamJson");
        assertTrue(raw instanceof String);
        assertEquals("[{\"param1\":\"123456\"}]", raw);
    }

    @Test
    void normalizeTemplateParams_mapsOrderedKeys() {
        Map<String, String> input = new LinkedHashMap<>();
        input.put("code", "888888");
        input.put("minutes", "5");
        Map<String, String> out = ChuanglanSmsClient.normalizeTemplateParams(input);
        assertEquals("888888", out.get("param1"));
        assertEquals("5", out.get("param2"));
        assertFalse(out.containsKey("code"));
    }

    @Test
    void parseSuccessMsgId_accepts000000() {
        String msgId = client.parseSuccessMsgId(
                "{\"code\":\"000000\",\"msgId\":\"25071018345400902898000000000001\",\"errorMsg\":\"\"}");
        assertEquals("25071018345400902898000000000001", msgId);
    }

    @Test
    void parseSuccessMsgId_throwsOnError() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> client.parseSuccessMsgId("{\"code\":\"102\",\"errorMsg\":\"密码错\"}"));
        assertTrue(ex.getMessage().contains("密码错"));
    }
}
