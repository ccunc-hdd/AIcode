package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import java.util.List;

/**
 * 通用工作门户业务阶段Mapper
 */
public interface SysLcWorkPortalBizStageMapper {

    List<SysLcWorkPortalBizStage> selectByPortalConfigId(Long portalConfigId);

    int insert(SysLcWorkPortalBizStage stage);

    int deleteByPortalConfigId(Long portalConfigId);
}
