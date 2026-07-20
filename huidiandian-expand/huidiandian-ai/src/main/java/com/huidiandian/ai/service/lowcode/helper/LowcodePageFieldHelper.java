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
import org.springframework.stereotype.Component;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

/**
 * 静态页字段提取、物理列白名单校验与 Agent prompt 增强。
 */
@Component
public class LowcodePageFieldHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodePageFieldHelper.class);

    private static final int JOIN_DISPLAY_COLUMN_THRESHOLD = 2;

    private static final List<String> COMMON_MOCK_FIELD_PATTERNS = List.of(
            "itemCode", "itemName", "applicationTitle", "applicationNo",
            "purchaseType", "specification", "urgencyLevel");

    /** 预检/字段映射白名单：各业务表普遍存在的平台默认列（含审核状态），不含 dept_id 等业务域列 */
    private static final Set<String> CORE_SYSTEM_COLUMNS = Set.of(
            "id", "create_by", "create_time", "update_by", "update_time",
            "del_flag", "remark", "audit_status");

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
    private static final Pattern FORM_PROP = Pattern.compile("<el-form-item[^>]+prop=\"([^\"]+)\"");
    private static final Pattern RELATE_MARKER = Pattern.compile("data-lc-type=\"relate\"");

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    @Autowired
    private LowcodeModelScopeHelper modelScopeHelper;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodePortalTableResolver portalTableResolver;

    /**
     * 预检：白名单逐字段校验 + 关联展示列检测
     */
    public List<String> collectStaticPageFieldIssues(SysLcPageSource source, String vueSource) {
        List<String> issues = new ArrayList<>();
        if (StringUtils.isEmpty(vueSource)) {
            return issues;
        }
        if (containsCommonMockFields(vueSource)) {
            issues.add("检测到常见 Mock 英文字段名（如 itemCode/applicationTitle），可能与物理列名不一致");
        }
        Set<String> whitelist = loadWhitelistColumns(source);
        if (whitelist.isEmpty()) {
            return issues;
        }
        String mainTable = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : LowcodeVueTextUtil.extractPrimaryTableName(vueSource);
        Set<String> unknownFields = findUnknownBindFields(vueSource, whitelist, mainTable);
        if (!unknownFields.isEmpty()) {
            issues.add("以下字段不在物理表白名单中：" + String.join("、", unknownFields));
        }
        int joinDisplayCount = countJoinDisplayColumns(vueSource);
        if (joinDisplayCount >= JOIN_DISPLAY_COLUMN_THRESHOLD) {
            issues.add("检测到 " + joinDisplayCount + " 个关联/JOIN 展示列，建议走 API 优先生成以对齐 SQL 别名");
        }
        return issues;
    }

    public boolean usesPhysicalColumnNames(SysLcPageSource source, String vueSource) {
        if (StringUtils.isEmpty(vueSource) || containsCommonMockFields(vueSource)) {
            return false;
        }
        Set<String> whitelist = loadWhitelistColumns(source);
        if (whitelist.isEmpty()) {
            return false;
        }
        Set<String> unknown = findUnknownBindFields(vueSource, whitelist,
                StringUtils.isNotEmpty(source.getModelTableName())
                        ? source.getModelTableName()
                        : LowcodeVueTextUtil.extractPrimaryTableName(vueSource));
        return unknown.isEmpty();
    }

    /**
     * 工作门户页：modelId 为空且绑定 pageCategory，或模板含阶段导航特征。
     */
    public boolean isPortalWorkbenchPage(SysLcPageSource source, AgentConvertReqVo vo, String vueSource) {
        if (modelScopeHelper.isCategoryPortalPage(source, vo)) {
            return true;
        }
        return StringUtils.isNotEmpty(vueSource) && LowcodeVueTextUtil.isPortalStageNavTemplate(vueSource);
    }

    public Set<String> extractMainListTableProps(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return Collections.emptySet();
        }
        return vueCodeValidator.extractListBoundTableProps(vueSource);
    }

    /**
     * 按物理表名加载模型列名白名单（含系统公共列）。
     */
    public Set<String> loadTableColumnsByName(String tableName) {
        return modelTableRegistry.loadTableColumnsByName(tableName);
    }

    /**
     * 为步骤 1.2 增强子表列表 SQL 提示：避免误 JOIN、误用主表字段作过滤。
     */
    public String enhanceSqlPromptForSubTableBlocks(String prompt, String vueSource) {
        if (StringUtils.isEmpty(prompt) || StringUtils.isEmpty(vueSource)) {
            return prompt;
        }
        String mainTable = LowcodeVueTextUtil.extractPrimaryTableName(vueSource);
        Pattern blockPattern = Pattern.compile(
                "<!--\\s*LC_DYNAMIC_START:\\s*table_([^\\s>]+)\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = blockPattern.matcher(vueSource);
        StringBuilder extra = new StringBuilder();
        while (matcher.find()) {
            String markerSuffix = matcher.group(1);
            String block = matcher.group(0);
            String tableName = resolveTableNameFromBlock(block, markerSuffix);
            if (StringUtils.isEmpty(tableName) || tableName.equals(mainTable)) {
                continue;
            }
            Set<String> props = extractTableColumnPropsInBlock(block);
            if (props.isEmpty()) {
                continue;
            }
            Set<String> physicalCols = loadTableColumnsByName(tableName);
            List<String> directCols = new ArrayList<>();
            for (String prop : props) {
                if (physicalCols.contains(prop) || physicalCols.contains(LowcodeVueTextUtil.toCamelCase(prop))) {
                    directCols.add(prop);
                }
            }
            extra.append("\n【子表区块 ").append(tableName).append("】表格 prop：")
                    .append(String.join(", ", props)).append("\n");
            if (!directCols.isEmpty()) {
                extra.append("- 以下列均为 ").append(tableName).append(" 物理列，SELECT 直接写 t.")
                        .append(String.join(", t.", directCols))
                        .append("，**禁止** LEFT JOIN sys_dept/sys_user 做名称转换。\n");
            }
            extra.append("- 子表列表走平台默认 `GET /lowCode/data/{table}/list` + 外键过滤，**禁止**编写任何自定义 SQL。\n");
        }
        if (extra.length() == 0) {
            return prompt;
        }
        return prompt + "\n\n【平台子表 SQL 约束】" + extra;
    }

    private String resolveTableNameFromBlock(String block, String markerSuffix) {
        Matcher tableMatcher = Pattern.compile("data-lc-table=\"([^\"]+)\"").matcher(block);
        if (tableMatcher.find()) {
            return tableMatcher.group(1);
        }
        if (markerSuffix != null && markerSuffix.contains("_")) {
            return markerSuffix.replaceFirst("^[^_]+_", "lc_").replaceAll("_+", "_");
        }
        return markerSuffix;
    }

    private Set<String> extractTableColumnPropsInBlock(String block) {
        Set<String> props = new LinkedHashSet<>();
        Matcher propMatcher = TABLE_COLUMN_PROP.matcher(block);
        while (propMatcher.find()) {
            String prop = propMatcher.group(1);
            if (!isSkippableField(prop)) {
                props.add(prop);
            }
        }
        return props;
    }

    public String enhanceAnalysisPromptForPhysicalPage(String prompt, SysLcPageSource source, String vueSource,
            AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(prompt) || source == null) {
            return prompt;
        }
        String safeVue = vueSource != null ? vueSource : "";
        boolean apiFirstMode = StringUtils.isEmpty(safeVue);
        Set<String> listProps = apiFirstMode ? Collections.emptySet() : extractMainListTableProps(safeVue);
        StringBuilder extra = new StringBuilder();

        Set<String> whitelist = resolveWhitelist(source, vo, prompt);
        boolean portalPage = modelScopeHelper.isCategoryPortalPage(source, vo);
        String mainTable = resolveMainTableName(source, safeVue);
        if (hasBusinessWhitelistColumns(whitelist)) {
            if (portalPage) {
                extra.append("\n\n【工作门户页 · 该分类下全部模型表字段 - 必须严格在此集合中进行物理字段映射】\n");
            } else {
                extra.append("\n\n【物理表 ").append(mainTable).append(" 真实列清单 - 必须严格在此集合中进行物理字段映射】\n");
            }
            extra.append("- 数据来源：与附录 B `{target_node_modules_columns_columnNames}` 渲染结果相同（物理列名唯一权威来源）\n");
            List<String> sortedCols = new ArrayList<>(whitelist);
            Collections.sort(sortedCols);
            extra.append("- 可用物理字段: ").append(String.join(", ", sortedCols)).append("\n");
            if (apiFirstMode) {
                extra.append("- 【API 优先生成 · 强约束】：附录 A 不含数据库字段；须读附录 A 业务语义，再**对照** `{target_node_modules_columns_columnNames}` "
                        + "渲染出的列清单，选取 `[column_name]` 填入 `fieldMappings`（`path` 与 `physical` 均用该 column_name）。\n");
                extra.append("- **禁止**按需求描述自行发明 xingming、shenqing_zhuangtai 等列名；物理列**只能**来自上述清单。\n");
            } else {
                extra.append("- 【强约束】：静态页面模板（附录 C）中绑定的所有字段在进行字段映射解析并填入 `fieldMappings` 和 `mapping_json` 时，"
                        + "**物理映射列名必须且只能选自上述可用物理字段清单**。\n");
            }
            extra.append("- **绝对禁止**将不存在于物理字段清单的字段进行「同名自映射」或者映射为物理表不包含的字段。"
                    + "如果遇到不一致的字段，你**必须根据其语义强行将其合并映射到最相似的可用物理字段**。\n");
        }
        if (portalPage) {
            List<SysLcModelTable> scopedTables = modelScopeHelper.loadScopedModelTables(source, vo);
            if (!scopedTables.isEmpty()) {
                extra.append("\n\n【工作门户页 · 该分类下可用物理表（modelId 为空，按 pageCategory 加载）】\n");
                for (SysLcModelTable table : scopedTables) {
                    if (table == null || StringUtils.isEmpty(table.getTableName())) {
                        continue;
                    }
                    String label = StringUtils.isNotEmpty(table.getModuleName())
                            ? table.getModuleName() + "(" + table.getTableName() + ")"
                            : table.getTableName();
                    extra.append("- ").append(label).append("\n");
                }
                extra.append("- 不同数据区块可对应不同物理表；fieldMappings[].table 必须选自上述清单，禁止自造 lc_party_member 等英文名。\n");
            }
        }

        if (!apiFirstMode && usesPhysicalColumnNames(source, safeVue)) {
            extra.append("\n\n【平台判定：静态页已使用物理列名，无常见 Mock 英文名】\n");
            extra.append("- 第 2 节映射表中：Mock 字段列与「映射物理列名」列**填写相同值**（如均为 `cgsq_bt`）。\n");
            extra.append("- **禁止**再发明 applicationTitle/itemCode 等语义化 Mock 名。\n");
            extra.append("- 第 2.2 节必须**直接从附录 C 的 `el-table-column prop` 逐列生成**，不得遗漏。\n");
        }
        if (!listProps.isEmpty()) {
            extra.append("\n【平台预扫描：主列表 el-table-column prop】\n");
            extra.append(String.join(", ", listProps)).append("\n");
            extra.append("请在 2.2 对照表中为以上每一列填写一行，且 SELECT 输出别名必须与 prop 一致（允许小驼峰互认，如 cgsq_bt ↔ cgsqBt）。\n");
        }
        if (!apiFirstMode) {
            Set<String> relateProps = extractRelateDisplayProps(safeVue);
            if (!relateProps.isEmpty()) {
                extra.append("\n【关联展示列（需在 2.2 中标注 JOIN 来源）】\n");
                extra.append(String.join(", ", relateProps)).append("\n");
            }
        }
        return prompt + extra;
    }

    public String enhanceSqlPromptForListProps(String prompt, String vueSource) {
        if (StringUtils.isEmpty(prompt) || StringUtils.isEmpty(vueSource)) {
            return prompt;
        }
        Set<String> listProps = extractMainListTableProps(vueSource);
        if (listProps.isEmpty()) {
            return prompt;
        }
        return prompt + "\n\n【平台强制要求：列表 SQL SELECT 输出别名必须覆盖以下 el-table-column prop】\n"
                + String.join(", ", listProps)
                + "\n每一列必须写 `物理列 AS 别名`，且别名与 prop 逐列一致；禁止 itemCode/itemName/deptName 等语义化别名。\n";
    }

    /**
     * 为步骤 1.2 注入 sys_lc_model_table 注册的业务物理表白名单，与附录 B 数据源一致。
     */
    public String enhanceSqlPromptForPhysicalTables(String prompt, SysLcPageSource source, AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(prompt)) {
            return prompt;
        }
        List<SysLcModelTable> tables = modelTableRegistry.loadRegisteredModelTables(source, vo);
        if (tables.isEmpty()) {
            return prompt;
        }
        String mainTable = resolveMainTableName(source, null);
        StringBuilder extra = new StringBuilder();
        extra.append("\n\n【平台强制：SQL FROM/JOIN 物理表白名单（来源于 sys_lc_model_table）】\n");
        if (StringUtils.isNotEmpty(mainTable) && !PLACEHOLDER_TABLE_NAME.equals(mainTable)) {
            extra.append("- 当前页面主表：**").append(mainTable)
                    .append("**（主查询 `FROM ... t` 必须使用该表，禁止改用其它自造表名）\n");
        }
        extra.append("- 允许引用的业务物理表（模块名(表名)）：");
        List<String> entries = new ArrayList<>();
        for (SysLcModelTable table : tables) {
            if (table == null || StringUtils.isEmpty(table.getTableName())) {
                continue;
            }
            String label = StringUtils.isNotEmpty(table.getModuleName())
                    ? table.getModuleName() + "(" + table.getTableName() + ")"
                    : table.getTableName();
            entries.add(label);
        }
        extra.append(String.join("、", entries)).append("\n");
        extra.append("- **绝对禁止**自行拼接英文语义表名（如 lc_person、lc_user）；业务表名必须且只能选自上述清单。\n");
        extra.append("- `sys_dept`、`sys_user` 为平台系统表，仅允许 LEFT JOIN 引用。\n");
        if (StringUtils.isNotEmpty(mainTable) && !PLACEHOLDER_TABLE_NAME.equals(mainTable)) {
            Set<String> columns = modelTableRegistry.loadTableColumnsByName(mainTable);
            if (!columns.isEmpty()) {
                extra.append("- 主表 ").append(mainTable).append(" 可用物理列（sys_lc_model_column）：")
                        .append(modelTableRegistry.formatColumnHint(columns, 50)).append("\n");
                extra.append("- **禁止**使用未在上列清单中的列（如 update_by/create_by，若未列出则不存在）。\n");
            }
        }
        return prompt + extra;
    }

    /**
     * 工作门户页：为步骤 1.2 注入阶段角标统计 SQL 规范，禁止臆造 current_stage 等列。
     */
    public String enhanceSqlPromptForPortalWorkbench(String prompt, String vueSource, SysLcPageSource source,
            AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(prompt) || StringUtils.isEmpty(vueSource)
                || !LowcodeVueTextUtil.isPortalStageNavTemplate(vueSource)) {
            return prompt;
        }
        List<String> stageKeys = LowcodeVueTextUtil.extractPortalStageKeys(vueSource).stream()
                .filter(key -> !"stats".equals(key))
                .toList();
        if (stageKeys.isEmpty()) {
            return prompt;
        }
        Map<String, String> rawStageTables = LowcodeVueTextUtil.extractPortalStageTableMap(vueSource);
        List<SysLcModelTable> scopedTables = modelTableRegistry.loadRegisteredModelTables(source, vo);
        StringBuilder extra = new StringBuilder();
        extra.append("\n\n【平台强制：工作门户页阶段角标统计 SQL 规范】\n");
        extra.append("- **绝对禁止**使用 `current_stage`、`stage`、`stage_key`、`stage_status` 等臆造列；")
                .append("凡附录 B / 步骤 1.1 映射表中未列出的物理列，一律不得出现在 SQL。\n");
        extra.append("- 阶段角标服务（`api_stats_stage_counts_*`）须一次查询返回各阶段人数；")
                .append("SELECT 别名**必须**与附录 C 中 `activeStage === ''xxx''` 的 stage key 字面量一致")
                .append("（禁止 `stage1Count` 等后缀/变体命名）。\n");
        extra.append("- **禁止** `CASE WHEN t.current_stage = ''1''` 写法；应按步骤 1.1 各阶段区块对应的**真实物理表**")
                .append("分别 `COUNT`，推荐标量子查询（**默认 WHERE 仅写 `t.del_flag = ''0''`**）：\n");
        extra.append("  ```sql\n  SELECT\n");
        for (int i = 0; i < stageKeys.size(); i++) {
            String key = stageKeys.get(i);
            String rawTable = rawStageTables.getOrDefault(key, resolveMainTableName(source, vueSource));
            String resolved = portalTableResolver.resolveRegisteredTableName(rawTable, key, scopedTables);
            extra.append("    COALESCE((SELECT COUNT(1) FROM ").append(resolved)
                    .append(" t WHERE t.del_flag = ''0''), 0) AS ").append(key);
            extra.append(i < stageKeys.size() - 1 ? ",\n" : "\n");
        }
        extra.append("  ```\n");
        if (!rawStageTables.isEmpty()) {
            extra.append("- 附录 C 阶段 → 物理表映射（已解析为注册表名）：");
            List<String> mappings = new ArrayList<>();
            for (Map.Entry<String, String> entry : rawStageTables.entrySet()) {
                String resolved = portalTableResolver.resolveRegisteredTableName(entry.getValue(),
                        entry.getKey(), scopedTables);
                mappings.add(entry.getKey() + " → " + resolved);
            }
            extra.append(String.join("；", mappings)).append("\n");
        }
        extra.append("- 若某阶段需额外过滤（如外键列 `IS NOT NULL`），须在步骤 1.1 对照表写明**当前页面**的真实物理列后再写入子查询 WHERE；")
                .append("**禁止捏造列名，禁止按阶段中文语义拼接列名**（如 `{表前缀}_语义拼音列名`）；")
                .append("多阶段共用同一物理表时，默认各子查询均仅 `t.del_flag = ''0''`，不得臆造日期/状态列区分阶段。\n");
        extra.append("- `stats` 阶段无角标，不计入本服务。\n");
        return prompt + extra;
    }

    /**
     * 从 sys_lc_model_table 加载已注册物理表名（优先当前子系统 pageCategory，无结果时回退全库）。
     */
    public Set<String> loadRegisteredTableNames(SysLcPageSource source, AgentConvertReqVo vo) {
        return modelTableRegistry.loadRegisteredTableNames(source, vo);
    }

    /**
     * 按物理表名加载字段下拉选项（供 W2 SQL 字段映射确认）。
     * 每项：value=table.column 或 column，label=中文名（表.列）。
     */
    public JSONArray listColumnOptionsByTableNames(Set<String> tableNames) {
        JSONArray options = new JSONArray();
        if (tableNames == null || tableNames.isEmpty()) {
            return options;
        }
        Set<String> seen = new LinkedHashSet<>();
        boolean multiTable = tableNames.size() > 1;
        for (String tableName : tableNames) {
            if (StringUtils.isEmpty(tableName)) {
                continue;
            }
            SysLcModelTable query = new SysLcModelTable();
            query.setTableName(tableName);
            List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
            if (tables == null || tables.isEmpty()) {
                continue;
            }
            SysLcModelTable table = tables.get(0);
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            if (columns == null) {
                continue;
            }
            for (SysLcModelColumn column : columns) {
                if (column == null || StringUtils.isEmpty(column.getColumnName())) {
                    continue;
                }
                String columnName = column.getColumnName();
                String value = multiTable ? (tableName + "." + columnName) : columnName;
                if (!seen.add(value)) {
                    continue;
                }
                String comment = StringUtils.isNotEmpty(column.getColumnComment())
                        ? column.getColumnComment() : columnName;
                JSONObject opt = new JSONObject();
                opt.put("value", value);
                opt.put("label", comment + "（" + tableName + "." + columnName + "）");
                opt.put("tableName", tableName);
                opt.put("columnName", columnName);
                options.add(opt);
            }
        }
        return options;
    }

    /**
     * 从 sys_lc_model_table 加载已注册模型表（优先当前子系统，与附录 B {@code target_node_modules_tableNames} 同源）。
     */
    public List<SysLcModelTable> loadRegisteredModelTables(SysLcPageSource source, AgentConvertReqVo vo) {
        return modelTableRegistry.loadRegisteredModelTables(source, vo);
    }

    /**
     * 将 LLM 臆造或未注册的表名映射到附录 B 已注册物理表（工作门户页走语义映射，单模型页回退主表）。
     */
    public String resolveRegisteredTableName(String candidate, String descHint, SysLcPageSource source,
            AgentConvertReqVo vo, Set<String> registered) {
        if (StringUtils.isNotEmpty(candidate) && registered != null && registered.contains(candidate)) {
            return candidate;
        }
        List<SysLcModelTable> scopedTables = loadRegisteredModelTables(source, vo);
        if (scopedTables != null && !scopedTables.isEmpty()) {
            String resolved = portalTableResolver.resolveRegisteredTableName(candidate, descHint, scopedTables);
            if (StringUtils.isNotEmpty(resolved) && (registered == null || registered.isEmpty()
                    || registered.contains(resolved))) {
                if (!resolved.equals(candidate)) {
                    log.info("物理表名映射：{} -> {}（hint={}）", candidate, resolved, descHint);
                }
                return resolved;
            }
        }
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())
                && (registered == null || registered.contains(source.getModelTableName()))) {
            if (StringUtils.isNotEmpty(candidate) && registered != null && !registered.contains(candidate)) {
                log.info("未注册表名 {} 已纠正为主表 {}", candidate, source.getModelTableName());
            }
            return source.getModelTableName();
        }
        if (registered != null && !registered.isEmpty()) {
            for (String name : registered) {
                return name;
            }
        }
        return candidate;
    }

    /**
     * 步骤 2.2：注入已注册的 api_chart_* / api_stats_* 编码清单，禁止 ref 变量名充当服务 code。
     */
    public String enhanceStep22PromptForChartStats(String prompt, List<SysLcDataService> services,
            SysLcPageSource source, String vueSource) {
        if (StringUtils.isEmpty(prompt)) {
            return prompt;
        }
        StringBuilder extra = new StringBuilder();
        extra.append("\n\n【平台强制：步骤 2.2 数据服务 Script 规范】\n");
        extra.append("- **禁止**将 ref/reactive 变量名写入 URL（如 `/api/lc/data-service/stageCounts`、"
                + "`recentApplicationCount`）；code **必须**以 `api_chart_` 或 `api_stats_` 开头\n");
        extra.append("- **禁止** `request.get('/api/lc/data-service/...')`；统计/图表一律 `request.post(url, {}, "
                + "{ headers: { repeatSubmit: false } })`\n");
        extra.append("- **禁止** `GET /lowCode/data/{table}/stats`（stats 会被解析为 Long 型 id）\n");
        if (services != null && !services.isEmpty()) {
            extra.append("- 本页已注册的数据服务编码（**逐字照抄**，禁止自造）：\n");
            for (SysLcDataService service : services) {
                if (service == null || StringUtils.isEmpty(service.getCode())) {
                    continue;
                }
                String code = service.getCode();
                if (!code.startsWith("api_chart_") && !code.startsWith("api_stats_")) {
                    continue;
                }
                extra.append("  · `").append(code).append("` → ")
                        .append("request.post('/api/lc/data-service/").append(code)
                        .append("', {}, { headers: { repeatSubmit: false } })\n");
            }
        }
        if (StringUtils.isNotEmpty(vueSource) && LowcodeVueTextUtil.isPortalStageNavTemplate(vueSource)) {
            extra.append("- 工作门户页：阶段角标/指标卡 load 方法须在 `onMounted` 与 `activeStage` 切换时调用；"
                    + "`getList` 内用 `tableMap[activeStage]` 切换物理表\n");
        }
        return prompt + extra;
    }

    private static final String PLACEHOLDER_TABLE_NAME = "lc_xxx";

    private String resolveMainTableName(SysLcPageSource source, String vueSource) {
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        if (StringUtils.isNotEmpty(vueSource)) {
            return LowcodeVueTextUtil.extractPrimaryTableName(vueSource);
        }
        return PLACEHOLDER_TABLE_NAME;
    }

    /**
     * 判断 fieldMappings 路径是否为纯 UI 字段（日期范围、统计聚合等），不参与物理列 ok 比例校验。
     */
    public boolean isUiOnlyMappingPath(String path) {
        return LowcodeFieldMappingScanUtil.isUiOnlyMappingPath(path);
    }

    /**
     * 从静态页扫描 queryParams/form/row 绑定路径（供 fieldMappings 程序化构建）。
     */
    public LinkedHashSet<String> collectFieldMappingPaths(String vueSource) {
        return LowcodeFieldMappingScanUtil.collectFieldMappingPaths(vueSource);
    }

    /**
     * 基于页面绑定路径与模型白名单程序化构建 fieldMappings。
     */
    public com.alibaba.fastjson2.JSONArray buildFieldMappings(SysLcPageSource source, String vueSource) {
        return buildFieldMappings(source, vueSource, null, null);
    }

    public JSONArray buildFieldMappings(SysLcPageSource source, String vueSource,
            AgentConvertReqVo vo, String renderedPrompt) {
        if (source == null) {
            return new JSONArray();
        }
        if (StringUtils.isEmpty(vueSource)) {
            return buildApiFirstFieldMappingsFromModel(source, vo, renderedPrompt);
        }
        JSONArray array = new JSONArray();
        Set<String> whitelist = resolveWhitelist(source, vo, renderedPrompt);
        String tableName = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : LowcodeVueTextUtil.extractPrimaryTableName(vueSource);
        if (StringUtils.isEmpty(tableName)) {
            tableName = "lc_xxx";
        }
        for (String path : collectFieldMappingPaths(vueSource)) {
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            JSONObject item = new JSONObject();
            item.put("path", path);
            item.put("physical", field);
            item.put("table", tableName);
            if (isUiOnlyMappingPath(path)) {
                item.put("uiOnly", true);
                item.put("ok", true);
            } else {
                item.put("ok", isWhitelisted(field, whitelist));
            }
            array.add(item);
        }
        if (isPortalWorkbenchPage(source, vo, vueSource)) {
            mergeApiFirstFieldMappings(array, buildApiFirstFieldMappingsFromModel(source, vo, renderedPrompt));
        }
        return array;
    }

    private void mergeApiFirstFieldMappings(com.alibaba.fastjson2.JSONArray target,
            com.alibaba.fastjson2.JSONArray apiFirst) {
        if (apiFirst == null || apiFirst.isEmpty()) {
            return;
        }
        java.util.Map<String, com.alibaba.fastjson2.JSONObject> byPath = new java.util.LinkedHashMap<>();
        for (int i = 0; i < target.size(); i++) {
            com.alibaba.fastjson2.JSONObject item = target.getJSONObject(i);
            if (item != null && StringUtils.isNotEmpty(item.getString("path"))) {
                byPath.put(item.getString("path"), item);
            }
        }
        for (int i = 0; i < apiFirst.size(); i++) {
            com.alibaba.fastjson2.JSONObject item = apiFirst.getJSONObject(i);
            if (item == null || StringUtils.isEmpty(item.getString("path"))) {
                continue;
            }
            byPath.putIfAbsent(item.getString("path"), item);
        }
        target.clear();
        target.addAll(byPath.values());
    }

    /**
     * API 优先生成（无 Vue）：从模型元数据 isQuery/isList/isInsert/isEdit/isDetail 程序化构建 fieldMappings，
     * physical 均为 sys_lc_model_column.column_name，避免 LLM 自造 person_name/status 等语义名。
     * <p>
     * 单模型页：按 modelId / modelTableName 加载；工作门户页（无 modelId）：按 pageCategory 加载分类下全部表及字段。
     */
    public JSONArray buildApiFirstFieldMappingsFromModel(SysLcPageSource source,
            AgentConvertReqVo vo, String renderedPrompt) {
        JSONArray array = new JSONArray();
        if (source == null || modelService == null) {
            return array;
        }
        Set<String> seenKeys = new LinkedHashSet<>();
        List<SysLcModelTable> scopedTables = modelScopeHelper.loadScopedModelTables(source, vo);
        if (!scopedTables.isEmpty()) {
            for (SysLcModelTable table : scopedTables) {
                appendApiFirstFieldMappingsForTable(array, seenKeys, table);
            }
        } else if (StringUtils.isNotEmpty(source.getModelTableName())) {
            SysLcModelTable query = new SysLcModelTable();
            query.setTableName(source.getModelTableName());
            List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
            if (tables != null) {
                for (SysLcModelTable table : tables) {
                    appendApiFirstFieldMappingsForTable(array, seenKeys, table);
                }
            }
        }
        if (array.isEmpty() && !scopedTables.isEmpty()) {
            for (SysLcModelTable table : scopedTables) {
                appendApiFirstFieldMappingsFallbackForTable(array, seenKeys, table);
            }
        }
        if (array.isEmpty()) {
            Set<String> whitelist = resolveWhitelist(source, vo, renderedPrompt);
            String fallbackTable = resolveMainTableName(source, "");
            if (PLACEHOLDER_TABLE_NAME.equals(fallbackTable) && !scopedTables.isEmpty()) {
                fallbackTable = scopedTables.get(0).getTableName();
            }
            for (String col : whitelist) {
                if (CORE_SYSTEM_COLUMNS.contains(col) || isSkippableField(col)) {
                    continue;
                }
                appendApiFirstFieldMappingItem(array, seenKeys, "row." + col, col, fallbackTable);
            }
        }
        return array;
    }

    private void appendApiFirstFieldMappingsForTable(com.alibaba.fastjson2.JSONArray array, Set<String> seenKeys,
            SysLcModelTable table) {
        if (table == null || table.getId() == null) {
            return;
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null || columns.isEmpty()) {
            return;
        }
        String boundTable = table.getTableName();
        if (StringUtils.isEmpty(boundTable)) {
            return;
        }
        for (SysLcModelColumn column : columns) {
            appendApiFirstFieldMapping(array, seenKeys, column, boundTable);
        }
    }

    /** 模型未配置 isList/isQuery 等标记时，回退为 row.{columnName}。 */
    private void appendApiFirstFieldMappingsFallbackForTable(com.alibaba.fastjson2.JSONArray array, Set<String> seenKeys,
            SysLcModelTable table) {
        if (table == null || table.getId() == null) {
            return;
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null) {
            return;
        }
        String boundTable = table.getTableName();
        if (StringUtils.isEmpty(boundTable)) {
            return;
        }
        for (SysLcModelColumn column : columns) {
            if (column == null || StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            String colName = column.getColumnName();
            if (isSkippableField(colName) || CORE_SYSTEM_COLUMNS.contains(colName)) {
                continue;
            }
            appendApiFirstFieldMappingItem(array, seenKeys, "row." + colName, colName, boundTable);
        }
    }

    private void appendApiFirstFieldMapping(com.alibaba.fastjson2.JSONArray array, Set<String> seenKeys,
            SysLcModelColumn column, String tableName) {
        if (column == null || StringUtils.isEmpty(column.getColumnName())) {
            return;
        }
        String colName = column.getColumnName();
        if (isSkippableField(colName)) {
            return;
        }
        if (Integer.valueOf(1).equals(column.getIsQuery())) {
            appendApiFirstFieldMappingItem(array, seenKeys, "queryParams." + colName, colName, tableName);
        }
        if (Integer.valueOf(1).equals(column.getIsList())) {
            appendApiFirstFieldMappingItem(array, seenKeys, "row." + colName, colName, tableName);
        }
        if (Integer.valueOf(1).equals(column.getIsInsert()) || Integer.valueOf(1).equals(column.getIsEdit())
                || Integer.valueOf(1).equals(column.getIsDetail())) {
            appendApiFirstFieldMappingItem(array, seenKeys, "form." + colName, colName, tableName);
        }
    }

    private void appendApiFirstFieldMappingItem(com.alibaba.fastjson2.JSONArray array, Set<String> seenKeys,
            String path, String physical, String tableName) {
        if (StringUtils.isEmpty(path) || StringUtils.isEmpty(tableName)) {
            return;
        }
        String dedupeKey = tableName + "|" + path;
        if (!seenKeys.add(dedupeKey)) {
            return;
        }
        JSONObject item = new JSONObject();
        item.put("path", path);
        item.put("physical", physical);
        item.put("table", tableName);
        item.put("ok", true);
        item.put("apiFirst", true);
        array.add(item);
    }

    public Set<String> loadWhitelistColumns(SysLcPageSource source) {
        return resolveWhitelist(source, null, null);
    }

    /**
     * 解析物理列白名单：DB 元数据（与 PromptVarsUtil nodeId 逻辑一致）+ 已渲染 Prompt 附录 B 列名。
     */
    public Set<String> resolveWhitelist(SysLcPageSource source, AgentConvertReqVo vo, String renderedPrompt) {
        Set<String> columns = new LinkedHashSet<>(CORE_SYSTEM_COLUMNS);
        Long moduleTableId = modelScopeHelper.resolveModuleTableId(source, vo);
        Long nodeCategoryId = modelScopeHelper.resolveEffectiveCategoryId(source, vo);
        boolean portalPage = modelScopeHelper.isCategoryPortalPage(source, vo);

        if (portalPage && nodeCategoryId != null) {
            appendNodeCategoryColumns(columns, nodeCategoryId);
        } else {
            if (moduleTableId != null) {
                appendTableColumns(columns, moduleTableId);
            }
            if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
                SysLcModelTable query = new SysLcModelTable();
                query.setTableName(source.getModelTableName());
                List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
                if (tables != null) {
                    for (SysLcModelTable table : tables) {
                        appendTableColumns(columns, table.getId());
                    }
                }
            }
            if (nodeCategoryId != null) {
                appendNodeCategoryColumns(columns, nodeCategoryId);
            }
        }
        Set<String> fromPrompt = LowcodeAppendixBColumnParser.parseColumnNames(renderedPrompt);
        if (!fromPrompt.isEmpty()) {
            columns.addAll(fromPrompt);
        }
        if (columns.size() <= CORE_SYSTEM_COLUMNS.size()) {
            appendScopedModelTableColumns(columns, source, vo);
        }
        if (columns.size() <= CORE_SYSTEM_COLUMNS.size()) {
            log.warn("物理列白名单仅含系统列：portalPage={}, moduleTableId={}, pageCategory={}, nodeCategoryId={}, promptColumns={}",
                    portalPage, moduleTableId, source != null ? source.getPageCategory() : null, nodeCategoryId,
                    fromPrompt.size());
        } else {
            log.debug("物理列白名单已加载 {} 列（附录B解析 {} 列）", columns.size(), fromPrompt.size());
        }
        return columns;
    }

    /**
     * 按页面作用域（单模型或工作门户分类）补全物理列。
     */
    private void appendScopedModelTableColumns(Set<String> columns, SysLcPageSource source, AgentConvertReqVo vo) {
        for (SysLcModelTable table : modelScopeHelper.loadScopedModelTables(source, vo)) {
            if (table != null && table.getId() != null) {
                appendTableColumns(columns, table.getId());
            }
        }
    }

    public boolean hasBusinessWhitelistColumns(Set<String> whitelist) {
        return whitelist != null && whitelist.size() > CORE_SYSTEM_COLUMNS.size();
    }

    /**
     * 确保平台默认列（含 audit_status）始终在白名单中，避免模型元数据未同步时误杀。
     */
    public Set<String> ensureCoreSystemColumns(Set<String> columns) {
        Set<String> out = new LinkedHashSet<>(CORE_SYSTEM_COLUMNS);
        if (columns != null) {
            out.addAll(columns);
        }
        return out;
    }

    /**
     * 为步骤 1.1 重试追加可执行的物理表/列约束（弥补 LLM 重试时仅靠错误摘要的不足）。
     */
    public String buildAnalysisRetryEnhancement(SysLcPageSource source, AgentConvertReqVo vo) {
        return buildAnalysisRetryEnhancement(source, vo, null);
    }

    public String buildAnalysisRetryEnhancement(SysLcPageSource source, AgentConvertReqVo vo, String renderedPrompt) {
        if (source == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        List<SysLcModelTable> tables = loadRegisteredModelTables(source, vo);
        if (!tables.isEmpty()) {
            sb.append("\n【重试强制约束 · 物理表白名单】\n");
            sb.append("- tableName 与 fieldMappings[].table **必须**从下列已注册表中选取，禁止 lc_party_member 等自造名：\n");
            int count = 0;
            for (SysLcModelTable table : tables) {
                if (table == null || StringUtils.isEmpty(table.getTableName())) {
                    continue;
                }
                String label = StringUtils.isNotEmpty(table.getModuleName())
                        ? table.getModuleName() + "(" + table.getTableName() + ")"
                        : table.getTableName();
                sb.append("  · ").append(label).append("\n");
                if (++count >= 20) {
                    break;
                }
            }
        }
        Set<String> whitelist = resolveWhitelist(source, vo, renderedPrompt);
        if (hasBusinessWhitelistColumns(whitelist)) {
            List<String> sorted = new ArrayList<>(whitelist);
            Collections.sort(sorted);
            int limit = Math.min(sorted.size(), 50);
            sb.append("- **重试 · 允许使用的物理列（必须逐字匹配，禁止 xingming/shenqing_zhuangtai 等自造拼音名）**：")
                    .append(String.join(", ", sorted.subList(0, limit)));
            if (sorted.size() > limit) {
                sb.append(" …");
            }
            sb.append("\n");
        } else if (StringUtils.isNotEmpty(source.getModelTableName())) {
            sb.append("- 当前页面主表优先使用：`").append(source.getModelTableName()).append("`\n");
            Set<String> mainCols = modelTableRegistry.loadTableColumnsByName(source.getModelTableName());
            if (!mainCols.isEmpty()) {
                sb.append("- 主表可用物理列：")
                        .append(modelTableRegistry.formatColumnHint(mainCols, 35)).append("\n");
            }
        } else if (modelScopeHelper.isCategoryPortalPage(source, vo)) {
            sb.append("- 工作门户页（modelId 为空）：tableName / fieldMappings[].table 须从下列分类模型表中选取\n");
        }
        if (StringUtils.isNotEmpty(source.getModelTableName()) && hasBusinessWhitelistColumns(whitelist)) {
            sb.append("- 当前页面主表优先使用：`").append(source.getModelTableName()).append("`\n");
        }
        sb.append("- fieldMappings：`physical` 必须填附录 B 真实 column_name；无 Vue 时 `path` 后缀与 `physical` 相同（均来自上列清单）\n");
        sb.append("- listAliasMappings：`selectAlias` 与 prop 相同；`physical` 填真实列名，SQL 写 `真实列 AS prop`\n");
        return sb.toString();
    }

    /**
     * 加载指定子系统（pageCategory / nodeId）下所有模块表的物理列，与提示词附录 B 数据源一致。
     */
    private void appendNodeCategoryColumns(Set<String> columns, Long pageCategory) {
        if (pageCategory == null) {
            return;
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setCategoryId(pageCategory);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        if (tables == null) {
            return;
        }
        for (SysLcModelTable table : tables) {
            if (table != null && table.getId() != null) {
                appendTableColumns(columns, table.getId());
            }
        }
    }

    private void appendTableColumns(Set<String> columns, Long tableId) {
        List<SysLcModelColumn> modelColumns = modelService.selectModelColumnList(tableId);
        if (modelColumns == null) {
            return;
        }
        for (SysLcModelColumn column : modelColumns) {
            if (column != null && StringUtils.isNotEmpty(column.getColumnName())) {
                columns.add(column.getColumnName());
            }
        }
    }

    private Set<String> findUnknownBindFields(String vueSource, Set<String> whitelist, String mainTable) {
        Set<String> unknown = new LinkedHashSet<>();
        for (String field : collectBindFieldNames(vueSource)) {
            if (isSkippableField(field)) {
                continue;
            }
            if (!isWhitelisted(field, whitelist)) {
                unknown.add(field);
            }
        }
        return unknown;
    }

    private Set<String> collectBindFieldNames(String vueSource) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher tablePropMatcher = TABLE_COLUMN_PROP.matcher(vueSource);
        while (tablePropMatcher.find()) {
            fields.add(tablePropMatcher.group(1));
        }
        for (String path : LowcodeFieldMappingScanUtil.collectFieldMappingPaths(vueSource)) {
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            fields.add(field);
        }
        Matcher formPropMatcher = FORM_PROP.matcher(vueSource);
        while (formPropMatcher.find()) {
            fields.add(formPropMatcher.group(1));
        }
        return fields;
    }

    private int countJoinDisplayColumns(String vueSource) {
        int count = 0;
        for (String field : collectBindFieldNames(vueSource)) {
            if (isSkippableField(field)) {
                continue;
            }
            if (isRelateDisplayField(vueSource, field)) {
                count++;
            }
        }
        return count;
    }

    private Set<String> extractRelateDisplayProps(String vueSource) {
        Set<String> props = new LinkedHashSet<>();
        Matcher propMatcher = FORM_PROP.matcher(vueSource);
        while (propMatcher.find()) {
            String prop = propMatcher.group(1);
            if (isRelateDisplayField(vueSource, prop)) {
                props.add(prop);
            }
        }
        Matcher tablePropMatcher = TABLE_COLUMN_PROP.matcher(vueSource);
        while (tablePropMatcher.find()) {
            String prop = tablePropMatcher.group(1);
            if (isRelateDisplayField(vueSource, prop)) {
                props.add(prop);
            }
        }
        return props;
    }

    private boolean isRelateDisplayField(String vueSource, String field) {
        Pattern aroundProp = Pattern.compile(
                "data-lc-type=\"relate\"[^>]*>[\\s\\S]{0,200}?prop=\"" + Pattern.quote(field) + "\"",
                Pattern.CASE_INSENSITIVE);
        if (aroundProp.matcher(vueSource).find()) {
            return true;
        }
        Pattern propRelate = Pattern.compile(
                "prop=\"" + Pattern.quote(field) + "\"[^>]*data-lc-type=\"relate\"",
                Pattern.CASE_INSENSITIVE);
        return propRelate.matcher(vueSource).find() || RELATE_MARKER.matcher(vueSource).find()
                && vueSource.contains("prop=\"" + field + "\"");
    }

    private boolean isWhitelisted(String field, Set<String> whitelist) {
        if (whitelist.contains(field)) {
            return true;
        }
        String camel = LowcodeVueTextUtil.toCamelCase(field);
        if (whitelist.contains(camel)) {
            return true;
        }
        String snake = LowcodeVueTextUtil.toSnakeCase(field);
        return whitelist.contains(snake);
    }

    private boolean isSkippableField(String field) {
        return "id".equals(field) || field.endsWith("_action");
    }

    private boolean containsCommonMockFields(String vueSource) {
        for (String mockField : COMMON_MOCK_FIELD_PATTERNS) {
            if (Pattern.compile("(?:prop|v-model)=\"[^\"]*\\b" + Pattern.quote(mockField) + "\\b")
                    .matcher(vueSource).find()) {
                return true;
            }
            if (Pattern.compile("\\b(?:form|queryParams|advancedParams)\\." + Pattern.quote(mockField) + "\\b")
                    .matcher(vueSource).find()) {
                return true;
            }
        }
        return false;
    }
}
