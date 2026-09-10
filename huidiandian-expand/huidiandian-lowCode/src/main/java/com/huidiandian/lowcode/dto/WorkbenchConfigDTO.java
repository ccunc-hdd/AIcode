package com.huidiandian.lowcode.dto;

import com.huidiandian.lowcode.domain.SysLcWorkbenchBizRule;
import com.huidiandian.lowcode.domain.SysLcWorkbenchCategory;
import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;

import java.util.List;

/**
 * 通用工作台配置聚合DTO
 */
public class WorkbenchConfigDTO extends SysLcWorkbenchConfig {
    private static final long serialVersionUID = 1L;

    private List<SysLcWorkbenchBizRule> bizRules;
    private List<SysLcWorkbenchCategory> categories;

    public List<SysLcWorkbenchBizRule> getBizRules() { return bizRules; }
    public void setBizRules(List<SysLcWorkbenchBizRule> bizRules) { this.bizRules = bizRules; }
    public List<SysLcWorkbenchCategory> getCategories() { return categories; }
    public void setCategories(List<SysLcWorkbenchCategory> categories) { this.categories = categories; }
}
