package com.huidiandian.thirdparty.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.thirdparty.mapper.KgNodeMapper;
import com.huidiandian.thirdparty.domain.KgNode;
import com.huidiandian.thirdparty.service.IKgNodeService;

@Service
public class KgNodeServiceImpl implements IKgNodeService 
{
    @Autowired
    private KgNodeMapper kgNodeMapper;

    @Override
    public KgNode selectKgNodeById(Long id) { return kgNodeMapper.selectKgNodeById(id); }

    @Override
    public List<KgNode> selectKgNodeList(KgNode kgNode) { return kgNodeMapper.selectKgNodeList(kgNode); }

    @Override
    public int insertKgNode(KgNode kgNode) {
        kgNode.setCreateTime(DateUtils.getNowDate());
        return kgNodeMapper.insertKgNode(kgNode);
    }

    @Override
    public int updateKgNode(KgNode kgNode) {
        kgNode.setUpdateTime(DateUtils.getNowDate());
        return kgNodeMapper.updateKgNode(kgNode);
    }

    @Override
    public int deleteKgNodeByIds(Long[] ids) { return kgNodeMapper.deleteKgNodeByIds(ids); }

    @Override
    public int deleteKgNodeById(Long id) { return kgNodeMapper.deleteKgNodeById(id); }
}
