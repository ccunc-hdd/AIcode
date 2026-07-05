package com.huidiandian.flow.mapper;

import com.huidiandian.common.core.domain.entity.SysDept;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.flow.vo.WarmFlowInteractiveTypeVo;
import com.huidiandian.flow.vo.FlowTaskVo;
import org.apache.ibatis.annotations.Param;
import org.dromara.warm.flow.core.entity.HisTask;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowTask;

import java.util.List;

/**
 * warm-flow工作流Mapper接口
 *
 * @author huidiandian
 * @date 2024-03-07
 */
public interface WarmFlowMapper {
    /**
     * 分页查询待办任务
     *
     * @param task 条件实体
     */
    List<FlowTaskVo> toDoPage(@Param("task") Task task, @Param("bizData") String bizData);

    /**
     * 获取最新的已办任务
     *
     * @param hisTask
     * @return
     */
    List<FlowHisTask> donePage(@Param("hisTask") HisTask hisTask);

    /**
     * 分页获取抄送任务
     * @param flowTask
     * @return
     */
    List<FlowHisTask> copyPage(@Param("task") FlowTask flowTask);

    /**
     * 根据ID反显姓名
     *
     * @param ids 需要反显姓名的用户ID
     * @return {@link List<SysUser>}
     * @author liangli
     * @date 2024/8/21 17:11
     **/
    List<SysUser> idReverseDisplayName(@Param("ids") Long[] ids);

    /**
     * 查询不为输入的所有用户
     *
     * @param warmFlowInteractiveTypeVo 输入用户编号集合
     * @return 用户列表
     */
    List<SysUser> selectNotUserIds(@Param("warmFlowInteractiveTypeVo") WarmFlowInteractiveTypeVo warmFlowInteractiveTypeVo);

    /**
     * 查询包含输入的所有用户
     *
     * @param warmFlowInteractiveTypeVo 输入用户编号集合
     * @return 用户列表
     */
    List<SysUser> selectUserIds(@Param("warmFlowInteractiveTypeVo")WarmFlowInteractiveTypeVo warmFlowInteractiveTypeVo);

    /**
     * 通过角色ID集合查询角色
     *
     * @param roleIds 角色ID集合
     * @return 角色对象信息
     */
    public List<SysRole> selectRoleByIds(List<Long> roleIds);

    /**
     * 根据部门ID集合查询信息
     *
     * @param deptIds 部门ID集合
     * @return 部门信息
     */
    public List<SysDept> selectDeptByIds(List<Long> deptIds);

    /**
     * 通过用户ID集合查询用户
     *
     * @param userIds 用户ID集合
     * @return 用户对象信息
     */
    List<SysUser> selectUserByIds(List<Long> userIds);

    /**
     * 执行自定义SQL查询用户（注意SQL注入风险）
     *
     * @param sql 自定义SQL语句
     * @return 用户列表
     */
    List<String> executeCustomSql(@Param("sql") String sql);

    /**
     * 通过角色ID集合查询用户ID列表
     *
     * @param roleIds 角色ID集合
     * @return 用户ID列表
     */
    List<Long> selectUserIdsByRoleIds(@Param("roleIds") List<Long> roleIds);

    /**
     * 通过部门ID集合查询用户ID列表
     *
     * @param deptIds 部门ID集合
     * @return 用户ID列表
     */
    List<Long> selectUserIdsByDeptIds(@Param("deptIds") List<Long> deptIds);

    /**
     * 根据用户ID查询单个用户（含部门和角色）
     *
     * @param userId 用户ID
     * @return 用户对象
     */
    SysUser selectUserById(@Param("userId") Long userId);

    /**
     * 查询流程实例前一环节的审核人
     *
     * @param instanceId 流程实例ID
     * @return 历史任务列表
     */
    List<FlowHisTask> selectPrevApprover(@Param("instanceId") Long instanceId);

    /**
     * 查询上一环节被指定的人员ID列表
     *
     * @param instanceId 流程实例ID
     * @return 用户ID列表
     */
    List<String> selectPrevAppointedUsers(@Param("instanceId") Long instanceId);

    /**
     * 批量插入flow_user记录（用于解析custom:xxx后保存实际用户ID）
     *
     * @param list 插入参数列表 (type, processedBy, associated)
     */
    void insertFlowUserList(@Param("list") List<java.util.Map<String, Object>> list);

    /**
     * 批量查询任务是否待办（存在于flow_task表即为待办）
     *
     * @param taskIds 任务ID集合
     * @return 存在于flow_task表中的任务ID列表
     */
    List<Long> selectTaskStatusByIds(@Param("taskIds") List<Long> taskIds);
}
