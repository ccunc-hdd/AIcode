package com.huidiandian.ai.service.lowcode.helper;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.ArtifactStore;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent 单次转换流水线上下文
 *
 * @author huidiandian
 */
public class LowcodeConversionContext {

    private final AgentConvertReqVo vo;
    private final SseEmitter emitter;
    private final String sessionId;
    /** 全链路追踪 ID，默认与 sessionId 相同 */
    private final String traceId;
    private final ArtifactStore artifactStore = new ArtifactStore();
    private SysLcPageSource source;

    /** 步骤 1.1b 页面布局 JSON（&lt;page-layout&gt;） */
    private String pageLayoutResult;

    /** 布局注入后解析结果（含 subTable/varPrefix 补全），供 CRUD Script 注入 */
    private String resolvedPageLayoutResult;

    /** @deprecated 使用 {@link #pageLayoutResult} */
    private String formBindingsResult;

    // ==================== 步骤进度跟踪 ====================

    /**
     * 当前已执行的步骤序号（从 0 开始，每次调用 nextStepLabel 时自动加 1）。
     * 使用 AtomicInteger 以保证多调用场景下序号的线程安全。
     */
    private final AtomicInteger stepCounter = new AtomicInteger(0);

    /**
     * 结构化 SSE 事件单调递增序号（从 1 起）。
     */
    private final AtomicInteger eventSeq = new AtomicInteger(0);

    /**
     * 流水线主步骤总数，运行前由 Pipeline 根据实际执行路径设置。
     * 默认值 3 对应一键编写流程（W1 → W2 → W3）。
     */
    private int totalSteps = 3;

    public LowcodeConversionContext(AgentConvertReqVo vo, SseEmitter emitter, String sessionId) {
        this.vo = vo;
        this.emitter = emitter;
        this.sessionId = sessionId;
        this.traceId = sessionId;
    }

    /**
     * 设置流水线主步骤总数，由具体 Pipeline 在确定实际执行路径后调用。
     *
     * @param totalSteps 总步骤数
     */
    public void setTotalSteps(int totalSteps) {
        this.totalSteps = totalSteps;
    }

    /**
     * 将步骤计数器重置为指定值（0 表示从第 1 步开始）。
     * 由 Pipeline 重置计数。
     *
     * @param value 计数器重置值
     */
    public void resetStepCounter(int value) {
        stepCounter.set(value);
    }

    /**
     * 自增步骤计数并返回格式化的步骤标签，例如 {@code [1/7]}。
     * 每次调用时步骤序号加 1，适合在每个主步骤方法入口处调用一次。
     *
     * @return 格式化步骤标签字符串
     */
    public String nextStepLabel() {
        int current = stepCounter.incrementAndGet();
        return "[" + current + "/" + totalSteps + "]";
    }

    /**
     * 返回当前步骤标签（不递增计数器），用于同一步骤内的多次消息推送。
     *
     * @return 格式化步骤标签字符串
     */
    public String currentStepLabel() {
        int current = stepCounter.get();
        return "[" + current + "/" + totalSteps + "]";
    }

    /**
     * 分配下一个结构化 SSE 事件序号（单调递增，从 1 起）。
     */
    public int nextEventSeq() {
        return eventSeq.incrementAndGet();
    }

    public int getEventSeq() {
        return eventSeq.get();
    }

    public ArtifactStore getArtifactStore() {
        return artifactStore;
    }

    public String getTraceId() {
        return traceId;
    }

    public AgentConvertReqVo getVo() {
        return vo;
    }

    public SseEmitter getEmitter() {
        return emitter;
    }

    public String getSessionId() {
        return sessionId;
    }

    public SysLcPageSource getSource() {
        return source;
    }

    public void setSource(SysLcPageSource source) {
        this.source = source;
    }

    public String getPageLayoutResult() {
        return pageLayoutResult != null ? pageLayoutResult : formBindingsResult;
    }

    public void setPageLayoutResult(String pageLayoutResult) {
        this.pageLayoutResult = pageLayoutResult;
        this.formBindingsResult = pageLayoutResult;
    }

    public String getFormBindingsResult() {
        return getPageLayoutResult();
    }

    public void setFormBindingsResult(String formBindingsResult) {
        setPageLayoutResult(formBindingsResult);
    }

    public String getResolvedPageLayoutResult() {
        return StringUtils.isNotEmpty(resolvedPageLayoutResult)
                ? resolvedPageLayoutResult
                : getPageLayoutResult();
    }

    public void setResolvedPageLayoutResult(String resolvedPageLayoutResult) {
        this.resolvedPageLayoutResult = resolvedPageLayoutResult;
    }

    private String sqlAliasCoverageError;

    public String getSqlAliasCoverageError() {
        return sqlAliasCoverageError;
    }

    public void setSqlAliasCoverageError(String sqlAliasCoverageError) {
        this.sqlAliasCoverageError = sqlAliasCoverageError;
    }
}
