package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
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

    private static final Pattern MAPPING_JSON_OPEN_PATTERN = Pattern.compile(
            "<mapping_json>([\\s\\S]*)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern JSON_FENCE_PATTERN = Pattern.compile(
            "```(?:json)?\\s*([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    private static final Pattern CATEGORY_TYPE_PATTERN = Pattern.compile(
            "^lc_[a-z0-9_]+_[a-z0-9_]+$");

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile(
            "<el-table-column[^>]+prop=\"([^\"]+)\"");

    private static final Set<String> VALID_PAGE_TYPES = Set.of(
            "classic_list", "master_detail", "standalone_form", "portal_workbench", "portal");

    /** ok=false 超过该比例时触发重试 */
    private static final double INVALID_FIELD_RATIO_THRESHOLD = 0.25;

    /** 一键编写 W1 单页服务数量上限 */
    private static final int WRITE_MAX_SERVICES = 6;

    /** 回灌时展示的表名候选上限 */
    private static final int TABLE_HINT_LIMIT = 5;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeMappingJsonBuilder mappingJsonBuilder;

    @Lazy
    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeComponentDocHelper componentDocHelper;

    /**
     * 校验步骤 1.1 分析输出，返回错误描述字符串；校验通过返回 {@code null}。
     *
     * @param analysisResult 步骤 1.1 的 LLM 输出文本
     * @param source         当前页面 source（用于获取原始 Vue 源码）
     * @return null 表示通过，非 null 为错误描述（包含缺失清单，注入下次重试的 Prompt）
     */
    public String validate(String analysisResult, SysLcPageSource source) {
        return validate(analysisResult, source, null, null);
    }

    /**
     * 校验步骤 1.1 分析输出（含已渲染 Prompt，用于从附录 B 解析物理列白名单）。
     */
    public String validate(String analysisResult, SysLcPageSource source, String renderedPrompt,
            AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(analysisResult)) {
            return "步骤 1.1 分析结果为空";
        }

        // 1. 提取 mapping_json 块（含多策略解析；缺失时由 ensureAnalysisWithMappingJson 兜底）
        JSONObject mappingJson = extractMappingJson(analysisResult);
        if (mappingJson == null) {
            log.warn("步骤 1.1 未输出可解析的 mapping_json，触发重试");
            return "步骤 1.1 未输出 <mapping_json> 结构化块，无法进行字段对齐。"
                    + "请在 <analysis> 围栏之后紧跟输出 <mapping_json>...</mapping_json> 块，格式见任务说明第 4 节。";
        }

        normalizeCategoryTypes(mappingJson);
        if (source != null) {
            normalizeFieldMappings(mappingJson, source,
                    source.getVueSource() != null ? source.getVueSource() : "", renderedPrompt, vo);
        }

        List<String> errors = new ArrayList<>();

        // 2. 校验 categoryType 格式（normalize 后）
        validateCategoryTypes(mappingJson, errors);

        // 3. 校验 tabCount 与实际 Tab 数量一致
        if (source != null && StringUtils.isNotEmpty(source.getVueSource())) {
            validateTabCount(mappingJson, source.getVueSource(), errors);
        }

        // 4. 校验无效字段比例
        validateFieldMappingOkRatio(mappingJson, source, renderedPrompt, vo, errors);

        // 5. 校验 pageType
        if (source != null) {
            String vueSource = source.getVueSource();
            validatePageType(mappingJson, source, vueSource, errors);
            if (StringUtils.isNotEmpty(vueSource)) {
                validateListAliasMappings(mappingJson, vueSource, errors);
            }
        }

        // 6. 校验 mapping_json 中的物理表名已在 sys_lc_model_table 注册
        validateRegisteredTableNames(mappingJson, source, vo, errors);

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
     * 若 LLM 未输出有效 mapping_json，尝试多策略解析；仍失败则用平台预扫描结果追加兜底块。
     */
    public String ensureAnalysisWithMappingJson(String analysisResult, SysLcPageSource source) {
        if (StringUtils.isEmpty(analysisResult)) {
            return analysisResult;
        }
        JSONObject mappingJson = extractMappingJsonFlexible(analysisResult);
        if (mappingJson != null) {
            normalizeCategoryTypes(mappingJson);
            if (MAPPING_JSON_PATTERN.matcher(analysisResult).find()) {
                return analysisResult;
            }
            log.info("步骤 1.1 从非标准格式解析到 mapping_json，已规范化为 <mapping_json> 块");
            return appendMappingJsonBlock(analysisResult, mappingJson);
        }
        if (source == null) {
            return analysisResult;
        }
        JSONObject fallback = mappingJsonBuilder.buildFromPage(source,
                source.getVueSource() != null ? source.getVueSource() : "");
        if (fallback == null) {
            return analysisResult;
        }
        log.warn("步骤 1.1 LLM 未输出有效 mapping_json，已使用平台预扫描结果兜底");
        return appendMappingJsonBlock(analysisResult, fallback);
    }

    /**
     * 从 LLM 输出中提取 mapping_json 并解析为 JSONObject（优先标准标签，含多种降级策略）。
     */
    public JSONObject extractMappingJson(String analysisResult) {
        JSONObject mappingJson = extractMappingJsonFlexible(analysisResult);
        if (mappingJson != null) {
            normalizeCategoryTypes(mappingJson);
        }
        return mappingJson;
    }

    private JSONObject extractMappingJsonFlexible(String analysisResult) {
        if (StringUtils.isEmpty(analysisResult)) {
            return null;
        }
        JSONObject fromTag = parseMappingJsonText(extractTaggedMappingJsonText(analysisResult));
        if (fromTag != null) {
            return fromTag;
        }
        JSONObject fromOpenTag = parseMappingJsonText(extractOpenTagMappingJsonText(analysisResult));
        if (fromOpenTag != null) {
            return fromOpenTag;
        }
        return parseMappingJsonFromFences(analysisResult);
    }

    private String extractTaggedMappingJsonText(String analysisResult) {
        Matcher matcher = MAPPING_JSON_PATTERN.matcher(analysisResult);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private String extractOpenTagMappingJsonText(String analysisResult) {
        Matcher matcher = MAPPING_JSON_OPEN_PATTERN.matcher(analysisResult);
        if (!matcher.find()) {
            return null;
        }
        String text = matcher.group(1).trim();
        int closeIdx = text.toLowerCase().indexOf("</mapping_json>");
        if (closeIdx >= 0) {
            text = text.substring(0, closeIdx).trim();
        }
        return StringUtils.isNotEmpty(text) ? text : null;
    }

    private JSONObject parseMappingJsonFromFences(String analysisResult) {
        Matcher matcher = JSON_FENCE_PATTERN.matcher(analysisResult);
        while (matcher.find()) {
            JSONObject parsed = parseMappingJsonText(matcher.group(1).trim());
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    private JSONObject parseMappingJsonText(String jsonText) {
        if (StringUtils.isEmpty(jsonText)) {
            return null;
        }
        try {
            JSONObject parsed = JSON.parseObject(jsonText);
            if (parsed != null && parsed.containsKey("pageType")) {
                return parsed;
            }
        } catch (Exception e) {
            log.debug("mapping_json 候选 JSON 解析失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 用新的 mapping JSON 替换（或追加）分析文本中的 &lt;mapping_json&gt; 块。
     */
    public String replaceMappingJson(String analysisResult, JSONObject mappingJson) {
        return appendMappingJsonBlock(analysisResult, mappingJson);
    }

    private String appendMappingJsonBlock(String analysisResult, JSONObject mappingJson) {
        String block = "\n\n<mapping_json>\n" + mappingJson.toJSONString() + "\n</mapping_json>";
        if (analysisResult.contains("<mapping_json>")) {
            return MAPPING_JSON_PATTERN.matcher(analysisResult).replaceFirst(
                    Matcher.quoteReplacement("<mapping_json>\n" + mappingJson.toJSONString() + "\n</mapping_json>"));
        }
        return analysisResult + block;
    }

    /**
     * 一键编写 W1：页面已配置功能类型时，以平台元数据为准纠正 LLM 误判的 pageType。
     * <p>
     * 纠偏为 standalone_form 时，同步清理因误判为 portal/master_detail 残留的
     * lc-relate-form-list / 工作台信息栏，避免硬校验反复失败。
     */
    public String correctWritePageTypeFromMetadata(String analysisResult, SysLcPageSource source) {
        if (StringUtils.isEmpty(analysisResult) || source == null || source.getPageFunctionType() == null) {
            return analysisResult;
        }
        JSONObject mapping = extractMappingJson(analysisResult);
        if (mapping == null) {
            return analysisResult;
        }
        String expected = normalizeWritePageType(pageContextHelper.resolvePageTypeCode(source, ""));
        String reported = normalizeWritePageType(mapping.getString("pageType"));
        if (StringUtils.isEmpty(expected) || expected.equals(reported)) {
            return analysisResult;
        }
        log.warn("一键编写 W1 pageType 与功能类型不一致，已纠正: llm={}, metadata={}", reported, expected);
        mapping.put("pageType", expected);
        if ("standalone_form".equals(expected)) {
            sanitizeStandaloneFormAfterPageTypeCorrection(mapping, source);
        }
        return appendMappingJsonBlock(analysisResult, mapping);
    }

    /**
     * classic_list：外置 left_tree/left_nav 侧栏确定性纠正。
     * <p>
     * 左树仅由 lc-list {@code showTree} 承载；LLM 常在 layoutZones/nativeBlocks 再规划侧栏，
     * 触发 {@code INVALID_LAYOUT_ZONE}。本方法在硬校验前删除这些侧栏项，并确保主 lc-list
     * 开启 showTree，避免回灌反复失败。
     */
    public String correctWriteClassicListExternalTreeZones(String analysisResult) {
        if (StringUtils.isEmpty(analysisResult)) {
            return analysisResult;
        }
        JSONObject mapping = extractMappingJson(analysisResult);
        if (mapping == null) {
            return analysisResult;
        }
        if (!sanitizeClassicListExternalTreeZones(mapping)) {
            return analysisResult;
        }
        return appendMappingJsonBlock(analysisResult, mapping);
    }

    /**
     * @return true 若发生了修改
     */
    boolean sanitizeClassicListExternalTreeZones(JSONObject mapping) {
        if (mapping == null) {
            return false;
        }
        String pageType = normalizeWritePageType(mapping.getString("pageType"));
        if (!"classic_list".equals(pageType)) {
            return false;
        }
        Set<String> removedSlots = new LinkedHashSet<>();
        int removedZones = removeExternalTreeSidebarItems(mapping, "layoutZones", removedSlots);
        int removedBlocks = removeExternalTreeSidebarItems(mapping, "nativeBlocks", removedSlots);
        int removedMappings = removeZoneTableMappingsBySlots(mapping, removedSlots);
        if (removedZones == 0 && removedBlocks == 0) {
            return false;
        }
        ensureLcListShowTree(mapping);
        log.info("classic_list 已剥离外置左树侧栏：layoutZones={}, nativeBlocks={}, zoneTableMappings={}",
                removedZones, removedBlocks, removedMappings);
        return true;
    }

    private static int removeExternalTreeSidebarItems(JSONObject mapping, String fieldName,
            Set<String> removedSlots) {
        JSONArray array = mapping.getJSONArray(fieldName);
        if (array == null || array.isEmpty()) {
            return 0;
        }
        JSONArray kept = new JSONArray();
        int removed = 0;
        for (int i = 0; i < array.size(); i++) {
            Object raw = array.get(i);
            if (!(raw instanceof JSONObject item)) {
                kept.add(raw);
                continue;
            }
            String slot = firstNonBlank(item.getString("slot"), item.getString("blockId"),
                    item.getString("id"));
            String label = firstNonBlank(item.getString("label"), item.getString("role"),
                    item.getString("title"), item.getString("description"));
            if (isExternalTreeSidebarSlot(slot, label)) {
                removed++;
                if (StringUtils.isNotEmpty(slot)) {
                    removedSlots.add(slot);
                }
                continue;
            }
            kept.add(item);
        }
        if (removed > 0) {
            mapping.put(fieldName, kept);
        }
        return removed;
    }

    private static int removeZoneTableMappingsBySlots(JSONObject mapping, Set<String> removedSlots) {
        if (removedSlots == null || removedSlots.isEmpty()) {
            return 0;
        }
        JSONArray array = mapping.getJSONArray("zoneTableMappings");
        if (array == null || array.isEmpty()) {
            return 0;
        }
        JSONArray kept = new JSONArray();
        int removed = 0;
        for (int i = 0; i < array.size(); i++) {
            Object raw = array.get(i);
            if (!(raw instanceof JSONObject item)) {
                kept.add(raw);
                continue;
            }
            String slot = item.getString("slot");
            if (StringUtils.isNotEmpty(slot) && removedSlots.contains(slot)) {
                removed++;
                continue;
            }
            kept.add(item);
        }
        if (removed > 0) {
            mapping.put("zoneTableMappings", kept);
        }
        return removed;
    }

    private static void ensureLcListShowTree(JSONObject mapping) {
        JSONArray components = mapping.getJSONArray("components");
        if (components == null || components.isEmpty()) {
            return;
        }
        for (int i = 0; i < components.size(); i++) {
            Object raw = components.get(i);
            if (!(raw instanceof JSONObject item)) {
                continue;
            }
            if (!"lc-list".equalsIgnoreCase(item.getString("component"))) {
                continue;
            }
            if (isLcListShowTreeEnabled(item)) {
                return;
            }
            item.put("showTree", true);
            return;
        }
    }

    private static boolean isLcListShowTreeEnabled(JSONObject item) {
        if (Boolean.TRUE.equals(item.getBoolean("showTree"))
                || Boolean.TRUE.equals(item.getBoolean("show-tree"))) {
            return true;
        }
        JSONObject props = item.getJSONObject("props");
        if (props == null) {
            return false;
        }
        return Boolean.TRUE.equals(props.getBoolean("showTree"))
                || Boolean.TRUE.equals(props.getBoolean("show-tree"));
    }

    /**
     * pageType 被纠偏为 standalone_form 后，清理工作台/主从残留组件，降低硬校验失败率。
     */
    void sanitizeStandaloneFormAfterPageTypeCorrection(JSONObject mapping, SysLcPageSource source) {
        if (mapping == null) {
            return;
        }
        if (!standaloneFormExplicitlyRequestsRelate(source)) {
            removeWriteComponentsByName(mapping, "lc-relate-form-list");
        }
        removeWorkbenchHeaderNativeBlocks(mapping);
    }

    private static void removeWriteComponentsByName(JSONObject mapping, String componentName) {
        JSONArray components = mapping.getJSONArray("components");
        if (components == null || components.isEmpty() || StringUtils.isEmpty(componentName)) {
            return;
        }
        JSONArray kept = new JSONArray();
        int removed = 0;
        for (int i = 0; i < components.size(); i++) {
            Object raw = components.get(i);
            if (!(raw instanceof JSONObject item)) {
                kept.add(raw);
                continue;
            }
            if (componentName.equalsIgnoreCase(item.getString("component"))) {
                removed++;
                continue;
            }
            kept.add(item);
        }
        if (removed > 0) {
            mapping.put("components", kept);
            log.info("standalone_form 纠偏后已移除 {} 个 {}", removed, componentName);
        }
    }

    private static void removeWorkbenchHeaderNativeBlocks(JSONObject mapping) {
        JSONArray nativeBlocks = mapping.getJSONArray("nativeBlocks");
        if (nativeBlocks == null || nativeBlocks.isEmpty()) {
            return;
        }
        JSONArray kept = new JSONArray();
        int removed = 0;
        for (int i = 0; i < nativeBlocks.size(); i++) {
            Object raw = nativeBlocks.get(i);
            if (!(raw instanceof JSONObject item)) {
                kept.add(raw);
                continue;
            }
            String slot = firstNonBlank(item.getString("slot"), item.getString("blockId"),
                    item.getString("id"));
            String serviceCode = item.getString("serviceCode");
            String label = firstNonBlank(item.getString("label"), item.getString("role"),
                    item.getString("title"));
            if (isWorkbenchHeaderNativeBlock(slot, serviceCode, label)) {
                removed++;
                continue;
            }
            kept.add(item);
        }
        if (removed > 0) {
            mapping.put("nativeBlocks", kept);
            log.info("standalone_form 纠偏后已移除 {} 个工作台信息栏 nativeBlock", removed);
        }
    }

    /**
     * 将 portal_workbench 等与布局模块不一致的 pageType 别名归一化。
     */
    public static String normalizeWritePageType(String pageType) {
        if (StringUtils.isEmpty(pageType)) {
            return pageType;
        }
        if ("portal_workbench".equals(pageType)) {
            return "portal";
        }
        return pageType;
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
        JSONArray categoryTypes = safeGetMappingArray(mappingJson, "categoryTypes");
        if (categoryTypes == null) {
            return result;
        }
        for (int i = 0; i < categoryTypes.size(); i++) {
            JSONObject item = safeGetMappingObject(categoryTypes, i);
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
        JSONArray fieldMappings = safeGetMappingArray(mappingJson, "fieldMappings");
        if (fieldMappings == null) {
            return result;
        }
        for (int i = 0; i < fieldMappings.size(); i++) {
            JSONObject item = safeGetMappingObject(fieldMappings, i);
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
        String pageType = mappingJson.getString("pageType");
        if ("portal".equals(pageType) || "portal_workbench".equals(pageType)) {
            return;
        }
        Object raw = mappingJson.get("categoryTypes");
        if (raw == null) {
            return;
        }
        if (raw instanceof String) {
            errors.add("- categoryTypes 必须是 JSON 数组，不能是字符串 `" + raw
                    + "`。每项格式：{ \"control\": \"queryParams.xxx\", \"categoryType\": \"lc_表名_列名\" }");
            return;
        }
        JSONArray categoryTypes = safeGetMappingArray(mappingJson, "categoryTypes");
        if (categoryTypes == null || categoryTypes.isEmpty()) {
            if (raw != null) {
                errors.add("- categoryTypes 必须是对象数组，格式："
                        + "[{ \"control\": \"queryParams.xxx\", \"categoryType\": \"lc_表名_列名\" }]");
            }
            return;
        }
        List<String> nonObjectItems = new ArrayList<>();
        List<String> missingKeys = new ArrayList<>();
        List<String> badFormats = new ArrayList<>();
        for (int i = 0; i < categoryTypes.size(); i++) {
            JSONObject item = safeGetMappingObject(categoryTypes, i);
            if (item == null) {
                Object elem = categoryTypes.get(i);
                nonObjectItems.add(elem != null ? String.valueOf(elem) : "(非对象项)");
                continue;
            }
            String control = item.getString("control");
            String catType = item.getString("categoryType");
            if (StringUtils.isEmpty(control) || StringUtils.isEmpty(catType)) {
                missingKeys.add(StringUtils.isEmpty(catType) ? "(缺 categoryType)" : catType);
                continue;
            }
            if (!CATEGORY_TYPE_PATTERN.matcher(catType).matches()) {
                badFormats.add(catType);
            }
        }
        if (!nonObjectItems.isEmpty()) {
            errors.add("- categoryTypes 数组元素必须是对象（含 control 与 categoryType 键），"
                    + "检测到字符串项：" + String.join(", ", nonObjectItems)
                    + "。请改为 [{ \"control\": \"queryParams.xxx\", \"categoryType\": \"lc_表名_列名\" }]"
                    + "（categoryType 字符串本身若已为 lc_表名_列名格式，须包在对象内，不可直接写字符串数组）");
        }
        if (!missingKeys.isEmpty()) {
            errors.add("- categoryTypes 对象缺少 control 或 categoryType：" + String.join(", ", missingKeys));
        }
        if (!badFormats.isEmpty()) {
            errors.add("- categoryTypes 的 categoryType 值不符合 lc_表名_列名 正则，问题项："
                    + String.join(", ", badFormats));
        }
    }

    /**
     * 将 AI 常见的字符串数组 categoryTypes 规范化为对象数组，并补全缺失的 control。
     * <p>
     * 例如 {@code ["lc_nrfb_xmlb", "lc_nrfb_zt"]} →
     * {@code [{control:queryParams.xmlb,...}, {control:queryParams.zt,...}]}。
     */
    private void normalizeCategoryTypes(JSONObject mappingJson) {
        if (mappingJson == null) {
            return;
        }
        Object raw = mappingJson.get("categoryTypes");
        if (raw instanceof String str) {
            JSONArray converted = parseCategoryTypesFromString(str.trim(), mappingJson.getString("tableName"));
            if (converted != null) {
                mappingJson.put("categoryTypes", converted);
            }
            return;
        }
        JSONArray categoryTypes = safeGetMappingArray(mappingJson, "categoryTypes");
        if (categoryTypes == null || categoryTypes.isEmpty()) {
            return;
        }
        String tableName = mappingJson.getString("tableName");
        JSONArray normalized = new JSONArray();
        boolean changed = false;
        for (int i = 0; i < categoryTypes.size(); i++) {
            Object elem = categoryTypes.get(i);
            if (elem instanceof JSONObject item) {
                JSONObject copy = new JSONObject(item);
                if (StringUtils.isEmpty(copy.getString("control"))
                        && StringUtils.isNotEmpty(copy.getString("categoryType"))) {
                    copy.put("control", inferControlFromCategoryType(copy.getString("categoryType"), tableName));
                    changed = true;
                }
                normalized.add(copy);
                continue;
            }
            if (elem instanceof String catType) {
                String trimmed = catType.trim();
                if (StringUtils.isEmpty(trimmed)) {
                    continue;
                }
                JSONObject item = new JSONObject();
                item.put("categoryType", trimmed);
                item.put("control", inferControlFromCategoryType(trimmed, tableName));
                normalized.add(item);
                changed = true;
                log.info("categoryTypes 字符串项已规范化为对象：{} → control={}", trimmed,
                        item.getString("control"));
                continue;
            }
            normalized.add(elem);
        }
        if (changed && !normalized.isEmpty()) {
            mappingJson.put("categoryTypes", normalized);
        }
    }

    private JSONArray parseCategoryTypesFromString(String raw, String tableName) {
        if (StringUtils.isEmpty(raw)) {
            return new JSONArray();
        }
        if (raw.startsWith("[")) {
            try {
                JSONArray parsed = JSON.parseArray(raw);
                if (parsed != null) {
                    return parsed;
                }
            } catch (Exception e) {
                log.debug("categoryTypes 字符串数组解析失败: {}", e.getMessage());
            }
        }
        if (CATEGORY_TYPE_PATTERN.matcher(raw).matches()) {
            JSONArray array = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("categoryType", raw);
            item.put("control", inferControlFromCategoryType(raw, tableName));
            array.add(item);
            return array;
        }
        JSONArray array = new JSONArray();
        for (String part : raw.split("[,、\\s]+")) {
            String trimmed = part.trim();
            if (CATEGORY_TYPE_PATTERN.matcher(trimmed).matches()) {
                JSONObject item = new JSONObject();
                item.put("categoryType", trimmed);
                item.put("control", inferControlFromCategoryType(trimmed, tableName));
                array.add(item);
            }
        }
        return array.isEmpty() ? null : array;
    }

    private String inferControlFromCategoryType(String categoryType, String tableName) {
        if (StringUtils.isEmpty(categoryType)) {
            return "queryParams.unknown";
        }
        String column = categoryType;
        if (StringUtils.isNotEmpty(tableName) && categoryType.startsWith(tableName + "_")) {
            column = categoryType.substring(tableName.length() + 1);
        } else {
            int idx = categoryType.lastIndexOf('_');
            if (idx >= 0 && idx < categoryType.length() - 1) {
                column = categoryType.substring(idx + 1);
            }
        }
        return "queryParams." + column;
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

    private void validatePageType(JSONObject mappingJson, SysLcPageSource source, String vueSource,
            List<String> errors) {
        String reported = mappingJson.getString("pageType");
        if (StringUtils.isEmpty(reported)) {
            errors.add("- pageType 缺失，必须为 classic_list / master_detail / standalone_form / portal 之一");
            return;
        }
        if (!VALID_PAGE_TYPES.contains(reported)) {
            errors.add("- pageType 非法值：" + reported + "，必须为 classic_list / master_detail / standalone_form / portal");
            return;
        }
        if (StringUtils.isEmpty(vueSource)) {
            return;
        }
        String expected = pageContextHelper.resolvePageTypeCode(source, vueSource);
        if (!expected.equals(reported)) {
            errors.add("- pageType 不一致：平台检测为 `" + expected + "`，分析报告为 `" + reported
                    + "`。请按页面实际布局重新判定。");
        }
    }

    private void validateListAliasMappings(JSONObject mappingJson, String vueSource, List<String> errors) {
        Set<String> requiredProps = extractListTableProps(vueSource);
        if (requiredProps.isEmpty()) {
            return;
        }
        JSONArray listAliases = safeGetMappingArray(mappingJson, "listAliasMappings");
        if (listAliases == null || listAliases.isEmpty()) {
            errors.add("- listAliasMappings 缺失，必须为以下每个 prop 填写一行："
                    + String.join(", ", requiredProps));
            return;
        }
        Set<String> coveredProps = new LinkedHashSet<>();
        List<String> badAliases = new ArrayList<>();
        for (int i = 0; i < listAliases.size(); i++) {
            JSONObject item = safeGetMappingObject(listAliases, i);
            if (item == null) {
                continue;
            }
            String prop = item.getString("prop");
            String selectAlias = item.getString("selectAlias");
            if (StringUtils.isEmpty(prop)) {
                continue;
            }
            coveredProps.add(prop);
            if (StringUtils.isNotEmpty(selectAlias) && !matchesAlias(prop, selectAlias)) {
                badAliases.add(prop + "→" + selectAlias);
            }
        }
        List<String> missing = new ArrayList<>();
        for (String prop : requiredProps) {
            if (!coveredProps.contains(prop)) {
                missing.add(prop);
            }
        }
        if (!missing.isEmpty()) {
            errors.add("- listAliasMappings 未覆盖主列表 prop：" + String.join(", ", missing)
                    + "。必须为每个 prop 填写 selectAlias 同名列。");
        }
        if (!badAliases.isEmpty()) {
            errors.add("- listAliasMappings 中 selectAlias 与 prop 不一致（允许小驼峰互认）："
                    + String.join(", ", badAliases));
        }
    }

    private boolean matchesAlias(String prop, String selectAlias) {
        if (prop.equals(selectAlias)) {
            return true;
        }
        return LowcodeVueTextUtil.toCamelCase(prop).equals(selectAlias)
                || prop.equals(LowcodeVueTextUtil.toCamelCase(selectAlias));
    }

    /**
     * 从静态页 template 提取 el-table-column prop（本地解析，避免与 PageFieldHelper 循环依赖）。
     */
    private Set<String> extractListTableProps(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return Collections.emptySet();
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueSource, "template");
        if (StringUtils.isEmpty(template)) {
            template = vueSource;
        }
        Set<String> props = new LinkedHashSet<>();
        Matcher matcher = TABLE_COLUMN_PROP.matcher(template);
        while (matcher.find()) {
            String prop = matcher.group(1);
            if (!"id".equals(prop) && !prop.endsWith("_action")) {
                props.add(prop);
            }
        }
        return props;
    }

    /**
     * 程序化校正 fieldMappings：合并页面扫描路径、按白名单重算 ok、标记 UI 专用字段。
     */
    public void normalizeFieldMappings(JSONObject mappingJson, SysLcPageSource source, String vueSource,
            String renderedPrompt, AgentConvertReqVo vo) {
        if (mappingJson == null || source == null) {
            return;
        }
        String safeVue = vueSource != null ? vueSource : "";
        boolean apiFirstMode = StringUtils.isEmpty(safeVue);
        boolean portalPage = pageFieldHelper.isPortalWorkbenchPage(source, vo, safeVue);
        boolean discardInvalidLlm = apiFirstMode || portalPage;
        Set<String> whitelist = pageFieldHelper.resolveWhitelist(source, vo, renderedPrompt);
        Set<String> registeredTables = pageFieldHelper.loadRegisteredTableNames(source, vo);
        String tableName = StringUtils.isNotEmpty(mappingJson.getString("tableName"))
                ? mappingJson.getString("tableName")
                : (StringUtils.isNotEmpty(source.getModelTableName())
                        ? source.getModelTableName()
                        : LowcodeVueTextUtil.extractPrimaryTableName(safeVue));
        tableName = resolveRegisteredTableName(tableName, source, registeredTables);
        if (StringUtils.isEmpty(tableName)) {
            tableName = "lc_xxx";
        }
        mappingJson.put("tableName", tableName);

        JSONArray programmatic = pageFieldHelper.buildFieldMappings(source, safeVue, vo, renderedPrompt);
        JSONArray existing = safeGetMappingArray(mappingJson, "fieldMappings");
        Map<String, JSONObject> merged = new java.util.LinkedHashMap<>();

        if (programmatic != null) {
            for (int i = 0; i < programmatic.size(); i++) {
                JSONObject item = safeGetMappingObject(programmatic, i);
                if (item == null) {
                    continue;
                }
                String path = item.getString("path");
                if (StringUtils.isNotEmpty(path)) {
                    merged.put(path, item);
                }
            }
        }
        if (existing != null) {
            for (int i = 0; i < existing.size(); i++) {
                JSONObject item = safeGetMappingObject(existing, i);
                if (item == null) {
                    continue;
                }
                String path = item.getString("path");
                if (StringUtils.isEmpty(path)) {
                    continue;
                }
                JSONObject copy = new JSONObject(item);
                String physical = StringUtils.isNotEmpty(copy.getString("physical"))
                        ? copy.getString("physical")
                        : (path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path);
                copy.put("physical", physical);
                copy.put("table", resolveRegisteredTableName(
                        StringUtils.isNotEmpty(copy.getString("table")) ? copy.getString("table") : tableName,
                        source, registeredTables));
                if (LowcodeFieldMappingScanUtil.isUiOnlyMappingPath(path)) {
                    copy.put("uiOnly", true);
                    copy.put("ok", true);
                } else {
                    copy.put("ok", isPhysicalWhitelisted(physical, whitelist));
                }
                // API 优先生成 / 工作门户页：丢弃 LLM 自造且不在白名单的 fieldMappings
                if (discardInvalidLlm && Boolean.FALSE.equals(copy.getBoolean("ok"))
                        && !Boolean.TRUE.equals(copy.getBoolean("apiFirst"))) {
                    continue;
                }
                // 工作门户页：丢弃 LLM 自造的 *List.* 英文语义路径
                if (portalPage && LowcodeFieldMappingScanUtil.isInventedListRefPath(path)
                        && !Boolean.TRUE.equals(copy.getBoolean("apiFirst"))) {
                    continue;
                }
                merged.put(path, copy);
            }
        }
        if (merged.isEmpty()) {
            return;
        }
        JSONArray normalized = new JSONArray();
        for (JSONObject item : merged.values()) {
            item.put("table", resolveRegisteredTableName(item.getString("table"), source, registeredTables));
            normalized.add(item);
        }
        mappingJson.put("fieldMappings", normalized);
    }

    private boolean isPhysicalWhitelisted(String physical, Set<String> whitelist) {
        if (StringUtils.isEmpty(physical) || whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        return whitelist.contains(physical)
                || whitelist.contains(LowcodeVueTextUtil.toCamelCase(physical))
                || whitelist.contains(LowcodeVueTextUtil.toSnakeCase(physical));
    }

    private static final String PLACEHOLDER_TABLE_NAME = "lc_xxx";

    /**
     * 将 LLM 自造的未注册表名纠正为附录 B 已注册物理表（工作门户页优先语义映射）。
     */
    private String resolveRegisteredTableName(String candidate, SysLcPageSource source, Set<String> registered) {
        return pageFieldHelper.resolveRegisteredTableName(candidate, null, source, null, registered);
    }

    /**
     * 校验 mapping_json.tableName 及 fieldMappings[].table 是否在 sys_lc_model_table 注册。
     */
    private void validateRegisteredTableNames(JSONObject mappingJson, SysLcPageSource source, AgentConvertReqVo vo,
            List<String> errors) {
        Set<String> registered = pageFieldHelper.loadRegisteredTableNames(source, vo);
        if (registered.isEmpty()) {
            return;
        }
        List<String> unknown = new ArrayList<>();
        collectUnknownRegisteredTable(mappingJson.getString("tableName"), registered, unknown);
        JSONArray fieldMappings = safeGetMappingArray(mappingJson, "fieldMappings");
        if (fieldMappings != null) {
            for (int i = 0; i < fieldMappings.size(); i++) {
                JSONObject item = safeGetMappingObject(fieldMappings, i);
                if (item != null) {
                    collectUnknownRegisteredTable(item.getString("table"), registered, unknown);
                }
            }
        }
        if (unknown.isEmpty()) {
            return;
        }
        StringBuilder msg = new StringBuilder();
        msg.append("- mapping_json 引用了未在 sys_lc_model_table 注册的物理表：")
                .append(String.join(", ", unknown))
                .append("。请改为附录 B 中的真实表名");
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())
                && registered.contains(source.getModelTableName())) {
            msg.append("（当前页面主表建议：").append(source.getModelTableName()).append("）");
        }
        msg.append("；禁止自行拼接英文语义表名（如 lc_person）。");
        List<String> allowed = new ArrayList<>();
        for (String name : registered) {
            allowed.add(name);
            if (allowed.size() >= 15) {
                break;
            }
        }
        if (!allowed.isEmpty()) {
            msg.append(" 允许的业务物理表：").append(String.join(", ", allowed));
            if (registered.size() > allowed.size()) {
                msg.append(" …");
            }
        }
        errors.add(msg.toString());
    }

    private void collectUnknownRegisteredTable(String tableName, Set<String> registered, List<String> unknown) {
        if (StringUtils.isEmpty(tableName) || PLACEHOLDER_TABLE_NAME.equals(tableName)) {
            return;
        }
        if (!registered.contains(tableName) && !unknown.contains(tableName)) {
            unknown.add(tableName);
        }
    }

    private void validateFieldMappingOkRatio(JSONObject mappingJson, SysLcPageSource source, String renderedPrompt,
            AgentConvertReqVo vo, List<String> errors) {
        JSONArray fieldMappings = safeGetMappingArray(mappingJson, "fieldMappings");
        if (fieldMappings == null || fieldMappings.isEmpty()) {
            return;
        }
        int total = 0;
        int invalid = 0;
        List<String> invalidPaths = new ArrayList<>();
        for (int i = 0; i < fieldMappings.size(); i++) {
            JSONObject item = safeGetMappingObject(fieldMappings, i);
            if (item == null) {
                continue;
            }
            String path = item.getString("path");
            if (LowcodeFieldMappingScanUtil.isUiOnlyMappingPath(path) || Boolean.TRUE.equals(item.getBoolean("uiOnly"))) {
                continue;
            }
            total++;
            Boolean ok = item.getBoolean("ok");
            if (Boolean.FALSE.equals(ok)) {
                invalid++;
                if (path != null) {
                    invalidPaths.add(path);
                }
            }
        }
        if (total > 0 && (double) invalid / total > INVALID_FIELD_RATIO_THRESHOLD) {
            StringBuilder msg = new StringBuilder();
            msg.append("- 字段映射中超过 ").append((int) (INVALID_FIELD_RATIO_THRESHOLD * 100))
                    .append("% 的物理列不存在（共 ").append(invalid).append("/").append(total)
                    .append(" 个）。问题路径：").append(invalidPaths)
                    .append("。请重新对照附录 B 核对物理列名");
            if (source != null) {
                Set<String> whitelist = pageFieldHelper.resolveWhitelist(source, vo, renderedPrompt);
                if (pageFieldHelper.hasBusinessWhitelistColumns(whitelist)) {
                    List<String> sorted = new ArrayList<>(whitelist);
                    Collections.sort(sorted);
                    int limit = Math.min(sorted.size(), 40);
                    msg.append("；可用物理列（前 ").append(limit).append(" 个）：")
                            .append(String.join(", ", sorted.subList(0, limit)));
                    if (sorted.size() > limit) {
                        msg.append(" …");
                    }
                } else {
                    List<SysLcModelTable> tables = pageFieldHelper.loadRegisteredModelTables(source, vo);
                    if (!tables.isEmpty()) {
                        List<String> tableHints = new ArrayList<>();
                        for (SysLcModelTable table : tables) {
                            if (table == null || StringUtils.isEmpty(table.getTableName())) {
                                continue;
                            }
                            String label = StringUtils.isNotEmpty(table.getModuleName())
                                    ? table.getModuleName() + "(" + table.getTableName() + ")"
                                    : table.getTableName();
                            tableHints.add(label);
                            if (tableHints.size() >= 12) {
                                break;
                            }
                        }
                        msg.append("；可用物理表（附录 B）：").append(String.join("、", tableHints));
                        if (tables.size() > tableHints.size()) {
                            msg.append(" …");
                        }
                    }
                }
            }
            msg.append("。");
            errors.add(msg.toString());
        }
    }

    /**
     * 提取 mapping_json、程序化校正 fieldMappings 后写回分析文本（供重试前持久化修正结果）。
     */
    public String applyNormalizedMappingJson(String analysisResult, SysLcPageSource source) {
        return applyNormalizedMappingJson(analysisResult, source, null, null);
    }

    public String applyNormalizedMappingJson(String analysisResult, SysLcPageSource source, String renderedPrompt,
            AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(analysisResult) || source == null) {
            return analysisResult;
        }
        JSONObject mappingJson = extractMappingJson(analysisResult);
        if (mappingJson == null) {
            return analysisResult;
        }
        normalizeFieldMappings(mappingJson, source,
                source.getVueSource() != null ? source.getVueSource() : "", renderedPrompt, vo);
        return appendMappingJsonBlock(analysisResult, mappingJson);
    }

    /**
     * 判断校验错误是否为 fieldMappings 物理列比例失败（用于触发 API 优先生成降级）。
     */
    public boolean isFieldMappingRatioError(String validationError) {
        return StringUtils.isNotEmpty(validationError)
                && validationError.contains("字段映射中超过")
                && validationError.contains("物理列不存在");
    }

    public boolean isUnregisteredTableError(String validationError) {
        return StringUtils.isNotEmpty(validationError)
                && validationError.contains("引用了未在 sys_lc_model_table 注册的物理表");
    }

    /**
     * 安全读取 mapping_json 中的数组字段。
     * FastJSON2 的 {@code getJSONArray} 会对字符串值二次 {@code JSON.parseArray}，
     * 当 AI 输出 {@code "categoryTypes": "lc_nrfb_status"} 时会抛出 JSONException。
     */
    public JSONArray safeGetMappingArray(JSONObject mappingJson, String key) {
        if (mappingJson == null || StringUtils.isEmpty(key)) {
            return null;
        }
        Object value = mappingJson.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof JSONArray array) {
            return array;
        }
        if (value instanceof String str) {
            String trimmed = str.trim();
            if (trimmed.startsWith("[")) {
                try {
                    return JSON.parseArray(trimmed);
                } catch (Exception e) {
                    log.warn("mapping_json.{} 字符串无法解析为数组: {}", key, e.getMessage());
                    return null;
                }
            }
            return null;
        }
        return null;
    }

    /**
     * 安全读取数组元素为 JSONObject，避免将 categoryType 字面量当作 JSON 对象解析。
     */
    public JSONObject safeGetMappingObject(JSONArray array, int index) {
        if (array == null || index < 0 || index >= array.size()) {
            return null;
        }
        Object value = array.get(index);
        if (value instanceof JSONObject object) {
            return object;
        }
        return null;
    }

    /**
     * 一键编写 W1 硬校验：必填结构、组件枚举、服务数量、表/外键列白名单。
     * <p>
     * 不依赖 Vue 源码（一键编写常无静态页）。返回结构化 {@link ValidationResult} 供回灌重试。
     */
    public ValidationResult validateWriteMapping(JSONObject mappingJson, SysLcPageSource source,
            AgentConvertReqVo vo) {
        ValidationResult result = ValidationResult.ok();
        if (mappingJson == null) {
            result.addError(ValidationIssue.of(
                    "MISSING_REQUIRED_FIELD",
                    "mapping_json",
                    "必须输出可解析的 <mapping_json> JSON 对象",
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
            return result;
        }

        validateWriteRequiredFields(mappingJson, result);
        validateWriteServicesLimit(mappingJson, result);
        validateWriteComponents(mappingJson, result);
        validateWriteClassicListNoExternalTreeZones(mappingJson, result);
        validateWriteStandaloneFormHasLcForm(mappingJson, result);
        validateWriteStandaloneFormRelateOptional(mappingJson, source, result);
        validateWriteTableWhitelist(mappingJson, source, vo, result);
        validateWriteForeignColumns(mappingJson, source, vo, result);

        if (result.isValid()) {
            log.info("一键编写 W1 mapping_json 硬校验通过");
        } else {
            log.warn("一键编写 W1 硬校验失败，共 {} 条问题", result.getErrors().size());
        }
        return result;
    }

    private void validateWriteRequiredFields(JSONObject mappingJson, ValidationResult result) {
        if (StringUtils.isEmpty(mappingJson.getString("pageType"))) {
            result.addError(ValidationIssue.of(
                    "MISSING_REQUIRED_FIELD",
                    "pageType",
                    "classic_list / master_detail / standalone_form / portal 之一",
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
        }
        if (!mappingJson.containsKey("components") || safeGetMappingArray(mappingJson, "components") == null) {
            result.addError(ValidationIssue.of(
                    "MISSING_REQUIRED_FIELD",
                    "components",
                    "必须为数组",
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
        }
        if (mappingJson.containsKey("services") && safeGetMappingArray(mappingJson, "services") == null) {
            result.addError(ValidationIssue.of(
                    "MISSING_REQUIRED_FIELD",
                    "services",
                    "必须为数组（可为空）",
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
        }
    }

    private void validateWriteServicesLimit(JSONObject mappingJson, ValidationResult result) {
        JSONArray services = safeGetMappingArray(mappingJson, "services");
        if (services == null) {
            return;
        }
        if (services.size() > WRITE_MAX_SERVICES) {
            result.addError(ValidationIssue.of(
                    "TOO_MANY_SERVICES",
                    "services",
                    "services.length <= " + WRITE_MAX_SERVICES + "，当前=" + services.size(),
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
        }
    }

    private void validateWriteComponents(JSONObject mappingJson, ValidationResult result) {
        JSONArray components = safeGetMappingArray(mappingJson, "components");
        if (components == null) {
            return;
        }
        Set<String> allowed = componentDocHelper.getWriteBuiltinComponents();
        String allowedHint = String.join(", ", allowed);
        for (int i = 0; i < components.size(); i++) {
            JSONObject item = safeGetMappingObject(components, i);
            if (item == null) {
                continue;
            }
            String component = item.getString("component");
            String path = "components[" + i + "].component";
            if (StringUtils.isEmpty(component)) {
                result.addError(ValidationIssue.of(
                        "INVALID_COMPONENT",
                        path,
                        "必须填写白名单组件：" + allowedHint,
                        "只修改 mapping_json 中相关字段，不要重写其它部分"));
                continue;
            }
            if (!allowed.contains(component)) {
                result.addError(ValidationIssue.of(
                        "INVALID_COMPONENT",
                        path,
                        "仅允许：" + allowedHint + "；当前=" + component,
                        "只修改 mapping_json 中相关字段，不要重写其它部分"));
            }
        }
    }

    /**
     * classic_list 左树由 lc-list show-tree 承载，禁止在 layoutZones/nativeBlocks 再规划外置侧栏树区。
     */
    private void validateWriteClassicListNoExternalTreeZones(JSONObject mappingJson, ValidationResult result) {
        String pageType = normalizeWritePageType(mappingJson.getString("pageType"));
        if (!"classic_list".equals(pageType)) {
            return;
        }
        rejectExternalTreeSlots(safeGetMappingArray(mappingJson, "layoutZones"), "layoutZones", result);
        rejectExternalTreeSlots(safeGetMappingArray(mappingJson, "nativeBlocks"), "nativeBlocks", result);
    }

    /**
     * standalone_form 必须规划 lc-form 主表单，禁止仅 relate-form-list / 工作台详情壳。
     */
    private void validateWriteStandaloneFormHasLcForm(JSONObject mappingJson, ValidationResult result) {
        String pageType = normalizeWritePageType(mappingJson.getString("pageType"));
        if (!"standalone_form".equals(pageType)) {
            return;
        }
        if (!containsWriteComponent(mappingJson, "lc-form")) {
            result.addError(ValidationIssue.of(
                    "MISSING_LC_FORM",
                    "components",
                    "standalone_form 必须包含 lc-form 作为主表单",
                    "在 components 中增加 lc-form；默认不要规划 lc-relate-form-list，禁止无 lc-form 的工作台详情壳"));
        }
        rejectStandaloneFormWorkbenchHeaderBlocks(mappingJson, result);
    }

    /**
     * standalone_form 默认禁止 lc-relate-form-list；仅设计说明明示关联子表/子模块 Tab 时允许。
     * master_detail / portal 不受此限。
     */
    private void validateWriteStandaloneFormRelateOptional(JSONObject mappingJson, SysLcPageSource source,
            ValidationResult result) {
        String pageType = normalizeWritePageType(mappingJson.getString("pageType"));
        if (!"standalone_form".equals(pageType)) {
            return;
        }
        if (!containsWriteComponent(mappingJson, "lc-relate-form-list")) {
            return;
        }
        if (standaloneFormExplicitlyRequestsRelate(source)) {
            return;
        }
        result.addError(ValidationIssue.of(
                "UNEXPECTED_RELATE_FORM_LIST",
                "components",
                "standalone_form 默认不规划 lc-relate-form-list（普通详情只需 lc-form）",
                "从 components 删除 lc-relate-form-list 及「关联模块页签」类分区；"
                        + "仅当设计说明原文明确写出关联子表/子模块页签/模块导航/lc-relate-form-list 时才保留。"
                        + "禁止因泛化「关联模块/子模块」用词或主表有关联字段而挂载。"
                        + "关联子表 Tab 默认留给 master_detail/工作台"));
    }

    /**
     * 设计说明是否明示要在独立详情上挂关联子表 Tab。
     * <p>关键字刻意收紧：禁止因「关联模块 / 子模块 / 明细」等泛化用词放行，
     * 避免模型自行发明「关联模块页签」分区后误过校验。
     */
    static boolean standaloneFormExplicitlyRequestsRelate(SysLcPageSource source) {
        if (source == null || StringUtils.isEmpty(source.getPageDescription())) {
            return false;
        }
        String desc = source.getPageDescription();
        String[] keywords = {
                "lc-relate-form-list",
                "relate-form-list",
                "关联子表",
                "关联明细",
                "子模块 Tab",
                "子模块页签",
                "子表页签",
                "关联页签",
                "子表 Tab",
                "关联 Tab",
                "模块导航",
                "下方用页签展示关联",
                "表单下方展示关联子"
        };
        for (String keyword : keywords) {
            if (desc.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private void rejectStandaloneFormWorkbenchHeaderBlocks(JSONObject mappingJson, ValidationResult result) {
        JSONArray nativeBlocks = safeGetMappingArray(mappingJson, "nativeBlocks");
        if (nativeBlocks == null || nativeBlocks.isEmpty()) {
            return;
        }
        for (int i = 0; i < nativeBlocks.size(); i++) {
            JSONObject item = safeGetMappingObject(nativeBlocks, i);
            if (item == null) {
                continue;
            }
            String slot = firstNonBlank(item.getString("slot"), item.getString("blockId"),
                    item.getString("id"));
            String serviceCode = item.getString("serviceCode");
            String label = firstNonBlank(item.getString("label"), item.getString("role"),
                    item.getString("title"));
            if (!isWorkbenchHeaderNativeBlock(slot, serviceCode, label)) {
                continue;
            }
            result.addError(ValidationIssue.of(
                    "INVALID_NATIVE_BLOCK",
                    "nativeBlocks[" + i + "]",
                    "standalone_form 禁止只读信息栏/摘要 nativeBlock（工作台详情壳）",
                    "删除该 header/info nativeBlock；主表字段由 lc-form 承载"));
        }
    }

    private static boolean isWorkbenchHeaderNativeBlock(String slot, String serviceCode, String label) {
        String merged = ((slot == null ? "" : slot) + " "
                + (serviceCode == null ? "" : serviceCode) + " "
                + (label == null ? "" : label)).toLowerCase(java.util.Locale.ROOT);
        return merged.contains("header")
                || merged.contains("info_bar")
                || merged.contains("infobar")
                || merged.contains("summary")
                || (label != null && (label.contains("信息栏") || label.contains("摘要") || label.contains("只读")));
    }

    private static boolean containsWriteComponent(JSONObject mappingJson, String componentName) {
        JSONArray components = mappingJson == null ? null : mappingJson.getJSONArray("components");
        if (components == null || StringUtils.isEmpty(componentName)) {
            return false;
        }
        for (int i = 0; i < components.size(); i++) {
            Object raw = components.get(i);
            if (!(raw instanceof JSONObject item)) {
                continue;
            }
            String component = item.getString("component");
            if (componentName.equalsIgnoreCase(component)) {
                return true;
            }
        }
        return false;
    }

    private void rejectExternalTreeSlots(JSONArray array, String fieldName, ValidationResult result) {
        if (array == null || array.isEmpty()) {
            return;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = safeGetMappingObject(array, i);
            if (item == null) {
                continue;
            }
            String slot = firstNonBlank(item.getString("slot"), item.getString("blockId"),
                    item.getString("id"));
            String label = firstNonBlank(item.getString("label"), item.getString("role"),
                    item.getString("title"), item.getString("description"));
            if (!isExternalTreeSidebarSlot(slot, label)) {
                continue;
            }
            result.addError(ValidationIssue.of(
                    "INVALID_LAYOUT_ZONE",
                    fieldName + "[" + i + "]",
                    "classic_list 左树由 lc-list show-tree 承载，禁止规划外置侧栏区（slot/label≈left_tree/left_nav）",
                    "从 " + fieldName + " 删除该侧栏项；在 components 的 lc-list 上规划 show-tree/tree-* props"));
        }
    }

    private static boolean isExternalTreeSidebarSlot(String slot, String label) {
        String normalizedSlot = StringUtils.isEmpty(slot)
                ? ""
                : slot.toLowerCase(java.util.Locale.ROOT).replace('-', '_');
        if (StringUtils.isNotEmpty(normalizedSlot)
                && (normalizedSlot.contains("left_tree")
                || normalizedSlot.contains("left_nav")
                || normalizedSlot.contains("side_tree")
                || normalizedSlot.contains("nav_tree")
                || normalizedSlot.contains("tree_aside")
                || normalizedSlot.contains("tree_panel"))) {
            return true;
        }
        if (StringUtils.isEmpty(label)) {
            return false;
        }
        String l = label.trim();
        return l.contains("左树") || l.contains("左侧树") || l.contains("侧栏树")
                || l.contains("左侧导航") || l.contains("导航树");
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (StringUtils.isNotEmpty(v)) {
                return v;
            }
        }
        return null;
    }

    private void validateWriteTableWhitelist(JSONObject mappingJson, SysLcPageSource source,
            AgentConvertReqVo vo, ValidationResult result) {
        Set<String> registered = pageFieldHelper.loadRegisteredTableNames(source, vo);
        if (registered == null || registered.isEmpty()) {
            return;
        }
        String hint = buildTableHint(registered);
        collectWriteTableIssue(mappingJson.getString("tableName"), "tableName", registered, hint, result);

        JSONArray components = safeGetMappingArray(mappingJson, "components");
        if (components != null) {
            for (int i = 0; i < components.size(); i++) {
                JSONObject item = safeGetMappingObject(components, i);
                if (item != null) {
                    collectWriteTableIssue(item.getString("tableName"),
                            "components[" + i + "].tableName", registered, hint, result);
                }
            }
        }

        JSONArray subTables = safeGetMappingArray(mappingJson, "subTables");
        if (subTables != null) {
            for (int i = 0; i < subTables.size(); i++) {
                JSONObject item = safeGetMappingObject(subTables, i);
                if (item != null) {
                    collectWriteTableIssue(item.getString("tableName"),
                            "subTables[" + i + "].tableName", registered, hint, result);
                }
            }
        }

        JSONArray nativeBlocks = safeGetMappingArray(mappingJson, "nativeBlocks");
        if (nativeBlocks != null) {
            for (int i = 0; i < nativeBlocks.size(); i++) {
                JSONObject item = safeGetMappingObject(nativeBlocks, i);
                if (item != null) {
                    collectWriteTableIssue(item.getString("tableName"),
                            "nativeBlocks[" + i + "].tableName", registered, hint, result);
                }
            }
        }

        JSONArray fieldMappings = safeGetMappingArray(mappingJson, "fieldMappings");
        if (fieldMappings != null) {
            for (int i = 0; i < fieldMappings.size(); i++) {
                JSONObject item = safeGetMappingObject(fieldMappings, i);
                if (item != null) {
                    collectWriteTableIssue(item.getString("table"),
                            "fieldMappings[" + i + "].table", registered, hint, result);
                }
            }
        }
    }

    private void validateWriteForeignColumns(JSONObject mappingJson, SysLcPageSource source,
            AgentConvertReqVo vo, ValidationResult result) {
        JSONArray subTables = safeGetMappingArray(mappingJson, "subTables");
        if (subTables == null || subTables.isEmpty()) {
            return;
        }
        for (int i = 0; i < subTables.size(); i++) {
            JSONObject item = safeGetMappingObject(subTables, i);
            if (item == null) {
                continue;
            }
            String parentKey = item.getString("parentKey");
            if (StringUtils.isEmpty(parentKey)) {
                continue;
            }
            String tableName = item.getString("tableName");
            if (StringUtils.isEmpty(tableName)) {
                tableName = mappingJson.getString("tableName");
            }
            if (StringUtils.isEmpty(tableName) || PLACEHOLDER_TABLE_NAME.equals(tableName)) {
                continue;
            }
            Set<String> columns = pageFieldHelper.loadTableColumnsByName(tableName);
            if (columns == null || columns.isEmpty()) {
                // 无列元数据时不硬拦，避免误杀
                continue;
            }
            if (!isPhysicalWhitelisted(parentKey, columns)) {
                String path = "subTables[" + i + "].parentKey";
                result.addError(ValidationIssue.of(
                        "COLUMN_NOT_IN_WHITELIST",
                        path,
                        "列必须属于表 " + tableName + " 的字段白名单；当前=" + parentKey
                                + "；候选=" + formatColumnHint(columns, TABLE_HINT_LIMIT),
                        "只修改 mapping_json 中相关字段，不要重写其它部分"));
            }
        }
    }

    private void collectWriteTableIssue(String tableName, String path, Set<String> registered,
            String hint, ValidationResult result) {
        if (StringUtils.isEmpty(tableName) || PLACEHOLDER_TABLE_NAME.equals(tableName)) {
            return;
        }
        if (!registered.contains(tableName)) {
            result.addError(ValidationIssue.of(
                    "TABLE_NOT_IN_WHITELIST",
                    path,
                    "必须来自 tableWhitelist；当前=" + tableName + "；相近候选：" + hint,
                    "只修改 mapping_json 中相关字段，不要重写其它部分"));
        }
    }

    private String buildTableHint(Set<String> registered) {
        List<String> allowed = new ArrayList<>();
        for (String name : registered) {
            allowed.add(name);
            if (allowed.size() >= TABLE_HINT_LIMIT) {
                break;
            }
        }
        return String.join(", ", allowed);
    }

    private String formatColumnHint(Set<String> columns, int limit) {
        List<String> sorted = new ArrayList<>(columns);
        Collections.sort(sorted);
        int end = Math.min(sorted.size(), limit);
        String joined = String.join(", ", sorted.subList(0, end));
        if (sorted.size() > end) {
            return joined + " …";
        }
        return joined;
    }
}
