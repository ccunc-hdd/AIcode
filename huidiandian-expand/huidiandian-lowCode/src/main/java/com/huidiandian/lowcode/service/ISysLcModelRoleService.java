package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcModelRole;
import java.util.List;

/**
 * 自定义模块角色权限Service接口
 */
public interface ISysLcModelRoleService {

    /**
     * 根据角色ID查询模块所有的权限配置
     * 
     * @param roleId 角色ID
     * @return 角色权限配置列表
     */
    List<SysLcModelRole> selectByRoleId(Long roleId);

    /**
     * 查询模块所有的角色权限配置 (保留)
     * 
     * @param modelId 模型ID
     * @return 角色权限配置列表
     */
    List<SysLcModelRole> selectByModelId(Long modelId);

    /**
     * 根据当前用户查询模块的综合权限
     * 
     * @param userId  用户ID
     * @param modelId 模型ID
     * @return 综合权限
     */
    SysLcModelRole getMergedPermissionForUser(Long userId, Long modelId);

    /**
     * 批量保存角色权限配置 (会先删除原有配置)
     * 
     * @param roleId 角色ID
     * @param list   权限列表
     * @return 结果
     */
    int saveRolePermissions(Long roleId, List<SysLcModelRole> list);

    /**
     * 判断当前用户是否拥有目标模块的指定操作权限
     *
     * @param modelId 模型ID
     * @param action  操作名(view, add, edit, delete, preview, download, import,
     *                export)
     * @return 是否有权限
     */
    boolean hasModelPermission(Long modelId, String action);

    /**
     * 校验当前用户是否拥有目标模块的指定操作权限，若没有则抛出异常
     *
     * @param modelId 模型ID
     * @param action  操作名
     */
    void checkModelPermission(Long modelId, String action);
}
