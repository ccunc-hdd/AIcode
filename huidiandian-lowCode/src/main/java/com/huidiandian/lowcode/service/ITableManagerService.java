package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;

import java.util.List;
import java.util.Map;

/**
 * 表管理器服务接口
 * 负责处理动态 DDL 执行、表存在性检查、列对比等操作
 */
public interface ITableManagerService {

    /**
     * 检查表是否存在
     * 
     * @param tableName 表名
     * @return 是否存在
     */
    boolean checkTableExists(String tableName);

    /**
     * 获取表的列信息
     * 
     * @param tableName 表名
     * @return 列信息列表，每个元素包含列名、类型、长度等信息
     */
    List<Map<String, Object>> getTableColumns(String tableName);

    /**
     * 对比 Amis Schema 和数据库表结构，生成 DDL 语句
     * 
     * @param page      页面定义
     * @param pageTable 页面-物理表关联
     * @return DDL 语句列表
     */
    List<String> compareAndGenerateDDL(SysLcPage page, SysLcPageTable pageTable);

    /**
     * 执行 DDL 同步
     * 
     * @param ddlStatements DDL 语句列表
     * @return 执行结果
     */
    boolean executeDDLSync(List<String> ddlStatements);

    /**
     * 为页面执行 DDL 同步
     * 
     * @param pageId 页面 ID
     * @return 执行结果
     */
    boolean syncPageTables(Long pageId);

    /**
     * 生成表前缀
     * 
     * @param tableName 原始表名
     * @return 带前缀的表名
     */
    String generatePrefixedTableName(String tableName);

    /**
     * 获取 MySQL 类型对应的 Java 类型
     * 
     * @param mysqlType MySQL 类型
     * @return Java 类型
     */
    String getJavaTypeFromMySQLType(String mysqlType);

    /**
     * 获取支持的 MySQL 类型列表
     * 
     * @return MySQL 类型列表
     */
    List<String> getSupportedMySQLTypes();

    /**
     * 解析 Schema 提取所有表单节点
     * 
     * @param schema Amis JSON Schema字符串
     * @return 表单节点列表
     */
    List<com.fasterxml.jackson.databind.JsonNode> extractAllFormsFromSchema(String schema);
}
