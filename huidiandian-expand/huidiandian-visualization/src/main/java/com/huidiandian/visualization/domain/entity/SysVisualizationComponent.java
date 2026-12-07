package com.huidiandian.visualization.domain.entity;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 可视化设计器组件库实体
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class SysVisualizationComponent extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private String id;

    /**
     * 组件名称
     */
    private String name;

    /**
     * 组件预设HTML结构
     */
    private String html;

    /**
     * 组件默认Schema配置JSON
     */
    private String config;

    /**
     * 组件类别 (1: 基础型, 2: 业务型, 3: 自定义复合型)
     */
    private String type;

    /**
     * 是否启用 (1: 是, 0: 否)
     */
    private Boolean isEnabled;

    /**
     * 删除标志 (0代表存在 2代表删除)
     */
    private String delFlag;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHtml() {
        return html;
    }

    public void setHtml(String html) {
        this.html = html;
    }

    public String getConfig() {
        return config;
    }

    public void setConfig(String config) {
        this.config = config;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Boolean enabled) {
        isEnabled = enabled;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }
}
