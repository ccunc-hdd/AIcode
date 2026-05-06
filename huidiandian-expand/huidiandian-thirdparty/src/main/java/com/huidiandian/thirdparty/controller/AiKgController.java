package com.huidiandian.thirdparty.controller;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.uuid.IdUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.huidiandian.thirdparty.domain.KgGraph;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.domain.KgRelation;
import com.huidiandian.thirdparty.mapper.KgRelationMapper;
import com.huidiandian.thirdparty.service.IAiAssistService;
import com.huidiandian.thirdparty.service.IKgGraphService;
import com.huidiandian.thirdparty.service.IKgNodeService;

/**
 * AI知识图谱助手Controller
 * 
 * @author huidiandian
 */
@Tag(name = "AI图谱助手接口")
@RestController
@RequestMapping("/ai/kg")
public class AiKgController extends BaseController
{
    @Autowired
    private IAiAssistService aiAssistService;

    @Autowired
    private KgRelationMapper kgRelationMapper;

    /**
     * 查询知识关联列表
     */
    @GetMapping("/relation/list")
    public TableDataInfo relationList(KgRelation query)
    {
        startPage();
        List<KgRelation> list = kgRelationMapper.selectKgRelationList(query);
        return getDataTable(list);
    }

    /**
     * 新增知识关联
     */
    @PostMapping("/relation")
    public AjaxResult addRelation(@RequestBody KgRelation relation)
    {
        relation.setId(IdUtils.getSnowflakeId());
        relation.setCreateTime(new Date());
        return toAjax(kgRelationMapper.insertKgRelation(relation));
    }

    /**
     * 删除知识关联
     */
    @DeleteMapping("/relation/{ids}")
    public AjaxResult removeRelation(@PathVariable Long[] ids)
    {
        return toAjax(kgRelationMapper.deleteKgRelationByIds(ids));
    }

    /**
     * 图谱知识问答
     */
    @Operation(summary ="图谱知识问答")
    @PostMapping("/qa")
    public AjaxResult askGraph(@RequestBody Map<String, Object> body)
    {
        Long graphId = body.get("graphId") == null ? null : Long.valueOf(String.valueOf(body.get("graphId")));
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        return success(aiAssistService.askGraph(graphId, question));
    }

    /**
     * 根据节点内容生成练习题
     */
    @PostMapping("/questions/generate")
    public AjaxResult generateExercise(@RequestBody Map<String, Object> body)
    {
        Long nodeId = body.get("nodeId") == null ? null : Long.valueOf(String.valueOf(body.get("nodeId")));
        Integer count = body.get("count") == null ? 5 : Integer.valueOf(String.valueOf(body.get("count")));
        return success(aiAssistService.generateExercise(nodeId, count));
    }
}
