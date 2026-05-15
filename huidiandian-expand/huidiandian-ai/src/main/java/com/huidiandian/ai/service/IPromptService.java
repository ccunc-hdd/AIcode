package com.huidiandian.ai.service;

import java.util.List;
import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.domain.vo.PromptReqVo;

/**
 * AI提示词Service接口
 * 
 * @author huidiandian
 */
public interface IPromptService {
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
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的AI提示词主键集合
     * @return 结果
     */
    public int deletePromptByIds(Long[] ids);

    /**
     * 删除AI提示词信息
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    int deletePromptById(Long id);

    /**
     * 获取提示词详情（替换变量后的完整内容）
     *
     * @param vo 请求参数
     * @return 替换后的提示词内容
     */
    String detail(PromptReqVo vo);

    /**
     * 获取提示词内容（通过 vo.id 查询后替换变量）
     *
     * @param vo 请求参数
     * @return 处理后的提示词内容
     */
    String prompt(PromptReqVo vo);
    /**
     * 从主库同步提示词到当前应用
     */
    void syncFromMaster();

    /**
     * 将主库提示词同步到指定子应用
     *
     * @param appKey 目标应用标识
     */
    void syncPromptToApp(String appKey);
}
