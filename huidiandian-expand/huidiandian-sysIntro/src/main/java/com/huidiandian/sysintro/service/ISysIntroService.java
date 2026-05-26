package com.huidiandian.sysintro.service;

import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;

import java.util.List;

/**
 * 系统介绍服务接口
 * 
 * @author huidiandian
 */
public interface ISysIntroService {
    
    /**
     * 获取系统中所有模块列表（包含子系统名称和数据数量）
     * 
     * @return 模块信息列表
     */
    List<ModuleInfoVO> getModuleList();

    /**
     * 根据模块编号生成测试数据
     * 
     * @param dto 生成测试数据请求对象
     * @return 生成的数据条数
     */
    int generateTestData(GenerateTestDataDTO dto);

    /**
     * 根据模块ID清空该模块的所有测试数据
     * 
     * @param moduleId 模块ID
     * @return 删除的数据条数
     */
    int deleteTestDataByModuleId(Long moduleId);

    /**
     * 清空所有模块的测试数据
     * 
     * @return 删除的数据总条数
     */
    int deleteAllTestData();
}
