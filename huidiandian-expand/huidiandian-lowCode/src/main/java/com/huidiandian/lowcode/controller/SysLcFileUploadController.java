package com.huidiandian.lowcode.controller;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.common.utils.file.FileTypeUtils;
import com.huidiandian.common.utils.file.MimeTypeUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.system.service.ISysConfigService;
import org.apache.commons.io.FilenameUtils;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.HashMap;
import java.util.Map;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 低代码专用附件上传接口
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/file")
public class SysLcFileUploadController extends BaseController {

    /** 文件格式黑名单参数键 */
    private static final String FILE_BLACKLIST_CONFIG_KEY = "sys.lowCode.fileBlacklist";

    /** 上传根路径参数键 */
    private static final String UPLOAD_ACTION_CONFIG_KEY = "sys.lowCode.uploadAction";

    @Autowired
    private ISysFileService sysFileService;

    @Autowired
    private ISysLcModelRoleService sysLcModelRoleService;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private ISysConfigService configService;

    @PostMapping(value = "/upload/{tableName}", produces = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult upload(@PathVariable("tableName") String tableName, MultipartFile file) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            return AjaxResult.error("模型不存在，表名: " + tableName);
        }
        // 危险文件格式黑名单校验（系统参数 sys.lowCode.fileBlacklist）
        String blacklist = configService.selectConfigByKey(FILE_BLACKLIST_CONFIG_KEY);
        if (StringUtils.isNotEmpty(blacklist)) {
            String ext = FilenameUtils.getExtension(file.getOriginalFilename());
            for (String blocked : blacklist.split(",")) {
                if (blocked.trim().equalsIgnoreCase(ext)) {
                    return AjaxResult.error("该文件格式已被系统禁止上传: ." + ext);
                }
            }
        }
        try {
            // 获取当前应用ID用于目录隔离（从数据源上下文获取）
            String appId = DynamicDataSourceContextHolder.getDataSourceType();

            // 设置上传的基础目录，按照 lowCode 模块划分，内部包含 appId 隔离和 modelId
            String baseDir = Config.getUploadPath();
            if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
                baseDir += "/" + appId;
            }
            baseDir += "/lowCode/" + modelId;

            String fileName = FileUploadUtils.upload(baseDir, file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION,
                    Long.MAX_VALUE);

            SysFileEntity sysFile = new SysFileEntity();
            // 使用雪花算法生成全局唯一 ID，解决自增 ID 在多租户环境下的冲突
            sysFile.setId(IdUtils.getSnowflakeId());
            sysFile.setOriginalName(file.getOriginalFilename());
            sysFile.setFilePath(fileName);
            sysFile.setFileSize(file.getSize());
            sysFile.setFileExt(StringUtils.substringAfterLast(fileName, "."));
            sysFile.setModelId(modelId);
            sysFile.setModuleName("lowCode");

            String username = "tourist";
            Long userId = -1L;
            try {
                username = SecurityUtils.getUsername();
                userId = SecurityUtils.getUserId();
            } catch (Exception e) {
                logger.warn("Could not get user info for file upload: {}", e.getMessage());
            }
            sysFile.setCreateBy(username);
            sysFile.setUserId(userId);

            sysFileService.insertFile(sysFile);

            String ext = sysFile.getFileExt();
            String type = FileTypeUtils.getPreviewType(ext);

            String secureUrl = "/lowCode/preview/viewer?id=" + sysFile.getId() + "&type=" + type;

            Map<String, Object> data = new HashMap<>();
            data.put("id", sysFile.getId());
            data.put("url", secureUrl);
            data.put("value", sysFile.getId()); // 返回 ID 作为 value，方便业务表绑定
            data.put("fileName", fileName);
            data.put("newFileName", FileUtils.getName(fileName));
            data.put("originalFilename", file.getOriginalFilename());

            return AjaxResult.success("上传成功", data);
        } catch (Exception e) {
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 上传配置（匿名可访问，供前端拉取黑名单与上传根路径）
     */
    @Anonymous
    @GetMapping("/config")
    public AjaxResult config() {
        Map<String, Object> data = new HashMap<>();
        String blacklist = configService.selectConfigByKey(FILE_BLACKLIST_CONFIG_KEY);
        String uploadAction = configService.selectConfigByKey(UPLOAD_ACTION_CONFIG_KEY);
        data.put("blacklist", StringUtils.isNotEmpty(blacklist) ? blacklist.split(",") : new String[0]);
        data.put("uploadAction", StringUtils.isEmpty(uploadAction) ? "" : uploadAction.trim());
        return AjaxResult.success(data);
    }

    @Anonymous
    @GetMapping("/preview")
    public void preview(Long id, HttpServletRequest request, HttpServletResponse response) {
        try {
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
            String downloadPath = localPath + StringUtils.substringAfter(resource, Constants.RESOURCE_PREFIX);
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
            String downloadPath = localPath + StringUtils.substringAfter(resource, Constants.RESOURCE_PREFIX);
            // 设置下载响应头
            if (StringUtils.isEmpty(fileName)) {
                fileName = StringUtils.isNotEmpty(file.getOriginalName())
                        ? file.getOriginalName() : FileUtils.getName(downloadPath);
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
        // 如果找不到记录认为不是系统管控文件，放行（或根据业务决定）；
        if (file == null) {
            return true;
        }
        // 获取文件绑定的模块ID
        Long modelId = file.getModelId();

        Long userId = SecurityUtils.getUserId();
        // 默认游客不能下载
        if ("download".equals(action) && userId.equals(-1L)) {
            return false;
        }

        // 1. 如果该文件没有绑定业务表模型 (modelId 为空 or 0)，校验是否为创建者本人
        if (modelId == null || modelId == 0L) {
            return userId.equals(file.getUserId());
        }

        // 2. 如果绑定了相关的业务表，需要通过自定义鉴权服务进行模块读取权限的验证
        return sysLcModelRoleService.hasModelPermission(modelId, action);
    }
}
