package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysSuite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 应用套件主表 Mapper 接口
 */
@Mapper
public interface SysSuiteMapper {

    SysSuite selectById(Long id);

    SysSuite selectByCode(String suiteCode);

    List<SysSuite> selectList(SysSuite sysSuite);

    List<SysSuite> selectMarketList(@Param("subAppId") String subAppId, @Param("suiteName") String suiteName, @Param("suiteCode") String suiteCode);

    int insert(SysSuite sysSuite);

    int update(SysSuite sysSuite);

    int deleteById(Long id);
}
