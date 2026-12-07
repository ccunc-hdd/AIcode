package com.huidiandian.flow.service.impl;

import com.huidiandian.common.core.domain.entity.SysDept;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.flow.mapper.WarmFlowMapper;
import com.huidiandian.flow.service.ExecuteService;
import com.huidiandian.flow.vo.FlowTaskVo;
import com.huidiandian.flow.vo.WarmFlowInteractiveTypeVo;
import com.huidiandian.system.mapper.SysDeptMapper;
import com.huidiandian.system.mapper.SysRoleMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import org.dromara.warm.flow.core.entity.HisTask;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.utils.CollUtil;
import org.dromara.warm.flow.core.utils.MapUtil;
import org.dromara.warm.flow.core.utils.StreamUtils;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 流程执行SERVICEIMPL
 *
 * @author WARM
 * @since 2023/5/29 13:09
 */
@Service
public class ExecuteServiceImpl implements ExecuteService {

    @Resource
    private WarmFlowMapper flowMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private SysRoleMapper roleMapper;

    @Override
    public List<FlowTaskVo> toDoPage(Task task, String bizData) {
        return flowMapper.toDoPage(task, bizData);
    }

    @Override
    public List<FlowHisTask> donePage(HisTask hisTask) {
        return flowMapper.donePage(hisTask);
    }

    @Override
    public List<FlowHisTask> copyPage(FlowTask flowTask) {
        return flowMapper.copyPage(flowTask);
    }

    /**
     * 根据ID反显姓名
     *
     * @param ids 需要反显姓名的用户ID
     * @return {@link List<SysUser>}
     * @author liangli
     * @date 2024/8/21 17:11
     **/
    @Override
    public List<SysUser> idReverseDisplayName(Long[] ids) {
        if (Objects.isNull(ids) || ids.length == 0) {
            return null;
        }
        return flowMapper.idReverseDisplayName(ids);
    }

    /**
     * 查询不包含输入的所有用户
     *
     * @param warmFlowInteractiveTypeVo 输入用户编号集合
     * @return 用户列表
     */
    @Override
    public List<SysUser> selectNotUserList(WarmFlowInteractiveTypeVo warmFlowInteractiveTypeVo) {
        return flowMapper.selectNotUserIds(warmFlowInteractiveTypeVo);
    }

    /**
     * 查询包含输入的所有用户
     *
     * @param warmFlowInteractiveTypeVo 输入用户编号集合
     * @return 用户列表
     */
    @Override
    public List<SysUser> selectUserList(WarmFlowInteractiveTypeVo warmFlowInteractiveTypeVo) {
        return flowMapper.selectUserIds(warmFlowInteractiveTypeVo);
    }

    /**
     * 根据ID查询名称
     */
    @Override
    public String getName(String id) {
        if (StringUtils.isEmpty(id)) {
            return "";
        }
        if (id.contains("user:")) {
            SysUser user = userMapper.selectUserById(Long.valueOf(id.replace("user:", "")));
            return user != null && StringUtils.isNotEmpty(user.getNickName()) ? "用户:" + user.getNickName() : "";
        } else if (id.contains("dept:")) {
            SysDept dept = deptMapper.selectDeptById(Long.valueOf(id.replace("dept:", "")));
            return dept != null && StringUtils.isNotEmpty(dept.getDeptName()) ? "部门:" + dept.getDeptName() : "";
        } else if (id.contains("role:") || id.contains("role")) {
            SysRole role = roleMapper.selectRoleById(Long.valueOf(id.replace("role:", "").replace("role", "")));
            return role != null && StringUtils.isNotEmpty(role.getRoleName()) ? "角色:" + role.getRoleName() : "";
        } else {
            try {
                long parseLong = Long.parseLong(id);
                SysUser user = userMapper.selectUserById(parseLong);
                return user != null && StringUtils.isNotEmpty(user.getNickName()) ? "用户:" + user.getNickName() : id;
            } catch (NumberFormatException e) {
                return id;
            }
        }
    }

    /**
     * 根据ID查询名称
     */
    @Override
    public Map<String, String> getNameMap(List<String> ids) {
        Map<String, String> map = new HashMap<>();
        if (CollUtil.isNotEmpty(ids)) {
            for (String id : ids) {
                if (id.contains("user:")) {
                    SysUser user = userMapper.selectUserById(Long.valueOf(id.replace("user:", "")));
                    if (user != null && StringUtils.isNotEmpty(user.getNickName())) { map.put("用户", user.getNickName()); }
                } else if (id.contains("dept:")) {
                    SysDept dept = deptMapper.selectDeptById(Long.valueOf(id.replace("dept:", "")));
                    if (dept != null && StringUtils.isNotEmpty(dept.getDeptName())) { map.put("部门", dept.getDeptName()); }
                } else if (id.contains("role:") || id.contains("role")) {
                    SysRole role = roleMapper.selectRoleById(Long.valueOf(id.replace("role:", "").replace("role", "")));
                    if (role != null && StringUtils.isNotEmpty(role.getRoleName())) { map.put("角色", role.getRoleName()); }
                } else {
                    try {
                        long parseLong = Long.parseLong(id);
                        SysUser user = userMapper.selectUserById(parseLong);
                        if (user != null && StringUtils.isNotEmpty(user.getNickName())) { map.put("用户", user.getNickName()); }
                    } catch (NumberFormatException e) {
                        map.put(id, id);
                    }
                }
            }
        }
        return map;
    }
}
