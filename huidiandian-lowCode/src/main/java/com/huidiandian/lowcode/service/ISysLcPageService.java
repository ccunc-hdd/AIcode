package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;

import java.util.List;

/**
 * 低代码页面管理服务接口
 */
public interface ISysLcPageService {

    /**
     * 获取页面详情
     * 
     * @param id 页面 ID
     * @return 页面信息
     */
    SysLcPage getPageById(Long id);

    /**
     * 根据页面代码获取页面详情
     * 
     * @param pageCode 页面代码
     * @return 页面信息
     */
    SysLcPage getPageByCode(String pageCode);

    /**
     * 根据页面路径获取详情
     *
     * @param pagePath 页面访问路由路径
     * @return 页面信息
     */
    SysLcPage getPageByPath(String pagePath);

    /**
     * 获取页面列表
     * 
     * @param page 页面查询条件
     * @return 页面列表
     */
    List<SysLcPage> getPageList(SysLcPage page);

    /**
     * 保存页面
     * 
     * @param page 页面信息
     * @return 保存结果
     */
    int savePage(SysLcPage page);

    /**
     * 更新页面
     * 
     * @param page 页面信息
     * @return 更新结果
     */
    int updatePage(SysLcPage page);

    /**
     * 删除页面
     * 
     * @param id 页面 ID
     * @return 删除结果
     */
    int deletePage(Long id);

    /**
     * 发布页面
     * 
     * @param id 页面 ID
     * @return 发布结果
     */
    boolean publishPage(Long id);

    /**
     * 获取页面-物理表关联列表
     * 
     * @param pageId 页面 ID
     * @return 关联列表
     */
    List<SysLcPageTable> getPageTableList(Long pageId);

    /**
     * 保存页面-物理表关联
     * 
     * @param pageTable 关联信息
     * @return 保存结果
     */
    int savePageTable(SysLcPageTable pageTable);

    /**
     * 更新页面-物理表关联
     * 
     * @param pageTable 关联信息
     * @return 更新结果
     */
    int updatePageTable(SysLcPageTable pageTable);

    /**
     * 删除页面-物理表关联
     * 
     * @param id 关联 ID
     * @return 删除结果
     */
    int deletePageTable(Long id);
}
