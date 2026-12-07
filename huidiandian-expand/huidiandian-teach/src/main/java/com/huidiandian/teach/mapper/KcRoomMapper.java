package com.huidiandian.teach.mapper;

import com.huidiandian.teach.domain.KcRoom;

/**
 * 考场Mapper接口
 *
 * @author huidiandian
 */
public interface KcRoomMapper {

    /**
     * 根据编号查询考场（未删除）
     *
     * @param id 考场编号
     * @return 考场
     */
    public KcRoom selectKcRoomById(Long id);
}
