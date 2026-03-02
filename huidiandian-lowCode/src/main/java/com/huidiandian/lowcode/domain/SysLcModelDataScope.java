package com.huidiandian.lowcode.domain;

import java.io.Serializable;

/**
 * 角色和关联模块的数据范围表 sys_lc_model_data_scope
 */
public class SysLcModelDataScope implements Serializable {
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 角色ID */
    private Long roleId;

    /** 模型ID */
    private Long modelId;

    /** 数据范围 (ALL:全部 DEPT:本部门 SELF:本人 UNIT:本单位) */
    private String dataScope;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getDataScope() {
        return dataScope;
    }

    public void setDataScope(String dataScope) {
        this.dataScope = dataScope;
    }

    @Override
    public String toString() {
        return "SysLcModelDataScope{" +
                "id=" + id +
                ", roleId=" + roleId +
                ", modelId=" + modelId +
                ", dataScope='" + dataScope + '\'' +
                '}';
    }
}
