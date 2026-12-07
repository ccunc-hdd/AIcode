package com.huidiandian.quartz.util;

import org.quartz.JobExecutionContext;
import com.huidiandian.quartz.domain.SysJob;

/**
 * 定时任务处理（允许并发执行）
 * 
 * @author huidiandian
 *
 */
public class QuartzJobExecution extends AbstractQuartzJob
{
    @Override
    protected void doExecute(JobExecutionContext context, SysJob sysJob) throws Exception
    {
        JobInvokeUtil.invokeMethod(sysJob);
    }
}
