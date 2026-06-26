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

    int insert(SysSuiteSubApp sysSuiteSubApp);

    int update(SysSuiteSubApp sysSuiteSubApp);

    int deleteById(Long id);
}
