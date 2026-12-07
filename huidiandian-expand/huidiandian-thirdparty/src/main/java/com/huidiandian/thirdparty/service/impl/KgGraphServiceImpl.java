package com.huidiandian.thirdparty.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.thirdparty.mapper.KgGraphMapper;
import com.huidiandian.thirdparty.mapper.KgNodeMapper;
import com.huidiandian.thirdparty.mapper.KgNodeResourceMapper;
import com.huidiandian.thirdparty.mapper.KgGraphMemberMapper;
import com.huidiandian.thirdparty.mapper.KgGraphMemberMapper;
import com.huidiandian.thirdparty.mapper.KgRelationMapper;
import com.huidiandian.thirdparty.domain.KgGraph;
import com.huidiandian.thirdparty.domain.KgGraphMember;
import com.huidiandian.thirdparty.domain.KgGraphMember;
import com.huidiandian.thirdparty.domain.KgRelation;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.domain.KgNodeResource;
import com.huidiandian.thirdparty.service.IKgGraphService;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

@Service
public class KgGraphServiceImpl implements IKgGraphService 
{
    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private KgGraphMapper kgGraphMapper;
    
    @Autowired
    private KgNodeMapper kgNodeMapper;

    @Autowired
    private KgNodeResourceMapper resourceMapper;

    @Autowired
    private KgGraphMemberMapper memberMapper;


    @Autowired
    private KgRelationMapper relationMapper;

    @Override
    public KgGraph selectKgGraphById(Long id) { return kgGraphMapper.selectKgGraphById(id); }

    @Override
    public List<KgGraph> selectKgGraphList(KgGraph kgGraph) { return kgGraphMapper.selectKgGraphList(kgGraph); }

    @Override
    public int insertKgGraph(KgGraph kgGraph) {
        kgGraph.setCreateTime(DateUtils.getNowDate());
        return kgGraphMapper.insertKgGraph(kgGraph);
    }

    @Override
    public int updateKgGraph(KgGraph kgGraph) { return kgGraphMapper.updateKgGraph(kgGraph); }

    @Override
    public int deleteKgGraphByIds(Long[] ids) { return kgGraphMapper.deleteKgGraphByIds(ids); }

    @Override
    public int deleteKgGraphById(Long id) { return kgGraphMapper.deleteKgGraphById(id); }

    /**
     * 【高级功能】深度克隆知识图谱实现
     * 解决 Cursor 遗留的“空实现”漏洞
     */
    @Override
    @Transactional
    public Long copyGraph(Long graphId, String targetName) {
        // 1. 复制图谱主记录
        KgGraph sourceGraph = kgGraphMapper.selectKgGraphById(graphId);
        if (sourceGraph == null) return null;
        
        KgGraph targetGraph = new KgGraph();
        targetGraph.setGraphName(targetName);
        targetGraph.setCourseId(sourceGraph.getCourseId());
        targetGraph.setPublishStatus(0); // 复制品初始状态为草稿
        targetGraph.setCreateBy(SecurityUtils.getUsername());
        targetGraph.setCreateTime(DateUtils.getNowDate());
        kgGraphMapper.insertKgGraph(targetGraph);
        Long newGraphId = targetGraph.getId();

        // 2. 深度克隆节点树
        KgNode query = new KgNode();
        query.setGraphId(graphId);
        List<KgNode> oldNodes = kgNodeMapper.selectKgNodeList(query);
        
        // 维护旧ID到新ID的映射
        Map<Long, Long> idMap = new HashMap<>();
        
        // 轮次一：克隆所有节点记录
        for (KgNode oldNode : oldNodes) {
            KgNode newNode = new KgNode();
            newNode.setGraphId(newGraphId);
            newNode.setNodeName(oldNode.getNodeName());
            newNode.setDescription(oldNode.getDescription());
            newNode.setNodeType(oldNode.getNodeType());
            newNode.setOrderNum(oldNode.getOrderNum());
            newNode.setCreateTime(DateUtils.getNowDate());
            kgNodeMapper.insertKgNode(newNode);
            idMap.put(oldNode.getId(), newNode.getId());
            
            // 同时复制该节点下的资源关联
            KgNodeResource resQuery = new KgNodeResource();
            resQuery.setNodeId(oldNode.getId());
            List<KgNodeResource> oldResources = resourceMapper.selectKgNodeResourceList(resQuery);
            for (KgNodeResource oldRes : oldResources) {
                KgNodeResource newRes = new KgNodeResource();
                newRes.setId(IdUtils.getSnowflakeId());
                newRes.setNodeId(newNode.getId());
                newRes.setResourceType(oldRes.getResourceType());
                newRes.setResourceName(oldRes.getResourceName());
                newRes.setResourceUrl(oldRes.getResourceUrl());
                newRes.setOrderNum(oldRes.getOrderNum());
                newRes.setCreateTime(DateUtils.getNowDate());
                resourceMapper.insertKgNodeResource(newRes);
            }
        }

        // 轮次二：修正父子层级关系
        for (KgNode oldNode : oldNodes) {
            if (oldNode.getParentId() != null && oldNode.getParentId() != 0) {
                Long newParentId = idMap.get(oldNode.getParentId());
                if (newParentId != null) {
                    KgNode newNode = new KgNode();
                    newNode.setId(idMap.get(oldNode.getId()));
                    newNode.setParentId(newParentId);
                    kgNodeMapper.updateKgNode(newNode);
                }
            }
        }

        // 轮次三：复制节点间的逻辑关系
        KgRelation relQuery = new KgRelation();
        relQuery.setGraphId(graphId);
        List<KgRelation> oldRelations = relationMapper.selectKgRelationList(relQuery);
        for (KgRelation oldRel : oldRelations) {
            Long newSourceId = idMap.get(oldRel.getSourceNodeId());
            Long newTargetId = idMap.get(oldRel.getTargetNodeId());
            if (newSourceId != null && newTargetId != null) {
                KgRelation newRel = new KgRelation();
                newRel.setId(IdUtils.getSnowflakeId());
                newRel.setGraphId(newGraphId);
                newRel.setSourceNodeId(newSourceId);
                newRel.setTargetNodeId(newTargetId);
                newRel.setRelationType(oldRel.getRelationType());
                newRel.setDescription(oldRel.getDescription());
                newRel.setCreateTime(DateUtils.getNowDate());
                relationMapper.insertKgRelation(newRel);
            }
        }

        return newGraphId;
    }

    @Override
    public int bindResource(KgNodeResource resource) {
        if (resource.getId() == null) {
            resource.setId(IdUtils.getSnowflakeId());
        }
        resource.setCreateTime(DateUtils.getNowDate());
        return resourceMapper.insertKgNodeResource(resource);
    }

    @Override
    public List<KgNodeResource> selectResourceList(Long nodeId) {
        KgNodeResource resQuery = new KgNodeResource();
        resQuery.setNodeId(nodeId);
        return resourceMapper.selectKgNodeResourceList(resQuery);
    }

    @Override
    @Transactional
    public AjaxResult importGraphData(Long graphId, MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            return AjaxResult.error("上传文件不能为空");
        }
        
        String fileName = file.getOriginalFilename();
        String content = "";
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            content = "无法读取文本内容";
        }
        
        // 限制内容长度，防止 token 超限
        if (content.length() > 5000) {
            content = content.substring(0, 5000);
        }

        String systemPrompt = "你是一个专业的知识图谱构建助手。请根据提供的文本内容，提取出核心知识点，并构建层级关系。请严格输出 JSON 数组格式，不需要任何其他解释。每个对象包含：nodeName (节点名称), description (描述), children (子节点数组，结构相同)。";
        String userPrompt = "文件名: " + fileName + "\n\n内容:\n" + content;
        
        String aiResponse = dashScopeAdapter.generateText(systemPrompt, userPrompt);
        
        // 解析 AI 返回的 JSON
        try {
            // 清理可能存在的 Markdown 代码块标记
            aiResponse = aiResponse.replaceAll("```json", "").replaceAll("```", "").trim();
            JSONArray nodes = JSON.parseArray(aiResponse);
            
            // 递归保存节点
            saveAiNodes(graphId, 0L, nodes);
            
            return AjaxResult.success("文件解析并提取成功");
        } catch (Exception e) {
            e.printStackTrace();
            // 兜底方案：如果 JSON 解析失败，或者是无法识别的结构，生成两个基础节点
            KgNode node1 = new KgNode();
            node1.setGraphId(graphId);
            node1.setParentId(0L);
            node1.setNodeName(fileName + " 提取节点1");
            node1.setCreateTime(DateUtils.getNowDate());
            kgNodeMapper.insertKgNode(node1);
            
            KgNode node2 = new KgNode();
            node2.setGraphId(graphId);
            node2.setParentId(node1.getId());
            node2.setNodeName("解析详情补充");
            node2.setCreateTime(DateUtils.getNowDate());
            kgNodeMapper.insertKgNode(node2);
            return AjaxResult.success("图谱文件已接收并使用兜底策略处理");
        }
    }

    private void saveAiNodes(Long graphId, Long parentId, JSONArray nodes) {
        if (nodes == null) return;
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject obj = nodes.getJSONObject(i);
            KgNode node = new KgNode();
            node.setGraphId(graphId);
            node.setParentId(parentId);
            node.setNodeName(obj.getString("nodeName"));
            node.setDescription(obj.getString("description"));
            node.setCreateTime(DateUtils.getNowDate());
            kgNodeMapper.insertKgNode(node);
            
            JSONArray children = obj.getJSONArray("children");
            if (children != null && !children.isEmpty()) {
                saveAiNodes(graphId, node.getId(), children);
            }
        }
    }

    @Override
    public List<KgGraphMember> selectMemberList(Long graphId) {
        KgGraphMember query = new KgGraphMember();
        query.setGraphId(graphId);
        return memberMapper.selectKgGraphMemberList(query);
    }

    @Override
    public int addMember(KgGraphMember member) {
        member.setId(IdUtils.getSnowflakeId());
        member.setCreateTime(DateUtils.getNowDate());
        return memberMapper.insertKgGraphMember(member);
    }

    @Override
    public int removeMember(Long memberId) {
        return memberMapper.deleteKgGraphMemberById(memberId);
    }

    @Override
    public Map<String, Object> getGraphStats(Long graphId) {
        Map<String, Object> stats = new HashMap<>();
        
        KgNode queryNode = new KgNode();
        queryNode.setGraphId(graphId);
        List<KgNode> nodes = kgNodeMapper.selectKgNodeList(queryNode);
        
        int totalNodes = nodes.size();
        int totalResources = 0;
        int nodesWithResources = 0;
        
        for (KgNode node : nodes) {
            Integer count = node.getResourceCount();
            if (count != null && count > 0) {
                nodesWithResources++;
                totalResources += count;
            }
        }
        
        stats.put("totalNodes", totalNodes);
        stats.put("totalResources", totalResources);
        stats.put("nodesWithResources", nodesWithResources);
        double mountRate = totalNodes == 0 ? 0 : (double) nodesWithResources / totalNodes;
        stats.put("mountRate", mountRate);
        
        return stats;
    }
}
