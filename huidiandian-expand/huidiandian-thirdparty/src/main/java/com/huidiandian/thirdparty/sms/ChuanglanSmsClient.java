package com.huidiandian.thirdparty.sms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.http.HttpUtils;
import com.huidiandian.common.utils.uuid.IdUtils;

/**
 * 创蓝云智模板短信 HTTP 客户端（v2/tpl/send）
 */
@Component
public class ChuanglanSmsClient {

    private static final Logger log = LoggerFactory.getLogger(ChuanglanSmsClient.class);

    /** 提交成功：新版返回 000000，旧版偶发 0 */
    private static final String CODE_OK_NEW = "000000";

    private static final String CODE_OK_OLD = "0";

    /**
     * 发送模板短信
     *
     * @param account    账号配置
     * @param phone      11 位手机号
     * @param templateId 模板 ID
     * @param params     模板变量，键名建议 param1/param2…；也可传有序 Map，按出现顺序映射
     * @return 创蓝 msgId，可能为空
     */
    public String sendTemplate(ChuanglanSmsAccount account, String phone, String templateId,
            Map<String, String> params) {
        if (account == null) {
            throw new ServiceException("短信账号不能为空");
        }
        if (StringUtils.isEmpty(phone) || !phone.matches("^1\\d{10}$")) {
            throw new ServiceException("手机号格式不正确");
        }
        if (StringUtils.isEmpty(templateId)) {
            throw new ServiceException("短信模板 ID 不能为空");
        }

        JSONObject body = buildRequestBody(account, phone, templateId, params);
        String url = account.getApiUrl();
        log.info("创蓝短信发送 phone={}, templateId={}, url={}", maskPhone(phone), templateId, url);

        String response = HttpUtils.sendPost(url, body.toJSONString(), MediaType.APPLICATION_JSON_VALUE);
        return parseSuccessMsgId(response);
    }

    /**
     * 组装请求体（供单测校验）
     */
    public JSONObject buildRequestBody(ChuanglanSmsAccount account, String phone, String templateId,
            Map<String, String> params) {
        JSONObject body = new JSONObject();
        body.put("account", account.getUsername());
        body.put("password", account.getPassword());
        body.put("nonce", IdUtils.fastSimpleUUID());
        body.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000L));
        body.put("phoneNumbers", phone);
        body.put("templateId", templateId);

        Map<String, String> normalized = normalizeTemplateParams(params);
        if (!normalized.isEmpty()) {
            List<Map<String, String>> paramList = new ArrayList<>(1);
            paramList.add(normalized);
            // 创蓝要求 templateParamJson 为「JSON 数组字符串」
            body.put("templateParamJson", JSON.toJSONString(paramList));
        }
        if (StringUtils.isNotEmpty(account.getSignature())) {
            body.put("signature", account.getSignature());
        }
        return body;
    }

    /**
     * 解析响应；成功返回 msgId
     */
    public String parseSuccessMsgId(String response) {
        if (StringUtils.isEmpty(response)) {
            throw new ServiceException("短信发送失败：运营商无响应");
        }
        JSONObject json;
        try {
            json = JSON.parseObject(response);
        } catch (Exception e) {
            throw new ServiceException("短信发送失败：响应格式错误");
        }
        if (json == null) {
            throw new ServiceException("短信发送失败：响应为空");
        }
        String code = json.getString("code");
        if (CODE_OK_NEW.equals(code) || CODE_OK_OLD.equals(code)) {
            return json.getString("msgId");
        }
        String errorMsg = json.getString("errorMsg");
        if (StringUtils.isEmpty(errorMsg)) {
            errorMsg = "code=" + code;
        }
        log.warn("创蓝短信提交失败 code={}, errorMsg={}", code, errorMsg);
        throw new ServiceException("短信发送失败：" + errorMsg);
    }

    /**
     * 将入参规范为 param1/param2…；已是 paramN 的键保留原名
     */
    static Map<String, String> normalizeTemplateParams(Map<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        if (params == null || params.isEmpty()) {
            return result;
        }
        boolean allParamKeys = true;
        for (String key : params.keySet()) {
            if (key == null || !key.matches("^param\\d+$")) {
                allParamKeys = false;
                break;
            }
        }
        if (allParamKeys) {
            result.putAll(params);
            return result;
        }
        int i = 1;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            result.put("param" + i, entry.getValue());
            i++;
        }
        return result;
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
