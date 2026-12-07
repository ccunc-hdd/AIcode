package com.huidiandian.ai.service;

import java.util.List;
import com.huidiandian.ai.domain.dto.AiPageDTO;
import com.huidiandian.ai.domain.vo.AiSubsystemNode;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * AI 子系统关联模型树 Service接口
 * 
 * @author huidiandian
 */
public interface IAiSubsystemService 
{
    /**
     * 查询关联模型的子系统/模块树
     */
    public List<AiSubsystemNode> selectSubsystemTree(SysCategoryTree sysCategoryTree, Long parentId, String nodeType, Boolean isLoadPage);

    /**
     * 根据 AI 数据结构批量创建工作门户页面
     */
    public int createPages(List<AiPageDTO> pages, Long nodeId, String type);

    /**
     * 批量修改结构数据名称/添加节点
     */
    public void batchUpdateNodes(List<AiSubsystemNode> nodes);
}
