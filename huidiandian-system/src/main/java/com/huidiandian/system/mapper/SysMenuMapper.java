package com.huidiandian.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.common.core.domain.entity.SysMenu;

/**
 * 菜单表 数据层
 *
 * @author huidiandian
 */
public interface SysMenuMapper
{
    /**
     * 查询系统菜单列表
     *
     * @param menu 菜单信息
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuList(SysMenu menu);

    /**
     * 根据用户所有权限
     *
     * @return 权限列表
     */
    public List<String> selectMenuPerms();

    /**
     * 根据用户查询系统菜单列表
     *
     * @param menu 菜单信息
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuListByUserId(SysMenu menu);

    /**
     * 根据角色ID查询权限
     * 
     * @param id 角色ID
     * @return 权限列表
     */
    public List<String> selectMenuPermsByRoleId(Long id);

    /**
     * 根据用户ID查询权限
     *
     * @param id 用户ID
     * @return 权限列表
     */
    public List<String> selectMenuPermsByUserId(Long id);

    /**
     * 根据用户ID查询菜单
     *
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuTreeAll();

    /**
     * 根据用户ID查询菜单
     *
     * @param id 用户ID
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuTreeByUserId(Long id);

    /**
     * 根据角色ID查询菜单树信息
     * 
     * @param id 角色ID
     * @param menuCheckStrictly 菜单树选择项是否关联显示
     * @return 选中菜单列表
     */
    public List<Long> selectMenuListByRoleId(@Param("id") Long id, @Param("menuCheckStrictly") boolean menuCheckStrictly);

    /**
     * 根据菜单ID查询信息
     *
     * @param id 菜单ID
     * @return 菜单信息
     */
    public SysMenu selectMenuById(Long id);

    /**
     * 是否存在菜单子节点
     *
     * @param id 菜单ID
     * @return 结果
     */
    public int hasChildByMenuId(Long id);

    /**
     * 锁定父菜单，串行化同一父菜单下的新增操作
     *
     * @param id 父菜单ID
     * @return 父菜单ID
     */
    public Long lockMenuByIdForUpdate(@Param("id") Long id);

    /**
     * 锁定同级菜单
     *
     * @param parentId 父菜单ID
     * @return 同级菜单ID列表
     */
    public List<Long> lockMenuSiblingsForUpdate(@Param("parentId") Long parentId);

    /**
     * 查询同级菜单下一排序号
     *
     * @param parentId 父菜单ID
     * @param fixedRootMenuIds 固定一级目录ID列表
     * @return 下一排序号
     */
    public Integer selectNextOrderNum(@Param("parentId") Long parentId,
            @Param("fixedRootMenuIds") List<Long> fixedRootMenuIds);

    /**
     * 新增菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public int insertMenu(SysMenu menu);

    /**
     * 修改菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public int updateMenu(SysMenu menu);

    /**
     * 仅修改菜单排序相关字段（批量排序专用：避免入参对象携带的实体默认值覆盖显示范围/手机端等配置）
     *
     * @param menu 菜单信息（仅使用 id、parentId、orderNum、updateBy）
     * @return 结果
     */
    public int updateMenuSortById(SysMenu menu);

    /**
     * 删除菜单管理信息
     *
     * @param id 菜单ID
     * @return 结果
     */
    public int deleteMenuById(Long id);

    /**
     * 校验菜单名称是否唯一
     *
     * @param menuName 菜单名称
     * @param parentId 父菜单ID
     * @return 结果
     */
    public SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") Long parentId);

    /**
     * 根据路由路径或名称查询菜单信息（用于唯一性校验）
     *
     * @param path 路由地址
     * @param routeName 路由名称
     * @return 匹配的菜单列表
     */
    public List<SysMenu> selectMenusByPathOrRouteName(@Param("path") String path, @Param("routeName") String routeName);
}
