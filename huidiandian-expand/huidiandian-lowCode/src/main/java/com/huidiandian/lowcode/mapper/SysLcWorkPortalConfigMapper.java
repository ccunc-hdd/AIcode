package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通用工作门户配置Mapper
 */
public interface SysLcWorkPortalConfigMapper {

    SysLcWorkPortalConfig selectById(Long id);

    List<SysLcWorkPortalConfig> selectList(SysLcWorkPortalConfig query);

    /** 按页面 ID 批量查询绑定了该页面的门户配置 */
    List<SysLcWorkPortalConfig> selectByPageIds(@Param("pageIds") List<Long> pageIds);

    int insert(SysLcWorkPortalConfig config);

    int update(SysLcWorkPortalConfig config);

    int deleteById(Long id);

    int deleteByIds(Long[] ids);
}
