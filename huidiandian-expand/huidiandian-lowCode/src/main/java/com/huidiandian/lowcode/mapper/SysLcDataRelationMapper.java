package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcDataRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 低代码数据关系中间表 Mapper 接口
 * 
 * @author antigravity
 */
@Mapper
public interface SysLcDataRelationMapper {



    /**
     * 批量插入关联关系
     * 
     * @param relations 关系列表
     * @return 影响行数
     */
    int insertBatch(@Param("relations") List<SysLcDataRelation> relations);

    /**
     * 删除指定记录特定关联字段的旧关系
     * 
     * @param mainTable 主表名
     * @param mainId 主表记录ID
     * @param fieldName 主表关联字段名
     * @return 影响行数
     */
    int deleteRelations(@Param("mainTable") String mainTable, 
                        @Param("mainId") Long mainId, 
                        @Param("fieldName") String fieldName);

    /**
     * 删除单条关联数据关系
     * 
     * @param mainTable 主表名
     * @param mainId 主表记录ID
     * @param fieldName 主表关联字段名
     * @param relateTable 关联目标子表名
     * @param relateId 关联目标记录ID
     * @return 影响行数
     */
    int deleteSingleRelation(@Param("mainTable") String mainTable, 
                             @Param("mainId") Long mainId, 
                             @Param("fieldName") String fieldName,
                             @Param("relateTable") String relateTable,
                             @Param("relateId") Long relateId);

    /**
     * 级联删除：根据主表ID列表批量删除所有关联关系
     * 
     * @param mainTable 主表名
     * @param mainIds 主表记录ID列表
     * @return 影响行数
     */
    int deleteRelationsByMainIds(@Param("mainTable") String mainTable, 
                                 @Param("mainIds") List<Long> mainIds);

    /**
     * 查询单条记录特定关联字段的关系列表
     * 
     * @param mainTable 主表名
     * @param mainId 主表记录ID
     * @param fieldName 主表关联字段名
     * @return 关联关系列表
     */
    List<SysLcDataRelation> selectRelations(@Param("mainTable") String mainTable, 
                                            @Param("mainId") Long mainId, 
                                            @Param("fieldName") String fieldName);

    /**
     * 批量查询多条记录特定关联字段的关系列表（防止分页查询列表时的 N+1 问题）
     * 
     * @param mainTable 主表名
     * @param mainIds 主表记录ID列表
     * @param fieldName 主表关联字段名
     * @return 关联关系列表
     */
    List<SysLcDataRelation> selectRelationsByMainIds(@Param("mainTable") String mainTable, 
                                                     @Param("mainIds") List<Long> mainIds, 
                                                     @Param("fieldName") String fieldName);

    /**
     * 批量查询单条记录多个关联字段的关系列表
     * 
     * @param mainTable 主表名
     * @param mainId 主表记录ID
     * @param fieldNames 主表关联字段名列表
     * @return 关联关系列表
     */
    List<SysLcDataRelation> selectRelationsByFieldNames(@Param("mainTable") String mainTable, 
                                                        @Param("mainId") Long mainId, 
                                                        @Param("fieldNames") List<String> fieldNames);
}
