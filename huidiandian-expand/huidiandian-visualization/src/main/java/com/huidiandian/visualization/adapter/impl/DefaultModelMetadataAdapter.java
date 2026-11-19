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
        try {
            String sql = "SELECT id, column_name, column_comment, component_type, default_value, is_required, sort " +
                    "FROM sys_lc_model_column WHERE (table_id = ? OR table_name = ?) AND del_flag = '0' ORDER BY sort ASC";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, moduleId, tableName);
            for (Map<String, Object> row : rows) {
                ModelFieldVO vo = new ModelFieldVO();
                vo.setId(String.valueOf(row.get("id")));
                vo.setColumnName((String) row.get("column_name"));
                String comment = (String) row.get("column_comment");
                vo.setNameDisplay(StringUtils.isNotEmpty(comment) ? comment : vo.getColumnName());
                vo.setDisplayType(mapComponentType((String) row.get("component_type")));
                vo.setDefaultValue((String) row.get("default_value"));
                Object req = row.get("is_required");
                vo.setRequired("1".equals(String.valueOf(req)) ? 1 : 0);
                Object sortObj = row.get("sort");
                vo.setSn(sortObj instanceof Number ? ((Number) sortObj).intValue() : 20);
                result.add(vo);
            }
            if (!result.isEmpty()) {
                return result;
            }
        } catch (Exception e) {
            log.debug("从 sys_lc_model_column 查询元数据跳过，尝试降级从 information_schema 查询: {}", e.getMessage());
        }

        if (StringUtils.isNotEmpty(tableName)) {
            try {
                String fallbackSql = "SELECT column_name, column_comment, data_type FROM information_schema.columns " +
                        "WHERE table_schema = DATABASE() AND table_name = ? ORDER BY ordinal_position ASC";
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(fallbackSql, tableName);
                int sn = 10;
                for (Map<String, Object> row : rows) {
                    ModelFieldVO vo = new ModelFieldVO();
                    vo.setId(String.valueOf(row.get("column_name")));
                    vo.setColumnName((String) row.get("column_name"));
                    String comment = (String) row.get("column_comment");
                    vo.setNameDisplay(StringUtils.isNotEmpty(comment) ? comment : vo.getColumnName());
                    vo.setDisplayType(mapDataType((String) row.get("data_type")));
                    vo.setSn(sn);
                    sn += 5;
                    result.add(vo);
                }
            } catch (Exception ex) {
                log.warn("从 information_schema 查询列元数据异常: {}", ex.getMessage());
            }
        }

        return result;
    }

    @Override
    public void syncColumnRules(String moduleId, List<ModelFieldVO> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }
        try {
            for (ModelFieldVO col : columns) {
                if (StringUtils.isNotEmpty(col.getId())) {
                    String updateSql = "UPDATE sys_lc_model_column SET sort = ? WHERE id = ?";
                    jdbcTemplate.update(updateSql, col.getSn(), col.getId());
                }
            }
        } catch (Exception e) {
            log.warn("回写列规则提示: {}", e.getMessage());
        }
    }

    private String mapComponentType(String componentType) {
        if (StringUtils.isEmpty(componentType)) {
            return "string";
        }
        return componentType.toLowerCase();
    }

    private String mapDataType(String dataType) {
        if (StringUtils.isEmpty(dataType)) {
            return "string";
        }
        String dt = dataType.toLowerCase();
        if (dt.contains("int")) {
            return "int";
        } else if (dt.contains("decimal") || dt.contains("float") || dt.contains("double")) {
            return "float";
        } else if (dt.contains("date") || dt.contains("time")) {
            return "date";
        } else if (dt.contains("text")) {
            return "text";
        }
        return "string";
    }
}
