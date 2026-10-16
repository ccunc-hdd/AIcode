package com.huidiandian.teach.mapper;

import java.util.List;

import com.huidiandian.teach.domain.KcfpRecord;
import org.apache.ibatis.annotations.Param;

/**
 * 考试记录Mapper接口
 *
 * @author huidiandian
 */
public interface KcfpRecordMapper {

    /**
     * 查询考试记录列表
     *
     * @param query 查询条件（考场/考生姓名/考试状态）
     * @return 考试记录列表
     */
    public List<KcfpRecord> selectKcfpList(KcfpRecord query);

    /**
     * 根据编号查询考试记录（未删除）
     *
     * @param id 考试记录编号
     * @return 考试记录
     */
    public KcfpRecord selectKcfpById(Long id);

    /**
     * 按考场与考生姓名查询考试记录（未删除）
     *
     * @param examRoomId   考场编号
     * @param examineeName 考生姓名
     * @return 考试记录
     */
    public KcfpRecord selectKcfpByRoomAndExaminee(@Param("examRoomId") Long examRoomId, @Param("examineeName") String examineeName);

    /**
     * 新增考试记录
     *
     * @param record 考试记录
     * @return 结果
     */
    public int insertKcfp(KcfpRecord record);

    /**
     * 修改考试记录
     *
     * @param record 考试记录
     * @return 结果
     */
    public int updateKcfp(KcfpRecord record);
}
