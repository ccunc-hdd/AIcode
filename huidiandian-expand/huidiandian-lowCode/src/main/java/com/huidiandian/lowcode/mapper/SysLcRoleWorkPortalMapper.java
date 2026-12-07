package com.huidiandian.lowcode.mapper;

import java.util.List;

import com.huidiandian.lowcode.domain.SysLcRoleWorkPortal;

/**
 * 角色工作门户配置 Mapper
 */
public interface SysLcRoleWorkPortalMapper {

    SysLcRoleWorkPortal selectById(Long id);

    SysLcRoleWorkPortal selectByRoleId(Long roleId);

    List<SysLcRoleWorkPortal> selectList(SysLcRoleWorkPortal query);

    int insert(SysLcRoleWorkPortal config);

    int update(SysLcRoleWorkPortal config);

    int deleteById(Long id);
}
