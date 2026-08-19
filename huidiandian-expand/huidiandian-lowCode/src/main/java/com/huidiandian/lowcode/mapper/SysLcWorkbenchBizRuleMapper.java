package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkbenchBizRule;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用工作台业务规则Mapper
 */
public interface SysLcWorkbenchBizRuleMapper {

    List<SysLcWorkbenchBizRule> selectByWorkbenchId(@Param("workbenchId") Long workbenchId);

    int insert(SysLcWorkbenchBizRule rule);

    int deleteByWorkbenchId(@Param("workbenchId") Long workbenchId);
}
