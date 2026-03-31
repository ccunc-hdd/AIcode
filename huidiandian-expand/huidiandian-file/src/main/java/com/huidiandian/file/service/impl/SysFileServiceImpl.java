package com.huidiandian.file.service.impl;

import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.mapper.SysFileMapper;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SysFileServiceImpl implements ISysFileService {
    @Autowired
    private SysFileMapper sysFileMapper;

    @Override
    public int insertFile(SysFileEntity sysFile) {
        sysFile.setId(IdUtils.getSnowflakeId());
        sysFile.setCreateTime(DateUtils.getNowDate());
        if (StringUtils.isEmpty(sysFile.getCreateBy())) {
            String username = "admin";
            try {
                username = SecurityUtils.getUsername();
            } catch (Exception e) {
                System.err.println(
                        "Warning: Could not get username for file creation, using admin. Error: " + e.getMessage());
            }
            sysFile.setCreateBy(username);
        }
        return sysFileMapper.insert(sysFile);
    }

    @Override
    public void unbindByRecord(Long modelId, String recordId) {
        SysFileEntity query = new SysFileEntity();
        query.setModelId(modelId);
        query.setRecordId(recordId);
        List<SysFileEntity> files = sysFileMapper.selectList(query);
        if (files != null && !files.isEmpty()) {
            List<Long> ids = files.stream().map(SysFileEntity::getId).collect(Collectors.toList());
            sysFileMapper.unbindRecordByIds(ids);
        }
    }

    @Override
    public void autoBindAttachments(Long modelId, String recordId, Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return;
        }

        // 1. 获取新提交数据中的所有可能是附件ID的数值 (前端通常传入逗号分隔的字符串、单一数值、对象或对象列表)
        List<Long> newFileIds = new ArrayList<>();
        for (Object value : data.values()) {
            if (value == null)
                continue;

            // 处理列表格式 (针对多文件上传组件)
            if (value instanceof List) {
                List<?> list = (List<?>) value;
                for (Object item : list) {
                    processSingleValue(item, newFileIds);
                }
            } else {
                processSingleValue(value, newFileIds);
            }
        }

        // 2. 获取数据库中目前绑定的旧ID
        SysFileEntity query = new SysFileEntity();
        query.setModelId(modelId);
        query.setRecordId(recordId);
        query.setStatus("1");
        List<SysFileEntity> oldFiles = sysFileMapper.selectList(query);
        List<Long> oldIds = oldFiles.stream().map(SysFileEntity::getId).collect(Collectors.toList());

        // 3. 计算差异并解绑不再有的附件
        List<Long> toUnbind = oldIds.stream()
                .filter(id -> !newFileIds.contains(id))
                .collect(Collectors.toList());

        if (!toUnbind.isEmpty()) {
            sysFileMapper.unbindRecordByIds(toUnbind);
        }

        // 4. 执行绑定 (包括新上传的和已有的)
        if (!newFileIds.isEmpty()) {
            sysFileMapper.bindRecord(recordId, newFileIds);
        }
    }

    /**
     * 辅助方法：解析单个值并提取其中的 ID
     */
    private void processSingleValue(Object value, List<Long> ids) {
        if (value == null)
            return;

        if (value instanceof Map) {
            Map<?, ?> valMap = (Map<?, ?>) value;
            Object idVal = valMap.get("id") != null ? valMap.get("id") : valMap.get("value");
            if (idVal != null)
                value = idVal;
        }

        String strValue = String.valueOf(value);
        if (StringUtils.isNotEmpty(strValue) && !"null".equals(strValue)) {
            String[] parts = strValue.split(",");
            for (String part : parts) {
                try {
                    Long id = Long.parseLong(part.trim());
                    ids.add(id);
                } catch (NumberFormatException e) {
                    // Not an ID, ignore
                }
            }
        }
    }

    @Override
    public void cleanExpiredFiles() {
        // 1. 查询超过24小时未绑定的临时文件 (status=0)
        List<SysFileEntity> expiredFiles = sysFileMapper.selectExpiredFiles();
        if (expiredFiles == null || expiredFiles.isEmpty()) {
            return;
        }

        List<String> pathsToDelete = new ArrayList<>();
        String localPath = Config.getProfilePath();

        for (SysFileEntity file : expiredFiles) {
            try {
                // 2. 转换资源路径为本地物理路径
                String resource = file.getFilePath();
                String physicalPath = localPath + StringUtils.substringAfter(resource, Constants.RESOURCE_PREFIX);

                // 3. 删除物理文件
                FileUtils.deleteFile(physicalPath);
                pathsToDelete.add(resource);
            } catch (Exception e) {
                // 记录错误继续处理下一个
                System.err.println("清理物理文件失败: " + file.getFilePath() + ", error: " + e.getMessage());
            }
        }

        // 4. 批量删除数据库记录
        if (!pathsToDelete.isEmpty()) {
            sysFileMapper.deleteByPaths(pathsToDelete);
        }
    }

    @Override
    public List<SysFileEntity> selectFilesByRecord(Long modelId, String recordId) {
        SysFileEntity query = new SysFileEntity();
        query.setModelId(modelId);
        query.setRecordId(recordId);
        return sysFileMapper.selectList(query);
    }

    @Override
    public SysFileEntity selectByPath(String filePath) {
        return sysFileMapper.selectByPath(filePath);
    }

    @Override
    public SysFileEntity selectById(Long id) {
        return sysFileMapper.selectById(id);
    }

    @Autowired
    private RedisCache redisCache;

    private static final String FILE_TICKET_KEY = "file_ticket:";

    @Override
    public String createTicket(Long fileId) {
        String ticket = IdUtils.fastSimpleUUID();
        // 获取当前登录人 Token
        String token = SecurityUtils.getLoginUser().getToken();
        // 绑定 fileId 和 token
        String value = fileId + ":" + token;
        // 存入 Redis，有效期 60 秒
        redisCache.setCacheObject(FILE_TICKET_KEY + ticket, value, 60, TimeUnit.SECONDS);
        return ticket;
    }

    @Override
    public Long getFileIdByTicket(String ticket) {
        if (StringUtils.isEmpty(ticket)) {
            return null;
        }
        String key = FILE_TICKET_KEY + ticket;
        String value = redisCache.getCacheObject(key);
        if (StringUtils.isNotEmpty(value)) {
            // 解析 fileId
            String fileIdStr = value.split(":")[0];
            Long fileId = Long.parseLong(fileIdStr);
            // 注意：此处不删除票据，因为同一个请求中 TokenService 也会用到它进行身份校验
            // 票据的删除将由 TokenService 在完成身份提取后或在业务逻辑最后处理
            return fileId;
        }
        return null;
    }
}
