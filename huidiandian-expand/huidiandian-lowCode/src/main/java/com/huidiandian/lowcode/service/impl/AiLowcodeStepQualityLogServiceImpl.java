package com.huidiandian.lowcode.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.mapper.AiLowcodeStepQualityLogMapper;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * 低代码 AI 步骤质量遥测 Service 实现
 */
@Service
public class AiLowcodeStepQualityLogServiceImpl implements IAiLowcodeStepQualityLogService {

    @Autowired
    private AiLowcodeStepQualityLogMapper aiLowcodeStepQualityLogMapper;

    @Override
    public int insert(AiLowcodeStepQualityLog log) {
        if (log == null) {
            return 0;
        }
        if (log.getId() == null) {
            log.setId(IdUtils.getSnowflakeId());
        }
        if (log.getCreateTime() == null) {
            log.setCreateTime(new Date());
        }
        if (log.getFirstPass() == null) {
            log.setFirstPass(0);
        }
        if (log.getFinalPass() == null) {
            log.setFinalPass(0);
        }
        if (log.getAttemptCount() == null) {
            log.setAttemptCount(0);
        }
        return aiLowcodeStepQualityLogMapper.insert(log);
    }

    @Override
    public List<AiLowcodeStepQualityLog> selectList(AiLowcodeStepQualityLog query) {
        List<AiLowcodeStepQualityLog> rows = aiLowcodeStepQualityLogMapper.selectList(query);
        return rows != null ? rows : Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> aggregateByStepModelPromptVersion(Date startTime, Date endTime,
            String stepId, String model) {
        if (startTime == null || endTime == null) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> rows = aiLowcodeStepQualityLogMapper
                .selectAggregateByStepModelPromptVersion(startTime, endTime, stepId, model);
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> enriched = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            Map<String, Object> copy = new HashMap<>(row);
            long total = toLong(copy.get("totalCount"));
            long firstPass = toLong(copy.get("firstPassCount"));
            long finalPass = toLong(copy.get("finalPassCount"));
            copy.put("firstPassRate", total <= 0 ? 0d : (double) firstPass / total);
            copy.put("finalPassRate", total <= 0 ? 0d : (double) finalPass / total);

            String rowStep = copy.get("stepId") == null ? null : String.valueOf(copy.get("stepId"));
            String rowModel = copy.get("model") == null ? null : String.valueOf(copy.get("model"));
            String rowPrompt = copy.get("promptVersion") == null ? null : String.valueOf(copy.get("promptVersion"));
            List<Long> samples = aiLowcodeStepQualityLogMapper.selectStepElapsedSamples(
                    startTime, endTime, rowStep, rowModel, rowPrompt);
            copy.put("p50StepElapsedMs", percentile(samples, 0.50d));
            copy.put("p95StepElapsedMs", percentile(samples, 0.95d));
            enriched.add(copy);
        }
        return enriched;
    }

    private static long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (StringUtils.isEmpty(String.valueOf(value))) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    /**
     * 计算分位数；samples 需已按升序或未排序均可。
     */
    static Long percentile(List<Long> samples, double ratio) {
        if (samples == null || samples.isEmpty()) {
            return null;
        }
        List<Long> sorted = new ArrayList<>(samples);
        Collections.sort(sorted);
        int index = (int) Math.ceil(sorted.size() * ratio) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
    }
}
