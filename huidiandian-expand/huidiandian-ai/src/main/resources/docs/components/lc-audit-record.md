### LcAuditRecord (审批历史时间轴组件)
- **作用**：根据流程实例 ID (instanceId)，自动以时间轴样式渲染所有的工作流审核批注历史。
- **属性**：
  - `:instance-id` (String, 必填): 流程实例 ID，通常为业务主表记录的 `instanceId`。
