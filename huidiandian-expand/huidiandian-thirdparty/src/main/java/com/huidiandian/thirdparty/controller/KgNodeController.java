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
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.service.IKgNodeService;
import com.huidiandian.common.utils.uuid.IdUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 知识节点Controller
 */
@Tag(name = "知识节点管理接口")
@RestController
@RequestMapping("/ai/kg/node")
public class KgNodeController extends BaseController
{
    @Autowired
    private IKgNodeService kgNodeService;

    /**
     * 查询知识节点列表
     */
    @Operation(summary ="查询知识节点列表")
    @GetMapping("/list")
    public TableDataInfo list(KgNode kgNode)
    {
        startPage();
        List<KgNode> list = kgNodeService.selectKgNodeList(kgNode);
        return getDataTable(list);
    }

    /**
     * 获取知识节点详细信息
     */
    @Operation(summary ="获取知识节点详细信息")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(kgNodeService.selectKgNodeById(id));
    }

    /**
     * 新增知识节点
     */
    @Operation(summary ="新增知识节点")
    @Log(title = "知识节点", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody KgNode kgNode)
    {
        kgNode.setId(IdUtils.getSnowflakeId());
        return toAjax(kgNodeService.insertKgNode(kgNode));
    }

    /**
     * 修改知识节点
     */
    @Operation(summary ="修改知识节点")
    @Log(title = "知识节点", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody KgNode kgNode)
    {
        return toAjax(kgNodeService.updateKgNode(kgNode));
    }

    /**
     * 删除知识节点
     */
    @Operation(summary ="删除知识节点")
    @Log(title = "知识节点", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(kgNodeService.deleteKgNodeByIds(ids));
    }

    /**
     * 获取 AI 推荐挂载结果
     */
    @Operation(summary ="获取 AI 推荐挂载结果")
    @PostMapping("/{nodeId}/resources/ai-suggest")
    public AjaxResult aiSuggestResources(@PathVariable("nodeId") Long nodeId)
    {
        return success("获取 AI 推荐资源成功");
    }

    /**
     * 查询未关联资源的知识点列表
     */
    @Operation(summary ="查询未关联资源的知识点列表")
    @GetMapping("/unbound")
    public AjaxResult getUnboundNodes()
    {
        return success("查询未关联资源的知识点列表成功");
    }

    /**
     * 绑定知识点与学习任务/学习活动
     */
    @Operation(summary ="绑定学习活动")
    @PostMapping("/{nodeId}/activities/bind")
    public AjaxResult bindActivities(@PathVariable("nodeId") Long nodeId, @RequestBody java.util.Map<String, Object> params)
    {
        return success("绑定学习活动成功");
    }

    /**
     * 新增或维护知识点下试题
     */
    @Operation(summary ="维护节点下试题")
    @PostMapping("/{nodeId}/questions")
    public AjaxResult saveQuestions(@PathVariable("nodeId") Long nodeId, @RequestBody java.util.Map<String, Object> params)
    {
        return success("试题保存成功");
    }

    /**
     * 通过模板导入识别试题
     */
    @Operation(summary ="试题导入识别")
    @PostMapping("/questions/import")
    public AjaxResult importQuestions(@RequestBody java.util.Map<String, Object> params)
    {
        return success("试题导入识别成功");
    }

    /**
     * 基于知识点 AI 出题
     */
    @Operation(summary ="AI 智能出题")
    @PostMapping("/questions/generate")
    public AjaxResult generateQuestions(@RequestBody java.util.Map<String, Object> params)
    {
        return success("AI 智能出题成功");
    }

    /**
     * 基于节点推荐资源与推荐理由
     */
    @Operation(summary ="获取基于节点推荐资源")
    @GetMapping("/recommendations")
    public AjaxResult getRecommendations()
    {
        return success("获取基于节点推荐资源成功");
    }
}
