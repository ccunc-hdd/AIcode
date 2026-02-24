package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.mapper.SysLcPageTableMapper;
import com.huidiandian.lowcode.service.ISysLcPageService;
import com.huidiandian.lowcode.service.ITableManagerService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 低代码页面管理服务实现类
 */
@Service
public class SysLcPageServiceImpl implements ISysLcPageService {

    @Resource
    private ITableManagerService tableManagerService;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private SysLcPageTableMapper sysLcPageTableMapper;

    @Override
    public SysLcPage getPageById(Long id) {
        return sysLcPageMapper.selectById(id);
    }

    @Override
    public SysLcPage getPageByCode(String pageCode) {
        return sysLcPageMapper.selectByPageCode(pageCode);
    }

    @Override
    public SysLcPage getPageByPath(String pagePath) {
        return sysLcPageMapper.selectByPagePath(pagePath);
    }

    @Override
    public List<SysLcPage> getPageList(SysLcPage page) {
        return sysLcPageMapper.selectList(page);
    }

    @Override
    public int savePage(SysLcPage page) {
        page.setCreateTime(new Date());
        page.setUpdateTime(new Date());
        return sysLcPageMapper.insert(page);
    }

    @Override
    public int updatePage(SysLcPage page) {
        page.setUpdateTime(new Date());
        return sysLcPageMapper.update(page);
    }

    @Override
    public int deletePage(Long id) {
        // 删除页面-物理表关联
        sysLcPageTableMapper.deleteByPageId(id);
        // 删除页面
        return sysLcPageMapper.deleteById(id);
    }

    @Override
    public boolean publishPage(Long id) {
        // 获取页面信息
        SysLcPage page = getPageById(id);
        if (page == null) {
            return false;
        }

        // 更新页面状态为已发布
        page.setStatus(1);
        page.setUpdateTime(new Date());
        updatePage(page);

        // 执行 DDL 同步
        boolean syncResult = tableManagerService.syncPageTables(id);
        if (!syncResult) {
            return false;
        }

        return true;
    }

    @Override
    public List<SysLcPageTable> getPageTableList(Long pageId) {
        return sysLcPageTableMapper.selectByPageId(pageId);
    }

    @Override
    public int savePageTable(SysLcPageTable pageTable) {
        pageTable.setCreateTime(new Date());
        pageTable.setUpdateTime(new Date());
        return sysLcPageTableMapper.insert(pageTable);
    }

    @Override
    public int updatePageTable(SysLcPageTable pageTable) {
        pageTable.setUpdateTime(new Date());
        return sysLcPageTableMapper.update(pageTable);
    }

    @Override
    public int deletePageTable(Long id) {
        return sysLcPageTableMapper.deleteById(id);
    }
}
