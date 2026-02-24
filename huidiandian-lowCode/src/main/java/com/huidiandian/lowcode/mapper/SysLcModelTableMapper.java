package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcModelTable;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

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

    /**
     * 删除模型表信息
     * 
     * @param id 模型表主键
     * @return 结果
     */
    int deleteById(Long id);
}
