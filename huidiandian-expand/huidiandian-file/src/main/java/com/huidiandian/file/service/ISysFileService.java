package com.huidiandian.file.service;

import com.huidiandian.file.domain.SysFileEntity;
import java.util.List;
import java.util.Map;

public interface ISysFileService {
    public int insertFile(SysFileEntity sysFile);

    public void unbindByRecord(Long modelId, String recordId);

    public void autoBindAttachments(Long modelId, String recordId, Map<String, Object> data);

    public void cleanExpiredFiles();

    public List<SysFileEntity> selectFilesByRecord(Long modelId, String recordId);

    public SysFileEntity selectByPath(String filePath);

    public SysFileEntity selectById(Long id);

    public String createTicket(Long fileId);

    public Long getFileIdByTicket(String ticket);
}
