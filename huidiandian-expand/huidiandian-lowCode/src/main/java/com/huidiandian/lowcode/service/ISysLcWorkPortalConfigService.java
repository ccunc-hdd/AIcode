package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;

import java.util.List;

/**
 * 通用工作门户配置Service
 */
public interface ISysLcWorkPortalConfigService {

    WorkPortalConfigDTO selectById(Long id);

    List<SysLcWorkPortalConfig> selectList(SysLcWorkPortalConfig query);

    int save(WorkPortalConfigDTO dto);

    int deleteByIds(Long[] ids);

    /** 生成工作门户页面、数据服务并发布 */
    Long generatePortalPage(Long configId, String vueSource) throws Exception;

    /** 生成工作门户页面（按终端类型：pc 电脑版 / mobile 手机版），手机版与电脑版共用 pageCode 与数据服务 */
    Long generatePortalPage(Long configId, String vueSource, String terminalType) throws Exception;

    Object buildConfigJson(Long configId);

    /** 查询子系统下模块列表 */
    List<SysLcModelTable> listModelsByCategory(Long categoryId);

    /** 查询主模块关联的子模块 */
    List<SysLcModelTable> listSubModels(Long mainModelId);

    /** 查询子系统下页面列表 */
    List<SysLcPageSource> listPagesByCategory(Long categoryId);

    /** 查询页面列表（支持按 categoryId 或从主模块反查） */
    List<SysLcPageSource> listPages(Long categoryId, Long mainModelId, String type);
}
