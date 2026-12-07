package com.huidiandian.lowcode.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/**
 * 低代码动态数据表通用 Mapper 接口
 * 用于执行完全动态的 CRUD
 */
@Mapper
public interface SysLcDataMapper {

        List<Map<String, Object>> selectList(@Param("tableName") String tableName,
                        @Param("columns") List<String> columns,
                        @Param("queryParams") Map<String, Object> queryParams,
                        @Param("isFuzzyMap") Map<String, Boolean> isFuzzyMap,
                        @Param("isRangeMap") Map<String, Boolean> isRangeMap);

        /**
         * 查询满足条件的记录总数
         */
        long selectCount(@Param("tableName") String tableName,
                        @Param("queryParams") Map<String, Object> queryParams,
                        @Param("isFuzzyMap") Map<String, Boolean> isFuzzyMap,
                        @Param("isRangeMap") Map<String, Boolean> isRangeMap);

        /**
         * 专用低开销权限校验，只查 count，不查具体各个字段、不查多余记录、不排序
         *
         * @param tableName    表名
         * @param id           数据 ID
         * @param dataScopeSql 权限 SQL 字符串
         * @return 是否有符合条件的数据 (返回 1 表示有，返回 null 或 0 表示没有)
         */
        Integer checkDataScopeCount(@Param("tableName") String tableName,
                        @Param("id") Long id,
                        @Param("dataScopeSql") String dataScopeSql);

        /**
         * 根据 ID 查询单条记录
         *
         * @param tableName 表名
         * @param id        主键 ID
         * @param columns   查询的列
         * @return 记录（Map格式）
         */
        Map<String, Object> selectById(@Param("tableName") String tableName, @Param("id") Long id,
                        @Param("columns") List<String> columns);

        /**
         * 动态插入一条记录
         *
         * @param tableName 表名
         * @param data      插入的数据（键值对）
         * @return 影响行数
         */
        int insertData(@Param("tableName") String tableName, @Param("data") Map<String, Object> data);

        /**
         * 动态更新一条记录
         *
         * @param tableName 表名
         * @param id        主键 ID
         * @param data      更新的数据（键值对）
         * @return 影响行数
         */
        int updateData(@Param("tableName") String tableName, @Param("id") Long id,
                        @Param("data") Map<String, Object> data);

        /**
         * 逻辑批量删除记录 (设置 del_flag = '2')
         *
         * @param tableName 表名
         * @param ids       ID 集合
         * @param updateBy  删除操作人标识
         * @return 影响行数
         */
        int logicalDeleteDataByIds(@Param("tableName") String tableName, @Param("ids") List<Long> ids,
                        @Param("updateBy") String updateBy);

        /**
         * 查询表全部物理列名
         *
         * @param tableName 表名
         * @return 列名列表
         */
        List<String> selectColumnNames(@Param("tableName") String tableName);
}
