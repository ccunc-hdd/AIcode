package com.huidiandian.sysintro.mapper;

import com.huidiandian.sysintro.domain.vo.PublishedFlowVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 系统介绍工作流查询 Mapper（向导步骤3：配置工作流）
 * 直接查询 warm-flow 的流程定义表 flow_definition
 *
 * @author huidiandian
 */
@Mapper
public interface SysIntroFlowMapper {

    /**
     * 查询全部已发布且未删除的流程定义（按更新时间倒序）
     *
     * @return 已发布流程定义列表
     */
    List<PublishedFlowVO> selectPublishedFlows();
}
