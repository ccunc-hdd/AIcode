package com.huidiandian.system.service;

import java.util.Map;

/**
 * 通用短信发送服务
 */
public interface ISmsSendService {

    /**
     * 使用配置中的默认模板发送（含 IP / 手机号频控）
     *
     * @param phone  手机号
     * @param params 模板变量（param1… 或有序键值）
     * @return 运营商消息 ID
     */
    String sendByDefaultTemplate(String phone, Map<String, String> params);

    /**
     * 指定模板发送（含 IP / 手机号频控）
     *
     * @param phone      手机号
     * @param templateId 模板 ID
     * @param params     模板变量
     * @return 运营商消息 ID
     */
    String sendByTemplate(String phone, String templateId, Map<String, String> params);
}
