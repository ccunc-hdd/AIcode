package com.huidiandian.lowcode.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;

/**
 * 低代码 AI 步骤质量遥测 Mapper
 */
public interface AiLowcodeStepQualityLogMapper {

    /**
     * 新增一条质量遥测日志
     *
     * @param log 日志实体
     * @return 影响行数
     */
    int insert(AiLowcodeStepQualityLog log);

    /**
     * 分页/条件查询质量遥测明细。
     *
     * @param query 查询条件
     * @return 明细列表
     */
    List<AiLowcodeStepQualityLog> selectList(AiLowcodeStepQualityLog query);

    /**
     * 按 step/model/prompt_version 聚合成功率与均值指标。
     *
     * @param startTime 起始时间（含）
     * @param endTime   结束时间（含）
     * @param stepId    可选步骤过滤
     * @param model     可选模型过滤
     * @return 聚合行列表
     */
    List<Map<String, Object>> selectAggregateByStepModelPromptVersion(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("stepId") String stepId,
            @Param("model") String model);

    /**
     * 查询步骤耗时样本，供应用层计算 P50/P95。
     */
    List<Long> selectStepElapsedSamples(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("stepId") String stepId,
            @Param("model") String model,
            @Param("promptVersion") String promptVersion);
}
