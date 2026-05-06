package com.huidiandian.thirdparty.service;

import java.util.List;
import java.util.Map;
import com.huidiandian.thirdparty.domain.KgGraph;
import com.huidiandian.thirdparty.domain.KgGraphMember;
import com.huidiandian.thirdparty.domain.KgNodeResource;
import com.huidiandian.common.core.domain.AjaxResult;
import org.springframework.web.multipart.MultipartFile;

/**
 * 知识图谱 Service 接口
 * 
 * @author huidiandian
 */
public interface IKgGraphService 
{
    /**
     * 查询知识图谱
     * 
     * @param id 知识图谱主键
     * @return 知识图谱
     */
    public KgGraph selectKgGraphById(Long id);

    /**
     * 查询知识图谱列表
     * 
     * @param kgGraph 知识图谱
     * @return 知识图谱集合
     */
    public List<KgGraph> selectKgGraphList(KgGraph kgGraph);

    /**
     * 新增知识图谱
     * 
     * @param kgGraph 知识图谱
     * @return 结果
     */
    public int insertKgGraph(KgGraph kgGraph);

    /**
     * 修改知识图谱
     * 
     * @param kgGraph 知识图谱
     * @return 结果
     */
    public int updateKgGraph(KgGraph kgGraph);

    /**
     * 批量删除知识图谱
     * 
     * @param ids 需要删除的知识图谱主键集合
     * @return 结果
     */
    public int deleteKgGraphByIds(Long[] ids);

    /**
     * 删除知识图谱信息
     * 
     * @param id 知识图谱主键
     * @return 结果
     */
    public int deleteKgGraphById(Long id);

    /**
     * 深度克隆知识图谱（含节点及关系）
     * 
     * @param graphId 源图谱ID
     * @param targetName 目标图谱名称
     * @return 新生成的图谱ID
     */
    public Long copyGraph(Long graphId, String targetName);

    /**
     * 绑定外部资源到知识节点
     * 
     * @param resource 资源关联信息
     * @return 结果
     */
    public int bindResource(KgNodeResource resource);

    /**
     * 获取指定节点下的所有挂载资源
     * 
     * @param nodeId 知识节点ID
     * @return 资源列表
     */
    public List<KgNodeResource> selectResourceList(Long nodeId);

    /**
     * 上传并解析文件，支持通过AI提取知识点，或直接解析Excel/Xmind
     */
    public AjaxResult importGraphData(Long graphId, MultipartFile file) throws Exception;

    /**
     * 获取图谱成员列表
     */
    public List<KgGraphMember> selectMemberList(Long graphId);

    /**
     * 添加图谱成员
     */
    public int addMember(KgGraphMember member);

    /**
     * 移除图谱成员
     */
    public int removeMember(Long memberId);

    /**
     * 获取图谱统计信息
     *
     * @param graphId 图谱ID
     * @return 统计信息Map
     */
    public Map<String, Object> getGraphStats(Long graphId);

}
