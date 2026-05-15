package com.huidiandian.ai.mapper;

import com.huidiandian.ai.domain.RequirementAnalysis;

/**
 * 需求分析Mapper接口
 *
 * @author huidiandian
 */
public interface RequirementAnalysisMapper {
    /**
     * 查询唯一记录
     */
    public RequirementAnalysis selectRecord();

    /**
     * 按 id 查询记录
     */
    public RequirementAnalysis selectById(Long id);


    /**
     * 按 categoryId 查询记录
     */
    public RequirementAnalysis selectByCategoryId(Long categoryId);

    /**
     * 新增记录
     */
    public int insertRecord(RequirementAnalysis requirementAnalysis);

    /**
     * 修改记录
     */
    public int updateRecord(RequirementAnalysis requirementAnalysis);
}
