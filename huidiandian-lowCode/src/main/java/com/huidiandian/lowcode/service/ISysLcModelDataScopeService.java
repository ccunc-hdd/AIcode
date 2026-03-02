package com.huidiandian.lowcode.service;

import java.util.List;
import com.huidiandian.lowcode.domain.SysLcModelDataScope;

/**
 * 角色和关联模块的数据范围Service接口
 */
public interface ISysLcModelDataScopeService {
    /**
     * 查询角色关联的数据范围列表
     *
     * @param roleId 角色ID
     * @return 角色数据范围集合
     */
    public List<SysLcModelDataScope> selectByRoleId(Long roleId);

    /**
     * 保存角色关联的数据范围列表 (全量覆盖)
     *
     * @param roleId 角色ID
     * @param list   数据范围集合
     * @return 影响的行数
     */
    public int saveRoleDataScopes(Long roleId, List<SysLcModelDataScope> list);

    /**
     * 获取指定用户对某模块的最终数据范围 (合并后的数据范围策略)
     *
     * @param userId  用户ID
     * @param modelId 模块ID
     * @return 最终生效的数据范围分配结果
     */
    public String getMergedDataScopeForUser(Long userId, Long modelId);
}
