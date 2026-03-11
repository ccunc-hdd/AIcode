package com.huidiandian.ai.service.impl;

import com.huidiandian.ai.domain.RequirementAnalysis;
import com.huidiandian.ai.mapper.RequirementAnalysisMapper;
import com.huidiandian.ai.service.IRequirementAnalysisService;
import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 需求分析Service实现类
 */
@Service
public class RequirementAnalysisServiceImpl implements IRequirementAnalysisService {

    @Autowired
    private RequirementAnalysisMapper requirementAnalysisMapper;

    @Override
    public RequirementAnalysis getOrCreate() {
        RequirementAnalysis analysis = requirementAnalysisMapper.selectRecord();
        if (analysis == null) {
            analysis = new RequirementAnalysis();
            analysis.setProjectName("默认项目");
            analysis.setSummary("暂未填写");
            analysis.setCreateBy(SecurityUtils.getUsername());
            requirementAnalysisMapper.insertRecord(analysis);
        }
        return analysis;
    }

    @Override
    public int save(RequirementAnalysis requirementAnalysis) {
        if (requirementAnalysis.getId() != null) {
            requirementAnalysis.setUpdateBy(SecurityUtils.getUsername());
            return requirementAnalysisMapper.updateRecord(requirementAnalysis);
        } else {
            requirementAnalysis.setCreateBy(SecurityUtils.getUsername());
            return requirementAnalysisMapper.insertRecord(requirementAnalysis);
        }
    }

    @Override
    public RequirementAnalysis getByCategoryId(Long categoryId) {
        return requirementAnalysisMapper.selectByCategoryId(categoryId);
    }
}
