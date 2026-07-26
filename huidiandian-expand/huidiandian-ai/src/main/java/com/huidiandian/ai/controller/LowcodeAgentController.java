package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 低代码智能 Agent 控制器
 */
@RestController
@RequestMapping("/ai/agent")
public class LowcodeAgentController extends BaseController {

    @Autowired
    private ILowcodeAgentService lowcodeAgentService;

    @Value("${ai.agent.sse-timeout-ms:1200000}")
    private long sseTimeoutMs;

    /**
     * 一键智能编写 (Agent)
     */
    @RateLimiter(time = 60, count = 5, limitType = LimitType.DEFAULT)
    @PostMapping(value = "/staticToDynamic", produces = "text/event-stream")
    public SseEmitter staticToDynamic(@RequestBody AgentConvertReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        return lowcodeAgentService.runConversionAgent(vo, emitter);
    }

    /**
     * 静态转动态 Convert（SSE）；握手失败返回 JSON + HTTP 状态码
     */
    @RateLimiter(time = 60, count = 5, limitType = LimitType.DEFAULT)
    @PostMapping(value = "/staticToDynamicConvert", produces = { "text/event-stream", "application/json" })
    public Object staticToDynamicConvert(@RequestBody AgentConvertReqVo vo, HttpServletResponse response) {
        AjaxResult preCheck = lowcodeAgentService.preCheckConvertStart(vo);
        if (preCheck != null) {
            Object httpStatus = preCheck.get("httpStatus");
            if (httpStatus instanceof Number number) {
                response.setStatus(number.intValue());
            }
            return preCheck;
        }
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        return lowcodeAgentService.runConvertAgent(vo, emitter);
    }

    /**
     * 查询挂起中的 convert 会话（P0 弱恢复）
     */
    @GetMapping("/staticToDynamicConvert/session")
    public AjaxResult getConvertSession(@RequestParam("templateId") String templateId,
            HttpServletResponse response) {
        AjaxResult result = lowcodeAgentService.getConvertPendingSession(templateId);
        Object httpStatus = result.get("httpStatus");
        if (httpStatus instanceof Number number) {
            response.setStatus(number.intValue());
        }
        return result;
    }

    /**
     * 取消 Agent 并释放模板锁
     */
    @PostMapping("/cancel")
    public AjaxResult cancel(@RequestBody AgentConvertReqVo vo) {
        lowcodeAgentService.cancelConversionAgent(vo);
        return success();
    }

    /**
     * 映射确认：write（缺省）或 convert（mode=convert）
     */
    @PostMapping("/confirmMapping")
    public AjaxResult confirmMapping(@RequestBody AgentConfirmReqVo vo, HttpServletResponse response) {
        AjaxResult result = lowcodeAgentService.confirmMapping(vo);
        Object httpStatus = result.get("httpStatus");
        if (httpStatus instanceof Number number) {
            response.setStatus(number.intValue());
        } else if (result.get("errorCode") != null) {
            String errorCode = String.valueOf(result.get("errorCode"));
            if (LowcodeAgentConstants.CODE_SESSION_NOT_FOUND.equals(errorCode)) {
                response.setStatus(404);
            } else if (LowcodeAgentConstants.CODE_CONFIRM_ALREADY_SUBMITTED.equals(errorCode)
                    || LowcodeAgentConstants.CODE_VERSION_CONFLICT.equals(errorCode)) {
                response.setStatus(409);
            } else if (LowcodeAgentConstants.CODE_MODE_PIPELINE_MISMATCH.equals(errorCode)
                    || LowcodeAgentConstants.CODE_MISSING_MAPPING.equals(errorCode)
                    || LowcodeAgentConstants.CODE_INVALID_SOURCE_DECISION.equals(errorCode)) {
                response.setStatus(400);
            }
        }
        return result;
    }
}
