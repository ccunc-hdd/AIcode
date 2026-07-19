package com.huidiandian.ai.domain.vo;

import java.util.List;
import java.util.Map;

/**
 * 页面优化请求参数 VO
 *
 * @author huidiandian
 */
public class PageOptimizeReqVo {

    /** 页面模板 ID (对应 sys_lc_page_source) */
    private String templateId;

    /** 主业务表模型 ID (可选) */
    private String modelId;

    /** 页面分类/应用 ID (可选) */
    private String pageCategory;

    /** 用户输入的优化需求描述 */
    private String requirement;

    /** 识别出的自定义组件名列表 */
    private List<String> customComponents;

    /** 页面中 LcList 组件的插槽作用域变量上下文列表 */
    private List<Map<String, Object>> lcListSlotInfo;

    /** 编辑器当前页面源码（手动解包时直接传入，避免读取过期的 DB 版本） */
    private String vueSource;

    /** 用户选择集成的关联数据服务列表（含集成方式） */
    private List<Map<String, Object>> selectedDataServices;

    /** 用户粘贴的编译/运行时报错或异常现象（可选，优先采信） */
    private String errorContext;

    /** AI 优化会话 ID（前端生成，贯穿草稿 Accept/Reject） */
    private String sessionId;

    /** 变更批次 ID（本轮 submit 稳定；重试沿用；下一轮新建） */
    private String batchId;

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

    public String getRequirement() {
        return requirement;
    }

    public void setRequirement(String requirement) {
        this.requirement = requirement;
    }

    public List<String> getCustomComponents() {
        return customComponents;
    }

    public void setCustomComponents(List<String> customComponents) {
        this.customComponents = customComponents;
    }

    public List<Map<String, Object>> getLcListSlotInfo() {
        return lcListSlotInfo;
    }

    public void setLcListSlotInfo(List<Map<String, Object>> lcListSlotInfo) {
        this.lcListSlotInfo = lcListSlotInfo;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public List<Map<String, Object>> getSelectedDataServices() {
        return selectedDataServices;
    }

    public void setSelectedDataServices(List<Map<String, Object>> selectedDataServices) {
        this.selectedDataServices = selectedDataServices;
    }

    public String getErrorContext() {
        return errorContext;
    }

    public void setErrorContext(String errorContext) {
        this.errorContext = errorContext;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }
}
