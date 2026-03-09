package com.huidiandian.ai.service;

import java.util.List;
import com.huidiandian.ai.domain.AiPrompt;

/**
 * AI提示词Service接口
 * 
 * @author huidiandian
 */
public interface IAiPromptService 
{
    /**
     * 查询AI提示词
     * 
     * @param id AI提示词主键
     * @return AI提示词
     */
    public AiPrompt selectAiPromptById(Long id);

    /**
     * 查询AI提示词列表
     * 
     * @param aiPrompt AI提示词
     * @return AI提示词集合
     */
    public List<AiPrompt> selectAiPromptList(AiPrompt aiPrompt);

    /**
     * 新增AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    public int insertAiPrompt(AiPrompt aiPrompt);

    /**
     * 修改AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    public int updateAiPrompt(AiPrompt aiPrompt);

    /**
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的AI提示词主键集合
     * @return 结果
     */
    public int deleteAiPromptByIds(Long[] ids);

    /**
     * 删除AI提示词信息
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    public int deleteAiPromptById(Long id);
}
