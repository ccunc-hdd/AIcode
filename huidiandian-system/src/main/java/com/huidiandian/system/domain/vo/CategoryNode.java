package com.huidiandian.system.domain.vo;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * 树形类别节点VO
 * 
 * @author huidiandian
 */
public class CategoryNode implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 节点ID */
    private Long id;

    /** 节点名称 */
    private String label;

    /** 节点值 */
    private String value;

    /** 上级节点ID */
    private Long parentId;

    /** 类别标识 */
    private String type;

    /** 排序 */
    private Integer sort;

    /** 子节点 */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<CategoryNode> children;

    public CategoryNode() {
    }

    public CategoryNode(SysCategoryTree tree) {
        this.id = tree.getId();
        this.label = tree.getNodeName();
        this.value = tree.getNodeValue();
        this.parentId = tree.getParentId();
        this.type = tree.getCategoryType();
        this.sort = tree.getOrderNum();
        if (tree.getChildren() != null && !tree.getChildren().isEmpty()) {
            this.children = tree.getChildren().stream()
                    .map(child -> new CategoryNode((SysCategoryTree) child))
                    .collect(Collectors.toList());
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public List<CategoryNode> getChildren() {
        return children;
    }

    public void setChildren(List<CategoryNode> children) {
        this.children = children;
    }
}
