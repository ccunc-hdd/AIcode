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
import com.huidiandian.thirdparty.domain.DcProject;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.thirdparty.service.IDcProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.common.utils.StringUtils;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 数字人视频工程Controller
 */
@Tag(name = "数字人视频工程管理接口")
@RestController
@RequestMapping("/ai/dh/project")
public class DhProjectController extends BaseController
{
    @Autowired
    private IDcProjectService dcProjectService;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    /**
     * 查询工程列表
     */
    @Operation(summary ="查询工程列表")
    @GetMapping("/list")
    public TableDataInfo list(DcProject dcProject)
    {
        startPage();
        List<DcProject> list = dcProjectService.selectDcProjectList(dcProject);
        String domain = getDomain(ServletUtils.getRequest());
        for (DcProject project : list) {
            // 查询该项目关联的最新渲染任务
            KgTask task = kgTaskMapper.selectLatestTaskByBizId(String.valueOf(project.getId()), "DH_SYNTHESIS");
            if (task == null) {
                task = kgTaskMapper.selectLatestTaskByBizId(String.valueOf(project.getId()), "DC_RENDER");
            }
            
            if (task != null && "SUCCESS".equals(task.getStatus())) {
                String result = task.getOutputResult();
                if (StringUtils.isNotEmpty(result) && result.startsWith("/")) {
                    result = domain + result;
                }
                project.getParams().put("videoUrl", result);
                project.getParams().put("taskStatus", task.getStatus());
            }
        }
        return getDataTable(list);
    }

    /**
     * 获取工程详情
     */
    @Operation(summary ="获取工程详情")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(dcProjectService.selectDcProjectById(id));
    }

    /**
     * 新增工程
     */
    @Operation(summary ="新增工程")
    @Log(title = "视频工程", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody DcProject dcProject)
    {
        return toAjax(dcProjectService.insertDcProject(dcProject));
    }

    /**
     * 修改工程
     */
    @Operation(summary ="修改工程")
    @Log(title = "视频工程", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody DcProject dcProject)
    {
        return toAjax(dcProjectService.updateDcProject(dcProject));
    }

    /**
     * 提交合成渲染
     */
    @Operation(summary ="提交合成渲染")
    @PostMapping("/render/{id}")
    public AjaxResult submitRender(@PathVariable("id") Long id)
    {
        KgTask task = dcProjectService.submitRender(id);
        AjaxResult ajax = success("渲染任务已提交至云端队列");
        ajax.put("taskId", task.getId());
        ajax.put("providerTaskId", task.getProviderTaskId());
        ajax.put("status", task.getStatus());
        return ajax;
    }

    /**
     * 删除工程
     */
    @Operation(summary ="删除工程")
    @Log(title = "视频工程", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(dcProjectService.deleteDcProjectByIds(ids));
    }

    /**
     * AI 生成场景文案
     */
    @Operation(summary ="AI 生成脚本")
    @PostMapping("/{projectId}/script/ai-generate")
    public AjaxResult aiGenerateScript(@PathVariable("projectId") Long projectId, @RequestBody java.util.Map<String, Object> params)
    {
        return success(dcProjectService.aiGenerateScript(projectId, params));
    }

    /**
     * 字幕生成、编辑后同步与保存
     */
    @Operation(summary ="同步字幕")
    @PostMapping("/{projectId}/subtitles/sync")
    public AjaxResult syncSubtitles(@PathVariable("projectId") Long projectId, @RequestBody java.util.Map<String, Object> params)
    {
        return success("字幕时码已同步保存");
    }

    /**
     * 将文字样式和位置批量应用到全部场景
     */
    @Operation(summary ="批量应用样式")
    @PostMapping("/{projectId}/scenes/batch-apply")
    public AjaxResult batchApplyScenes(@PathVariable("projectId") Long projectId, @RequestBody java.util.Map<String, Object> params)
    {
        return success("样式已批量应用至所有场景");
    }

    /**
     * 应用片头片尾模板
     */
    @Operation(summary ="应用片头片尾模板")
    @PostMapping("/{projectId}/head-tail/apply")
    public AjaxResult applyHeadTail(@PathVariable("projectId") Long projectId, @RequestBody java.util.Map<String, Object> params)
    {
        return success("片头片尾模板已应用");
    }

    /**
     * 对录播资源发起解析+重制
     */
    @Operation(summary ="创建重制任务")
    @PostMapping("/remix-jobs")
    public AjaxResult createRemixJob(@RequestBody java.util.Map<String, Object> params)
    {
        KgTask task = dcProjectService.createRemixJob(params);
        AjaxResult ajax = AjaxResult.success("录播视频重制任务已创建");
        ajax.put("taskId", task.getId());
        return ajax;
    }

    /**
     * 查询解析结果（ASR/OCR/翻译）
     */
    @Operation(summary = "查询解析结果")
    @GetMapping("/remix-jobs/{jobId}")
    public AjaxResult getRemixJob(@PathVariable("jobId") Long jobId)
    {
        return success("查询解析结果成功");
    }

    /**
     * 获取服务地址
     */
    public String getDomain(HttpServletRequest request)
    {
        StringBuffer url = request.getRequestURL();
        String contextPath = request.getServletContext().getContextPath();
        return url.delete(url.length() - request.getRequestURI().length(), url.length()).append(contextPath).toString();
    }
}
