# ptglygzt_1912_0 组件抽离分析文档

> 平台管理员工作台 - 企业培训管理平台企业管理子系统
> 生成时间: 2026-08-11

---

## 一、组件总览

| 序号 | 组件名称 | 功能说明 | 复用场景 | 优先级 |
|------|----------|----------|----------|--------|
| 1 | `WorkbenchSidebar` | 工作台左侧导航区（阶段页签+待办消息） | 所有工作台类页面 | 高 |
| 2 | `CardList` | 通用卡片列表容器（含搜索、工具栏、分页） | 所有卡片展示类页面 | 高 |
| 3 | `AuditCard` | 审核类数据卡片（含进度条、审核操作按钮） | 审核流程类页面 | 中 |
| 4 | `StatCard` | 统计指标卡片 | 仪表板/统计页面 | 高 |
| 5 | `ProgressSteps` | 流程进度条组件 | 所有流程追踪场景 | 中 |
| 6 | `MessagePanel` | 消息提醒面板（待办通知+消息列表） | 所有需要消息提醒的页面 | 中 |

---

## 二、组件详细设计

### 2.1 WorkbenchSidebar（工作台侧边栏）

**功能说明**：封装工作台类页面的左侧导航结构，包含业务流程阶段页签切换和待办消息提醒两个区域。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `stages` | `StageItem[]` | `[]` | 阶段页签列表 |
| `pendingCount` | `number` | `0` | 待办通知数量 |
| `notifications` | `NotificationItem[]` | `[]` | 消息提醒列表 |
| `activeStage` | `string` | `''` | 当前激活的阶段 |
| `title` | `string` | `'工作台'` | 侧边栏标题 |

**Events**：
| 事件名 | 参数 | 说明 |
|--------|------|------|
| `stage-change` | `stageKey: string` | 阶段页签切换 |
| `notification-click` | `notification: NotificationItem` | 消息点击 |

**层级关系**：
```
WorkbenchSidebar
├── SidebarHeader（Logo + 标题）
├── StageTabs（阶段页签列表）
└── MessagePanel（待办+消息）
```

---

### 2.2 CardList（通用卡片列表）

**功能说明**：封装通用的卡片列表展示模式，包含顶部搜索栏、工具栏按钮、卡片列表和底部分页。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `data` | `any[]` | `[]` | 卡片数据 |
| `loading` | `boolean` | `false` | 加载状态 |
| `total` | `number` | `0` | 总条数 |
| `pageSize` | `number` | `10` | 每页条数 |
| `columns` | `number` | `3` | 每行列数（响应式） |
| `selectable` | `boolean` | `false` | 是否支持多选 |
| `searchFields` | `SearchField[]` | `[]` | 搜索字段配置 |
| `toolbarActions` | `ActionItem[]` | `[]` | 工具栏按钮配置 |

**Slots**：
| 插槽名 | 说明 |
|--------|------|
| `card` | 自定义卡片内容（作用域: item） |
| `toolbar-extra` | 工具栏额外按钮 |
| `empty` | 自定义空状态 |

**Events**：
| 事件名 | 参数 | 说明 |
|--------|------|------|
| `page-change` | `pageNum: number` | 分页切换 |
| `search` | `searchParams: object` | 搜索触发 |
| `selection-change` | `selectedIds: number[]` | 选择变化 |

---

### 2.3 AuditCard（审核卡片）

**功能说明**：专用于审核场景的数据卡片，内置进度条展示审核流程节点，提供审核通过/驳回操作按钮。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `data` | `AuditItem` | — | 审核数据 |
| `progressSteps` | `StepItem[]` | `[]` | 进度节点配置 |
| `currentStep` | `number` | `0` | 当前节点索引 |
| `showApprove` | `boolean` | `true` | 是否显示审核按钮 |
| `showAttachments` | `boolean` | `true` | 是否显示附件角标 |

**Events**：
| 事件名 | 参数 | 说明 |
|--------|------|------|
| `approve` | `id: number` | 审核通过 |
| `reject` | `id: number` | 审核驳回 |
| `detail` | `data: AuditItem` | 查看详情 |
| `attachments` | `data: AuditItem` | 查看附件 |

---

### 2.4 StatCard（统计指标卡片）

**功能说明**：展示单个统计指标的卡片组件，包含图标、数值和标签。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `icon` | `string` | — | Element Plus 图标名 |
| `value` | `number/string` | `0` | 指标数值 |
| `label` | `string` | `''` | 指标标签 |
| `color` | `string` | `'#667eea'` | 图标背景色 |
| `clickable` | `boolean` | `false` | 是否可点击 |

**Events**：
| 事件名 | 参数 | 说明 |
|--------|------|------|
| `click` | — | 卡片点击 |

---

### 2.5 ProgressSteps（流程进度条）

**功能说明**：通用的流程进度展示组件，可视化展示多个节点的完成状态。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `steps` | `StepItem[]` | `[]` | 节点列表（label, done） |
| `size` | `'small' \| 'default'` | `'default'` | 尺寸 |

---

### 2.6 MessagePanel（消息提醒面板）

**功能说明**：封装待办通知和消息提醒的双页签面板，从 sys_message 表获取数据。

**Props**：
| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `pendingCount` | `number` | `0` | 待办数量 |
| `notifications` | `NotificationItem[]` | `[]` | 消息列表 |

**Events**：
| 事件名 | 参数 | 说明 |
|--------|------|------|
| `notification-click` | `notification: NotificationItem` | 消息点击 |

---

## 三、实施建议

1. **优先级排序**：建议按 `StatCard` → `CardList` → `WorkbenchSidebar` → `ProgressSteps` → `AuditCard` → `MessagePanel` 的顺序实施。
2. **StatCard** 和 **CardList** 复用价值最高，可优先抽离为独立组件。
3. **WorkbenchSidebar** 适合作为工作台类页面的通用布局容器。
4. **AuditCard** 和 **MessagePanel** 与业务耦合较深，建议先稳定业务逻辑后再抽离。
5. 组件抽离时保持与 Element Plus 的 API 风格一致，降低学习成本。