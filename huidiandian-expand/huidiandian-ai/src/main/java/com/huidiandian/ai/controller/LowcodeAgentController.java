package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;

/**
 * 低代码智能 Agent 控制器
 * 
 * @author huidiandian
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
     * 取消一键编写并释放模板锁（用户暂停或残留锁清理）
     */
    @PostMapping("/cancel")
    public AjaxResult cancel(@RequestBody AgentConvertReqVo vo) {
        lowcodeAgentService.cancelConversionAgent(vo);
        return success();
    }

    /**
     * 一键编写中途确认：分区表映射 / SQL 字段映射
     */
    @PostMapping("/confirmMapping")
    public AjaxResult confirmMapping(@RequestBody AgentConfirmReqVo vo) {
        return lowcodeAgentService.confirmMapping(vo);
    }
}
