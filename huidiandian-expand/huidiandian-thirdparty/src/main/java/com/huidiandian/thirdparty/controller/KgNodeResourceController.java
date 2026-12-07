package com.huidiandian.thirdparty.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.thirdparty.domain.KgNodeResource;
import com.huidiandian.thirdparty.mapper.KgNodeResourceMapper;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.uuid.IdUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.domain.vo.SmartMountVo;
import com.huidiandian.thirdparty.mapper.KgNodeMapper;
import com.huidiandian.thirdparty.mapper.ThirdpartySysFileMapper;
import com.huidiandian.thirdparty.mapper.KgGraphMapper;
import com.huidiandian.thirdparty.domain.KgGraph;
import java.util.ArrayList;
import java.util.Map;

/**
 * 知识点资源Controller
 */
@Tag(name = "知识点资源关联接口")
@RestController
@RequestMapping("/ai/kg/node/resource")
public class KgNodeResourceController extends BaseController
{
    @Autowired
    private KgNodeResourceMapper kgNodeResourceMapper;

    @Autowired
    private KgNodeMapper kgNodeMapper;

    @Autowired
    private KgGraphMapper kgGraphMapper;

    @Autowired
    private ThirdpartySysFileMapper sysFileMapper;

    /**
     * 查询知识点资源关联列表
     */
    @Operation(summary ="查询资源关联列表")
    @GetMapping("/list/{nodeId}")
    public AjaxResult list(@PathVariable("nodeId") Long nodeId)
    {
        KgNodeResource query = new KgNodeResource();
        query.setNodeId(nodeId);
        return success(kgNodeResourceMapper.selectKgNodeResourceList(query));
    }

    /**
     * 新增知识点资源关联
     */
    @Operation(summary ="绑定资源")
    @Log(title = "知识点资源关联", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody KgNodeResource resource)
    {
        resource.setId(IdUtils.getSnowflakeId());
        return toAjax(kgNodeResourceMapper.insertKgNodeResource(resource));
    }

    /**
     * 修改资源
     */
    @Log(title = "知识点资源", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody KgNodeResource resource)
    {
        return toAjax(kgNodeResourceMapper.updateKgNodeResource(resource));
    }

    /**
     * 删除资源
     */
    @Log(title = "知识点资源", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(kgNodeResourceMapper.deleteKgNodeResourceByIds(ids));
    }

    /**
     * 智能挂载匹配
     */
    @Operation(summary = "智能挂载匹配")
    @PostMapping("/smart-mount")
    public AjaxResult smartMount(@RequestBody Map<String, Object> params)
    {
        Long graphId = Long.valueOf(params.get("graphId").toString());
        String moduleName = params.get("moduleName") != null ? params.get("moduleName").toString() : null;
        
        KgNode query = new KgNode();
        query.setGraphId(graphId);
        List<KgNode> nodes = kgNodeMapper.selectKgNodeList(query);
        
        List<Map<String, Object>> files;
        if (moduleName != null && !moduleName.isEmpty()) {
            files = sysFileMapper.selectFilesByModuleName(moduleName);
        } else {
            // 获取知识图谱所属的课程ID（后备逻辑）
            KgGraph graph = kgGraphMapper.selectKgGraphById(graphId);
            Long courseId = graph != null ? graph.getCourseId() : null;

            if (courseId != null) {
                files = sysFileMapper.selectFilesByCourseId(String.valueOf(courseId));
            } else {
                files = sysFileMapper.selectAllFiles();
            }
        }

        List<SmartMountVo> matches = new ArrayList<>();
        
        if (files == null || files.isEmpty()) {
            return success(matches); // 没有真实资源可供匹配
        }

        // 使用真实资源进行匹配（基于名称包含关系等简单启发式规则）
        for (KgNode node : nodes) {
            String nodeName = node.getNodeName().toLowerCase();
            for (Map<String, Object> file : files) {
                String originalName = file.get("originalName") != null ? file.get("originalName").toString() : "";
                String filePath = file.get("filePath") != null ? file.get("filePath").toString() : "";
                String fileExt = file.get("fileExt") != null ? file.get("fileExt").toString().toLowerCase() : "";
                
                if (originalName.isEmpty()) continue;
                
                String originalNameLower = originalName.toLowerCase();
                
                // 判断资源名称是否与知识点名称相关
                if (originalNameLower.contains(nodeName) || nodeName.contains(originalNameLower.replace("."+fileExt, ""))) {
                    SmartMountVo vo = new SmartMountVo();
                    vo.setNodeId(node.getId());
                    vo.setNodeName(node.getNodeName());
                    vo.setResourceName(originalName);
                    
                    // 判断资源类型
                    if (originalNameLower.endsWith(".mp4") || originalNameLower.endsWith(".avi") || originalNameLower.endsWith(".mov")) {
                        vo.setResourceType("VIDEO");
                    } else {
                        vo.setResourceType("DOC");
                    }
                    
                    vo.setResourceUrl(filePath);
                    vo.setCognitiveDimension("UNDERSTAND"); // 默认认知维度
                    vo.setMatchScore(0.85); // 基础匹配度
                    
                    // 额外加分项：如果文件名直接包含特定关键词
                    if (originalNameLower.contains("课堂实录") || originalNameLower.contains("视频")) {
                        vo.setMatchScore(0.95);
                    } else if (originalNameLower.contains("课件") || originalNameLower.contains("演示")) {
                        vo.setMatchScore(0.90);
                    }
                    
                    matches.add(vo);
                }
            }
        }
        return success(matches);
    }

    /**
     * 确认智能挂载
     */
    @Log(title = "知识点资源", businessType = BusinessType.INSERT)
    @PostMapping("/confirm-mount")
    public AjaxResult confirmMount(@RequestBody List<SmartMountVo> mounts)
    {
        for (SmartMountVo vo : mounts) {
            // 1. 插入资源关联
            KgNodeResource resource = new KgNodeResource();
            resource.setId(IdUtils.getSnowflakeId());
            resource.setNodeId(vo.getNodeId());
            resource.setResourceName(vo.getResourceName());
            resource.setResourceType(vo.getResourceType());
            resource.setResourceUrl(vo.getResourceUrl());
            kgNodeResourceMapper.insertKgNodeResource(resource);
            
            // 2. 更新知识点认知要求
            if (vo.getCognitiveDimension() != null) {
                KgNode node = new KgNode();
                node.setId(vo.getNodeId());
                node.setCognitiveDimension(vo.getCognitiveDimension());
                kgNodeMapper.updateKgNode(node);
            }
        }
        return success("智能挂载完成");
    }
}
