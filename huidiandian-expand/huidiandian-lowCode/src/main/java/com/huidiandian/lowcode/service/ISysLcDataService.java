package com.huidiandian.lowcode.service;

import java.util.List;
import java.util.Map;

/**
 * 低代码动态数据表服务层接口
 */
public interface ISysLcDataService {

    /**
     * 查询动态表数据列表
     *
     * @param modelId     模型 ID
     * @param queryParams 过滤参数
     * @return 结果列表
     */
    List<Map<String, Object>> selectList(Long modelId, Map<String, Object> queryParams);

    /**
     * 根据 ID 查询单条记录
     *
     * @param modelId 模型 ID
     * @param id      主键 ID
     * @return 记录详情
     */
    Map<String, Object> selectById(Long modelId, Long id);

    /**
     * 动态插入一条记录
     *
     * @param modelId 模型 ID
     * @param data    插入的数据（键值对）
     * @return 产生的主键 ID
     */
    Long insertData(Long modelId, Map<String, Object> data);

    /**
     * 动态更新一条记录
     *
     * @param modelId 模型 ID
     * @param id      主键 ID
     * @param data    更新的数据（键值对）
     * @return 影响行数
     */
    int updateData(Long modelId, Long id, Map<String, Object> data);

    /**
     * 逻辑批量删除记录
     *
     * @param modelId 模型 ID
     * @param ids     ID 集合
     * @return 影响行数
     */
    int deleteDataByIds(Long modelId, List<Long> ids);

    /**
     * 根据表名获取模型ID
     */
    Long getModelIdByTableName(String tableName);

    /**
     * 更新业务数据的审核状态
     *
     * @param modelId 模型 ID
     * @param id      主键 ID
     * @param status  审核状态 (0: 未提交, 1: 审核中, 2: 已通过, 3: 已驳回)
     * @return 影响行数
     */
    int updateAuditStatus(Long modelId, Long id, String status);
}
