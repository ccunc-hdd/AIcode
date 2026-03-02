package com.huidiandian.lowcode.mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/**
 * 低代码动态数据表通用 Mapper 接口
 * 用于执行完全动态的 CRUD
 */
public interface SysLcDataMapper {

        /**
         * 查询数据列表
         *
         * @param tableName   表名
         * @param queryParams 查询参数
         * @param columnTypes 字段类型
         * @return 记录列表
         */
        List<Map<String, Object>> selectList(@Param("tableName") String tableName,
                        @Param("queryParams") Map<String, Object> queryParams,
                        @Param("columnTypes") Map<String, String> columnTypes);

        /**
         * 根据 ID 查询单条记录
         *
         * @param tableName 表名
         * @param id        主键 ID
         * @return 记录（Map格式）
         */
        Map<String, Object> selectById(@Param("tableName") String tableName, @Param("id") Long id);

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
}
