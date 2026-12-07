package com.huidiandian.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 自定义注册字段映射解析与校验（无 Spring 依赖，便于单测）。
 */
public final class VisitorRegisterMappingSupport {

    public static final Pattern PAGE_CODE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{1,63}$");

    private static final Set<String> ALLOWED_USER_FIELDS = Set.of(
            "userName", "nickName", "email", "phonenumber", "sex", "password", "avatar");

    private VisitorRegisterMappingSupport() {
    }

    public static void validatePageCode(String pageCode) {
        if (StringUtils.isEmpty(pageCode) || !PAGE_CODE_PATTERN.matcher(pageCode).matches()) {
            throw new ServiceException("页面英文名须以小写字母开头，仅含小写字母/数字/下划线，长度 2~64");
        }
    }

    public static JSONObject parseMappingRoot(String fieldMappingJson) {
        if (StringUtils.isEmpty(fieldMappingJson)) {
            JSONObject root = new JSONObject();
            root.put("userLinkColumn", "user_id");
            root.put("formFields", new JSONArray());
            root.put("mappings", new JSONArray());
            return root;
        }
        try {
            JSONObject root = JSON.parseObject(fieldMappingJson);
            if (root == null) {
                throw new ServiceException("字段映射 JSON 无效");
            }
            if (StringUtils.isEmpty(root.getString("userLinkColumn"))) {
                root.put("userLinkColumn", "user_id");
            }
            if (root.getJSONArray("formFields") == null) {
                root.put("formFields", new JSONArray());
            }
            if (root.getJSONArray("mappings") == null) {
                root.put("mappings", new JSONArray());
            }
            return root;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("字段映射 JSON 解析失败");
        }
    }

    public static void validateFieldMapping(String fieldMappingJson, boolean hasBizTable) {
        JSONObject root = parseMappingRoot(fieldMappingJson);
        JSONArray mappings = root.getJSONArray("mappings");
        boolean hasBizColumn = false;
        boolean hasUserName = false;
        boolean hasPassword = false;
        for (int i = 0; i < mappings.size(); i++) {
            JSONObject m = mappings.getJSONObject(i);
            if (m == null) {
                continue;
            }
            String userField = m.getString("userField");
            String bizColumn = m.getString("bizColumn");
            if (StringUtils.isNotEmpty(userField) && !ALLOWED_USER_FIELDS.contains(userField)) {
                throw new ServiceException("不支持的用户字段: " + userField);
            }
            if ("password".equals(userField) && StringUtils.isNotEmpty(bizColumn)) {
                throw new ServiceException("密码不能映射到业务表字段");
            }
            if ("userName".equals(userField) && Boolean.TRUE.equals(m.getBoolean("syncOnBizUpdate"))) {
                throw new ServiceException("登录账号 userName 不允许业务变更回写");
            }
            if (!hasBizTable && StringUtils.isNotEmpty(bizColumn)) {
                throw new ServiceException("未关联资源模块时不能配置业务表字段，注册将仅写入用户表");
            }
            if (StringUtils.isNotEmpty(bizColumn)) {
                hasBizColumn = true;
            }
            if (Boolean.TRUE.equals(m.getBoolean("writeOnRegister"))) {
                if ("userName".equals(userField)) {
                    hasUserName = true;
                }
                if ("password".equals(userField)) {
                    hasPassword = true;
                }
            }
        }
        if (hasBizTable && !hasBizColumn) {
            throw new ServiceException("已关联资源模块时，字段映射至少包含一条业务表列");
        }
        if (!hasUserName || !hasPassword) {
            throw new ServiceException("字段映射须包含注册写入的登录账号(userName)与密码(password)");
        }
    }

    /**
     * 启用手机验证码时，映射须包含 phonenumber。
     */
    public static void validateSmsRequiresPhone(String fieldMappingJson, boolean smsEnabled) {
        if (!smsEnabled) {
            return;
        }
        JSONObject root = parseMappingRoot(fieldMappingJson);
        JSONArray mappings = root.getJSONArray("mappings");
        boolean hasPhone = false;
        if (mappings != null) {
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject m = mappings.getJSONObject(i);
                if (m != null && "phonenumber".equals(m.getString("userField"))
                        && Boolean.TRUE.equals(m.getBoolean("writeOnRegister"))) {
                    hasPhone = true;
                    break;
                }
            }
        }
        if (!hasPhone) {
            throw new ServiceException("已启用手机验证码时，字段映射须包含注册写入的手机号(phonenumber)");
        }
    }

    /**
     * 未关联资源模块时，清除业务表列与回写标记，仅保留用户表映射。
     */
    public static String normalizeUserOnlyMapping(String fieldMappingJson) {
        JSONObject root = parseMappingRoot(fieldMappingJson);
        JSONArray mappings = root.getJSONArray("mappings");
        if (mappings != null) {
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject m = mappings.getJSONObject(i);
                if (m == null) {
                    continue;
                }
                m.remove("bizColumn");
                m.put("syncOnBizUpdate", false);
            }
        }
        return root.toJSONString();
    }

    public static List<JSONObject> listWriteOnRegister(JSONObject root) {
        return filterMappings(root, "writeOnRegister");
    }

    public static List<JSONObject> listSyncOnBizUpdate(JSONObject root) {
        return filterMappings(root, "syncOnBizUpdate");
    }

    private static List<JSONObject> filterMappings(JSONObject root, String flag) {
        JSONArray mappings = root.getJSONArray("mappings");
        if (mappings == null || mappings.isEmpty()) {
            return Collections.emptyList();
        }
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < mappings.size(); i++) {
            JSONObject m = mappings.getJSONObject(i);
            if (m != null && isTruthyFlag(m.get(flag))) {
                list.add(m);
            }
        }
        return list;
    }

    /** 兼容 true / 1 / "1" / "true" */
    private static boolean isTruthyFlag(Object value) {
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

    /**
     * 按映射从注册表单取值，拆成用户字段与业务列。
     */
    public static SplitResult splitFormValues(JSONObject root, Map<String, Object> form) {
        Map<String, Object> userValues = new LinkedHashMap<>();
        Map<String, Object> bizValues = new LinkedHashMap<>();
        Map<String, Object> safeForm = form != null ? form : Collections.emptyMap();
        for (JSONObject m : listWriteOnRegister(root)) {
            String formKey = m.getString("formKey");
            Object value = resolveFormValue(safeForm, formKey);
            String userField = m.getString("userField");
            String bizColumn = m.getString("bizColumn");
            if (StringUtils.isNotEmpty(userField) && value != null) {
                userValues.put(userField, value);
            }
            if (StringUtils.isNotEmpty(bizColumn) && value != null) {
                bizValues.put(bizColumn, value);
            }
        }
        return new SplitResult(userValues, bizValues);
    }

    public static Object resolveFormValue(Map<String, Object> form, String formKey) {
        if (form == null || StringUtils.isEmpty(formKey)) {
            return null;
        }
        if (form.containsKey(formKey)) {
            return form.get(formKey);
        }
        // 兼容驼峰/下划线
        for (Map.Entry<String, Object> e : form.entrySet()) {
            if (formKey.equalsIgnoreCase(e.getKey())) {
                return e.getValue();
            }
        }
        return null;
    }

    /**
     * 从字段映射中解析注册表单里的手机号（userField=phonenumber）
     */
    public static String resolvePhonenumber(JSONObject root, Map<String, Object> form) {
        if (root == null) {
            return null;
        }
        for (JSONObject m : listWriteOnRegister(root)) {
            if (!"phonenumber".equals(m.getString("userField"))) {
                continue;
            }
            Object value = resolveFormValue(form, m.getString("formKey"));
            if (value == null) {
                continue;
            }
            String phone = String.valueOf(value).trim();
            return phone.isEmpty() ? null : phone;
        }
        // 兜底：表单直接带 phonenumber / phone
        Object direct = resolveFormValue(form, "phonenumber");
        if (direct == null) {
            direct = resolveFormValue(form, "phone");
        }
        if (direct == null) {
            return null;
        }
        String phone = String.valueOf(direct).trim();
        return phone.isEmpty() ? null : phone;
    }

    public static Object resolveParam(Map<String, Object> params, String column) {
        if (params == null || StringUtils.isEmpty(column)) {
            return null;
        }
        if (params.containsKey(column)) {
            return params.get(column);
        }
        String camel = toCamel(column);
        if (params.containsKey(camel)) {
            return params.get(camel);
        }
        for (Map.Entry<String, Object> e : params.entrySet()) {
            if (column.equalsIgnoreCase(e.getKey())) {
                return e.getValue();
            }
        }
        return null;
    }

    public static String toCamel(String column) {
        if (column == null || !column.contains("_")) {
            return column;
        }
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : column.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                sb.append(Character.toUpperCase(c));
                upper = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static Long parseLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        String s = String.valueOf(value).trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static class SplitResult {
        private final Map<String, Object> userValues;
        private final Map<String, Object> bizValues;

        public SplitResult(Map<String, Object> userValues, Map<String, Object> bizValues) {
            this.userValues = userValues;
            this.bizValues = bizValues;
        }

        public Map<String, Object> getUserValues() {
            return userValues;
        }

        public Map<String, Object> getBizValues() {
            return bizValues;
        }
    }
}
