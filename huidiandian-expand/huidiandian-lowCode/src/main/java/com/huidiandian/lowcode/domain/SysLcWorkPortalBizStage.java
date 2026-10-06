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
    /** 主模块数据查询条件（手写 SQL 片段，如 status = '1'） */
    private String mainQueryCondition;
    /** 主模块分页：0不显示 1显示 */
    private String showMainPagination;
    /** 主模块查询：0不显示 1显示 */
    private String showMainQuery;
    /** 主模块数据卡片列数：1一行一个(通栏) 2一行两个 */
    private String mainCardColumns;
    /** 主模块按钮(JSON数组：add添加 edit修改 delete删除) */
    private String mainButtons;
    /** 主模块数据列表样式：card卡片样式 table表格样式 */
    private String mainListStyle;
    /** 子模块ID列表(JSON数组) */
    private String subModelIds;
    /** 子模块链接：0主模块数据 1子模块数据 */
    private String subLinkType;
    /** 其他模块ID列表(JSON数组) */
    private String otherModelIds;
    private Long workbenchPageId;
    /** 工作台页面ID列表(JSON数组，支持多选，可配置多个工作台入口) */
    private String workbenchPageIds;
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

    public String getMainQueryCondition() {
        return mainQueryCondition;
    }

    public void setMainQueryCondition(String mainQueryCondition) {
        this.mainQueryCondition = mainQueryCondition;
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

    public String getMainCardColumns() {
        return mainCardColumns;
    }

    public void setMainCardColumns(String mainCardColumns) {
        this.mainCardColumns = mainCardColumns;
    }

    public String getMainButtons() {
        return mainButtons;
    }

    public void setMainButtons(String mainButtons) {
        this.mainButtons = mainButtons;
    }

    public String getMainListStyle() {
        return mainListStyle;
    }

    public void setMainListStyle(String mainListStyle) {
        this.mainListStyle = mainListStyle;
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

    public Long getWorkbenchPageId() {
        return workbenchPageId;
    }

    public String getWorkbenchPageIds() {
        return workbenchPageIds;
    }

    public void setWorkbenchPageIds(String workbenchPageIds) {
        this.workbenchPageIds = workbenchPageIds;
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
