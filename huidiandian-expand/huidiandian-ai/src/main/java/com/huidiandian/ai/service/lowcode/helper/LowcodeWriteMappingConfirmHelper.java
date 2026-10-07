package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写：分区表映射 / SQL 字段映射确认载荷构建与回写。
 *
 * @author huidiandian
 */
@Component
public class LowcodeWriteMappingConfirmHelper {

    private static final Set<String> TABLE_REQUIRED_COMPONENTS = new HashSet<>(Arrays.asList(
            "lc-list", "lc-form", "lc-relate-form-list", "lc-stats", "lc-chart",
            "lc-calendar", "lc-gantt", "lc-x6-designer"));

    /** 数据走自定义服务、不强制绑单表的组件 */
    private static final Set<String> SERVICE_BACKED_COMPONENTS = new HashSet<>(Arrays.asList(
            "lc-stats", "lc-chart"));

    private static final Pattern FIELD_MAPPINGS_PATTERN = Pattern.compile(
            "<field_mappings>([\\s\\S]*?)</field_mappings>", Pattern.CASE_INSENSITIVE);

    private static final Pattern AS_ALIAS_PATTERN = Pattern.compile(
            "\\bAS\\s+([a-zA-Z_][a-zA-Z0-9_]*)", Pattern.CASE_INSENSITIVE);

    private static final Pattern SERVICE_BLOCK_PATTERN = Pattern.compile(
            "--\\s*service:\\s*(\\S+)\\s*([\\s\\S]*?)(?=--\\s*service:|$)", Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    /**
     * 基于白名单校验并补齐 zoneTableMappings，回写到 W1 文本。
     *
     * @return [0]=更新后的 W1 全文，[1]=确认载荷 JSONObject
     */
    public Object[] enrichAndBuildZoneConfirm(String w1Result, SysLcPageSource source, AgentConvertReqVo vo) {
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return new Object[] { w1Result, null };
        }
        Set<String> registered = pageFieldHelper.loadRegisteredTableNames(source, vo);
        List<String> candidateList = new ArrayList<>(registered);
        candidateList.sort(String::compareTo);

        JSONArray zones = new JSONArray();
        enrichComponentZones(mapping.getJSONArray("components"), mapping.getJSONArray("services"),
                registered, candidateList, zones);
        enrichNativeZones(mapping.getJSONArray("nativeBlocks"), registered, candidateList, zones);

        mapping.put("zoneTableMappings", zones);
        String updated = analysisValidator.replaceMappingJson(w1Result, mapping);

        JSONObject payload = new JSONObject();
        payload.put("stage", "zone_mapping");
        payload.put("zones", zones);
        payload.put("allowedTables", candidateList);
        payload.put("hasUnresolved", hasUnresolvedZones(zones));
        return new Object[] { updated, payload };
    }

    /**
     * 从 W2 输出提取/校验字段映射确认载荷。
     */
    public JSONObject buildSqlFieldConfirm(String sqlResult, String w1Result, SysLcPageSource source,
            AgentConvertReqVo vo) {
        JSONArray mappings = extractFieldMappings(sqlResult);
        if (mappings == null || mappings.isEmpty()) {
            mappings = inferFieldMappingsFromSql(sqlResult);
        }
        Set<String> selectedTables = extractSelectedTables(w1Result);
        Set<String> whitelist = new LinkedHashSet<>();
        Set<String> pageWhitelist = pageFieldHelper.resolveWhitelist(source, vo, null);
        if (pageWhitelist != null) {
            whitelist.addAll(pageWhitelist);
        }
        // 分区确认后的表列必须并入，避免只按页面主模型白名单误杀分区表字段
        for (String tableName : selectedTables) {
            Set<String> tableCols = pageFieldHelper.loadTableColumnsByName(tableName);
            if (tableCols != null) {
                whitelist.addAll(tableCols);
            }
        }
        JSONArray allowedColumns = pageFieldHelper.listColumnOptionsByTableNames(selectedTables);
        if (allowedColumns.isEmpty() && !whitelist.isEmpty()) {
            for (String col : whitelist) {
                if (StringUtils.isEmpty(col)) {
                    continue;
                }
                JSONObject opt = new JSONObject();
                opt.put("value", col);
                opt.put("label", col);
                opt.put("columnName", col);
                allowedColumns.add(opt);
            }
        }
        // 校验集合与下拉选项同源，避免「下拉能选中却仍报不在白名单」
        for (int i = 0; i < allowedColumns.size(); i++) {
            JSONObject opt = allowedColumns.getJSONObject(i);
            if (opt == null) {
                continue;
            }
            if (StringUtils.isNotEmpty(opt.getString("columnName"))) {
                whitelist.add(opt.getString("columnName"));
            }
            if (StringUtils.isNotEmpty(opt.getString("value"))) {
                whitelist.add(opt.getString("value"));
            }
        }
        markMappedFlags(mappings, whitelist);

        JSONObject payload = new JSONObject();
        payload.put("stage", "sql_fields");
        payload.put("fieldMappings", mappings);
        payload.put("selectedTables", new ArrayList<>(selectedTables));
        payload.put("allowedColumns", allowedColumns);
        payload.put("hasUnresolved", hasUnresolvedFields(mappings));
        payload.put("sqlPreview", truncate(sqlResult, 4000));
        return payload;
    }

    /**
     * 将用户确认的分区表写回 W1 mapping_json。
     */
    public String applyZoneConfirm(String w1Result, AgentConfirmReqVo confirm) {
        if (confirm == null || confirm.getZones() == null || confirm.getZones().isEmpty()) {
            return w1Result;
        }
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return w1Result;
        }
        JSONArray zoneArr = mapping.getJSONArray("zoneTableMappings");
        if (zoneArr == null) {
            zoneArr = new JSONArray();
            mapping.put("zoneTableMappings", zoneArr);
        }
        for (AgentConfirmReqVo.ZoneTableMappingItem item : confirm.getZones()) {
            if (item == null || StringUtils.isEmpty(item.getSlot())) {
                continue;
            }
            String tableName = StringUtils.nvl(item.getTableName(), "");
            boolean optionalTable = Boolean.TRUE.equals(item.getOptionalTable());
            applyTableToArray(mapping.getJSONArray("components"), item.getSlot(), tableName, optionalTable);
            applyTableToArray(mapping.getJSONArray("nativeBlocks"), item.getSlot(), tableName, optionalTable);
            upsertZoneRow(zoneArr, item.getSlot(), tableName, item.getSource(), optionalTable);
        }
        return analysisValidator.replaceMappingJson(w1Result, mapping);
    }

    /**
     * 若用户提交了修正 SQL，优先使用；否则用确认后的 fieldMappings 回写 field_mappings 块。
     */
    public String applySqlConfirm(String sqlResult, AgentConfirmReqVo confirm) {
        if (confirm != null && StringUtils.isNotEmpty(confirm.getSqlResult())) {
            return confirm.getSqlResult();
        }
        if (confirm == null || confirm.getFieldMappings() == null || confirm.getFieldMappings().isEmpty()) {
            return sqlResult;
        }
        JSONArray mappings = new JSONArray();
        for (AgentConfirmReqVo.SqlFieldMappingItem item : confirm.getFieldMappings()) {
            if (item == null) {
                continue;
            }
            JSONObject row = new JSONObject();
            row.put("serviceCode", item.getServiceCode());
            row.put("alias", item.getAlias());
            row.put("physicalColumn", StringUtils.nvl(item.getPhysicalColumn(), ""));
            row.put("mapped", item.getMapped() == null
                    ? StringUtils.isNotEmpty(item.getPhysicalColumn())
                    : item.getMapped());
            row.put("warnReason", StringUtils.nvl(item.getWarnReason(), ""));
            mappings.add(row);
        }
        return replaceFieldMappings(sqlResult, mappings);
    }

    /**
     * 回写或追加 &lt;field_mappings&gt; 块。
     */
    public String replaceFieldMappings(String sqlResult, JSONArray mappings) {
        if (mappings == null) {
            return sqlResult;
        }
        String block = "<field_mappings>" + mappings.toJSONString() + "</field_mappings>";
        if (StringUtils.isEmpty(sqlResult)) {
            return block;
        }
        Matcher matcher = FIELD_MAPPINGS_PATTERN.matcher(sqlResult);
        if (matcher.find()) {
            return matcher.replaceFirst(Matcher.quoteReplacement(block));
        }
        return sqlResult.trim() + "\n" + block;
    }

    public JSONArray extractFieldMappings(String sqlResult) {
        if (StringUtils.isEmpty(sqlResult)) {
            return null;
        }
        Matcher matcher = FIELD_MAPPINGS_PATTERN.matcher(sqlResult);
        if (!matcher.find()) {
            return null;
        }
        try {
            return JSON.parseArray(matcher.group(1).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private void enrichComponentZones(JSONArray components, JSONArray services, Set<String> registered,
            List<String> candidates, JSONArray zones) {
        if (components == null) {
            return;
        }
        for (int i = 0; i < components.size(); i++) {
            JSONObject item = components.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String component = StringUtils.nvl(item.getString("component"), "");
            if (!TABLE_REQUIRED_COMPONENTS.contains(component)
                    && !("lc-todo-list".equals(component) && StringUtils.isNotEmpty(item.getString("tableName")))) {
                continue;
            }
            if ("lc-todo-list".equals(component) && StringUtils.isEmpty(item.getString("tableName"))) {
                continue;
            }
            fillServiceCodeFromServices(item, services);
            JSONObject zone = buildZoneRow(item, "component", component, registered, candidates);
            markOptionalIfServiceBacked(zone, item);
            // lc-stats / lc-chart 本身不绑单表；无表即放行
            if (SERVICE_BACKED_COMPONENTS.contains(component) && StringUtils.isEmpty(zone.getString("tableName"))
                    && !Boolean.TRUE.equals(zone.getBoolean("optionalTable"))) {
                zone.put("optionalTable", true);
                zone.put("tableResolved", true);
                zone.put("warnReason", "指标/图表由数据服务提供，无需绑定单表");
            }
            zones.add(zone);
            copyResolveFields(item, zone);
        }
    }

    private void enrichNativeZones(JSONArray nativeBlocks, Set<String> registered, List<String> candidates,
            JSONArray zones) {
        if (nativeBlocks == null) {
            return;
        }
        for (int i = 0; i < nativeBlocks.size(); i++) {
            JSONObject item = nativeBlocks.getJSONObject(i);
            if (item == null) {
                continue;
            }
            // native 有显式 tableName，或仅有 serviceCode 时纳入确认
            String tableName = item.getString("tableName");
            if (StringUtils.isEmpty(tableName) && StringUtils.isEmpty(item.getString("serviceCode"))) {
                continue;
            }
            JSONObject zone = buildZoneRow(item, "native", item.getString("nativeComponent"), registered, candidates);
            markOptionalIfServiceBacked(zone, item);
            zones.add(zone);
            copyResolveFields(item, zone);
        }
    }

    /**
     * 数据由自定义服务（api_*）提供时：无物理表也视为已解决，不阻断分区确认。
     * 适用于 lc-stats / lc-chart 等多表聚合指标，以及仅 serviceCode 的 native 块。
     */
    static void markOptionalIfServiceBacked(JSONObject zone, JSONObject item) {
        if (zone == null) {
            return;
        }
        String serviceCode = item != null ? item.getString("serviceCode") : null;
        if (StringUtils.isEmpty(serviceCode)) {
            serviceCode = zone.getString("serviceCode");
        }
        if (StringUtils.isEmpty(serviceCode)) {
            return;
        }
        zone.put("serviceCode", serviceCode);
        if (StringUtils.isNotEmpty(zone.getString("tableName"))) {
            return;
        }
        zone.put("optionalTable", true);
        zone.put("tableResolved", true);
        zone.put("warnReason", "由数据服务 " + serviceCode + " 提供，无需绑定单表");
    }

    /** 组件未写 serviceCode 时，按 slot 从 services[] 回填。 */
    static void fillServiceCodeFromServices(JSONObject item, JSONArray services) {
        if (item == null || StringUtils.isNotEmpty(item.getString("serviceCode")) || services == null) {
            return;
        }
        String slot = item.getString("slot");
        if (StringUtils.isEmpty(slot)) {
            return;
        }
        for (int i = 0; i < services.size(); i++) {
            JSONObject svc = services.getJSONObject(i);
            if (svc == null) {
                continue;
            }
            if (slot.equals(svc.getString("slot")) && StringUtils.isNotEmpty(svc.getString("serviceCode"))) {
                item.put("serviceCode", svc.getString("serviceCode"));
                return;
            }
        }
    }

    private JSONObject buildZoneRow(JSONObject item, String source, String component, Set<String> registered,
            List<String> candidates) {
        String slot = emptyToDefault(item.getString("slot"), "");
        String label = emptyToDefault(item.getString("label"), slot);
        String tableName = emptyToDefault(item.getString("tableName"), "").trim();
        boolean resolved = StringUtils.isNotEmpty(tableName) && (registered == null || registered.isEmpty()
                || registered.contains(tableName));
        String warnReason = "";
        if (StringUtils.isEmpty(tableName)) {
            resolved = false;
            warnReason = "未检测到符合需求的表结构，请先建模或从白名单选择表";
        } else if (registered != null && !registered.isEmpty() && !registered.contains(tableName)) {
            resolved = false;
            warnReason = "表名不在当前子系统白名单中：" + tableName;
            tableName = "";
            item.put("tableName", "");
        }
        // 关键字段缺失：若 LLM 已标 false，保留
        if (Boolean.FALSE.equals(item.getBoolean("tableResolved")) && StringUtils.isNotEmpty(item.getString("warnReason"))) {
            resolved = false;
            warnReason = item.getString("warnReason");
        }

        JSONObject zone = new JSONObject();
        zone.put("slot", slot);
        zone.put("label", label);
        zone.put("source", source);
        zone.put("component", component);
        zone.put("tableName", tableName);
        zone.put("tableResolved", resolved);
        zone.put("requiredFields", item.getJSONArray("requiredFields") != null
                ? item.getJSONArray("requiredFields") : new JSONArray());
        zone.put("candidates", candidates);
        zone.put("warnReason", resolved ? "" : warnReason);
        return zone;
    }

    private static String emptyToDefault(String value, String defaultValue) {
        return StringUtils.isEmpty(value) ? defaultValue : value;
    }

    private void copyResolveFields(JSONObject target, JSONObject zone) {
        target.put("tableName", zone.getString("tableName"));
        target.put("tableResolved", zone.getBoolean("tableResolved"));
        target.put("warnReason", zone.getString("warnReason"));
        target.put("candidates", zone.getJSONArray("candidates"));
        if (Boolean.TRUE.equals(zone.getBoolean("optionalTable"))) {
            target.put("optionalTable", true);
        }
        if (StringUtils.isNotEmpty(zone.getString("serviceCode"))) {
            target.put("serviceCode", zone.getString("serviceCode"));
        }
        if (target.getJSONArray("requiredFields") == null) {
            target.put("requiredFields", zone.getJSONArray("requiredFields"));
        }
    }

    private void applyTableToArray(JSONArray arr, String slot, String tableName, boolean optionalTable) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null || !slot.equals(item.getString("slot"))) {
                continue;
            }
            item.put("tableName", tableName);
            if (optionalTable && StringUtils.isEmpty(tableName)) {
                item.put("optionalTable", true);
                item.put("tableResolved", true);
                item.put("warnReason", "");
                continue;
            }
            // 用户手选即视为已解决（白名单下拉约束由前端保证）
            boolean resolved = StringUtils.isNotEmpty(tableName);
            item.put("optionalTable", false);
            item.put("tableResolved", resolved);
            item.put("warnReason", resolved ? "" : "未选择表结构");
        }
    }

    private void upsertZoneRow(JSONArray zoneArr, String slot, String tableName, String source,
            boolean optionalTable) {
        JSONObject found = null;
        for (int i = 0; i < zoneArr.size(); i++) {
            JSONObject row = zoneArr.getJSONObject(i);
            if (row != null && slot.equals(row.getString("slot"))) {
                found = row;
                break;
            }
        }
        if (found == null) {
            found = new JSONObject();
            found.put("slot", slot);
            found.put("source", source);
            zoneArr.add(found);
        }
        found.put("tableName", tableName);
        if (optionalTable && StringUtils.isEmpty(tableName)) {
            found.put("optionalTable", true);
            found.put("tableResolved", true);
            found.put("warnReason", "");
            return;
        }
        found.put("optionalTable", false);
        boolean resolved = StringUtils.isNotEmpty(tableName);
        found.put("tableResolved", resolved);
        found.put("warnReason", resolved ? "" : "未选择表结构");
    }

    private boolean hasUnresolvedZones(JSONArray zones) {
        if (zones == null) {
            return false;
        }
        for (int i = 0; i < zones.size(); i++) {
            JSONObject z = zones.getJSONObject(i);
            if (z == null) {
                continue;
            }
            if (Boolean.TRUE.equals(z.getBoolean("optionalTable"))) {
                continue;
            }
            if (!Boolean.TRUE.equals(z.getBoolean("tableResolved"))) {
                return true;
            }
        }
        return false;
    }

    private boolean hasUnresolvedFields(JSONArray mappings) {
        if (mappings == null) {
            return false;
        }
        for (int i = 0; i < mappings.size(); i++) {
            JSONObject m = mappings.getJSONObject(i);
            if (m != null && Boolean.FALSE.equals(m.getBoolean("mapped"))) {
                return true;
            }
        }
        return false;
    }

    private void markMappedFlags(JSONArray mappings, Set<String> whitelist) {
        if (mappings == null) {
            return;
        }
        Set<String> effective = pageFieldHelper.ensureCoreSystemColumns(whitelist);
        for (int i = 0; i < mappings.size(); i++) {
            JSONObject m = mappings.getJSONObject(i);
            if (m == null) {
                continue;
            }
            String col = StringUtils.nvl(m.getString("physicalColumn"), "");
            String expr = StringUtils.nvl(m.getString("expr"), "");
            String simple = normalizePhysicalColumnName(col);
            if (StringUtils.isEmpty(simple)) {
                if (isAggregateExpr(expr)) {
                    m.put("mapped", true);
                    m.put("warnReason", "");
                } else {
                    m.put("mapped", false);
                    if (StringUtils.isEmpty(m.getString("warnReason"))) {
                        m.put("warnReason", "请选择物理列");
                    }
                }
                continue;
            }
            // LLM 常把整段 CASE/SUM 塞进 physicalColumn
            if (looksLikeSqlExpr(simple)) {
                boolean ok = resolveExprPhysicalMapped(col, expr, effective);
                m.put("mapped", ok);
                m.put("warnReason", ok ? "" : buildNotInWhitelistReason(col));
                continue;
            }
            boolean ok = isColumnWhitelisted(simple, effective) || isAggregatePlaceholder(simple);
            m.put("mapped", ok);
            m.put("warnReason", ok ? "" : buildNotInWhitelistReason(col));
        }
    }

    private static String buildNotInWhitelistReason(String col) {
        return "物理列不在白名单：" + col
                + "（白名单来自低代码模型字段 sys_lc_model_column，不是直接读库表；请在建模中同步该列）";
    }

    /**
     * 去掉表别名/反引号；不做语义解析。
     */
    static String normalizePhysicalColumnName(String col) {
        if (StringUtils.isEmpty(col)) {
            return "";
        }
        String simple = col.contains(".") ? col.substring(col.lastIndexOf('.') + 1) : col;
        return simple.replace("`", "").trim();
    }

    static boolean looksLikeSqlExpr(String simple) {
        if (StringUtils.isEmpty(simple)) {
            return false;
        }
        String lower = simple.toLowerCase(Locale.ROOT);
        return simple.indexOf('(') >= 0 || lower.contains(" case ") || lower.startsWith("case ")
                || lower.contains(" when ") || simple.indexOf(' ') >= 0;
    }

    private boolean resolveExprPhysicalMapped(String col, String expr, Set<String> effective) {
        String text = (col + " " + expr).trim();
        if (isAggregateExpr(text)) {
            Set<String> refs = extractColumnRefs(text);
            if (refs.isEmpty()) {
                return true;
            }
            for (String ref : refs) {
                if (isColumnWhitelisted(ref, effective)) {
                    return true;
                }
            }
            return false;
        }
        Set<String> refs = extractColumnRefs(text);
        for (String ref : refs) {
            if (isColumnWhitelisted(ref, effective)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从表达式中提取可能的物理列名（别名.列 / 裸列）。
     */
    static Set<String> extractColumnRefs(String text) {
        Set<String> refs = new LinkedHashSet<>();
        if (StringUtils.isEmpty(text)) {
            return refs;
        }
        Matcher m = Pattern.compile("\\b(?:[a-zA-Z_][a-zA-Z0-9_]*\\.)?([a-zA-Z_][a-zA-Z0-9_]*)\\b")
                .matcher(text);
        Set<String> skip = Set.of("case", "when", "then", "else", "end", "sum", "count", "avg",
                "max", "min", "as", "and", "or", "not", "null", "true", "false", "select", "from",
                "where", "group", "order", "by", "left", "join", "on", "is");
        while (m.find()) {
            String name = m.group(1);
            if (name == null || skip.contains(name.toLowerCase(Locale.ROOT))) {
                continue;
            }
            refs.add(name);
        }
        return refs;
    }

    private boolean isColumnWhitelisted(String simple, Set<String> effective) {
        if (containsIgnoreCase(effective, simple)) {
            return true;
        }
        String camel = LowcodeVueTextUtil.toCamelCase(simple);
        if (StringUtils.isNotEmpty(camel) && containsIgnoreCase(effective, camel)) {
            return true;
        }
        String snake = LowcodeVueTextUtil.toSnakeCase(simple);
        return StringUtils.isNotEmpty(snake) && containsIgnoreCase(effective, snake);
    }

    private boolean isAggregatePlaceholder(String simple) {
        String s = simple.toLowerCase(Locale.ROOT);
        return "count".equals(s) || "*".equals(s);
    }

    private boolean isAggregateExpr(String expr) {
        if (StringUtils.isEmpty(expr)) {
            return false;
        }
        String s = expr.toLowerCase(Locale.ROOT);
        return s.contains("count(") || s.contains("sum(") || s.contains("avg(")
                || s.contains("max(") || s.contains("min(");
    }

    private boolean containsIgnoreCase(Set<String> set, String value) {
        for (String s : set) {
            if (s != null && s.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private JSONArray inferFieldMappingsFromSql(String sqlResult) {
        JSONArray result = new JSONArray();
        if (StringUtils.isEmpty(sqlResult)) {
            return result;
        }
        Matcher blockMatcher = SERVICE_BLOCK_PATTERN.matcher(sqlResult);
        while (blockMatcher.find()) {
            String code = blockMatcher.group(1);
            String body = blockMatcher.group(2);
            Matcher aliasMatcher = AS_ALIAS_PATTERN.matcher(body);
            Set<String> seen = new LinkedHashSet<>();
            while (aliasMatcher.find()) {
                String alias = aliasMatcher.group(1);
                if (!seen.add(alias)) {
                    continue;
                }
                JSONObject row = new JSONObject();
                row.put("serviceCode", code);
                row.put("alias", alias);
                row.put("physicalColumn", "");
                row.put("expr", "");
                row.put("mapped", false);
                row.put("warnReason", "请选择物理列");
                result.add(row);
            }
        }
        return result;
    }

    private Set<String> extractSelectedTables(String w1Result) {
        Set<String> tables = new LinkedHashSet<>();
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return tables;
        }
        String rootTable = mapping.getString("tableName");
        if (StringUtils.isNotEmpty(rootTable)) {
            tables.add(rootTable.trim());
        }
        collectTableNames(mapping.getJSONArray("zoneTableMappings"), tables);
        collectTableNames(mapping.getJSONArray("components"), tables);
        collectTableNames(mapping.getJSONArray("nativeBlocks"), tables);
        collectTableNames(mapping.getJSONArray("services"), tables);
        return tables;
    }

    private void collectTableNames(JSONArray arr, Set<String> tables) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String tableName = item.getString("tableName");
            if (StringUtils.isNotEmpty(tableName)) {
                tables.add(tableName.trim());
            }
        }
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
