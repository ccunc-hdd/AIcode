package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgNode;

public interface KgNodeMapper 
{
    public KgNode selectKgNodeById(Long id);
    public List<KgNode> selectKgNodeList(KgNode kgNode);
    public int insertKgNode(KgNode kgNode);
    public int updateKgNode(KgNode kgNode);
    public int deleteKgNodeById(Long id);
    public int deleteKgNodeByIds(Long[] ids);
}
