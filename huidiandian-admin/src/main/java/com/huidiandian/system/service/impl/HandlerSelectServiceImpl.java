package com.huidiandian.system.service.impl;

import com.github.pagehelper.PageInfo;
import com.huidiandian.common.core.domain.entity.SysDept;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.flow.entity.FlowNodeAssign;
import com.huidiandian.flow.mapper.FlowNodeAssignMapper;
import com.huidiandian.flow.mapper.WarmFlowMapper;
import com.huidiandian.system.mapper.SysDeptMapper;
import com.huidiandian.system.mapper.SysRoleMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import org.dromara.warm.flow.core.utils.CollUtil;
import org.dromara.warm.flow.core.utils.MapUtil;
import org.dromara.warm.flow.core.utils.MathUtil;
import org.dromara.warm.flow.core.utils.StreamUtils;
import org.dromara.warm.flow.ui.dto.HandlerFunDto;
import org.dromara.warm.flow.ui.dto.HandlerQuery;
import org.dromara.warm.flow.ui.dto.TreeFunDto;
import org.dromara.warm.flow.ui.service.HandlerSelectService;
import org.dromara.warm.flow.ui.vo.HandlerFeedBackVo;
import org.dromara.warm.flow.ui.vo.HandlerSelectVo;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.*;

import static com.huidiandian.common.utils.PageUtils.startPage;

/**
 * 流程设计器-获取办理人权限设置列表接口实现类
 *
 * @author warm
 */
@Component
public class HandlerSelectServiceImpl implements HandlerSelectService {

    @Resource
    private SysUserMapper userMapper;

    @Resource
    private SysRoleMapper roleMapper;

    @Resource
    private SysDeptMapper deptMapper;

    @Resource
    private WarmFlowMapper warmFlowMapper;

    @Resource
    private FlowNodeAssignMapper flowNodeAssignMapper;

    /**
     * 获取办理人权限设置列表tabs页签
     */
    @Override
    public List<String> getHandlerType() {
        return Arrays.asList("用户", "角色", "部门", "自定义(SQL)");
    }

    /**
     * 获取用户列表、角色列表、部门列表等
     */
    @Override
    public HandlerSelectVo getHandlerSelect(HandlerQuery query) {

        if ("角色".equals(query.getHandlerType())) {
            return getRole(query);
        }

        if ("部门".equals(query.getHandlerType())) {
            return getDept(query);
        }

        if ("用户".equals(query.getHandlerType())) {
            return getUser(query);
        }

        if ("自定义(SQL)".equals(query.getHandlerType())) {
            return getCustomSql(query);
        }

        return new HandlerSelectVo();
    }

    @Override
    public List<HandlerFeedBackVo> handlerFeedback(List<String> storageIds) {
        List<HandlerFeedBackVo> handlerFeedBackVos = new ArrayList<>();
        if (CollUtil.isNotEmpty(storageIds)) {
            List<Long> roleIdList = new ArrayList<>();
            List<Long> deptIdList = new ArrayList<>();
            List<Long> userIdList = new ArrayList<>();
            Map<String, String> customSqlMap = new LinkedHashMap<>();

            // 分别过滤出不同类型id
            for (String storageId : storageIds) {
                if (storageId.startsWith("role:")) {
                    roleIdList.add(Long.valueOf(storageId.replace("role:", "")));
                } else if (storageId.startsWith("dept:")) {
                    deptIdList.add(Long.valueOf(storageId.replace("dept:", "")));
                } else if (storageId.startsWith("custom:")) {
                    // custom:{assignId} 格式
                    String assignId = storageId.substring("custom:".length());
                    customSqlMap.put(storageId, assignId);
                } else if (MathUtil.isNumeric(storageId)) {
                    userIdList.add(Long.valueOf(storageId));
                }
            }

            Map<String, String> authMap = new HashMap<>();
            // 查询角色id对应的名称
            if (CollUtil.isNotEmpty(roleIdList)) {
                // 查询角色列表
                List<SysRole> roleList = warmFlowMapper.selectRoleByIds(roleIdList);
                authMap.putAll(StreamUtils.toMap(roleList, role -> "role:" + role.getId(), SysRole::getRoleName));
            }

            // 查询部门id对应的名称
            if (CollUtil.isNotEmpty(deptIdList)) {
                List<SysDept> deptList = warmFlowMapper.selectDeptByIds(deptIdList);
                authMap.putAll(StreamUtils.toMap(deptList, dept -> "dept:" + dept.getId(), SysDept::getDeptName));
            }

            // 自定义SQL反馈 - 从配置表查询名称
            if (MapUtil.isNotEmpty(customSqlMap)) {
                for (Map.Entry<String, String> entry : customSqlMap.entrySet()) {
                    try {
                        Long assignId = Long.valueOf(entry.getValue());
                        FlowNodeAssign assign = flowNodeAssignMapper.selectFlowNodeAssignById(assignId);
                        if (assign != null) {
                            authMap.put(entry.getKey(), "[SQL] " + assign.getName());
                        } else {
                            authMap.put(entry.getKey(), "[SQL] 未找到配置(ID:" + assignId + ")");
                        }
                    } catch (NumberFormatException e) {
                        authMap.put(entry.getKey(), "[SQL] 无效配置");
                    }
                }
            }

            // 查询用户id对应的名称
            if (CollUtil.isNotEmpty(userIdList)) {
                List<SysUser> userList = warmFlowMapper.selectUserByIds(userIdList);
                authMap.putAll(
                        StreamUtils.toMap(userList, user -> String.valueOf(user.getId()), SysUser::getNickName));
            }

            // 遍历storageIds，按照原本的顺序回显名称
            for (String storageId : storageIds) {
                String displayName = MapUtil.isEmpty(authMap) ? "" : authMap.get(storageId);
                if (displayName == null) {
                    displayName = "";
                }
                handlerFeedBackVos.add(new HandlerFeedBackVo(storageId, displayName));
            }
        }

        return handlerFeedBackVos;
    }

    /**
     * 获取角色列表
     */
    private HandlerSelectVo getRole(HandlerQuery query) {
        startPage();
        SysRole sysRole = new SysRole();
        sysRole.setRoleKey(query.getHandlerCode());
        sysRole.setRoleName(query.getHandlerName());
        sysRole.getParams().put("beginTime", query.getBeginTime());
        sysRole.getParams().put("endTime", query.getEndTime());
        // 查询角色列表
        List<SysRole> roleList = roleMapper.selectRoleList(sysRole);
        long total = new PageInfo<>(roleList).getTotal();

        // 业务系统数据，转成组件内部能够显示的数据, total是业务数据总数，用于分页显示
        HandlerFunDto<SysRole> handlerFunDto = new HandlerFunDto<>(roleList, total)
                .setStorageId(role -> "role:" + role.getId())
                .setHandlerCode(SysRole::getRoleKey)
                .setHandlerName(SysRole::getRoleName)
                .setGroupName(role -> {
                    String ds = role.getDataScope();
                    if ("1".equals(ds)) return "所有数据权限";
                    if ("2".equals(ds)) return "自定义数据权限";
                    if ("3".equals(ds)) return "本部门数据权限";
                    if ("4".equals(ds)) return "本部门及以下数据权限";
                    if ("5".equals(ds)) return "仅本人数据权限";
                    return "";
                })
                .setCreateTime(role -> role.getCreateTime() != null ? DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, role.getCreateTime()) : "");

        return HandlerSelectService.super.getHandlerSelectVo(handlerFunDto);
    }

    /**
     * 获取部门列表
     */
    private HandlerSelectVo getDept(HandlerQuery query) {
        startPage();
        SysDept sysDept = new SysDept();
        sysDept.setDeptName(query.getHandlerName());
        sysDept.getParams().put("beginTime", query.getBeginTime());
        sysDept.getParams().put("endTime", query.getEndTime());
        List<SysDept> deptList = deptMapper.selectDeptList(sysDept);
        long total = new PageInfo<>(deptList).getTotal();

        // 构建上级部门名称映射，用于分组名称显示
        Map<Long, String> parentNameMap = new HashMap<>();
        List<Long> parentIds = new ArrayList<>();
        for (SysDept dept : deptList) {
            if (dept.getParentId() != null && dept.getParentId() != 0L && !parentIds.contains(dept.getParentId())) {
                parentIds.add(dept.getParentId());
            }
        }
        if (CollUtil.isNotEmpty(parentIds)) {
            List<SysDept> parentDepts = warmFlowMapper.selectDeptByIds(parentIds);
            for (SysDept pd : parentDepts) {
                parentNameMap.put(pd.getId(), pd.getDeptName());
            }
        }

        HandlerFunDto<SysDept> handlerFunDto = new HandlerFunDto<>(deptList, total)
                .setStorageId(dept -> "dept:" + dept.getId())
                .setHandlerCode(dept -> String.valueOf(dept.getId()))
                .setHandlerName(SysDept::getDeptName)
                .setGroupName(dept -> parentNameMap.getOrDefault(dept.getParentId(), ""))
                .setCreateTime(dept -> dept.getCreateTime() != null ? DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, dept.getCreateTime()) : "");

        return HandlerSelectService.super.getHandlerSelectVo(handlerFunDto);
    }

    /**
     * 获取用户列表, 同时构建左侧部门树状结构
     */
    private HandlerSelectVo getUser(HandlerQuery query) {
        startPage();
        SysUser sysUser = new SysUser();
        sysUser.setUserName(query.getHandlerCode());
        sysUser.setNickName(query.getHandlerName());
        if (MathUtil.isNumeric(query.getGroupId())) {
            sysUser.setDeptId(Long.valueOf(query.getGroupId()));
        }
        sysUser.getParams().put("beginTime", query.getBeginTime());
        sysUser.getParams().put("endTime", query.getEndTime());
        List<SysUser> userList = userMapper.selectUserList(sysUser);
        long total = new PageInfo<>(userList).getTotal();
        List<SysDept> deptList = deptMapper.selectDeptList(new SysDept());

        HandlerFunDto<SysUser> handlerFunDto = new HandlerFunDto<>(userList, total)
                .setStorageId(user -> user.getId().toString())
                .setHandlerCode(SysUser::getUserName)
                .setHandlerName(SysUser::getNickName)
                .setCreateTime(user -> user.getCreateTime() != null ? DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, user.getCreateTime()) : "")
                .setGroupName(user -> user.getDept() != null ? user.getDept().getDeptName() : "");

        TreeFunDto<SysDept> treeFunDto = new TreeFunDto<>(deptList)
                .setId(dept -> dept.getId().toString())
                .setName(SysDept::getDeptName)
                .setParentId(dept -> dept.getParentId().toString());

        return HandlerSelectService.super.getHandlerSelectVo(handlerFunDto, treeFunDto);
    }

    /**
     * 获取自定义SQL配置列表
     * 从 flow_node_assign 配置表中查询已配置的SQL模板供选择
     * 存储ID格式: custom:{assignId}
     */
    private HandlerSelectVo getCustomSql(HandlerQuery query) {
        FlowNodeAssign param = new FlowNodeAssign();
        if (StringUtils.isNotEmpty(query.getHandlerName())) {
            param.setName(query.getHandlerName());
        }
        List<FlowNodeAssign> configList = flowNodeAssignMapper.selectFlowNodeAssignList(param);
        long total = new PageInfo<>(configList).getTotal();

        HandlerFunDto<FlowNodeAssign> handlerFunDto = new HandlerFunDto<>(configList, total)
                .setStorageId(config -> "custom:" + config.getId())
                .setHandlerCode(config -> String.valueOf(config.getId()))
                .setHandlerName(FlowNodeAssign::getName)
                .setCreateTime(config -> config.getCreateTime() != null ? DateUtils.parseDateToStr(
                        DateUtils.YYYY_MM_DD_HH_MM_SS, config.getCreateTime()) : "")
                .setGroupName(config -> {
                    String sql = config.getSqlContent();
                    if (StringUtils.isNotEmpty(sql)) {
                        return sql.length() > 50 ? sql.substring(0, 50) + "..." : sql;
                    }
                    return "";
                });

        return HandlerSelectService.super.getHandlerSelectVo(handlerFunDto);
    }
}
