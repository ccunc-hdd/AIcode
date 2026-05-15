package com.huidiandian.ai.service.impl;

import com.huidiandian.ai.domain.RequirementAnalysis;
import com.huidiandian.ai.mapper.RequirementAnalysisMapper;
import com.huidiandian.ai.service.IRequirementAnalysisService;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.event.AppInitEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;

import org.springframework.stereotype.Service;

import java.util.Date;


/**
 * 需求分析Service实现类
 */
@Service
public class RequirementAnalysisServiceImpl implements IRequirementAnalysisService {
    private static final Logger log = LoggerFactory.getLogger(RequirementAnalysisServiceImpl.class);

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
    public RequirementAnalysis getById(Long id) {
        return requirementAnalysisMapper.selectById(id);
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

    /**
     * 监听应用初始化事件，更新默认需求分析记录的标题
     */
    @EventListener
    public void handleAppInitializedEvent(AppInitEvent event) {
        log.info("需求分析模块收到应用初始化事件: {}", event);
        if ("init".equals(event.getType())) {
            String appKey = event.getTargetAppKey();
            String appName = event.getAppName();
            
            try {
                DynamicDataSourceContextHolder.push(appKey);
                RequirementAnalysis analysis = new RequirementAnalysis();
                analysis.setId(1L);
                analysis.setProjectName(appName);
                analysis.setUpdateBy("system");
                analysis.setUpdateTime(new Date());
                
                int rows = requirementAnalysisMapper.updateRecord(analysis);
                if (rows > 0) {
                    log.info("应用 [{}] 的默认需求分析标题已更新为: {}", appKey, appName);
                } else {
                    log.warn("未找到应用 [{}] ID为1的需求分析记录，更新失败", appKey);
                }
            } catch (Exception e) {
                log.error("更新应用 [{}] 默认需求分析标题出错: {}", appKey, e.getMessage());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }
}

