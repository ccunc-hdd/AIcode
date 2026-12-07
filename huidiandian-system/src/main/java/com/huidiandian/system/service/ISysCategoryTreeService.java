package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * 通用树形类别Service接口
 * 
 * @author huidiandian
 */
public interface ISysCategoryTreeService {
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
     * 构建前端所需要树结构
     * 
     * @param categories 类别列表
     * @return 树结构列表
     */
    public List<SysCategoryTree> buildCategoryTree(List<SysCategoryTree> categories);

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
     * 批量删除通用树形类别
     * 
     * @param ids 需要删除的通用树形类别主键集合
     * @return 结果
     */
    public int deleteSysCategoryTreeByIds(Long[] ids);

    /**
     * 删除通用树形类别信息
     * 
     * @param id 通用树形类别主键
     * @return 结果
     */
    public int deleteSysCategoryTreeById(Long id);

    /**
     * 是否存在子节点
     * 
     * @param id 主键
     * @return 结果
     */
    public boolean hasChildByTreeId(Long id);

    /**
     * 批量保存通用树形类别
     * 
     * @param list 类别列表
     * @return 结果
     */
    public int batchSaveSysCategoryTree(List<SysCategoryTree> list);

    /**
     * 清理所有分类树缓存
     */
    public void clearCategoryTreeCache();
}
