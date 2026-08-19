package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import java.util.List;

/**
 * 通用工作门户配置Mapper
 */
public interface SysLcWorkPortalConfigMapper {

    SysLcWorkPortalConfig selectById(Long id);

    List<SysLcWorkPortalConfig> selectList(SysLcWorkPortalConfig query);

    int insert(SysLcWorkPortalConfig config);

    int update(SysLcWorkPortalConfig config);

    int deleteById(Long id);

    int deleteByIds(Long[] ids);
}
