package com.huidiandian.lowcode.service;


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

}

