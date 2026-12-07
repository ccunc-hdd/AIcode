package com.huidiandian.ai.domain.vo;

import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.domain.vo.CategoryNode;

/**
 * AI 子系统节点 VO
 */
public class AiSubsystemNode extends CategoryNode {
    private static final long serialVersionUID = 1L;

    /** 是否为模块（有关联模型） */
    private boolean isModule;

    /** 节点类型 (1:子系统/分类, 2:模块/模型, 3:页面) */
    private String nodeType;

    /** 关联的模型 ID */
    private Long modelId;

    /** 模型/页面 物理表名或组件码 */
    private String tableName;

    /** 模型/页面 描述或标题 */
    private String tableComment;

    /** 页面类型 */
    private Long pageType;

    /** 前端临时 ID，用于新节点间的父子关联映射 */
    private Long tempId;

    /** 是否有子节点（用于懒加载） */
    private Boolean hasChildren;

    /** 页面是否已编写 (基于 vueSource 判断) */
    private boolean isEdit;

    public boolean isEdit() {
        return isEdit;
    }

    public void setEdit(boolean edit) {
        isEdit = edit;
    }

    /** 手机端页面是否已编写 */
    private boolean isMobileEdit;

    public boolean isMobileEdit() {
        return isMobileEdit;
    }

    public void setMobileEdit(boolean mobileEdit) {
        isMobileEdit = mobileEdit;
    }

    public Long getTempId() {
        return tempId;
    }

    public void setTempId(Long tempId) {
        this.tempId = tempId;
    }

    public Boolean getHasChildren() {
        return hasChildren;
    }

    public void setHasChildren(Boolean hasChildren) {
        this.hasChildren = hasChildren;
    }

    public AiSubsystemNode() {
        super();
    }

    public AiSubsystemNode(SysLcModelTable model) {
        super();
        this.setId(model.getId());
        this.setLabel(model.getModuleName() != null ? model.getModuleName() : model.getTableName());
        this.setParentId(model.getCategoryId());
        this.setModule(true);
        this.setNodeType(LowCodeConstants.NODE_TYPE_MODULE);
        this.setSort(model.getOrderNum());
        this.setModelId(model.getId());
        this.setTableName(model.getTableName());
        this.setTableComment(model.getTableComment());
    }

    public AiSubsystemNode(SysCategoryTree sysCategoryTree) {
        super();
        this.setId(sysCategoryTree.getId());
        this.setLabel(sysCategoryTree.getNodeName());
        this.setValue(sysCategoryTree.getNodeValue());
        this.setParentId(sysCategoryTree.getParentId());
        this.setType(sysCategoryTree.getCategoryType());
        this.setSort(sysCategoryTree.getOrderNum());
        this.setNodeType(LowCodeConstants.NODE_TYPE_SUBSYSTEM);
        this.setModule(false);
    }

    public AiSubsystemNode(SysLcPageSource pageSource) {
        super();
        this.setId(pageSource.getId());
        this.setLabel(pageSource.getPageName());
        // 设置父节点：优先使用模型 ID，若为空则解析分类 ID
        Long parentId = pageSource.getModelId();
        if (parentId == null && pageSource.getPageCategory() != null) {
            parentId = pageSource.getPageCategory();
        }
        this.setParentId(parentId);
        this.setNodeType(LowCodeConstants.NODE_TYPE_PAGE);
        this.setModule(false);
        this.setModelId(pageSource.getModelId());
        this.setPageType(pageSource.getPageCategory()); // 对应分类或类型
        this.setTableName(pageSource.getPageCode());
        this.setTableComment(pageSource.getPageDescription());
        this.setEdit(pageSource.getVueSource() != null && !pageSource.getVueSource().isEmpty());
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

    public Long getPageType() {
        return pageType;
    }

    public void setPageType(Long pageType) {
        this.pageType = pageType;
    }

    /** 子系统功能描述/需求 */
    private String requirements;

    /** 若该页面由通用工作门户配置生成，则为配置 ID */
    private Long workPortalConfigId;

    /** 若该页面由通用工作台配置生成，则为配置 ID */
    private Long workbenchConfigId;

    public String getRequirements() {
        return requirements;
    }

    public void setRequirements(String requirements) {
        this.requirements = requirements;
    }

    public Long getWorkPortalConfigId() {
        return workPortalConfigId;
    }

    public void setWorkPortalConfigId(Long workPortalConfigId) {
        this.workPortalConfigId = workPortalConfigId;
    }

    public Long getWorkbenchConfigId() {
        return workbenchConfigId;
    }

    public void setWorkbenchConfigId(Long workbenchConfigId) {
        this.workbenchConfigId = workbenchConfigId;
    }

}
