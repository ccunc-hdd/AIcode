package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 低代码页面-物理表关联Mapper接口
 */
@Mapper
public interface SysLcPageTableMapper {

    /**
     * 获取关联详情
     * 
     * @param id 关联ID
     * @return 关联信息
     */
    SysLcPageTable selectById(Long id);

    /**
     * 根据页面ID获取关联列表
     * 
     * @param pageId 页面ID
     * @return 关联列表
     */
    List<SysLcPageTable> selectByPageId(Long pageId);

    /**
     * 获取关联列表
     * 
     * @param pageTable 关联查询条件
     * @return 关联列表
     */
    List<SysLcPageTable> selectList(SysLcPageTable pageTable);

    /**
     * 新增关联
     * 
     * @param pageTable 关联信息
     * @return 新增结果
     */
    int insert(SysLcPageTable pageTable);

    /**
     * 更新关联
     * 
     * @param pageTable 关联信息
     * @return 更新结果
     */
    int update(SysLcPageTable pageTable);

    /**
     * 删除关联
     * 
     * @param id 关联ID
     * @return 删除结果
     */
    int deleteById(Long id);

    /**
     * 批量删除关联
     * 
     * @param ids 关联ID列表
     * @return 删除结果
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 根据页面ID删除关联
     * 
     * @param pageId 页面ID
     * @return 删除结果
     */
    int deleteByPageId(Long pageId);
}
