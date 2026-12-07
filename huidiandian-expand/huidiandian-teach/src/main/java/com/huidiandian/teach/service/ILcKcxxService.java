package com.huidiandian.teach.service;

import java.util.List;

import com.huidiandian.teach.domain.LcKcxx;

/**
 * 课程信息Service接口
 *
 * @author huidiandian
 */
public interface ILcKcxxService {

    /**
     * 查询课程信息
     *
     * @param id 课程信息主键
     * @return 课程信息
     */
    LcKcxx selectLcKcxxById(Long id);

    /**
     * 查询课程信息列表
     *
     * @param lcKcxx 课程信息
     * @return 课程信息集合
     */
    List<LcKcxx> selectLcKcxxList(LcKcxx lcKcxx);

    /**
     * 新增课程信息
     *
     * @param lcKcxx 课程信息
     * @return 结果
     */
    int insertLcKcxx(LcKcxx lcKcxx);

    /**
     * 修改课程信息
     *
     * @param lcKcxx 课程信息
     * @return 结果
     */
    int updateLcKcxx(LcKcxx lcKcxx);

    /**
     * 批量删除课程信息
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    int deleteLcKcxxByIds(Long[] ids);

    /**
     * 删除课程信息信息
     *
     * @param id 课程信息主键
     * @return 结果
     */
    int deleteLcKcxxById(Long id);
}
