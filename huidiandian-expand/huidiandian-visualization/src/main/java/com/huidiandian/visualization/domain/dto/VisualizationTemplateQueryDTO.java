package com.huidiandian.visualization.domain.dto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 可视化模板分页查询 DTO
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class VisualizationTemplateQueryDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String moduleId;
    private String name;
    private String pageName;
    private Integer isTemplate;
    private Integer isPc;
    private Integer showType;
    /** 独立页面过滤：1-仅查询未关联业务模块的页面 */
    private Integer standalone;

    public String getModuleId() {
        return moduleId;
    }

    public void setModuleId(String moduleId) {
        this.moduleId = moduleId;
    }

    public Integer getStandalone() {
        return standalone;
    }

    public void setStandalone(Integer standalone) {
        this.standalone = standalone;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public Integer getIsTemplate() {
        return isTemplate;
    }

    public void setIsTemplate(Integer isTemplate) {
        this.isTemplate = isTemplate;
    }

    public Integer getIsPc() {
        return isPc;
    }

    public void setIsPc(Integer isPc) {
        this.isPc = isPc;
    }

    public Integer getShowType() {
        return showType;
    }

    public void setShowType(Integer showType) {
        this.showType = showType;
    }
}
