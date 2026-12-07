package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.annotation.Excel;
import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 数字人模型实体类 dh_model
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class DhModel extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 模型名称 */
    @Excel(name = "模型名称")
    private String modelName;

    /** 模型代码 (厂商ID) */
    @Excel(name = "模型代码 (厂商ID)")
    private String modelCode;

    /** 模型类型 (1=2D真人, 2=3D数字人) */
    @Excel(name = "模型类型", readConverterExp = "1=2D真人,2=3D数字人")
    private Integer modelType;

    /** 预览图URL */
    @Excel(name = "预览图URL")
    private String previewUrl;

    /** 厂商名称 */
    @Excel(name = "厂商名称")
    private String provider;

    /** 状态 (0=禁用, 1=启用) */
    @Excel(name = "状态", readConverterExp = "0=禁用,1=启用")
    private Integer status;

    /** 删除标志 */
    private String delFlag;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public String getModelName() { return modelName; }
    public void setModelCode(String modelCode) { this.modelCode = modelCode; }
    public String getModelCode() { return modelCode; }
    public void setModelType(Integer modelType) { this.modelType = modelType; }
    public Integer getModelType() { return modelType; }
    public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }
    public String getPreviewUrl() { return previewUrl; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getProvider() { return provider; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getStatus() { return status; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getDelFlag() { return delFlag; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("modelName", getModelName())
            .append("modelCode", getModelCode())
            .append("modelType", getModelType())
            .append("previewUrl", getPreviewUrl())
            .append("provider", getProvider())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
