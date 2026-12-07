package com.huidiandian.lowcode.service.impl;

import java.util.List;
import java.util.ArrayList;
import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.lowcode.mapper.SysLcModelRoleMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.domain.SysLcModelRole;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;

/**
 * 自定义模块角色权限Service业务层处理
 */
@Service
public class SysLcModelRoleServiceImpl implements ISysLcModelRoleService {

    @Autowired
    private SysLcModelRoleMapper sysLcModelRoleMapper;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private SysLcModelTableMapper sysLcModelTableMapper;

    private static final String ROLE_PERM_CACHE_KEY = "lc_role_perms:";

    @Override
    public List<SysLcModelRole> selectByModelId(Long modelId) {
        return sysLcModelRoleMapper.selectByModelId(modelId);
    }

    @Override
    public List<SysLcModelRole> selectByRoleId(Long roleId) {
        String cacheKey = ROLE_PERM_CACHE_KEY + roleId;
        List<SysLcModelRole> list = redisCache.getCacheObject(cacheKey);
        if (list == null) {
            list = sysLcModelRoleMapper.selectByRoleId(roleId);
            if (list == null) {
                list = new ArrayList<>();
            }
            normalizeLegacyListPermission(list);
            redisCache.setCacheObject(cacheKey, list);
        } else {
            normalizeLegacyListPermission(list);
        }
        return list;
    }

    /**
     * 兼容升级前的 Redis 缓存和旧版前端请求，缺少列表权限时沿用原查看权限。
     */
    private void normalizeLegacyListPermission(List<SysLcModelRole> permissions) {
        if (permissions == null) {
            return;
        }
        for (SysLcModelRole permission : permissions) {
            if (permission.getCanList() == null) {
                permission.setCanList(Integer.valueOf(1).equals(permission.getCanView()) ? 1 : 0);
            }
        }
    }

    @Override
    public SysLcModelRole getMergedPermissionForUser(Long userId, Long modelId) {
        // 如果是超级管理员，直接返回拥有所有权限的对象
        if (SecurityUtils.isDataAdmin()) {
            SysLcModelRole adminPerm = new SysLcModelRole();
            adminPerm.setModelId(modelId);
            adminPerm.setCanList(1);
            adminPerm.setCanAdd(1);
            adminPerm.setCanEdit(1);
            adminPerm.setCanView(1);
            adminPerm.setCanDelete(1);
            adminPerm.setCanDownload(1);
            adminPerm.setCanPreview(1);
            adminPerm.setCanImport(1);
            adminPerm.setCanExport(1);
            return adminPerm;
        }

        LoginUser loginUser = SecurityUtils.getLoginUser();
        List<SysRole> roles = loginUser.getUser().getRoles();

        List<Long> roleIds = new ArrayList<>();
        if (roles != null && !roles.isEmpty()) {
            for (SysRole role : roles) {
                roleIds.add(role.getId());
            }
        }

        if (roleIds.isEmpty()) {
            return buildDefaultPermission(modelId);
        }

        // 收集所有分配给角色的针对目标模块的权限配置
        List<SysLcModelRole> applicablePerms = new ArrayList<>();
        for (Long roleId : roleIds) {
            List<SysLcModelRole> rolePerms = selectByRoleId(roleId);
            for (SysLcModelRole perm : rolePerms) {
                if (perm.getModelId() != null && perm.getModelId().equals(modelId)) {
                    applicablePerms.add(perm);
                }
            }
        }

        if (applicablePerms.isEmpty()) {
            // 所有角色均未配置关于此模块的权限记录，降级到默认策略
            return buildDefaultPermission(modelId);
        }

        // 合并权限
        SysLcModelRole mergedPerm = new SysLcModelRole();
        mergedPerm.setModelId(modelId);
        mergedPerm.setCanList(0);
        mergedPerm.setCanAdd(0);
        mergedPerm.setCanEdit(0);
        mergedPerm.setCanView(0);
        mergedPerm.setCanDelete(0);
        mergedPerm.setCanDownload(0);
        mergedPerm.setCanPreview(0);
        mergedPerm.setCanImport(0);
        mergedPerm.setCanExport(0);

        for (SysLcModelRole perm : applicablePerms) {
            if (perm.getCanList() != null && perm.getCanList() == 1)
                mergedPerm.setCanList(1);
            if (perm.getCanAdd() != null && perm.getCanAdd() == 1)
                mergedPerm.setCanAdd(1);
            if (perm.getCanEdit() != null && perm.getCanEdit() == 1)
                mergedPerm.setCanEdit(1);
            if (perm.getCanView() != null && perm.getCanView() == 1)
                mergedPerm.setCanView(1);
            if (perm.getCanDelete() != null && perm.getCanDelete() == 1)
                mergedPerm.setCanDelete(1);
            if (perm.getCanDownload() != null && perm.getCanDownload() == 1)
                mergedPerm.setCanDownload(1);
            if (perm.getCanPreview() != null && perm.getCanPreview() == 1)
                mergedPerm.setCanPreview(1);
            if (perm.getCanImport() != null && perm.getCanImport() == 1)
                mergedPerm.setCanImport(1);
            if (perm.getCanExport() != null && perm.getCanExport() == 1)
                mergedPerm.setCanExport(1);
        }

        return mergedPerm;
    }

    /**
     * 如果没配置任何权限，为了向后兼容，可以默认给予所以权限或者不给。
     * 推荐做法：查询该 modelId 是否存在任何配置记录。
     * 如果存在，说明已经开启了权限管控，当前用户没权限就是没权限(返回全0)。
     * 如果不存在，说明还未配置，为了兼容老系统默认全放开(返回全1)。
     */
    private SysLcModelRole buildDefaultPermission(Long modelId) {
        SysLcModelRole perm = new SysLcModelRole();
        perm.setModelId(modelId);

        List<SysLcModelRole> existingConfig = sysLcModelRoleMapper.selectByModelId(modelId);
        if (existingConfig == null || existingConfig.isEmpty()) {
            // 尚未配置，兼容老系统全部放行
            perm.setCanList(1);
            perm.setCanAdd(1);
            perm.setCanEdit(1);
            perm.setCanView(1);
            perm.setCanDelete(1);
            perm.setCanDownload(1);
            perm.setCanPreview(1);
            perm.setCanImport(1);
            perm.setCanExport(1);
        } else {
            // 已有部分角色配置了权限，但当前用户所在角色没配置，即无权限
            perm.setCanList(0);
            perm.setCanAdd(0);
            perm.setCanEdit(0);
            perm.setCanView(0);
            perm.setCanDelete(0);
            perm.setCanDownload(0);
            perm.setCanPreview(0);
            perm.setCanImport(0);
            perm.setCanExport(0);
        }
        return perm;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveRolePermissions(Long roleId, List<SysLcModelRole> list) {
        // 1. 删除旧的配置
        sysLcModelRoleMapper.deleteByRoleId(roleId);
        // 2. 插入新的配置
        int rows = 0;
        if (list != null && !list.isEmpty()) {
            normalizeLegacyListPermission(list);
            for (SysLcModelRole role : list) {
                role.setRoleId(roleId);
            }
            rows = sysLcModelRoleMapper.batchInsert(list);
        }
        // 3. 清理缓存
        redisCache.deleteObject(ROLE_PERM_CACHE_KEY + roleId);
        return rows;
    }

    @Override
    public boolean hasModelPermission(Long modelId, String action) {
        // 系统模块逻辑检查：禁止系统模块通过通用数据接口进行增删改操作
        if ("add".equals(action) || "edit".equals(action) || "delete".equals(action) || "import".equals(action)) {
            SysLcModelTable table = sysLcModelTableMapper.selectById(modelId);
            if (table != null && "system".equals(table.getTableCategory())) {
                return false;
            }
        }

        Long userId = SecurityUtils.getUserId();
        SysLcModelRole perm = getMergedPermissionForUser(userId, modelId);
        switch (action) {
            case "list":
                return (perm.getCanList() != null && perm.getCanList() == 1);
            case "view":
                return (perm.getCanView() != null && perm.getCanView() == 1);
            case "add":
                return (perm.getCanAdd() != null && perm.getCanAdd() == 1);
            case "edit":
                return (perm.getCanEdit() != null && perm.getCanEdit() == 1);
            case "delete":
                return (perm.getCanDelete() != null && perm.getCanDelete() == 1);
            case "preview":
                return (perm.getCanPreview() != null && perm.getCanPreview() == 1);
            case "download":
                return (perm.getCanDownload() != null && perm.getCanDownload() == 1);
            case "import":
                return (perm.getCanImport() != null && perm.getCanImport() == 1);
            case "export":
                return (perm.getCanExport() != null && perm.getCanExport() == 1);
            default:
                return false;
        }
    }

    @Override
    public void checkModelPermission(Long modelId, String action) {
        if (!hasModelPermission(modelId, action)) {
            throw new ServiceException("没有该自定义模块的" + action + "操作权限", 403);
        }
    }
}
