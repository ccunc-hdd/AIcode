package com.huidiandian.ai.service;

import java.util.List;

import com.huidiandian.ai.domain.dto.AiPageDTO;
import com.huidiandian.ai.domain.vo.AiSubsystemNode;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * AI 子系统 Service 接口
 *
 * @author antigravity
 * @date 2026-03-16
 */
public interface IAiSubsystemService {

    /**
     * 获取子系统/模块树
     *
     * @param sysCategoryTree 查询条件
     * @param parentId        父级ID (懒加载)
     * @param nodeType        节点类型 (懒加载)
     * @param isLoadPage      是否支持加载页面层级
     * @return 树形数据列表
     */
    List<AiSubsystemNode> selectSubsystemTree(SysCategoryTree sysCategoryTree, Long parentId, String nodeType, Boolean isLoadPage);

    /**
     * 批量创建页面
     *
     * @param pages 页面数据列表
     * @return 成功创建数量
     */
    int createPages(List<AiPageDTO> pages, Long nodeId, String type);

    /**
     * 批量更新/添加结构节点
     *
     * @param nodes 节点列表
     */
    void batchUpdateNodes(List<AiSubsystemNode> nodes);
}
