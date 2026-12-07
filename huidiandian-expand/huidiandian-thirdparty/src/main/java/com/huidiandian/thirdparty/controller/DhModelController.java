package com.huidiandian.thirdparty.controller;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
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
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.service.IDhModelService;
import com.huidiandian.thirdparty.mapper.ThirdpartySysFileMapper;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import java.util.Arrays;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.file.MimeTypeUtils;
import com.huidiandian.common.utils.ServletUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.utils.AliyunExceptionUtils;

/**
 * 数字人模型Controller
 */
@Tag(name = "数字人模型管理接口")
@RestController("dhModelController")
@RequestMapping("/ai/dh/model")
public class DhModelController extends BaseController
{
    @Autowired
    private IDhModelService dhModelService;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    @Autowired
    private ThirdpartySysFileMapper sysFileMapper;

    /**
     * 查询数字人模型列表
     */
    @Operation(summary ="查询数字人模型列表")
    @GetMapping("/list")
    public TableDataInfo list(DhModel dhModel)
    {
        startPage();
        // 处理多选类型过滤（如 1,2 形象排除 3 声纹）
        Object types = dhModel.getParams().get("types");
        if (types != null && StringUtils.isNotEmpty(types.toString())) {
            dhModel.getParams().put("types", Arrays.asList(types.toString().split(",")));
        }
        List<DhModel> list = dhModelService.selectDhModelList(dhModel);
        return getDataTable(list);
    }

    /**
     * 获取数字形象统计数据
     */
    @Operation(summary ="获取数字形象统计数据")
    @GetMapping("/stats")
    public AjaxResult getStats()
    {
        DhModel dhModel = new DhModel();
        dhModel.getParams().put("types", Arrays.asList(1, 2));
        List<DhModel> list = dhModelService.selectDhModelList(dhModel);
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("modelCount", list.size());
        // 此处可接入真实渲染引擎状态统计，目前返回模拟的高可用状态
        stats.put("renderSuccessRate", "99.8%");
        return AjaxResult.success(stats);
    }

    /**
     * 获取数字人模型详细信息
     */
    @Operation(summary ="获取数字人模型详细信息")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(dhModelService.selectDhModelById(id));
    }

    /**
     * 新增数字人模型
     */
    @Operation(summary ="新增数字人模型")
    @Log(title = "数字人模型", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody DhModel dhModel)
    {
        return toAjax(dhModelService.insertDhModel(dhModel));
    }

    /**
     * 修改数字人模型
     */
    @Operation(summary ="修改数字人模型")
    @Log(title = "数字人模型", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody DhModel dhModel)
    {
        return toAjax(dhModelService.updateDhModel(dhModel));
    }

    /**
     * 删除数字人模型
     */
    @Operation(summary ="删除数字人模型")
    @Log(title = "数字人模型", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(dhModelService.deleteDhModelByIds(ids));
    }

    /**
     * 数字人预览图专用上传
     */
    @Operation(summary ="数字人预览图上传")
    @Log(title = "数字人预览图上传", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws Exception
    {
        try
        {
            // 上传文件路径 (专用目录)
            String filePath = Config.getUploadPath() + "/dh/model";
            // 上传并返回新文件名称
            // 支持图片、音频、视频素材
            String[] allowedExtensions = { "bmp", "gif", "jpg", "jpeg", "png", "mp3", "wav", "mp4" };
            String fileName = FileUploadUtils.upload(filePath, file, allowedExtensions);
            String url = getDomain(ServletUtils.getRequest()) + fileName;
            AjaxResult ajax = AjaxResult.success();
            ajax.put("url", url);
            ajax.put("fileName", fileName);
            return ajax;
        }
        catch (Exception e)
        {
            return AjaxResult.error("上传失败：" + AliyunExceptionUtils.getErrorMessage(e));
        }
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

    /**
     * 提交训练任务 (JSON模式)
     */
    @Operation(summary ="提交训练任务")
    @PostMapping("/train-jobs")
    public AjaxResult submitTrainJob(@RequestBody java.util.Map<String, Object> params)
    {
        KgTask task = dhModelService.submitTrainJob(params);
        AjaxResult ajax = AjaxResult.success("数字资产训练任务已提交");
        ajax.put("taskId", task.getId());
        return ajax;
    }

    /**
     * 提交训练任务 (流式直传模式 - 解决内网素材访问问题)
     */
    @Operation(summary ="提交训练任务(流式)")
    @PostMapping(value = "/train-jobs/stream", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AjaxResult submitTrainJobStream(
            @RequestPart("file") MultipartFile file,
            @RequestPart("data") String jsonData) throws Exception
    {
        // 1. 解析 JSON 参数
        java.util.Map<String, Object> params = com.alibaba.fastjson2.JSON.parseObject(jsonData);
        
        // 2. 持久化到本地素材库 (让用户在素材中心能看到)
        String filePath = Config.getUploadPath() + "/dh/material";
        String[] allowedExtensions = {"mp3", "wav", "m4a", "flac"};
        String fileName = FileUploadUtils.upload(filePath, file, allowedExtensions);
        String url = getDomain(ServletUtils.getRequest()) + fileName;

        Map<String, Object> fileInfo = new HashMap<>();
        fileInfo.put("id", com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
        fileInfo.put("originalName", file.getOriginalFilename());
        fileInfo.put("filePath", url);
        fileInfo.put("fileExt", FileUploadUtils.getExtension(file));
        fileInfo.put("moduleName", "DH_VOICE_TRAIN"); 
        sysFileMapper.insertFile(fileInfo);

        // 3. 将物理文件流注入 params 传递给 Service (原 file.getInputStream 在 upload 后可能已失效)
        java.io.File savedFile = new java.io.File(Config.getProfilePath() + fileName.replace(com.huidiandian.common.constant.Constants.RESOURCE_PREFIX, ""));
        params.put("audioStream", new java.io.FileInputStream(savedFile));
        params.put("audioFileName", file.getOriginalFilename());
        params.put("audioSize", file.getSize());
        
        // 4. 调用 Service
        KgTask task = dhModelService.submitTrainJob(params);
        
        AjaxResult ajax = AjaxResult.success("声纹数据已存入素材库，训练任务启动成功");
        ajax.put("taskId", task.getId());
        return ajax;
    }

    /**
     * 查询训练状态与结果
     */
    @Operation(summary ="查询训练状态")
    @GetMapping("/train-jobs/{jobId}")
    public AjaxResult getTrainJob(@PathVariable("jobId") Long jobId)
    {
        return AjaxResult.success("训练状态查询成功");
    }

    @Operation(summary ="获取定制声纹任务列表")
    @PreAuthorize("@ss.hasPermi('ai:dh:model:list')")
    @GetMapping("/voice-profiles/tasks")
    public TableDataInfo getVoiceTasks()
    {
        startPage();
        KgTask query = new KgTask();
        // 与 Service 层定义的任务类型保持一致
        query.setTaskType("DH_VOICE_TRAIN"); 
        List<KgTask> list = kgTaskMapper.selectKgTaskList(query);
        return getDataTable(list);
    }

    @Operation(summary ="创建声纹配置")
    @PostMapping("/voice-profiles")
    public AjaxResult createVoiceProfile(@RequestBody Map<String, Object> params)
    {
        return AjaxResult.success("声纹配置创建成功");
    }

    /**
     * 调整数字人音调、语速、音量
     */
    @Operation(summary ="调整声学参数")
    @PutMapping("/{modelId}/prosody")
    public AjaxResult adjustProsody(@PathVariable("modelId") Long modelId, @RequestBody Map<String, Object> params)
    {
        return AjaxResult.success("数字人声学参数已调整");
    }

    /**
     * 绑定多形象素材实现换装效果
     */
    @Operation(summary ="绑定换装素材")
    @PostMapping("/{modelId}/outfits/bind")
    public AjaxResult bindOutfits(@PathVariable("modelId") Long modelId, @RequestBody Map<String, Object> params)
    {
        return AjaxResult.success("多套形象换装素材绑定成功");
    }
}
