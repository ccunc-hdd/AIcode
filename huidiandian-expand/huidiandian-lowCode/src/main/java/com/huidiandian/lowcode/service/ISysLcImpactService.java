package com.huidiandian.lowcode.service;

import java.util.List;
import java.util.Map;

/**
 * 引用查询（Impact Query）Service
 */
public interface ISysLcImpactService {

    /**
     * 全量重建引用索引
     *
     * @return 重建统计信息
     */
    Map<String, Object> rebuildAll();

    /**
     * 查询指定对象的引用关系
     *
     * @param type  对象类型：model/column/data_service/page/menu/role/agent
     * @param key   对象标识
     * @param depth 查询深度（1直接 2含间接）
     * @return 引用查询结果（roots/direct/transitive/summary/warnings）
     */
    Map<String, Object> query(String type, String key, Integer depth);

    /**
     * 批量查询多个根对象的引用关系
     *
     * @param roots 根对象列表（每项含 type 和 key）
     * @param depth 查询深度
     * @return 引用查询结果
     */
    Map<String, Object> queryBatch(List<Map<String, String>> roots, Integer depth);

    /**
     * 增量刷新：某个引用方对象变更后，重建其相关索引
     *
     * @param refType 引用方类型（如 data_service、page）
     * @param refKey  引用方标识
     */
    void refreshByRef(String refType, String refKey);
}
