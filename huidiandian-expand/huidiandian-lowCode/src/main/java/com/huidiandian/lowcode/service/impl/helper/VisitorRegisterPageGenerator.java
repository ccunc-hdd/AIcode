package com.huidiandian.lowcode.service.impl.helper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport;
import com.huidiandian.lowcode.mapper.SysVisitorRegisterConfigMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 自定义注册页发布器：保存前端生成的 Vue 源码并发布。
 * <p>页面模板由前端 pc-visitor-register.js 生成，后端不负责拼接 Vue 代码。</p>
 */
@Component
public class VisitorRegisterPageGenerator {

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private SysVisitorRegisterConfigMapper configMapper;

    public Long generate(SysVisitorRegisterConfig config, String vueSource) throws Exception {
        if (config == null || config.getId() == null) {
            throw new ServiceException("配置不存在");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
        }
        VisitorRegisterMappingSupport.validatePageCode(config.getPageCode());

        String pageCode = config.getPageCode();
        String routePath = "/register/" + pageCode;

        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getConfigName());
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(LowCodeConstants.TERMINAL_PC);
        pageSource.setModelId(config.getModelId());
        // 避免 publish 时自动挂管理端菜单
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);
        pageSource.setPageType("form");
        pageSource.setPageDescription("自定义注册：" + config.getConfigName());
        if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        dynamicPageService.saveSource(pageSource);
        Long pageId = pageSource.getId();

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(config.getModelId());
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(
                pageCode, LowCodeConstants.TERMINAL_PC, config.getModelId()));
        publishDTO.setRoutePath(routePath);
        publishDTO.setTerminalType(LowCodeConstants.TERMINAL_PC);
        dynamicPageService.publishVersion(publishDTO);

        configMapper.updatePageId(config.getId(), pageId);
        config.setPageId(pageId);
        return pageId;
    }

    /**
     * 供前端生成器使用的配置 JSON（不含 Vue 模板）。
     */
    public JSONObject buildConfigJson(SysVisitorRegisterConfig config) {
        JSONObject root = new JSONObject();
        root.put("id", config.getId());
        root.put("configName", config.getConfigName());
        root.put("pageCode", config.getPageCode());
        root.put("needAudit", config.getNeedAudit());
        root.put("smsEnabled", config.getSmsEnabled());
        root.put("captchaEnabled", config.getCaptchaEnabled());
        root.put("agreementText", config.getAgreementText());
        root.put("status", config.getStatus());
        root.put("pageId", config.getPageId());

        JSONObject mapping = VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping());
        JSONArray formFields = mapping.getJSONArray("formFields");
        JSONArray mappings = mapping.getJSONArray("mappings");
        if ((formFields == null || formFields.isEmpty()) && mappings != null) {
            formFields = new JSONArray();
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject m = mappings.getJSONObject(i);
                if (m == null || StringUtils.isEmpty(m.getString("formKey"))) {
                    continue;
                }
                if (Boolean.FALSE.equals(m.getBoolean("writeOnRegister"))
                        && !"confirmPassword".equals(m.getString("formKey"))) {
                    continue;
                }
                JSONObject f = new JSONObject();
                f.put("key", m.getString("formKey"));
                f.put("label", m.getString("formKey"));
                f.put("userField", m.getString("userField"));
                f.put("component", "password".equals(m.getString("userField")) ? "password" : "input");
                f.put("required", true);
                formFields.add(f);
            }
        }
        // 补齐 userField
        if (formFields != null && mappings != null) {
            JSONObject byKey = new JSONObject();
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject m = mappings.getJSONObject(i);
                if (m != null && StringUtils.isNotEmpty(m.getString("formKey"))) {
                    byKey.put(m.getString("formKey"), m);
                }
            }
            for (int i = 0; i < formFields.size(); i++) {
                JSONObject f = formFields.getJSONObject(i);
                if (f == null) {
                    continue;
                }
                JSONObject m = byKey.getJSONObject(f.getString("key"));
                if (m != null && StringUtils.isEmpty(f.getString("userField"))) {
                    f.put("userField", m.getString("userField"));
                }
                if (StringUtils.isEmpty(f.getString("component"))
                        && "password".equals(f.getString("userField"))) {
                    f.put("component", "password");
                }
            }
        }
        root.put("formFields", formFields != null ? formFields : new JSONArray());
        ensureDefaultFormFields(root);
        root.put("fieldMapping", mapping);
        return root;
    }

    /**
     * 保证生成页至少有用户名/密码/确认密码；启用短信时补手机号。
     */
    private void ensureDefaultFormFields(JSONObject root) {
        JSONArray formFields = root.getJSONArray("formFields");
        if (formFields == null) {
            formFields = new JSONArray();
            root.put("formFields", formFields);
        }
        ensureFormField(formFields, "username", "用户名", "userName", "input");
        ensureFormField(formFields, "password", "密码", "password", "password");
        ensureFormField(formFields, "confirmPassword", "确认密码", null, "password");
        if ("1".equals(root.getString("smsEnabled"))) {
            boolean hasPhone = false;
            for (int i = 0; i < formFields.size(); i++) {
                JSONObject f = formFields.getJSONObject(i);
                if (f != null && "phonenumber".equals(f.getString("userField"))) {
                    hasPhone = true;
                    break;
                }
            }
            if (!hasPhone) {
                ensureFormField(formFields, "phonenumber", "手机号", "phonenumber", "input");
            }
        }
        for (int i = 0; i < formFields.size(); i++) {
            JSONObject f = formFields.getJSONObject(i);
            if (f == null) {
                continue;
            }
            String key = f.getString("key");
            String uf = f.getString("userField");
            String label = f.getString("label");
            if (StringUtils.isEmpty(label) || key != null && key.equals(label)) {
                if ("username".equals(key) || "userName".equals(uf)) {
                    f.put("label", "用户名");
                } else if ("password".equals(key) || "password".equals(uf)) {
                    f.put("label", "密码");
                } else if ("confirmPassword".equals(key)) {
                    f.put("label", "确认密码");
                } else if ("phonenumber".equals(uf) || "phonenumber".equals(key) || "phone".equals(key)) {
                    f.put("label", "手机号");
                } else if ("nickname".equals(key) || "nickName".equals(uf)) {
                    f.put("label", "昵称");
                }
            }
            if ("confirmPassword".equals(key) || "password".equals(key) || "password".equals(uf)) {
                f.put("component", "password");
            }
        }
    }

    private void ensureFormField(JSONArray formFields, String key, String label, String userField, String component) {
        for (int i = 0; i < formFields.size(); i++) {
            JSONObject f = formFields.getJSONObject(i);
            if (f != null && key.equals(f.getString("key"))) {
                return;
            }
            if (f != null && userField != null && userField.equals(f.getString("userField"))) {
                return;
            }
        }
        JSONObject f = new JSONObject();
        f.put("key", key);
        f.put("label", label);
        f.put("userField", userField);
        f.put("component", component);
        f.put("required", true);
        f.put("showOnForm", true);
        formFields.add(f);
    }
}
