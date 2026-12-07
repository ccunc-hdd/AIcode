package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcModelRole;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 自定义模块角色权限Mapper接口
 */
public interface SysLcModelRoleMapper {
    /**
     * 查询模块所有的角色权限配置
     * 
     * @param modelId 模型ID
     * @return 角色权限配置列表
     */
    List<SysLcModelRole> selectByModelId(Long modelId);

    /**
     * 根据角色ID查询模块所有的权限配置
     * 
     * @param roleId 角色ID
     * @return 角色权限配置列表
     */
    List<SysLcModelRole> selectByRoleId(Long roleId);

    /**
     * 批量插入
     * 
     * @param list 权限列表
     * @return 结果
     */
    int batchInsert(List<SysLcModelRole> list);

    /**
     * 根据角色ID删除所有配置
     * 
     * @param roleId 角色ID
     * @return 结果
     */
    int deleteByRoleId(Long roleId);
}
