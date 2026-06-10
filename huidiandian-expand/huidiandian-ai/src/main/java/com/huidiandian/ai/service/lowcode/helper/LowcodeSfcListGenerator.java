package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;

/**
 * 默认列表表格 HTML 生成，对齐 sfc-generator/builder/pc-list.js 列渲染规则。
 */
@Component
public class LowcodeSfcListGenerator {

    private static final Set<String> REMOTE_DATA_COMPONENTS = Set.of(
            "select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group", "dept");

    public String buildDefaultTableBlock(SysLcModelTable table, List<SysLcModelColumn> columns) {
        List<SysLcModelColumn> listCols = columns.stream()
                .filter(c -> c.getIsList() != null && c.getIsList() == 1)
                .collect(Collectors.toList());
        if (listCols.isEmpty()) {
            listCols = columns.stream()
                    .filter(c -> "business".equals(c.getColumnCategory()))
                    .collect(Collectors.toList());
        }
        boolean isFlow = table != null && "1".equals(table.getIsWorkflowEnabled());
        String tableName = table != null ? table.getTableName() : "lc_unknown";
        StringBuilder sb = new StringBuilder();
        sb.append("        <el-table v-loading=\"loading\" :data=\"dataList\" @selection-change=\"handleSelectionChange\">\n");
        sb.append("          <el-table-column type=\"selection\" width=\"55\" align=\"center\" />\n");
        if (!listCols.isEmpty()) {
            SysLcModelColumn firstCol = listCols.get(0);
            sb.append(buildFirstColumn(tableName, firstCol));
            for (int i = 1; i < listCols.size(); i++) {
                sb.append(buildColumn(tableName, listCols.get(i)));
            }
        }
        if (isFlow) {
            sb.append("          <el-table-column label=\"审核状态\" align=\"center\" prop=\"audit_status\">\n");
            sb.append("            <template #default=\"scope\">\n");
            sb.append("              <el-tag v-if=\"scope.row.audit_status == '0' || !scope.row.audit_status\" type=\"info\">待提交</el-tag>\n");
            sb.append("              <el-tag v-else-if=\"scope.row.audit_status == '1'\" type=\"warning\">审核中</el-tag>\n");
            sb.append("              <el-tag v-else-if=\"scope.row.audit_status == '2'\" type=\"success\">已通过</el-tag>\n");
            sb.append("              <el-tag v-else-if=\"scope.row.audit_status == '3'\" type=\"danger\">已驳回</el-tag>\n");
            sb.append("            </template>\n");
            sb.append("          </el-table-column>\n");
        }
        sb.append("          <el-table-column label=\"操作\" fixed=\"right\" align=\"center\" class-name=\"small-padding fixed-width\" width=\"200\">\n");
        sb.append("            <template #default=\"scope\">\n");
        sb.append("              <el-button link type=\"primary\" icon=\"View\" @click=\"handleView(scope.row)\">查看</el-button>\n");
        if (isFlow) {
            sb.append("              <el-button link type=\"primary\" icon=\"Edit\" @click=\"handleUpdate(scope.row)\" v-if=\"!['1', '2'].includes(scope.row.audit_status)\">修改</el-button>\n");
            sb.append("              <el-button link type=\"danger\" icon=\"Delete\" @click=\"handleDelete(scope.row)\" v-if=\"!['1', '2'].includes(scope.row.audit_status)\">删除</el-button>\n");
        } else {
            sb.append("              <el-button link type=\"primary\" icon=\"Edit\" @click=\"handleUpdate(scope.row)\">修改</el-button>\n");
            sb.append("              <el-button link type=\"danger\" icon=\"Delete\" @click=\"handleDelete(scope.row)\">删除</el-button>\n");
        }
        sb.append("            </template>\n");
        sb.append("          </el-table-column>\n");
        sb.append("        </el-table>\n");
        sb.append("        <pagination v-show=\"total>0\" :total=\"total\" v-model:page=\"queryParams.pageNum\" v-model:limit=\"queryParams.pageSize\" @pagination=\"getList\" />\n");
        return sb.toString();
    }

    public String buildLcDynamicListBlock(String markerId, SysLcModelTable table, List<SysLcModelColumn> columns) {
        String tableName = table != null ? table.getTableName() : "lc_unknown";
        String desc = table != null && StringUtils.isNotEmpty(table.getTableComment())
                ? table.getTableComment() : tableName;
        return "<!-- LC_DYNAMIC_START: " + markerId + " -->\n"
                + "          <div data-lc-type=\"table\" data-lc-table=\"" + tableName + "\" data-lc-desc=\"" + desc + "\">\n"
                + buildDefaultTableBlock(table, columns)
                + "          </div>\n"
                + "          <!-- LC_DYNAMIC_END -->";
    }

    /**
     * 子表默认列表：按 {@code varPrefix} 绑定 {prefix}List/get{Cap}List/{prefix}QueryParams 等子表变量，
     * 含「新增 + 修改/删除 + 勾选批量删除」，不含左树与高级查询。
     */
    public String buildSubTableBlock(SysLcModelTable table, List<SysLcModelColumn> columns, String varPrefix) {
        List<SysLcModelColumn> listCols = columns.stream()
                .filter(c -> c.getIsList() != null && c.getIsList() == 1)
                .collect(Collectors.toList());
        if (listCols.isEmpty()) {
            listCols = columns.stream()
                    .filter(c -> "business".equals(c.getColumnCategory()))
                    .collect(Collectors.toList());
        }
        String tableName = table != null ? table.getTableName() : "lc_unknown";
        String prefix = StringUtils.isNotEmpty(varPrefix) ? varPrefix : "item";
        String cap = capitalize(prefix);
        String listVar = prefix + "List";
        String totalVar = prefix + "Total";
        String loadingVar = prefix + "Loading";
        String queryVar = prefix + "QueryParams";
        String selectedVar = "selected" + cap + "List";
        String getMethod = "get" + cap + "List";
        String addMethod = "handleAdd" + cap;
        String editMethod = "handleEdit" + cap;
        String deleteMethod = "handleDelete" + cap;
        String batchDeleteMethod = "handleBatchDelete" + cap;
        String selectionMethod = "handle" + cap + "SelectionChange";
        StringBuilder sb = new StringBuilder();
        sb.append("        <div class=\"sub-table-toolbar\" style=\"margin-bottom: 10px;\">\n");
        sb.append("          <el-button type=\"primary\" icon=\"Plus\" @click=\"" + addMethod + "\">新增</el-button>\n");
        sb.append("          <el-button type=\"danger\" icon=\"Delete\" :disabled=\"!" + selectedVar + " || !"
                + selectedVar + ".length\" @click=\"" + batchDeleteMethod + "\">删除</el-button>\n");
        sb.append("        </div>\n");
        sb.append("        <el-table v-loading=\"" + loadingVar + "\" :data=\"" + listVar
                + "\" @selection-change=\"" + selectionMethod + "\">\n");
        sb.append("          <el-table-column type=\"selection\" width=\"55\" align=\"center\" />\n");
        for (SysLcModelColumn col : listCols) {
            sb.append(buildColumn(tableName, col));
        }
        sb.append("          <el-table-column label=\"操作\" fixed=\"right\" align=\"center\" class-name=\"small-padding fixed-width\" width=\"160\">\n");
        sb.append("            <template #default=\"scope\">\n");
        sb.append("              <el-button link type=\"primary\" icon=\"Edit\" @click=\"" + editMethod
                + "(scope.row)\">修改</el-button>\n");
        sb.append("              <el-button link type=\"danger\" icon=\"Delete\" @click=\"" + deleteMethod
                + "(scope.row)\">删除</el-button>\n");
        sb.append("            </template>\n");
        sb.append("          </el-table-column>\n");
        sb.append("        </el-table>\n");
        sb.append("        <pagination v-show=\"" + totalVar + ">0\" :total=\"" + totalVar
                + "\" v-model:page=\"" + queryVar + ".pageNum\" v-model:limit=\"" + queryVar
                + ".pageSize\" @pagination=\"" + getMethod + "\" />\n");
        return sb.toString();
    }

    public String buildLcDynamicSubTableBlock(String markerId, SysLcModelTable table,
            List<SysLcModelColumn> columns, String varPrefix) {
        String tableName = table != null ? table.getTableName() : "lc_unknown";
        String desc = table != null && StringUtils.isNotEmpty(table.getTableComment())
                ? table.getTableComment() : tableName;
        return "<!-- LC_DYNAMIC_START: " + markerId + " -->\n"
                + "          <div data-lc-type=\"table\" data-lc-table=\"" + tableName + "\" data-lc-desc=\"" + desc + "\">\n"
                + buildSubTableBlock(table, columns, varPrefix)
                + "          </div>\n"
                + "          <!-- LC_DYNAMIC_END -->";
    }

    private String capitalize(String s) {
        if (StringUtils.isEmpty(s)) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String buildFirstColumn(String tableName, SysLcModelColumn col) {
        String label = col.getColumnComment();
        String inner;
        if ("input-relate".equals(col.getComponentType())) {
            String dialogType = StringUtils.isNotEmpty(col.getRelateType()) ? col.getRelateType() : "select";
            String showType = "select".equals(dialogType) ? "title" : "table";
            inner = "              <div @click=\"handleView(scope.row)\" style=\"cursor: pointer;\">\n"
                    + "                <RelatedField v-model=\"scope.row." + col.getColumnName()
                    + "\" table-name=\"" + tableName + "\" column-name=\"" + col.getColumnName()
                    + "\" dialog-type=\"" + dialogType + "\" show-type=\"" + showType + "\" :disabled=\"true\" />\n"
                    + "              </div>";
        } else {
            inner = "              <el-button link type=\"primary\" @click=\"handleView(scope.row)\">{{ scope.row."
                    + col.getColumnName() + " }}</el-button>";
        }
        return "          <el-table-column label=\"" + label + "\" align=\"center\" prop=\"" + col.getColumnName() + "\">\n"
                + "            <template #default=\"scope\">\n" + inner + "\n"
                + "            </template>\n          </el-table-column>\n";
    }

    private String buildColumn(String tableName, SysLcModelColumn col) {
        String label = col.getColumnComment();
        String component = col.getComponentType();
        if (REMOTE_DATA_COMPONENTS.contains(component)) {
            return "          <el-table-column label=\"" + label + "\" align=\"center\">\n"
                    + "            <template #default=\"scope\">\n"
                    + "              <span>{{ getLabel(" + col.getColumnName() + "Options, scope.row."
                    + col.getColumnName() + ") }}</span>\n"
                    + "            </template>\n          </el-table-column>\n";
        }
        if ("input-relate".equals(component)) {
            String dialogType = StringUtils.isNotEmpty(col.getRelateType()) ? col.getRelateType() : "select";
            String showType = "select".equals(dialogType) ? "title" : "table";
            return "          <el-table-column label=\"" + label + "\" align=\"center\" min-width=\"150\">\n"
                    + "            <template #default=\"scope\">\n"
                    + "              <RelatedField v-model=\"scope.row." + col.getColumnName()
                    + "\" table-name=\"" + tableName + "\" column-name=\"" + col.getColumnName()
                    + "\" dialog-type=\"" + dialogType + "\" show-type=\"" + showType + "\" :disabled=\"true\" />\n"
                    + "            </template>\n          </el-table-column>\n";
        }
        if ("image-upload".equals(component) || "upload".equals(component)) {
            return "          <el-table-column label=\"" + label + "\" align=\"center\" width=\"120\">\n"
                    + "            <template #default=\"scope\">\n"
                    + "              <span>{{ scope.row." + col.getColumnName() + " }}</span>\n"
                    + "            </template>\n          </el-table-column>\n";
        }
        return "          <el-table-column label=\"" + label + "\" align=\"center\" prop=\"" + col.getColumnName()
                + "\" :show-overflow-tooltip=\"true\" />\n";
    }
}
