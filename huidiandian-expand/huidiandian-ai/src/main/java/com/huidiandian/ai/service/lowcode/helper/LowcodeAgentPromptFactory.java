package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent Prompt 请求构建工厂
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentPromptFactory {

    public PromptReqVo build(String promptId, AgentConvertReqVo vo) {
        return build(promptId, vo, null);
    }

    /**
     * 构建 Prompt 请求；nodeId/moduleId 优先取请求参数，缺失时回退页面 source（与 hydrateSourceFromRequest 对称）。
     */
    public PromptReqVo build(String promptId, AgentConvertReqVo vo, SysLcPageSource source) {
        PromptReqVo req = new PromptReqVo();
        req.setId(promptId);
        req.setTemplateId(vo.getTemplateId());
        req.setNodeId(resolveNodeId(vo, source));
        req.setModuleId(resolveModuleId(vo, source));
        return req;
    }

    private String resolveNodeId(AgentConvertReqVo vo, SysLcPageSource source) {
        if (vo != null && StringUtils.isNotEmpty(vo.getPageCategory())) {
            return vo.getPageCategory();
        }
        if (source != null && source.getPageCategory() != null) {
            return String.valueOf(source.getPageCategory());
        }
        return null;
    }

    private String resolveModuleId(AgentConvertReqVo vo, SysLcPageSource source) {
        if (vo != null && StringUtils.isNotEmpty(vo.getModelId())) {
            return vo.getModelId();
        }
        if (source != null && source.getModelId() != null) {
            return String.valueOf(source.getModelId());
        }
        return null;
    }
}
