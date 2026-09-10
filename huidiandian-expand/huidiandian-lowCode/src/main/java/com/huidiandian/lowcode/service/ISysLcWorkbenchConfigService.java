package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;

import java.util.List;

/**
 * 通用工作台配置Service接口
 */
public interface ISysLcWorkbenchConfigService {

    List<SysLcWorkbenchConfig> selectList(SysLcWorkbenchConfig query);

    WorkbenchConfigDTO selectById(Long id);

    int save(WorkbenchConfigDTO dto);

    int deleteByIds(Long[] ids);

    Long generateWorkbench(Long configId, String vueSource) throws Exception;

    Object buildConfigJson(Long configId);
}
