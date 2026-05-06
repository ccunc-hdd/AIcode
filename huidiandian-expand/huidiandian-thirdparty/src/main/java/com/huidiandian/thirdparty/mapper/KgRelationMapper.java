package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgRelation;

public interface KgRelationMapper 
{
    public KgRelation selectKgRelationById(Long id);
    public List<KgRelation> selectKgRelationList(KgRelation kgRelation);
    public int insertKgRelation(KgRelation kgRelation);
    public int updateKgRelation(KgRelation kgRelation);
    public int deleteKgRelationById(Long id);
    public int deleteKgRelationByIds(Long[] ids);
}
