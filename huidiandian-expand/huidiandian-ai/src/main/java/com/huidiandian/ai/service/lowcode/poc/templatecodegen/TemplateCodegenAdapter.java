package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.common.utils.StringUtils;

/**
 * 从 W1 {@link MappingPlan} + PoC overlay 推断规格。
 * <p>
 * kind 由 mapping 可证明结构与 overlay 是否含 {@code queryFields} 推断；
 * overlay 补充 W1 缺少的查询列 / 指标中文标签，不写回生产序列化。
 */
public final class TemplateCodegenAdapter {

    static final String FALLBACK_PAGE_CLASS = "poc-generated-page";
    private static final Pattern SAFE_CSS_CLASS = Pattern.compile("^[A-Za-z_][A-Za-z0-9_-]*$");

    private TemplateCodegenAdapter() {
    }

    /**
     * 严格资格判定：不合格时返回明确拒绝原因，不静默回退。
     */
    public static TemplateCodegenEligibility checkEligibility(MappingPlan plan, JSONObject overlay) {
        if (plan == null || plan.getMappingJson() == null) {
            return TemplateCodegenEligibility.ineligible("MappingPlan.mappingJson 不能为空");
        }
        JSONObject mapping = plan.getMappingJson();
        JSONObject safeOverlay = overlay != null ? overlay : new JSONObject();

        int listCount = countComponent(mapping, "lc-list");
        int statsCount = countComponent(mapping, "lc-stats");
        if (listCount > 0 && statsCount > 0) {
            return TemplateCodegenEligibility.ineligible("PoC 不支持同一 mapping 同时含 lc-list 与 lc-stats");
        }
        if (listCount == 0 && statsCount == 0) {
            return TemplateCodegenEligibility.ineligible("mapping.components 中无 lc-list / lc-stats");
        }

        List<TemplateCodegenSpec.QueryCol> overlayQuery = parseOverlayQueryFields(safeOverlay);
        TemplatePageKind kind;
        if (statsCount > 0) {
            kind = TemplatePageKind.STATS_CARD;
        } else if (!overlayQuery.isEmpty()) {
            kind = TemplatePageKind.QUERY_LIST;
        } else {
            kind = TemplatePageKind.STANDARD_LIST;
        }

        try {
            if (kind == TemplatePageKind.STATS_CARD) {
                extractStatsBlocks(mapping, safeOverlay);
            } else {
                extractListBlocks(mapping, overlayQuery);
            }
        } catch (IllegalArgumentException ex) {
            return TemplateCodegenEligibility.ineligible(ex.getMessage());
        }
        return TemplateCodegenEligibility.eligible(kind);
    }

    /**
     * 主入口：自动推断 {@link TemplatePageKind}。不合格 mapping 抛异常。
     */
    public static TemplateCodegenSpec from(MappingPlan plan, JSONObject overlay) {
        TemplateCodegenEligibility eligibility = checkEligibility(plan, overlay);
        if (!eligibility.isEligible()) {
            throw new IllegalArgumentException(eligibility.getRejectionReason());
        }
        return buildSpec(plan, overlay);
    }

    private static TemplateCodegenSpec buildSpec(MappingPlan plan, JSONObject overlay) {
        JSONObject mapping = plan.getMappingJson();
        JSONObject safeOverlay = overlay != null ? overlay : new JSONObject();
        List<TemplateCodegenSpec.QueryCol> overlayQuery = parseOverlayQueryFields(safeOverlay);
        TemplatePageKind kind = checkEligibility(plan, overlay).getInferredKind();

        String pageRootClass = resolveSafePageRootClass(mapping, safeOverlay);
        if (kind == TemplatePageKind.STATS_CARD) {
            List<TemplateCodegenSpec.StatsBlock> stats = extractStatsBlocks(mapping, safeOverlay);
            return new TemplateCodegenSpec(kind, pageRootClass, List.of(), stats, false);
        }
        List<TemplateCodegenSpec.ListBlock> lists = extractListBlocks(mapping, overlayQuery);
        boolean queryMissing = overlayQuery.isEmpty();
        return new TemplateCodegenSpec(kind, pageRootClass, lists, List.of(), queryMissing);
    }

    static String resolveSafePageRootClass(JSONObject mapping, JSONObject overlay) {
        String candidate = firstNonBlank(overlay.getString("pageRootClass"), null);
        if (StringUtils.isEmpty(candidate)) {
            JSONObject visual = mapping.getJSONObject("visualStyle");
            if (visual != null) {
                candidate = visual.getString("pageRootClass");
            }
        }
        if (StringUtils.isNotEmpty(candidate) && SAFE_CSS_CLASS.matcher(candidate).matches()) {
            return candidate;
        }
        return FALLBACK_PAGE_CLASS;
    }

    private static List<TemplateCodegenSpec.ListBlock> extractListBlocks(JSONObject mapping,
            List<TemplateCodegenSpec.QueryCol> overlayQuery) {
        List<TemplateCodegenSpec.ListBlock> result = new ArrayList<>();
        JSONArray components = mapping.getJSONArray("components");
        if (components == null) {
            throw new IllegalArgumentException("缺少 components");
        }
        for (int i = 0; i < components.size(); i++) {
            JSONObject item = components.getJSONObject(i);
            if (item == null || !"lc-list".equals(item.getString("component"))) {
                continue;
            }
            String slot = requireSlot(item, "main");
            String tableName = firstNonBlank(item.getString("tableName"), mapping.getString("tableName"));
            if (StringUtils.isEmpty(tableName)) {
                throw new IllegalArgumentException("lc-list[" + slot + "] 缺少 tableName，拒绝生成");
            }
            result.add(new TemplateCodegenSpec.ListBlock(
                    slot,
                    firstNonBlank(item.getString("label"), "主列表区"),
                    tableName,
                    item.getString("formOpenType"),
                    Boolean.TRUE.equals(item.getBoolean("showTree")),
                    item.getString("treeTableName"),
                    item.getString("treeRelationField"),
                    item.getString("treeTitle"),
                    parseStringMap(item.getJSONObject("defaultQueryParams")),
                    overlayQuery));
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("未找到 lc-list 组件");
        }
        return result;
    }

    private static List<TemplateCodegenSpec.StatsBlock> extractStatsBlocks(JSONObject mapping,
            JSONObject overlay) {
        List<TemplateCodegenSpec.StatsBlock> result = new ArrayList<>();
        JSONArray components = mapping.getJSONArray("components");
        Map<String, JSONObject> serviceByCode = indexServices(mapping);
        Map<String, String> overlayLabels = parseStringMap(overlay.getJSONObject("valueLabels"));

        for (int i = 0; i < components.size(); i++) {
            JSONObject item = components.getJSONObject(i);
            if (item == null || !"lc-stats".equals(item.getString("component"))) {
                continue;
            }
            String slot = requireSlot(item, "stats");
            String serviceCode = resolveStatsServiceCode(item, slot, serviceByCode);
            JSONObject service = serviceByCode.get(serviceCode);
            if (service == null) {
                throw new IllegalArgumentException("lc-stats[" + slot + "] 的 serviceCode="
                        + serviceCode + " 未在 services[] 中找到");
            }
            Map<String, String> labelsMap = new LinkedHashMap<>();
            JSONArray keys = service.getJSONArray("valueKeys");
            if (keys == null || keys.isEmpty()) {
                throw new IllegalArgumentException("services[" + serviceCode + "] 缺少 valueKeys");
            }
            for (int k = 0; k < keys.size(); k++) {
                String key = keys.getString(k);
                if (StringUtils.isEmpty(key)) {
                    continue;
                }
                labelsMap.put(key, firstNonBlank(overlayLabels.get(key), key));
            }
            if (labelsMap.isEmpty()) {
                throw new IllegalArgumentException("services[" + serviceCode + "] valueKeys 无效");
            }
            result.add(new TemplateCodegenSpec.StatsBlock(
                    slot,
                    firstNonBlank(item.getString("label"), "统计指标"),
                    serviceCode,
                    labelsMap.size(),
                    labelsMap));
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("未找到可绑定的 lc-stats");
        }
        return result;
    }

    /**
     * 仅接受：组件显式 serviceCode，或 services[].slot 与组件 slot 精确匹配。禁止任取第一个服务。
     */
    private static String resolveStatsServiceCode(JSONObject component, String slot,
            Map<String, JSONObject> serviceByCode) {
        String explicit = component.getString("serviceCode");
        if (StringUtils.isNotEmpty(explicit)) {
            return explicit;
        }
        for (Map.Entry<String, JSONObject> entry : serviceByCode.entrySet()) {
            if (slot.equals(entry.getValue().getString("slot"))) {
                return entry.getKey();
            }
        }
        throw new IllegalArgumentException("lc-stats[" + slot
                + "] 缺少 serviceCode，且 services[] 无同 slot 映射，拒绝静默绑定");
    }

    private static Map<String, JSONObject> indexServices(JSONObject mapping) {
        Map<String, JSONObject> map = new LinkedHashMap<>();
        JSONArray services = mapping.getJSONArray("services");
        if (services == null) {
            return map;
        }
        for (int i = 0; i < services.size(); i++) {
            JSONObject item = services.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String code = item.getString("serviceCode");
            if (StringUtils.isNotEmpty(code)) {
                map.put(code, item);
            }
        }
        return map;
    }

    /**
     * 查询列仅来自 overlay.queryFields；禁止用 requiredFields 或其他字段猜测。
     */
    private static List<TemplateCodegenSpec.QueryCol> parseOverlayQueryFields(JSONObject overlay) {
        List<TemplateCodegenSpec.QueryCol> list = new ArrayList<>();
        JSONArray array = overlay.getJSONArray("queryFields");
        if (array == null) {
            return list;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String name = item.getString("columnName");
            if (StringUtils.isEmpty(name)) {
                continue;
            }
            String componentType = firstNonBlank(item.getString("componentType"),
                    item.getString("formType"), "input");
            list.add(new TemplateCodegenSpec.QueryCol(
                    name,
                    firstNonBlank(item.getString("columnComment"), name),
                    componentType));
        }
        return list;
    }

    private static int countComponent(JSONObject mapping, String component) {
        JSONArray components = mapping.getJSONArray("components");
        if (components == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < components.size(); i++) {
            JSONObject item = components.getJSONObject(i);
            if (item != null && component.equals(item.getString("component"))) {
                n++;
            }
        }
        return n;
    }

    private static String requireSlot(JSONObject item, String defaultSlot) {
        String slot = firstNonBlank(item.getString("slot"), defaultSlot);
        if (!SAFE_CSS_CLASS.matcher(slot).matches()) {
            throw new IllegalArgumentException("非法 slot: " + slot);
        }
        return slot;
    }

    private static Map<String, String> parseStringMap(JSONObject obj) {
        Map<String, String> map = new LinkedHashMap<>();
        if (obj == null) {
            return map;
        }
        for (String key : obj.keySet()) {
            Object val = obj.get(key);
            if (val != null) {
                map.put(key, String.valueOf(val));
            }
        }
        return map;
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
}
