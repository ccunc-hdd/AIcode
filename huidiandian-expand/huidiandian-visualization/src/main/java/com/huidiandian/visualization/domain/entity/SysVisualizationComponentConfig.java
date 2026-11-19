package com.huidiandian.visualization.domain.entity;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 可视化组件高级配置与SQL实体
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class SysVisualizationComponentConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID (与组件ID保持一致)
     */
    private String id;

    /**
     * 高级属性配置JSON
     */
    private String config;

    /**
     * 数据源SQL查询语句
     */
    private String sqlContent;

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

    public String getConfig() {
        return config;
    }

    public void setConfig(String config) {
        this.config = config;
    }

    public String getSqlContent() {
        return sqlContent;
    }

    public void setSqlContent(String sqlContent) {
        this.sqlContent = sqlContent;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }
}
