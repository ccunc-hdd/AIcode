package com.huidiandian.lowcode.service;

import java.util.List;
import java.util.Map;

import com.huidiandian.lowcode.domain.SysLcChangePlan;

/**
 * 低代码变更计划Service接口（数据服务预检 / 幂等执行 / 回退）
 */
public interface ISysLcChangePlanService {

    /**
     * 预检并生成变更计划（dry-run，不修改业务数据）
     *
     * @param request 变更请求
     * @return 计划详情
     */
    Map<String, Object> precheck(SysLcChangePlan request);

    /**
     * 执行变更计划；已执行时直接返回结果（幂等）
     *
     * @param planId      计划ID
     * @param confirmRisk 是否显式确认风险（存在强引用阻断时必传 true）
     * @return 计划详情
     */
    Map<String, Object> execute(Long planId, boolean confirmRisk);

    /**
     * 回退已执行的变更计划
     *
     * @param planId 计划ID
     * @return 计划详情
     */
    Map<String, Object> rollback(Long planId);

    /**
     * 查询变更计划详情
     *
     * @param planId 计划ID
     * @return 计划详情
     */
    Map<String, Object> selectPlanDetail(Long planId);

    /**
     * 查询变更计划列表
     *
     * @param query 查询条件
     * @return 计划集合
     */
    List<SysLcChangePlan> selectPlanList(SysLcChangePlan query);
}
