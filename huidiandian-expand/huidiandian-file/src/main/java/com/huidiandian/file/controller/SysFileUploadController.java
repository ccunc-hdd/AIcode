package com.huidiandian.file.controller;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.redis.RedisCache;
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

    @Autowired
    private RedisCache redisCache;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.fileProcessTopic:sys_file_process}")
    private String fileProcessTopic;

    /**
     * 获取文件访问票据
     */
    @Anonymous
    @GetMapping("/ticket/{id}")
    public AjaxResult getTicket(@PathVariable("id") Long id) {
        // 先校验当前用户是否有权访问该文件
        SysFileEntity file = sysFileService.selectById(id);
        if (file == null) {
            return AjaxResult.error("文件不存在");
        }
        if (!checkFilePermission(file, "preview")) {
            return AjaxResult.error("无权访问该文件");
        }
        // 生成票据
        String ticket = sysFileService.createTicket(id);
        return AjaxResult.success("获取成功", ticket);
    }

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
    public void preview(Long id, String ticket, HttpServletResponse response) {
        try {
            // 如果传了票据，通过票据获取文件ID
            if (StringUtils.isNotEmpty(ticket)) {
                id = sysFileService.getFileIdByTicket(ticket);
                // 校验通过后，由于 TokenService 已经提取过身份，可以在此处或最后销毁票据实现一次性访问
                if (id != null) {
                    redisCache.deleteObject("file_ticket:" + ticket);
                }
            }

            if (id == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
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

            // 权限校验
            if (!checkFilePermission(file, "preview")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            String localPath = Config.getProfilePath();
            String downloadPath = localPath + StringUtils.substringAfter(resource,
                    com.huidiandian.common.constant.Constants.RESOURCE_PREFIX);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Anonymous
    @GetMapping("/download")
    public void download(Long id, String fileName, String ticket, HttpServletResponse response) {
        try {
            // 如果传了票据，通过票据获取文件ID
            if (StringUtils.isNotEmpty(ticket)) {
                id = sysFileService.getFileIdByTicket(ticket);
                if (id != null) {
                    redisCache.deleteObject("file_ticket:" + ticket);
                }
            }

            if (id == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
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

            // 权限校验
            if (!checkFilePermission(file, "download")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            String localPath = Config.getProfilePath();
            String downloadPath = localPath + StringUtils.substringAfter(resource,
                    com.huidiandian.common.constant.Constants.RESOURCE_PREFIX);
            // 设置下载响应头
            if (StringUtils.isEmpty(fileName)) {
                fileName = FileUtils.getName(downloadPath);
            }
            FileUtils.setAttachmentResponseHeader(response, fileName);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 校验文件访问权限
     * 
     * @param file   文件实体
     * @param action 操作权限标识
     * @return 结果
     */
    private boolean checkFilePermission(SysFileEntity file, String action) {
        // 如果是超级管理员或数据管理员，直接放行
        if (SecurityUtils.isDataAdmin()) {
            return true;
        }

        Long userId = SecurityUtils.getUserId();
        // 默认游客不能下载
        if ("download".equals(action) && userId.equals(-1L)) {
            return false;
        }

        // 如果找不到记录认为不是系统管控文件，放行（或根据业务决定）；如果找到了则匹配当前用户ID
        return file == null || userId.equals(file.getUserId());
    }
}
