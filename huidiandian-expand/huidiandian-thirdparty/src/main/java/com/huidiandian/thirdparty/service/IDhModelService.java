package com.huidiandian.thirdparty.service;

import java.util.List;
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import java.util.Map;

/**
 * 数字人模型 Service 接口
 */
public interface IDhModelService 
{
    /**
     * 查询数字人模型列表
     */
    public List<DhModel> selectDhModelList(DhModel dhModel);

    /**
     * 查询数字人模型详细信息
     */
    public DhModel selectDhModelById(Long id);

    /**
     * 新增数字人模型
     */
    public int insertDhModel(DhModel dhModel);

    /**
     * 修改数字人模型
     */
    public int updateDhModel(DhModel dhModel);

    /**
     * 批量删除数字人模型
     */
    public int deleteDhModelByIds(Long[] ids);

    /**
     * 提交形象/声纹训练任务
     *
     * @param params 训练参数
     * @return 监控任务记录
     */
    public KgTask submitTrainJob(Map<String, Object> params);
}
