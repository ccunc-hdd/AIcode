package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W2：服务码闭环与返回字段契约硬校验。
 */
@Component
public class LowcodeWriteSqlContractHelper {

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    /**
     * 从 W1 mapping_json 收集待生成服务（services[] + nativeBlocks[].serviceCode）。
     */
    public List<PlannedServiceSpec> collectPlannedServices(JSONObject mappingJson) {
        LinkedHashMap<String, PlannedServiceSpec> byCode = new LinkedHashMap<>();
        if (mappingJson == null) {
            return new ArrayList<>();
        }
        JSONArray services = analysisValidator.safeGetMappingArray(mappingJson, "services");
        if (services != null) {
            for (int i = 0; i < services.size(); i++) {
                JSONObject item = analysisValidator.safeGetMappingObject(services, i);
                if (item == null) {
                    continue;
                }
                String code = item.getString("serviceCode");
                if (StringUtils.isEmpty(code)) {
                    continue;
                }
                PlannedServiceSpec spec = byCode.computeIfAbsent(code, PlannedServiceSpec::new);
                spec.setType(item.getString("type"));
                spec.setDescription(item.getString("description"));
                addKeysFromArray(spec, item.getJSONArray("valueKeys"));
                addKeysFromArray(spec, item.getJSONArray("chartKeys"));
                addKeysFromArray(spec, item.getJSONArray("dataKeys"));
            }
        }
        JSONArray nativeBlocks = analysisValidator.safeGetMappingArray(mappingJson, "nativeBlocks");
        if (nativeBlocks != null) {
            for (int i = 0; i < nativeBlocks.size(); i++) {
                JSONObject item = analysisValidator.safeGetMappingObject(nativeBlocks, i);
                if (item == null) {
                    continue;
                }
                String code = item.getString("serviceCode");
                if (StringUtils.isEmpty(code)) {
                    continue;
                }
                PlannedServiceSpec spec = byCode.computeIfAbsent(code, PlannedServiceSpec::new);
                if (StringUtils.isEmpty(spec.getType())) {
                    spec.setType("native");
                }
                addKeysFromArray(spec, item.getJSONArray("dataKeys"));
            }
        }
        return new ArrayList<>(byCode.values());
    }

    /**
     * 解析 SQL 设计文本为 serviceCode → SQL。
     */
    public LinkedHashMap<String, String> parseServiceSqlMap(String sqlDesign) {
        LinkedHashMap<String, String> map = new LinkedHashMap<>();
        List<SysLcDataService> services = dataServiceHelper.buildDataServicesFromSqlDesign(sqlDesign);
        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCode())
                    || StringUtils.isEmpty(service.getCustomSql())) {
                continue;
            }
            map.put(service.getCode(), service.getCustomSql());
        }
        return map;
    }

    /**
     * 组装标准 &lt;sql_block&gt; 文本。
     */
    public String assembleSqlBlock(Map<String, String> serviceSqlMap) {
        if (serviceSqlMap == null || serviceSqlMap.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<sql_block>\n");
        for (Map.Entry<String, String> entry : serviceSqlMap.entrySet()) {
            sb.append("-- service: ").append(entry.getKey()).append("\n");
            String sql = entry.getValue() != null ? entry.getValue().trim() : "";
            sb.append(sql);
            if (!sql.endsWith(";")) {
                sb.append(";");
            }
            sb.append("\n\n");
        }
        sb.append("</sql_block>");
        return sb.toString().trim();
    }

    /**
     * 校验服务码集合与返回字段契约；同时对每条 SQL 调用平台 validateSql。
     *
     * @return 校验结果；非法项 path 形如 services[api_xxx] 或 services[api_xxx].keys
     */
    public ValidationResult validateServiceBatch(List<PlannedServiceSpec> planned,
            Map<String, String> actualSqlMap, SysLcPageSource source) {
        ValidationResult result = ValidationResult.ok();
        Set<String> plannedCodes = new LinkedHashSet<>();
        for (PlannedServiceSpec spec : planned) {
            if (spec != null && StringUtils.isNotEmpty(spec.getServiceCode())) {
                plannedCodes.add(spec.getServiceCode());
            }
        }
        Set<String> actualCodes = actualSqlMap != null ? actualSqlMap.keySet() : Set.of();

        for (String code : plannedCodes) {
            if (!actualCodes.contains(code)) {
                result.addError(ValidationIssue.of(
                        "SERVICE_CODE_MISSING",
                        "services[" + code + "]",
                        "W1 已规划该 serviceCode，W2 必须输出对应 -- service: 块",
                        "只补齐缺失服务的 SQL，不要重写已通过的其它服务"));
            }
        }
        for (String code : actualCodes) {
            if (!plannedCodes.contains(code)) {
                result.addError(ValidationIssue.of(
                        "SERVICE_CODE_UNEXPECTED",
                        "services[" + code + "]",
                        "不得新增 W1 未规划的 serviceCode；当前多余=" + code,
                        "删除多余服务，只保留 W1 规划的服务码"));
            }
        }

        if (planned == null) {
            return result;
        }
        for (PlannedServiceSpec spec : planned) {
            if (spec == null || StringUtils.isEmpty(spec.getServiceCode())) {
                continue;
            }
            String code = spec.getServiceCode();
            String sql = actualSqlMap != null ? actualSqlMap.get(code) : null;
            if (StringUtils.isEmpty(sql)) {
                continue;
            }
            String sqlCheck = sqlHelper.validateSql(sql, source);
            if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(sqlCheck)) {
                result.addError(ValidationIssue.of(
                        "SQL_VALIDATION_FAILED",
                        "services[" + code + "].sql",
                        sqlCheck,
                        "只修正该服务 SQL，其它已通过服务保持不变"));
            }
            validateReturnKeys(spec, sql, result);
        }
        return result;
    }

    /**
     * 仅校验单服务（隔离重试时用）。
     */
    public ValidationResult validateSingleService(PlannedServiceSpec spec, String sql, SysLcPageSource source) {
        ValidationResult result = ValidationResult.ok();
        if (spec == null || StringUtils.isEmpty(spec.getServiceCode())) {
            result.addError(ValidationIssue.of(
                    "SERVICE_CODE_MISSING", "services", "缺少 serviceCode", "按 W1 规划输出"));
            return result;
        }
        if (StringUtils.isEmpty(sql)) {
            result.addError(ValidationIssue.of(
                    "SERVICE_CODE_MISSING",
                    "services[" + spec.getServiceCode() + "]",
                    "SQL 为空",
                    "为该服务输出 SELECT"));
            return result;
        }
        String sqlCheck = sqlHelper.validateSql(sql, source);
        if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(sqlCheck)) {
            result.addError(ValidationIssue.of(
                    "SQL_VALIDATION_FAILED",
                    "services[" + spec.getServiceCode() + "].sql",
                    sqlCheck,
                    "只修正该服务 SQL"));
        }
        validateReturnKeys(spec, sql, result);
        return result;
    }

    private void validateReturnKeys(PlannedServiceSpec spec, String sql, ValidationResult result) {
        Set<String> expected = spec.getExpectedKeys();
        if (expected == null || expected.isEmpty()) {
            return;
        }
        Set<String> actual = extractOutputAliases(sql);
        Set<String> actualNormalized = new LinkedHashSet<>();
        for (String field : actual) {
            actualNormalized.add(field);
            actualNormalized.add(LowcodeVueTextUtil.toCamelCase(field));
            actualNormalized.add(field.toLowerCase(Locale.ROOT));
        }
        List<String> missing = new ArrayList<>();
        for (String key : expected) {
            if (!actualNormalized.contains(key)
                    && !actualNormalized.contains(LowcodeVueTextUtil.toCamelCase(key))
                    && !actualNormalized.contains(key.toLowerCase(Locale.ROOT))) {
                missing.add(key);
            }
        }
        if (!missing.isEmpty()) {
            result.addError(ValidationIssue.of(
                    "RETURN_CONTRACT_MISMATCH",
                    "services[" + spec.getServiceCode() + "].keys",
                    "SELECT 别名须覆盖 W1 契约：" + missing + "；当前输出=" + actual,
                    "只修改该服务 SELECT 别名，不要改其它服务"));
        }
    }

    /**
     * 提取 SELECT 输出别名，支持聚合函数写法（如 COUNT(1) AS totalCount）。
     * 必须同时合并无 AS 的裸列（如 t.reportyear），避免「有任一 AS 就忽略其它列」。
     */
    Set<String> extractOutputAliases(String sql) {
        Set<String> fields = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return fields;
        }
        // AS 别名（覆盖 COUNT/COALESCE/CASE 等表达式）
        java.util.regex.Pattern asPattern = java.util.regex.Pattern.compile(
                "\\bAS\\s+([a-zA-Z_][a-zA-Z0-9_]*)", java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher asMatcher = asPattern.matcher(sql);
        while (asMatcher.find()) {
            fields.add(asMatcher.group(1));
        }
        // 合并无 AS 裸列；extractSelectOutputFields 也会收录部分 AS，Set 去重即可
        fields.addAll(fieldMappingHelper.extractSelectOutputFields(sql));
        return fields;
    }

    private void addKeysFromArray(PlannedServiceSpec spec, JSONArray keys) {
        if (spec == null || keys == null) {
            return;
        }
        for (int i = 0; i < keys.size(); i++) {
            Object value = keys.get(i);
            if (value != null) {
                spec.addExpectedKey(String.valueOf(value));
            }
        }
    }

    public String buildFailedCodesHint(List<PlannedServiceSpec> planned, ValidationResult validation,
            Map<String, String> failedSqlByCode) {
        StringBuilder sb = new StringBuilder();
        sb.append(validation.toRetryFeedback(
                "W2 SQL 校验未通过，请只重写失败服务，已通过服务不要再输出"));
        if (failedSqlByCode != null && !failedSqlByCode.isEmpty()) {
            sb.append("\n【仅需重写以下失败服务，已通过的服务不要再输出】\n");
            for (Map.Entry<String, String> entry : failedSqlByCode.entrySet()) {
                sb.append("-- service: ").append(entry.getKey()).append("\n");
                sb.append(entry.getValue()).append("\n\n");
            }
        } else if (planned != null && !planned.isEmpty()) {
            // SERVICE_CODE_MISSING 时常无上一轮 SQL，强制给出带头格式，避免再输出裸 SELECT
            sb.append("\n【强制格式】每个失败服务必须带 -- service: 行，勿只输出裸 SELECT：\n");
            for (PlannedServiceSpec spec : planned) {
                sb.append("-- service: ").append(spec.getServiceCode()).append("\n");
                sb.append("SELECT ... ;\n\n");
            }
        }
        if (planned != null && !planned.isEmpty()) {
            sb.append("【W1 服务契约】\n");
            for (PlannedServiceSpec spec : planned) {
                sb.append("- ").append(spec.getServiceCode());
                if (!spec.getExpectedKeys().isEmpty()) {
                    sb.append(" keys=").append(spec.getExpectedKeyList());
                }
                sb.append("\n");
            }
        }
        return sb.toString();
    }
}
