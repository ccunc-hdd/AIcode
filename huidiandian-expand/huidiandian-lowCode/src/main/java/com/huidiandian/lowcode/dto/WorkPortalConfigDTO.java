package com.huidiandian.lowcode.dto;

import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.domain.SysLcWorkPortalStatStage;

import java.util.List;

/**
 * 通用工作门户配置聚合 DTO
 */
public class WorkPortalConfigDTO extends SysLcWorkPortalConfig {
    private static final long serialVersionUID = 1L;

    private List<SysLcWorkPortalBizStage> bizStages;
    private List<SysLcWorkPortalStatStage> statStages;

    public List<SysLcWorkPortalBizStage> getBizStages() {
        return bizStages;
    }

    public void setBizStages(List<SysLcWorkPortalBizStage> bizStages) {
        this.bizStages = bizStages;
    }

    public List<SysLcWorkPortalStatStage> getStatStages() {
        return statStages;
    }

    public void setStatStages(List<SysLcWorkPortalStatStage> statStages) {
        this.statStages = statStages;
    }
}
