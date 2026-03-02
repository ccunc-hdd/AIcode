package com.huidiandian.ai.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.mapper.AiPromptMapper;
import com.huidiandian.ai.domain.AiPrompt;
import com.huidiandian.ai.service.IAiPromptService;

/**
 * AI提示词Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class AiPromptServiceImpl implements IAiPromptService 
{
    @Autowired
    private AiPromptMapper aiPromptMapper;

    /**
     * 查询AI提示词
     * 
     * @param id AI提示词主键
     * @return AI提示词
     */
    @Override
    public AiPrompt selectAiPromptById(Long id)
    {
        return aiPromptMapper.selectAiPromptById(id);
    }

    /**
     * 查询AI提示词列表
     * 
     * @param aiPrompt AI提示词
     * @return AI提示词
     */
    @Override
    public List<AiPrompt> selectAiPromptList(AiPrompt aiPrompt)
    {
        return aiPromptMapper.selectAiPromptList(aiPrompt);
    }

    /**
     * 新增AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    public int insertAiPrompt(AiPrompt aiPrompt)
    {
        return aiPromptMapper.insertAiPrompt(aiPrompt);
    }

    /**
     * 修改AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    public int updateAiPrompt(AiPrompt aiPrompt)
    {
        return aiPromptMapper.updateAiPrompt(aiPrompt);
    }

    /**
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的AI提示词主键
     * @return 结果
     */
    @Override
    public int deleteAiPromptByIds(Long[] ids)
    {
        return aiPromptMapper.deleteAiPromptByIds(ids);
    }

    /**
     * 删除AI提示词信息
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    @Override
    public int deleteAiPromptById(Long id)
    {
        return aiPromptMapper.deleteAiPromptById(id);
    }
}
