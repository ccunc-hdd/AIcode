package com.huidiandian.lowcode.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;

/**
 * 游客端自定义注册配置 Mapper
 */
public interface SysVisitorRegisterConfigMapper {

    SysVisitorRegisterConfig selectById(Long id);

    SysVisitorRegisterConfig selectByPageCode(@Param("pageCode") String pageCode);

    List<SysVisitorRegisterConfig> selectList(SysVisitorRegisterConfig query);

    /** 已关联业务表且启用的配置（回写用） */
    List<SysVisitorRegisterConfig> selectActiveWithTable();

    /** 已开放且已生成页面的注册入口（门户展示用） */
    List<SysVisitorRegisterConfig> selectOpenPublicEntries();

    int insert(SysVisitorRegisterConfig config);

    int update(SysVisitorRegisterConfig config);

    int updatePageId(@Param("id") Long id, @Param("pageId") Long pageId);

    int deleteByIds(Long[] ids);

    int countByPageCode(@Param("pageCode") String pageCode, @Param("excludeId") Long excludeId);
}
