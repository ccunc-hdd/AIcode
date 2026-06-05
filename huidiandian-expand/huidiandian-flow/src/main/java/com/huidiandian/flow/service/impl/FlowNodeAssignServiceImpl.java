package com.huidiandian.flow.service.impl;

import com.huidiandian.flow.entity.FlowNodeAssign;
import com.huidiandian.flow.mapper.FlowNodeAssignMapper;
import com.huidiandian.flow.service.IFlowNodeAssignService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 自定义SQL审核人配置Service实现
 *
 * @author huidiandian
 */
@Service
public class FlowNodeAssignServiceImpl implements IFlowNodeAssignService {

    @Resource
    private FlowNodeAssignMapper flowNodeAssignMapper;

    @Override
    public FlowNodeAssign selectFlowNodeAssignById(Long id) {
        return flowNodeAssignMapper.selectFlowNodeAssignById(id);
    }

    @Override
    public List<FlowNodeAssign> selectFlowNodeAssignList(FlowNodeAssign flowNodeAssign) {
        return flowNodeAssignMapper.selectFlowNodeAssignList(flowNodeAssign);
    }

    @Override
    public int insertFlowNodeAssign(FlowNodeAssign flowNodeAssign) {
        return flowNodeAssignMapper.insertFlowNodeAssign(flowNodeAssign);
    }

    @Override
    public int updateFlowNodeAssign(FlowNodeAssign flowNodeAssign) {
        return flowNodeAssignMapper.updateFlowNodeAssign(flowNodeAssign);
    }

    @Override
    public int deleteFlowNodeAssignByIds(Long[] ids) {
        return flowNodeAssignMapper.deleteFlowNodeAssignByIds(ids);
    }
}
