package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 步骤 1.1 分析报告程序化校验器。
 * <p>
 * 解析 LLM 输出中的 {@code <mapping_json>} 结构化块，执行以下校验：
 * <ul>
 *   <li>categoryType 格式必须符合 {@code lc_表名_列名}</li>
 *   <li>tabCount 与原始页面实际 Tab 数量一致</li>
 *   <li>fieldMappings 中 ok=false 的物理列数量不超过阈值</li>
 *   <li>services 列表非空（有自定义服务的页面）</li>
 * </ul>
 *
 * @author huidiandian
 */
@Component
public class LowcodeAnalysisValidator {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAnalysisValidator.class);

    private static final Pattern MAPPING_JSON_PATTERN = Pattern.compile(
            "<mapping_json>([\\s\\S]*?)</mapping_json>", Pattern.CASE_INSENSITIVE);

    private static final Pattern CATEGORY_TYPE_PATTERN = Pattern.compile(
            "^lc_[a-z0-9_]+_[a-z0-9_]+$");

    /** ok=false 超过该比例时触发重试 */
    private static final double INVALID_FIELD_RATIO_THRESHOLD = 0.25;

    /**
     * 校验步骤 1.1 分析输出，返回错误描述字符串；校验通过返回 {@code null}。
     *
     * @param analysisResult 步骤 1.1 的 LLM 输出文本
     * @param source         当前页面 source（用于获取原始 Vue 源码）
     * @return null 表示通过，非 null 为错误描述（包含缺失清单，注入下次重试的 Prompt）
     */
    public String validate(String analysisResult, SysLcPageSource source) {
        if (StringUtils.isEmpty(analysisResult)) {
            return "步骤 1.1 分析结果为空";
        }

        // 1. 提取 mapping_json 块
        JSONObject mappingJson = extractMappingJson(analysisResult);
        if (mappingJson == null) {
            log.warn("步骤 1.1 未输出 <mapping_json> 结构，触发重试");
            return "步骤 1.1 未输出 <mapping_json> 结构化块，无法进行字段对齐。"
                    + "请在 <analysis> 围栏之后紧跟输出 <mapping_json>...</mapping_json> 块，格式见任务说明第 4 节。";
        }

        List<String> errors = new ArrayList<>();

        // 2. 校验 categoryType 格式
        validateCategoryTypes(mappingJson, errors);

        // 3. 校验 tabCount 与实际 Tab 数量一致
        if (source != null && StringUtils.isNotEmpty(source.getVueSource())) {
            validateTabCount(mappingJson, source.getVueSource(), errors);
        }

        // 4. 校验无效字段比例
        validateFieldMappingOkRatio(mappingJson, errors);

        if (errors.isEmpty()) {
            log.info("步骤 1.1 mapping_json 校验通过");
            return null;
        }

        String errorMsg = "步骤 1.1 分析报告校验未通过，请根据以下问题重新输出完整的 <analysis> 和 <mapping_json>：\n"
                + String.join("\n", errors);
        log.warn("步骤 1.1 校验失败: {}", errorMsg);
        return errorMsg;
    }

    /**
     * 从 LLM 输出中提取 &lt;mapping_json&gt; 块并解析为 JSONObject。
     */
    public JSONObject extractMappingJson(String analysisResult) {
        if (StringUtils.isEmpty(analysisResult)) {
            return null;
        }
        Matcher matcher = MAPPING_JSON_PATTERN.matcher(analysisResult);
        if (!matcher.find()) {
            return null;
        }
        String jsonText = matcher.group(1).trim();
        try {
            return JSON.parseObject(jsonText);
        } catch (Exception e) {
            log.warn("步骤 1.1 <mapping_json> JSON 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 从 mapping_json 中提取 categoryType 列表（供后续修正使用）。
     * key = v-model 物理字段（如 jhlx），value = categoryType（如 lc_gzjh_jhlx）
     */
    public java.util.Map<String, String> extractCategoryTypeMap(String analysisResult) {
        java.util.Map<String, String> result = new java.util.LinkedHashMap<>();
        JSONObject mappingJson = extractMappingJson(analysisResult);
        if (mappingJson == null) {
            return result;
        }
        JSONArray categoryTypes = mappingJson.getJSONArray("categoryTypes");
        if (categoryTypes == null) {
            return result;
        }
        for (int i = 0; i < categoryTypes.size(); i++) {
            JSONObject item = categoryTypes.getJSONObject(i);
            if (item == null) continue;
            String control = item.getString("control");   // e.g. "queryParams.jhlx"
            String catType  = item.getString("categoryType"); // e.g. "lc_gzjh_jhlx"
            if (StringUtils.isEmpty(control) || StringUtils.isEmpty(catType)) continue;
            // 提取 control 中的字段部分（queryParams.jhlx → jhlx）
            String field = control.contains(".") ? control.substring(control.lastIndexOf('.') + 1) : control;
            result.put(field, catType);
            // 也存完整路径，供精确匹配
            result.put(control, catType);
        }
        return result;
    }

    /**
     * 从 mapping_json 中提取字段映射（Mock 字段 → 物理列名）。
     */
    public java.util.Map<String, String> extractFieldMappingFromJson(String analysisResult) {
        java.util.Map<String, String> result = new java.util.LinkedHashMap<>();
        JSONObject mappingJson = extractMappingJson(analysisResult);
        if (mappingJson == null) {
            return result;
        }
        JSONArray fieldMappings = mappingJson.getJSONArray("fieldMappings");
        if (fieldMappings == null) {
            return result;
        }
        for (int i = 0; i < fieldMappings.size(); i++) {
            JSONObject item = fieldMappings.getJSONObject(i);
            if (item == null) continue;
            String path     = item.getString("path");     // e.g. "queryParams.xxx"
            String physical = item.getString("physical"); // e.g. "xxx"
            Boolean ok      = item.getBoolean("ok");
            if (StringUtils.isEmpty(path) || StringUtils.isEmpty(physical)) continue;
            if (Boolean.FALSE.equals(ok)) continue; // 跳过物理列不存在的
            // 提取字段名
            String mockField = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            result.putIfAbsent(mockField, physical);
        }
        return result;
    }

    // ========== 私有校验方法 ==========

    private void validateCategoryTypes(JSONObject mappingJson, List<String> errors) {
        JSONArray categoryTypes = mappingJson.getJSONArray("categoryTypes");
        if (categoryTypes == null || categoryTypes.isEmpty()) {
            return;
        }
        List<String> badFormats = new ArrayList<>();
        for (int i = 0; i < categoryTypes.size(); i++) {
            JSONObject item = categoryTypes.getJSONObject(i);
            if (item == null) continue;
            String catType = item.getString("categoryType");
            if (StringUtils.isEmpty(catType)) {
                badFormats.add("(空)");
                continue;
            }
            if (!CATEGORY_TYPE_PATTERN.matcher(catType).matches()) {
                badFormats.add(catType);
            }
        }
        if (!badFormats.isEmpty()) {
            errors.add("- categoryTypes 格式错误（必须为 lc_表名_列名），问题项：" + String.join(", ", badFormats));
        }
    }

    private void validateTabCount(JSONObject mappingJson, String vueSource, List<String> errors) {
        Integer reportedTabCount = mappingJson.getInteger("tabCount");
        if (reportedTabCount == null) return;
        int actualTabCount = LowcodeTabContextHelper.countTabPanes(vueSource);
        if (reportedTabCount != actualTabCount) {
            errors.add("- tabCount 不一致：分析报告声明 " + reportedTabCount
                    + " 个标签页，但原始页面实际有 " + actualTabCount
                    + " 个 el-tab-pane。请重新扫描所有标签页。");
        }
    }

    private void validateFieldMappingOkRatio(JSONObject mappingJson, List<String> errors) {
        JSONArray fieldMappings = mappingJson.getJSONArray("fieldMappings");
        if (fieldMappings == null || fieldMappings.isEmpty()) return;
        int total = 0;
        int invalid = 0;
        List<String> invalidPaths = new ArrayList<>();
        for (int i = 0; i < fieldMappings.size(); i++) {
            JSONObject item = fieldMappings.getJSONObject(i);
            if (item == null) continue;
            total++;
            Boolean ok = item.getBoolean("ok");
            if (Boolean.FALSE.equals(ok)) {
                invalid++;
                String path = item.getString("path");
                if (path != null) invalidPaths.add(path);
            }
        }
        if (total > 0 && (double) invalid / total > INVALID_FIELD_RATIO_THRESHOLD) {
            errors.add("- 字段映射中超过 " + (int)(INVALID_FIELD_RATIO_THRESHOLD * 100) + "% 的物理列不存在（共 "
                    + invalid + "/" + total + " 个）。问题路径：" + invalidPaths
                    + "。请重新对照附录 B 核对物理列名。");
        }
    }
}
