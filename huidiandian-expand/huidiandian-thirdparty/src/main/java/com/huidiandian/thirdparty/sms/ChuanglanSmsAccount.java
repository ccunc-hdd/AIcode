package com.huidiandian.thirdparty.sms;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 创蓝云智短信账号配置（来自 sys.sms.account）
 */
public class ChuanglanSmsAccount {

    public static final String CONFIG_KEY = "sys.sms.account";

    public static final String DEFAULT_API_URL = "https://smssh.253.com/msg/sms/v2/tpl/send";

    private String username;

    private String password;

    private String templateId;

    private String signature;

    private String apiUrl;

    public static ChuanglanSmsAccount parse(String configJson) {
        if (StringUtils.isEmpty(configJson)) {
            throw new ServiceException("未配置短信运营商账号（sys.sms.account）");
        }
        JSONObject json;
        try {
            json = JSON.parseObject(configJson);
        } catch (Exception e) {
            throw new ServiceException("短信运营商账号配置不是合法 JSON");
        }
        if (json == null) {
            throw new ServiceException("短信运营商账号配置为空");
        }
        ChuanglanSmsAccount account = new ChuanglanSmsAccount();
        account.username = firstNonEmpty(json.getString("username"), json.getString("account"));
        account.password = json.getString("password");
        account.templateId = json.getString("templateId");
        account.signature = json.getString("signature");
        account.apiUrl = firstNonEmpty(json.getString("apiUrl"), DEFAULT_API_URL);
        if (StringUtils.isEmpty(account.username) || StringUtils.isEmpty(account.password)) {
            throw new ServiceException("请先在参数设置中配置短信运营商 username/password");
        }
        return account;
    }

    private static String firstNonEmpty(String a, String b) {
        if (StringUtils.isNotEmpty(a)) {
            return a;
        }
        return b;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getSignature() {
        return signature;
    }

    public String getApiUrl() {
        return StringUtils.isEmpty(apiUrl) ? DEFAULT_API_URL : apiUrl;
    }
}
