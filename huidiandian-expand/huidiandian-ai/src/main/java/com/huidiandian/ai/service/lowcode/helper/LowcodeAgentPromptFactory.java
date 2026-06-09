package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;

/**
 * 低代码 Agent Prompt 请求构建工厂
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentPromptFactory {

    public PromptReqVo build(String promptId, AgentConvertReqVo vo) {
        PromptReqVo req = new PromptReqVo();
        req.setId(promptId);
        req.setNodeId(vo.getPageCategory());
        req.setModuleId(vo.getModelId());
        req.setTemplateId(vo.getTemplateId());
        return req;
    }
}
