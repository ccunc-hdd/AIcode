package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 静态页字段提取、物理列白名单校验与 Agent prompt 增强。
 */
@Component
public class LowcodePageFieldHelper {

    private static final int JOIN_DISPLAY_COLUMN_THRESHOLD = 2;

    private static final List<String> COMMON_MOCK_FIELD_PATTERNS = List.of(
            "itemCode", "itemName", "applicationTitle", "applicationNo",
            "purchaseType", "specification", "urgencyLevel");

    private static final Set<String> SYSTEM_TABLE_COLUMNS = Set.of(
            "id", "create_by", "create_time", "update_by", "update_time", "del_flag", "remark",
            "dept_id", "user_name", "nick_name", "dept_name", "parent_id", "ancestors", "order_num", "status");

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
    private static final Pattern FORM_VMODEL = Pattern.compile("v-model=\"(?:form|queryParams|advancedParams)\\.([a-zA-Z0-9_]+)\"");
    private static final Pattern FORM_PROP = Pattern.compile("<el-form-item[^>]+prop=\"([^\"]+)\"");
    private static final Pattern RELATE_MARKER = Pattern.compile("data-lc-type=\"relate\"");

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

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
        Set<String> columns = new LinkedHashSet<>(SYSTEM_TABLE_COLUMNS);
        if (StringUtils.isEmpty(tableName)) {
            return columns;
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setTableName(tableName);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        if (tables != null) {
            for (SysLcModelTable table : tables) {
                appendTableColumns(columns, table.getId());
            }
        }
        return columns;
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

    public String enhanceAnalysisPromptForPhysicalPage(String prompt, SysLcPageSource source, String vueSource) {
        if (StringUtils.isEmpty(prompt) || StringUtils.isEmpty(vueSource)) {
            return prompt;
        }
        Set<String> listProps = extractMainListTableProps(vueSource);
        StringBuilder extra = new StringBuilder();

        Set<String> whitelist = loadWhitelistColumns(source);
        String mainTable = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : "lc_xxx";
        if (whitelist != null && !whitelist.isEmpty()) {
            extra.append("\n\n【物理表 ").append(mainTable).append(" 真实列清单 - 必须严格在此集合中进行物理字段映射】\n");
            List<String> sortedCols = new ArrayList<>(whitelist);
            Collections.sort(sortedCols);
            extra.append("- 可用物理字段: ").append(String.join(", ", sortedCols)).append("\n");
            extra.append("- 【强约束】：静态页面模板（附录 C）中绑定的所有字段在进行字段映射解析并填入 `fieldMappings` 和 `mapping_json` 时，**物理映射列名必须且只能选自上述可用物理字段清单**。\n");
            extra.append("- **绝对禁止**将静态模板中不存在于物理字段清单的 Mock 字段（如 `nrfb_type`、`old_nsr_sbph`、`new_nsr_sbph`、`nsr_mc` 等）进行「同名自映射」或者映射为物理表不包含的字段。如果遇到不一致的字段，你**必须根据其语义强行将其合并映射到最相似的可用物理字段**（例如：原纳税人识别号 `old_nsr_sbph` 映射为 `title`；纳税人身份类型 `nrfb_type` 映射为 `nrfb_lanmu` 等）！\n");
        }

        if (usesPhysicalColumnNames(source, vueSource)) {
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
        Set<String> relateProps = extractRelateDisplayProps(vueSource);
        if (!relateProps.isEmpty()) {
            extra.append("\n【关联展示列（需在 2.2 中标注 JOIN 来源）】\n");
            extra.append(String.join(", ", relateProps)).append("\n");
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

    public Set<String> loadWhitelistColumns(SysLcPageSource source) {
        Set<String> columns = new LinkedHashSet<>(SYSTEM_TABLE_COLUMNS);
        if (source == null) {
            return columns;
        }
        if (source.getModelId() != null) {
            appendTableColumns(columns, source.getModelId());
        }
        if (StringUtils.isNotEmpty(source.getModelTableName())) {
            SysLcModelTable query = new SysLcModelTable();
            query.setTableName(source.getModelTableName());
            List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
            if (tables != null) {
                for (SysLcModelTable table : tables) {
                    appendTableColumns(columns, table.getId());
                }
            }
        }
        return columns;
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
        Matcher vmodelMatcher = FORM_VMODEL.matcher(vueSource);
        while (vmodelMatcher.find()) {
            fields.add(vmodelMatcher.group(1));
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
        return whitelist.contains(LowcodeVueTextUtil.toCamelCase(field));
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
