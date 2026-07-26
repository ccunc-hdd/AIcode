package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.convert.AdditionalBindableNode;
import com.huidiandian.ai.domain.vo.convert.BindingPlan;
import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.domain.vo.convert.DegradedNode;
import com.huidiandian.ai.domain.vo.convert.FormFieldComponentOverride;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 静态转动态流水线上下文（S1–S7）。
 */
public class StaticToDynamicContext {

    private final String sessionId;
    private final String pipelineType = "convert";
    private final AgentConvertReqVo vo;
    private SseEmitter emitter;

    private String vueSource;
    private String vueSnapshot;
    private Integer expectedVersion;
    private BindingPlan bindingPlan;
    private List<ConvertFieldMapping> confirmedFieldMappings;
    private List<DataSourceDecision> confirmedDecisions;
    private List<AdditionalBindableNode> additionalNodes;
    private JSONObject mappingJson;
    private List<FormFieldComponentOverride> formFieldOverrides;
    private Map<String, String> passedSqlByCode = new HashMap<>();
    private List<SysLcDataService> serviceDrafts = new ArrayList<>();
    private String scriptSetup;
    private String template;
    private List<String> warnings = new ArrayList<>();
    private List<DegradedNode> degradedNodes = new ArrayList<>();
    private String templateId;
    private String modelId;
    private String pageCategory;
    private boolean allowNative;
    private SysLcPageSource source;
    private final AtomicBoolean confirmSubmitted = new AtomicBoolean(false);
    private List<Map<String, String>> allocatedServiceCodes = new ArrayList<>();

    public StaticToDynamicContext(AgentConvertReqVo vo, SseEmitter emitter, String sessionId) {
        this.vo = vo;
        this.emitter = emitter;
        this.sessionId = sessionId;
        if (vo != null) {
            this.templateId = vo.getTemplateId();
            this.modelId = vo.getModelId();
            this.pageCategory = vo.getPageCategory();
            this.allowNative = vo.isAllowNativeEnabled();
        }
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getPipelineType() {
        return pipelineType;
    }

    public AgentConvertReqVo getVo() {
        return vo;
    }

    public SseEmitter getEmitter() {
        return emitter;
    }

    public void setEmitter(SseEmitter emitter) {
        this.emitter = emitter;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public String getVueSnapshot() {
        return vueSnapshot;
    }

    public void setVueSnapshot(String vueSnapshot) {
        this.vueSnapshot = vueSnapshot;
    }

    public Integer getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Integer expectedVersion) {
        this.expectedVersion = expectedVersion;
    }

    public BindingPlan getBindingPlan() {
        return bindingPlan;
    }

    public void setBindingPlan(BindingPlan bindingPlan) {
        this.bindingPlan = bindingPlan;
    }

    public List<ConvertFieldMapping> getConfirmedFieldMappings() {
        return confirmedFieldMappings;
    }

    public void setConfirmedFieldMappings(List<ConvertFieldMapping> confirmedFieldMappings) {
        this.confirmedFieldMappings = confirmedFieldMappings;
    }

    public List<DataSourceDecision> getConfirmedDecisions() {
        return confirmedDecisions;
    }

    public void setConfirmedDecisions(List<DataSourceDecision> confirmedDecisions) {
        this.confirmedDecisions = confirmedDecisions;
    }

    public List<AdditionalBindableNode> getAdditionalNodes() {
        return additionalNodes;
    }

    public void setAdditionalNodes(List<AdditionalBindableNode> additionalNodes) {
        this.additionalNodes = additionalNodes;
    }

    public JSONObject getMappingJson() {
        return mappingJson;
    }

    public void setMappingJson(JSONObject mappingJson) {
        this.mappingJson = mappingJson;
    }

    public List<FormFieldComponentOverride> getFormFieldOverrides() {
        return formFieldOverrides;
    }

    public void setFormFieldOverrides(List<FormFieldComponentOverride> formFieldOverrides) {
        this.formFieldOverrides = formFieldOverrides;
    }

    public Map<String, String> getPassedSqlByCode() {
        return passedSqlByCode;
    }

    public void setPassedSqlByCode(Map<String, String> passedSqlByCode) {
        this.passedSqlByCode = passedSqlByCode;
    }

    public List<SysLcDataService> getServiceDrafts() {
        return serviceDrafts;
    }

    public void setServiceDrafts(List<SysLcDataService> serviceDrafts) {
        this.serviceDrafts = serviceDrafts;
    }

    public String getScriptSetup() {
        return scriptSetup;
    }

    public void setScriptSetup(String scriptSetup) {
        this.scriptSetup = scriptSetup;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public List<DegradedNode> getDegradedNodes() {
        return degradedNodes;
    }

    public void setDegradedNodes(List<DegradedNode> degradedNodes) {
        this.degradedNodes = degradedNodes;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public String getPageCategory() {
        return pageCategory;
    }

    public void setPageCategory(String pageCategory) {
        this.pageCategory = pageCategory;
    }

    public boolean isAllowNative() {
        return allowNative;
    }

    public void setAllowNative(boolean allowNative) {
        this.allowNative = allowNative;
    }

    public SysLcPageSource getSource() {
        return source;
    }

    public void setSource(SysLcPageSource source) {
        this.source = source;
    }

    public AtomicBoolean getConfirmSubmitted() {
        return confirmSubmitted;
    }

    public List<Map<String, String>> getAllocatedServiceCodes() {
        return allocatedServiceCodes;
    }

    public void setAllocatedServiceCodes(List<Map<String, String>> allocatedServiceCodes) {
        this.allocatedServiceCodes = allocatedServiceCodes;
    }
}
