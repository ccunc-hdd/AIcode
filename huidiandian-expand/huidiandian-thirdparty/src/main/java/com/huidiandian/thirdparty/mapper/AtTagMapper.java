package com.huidiandian.thirdparty.mapper;

import com.huidiandian.thirdparty.domain.AtTag;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AtTagMapper {
    int insertAtTag(AtTag tag);
    int deleteAtTagById(Long id);
    List<AtTag> selectAtTagList(AtTag tag);
}
