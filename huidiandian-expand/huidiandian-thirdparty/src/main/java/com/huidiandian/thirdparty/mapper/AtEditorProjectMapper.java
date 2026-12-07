package com.huidiandian.thirdparty.mapper;

import com.huidiandian.thirdparty.domain.AtEditorProject;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AtEditorProjectMapper {
    int insertAtEditorProject(AtEditorProject project);
    int updateAtEditorProject(AtEditorProject project);
    int deleteAtEditorProjectById(Long id);
    AtEditorProject selectAtEditorProjectById(Long id);
    List<AtEditorProject> selectAtEditorProjectList(AtEditorProject project);
}
