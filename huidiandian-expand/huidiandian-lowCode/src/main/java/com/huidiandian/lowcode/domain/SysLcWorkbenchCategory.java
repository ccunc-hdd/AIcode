package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 通用工作台分类配置对象 sys_lc_workbench_category
 */
public class SysLcWorkbenchCategory extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long workbenchId;
    private String categoryName;
    /** 分类下子模块ID列表(JSON数组) */
    private String subModelIds;
    private Integer orderNum;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getWorkbenchId() {
        return workbenchId;
    }

    public void setWorkbenchId(Long workbenchId) {
        this.workbenchId = workbenchId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getSubModelIds() {
        return subModelIds;
    }

    public void setSubModelIds(String subModelIds) {
        this.subModelIds = subModelIds;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }
}
