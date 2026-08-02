package com.huidiandian.ai.service.lowcode.helper;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent Prompt 请求构建工厂
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentPromptFactory {

    @Autowired
    private PromptVarsUtil promptVarsUtil;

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

    /**
     * 从 resources/prompts 目录读取本地提示词文件并执行变量替换。
     */
    public String buildPromptText(String promptId, AgentConvertReqVo vo, SysLcPageSource source) {
        String fileName = getPromptFileName(promptId);
        if (StringUtils.isEmpty(fileName)) {
            return "";
        }
        try {
            ClassPathResource resource = new ClassPathResource("prompts/" + fileName);
            String content = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            PromptReqVo req = build(promptId, vo, source);
            if (promptVarsUtil == null) {
                return content;
            }
            return promptVarsUtil.replaceAll(content,
                    req.getNodeId(), req.getModuleId(), req.getTemplateId(),
                    req.getColumnId(), req.getDataId(), req.getDataServiceId(), req.getSelectedModelIds());
        } catch (Exception e) {
            throw new RuntimeException("读取提示词文件失败: " + fileName, e);
        }
    }

    private String getPromptFileName(String promptId) {
        if (LowcodeAgentConstants.PROMPT_ID_WRITE_W1.equals(promptId)) {
            return "prompt_write_w1_plan.text";
        }
        if (LowcodeAgentConstants.PROMPT_ID_WRITE_W2.equals(promptId)) {
            return "prompt_write_w2_sql.text";
        }
        if (LowcodeAgentConstants.PROMPT_ID_WRITE_W3.equals(promptId)) {
            return "prompt_write_w3_vue.text";
        }
        return null;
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
