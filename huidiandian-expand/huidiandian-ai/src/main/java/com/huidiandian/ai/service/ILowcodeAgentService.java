package com.huidiandian.ai.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;

/**
 * 低代码静态转动态 Agent 业务接口
 * 
 * @author huidiandian
 */
public interface ILowcodeAgentService {
    
    /**
     * 执行静态转动态 Agent 转换流程
     * 
     * @param vo 请求参数
     * @param emitter SSE 发送器
     * @return SseEmitter
     */
    SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter);
}
