package com.huidiandian.thirdparty.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface ThirdpartySysFileMapper {

    @Select("SELECT id, original_name as originalName, file_path as filePath, file_ext as fileExt, record_id as recordId, module_name as moduleName FROM sys_file")
    List<Map<String, Object>> selectAllFiles();

    @Select("SELECT id, original_name as name, file_path as filePath, file_ext as fileExt, record_id as recordId, module_name as moduleName FROM sys_file WHERE id = #{id}")
    Map<String, Object> selectFileById(Long id);

    @Select("SELECT id, original_name as originalName, file_path as filePath, file_ext as fileExt, record_id as recordId, module_name as moduleName FROM sys_file WHERE record_id = #{courseId}")
    List<Map<String, Object>> selectFilesByCourseId(String courseId);

    @Select("<script>" +
            "SELECT id, original_name as name, file_path as filePath, file_ext as fileExt, record_id as recordId, module_name as moduleName, create_time as createTime " +
            "FROM sys_file " +
            "WHERE module_name IN " +
            "<foreach item='item' index='index' collection='moduleNames' open='(' separator=',' close=')'>" +
            "#{item}" +
            "</foreach>" +
            " ORDER BY create_time DESC" +
            "</script>")
    List<Map<String, Object>> selectFilesByModuleNames(@org.apache.ibatis.annotations.Param("moduleNames") List<String> moduleNames);

    @Select("SELECT id, original_name as name, file_path as filePath, file_ext as fileExt, record_id as recordId, module_name as moduleName, create_time as createTime FROM sys_file WHERE module_name = #{moduleName} ORDER BY create_time DESC")
    List<Map<String, Object>> selectFilesByModuleName(String moduleName);

    @org.apache.ibatis.annotations.Insert("INSERT INTO sys_file(id, original_name, file_path, file_ext, module_name, create_time) VALUES(#{id}, #{originalName}, #{filePath}, #{fileExt}, #{moduleName}, sysdate())")
    int insertFile(Map<String, Object> fileInfo);

    @org.apache.ibatis.annotations.Delete("DELETE FROM sys_file WHERE id = #{id}")
    int deleteFileById(Long id);
}
