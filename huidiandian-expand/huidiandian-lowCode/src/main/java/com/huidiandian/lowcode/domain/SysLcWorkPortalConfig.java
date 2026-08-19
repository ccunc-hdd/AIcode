package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 通用工作门户配置对象 sys_lc_work_portal_config
 */
public class SysLcWorkPortalConfig extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String portalName;
    private Long categoryId;
    private Long mainModelId;
    /** 待办消息：0不显示 1显示 */
    private String showTodoMsg;
    private Long pageId;
    /** 发布状态：0未生成 1已生成 */
    private String publishStatus;
    private String status;

    /** 非数据库字段 */
    private String categoryName;
    private String mainModelName;
    private String pageName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPortalName() {
        return portalName;
    }

    public void setPortalName(String portalName) {
        this.portalName = portalName;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getMainModelId() {
        return mainModelId;
    }

    public void setMainModelId(Long mainModelId) {
        this.mainModelId = mainModelId;
    }

    public String getShowTodoMsg() {
        return showTodoMsg;
    }

    public void setShowTodoMsg(String showTodoMsg) {
        this.showTodoMsg = showTodoMsg;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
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

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getMainModelName() {
        return mainModelName;
    }

    public void setMainModelName(String mainModelName) {
        this.mainModelName = mainModelName;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }
}
