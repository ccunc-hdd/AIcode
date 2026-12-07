package com.huidiandian.lowcode.service;

import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import java.util.List;
import java.util.Map;

/**
 * 低代码动态数据表服务层接口
 */
public interface ISysLcDataService {

    /**
     * 查询动态表数据列表 (带分页)
     *
     * @param tableName   表名
     * @param queryParams 过滤参数
     * @return 分页结果对象
     */
    TableDataInfo selectList(String tableName, Map<String, Object> queryParams);

    /**
     * 多表联合查询数据列表 (带分页)
     *
     * @param tableNames  多个表名逗号分隔
     * @param queryParams 过滤参数
     * @return 分页结果对象
     */
    TableDataInfo selectMultiList(String tableNames, Map<String, Object> queryParams);

    /**
     * 查询满足条件的记录总数
     *
     * @param tableName   表名
     * @param queryParams 过滤参数
     * @return 总条数
     */
    long selectCount(String tableName, Map<String, Object> queryParams);

    /**
     * 根据 ID 查询单条记录
     *
     * @param tableName 表名
     * @param id        主键 ID
     * @return 记录详情
     */
    Map<String, Object> selectById(String tableName, Long id);

    /**
     * 根据 params 条件获取单条详细信息
     *
     * @param tableName   表名
     * @param queryParams 过滤参数
     * @return 记录详情
     */
    Map<String, Object> selectOne(String tableName, Map<String, Object> queryParams);

    /**
     * 动态插入一条记录
     *
     * @param tableName 表名
     * @param data      插入的数据（键值对）
     * @return 产生的主键 ID
     */
    Long insertData(String tableName, Map<String, Object> data);

    /**
     * 动态更新一条记录
     *
     * @param tableName 表名
     * @param id        主键 ID
     * @param data      更新的数据（键值对）
     * @return 影响行数
     */
    int updateData(String tableName, Long id, Map<String, Object> data);

    /**
     * 逻辑批量删除记录
     *
     * @param tableName 表名
     * @param ids       ID 集合
     * @return 影响行数
     */
    int deleteDataByIds(String tableName, List<Long> ids);

    /**
     * 根据表名获取模型ID
     */
    Long getModelIdByTableName(String tableName);

    /**
     * 根据模型ID获取表名
     */
    String getTableName(Long modelId);

    /**
     * 更新业务数据的审核状态
     *
     * @param modelId 模型 ID
     * @param id      主键 ID
     * @param status  审核状态 (0: 未提交, 1: 审核中, 2: 已通过, 3: 已驳回)
     * @return 影响行数
     */
    int updateAuditStatus(Long modelId, Long id, String status);

    /**
     * 批量插入动态表记录
     *
     * @param tableName 表名
     * @param dataList  插入的数据列表（键值对）
     * @return 产生的主键 ID 集合
     */
    List<Long> insertDataBatch(String tableName, List<Map<String, Object>> dataList);

    /**
     * 批量更新动态表记录
     *
     * @param tableName 表名
     * @param dataList  更新的数据列表（每条数据需包含 id 键）
     * @return 影响行数
     */
    int updateDataBatch(String tableName, List<Map<String, Object>> dataList);

    /**
     * 导出动态数据到 Excel
     *
     * @param tableName   表名
     * @param queryParams 查询参数
     * @param response    响应对象
     */
    void exportData(String tableName, Map<String, Object> queryParams,
            jakarta.servlet.http.HttpServletResponse response);

    /**
     * 下载导入模板（仅表头，无数据行）
     *
     * @param tableName 表名
     * @param response  响应对象
     */
    void importTemplate(String tableName, jakarta.servlet.http.HttpServletResponse response);

    /**
     * 从 Excel 导入动态数据
     *
     * @param tableName 表名
     * @param file      导入的文件
     * @return 导入结果
     */
    AjaxResult importData(String tableName, org.springframework.web.multipart.MultipartFile file);

    /**
     * 查询关联主表的相关字段中间关系数据
     *
     * @param mainTable 主表名
     * @param mainId    主ID
     * @param fieldName 字段名称
     * @return 关系列表
     */
    List<com.huidiandian.lowcode.domain.SysLcDataRelation> selectRelations(String mainTable, Long mainId, String fieldName);

    /**
     * 批量查询关联主表多个相关字段的中间关系数据
     *
     * @param mainTable  主表名
     * @param mainId     主ID
     * @param fieldNames 字段名称列表
     * @return 按字段名分组的关系映射
     */
    Map<String, List<com.huidiandian.lowcode.domain.SysLcDataRelation>> selectRelationsBatch(String mainTable, Long mainId, List<String> fieldNames);

    /**
     * 绑定关联主表的相关字段关系数据
     *
     * @param mainTable   主表名
     * @param mainId      主ID
     * @param fieldName   字段名称
     * @param relateTable 关联子表名
     * @param relateIds   关联子表记录ID列表
     */
    void bindRelations(String mainTable, Long mainId, String fieldName, String relateTable, List<Long> relateIds);

    /**
     * 解绑关联主表的相关字段关系数据
     *
     * @param mainTable   主表名
     * @param mainId      主ID
     * @param fieldName   字段名称
     * @param relateTable 关联子表名
     * @param relateIds   关联子表记录ID列表
     */
    void unbindRelations(String mainTable, Long mainId, String fieldName, String relateTable, List<Long> relateIds);
}
