package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用工作台配置Mapper
 */
public interface SysLcWorkbenchConfigMapper {

    List<SysLcWorkbenchConfig> selectList(SysLcWorkbenchConfig query);

    SysLcWorkbenchConfig selectById(@Param("id") Long id);

    int insert(SysLcWorkbenchConfig config);

    int update(SysLcWorkbenchConfig config);

    int deleteByIds(@Param("ids") Long[] ids);
}
