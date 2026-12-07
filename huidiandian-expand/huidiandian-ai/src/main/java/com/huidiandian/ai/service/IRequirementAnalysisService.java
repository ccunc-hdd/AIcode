package com.huidiandian.ai.service;

import com.huidiandian.ai.domain.RequirementAnalysis;

/**
 * 需求分析Service接口
 */
public interface IRequirementAnalysisService {
    /**
     * 获取或创建唯一记录
     */
    public RequirementAnalysis getOrCreate();

    /**
     * 按 id 获取记录
     */
    public RequirementAnalysis getById(Long id);


    /**
     * 保存记录（新增或更新）
     */
    public int save(RequirementAnalysis requirementAnalysis);

    /**
     * 按 categoryId 获取记录
     */
    public RequirementAnalysis getByCategoryId(Long categoryId);
}
