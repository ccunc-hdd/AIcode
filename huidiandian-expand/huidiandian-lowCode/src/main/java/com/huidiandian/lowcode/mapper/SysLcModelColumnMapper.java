package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 低代码模型字段元数据 Mapper接口
 */
@Mapper
public interface SysLcModelColumnMapper {

        /**
         * 根据列ID查询字段信息
         * 
         * @param id 列ID
         * @return 字段信息
         */
        SysLcModelColumn selectById(Long id);

        /**
         * 根据模型表ID查询对应的列集合
         * 
         * @param tableId 模型表ID
         * @return 字段列表
         */
        List<SysLcModelColumn> selectByTableId(Long tableId);

        /**
         * 条件查询模型列信息列表
         * 
         * @param sysLcModelColumn 查询条件
         * @return 列信息列表
         */
        List<SysLcModelColumn> selectListWithParam(SysLcModelColumn sysLcModelColumn);

        /**
         * 根据表ID和列名查询具体的列信息
         * 
         * @param tableId    模型表ID
         * @param columnName 字段名称
         * @return 字段信息
         */
        SysLcModelColumn selectByTableIdAndColumnName(@Param("tableId") Long tableId,
                        @Param("columnName") String columnName);

        /**
         * 新增模型列信息
         * 
         * @param sysLcModelColumn 模型列信息
         * @return 结果
         */
        int insertSysLcModelColumn(SysLcModelColumn sysLcModelColumn);

        /**
         * 修改模型列信息
         * 
         * @param sysLcModelColumn 模型列信息
         * @return 结果
         */
        int updateSysLcModelColumn(SysLcModelColumn sysLcModelColumn);

        /**
         * 仅更新指定列的排序号与更新时间
         * （避免组装半成品对象触发条件更新，把 select_limit/date_format/relate_type 等默认值列冲回旧值）
         *
         * @param id         列ID
         * @param sortOrder  排序号
         * @param updateTime 更新时间
         * @return 结果
         */
        int updateSortOrderById(@Param("id") Long id, @Param("sortOrder") Integer sortOrder,
                        @Param("updateTime") Date updateTime);

        /**
         * 仅更新指定列的选项内容与更新时间
         * （避免组装半成品对象触发条件更新，覆盖其他列）
         *
         * @param id         列ID
         * @param options    选项内容
         * @param updateTime 更新时间
         * @return 结果
         */
        int updateOptionsById(@Param("id") Long id, @Param("options") String options,
                        @Param("updateTime") Date updateTime);

        /**
         * 获取指定模型表下的最大排序值
         * 
         * @param tableId 模型表ID
         * @return 最大排序值
         */
        int selectMaxSortOrder(Long tableId);

        /**
         * 删除模型列信息
         * 
         * @param id 模型列主键
         * @return 结果
         */
        int deleteById(Long id);

        /**
         * 在数据库中物理增加一列
         *
         * @param tableName     表名
         * @param columnName    列名
         * @param columnType    字段类型
         * @param columnComment 字段描述
         */
        void addPhysicalColumn(@Param("tableName") String tableName, @Param("columnName") String columnName,
                    @Param("columnType") String columnType, @Param("columnComment") String columnComment);

    /**
     * 查询关联了指定表的所有表名
     * 
     * @param tableName 被关联的表名
     * @return 关联该表的模型名称列表
     */
    List<String> selectRelatedTableNames(@Param("tableName") String tableName);

    /**
     * 查询 input-relate 指向指定表的模型表 ID（含 relate 多值）。
     *
     * @param tableName 被关联表名
     * @return 模型表 ID
     */
    List<Long> selectTableIdsByInputRelate(@Param("tableName") String tableName);

    /**
     * 在数据库中物理删除一列
     *
     * @param tableName  表名
     * @param columnName 列名
     */
    void dropPhysicalColumn(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 统计业务表中指定列存在数据（非 NULL）的行数
     *
     * @param tableName  表名
     * @param columnName 列名
     * @return 该列存在数据的行数
     */
    int countColumnData(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 在数据库中物理修改一列的类型
     *
     * @param tableName     表名
     * @param columnName    列名
     * @param columnType    目标字段类型
     * @param columnComment 字段描述
     */
    void modifyPhysicalColumn(@Param("tableName") String tableName, @Param("columnName") String columnName,
            @Param("columnType") String columnType, @Param("columnComment") String columnComment);

}
