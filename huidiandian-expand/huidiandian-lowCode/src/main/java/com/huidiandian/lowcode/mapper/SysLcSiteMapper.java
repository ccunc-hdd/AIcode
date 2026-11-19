package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcSite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 低代码站点 Mapper
 */
public interface SysLcSiteMapper {

    /** 查询站点列表 */
    List<SysLcSite> selectList(SysLcSite query);

    /** 按ID查询站点 */
    SysLcSite selectById(@Param("id") Long id);

    /** 按编码查询站点（唯一键校验） */
    SysLcSite selectByCode(@Param("siteCode") String siteCode);

    /** 新增站点 */
    int insert(SysLcSite site);

    /** 修改站点 */
    int update(SysLcSite site);

    /** 批量删除站点 */
    int deleteByIds(@Param("ids") Long[] ids);

    /** 站点可选模块：业务表存在 unit_id 字段（可按单位过滤数据）的模型 */
    List<SysLcModelTable> selectSiteModelOptions();
}
