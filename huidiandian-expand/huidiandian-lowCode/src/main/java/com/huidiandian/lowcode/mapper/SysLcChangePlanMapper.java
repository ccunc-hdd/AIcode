package com.huidiandian.lowcode.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcChangePlan;

/**
 * 低代码变更计划Mapper接口
 */
public interface SysLcChangePlanMapper {

    /**
     * 查询变更计划
     *
     * @param id 计划ID
     * @return 变更计划
     */
    SysLcChangePlan selectSysLcChangePlanById(Long id);

    /**
     * 按幂等键查询变更计划
     *
     * @param idempotencyKey 幂等键
     * @return 变更计划
     */
    SysLcChangePlan selectByIdempotencyKey(String idempotencyKey);

    /**
     * 查询变更计划列表
     *
     * @param query 查询条件
     * @return 变更计划集合
     */
    List<SysLcChangePlan> selectSysLcChangePlanList(SysLcChangePlan query);

    /**
     * 新增变更计划
     *
     * @param plan 变更计划
     * @return 结果
     */
    int insertSysLcChangePlan(SysLcChangePlan plan);

    /**
     * 抢占执行权：pending/failed -> executing
     *
     * @param id         计划ID
     * @param updateBy   更新人
     * @param updateTime 更新时间
     * @return 影响行数（0表示状态已变化）
     */
    int markExecuting(@Param("id") Long id, @Param("updateBy") String updateBy,
            @Param("updateTime") Date updateTime);

    /**
     * 执行结束：executing -> executed/failed
     *
     * @param id           计划ID
     * @param status       目标状态
     * @param resultJson   执行结果
     * @param executeBy    执行人
     * @param executeTime  执行时间
     * @param confirmRisk  是否已确认风险
     * @return 影响行数（0表示状态已变化）
     */
    int markFinished(@Param("id") Long id, @Param("status") String status,
            @Param("resultJson") String resultJson, @Param("executeBy") String executeBy,
            @Param("executeTime") Date executeTime, @Param("confirmRisk") String confirmRisk);

    /**
     * 回退结束：executed -> rolled_back
     *
     * @param id           计划ID
     * @param resultJson   回退结果
     * @param rollbackBy   回退人
     * @param rollbackTime 回退时间
     * @return 影响行数（0表示状态已变化）
     */
    int markRolledBack(@Param("id") Long id, @Param("resultJson") String resultJson,
            @Param("rollbackBy") String rollbackBy, @Param("rollbackTime") Date rollbackTime);
}
