package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;

import java.util.List;

/**
 * 低代码模型接口
 */
public interface ISysLcModelService {

    /**
     * 查询模型表列表
     */
    List<SysLcModelTable> selectModelTableList();

    /**
     * 根据模型表ID查询对应的列集合
     * 
     * @param tableId 模型表ID
     */
    List<SysLcModelColumn> selectModelColumnList(Long tableId);

    /**
     * 条件查询模型表分页列表
     * 
     * @param sysLcModelTable 查询条件
     * @return 模型表列表
     */
    List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable);

    /**
     * 条件查询模型列分页列表
     * 
     * @param sysLcModelColumn 查询条件
     * @return 模型表列表
     */
    List<SysLcModelColumn> selectModelColumnListWithParam(SysLcModelColumn sysLcModelColumn);

    /**
     * 根据模型表名获取单个模型表详情
     */
    SysLcModelTable getModelTableByTableName(String tableName);

    /**
     * 根据表主键获取单个模型表详情
     */
    SysLcModelTable getModelTableById(Long id);

    /**
     * 根据列主键获取单个列详情
     */
    SysLcModelColumn getModelColumnById(Long id);

    /**
     * 新增模型表
     */
    int insertModelTable(SysLcModelTable modelTable);

    /**
     * 修改模型表
     */
    int updateModelTable(SysLcModelTable modelTable);

    /**
     * 新增模型列
     */
    int insertModelColumn(SysLcModelColumn modelColumn);

    /**
     * 修改模型列
     */
    int updateModelColumn(SysLcModelColumn modelColumn);

    /**
     * 删除指定的模型表和级联的列数据
     */
    int deleteModelTableById(Long id);

    /**
     * 删除指定的模型表和级联数据（指定是否物理删除）
     */
    default int deleteModelTableById(Long id, Boolean isPhysical) {
        return deleteModelTableById(id);
    }


    /**
     * 仅删除某列
     */
    int deleteModelColumnById(Long id);

    /**
     * 删除某列（指定是否物理删除）
     */
    default int deleteModelColumnById(Long id, Boolean isPhysical) {
        return deleteModelColumnById(id);
    }

    /**
     * 批量修改模型列排序
     * 
     * @param columns 模型列列表
     */
    void updateModelColumnSort(List<SysLcModelColumn> columns);

    /**
     * 初始化模型分类树
     *
     * @param modelTable  模型表
     * @param modelColumn 模型列
     */
    void initModelCategoryTree(SysLcModelTable modelTable, SysLcModelColumn modelColumn);

    /**
     * 批量保存模型列（新增或修改）
     * 
     * @param columns 模型列列表
     */
    void batchSaveModelColumn(List<SysLcModelColumn> columns);

    /**
     * 当 categoryType 对应字段为 optionType=text 且 options 为空时，从分类树同步文本选项。
     *
     * @param categoryType 形如 表名_字段名
     */
    void syncTextOptionsFromCategoryTypeIfNeeded(String categoryType);

    /**
     * 根据表名和字段名获取相关字段关联配置（前端 RelatedField 组件专用复合配置）
     * 
     * @param tableName  表名
     * @param columnName 字段名
     * @return 配置内容
     */
    SysLcRelatedFieldConfigVo getRelatedFieldConfig(String tableName, String columnName);

    int countByCategoryId(Long categoryId);

    /**
     * 执行物理建表 DDL (异步复用)
     */
    void executeCreateTableDdl(String tableName, String tableComment);

    /**
     * 执行增加物理字段 DDL (异步复用)
     */
    void executeAddColumnDdl(String tableName, String columnName, String columnType, String columnComment);

    /**
     * 根据表名查询业务字段精简信息（仅business类别）
     */
    List<SysLcModelColumnSimpleVo> selectBusinessColumnSimpleList(String tableName);
}
