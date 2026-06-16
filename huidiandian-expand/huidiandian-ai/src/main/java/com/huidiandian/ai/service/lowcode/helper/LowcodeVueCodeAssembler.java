package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * Vue 代码合并与组装辅助类（基于 LcList/LcForm 高阶组件简化版）
 * 
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeAssembler {

    @Autowired
    private LowcodeVueScriptFixer scriptFixer;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private ISysLcModelService modelService;

    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source) {
        return assembleFinalVueCode(step3Result, step22Result, originalVueSource, formPagePath, jsonText, services,
                step11Result, step12Result, fieldMapping, source, null);
    }

    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult) {
        return assembleFinalVueCode(step3Result, step22Result, originalVueSource, formPagePath, jsonText, services,
                step11Result, step12Result, fieldMapping, source, formBindingsResult, null);
    }

    /**
     * 合并高阶组件的 Template、极简 Script 与 Style
     */
    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult,
            String[] resolvedLayoutOut) {
        String template = LowcodeVueTextUtil.extractVueBlock(step3Result, "template");
        if (StringUtils.isEmpty(template)) {
            template = LowcodeVueTextUtil.cleanCodeBlock(step3Result);
        }
        String tableName = resolveTableName(source, originalVueSource);
        template = compileSfcPlaceholders(template, tableName, source);
        template = ensureLcFormTableName(template, tableName);
        template = ensureLcListTableName(template, tableName);

        if (resolvedLayoutOut != null && resolvedLayoutOut.length > 0) {
            resolvedLayoutOut[0] = formBindingsResult;
        }

        String rawScript = LowcodeVueTextUtil.cleanCodeBlock(step22Result);
        if (StringUtils.isNotEmpty(rawScript) && rawScript.contains("<script")) {
            rawScript = LowcodeVueTextUtil.extractVueBlock(rawScript, "script");
        }

        // 高阶组件模式下，AI 直接产出 <lc-list> 或 <lc-form>，无需再做细粒度 element-plus 标签编译注入
        String script = scriptFixer.normalizeGeneratedScript(rawScript, template, originalVueSource, formPagePath,
                jsonText, services, step11Result, fieldMapping, source, formBindingsResult);

        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);

        dataServiceHelper.reconcileServicesFromScript(services, script, step12Result);
        dataServiceHelper.enrichServicesReqParams(services);

        script = scriptFixer.finalizeQueryParamsBinding(script, template);
        String style = LowcodeVueTextUtil.extractStyleBlock(originalVueSource);

        return assembleVueFromParts(template, script, style);
    }

    /**
     * 最后一轮 Script 绑定与规范化清洗
     */
    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result) {
        return finalizeBindings(vueCode, source, originalVueSource, step11Result, null, null, null);
    }

    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result, String resolvedLayoutJson) {
        return finalizeBindings(vueCode, source, originalVueSource, step11Result, resolvedLayoutJson, null, null);
    }

    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result, String resolvedLayoutJson, List<SysLcDataService> services,
            com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String tableName = resolveTableName(source, originalVueSource);
        template = compileSfcPlaceholders(template, tableName, source);
        template = ensureLcFormTableName(template, tableName);
        template = ensureLcListTableName(template, tableName);
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }

        // 去除所有老模式下的微观 Script 强行注入（如子表 CRUD、详情 Loaders、DeptTree 注入等），皆由组件内部内置实现
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = scriptFixer.finalizeQueryParamsBinding(script, template);

        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        return assembleVueFromParts(template, script, style);
    }

    /**
     * 静态校验前最后一轮 Script 清理：合并重复 const / import，避免平台多层注入后仍残留重复声明。
     */
    public String finalSanitizeScript(String vueCode) {
        return finalSanitizeScript(vueCode, null, null, null);
    }

    public String finalSanitizeScript(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String tableName = resolveTableName(source, originalVueSource);
        template = compileSfcPlaceholders(template, tableName, source);
        template = ensureLcFormTableName(template, tableName);
        template = ensureLcListTableName(template, tableName);
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = LowcodeVueTextUtil.sanitizeFormReactiveMergeSyntax(script);
        script = LowcodeVueTextUtil.repairEchartsSeriesSyntax(script);
        script = scriptFixer.finalizeQueryParamsBinding(script, template);

        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        return assembleVueFromParts(template, script, style);
    }

    private String deduplicateAndFinalizeQueryParams(String script, String template) {
        script = scriptFixer.deduplicateConstDeclarations(script);
        return scriptFixer.finalizeQueryParamsBinding(script, template);
    }

    private String resolveTableName(SysLcPageSource source, String originalVueSource) {
        String tableName = null;
        if (source != null) {
            tableName = source.getModelTableName();
        }
        if (StringUtils.isEmpty(tableName) && StringUtils.isNotEmpty(originalVueSource)) {
            tableName = LowcodeVueTextUtil.extractPrimaryTableName(originalVueSource);
        }
        if (StringUtils.isEmpty(tableName)) {
            tableName = "tableName";
        }
        return tableName;
    }

    private String ensureLcFormTableName(String template, String tableName) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        Pattern p = Pattern.compile("<lc-form\\b([^>]*?)(/?)>", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String attrs = m.group(1);
            String selfClose = m.group(2);
            boolean hasTableName = Pattern.compile("\\b:?table-name\\b", Pattern.CASE_INSENSITIVE).matcher(attrs).find();
            if (!hasTableName) {
                m.appendReplacement(sb, "<lc-form table-name=\"" + tableName + "\"" + attrs + selfClose + ">");
            } else {
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String ensureLcListTableName(String template, String tableName) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        Pattern p = Pattern.compile("<(lc-list|LcList)\\b([^>]*?)(/?)>", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String componentTag = m.group(1);
            String attrs = m.group(2);
            String selfClose = m.group(3);
            boolean hasTableName = Pattern.compile("\\b:?table-name\\b", Pattern.CASE_INSENSITIVE).matcher(attrs).find();
            boolean hasFormPath = Pattern.compile("\\b:?form-?path\\b", Pattern.CASE_INSENSITIVE).matcher(attrs).find();
            
            if (!hasTableName || !hasFormPath) {
                StringBuilder replacement = new StringBuilder("<" + componentTag);
                if (!hasTableName) {
                    replacement.append(" table-name=\"").append(tableName).append("\"");
                }
                if (!hasFormPath) {
                    replacement.append(" form-path=\"/dynamic/").append(tableName).append("/form\"");
                }
                replacement.append(attrs).append(selfClose).append(">");
                m.appendReplacement(sb, replacement.toString());
            } else {
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String compileSfcPlaceholders(String template, String tableName, SysLcPageSource source) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        if (!template.contains("SFC_FIELD") 
                && !template.contains("SFC_DEFAULT_LIST") 
                && !template.contains("SFC_TREE_PLACEHOLDER")
                && !template.contains("SFC_SEARCH_FORM_PLACEHOLDER")
                && !template.contains("SFC_ACTION_BAR_PLACEHOLDER")) {
            return template;
        }

        SysLcModelTable table = null;
        if (StringUtils.isNotEmpty(tableName) && !"tableName".equals(tableName)) {
            table = modelService.getModelTableByTableName(tableName);
        }
        if (table == null && source != null && source.getModelId() != null) {
            table = modelService.getModelTableById(source.getModelId());
        }
        if (table == null) {
            return template;
        }

        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null || columns.isEmpty()) {
            return template;
        }

        String result = template;
        result = replaceSfcFields(result, table.getTableName(), columns);
        result = replaceSfcTreePlaceholder(result, table.getTableName(), columns);
        result = replaceSfcSearchForm(result, table.getTableName(), columns);
        result = replaceSfcActionBar(result, columns);
        result = replaceSfcDefaultList(result, table.getTableName(), columns);

        return result;
    }

    private String replaceSfcFields(String template, String tableName, List<SysLcModelColumn> columns) {
        Pattern pattern = Pattern.compile("<!--\\s*SFC_FIELD:\\s*(\\w+)\\s*-->");
        Matcher matcher = pattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String rawFieldName = matcher.group(1);
            String fieldName = rawFieldName;
            if (fieldName.startsWith(tableName + "_")) {
                fieldName = fieldName.substring(tableName.length() + 1);
            }
            
            SysLcModelColumn targetCol = null;
            for (SysLcModelColumn col : columns) {
                if (col.getColumnName().equalsIgnoreCase(fieldName)) {
                    targetCol = col;
                    break;
                }
            }
            
            if (targetCol != null) {
                String replacement = mapToElementTag(targetCol, tableName);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } else {
                String replacement = "<span v-if=\"isReadOnly\">{{ form." + fieldName + " }}</span>\n" +
                                     "<el-input v-else v-model=\"form." + fieldName + "\" placeholder=\"请输入\" />";
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String replaceSfcTreePlaceholder(String template, String tableName, List<SysLcModelColumn> columns) {
        Pattern pattern = Pattern.compile("<!--\\s*SFC_TREE_PLACEHOLDER:\\s*(\\w+)\\s*-->");
        Matcher matcher = pattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String rawFieldName = matcher.group(1);
            String fieldName = rawFieldName;
            if (fieldName.startsWith(tableName + "_")) {
                fieldName = fieldName.substring(tableName.length() + 1);
            }
            
            String treeHtml = "        <div class=\"head-container\">\n" +
                              "          <el-input v-model=\"treeFilterText\" placeholder=\"搜索内容\" clearable prefix-icon=\"Search\" style=\"margin-bottom: 20px\" />\n" +
                              "        </div>\n" +
                              "        <div class=\"head-container\">\n" +
                              "          <el-tree :data=\"" + fieldName + "Options\" :props=\"{ label: 'name', children: 'children' }\" :expand-on-click-node=\"false\" :filter-node-method=\"filterTreeNode\" ref=\"treeRef\" node-key=\"id\" highlight-current default-expand-all @node-click=\"handleTreeNodeClick\" />\n" +
                              "        </div>";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(treeHtml));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String resolveTreeFieldName(List<SysLcModelColumn> columns) {
        for (SysLcModelColumn col : columns) {
            if (col.getIsTree() != null && col.getIsTree() == 1) {
                return col.getColumnName();
            }
        }
        List<String> treeFieldTypes = Arrays.asList("radio", "select", "cascader", "tree-select");
        for (SysLcModelColumn col : columns) {
            if (col.getIsQuery() != null && col.getIsQuery() == 1
                    && treeFieldTypes.contains(col.getComponentType())) {
                return col.getColumnName();
            }
        }
        return null;
    }

    private String replaceSfcSearchForm(String template, String tableName, List<SysLcModelColumn> columns) {
        if (!template.contains("SFC_SEARCH_FORM_PLACEHOLDER")) {
            return template;
        }
        
        String treeFieldName = resolveTreeFieldName(columns);
        List<SysLcModelColumn> queryCols = new ArrayList<>();
        for (SysLcModelColumn col : columns) {
            if (col.getIsQuery() != null && col.getIsQuery() == 1) {
                if (treeFieldName == null || !col.getColumnName().equalsIgnoreCase(treeFieldName)) {
                    queryCols.add(col);
                }
            }
        }
        
        StringBuilder queryItemsHtml = new StringBuilder();
        boolean overflow = queryCols.size() > 4;
        for (int i = 0; i < queryCols.size(); i++) {
            SysLcModelColumn col = queryCols.get(i);
            if (overflow && i == 4) {
                queryItemsHtml.append("          <template v-if=\"searchExpanded\">\n");
            }
            queryItemsHtml.append("          <el-form-item label=\"").append(col.getColumnComment()).append("\" prop=\"").append(col.getColumnName()).append("\">\n")
                          .append(buildQueryControlHtml(col, "queryParams", true)).append("\n")
                          .append("          </el-form-item>\n");
            if (overflow && i == queryCols.size() - 1) {
                queryItemsHtml.append("          </template>\n");
            }
        }
        
        StringBuilder formHtml = new StringBuilder();
        formHtml.append("<el-form :model=\"queryParams\" ref=\"queryRef\" :inline=\"true\" v-show=\"showSearch\" class=\"query-form\">\n")
                .append(queryItemsHtml)
                .append("          <el-form-item>\n")
                .append("            <el-button type=\"primary\" icon=\"Search\" @click=\"handleQuery\">查询</el-button>\n")
                .append("            <el-button icon=\"Refresh\" @click=\"resetQuery\">重置</el-button>\n");
        
        if (overflow) {
            formHtml.append("            <el-button link type=\"primary\" @click=\"searchExpanded = !searchExpanded\">\n")
                    .append("              {{ searchExpanded ? '收起' : '展开' }}\n")
                    .append("              <el-icon class=\"el-icon--right\"><component :is=\"searchExpanded ? 'ArrowUp' : 'ArrowDown'\" /></el-icon>\n")
                    .append("            </el-button>\n");
        }
        formHtml.append("          </el-form-item>\n")
                .append("        </el-form>");
        
        return template.replace("<!-- SFC_SEARCH_FORM_PLACEHOLDER -->", formHtml.toString());
    }

    private String buildQueryControlHtml(SysLcModelColumn col, String bindPrefix, boolean compact) {
        String controlWidth = compact ? "200px" : "100%";
        String prop = col.getColumnName();
        String label = col.getColumnComment();
        String comp = col.getComponentType();
        
        if (comp != null && comp.contains("-range")) {
            return "            <el-date-picker v-model=\"" + bindPrefix + "." + prop + "_begin\" type=\"date\" placeholder=\"开始日期\" value-format=\"YYYY-MM-DD\" style=\"width:48%\" />\n" +
                   "            <span style=\"display:inline-block;width:4%;text-align:center\">至</span>\n" +
                   "            <el-date-picker v-model=\"" + bindPrefix + "." + prop + "_end\" type=\"date\" placeholder=\"结束日期\" value-format=\"YYYY-MM-DD\" style=\"width:48%\" />";
        }
        if ("date-picker".equals(comp) || "date".equals(comp) || (comp != null && comp.contains("date")) || (comp != null && comp.contains("time"))) {
            return "            <el-date-picker v-model=\"" + bindPrefix + "." + prop + "\" type=\"date\" placeholder=\"请选择" + label + "\" value-format=\"YYYY-MM-DD\" clearable style=\"width:" + controlWidth + "\" />";
        }
        if ("cascader".equals(comp)) {
            return "            <el-cascader v-model=\"" + bindPrefix + "." + prop + "\" :options=\"" + prop + "Options\" :props=\"{ label: 'name', value: 'id', children: 'children', emitPath: false }\" placeholder=\"请选择" + label + "\" clearable style=\"width:" + controlWidth + "\" />";
        }
        if ("tree-select".equals(comp)) {
            return "            <el-tree-select v-model=\"" + bindPrefix + "." + prop + "\" :data=\"" + prop + "Options\" :props=\"{ label: 'name', value: 'id', children: 'children' }\" placeholder=\"请选择" + label + "\" clearable style=\"width:" + controlWidth + "\" />";
        }
        List<String> remoteComponents = Arrays.asList("select", "radio", "checkbox-group", "transfer");
        if (remoteComponents.contains(comp)) {
            return "            <el-select v-model=\"" + bindPrefix + "." + prop + "\" placeholder=\"请选择" + label + "\" clearable style=\"width:" + controlWidth + "\">\n" +
                   "              <el-option v-for=\"opt in " + prop + "Options\" :key=\"opt.id\" :label=\"opt.name\" :value=\"opt.id\" />\n" +
                   "            </el-select>";
        }
        return "            <el-input v-model=\"" + bindPrefix + "." + prop + "\" placeholder=\"请输入" + label + "\" clearable @keyup.enter=\"handleQuery\" style=\"width:" + controlWidth + "\" />";
    }

    private String replaceSfcActionBar(String template, List<SysLcModelColumn> columns) {
        if (!template.contains("SFC_ACTION_BAR_PLACEHOLDER")) {
            return template;
        }
        
        boolean hasAuditStatus = false;
        for (SysLcModelColumn col : columns) {
            if ("audit_status".equalsIgnoreCase(col.getColumnName())) {
                hasAuditStatus = true;
                break;
            }
        }
        
        StringBuilder actionHtml = new StringBuilder();
        actionHtml.append("        <el-row :gutter=\"10\" class=\"mb8\">\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"primary\" plain icon=\"Plus\" @click=\"handleAdd\">新增</el-button>\n")
                  .append("          </el-col>\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"success\" plain icon=\"Edit\" :disabled=\"single\" @click=\"handleUpdate()\">修改</el-button>\n")
                  .append("          </el-col>\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"danger\" plain icon=\"Delete\" :disabled=\"multiple\" @click=\"handleDelete\">删除</el-button>\n")
                  .append("          </el-col>\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"info\" plain icon=\"CopyDocument\" :disabled=\"single\" @click=\"handleCopy()\">复制</el-button>\n")
                  .append("          </el-col>\n");
        
        if (hasAuditStatus) {
            actionHtml.append("          <el-col :span=\"1.5\">\n")
                      .append("            <el-button type=\"success\" plain icon=\"Promotion\" :disabled=\"multiple\" @click=\"handleBatchSubmitReview\">批量提审</el-button>\n")
                      .append("          </el-col>\n")
                      .append("          <el-col :span=\"1.5\">\n")
                      .append("            <el-button type=\"warning\" plain icon=\"Checked\" :disabled=\"multiple\" @click=\"handleBatchAudit\">批量审核</el-button>\n")
                      .append("          </el-col>\n");
        }
        
        actionHtml.append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"info\" plain icon=\"Upload\" @click=\"handleImport\">导入</el-button>\n")
                  .append("          </el-col>\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-dropdown @command=\"handleExport\">\n")
                  .append("              <el-button type=\"warning\" plain icon=\"Download\">\n")
                  .append("                导出<el-icon class=\"el-icon--right\"><ArrowDown /></el-icon>\n")
                  .append("              </el-button>\n")
                  .append("              <template #dropdown>\n")
                  .append("                <el-dropdown-menu>\n")
                  .append("                  <el-dropdown-item command=\"selected\" :disabled=\"multiple\">导出所选</el-dropdown-item>\n")
                  .append("                  <el-dropdown-item command=\"all\">导出全部</el-dropdown-item>\n")
                  .append("                </el-dropdown-menu>\n")
                  .append("              </template>\n")
                  .append("            </el-dropdown>\n")
                  .append("          </el-col>\n")
                  .append("          <el-col :span=\"1.5\">\n")
                  .append("            <el-button type=\"primary\" plain icon=\"Operation\" @click=\"batchDialogVisible = true\">批量操作</el-button>\n")
                  .append("          </el-col>\n")
                  .append("          <right-toolbar v-model:showSearch=\"showSearch\" @queryTable=\"getList\"></right-toolbar>\n")
                  .append("        </el-row>");
        
        return template.replace("<!-- SFC_ACTION_BAR_PLACEHOLDER -->", actionHtml.toString());
    }

    private String replaceSfcDefaultList(String template, String tableName, List<SysLcModelColumn> columns) {
        if (!template.contains("SFC_DEFAULT_LIST")) {
            return template;
        }
        
        boolean hasAuditStatus = false;
        for (SysLcModelColumn col : columns) {
            if ("audit_status".equalsIgnoreCase(col.getColumnName())) {
                hasAuditStatus = true;
                break;
            }
        }
        
        List<SysLcModelColumn> listCols = new ArrayList<>();
        for (SysLcModelColumn col : columns) {
            if (col.getIsList() != null && col.getIsList() == 1) {
                listCols.add(col);
            }
        }
        
        if (listCols.isEmpty()) {
            for (SysLcModelColumn col : columns) {
                if ("business".equals(col.getColumnCategory())) {
                    listCols.add(col);
                }
            }
        }
        
        StringBuilder tableColumnsHtml = new StringBuilder();
        if (!listCols.isEmpty()) {
            SysLcModelColumn firstCol = listCols.get(0);
            String dialogType = firstCol.getRelateType() != null ? firstCol.getRelateType() : "select";
            String firstColHtml;
            if ("input-relate".equals(firstCol.getComponentType())) {
                firstColHtml = "              <div @click=\"handleView(scope.row)\" style=\"cursor: pointer;\">\n" +
                               "                <RelatedField v-model=\"scope.row." + firstCol.getColumnName() + "\" table-name=\"" + tableName + "\" column-name=\"" + firstCol.getColumnName() + "\" dialog-type=\"" + dialogType + "\" show-type=\"title\" :disabled=\"true\" />\n" +
                               "              </div>";
            } else {
                firstColHtml = "              <el-button link type=\"primary\" @click=\"handleView(scope.row)\">{{ scope.row." + firstCol.getColumnName() + " }}</el-button>";
            }
            
            tableColumnsHtml.append("          <el-table-column label=\"").append(firstCol.getColumnComment()).append("\" align=\"center\" prop=\"").append(firstCol.getColumnName()).append("\">\n")
                            .append("            <template #default=\"scope\">\n")
                            .append(firstColHtml).append("\n")
                            .append("            </template>\n")
                            .append("          </el-table-column>\n");
            
            List<String> remoteComponents = Arrays.asList("select", "radio", "checkbox-group", "transfer", "cascader", "tree-select", "relate-dept");
            for (int i = 1; i < listCols.size(); i++) {
                SysLcModelColumn col = listCols.get(i);
                String name = col.getColumnName();
                String label = col.getColumnComment();
                String comp = col.getComponentType();
                
                String innerHtml = "";
                String widthAttr = "";
                if (remoteComponents.contains(comp)) {
                    innerHtml = "              <span>{{ getLabel(" + name + "Options, scope.row." + name + ") }}</span>";
                } else if ("city-select".equals(comp)) {
                    widthAttr = " width=\"180\"";
                    innerHtml = "              <city-select v-model=\"scope.row." + name + "\" :disabled=\"true\" />";
                } else if ("image-upload".equals(comp)) {
                    widthAttr = " width=\"120\"";
                    innerHtml = "              <image-upload v-model=\"scope.row." + name + "\" :disabled=\"true\" />";
                } else if ("upload".equals(comp)) {
                    widthAttr = " width=\"150\"";
                    innerHtml = "              <div v-if=\"scope.row." + name + "\">\n" +
                                "                <template v-if=\"Array.isArray(scope.row." + name + ")\">\n" +
                                "                  <div v-for=\"(file, idx) in scope.row." + name + "\" :key=\"idx\" style=\"margin-bottom: 5px;\">\n" +
                                "                    <template v-if=\"file.url && (file.url.includes('type=image') || /\\\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))\">\n" +
                                "                      <image-preview :src=\"file.url\" :width=\"40\" :height=\"40\" style=\"display:inline-block\" />\n" +
                                "                    </template>\n" +
                                "                    <el-button v-else link type=\"primary\" @click=\"handleFilePreview(file)\">{{ file.name }}</el-button>\n" +
                                "                  </div>\n" +
                                "                </template>\n" +
                                "                <span v-else>{{ scope.row." + name + " }}</span>\n" +
                                "              </div>";
                } else if ("input-relate".equals(comp) || "relate-user".equals(comp)) {
                    String dType = col.getRelateType() != null ? col.getRelateType() : "select";
                    widthAttr = " min-width=\"150\"";
                    innerHtml = "              <RelatedField v-model=\"scope.row." + name + "\" table-name=\"" + tableName + "\" column-name=\"" + name + "\" dialog-type=\"" + dType + "\" show-type=\"title\" :disabled=\"true\" />";
                } else {
                    tableColumnsHtml.append("          <el-table-column label=\"").append(label).append("\" align=\"center\" prop=\"").append(name).append("\" :show-overflow-tooltip=\"true\" />\n");
                    continue;
                }
                tableColumnsHtml.append("          <el-table-column label=\"").append(label).append("\" align=\"center\"").append(widthAttr).append(">\n")
                                .append("            <template #default=\"scope\">\n")
                                .append(innerHtml).append("\n")
                                .append("            </template>\n")
                                .append("          </el-table-column>\n");
            }
        }
        
        String flowColumnHtml = "";
        if (hasAuditStatus) {
            flowColumnHtml = "          <el-table-column label=\"审核状态\" align=\"center\" prop=\"audit_status\">\n" +
                             "            <template #default=\"scope\">\n" +
                             "              <el-tag v-if=\"scope.row.audit_status == '0' || !scope.row.audit_status\" type=\"info\">待提交</el-tag>\n" +
                             "              <el-tag v-else-if=\"scope.row.audit_status == '1'\" type=\"warning\">审核中</el-tag>\n" +
                             "              <el-tag v-else-if=\"scope.row.audit_status == '2'\" type=\"success\">已通过</el-tag>\n" +
                             "              <el-tag v-else-if=\"scope.row.audit_status == '3'\" type=\"danger\">已驳回</el-tag>\n" +
                             "            </template>\n" +
                             "          </el-table-column>\n";
        }
        
        String opsButtonsHtml;
        if (hasAuditStatus) {
            opsButtonsHtml = "              <el-button link type=\"primary\" icon=\"Edit\" @click=\"handleUpdate(scope.row)\" v-if=\"!['1', '2'].includes(scope.row.audit_status)\">修改</el-button>\n" +
                             "              <el-button link type=\"primary\" icon=\"CopyDocument\" @click=\"handleCopy(scope.row)\">复制</el-button>\n" +
                             "              <el-button link type=\"success\" icon=\"Promotion\" @click=\"handleSubmit(scope.row)\" v-if=\"scope.row.audit_status == '0' || !scope.row.audit_status\">提交审核</el-button>\n" +
                             "              <el-button link type=\"warning\" icon=\"Checked\" @click=\"handleAudit(scope.row)\" v-if=\"scope.row.audit_status == '1'\">审核</el-button>\n" +
                             "              <el-button link type=\"danger\" icon=\"Delete\" @click=\"handleDelete(scope.row)\" v-if=\"!['1', '2'].includes(scope.row.audit_status)\">删除</el-button>";
        } else {
            opsButtonsHtml = "              <el-button link type=\"primary\" icon=\"Edit\" @click=\"handleUpdate(scope.row)\">修改</el-button>\n" +
                             "              <el-button link type=\"primary\" icon=\"CopyDocument\" @click=\"handleCopy(scope.row)\">复制</el-button>\n" +
                             "              <el-button link type=\"danger\" icon=\"Delete\" @click=\"handleDelete(scope.row)\">删除</el-button>";
        }
        
        StringBuilder listHtml = new StringBuilder();
        listHtml.append("<el-table v-loading=\"loading\" :data=\"dataList\" @selection-change=\"handleSelectionChange\">\n")
                .append("          <el-table-column type=\"selection\" width=\"55\" align=\"center\" />\n")
                .append(tableColumnsHtml)
                .append(flowColumnHtml)
                .append("          <el-table-column label=\"操作\" fixed=\"right\" align=\"center\" class-name=\"small-padding fixed-width\" width=\"280\">\n")
                .append("            <template #default=\"scope\">\n")
                .append("              <el-button link type=\"primary\" icon=\"View\" @click=\"handleView(scope.row)\">查看</el-button>\n")
                .append(opsButtonsHtml).append("\n")
                .append("            </template>\n")
                .append("          </el-table-column>\n")
                .append("        </el-table>\n\n")
                .append("        <pagination v-show=\"total>0\" :total=\"total\" v-model:page=\"queryParams.pageNum\" v-model:limit=\"queryParams.pageSize\" @pagination=\"getList\" />");
        
        return template.replace("<!-- SFC_DEFAULT_LIST -->", listHtml.toString());
    }

    public static String mapToElementTag(SysLcModelColumn col, String tableName) {
        String component = col.getComponentType();
        if (StringUtils.isEmpty(component)) {
            component = "default";
        }
        String prop = "v-model=\"form." + col.getColumnName() + "\"";
        String value = "form." + col.getColumnName();
        String label = col.getColumnComment();
        String name = col.getColumnName();

        switch (component) {
            case "textarea":
                return "<div v-if=\"isReadOnly\" style=\"white-space: pre-wrap\">{{ " + value + " }}</div>\n" +
                       "<el-input v-else type=\"textarea\" " + prop + " :rows=\"3\" placeholder=\"请输入" + label + "\" />";
            case "input-number":
                return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n" +
                       "<el-input-number v-else " + prop + " placeholder=\"请输入" + label + "\" />";
            case "select":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-select v-else " + prop + " placeholder=\"请选择" + label + "\" style=\"width: 100%\">\n" +
                       "  <el-option v-for=\"item in " + name + "Options\" :key=\"item.id\" :label=\"item.name\" :value=\"item.id\" />\n" +
                       "</el-select>";
            case "cascader":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-cascader v-else " + prop + " :options=\"" + name + "Options\" :props=\"{ label: 'name', value: 'id', children: 'children', emitPath: false }\" placeholder=\"请选择" + label + "\" style=\"width: 100%\" />";
            case "tree-select":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-tree-select v-else " + prop + " :data=\"" + name + "Options\" :props=\"{ label: 'name', value: 'id', children: 'children' }\" placeholder=\"请选择" + label + "\" style=\"width: 100%\" />";
            case "radio":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-radio-group v-else " + prop + ">\n" +
                       "  <el-radio v-for=\"item in " + name + "Options\" :key=\"item.id\" :label=\"item.id\">{{ item.name }}</el-radio>\n" +
                       "</el-radio-group>";
            case "checkbox":
                return "<el-checkbox " + prop + " label=\"" + label + "\" :disabled=\"isReadOnly\" />";
            case "checkbox-group":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-checkbox-group v-else " + prop + ">\n" +
                       "  <el-checkbox v-for=\"item in " + name + "Options\" :key=\"item.id\" :label=\"item.id\">{{ item.name }}</el-checkbox>\n" +
                       "</el-checkbox-group>";
            case "switch":
                return "<el-switch " + prop + " :disabled=\"isReadOnly\" />";
            case "date-picker":
            case "date":
                return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n" +
                       "<el-date-picker v-else " + prop + " type=\"date\" placeholder=\"选择日期\" style=\"width: 100%\" />";
            case "time-picker":
                return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n" +
                       "<el-time-picker v-else " + prop + " placeholder=\"选择时间\" style=\"width: 100%\" />";
            case "time-select":
                return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n" +
                       "<el-time-select v-else " + prop + " placeholder=\"选择时间\" style=\"width: 100%\" />";
            case "rate":
                return "<el-rate " + prop + " :disabled=\"isReadOnly\" />";
            case "slider":
                return "<el-slider " + prop + " :disabled=\"isReadOnly\" />";
            case "color-picker":
                return "<el-color-picker " + prop + " :disabled=\"isReadOnly\" />";
            case "transfer":
                return "<div v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</div>\n" +
                       "<el-transfer v-else " + prop + " :data=\"" + name + "Options\" :props=\"{ label: 'name', key: 'id' }\" />";
            case "editor":
                return "<div v-if=\"isReadOnly\" v-html=\"" + value + "\" class=\"editor-content-view\"></div>\n" +
                       "<Editor v-else " + prop + " :min-height=\"500\" />";
            case "code-editor":
                return "<MonacoEditor " + prop + " language=\"javascript\" height=\"500px\" :read-only=\"isReadOnly\" />";
            case "input-relate":
            case "relate-user": {
                String dialogType = col.getRelateType();
                if (StringUtils.isEmpty(dialogType)) {
                    dialogType = "select";
                }
                String showType = "select".equals(dialogType) ? "title" : "table";
                return "<RelatedField " + prop + " table-name=\"" + tableName + "\" column-name=\"" + name + "\" dialog-type=\"" + dialogType + "\" show-type=\"" + showType + "\" placeholder=\"请选择" + label + "\" :disabled=\"isReadOnly\" />";
            }
            case "image-upload":
                return "<image-upload " + prop + " :action=\"getUploadAction('" + tableName + "')\" :disabled=\"isReadOnly\" />";
            case "audio":
                return "<audio-upload " + prop + " :action=\"getUploadAction('" + tableName + "')\" :disabled=\"isReadOnly\" />";
            case "video":
                return "<video-upload " + prop + " :action=\"getUploadAction('" + tableName + "')\" :disabled=\"isReadOnly\" />";
            case "upload":
                return "<file-upload " + prop + " :action=\"getUploadAction('" + tableName + "')\" :disabled=\"isReadOnly\" />";
            case "city-select":
                return "<city-select " + prop + " placeholder=\"请选择" + label + "\" :disabled=\"isReadOnly\" />";
            case "relate-dept":
                return "<span v-if=\"isReadOnly\">{{ getLabel(" + name + "Options, " + value + ") }}</span>\n" +
                       "<el-cascader v-else " + prop + " :options=\"" + name + "Options\" :props=\"{ label: 'label', value: 'id', children: 'children', emitPath: false }\" placeholder=\"请选择" + label + "\" style=\"width: 100%\" />";
            case "map":
                return "<map-select " + prop + " placeholder=\"请选择" + label + "\" :disabled=\"isReadOnly\" />";
            case "default":
            default:
                return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n" +
                       "<el-input v-else " + prop + " placeholder=\"请输入" + label + "\" />";
        }
    }

    private String assembleVueFromParts(String template, String script, String style) {
        String finalTemplate = "<template>\n" + template + "\n</template>";
        String finalScript = "<script setup>\n" + script + "\n</script>";
        return finalTemplate + "\n\n" + finalScript + (StringUtils.isNotEmpty(style) ? "\n\n" + style : "");
    }
}