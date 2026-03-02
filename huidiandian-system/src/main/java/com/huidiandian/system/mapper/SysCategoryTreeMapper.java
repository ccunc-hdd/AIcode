package com.huidiandian.system.mapper;

import java.util.List;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * 通用树形类别Mapper接口
 * 
 * @author huidiandian
 */
public interface SysCategoryTreeMapper {
    /**
     * 查询通用树形类别
     * 
     * @param id 通用树形类别主键
     * @return 通用树形类别
     */
    public SysCategoryTree selectSysCategoryTreeById(Long id);

    /**
     * 查询通用树形类别列表
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 通用树形类别集合
     */
    public List<SysCategoryTree> selectSysCategoryTreeList(SysCategoryTree sysCategoryTree);

    /**
     * 新增通用树形类别
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 结果
     */
    public int insertSysCategoryTree(SysCategoryTree sysCategoryTree);

    /**
     * 修改通用树形类别
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 结果
     */
    public int updateSysCategoryTree(SysCategoryTree sysCategoryTree);

    /**
     * 根据ID删除通用树形类别
     * 
     * @param id 通用树形类别主键
     * @return 结果
     */
    public int deleteSysCategoryTreeById(Long id);

    /**
     * 批量删除通用树形类别
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysCategoryTreeByIds(Long[] ids);

    /**
     * 是否存在子节点
     * 
     * @param id 主键
     * @return 结果
     */
    public int hasChildByTreeId(Long id);

    /**
     * 修改子元素关系
     * 
     * @param trees 子元素
     * @return 结果
     */
    public int updateTreeChildren(List<SysCategoryTree> trees);
}
