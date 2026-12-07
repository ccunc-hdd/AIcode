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

    /** 按页面 ID 批量查询绑定了该页面的工作台配置 */
    List<SysLcWorkbenchConfig> selectByPageIds(@Param("pageIds") List<Long> pageIds);

    int insert(SysLcWorkbenchConfig config);

    int update(SysLcWorkbenchConfig config);

    int deleteByIds(@Param("ids") Long[] ids);
}
