package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.service.ITableManagerService;
import com.huidiandian.system.service.ISysDictDataService;
import com.huidiandian.common.core.domain.entity.SysDictData;
import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 表管理器服务实现类
 */
@Service
public class TableManagerServiceImpl implements ITableManagerService {

    private static final Logger log = LoggerFactory.getLogger(TableManagerServiceImpl.class);

    @Resource
    private DataSource dataSource;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Resource
    private ISysDictDataService dictDataService;

    // 表前缀
    private static final String TABLE_PREFIX = "lc_";

    /**
     * 获取支持的 MySQL 类型映射
     */
    private Map<String, String> getMysqlTypeMap() {
        Map<String, String> map = new HashMap<>();
        SysDictData query = new SysDictData();
        query.setDictType("lc_mysql_type");
        List<SysDictData> list = dictDataService.selectDictDataList(query);
        if (list != null) {
            for (SysDictData dict : list) {
                map.put(dict.getDictLabel(), dict.getDictValue());
            }
        }
        return map;
    }

    /**
     * 获取 AMIS 组件类型到 MySQL 类型映射
     */
    @Override
    public Map<String, String> getAmisToMysqlTypeMap() {
        Map<String, String> map = new HashMap<>();
        SysDictData query = new SysDictData();
        query.setDictType("lc_amis_to_mysql_type");
        List<SysDictData> list = dictDataService.selectDictDataList(query);
        if (list != null) {
            for (SysDictData dict : list) {
                map.put(dict.getDictLabel(), dict.getDictValue());
            }
        }
        return map;
    }

    @Override
    public boolean checkTableExists(String tableName) {
        String prefixedTableName = generatePrefixedTableName(tableName);
        try (Connection conn = dataSource.getConnection();
                ResultSet rs = conn.getMetaData().getTables(null, null, prefixedTableName, new String[] { "TABLE" })) {
            return rs.next();
        } catch (SQLException e) {
            log.error("检查表是否存在异常", e);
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
            log.error("获取表列信息异常", e);
        }
        return columns;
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
        return new ArrayList<>(getMysqlTypeMap().keySet());
    }

    @Override
    public void findAllFieldsForForm(JsonNode node, List<JsonNode> fields) {
        if (node == null) {
            return;
        }

        // 仅识别根节点的 body 数组，并提取其中带有 name 属性的节点
        JsonNode bodyNode = node.get("body");
        if (bodyNode != null && bodyNode.isArray()) {
            bodyNode.forEach(item -> {
                if (item.has("name") && item.get("name").isTextual()) {
                    fields.add(item);
                }
            });
        }
    }

}
