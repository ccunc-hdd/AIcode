package com.huidiandian.ai.domain.vo;

import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.domain.vo.CategoryNode;

/**
 * AI 子系统节点 VO
 */
public class AiSubsystemNode extends CategoryNode {
    private static final long serialVersionUID = 1L;

    /** 是否为模块（有关联模型） */
    private boolean isModule;

    /** 节点类型 (1:子系统/分类, 2:模块) */
    private String nodeType;

    /** 关联的模型 ID */
    private Long modelId;

    /** 模型物理表名 */
    private String tableName;

    /** 模型描述 */
    private String tableComment;

    /** 前端临时 ID，用于新节点间的父子关联映射 */
    private Long tempId;

    public Long getTempId() {
        return tempId;
    }

    public void setTempId(Long tempId) {
        this.tempId = tempId;
    }

    public AiSubsystemNode() {
        super();
    }

    public AiSubsystemNode(SysLcModelTable model) {
        super();
        this.setId(model.getId());
        this.setName(model.getTableComment() != null ? model.getTableComment() : model.getTableName());
        this.setParentId(model.getCategoryId());
        this.setModule(true);
        this.setNodeType("2");
        this.setSort(model.getOrderNum());
        this.setModelId(model.getId());
        this.setTableName(model.getTableName());
        this.setTableComment(model.getTableComment());
    }

    public AiSubsystemNode(SysCategoryTree sysCategoryTree) {
        super(sysCategoryTree);
        this.setNodeType("1");
        this.setModule(false);
    }

    public boolean isModule() {
        return isModule;
    }

    public void setModule(boolean module) {
        isModule = module;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }

}
