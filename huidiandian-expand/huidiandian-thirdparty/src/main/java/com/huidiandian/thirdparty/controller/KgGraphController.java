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
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.poi.ExcelUtil;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.thirdparty.domain.KgGraph;
import com.huidiandian.thirdparty.domain.KgGraphMember;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.mapper.KgNodeMapper;
import com.huidiandian.thirdparty.service.IKgGraphService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;

/**
 * 知识图谱Controller
 */
@Tag(name = "知识图谱管理接口")
@RestController
@RequestMapping("/ai/kg/graph")
public class KgGraphController extends BaseController
{
    @Autowired
    private IKgGraphService kgGraphService;

    @Autowired
    private KgNodeMapper kgNodeMapper;

    /**
     * 查询知识图谱列表
     */
    @Operation(summary ="查询知识图谱列表")
    @GetMapping("/list")
    public TableDataInfo list(KgGraph kgGraph)
    {
        startPage();
        // 获取当前登录用户信息
        LoginUser loginUser = getLoginUser();
        // 注入当前用户标识、用户ID及部门ID，用于在广场(publishStatus=1)时应用高性能可见性过滤
        kgGraph.setCreateBy(loginUser.getUsername());
        kgGraph.getParams().put("currentUserId", loginUser.getId());
        kgGraph.getParams().put("currentDeptId", loginUser.getDeptId());
        
        List<KgGraph> list = kgGraphService.selectKgGraphList(kgGraph);
        return getDataTable(list);
    }

    /**
     * 获取知识图谱详细信息
     */
    @Operation(summary ="获取知识图谱详细信息")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(kgGraphService.selectKgGraphById(id));
    }

    /**
     * 新增知识图谱
     */
    @Operation(summary ="新增知识图谱")
    @Log(title = "知识图谱", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody KgGraph kgGraph)
    {
        kgGraph.setId(IdUtils.getSnowflakeId());
        kgGraph.setCreateBy(getLoginUser().getUsername());
        return toAjax(kgGraphService.insertKgGraph(kgGraph));
    }

    /**
     * 修改知识图谱
     */
    @Operation(summary ="修改知识图谱")
    @Log(title = "知识图谱", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody KgGraph kgGraph)
    {
        kgGraph.setUpdateBy(getLoginUser().getUsername());
        return toAjax(kgGraphService.updateKgGraph(kgGraph));
    }

    /**
     * 删除知识图谱
     */
    @Operation(summary ="删除知识图谱")
    @Log(title = "知识图谱", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(kgGraphService.deleteKgGraphByIds(ids));
    }

    /**
     * 发布/取消发布图谱
     */
    @Operation(summary ="发布/取消发布图谱")
    @PostMapping("/{graphId}/publish")
    public AjaxResult publish(@PathVariable("graphId") Long graphId, @RequestBody Map<String, Object> params)
    {
        KgGraph graph = new KgGraph();
        graph.setId(graphId);
        graph.setPublishStatus(Integer.parseInt(params.get("publishStatus").toString()));
        return toAjax(kgGraphService.updateKgGraph(graph));
    }

    /**
     * 图谱复制并绑定到其他课程
     */
    @Operation(summary ="图谱复制")
    @PostMapping("/{graphId}/copy")
    public AjaxResult copy(@PathVariable("graphId") Long graphId, @RequestBody Map<String, Object> params)
    {
        String targetName = params.get("graphName").toString();
        Long newId = kgGraphService.copyGraph(graphId, targetName);
        return newId != null ? success("图谱复制成功") : error("图谱复制失败");
    }

    /**
     * 获取共建成员列表
     */
    @Operation(summary ="获取共建成员列表")
    @GetMapping("/{graphId}/members")
    public AjaxResult getMembers(@PathVariable("graphId") Long graphId)
    {
        return AjaxResult.success(kgGraphService.selectMemberList(graphId));
    }

    /**
     * 添加共建成员
     */
    @Operation(summary ="添加共建成员")
    @PostMapping("/member")
    public AjaxResult addMember(@RequestBody KgGraphMember member)
    {
        return toAjax(kgGraphService.addMember(member));
    }

    /**
     * 移除共建成员
     */
    @Operation(summary ="移除共建成员")
    @DeleteMapping("/member/{memberId}")
    public AjaxResult removeMember(@PathVariable("memberId") Long memberId)
    {
        return toAjax(kgGraphService.removeMember(memberId));
    }

    /**
     * 按表格格式导出图谱节点信息
     */
    @Operation(summary ="导出图谱数据")
    @Log(title = "知识图谱节点导出", businessType = BusinessType.EXPORT)
    @GetMapping("/{graphId}/export")
    public void export(HttpServletResponse response, @PathVariable("graphId") Long graphId)
    {
        KgNode query = new KgNode();
        query.setGraphId(graphId);
        List<KgNode> list = kgNodeMapper.selectKgNodeList(query);
        ExcelUtil<KgNode> util = new ExcelUtil<KgNode>(KgNode.class);
        util.exportExcel(response, list, "知识点数据");
    }

    /**
     * 返回树/思维导图/图谱三种视图数据
     */
    @Operation(summary ="获取图谱视图数据")
    @GetMapping("/{graphId}/view")
    public AjaxResult view(@PathVariable("graphId") Long graphId)
    {
        return success("获取图谱视图数据成功");
    }

    /**
     * 获取节点数、资源数、挂载率等统计信息
     */
    @Operation(summary ="获取图谱统计信息")
    @GetMapping("/{graphId}/stats")
    public AjaxResult stats(@PathVariable("graphId") Long graphId)
    {
        return success(kgGraphService.getGraphStats(graphId));
    }

    /**
     * 上传并解析 Xmind/Excel 图谱文件 / 课件通过AI提取
     */
    @Operation(summary ="图谱数据导入")
    @PostMapping("/{graphId}/imports")
    public AjaxResult importGraph(@PathVariable("graphId") Long graphId, MultipartFile file) throws Exception
    {
        return kgGraphService.importGraphData(graphId, file);
    }

    /**
     * 查询导入任务状态与错误明细
     */
    @Operation(summary ="查询导入任务状态")
    @GetMapping("/imports/{taskId}")
    public AjaxResult getImportStatus(@PathVariable("taskId") Long taskId)
    {
        return success("查询导入任务状态成功");
    }
}
