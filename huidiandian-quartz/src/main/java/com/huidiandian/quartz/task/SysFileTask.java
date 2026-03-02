package com.huidiandian.quartz.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.file.service.ISysFileService;

/**
 * 文件定时清理任务
 */
@Component("sysFileTask")

public class SysFileTask {

    @Autowired
    private ISysFileService sysFileService;

    /**
     * 清理24小时前未绑定的临时文件
     * 建议执行频率：每天凌晨执行一次，或每小时执行一次
     */
    public void cleanUnbindFiles() {
        sysFileService.cleanExpiredFiles();
    }
}
