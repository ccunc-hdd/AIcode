package com.huidiandian.thirdparty.service;

import java.util.List;
import com.huidiandian.thirdparty.domain.DcProject;
import com.huidiandian.thirdparty.domain.KgTask;

/**
 * 创课工程 Service 接口
 * 
 * @author huidiandian
 */
public interface IDcProjectService 
{
    /**
     * 查询创课工程详情
     * 
     * @param id 工程ID
     * @return 工程信息
     */
    public DcProject selectDcProjectById(Long id);

    /**
     * 查询创课工程列表
     * 
     * @param dcProject 查询条件
     * @return 工程列表
     */
    public List<DcProject> selectDcProjectList(DcProject dcProject);

    /**
     * 新增创课工程
     * 
     * @param dcProject 工程信息
     * @return 结果
     */
    public int insertDcProject(DcProject dcProject);

    /**
     * 修改创课工程
     * 
     * @param dcProject 工程信息
     * @return 结果
     */
    public int updateDcProject(DcProject dcProject);

    /**
     * 删除创课工程
     * 
     * @param id 工程ID
     * @return 结果
     */
    public int deleteDcProjectById(Long id);

    /**
     * 批量删除创课工程
     * 
     * @param ids 工程ID集合
     * @return 结果
     */
    public int deleteDcProjectByIds(Long[] ids);

    /**
     * 提交视频渲染任务
     * 
     * @param projectId 工程ID
     * @return 异步任务记录
     */
    public KgTask submitRender(Long projectId);

    /**
     * AI智能生成分镜文案
     * 
     * @param projectId 工程ID
     * @param params 生成参数(如主题、时长、风格等)
     * @return 生成结果
     */
    public String aiGenerateScript(Long projectId, java.util.Map<String, Object> params);

    /**
     * 对录播资源发起解析与重制任务
     *
     * @param params 重制参数
     * @return 监控任务记录
     */
    public KgTask createRemixJob(java.util.Map<String, Object> params);
}
