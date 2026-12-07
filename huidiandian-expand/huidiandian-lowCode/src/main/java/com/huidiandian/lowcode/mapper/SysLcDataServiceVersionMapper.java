package com.huidiandian.lowcode.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcDataServiceVersion;

/**
 * 数据服务历史版本 Mapper
 */
public interface SysLcDataServiceVersionMapper {
    /**
     * 新增版本记录
     */
    int insertVersion(SysLcDataServiceVersion version);

    /**
     * 按服务编码查询全部版本（按创建时间倒序，可按创建时间范围过滤）
     */
    List<SysLcDataServiceVersion> selectVersionsByCode(@Param("serviceCode") String serviceCode,
            @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /**
     * 按编码与版本号查询单个版本
     */
    SysLcDataServiceVersion selectByCodeAndVersion(@Param("serviceCode") String serviceCode,
            @Param("versionNum") String versionNum);

    /**
     * 按主键查询版本
     */
    SysLcDataServiceVersion selectVersionById(@Param("id") Long id);

    /**
     * 查询某服务当前最大版本号（按末段数字排序）
     */
    String selectMaxVersionNum(@Param("serviceCode") String serviceCode);
}
