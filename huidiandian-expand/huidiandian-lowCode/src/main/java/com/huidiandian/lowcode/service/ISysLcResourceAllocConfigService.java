package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;

import java.util.List;
import java.util.Map;

/**
 * 资源分配工作台配置Service接口
 */
public interface ISysLcResourceAllocConfigService {

    List<SysLcResourceAllocConfig> selectList(SysLcResourceAllocConfig query);

    SysLcResourceAllocConfig selectById(Long id);

    int save(SysLcResourceAllocConfig config);

    int deleteByIds(Long[] ids);

    /**
     * 创建主模块分配表与子模块分配表（业务字段由大模型根据配置生成）
     *
     * @param configId 配置ID
     * @return key: mainTable / subTable
     */
    Map<String, String> buildAllocTables(Long configId);

    /**
     * 构建页面生成上下文（供前端拼装页面源码）
     *
     * @param configId 配置ID
     * @return 上下文
     */
    Map<String, Object> buildPageConfigJson(Long configId);

    /**
     * 生成「资源分配工作台」页面（页面资源记录 + 数据接口 + 前端页面文件）
     *
     * @param configId  配置ID
     * @param vueSource 前端拼装的页面源码
     * @return 页面ID
     */
    Long generateWorkbenchPage(Long configId, String vueSource, String terminalType) throws Exception;

    /**
     * 生成「我的资源列表」页面
     *
     * @param configId  配置ID
     * @param vueSource 前端拼装的页面源码
     * @return 页面ID
     */
    Long generateMyListPage(Long configId, String vueSource, String terminalType) throws Exception;

    /**
     * 生成「资源使用概况」与「资源使用工作台」两个页面（页面代码 + 数据接口）
     *
     * @param configId             配置ID
     * @param overviewVueSource    概况页面源码
     * @param workbenchVueSource   使用工作台页面源码
     * @return key: overviewPageId / workbenchPageId
     */
    Map<String, Long> generateUsagePages(Long configId, String overviewVueSource, String workbenchVueSource,
            String terminalType) throws Exception;
}
