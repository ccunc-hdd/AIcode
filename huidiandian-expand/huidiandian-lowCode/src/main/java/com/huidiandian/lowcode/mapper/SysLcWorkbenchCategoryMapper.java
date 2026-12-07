package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkbenchCategory;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用工作台分类配置Mapper
 */
public interface SysLcWorkbenchCategoryMapper {

    List<SysLcWorkbenchCategory> selectByWorkbenchId(@Param("workbenchId") Long workbenchId);

    int insert(SysLcWorkbenchCategory category);

    int deleteByWorkbenchId(@Param("workbenchId") Long workbenchId);
}
