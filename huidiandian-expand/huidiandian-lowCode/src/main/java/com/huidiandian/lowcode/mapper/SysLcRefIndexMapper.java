package com.huidiandian.lowcode.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcRefIndex;

/**
 * 低代码引用索引 Mapper
 */
public interface SysLcRefIndexMapper {

    /**
     * 批量插入引用索引
     */
    int batchInsert(@Param("list") List<SysLcRefIndex> list);

    /**
     * 按被引用对象查询引用方列表
     */
    List<SysLcRefIndex> selectByObject(@Param("objectType") String objectType, @Param("objectKey") String objectKey);

    /**
     * 按引用方查询被引用对象列表（反查）
     */
    List<SysLcRefIndex> selectByRef(@Param("refType") String refType, @Param("refKey") String refKey);

    /**
     * 删除指定对象的所有索引
     */
    int deleteByObject(@Param("objectType") String objectType, @Param("objectKey") String objectKey);

    /**
     * 删除指定引用方的所有索引
     */
    int deleteByRef(@Param("refType") String refType, @Param("refKey") String refKey);

    /**
     * 清空全部索引
     */
    int deleteAll();

    /**
     * 统计索引数量
     */
    int countAll();

    // ==================== 扫描用原生查询 ====================

    /**
     * 查所有正常状态的菜单（id, menu_name, path）
     */
    List<Map<String, Object>> selectAllMenus();

    /**
     * 查角色菜单关联（含角色信息）
     */
    List<Map<String, Object>> selectRoleMenus();

    /**
     * 查智能体页面关联（含智能体信息）
     */
    List<Map<String, Object>> selectAgentPageRels();

    /**
     * 查模型字段列表（table_name + column_name）
     */
    List<Map<String, Object>> selectModelColumns();
}
