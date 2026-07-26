package com.huidiandian.ai.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * 低代码静态转动态 Agent 业务接口
 * 
 * @author huidiandian
 */
public interface ILowcodeAgentService {
    
    /**
     * 执行一键编写 Agent 流程
     */
    SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter);

    /**
     * 执行静态转动态 Convert 流程（握手失败时由 Controller 预检返回 JSON）
     */
    SseEmitter runConvertAgent(AgentConvertReqVo vo, SseEmitter emitter);

    /**
     * 查询挂起中的 convert 会话
     */
    AjaxResult getConvertPendingSession(String templateId);

    /**
     * 取消指定模板的 Agent 转换并释放模板锁
     */
    void cancelConversionAgent(AgentConvertReqVo vo);

    /**
     * 提交用户确认（write / convert）
     */
    AjaxResult confirmMapping(AgentConfirmReqVo vo);

    /**
     * convert 启动预检；失败返回带 code 的 AjaxResult，成功返回 null
     */
    AjaxResult preCheckConvertStart(AgentConvertReqVo vo);
}
