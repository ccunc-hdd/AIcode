package com.huidiandian.flow.mapper;

import com.huidiandian.flow.entity.FlowNodeAssign;

import java.util.List;

/**
 * 自定义SQL审核人配置Mapper接口
 *
 * @author huidiandian
 */
public interface FlowNodeAssignMapper {

    /**
     * 根据主键查询配置
     */
    FlowNodeAssign selectFlowNodeAssignById(Long id);

    /**
     * 查询配置列表
     */
    List<FlowNodeAssign> selectFlowNodeAssignList(FlowNodeAssign flowNodeAssign);

    /**
     * 新增配置
     */
    int insertFlowNodeAssign(FlowNodeAssign flowNodeAssign);

    /**
     * 修改配置
     */
    int updateFlowNodeAssign(FlowNodeAssign flowNodeAssign);

    /**
     * 删除配置
     */
    int deleteFlowNodeAssignById(Long id);

    /**
     * 批量删除
     */
    int deleteFlowNodeAssignByIds(Long[] ids);
}
