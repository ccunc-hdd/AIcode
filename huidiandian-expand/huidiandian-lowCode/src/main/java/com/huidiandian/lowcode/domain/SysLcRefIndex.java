package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 低代码引用索引
 */
public class SysLcRefIndex extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 被引用对象类型：model/column/data_service/page/menu/role/agent */
    private String objectType;

    /** 被引用对象标识：table / table.column / serviceCode / pageCode / menuId / roleKey / agentCode */
    private String objectKey;

    /** 引用方类型 */
    private String refType;

    /** 引用方标识 */
    private String refKey;

    /** 引用方名称（冗余） */
    private String refName;

    /** 判定依据 */
    private String evidence;

    /** 是否弱引用（0否 1是） */
    private String weak;

    /** 引用深度（1直接 2间接） */
    private Integer depth;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public String getRefKey() {
        return refKey;
    }

    public void setRefKey(String refKey) {
        this.refKey = refKey;
    }

    public String getRefName() {
        return refName;
    }

    public void setRefName(String refName) {
        this.refName = refName;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getWeak() {
        return weak;
    }

    public void setWeak(String weak) {
        this.weak = weak;
    }

    public Integer getDepth() {
        return depth;
    }

    public void setDepth(Integer depth) {
        this.depth = depth;
    }
}
