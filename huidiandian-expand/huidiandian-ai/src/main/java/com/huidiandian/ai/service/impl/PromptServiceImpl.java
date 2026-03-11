package com.huidiandian.ai.service.impl;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.huidiandian.ai.mapper.PromptMapper;
import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.util.PromptVarsUtil;

/**
 * AI提示词Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class PromptServiceImpl implements IPromptService {
    @Autowired
    private PromptMapper aiPromptMapper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    /**
     * 查询AI提示词
     * 
     * @param id AI提示词主键
     * @return AI提示词
     */
    @Override
    public Prompt selectPromptById(Long id) {
        return aiPromptMapper.selectPromptById(id);
    }

    /**
     * 查询AI提示词列表
     * 
     * @param aiPrompt AI提示词
     * @return AI提示词
     */
    @Override
    public List<Prompt> selectPromptList(Prompt aiPrompt) {
        return aiPromptMapper.selectPromptList(aiPrompt);
    }

    /**
     * 新增AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    public int insertPrompt(Prompt aiPrompt) {
        return aiPromptMapper.insertPrompt(aiPrompt);
    }

    /**
     * 修改AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    public int updatePrompt(Prompt aiPrompt) {
        return aiPromptMapper.updatePrompt(aiPrompt);
    }

    /**
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的AI提示词主键
     * @return 结果
     */
    @Override
    public int deletePromptByIds(Long[] ids) {
        return aiPromptMapper.deletePromptByIds(ids);
    }

    /**
     * 删除AI提示词信息
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    @Override
    public int deletePromptById(Long id) {
        return aiPromptMapper.deletePromptById(id);
    }

    @Override
    public String detail(PromptReqVo vo) {
        Prompt prompt = aiPromptMapper.selectPromptById(Long.valueOf(vo.getId()));
        if (prompt == null) {
            return "";
        }
        String result = "";
        // output_type: '1' 链接类型，返回可用于 AI 处理的请求链接
        if ("1".equals(prompt.getOutputType())) {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes())
                    .getRequest();
            String currentPath = request.getScheme() + "://" + request.getServerName()
                    + (request.getServerPort() != 80 && request.getServerPort() != 443
                            ? ":" + request.getServerPort()
                            : "")
                    + request.getContextPath();
            result = "请按以下要求完成指定工作任务。具体要求详见：" + currentPath
                    + "/ai/prompt/link?id=" + vo.getId()
                    + "&nodeId=" + (vo.getNodeId() != null ? vo.getNodeId() : "")
                    + "&moduleId=" + (vo.getModuleId() != null ? vo.getModuleId() : "")
                    + "&templateId=" + (vo.getTemplateId() != null ? vo.getTemplateId() : "")
                    + "&columnId=" + (vo.getColumnId() != null ? vo.getColumnId() : "")
                    + "&dataId=" + (vo.getDataId() != null ? vo.getDataId() : "");
        }
        // output_type: '0' 文本类型，替换变量后返回内容
        if ("0".equals(prompt.getOutputType())) {
            result = prompt(vo);
        }
        return result;
    }

    @Override
    public String prompt(PromptReqVo vo) {
        if (vo.getId() == null || vo.getId().isEmpty()) {
            return "";
        }
        Prompt prompt = aiPromptMapper.selectPromptById(Long.valueOf(vo.getId()));
        if (prompt == null) {
            return "";
        }
        return promptVarsUtil.replaceAll(prompt.getContent(),
                vo.getNodeId(), vo.getModuleId(), vo.getTemplateId(),
                vo.getColumnId(), vo.getDataId());
    }
}
