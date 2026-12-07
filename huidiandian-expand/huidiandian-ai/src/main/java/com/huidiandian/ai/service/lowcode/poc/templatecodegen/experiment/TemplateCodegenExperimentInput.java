package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 对照实验冻结输入（同一输入跑 pure_model 与 template_assisted）。
 */
public final class TemplateCodegenExperimentInput {

    private final String experimentId;
    private final MappingPlan mappingPlan;
    private final JSONObject overlay;
    private final List<SysLcDataService> services;
    private final Map<String, String> fieldMapping;
    private final SysLcPageSource pageSource;

    public TemplateCodegenExperimentInput(String experimentId, MappingPlan mappingPlan, JSONObject overlay,
            List<SysLcDataService> services, Map<String, String> fieldMapping, SysLcPageSource pageSource) {
        this.experimentId = experimentId;
        this.mappingPlan = mappingPlan;
        this.overlay = overlay;
        this.services = services == null ? List.of() : List.copyOf(services);
        this.fieldMapping = fieldMapping == null ? Map.of() : Map.copyOf(fieldMapping);
        this.pageSource = pageSource;
    }

    public String getExperimentId() {
        return experimentId;
    }

    public MappingPlan getMappingPlan() {
        return mappingPlan;
    }

    public JSONObject getOverlay() {
        return overlay;
    }

    public JSONObject getMappingJson() {
        return mappingPlan != null ? mappingPlan.getMappingJson() : null;
    }

    public List<SysLcDataService> getServices() {
        return services;
    }

    public Map<String, String> getFieldMapping() {
        return fieldMapping;
    }

    public SysLcPageSource getPageSource() {
        return pageSource;
    }
}
