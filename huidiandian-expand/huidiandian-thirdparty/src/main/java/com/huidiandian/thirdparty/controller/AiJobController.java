package com.huidiandian.thirdparty.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.thirdparty.constant.ThirdpartyErrorMessages;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.DhModelMapper;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IAiJobService;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.common.utils.StringUtils;
import jakarta.servlet.http.HttpServletRequest;

/**
 * AI异步任务处理Controller
 * 
 * @author huidiandian
 */
@Tag(name = "AI异步任务接口")
@RestController
@RequestMapping("/ai")
public class AiJobController extends BaseController
{
    @Autowired
    private IAiJobService aiJobService;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    @Autowired
    private DhModelMapper dhModelMapper;

    /**
     * 查询我的所有后台任务
     */
    @Operation(summary ="查询后台任务列表")
    @GetMapping("/jobs")
    public TableDataInfo listJobs(KgTask query)
    {
        startPage();
        List<KgTask> list = kgTaskMapper.selectKgTaskList(query);
        String domain = getDomain(ServletUtils.getRequest());
        for (KgTask task : list) {
            if (StringUtils.isNotEmpty(task.getOutputResult()) && task.getOutputResult().startsWith("/")) {
                task.setOutputResult(domain + task.getOutputResult());
            }
        }
        return getDataTable(list);
    }

    /**
     * 提交语音转写(ASR)任务
     */
    @PostMapping("/job/asr/submit")
    public AjaxResult submitAsr(@RequestBody Map<String, Object> body)
    {
        String bizId = body.get("bizId") == null ? String.valueOf(System.currentTimeMillis()) : String.valueOf(body.get("bizId"));
        String fileUrl = body.get("fileUrl") == null ? "" : String.valueOf(body.get("fileUrl"));
        KgTask task = aiJobService.createAsrJob(bizId, fileUrl);
        return success(task);
    }

    /**
     * 提交数字人合成任务
     */
    @PostMapping("/job/dh/submit")
    public AjaxResult submitDh(@RequestBody Map<String, Object> body)
    {
        String bizId = body.get("bizId") == null ? String.valueOf(System.currentTimeMillis()) : String.valueOf(body.get("bizId"));
        String text = body.get("text") == null ? "" : String.valueOf(body.get("text"));
        Long modelId = body.get("modelId") == null ? null : Long.valueOf(String.valueOf(body.get("modelId")));
        if (modelId == null)
        {
            DhModel query = new DhModel();
            query.setStatus(1);
            List<DhModel> models = dhModelMapper.selectDhModelList(query);
            if (!models.isEmpty())
            {
                modelId = models.get(0).getId();
            }
        }
        if (modelId == null)
        {
            throw new ServiceException(ThirdpartyErrorMessages.ENABLED_MODEL_REQUIRED);
        }
        KgTask task = aiJobService.createDhSynthesisJob(bizId, modelId, text);
        return success(task);
    }

    /**
     * 查询单个任务详细状态及结果明细
     */
    @Operation(summary ="查询任务状态")
    @GetMapping("/jobs/{taskId}")
    public AjaxResult getJobStatus(@PathVariable("taskId") Long taskId)
    {
        aiJobService.syncJobStatus(taskId);
        KgTask task = kgTaskMapper.selectKgTaskById(taskId);
        if (task != null && StringUtils.isNotEmpty(task.getOutputResult()) && task.getOutputResult().startsWith("/")) {
            task.setOutputResult(getDomain(ServletUtils.getRequest()) + task.getOutputResult());
        }
        return success(task);
    }

    /**
     * 手动同步任务状态
     */
    @GetMapping("/job/{taskId}/sync")
    public AjaxResult sync(@PathVariable("taskId") Long taskId)
    {
        aiJobService.syncJobStatus(taskId);
        return success(kgTaskMapper.selectKgTaskById(taskId));
    }

    /**
     * 查询任务进度详情
     */
    @GetMapping("/common/tasks/{taskId}/progress")
    public AjaxResult progress(@PathVariable("taskId") Long taskId)
    {
        KgTask task = kgTaskMapper.selectKgTaskById(taskId);
        if (task != null && StringUtils.isNotEmpty(task.getOutputResult()) && task.getOutputResult().startsWith("/")) {
            task.setOutputResult(getDomain(ServletUtils.getRequest()) + task.getOutputResult());
        }
        return success(task);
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
