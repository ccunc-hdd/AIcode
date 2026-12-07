package com.huidiandian.ai.mapper;

import java.util.List;
import com.huidiandian.ai.domain.Prompt;

/**
 * AI提示词Mapper接口
 * 
 * @author huidiandian
 */
public interface PromptMapper 
{
    /**
     * 查询AI提示词
     * 
     * @param id AI提示词主键
     * @return AI提示词
     */
    public Prompt selectPromptById(Long id);

    /**
     * 查询AI提示词列表
     * 
     * @param aiPrompt AI提示词
     * @return AI提示词集合
     */
    public List<Prompt> selectPromptList(Prompt aiPrompt);

    /**
     * 新增AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    public int insertPrompt(Prompt aiPrompt);

    /**
     * 修改AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    public int updatePrompt(Prompt aiPrompt);

    /**
     * 删除AI提示词
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    public int deletePromptById(Long id);

    /**
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deletePromptByIds(Long[] ids);

    /**
     * 物理删除提示词（仅用于同步）
     */
    public int realDeletePromptByIds(Long[] ids);
}
