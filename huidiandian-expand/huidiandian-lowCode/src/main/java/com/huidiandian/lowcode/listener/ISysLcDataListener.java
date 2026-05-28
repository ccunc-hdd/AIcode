package com.huidiandian.lowcode.listener;

import java.util.List;
import java.util.Map;

/**
 * 低代码动态数据表生命周期事件监听器接口
 */
public interface ISysLcDataListener {

    /**
     * 绑定的物理表名
     *
     * @return 物理表名（例如 "lc_demo_task"）
     */
    String getTargetTableName();

    /**
     * 新增前置处理（可在此校验必填项、修改数据、填充默认值等）
     *
     * @param data 待插入的数据集
     */
    default void onBeforeInsert(Map<String, Object> data) {}

    /**
     * 新增后置处理（可用于级联日志、审计或 MQ 消息推送）
     *
     * @param id   新生成的主键 ID
     * @param data 已插入的数据集（包括自动填充的主键等字段）
     */
    default void onAfterInsert(Long id, Map<String, Object> data) {}

    /**
     * 修改前置处理（可在此执行状态校验、业务规则验证等）
     *
     * @param id   待更新的记录主键 ID
     * @param data 待更新的数据集
     */
    default void onBeforeUpdate(Long id, Map<String, Object> data) {}

    /**
     * 修改后置处理
     *
     * @param id   已更新的记录主键 ID
     * @param data 已更新的数据集
     */
    default void onAfterUpdate(Long id, Map<String, Object> data) {}

    /**
     * 删除前置处理
     *
     * @param ids 待逻辑删除的主键 ID 集合
     */
    default void onBeforeDelete(List<Long> ids) {}

    /**
     * 删除后置处理
     *
     * @param ids 已删除的主键 ID 集合
     */
    default void onAfterDelete(List<Long> ids) {}

    /**
     * 列表查询后置处理（可用于加工自定义列、脱敏安全字段、数据拼接等）
     *
     * @param dataList 数据库查询返回的数据集列表
     */
    default void onAfterQueryList(List<Map<String, Object>> dataList) {}

    /**
     * 单条查询后置处理
     *
     * @param data 单条详情数据
     */
    default void onAfterQueryById(Map<String, Object> data) {}
}
