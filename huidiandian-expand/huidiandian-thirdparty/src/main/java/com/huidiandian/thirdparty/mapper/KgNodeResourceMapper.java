package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgNodeResource;

/**
 * 知识点资源关联Mapper接口
 */
public interface KgNodeResourceMapper 
{
    /**
     * 查询知识点资源列表
     */
    public List<KgNodeResource> selectKgNodeResourceList(KgNodeResource kgNodeResource);

    /**
     * 新增知识点资源
     */
    public int insertKgNodeResource(KgNodeResource kgNodeResource);

    /**
     * 批量删除知识点资源
     */
    public int deleteKgNodeResourceByIds(Long[] ids);

    /**
     * 根据节点ID删除资源
     */
    public int deleteKgNodeResourceByNodeId(Long nodeId);

    /**
     * 修改知识点资源
     */
    public int updateKgNodeResource(KgNodeResource kgNodeResource);
}
