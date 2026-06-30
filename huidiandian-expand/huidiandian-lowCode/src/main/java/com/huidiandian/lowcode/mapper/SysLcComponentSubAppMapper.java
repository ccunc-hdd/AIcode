package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcComponentSubApp;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 子应用低代码组件启用关系 Mapper 接口
 * 
 * @author Antigravity
 */
public interface SysLcComponentSubAppMapper {

    /**
     * 查询子应用组件启用关系列表
     * 
     * @param query 查询参数
     * @return 启用关系列表
     */
    List<SysLcComponentSubApp> selectList(SysLcComponentSubApp query);

    /**
     * 根据子应用ID和组件编码查询关系记录
     * 
     * @param subAppId 子应用ID
     * @param componentCode 组件编码
     * @return 关系记录
     */
    SysLcComponentSubApp selectByAppAndCode(@Param("subAppId") String subAppId, @Param("componentCode") String componentCode);

    /**
     * 新增关系记录
     * 
     * @param entity 实体对象
     * @return 影响行数
     */
    int insert(SysLcComponentSubApp entity);

    /**
     * 删除关系记录
     * 
     * @param subAppId 子应用ID
     * @param componentCode 组件编码
     * @return 影响行数
     */
    int delete(@Param("subAppId") String subAppId, @Param("componentCode") String componentCode);
}
