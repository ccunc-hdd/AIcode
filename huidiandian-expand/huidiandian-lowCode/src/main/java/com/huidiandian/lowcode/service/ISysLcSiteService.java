package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcSite;

import java.util.List;
import java.util.Map;

/**
 * 低代码站点Service接口
 */
public interface ISysLcSiteService {

    /** 查询站点列表 */
    List<SysLcSite> selectSysLcSiteList(SysLcSite query);

    /** 按ID查询站点 */
    SysLcSite selectSysLcSiteById(Long id);

    /** 新增站点 */
    int insertSysLcSite(SysLcSite site);

    /** 修改站点 */
    int updateSysLcSite(SysLcSite site);

    /** 批量删除站点 */
    int deleteSysLcSiteByIds(Long[] ids);

    /** 站点可选模块（业务表含 unit_id 字段的模型） */
    List<SysLcModelTable> selectSiteModelOptions();

    /** 一键生成站点页面与数据服务 */
    Map<String, Object> generateSite(Long id) throws Exception;
}
