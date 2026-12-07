package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgTask;

public interface KgTaskMapper 
{
    public KgTask selectKgTaskById(Long id);
    public List<KgTask> selectKgTaskList(KgTask kgTask);
    public int insertKgTask(KgTask kgTask);
    public int updateKgTask(KgTask kgTask);
    public int deleteKgTaskById(Long id);
    public int deleteKgTaskByIds(Long[] ids);
    public KgTask selectLatestTaskByBizId(@org.apache.ibatis.annotations.Param("bizId") String bizId, @org.apache.ibatis.annotations.Param("taskType") String taskType);
}
