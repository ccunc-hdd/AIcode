package com.huidiandian.visualization.adapter;

import com.huidiandian.visualization.domain.vo.ModelFieldVO;

import java.util.List;

/**
 * 业务模型元数据适配器防腐层接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public interface IModelMetadataAdapter {

    /**
     * 根据模块ID获取物理表名
     *
     * @param moduleId 模块ID或模型ID
     * @return 物理表名（如 tb_test 或 sys_user）
     */
    String getTableNameByModuleId(String moduleId);

    /**
     * 根据模块ID或表名查询所有可用物理列
     *
     * @param moduleId  模块ID
     * @param tableName 表名
     * @return 字段列表
     */
    List<ModelFieldVO> listColumns(String moduleId, String tableName);

    /**
     * 同步/回写页面设计中字段的显示与排序规则
     *
     * @param moduleId 模块ID
     * @param columns  已排布的字段列表
     */
    void syncColumnRules(String moduleId, List<ModelFieldVO> columns);
}
