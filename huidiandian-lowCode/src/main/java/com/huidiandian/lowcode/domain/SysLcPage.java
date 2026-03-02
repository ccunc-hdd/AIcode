package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

import java.io.Serializable;
import java.util.Date;

/**
 * 低代码页面定义表
 */
public class SysLcPage extends BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 页面标题
     */
    private String pageName;

    /**
     * 页面路径
     */
    private String pagePath;

    /**
     * 页面唯一标识（用于生成路由）
     */
    private String pageCode;

    /**
     * 存储整个页面的 Amis Schema (JSONB/LongText)
     */
    private String schema;

    /**
     * 状态（0-草稿，1-已发布）
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 页面图标
     */
    private String icon;

    /**
     * 是否保存历史记录
     */
    private Boolean saveHistory;

    /**
     * 页面类别 (page/form)
     */
    private String pageType;

    /**
     * 关联模块(模型)ID
     */
    private Long modelId;

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getPageType() {
        return pageType;
    }

    public void setPageType(String pageType) {
        this.pageType = pageType;
    }

    public Boolean getSaveHistory() {
        return saveHistory;
    }

    public void setSaveHistory(Boolean saveHistory) {
        this.saveHistory = saveHistory;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public String getPagePath() {
        return pagePath;
    }

    public void setPagePath(String pagePath) {
        this.pagePath = pagePath;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "SysLcPage{" +
                "id=" + id +
                ", pageName='" + pageName + '\'' +
                ", icon='" + icon + '\'' +
                ", pagePath='" + pagePath + '\'' +
                ", pageCode='" + pageCode + '\'' +
                ", schema='" + schema + '\'' +
                ", status=" + status +
                ", remark='" + remark + '\'' +
                ", pageType='" + pageType + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        SysLcPage that = (SysLcPage) o;
        if (id != null ? !id.equals(that.id) : that.id != null)
            return false;
        if (pageName != null ? !pageName.equals(that.pageName) : that.pageName != null)
            return false;
        if (icon != null ? !icon.equals(that.icon) : that.icon != null)
            return false;
        if (pagePath != null ? !pagePath.equals(that.pagePath) : that.pagePath != null)
            return false;
        if (pageCode != null ? !pageCode.equals(that.pageCode) : that.pageCode != null)
            return false;
        if (schema != null ? !schema.equals(that.schema) : that.schema != null)
            return false;
        if (status != null ? !status.equals(that.status) : that.status != null)
            return false;
        if (pageType != null ? !pageType.equals(that.pageType) : that.pageType != null)
            return false;
        return remark != null ? remark.equals(that.remark) : that.remark == null;
    }

    @Override
    public int hashCode() {
        int result = id != null ? id.hashCode() : 0;
        result = 31 * result + (pageName != null ? pageName.hashCode() : 0);
        result = 31 * result + (icon != null ? icon.hashCode() : 0);
        result = 31 * result + (pagePath != null ? pagePath.hashCode() : 0);
        result = 31 * result + (pageCode != null ? pageCode.hashCode() : 0);
        result = 31 * result + (schema != null ? schema.hashCode() : 0);
        result = 31 * result + (status != null ? status.hashCode() : 0);
        result = 31 * result + (remark != null ? remark.hashCode() : 0);
        result = 31 * result + (pageType != null ? pageType.hashCode() : 0);
        return result;
    }
}