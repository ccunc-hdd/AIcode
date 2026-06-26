package com.huidiandian.thirdparty.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.DhModelMapper;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IDhModelService;
import com.huidiandian.thirdparty.aliyun.AliyunDhAdapter;
import com.huidiandian.common.exception.ServiceException;

@Service
public class DhModelServiceImpl implements IDhModelService 
{
    @Autowired
    private DhModelMapper dhModelMapper;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    @Autowired
    private AliyunDhAdapter dhAdapter;

    @Override
    public List<DhModel> selectDhModelList(DhModel dhModel) {
        return dhModelMapper.selectDhModelList(dhModel);
    }

    @Override
    public DhModel selectDhModelById(Long id) {
        return dhModelMapper.selectDhModelById(id);
    }

    @Override
    @Transactional
    public int insertDhModel(DhModel dhModel) {
        dhModel.setId(IdUtils.getSnowflakeId());
        dhModel.setCreateTime(DateUtils.getNowDate());
        return dhModelMapper.insertDhModel(dhModel);
    }

    @Override
    @Transactional
    public int updateDhModel(DhModel dhModel) {
        dhModel.setUpdateTime(DateUtils.getNowDate());
        return dhModelMapper.updateDhModel(dhModel);
    }

    @Override
    @Transactional
    public int deleteDhModelByIds(Long[] ids) {
        for (Long id : ids) {
            DhModel model = dhModelMapper.selectDhModelById(id);
            if (model != null && Integer.valueOf(0).equals(model.getStatus())) {
                throw new ServiceException("数字资产【" + model.getModelName() + "】正在训练中，暂不支持删除");
            }
        }
        return dhModelMapper.deleteDhModelByIds(ids);
    }

    @Override
    @Transactional
    public KgTask submitTrainJob(Map<String, Object> params) {
        String type = params.get("type") != null ? params.get("type").toString() : "avatar";
        String name = params.get("name") != null ? params.get("name").toString() : "未命名资产";
        
        // 1. 调用厂商 API (调用阿里云训练接口)
        // 注意：这里由于 avatar20220130 SDK 的差异性，我们通过 Adapter 的统一方法调用
        String providerTaskId = dhAdapter.submitCustomTrainJob(type, name, params);

        // 2. 预创建本地模型资源占位
        DhModel newModel = new DhModel();
        newModel.setId(IdUtils.getSnowflakeId());
        newModel.setModelName(name);
        newModel.setModelType("voice".equals(type) ? 3 : 1); // 1:2D形象 2:3D形象 3:声纹
        newModel.setStatus(0); // 0:训练中 1:可用
        newModel.setProvider("Aliyun");
        newModel.setPreviewUrl((String) params.get("imageUrl"));
        newModel.setCreateTime(DateUtils.getNowDate());
        dhModelMapper.insertDhModel(newModel);

        // 3. 创建异步监控任务
        KgTask task = new KgTask();
        task.setId(IdUtils.getSnowflakeId());
        task.setTaskType("VOICE".equals(type.toUpperCase()) ? "DH_VOICE_TRAIN" : "DH_AVATAR_TRAIN");
        task.setTaskName("训练资产：" + name);
        task.setBizId(String.valueOf(newModel.getId()));
        task.setProviderTaskId(providerTaskId);
        task.setStatus("RUNNING");
        task.setCreateTime(DateUtils.getNowDate());
        kgTaskMapper.insertKgTask(task);

        return task;
    }
}
