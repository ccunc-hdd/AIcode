package com.huidiandian.thirdparty.mapper;

import com.huidiandian.thirdparty.domain.AtEditorClip;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AtEditorClipMapper {
    int insertAtEditorClip(AtEditorClip clip);
    int updateAtEditorClip(AtEditorClip clip);
    int deleteAtEditorClipById(Long id);
    int deleteAtEditorClipByProjectId(Long projectId);
    List<AtEditorClip> selectAtEditorClipList(AtEditorClip clip);
}
