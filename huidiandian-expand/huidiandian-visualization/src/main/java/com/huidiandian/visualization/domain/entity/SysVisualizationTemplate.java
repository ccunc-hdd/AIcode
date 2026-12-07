package com.huidiandian.visualization.domain.entity;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 可视化页面设计模板实体
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class SysVisualizationTemplate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private String id;

    /**
     * 关联模板定义ID
     */
    private String templateId;

    /**
     * 关联业务模块/模型ID
     */
    private String moduleId;

    /**
     * 模板/页面设计名称
     */
    private String name;

    /**
     * 终端类型 (1: PC版, 0: 移动版)
     */
    private Integer isPc;

    /**
     * 是否设为通用模板 (1: 是, 0: 否)
     */
    private Integer isTemplate;

    /**
     * 目标生成页面标识/路径
     */
    private String pageName;

    /**
     * 页面类型 (1: 表单页面, 2: 展示页面)
     */
    private Integer showType;

    /**
     * 画布配置JSON (包含html组件树、form全局配置、dynamicsComponentList)
     */
    private String configs;

    /**
     * 删除标志 (0代表存在 2代表删除)
     */
    private String delFlag;

    /**
     * 模块名称 (非物理列)
     */
    private String moduleName;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getModuleId() {
        return moduleId;
    }

    public void setModuleId(String moduleId) {
        this.moduleId = moduleId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getIsPc() {
        return isPc;
    }

    public void setIsPc(Integer isPc) {
        this.isPc = isPc;
    }

    public Integer getIsTemplate() {
        return isTemplate;
    }

    public void setIsTemplate(Integer isTemplate) {
        this.isTemplate = isTemplate;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public Integer getShowType() {
        return showType;
    }

    public void setShowType(Integer showType) {
        this.showType = showType;
    }

    public String getConfigs() {
        return configs;
    }

    public void setConfigs(String configs) {
        this.configs = configs;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }
}
