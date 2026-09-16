package com.huidiandian.lowcode.mapper;

import java.util.List;

import com.huidiandian.lowcode.domain.SysLcRoleWorkPortalStat;

/**
 * 角色工作门户统计分析 Mapper
 */
public interface SysLcRoleWorkPortalStatMapper {

    List<SysLcRoleWorkPortalStat> selectByPortalId(Long portalId);

    int insert(SysLcRoleWorkPortalStat stat);

    int deleteByPortalId(Long portalId);
}
