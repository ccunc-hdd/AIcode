package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.DcProject;
import com.huidiandian.thirdparty.domain.DcScene;

/**
 * 创课工程Mapper接口
 */
public interface DcProjectMapper 
{
    public DcProject selectDcProjectById(Long id);
    public List<DcProject> selectDcProjectList(DcProject dcProject);
    public int insertDcProject(DcProject dcProject);
    public int updateDcProject(DcProject dcProject);
    public int deleteDcProjectById(Long id);
    public int deleteDcProjectByIds(Long[] ids);

    // 场景片段相关
    public List<DcScene> selectSceneListByProjectId(Long projectId);
    public int insertDcScene(DcScene dcScene);
    public int deleteSceneByProjectId(Long projectId);
}
