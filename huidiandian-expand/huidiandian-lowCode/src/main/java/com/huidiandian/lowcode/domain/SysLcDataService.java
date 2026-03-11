package com.huidiandian.lowcode.domain;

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

    public void setReqParamsJson(String reqParamsJson) {
        this.reqParamsJson = reqParamsJson;
    }

    public String getResParamsJson() {
        return resParamsJson;
    }

    public void setResParamsJson(String resParamsJson) {
        this.resParamsJson = resParamsJson;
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

    public void setIsCache(String isCache) {
        this.isCache = isCache;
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

    public void setIsLimit(String isLimit) {
        this.isLimit = isLimit;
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
                .toString();
    }
}
