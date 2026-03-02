package com.huidiandian.lowcode.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.lowcode.domain.SysLcModelDataScope;
import com.huidiandian.lowcode.mapper.SysLcModelDataScopeMapper;
import com.huidiandian.lowcode.service.ISysLcModelDataScopeService;

/**
 * 角色和关联模块的数据范围Service业务层处理
 */
@Service
public class SysLcModelDataScopeServiceImpl implements ISysLcModelDataScopeService {

    @Autowired
    private SysLcModelDataScopeMapper sysLcModelDataScopeMapper;

    @Autowired
    private RedisCache redisCache;

    private static final String ROLE_DATA_SCOPE_CACHE_KEY = "lc_role_data_scope:";

    @Override
    public List<SysLcModelDataScope> selectByRoleId(Long roleId) {
        String cacheKey = ROLE_DATA_SCOPE_CACHE_KEY + roleId;
        List<SysLcModelDataScope> list = redisCache.getCacheObject(cacheKey);
        if (list == null) {
            list = sysLcModelDataScopeMapper.selectByRoleId(roleId);
            if (list == null) {
                list = new ArrayList<>();
            }
            redisCache.setCacheObject(cacheKey, list);
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveRoleDataScopes(Long roleId, List<SysLcModelDataScope> list) {
        // 1. 删除旧的配置
        sysLcModelDataScopeMapper.deleteByRoleId(roleId);
        // 2. 插入新的配置
        int rows = 0;
        if (list != null && !list.isEmpty()) {
            for (SysLcModelDataScope scope : list) {
                scope.setRoleId(roleId);
            }
            rows = sysLcModelDataScopeMapper.batchInsert(list);
        }
        // 3. 清理缓存
        redisCache.deleteObject(ROLE_DATA_SCOPE_CACHE_KEY + roleId);
        return rows;
    }

    @Override
    public String getMergedDataScopeForUser(Long userId, Long modelId) {
        // 1. 如果是超级管理员，直接赋予全部数据权限 "ALL"
        if (SecurityUtils.isAdmin(userId)) {
            return "ALL";
        }

        LoginUser loginUser = SecurityUtils.getLoginUser();
        List<SysRole> roles = loginUser.getUser().getRoles();
        if (roles == null || roles.isEmpty()) {
            // 如果没角色，默认给本人权限 "SELF"
            return "SELF";
        }

        List<String> userScopes = new ArrayList<>();

        for (SysRole role : roles) {
            List<SysLcModelDataScope> roleScopes = selectByRoleId(role.getRoleId());
            for (SysLcModelDataScope scope : roleScopes) {
                if (scope.getModelId() != null && scope.getModelId().equals(modelId)) {
                    if (scope.getDataScope() != null) {
                        userScopes.add(scope.getDataScope());
                    }
                }
            }
        }

        if (userScopes.isEmpty()) {
            return "ALL"; // 兜底给全部向后兼容
        }

        // 数据范围优先级：ALL全部 > UNIT本单位 > DEPT本部门 > SELF本人
        if (userScopes.contains("ALL"))
            return "ALL"; // 全部
        if (userScopes.contains("UNIT"))
            return "UNIT"; // 单位
        if (userScopes.contains("DEPT"))
            return "DEPT"; // 本部门
        if (userScopes.contains("SELF"))
            return "SELF"; // 本人

        return "SELF"; // 兜底本人
    }
}
