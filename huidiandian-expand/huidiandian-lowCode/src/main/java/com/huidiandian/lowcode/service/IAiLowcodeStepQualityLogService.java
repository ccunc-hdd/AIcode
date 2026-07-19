package com.huidiandian.lowcode.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;

/**
 * 低代码 AI 步骤质量遥测 Service
 */
public interface IAiLowcodeStepQualityLogService {

    /**
     * 写入一条步骤质量遥测日志
     *
     * @param log 日志实体；id / createTime 可空，由实现补齐
     * @return 影响行数
     */
    int insert(AiLowcodeStepQualityLog log);

    /**
     * 条件查询质量遥测明细。
     *
     * @param query 查询条件
     * @return 明细列表
     */
    List<AiLowcodeStepQualityLog> selectList(AiLowcodeStepQualityLog query);

    /**
     * 按 step/model/prompt_version 聚合成功率与均值，并附带 P50/P95 步骤耗时。
     *
     * @param startTime 起始时间（含）
     * @param endTime   结束时间（含）
     * @param stepId    可选步骤
     * @param model     可选模型
     * @return 聚合行列表
     */
    List<Map<String, Object>> aggregateByStepModelPromptVersion(Date startTime, Date endTime,
            String stepId, String model);
}
