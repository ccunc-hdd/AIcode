package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.mapper.SysLcPageTableMapper;
import com.huidiandian.lowcode.service.ITableManagerService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import javax.sql.DataSource;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表管理器服务实现类
 */
@Service
public class TableManagerServiceImpl implements ITableManagerService {

    @Resource
    private DataSource dataSource;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private SysLcPageTableMapper sysLcPageTableMapper;

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    // Jackson ObjectMapper 用于 JSON 解析
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 表前缀
    private static final String TABLE_PREFIX = "gen_t_";

    // 支持的 MySQL 类型映射
    private static final Map<String, String> MYSQL_TYPE_MAP = new HashMap<>();

    static {
        MYSQL_TYPE_MAP.put("VARCHAR", "VARCHAR(255)");
        MYSQL_TYPE_MAP.put("INT", "INT");
        MYSQL_TYPE_MAP.put("BIGINT", "BIGINT");
        MYSQL_TYPE_MAP.put("TINYINT", "TINYINT");
        MYSQL_TYPE_MAP.put("DATETIME", "DATETIME");
        MYSQL_TYPE_MAP.put("DATE", "DATE");
        MYSQL_TYPE_MAP.put("TIME", "TIME");
        MYSQL_TYPE_MAP.put("DECIMAL", "DECIMAL(10,2)");
        MYSQL_TYPE_MAP.put("TEXT", "TEXT");
    }

    // AMIS 组件类型到 MySQL 类型映射
    private static final Map<String, String> AMIS_TO_MYSQL_TYPE_MAP = new HashMap<>();

    static {
        AMIS_TO_MYSQL_TYPE_MAP.put("input-text", "VARCHAR");
        AMIS_TO_MYSQL_TYPE_MAP.put("textarea", "TEXT");
        AMIS_TO_MYSQL_TYPE_MAP.put("input-number", "INT");
        AMIS_TO_MYSQL_TYPE_MAP.put("switch", "TINYINT");
        AMIS_TO_MYSQL_TYPE_MAP.put("input-date", "DATE");
        AMIS_TO_MYSQL_TYPE_MAP.put("input-datetime", "DATETIME");
        AMIS_TO_MYSQL_TYPE_MAP.put("input-time", "TIME");
        AMIS_TO_MYSQL_TYPE_MAP.put("input-rich-text", "TEXT");
        AMIS_TO_MYSQL_TYPE_MAP.put("select", "VARCHAR");
        AMIS_TO_MYSQL_TYPE_MAP.put("picker", "VARCHAR");
        AMIS_TO_MYSQL_TYPE_MAP.put("radios", "VARCHAR");
        AMIS_TO_MYSQL_TYPE_MAP.put("checkboxes", "VARCHAR");
    }

    @Override
    public boolean checkTableExists(String tableName) {
        String prefixedTableName = generatePrefixedTableName(tableName);
        try (Connection conn = dataSource.getConnection();
                ResultSet rs = conn.getMetaData().getTables(null, null, prefixedTableName, new String[] { "TABLE" })) {
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> getTableColumns(String tableName) {
        String prefixedTableName = generatePrefixedTableName(tableName);
        List<Map<String, Object>> columns = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
                ResultSet rs = conn.getMetaData().getColumns(null, null, prefixedTableName, null)) {
            while (rs.next()) {
                Map<String, Object> column = new HashMap<>();
                column.put("columnName", rs.getString("COLUMN_NAME"));
                column.put("dataType", rs.getString("TYPE_NAME"));
                column.put("columnSize", rs.getInt("COLUMN_SIZE"));
                column.put("nullable", rs.getInt("NULLABLE") == 1);
                columns.add(column);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return columns;
    }

    @Override
    public List<String> compareAndGenerateDDL(SysLcPage page, SysLcPageTable pageTable) {
        List<String> ddlStatements = new ArrayList<>();
        String tableName = generatePrefixedTableName(pageTable.getTableName());
        String formId = pageTable.getFormId();

        // 从 Amis Schema 中获取表单配置
        JsonNode formNode = null;
        try {
            String schema = page.getSchema();
            if (schema != null && !schema.isEmpty()) {
                JsonNode schemaNode = objectMapper.readTree(schema);
                formNode = findFormNodeByFormId(schemaNode, formId);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (formNode == null) {
            return ddlStatements;
        }

        // 获取复用配置
        boolean isReuseTable = false;
        List<String> reuseColumnIds = new ArrayList<>();
        if (formNode.has("lc_reuse_table_id") && !formNode.get("lc_reuse_table_id").asText().isEmpty()) {
            isReuseTable = true;
        }
        if (formNode.has("lc_reuse_column_ids") && !formNode.get("lc_reuse_column_ids").asText().isEmpty()) {
            String idsStr = formNode.get("lc_reuse_column_ids").asText();
            for (String id : idsStr.split(",")) {
                reuseColumnIds.add(id.trim());
            }
        }

        // 检查表是否存在
        boolean tableExists = checkTableExists(pageTable.getTableName());

        if (isReuseTable) {
            // 复用表模式下，不进行建表，只对比可能的新增字段（且跳过已被勾选复用的列名）
            List<String> alterTableSqls = generateAlterTableSqlsWithReuseChecker(tableName, formNode, reuseColumnIds);
            ddlStatements.addAll(alterTableSqls);
        } else {
            // 新增表模式下，首先判断库里是否已经有这个表！如果有，则为冲突，拦截
            if (tableExists) {
                throw new RuntimeException("表名 [" + tableName + "] 已经存在，请在左侧点击该表单，在向导配置里修改表名后再保存！");
            }
            // 查重模型表
            SysLcModelTable existModel = sysLcModelTableMapper.selectByTableName(tableName);
            if (existModel != null) {
                throw new RuntimeException("表名 [" + tableName + "] 在系统模型里已注册，请重命名后再试！");
            }

            // 生成 CREATE TABLE 语句
            String createTableSql = generateCreateTableSql(tableName, formNode);
            ddlStatements.add(createTableSql);
        }

        return ddlStatements;
    }

    @Override
    public boolean executeDDLSync(List<String> ddlStatements) {
        if (ddlStatements.isEmpty()) {
            return true;
        }

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                for (String ddl : ddlStatements) {
                    stmt.execute(ddl);
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean syncPageTables(Long pageId) {
        SysLcPage page = sysLcPageMapper.selectById(pageId);
        if (page == null) {
            return false;
        }

        List<SysLcPageTable> pageTables = sysLcPageTableMapper.selectByPageId(pageId);
        if (pageTables == null || pageTables.isEmpty()) {
            return true;
        }

        boolean allSuccess = true;
        for (SysLcPageTable pageTable : pageTables) {
            List<String> ddlStatements = compareAndGenerateDDL(page, pageTable);
            if (!ddlStatements.isEmpty()) {
                boolean result = executeDDLSync(ddlStatements);
                if (!result) {
                    allSuccess = false;
                    continue; // 物理建表失败，跳过该表元数据落库
                }
            }

            // 无论是否有 DDL 变更，重新应用元数据解析并保存
            try {
                saveModelMetadata(page, pageTable);
            } catch (Exception e) {
                e.printStackTrace();
                allSuccess = false;
            }
        }
        return allSuccess;
    }

    /**
     * 解析表单，持久化模型的元数据(表和字段及前端组件映射)
     */
    private void saveModelMetadata(SysLcPage page, SysLcPageTable pageTable) {
        String tableName = generatePrefixedTableName(pageTable.getTableName());
        String formId = pageTable.getFormId();

        JsonNode formNode = null;
        try {
            String schema = page.getSchema();
            if (schema != null && !schema.isEmpty()) {
                JsonNode schemaNode = objectMapper.readTree(schema);
                formNode = findFormNodeByFormId(schemaNode, formId);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (formNode == null)
            return;

        // 获取复用配置
        boolean isReuseTable = false;
        List<String> reuseColumnIds = new ArrayList<>();
        if (formNode.has("lc_reuse_table_id") && !formNode.get("lc_reuse_table_id").asText().isEmpty()) {
            isReuseTable = true;
        }
        if (formNode.has("lc_reuse_column_ids") && !formNode.get("lc_reuse_column_ids").asText().isEmpty()) {
            String idsStr = formNode.get("lc_reuse_column_ids").asText();
            for (String id : idsStr.split(",")) {
                reuseColumnIds.add(id.trim());
            }
        }

        // 如果是复用的整个物理表，我们这里需要将其也关联到现在当前提交或保存的逻辑里吗？
        // 其实只需要确保 metadata 的正确性，如果是全复用，那表不用新建了。
        SysLcModelTable modelTable = sysLcModelTableMapper.selectByTableName(tableName);
        if (modelTable == null) {
            modelTable = new SysLcModelTable();
            modelTable.setPageId(page.getId());
            modelTable.setTableName(tableName);
            modelTable.setTableComment(page.getPageName() + "相关数据表");
            modelTable.setCreateTime(new Date());
            modelTable.setUpdateTime(new Date());
            sysLcModelTableMapper.insertSysLcModelTable(modelTable);
        } else {
            modelTable.setUpdateTime(new Date());
            sysLcModelTableMapper.updateSysLcModelTable(modelTable);
        }

        // 2. 解析表单字段并保存到 sys_lc_model_column
        // 先拉取数据库中现有的此表的列信息(含复用的)
        List<SysLcModelColumn> existingDbColumns = sysLcModelColumnMapper.selectByTableId(modelTable.getId());
        Map<String, SysLcModelColumn> lcColumnMap = new HashMap<>();
        if (existingDbColumns != null) {
            for (SysLcModelColumn col : existingDbColumns) {
                lcColumnMap.put(col.getColumnName(), col);
            }
        }

        if (formNode.has("body") && formNode.get("body").isArray()) {
            for (JsonNode field : formNode.get("body")) {
                if (field.has("type") && field.has("name")) {
                    String componentType = field.get("type").asText();
                    String fieldName = field.get("name").asText();
                    String fieldLabel = field.has("label") ? field.get("label").asText() : fieldName;

                    // 检查这是否是个明确声明的复用列？ 如果是，则无需在此继续更新它(保护原列的信息)
                    // TODO: 因为前端没把 column.name 回传到 lc_reuse_column_ids 而是回传的 IDs,
                    // 当前逻辑下，只要查到了在旧模型里存在的字段就不做重复的新建。
                    SysLcModelColumn column = lcColumnMap.get(fieldName);
                    if (isReuseTable && column != null) {
                        // 该字段是在被复用的表下本身就存在的字段，直接跳过处理，不覆盖更新，保护复用字段原意
                        continue;
                    }

                    boolean isRequired = field.has("required") && field.get("required").asBoolean();

                    // 确定字段类型
                    String mysqlType = field.has("sqlType") ? field.get("sqlType").asText().toUpperCase()
                            : AMIS_TO_MYSQL_TYPE_MAP.getOrDefault(componentType, "VARCHAR");
                    String fullSqlType = MYSQL_TYPE_MAP.getOrDefault(mysqlType, "VARCHAR(255)");

                    // 查找列是否已存在
                    SysLcModelColumn existColumn = sysLcModelColumnMapper.selectByTableIdAndColumnName(
                            modelTable.getId(),
                            fieldName);
                    if (existColumn == null) {
                        existColumn = new SysLcModelColumn();
                        existColumn.setTableId(modelTable.getId());
                        existColumn.setColumnName(fieldName);
                        existColumn.setColumnComment(fieldLabel);
                        existColumn.setColumnType(fullSqlType);
                        existColumn.setComponentType(componentType);
                        existColumn.setIsRequired(isRequired ? 1 : 0);
                        existColumn.setCreateTime(new Date());
                        existColumn.setUpdateTime(new Date());
                        existColumn.setIsList(1);
                        existColumn.setIsQuery(0);
                        sysLcModelColumnMapper.insertSysLcModelColumn(existColumn);
                    } else {
                        // 这是一个已存在于模型库里的字段，但是非 isReuseTable 模式，允许被更新
                        existColumn.setColumnComment(fieldLabel);
                        existColumn.setColumnType(fullSqlType);
                        existColumn.setComponentType(componentType);
                        existColumn.setIsRequired(isRequired ? 1 : 0);
                        existColumn.setUpdateTime(new Date());
                        sysLcModelColumnMapper.updateSysLcModelColumn(existColumn);
                    }
                }
            }
        }
    }

    @Override
    public String generatePrefixedTableName(String tableName) {
        if (tableName.startsWith(TABLE_PREFIX)) {
            return tableName;
        }
        return TABLE_PREFIX + tableName;
    }

    @Override
    public String getJavaTypeFromMySQLType(String mysqlType) {
        switch (mysqlType.toUpperCase()) {
            case "VARCHAR":
            case "TEXT":
                return "String";
            case "INT":
                return "Integer";
            case "BIGINT":
                return "Long";
            case "TINYINT":
                return "Boolean";
            case "DATETIME":
            case "DATE":
            case "TIME":
                return "Date";
            case "DECIMAL":
                return "BigDecimal";
            default:
                return "String";
        }
    }

    @Override
    public List<String> getSupportedMySQLTypes() {
        return new ArrayList<>(MYSQL_TYPE_MAP.keySet());
    }

    /**
     * 根据表单 ID 从 Amis Schema 中查找表单节点
     */
    private JsonNode findFormNodeByFormId(JsonNode amisJson, String formId) {
        if (amisJson == null) {
            return null;
        }

        // 递归查找表单节点
        return findFormNodeRecursive(amisJson, formId);
    }

    /**
     * 递归查找表单节点
     */
    private JsonNode findFormNodeRecursive(JsonNode node, String formId) {
        if (node == null) {
            return null;
        }

        // 检查当前节点是否是表单，并且 formId 匹配
        if (node.has("type") && "form".equals(node.get("type").asText())) {
            if (node.has("id") && formId.equals(node.get("id").asText())) {
                return node;
            }
            if (node.has("key") && formId.equals(node.get("key").asText())) {
                return node;
            }
        }

        // 递归检查子节点
        if (node.isObject()) {
            for (JsonNode child : node) {
                JsonNode result = findFormNodeRecursive(child, formId);
                if (result != null) {
                    return result;
                }
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                JsonNode result = findFormNodeRecursive(item, formId);
                if (result != null) {
                    return result;
                }
            }
        }

        return null;
    }

    /**
     * 生成 CREATE TABLE 语句
     */
    private String generateCreateTableSql(String tableName, JsonNode formNode) {
        StringBuilder sql = new StringBuilder();
        sql.append("CREATE TABLE IF NOT EXISTS `").append(tableName).append("` (");
        sql.append("`id` BIGINT PRIMARY KEY AUTO_INCREMENT,");
        sql.append("`instance_id` VARCHAR(50),");

        // 解析表单字段
        if (formNode.has("body") && formNode.get("body").isArray()) {
            for (JsonNode field : formNode.get("body")) {
                if (field.has("type") && field.has("name")) {
                    String fieldName = field.get("name").asText();
                    String fieldType = field.has("sqlType") ? field.get("sqlType").asText().toUpperCase()
                            : AMIS_TO_MYSQL_TYPE_MAP.getOrDefault(field.get("type").asText(), "VARCHAR");

                    String sqlType = MYSQL_TYPE_MAP.getOrDefault(fieldType, "VARCHAR(255)");
                    sql.append("`").append(fieldName).append("` ").append(sqlType).append(",");
                }
            }
        }

        // 添加审计字段
        sql.append("`create_by` VARCHAR(50),");
        sql.append("`create_time` DATETIME,");
        sql.append("`update_by` VARCHAR(50),");
        sql.append("`update_time` DATETIME");
        sql.append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        return sql.toString();
    }

    /**
     * 生成 ALTER TABLE 语句
     */
    private List<String> generateAlterTableSqls(String tableName, JsonNode formNode) {
        List<String> alterSqls = new ArrayList<>();

        // 获取当前表的列信息
        List<Map<String, Object>> existingColumns = getTableColumns(tableName.replace(TABLE_PREFIX, ""));
        Map<String, String> existingColumnMap = new HashMap<>();
        for (Map<String, Object> column : existingColumns) {
            existingColumnMap.put(column.get("columnName").toString(), column.get("dataType").toString());
        }

        // 解析表单字段，生成 ALTER TABLE 语句
        if (formNode.has("body") && formNode.get("body").isArray()) {
            for (JsonNode field : formNode.get("body")) {
                if (field.has("type") && field.has("name")) {
                    String fieldName = field.get("name").asText();
                    String fieldType = field.has("sqlType") ? field.get("sqlType").asText().toUpperCase()
                            : AMIS_TO_MYSQL_TYPE_MAP.getOrDefault(field.get("type").asText(), "VARCHAR");

                    String sqlType = MYSQL_TYPE_MAP.getOrDefault(fieldType, "VARCHAR(255)");

                    // 检查列是否存在
                    if (!existingColumnMap.containsKey(fieldName)) {
                        // 添加新列
                        String alterSql = "ALTER TABLE `" + tableName + "` ADD COLUMN `" + fieldName + "` " + sqlType
                                + ";";
                        alterSqls.add(alterSql);
                    } else {
                        // 检查列类型是否需要修改
                        String existingType = existingColumnMap.get(fieldName);
                        if (!existingType.equalsIgnoreCase(fieldType)) {
                            // 修改列类型
                            String alterSql = "ALTER TABLE `" + tableName + "` MODIFY COLUMN `" + fieldName + "` "
                                    + sqlType + ";";
                            alterSqls.add(alterSql);
                        }
                    }
                }
            }
        }

        return alterSqls;
    }

    /**
     * 生成 ALTER TABLE 语句（针对复用表带查重机制的变异方法）
     */
    private List<String> generateAlterTableSqlsWithReuseChecker(String tableName, JsonNode formNode,
            List<String> reuseColumnIds) {
        List<String> alterSqls = new ArrayList<>();

        // 获取当前表的列信息
        List<Map<String, Object>> existingColumns = getTableColumns(tableName.replace(TABLE_PREFIX, ""));
        Map<String, String> existingColumnMap = new HashMap<>();
        for (Map<String, Object> column : existingColumns) {
            existingColumnMap.put(column.get("columnName").toString(), column.get("dataType").toString());
        }

        // 解析表单字段，生成 ALTER TABLE 语句
        if (formNode.has("body") && formNode.get("body").isArray()) {
            for (JsonNode field : formNode.get("body")) {
                if (field.has("type") && field.has("name")) {
                    String fieldName = field.get("name").asText();
                    String fieldType = field.has("sqlType") ? field.get("sqlType").asText().toUpperCase()
                            : AMIS_TO_MYSQL_TYPE_MAP.getOrDefault(field.get("type").asText(), "VARCHAR");
                    String sqlType = MYSQL_TYPE_MAP.getOrDefault(fieldType, "VARCHAR(255)");

                    // 检查列是否存在
                    if (!existingColumnMap.containsKey(fieldName)) {
                        // 发现表中没这个列，说明是纯新增的！允许添加新列。
                        String alterSql = "ALTER TABLE `" + tableName + "` ADD COLUMN `" + fieldName + "` " + sqlType
                                + ";";
                        alterSqls.add(alterSql);
                    } else {
                        // 发现表中有这个列，我们是不是要拦截报错？
                        // 如果我们在复用表模式，那么这个被循环到的表单项如果是被“复用的”那它是安全的。
                        // 但是后端拿不到字段名和 ID 的直接关系，
                        // 我们只需要保守处理：既然列已经存在了，且我们是复用表，绝对不执行 ALTER TABLE MODIFY COLUMN 去改它的类型即可，也不报错。
                    }
                }
            }
        }

        return alterSqls;
    }
}
