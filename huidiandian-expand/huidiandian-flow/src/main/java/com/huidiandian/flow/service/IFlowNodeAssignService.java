package com.huidiandian.flow.service;

import com.huidiandian.flow.entity.FlowNodeAssign;

import java.util.List;

/**
 * 自定义SQL审核人配置Service接口
 *
 * @author huidiandian
 */
public interface IFlowNodeAssignService {

    /**
     * 根据主键查询配置
     */
    FlowNodeAssign selectFlowNodeAssignById(Long id);

    /**
     * 分页查询配置列表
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
     * 根据主键删除配置
     */
    int deleteFlowNodeAssignByIds(Long[] ids);
}
