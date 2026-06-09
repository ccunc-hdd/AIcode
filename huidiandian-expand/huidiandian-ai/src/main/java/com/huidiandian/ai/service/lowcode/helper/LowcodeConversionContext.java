package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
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
    private SysLcPageSource source;

    /** 步骤 1.1b 页面布局 JSON（&lt;page-layout&gt;） */
    private String pageLayoutResult;

    /** @deprecated 使用 {@link #pageLayoutResult} */
    private String formBindingsResult;

    public LowcodeConversionContext(AgentConvertReqVo vo, SseEmitter emitter, String sessionId) {
        this.vo = vo;
        this.emitter = emitter;
        this.sessionId = sessionId;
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
}
