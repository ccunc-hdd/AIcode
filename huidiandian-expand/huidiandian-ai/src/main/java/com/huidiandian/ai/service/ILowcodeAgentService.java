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
     * 执行静态转动态 Agent 转换流程
     */
    SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter);

    /**
     * 取消指定模板的 Agent 转换并释放模板锁
     */
    void cancelConversionAgent(AgentConvertReqVo vo);

    /**
     * 提交一键编写中途用户确认（分区表 / SQL 字段映射）
     */
    AjaxResult confirmMapping(AgentConfirmReqVo vo);
}
