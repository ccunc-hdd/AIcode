package com.huidiandian.lowcode.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport;
import com.huidiandian.lowcode.service.ISysVisitorRegisterConfigService;

/**
 * 游客端自定义注册（匿名）
 */
@Anonymous
@RestController
@RequestMapping("/visitor/register")
public class VisitorRegisterController extends BaseController {

    @Autowired
    private ISysVisitorRegisterConfigService configService;

    /**
     * 门户用：已开放且已生成的注册入口列表
     */
    @GetMapping("/entries")
    public AjaxResult listEntries() {
        return success(configService.listPublicEntries());
    }

    /**
     * 按页面英文名获取对外开放的注册配置
     */
    @GetMapping("/{pageCode}")
    public AjaxResult getConfig(@PathVariable String pageCode) {
        SysVisitorRegisterConfig config = configService.getPublicConfig(pageCode);
        Map<String, Object> vo = new HashMap<>(12);
        vo.put("configName", config.getConfigName());
        vo.put("pageCode", config.getPageCode());
        vo.put("needAudit", config.getNeedAudit());
        vo.put("smsEnabled", config.getSmsEnabled());
        vo.put("captchaEnabled", config.getCaptchaEnabled());
        vo.put("agreementText", config.getAgreementText());
        vo.put("fieldMapping", config.getFieldMapping());
        return success(vo);
    }

    /**
     * 发送注册手机验证码
     */
    @RateLimiter(time = 60, count = 10, limitType = LimitType.IP)
    @PostMapping("/{pageCode}/sms")
    public AjaxResult sendSms(@PathVariable String pageCode, @RequestBody Map<String, Object> body) {
        String phone = body != null && body.get("phone") != null ? String.valueOf(body.get("phone")).trim() : "";
        if (StringUtils.isEmpty(phone) && body != null && body.get("form") instanceof Map<?, ?> formMap) {
            @SuppressWarnings("unchecked")
            Map<String, Object> form = (Map<String, Object>) formMap;
            SysVisitorRegisterConfig config = configService.getPublicConfig(pageCode);
            phone = VisitorRegisterMappingSupport.resolvePhonenumber(
                    VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping()), form);
        }
        String captchaToken = body != null && body.get("captchaToken") != null
                ? String.valueOf(body.get("captchaToken")).trim() : "";
        configService.sendRegisterSmsCode(pageCode, phone, captchaToken);
        return success("验证码已发送");
    }

    /**
     * 提交注册
     */
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    @PostMapping("/{pageCode}")
    public AjaxResult register(@PathVariable String pageCode, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> form = body.get("form") instanceof Map
                ? (Map<String, Object>) body.get("form")
                : body;
        String code = body.get("code") != null ? String.valueOf(body.get("code")) : null;
        String uuid = body.get("uuid") != null ? String.valueOf(body.get("uuid")) : null;
        String smsCode = body.get("smsCode") != null ? String.valueOf(body.get("smsCode")) : null;
        if (StringUtils.isEmpty(code) && form.get("code") != null) {
            code = String.valueOf(form.get("code"));
        }
        if (StringUtils.isEmpty(uuid) && form.get("uuid") != null) {
            uuid = String.valueOf(form.get("uuid"));
        }
        if (StringUtils.isEmpty(smsCode) && form.get("smsCode") != null) {
            smsCode = String.valueOf(form.get("smsCode"));
        }
        configService.registerByPageCode(pageCode, form, code, uuid, smsCode);
        return success("注册成功");
    }
}
