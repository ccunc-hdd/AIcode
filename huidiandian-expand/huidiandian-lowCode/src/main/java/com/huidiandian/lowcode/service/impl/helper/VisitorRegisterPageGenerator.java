package com.huidiandian.lowcode.service.impl.helper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport;
import com.huidiandian.lowcode.mapper.SysVisitorRegisterConfigMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Autowired
    private ISysLcModelService modelService;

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

        // 注册页以固定路由标识；modelId 只存在配置里用于业务落库，不参与页面/registry 身份，
        // 否则改业务模块后按 (pageCode, modelId) 查不到旧 registry，会重复插入同一 route_path。
        Long pageId = config.getPageId();
        Long stableModelId = null;
        if (pageId != null) {
            SysLcPageSource existing = dynamicPageService.selectSourceById(pageId);
            if (existing != null) {
                stableModelId = existing.getModelId();
            } else {
                pageId = null;
            }
        }
        if (pageId == null) {
            SysLcPageRegistry byRoute = dynamicPageService.getPageRegistry(routePath);
            if (byRoute != null && pageCode.equals(byRoute.getPageCode())) {
                stableModelId = byRoute.getModelId();
                SysLcPageSource existing = dynamicPageService.selectByPageCodeAndTerminal(
                        pageCode, LowCodeConstants.TERMINAL_PC, stableModelId);
                if (existing != null) {
                    pageId = existing.getId();
                }
            }
        }

        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getConfigName());
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(LowCodeConstants.TERMINAL_PC);
        pageSource.setModelId(stableModelId);
        // 避免 publish 时自动挂管理端菜单
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);
        pageSource.setPageType("form");
        pageSource.setPageDescription("自定义注册：" + config.getConfigName());
        if (pageId != null) {
            pageSource.setId(pageId);
        }
        dynamicPageService.saveSource(pageSource);
        pageId = pageSource.getId();

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(stableModelId);
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(
                pageCode, LowCodeConstants.TERMINAL_PC, stableModelId));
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
        JSONArray mappings = mapping.getJSONArray("mappings");
        Map<String, SysLcModelColumn> colByName = loadBizColumnMap(config.getModelId());
        // 始终按 mappings + 模型列重建 formFields，避免沿用历史 required:true
        JSONArray formFields = rebuildFormFields(mappings, colByName);
        root.put("formFields", formFields);
        root.put("tableName", config.getTableName());
        root.put("modelId", config.getModelId());
        ensureDefaultFormFields(root);
        // 写回 mapping，供排查；生成以 root.formFields 为准
        mapping.put("formFields", formFields);
        root.put("fieldMapping", mapping);
        return root;
    }

    /**
     * 按映射去重生成表单字段，必填仅跟账号必备 + 模型 isRequired。
     */
    private JSONArray rebuildFormFields(JSONArray mappings, Map<String, SysLcModelColumn> colByName) {
        JSONArray formFields = new JSONArray();
        if (mappings == null || mappings.isEmpty()) {
            return formFields;
        }
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < mappings.size(); i++) {
            JSONObject m = mappings.getJSONObject(i);
            if (m == null || StringUtils.isEmpty(m.getString("formKey"))) {
                continue;
            }
            if (Boolean.FALSE.equals(m.getBoolean("writeOnRegister"))
                    && !"confirmPassword".equals(m.getString("formKey"))) {
                continue;
            }
            String formKey = m.getString("formKey");
            if (!seen.add(formKey)) {
                continue;
            }
            formFields.add(buildFormFieldFromMapping(m, colByName));
        }
        return formFields;
    }

    private Map<String, SysLcModelColumn> loadBizColumnMap(Long modelId) {
        Map<String, SysLcModelColumn> map = new HashMap<>();
        if (modelId == null || modelService == null) {
            return map;
        }
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(modelId);
        if (cols == null) {
            return map;
        }
        for (SysLcModelColumn c : cols) {
            if (c != null && StringUtils.isNotEmpty(c.getColumnName())) {
                map.put(c.getColumnName(), c);
            }
        }
        return map;
    }

    private JSONObject buildFormFieldFromMapping(JSONObject m, Map<String, SysLcModelColumn> colByName) {
        String formKey = m.getString("formKey");
        JSONObject f = new JSONObject();
        f.put("key", formKey);
        f.put("userField", m.getString("userField"));
        f.put("showOnForm", true);
        enrichFormFieldFromColumn(f, m, colByName);
        if (StringUtils.isEmpty(f.getString("component"))) {
            f.put("component", "password".equals(m.getString("userField")) ? "password" : "input");
        }
        return f;
    }

    private void enrichFormFieldFromColumn(JSONObject f, JSONObject mapping,
            Map<String, SysLcModelColumn> colByName) {
        if (f == null) {
            return;
        }
        String key = f.getString("key");
        String userField = f.getString("userField");
        if (mapping != null && StringUtils.isEmpty(userField)) {
            userField = mapping.getString("userField");
        }
        String bizColumn = mapping != null ? mapping.getString("bizColumn") : null;
        SysLcModelColumn col = resolveColumn(colByName, bizColumn, key);
        if (col != null) {
            if (StringUtils.isEmpty(f.getString("componentType")) && StringUtils.isNotEmpty(col.getComponentType())) {
                f.put("componentType", col.getComponentType());
            }
            if (f.get("span") == null && col.getSpan() != null) {
                f.put("span", col.getSpan());
            }
            if (StringUtils.isEmpty(f.getString("relate")) && StringUtils.isNotEmpty(col.getRelate())) {
                f.put("relate", col.getRelate());
            }
            if (StringUtils.isEmpty(f.getString("options")) && StringUtils.isNotEmpty(col.getOptions())) {
                f.put("options", col.getOptions());
            }
            if (StringUtils.isEmpty(f.getString("optionType")) && StringUtils.isNotEmpty(col.getOptionType())) {
                f.put("optionType", col.getOptionType());
            }
            // 与 pc-form 一致写入最终 span（整行组件优先于历史 span=12）
            f.put("span", resolveFormItemSpan(col, f.get("span")));
            String comment = StringUtils.trim(col.getColumnComment());
            if (StringUtils.isNotEmpty(comment)) {
                f.put("columnComment", comment);
                String label = f.getString("label");
                if (StringUtils.isEmpty(label) || key != null && key.equals(label)) {
                    f.put("label", comment);
                }
            }
        }
        if (mapping != null && StringUtils.isNotEmpty(mapping.getString("label"))) {
            String mapLabel = mapping.getString("label");
            String label = f.getString("label");
            if (StringUtils.isEmpty(label) || key != null && key.equals(label)) {
                f.put("label", mapLabel);
            }
        }
        if (mapping != null && StringUtils.isEmpty(f.getString("componentType"))
                && StringUtils.isNotEmpty(mapping.getString("componentType"))) {
            f.put("componentType", mapping.getString("componentType"));
        }
        // 无模型列时仍按 componentType 解析 span
        if (col == null) {
            String type = f.getString("componentType");
            if (isRelateFullRow(type) || isFullRowComponent(type)
                    || (mapping != null && StringUtils.isNotEmpty(mapping.getString("relate")))) {
                f.put("span", 24);
            } else if (f.get("span") == null) {
                Object mapSpan = mapping != null ? mapping.get("span") : null;
                f.put("span", resolveFormItemSpan(null, mapSpan));
            }
        }
        // 必填：账号必备字段强制 true；业务字段跟模型 isRequired（与 pc-form 一致）
        f.put("required", resolveRequired(key, userField, col, mapping));
    }

    /**
     * 账号相关字段始终必填；业务字段读取模型列 isRequired=1。
     */
    private boolean resolveRequired(String key, String userField, SysLcModelColumn col, JSONObject mapping) {
        if ("confirmPassword".equals(key)
                || "password".equals(key)
                || "username".equals(key)
                || "phonenumber".equals(key)
                || "phone".equals(key)
                || "userName".equals(userField)
                || "password".equals(userField)
                || "phonenumber".equals(userField)) {
            return true;
        }
        // 昵称/邮箱/性别/头像等不算账号必备，严格跟 isRequired
        if (col != null) {
            return isRequiredYes(col.getIsRequired());
        }
        if (mapping != null) {
            return isRequiredYes(mapping.get("isRequired"));
        }
        return false;
    }

    private boolean isRequiredYes(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() == 1;
        }
        String s = String.valueOf(value).trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }

    private SysLcModelColumn resolveColumn(Map<String, SysLcModelColumn> colByName, String bizColumn, String formKey) {
        if (colByName == null || colByName.isEmpty()) {
            return null;
        }
        if (StringUtils.isNotEmpty(bizColumn) && colByName.containsKey(bizColumn)) {
            return colByName.get(bizColumn);
        }
        if (StringUtils.isNotEmpty(formKey) && colByName.containsKey(formKey)) {
            return colByName.get(formKey);
        }
        return null;
    }

    /**
     * 与前端 pc-form resolveFormItemSpan 一致：相关/整行组件 → 24，再读 span，默认 12。
     */
    private int resolveFormItemSpan(SysLcModelColumn col, Object spanOverride) {
        if (col != null) {
            String type = col.getComponentType();
            if (isRelateFullRow(type) || StringUtils.isNotEmpty(col.getRelate())) {
                return 24;
            }
            if (isFullRowComponent(type)) {
                return 24;
            }
            if (spanOverride == null || "".equals(String.valueOf(spanOverride))) {
                spanOverride = col.getSpan();
            }
        }
        if (spanOverride != null && !"".equals(String.valueOf(spanOverride))) {
            try {
                int n = Integer.parseInt(String.valueOf(spanOverride));
                if (n > 0) {
                    return Math.min(24, Math.max(1, n));
                }
            } catch (NumberFormatException ignored) {
                // ignore
            }
        }
        return 12;
    }

    private boolean isRelateFullRow(String componentType) {
        return "input-relate".equals(componentType)
                || "related".equals(componentType)
                || "relate-user".equals(componentType)
                || "relate-dept".equals(componentType);
    }

    private boolean isFullRowComponent(String componentType) {
        if (StringUtils.isEmpty(componentType)) {
            return false;
        }
        switch (componentType) {
            case "textarea":
            case "upload":
            case "upload-file":
            case "file":
            case "image-upload":
            case "image":
            case "upload-image":
            case "audio":
            case "video":
            case "editor":
            case "code-editor":
            case "transfer":
            case "map":
            case "remark":
            case "input-relate":
            case "relate-dept":
            case "relate-user":
            case "related":
                return true;
            default:
                return false;
        }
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
