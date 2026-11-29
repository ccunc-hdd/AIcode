package com.huidiandian.visualization.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 可视化设计器模型字段自动创建与同步服务
 * <p>
 * 规则：
 * 1. 从组件库拖入的输入组件、选择组件、文件与媒体组件、业务与关联组件，自动在业务模型表中新建数据库物理字段与元数据；
 * 2. 从模型字段拖入的组件（fromModel == true），直接复用现有物理列，坚决不创建、不重复修改数据库表字段。
 *
 * @author huidiandian
 * @date 2026-11-21
 */
@Service
public class VisualizationModelFieldSyncService {

    private static final Logger log = LoggerFactory.getLogger(VisualizationModelFieldSyncService.class);

    private static final Pattern VALID_COLUMN_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{0,63}$");

    /**
     * 需要在模型物理表中创建数据库字段的四大类组件类型集合
     */
    private static final Set<String> FIELD_COMPONENT_TYPES = new HashSet<>(Arrays.asList(
            // 1. 输入组件
            "input", "string", "textarea", "text", "input-number", "number", "editor", "remark",
            // 2. 选择组件
            "select", "radio", "checkbox", "checkbox-group", "cascader", "switch", "rate",
            "slider", "color-picker", "transfer", "date-picker", "time-picker", "time-select",
            // 3. 文件与媒体
            "upload", "image-upload", "file", "audio", "video",
            // 4. 业务与关联
            "input-relate", "related", "relate-user", "user-select", "relate-dept", "dept-select",
            "city-select", "map"
    ));

    private final JdbcTemplate jdbcTemplate;

    public VisualizationModelFieldSyncService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 根据可视化模板配置同步创建数据库字段
     *
     * @param template 可视化模板实体
     * @return 成功新建或同步的字段数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int syncModelFieldsFromConfigs(SysVisualizationTemplate template) {
        if (template == null || StringUtils.isEmpty(template.getConfigs())) {
            return 0;
        }

        String moduleId = template.getModuleId();
        if (StringUtils.isEmpty(moduleId)) {
            log.debug("模板[{}]未关联业务模型，跳过字段同步", template.getId());
            return 0;
        }

        // 1. 定位关联的模型表 table_id 与物理表名 table_name
        Map<String, Object> modelTable = findModelTable(moduleId);
        if (modelTable == null || modelTable.get("table_name") == null) {
            log.warn("无法定位业务模型[{}]对应的物理表信息，跳过物理字段创建", moduleId);
            return 0;
        }

        Long tableId = ((Number) modelTable.get("id")).longValue();
        String tableName = String.valueOf(modelTable.get("table_name")).trim();

        // 2. 解析 configs 并递归扫描所有组件
        JSONObject configObj;
        try {
            configObj = JSONObject.parseObject(template.getConfigs());
        } catch (Exception e) {
            log.warn("解析模板[{}] configs JSON 失败: {}", template.getId(), e.getMessage());
            return 0;
        }

        List<JSONObject> allComponents = new ArrayList<>();
        if (configObj.containsKey("layout")) {
            collectComponents(configObj.getJSONArray("layout"), allComponents);
        }
        if (configObj.containsKey("html")) {
            collectComponents(configObj.getJSONArray("html"), allComponents);
        }

        int createdCount = 0;
        int currentMaxSort = getMaxSortOrder(tableId);

        // 3. 逐一审计组件，识别需要新建物理列的项
        for (JSONObject comp : allComponents) {
            // 【核心规则 1】：从模型字段拖入的组件（fromModel == true）坚决不创建数据库字段
            Boolean fromModel = comp.getBoolean("fromModel");
            if (Boolean.TRUE.equals(fromModel)) {
                log.debug("组件[{}]来自现有模型字段，跳过物理字段新建", comp.getString("columnName"));
                continue;
            }

            String displayType = comp.getString("displayType");
            Boolean isNewColumn = comp.getBoolean("isNewColumn");

            // 判断是否属于需要新建数据库表字段的组件（从组件库拖入的四大类组件）
            boolean isNeedCreate = Boolean.TRUE.equals(isNewColumn)
                    || (displayType != null && FIELD_COMPONENT_TYPES.contains(displayType.toLowerCase()));

            if (!isNeedCreate) {
                continue;
            }

            String rawColumnName = comp.getString("columnName");
            if (StringUtils.isEmpty(rawColumnName)) {
                rawColumnName = "col_" + IdUtils.fastSimpleUUID().substring(0, 8);
                comp.put("columnName", rawColumnName);
            }

            String columnName = normalizeColumnName(rawColumnName);
            if (!VALID_COLUMN_PATTERN.matcher(columnName).matches()) {
                log.warn("字段标识符[{}]不符合数据库列命名规则，跳过创建", columnName);
                continue;
            }

            String nameDisplay = comp.getString("nameDisplay");
            if (StringUtils.isEmpty(nameDisplay)) {
                nameDisplay = columnName;
            }

            String explicitColumnType = comp.getString("columnType");
            String columnSqlType = resolveColumnSqlType(displayType, explicitColumnType);

            // 4. 检查物理表中是否已存在该列
            boolean columnExists = checkPhysicalColumnExists(tableName, columnName);
            if (!columnExists) {
                // 执行 DDL 新建物理字段
                createPhysicalColumn(tableName, columnName, columnSqlType, nameDisplay);
                createdCount++;
            }

            // 5. 检查并同步模型元数据表 sys_lc_model_column
            boolean metaExists = checkModelColumnMetaExists(tableId, columnName);
            if (!metaExists) {
                currentMaxSort++;
                insertModelColumnMeta(tableId, columnName, nameDisplay, columnSqlType, displayType, comp, currentMaxSort);
            }
        }

        if (createdCount > 0) {
            log.info("成功为模型表[{}]新建 {} 个物理字段", tableName, createdCount);
        }
        return createdCount;
    }

    /**
     * 定位业务模型信息
     */
    private Map<String, Object> findModelTable(String moduleId) {
        try {
            String sql = "SELECT id, table_name, table_comment FROM sys_lc_model_table " +
                    "WHERE (id = ? OR table_name = ? OR module_name = ?) AND del_flag = '0' LIMIT 1";
            List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, moduleId, moduleId, moduleId);
            if (!list.isEmpty()) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.warn("查询 sys_lc_model_table 失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 递归收集 layout 下的所有组件（包括容器 tabs、cards、collapse、canvas 嵌套组件）
     */
    private void collectComponents(JSONArray layout, List<JSONObject> result) {
        if (layout == null || layout.isEmpty()) {
            return;
        }
        for (int i = 0; i < layout.size(); i++) {
            JSONObject item = layout.getJSONObject(i);
            if (item == null) {
                continue;
            }
            result.add(item);

            // 扫描 children 容器子组件
            if (item.containsKey("children")) {
                collectComponents(item.getJSONArray("children"), result);
            }

            // 扫描 tabs 标签页子组件
            if (item.containsKey("tabs")) {
                JSONArray tabs = item.getJSONArray("tabs");
                if (tabs != null) {
                    for (int t = 0; t < tabs.size(); t++) {
                        JSONObject tabItem = tabs.getJSONObject(t);
                        if (tabItem != null && tabItem.containsKey("children")) {
                            collectComponents(tabItem.getJSONArray("children"), result);
                        }
                    }
                }
            }
        }
    }

    /**
     * 规范化列名（全小写，替换中划线为下划线，若以数字开头则增加前缀 col_）
     */
    private String normalizeColumnName(String col) {
        if (StringUtils.isEmpty(col)) {
            return "col_" + IdUtils.fastSimpleUUID().substring(0, 8);
        }
        String normalized = col.trim().toLowerCase().replace("-", "_");
        if (Character.isDigit(normalized.charAt(0))) {
            normalized = "col_" + normalized;
        }
        return normalized;
    }

    /**
     * 根据前端组件类型推导对应的数据库物理类型
     */
    private String resolveColumnSqlType(String displayType, String explicitType) {
        if (StringUtils.isNotEmpty(explicitType)) {
            String clean = explicitType.trim().toUpperCase();
            if (clean.startsWith("VARCHAR") || clean.startsWith("CHAR")
                    || "INT".equals(clean) || "BIGINT".equals(clean)
                    || clean.startsWith("DECIMAL") || "TEXT".equals(clean)
                    || "DATETIME".equals(clean) || "DATE".equals(clean)) {
                return clean;
            }
        }
        if (displayType == null) {
            return "VARCHAR(255)";
        }
        String dt = displayType.toLowerCase();
        switch (dt) {
            case "number":
            case "input-number":
            case "rate":
            case "slider":
                return "DECIMAL(18,2)";
            case "editor":
            case "textarea":
                return "TEXT";
            case "date-picker":
            case "time-picker":
                return "DATETIME";
            case "relate-user":
            case "user-select":
            case "relate-dept":
            case "dept-select":
                return "BIGINT";
            case "upload":
            case "image-upload":
            case "file":
                return "VARCHAR(500)";
            default:
                return "VARCHAR(255)";
        }
    }

    /**
     * 检查物理表中是否已存在该列
     */
    private boolean checkPhysicalColumnExists(String tableName, String columnName) {
        try {
            String sql = "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableName, columnName);
            return count != null && count > 0;
        } catch (Exception e) {
            log.warn("检查物理列[{}].[{}]是否存在异常: {}", tableName, columnName, e.getMessage());
            return false;
        }
    }

    /**
     * 执行 DDL 在物理表中创建物理列
     */
    private void createPhysicalColumn(String tableName, String columnName, String columnSqlType, String comment) {
        String cleanComment = comment != null ? comment.replace("'", "''") : "";
        String ddl = String.format("ALTER TABLE `%s` ADD COLUMN `%s` %s DEFAULT NULL COMMENT '%s'",
                tableName, columnName, columnSqlType, cleanComment);
        try {
            log.info("[Visualization-DDL] 自动为表[{}]新建物理列: {}", tableName, ddl);
            jdbcTemplate.execute(ddl);
        } catch (Exception e) {
            log.error("执行新建物理列 DDL 失败: {}, 错误: {}", ddl, e.getMessage(), e);
        }
    }

    /**
     * 检查模型元数据表 sys_lc_model_column 中是否已有该定义
     */
    private boolean checkModelColumnMetaExists(Long tableId, String columnName) {
        try {
            String sql = "SELECT COUNT(*) FROM sys_lc_model_column WHERE table_id = ? AND column_name = ? AND del_flag = '0'";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableId, columnName);
            return count != null && count > 0;
        } catch (Exception e) {
            log.warn("检查模型字段元数据存在异常: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 插入模型元数据到 sys_lc_model_column
     */
    private void insertModelColumnMeta(Long tableId, String columnName, String nameDisplay,
                                       String columnSqlType, String displayType, JSONObject comp, int sortOrder) {
        try {
            Long columnId = IdUtils.getSnowflakeId();
            Integer required = comp.getInteger("required");
            int isRequired = (required != null && required == 1) ? 1 : 0;

            String relate = null;
            String relateType = "select";
            if ("relate-user".equalsIgnoreCase(displayType) || "user-select".equalsIgnoreCase(displayType)) {
                relate = "sys_user";
            } else if ("relate-dept".equalsIgnoreCase(displayType) || "dept-select".equalsIgnoreCase(displayType)) {
                relate = "sys_dept";
            } else if ("input-relate".equalsIgnoreCase(displayType)) {
                relate = comp.getString("relate");
            }

            String insertSql = "INSERT INTO sys_lc_model_column (" +
                    "id, table_id, column_name, column_comment, column_type, " +
                    "component_type, is_required, is_list, create_time, update_time, " +
                    "column_category, del_flag, sort_order, is_query, is_insert, " +
                    "is_edit, is_detail, is_export, is_import, is_tree, " +
                    "is_unique, relate, relate_type, select_limit, span" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, 1, NOW(), NOW(), 'business', '0', ?, 1, 1, 1, 1, 1, 0, 0, 0, ?, ?, 1, 12)";

            jdbcTemplate.update(insertSql,
                    columnId, tableId, columnName, nameDisplay, columnSqlType,
                    displayType, isRequired, sortOrder, relate, relateType);

            log.info("[Visualization-Meta] 自动为表[ID={}]插入模型元数据列: {} (ID={})", tableId, columnName, columnId);
        } catch (Exception e) {
            log.warn("插入模型字段元数据失败: {}", e.getMessage());
        }
    }

    /**
     * 获取表字段当前最大排序
     */
    private int getMaxSortOrder(Long tableId) {
        try {
            String sql = "SELECT MAX(sort_order) FROM sys_lc_model_column WHERE table_id = ?";
            Integer max = jdbcTemplate.queryForObject(sql, Integer.class, tableId);
            return max != null ? max : 10;
        } catch (Exception e) {
            return 10;
        }
    }
}
