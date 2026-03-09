package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

import java.io.Serializable;
import java.util.Date;

/**
 * 低代码页面历史记录表
 */
public class SysLcPageHistory extends BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 关联页面 ID
     */
    private Long pageId;

    /**
     * 页面 Schema
     */
    private String schema;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    @Override
    public String toString() {
        return "SysLcPageHistory{" +
                "id=" + id +
                ", pageId=" + pageId +
                ", schema='" + schema + '\'' +
                ", createBy='" + getCreateBy() + '\'' +
                ", createTime=" + getCreateTime() +
                ", remark='" + getRemark() + '\'' +
                '}';
    }
}
