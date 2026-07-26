package com.huidiandian.ai.service.lowcode.convert;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.convert.BindableNode;
import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingScanUtil;
import com.huidiandian.ai.service.lowcode.helper.LowcodeModelTableRegistry;
import com.huidiandian.ai.service.lowcode.helper.LowcodeUnpackMetadataHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 扫描 vueSource 产出可绑定节点（启发式，P0 不要求 LLM）。
 */
@Service
public class BindableNodeScanService {

    private static final Set<String> SYSTEM_TABLES = Set.of(
            "sys_dept", "sys_user", "sys_category_tree");

    private static final Pattern REF_DECL = Pattern.compile(
            "(?:const|let)\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*ref\\s*\\(\\s*(\\[[\\s\\S]*?\\]|\\{[\\s\\S]*?\\})\\s*\\)",
            Pattern.MULTILINE);
    /** 分组注释: // --- 中文描述 --- */
    private static final Pattern GROUP_ANNOTATION = Pattern.compile(
            "//\\s*---\\s*(.+?)\\s*---");
    private static final Pattern TABLE_DATA = Pattern.compile(
            ":data=\"([a-zA-Z_$][\\w$]*)\"|<el-table[^>]+:data=\"([a-zA-Z_$][\\w$]*)\"");
    private static final Pattern VFOR_LIST = Pattern.compile(
            "v-for=\"[^\"]*\\s+in\\s+([a-zA-Z_$][\\w$]*)\"");
    private static final Pattern ECHARTS = Pattern.compile(
            "(echarts|lc-chart|v-chart|chartRef|Chart)", Pattern.CASE_INSENSITIVE);
    private static final Pattern STATS_KEYWORD = Pattern.compile(
            "(stats|metric|count|total|overview|stageCounts|角标|统计)", Pattern.CASE_INSENSITIVE);
    private static final Pattern OPTION_ARRAY = Pattern.compile(
            "(?:const|let)\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*ref\\s*\\(\\s*\\[[\\s\\S]*?label[\\s\\S]*?\\]\\s*\\)",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    @Autowired
    private LowcodeUnpackMetadataHelper unpackMetadataHelper;

    @Autowired
    private ISysLcModelService modelService;

    public List<BindableNode> scan(String vueSource, SysLcPageSource source, AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(vueSource)) {
            return Collections.emptyList();
        }
        String mainTable = resolveMainTable(source, vueSource);
        Set<String> registeredTables = modelTableRegistry.loadRegisteredTableNames(source, vo);
        Map<String, Set<String>> columnCache = new LinkedHashMap<>();
        Map<String, RefInfo> refs = collectRefs(vueSource);
        Set<String> tableBoundVars = collectTableBoundVars(vueSource);
        Set<String> formBoundVars = collectFormBoundVars(vueSource);
        Set<String> chartVars = collectChartVars(vueSource, refs.keySet());
        Set<String> optionVars = collectOptionVars(vueSource);
        Set<String> handled = new LinkedHashSet<>();
        List<BindableNode> nodes = new ArrayList<>();

        for (String var : tableBoundVars) {
            if (handled.add(var)) {
                nodes.add(buildListNode(var, refs.get(var), mainTable, registeredTables, vueSource, columnCache));
            }
        }
        for (String var : formBoundVars) {
            if (handled.add(var)) {
                nodes.add(buildFormNode(var, refs.get(var), mainTable, registeredTables, columnCache));
            }
        }
        for (String var : chartVars) {
            if (handled.add(var)) {
                nodes.add(buildChartNode(var, refs.get(var), mainTable, registeredTables, columnCache));
            }
        }
        for (String var : optionVars) {
            if (handled.add(var)) {
                nodes.add(buildOptionNode(var, refs.get(var)));
            }
        }
        for (Map.Entry<String, RefInfo> entry : refs.entrySet()) {
            String var = entry.getKey();
            if (handled.contains(var)) {
                continue;
            }
            RefInfo info = entry.getValue();
            if (info.isArray && STATS_KEYWORD.matcher(var).find()) {
                nodes.add(buildStatsNode(var, info, mainTable, registeredTables, columnCache));
                handled.add(var);
            } else if (!info.isArray && !isInsideFormOrTable(vueSource, var)) {
                nodes.add(buildDecorativeNode(var, info));
                handled.add(var);
            } else if (info.isArray && !isInsideFormOrTable(vueSource, var)) {
                nodes.add(buildListNode(var, info, mainTable, registeredTables, vueSource, columnCache));
                handled.add(var);
            }
        }
        if (vo != null && vo.isAllowNativeEnabled()) {
            for (BindableNode node : nodes) {
                if ("list".equals(node.getKind()) && node.getConfidence() != null && node.getConfidence() < 0.5) {
                    node.setKind("native");
                }
            }
        }
        // 从 vueSource 提取 ref 前的分组注释作为节点中文描述
        Map<String, String> refLabels = collectRefLabels(vueSource);
        for (BindableNode node : nodes) {
            String varName = node.getSourcePath();
            if (StringUtils.isNotEmpty(varName) && refLabels.containsKey(varName)) {
                node.setLabel(refLabels.get(varName));
            }
        }
        return nodes;
    }

    public List<ConvertFieldMapping> suggestFieldMappings(List<BindableNode> nodes,
            SysLcPageSource source, AgentConvertReqVo vo) {
        List<ConvertFieldMapping> mappings = new ArrayList<>();
        if (nodes == null || nodes.isEmpty()) {
            return mappings;
        }
        List<SysLcModelTable> tables = modelTableRegistry.loadRegisteredModelTables(source, vo);
        Map<String, SysLcModelTable> tableByName = new LinkedHashMap<>();
        for (SysLcModelTable t : tables) {
            if (t != null && StringUtils.isNotEmpty(t.getTableName())) {
                tableByName.put(t.getTableName(), t);
            }
        }
        for (BindableNode node : nodes) {
            if ("decorative".equals(node.getKind()) || "option".equals(node.getKind())) {
                continue;
            }
            String table = pickPrimaryTable(node);
            if (StringUtils.isEmpty(table)) {
                continue;
            }
            SysLcModelTable modelTable = tableByName.get(table);
            List<String> fields = node.getInferredFields();
            if (fields == null || fields.isEmpty()) {
                continue;
            }
            for (String uiField : fields) {
                ConvertFieldMapping mapping = new ConvertFieldMapping();
                mapping.setNodePath(node.getNodePath());
                mapping.setUiField(uiField);
                mapping.setTable(table);
                mapping.setColumn(guessColumn(modelTable, uiField));
                mapping.setFieldType(guessFieldType(modelTable, uiField, mapping.getColumn()));
                mappings.add(mapping);
            }
        }
        return mappings;
    }

    public List<DataSourceDecision> suggestDecisions(List<BindableNode> nodes) {
        List<DataSourceDecision> decisions = new ArrayList<>();
        if (nodes == null) {
            return decisions;
        }
        for (BindableNode node : nodes) {
            DataSourceDecision decision = new DataSourceDecision();
            decision.setNodePath(node.getNodePath());
            String kind = node.getKind();
            if ("decorative".equals(kind)) {
                decision.setAction("keep_mock");
                decision.setSource("mock");
            } else if ("option".equals(kind)) {
                decision.setAction("bind");
                decision.setSource("option");
            } else if ("form".equals(kind)) {
                decision.setAction("bind");
                decision.setSource(suggestBuiltinSource(node, "builtin_crud"));
                decision.setTable(pickPrimaryTable(node));
            } else if ("list".equals(kind)) {
                decision.setAction("bind");
                decision.setSource(suggestBuiltinSource(node, "builtin_list"));
                decision.setTable(pickPrimaryTable(node));
            } else if ("stats".equals(kind) || "chart".equals(kind)) {
                decision.setAction("bind");
                int bizCount = node.getSuggestBusinessTableCount() != null
                        ? node.getSuggestBusinessTableCount() : 1;
                if (bizCount >= 2) {
                    decision.setSource("custom_sql");
                } else {
                    decision.setSource("builtin_list");
                    decision.setTable(pickPrimaryTable(node));
                }
            } else if ("native".equals(kind)) {
                decision.setAction("bind");
                decision.setSource("custom_sql");
            } else {
                decision.setAction("skip");
            }
            decisions.add(decision);
        }
        return decisions;
    }

    public int countBusinessTables(List<String> tables) {
        if (tables == null || tables.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String table : tables) {
            if (StringUtils.isNotEmpty(table) && !SYSTEM_TABLES.contains(table.toLowerCase())) {
                count++;
            }
        }
        return count;
    }

    private String resolveMainTable(SysLcPageSource source, String vueSource) {
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        return unpackMetadataHelper.resolveMainTableName(null, vueSource);
    }

    private Map<String, RefInfo> collectRefs(String vueSource) {
        Map<String, RefInfo> refs = new LinkedHashMap<>();
        Matcher matcher = REF_DECL.matcher(vueSource);
        while (matcher.find()) {
            String name = matcher.group(1);
            String literal = matcher.group(2).trim();
            RefInfo info = new RefInfo();
            info.isArray = literal.startsWith("[");
            info.literal = literal;
            info.fields = inferFieldsFromLiteral(literal, info.isArray);
            refs.put(name, info);
        }
        return refs;
    }

    private Set<String> collectTableBoundVars(String vueSource) {
        Set<String> vars = new LinkedHashSet<>();
        Matcher matcher = TABLE_DATA.matcher(vueSource);
        while (matcher.find()) {
            String v1 = matcher.group(1);
            String v2 = matcher.group(2);
            if (StringUtils.isNotEmpty(v1)) {
                vars.add(v1);
            }
            if (StringUtils.isNotEmpty(v2)) {
                vars.add(v2);
            }
        }
        Matcher vfor = VFOR_LIST.matcher(vueSource);
        while (vfor.find()) {
            vars.add(vfor.group(1));
        }
        return vars;
    }

    private Set<String> collectFormBoundVars(String vueSource) {
        Set<String> vars = new LinkedHashSet<>();
        if (vueSource.contains("<el-form") || vueSource.contains("el-form")) {
            for (String path : LowcodeFieldMappingScanUtil.collectFieldMappingPaths(vueSource)) {
                if (path.startsWith("form.") || path.startsWith("queryParams.")) {
                    vars.add(path.split("\\.")[0]);
                }
            }
            if (vars.isEmpty() && vueSource.contains("v-model=\"form.")) {
                vars.add("form");
            }
        }
        return vars;
    }

    private Set<String> collectChartVars(String vueSource, Set<String> refNames) {
        Set<String> vars = new LinkedHashSet<>();
        if (!ECHARTS.matcher(vueSource).find()) {
            return vars;
        }
        for (String name : refNames) {
            if (name.toLowerCase().contains("chart") || name.toLowerCase().contains("option")) {
                vars.add(name);
            }
        }
        return vars;
    }

    private Set<String> collectOptionVars(String vueSource) {
        Set<String> vars = new LinkedHashSet<>();
        Matcher matcher = OPTION_ARRAY.matcher(vueSource);
        while (matcher.find()) {
            vars.add(matcher.group(1));
        }
        if (vueSource.contains("<el-select") || vueSource.contains("<el-radio-group")) {
            for (Map.Entry<String, RefInfo> entry : collectRefs(vueSource).entrySet()) {
                if (entry.getValue().isArray && entry.getKey().toLowerCase().contains("option")) {
                    vars.add(entry.getKey());
                }
            }
        }
        return vars;
    }

    private boolean isInsideFormOrTable(String vueSource, String varName) {
        return vueSource.contains(":data=\"" + varName + "\"")
                || vueSource.contains("v-model=\"" + varName + ".")
                || vueSource.contains("v-for=\"") && vueSource.contains(" in " + varName);
    }

    private BindableNode buildListNode(String var, RefInfo info, String mainTable,
            Set<String> registeredTables, String vueSource, Map<String, Set<String>> columnCache) {
        BindableNode node = baseNode(var, info);
        node.setKind("list");
        node.setSuggestTables(rankSuggestTables(var, info, mainTable, registeredTables, vueSource, columnCache));
        node.setSuggestBusinessTableCount(countBusinessTables(node.getSuggestTables()));
        node.setConfidence(0.85);
        return node;
    }

    private BindableNode buildFormNode(String var, RefInfo info, String mainTable, Set<String> registeredTables,
            Map<String, Set<String>> columnCache) {
        BindableNode node = baseNode(var, info);
        node.setKind("form");
        node.setSuggestTables(rankSuggestTables(var, info, mainTable, registeredTables, null, columnCache));
        node.setSuggestBusinessTableCount(countBusinessTables(node.getSuggestTables()));
        node.setConfidence(0.8);
        return node;
    }

    private BindableNode buildStatsNode(String var, RefInfo info, String mainTable, Set<String> registeredTables,
            Map<String, Set<String>> columnCache) {
        BindableNode node = baseNode(var, info);
        node.setKind("stats");
        node.setSuggestTables(rankSuggestTables(var, info, mainTable, registeredTables, null, columnCache));
        node.setSuggestBusinessTableCount(countBusinessTables(node.getSuggestTables()));
        node.setConfidence(0.75);
        return node;
    }

    private BindableNode buildChartNode(String var, RefInfo info, String mainTable, Set<String> registeredTables,
            Map<String, Set<String>> columnCache) {
        BindableNode node = baseNode(var, info);
        node.setKind("chart");
        node.setSuggestTables(rankSuggestTables(var, info, mainTable, registeredTables, null, columnCache));
        node.setSuggestBusinessTableCount(countBusinessTables(node.getSuggestTables()));
        node.setConfidence(0.78);
        return node;
    }

    private BindableNode buildOptionNode(String var, RefInfo info) {
        BindableNode node = baseNode(var, info);
        node.setKind("option");
        node.setSuggestTables(Collections.emptyList());
        node.setSuggestBusinessTableCount(0);
        node.setConfidence(0.7);
        return node;
    }

    private BindableNode buildDecorativeNode(String var, RefInfo info) {
        BindableNode node = baseNode(var, info);
        node.setKind("decorative");
        node.setSuggestTables(Collections.emptyList());
        node.setSuggestBusinessTableCount(0);
        node.setConfidence(0.9);
        return node;
    }

    private BindableNode baseNode(String var, RefInfo info) {
        BindableNode node = new BindableNode();
        node.setNodePath("workbench." + var);
        node.setSourcePath(var);
        if (info != null) {
            node.setInferredFields(info.fields);
            if (StringUtils.isNotEmpty(info.literal)) {
                try {
                    Object sample = info.isArray
                            ? JSON.parseArray(info.literal)
                            : JSON.parseObject(info.literal);
                    if (sample instanceof JSONArray arr && !arr.isEmpty()) {
                        node.setMockSample(List.of(arr.get(0)));
                    } else if (sample != null) {
                        node.setMockSample(List.of(sample));
                    }
                } catch (Exception ignored) {
                    node.setMockSample(Collections.emptyList());
                }
            }
        }
        return node;
    }

    /**
     * 按节点名/字段重叠/主表优先级给物理表打分排序，首项为最佳匹配，供确认面板预填，人工可再改。
     */
    private List<String> rankSuggestTables(String varName, RefInfo info, String mainTable,
            Set<String> registeredTables, String vueSource, Map<String, Set<String>> columnCache) {
        Set<String> candidates = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(mainTable)) {
            candidates.add(mainTable);
        }
        if (registeredTables != null) {
            candidates.addAll(registeredTables);
        }
        if (vueSource != null && registeredTables != null) {
            for (String reg : registeredTables) {
                if (vueSource.contains(reg)) {
                    candidates.add(reg);
                }
            }
        }
        if (candidates.isEmpty()) {
            return new ArrayList<>();
        }

        String token = normalizeNameToken(varName);
        List<String> inferred = info != null && info.fields != null ? info.fields : Collections.emptyList();
        List<ScoredTable> scored = new ArrayList<>();
        for (String table : candidates) {
            if (StringUtils.isEmpty(table) || SYSTEM_TABLES.contains(table.toLowerCase())) {
                continue;
            }
            int score = 0;
            String tableToken = normalizeNameToken(table);
            if (StringUtils.isNotEmpty(token) && StringUtils.isNotEmpty(tableToken)) {
                if (tableToken.equals(token) || table.equalsIgnoreCase(token)) {
                    score += 100;
                } else if (tableToken.contains(token) || token.contains(tableToken)) {
                    score += 60;
                } else if (shareToken(tableToken, token)) {
                    score += 35;
                }
            }
            if (StringUtils.isNotEmpty(mainTable) && mainTable.equals(table)) {
                score += 20;
            }
            if (vueSource != null && vueSource.contains(table)) {
                score += 10;
            }
            if (!inferred.isEmpty()) {
                Set<String> columns = columnCache.computeIfAbsent(table,
                        modelTableRegistry::loadTableColumnsByName);
                if (columns != null && !columns.isEmpty()) {
                    int hit = 0;
                    for (String field : inferred) {
                        String guessed = guessColumnNameOnly(field, columns);
                        if (columns.contains(guessed)
                                || columns.stream().anyMatch(c -> c.equalsIgnoreCase(field))) {
                            hit++;
                        }
                    }
                    score += hit * 8;
                }
            }
            scored.add(new ScoredTable(table, score));
        }
        scored.sort((a, b) -> {
            int cmp = Integer.compare(b.score, a.score);
            if (cmp != 0) {
                return cmp;
            }
            return a.table.compareTo(b.table);
        });
        if (!scored.isEmpty()) {
            ScoredTable best = scored.get(0);
            if (best.score > 0) {
                return List.of(best.table);
            }
        }
        return StringUtils.isNotEmpty(mainTable) ? List.of(mainTable) : List.of();
    }

    private static String normalizeNameToken(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return "";
        }
        String name = raw;
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            name = name.substring(dot + 1);
        }
        name = name.replaceAll("(?i)(List|Data|Table|Form|Options|Option|Items|Item|Rows|Row)$", "");
        name = name.replaceAll("(?i)^(lc_|sys_)", "");
        name = name.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        name = name.replaceAll("[^a-z0-9_]", "");
        return name;
    }

    private static boolean shareToken(String a, String b) {
        if (StringUtils.isEmpty(a) || StringUtils.isEmpty(b)) {
            return false;
        }
        String[] left = a.split("_");
        String[] right = b.split("_");
        for (String l : left) {
            if (l.length() < 2) {
                continue;
            }
            for (String r : right) {
                if (l.equals(r)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String guessColumnNameOnly(String uiField, Set<String> columns) {
        if (StringUtils.isEmpty(uiField) || columns == null || columns.isEmpty()) {
            return uiField;
        }
        String snake = uiField.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        for (String columnName : columns) {
            if (columnName.equalsIgnoreCase(uiField) || columnName.equalsIgnoreCase(snake)) {
                return columnName;
            }
        }
        return snake;
    }

    private static final class ScoredTable {
        private final String table;
        private final int score;

        private ScoredTable(String table, int score) {
            this.table = table;
            this.score = score;
        }
    }

    private String suggestBuiltinSource(BindableNode node, String defaultSource) {
        int biz = node.getSuggestBusinessTableCount() != null ? node.getSuggestBusinessTableCount() : 1;
        return biz >= 2 ? "custom_sql" : defaultSource;
    }

    public String pickPrimaryTable(BindableNode node) {
        if (node.getSuggestTables() != null && !node.getSuggestTables().isEmpty()) {
            for (String table : node.getSuggestTables()) {
                if (!SYSTEM_TABLES.contains(table.toLowerCase())) {
                    return table;
                }
            }
            return node.getSuggestTables().get(0);
        }
        return null;
    }

    private List<String> inferFieldsFromLiteral(String literal, boolean isArray) {
        List<String> fields = new ArrayList<>();
        try {
            if (isArray) {
                JSONArray arr = JSON.parseArray(literal);
                if (arr != null && !arr.isEmpty() && arr.get(0) instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> row = (Map<String, Object>) arr.get(0);
                    fields.addAll(row.keySet());
                }
            } else {
                @SuppressWarnings("unchecked")
                Map<String, Object> obj = JSON.parseObject(literal, Map.class);
                if (obj != null) {
                    fields.addAll(obj.keySet());
                }
            }
        } catch (Exception ignored) {
            Matcher keyMatcher = Pattern.compile("\"([a-zA-Z_][\\w]*)\"").matcher(literal);
            while (keyMatcher.find() && fields.size() < 20) {
                String key = keyMatcher.group(1);
                if (!fields.contains(key)) {
                    fields.add(key);
                }
            }
        }
        return fields;
    }

    private String guessColumn(SysLcModelTable modelTable, String uiField) {
        if (StringUtils.isEmpty(uiField)) {
            return uiField;
        }
        String tableName = modelTable != null ? modelTable.getTableName() : null;
        Set<String> columns = StringUtils.isNotEmpty(tableName)
                ? modelTableRegistry.loadTableColumnsByName(tableName)
                : Set.of();
        String snake = uiField.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        for (String columnName : columns) {
            if (columnName.equalsIgnoreCase(uiField) || columnName.equalsIgnoreCase(snake)) {
                return columnName;
            }
        }
        return snake;
    }

    private String guessFieldType(SysLcModelTable modelTable, String uiField, String column) {
        if (modelTable != null && modelService != null && modelTable.getId() != null
                && StringUtils.isNotEmpty(column)) {
            var modelColumns = modelService.selectModelColumnList(modelTable.getId());
            if (modelColumns != null) {
                for (var col : modelColumns) {
                    if (col == null || !StringUtils.equals(col.getColumnName(), column)) {
                        continue;
                    }
                    String componentType = col.getComponentType();
                    if (StringUtils.isNotEmpty(componentType)) {
                        if (componentType.contains("upload-image") || componentType.contains("image")) {
                            return "image";
                        }
                        if (componentType.contains("upload-file") || componentType.contains("file")) {
                            return "file";
                        }
                        if (componentType.contains("textarea")) {
                            return "textarea";
                        }
                        if (componentType.contains("number")) {
                            return "number";
                        }
                        if (componentType.contains("date")) {
                            return "date";
                        }
                        if (componentType.contains("relate") || componentType.contains("dept")) {
                            return StringUtils.containsIgnoreCase(componentType, "dept") ? "dept" : "related";
                        }
                        if (componentType.contains("select") || componentType.contains("cascader")) {
                            return "remote".equals(col.getOptionType()) ? "category" : "select";
                        }
                    }
                }
            }
        }
        if (uiField != null && (uiField.contains("remark") || uiField.contains("desc") || uiField.contains("content"))) {
            return "textarea";
        }
        if (uiField != null && (uiField.contains("Image") || uiField.contains("image") || uiField.contains("cover"))) {
            return "image";
        }
        return "text";
    }

    private static final class RefInfo {
        private boolean isArray;
        private String literal;
        private List<String> fields = Collections.emptyList();
    }

    /**
     * 从 vueSource 提取 ref 声明前的分组注释作为变量中文描述。
     * 匹配模式: // --- 日历状态 --- \n const xxx = ref(...)
     * 只将注释关联到紧接其后的第一组 ref（中间不夹其他 ref 声明）。
     */
    private Map<String, String> collectRefLabels(String vueSource) {
        Map<String, String> labels = new LinkedHashMap<>();
        List<AnnotationPos> annotations = new ArrayList<>();
        Matcher annMatcher = GROUP_ANNOTATION.matcher(vueSource);
        while (annMatcher.find()) {
            annotations.add(new AnnotationPos(annMatcher.start(), annMatcher.end(), annMatcher.group(1).trim()));
        }
        List<RefPos> refs = new ArrayList<>();
        Matcher refMatcher = REF_DECL.matcher(vueSource);
        while (refMatcher.find()) {
            refs.add(new RefPos(refMatcher.start(), refMatcher.group(1)));
        }
        for (RefPos ref : refs) {
            for (int i = annotations.size() - 1; i >= 0; i--) {
                AnnotationPos ann = annotations.get(i);
                if (ann.end > ref.start) {
                    continue;
                }
                boolean otherRefBetween = false;
                for (RefPos other : refs) {
                    if (other == ref) {
                        break;
                    }
                    if (other.start > ann.end && other.start < ref.start) {
                        otherRefBetween = true;
                        break;
                    }
                }
                if (!otherRefBetween) {
                    labels.putIfAbsent(ref.varName, ann.label);
                }
                break;
            }
        }
        return labels;
    }

    private static final class AnnotationPos {
        final int start;
        final int end;
        final String label;

        AnnotationPos(int start, int end, String label) {
            this.start = start;
            this.end = end;
            this.label = label;
        }
    }

    private static final class RefPos {
        final int start;
        final String varName;

        RefPos(int start, String varName) {
            this.start = start;
            this.varName = varName;
        }
    }
}
