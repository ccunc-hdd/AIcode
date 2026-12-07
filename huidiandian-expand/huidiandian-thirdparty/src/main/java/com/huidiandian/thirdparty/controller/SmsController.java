package com.huidiandian.thirdparty.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.service.ISmsSendService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 通用短信发送（创蓝云智）
 */
@Tag(name = "短信发送")
@RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
@RestController
@RequestMapping("/thirdparty/sms")
public class SmsController extends BaseController {

    @Autowired
    private ISmsSendService smsSendService;

    /**
     * 发送模板短信
     * <pre>
     * {
     *   "phone": "13800138000",
     *   "templateId": "可选，空则用 sys.sms.account.templateId",
     *   "params": { "param1": "123456" }
     * }
     * </pre>
     */
    @Operation(summary = "发送模板短信")
    @Log(title = "短信发送", businessType = BusinessType.OTHER)
    @PostMapping("/send")
    public AjaxResult send(@RequestBody Map<String, Object> body) {
        if (body == null) {
            return error("请求体不能为空");
        }
        String phone = body.get("phone") != null ? String.valueOf(body.get("phone")).trim() : "";
        if (StringUtils.isEmpty(phone)) {
            return error("手机号不能为空");
        }
        String templateId = body.get("templateId") != null ? String.valueOf(body.get("templateId")).trim() : null;
        Map<String, String> params = new HashMap<>(8);
        Object rawParams = body.get("params");
        if (rawParams instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) {
                    continue;
                }
                params.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
            }
        }
        String msgId;
        if (StringUtils.isNotEmpty(templateId)) {
            msgId = smsSendService.sendByTemplate(phone, templateId, params);
        } else {
            msgId = smsSendService.sendByDefaultTemplate(phone, params);
        }
        return success().put("msgId", msgId);
    }
}
