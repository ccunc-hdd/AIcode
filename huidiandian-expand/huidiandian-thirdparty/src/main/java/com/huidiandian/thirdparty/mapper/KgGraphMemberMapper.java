package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.KgGraphMember;

/**
 * 知识图谱成员Mapper接口
 */
public interface KgGraphMemberMapper 
{
    public List<KgGraphMember> selectKgGraphMemberList(KgGraphMember kgGraphMember);
    public int insertKgGraphMember(KgGraphMember kgGraphMember);
    public int deleteKgGraphMemberById(Long id);
    public int deleteKgGraphMemberByGraphId(Long graphId);
}
