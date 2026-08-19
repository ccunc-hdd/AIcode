package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 通用工作门户业务阶段配置对象 sys_lc_work_portal_biz_stage
 */
public class SysLcWorkPortalBizStage extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long portalConfigId;
    private String stageName;
    /** 主模块分页：0不显示 1显示 */
    private String showMainPagination;
    /** 主模块查询：0不显示 1显示 */
    private String showMainQuery;
    /** 子模块ID列表(JSON数组) */
    private String subModelIds;
    /** 子模块链接：0主模块数据 1子模块数据 */
    private String subLinkType;
    /** 其他模块ID列表(JSON数组) */
    private String otherModelIds;
    /** 子模块角标：0不显示 1显示 */
    private String showSubBadge;
    /** 主模块进度条：0不显示 1显示 */
    private String showProgressBar;
    private Long workbenchPageId;
    private Integer orderNum;

    /** 非数据库字段 */
    private String workbenchPageName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPortalConfigId() {
        return portalConfigId;
    }

    public void setPortalConfigId(Long portalConfigId) {
        this.portalConfigId = portalConfigId;
    }

    public String getStageName() {
        return stageName;
    }

    public void setStageName(String stageName) {
        this.stageName = stageName;
    }

    public String getShowMainPagination() {
        return showMainPagination;
    }

    public void setShowMainPagination(String showMainPagination) {
        this.showMainPagination = showMainPagination;
    }

    public String getShowMainQuery() {
        return showMainQuery;
    }

    public void setShowMainQuery(String showMainQuery) {
        this.showMainQuery = showMainQuery;
    }

    public String getSubModelIds() {
        return subModelIds;
    }

    public void setSubModelIds(String subModelIds) {
        this.subModelIds = subModelIds;
    }

    public String getSubLinkType() {
        return subLinkType;
    }

    public void setSubLinkType(String subLinkType) {
        this.subLinkType = subLinkType;
    }

    public String getOtherModelIds() {
        return otherModelIds;
    }

    public void setOtherModelIds(String otherModelIds) {
        this.otherModelIds = otherModelIds;
    }

    public String getShowSubBadge() {
        return showSubBadge;
    }

    public void setShowSubBadge(String showSubBadge) {
        this.showSubBadge = showSubBadge;
    }

    public String getShowProgressBar() {
        return showProgressBar;
    }

    public void setShowProgressBar(String showProgressBar) {
        this.showProgressBar = showProgressBar;
    }

    public Long getWorkbenchPageId() {
        return workbenchPageId;
    }

    public void setWorkbenchPageId(Long workbenchPageId) {
        this.workbenchPageId = workbenchPageId;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public String getWorkbenchPageName() {
        return workbenchPageName;
    }

    public void setWorkbenchPageName(String workbenchPageName) {
        this.workbenchPageName = workbenchPageName;
    }
}
