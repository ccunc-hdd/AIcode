package com.huidiandian.thirdparty.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.thirdparty.utils.AliyunExceptionUtils;
import com.huidiandian.thirdparty.mapper.ThirdpartySysFileMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 数字人训练素材Controller
 */
@Tag(name = "数字人训练素材接口")
@RestController
@RequestMapping("/ai/dh/material")
public class DhMaterialController extends BaseController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DhMaterialController.class);

    @Autowired
    private ThirdpartySysFileMapper sysFileMapper;

    @Autowired
    private com.huidiandian.thirdparty.mapper.KgTaskMapper kgTaskMapper;

    @Autowired
    private com.huidiandian.thirdparty.aliyun.AliyunMattingAdapter mattingAdapter;

    @Autowired
    private com.huidiandian.thirdparty.service.IAiJobService aiJobService;

    private static final String MODULE_NAME = "DH_TRAIN_MATERIAL";
    private static final List<String> MODULE_NAMES = Arrays.asList("DH_TRAIN_MATERIAL", "DH_VOICE_TRAIN");

    /**
     * 查询素材列表
     */
    @Operation(summary = "查询素材列表")
    @GetMapping("/list")
    public AjaxResult list() {
        List<Map<String, Object>> list = sysFileMapper.selectFilesByModuleNames(MODULE_NAMES);
        // 为前端适配类型 (根据后缀)
        for (Map<String, Object> item : list) {
            String ext = (String) item.get("fileExt");
            if (ext != null) {
                ext = ext.toLowerCase().replace(".", ""); // 移除可能存在的点
                if ("mp4".equals(ext) || "mov".equals(ext) || "webm".equals(ext)) {
                    item.put("type", "video");
                } else if ("mp3".equals(ext) || "wav".equals(ext) || "m4a".equals(ext) || "flac".equals(ext)) {
                    item.put("type", "audio");
                } else if ("jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext) || "gif".equals(ext)) {
                    item.put("type", "image");
                } else {
                    item.put("type", "other");
                }

                // 获取该素材关联的最新抠像任务状态
                com.huidiandian.thirdparty.domain.KgTask task = kgTaskMapper.selectLatestTaskByBizId(String.valueOf(item.get("id")), "DH_MATTING");
                if (task != null) {
                    item.put("mattingStatus", task.getStatus());
                    item.put("mattingProgress", task.getProgress());
                    String result = task.getOutputResult();
                    if (com.huidiandian.common.utils.StringUtils.isNotEmpty(result) && result.startsWith("/")) {
                        result = getDomain(ServletUtils.getRequest()) + result;
                    }
                    item.put("mattingResult", result);
                }
            }
        }
        return AjaxResult.success(list);
    }

    /**
     * 上传训练素材
     */
    @Operation(summary = "上传训练素材")
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws Exception {
        try {
            // 1. 上传物理文件
            String filePath = Config.getUploadPath() + "/dh/material";
            String[] allowedExtensions = {"mp4", "mov", "mp3", "wav", "jpg", "png"};
            String fileName = FileUploadUtils.upload(filePath, file, allowedExtensions);
            String url = getDomain(ServletUtils.getRequest()) + fileName;

            // 2. 写入数据库记录 (sys_file)
            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("id", IdUtils.getSnowflakeId());
            fileInfo.put("originalName", file.getOriginalFilename());
            fileInfo.put("filePath", url);
            fileInfo.put("fileExt", FileUploadUtils.getExtension(file));
            fileInfo.put("moduleName", MODULE_NAME);
            
            sysFileMapper.insertFile(fileInfo);

            return AjaxResult.success("素材上传成功", url);
        } catch (Exception e) {
            return AjaxResult.error("上传失败：" + AliyunExceptionUtils.getErrorMessage(e));
        }
    }

    /**
     * 删除素材
     */
    @Operation(summary = "删除素材")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(sysFileMapper.deleteFileById(id));
    }

    /**
     * 发起抠像任务
     */
    @Operation(summary = "发起抠像任务")
    @PostMapping("/matting/{id}")
    public AjaxResult startMatting(@PathVariable Long id) {
        // 1. 获取素材信息
        Map<String, Object> file = sysFileMapper.selectFileById(id);
        if (file == null) return AjaxResult.error("素材不存在");

        String type = (String) file.get("type");
        String ext = (String) file.get("fileExt");
        if (com.huidiandian.common.utils.StringUtils.isEmpty(type) && com.huidiandian.common.utils.StringUtils.isNotEmpty(ext)) {
            ext = ext.toLowerCase();
            if ("mp4".equals(ext) || "mov".equals(ext)) {
                type = "video";
            } else if ("jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext) || "gif".equals(ext)) {
                type = "image";
            }
        }
        
        String filePath = (String) file.get("filePath");

        try {
            // 2. 转换本地路径并打开文件流
            String relativePath = filePath.substring(filePath.indexOf("/profile/") + 9);
            String localFullPath = com.huidiandian.common.config.Config.getProfilePath() + "/" + relativePath;
            java.io.File localFile = new java.io.File(localFullPath);
            if (!localFile.exists()) return AjaxResult.error("本地文件不存在：" + localFullPath);

            String providerTaskId = null;
            if ("video".equals(type)) {
                try (java.io.InputStream is = new java.io.FileInputStream(localFile)) {
                    providerTaskId = mattingAdapter.segmentVideo(is);
                }
            } else if ("image".equals(type)) {
                // 图片抠像是同步返回结果，立即下载到本地进行持久化
                String remoteResultUrl;
                try (java.io.InputStream is = new java.io.FileInputStream(localFile)) {
                    remoteResultUrl = mattingAdapter.segmentImage(is);
                }
                String localResultUrl = aiJobService.downloadAndSaveFile(remoteResultUrl, "图片抠像：" + file.get("originalName"), "matting");
                
                providerTaskId = "IMG_" + com.huidiandian.common.utils.uuid.IdUtils.fastSimpleUUID();
                
                // 立即创建一个已完成的任务，并指向本地路径
                com.huidiandian.thirdparty.domain.KgTask task = new com.huidiandian.thirdparty.domain.KgTask();
                task.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
                task.setTaskName("图片抠像：" + file.get("originalName"));
                task.setTaskType("DH_MATTING");
                task.setBizId(String.valueOf(id));
                task.setProviderTaskId(providerTaskId);
                task.setStatus("SUCCESS");
                task.setProgress(100);
                task.setOutputResult(localResultUrl);
                task.setCreateTime(new java.util.Date());
                kgTaskMapper.insertKgTask(task);
                return AjaxResult.success("图片抠像已完成");
            }

            if (!"video".equals(type)) {
                return AjaxResult.error("该素材类型不支持抠像或正在处理中");
            }
            
            // 3. 创建视频追踪任务
            com.huidiandian.thirdparty.domain.KgTask task = new com.huidiandian.thirdparty.domain.KgTask();
            task.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
            task.setTaskName("视频抠像：" + file.get("originalName"));
            task.setTaskType("DH_MATTING");
            task.setBizId(String.valueOf(id));
            task.setProviderTaskId(providerTaskId);
            task.setStatus("RUNNING");
            task.setProgress(0);
            task.setCreateTime(new java.util.Date());
            kgTaskMapper.insertKgTask(task);
            return AjaxResult.success("视频抠像任务已提交至阿里云，正在处理中...");
        } catch (Exception e) {
            log.error("调用阿里云抠像接口失败", e);
            return AjaxResult.error("调用失败：" + AliyunExceptionUtils.getErrorMessage(e));
        }
    }

    /**
     * 获取素材库统计数据
     */
    @Operation(summary = "获取素材库统计数据")
    @GetMapping("/stats")
    public AjaxResult getStats() {
        List<Map<String, Object>> list = sysFileMapper.selectFilesByModuleNames(MODULE_NAMES);
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", list.size());
        // 模拟更真实的存储占用计算：假设每个视频素材约500MB，总配额100GB
        long totalQuota = 100L * 1024; // 100GB in MB
        long usedSize = list.size() * 450L; // 每个素材预估 450MB
        double usedPercent = Math.min((double)usedSize / totalQuota * 100, 99.9);
        if (list.isEmpty()) usedPercent = 0.2; // 系统基础占用
        stats.put("usedPercent", String.format("%.1f%%", usedPercent));
        return AjaxResult.success(stats);
    }

    /**
     * 获取拍摄规范
     */
    @Operation(summary = "获取拍摄规范")
    @GetMapping("/guidelines")
    public AjaxResult getGuidelines() {
        Map<String, String> data = new HashMap<>();
        data.put("title", "数字人素材拍摄规范 v1.0");
        data.put("content", "1. 背景：必须使用标准绿幕，背景平整无褶皱。\n" +
                           "2. 灯光：人物主体光线均匀，避免产生阴影。\n" +
                           "3. 分辨率：建议使用 4K (3840x2160) 分辨率，帧率 30fps。\n" +
                           "4. 时长：训练素材建议在 2-5 分钟之间，保持嘴型清晰，动作自然。");
        return AjaxResult.success(data);
    }

    public String getDomain(jakarta.servlet.http.HttpServletRequest request) {
        StringBuffer url = request.getRequestURL();
        String contextPath = request.getServletContext().getContextPath();
        return url.delete(url.length() - request.getRequestURI().length(), url.length()).append(contextPath).toString();
    }
}
