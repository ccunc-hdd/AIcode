package com.huidiandian.thirdparty.service;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgNode;

/**
 * 知识节点 Service 接口
 * 
 * @author huidiandian
 */
public interface IKgNodeService 
{
    /**
     * 查询知识节点
     * 
     * @param id 知识节点主键
     * @return 知识节点
     */
    public KgNode selectKgNodeById(Long id);

    /**
     * 查询知识节点列表
     * 
     * @param kgNode 知识节点
     * @return 知识节点集合
     */
    public List<KgNode> selectKgNodeList(KgNode kgNode);

    /**
     * 新增知识节点
     * 
     * @param kgNode 知识节点
     * @return 结果
     */
    public int insertKgNode(KgNode kgNode);

    /**
     * 修改知识节点
     * 
     * @param kgNode 知识节点
     * @return 结果
     */
    public int updateKgNode(KgNode kgNode);

    /**
     * 批量删除知识节点
     * 
     * @param ids 需要删除的知识节点主键集合
     * @return 结果
     */
    public int deleteKgNodeByIds(Long[] ids);

    /**
     * 删除知识节点信息
     * 
     * @param id 知识节点主键
     * @return 结果
     */
    public int deleteKgNodeById(Long id);
}
