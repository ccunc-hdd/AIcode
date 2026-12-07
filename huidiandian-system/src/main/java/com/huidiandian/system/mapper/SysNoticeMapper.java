package com.huidiandian.system.mapper;

import java.util.List;
import com.huidiandian.system.domain.SysNotice;

/**
 * 通知公告表 数据层
 * 
 * @author huidiandian
 */
public interface SysNoticeMapper
{
    /**
     * 查询公告信息
     * 
     * @param id 公告ID
     * @return 公告信息
     */
    public SysNotice selectNoticeById(Long id);

    /**
     * 查询公告列表
     * 
     * @param notice 公告信息
     * @return 公告集合
     */
    public List<SysNotice> selectNoticeList(SysNotice notice);

    /**
     * 新增公告
     * 
     * @param notice 公告信息
     * @return 结果
     */
    public int insertNotice(SysNotice notice);

    /**
     * 修改公告
     * 
     * @param notice 公告信息
     * @return 结果
     */
    public int updateNotice(SysNotice notice);

    /**
     * 删除公告
     * 
     * @param id 公告ID
     * @return 结果
     */
    public int deleteNoticeById(Long id);

    /**
     * 批量删除公告信息
     * 
     * @param ids 需要删除的公告ID
     * @return 结果
     */
    public int deleteNoticeByIds(Long[] ids);
}
