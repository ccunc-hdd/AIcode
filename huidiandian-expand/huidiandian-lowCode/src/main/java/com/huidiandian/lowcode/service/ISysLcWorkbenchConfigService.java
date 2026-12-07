package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcModelTable;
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

    /** 生成工作台页面（pc 电脑版 / mobile 手机版），手机版与电脑版共用 pageCode 与数据服务 */
    Long generateWorkbench(Long configId, String vueSource, String terminalType) throws Exception;

    Object buildConfigJson(Long configId);

    /**
     * 左右列表可选模块：含正向关联与子表 input-relate 反向关联。
     */
    List<SysLcModelTable> listRelatedListModels(Long modelId);
}
