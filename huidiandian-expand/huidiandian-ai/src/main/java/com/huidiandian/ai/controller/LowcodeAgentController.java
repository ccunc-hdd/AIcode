package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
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

    /**
     * 一键智能静态转动态 (Agent)
     */
    @RateLimiter(time = 60, count = 5, limitType = LimitType.DEFAULT)
    @PostMapping(value = "/staticToDynamic", produces = "text/event-stream")
    public SseEmitter staticToDynamic(@RequestBody AgentConvertReqVo vo) {
        // 设置 20 分钟超时时间，给多步大语言模型交互及 Vite 编译测试留足时间
        SseEmitter emitter = new SseEmitter(1200000L);
        return lowcodeAgentService.runConversionAgent(vo, emitter);
    }

    /**
     * 取消一键转换并释放模板锁（用户暂停或残留锁清理）
     */
    @PostMapping("/cancel")
    public AjaxResult cancel(@RequestBody AgentConvertReqVo vo) {
        lowcodeAgentService.cancelConversionAgent(vo);
        return success();
    }
}
