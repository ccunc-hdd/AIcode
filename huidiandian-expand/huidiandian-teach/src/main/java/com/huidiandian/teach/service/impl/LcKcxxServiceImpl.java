package com.huidiandian.teach.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.teach.domain.LcKcxx;
import com.huidiandian.teach.mapper.LcKcxxMapper;
import com.huidiandian.teach.service.ILcKcxxService;

/**
 * 课程信息Service业务层处理
 *
 * @author huidiandian
 */
@Service
public class LcKcxxServiceImpl implements ILcKcxxService {

    @Autowired
    private LcKcxxMapper lcKcxxMapper;

    /**
     * 查询课程信息
     *
     * @param id 课程信息主键
     * @return 课程信息
     */
    @Override
    public LcKcxx selectLcKcxxById(Long id) {
        return lcKcxxMapper.selectLcKcxxById(id);
    }

    /**
     * 查询课程信息列表
     *
     * @param lcKcxx 课程信息
     * @return 课程信息
     */
    @Override
    public List<LcKcxx> selectLcKcxxList(LcKcxx lcKcxx) {
        return lcKcxxMapper.selectLcKcxxList(lcKcxx);
    }

    /**
     * 新增课程信息
     *
     * @param lcKcxx 课程信息
     * @return 结果
     */
    @Override
    public int insertLcKcxx(LcKcxx lcKcxx) {
        return lcKcxxMapper.insertLcKcxx(lcKcxx);
    }

    /**
     * 修改课程信息
     *
     * @param lcKcxx 课程信息
     * @return 结果
     */
    @Override
    public int updateLcKcxx(LcKcxx lcKcxx) {
        return lcKcxxMapper.updateLcKcxx(lcKcxx);
    }

    /**
     * 批量删除课程信息
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    @Override
    public int deleteLcKcxxByIds(Long[] ids) {
        return lcKcxxMapper.deleteLcKcxxByIds(ids);
    }

    /**
     * 删除课程信息信息
     *
     * @param id 课程信息主键
     * @return 结果
     */
    @Override
    public int deleteLcKcxxById(Long id) {
        return lcKcxxMapper.deleteLcKcxxById(id);
    }
}
