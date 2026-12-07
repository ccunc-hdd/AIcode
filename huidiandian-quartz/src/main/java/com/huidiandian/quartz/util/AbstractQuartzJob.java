package com.huidiandian.quartz.util;

import java.util.Date;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.constant.ScheduleConstants;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.ExceptionUtil;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.bean.BeanUtils;
import com.huidiandian.common.utils.spring.SpringUtils;
import com.huidiandian.quartz.domain.SysJob;
import com.huidiandian.quartz.domain.SysJobLog;
import com.huidiandian.quartz.service.ISysJobLogService;

/**
 * 抽象quartz调用
 *
 * @author huidiandian
 */
public abstract class AbstractQuartzJob implements Job
{
    private static final Logger log = LoggerFactory.getLogger(AbstractQuartzJob.class);

    /**
     * 线程本地变量
     */
    private static ThreadLocal<Date> threadLocal = new ThreadLocal<>();

    @Override
    public void execute(JobExecutionContext context)
    {
        SysJob sysJob = new SysJob();
        BeanUtils.copyBeanProp(sysJob, context.getMergedJobDataMap().get(ScheduleConstants.TASK_PROPERTIES));
        Exception ex = null;
        try
        {
            // 如果任务配置了 appKey，则在执行前切换到子应用库上下文
            if (StringUtils.isNotEmpty(sysJob.getAppKey()) && !"master".equals(sysJob.getAppKey()))
            {
                DynamicDataSourceContextHolder.setDataSourceType(sysJob.getAppKey());
            }

            before(context, sysJob);
            if (sysJob != null)
            {
                doExecute(context, sysJob);
            }
        }
        catch (Exception e)
        {
            log.error("任务执行异常  - ：", e);
            ex = e;
        }
        finally
        {
            // 业务执行结束后，务必先清理数据源上下文，确保其后的日志能写入主库(master)
            DynamicDataSourceContextHolder.clearDataSourceType();
            
            // 记录日志，由于上一步已清理上下文，保证日志记录操作在 master 数据源中进行
            after(context, sysJob, ex);
        }
    }

    /**
     * 执行前
     *
     * @param context 工作执行上下文对象
     * @param sysJob 系统计划任务
     */
    protected void before(JobExecutionContext context, SysJob sysJob)
    {
        threadLocal.set(new Date());
    }

    /**
     * 执行后
     *
     * @param context 工作执行上下文对象
     * @param sysJob 系统计划任务
     */
    protected void after(JobExecutionContext context, SysJob sysJob, Exception e)
    {
        Date startTime = threadLocal.get();
        threadLocal.remove();

        final SysJobLog sysJobLog = new SysJobLog();
        sysJobLog.setJobName(sysJob.getJobName());
        sysJobLog.setJobGroup(sysJob.getJobGroup());
        sysJobLog.setInvokeTarget(sysJob.getInvokeTarget());
        sysJobLog.setStartTime(startTime);
        sysJobLog.setStopTime(new Date());
        long runMs = sysJobLog.getStopTime().getTime() - sysJobLog.getStartTime().getTime();
        sysJobLog.setJobMessage(sysJobLog.getJobName() + " 总共耗时：" + runMs + "毫秒");
        if (e != null)
        {
            sysJobLog.setStatus(Constants.FAIL);
            String errorMsg = StringUtils.substring(ExceptionUtil.getExceptionMessage(e), 0, 2000);
            sysJobLog.setExceptionInfo(errorMsg);
        }
        else
        {
            sysJobLog.setStatus(Constants.SUCCESS);
        }

        // 写入数据库当中
        SpringUtils.getBean(ISysJobLogService.class).addJobLog(sysJobLog);
    }

    /**
     * 执行方法，由子类重载
     *
     * @param context 工作执行上下文对象
     * @param sysJob 系统计划任务
     * @throws Exception 执行过程中的异常
     */
    protected abstract void doExecute(JobExecutionContext context, SysJob sysJob) throws Exception;
}
