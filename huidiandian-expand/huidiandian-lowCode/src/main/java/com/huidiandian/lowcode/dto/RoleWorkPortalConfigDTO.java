package com.huidiandian.lowcode.dto;

import java.util.List;

import com.huidiandian.lowcode.domain.SysLcRoleWorkPortal;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortalStat;

/**
 * 角色工作门户配置 DTO（含统计分析子表）
 */
public class RoleWorkPortalConfigDTO extends SysLcRoleWorkPortal {
    private static final long serialVersionUID = 1L;

    private List<SysLcRoleWorkPortalStat> stats;

    public List<SysLcRoleWorkPortalStat> getStats() {
        return stats;
    }

    public void setStats(List<SysLcRoleWorkPortalStat> stats) {
        this.stats = stats;
    }
}
