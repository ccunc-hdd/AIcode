package com.huidiandian.system.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.system.mapper.SysCategoryTreeMapper;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;

/**
 * 通用树形类别Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class SysCategoryTreeServiceImpl implements ISysCategoryTreeService {
    @Autowired
    private SysCategoryTreeMapper sysCategoryTreeMapper;

    @Autowired
    private RedisCache redisCache;

    /**
     * 查询通用树形类别
     * 
     * @param id 通用树形类别主键
     * @return 通用树形类别
     */
    @Override
    public SysCategoryTree selectSysCategoryTreeById(Long id) {
        return sysCategoryTreeMapper.selectSysCategoryTreeById(id);
    }

    /**
     * 查询通用树形类别列表
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 通用树形类别
     */
    @Override
    public List<SysCategoryTree> selectSysCategoryTreeList(SysCategoryTree sysCategoryTree) {
        String cacheKey = getCacheKey(sysCategoryTree);
        List<SysCategoryTree> cacheList = redisCache.getCacheObject(cacheKey);
        if (cacheList != null) {
            return cacheList;
        }

        List<SysCategoryTree> list = sysCategoryTreeMapper.selectSysCategoryTreeList(sysCategoryTree);
        if (list != null) {
            redisCache.setCacheObject(cacheKey, list);
        }
        return list;
    }

    /**
     * 构建前端所需要树结构
     * 
     * @param categories 类别列表
     * @return 树结构列表
     */
    @Override
    public List<SysCategoryTree> buildCategoryTree(List<SysCategoryTree> categories) {
        List<SysCategoryTree> returnList = new ArrayList<SysCategoryTree>();
        List<Long> tempList = new ArrayList<Long>();
        for (SysCategoryTree category : categories) {
            tempList.add(category.getId());
        }
        for (SysCategoryTree category : categories) {
            // 如果是顶级节点, 遍历该父节点的所有子节点
            if (!tempList.contains(category.getParentId())) {
                recursionFn(categories, category);
                returnList.add(category);
            }
        }
        if (returnList.isEmpty()) {
            returnList = categories;
        }
        return returnList;
    }

    /**
     * 递归列表
     */
    private void recursionFn(List<SysCategoryTree> list, SysCategoryTree t) {
        // 得到子节点列表
        List<SysCategoryTree> childList = getChildList(list, t);
        t.setChildren(childList);
        for (SysCategoryTree tChild : childList) {
            if (hasChild(list, tChild)) {
                recursionFn(list, tChild);
            }
        }
    }

    /**
     * 得到子节点列表
     */
    private List<SysCategoryTree> getChildList(List<SysCategoryTree> list, SysCategoryTree t) {
        List<SysCategoryTree> tlist = new ArrayList<SysCategoryTree>();
        Iterator<SysCategoryTree> it = list.iterator();
        while (it.hasNext()) {
            SysCategoryTree n = (SysCategoryTree) it.next();
            if (StringUtils.isNotNull(n.getParentId()) && n.getParentId().longValue() == t.getId().longValue()) {
                tlist.add(n);
            }
        }
        return tlist;
    }

    /**
     * 判断是否有子节点
     */
    private boolean hasChild(List<SysCategoryTree> list, SysCategoryTree t) {
        return getChildList(list, t).size() > 0;
    }

    /**
     * 获取缓存键名
     */
    private String getCacheKey(SysCategoryTree param) {
        StringBuilder key = new StringBuilder(CacheConstants.SYS_CATEGORY_TREE_KEY + "list:");
        if (param != null) {
            key.append(param.getCategoryType() != null ? param.getCategoryType() : "all").append(":");
            key.append(param.getParentId() != null ? param.getParentId() : "all").append(":");
            key.append(param.getNodeName() != null ? param.getNodeName() : "all").append(":");
            key.append(param.getStatus() != null ? param.getStatus() : "all");
        } else {
            key.append("all:all:all:all");
        }
        return key.toString();
    }

    /**
     * 清理所有分类树缓存
     */
    public void clearCategoryTreeCache() {
        Collection<String> keys = redisCache.keys(CacheConstants.SYS_CATEGORY_TREE_KEY + "*");
        redisCache.deleteObject(keys);
    }

    /**
     * 新增通用树形类别
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 结果
     */
    @Override
    public int insertSysCategoryTree(SysCategoryTree sysCategoryTree) {
        SysCategoryTree info = sysCategoryTreeMapper.selectSysCategoryTreeById(sysCategoryTree.getParentId());
        // 如果父节点不为正常状态,则不允许新增子节点
        if (info != null && !StringUtils.equals("0", info.getStatus())) {
            throw new RuntimeException("部门停用，不允许新增");
        }
        sysCategoryTree.setAncestors(info != null ? info.getAncestors() + "," + sysCategoryTree.getParentId() : "0");
        sysCategoryTree.setCreateTime(DateUtils.getNowDate());
        int rows = sysCategoryTreeMapper.insertSysCategoryTree(sysCategoryTree);
        clearCategoryTreeCache();
        return rows;
    }

    /**
     * 修改通用树形类别
     * 
     * @param sysCategoryTree 通用树形类别
     * @return 结果
     */
    @Override
    public int updateSysCategoryTree(SysCategoryTree sysCategoryTree) {
        SysCategoryTree newParentTree = sysCategoryTreeMapper.selectSysCategoryTreeById(sysCategoryTree.getParentId());
        SysCategoryTree oldTree = sysCategoryTreeMapper.selectSysCategoryTreeById(sysCategoryTree.getId());
        if (newParentTree != null && oldTree != null) {
            String newAncestors = newParentTree.getAncestors() + "," + newParentTree.getId();
            String oldAncestors = oldTree.getAncestors();
            sysCategoryTree.setAncestors(newAncestors);
            updateTreeChildren(sysCategoryTree.getId(), newAncestors, oldAncestors);
        }
        sysCategoryTree.setUpdateTime(DateUtils.getNowDate());
        int rows = sysCategoryTreeMapper.updateSysCategoryTree(sysCategoryTree);
        clearCategoryTreeCache();
        return rows;
    }

    /**
     * 修改子元素关系
     * 
     * @param id           被修改的节点ID
     * @param newAncestors 新的父级节点组
     * @param oldAncestors 旧的父级节点组
     */
    public void updateTreeChildren(Long id, String newAncestors, String oldAncestors) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(null); // 不需要 categoryType 过滤
        List<SysCategoryTree> children = sysCategoryTreeMapper.selectSysCategoryTreeList(query);
        for (SysCategoryTree child : children) {
            if (child.getAncestors().indexOf(oldAncestors + "," + id) == 0) {
                child.setAncestors(child.getAncestors().replaceFirst(oldAncestors, newAncestors));
            }
        }
        if (children.size() > 0) {
            sysCategoryTreeMapper.updateTreeChildren(children);
        }
    }

    /**
     * 批量删除通用树形类别
     * 
     * @param ids 需要删除的通用树形类别主键
     * @return 结果
     */
    @Override
    public int deleteSysCategoryTreeByIds(Long[] ids) {
        int rows = sysCategoryTreeMapper.deleteSysCategoryTreeByIds(ids);
        clearCategoryTreeCache();
        return rows;
    }

    /**
     * 删除通用树形类别信息
     * 
     * @param id 通用树形类别主键
     * @return 结果
     */
    @Override
    public int deleteSysCategoryTreeById(Long id) {
        int rows = sysCategoryTreeMapper.deleteSysCategoryTreeById(id);
        clearCategoryTreeCache();
        return rows;
    }

    /**
     * 是否存在子节点
     * 
     * @param id 主键
     * @return 结果
     */
    @Override
    public boolean hasChildByTreeId(Long id) {
        int result = sysCategoryTreeMapper.hasChildByTreeId(id);
        return result > 0;
    }

    /**
     * 批量保存通用树形类别
     * 
     * @param list 类别列表
     * @return 结果
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public int batchSaveSysCategoryTree(List<SysCategoryTree> list) {
        int rows = 0;
        if (StringUtils.isNotNull(list)) {
            for (SysCategoryTree item : list) {
                if (item.getId() != null && item.getId() > 0) {
                    rows += this.updateSysCategoryTree(item);
                } else {
                    rows += this.insertSysCategoryTree(item);
                }
            }
        }
        return rows;
    }
}
