package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 自定义模块角色权限表 sys_lc_model_role
 */
public class SysLcModelRole implements Serializable {
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 角色ID */
    private Long roleId;

    /** 模型ID */
    private Long modelId;

    /** 列表权限 (1:有 0:无) */
    private Integer canList;

    /** 添加权限 (1:有 0:无) */
    private Integer canAdd;

    /** 修改权限 (1:有 0:无) */
    private Integer canEdit;

    /** 详情权限 (1:有 0:无) */
    private Integer canView;

    /** 删除权限 (1:有 0:无) */
    private Integer canDelete;

    /** 下载权限 (1:有 0:无) */
    private Integer canDownload;

    /** 预览权限 (1:有 0:无) */
    private Integer canPreview;

    /** 导入权限 (1:有 0:无) */
    private Integer canImport;

    /** 导出权限 (1:有 0:无) */
    private Integer canExport;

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

    public Integer getCanList() {
        return canList;
    }

    public void setCanList(Integer canList) {
        this.canList = canList;
    }

    public Integer getCanAdd() {
        return canAdd;
    }

    public void setCanAdd(Integer canAdd) {
        this.canAdd = canAdd;
    }

    public Integer getCanEdit() {
        return canEdit;
    }

    public void setCanEdit(Integer canEdit) {
        this.canEdit = canEdit;
    }

    public Integer getCanView() {
        return canView;
    }

    public void setCanView(Integer canView) {
        this.canView = canView;
    }

    public Integer getCanDelete() {
        return canDelete;
    }

    public void setCanDelete(Integer canDelete) {
        this.canDelete = canDelete;
    }

    public Integer getCanDownload() {
        return canDownload;
    }

    public void setCanDownload(Integer canDownload) {
        this.canDownload = canDownload;
    }

    public Integer getCanPreview() {
        return canPreview;
    }

    public void setCanPreview(Integer canPreview) {
        this.canPreview = canPreview;
    }

    public Integer getCanImport() {
        return canImport;
    }

    public void setCanImport(Integer canImport) {
        this.canImport = canImport;
    }

    public Integer getCanExport() {
        return canExport;
    }

    public void setCanExport(Integer canExport) {
        this.canExport = canExport;
    }

    @Override
    public String toString() {
        return "SysLcModelRole{" +
                "id=" + id +
                ", roleId=" + roleId +
                ", modelId=" + modelId +
                ", canList=" + canList +
                ", canAdd=" + canAdd +
                ", canEdit=" + canEdit +
                ", canView=" + canView +
                ", canDelete=" + canDelete +
                ", canDownload=" + canDownload +
                ", canPreview=" + canPreview +
                ", canImport=" + canImport +
                ", canExport=" + canExport +
                '}';
    }
}
