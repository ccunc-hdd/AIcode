package com.huidiandian.lowcode.domain;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 低代码数据服务配置对象 sys_lc_data_service
 */
public class SysLcDataService extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 接口服务名称 */
    private String name;

    /** 服务编码（唯一标识，用于API路径） */
    private String code;

    /** 服务类型（1:基于模型配置, 2:自定义SQL查询） */
    private String type;

    /** 关联的低代码模型表ID（type=1时必填） */
    private Long modelId;

    /** 查询配置详情（JSON格式） */
    private String configJson;

    /** 自定义SQL语句（type=2时必填） */
    private String customSql;

    /** 请求参数定义（JSON格式描述） */
    private String reqParamsJson;

    /** 响应参数定义（JSON格式描述） */
    private String resParamsJson;

    /** 状态（0正常 1停用） */
    private String status;

    /** 是否开启缓存（0正常 1停用） */
    private String isCache;

    /** 缓存时长(秒) */
    private Integer cacheTime;

    /** 是否开启限流（0否 1是） */
    private String isLimit;

    /** 限流次数 */
    private Integer limitCount;

    /** 限流时间窗口(秒) */
    private Integer limitTime;

    /** 删除标志（0代表存在 2代表删除） */
    private String delFlag;

    /** 当前版本号 */
    private String version;

    /** 功能需求说明 */
    private String requirementDesc;

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getRequirementDesc() {
        return requirementDesc;
    }

    public void setRequirementDesc(String requirementDesc) {
        this.requirementDesc = requirementDesc;
    }

    /** 关联模型名称 (非数据库字段，仅用于展示) */
    private String modelName;

    /** 关联页面ID */
    private Long pageId;

    /** 关联页面名称 (非数据库字段，仅用于展示) */
    private String pageName;

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public String getCustomSql() {
        return customSql;
    }

    public void setCustomSql(String customSql) {
        this.customSql = customSql;
    }

    public String getReqParamsJson() {
        return reqParamsJson;
    }

    @JsonSetter("reqParamsJson")
    public void setReqParamsJson(Object reqParamsJson) {
        if (reqParamsJson instanceof String) {
            this.reqParamsJson = (String) reqParamsJson;
        } else if (reqParamsJson != null) {
            this.reqParamsJson = JSON.toJSONString(reqParamsJson);
        } else {
            this.reqParamsJson = null;
        }
    }

    public String getResParamsJson() {
        return resParamsJson;
    }

    @JsonSetter("resParamsJson")
    public void setResParamsJson(Object resParamsJson) {
        if (resParamsJson instanceof String) {
            this.resParamsJson = (String) resParamsJson;
        } else if (resParamsJson != null) {
            this.resParamsJson = JSON.toJSONString(resParamsJson);
        } else {
            this.resParamsJson = null;
        }
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getIsCache() {
        return isCache;
    }

    @JsonSetter("isCache")
    public void setIsCache(Object isCache) {
        if (isCache == null) {
            this.isCache = null;
        } else if (isCache instanceof Boolean) {
            this.isCache = (Boolean) isCache ? "0" : "1"; // true -> 0 (正常/开启)
        } else {
            String val = String.valueOf(isCache).toLowerCase();
            if ("true".equals(val) || "0".equals(val)) this.isCache = "0";
            else if ("false".equals(val) || "1".equals(val)) this.isCache = "1";
            else this.isCache = val.substring(0, 1);
        }
    }

    public Integer getCacheTime() {
        return cacheTime;
    }

    public void setCacheTime(Integer cacheTime) {
        this.cacheTime = cacheTime;
    }

    public String getIsLimit() {
        return isLimit;
    }

    @JsonSetter("isLimit")
    public void setIsLimit(Object isLimit) {
        if (isLimit == null) {
            this.isLimit = null;
        } else if (isLimit instanceof Boolean) {
            this.isLimit = (Boolean) isLimit ? "1" : "0"; // true -> 1 (开启)
        } else {
            String val = String.valueOf(isLimit).toLowerCase();
            if ("true".equals(val) || "1".equals(val)) this.isLimit = "1";
            else if ("false".equals(val) || "0".equals(val)) this.isLimit = "0";
            else this.isLimit = val.substring(0, 1);
        }
    }

    public Integer getLimitCount() {
        return limitCount;
    }

    public void setLimitCount(Integer limitCount) {
        this.limitCount = limitCount;
    }

    public Integer getLimitTime() {
        return limitTime;
    }

    public void setLimitTime(Integer limitTime) {
        this.limitTime = limitTime;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("name", getName())
                .append("code", getCode())
                .append("type", getType())
                .append("modelId", getModelId())
                .append("pageId", getPageId())
                .append("configJson", getConfigJson())
                .append("customSql", getCustomSql())
                .append("reqParamsJson", getReqParamsJson())
                .append("resParamsJson", getResParamsJson())
                .append("status", getStatus())
                .append("isCache", getIsCache())
                .append("cacheTime", getCacheTime())
                .append("isLimit", getIsLimit())
                .append("limitCount", getLimitCount())
                .append("limitTime", getLimitTime())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("remark", getRemark())
                .append("requirementDesc", getRequirementDesc())
                .toString();
    }
}
