package com.huidiandian.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.common.core.domain.entity.SysDept;

/**
 * 部门管理 数据层
 * 
 * @author huidiandian
 */
public interface SysDeptMapper
{
    /**
     * 查询部门管理数据
     * 
     * @param dept 部门信息
     * @return 部门信息集合
     */
    public List<SysDept> selectDeptList(SysDept dept);

    /**
     * 根据角色ID查询部门树信息
     * 
     * @param id 角色ID
     * @param deptCheckStrictly 部门树选择项是否关联显示
     * @return 选中部门列表
     */
    public List<Long> selectDeptListByRoleId(@Param("id") Long id, @Param("deptCheckStrictly") boolean deptCheckStrictly);

    /**
     * 根据部门ID查询信息
     * 
     * @param id 部门ID
     * @return 部门信息
     */
    public SysDept selectDeptById(Long id);

    /**
     * 根据ID查询所有子部门
     * 
     * @param id 部门ID
     * @return 部门列表
     */
    public List<SysDept> selectChildrenDeptById(Long id);

    /**
     * 根据ID查询所有子部门（正常状态）
     * 
     * @param id 部门ID
     * @return 子部门数
     */
    public int selectNormalChildrenDeptById(Long id);

    /**
     * 是否存在子节点
     * 
     * @param id 部门ID
     * @return 结果
     */
    public int hasChildByDeptId(Long id);

    /**
     * 查询部门是否存在用户
     * 
     * @param id 部门ID
     * @return 结果
     */
    public int checkDeptExistUser(Long id);

    /**
     * 校验部门名称是否唯一
     * 
     * @param deptName 部门名称
     * @param parentId 父部门ID
     * @return 结果
     */
    public SysDept checkDeptNameUnique(@Param("deptName") String deptName, @Param("parentId") Long parentId);

    /**
     * 新增部门信息
     * 
     * @param dept 部门信息
     * @return 结果
     */
    public int insertDept(SysDept dept);

    /**
     * 修改部门信息
     * 
     * @param dept 部门信息
     * @return 结果
     */
    public int updateDept(SysDept dept);

    /**
     * 修改所在部门正常状态
     * 
     * @param ids 部门ID组
     */
    public void updateDeptStatusNormal(Long[] ids);

    /**
     * 修改子元素关系
     * 
     * @param depts 子元素
     * @return 结果
     */
    public int updateDeptChildren(@Param("depts") List<SysDept> depts);

    /**
     * 删除部门管理信息
     * 
     * @param id 部门ID
     * @return 结果
     */
    public int deleteDeptById(Long id);

    /**
     * 查询部门总数（用于随机选取部门ID）
     *
     * @return 部门总数
     */
    public Long countDept();

    /**
     * 根据偏移量获取一个部门ID（用于随机选取）
     *
     * @param offset 随机偏移量
     * @return 部门ID
     */
    public Long selectRandomDeptId(@Param("offset") int offset);
}
