package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 角色工作门户配置 sys_lc_role_work_portal
 */
public class SysLcRoleWorkPortal extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long roleId;
    private String portalName;
    /** 快捷菜单ID JSON 数组字符串 */
    private String quickMenuIds;
    /** 主要模块ID JSON 数组字符串 */
    private String mainModelIds;
    private Long pageId;
    private Long menuId;
    /** 0未生成 1已生成 */
    private String publishStatus;
    private String status;

    /** 非数据库字段 */
    private String roleName;
    private String pageName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getPortalName() {
        return portalName;
    }

    public void setPortalName(String portalName) {
        this.portalName = portalName;
    }

    public String getQuickMenuIds() {
        return quickMenuIds;
    }

    public void setQuickMenuIds(String quickMenuIds) {
        this.quickMenuIds = quickMenuIds;
    }

    public String getMainModelIds() {
        return mainModelIds;
    }

    public void setMainModelIds(String mainModelIds) {
        this.mainModelIds = mainModelIds;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }

    public String getPublishStatus() {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus) {
        this.publishStatus = publishStatus;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }
}
