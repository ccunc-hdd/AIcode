package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 通用工作台配置对象 sys_lc_workbench_config
 */
public class SysLcWorkbenchConfig extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String workbenchName;
    private Long mainModelId;
    /** 子模块ID列表(JSON数组) */
    private String subModelIds;
    /** 样式方案：top_left, top_top, left, top */
    private String layoutStyle;
    /** 分类配置：0不启用 1启用 */
    private String categoryEnabled;
    /** 左侧数据列表子模块ID */
    private Long leftModelId;
    /** 右侧数据列表孙模块ID */
    private Long rightModelId;
    private Long pageId;
    private Long menuId;
    /** 发布状态：0未生成 1已生成 */
    private String publishStatus;
    private String status;

    /** 非数据库字段 */
    private String mainModelName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getWorkbenchName() { return workbenchName; }
    public void setWorkbenchName(String workbenchName) { this.workbenchName = workbenchName; }
    public Long getMainModelId() { return mainModelId; }
    public void setMainModelId(Long mainModelId) { this.mainModelId = mainModelId; }
    public String getSubModelIds() { return subModelIds; }
    public void setSubModelIds(String subModelIds) { this.subModelIds = subModelIds; }
    public String getLayoutStyle() { return layoutStyle; }
    public void setLayoutStyle(String layoutStyle) { this.layoutStyle = layoutStyle; }
    public String getCategoryEnabled() { return categoryEnabled; }
    public void setCategoryEnabled(String categoryEnabled) { this.categoryEnabled = categoryEnabled; }
    public Long getLeftModelId() { return leftModelId; }
    public void setLeftModelId(Long leftModelId) { this.leftModelId = leftModelId; }
    public Long getRightModelId() { return rightModelId; }
    public void setRightModelId(Long rightModelId) { this.rightModelId = rightModelId; }
    public Long getPageId() { return pageId; }
    public void setPageId(Long pageId) { this.pageId = pageId; }
    public Long getMenuId() { return menuId; }
    public void setMenuId(Long menuId) { this.menuId = menuId; }
    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMainModelName() { return mainModelName; }
    public void setMainModelName(String mainModelName) { this.mainModelName = mainModelName; }
}
