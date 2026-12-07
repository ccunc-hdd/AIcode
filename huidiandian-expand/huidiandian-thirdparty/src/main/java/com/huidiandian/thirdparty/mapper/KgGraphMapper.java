package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgGraph;

/**
 * 知识图谱主Mapper接口
 */
public interface KgGraphMapper 
{
    public KgGraph selectKgGraphById(Long id);
    public List<KgGraph> selectKgGraphList(KgGraph kgGraph);
    public int insertKgGraph(KgGraph kgGraph);
    public int updateKgGraph(KgGraph kgGraph);
    public int deleteKgGraphById(Long id);
    public int deleteKgGraphByIds(Long[] ids);
}
