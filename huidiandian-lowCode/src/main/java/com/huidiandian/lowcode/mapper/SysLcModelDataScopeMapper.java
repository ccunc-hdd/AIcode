package com.huidiandian.lowcode.mapper;

import java.util.List;
import com.huidiandian.lowcode.domain.SysLcModelDataScope;

/**
 * 角色和关联模块的数据范围Mapper接口
 */
public interface SysLcModelDataScopeMapper {
    /**
     * 查询角色关联的数据范围列表
     *
     * @param roleId 角色ID
     * @return 角色数据范围集合
     */
    public List<SysLcModelDataScope> selectByRoleId(Long roleId);

    /**
     * 根据模块ID查询数据范围列表
     *
     * @param modelId 模块ID
     * @return 角色数据范围集合
     */
    public List<SysLcModelDataScope> selectByModelId(Long modelId);

    /**
     * 批量新增角色关联的数据范围信息
     *
     * @param list 角色数据范围列表
     * @return 结果
     */
    public int batchInsert(List<SysLcModelDataScope> list);

    /**
     * 通过角色ID删除角色关联的数据范围
     *
     * @param roleId 角色ID
     * @return 结果
     */
    public int deleteByRoleId(Long roleId);
}
