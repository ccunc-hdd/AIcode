package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.annotation.Excel;
import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 数字人模板实体类 dh_template
 */
public class DhTemplate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 模板名称 */
    @Excel(name = "模板名称")
    private String templateName;

    /** 模板类型 (background=背景, intro_outro=片头片尾) */
    @Excel(name = "模板类型")
    private String templateType;

    /** 资源URL */
    @Excel(name = "资源URL")
    private String url;

    /** 预览图URL */
    @Excel(name = "预览图URL")
    private String previewUrl;

    /** 状态 (0=禁用, 1=启用) */
    @Excel(name = "状态")
    private Integer status;

    /** 删除标志 */
    private String delFlag;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getTemplateName() { return templateName; }
    public void setTemplateType(String templateType) { this.templateType = templateType; }
    public String getTemplateType() { return templateType; }
    public void setUrl(String url) { this.url = url; }
    public String getUrl() { return url; }
    public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }
    public String getPreviewUrl() { return previewUrl; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getStatus() { return status; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getDelFlag() { return delFlag; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("templateName", getTemplateName())
            .append("templateType", getTemplateType())
            .append("url", getUrl())
            .append("previewUrl", getPreviewUrl())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
