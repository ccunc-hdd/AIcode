package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkPortalStatStage;
import java.util.List;

/**
 * 通用工作门户统计分析阶段Mapper
 */
public interface SysLcWorkPortalStatStageMapper {

    List<SysLcWorkPortalStatStage> selectByPortalConfigId(Long portalConfigId);

    int insert(SysLcWorkPortalStatStage stage);

    int deleteByPortalConfigId(Long portalConfigId);
}
