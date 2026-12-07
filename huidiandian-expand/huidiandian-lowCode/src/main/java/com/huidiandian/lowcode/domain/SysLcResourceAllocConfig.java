package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 资源分配工作台配置对象 sys_lc_resource_alloc_config
 */
public class SysLcResourceAllocConfig extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 名称 */
    private String configName;
    /** 选择资源模块ID（关联sys_lc_model_table.id，只能选择一条） */
    private Long mainModelId;
    /** 选择子资源ID（资源模块关联的子模块，可为空） */
    private Long subModelId;
    /** 业务功能版本：simple简易版（仅分配表+分配工作台） full完整版 */
    private String editionType;
    /** 业务字段说明（作为提示词交给AI生成分配表业务字段） */
    private String businessFieldDesc;
    /** 详情按钮名称 */
    private String detailButtonName;
    /** 详情页面ID（关联sys_lc_page_source.id） */
    private Long detailPageId;
    /** 资源使用按钮名称 */
    private String usageButtonName;
    /** 资源使用工作台页面ID（关联sys_lc_page_source.id） */
    private Long usageWorkbenchPageId;
    /** 生成的分配工作台页面ID */
    private Long pageId;
    /** 生成的我的资源列表页ID */
    private Long myPageId;
    /** 主模块分配表名 */
    private String mainAllocTable;
    /** 子模块分配表名 */
    private String subAllocTable;
    /** 生成状态：0未生成 1已生成 */
    private String publishStatus;

    /** 非数据库字段：资源模块名称 */
    private String mainModelName;
    /** 非数据库字段：子资源名称 */
    private String subModelName;
    /** 非数据库字段：详情页面名称 */
    private String detailPageName;
    /** 非数据库字段：资源使用工作台页面名称 */
    private String usageWorkbenchPageName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }
    public Long getMainModelId() { return mainModelId; }
    public void setMainModelId(Long mainModelId) { this.mainModelId = mainModelId; }
    public Long getSubModelId() { return subModelId; }
    public void setSubModelId(Long subModelId) { this.subModelId = subModelId; }
    public String getEditionType() { return editionType; }
    public void setEditionType(String editionType) { this.editionType = editionType; }
    public String getBusinessFieldDesc() { return businessFieldDesc; }
    public void setBusinessFieldDesc(String businessFieldDesc) { this.businessFieldDesc = businessFieldDesc; }
    public String getDetailButtonName() { return detailButtonName; }
    public void setDetailButtonName(String detailButtonName) { this.detailButtonName = detailButtonName; }
    public Long getDetailPageId() { return detailPageId; }
    public void setDetailPageId(Long detailPageId) { this.detailPageId = detailPageId; }
    public String getUsageButtonName() { return usageButtonName; }
    public void setUsageButtonName(String usageButtonName) { this.usageButtonName = usageButtonName; }
    public Long getUsageWorkbenchPageId() { return usageWorkbenchPageId; }
    public void setUsageWorkbenchPageId(Long usageWorkbenchPageId) { this.usageWorkbenchPageId = usageWorkbenchPageId; }
    public Long getPageId() { return pageId; }
    public void setPageId(Long pageId) { this.pageId = pageId; }
    public Long getMyPageId() { return myPageId; }
    public void setMyPageId(Long myPageId) { this.myPageId = myPageId; }
    public String getMainAllocTable() { return mainAllocTable; }
    public void setMainAllocTable(String mainAllocTable) { this.mainAllocTable = mainAllocTable; }
    public String getSubAllocTable() { return subAllocTable; }
    public void setSubAllocTable(String subAllocTable) { this.subAllocTable = subAllocTable; }
    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }
    public String getMainModelName() { return mainModelName; }
    public void setMainModelName(String mainModelName) { this.mainModelName = mainModelName; }
    public String getSubModelName() { return subModelName; }
    public void setSubModelName(String subModelName) { this.subModelName = subModelName; }
    public String getDetailPageName() { return detailPageName; }
    public void setDetailPageName(String detailPageName) { this.detailPageName = detailPageName; }
    public String getUsageWorkbenchPageName() { return usageWorkbenchPageName; }
    public void setUsageWorkbenchPageName(String usageWorkbenchPageName) { this.usageWorkbenchPageName = usageWorkbenchPageName; }
}
