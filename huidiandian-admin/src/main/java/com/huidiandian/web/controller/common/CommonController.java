package com.huidiandian.web.controller.common;

import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.framework.config.ServerConfig;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import org.springframework.beans.factory.annotation.Value;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import com.huidiandian.common.core.domain.dto.FileProcessDTO;

/**
 * 通用请求处理
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/common")
public class CommonController {
    private static final Logger log = LoggerFactory.getLogger(CommonController.class);

    @Autowired
    private ServerConfig serverConfig;

    @Autowired
    private ISysFileService sysFileService;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.fileProcessTopic:sys_file_process}")
    private String fileProcessTopic;

    private static final String FILE_DELIMITER = ",";

    /**
     * 通用下载请求
     * 
     * @param fileName 文件名称
     * @param delete   是否删除
     */
    @GetMapping("/download")
    public void fileDownload(String fileName, Boolean delete, HttpServletResponse response,
            HttpServletRequest request) {
        try {
            if (!FileUtils.checkAllowDownload(fileName)) {
                throw new Exception(StringUtils.format("文件名称({})非法，不允许下载。 ", fileName));
            }
            String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);
            String filePath = Config.getDownloadPath() + fileName;

            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, realFileName);
            FileUtils.writeBytes(filePath, response.getOutputStream());
            if (delete) {
                FileUtils.deleteFile(filePath);
            }
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }

    /**
     * 通用上传请求（单个）
     */
    @PostMapping("/upload")
    public AjaxResult uploadFile(MultipartFile file) throws Exception {
        try {
            // 获取当前应用ID用于目录 isolation
            String appId = DynamicDataSourceContextHolder.getDataSourceType();
            // 上传文件路径
            String filePath = Config.getUploadPath();
            if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
                filePath += "/" + appId;
            }
            // 上传并返回新文件名称
            String fileName = FileUploadUtils.upload(filePath, file);
            String url = serverConfig.getUrl() + fileName;
            AjaxResult ajax = AjaxResult.success();
            ajax.put("url", url);
            ajax.put("fileName", fileName);
            ajax.put("newFileName", FileUtils.getName(fileName));
            ajax.put("originalFilename", file.getOriginalFilename());

            // 异步文件处理 (OCR、缩略图等)
            if (mqEnabled && rocketMQTemplate != null) {
                try {
                    FileProcessDTO dto = new FileProcessDTO();
                    dto.setDataSource(appId);
                    dto.setUrl(url);
                    dto.setFileName(fileName);
                    dto.setNewFileName(FileUtils.getName(fileName));
                    dto.setOriginalFilename(file.getOriginalFilename());
                    rocketMQTemplate.convertAndSend(fileProcessTopic, dto);
                } catch (Exception ex) {
                    log.error("发送异步文件处理消息失败", ex);
                }
            }

            return ajax;
        } catch (Exception e) {
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 通用上传请求（多个）
     */
    @PostMapping("/uploads")
    public AjaxResult uploadFiles(List<MultipartFile> files) throws Exception {
        try {
            // 获取当前应用ID用于目录 isolation
            String appId = DynamicDataSourceContextHolder.getDataSourceType();
            // 上传文件路径
            String filePath = Config.getUploadPath();
            if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
                filePath += "/" + appId;
            }
            List<String> urls = new ArrayList<String>();
            List<String> fileNames = new ArrayList<String>();
            List<String> newFileNames = new ArrayList<String>();
            List<String> originalFilenames = new ArrayList<String>();
            for (MultipartFile file : files) {
                // 上传并返回新文件名称
                String fileName = FileUploadUtils.upload(filePath, file);
                String url = serverConfig.getUrl() + fileName;
                urls.add(url);
                fileNames.add(fileName);
                newFileNames.add(FileUtils.getName(fileName));
                originalFilenames.add(file.getOriginalFilename());
            }
            AjaxResult ajax = AjaxResult.success();
            ajax.put("urls", StringUtils.join(urls, FILE_DELIMITER));
            ajax.put("fileNames", StringUtils.join(fileNames, FILE_DELIMITER));
            ajax.put("newFileNames", StringUtils.join(newFileNames, FILE_DELIMITER));
            ajax.put("originalFilenames", StringUtils.join(originalFilenames, FILE_DELIMITER));

            // 异步文件大批量处理 (OCR、缩略图等)
            if (mqEnabled && rocketMQTemplate != null) {
                for (int i = 0; i < urls.size(); i++) {
                    try {
                        FileProcessDTO dto = new FileProcessDTO();
                        dto.setDataSource(appId);
                        dto.setUrl(urls.get(i));
                        dto.setFileName(fileNames.get(i));
                        dto.setNewFileName(newFileNames.get(i));
                        dto.setOriginalFilename(originalFilenames.get(i));
                        rocketMQTemplate.convertAndSend(fileProcessTopic, dto);
                    } catch (Exception ex) {
                        log.error("发送批量异步文件处理消息失败, fileName: {}", fileNames.get(i), ex);
                    }
                }
            }

            return ajax;
        } catch (Exception e) {
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 本地资源通用下载
     */
    @GetMapping("/download/resource")
    public void resourceDownload(String resource, HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        try {
            if (!FileUtils.checkAllowDownload(resource)) {
                throw new Exception(StringUtils.format("资源文件({})非法，不允许下载。 ", resource));
            }
            // 本地资源路径
            String localPath = Config.getProfilePath();
            // 数据库资源地址
            String downloadPath = localPath + FileUtils.stripPrefix(resource);
            // 下载名称：优先使用 sys_file.original_name，取不到时回退到路径最后一段
            String downloadName = FileUtils.getName(downloadPath);
            SysFileEntity file = sysFileService.selectByPath(resource);
            if (file != null && StringUtils.isNotEmpty(file.getOriginalName())) {
                downloadName = file.getOriginalName();
            }
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, downloadName);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }
}
