package com.huidiandian.system.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.huidiandian.common.core.domain.TreeEntity;

/**
 * 通用树形类别对象 sys_category_tree
 * 
 * @author huidiandian
 */
public class SysCategoryTree extends TreeEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 类别编码 */
    private String categoryType;

    /** 节点名称 */
    private String nodeName;

    /** 节点值 */
    private String nodeValue;

    /** 状态(0正常 1停用) */
    private String status;

    /** 额外数据 */
    private String extData;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setCategoryType(String categoryType) {
        this.categoryType = categoryType;
    }

    public String getCategoryType() {
        return categoryType;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeValue(String nodeValue) {
        this.nodeValue = nodeValue;
    }

    public String getNodeValue() {
        return nodeValue;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setExtData(String extData) {
        this.extData = extData;
    }

    public String getExtData() {
        return extData;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("categoryType", getCategoryType())
                .append("parentId", getParentId())
                .append("ancestors", getAncestors())
                .append("nodeName", getNodeName())
                .append("nodeValue", getNodeValue())
                .append("orderNum", getOrderNum())
                .append("status", getStatus())
                .append("extData", getExtData())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .toString();
    }
}
