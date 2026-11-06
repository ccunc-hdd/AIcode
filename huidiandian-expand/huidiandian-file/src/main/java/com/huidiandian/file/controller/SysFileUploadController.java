package com.huidiandian.file.controller;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.service.ISysFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import com.huidiandian.common.core.domain.dto.FileProcessDTO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 通用文件上传控制器 (迁移自 LowCode)
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/system/file")
public class SysFileUploadController extends BaseController {

    @Autowired
    private ISysFileService sysFileService;


    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.fileProcessTopic:sys_file_process}")
    private String fileProcessTopic;


    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam(value = "folderId", required = false) Long folderId,
            @RequestParam(value = "moduleName", defaultValue = "default") String moduleName,
            MultipartFile file) {
        try {
            // 防御路径穿越漏洞，严格限制模块名仅包含字母数字和下划线
            if (!moduleName.matches("^[a-zA-Z0-9_\\\\-]+$")) {
                return AjaxResult.error("模块名称包含非法字符，禁止上传");
            }
            // 获取当前应用ID用于目录隔离（从数据源上下文获取）
            String appId = DynamicDataSourceContextHolder.getDataSourceType();

            // 设置上传的基础目录，按照模块划分，内部包含 appId 隔离
            String baseDir = Config.getUploadPath();
            if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
                baseDir += "/" + appId;
            }
            baseDir += "/" + moduleName;
            
            String fileName = FileUploadUtils.upload(baseDir, file);

            SysFileEntity sysFile = new SysFileEntity();
            // 使用雪花算法生成全局唯一 ID
            sysFile.setId(IdUtils.getSnowflakeId());
            sysFile.setOriginalName(file.getOriginalFilename());
            sysFile.setFilePath(fileName);
            sysFile.setFileSize(file.getSize());
            sysFile.setFileExt(StringUtils.substringAfterLast(fileName, "."));
            sysFile.setFolderId(folderId != null ? folderId : 0L);
            sysFile.setModuleName(moduleName);

            // 安全获取用户名和用户ID
            String username = "admin";
            Long userId = 1L;
            try {
                username = SecurityUtils.getUsername();
                userId = SecurityUtils.getUserId();
            } catch (Exception e) {
                logger.warn("Could not get user info for file upload: {}", e.getMessage());
            }
            sysFile.setCreateBy(username);
            sysFile.setUserId(userId);

            sysFileService.insertFile(sysFile);

            // 安全预览 URL
            String secureUrl = "/system/file/preview?id=" + sysFile.getId();

            Map<String, Object> data = new HashMap<>();
            data.put("id", sysFile.getId());
            data.put("url", secureUrl);
            data.put("value", sysFile.getId());
            data.put("fileName", fileName);
            data.put("newFileName", FileUtils.getName(fileName));
            data.put("originalFilename", file.getOriginalFilename());

            // 异步文件处理 (OCR、缩略图等)
            if (mqEnabled && rocketMQTemplate != null) {
                try {
                    FileProcessDTO dto = new FileProcessDTO();
                    dto.setDataSource(appId);
                    dto.setUrl(secureUrl);
                    dto.setFileName(fileName);
                    dto.setNewFileName(FileUtils.getName(fileName));
                    dto.setOriginalFilename(file.getOriginalFilename());
                    rocketMQTemplate.convertAndSend(fileProcessTopic, dto);
                } catch (Exception ex) {
                    logger.error("发送异步文件处理消息失败 (SysFileUploadController)", ex);
                }
            }

            return AjaxResult.success("操作成功", data);
        } catch (Exception e) {
            return AjaxResult.error(e.getMessage());
        }
    }

    @Anonymous
    @GetMapping("/preview")
    public void preview(Long id, HttpServletRequest request, HttpServletResponse response) {
        try {
            if (id == null) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            SysFileEntity file = sysFileService.selectById(id);
            if (file == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String resource = file.getFilePath();

            if (!FileUtils.checkAllowDownload(resource))
                return;

            String localPath = Config.getProfilePath();
            String downloadPath = localPath + StringUtils.substringAfter(resource,
                    com.huidiandian.common.constant.Constants.RESOURCE_PREFIX);
            FileUtils.writeBytes(downloadPath, request, response);
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Anonymous
    @GetMapping("/download")
    public void download(Long id, String fileName, HttpServletResponse response) {
        try {
            if (id == null) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            SysFileEntity file = sysFileService.selectById(id);
            if (file == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String resource = file.getFilePath();

            if (!FileUtils.checkAllowDownload(resource))
                return;

            String localPath = Config.getProfilePath();
            String downloadPath = localPath + StringUtils.substringAfter(resource,
                    com.huidiandian.common.constant.Constants.RESOURCE_PREFIX);
            if (StringUtils.isEmpty(fileName)) {
                fileName = file.getOriginalName() != null ? file.getOriginalName() : FileUtils.getName(downloadPath);
            }
            FileUtils.setAttachmentResponseHeader(response, fileName);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

}
