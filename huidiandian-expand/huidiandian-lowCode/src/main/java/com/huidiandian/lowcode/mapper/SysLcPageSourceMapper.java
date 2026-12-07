package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageSource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLcPageSourceMapper {
    SysLcPageSource selectById(Long id);

    /**
     * 按 ID 查询（不含 vue_source）
     */
    SysLcPageSource selectByIdLite(Long id);

    SysLcPageSource selectByPageCode(String pageCode);

    SysLcPageSource selectByPageCodeAndTerminal(@Param("pageCode") String pageCode, @Param("terminalType") String terminalType, @Param("modelId") Long modelId);

    List<SysLcPageSource> selectList(SysLcPageSource query);

    int insert(SysLcPageSource entity);

    int update(SysLcPageSource entity);

    int deleteById(Long id);

    int deleteByPageCode(String pageCode);

    int countByModelId(Long modelId);

    int countActiveByModelId(Long modelId);

    int updateStatusById(@Param("id") Long id, @Param("status") String status);

    int updateStatusByPageCode(@Param("pageCode") String pageCode, @Param("status") String status);

    /**
     * 标记/取消「子应用定制」，套件升级时按该标记跳过页面覆盖
     */
    int updateIsCustomized(@Param("id") Long id, @Param("isCustomized") String isCustomized);


    /**
     * CAS 写回 vue_source 与 binding_json，version 自增。
     *
     * @return 影响行数，0 表示乐观锁冲突
     */
    int casUpdateVueAndBinding(@Param("id") Long id,
            @Param("vueSource") String vueSource,
            @Param("bindingJson") String bindingJson,
            @Param("expectedVersion") Integer expectedVersion,
            @Param("updateBy") String updateBy);
}
