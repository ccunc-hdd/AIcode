package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcModelTable;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 低代码模型表元数据 Mapper接口
 */
@Mapper
public interface SysLcModelTableMapper {

    /**
     * 根据表名查询模型表信息
     * 
     * @param tableName 表名称
     * @return 模型表信息
     */
    SysLcModelTable selectByTableName(String tableName);

    /**
     * 根据表ID查询模型表信息
     * 
     * @param id 表ID
     * @return 模型表信息
     */
    SysLcModelTable selectById(Long id);

    /**
     * 查询所有模型表信息
     * 
     * @return 模型表列表
     */
    List<SysLcModelTable> selectList();

    /**
     * 条件查询模型表信息列表
     * 
     * @param sysLcModelTable 查询条件
     * @return 模型表列表
     */
    List<SysLcModelTable> selectListWithParam(SysLcModelTable sysLcModelTable);

    /**
     * 新增模型表信息
     * 
     * @param sysLcModelTable 模型表信息
     * @return 结果
     */
    int insertSysLcModelTable(SysLcModelTable sysLcModelTable);

    /**
     * 修改模型表信息
     * 
     * @param sysLcModelTable 模型表信息
     * @return 结果
     */
    int updateSysLcModelTable(SysLcModelTable sysLcModelTable);

    int deleteById(Long id);

    /**
     * 逻辑删除模型表信息
     * 
     * @param id 模型表主键
     * @return 结果
     */
    int logicDeleteById(Long id);


    /**
     * 根据模型名称和描述，在数据库中物理创建一张自带默认字段的新表
     *
     * @param tableName    表名称
     * @param tableComment 表描述
     */
    void createPhysicalTable(@Param("tableName") String tableName,
            @Param("tableComment") String tableComment);

    /**
     * 检查物理表是否已存在
     *
     * @param tableName 表名称
     * @return 大于0则存在
     */
    int checkPhysicalTableExists(@Param("tableName") String tableName);

    int countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 统计物理表中的数据量
     *
     * @param tableName 表名
     * @return 数据条数
     */
    int countPhysicalTableData(@Param("tableName") String tableName);

    /**
     * 物理删除表
     *
     * @param tableName 表名
     */
    void dropPhysicalTable(@Param("tableName") String tableName);
}
