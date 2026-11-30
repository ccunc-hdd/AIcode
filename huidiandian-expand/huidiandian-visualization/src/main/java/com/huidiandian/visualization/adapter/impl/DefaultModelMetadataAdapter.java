package com.huidiandian.visualization.adapter.impl;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 默认模型元数据适配器实现
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class DefaultModelMetadataAdapter implements IModelMetadataAdapter {

    private static final Logger log = LoggerFactory.getLogger(DefaultModelMetadataAdapter.class);

    private final JdbcTemplate jdbcTemplate;

    public DefaultModelMetadataAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public String getTableNameByModuleId(String moduleId) {
        if (StringUtils.isEmpty(moduleId)) {
            return "";
        }
        try {
            String sql = "SELECT table_name FROM sys_lc_model_table WHERE id = ? LIMIT 1";
            List<String> list = jdbcTemplate.queryForList(sql, String.class, moduleId);
            if (!list.isEmpty()) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.debug("从 sys_lc_model_table 查询表名跳过: {}", e.getMessage());
        }
        return moduleId;
    }

    @Override
    public List<ModelFieldVO> listColumns(String moduleId, String tableName) {
        List<ModelFieldVO> result = new ArrayList<>();
        if (StringUtils.isEmpty(moduleId) && StringUtils.isEmpty(tableName)) {
            return result;
        }

        String realTableId = moduleId;
        String realTableName = tableName;

        // 1. 尝试从 sys_lc_model_table 定位真实模型表 tableId 与物理表名
        try {
            String findTableSql = "SELECT id, table_name FROM sys_lc_model_table " +
                    "WHERE (id = ? OR table_name = ? OR module_name = ?) AND del_flag = '0' LIMIT 1";
            List<Map<String, Object>> tableList = jdbcTemplate.queryForList(findTableSql, moduleId, moduleId, moduleId);
            if (!tableList.isEmpty()) {
                Map<String, Object> tRow = tableList.get(0);
                realTableId = String.valueOf(tRow.get("id"));
                if (StringUtils.isEmpty(realTableName) && tRow.get("table_name") != null) {
                    realTableName = String.valueOf(tRow.get("table_name"));
                }
            }
        } catch (Exception e) {
            log.warn("从 sys_lc_model_table 定位表信息异常: {}", e.getMessage());
        }

        if (StringUtils.isEmpty(realTableName) && StringUtils.isNotEmpty(moduleId) && !moduleId.matches("\\d+")) {
            realTableName = moduleId;
        }

        // 2. 先从 sys_lc_model_column 查询低代码已配置字段，存入 Map 供合并增强
        Map<String, ModelFieldVO> lcColumnMap = new java.util.LinkedHashMap<>();
        if (StringUtils.isNotEmpty(realTableId)) {
            try {
                String sql = "SELECT id, column_name, column_comment, column_type, component_type, " +
                        "option_type, options, is_required, sort_order, span " +
                        "FROM sys_lc_model_column WHERE table_id = ? AND del_flag = '0' ORDER BY sort_order ASC, id ASC";
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, realTableId);
                for (Map<String, Object> row : rows) {
                    String colName = (String) row.get("column_name");
                    if (StringUtils.isEmpty(colName)) {
                        continue;
                    }
                    ModelFieldVO vo = new ModelFieldVO();
                    vo.setId(String.valueOf(row.get("id")));
                    vo.setColumnName(colName);
                    String comment = (String) row.get("column_comment");
                    vo.setNameDisplay(StringUtils.isNotEmpty(comment) ? comment : colName);
                    String rawCompType = (String) row.get("component_type");
                    String colType = (String) row.get("column_type");
                    vo.setComponentType(rawCompType);
                    vo.setColumnType(colType);
                    vo.setDisplayType(resolveComponentType(rawCompType, colType, colName));
                    vo.setOptionType((String) row.get("option_type"));
                    vo.setOptions((String) row.get("options"));
                    Object req = row.get("is_required");
                    vo.setRequired("1".equals(String.valueOf(req)) ? 1 : 0);
                    Object sortObj = row.get("sort_order");
                    vo.setSn(sortObj instanceof Number ? ((Number) sortObj).intValue() : 20);
                    Object spanObj = row.get("span");
                    if (spanObj instanceof Number) {
                        vo.setSpan(((Number) spanObj).intValue());
                    }
                    lcColumnMap.put(colName.toLowerCase(), vo);
                }
            } catch (Exception e) {
                log.warn("从 sys_lc_model_column 查询列元数据异常: {}", e.getMessage());
            }
        }

        // 3. 核心：从 information_schema 查询该物理表当前所有的真实原生物理字段
        boolean hasPhysicalColumns = false;
        if (StringUtils.isNotEmpty(realTableName)) {
            try {
                String fallbackSql = "SELECT column_name, column_comment, data_type, is_nullable, column_key " +
                        "FROM information_schema.columns " +
                        "WHERE table_schema = DATABASE() AND table_name = ? ORDER BY ordinal_position ASC";
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(fallbackSql, realTableName);
                if (!rows.isEmpty()) {
                    hasPhysicalColumns = true;
                    int autoSn = 10;
                    for (Map<String, Object> row : rows) {
                        String colName = (String) row.get("column_name");
                        if (StringUtils.isEmpty(colName)) {
                            continue;
                        }
                        String colKey = colName.toLowerCase();
                        String comment = (String) row.get("column_comment");
                        String dataType = (String) row.get("data_type");

                        // 3.1 若低代码配置中已有该字段，以低代码增强配置为准（如精细的组件类型、自定义展示名）
                        if (lcColumnMap.containsKey(colKey)) {
                            ModelFieldVO vo = lcColumnMap.remove(colKey);
                            if (StringUtils.isEmpty(vo.getNameDisplay()) || vo.getNameDisplay().equalsIgnoreCase(colName)) {
                                if (StringUtils.isNotEmpty(comment)) {
                                    vo.setNameDisplay(comment);
                                } else {
                                    vo.setNameDisplay(formatCommonFieldName(colName));
                                }
                            }
                            if (StringUtils.isEmpty(vo.getColumnType())) {
                                vo.setColumnType(dataType);
                            }
                            result.add(vo);
                        } else {
                            // 3.2 低代码未录入的真实物理字段（如主键 id、创建时间等物理列），全量补齐展示
                            ModelFieldVO vo = new ModelFieldVO();
                            vo.setId(colName);
                            vo.setColumnName(colName);
                            if (StringUtils.isNotEmpty(comment)) {
                                vo.setNameDisplay(comment);
                            } else {
                                vo.setNameDisplay(formatCommonFieldName(colName));
                            }
                            vo.setColumnType(dataType);
                            String compType = resolveComponentType(null, dataType, colName);
                            vo.setComponentType(compType);
                            vo.setDisplayType(compType);
                            String colPrimaryKey = (String) row.get("column_key");
                            vo.setRequired("PRI".equalsIgnoreCase(colPrimaryKey) ? 1 : 0);
                            vo.setSn(autoSn);
                            autoSn += 5;
                            result.add(vo);
                        }
                    }
                }
            } catch (Exception ex) {
                log.warn("从 information_schema 查询列元数据异常: {}", ex.getMessage());
            }
        }

        // 4. 若物理表未查到（例如模型尚未实际建物理表），直接返回低代码配置字段保底
        if (!hasPhysicalColumns && !lcColumnMap.isEmpty()) {
            result.addAll(lcColumnMap.values());
        } else if (hasPhysicalColumns && !lcColumnMap.isEmpty()) {
            // 如果还有低代码专有的虚拟计算字段未对应到物理列，也追加到末尾
            result.addAll(lcColumnMap.values());
        }

        return result;
    }

    /**
     * 针对常见原生审计/系统字段提供友好的默认展示名
     */
    private String formatCommonFieldName(String columnName) {
        if (StringUtils.isEmpty(columnName)) {
            return "";
        }
        String lower = columnName.toLowerCase();
        switch (lower) {
            case "id":
                return "主键ID";
            case "create_by":
                return "创建者";
            case "create_time":
                return "创建时间";
            case "update_by":
                return "更新者";
            case "update_time":
                return "更新时间";
            case "remark":
                return "备注";
            case "del_flag":
                return "删除标志";
            case "status":
                return "状态";
            case "version":
                return "版本号";
            default:
                return columnName;
        }
    }

    @Override
    public void syncColumnRules(String moduleId, List<ModelFieldVO> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }
        try {
            for (ModelFieldVO col : columns) {
                if (StringUtils.isNotEmpty(col.getId())) {
                    String updateSql = "UPDATE sys_lc_model_column SET sort_order = ? WHERE id = ?";
                    jdbcTemplate.update(updateSql, col.getSn(), col.getId());
                }
            }
        } catch (Exception e) {
            log.warn("回写列规则提示: {}", e.getMessage());
        }
    }

    /**
     * 将低代码组件类型或原生字段数据类型解析为可视化设计器规范的字段组件类型
     *
     * @param componentType 低代码模型配置的组件类型（若有）
     * @param dataType      物理字段数据类型（如 VARCHAR, INT, DATETIME 等）
     * @param columnName    字段名（用于智能推断常见系统/业务字段类型）
     * @return 可视化设计器标准组件 displayType（如 rate, input, textarea, input-number, date-picker, datetime, select 等）
     */
    private String resolveComponentType(String componentType, String dataType, String columnName) {
        if (StringUtils.isNotEmpty(componentType)) {
            String ct = componentType.trim().toLowerCase();
            if ("rate".equals(ct) || ct.contains("star") || ct.contains("score") || ct.contains("grade")) {
                return "rate";
            }
            if (ct.contains("textarea") || ct.contains("clob") || "text".equals(ct)) {
                return "textarea";
            }
            if (ct.contains("number") || "digit".equals(ct) || "int".equals(ct) || "float".equals(ct) || "decimal".equals(ct)) {
                return "input-number";
            }
            if (ct.contains("editor") || ct.contains("richtext")) {
                return "editor";
            }
            if (ct.contains("color")) {
                return "color-picker";
            }
            if (ct.contains("slider")) {
                return "slider";
            }
            if (ct.contains("switch") || ct.contains("toggle")) {
                return "switch";
            }
            if (ct.contains("cascader")) {
                return "cascader";
            }
            if (ct.contains("select")) {
                return "select";
            }
            if (ct.contains("radio")) {
                return "radio";
            }
            if (ct.contains("checkbox")) {
                return "checkbox";
            }
            if (ct.contains("datetime")) {
                return "datetime";
            }
            if (ct.contains("date")) {
                return "date-picker";
            }
            if (ct.contains("time-picker") || ct.contains("time_picker")) {
                return "time-picker";
            }
            if (ct.contains("time-select") || ct.contains("time_select")) {
                return "time-select";
            }
            if (ct.contains("img") || ct.contains("image") || ct.contains("picture")) {
                return "image-upload";
            }
            if (ct.contains("file") || ct.contains("upload") || ct.contains("attachment")) {
                return "upload";
            }
            if (ct.contains("audio")) {
                return "audio";
            }
            if (ct.contains("video")) {
                return "video";
            }
            if (ct.contains("user")) {
                return "relate-user";
            }
            if (ct.contains("dept")) {
                return "relate-dept";
            }
            if (ct.contains("city")) {
                return "city-select";
            }
            if (ct.contains("map")) {
                return "map";
            }
            if (ct.contains("tree")) {
                return "tree";
            }
            if (ct.contains("sign")) {
                return "sign";
            }
            if (ct.contains("autonumber")) {
                return "autonumber";
            }
            if (ct.contains("keyword")) {
                return "keywords";
            }
            if (ct.contains("remark")) {
                return "remark";
            }
            if (ct.contains("link")) {
                return "link";
            }
            if (ct.contains("input") || ct.contains("string") || ct.contains("varchar")) {
                return "input";
            }
            return ct;
        }

        // 若未配置组件类型，根据数据类型与列名智能推导默认组件类型
        String lowerCol = StringUtils.isNotEmpty(columnName) ? columnName.toLowerCase() : "";
        String lowerType = StringUtils.isNotEmpty(dataType) ? dataType.toLowerCase() : "";

        if (lowerCol.contains("time") || lowerCol.contains("date") || lowerType.contains("datetime") || lowerType.contains("timestamp")) {
            return "datetime";
        }
        if (lowerType.contains("date")) {
            return "date-picker";
        }
        if (lowerType.contains("text") || lowerType.contains("blob") || lowerType.contains("clob")) {
            return "textarea";
        }
        if (lowerCol.startsWith("is_") || lowerCol.startsWith("has_")) {
            return "switch";
        }
        if (lowerCol.contains("user_id") || "create_by".equals(lowerCol) || "update_by".equals(lowerCol)) {
            return "relate-user";
        }
        if (lowerCol.contains("dept_id")) {
            return "relate-dept";
        }
        if (lowerType.contains("int") || lowerType.contains("decimal") || lowerType.contains("float") || lowerType.contains("double") || lowerType.contains("numeric")) {
            return "input-number";
        }

        return "input";
    }
}
