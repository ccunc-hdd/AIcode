package com.huidiandian.ai.service.lowcode.helper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 当 LLM 未输出有效 {@code mapping_json} 时，基于页面源码与模型元数据程序化构建兜底 JSON。
 * <p>
 * 不依赖 {@link LowcodePageFieldHelper}，避免与 {@link LowcodeAnalysisValidator} 形成 Spring 循环引用。
 */
@Component
public class LowcodeMappingJsonBuilder {

    private static final Logger log = LoggerFactory.getLogger(LowcodeMappingJsonBuilder.class);

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile(
            "<el-table-column[^>]+prop=\"([^\"]+)\"");

    private static final Pattern VMODEL_CATEGORY_NEAR = Pattern.compile(
            "v-model=\"((?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+))\"[\\s\\S]{0,500}?data-lc-category-type=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CATEGORY_VMODEL_NEAR = Pattern.compile(
            "data-lc-category-type=\"([^\"]+)\"[\\s\\S]{0,500}?v-model=\"((?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+))\"",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DIRECT_CATEGORY_TYPE = Pattern.compile("data-lc-category-type=\"([^\"]+)\"");

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    /**
     * 从页面 source 与 Vue 源码构建可通过校验的 mapping_json。
     *
     * @return 构建成功返回 JSONObject，缺少必要上下文时返回 null
     */
    public JSONObject buildFromPage(SysLcPageSource source, String vueSource) {
        if (source == null) {
            return null;
        }
        String safeVue = vueSource != null ? vueSource : "";
        String pageType = pageContextHelper.resolvePageTypeCode(source, safeVue);
        if (StringUtils.isEmpty(pageType)) {
            return null;
        }
        int tabCount = LowcodeTabContextHelper.countTabPanes(safeVue);
        String mainTable = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : LowcodeVueTextUtil.extractPrimaryTableName(safeVue);
        if (StringUtils.isEmpty(mainTable)) {
            mainTable = "lc_xxx";
        }

        JSONObject root = new JSONObject();
        root.put("pageType", pageType);
        root.put("tableName", mainTable);
        root.put("tabCount", tabCount);
        root.put("listAliasMappings", buildListAliasMappings(mainTable, safeVue));
        root.put("refreshPlan", buildDefaultRefreshPlan());
        root.put("services", new JSONArray());
        root.put("fieldMappings", buildFieldMappings(mainTable, safeVue));
        root.put("categoryTypes", buildCategoryTypes(mainTable, safeVue));

        log.info("已程序化生成 mapping_json 兜底：pageType={}, tabCount={}, listProps={}, fieldMappings={}, categoryTypes={}",
                pageType, tabCount,
                root.getJSONArray("listAliasMappings").size(),
                root.getJSONArray("fieldMappings").size(),
                root.getJSONArray("categoryTypes").size());
        return root;
    }

    private JSONArray buildFieldMappings(String mainTable, String vueSource) {
        JSONArray array = new JSONArray();
        for (String path : LowcodeFieldMappingScanUtil.collectFieldMappingPaths(vueSource)) {
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            JSONObject item = new JSONObject();
            item.put("path", path);
            item.put("physical", field);
            item.put("table", mainTable);
            if (LowcodeFieldMappingScanUtil.isUiOnlyMappingPath(path)) {
                item.put("uiOnly", true);
                item.put("ok", true);
            }
            array.add(item);
        }
        return array;
    }

    private JSONArray buildListAliasMappings(String mainTable, String vueSource) {
        JSONArray array = new JSONArray();
        Set<String> listProps = extractListTableProps(vueSource);
        String serviceCode = "api_get_list_" + mainTable.replace("lc_", "");
        for (String prop : listProps) {
            JSONObject item = new JSONObject();
            item.put("serviceCode", serviceCode);
            item.put("prop", prop);
            item.put("selectAlias", prop);
            item.put("physical", prop);
            array.add(item);
        }
        return array;
    }

    /**
     * 与 {@link LowcodeAnalysisValidator} 校验逻辑一致的主列表 prop 提取，避免循环依赖 pageFieldHelper。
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

    private JSONArray buildDefaultRefreshPlan() {
        JSONArray plan = new JSONArray();
        plan.add(refreshEntry("dialog_close", "getList"));
        plan.add(refreshEntry("delete_success", "getList"));
        JSONArray methods = new JSONArray();
        methods.add("getList");
        methods.add("getDetail");
        JSONObject formSave = new JSONObject();
        formSave.put("trigger", "form_save_success");
        formSave.put("methods", methods);
        plan.add(formSave);
        return plan;
    }

    private JSONObject refreshEntry(String trigger, String method) {
        JSONObject entry = new JSONObject();
        entry.put("trigger", trigger);
        JSONArray methods = new JSONArray();
        methods.add(method);
        entry.put("methods", methods);
        return entry;
    }

    private JSONArray buildCategoryTypes(String mainTable, String vueSource) {
        JSONArray array = new JSONArray();
        if (StringUtils.isEmpty(vueSource)) {
            return array;
        }
        Map<String, String> controls = new LinkedHashMap<>();
        Matcher nearMatcher = VMODEL_CATEGORY_NEAR.matcher(vueSource);
        while (nearMatcher.find()) {
            controls.put(nearMatcher.group(1), nearMatcher.group(3));
        }
        Matcher reverseMatcher = CATEGORY_VMODEL_NEAR.matcher(vueSource);
        while (reverseMatcher.find()) {
            controls.putIfAbsent(reverseMatcher.group(2), reverseMatcher.group(1));
        }
        Set<String> usedTypes = new LinkedHashSet<>();
        for (Map.Entry<String, String> entry : controls.entrySet()) {
            String control = entry.getKey();
            String field = control.substring(control.indexOf('.') + 1);
            String categoryType = resolveCategoryType(mainTable, field, entry.getValue());
            if (StringUtils.isEmpty(categoryType) || !usedTypes.add(categoryType)) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("control", control);
            item.put("categoryType", categoryType);
            array.add(item);
        }
        if (array.isEmpty()) {
            Matcher directMatcher = DIRECT_CATEGORY_TYPE.matcher(vueSource);
            while (directMatcher.find()) {
                String raw = directMatcher.group(1);
                String categoryType = resolveCategoryType(mainTable, null, raw);
                if (StringUtils.isEmpty(categoryType) || !categoryType.matches("lc_[a-z0-9_]+_[a-z0-9_]+")
                        || !usedTypes.add(categoryType)) {
                    continue;
                }
                JSONObject item = new JSONObject();
                item.put("control", "form." + categoryType.substring(categoryType.lastIndexOf('_') + 1));
                item.put("categoryType", categoryType);
                array.add(item);
            }
        }
        return array;
    }

    private String resolveCategoryType(String tableName, String fieldName, String dataLcCategoryType) {
        if (StringUtils.isNotEmpty(dataLcCategoryType) && dataLcCategoryType.matches("lc_[a-z0-9_]+_[a-z0-9_]+")) {
            return dataLcCategoryType;
        }
        if (StringUtils.isNotEmpty(tableName) && StringUtils.isNotEmpty(fieldName)) {
            return tableName + "_" + fieldName;
        }
        return dataLcCategoryType;
    }
}
