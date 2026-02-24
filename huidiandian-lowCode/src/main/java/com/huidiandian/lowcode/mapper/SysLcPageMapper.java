package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 低代码页面Mapper接口
 */
@Mapper
public interface SysLcPageMapper {

    /**
     * 获取页面详情
     * 
     * @param id 页面ID
     * @return 页面信息
     */
    SysLcPage selectById(Long id);

    /**
     * 根据页面代码获取页面详情
     * 
     * @param pageCode 页面代码
     * @return 页面信息
     */
    SysLcPage selectByPageCode(String pageCode);

    /**
     * 根据页面路径获取详情
     *
     * @param pagePath 页面路径
     * @return 页面信息
     */
    SysLcPage selectByPagePath(String pagePath);

    /**
     * 获取页面列表
     * 
     * @param page 页面查询条件
     * @return 页面列表
     */
    List<SysLcPage> selectList(SysLcPage page);

    /**
     * 新增页面
     * 
     * @param page 页面信息
     * @return 新增结果
     */
    int insert(SysLcPage page);

    /**
     * 更新页面
     * 
     * @param page 页面信息
     * @return 更新结果
     */
    int update(SysLcPage page);

    /**
     * 删除页面
     * 
     * @param id 页面ID
     * @return 删除结果
     */
    int deleteById(Long id);

    /**
     * 批量删除页面
     * 
     * @param ids 页面ID列表
     * @return 删除结果
     */
    int deleteByIds(@Param("ids") List<Long> ids);
}
