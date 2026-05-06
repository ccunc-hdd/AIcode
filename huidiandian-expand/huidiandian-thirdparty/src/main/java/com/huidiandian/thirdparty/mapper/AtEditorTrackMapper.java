package com.huidiandian.thirdparty.mapper;

import com.huidiandian.thirdparty.domain.AtEditorTrack;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AtEditorTrackMapper {
    int insertAtEditorTrack(AtEditorTrack track);
    int updateAtEditorTrack(AtEditorTrack track);
    int deleteAtEditorTrackById(Long id);
    int deleteAtEditorTrackByProjectId(Long projectId);
    List<AtEditorTrack> selectAtEditorTrackList(AtEditorTrack track);
}
