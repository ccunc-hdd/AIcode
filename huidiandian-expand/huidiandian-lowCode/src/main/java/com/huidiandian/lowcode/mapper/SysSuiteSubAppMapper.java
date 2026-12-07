package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysSuiteSubApp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 子应用套件关联安装表 Mapper 接口
 */
@Mapper
public interface SysSuiteSubAppMapper {

    SysSuiteSubApp selectById(Long id);

    SysSuiteSubApp selectBySubAppAndSuite(@Param("subAppId") String subAppId, @Param("suiteId") Long suiteId);

    List<SysSuiteSubApp> selectList(SysSuiteSubApp sysSuiteSubApp);

    /**
     * 查询所有子应用的安装记录（不过滤 subAppId、不分页），用于市场页一次性匹配安装状态
     */
    List<SysSuiteSubApp> selectAllInstallList();

    int insert(SysSuiteSubApp sysSuiteSubApp);

    int update(SysSuiteSubApp sysSuiteSubApp);

    int deleteById(Long id);
}
