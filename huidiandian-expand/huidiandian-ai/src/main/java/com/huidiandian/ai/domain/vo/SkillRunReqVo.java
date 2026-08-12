package com.huidiandian.ai.domain.vo;

/**
 * 技能点执行（按 SKILL.md 调用 DeepSeek 逐步完善页面）请求参数 VO
 *
 * <p>独立于 {@code StaticToDynamicPipeline} 的轻量实现入口：前端点击按钮后，
 * 将当前页面（模板 ID + 源码）提交给后端，后端按技能点步骤逐步生成数据服务、
 * 改造前端源码并落库保存，全程 SSE 实时汇报进度、支持手动结束。</p>
 *
 * @author huidiandian
 */
public class SkillRunReqVo {

    /** 页面模板 ID（sys_lc_page_source.id） */
    private String templateId;

    /** 主业务表模型 ID（可选） */
    private String modelId;

    /** 页面分类/应用 ID（可选，对应 X-App-Id 子系统） */
    private String pageCategory;

    /** 当前页面 Vue 源码（前端编辑器内容，优先于数据库快照） */
    private String vueSource;

    /** 是否允许执行（预留：true 则立即执行，false 仅返回分析结果） */
    private Boolean execute;

    /** 继续优化需求（手动输入）：非空时本次为「继续优化」模式，基于上次优化结果进一步完善页面 */
    private String optimizeReq;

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

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public Boolean getExecute() {
        return execute;
    }

    public void setExecute(Boolean execute) {
        this.execute = execute;
    }

    public String getOptimizeReq() {
        return optimizeReq;
    }

    public void setOptimizeReq(String optimizeReq) {
        this.optimizeReq = optimizeReq;
    }
}
