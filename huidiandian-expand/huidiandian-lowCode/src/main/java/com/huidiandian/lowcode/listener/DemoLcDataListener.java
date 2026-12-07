package com.huidiandian.lowcode.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 示例：低代码动态任务表的生命周期业务监听器
 */
@Component
public class DemoLcDataListener implements ISysLcDataListener {

    private static final Logger log = LoggerFactory.getLogger(DemoLcDataListener.class);

    @Override
    public String getTargetTableName() {
        return "lc_demo_task"; // 绑定低代码平台创建的任务物理表
    }

    @Override
    public void onBeforeInsert(Map<String, Object> data) {
        log.info("[DemoLcDataListener] 执行任务创建前置切面, 表名: lc_demo_task, 数据: {}", data);
        
        // 1. 动态获取字段并校验业务规则 (即使该字段是后期在线添加的，这里直接通过 Map.get() 就能获取)
        String rwmc = (String) data.get("rwmc");
        if (StringUtils.isEmpty(rwmc)) {
            throw new ServiceException("【监听器前置拦截】任务名称(rwmc)不能为空！");
        }

        // 2. 动态进行字段注入或重写
        if (!data.containsKey("remark") || StringUtils.isEmpty(String.valueOf(data.get("remark")))) {
            data.put("remark", "监听器自动补充的备注说明");
        }
    }

    @Override
    public void onAfterInsert(Long id, Map<String, Object> data) {
        log.info("[DemoLcDataListener] 任务创建成功后置切面, 主键: {}, 数据: {}", id, data);
    }

    @Override
    public void onBeforeUpdate(Long id, Map<String, Object> data) {
        log.info("[DemoLcDataListener] 任务更新前置切面, 主键: {}, 待更新数据: {}", id, data);
    }

    @Override
    public void onAfterQueryList(List<Map<String, Object>> dataList) {
        log.info("[DemoLcDataListener] 任务列表查询后置切面, 数据条数: {}", dataList.size());
        
        // 动态丰富/二次加工数据列表，如脱敏或字段格式合并
        for (Map<String, Object> row : dataList) {
            String rwmc = (String) row.get("rwmc");
            if (StringUtils.isNotEmpty(rwmc)) {
                row.put("rwmc_display", "【低代码】" + rwmc);
            }
        }
    }

    @Override
    public void onAfterQueryById(Map<String, Object> data) {
        log.info("[DemoLcDataListener] 任务单条查询后置切面, 任务ID: {}", data.get("id"));
        data.put("listener_flag", "PROCESSED_BY_LISTENER");
    }
}
