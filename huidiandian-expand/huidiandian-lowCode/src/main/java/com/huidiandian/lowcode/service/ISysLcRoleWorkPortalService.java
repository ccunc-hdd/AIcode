package com.huidiandian.lowcode.service;

import java.util.Map;

import com.huidiandian.lowcode.dto.RoleWorkPortalConfigDTO;

/**
 * 角色工作门户配置服务
 */
public interface ISysLcRoleWorkPortalService {

    /**
     * 按角色查询配置（含统计分析）
     */
    RoleWorkPortalConfigDTO selectByRoleId(Long roleId);

    /**
     * 按主键查询
     */
    RoleWorkPortalConfigDTO selectById(Long id);

    /**
     * 构建角色默认配置（未保存时用于前端预填）
     */
    Map<String, Object> buildDefaults(Long roleId);

    /**
     * 保存配置（按 roleId 一对一 upsert）
     */
    int save(RoleWorkPortalConfigDTO dto);

    /**
     * 生成工作门户页面、数据服务、菜单并赋权
     */
    Long generate(Long roleId, String vueSource) throws Exception;

    /**
     * 生成工作门户页面（pc 电脑版 / mobile 手机版）。
     * 手机版与电脑版共用同一 pageCode 与数据服务，路由为 /mobile/dynamic/role_portal/{pageCode}，且不生成菜单。
     */
    Long generate(Long roleId, String vueSource, String terminalType) throws Exception;

    /**
     * 构建前端生成页所需配置 JSON
     */
    Object buildConfigJson(Long roleId);
}
