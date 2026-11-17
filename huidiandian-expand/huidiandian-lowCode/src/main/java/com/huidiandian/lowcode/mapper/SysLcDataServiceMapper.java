package com.huidiandian.lowcode.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceVersion;

/**
 * 数据服务Mapper接口
 */
public interface SysLcDataServiceMapper {
    /**
     * 查询数据服务
     *
     * @param id 数据服务主键
     * @return 数据服务
     */
    SysLcDataService selectSysLcDataServiceById(Long id);

    /**
     * 根据编码查询数据服务
     *
     * @param code 数据服务编码
     * @return 数据服务
     */
    SysLcDataService selectSysLcDataServiceByCode(String code);

    /**
     * 查询数据服务列表
     *
     * @param sysLcDataService 数据服务
     * @return 数据服务集合
     */
    List<SysLcDataService> selectSysLcDataServiceList(SysLcDataService sysLcDataService);

    /**
     * 新增数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    int insertSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 批量新增数据服务
     *
     * @param sysLcDataServiceList 数据服务列表
     * @return 结果
     */
    int batchInsertSysLcDataService(List<SysLcDataService> sysLcDataServiceList);

    /**
     * 修改数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    int updateSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 删除数据服务
     *
     * @param id 数据服务主键
     * @return 结果
     */
    int deleteSysLcDataServiceById(Long id);

    /**
     * 批量删除数据服务
     *
     * @param ids 需要删除的数据服务主键集合
     * @return 结果
     */
    int deleteSysLcDataServiceByIds(Long[] ids);

    /**
     * 查询数据服务（含已逻辑删除记录）
     *
     * @param id 数据服务主键
     * @return 数据服务
     */
    SysLcDataService selectAnyById(Long id);

    /**
     * 恢复逻辑删除的数据服务
     *
     * @param id         数据服务主键
     * @param updateBy   更新人
     * @param updateTime 更新时间
     * @return 结果
     */
    int restoreDeletedById(@Param("id") Long id, @Param("updateBy") String updateBy,
            @Param("updateTime") Date updateTime);

    /**
     * 物理删除指定页面下的数据服务（含已软删记录，避免 uk_code 冲突）
     */
    int physicalDeleteByPageIdAndType(@Param("pageId") Long pageId, @Param("type") String type);

    /**
     * 按编码物理删除数据服务（含已软删记录）
     */
    int physicalDeleteByCodes(@Param("codes") List<String> codes);

    /**
     * 用历史版本的定义覆盖当前服务（回滚用，允许写入 null）
     */
    int restoreDefinition(@Param("serviceCode") String serviceCode,
            @Param("target") SysLcDataServiceVersion target,
            @Param("version") String version,
            @Param("updateBy") String updateBy,
            @Param("updateTime") Date updateTime);
}
