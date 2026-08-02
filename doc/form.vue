1、页面布局。整体采用左右两栏结构，左侧宽度25%，右侧宽度75%，页面高度100%，超高超隐藏，各区块内部独立滚动。左侧分为上下两部分，上部分为业务流程阶段页签纵向排列，下部分为待办通知和消息提醒两个横向页签。右侧根据左侧选中页签动态展示对应内容，顶部标题行集中显示当前阶段所有模块的增删改操作按钮，操作按钮触发模态弹窗进行添加或修改。右侧内容若涉及多个模块，采用顶部横向页签组布局，一个模块一个页签。每个页签内容超高时本区块显示上下滚动条。
1.1 左侧上部分业务流程阶段页签。按课程管理业务顺序纵向排列，共5个阶段：课程创建、课程关联、课程申请、学习进度、统计分析。每个阶段页签名称下方显示该阶段待办数量角标（如有）。默认选中“课程创建”阶段。
1.2 左侧下部分待办通知和消息提醒。横向排列两个页签，默认选中“待办通知”。待办通知列表中显示与讲师相关的待审核申请反馈、学员学习异常提醒等，点击弹出对应业务模块模态页面。消息提醒列表中显示系统通知、课程更新提醒等，点击弹出详情模态框。
1.3 右侧内容区域。根据左侧选中阶段切换显示。每个阶段顶部标题行集中显示当前阶段所涉及模块的“新增”、“编辑”、“删除”等按钮，所有按钮弹出模态页面实现数据添加和修改。底部内容区按模块展示数据列表。
2、各阶段详细说明。
2.1 课程创建阶段。右侧包含两个横向页签：“课程信息”和“课程章节”。
2.1.1 课程信息页签。主模块卡片样式展示讲师本人创建的所有课程信息列表，卡片显示课程名称、培训分类、适用岗位、学时、学习要求、课程简介、可见范围、审核状态、授课讲师、结业证书（证书名称）、课程考试（考场名称）。卡片右上角角标显示关联的章节数量。卡片底部显示进度条，表示该课程整体完成度（根据章节数量计算）。卡片上提供“编辑”、“删除”按钮，点击弹出模态页面进行修改或删除。顶部标题行提供“新增课程”按钮，点击弹出模态页面新增课程信息，需填写所有字段并保存至表lc_kcxx。列表数据关联查询lc_kcxx表，并关联lc_zssj（证书设计）和lc_kcgl（考场管理）获取证书和考场名称。
2.1.2 课程章节页签。以表格形式展示当前选中课程的所有章节，列示排序号、章节编号、学习目标、资源类型、学习时长、是否必修、是否免费。顶部标题行提供“新增章节”、“调整顺序”按钮，点击弹出模态页面新增章节或调整顺序，数据保存至表lc_kczj。每个章节行提供“编辑”、“删除”按钮，编辑模态页面修改章节信息。章节资源类型为PPT、视频等，附件上传功能。该页签数据根据当前课程ID关联查询lc_kczj。
2.2 课程关联阶段。右侧包含两个页签：“关联证书”和“关联考场”，均为只读查看。
2.2.1 关联证书页签。以卡片列表展示当前课程绑定的结业证书信息，包括证书名称、证书编号、发放条件。讲师仅可查看，无增删改按钮。数据关联查询lc_zssj表通过lc_kcxx中的结业证书字段。
2.2.2 关联考场页签。以表格展示当前课程绑定的考场信息，包括考场名称、考试时间、考试形式。仅查看，无操作按钮。数据关联查询lc_kcgl表。
2.3 课程申请阶段。右侧显示课程申请列表，以表格形式展示申请编号、关联课程、审核状态、申请说明、备注、创建时间。顶部标题行提供“提交申请”按钮，点击弹出模态页面选择已创建且未提交申请的课程，填写申请说明后保存至表lc_kcsq。列表中的每条记录提供“查看详情”链接，点击弹出模态页面展示完整申请信息。审核状态包括待审核、已通过、已驳回，讲师可查看审核反馈。数据关联查询lc_kcsq，并关联lc_kcxx获取课程名称。
2.4 学习进度阶段。右侧显示讲师本人授课课程的所有学员学习进度明细，以表格形式展示学员姓名、课程名称、学习时长、完成百分比、完成状态（未开始/进行中/已完成/未通过）、考核成绩、最后学习时间。顶部标题行提供“刷新进度”按钮，点击重新加载数据。列表每条记录可点击弹出模态页面展示该学员的详细学习进度（各章节完成状态）。数据关联查询lc_kcxxjd表，并关联lc_kcxx获取课程信息，过滤条件是课程授课讲师为当前讲师。
2.5 统计分析阶段。右侧显示统计卡片导航，展示不超过4个重点数据指标：总授课课程数、总学习人数、课程平均完成率、平均学时。下方以图表卡片形式展示“各课程学习完成率对比”、“学员学习时长分布”等可视化统计内容，所有卡片可点击查看详细报表。统计卡片数据通过聚合查询lc_kcxxjd和lc_kcxx表计算得出，图表数据来源于lc_kcxxtj表或实时计算。此阶段无增删改操作。
3、数据表关联汇总。本页面主要关联表：lc_kcxx（课程信息）、lc_kczj（课程章节）、lc_kcsq（课程申请）、lc_kcxxjd（课程学习进度）、lc_kcxxtj（课程学习统计）、lc_zssj（证书设计）、lc_kcgl（考场管理）。所有修改操作均对应更新相应表的数据，并记录修改时间和操作人。
<template>

<div class="teacher-workbench-portal">
    <!-- 业务区域：左侧导航区 -->
    <!-- BLOCK: left_sidebar -->
    <div class="zone-left_sidebar">
      <!-- 业务区域：业务流程阶段页签 -->
      <!-- BLOCK: left_stage_tabs -->
      <div class="zone-left_stage_tabs">
        <el-tabs
          v-model="activeStage"
          tab-position="left"
          class="stage-tabs"
          @tab-click="handleStageClick"
        >
          <el-tab-pane
            v-for="stage in stageList"
            :key="stage.key"
            :label="stage.label"
            :name="stage.key"
          >
            <template #label>
              <span class="stage-label">
                {{ stage.label }}
                <el-badge v-if="stage.badge > 0"
                  :value="stage.badge"
                  class="stage-badge"
                  type="warning"
                />
              </span>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>
      <!-- /BLOCK -->

      <!-- 业务区域：待办通知与消息提醒 -->
      <!-- BLOCK: left_bottom_tabs -->
      <div class="zone-left_bottom_tabs">
        <el-tabs v-model="activeBottomTab" class="bottom-tabs">
          <el-tab-pane label="待办通知" name="todo">
            <!-- 业务区域：待办通知列表 -->
            <!-- LC_BLOCK: left_bottom_todo -->
            <div ref="lc_lctodolist_1" class="lc_lctodolist-wrapper lc_lctodolist_1-wrapper">
<!-- 解包自 lc-todo-list 实例 1 -->
<!-- LC_BLOCK: lc_lctodolist_1 -->

<div class="lc-todo-list">
    <!-- 简易版本 -->
    <div v-if="lc_lctodolist_1_prop_simple" class="simple-version">
      <div v-loading="lc_lctodolist_1_loading" class="simple-list">
        <div
          v-for="(item, index) in lc_lctodolist_1_instanceList"
          :key="item.id"
          class="simple-item"
          :class="{ 'is-active': lc_lctodolist_1_taskId === item.id }"
          @click="lc_lctodolist_1_handle(item, false)"
        >
          <div class="simple-item-title">{{ item.nodeName }}</div>
          <div class="simple-item-time">{{ lc_lctodolist_1_parseTime(item.createTime) }}</div>
        </div>
        <el-empty v-if="lc_lctodolist_1_instanceList.length === 0 && !lc_lctodolist_1_loading" description="暂无待办任务" />
      </div>
    </div>

    <!-- 完整版本 -->
    <template v-else>
      <el-form :model="lc_lctodolist_1_queryParams" ref="lc_lctodolist_1_queryFormRef" size="small" :inline="true" class="query-form">
        <el-form-item label="任务名称" prop="nodeName">
          <el-input v-model="lc_lctodolist_1_queryParams.nodeName" placeholder="请输入任务名称" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="流程状态" prop="flowStatus">
          <el-select v-model="lc_lctodolist_1_queryParams.flowStatus" placeholder="请选择流程状态" clearable style="width: 200px">
            <el-option v-for="dict in lc_lctodolist_1_flow_status" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="lc_lctodolist_1_handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="lc_lctodolist_1_resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="lc_lctodolist_1_loading" :data="lc_lctodolist_1_instanceList" border style="width: 100%">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="序号" width="60" align="center">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="流程名称" prop="flowName" align="center" :show-overflow-tooltip="true" min-width="150" />
        <el-table-column label="任务名称" prop="nodeName" align="center" :show-overflow-tooltip="true" min-width="150" />
        <el-table-column label="审批人" prop="approver" align="center" width="100" />
        <el-table-column label="流程状态" prop="flowStatus" align="center" width="100">
          <template #default="{ row }">
            <dict-tag :options="lc_lctodolist_1_flow_status" :value="row.flowStatus" />
          </template>
        </el-table-column>
        <el-table-column label="激活状态" prop="activityStatus" align="center" width="100">
          <template #default="{ row }">
            <dict-tag :options="lc_lctodolist_1_activity_status" :value="row.activityStatus" />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" align="center" width="180">
          <template #default="{ row }">
            <span>{{ lc_lctodolist_1_parseTime(row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="lc_lctodolist_1_handle(row, false)">办理</el-button>
            <el-button link type="primary" size="small" @click="lc_lctodolist_1_handle(row, true)">任意跳转</el-button>
            <el-button link type="primary" size="small" @click="lc_lctodolist_1_transferShow(row, '转办')">转办</el-button>
            <el-button link type="primary" size="small" @click="lc_lctodolist_1_toFlowImage(row.instanceId)">流程图</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="lc_lctodolist_1_total > 0" :total="lc_lctodolist_1_total" v-model:page="lc_lctodolist_1_queryParams.pageNum"
        v-model:limit="lc_lctodolist_1_queryParams.pageSize" @pagination="lc_lctodolist_1_getList" />
    </template>

    <component :is="lc_lctodolist_1_approve" v-model="lc_lctodolist_1_businessId" :type="'0'" :taskId="lc_lctodolist_1_taskId" :showAnyNode="lc_lctodolist_1_showAnyNode"
      :formId="lc_lctodolist_1_formPath" @refresh="lc_lctodolist_1_getList" />

    <el-dialog title="流程图" width="70%" v-model="lc_lctodolist_1_flowChart" append-to-body>
      <WarmChart :insId="lc_lctodolist_1_insId" />
    </el-dialog>

    <el-dialog :title="`${lc_lctodolist_1_dialogTitle}用户选择`" v-if="lc_lctodolist_1_userVisible" v-model="lc_lctodolist_1_userVisible" width="80%" append-to-body>
      <selectUser :postParams="lc_lctodolist_1_postParams" :type="lc_lctodolist_1_dialogTitle" v-model:selectUser="lc_lctodolist_1_form.assigneePermission"
        v-model:userVisible="lc_lctodolist_1_userVisible" @handleUserSelect="lc_lctodolist_1_handleUserSelect" />
    </el-dialog>
  </div>

<!-- /LC_BLOCK -->
</div>
            <!-- /LC_BLOCK -->
          </el-tab-pane>
          <el-tab-pane label="消息提醒" name="message">
            <!-- 业务区域：消息提醒列表 -->
            <!-- LC_BLOCK: left_bottom_message -->
            <div ref="lc_lcmessagelist_1" class="lc_lcmessagelist-wrapper lc_lcmessagelist_1-wrapper">
<!-- 解包自 lc-message-list 实例 1 -->
<!-- LC_BLOCK: lc_lcmessagelist_1 -->

<div class="lc-message-list">
    <!-- 简易模式：闹铃图标 + 下拉消息列表，常用于门户页面 -->
    <template v-if="lc_lcmessagelist_1_prop_simple">
      <el-popover placement="bottom-end" :width="360" trigger="click" v-model:visible="lc_lcmessagelist_1_popoverVisible"
        popper-class="lc-message-popover">
        <template #reference>
          <el-badge :value="lc_lcmessagelist_1_unreadCount" :max="99" :hidden="lc_lcmessagelist_1_unreadCount === 0" class="message-bell-badge">
            <el-button class="message-bell-btn" circle>
              <el-icon :size="20"><Bell /></el-icon>
            </el-button>
          </el-badge>
        </template>

        <div class="popover-header">
          <span class="popover-title">消息通知</span>
          <div class="popover-actions">
            <el-button link type="primary" size="small" @click="lc_lcmessagelist_1_handleMarkAllRead">全部已读</el-button>
          </div>
        </div>

        <div v-loading="lc_lcmessagelist_1_simpleLoading" class="popover-list">
          <div v-for="item in lc_lcmessagelist_1_simpleMessageList" :key="item.id" class="popover-item" @click="lc_lcmessagelist_1_handleSimpleView(item)">
            <div class="popover-item-dot" :class="{ unread: !item.readFlag }"></div>
            <div class="popover-item-content">
              <div class="popover-item-title">
                <span class="popover-item-text">{{ item.title }}</span>
                <el-tag :type="lc_lcmessagelist_1_getMessageTypeTagType(item.type)" size="small">{{ lc_lcmessagelist_1_getMessageTypeLabel(item.type) }}</el-tag>
              </div>
              <div class="popover-item-time">{{ lc_lcmessagelist_1_parseTime(item.sendTime) }}</div>
            </div>
          </div>
          <el-empty v-if="lc_lcmessagelist_1_simpleMessageList.length === 0 && !lc_lcmessagelist_1_simpleLoading" description="暂无未读消息"
            :image-size="60" />
        </div>

        <div class="popover-footer">
          <el-button link type="primary" size="small" @click="$emit('viewAll')">查看全部</el-button>
        </div>
      </el-popover>
    </template>

    <!-- 完整模式：表格列表 -->
    <template v-else>
      <el-table v-loading="lc_lcmessagelist_1_loading" :data="lc_lcmessagelist_1_messageList" border style="width: 100%">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="序号" width="60" align="center">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="标题" prop="title" align="center" :show-overflow-tooltip="true" min-width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="lc_lcmessagelist_1_handleView(row)" style="padding: 0">
              <el-tag v-if="!row.readFlag" type="danger" size="small" style="margin-right: 8px">未读</el-tag>
              {{ row.title }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column label="类型" prop="type" align="center" width="100">
          <template #default="{ row }">
            <el-tag :type="lc_lcmessagelist_1_getMessageTypeTagType(row.type)">{{ lc_lcmessagelist_1_getMessageTypeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发送人" prop="senderName" align="center" width="120" />
        <el-table-column label="发送时间" prop="sendTime" align="center" width="180">
          <template #default="{ row }">
            <span>{{ lc_lcmessagelist_1_parseTime(row.sendTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="lc_lcmessagelist_1_handleView(row)">查看</el-button>
            <el-button link type="success" size="small" v-if="!row.readFlag" @click="lc_lcmessagelist_1_handleMarkRead(row)">标为已读</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="lc_lcmessagelist_1_total > 0" :total="lc_lcmessagelist_1_total" v-model:page="lc_lcmessagelist_1_queryParams.pageNum"
        v-model:limit="lc_lcmessagelist_1_queryParams.pageSize" @pagination="lc_lcmessagelist_1_getList" />

      <el-dialog title="消息详情" v-model="lc_lcmessagelist_1_detailDialogVisible" width="600px" append-to-body>
        <el-descriptions :column="1" border v-if="lc_lcmessagelist_1_currentMessage">
          <el-descriptions-item label="标题">{{ lc_lcmessagelist_1_currentMessage.title }}</el-descriptions-item>
          <el-descriptions-item label="类型">
            <el-tag :type="lc_lcmessagelist_1_getMessageTypeTagType(lc_lcmessagelist_1_currentMessage.type)">{{ lc_lcmessagelist_1_getMessageTypeLabel(lc_lcmessagelist_1_currentMessage.type) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="发送人">{{ lc_lcmessagelist_1_currentMessage.senderName }}</el-descriptions-item>
          <el-descriptions-item label="发送时间">{{ lc_lcmessagelist_1_parseTime(lc_lcmessagelist_1_currentMessage.sendTime) }}</el-descriptions-item>
          <el-descriptions-item label="消息内容">
            <div v-html="lc_lcmessagelist_1_currentMessage.content"></div>
          </el-descriptions-item>
        </el-descriptions>
      </el-dialog>
    </template>
  </div>

<!-- /LC_BLOCK -->
</div>
            <!-- /LC_BLOCK -->
          </el-tab-pane>
        </el-tabs>
      </div>
      <!-- /BLOCK -->
    </div>
    <!-- /BLOCK -->

    <!-- 业务区域：右侧内容区 -->
    <!-- BLOCK: right_content -->
    <div class="zone-right_content">
      <!-- 业务区域：右侧顶部操作栏 -->
      <!-- NATIVE_BLOCK: right_toolbar_buttons -->
      <div class="zone-right_toolbar">
        <div class="toolbar-buttons">
          <!-- 课程创建阶段 -->
          <template v-if="activeStage === 'create'">
            <div ref="lc_lcbutton_1" class="lc_lcbutton-wrapper lc_lcbutton_1-wrapper">
<!-- 解包自 lc-button 实例 1 -->
<!-- LC_BLOCK: lc_lcbutton_1 -->

<el-button
    :type="lc_lcbutton_1_prop_type"
    :icon="lc_lcbutton_1_iconComponent"
    :plain="lc_lcbutton_1_prop_plain"
    :round="lc_lcbutton_1_prop_round"
    :circle="lc_lcbutton_1_prop_circle"
    :size="lc_lcbutton_1_prop_size"
    :disabled="lc_lcbutton_1_prop_disabled"
    :loading="lc_lcbutton_1_prop_loading"
    :autofocus="lc_lcbutton_1_prop_autofocus"
    :native-type="lc_lcbutton_1_prop_nativeType"
    class="lc-button"
    @click="lc_lcbutton_1_handleClick"
  >
    <slot>{{ lc_lcbutton_1_prop_name }}</slot>
  </el-button>

<!-- /LC_BLOCK -->
</div>
          </template>
          <!-- 课程关联阶段：无操作按钮 -->
          <!-- 课程申请阶段 -->
          <template v-if="activeStage === 'apply'">
            <div ref="lc_lcbutton_2" class="lc_lcbutton-wrapper lc_lcbutton_2-wrapper">
<!-- 解包自 lc-button 实例 2 -->
<!-- LC_BLOCK: lc_lcbutton_2 -->

<el-button
    :type="lc_lcbutton_2_prop_type"
    :icon="lc_lcbutton_2_iconComponent"
    :plain="lc_lcbutton_2_prop_plain"
    :round="lc_lcbutton_2_prop_round"
    :circle="lc_lcbutton_2_prop_circle"
    :size="lc_lcbutton_2_prop_size"
    :disabled="lc_lcbutton_2_prop_disabled"
    :loading="lc_lcbutton_2_prop_loading"
    :autofocus="lc_lcbutton_2_prop_autofocus"
    :native-type="lc_lcbutton_2_prop_nativeType"
    class="lc-button"
    @click="lc_lcbutton_2_handleClick"
  >
    <slot>{{ lc_lcbutton_2_prop_name }}</slot>
  </el-button>

<!-- /LC_BLOCK -->
</div>
          </template>
          <!-- 学习进度阶段 -->
          <template v-if="activeStage === 'progress'">
            <div ref="lc_lcbutton_3" class="lc_lcbutton-wrapper lc_lcbutton_3-wrapper">
<!-- 解包自 lc-button 实例 3 -->
<!-- LC_BLOCK: lc_lcbutton_3 -->

<el-button
    :type="lc_lcbutton_3_prop_type"
    :icon="lc_lcbutton_3_iconComponent"
    :plain="lc_lcbutton_3_prop_plain"
    :round="lc_lcbutton_3_prop_round"
    :circle="lc_lcbutton_3_prop_circle"
    :size="lc_lcbutton_3_prop_size"
    :disabled="lc_lcbutton_3_prop_disabled"
    :loading="lc_lcbutton_3_prop_loading"
    :autofocus="lc_lcbutton_3_prop_autofocus"
    :native-type="lc_lcbutton_3_prop_nativeType"
    class="lc-button"
    @click="lc_lcbutton_3_handleClick"
  >
    <slot>{{ lc_lcbutton_3_prop_name }}</slot>
  </el-button>

<!-- /LC_BLOCK -->
</div>
          </template>
          <!-- 统计分析阶段：无操作按钮 -->
        </div>
      </div>
      <!-- /NATIVE_BLOCK -->

      <!-- 业务区域：右侧模块页签 -->
      <!-- BLOCK: right_module_tabs -->
      <div class="zone-right_module_tabs">
        <!-- 课程创建阶段 -->
        <template v-if="activeStage === 'create'">
          <el-tabs v-model="activeCreateTab" class="module-tabs">
            <el-tab-pane label="课程信息" name="course_info">
              <!-- 业务区域：课程信息列表 -->
              <!-- LC_BLOCK: course_info_list -->
              <div ref="courseListRef" class="lc_lclist-wrapper lc_lclist_1-wrapper">
<!-- 解包自 lc-list 实例 1 -->
<!-- LC_BLOCK: courseListRef -->

<div class="lc-list-container" :class="`layout-${lc_lclist_1.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_1.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1.showSearch && lc_lclist_1.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_1.queryColumns.filter(col => col.columnName !== lc_lclist_1.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :options="lc_lclist_1.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_1.isOptionsField(col)"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_1.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_1.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_1.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_1.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_1.showAdvancedQuery = true" v-if="lc_lclist_1.showAdvanced && lc_lclist_1.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_1.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_1.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_1.handleAdd" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_1.selectedRows.length !== 1" @click="lc_lclist_1.handleToolbarCopy" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchDelete" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchSubmitReview" v-if="lc_lclist_1.canOperate && lc_lclist_1.hasAuditStatus && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchAudit" v-if="lc_lclist_1.canOperate && lc_lclist_1.hasAuditStatus && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_1.handleImport" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_1.handleExport" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_1.showBatchDialog = true" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_1.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_1.dataList"
              :key="row.id"
              :xs="lc_lclist_1.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_1.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_1.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_1.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_1.handleCardClick(row)" @dblclick.stop="lc_lclist_1.canOperate && lc_lclist_1.shouldShowRowButton('edit', row) && lc_lclist_1.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_1.listColumns.length > 0 ? (lc_lclist_1.isOptionsField(lc_lclist_1.listColumns[0]) ? lc_lclist_1.getLabel(lc_lclist_1.fieldOptions[lc_lclist_1.listColumns[0].columnName], row[lc_lclist_1.listColumns[0].columnName]) : (row[lc_lclist_1.listColumns[0].columnName] !== null ? row[lc_lclist_1.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_1.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_1.isOptionsField(col)">{{ lc_lclist_1.getLabel(lc_lclist_1.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_1.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_1.canOperate && lc_lclist_1.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_1.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_1.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_1.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_1.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_1.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_1.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_1.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_1.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_1.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_1.showPagination && lc_lclist_1.total > 0"
          :total="lc_lclist_1.total"
          v-model:page="lc_lclist_1.queryParams.pageNum"
          v-model:limit="lc_lclist_1.queryParams.pageSize"
          @pagination="lc_lclist_1.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_1.formOpenType === 'dialog'"
      v-model="lc_lclist_1.formDialog.open"
      :title="lc_lclist_1.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_1.getList"
    >
      <dynamic-renderer v-if="lc_lclist_1.formDialog.open"
        :path="lc_lclist_1.formDialog.path"
        :mode="lc_lclist_1.formDialog.mode"
        :id="lc_lclist_1.formDialog.id"
        :extra-data="lc_lclist_1.formDialog.extraData"
        @success="lc_lclist_1.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_1.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_1.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_1.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_1.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_1.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_1.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_1.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_1.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_1.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_1.isOptionsField(lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field))"
            v-model="lc_lclist_1.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1.fieldOptions[lc_lclist_1.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'date' || lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_1.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'datetime' || lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_1.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_1.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_1.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1.handleBatchSubmit" :loading="lc_lclist_1.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_1.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_1.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_1.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :options="lc_lclist_1.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_1.isOptionsField(col)"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_1.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_1.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_1.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_1.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
              <!-- /LC_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="课程章节" name="course_chapter">
              <!-- 业务区域：课程章节列表 -->
              <!-- LC_BLOCK: course_chapter_list -->
              <div ref="lc_lclist_2" class="lc_lclist-wrapper lc_lclist_2-wrapper">
<!-- 解包自 lc-list 实例 2 -->
<!-- LC_BLOCK: lc_lclist_2 -->

<div class="lc-list-container" :class="`layout-${lc_lclist_2.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_2.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_2.showSearch && lc_lclist_2.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_2.queryColumns.filter(col => col.columnName !== lc_lclist_2.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              :options="lc_lclist_2.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_2.isOptionsField(col)"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_2.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_2.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_2.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_2.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_2.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_2.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_2.showAdvancedQuery = true" v-if="lc_lclist_2.showAdvanced && lc_lclist_2.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_2.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_2.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_2.handleAdd" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_2.selectedRows.length !== 1" @click="lc_lclist_2.handleToolbarCopy" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_2.selectedRows.length === 0" @click="lc_lclist_2.handleBatchDelete" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_2.selectedRows.length === 0" @click="lc_lclist_2.handleBatchSubmitReview" v-if="lc_lclist_2.canOperate && lc_lclist_2.hasAuditStatus && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_2.selectedRows.length === 0" @click="lc_lclist_2.handleBatchAudit" v-if="lc_lclist_2.canOperate && lc_lclist_2.hasAuditStatus && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_2.handleImport" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_2.handleExport" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_2.showBatchDialog = true" v-if="lc_lclist_2.canOperate && lc_lclist_2.getButtonTypes(lc_lclist_2.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_2.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_2.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_2.dataList"
              :key="row.id"
              :xs="lc_lclist_2.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_2.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_2.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_2.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_2.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_2.handleCardClick(row)" @dblclick.stop="lc_lclist_2.canOperate && lc_lclist_2.shouldShowRowButton('edit', row) && lc_lclist_2.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_2.listColumns.length > 0 ? (lc_lclist_2.isOptionsField(lc_lclist_2.listColumns[0]) ? lc_lclist_2.getLabel(lc_lclist_2.fieldOptions[lc_lclist_2.listColumns[0].columnName], row[lc_lclist_2.listColumns[0].columnName]) : (row[lc_lclist_2.listColumns[0].columnName] !== null ? row[lc_lclist_2.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_2.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_2.isOptionsField(col)">{{ lc_lclist_2.getLabel(lc_lclist_2.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_2.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_2.canOperate && lc_lclist_2.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_2.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_2.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_2.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_2.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_2.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_2.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_2.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_2.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_2.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_2.showPagination && lc_lclist_2.total > 0"
          :total="lc_lclist_2.total"
          v-model:page="lc_lclist_2.queryParams.pageNum"
          v-model:limit="lc_lclist_2.queryParams.pageSize"
          @pagination="lc_lclist_2.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_2.formOpenType === 'dialog'"
      v-model="lc_lclist_2.formDialog.open"
      :title="lc_lclist_2.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_2.getList"
    >
      <dynamic-renderer v-if="lc_lclist_2.formDialog.open"
        :path="lc_lclist_2.formDialog.path"
        :mode="lc_lclist_2.formDialog.mode"
        :id="lc_lclist_2.formDialog.id"
        :extra-data="lc_lclist_2.formDialog.extraData"
        @success="lc_lclist_2.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_2.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_2.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_2.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_2.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_2.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_2.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_2.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_2.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_2.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_2.isOptionsField(lc_lclist_2.getBatchFieldCol(lc_lclist_2.batchForm.field))"
            v-model="lc_lclist_2.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_2.fieldOptions[lc_lclist_2.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_2.getBatchFieldCol(lc_lclist_2.batchForm.field).componentType === 'date' || lc_lclist_2.getBatchFieldCol(lc_lclist_2.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_2.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_2.getBatchFieldCol(lc_lclist_2.batchForm.field).componentType === 'datetime' || lc_lclist_2.getBatchFieldCol(lc_lclist_2.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_2.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_2.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_2.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_2.handleBatchSubmit" :loading="lc_lclist_2.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_2.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_2.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_2.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_2.advancedParams[col.columnName]"
            :options="lc_lclist_2.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_2.isOptionsField(col)"
            v-model="lc_lclist_2.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_2.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_2.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_2.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_2.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_2.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_2.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_2.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_2.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_2.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_2.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
              <!-- /LC_BLOCK -->
            </el-tab-pane>
          </el-tabs>
        </template>

        <!-- 课程关联阶段 -->
        <template v-if="activeStage === 'relate'">
          <el-tabs v-model="activeRelateTab" class="module-tabs">
            <el-tab-pane label="关联证书" name="cert">
              <!-- 业务区域：关联证书列表 -->
              <!-- LC_BLOCK: cert_related_list -->
              <div ref="lc_lclist_3" class="lc_lclist-wrapper lc_lclist_3-wrapper">
<!-- 解包自 lc-list 实例 3 -->
<!-- LC_BLOCK: lc_lclist_3 -->

<div class="lc-list-container" :class="`layout-${lc_lclist_3.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_3.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_3.showSearch && lc_lclist_3.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_3.queryColumns.filter(col => col.columnName !== lc_lclist_3.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              :options="lc_lclist_3.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_3.isOptionsField(col)"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_3.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_3.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_3.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_3.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_3.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_3.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_3.showAdvancedQuery = true" v-if="lc_lclist_3.showAdvanced && lc_lclist_3.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_3.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_3.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_3.handleAdd" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_3.selectedRows.length !== 1" @click="lc_lclist_3.handleToolbarCopy" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_3.selectedRows.length === 0" @click="lc_lclist_3.handleBatchDelete" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_3.selectedRows.length === 0" @click="lc_lclist_3.handleBatchSubmitReview" v-if="lc_lclist_3.canOperate && lc_lclist_3.hasAuditStatus && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_3.selectedRows.length === 0" @click="lc_lclist_3.handleBatchAudit" v-if="lc_lclist_3.canOperate && lc_lclist_3.hasAuditStatus && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_3.handleImport" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_3.handleExport" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_3.showBatchDialog = true" v-if="lc_lclist_3.canOperate && lc_lclist_3.getButtonTypes(lc_lclist_3.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_3.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_3.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_3.dataList"
              :key="row.id"
              :xs="lc_lclist_3.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_3.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_3.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_3.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_3.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_3.handleCardClick(row)" @dblclick.stop="lc_lclist_3.canOperate && lc_lclist_3.shouldShowRowButton('edit', row) && lc_lclist_3.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_3.listColumns.length > 0 ? (lc_lclist_3.isOptionsField(lc_lclist_3.listColumns[0]) ? lc_lclist_3.getLabel(lc_lclist_3.fieldOptions[lc_lclist_3.listColumns[0].columnName], row[lc_lclist_3.listColumns[0].columnName]) : (row[lc_lclist_3.listColumns[0].columnName] !== null ? row[lc_lclist_3.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_3.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_3.isOptionsField(col)">{{ lc_lclist_3.getLabel(lc_lclist_3.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_3.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_3.canOperate && lc_lclist_3.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_3.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_3.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_3.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_3.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_3.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_3.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_3.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_3.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_3.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_3.showPagination && lc_lclist_3.total > 0"
          :total="lc_lclist_3.total"
          v-model:page="lc_lclist_3.queryParams.pageNum"
          v-model:limit="lc_lclist_3.queryParams.pageSize"
          @pagination="lc_lclist_3.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_3.formOpenType === 'dialog'"
      v-model="lc_lclist_3.formDialog.open"
      :title="lc_lclist_3.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_3.getList"
    >
      <dynamic-renderer v-if="lc_lclist_3.formDialog.open"
        :path="lc_lclist_3.formDialog.path"
        :mode="lc_lclist_3.formDialog.mode"
        :id="lc_lclist_3.formDialog.id"
        :extra-data="lc_lclist_3.formDialog.extraData"
        @success="lc_lclist_3.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_3.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_3.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_3.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_3.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_3.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_3.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_3.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_3.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_3.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_3.isOptionsField(lc_lclist_3.getBatchFieldCol(lc_lclist_3.batchForm.field))"
            v-model="lc_lclist_3.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_3.fieldOptions[lc_lclist_3.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_3.getBatchFieldCol(lc_lclist_3.batchForm.field).componentType === 'date' || lc_lclist_3.getBatchFieldCol(lc_lclist_3.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_3.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_3.getBatchFieldCol(lc_lclist_3.batchForm.field).componentType === 'datetime' || lc_lclist_3.getBatchFieldCol(lc_lclist_3.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_3.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_3.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_3.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_3.handleBatchSubmit" :loading="lc_lclist_3.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_3.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_3.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_3.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_3.advancedParams[col.columnName]"
            :options="lc_lclist_3.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_3.isOptionsField(col)"
            v-model="lc_lclist_3.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_3.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_3.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_3.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_3.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_3.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_3.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_3.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_3.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_3.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_3.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
              <!-- /LC_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="关联考场" name="exam_room">
              <!-- 业务区域：关联考场列表 -->
              <!-- LC_BLOCK: exam_room_related_list -->
              <div ref="lc_lclist_4" class="lc_lclist-wrapper lc_lclist_4-wrapper">
<!-- 解包自 lc-list 实例 4 -->
<!-- LC_BLOCK: lc_lclist_4 -->

<div class="lc-list-container" :class="`layout-${lc_lclist_4.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_4.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_4.showSearch && lc_lclist_4.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_4.queryColumns.filter(col => col.columnName !== lc_lclist_4.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              :options="lc_lclist_4.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_4.isOptionsField(col)"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_4.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_4.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_4.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_4.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_4.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_4.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_4.showAdvancedQuery = true" v-if="lc_lclist_4.showAdvanced && lc_lclist_4.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_4.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_4.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_4.handleAdd" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_4.selectedRows.length !== 1" @click="lc_lclist_4.handleToolbarCopy" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_4.selectedRows.length === 0" @click="lc_lclist_4.handleBatchDelete" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_4.selectedRows.length === 0" @click="lc_lclist_4.handleBatchSubmitReview" v-if="lc_lclist_4.canOperate && lc_lclist_4.hasAuditStatus && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_4.selectedRows.length === 0" @click="lc_lclist_4.handleBatchAudit" v-if="lc_lclist_4.canOperate && lc_lclist_4.hasAuditStatus && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_4.handleImport" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_4.handleExport" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_4.showBatchDialog = true" v-if="lc_lclist_4.canOperate && lc_lclist_4.getButtonTypes(lc_lclist_4.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_4.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_4.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_4.dataList"
              :key="row.id"
              :xs="lc_lclist_4.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_4.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_4.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_4.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_4.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_4.handleCardClick(row)" @dblclick.stop="lc_lclist_4.canOperate && lc_lclist_4.shouldShowRowButton('edit', row) && lc_lclist_4.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_4.listColumns.length > 0 ? (lc_lclist_4.isOptionsField(lc_lclist_4.listColumns[0]) ? lc_lclist_4.getLabel(lc_lclist_4.fieldOptions[lc_lclist_4.listColumns[0].columnName], row[lc_lclist_4.listColumns[0].columnName]) : (row[lc_lclist_4.listColumns[0].columnName] !== null ? row[lc_lclist_4.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_4.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_4.isOptionsField(col)">{{ lc_lclist_4.getLabel(lc_lclist_4.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_4.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_4.canOperate && lc_lclist_4.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_4.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_4.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_4.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_4.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_4.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_4.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_4.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_4.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_4.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_4.showPagination && lc_lclist_4.total > 0"
          :total="lc_lclist_4.total"
          v-model:page="lc_lclist_4.queryParams.pageNum"
          v-model:limit="lc_lclist_4.queryParams.pageSize"
          @pagination="lc_lclist_4.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_4.formOpenType === 'dialog'"
      v-model="lc_lclist_4.formDialog.open"
      :title="lc_lclist_4.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_4.getList"
    >
      <dynamic-renderer v-if="lc_lclist_4.formDialog.open"
        :path="lc_lclist_4.formDialog.path"
        :mode="lc_lclist_4.formDialog.mode"
        :id="lc_lclist_4.formDialog.id"
        :extra-data="lc_lclist_4.formDialog.extraData"
        @success="lc_lclist_4.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_4.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_4.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_4.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_4.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_4.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_4.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_4.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_4.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_4.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_4.isOptionsField(lc_lclist_4.getBatchFieldCol(lc_lclist_4.batchForm.field))"
            v-model="lc_lclist_4.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_4.fieldOptions[lc_lclist_4.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_4.getBatchFieldCol(lc_lclist_4.batchForm.field).componentType === 'date' || lc_lclist_4.getBatchFieldCol(lc_lclist_4.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_4.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_4.getBatchFieldCol(lc_lclist_4.batchForm.field).componentType === 'datetime' || lc_lclist_4.getBatchFieldCol(lc_lclist_4.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_4.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_4.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_4.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_4.handleBatchSubmit" :loading="lc_lclist_4.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_4.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_4.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_4.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_4.advancedParams[col.columnName]"
            :options="lc_lclist_4.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_4.isOptionsField(col)"
            v-model="lc_lclist_4.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_4.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_4.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_4.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_4.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_4.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_4.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_4.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_4.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_4.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_4.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
              <!-- /LC_BLOCK -->
            </el-tab-pane>
          </el-tabs>
        </template>

        <!-- 课程申请阶段 -->
        <template v-if="activeStage === 'apply'">
          <!-- 业务区域：课程申请列表 -->
          <!-- LC_BLOCK: course_apply_list -->
          <div ref="lc_lclist_5" class="lc_lclist-wrapper lc_lclist_5-wrapper">
<!-- 解包自 lc-list 实例 5 -->
<!-- LC_BLOCK: lc_lclist_5 -->

<div class="lc-list-container" :class="`layout-${lc_lclist_5.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_5.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_5.showSearch && lc_lclist_5.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_5.queryColumns.filter(col => col.columnName !== lc_lclist_5.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              :options="lc_lclist_5.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_5.isOptionsField(col)"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_5.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_5.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_5.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_5.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_5.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_5.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_5.showAdvancedQuery = true" v-if="lc_lclist_5.showAdvanced && lc_lclist_5.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_5.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_5.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_5.handleAdd" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_5.selectedRows.length !== 1" @click="lc_lclist_5.handleToolbarCopy" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_5.selectedRows.length === 0" @click="lc_lclist_5.handleBatchDelete" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_5.selectedRows.length === 0" @click="lc_lclist_5.handleBatchSubmitReview" v-if="lc_lclist_5.canOperate && lc_lclist_5.hasAuditStatus && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_5.selectedRows.length === 0" @click="lc_lclist_5.handleBatchAudit" v-if="lc_lclist_5.canOperate && lc_lclist_5.hasAuditStatus && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_5.handleImport" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_5.handleExport" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_5.showBatchDialog = true" v-if="lc_lclist_5.canOperate && lc_lclist_5.getButtonTypes(lc_lclist_5.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_5.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_5.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_5.dataList"
              :key="row.id"
              :xs="lc_lclist_5.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_5.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_5.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_5.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_5.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_5.handleCardClick(row)" @dblclick.stop="lc_lclist_5.canOperate && lc_lclist_5.shouldShowRowButton('edit', row) && lc_lclist_5.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_5.listColumns.length > 0 ? (lc_lclist_5.isOptionsField(lc_lclist_5.listColumns[0]) ? lc_lclist_5.getLabel(lc_lclist_5.fieldOptions[lc_lclist_5.listColumns[0].columnName], row[lc_lclist_5.listColumns[0].columnName]) : (row[lc_lclist_5.listColumns[0].columnName] !== null ? row[lc_lclist_5.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_5.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_5.isOptionsField(col)">{{ lc_lclist_5.getLabel(lc_lclist_5.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_5.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_5.canOperate && lc_lclist_5.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_5.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_5.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_5.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_5.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_5.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_5.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_5.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_5.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_5.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_5.showPagination && lc_lclist_5.total > 0"
          :total="lc_lclist_5.total"
          v-model:page="lc_lclist_5.queryParams.pageNum"
          v-model:limit="lc_lclist_5.queryParams.pageSize"
          @pagination="lc_lclist_5.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_5.formOpenType === 'dialog'"
      v-model="lc_lclist_5.formDialog.open"
      :title="lc_lclist_5.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_5.getList"
    >
      <dynamic-renderer v-if="lc_lclist_5.formDialog.open"
        :path="lc_lclist_5.formDialog.path"
        :mode="lc_lclist_5.formDialog.mode"
        :id="lc_lclist_5.formDialog.id"
        :extra-data="lc_lclist_5.formDialog.extraData"
        @success="lc_lclist_5.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_5.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_5.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_5.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_5.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_5.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_5.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_5.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_5.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_5.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_5.isOptionsField(lc_lclist_5.getBatchFieldCol(lc_lclist_5.batchForm.field))"
            v-model="lc_lclist_5.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_5.fieldOptions[lc_lclist_5.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_5.getBatchFieldCol(lc_lclist_5.batchForm.field).componentType === 'date' || lc_lclist_5.getBatchFieldCol(lc_lclist_5.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_5.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_5.getBatchFieldCol(lc_lclist_5.batchForm.field).componentType === 'datetime' || lc_lclist_5.getBatchFieldCol(lc_lclist_5.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_5.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_5.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_5.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_5.handleBatchSubmit" :loading="lc_lclist_5.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_5.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_5.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_5.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_5.advancedParams[col.columnName]"
            :options="lc_lclist_5.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_5.isOptionsField(col)"
            v-model="lc_lclist_5.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_5.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_5.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_5.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_5.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_5.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_5.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_5.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_5.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_5.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_5.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
          <!-- /LC_BLOCK -->
        </template>

        <!-- 学习进度阶段 -->
        <template v-if="activeStage === 'progress'">
          <!-- 业务区域：学习进度列表 -->
          <!-- LC_BLOCK: study_progress_list -->
          <div ref="progressListRef" class="lc_lclist-wrapper lc_lclist_6-wrapper">
<!-- 解包自 lc-list 实例 6 -->
<!-- LC_BLOCK: progressListRef -->

<div class="lc-list-container" :class="`layout-${lc_lclist_6.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_6.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_6.showSearch && lc_lclist_6.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_6.queryColumns.filter(col => col.columnName !== lc_lclist_6.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              :options="lc_lclist_6.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_6.isOptionsField(col)"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_6.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_6.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_6.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_6.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_6.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_6.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_6.showAdvancedQuery = true" v-if="lc_lclist_6.showAdvanced && lc_lclist_6.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_6.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_6.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_6.handleAdd" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_6.selectedRows.length !== 1" @click="lc_lclist_6.handleToolbarCopy" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_6.selectedRows.length === 0" @click="lc_lclist_6.handleBatchDelete" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_6.selectedRows.length === 0" @click="lc_lclist_6.handleBatchSubmitReview" v-if="lc_lclist_6.canOperate && lc_lclist_6.hasAuditStatus && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_6.selectedRows.length === 0" @click="lc_lclist_6.handleBatchAudit" v-if="lc_lclist_6.canOperate && lc_lclist_6.hasAuditStatus && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_6.handleImport" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_6.handleExport" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_6.showBatchDialog = true" v-if="lc_lclist_6.canOperate && lc_lclist_6.getButtonTypes(lc_lclist_6.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_6.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_6.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_6.dataList"
              :key="row.id"
              :xs="lc_lclist_6.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_6.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_6.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_6.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_6.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_6.handleCardClick(row)" @dblclick.stop="lc_lclist_6.canOperate && lc_lclist_6.shouldShowRowButton('edit', row) && lc_lclist_6.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_6.listColumns.length > 0 ? (lc_lclist_6.isOptionsField(lc_lclist_6.listColumns[0]) ? lc_lclist_6.getLabel(lc_lclist_6.fieldOptions[lc_lclist_6.listColumns[0].columnName], row[lc_lclist_6.listColumns[0].columnName]) : (row[lc_lclist_6.listColumns[0].columnName] !== null ? row[lc_lclist_6.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_6.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_6.isOptionsField(col)">{{ lc_lclist_6.getLabel(lc_lclist_6.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_6.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_6.canOperate && lc_lclist_6.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_6.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_6.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_6.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_6.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_6.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_6.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_6.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_6.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_6.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_6.showPagination && lc_lclist_6.total > 0"
          :total="lc_lclist_6.total"
          v-model:page="lc_lclist_6.queryParams.pageNum"
          v-model:limit="lc_lclist_6.queryParams.pageSize"
          @pagination="lc_lclist_6.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_6.formOpenType === 'dialog'"
      v-model="lc_lclist_6.formDialog.open"
      :title="lc_lclist_6.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_6.getList"
    >
      <dynamic-renderer v-if="lc_lclist_6.formDialog.open"
        :path="lc_lclist_6.formDialog.path"
        :mode="lc_lclist_6.formDialog.mode"
        :id="lc_lclist_6.formDialog.id"
        :extra-data="lc_lclist_6.formDialog.extraData"
        @success="lc_lclist_6.handleFormSuccess"
      />
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_6.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_6.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_6.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_6.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_6.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_6.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_6.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_6.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_6.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_6.isOptionsField(lc_lclist_6.getBatchFieldCol(lc_lclist_6.batchForm.field))"
            v-model="lc_lclist_6.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_6.fieldOptions[lc_lclist_6.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_6.getBatchFieldCol(lc_lclist_6.batchForm.field).componentType === 'date' || lc_lclist_6.getBatchFieldCol(lc_lclist_6.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_6.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_6.getBatchFieldCol(lc_lclist_6.batchForm.field).componentType === 'datetime' || lc_lclist_6.getBatchFieldCol(lc_lclist_6.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_6.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_6.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_6.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_6.handleBatchSubmit" :loading="lc_lclist_6.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_6.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_6.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_6.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_6.advancedParams[col.columnName]"
            :options="lc_lclist_6.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_6.isOptionsField(col)"
            v-model="lc_lclist_6.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_6.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_6.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_6.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_6.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_6.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_6.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_6.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_6.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_6.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_6.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
          <!-- /LC_BLOCK -->
        </template>

        <!-- 统计分析阶段 -->
        <template v-if="activeStage === 'stats'">
          <div class="stats-container">
            <!-- 业务区域：统计分析指标卡 -->
            <!-- LC_BLOCK: stats_overview -->
            <div ref="lc_lcstats_1" class="lc_lcstats-wrapper lc_lcstats_1-wrapper">
<!-- 解包自 lc-stats 实例 1 -->
<!-- LC_BLOCK: lc_lcstats_1 -->

<div class="lc-stats" v-loading="lc_lcstats_1_loading">
    <!-- 1. 简单单值布局 -->
    <div v-if="lc_lcstats_1_prop_layout === 'simple'" class="stats-simple-wrapper">
      <div class="stats-simple-card" :class="[lc_lcstats_1_prop_theme]">
        <div class="stats-simple-body">
          <div class="stats-simple-info">
            <div class="stats-simple-value-area">
              <span class="stats-simple-value">{{ lc_lcstats_1_singleValue }}</span>
              <span v-if="lc_lcstats_1_prop_unit" class="stats-simple-unit">{{ lc_lcstats_1_prop_unit }}</span>
            </div>
            <div v-if="lc_lcstats_1_prop_title" class="stats-simple-title">{{ lc_lcstats_1_prop_title }}</div>
          </div>
          <!-- 图标区域 -->
          <div v-if="lc_lcstats_1_prop_icon || lc_lcstats_1_prop_defaultIcon" class="stats-simple-icon-box">
            <el-icon :size="40" class="stats-simple-icon">
              <component :is="lc_lcstats_1_resolveIconComponent(lc_lcstats_1_prop_icon || lc_lcstats_1_prop_defaultIcon)" />
            </el-icon>
          </div>
        </div>
      </div>
    </div>

    <!-- 2. 网格卡片布局 -->
    <el-row v-else :gutter="lc_lcstats_1_prop_gutter" class="stats-grid-wrapper">
      <el-col
        v-for="(stat, index) in lc_lcstats_1_statsList"
        :key="index"
        :xs="24"
        :sm="12"
        :md="24 / lc_lcstats_1_prop_cols"
        :lg="24 / lc_lcstats_1_prop_cols"
        style="margin-bottom: 16px;"
      >
        <div class="stats-card" :class="[lc_lcstats_1_prop_theme, 'card-' + (index % 4)]">
          <div class="stats-card-body">
            <div class="stats-info">
              <div class="stats-label">{{ stat.title }}</div>
              <div class="stats-value-row">
                <span class="stats-value">{{ stat.value }}</span>
                <span v-if="stat.unit || lc_lcstats_1_prop_unit" class="stats-unit">{{ stat.unit || lc_lcstats_1_prop_unit }}</span>
              </div>
              <!-- 趋势指标 -->
              <div v-if="stat.trend !== undefined && stat.trend !== null" class="stats-trend">
                <span :class="stat.trendDirection === 'down' ? 'trend-down' : 'trend-up'">
                  <el-icon v-if="stat.trendDirection === 'down'"><CaretBottom /></el-icon>
                  <el-icon v-else><CaretTop /></el-icon>
                  {{ Math.abs(stat.trend) }}%
                </span>
                <span class="trend-text">较昨日</span>
              </div>
            </div>
            <!-- 图标区域 -->
            <div v-if="stat.icon || lc_lcstats_1_prop_defaultIcon" class="stats-icon-box">
              <el-icon :size="40" class="stats-icon">
                <component :is="lc_lcstats_1_resolveIconComponent(stat.icon || lc_lcstats_1_prop_defaultIcon)" />
              </el-icon>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>

<!-- /LC_BLOCK -->
</div>
            <!-- /LC_BLOCK -->

            <el-row :gutter="16" class="chart-row">
              <el-col :span="12">
                <!-- 业务区域：各课程学习完成率对比 -->
                <!-- LC_BLOCK: chart_completion_compare -->
                <div ref="lc_lcchart_1" class="lc_lcchart-wrapper lc_lcchart_1-wrapper">
<!-- 解包自 lc-chart 实例 1 -->
<!-- LC_BLOCK: lc_lcchart_1 -->

<div class="lc-chart-container" v-loading="lc_lcchart_1_loading">
    <div v-if="lc_lcchart_1_prop_chartTitle" class="lc-chart-title">{{ lc_lcchart_1_prop_chartTitle }}</div>
    <div ref="lc_lcchart_1_chartRef" class="lc-chart-dom" :style="{ height: lc_lcchart_1_prop_height }"></div>
  </div>

<!-- /LC_BLOCK -->
</div>
                <!-- /LC_BLOCK -->
              </el-col>
              <el-col :span="12">
                <!-- 业务区域：学员学习时长分布 -->
                <!-- LC_BLOCK: chart_study_duration_dist -->
                <div ref="lc_lcchart_2" class="lc_lcchart-wrapper lc_lcchart_2-wrapper">
<!-- 解包自 lc-chart 实例 2 -->
<!-- LC_BLOCK: lc_lcchart_2 -->

<div class="lc-chart-container" v-loading="lc_lcchart_2_loading">
    <div v-if="lc_lcchart_2_prop_chartTitle" class="lc-chart-title">{{ lc_lcchart_2_prop_chartTitle }}</div>
    <div ref="lc_lcchart_2_chartRef" class="lc-chart-dom" :style="{ height: lc_lcchart_2_prop_height }"></div>
  </div>

<!-- /LC_BLOCK -->
</div>
                <!-- /LC_BLOCK -->
              </el-col>
            </el-row>
          </div>
        </template>
      </div>
      <!-- /BLOCK -->
    </div>
    <!-- /BLOCK -->
  </div>

</template>

<script setup>
import selectUser from '@/views/pc/components/selectUser'
import WarmChart from '@/views/pc/flow/definition/warm_chart.vue'
import request, { download } from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer.vue'
import * as flowApi from '@/api/flow/execute'
import * as messageApi from '@/api/system/message'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { ref, reactive, shallowRef, getCurrentInstance, onMounted, defineAsyncComponent, watch, computed, unref, onUnmounted, nextTick } from 'vue'
import { active, unActive } from '@/api/flow/execute'
import { Bell } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'

function __unpackNormalizeProp(propName, val) {
  const v = unref(val);
  if (v == null || v === '') return v;
  if (propName === 'id') {
    if (typeof v === 'object') return v.id ?? v.recordId ?? '';
    return v;
  }
  if (propName === 'mode') {
    if (typeof v === 'object') return String(v.mode ?? v.value ?? 'add');
    return String(v);
  }
  if (v && typeof v === 'object' && !Array.isArray(v) && Object.getPrototypeOf(v) === Object.prototype) {
    const out = {};
    for (const k of Object.keys(v)) {
      out[k] = unref(v[k]);
    }
    return out;
  }
  return v;
}

/* --- createLcListRuntime（全页一份） --- */
function createLcListRuntime(opts = {}) {
  const o = (key, fallback) => {
    const v = opts[key];
    if (v === undefined || v === null) {
      return fallback;
    }
    return unref(v);
  };
  const emit = (...args) => {
    if (typeof opts.emit === 'function') {
      opts.emit(...args);
    }
  };
  const router = opts.router;
  const customDetailRoutePath = ref('');
  const metadataStore = useMetadataStore();
  const mapTypeToComponent = type => {
    if (!type) return 'input';
    const typeMap = {
      'String': 'input',
      'number': 'input-number',
      'Integer': 'input-number',
      'Long': 'input-number',
      'Double': 'input-number',
      'Float': 'input-number',
      'BigDecimal': 'input-number',
      'Date': 'date',
      'DateTime': 'datetime',
      'Timestamp': 'datetime',
      'Boolean': 'select'
    };
    return typeMap[type] || 'input';
  };
  const loading = ref(false);
  const showSearch = ref(o('showSearch', true));
  const columns = ref([]);
  const dataList = ref([]);
  const total = ref(0);
  const selectedRows = ref([]);


  // 搜索表单条件模型
  const queryParams = reactive({
    pageNum: 1,
    pageSize: o('pageSize', 10)
  });

  // 内置表单弹窗的状态管理
  const formDialog = reactive({
    open: false,
    title: '表单详情',
    path: '',
    mode: 'view',
    id: null,
    extraData: {}
  });


  // 批量操作状态
  const showBatchDialog = ref(false);
  const batchSubmitting = ref(false);
  const batchForm = reactive({
    field: '',
    scope: 'selected',
    value: ''
  });

  // #region unpack-feature:advanced
  // 高级搜索状态
  const showAdvancedQuery = ref(false);
  const advancedParams = reactive({});
  // #endregion unpack-feature:advanced

  // 审核状态判断
  const hasAuditStatus = computed(() => {
    return listColumns.value.some(col => col.columnName === 'audit_status') || columns.value.some(col => col.columnName === 'audit_status');
  });

  // 可进行批量修改的字段
  const batchFields = computed(() => {
    return listColumns.value.filter(col => {
      return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) && !['image-upload', 'upload'].includes(col.componentType);
    });
  });
  const getBatchFieldCol = fieldName => {
    return batchFields.value.find(c => c.columnName === fieldName) || {};
  };

  // #region unpack-feature:advanced
  // 可用于高级搜索的字段
  const advancedSearchFields = computed(() => {
    return queryColumns.value.filter(col => {
      return !['id', 'audit_status'].includes(col.columnName);
    });
  });
  // #endregion unpack-feature:advanced

  // 筛选出可用于过滤条件 (isQuery === 1) 的字段
  const queryColumns = ref([]);
  // 筛选出可在列表 (isList === 1) 中呈现的字段
  const listColumns = ref([]);
  // 各字段对应的备选项字典映射
  const fieldOptions = reactive({});

  // 处理 rowButtons，支持字符串数组和对象数组两种格式
  const normalizedRowButtons = computed(() => {
    if (!o('rowButtons')) return ['view', 'edit', 'delete', 'submit', 'audit'];
    if (!Array.isArray(o('rowButtons'))) return ['view', 'edit', 'delete', 'submit', 'audit'];
    return o('rowButtons').map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: getDefaultLabel(btn)
        };
      }
      return btn;
    });
  });

  // 处理 toolbarButtons，支持字符串数组和对象数组两种格式
  const normalizedToolbarButtons = computed(() => {
    if (!o('toolbarButtons')) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    if (!Array.isArray(o('toolbarButtons'))) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    return o('toolbarButtons').map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: getDefaultToolLabel(btn)
        };
      }
      return btn;
    });
  });

  // 获取按钮默认标签
  const getDefaultLabel = type => {
    const labels = {
      'view': '查看',
      'edit': '编辑',
      'delete': '删除',
      'submit': '提审',
      'audit': '审核'
    };
    return labels[type] || type;
  };
  const getDefaultToolLabel = type => {
    const labels = {
      'add': '新增',
      'edit': '修改',
      'batchDelete': '批量删除',
      'batchSubmitReview': '批量提审',
      'batchAudit': '批量审核',
      'import': '导入',
      'export': '导出',
      'batchEdit': '批量修改',
      'copy': '复制'
    };
    return labels[type] || type;
  };

  // 获取按钮类型列表（用于兼容）
  const getButtonTypes = normalizedButtons => {
    if (!Array.isArray(normalizedButtons)) return [];
    return normalizedButtons.map(btn => {
      if (typeof btn === 'object' && btn !== null) {
        return btn.type;
      }
      return btn;
    });
  };

  // 获取按钮类型对应的 Element Plus 类型
  const getButtonType = type => {
    const typeMap = {
      'view': 'primary',
      'edit': 'primary',
      'delete': 'danger',
      'submit': 'success',
      'audit': 'warning'
    };
    return typeMap[type] || 'primary';
  };

  // 获取按钮图标
  const getButtonIcon = type => {
    const iconMap = {
      'view': 'View',
      'edit': 'Edit',
      'delete': 'Delete',
      'submit': 'Promotion',
      'audit': 'Checked'
    };
    return iconMap[type] || 'View';
  };

  // 是否有增删改查对应实体的入口（opts 可能是 Ref/computed/字面量，统一 unref）
  const canOperate = computed(() => {
    if (opts.canOperate !== undefined) return !!unref(opts.canOperate);
    return !!(o('tableName') || o('formPath'));
  });

  // 判断行按钮是否应该显示
  const shouldShowRowButton = (type, row) => {
    if (type === 'view') return true;
    if (!canOperate.value) return false;
    if (type === 'edit' || type === 'delete') {
      if (hasAuditStatus.value && ['1', '2'].includes(row.audit_status)) {
        return false;
      }
      return true;
    }
    if (type === 'submit') {
      return hasAuditStatus.value && (row.audit_status == '0' || !row.audit_status);
    }
    if (type === 'audit') {
      return hasAuditStatus.value && row.audit_status == '1';
    }
    return true;
  };

  // 处理行按钮操作
  const handleRowAction = (type, row) => {
    switch (type) {
      case 'view':
        handleView(row);
        break;
      case 'edit':
        handleEdit(row);
        break;
      case 'delete':
        handleDelete(row);
        break;
      case 'submit':
        handleSubmit(row);
        break;
      case 'audit':
        handleAudit(row);
        break;
      default:
        // 自定义按钮可以通过事件监听
        emit('custom-action', {
          type,
          row
        });
    }
  };


  // 获取通用写/删接口的主物理表名
  const getActionTableName = () => {
    if (o('tableName')) return o('tableName');
    if (o('formPath')) {
      // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
      const match = o('formPath').match(/\/dynamic\/([a-zA-Z0-9_]+)/);
      if (match && match[1]) return match[1];

      // 如果形式就是表名，直接返回
      if (!o('formPath').includes('/')) return o('formPath');
    }
    return '';
  };

  // 自动补全应用级路由前缀 (低代码多租户应用支持)
  const getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };

  // 解析并格式化表单路径
  const resolveFormPath = (mode, row = {}) => {
    let path = o('formPath');

    // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
    if (!path) {
      if (customDetailRoutePath.value) {
        path = customDetailRoutePath.value;
      } else if (o('tableName')) {
        path = `/dynamic/${o('tableName')}/form`;
      }
    }
    if (!path) return '';

    // 2. 如果只是表名，自动包装为标准的低代码动态路由
    if (!path.includes('/')) {
      path = `/dynamic/${path}/form`;
    }

    // 3. 处理参数占位符替换
    let targetPath = path;
    if (targetPath.includes(':mode')) {
      targetPath = targetPath.replace(':mode', mode);
    }
    if (targetPath.includes(':id') && row.id) {
      targetPath = targetPath.replace(':id', row.id);
    }

    // 4. 若无问号，智能补全基础 Query
    if (!targetPath.includes('?')) {
      if (mode === 'add') {
        targetPath += `?mode=${mode}`;
      } else if (row.id) {
        targetPath += `?id=${row.id}&mode=${mode}`;
      }
    }
    return targetPath;
  };

  // 内置流程统一打开表单
  const openForm = (mode, row = {}) => {
    emit(mode, row);
    const path = resolveFormPath(mode, row);
    if (!path) return;
    if (o('formOpenType') === 'dialog') {
      const rendererPath = path.split('?')[0];
      formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情';
      formDialog.path = rendererPath;
      formDialog.mode = mode;
      formDialog.id = row.id || null;
      formDialog.extraData = o('extraFormData') || {};
      formDialog.open = true;
    } else if (o('formOpenType') === 'router') {
      router.push(getRoutePath(path));
    } else if (o('formOpenType') === '_blank') {
      const resolved = router.resolve(getRoutePath(path));
      window.open(resolved.href, '_blank');
    }
  };

  // 弹窗提交成功后自动回调刷新
  const handleFormSuccess = async recordId => {
    const ed = formDialog.extraData || {};
    // 反向关联绑定：新增模式下，自动在中间表建立主表→子表关联
    if (formDialog.mode === 'add' && recordId && ed._relateMainTable && ed._relateMainId && ed._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: ed._relateMainTable,
            mainId: ed._relateMainId,
            fieldName: ed._relateFieldName,
            relateTable: o('tableName'),
            relateIds: [recordId]
          }
        });
      } catch (e) {
        console.error('绑定反向关联失败:', e);
      }
    }
    formDialog.open = false;
  };

  // 判断是否是需要翻译的选项列
  const isOptionsField = col => {
    if (!col || !col.componentType) return false;
    if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
    return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
  };

  // 选项标签反查与逗号拼接
  const getLabel = (options, value) => {
    if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
    let valArr = value;
    if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try {
        valArr = JSON.parse(value);
      } catch (e) {
        valArr = value;
      }
    }
    const resolve = val => {
      const stack = [...options];
      while (stack.length > 0) {
        const node = stack.pop();
        if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
        if (node.children && node.children.length > 0) stack.push(...node.children);
      }
      return val;
    };
    if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
    return resolve(valArr);
  };

  // 图片预览路径转换
  const getImgPreviewUrl = val => {
    if (!val) return '';
    const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
    const firstFile = val.split(',')[0];
    return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
  };

  // 选项列数据初始化获取（text 用 options，remote 用分类树）
  const loadFieldOptions = async col => {
    const optionType = col.optionType === 'text' ? 'text' : 'remote';
    if (optionType === 'text') {
      if (col.options) {
        try {
          const parsed = JSON.parse(col.options);
          if (Array.isArray(parsed)) {
            fieldOptions[col.columnName] = parsed;
            return;
          }
        } catch (e) {
          const opts = col.options.split(',').map(item => {
            const parts = item.split(':');
            return {
              id: parts[0],
              label: parts[1] || parts[0]
            };
          });
          fieldOptions[col.columnName] = opts;
          return;
        }
      }
      fieldOptions[col.columnName] = [];
      return;
    }
    const categoryTable = getActionTableName() || 'dataService';
    try {
      const res = await request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: {
          categoryType: `${categoryTable}_${col.columnName}`
        }
      });
      if (res.code === 200 && res.data) {
        const rootChildren = res.data[0]?.children || res.data;
        fieldOptions[col.columnName] = Array.isArray(rootChildren) ? rootChildren : [rootChildren];
      }
    } catch (e) {
      console.error(`列表加载字段 ${col.columnName} 下拉选项失败:`, e);
    }
  };

  // 加载模型列表列及查询列配置元数据
  const loadMetadata = async () => {
    loading.value = true;
    try {
      // 1. 若外部有手动配置列及查询参数，直接使用外部配置
      if (o('customColumns')) {
        listColumns.value = o('customColumns');
      }
      if (o('customQueryColumns')) {
        queryColumns.value = o('customQueryColumns');
      }

      // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
      if (o('serviceCode') && (!o('customColumns') || !o('customQueryColumns'))) {
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}/config`,
          method: 'get'
        });
        if (res.code === 200 && res.data) {
          const config = res.data;

          // 解析请求参数绑定为查询项
          if (!o('customQueryColumns') && config.reqParamsJson) {
            try {
              const reqFields = JSON.parse(config.reqParamsJson);
              if (Array.isArray(reqFields)) {
                queryColumns.value = reqFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析请求参数定义 JSON 失败:", e);
            }
          }

          // 解析响应参数绑定为表格列
          if (!o('customColumns') && config.resParamsJson) {
            try {
              const resFields = JSON.parse(config.resParamsJson);
              if (Array.isArray(resFields)) {
                listColumns.value = resFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析响应参数定义 JSON 失败:", e);
            }
          }
        }
      }
      // 3. 传统物理表模式元数据加载
      else if (o('tableName') && !o('serviceCode')) {
        const columnsData = await metadataStore.getBusinessColumns(o('tableName'));
        if (columnsData) {
          columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          if (!o('customQueryColumns')) {
            queryColumns.value = columns.value.filter(col => col.isQuery === 1);
          }
          if (!o('customColumns')) {
            listColumns.value = columns.value.filter(col => col.isList === 1);
          }
        }
      }

      // 提取查询列模型对象初值并绑定
      queryColumns.value.forEach(col => {
        if (queryParams[col.columnName] === undefined) {
          queryParams[col.columnName] = '';
        }
      });


      // 异步加载所有有选项列的字典值
      for (const col of listColumns.value) {
        if (isOptionsField(col)) {
          await loadFieldOptions(col);
        }
      }
      for (const col of queryColumns.value) {
        if (isOptionsField(col) && !fieldOptions[col.columnName]) {
          await loadFieldOptions(col);
        }
      }

      // #region unpack-feature:advanced
      // 初始化高级搜索表单参数
      advancedSearchFields.value.forEach(col => {
        if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
          advancedParams[col.columnName + '_range'] = [];
        } else {
          advancedParams[col.columnName] = '';
        }
      });
      if (hasAuditStatus.value) {
        advancedParams.audit_status = '';
      }
      // #endregion unpack-feature:advanced
    } catch (e) {
      console.error('获取列表配置元数据失败:', e);
    } finally {
      loading.value = false;
    }
  };

  /** 空串/null/undefined 不参与合并，避免盖掉 defaultQueryParams（导航树/外层过滤） */
  const omitEmptyQueryValues = params => {
    const result = {};
    if (!params) return result;
    Object.keys(params).forEach(key => {
      const val = params[key];
      if (val !== '' && val !== null && val !== undefined) {
        result[key] = val;
      }
    });
    return result;
  };

  // 请求数据列表数据
  // 请求参数直接内联，避免局部变量与 handleExport 同名后被 dedupe/优化误删
  const getList = async () => {
    loading.value = true;
    try {
      // A. 数据服务接口模式
      if (o('serviceCode')) {
        const payload = {
          page: queryParams.pageNum,
          perPage: queryParams.pageSize,
          ...o('defaultQueryParams'),
          ...omitEmptyQueryValues(queryParams)
        };
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}`,
          method: 'post',
          data: payload
        });
        if (res.code === 200) {
          const rows = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          dataList.value = rows;
          total.value = res.total || res.data && res.data.total || (Array.isArray(res.data) ? res.data.length : 0) || 0;

          // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
          if (listColumns.value.length === 0 && rows.length > 0) {
            const firstRow = rows[0];
            listColumns.value = Object.keys(firstRow).filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key)).map(key => ({
              columnName: key,
              columnComment: o('labelsMap')[key] || key,
              componentType: 'text'
            }));
          }
        }
      }
      // B. 传统物理表 CRUD 模式
      else if (o('tableName')) {
        const res = await request({
          url: `/lowCode/data/${o('tableName')}/list`,
          method: 'get',
          params: {
            ...o('defaultQueryParams'),
            ...omitEmptyQueryValues(queryParams)
          }
        });
        if (res.code === 200) {
          dataList.value = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || res.data && res.data.total || 0;
        }
      }
    } catch (e) {
      console.error('获取列表数据失败:', e);
    } finally {
      loading.value = false;
    }
  };

  // 行勾选改变事件
  const handleSelectionChange = selection => {
    selectedRows.value = selection;
    emit('selection-change', selection);
  };

  // 判断卡片是否被选中
  const isSelected = row => {
    return selectedRows.value.some(item => item.id === row.id);
  };

  // 卡片点击事件（切换选中状态）
  const handleCardClick = row => {
    const index = selectedRows.value.findIndex(item => item.id === row.id);
    if (index !== -1) {
      // 已选中，取消选中
      selectedRows.value.splice(index, 1);
    } else {
      // 未选中，添加选中
      selectedRows.value.push(row);
    }
    emit('selection-change', [...selectedRows.value]);
    emit('row-click', row);
  };

  // 触发查询
  const handleQuery = () => {
    queryParams.pageNum = 1;
    getList();
  };

  // 重置查询
  const resetQuery = () => {
    queryColumns.value.forEach(col => {
      delete queryParams[col.columnName];
    });
    // #region unpack-feature:advanced
    handleAdvancedReset();
    // #endregion unpack-feature:advanced
    queryParams.pageNum = 1;
    getList();
  };

  // 工具栏/操作列行为抛出
  const handleAdd = () => openForm('add');
  const handleView = row => openForm('view', row);
  const handleEdit = row => openForm('edit', row);
  const handleCopy = row => openForm('copy', row);
  const handleToolbarCopy = () => {
    if (selectedRows.value.length === 1) {
      handleCopy(selectedRows.value[0]);
    }
  };

  // 行数据单条删除逻辑
  const handleDelete = async row => {
    const actionTable = getActionTableName();
    if (!row.id || !actionTable) return;
    try {
      await ElMessageBox.confirm('确认删除该记录吗？此操作不可逆。', '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: `/lowCode/data/${actionTable}/${row.id}`,
        method: 'delete'
      });
      if (res.code === 200) {
        ElMessage.success('删除成功');
        getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('删除单条数据失败:', e);
    }
  };

  // 批量数据删除逻辑
  const handleBatchDelete = async () => {
    const actionTable = getActionTableName();
    if (selectedRows.value.length === 0) {
      ElMessage.warning('请先勾选要删除的数据');
      return;
    }
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法批量删除');
      return;
    }
    const ids = selectedRows.value.map(row => row.id).filter(Boolean);
    try {
      await ElMessageBox.confirm(`确认批量删除选中的 ${ids.length} 条数据吗？`, '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: `/lowCode/data/${actionTable}/batchDelete`,
        method: 'post',
        data: ids
      });
      if (res.code === 200) {
        ElMessage.success('批量删除成功');
        selectedRows.value = [];
        getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('批量删除异常:', e);
    }
  };

  // 导出文件操作
  const handleExport = () => {
    const actionTable = getActionTableName();
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法导出');
      return;
    }
    download(`/lowCode/data/${actionTable}/export`, {
      ...(o('defaultQueryParams') || {}),
      ...omitEmptyQueryValues(queryParams)
    }, `列表_${Date.now()}.xlsx`, {
      method: 'get'
    });
  };

  // 获取自定义详情页信息
  const loadCustomDetailPage = async () => {
    const tableName = getActionTableName();
    if (!tableName) return;
    try {
      const res = await getCustomDetailPage({
        tableName,
        terminalType: 'pc'
      });
      if (res.code === 200 && res.data) {
        customDetailRoutePath.value = res.data;
      }
    } catch (e) {
      console.error('获取自定义详情页配置失败:', e);
    }
  };
  const applyColumnsAfterMeta = async () => {
    queryColumns.value.forEach(col => {
      if (queryParams[col.columnName] === undefined) {
        queryParams[col.columnName] = '';
      }
    });
    for (const col of listColumns.value) {
      if (isOptionsField(col)) {
        await loadFieldOptions(col);
      }
    }
    for (const col of queryColumns.value) {
      if (isOptionsField(col) && !fieldOptions[col.columnName]) {
        await loadFieldOptions(col);
      }
    }
    // #region unpack-feature:advanced
    advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        advancedParams[col.columnName + '_range'] = [];
      } else {
        advancedParams[col.columnName] = '';
      }
    });
    if (hasAuditStatus.value) {
      advancedParams.audit_status = '';
    }
    // #endregion unpack-feature:advanced
  };
  onMounted(async () => {
    const staticColumns = o('staticColumns');
    if (staticColumns && Array.isArray(staticColumns)) {
      loading.value = true;
      try {
        listColumns.value = staticColumns.filter(c => c.isList === 1);
        queryColumns.value = staticColumns.filter(c => c.isQuery === 1);
        columns.value = [...staticColumns];
        await applyColumnsAfterMeta();
      } catch (e) {
        console.error('应用静态列配置失败:', e);
      } finally {
        loading.value = false;
      }
    } else {
      await loadMetadata();
    }
    await getList();
    await loadCustomDetailPage();
  });

  // 监听外层传入默认过滤参数变化
  watch(() => o('defaultQueryParams'), () => {
    handleQuery();
  }, {
    deep: true
  });

  // 解包后共享单例：用 computed 追踪 opts getter（activeField.relate / columnName）
  const boundTableName = computed(() => o('tableName', '') || '');
  const boundInstanceKey = computed(() => {
    const k = o('key');
    return k == null || k === '' ? '' : String(k);
  });
  const reloadListForBind = async () => {
    const staticCols = o('staticColumns');
    if (staticCols && Array.isArray(staticCols)) {
      listColumns.value = staticCols.filter(c => c.isList === 1);
      queryColumns.value = staticCols.filter(c => c.isQuery === 1);
      columns.value = [...staticCols];
      await applyColumnsAfterMeta();
    } else {
      await loadMetadata();
    }
    await getList();
    await loadCustomDetailPage();
  };

  // 嵌套 relate 共享面板：tableName 随 activeTab 变化时重载（解包前靠 :key 重挂载）
  watch(boundTableName, async (table, prev) => {
    if (!table || table === prev) return;
    await reloadListForBind();
  });

  // 对齐解包前 <lc-list :key="list_${columnName}">：字段切换时强制重载元数据+列表
  watch(boundInstanceKey, async (k, prev) => {
    if (!k || k === prev) return;
    await reloadListForBind();
  });

  // customColumns 随 activeField.subColumns 变化（同表不同字段时 tableName 可能不变）
  watch(() => o('customColumns'), async (cols, prev) => {
    if (cols === prev) return;
    if (!boundTableName.value) return;
    await reloadListForBind();
  }, {
    deep: true
  });
  watch(() => o('showSearch'), val => {
    showSearch.value = val;
  });
  watch(() => o('pageSize'), val => {
    queryParams.pageSize = val || 10;
    handleQuery();
  });


  // --- 批量修改功能实现 ---
  const handleBatchSubmit = async () => {
    if (!batchForm.field) {
      ElMessage.warning('请选择要批量修改的字段');
      return;
    }
    if (batchForm.value === undefined || batchForm.value === '') {
      ElMessage.warning('请输入新值');
      return;
    }
    let targetIds = [];
    if (batchForm.scope === 'selected') {
      targetIds = selectedRows.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('请先选择要修改的数据行');
        return;
      }
    } else {
      targetIds = dataList.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('当前列表无数据');
        return;
      }
    }
    batchSubmitting.value = true;
    try {
      const table = getActionTableName();
      if (!table) {
        ElMessage.warning('未配置表名，无法批量修改');
        return;
      }
      const payload = targetIds.map(id => ({
        id,
        [batchForm.field]: batchForm.value
      }));
      const res = await request({
        url: `/lowCode/data/${table}/batch`,
        method: 'put',
        data: payload
      });
      if (res.code === 200) {
        ElMessage.success('批量更新成功');
        showBatchDialog.value = false;
        getList();
      } else {
        ElMessage.error(res.msg || '批量更新失败');
      }
    } catch (e) {
      console.error('批量修改发生异常:', e);
    } finally {
      batchSubmitting.value = false;
    }
  };

  // --- 审核/工作流审批功能实现 ---
  const getModelId = async () => {
    const table = getActionTableName();
    if (!table) return null;
    try {
      const res = await request({
        url: `/lowCode/model/table/info/${table}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        return res.data.id;
      }
    } catch (e) {
      console.error('获取模型信息失败:', e);
    }
    return null;
  };
  const showBatchFlowResult = (res, actionLabel) => {
    if (res.code !== 200) {
      ElMessage.error(res.msg || `${actionLabel}失败`);
      return;
    }
    const result = res.data || {};
    const successCount = result.successCount || 0;
    const failCount = result.failCount || 0;
    if (failCount > 0) {
      ElMessage.warning(`${actionLabel}完成：成功 ${successCount} 条，失败 ${failCount} 条`);
    } else {
      ElMessage.success(`${actionLabel}成功，共 ${successCount} 条`);
    }
    getList();
  };
  const handleSubmit = async row => {
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await getModelId();
      if (!modelId) {
        ElMessage.error('无法获取该低代码模块的模型ID，无法提审');
        return;
      }
      const res = await request({
        url: '/api/lc/flow/submit',
        method: 'post',
        data: {
          modelId,
          recordId: row.id
        }
      });
      if (res.code === 200) {
        ElMessage.success('提交审核成功');
        getList();
      } else {
        ElMessage.error(res.msg || '提交审核失败');
      }
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const handleAudit = row => {
    openForm('audit', row);
  };
  const handleBatchSubmitReview = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“待提交”状态的数据');
      return;
    }
    try {
      await ElMessageBox.confirm(`确认批量提交这 ${rows.length} 条数据进行审核吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await getModelId();
      if (!modelId) {
        ElMessage.error('获取模型ID失败');
        return;
      }
      const res = await request({
        url: '/api/lc/flow/batchSubmit',
        method: 'post',
        data: {
          modelId,
          recordIds: rows.map(r => r.id)
        }
      });
      showBatchFlowResult(res, '批量提审');
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const handleBatchAudit = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '1');
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“审核中”状态的数据');
      return;
    }
    try {
      const modelId = await getModelId();
      if (!modelId) {
        ElMessage.error('获取模型ID失败');
        return;
      }
      const todoRes = await request({
        url: '/flow/execute/toDoPage',
        method: 'get',
        params: {
          pageNum: 1,
          pageSize: 999
        }
      });
      const todoList = todoRes.rows || [];
      const businessIdSet = new Set(rows.map(row => `${modelId}:${row.id}`));
      const taskMap = new Map();
      todoList.forEach(task => {
        if (task.businessId && businessIdSet.has(task.businessId)) {
          taskMap.set(task.businessId, task.id);
        }
      });
      const paramsList = [];
      const missingIds = [];
      rows.forEach(row => {
        const businessId = `${modelId}:${row.id}`;
        const taskId = taskMap.get(businessId);
        if (taskId) {
          paramsList.push({
            modelId,
            recordId: row.id,
            taskId,
            message: '同意',
            data: {}
          });
        } else {
          missingIds.push(row.id);
        }
      });
      if (paramsList.length === 0) {
        ElMessage.warning('未找到对应的待审批任务，请确认您是否拥有该节点的审批权限');
        return;
      }
      const confirmMsg = missingIds.length > 0 ? `共勾选 ${rows.length} 条，可办理 ${paramsList.length} 条（有 ${missingIds.length} 条无待办任务将被跳过），确认批量审核通过吗？` : `确认批量审核通过这 ${paramsList.length} 条数据吗？`;
      await ElMessageBox.confirm(confirmMsg, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: '/api/lc/flow/batchApprove',
        method: 'post',
        data: paramsList
      });
      showBatchFlowResult(res, '批量审核');
    } catch (e) {
      if (e !== 'cancel') {
        console.error(e);
        ElMessage.error('获取待办任务失败或批量审核失败');
      }
    }
  };

  // #region unpack-feature:advanced
  // --- 高级搜索功能实现 ---
  const handleAdvancedQuery = () => {
    advancedSearchFields.value.forEach(col => {
      const rangeVal = advancedParams[col.columnName + '_range'];
      if ((col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) && Array.isArray(rangeVal) && rangeVal.length === 2) {
        queryParams[col.columnName] = `${rangeVal[0]},${rangeVal[1]}`;
      } else if (advancedParams[col.columnName] !== undefined && advancedParams[col.columnName] !== '') {
        queryParams[col.columnName] = advancedParams[col.columnName];
      } else {
        queryParams[col.columnName] = '';
      }
    });
    if (hasAuditStatus.value) {
      if (advancedParams.audit_status !== undefined && advancedParams.audit_status !== '') {
        queryParams.audit_status = advancedParams.audit_status;
      } else {
        queryParams.audit_status = '';
      }
    }
    showAdvancedQuery.value = false;
    queryParams.pageNum = 1;
    getList();
  };
  const handleAdvancedReset = () => {
    advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        advancedParams[col.columnName + '_range'] = [];
      } else {
        advancedParams[col.columnName] = '';
      }
      delete queryParams[col.columnName];
    });
    if (hasAuditStatus.value) {
      advancedParams.audit_status = '';
      delete queryParams.audit_status;
    }
  };
  // #endregion unpack-feature:advanced
  // 模板配置项：解包后绑 lc_lclist_N.xxx，与薄壳裸 props 对齐
  const layoutMode = computed(() => o('layoutMode', 'standard') || 'standard');
  const treeRelationField = computed(() => o('treeRelationField', 'categoryId') || 'categoryId');
  const formOpenType = computed(() => o('formOpenType', 'dialog') || 'dialog');
  const viewType = computed(() => o('viewType', 'card') || 'card');
  const showOperations = computed(() => !!o('showOperations', false));
  const showToolbar = computed(() => o('showToolbar', true) !== false);
  const showPagination = computed(() => o('showPagination', true) !== false);
  // #region unpack-feature:advanced
  const showAdvanced = computed(() => o('showAdvanced', true) !== false);
  // #endregion unpack-feature:advanced
  const extraFormData = computed(() => o('extraFormData', {}) || {});
  const hasCardActions = computed(() => {
    if (opts.hasOperationSlot) return true;
    if (o('showOperations')) return true;
    const buttons = o('rowButtons');
    if (!buttons || !Array.isArray(buttons)) return true;
    return buttons.length > 0;
  });
  return reactive({
    loading,
    showSearch,
    columns,
    dataList,
    total,
    selectedRows,
    queryParams,
    formDialog,
    showBatchDialog,
    batchSubmitting,
    batchForm,
    // #region unpack-feature:advanced
    showAdvancedQuery,
    advancedParams,
    advancedSearchFields,
    // #endregion unpack-feature:advanced
    hasAuditStatus,
    batchFields,
    getBatchFieldCol,
    queryColumns,
    listColumns,
    fieldOptions,
    normalizedRowButtons,
    normalizedToolbarButtons,
    getDefaultLabel,
    getDefaultToolLabel,
    getButtonTypes,
    getButtonType,
    getButtonIcon,
    shouldShowRowButton,
    handleRowAction,
    canOperate,
    layoutMode,
    treeRelationField,
    formOpenType,
    viewType,
    showOperations,
    showToolbar,
    showPagination,
    // #region unpack-feature:advanced
    showAdvanced,
    handleAdvancedQuery,
    handleAdvancedReset,
    // #endregion unpack-feature:advanced
    extraFormData,
    hasCardActions,
    getActionTableName,
    getRoutePath,
    resolveFormPath,
    openForm,
    handleFormSuccess,
    isOptionsField,
    getLabel,
    getImgPreviewUrl,
    loadFieldOptions,
    loadMetadata,
    getList,
    handleSelectionChange,
    isSelected,
    handleCardClick,
    handleQuery,
    resetQuery,
    handleAdd,
    handleView,
    handleEdit,
    handleCopy,
    handleToolbarCopy,
    handleDelete,
    handleBatchDelete,
    handleExport,
    loadCustomDetailPage,
    handleBatchSubmit,
    getModelId,
    handleSubmit,
    handleAudit,
    handleBatchSubmitReview,
    handleBatchAudit,
    customDetailRoutePath,
    reloadFromBind: reloadListForBind
  });
}

const activeStage = ref('create');
const activeBottomTab = ref('todo');
const activeCreateTab = ref('course_info');
const activeRelateTab = ref('cert');
const courseListRef = ref(null);
const progressListRef = ref(null);
const stageList = ref([]);
const handleStageClick = () => {
  // 阶段切换时，子模块页签重置
  activeCreateTab.value = 'course_info';
  activeRelateTab.value = 'cert';
};
const refreshProgress = () => {
  if (progressListRef.value) {
    // lc-list 内部刷新机制，通过 ref 调用暴露的刷新方法（如有）
    // 若无暴露方法，可通过改变 defaultQueryParams 触发刷新
    progressListRef.value.$forceUpdate && progressListRef.value.$forceUpdate();
  }
};

// --- 解包自 lc-todo-list 实例 1 ---
const lc_lctodolist_1_prop_simple = computed(() => __unpackNormalizeProp("simple", true))
const lc_lctodolist_1_prop_tableName = ref('')
const {
  proxy: lc_lctodolist_1_proxy
} = getCurrentInstance();
const {
  flow_status: lc_lctodolist_1_flow_status,
  activity_status: lc_lctodolist_1_activity_status
} = lc_lctodolist_1_proxy.useDict('flow_status', 'activity_status');
const lc_lctodolist_1_loading = ref(false);
const lc_lctodolist_1_flowChart = ref(false);
const lc_lctodolist_1_insId = ref(null);
const lc_lctodolist_1_total = ref(0);
const lc_lctodolist_1_instanceList = ref([]);
const lc_lctodolist_1_approve = shallowRef(null);
const lc_lctodolist_1_taskId = ref('');
const lc_lctodolist_1_businessId = ref('');
const lc_lctodolist_1_formPath = ref('');
const lc_lctodolist_1_showAnyNode = ref(false);
const lc_lctodolist_1_queryFormRef = ref(null);
const lc_lctodolist_1_queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  nodeName: null,
  flowStatus: null,
  approver: null,
  createTime: null
});
const lc_lctodolist_1_form = reactive({
  assigneePermission: []
});
const lc_lctodolist_1_dialogTitle = ref('');
const lc_lctodolist_1_postParams = ref({});
const lc_lctodolist_1_userVisible = ref(false);
const lc_lctodolist_1_parseTime = time => {
  if (!time) return '';
  return lc_lctodolist_1_proxy.parseTime ? lc_lctodolist_1_proxy.parseTime(time) : time;
};
const lc_lctodolist_1_getList = () => {
  lc_lctodolist_1_loading.value = true;
  lc_lctodolist_1_queryParams.bizData = lc_lctodolist_1_prop_tableName.value || undefined;
  flowApi.toDoPage(lc_lctodolist_1_queryParams).then(response => {
    lc_lctodolist_1_instanceList.value = response.rows || [];
    lc_lctodolist_1_total.value = response.total || 0;
    lc_lctodolist_1_loading.value = false;
    // 解包后/首屏：当前无选中时默认办理第一条，避免右侧审批区空白
    const first = lc_lctodolist_1_instanceList.value[0];
    const stillSelected = lc_lctodolist_1_taskId.value && lc_lctodolist_1_instanceList.value.some(item => item.id === lc_lctodolist_1_taskId.value);
    if (first && !stillSelected) {
      lc_lctodolist_1_handle(first, false);
    }
  }).catch(() => {
    lc_lctodolist_1_loading.value = false;
  });
};
const lc_lctodolist_1_handleQuery = () => {
  lc_lctodolist_1_queryParams.pageNum = 1;
  lc_lctodolist_1_getList();
};
const lc_lctodolist_1_resetQuery = () => {
  lc_lctodolist_1_proxy.resetForm('queryFormRef');
  lc_lctodolist_1_handleQuery();
};
const lc_lctodolist_1_modules = import.meta.glob('../../../**/*.vue');
const lc_lctodolist_1_handle = (row, showAnyNodeVal) => {
  lc_lctodolist_1_taskId.value = row.id;
  lc_lctodolist_1_businessId.value = row.businessId;
  lc_lctodolist_1_showAnyNode.value = showAnyNodeVal;
  if (!row.formPath) {
    row.formPath = 'system/leave/approve.vue';
  }
  if (row.businessId && row.businessId.includes(':')) {
    lc_lctodolist_1_formPath.value = row.formPath;
    lc_lctodolist_1_approve.value = defineAsyncComponent(() => import('@/views/pc/lowCode/approve/index.vue'));
  } else if (row.formCustom === 'N') {
    const path = `../../../${row.formPath}`;
    if (lc_lctodolist_1_modules[path]) {
      lc_lctodolist_1_approve.value = defineAsyncComponent(lc_lctodolist_1_modules[path]);
    }
  } else if (row.formCustom === 'Y') {
    lc_lctodolist_1_formPath.value = row.formPath;
    lc_lctodolist_1_approve.value = defineAsyncComponent(() => import('@/views/pc/form/definition/formDialog.vue'));
  }
};
const lc_lctodolist_1_toFlowImage = instanceId => {
  lc_lctodolist_1_insId.value = instanceId;
  lc_lctodolist_1_flowChart.value = true;
};
const lc_lctodolist_1_transferShow = (row, title) => {
  lc_lctodolist_1_form.assigneePermission = null;
  lc_lctodolist_1_taskId.value = row.id;
  lc_lctodolist_1_dialogTitle.value = title;
  flowApi.getTaskById(lc_lctodolist_1_taskId.value).then(res => {
    lc_lctodolist_1_form.assigneePermission = res.data.assigneePermission ? res.data.assigneePermission.split(',') : [];
  });
  lc_lctodolist_1_userVisible.value = true;
  let operatorTypeObj = {
    '转办': '1',
    '加签': '6',
    '委派': '3',
    '减签': '7'
  };
  lc_lctodolist_1_postParams.value = {
    taskId: row.id,
    operatorType: operatorTypeObj[title]
  };
};
const lc_lctodolist_1_handleUserSelect = checkedItemList => {
  lc_lctodolist_1_form.assigneePermission = checkedItemList.map(e => e.userId);
  let assigneePermission = JSON.parse(JSON.stringify(lc_lctodolist_1_form.assigneePermission));
  let operatorTypeObj = {
    '转办': '2',
    '加签': '6',
    '委派': '3',
    '减签': '7'
  };
  flowApi.interactiveType(lc_lctodolist_1_taskId.value, Array.isArray(assigneePermission) ? assigneePermission.join(',') : assigneePermission, operatorTypeObj[lc_lctodolist_1_dialogTitle.value]).then(() => {
    lc_lctodolist_1_proxy.$modal.msgSuccess(`${lc_lctodolist_1_dialogTitle.value}成功`);
    lc_lctodolist_1_getList();
  });
};
const lc_lctodolist_1_toActive = instanceId => {
  lc_lctodolist_1_proxy.$modal.confirm('是否确认激活流程编号为"' + instanceId + '"的数据项？').then(() => {
    return active(instanceId);
  }).then(() => {
    lc_lctodolist_1_getList();
    lc_lctodolist_1_proxy.$modal.msgSuccess('激活成功');
  }).catch(() => {});
};
const lc_lctodolist_1_toUnActive = instanceId => {
  lc_lctodolist_1_proxy.$modal.confirm('是否确认挂起流程编号为"' + instanceId + '"的数据项？').then(() => {
    return unActive(instanceId);
  }).then(() => {
    lc_lctodolist_1_getList();
    lc_lctodolist_1_proxy.$modal.msgSuccess('挂起成功');
  }).catch(() => {});
};
onMounted(() => {
  lc_lctodolist_1_getList();
});

// --- 解包自 lc-message-list 实例 1 ---
const lc_lcmessagelist_1_prop_simple = ref(false)
defineEmits(['viewAll']);
const {
  proxy: lc_lcmessagelist_1_proxy
} = getCurrentInstance();

// ---- 完整模式 ----
const lc_lcmessagelist_1_loading = ref(false);
const lc_lcmessagelist_1_total = ref(0);
const lc_lcmessagelist_1_messageList = ref([]);
const lc_lcmessagelist_1_detailDialogVisible = ref(false);
const lc_lcmessagelist_1_currentMessage = ref(null);
const lc_lcmessagelist_1_queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  readFlag: '0'
});

// ---- 简易模式 ----
const lc_lcmessagelist_1_popoverVisible = ref(false);
const lc_lcmessagelist_1_simpleLoading = ref(false);
const lc_lcmessagelist_1_simpleMessageList = ref([]);
const lc_lcmessagelist_1_unreadCount = ref(0);
const lc_lcmessagelist_1_messageTypeMap = {
  '1': {
    label: '系统通知',
    tagType: 'info'
  },
  '2': {
    label: '公告',
    tagType: 'warning'
  },
  '3': {
    label: '消息',
    tagType: 'primary'
  },
  '4': {
    label: '提醒',
    tagType: 'success'
  }
};
const lc_lcmessagelist_1_getMessageTypeLabel = type => {
  return lc_lcmessagelist_1_messageTypeMap[type]?.label || type || '未知';
};
const lc_lcmessagelist_1_getMessageTypeTagType = type => {
  return lc_lcmessagelist_1_messageTypeMap[type]?.tagType || 'info';
};
const lc_lcmessagelist_1_parseTime = time => {
  if (!time) return '';
  return lc_lcmessagelist_1_proxy.parseTime ? lc_lcmessagelist_1_proxy.parseTime(time) : time;
};
const lc_lcmessagelist_1_getList = () => {
  lc_lcmessagelist_1_loading.value = true;
  messageApi.listInbox(lc_lcmessagelist_1_queryParams).then(response => {
    lc_lcmessagelist_1_messageList.value = response.rows || [];
    lc_lcmessagelist_1_total.value = response.total || 0;
    lc_lcmessagelist_1_loading.value = false;
  }).catch(() => {
    lc_lcmessagelist_1_loading.value = false;
  });
};
const lc_lcmessagelist_1_handleView = row => {
  lc_lcmessagelist_1_currentMessage.value = row;
  lc_lcmessagelist_1_detailDialogVisible.value = true;
  if (!row.readFlag) {
    lc_lcmessagelist_1_handleMarkRead(row);
  }
};
const lc_lcmessagelist_1_handleMarkRead = row => {
  messageApi.markAsRead([row.id]).then(() => {
    lc_lcmessagelist_1_proxy.$modal.msgSuccess('标记成功');
    lc_lcmessagelist_1_getList();
  });
};

// ---- 简易模式方法 ----
const lc_lcmessagelist_1_fetchUnreadCount = () => {
  messageApi.listInbox({
    pageNum: 1,
    pageSize: 1,
    readFlag: '0'
  }).then(response => {
    lc_lcmessagelist_1_unreadCount.value = response.total || 0;
  });
};
const lc_lcmessagelist_1_fetchSimpleMessages = () => {
  lc_lcmessagelist_1_simpleLoading.value = true;
  messageApi.listInbox({
    pageNum: 1,
    pageSize: 10,
    readFlag: '0'
  }).then(response => {
    lc_lcmessagelist_1_simpleMessageList.value = response.rows || [];
    lc_lcmessagelist_1_unreadCount.value = response.total || 0;
    lc_lcmessagelist_1_simpleLoading.value = false;
  }).catch(() => {
    lc_lcmessagelist_1_simpleLoading.value = false;
  });
};
const lc_lcmessagelist_1_handleSimpleView = row => {
  lc_lcmessagelist_1_currentMessage.value = row;
  lc_lcmessagelist_1_detailDialogVisible.value = true;
  if (!row.readFlag) {
    messageApi.markAsRead([row.id]).then(() => {
      lc_lcmessagelist_1_fetchSimpleMessages();
    });
  }
};
const lc_lcmessagelist_1_handleMarkAllRead = () => {
  messageApi.markAllRead().then(() => {
    lc_lcmessagelist_1_proxy.$modal.msgSuccess('全部标记为已读');
    lc_lcmessagelist_1_fetchSimpleMessages();
  });
};

// 展开 popover 时加载消息列表
watch(lc_lcmessagelist_1_popoverVisible, visible => {
  if (visible) {
    lc_lcmessagelist_1_fetchSimpleMessages();
  }
});
onMounted(() => {
  if (lc_lcmessagelist_1_prop_simple.value) {
    lc_lcmessagelist_1_fetchUnreadCount();
  } else {
    lc_lcmessagelist_1_getList();
  }
});

// --- 解包自 lc-button 实例 1 ---
const lc_lcbutton_1_prop_name = ref("新增课程")
const lc_lcbutton_1_prop_link = computed(() => __unpackNormalizeProp("link", `/dynamic/lc_kcxx/form?mode=add`))
const lc_lcbutton_1_prop_type = ref("primary")
const lc_lcbutton_1_prop_icon = ref("Plus")
const lc_lcbutton_1_prop_plain = ref(false)
const lc_lcbutton_1_prop_round = ref(false)
const lc_lcbutton_1_prop_circle = ref(false)
const lc_lcbutton_1_prop_size = ref('')
const lc_lcbutton_1_prop_disabled = ref(false)
const lc_lcbutton_1_prop_loading = ref(false)
const lc_lcbutton_1_prop_autofocus = ref(false)
const lc_lcbutton_1_prop_nativeType = ref('button')
const lc_lcbutton_1_router = useRouter();
const lc_lcbutton_1_iconComponent = computed(() => {
  if (!lc_lcbutton_1_prop_icon.value) return undefined;
  const iconName = lc_lcbutton_1_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_1_prop_icon.value];
});
const lc_lcbutton_1_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};
const lc_lcbutton_1_handleClick = event => {
  if (lc_lcbutton_1_prop_link.value) {
    const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_1_prop_link.value);
    if (isExternal) {
      window.open(lc_lcbutton_1_prop_link.value, '_blank');
    } else {
      lc_lcbutton_1_router.push(lc_lcbutton_1_getRoutePath(lc_lcbutton_1_prop_link.value));
    }
  } else {
    /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
  }
};

// --- 解包自 lc-button 实例 2 ---
const lc_lcbutton_2_prop_name = ref("提交申请")
const lc_lcbutton_2_prop_link = computed(() => __unpackNormalizeProp("link", `/dynamic/lc_kcsq/form?mode=add`))
const lc_lcbutton_2_prop_type = ref("primary")
const lc_lcbutton_2_prop_icon = ref("DocumentAdd")
const lc_lcbutton_2_prop_plain = ref(false)
const lc_lcbutton_2_prop_round = ref(false)
const lc_lcbutton_2_prop_circle = ref(false)
const lc_lcbutton_2_prop_size = ref('')
const lc_lcbutton_2_prop_disabled = ref(false)
const lc_lcbutton_2_prop_loading = ref(false)
const lc_lcbutton_2_prop_autofocus = ref(false)
const lc_lcbutton_2_prop_nativeType = ref('button')
const lc_lcbutton_2_router = useRouter();
const lc_lcbutton_2_iconComponent = computed(() => {
  if (!lc_lcbutton_2_prop_icon.value) return undefined;
  const iconName = lc_lcbutton_2_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_2_prop_icon.value];
});
const lc_lcbutton_2_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};
const lc_lcbutton_2_handleClick = event => {
  if (lc_lcbutton_2_prop_link.value) {
    const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_2_prop_link.value);
    if (isExternal) {
      window.open(lc_lcbutton_2_prop_link.value, '_blank');
    } else {
      lc_lcbutton_2_router.push(lc_lcbutton_2_getRoutePath(lc_lcbutton_2_prop_link.value));
    }
  } else {
    /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
  }
};

// --- 解包自 lc-button 实例 3 ---
const lc_lcbutton_3_prop_name = ref("刷新进度")
const lc_lcbutton_3_prop_link = ref("/dynamic/lc_kcxx/list")
const lc_lcbutton_3_prop_type = ref("primary")
const lc_lcbutton_3_prop_icon = ref("Refresh")
const lc_lcbutton_3_prop_plain = ref(false)
const lc_lcbutton_3_prop_round = ref(false)
const lc_lcbutton_3_prop_circle = ref(false)
const lc_lcbutton_3_prop_size = ref('')
const lc_lcbutton_3_prop_disabled = ref(false)
const lc_lcbutton_3_prop_loading = ref(false)
const lc_lcbutton_3_prop_autofocus = ref(false)
const lc_lcbutton_3_prop_nativeType = ref('button')
const lc_lcbutton_3_router = useRouter();
const lc_lcbutton_3_iconComponent = computed(() => {
  if (!lc_lcbutton_3_prop_icon.value) return undefined;
  const iconName = lc_lcbutton_3_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_3_prop_icon.value];
});
const lc_lcbutton_3_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};
const lc_lcbutton_3_handleClick = event => {
  if (lc_lcbutton_3_prop_link.value) {
    const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_3_prop_link.value);
    if (isExternal) {
      window.open(lc_lcbutton_3_prop_link.value, '_blank');
    } else {
      lc_lcbutton_3_router.push(lc_lcbutton_3_getRoutePath(lc_lcbutton_3_prop_link.value));
    }
  } else {
    /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
  }
};

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1 = createLcListRuntime({
  instanceId: "lc_lclist_1",
  tableName: "lc_kcxx",
  viewType: "card",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", ['add']) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", ['edit', 'delete']) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-list 实例 2 ---
const lc_lclist_2 = createLcListRuntime({
  instanceId: "lc_lclist_2",
  tableName: "lc_kczj",
  viewType: "table",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", ['add']) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", ['edit', 'delete']) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-list 实例 3 ---
const lc_lclist_3 = createLcListRuntime({
  instanceId: "lc_lclist_3",
  tableName: "lc_kcxx",
  viewType: "card",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", []) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", []) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-list 实例 4 ---
const lc_lclist_4 = createLcListRuntime({
  instanceId: "lc_lclist_4",
  tableName: "lc_kcxx",
  viewType: "table",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", []) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", []) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-list 实例 5 ---
const lc_lclist_5 = createLcListRuntime({
  instanceId: "lc_lclist_5",
  tableName: "lc_kcsq",
  viewType: "table",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", ['add']) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", ['view']) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-list 实例 6 ---
const lc_lclist_6 = createLcListRuntime({
  instanceId: "lc_lclist_6",
  tableName: "lc_kcxxjd",
  viewType: "table",
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", []) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", ['view']) },
  formOpenType: "dialog",
  router: useRouter(),
  hasOperationSlot: false
})

// --- 解包自 lc-stats 实例 1 ---
const lc_lcstats_1_prop_serviceCode = ref("api_stats_overview")
const lc_lcstats_1_prop_params = ref((() => ({}))())
const lc_lcstats_1_prop_layout = ref("grid")
const lc_lcstats_1_prop_cols = computed(() => __unpackNormalizeProp("cols", 4))
const lc_lcstats_1_prop_gutter = ref(20)
const lc_lcstats_1_prop_title = ref('')
const lc_lcstats_1_prop_unit = ref('')
const lc_lcstats_1_prop_valueKey = ref('')
const lc_lcstats_1_prop_labelsMap = ref((() => ({}))())
const lc_lcstats_1_prop_defaultIcon = ref('')
const lc_lcstats_1_prop_theme = ref("gradient")
const lc_lcstats_1_prop_icon = ref('')
const {
  CaretTop: lc_lcstats_1_CaretTop,
  CaretBottom: lc_lcstats_1_CaretBottom
} = ElementPlusIconsVue;
const lc_lcstats_1_loading = ref(false);
const lc_lcstats_1_rawData = ref([]);
const lc_lcstats_1_statsList = ref([]);

// 从 element-plus/icons-vue 中解析图标组件名
const lc_lcstats_1_resolveIconComponent = iconName => {
  if (!iconName) return null;
  // 移除可能存在的 el-icon- 前缀，兼容旧数据格式
  const cleanName = iconName.replace(/^el-icon-/, '');
  // 尝试做首字母大写匹配
  const pascalName = cleanName.charAt(0).toUpperCase() + cleanName.slice(1);
  return ElementPlusIconsVue[pascalName] || ElementPlusIconsVue[cleanName] || null;
};
const lc_lcstats_1_singleValue = computed(() => {
  if (lc_lcstats_1_rawData.value.length === 0) return '--';
  const row = lc_lcstats_1_rawData.value[0];
  if (lc_lcstats_1_prop_valueKey.value && row[lc_lcstats_1_prop_valueKey.value] !== undefined) {
    return row[lc_lcstats_1_prop_valueKey.value];
  }
  // 默认提取首个数字型字段
  for (const key in row) {
    if (typeof row[key] === 'number' || !isNaN(Number(row[key]))) {
      return row[key];
    }
  }
  const keys = Object.keys(row);
  return keys.length > 0 ? row[keys[0]] : 0;
});

// 使用 labelsMap 生成占位卡片（数据获取失败时的回退方案）
const lc_lcstats_1_generateFallbackCards = () => {
  const map = lc_lcstats_1_prop_labelsMap.value;
  if (!map || Object.keys(map).length === 0) {
    lc_lcstats_1_statsList.value = [];
    return;
  }
  lc_lcstats_1_statsList.value = Object.entries(map).map(([key, label]) => ({
    title: label,
    value: '--',
    unit: '',
    icon: '',
    trend: undefined,
    trendDirection: undefined
  }));
};

// 执行数据服务获取
const lc_lcstats_1_fetchData = async () => {
  if (!lc_lcstats_1_prop_serviceCode.value) return;
  lc_lcstats_1_loading.value = true;
  try {
    const res = await request({
      url: `/api/lc/data-service/${lc_lcstats_1_prop_serviceCode.value}`,
      method: 'post',
      data: lc_lcstats_1_prop_params.value
    });
    if (res.code === 200 && Array.isArray(res.data) && res.data.length > 0) {
      lc_lcstats_1_rawData.value = res.data;
      lc_lcstats_1_processData(res.data);
    } else {
      lc_lcstats_1_rawData.value = [];
      lc_lcstats_1_generateFallbackCards();
    }
  } catch (e) {
    console.error('Fetch stats data failed:', e);
    lc_lcstats_1_rawData.value = [];
    lc_lcstats_1_generateFallbackCards();
  } finally {
    lc_lcstats_1_loading.value = false;
  }
};

// 核心数据适配算法
const lc_lcstats_1_processData = data => {
  if (!data || data.length === 0) {
    lc_lcstats_1_statsList.value = [];
    return;
  }

  // 1. 判断是否是多行数据指标模式（即每一行作为一个指标：要求包含名称和数值列）
  const firstRow = data[0];
  const titleField = ['title', 'label', 'name'].find(key => firstRow[key] !== undefined);
  const valueField = ['value', 'amount', 'count', 'num'].find(key => firstRow[key] !== undefined);
  if (data.length > 1 && titleField && valueField) {
    lc_lcstats_1_statsList.value = data.map(item => ({
      title: item[titleField],
      value: item[valueField],
      unit: item.unit || '',
      icon: item.icon || '',
      trend: item.trend,
      trendDirection: item.trendDirection || (item.trend >= 0 ? 'up' : 'down')
    }));
    return;
  }

  // 2. 否则按单行多列映射模式（解析首行记录的所有键值属性）
  const formatted = [];
  for (const key in firstRow) {
    if (['id', 'createTime', 'updateTime', 'delFlag'].includes(key)) continue;
    const label = lc_lcstats_1_prop_labelsMap.value[key] || key;
    const val = firstRow[key];
    if (typeof val === 'number' || !isNaN(Number(val))) {
      // 提取附加的趋势列，如对于字段 activeNum 匹配 activeNumTrend 和 activeNumTrendDirection
      const trendVal = firstRow[`${key}Trend`];
      const trendDir = firstRow[`${key}TrendDirection`] || (trendVal >= 0 ? 'up' : 'down');
      formatted.push({
        title: label,
        value: val,
        unit: firstRow[`${key}Unit`] || '',
        icon: firstRow[`${key}Icon`] || '',
        trend: trendVal,
        trendDirection: trendDir
      });
    }
  }
  lc_lcstats_1_statsList.value = formatted;
};
onMounted(() => {
  lc_lcstats_1_fetchData();
});
watch(() => lc_lcstats_1_prop_params.value, () => {
  lc_lcstats_1_fetchData();
}, {
  deep: true
});
watch(() => lc_lcstats_1_prop_serviceCode.value, () => {
  lc_lcstats_1_fetchData();
});

// --- 解包自 lc-chart 实例 1 ---
const lc_lcchart_1_prop_serviceCode = ref("api_chart_completion_compare")
const lc_lcchart_1_prop_params = ref((() => ({}))())
const lc_lcchart_1_prop_chartType = ref("bar")
const lc_lcchart_1_prop_chartTitle = ref("各课程学习完成率对比")
const lc_lcchart_1_prop_height = ref("350px")
const lc_lcchart_1_prop_labelsMap = ref((() => ({}))())
const lc_lcchart_1_prop_chartOptions = ref((() => ({}))())
const lc_lcchart_1_loading = ref(false);
const lc_lcchart_1_chartRef = ref(null);
let lc_lcchart_1_chartInstance = null;

// 深层合并两个对象（辅助函数，用来合并 option）
const lc_lcchart_1_deepMerge = (target, source) => {
  if (!source) return target;
  const merged = {
    ...target
  };
  for (const key in source) {
    if (source[key] && typeof source[key] === 'object' && !Array.isArray(source[key])) {
      merged[key] = lc_lcchart_1_deepMerge(merged[key] || {}, source[key]);
    } else {
      merged[key] = source[key];
    }
  }
  return merged;
};

// 获取图表数据
const lc_lcchart_1_fetchData = async () => {
  if (!lc_lcchart_1_prop_serviceCode.value) return;
  lc_lcchart_1_loading.value = true;
  try {
    const res = await request({
      url: `/api/lc/data-service/${lc_lcchart_1_prop_serviceCode.value}`,
      method: 'post',
      data: lc_lcchart_1_prop_params.value
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      lc_lcchart_1_renderChart(res.data);
    }
  } catch (e) {
    console.error('Fetch chart data failed:', e);
  } finally {
    lc_lcchart_1_loading.value = false;
  }
};

// 执行图表渲染
const lc_lcchart_1_renderChart = data => {
  if (!lc_lcchart_1_chartRef.value) return;
  if (!lc_lcchart_1_chartInstance) {
    lc_lcchart_1_chartInstance = echarts.init(lc_lcchart_1_chartRef.value);
  }
  if (!data || data.length === 0) {
    lc_lcchart_1_chartInstance.setOption({
      title: {
        text: '暂无数据',
        x: 'center',
        y: 'center',
        textStyle: {
          color: '#909399',
          fontWeight: 'normal',
          fontSize: 14
        }
      }
    }, true);
    return;
  }
  const option = lc_lcchart_1_generateOption(data);
  const finalOption = lc_lcchart_1_deepMerge(option, lc_lcchart_1_prop_chartOptions.value);
  lc_lcchart_1_chartInstance.setOption(finalOption, true);
};

// 核心自适应 ECharts 配置项生成算法
const lc_lcchart_1_generateOption = data => {
  const firstRow = data[0];

  // 筛选提取分类维度（X轴）和数值度量（Y轴/Series）
  const dimensionKeys = [];
  const valueKeys = [];
  for (const key in firstRow) {
    if (['id', 'createTime', 'updateTime', 'delFlag'].includes(key)) continue;
    const val = firstRow[key];
    if (typeof val === 'number' || !isNaN(Number(val)) && val !== '') {
      valueKeys.push(key);
    } else if (typeof val === 'string') {
      dimensionKeys.push(key);
    }
  }
  const dimKey = dimensionKeys[0] || '';

  // 1. 饼图/环形图结构自适应生成
  if (lc_lcchart_1_prop_chartType.value === 'pie') {
    const pieData = data.map(item => {
      const name = dimKey ? item[dimKey] : '数据项';
      const valField = valueKeys[0] || Object.keys(item)[0];
      return {
        name: name,
        value: Number(item[valField]) || 0
      };
    });
    return {
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      legend: {
        bottom: '2%',
        left: 'center',
        itemWidth: 10,
        itemHeight: 10
      },
      series: [{
        type: 'pie',
        radius: ['45%', '70%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 15,
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: pieData
      }]
    };
  }

  // 2. 折线图/柱状图结构自适应生成
  const xData = data.map((item, index) => dimKey ? item[dimKey] : `第 ${index + 1} 项`);
  const series = valueKeys.map(valKey => {
    const seriesData = data.map(item => Number(item[valKey]) || 0);
    const labelName = lc_lcchart_1_prop_labelsMap.value[valKey] || valKey;
    return {
      name: labelName,
      type: lc_lcchart_1_prop_chartType.value,
      smooth: lc_lcchart_1_prop_chartType.value === 'line',
      // 折线图默认平滑
      data: seriesData,
      barMaxWidth: 25,
      // 柱体最大宽度优化
      itemStyle: lc_lcchart_1_prop_chartType.value === 'line' ? {} : {
        borderRadius: [4, 4, 0, 0] // 柱体上端圆角
      }
    };
  });
  const legendData = valueKeys.map(valKey => lc_lcchart_1_prop_labelsMap.value[valKey] || valKey);
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: legendData,
      top: '2%'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '5%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: lc_lcchart_1_prop_chartType.value === 'bar',
      data: xData,
      axisLabel: {
        interval: 'auto',
        rotate: xData.length > 8 ? 30 : 0
      }
    },
    yAxis: {
      type: 'value'
    },
    series: series
  };
};
const lc_lcchart_1_handleResize = () => {
  if (lc_lcchart_1_chartInstance) {
    lc_lcchart_1_chartInstance.resize();
  }
};
onMounted(() => {
  lc_lcchart_1_fetchData();
  window.addEventListener('resize', lc_lcchart_1_handleResize);
});
onUnmounted(() => {
  window.removeEventListener('resize', lc_lcchart_1_handleResize);
  if (lc_lcchart_1_chartInstance) {
    lc_lcchart_1_chartInstance.dispose();
    lc_lcchart_1_chartInstance = null;
  }
});
watch(() => lc_lcchart_1_prop_params.value, () => {
  lc_lcchart_1_fetchData();
}, {
  deep: true
});
watch(() => [lc_lcchart_1_prop_serviceCode.value, lc_lcchart_1_prop_chartType.value], () => {
  nextTick(() => {
    lc_lcchart_1_fetchData();
  });
});

// --- 解包自 lc-chart 实例 2 ---
const lc_lcchart_2_prop_serviceCode = ref("api_chart_study_duration_dist")
const lc_lcchart_2_prop_params = ref((() => ({}))())
const lc_lcchart_2_prop_chartType = ref("pie")
const lc_lcchart_2_prop_chartTitle = ref("学员学习时长分布")
const lc_lcchart_2_prop_height = ref("350px")
const lc_lcchart_2_prop_labelsMap = ref((() => ({}))())
const lc_lcchart_2_prop_chartOptions = ref((() => ({}))())
const lc_lcchart_2_loading = ref(false);
const lc_lcchart_2_chartRef = ref(null);
let lc_lcchart_2_chartInstance = null;

// 深层合并两个对象（辅助函数，用来合并 option）
const lc_lcchart_2_deepMerge = (target, source) => {
  if (!source) return target;
  const merged = {
    ...target
  };
  for (const key in source) {
    if (source[key] && typeof source[key] === 'object' && !Array.isArray(source[key])) {
      merged[key] = lc_lcchart_2_deepMerge(merged[key] || {}, source[key]);
    } else {
      merged[key] = source[key];
    }
  }
  return merged;
};

// 获取图表数据
const lc_lcchart_2_fetchData = async () => {
  if (!lc_lcchart_2_prop_serviceCode.value) return;
  lc_lcchart_2_loading.value = true;
  try {
    const res = await request({
      url: `/api/lc/data-service/${lc_lcchart_2_prop_serviceCode.value}`,
      method: 'post',
      data: lc_lcchart_2_prop_params.value
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      lc_lcchart_2_renderChart(res.data);
    }
  } catch (e) {
    console.error('Fetch chart data failed:', e);
  } finally {
    lc_lcchart_2_loading.value = false;
  }
};

// 执行图表渲染
const lc_lcchart_2_renderChart = data => {
  if (!lc_lcchart_2_chartRef.value) return;
  if (!lc_lcchart_2_chartInstance) {
    lc_lcchart_2_chartInstance = echarts.init(lc_lcchart_2_chartRef.value);
  }
  if (!data || data.length === 0) {
    lc_lcchart_2_chartInstance.setOption({
      title: {
        text: '暂无数据',
        x: 'center',
        y: 'center',
        textStyle: {
          color: '#909399',
          fontWeight: 'normal',
          fontSize: 14
        }
      }
    }, true);
    return;
  }
  const option = lc_lcchart_2_generateOption(data);
  const finalOption = lc_lcchart_2_deepMerge(option, lc_lcchart_2_prop_chartOptions.value);
  lc_lcchart_2_chartInstance.setOption(finalOption, true);
};

// 核心自适应 ECharts 配置项生成算法
const lc_lcchart_2_generateOption = data => {
  const firstRow = data[0];

  // 筛选提取分类维度（X轴）和数值度量（Y轴/Series）
  const dimensionKeys = [];
  const valueKeys = [];
  for (const key in firstRow) {
    if (['id', 'createTime', 'updateTime', 'delFlag'].includes(key)) continue;
    const val = firstRow[key];
    if (typeof val === 'number' || !isNaN(Number(val)) && val !== '') {
      valueKeys.push(key);
    } else if (typeof val === 'string') {
      dimensionKeys.push(key);
    }
  }
  const dimKey = dimensionKeys[0] || '';

  // 1. 饼图/环形图结构自适应生成
  if (lc_lcchart_2_prop_chartType.value === 'pie') {
    const pieData = data.map(item => {
      const name = dimKey ? item[dimKey] : '数据项';
      const valField = valueKeys[0] || Object.keys(item)[0];
      return {
        name: name,
        value: Number(item[valField]) || 0
      };
    });
    return {
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      legend: {
        bottom: '2%',
        left: 'center',
        itemWidth: 10,
        itemHeight: 10
      },
      series: [{
        type: 'pie',
        radius: ['45%', '70%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 15,
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: pieData
      }]
    };
  }

  // 2. 折线图/柱状图结构自适应生成
  const xData = data.map((item, index) => dimKey ? item[dimKey] : `第 ${index + 1} 项`);
  const series = valueKeys.map(valKey => {
    const seriesData = data.map(item => Number(item[valKey]) || 0);
    const labelName = lc_lcchart_2_prop_labelsMap.value[valKey] || valKey;
    return {
      name: labelName,
      type: lc_lcchart_2_prop_chartType.value,
      smooth: lc_lcchart_2_prop_chartType.value === 'line',
      // 折线图默认平滑
      data: seriesData,
      barMaxWidth: 25,
      // 柱体最大宽度优化
      itemStyle: lc_lcchart_2_prop_chartType.value === 'line' ? {} : {
        borderRadius: [4, 4, 0, 0] // 柱体上端圆角
      }
    };
  });
  const legendData = valueKeys.map(valKey => lc_lcchart_2_prop_labelsMap.value[valKey] || valKey);
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: legendData,
      top: '2%'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '5%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: lc_lcchart_2_prop_chartType.value === 'bar',
      data: xData,
      axisLabel: {
        interval: 'auto',
        rotate: xData.length > 8 ? 30 : 0
      }
    },
    yAxis: {
      type: 'value'
    },
    series: series
  };
};
const lc_lcchart_2_handleResize = () => {
  if (lc_lcchart_2_chartInstance) {
    lc_lcchart_2_chartInstance.resize();
  }
};
onMounted(() => {
  lc_lcchart_2_fetchData();
  window.addEventListener('resize', lc_lcchart_2_handleResize);
});
onUnmounted(() => {
  window.removeEventListener('resize', lc_lcchart_2_handleResize);
  if (lc_lcchart_2_chartInstance) {
    lc_lcchart_2_chartInstance.dispose();
    lc_lcchart_2_chartInstance = null;
  }
});
watch(() => lc_lcchart_2_prop_params.value, () => {
  lc_lcchart_2_fetchData();
}, {
  deep: true
});
watch(() => [lc_lcchart_2_prop_serviceCode.value, lc_lcchart_2_prop_chartType.value], () => {
  nextTick(() => {
    lc_lcchart_2_fetchData();
  });
});
</script>

<style scoped>
.teacher-workbench-portal {
  display: flex;
  height: calc(100vh - 84px);
  overflow: hidden;
  gap: 16px;
  padding: 16px;
  background-color: #f5f7fa;
}

/* 左侧导航区 */
.zone-left_sidebar {
  width: 25%;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: hidden;
}

/* 业务流程阶段页签 */
.zone-left_stage_tabs {
  flex: 1;
  overflow-y: auto;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.stage-tabs {
  height: 100%;
  width: 100%;
}

.stage-tabs :deep(.el-tabs__header) {
  margin-right: 0;
  width: 100%;
}

.stage-tabs :deep(.el-tabs__nav-wrap) {
  width: 100%;
}

.stage-tabs :deep(.el-tabs__nav) {
  width: 100%;
}

.stage-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.stage-tabs :deep(.el-tabs__item) {
  height: 48px;
  line-height: 48px;
  text-align: left;
  padding: 0 20px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s;
}

.stage-tabs :deep(.el-tabs__item.is-active) {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
}

.stage-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.stage-badge {
  margin-left: 4px;
}

.stage-badge :deep(.el-badge__content) {
  background-color: #e6a23c;
}

/* 待办通知与消息提醒 */
.zone-left_bottom_tabs {
  height: 40%;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.bottom-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.bottom-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 16px;
}

.bottom-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  padding: 0 16px 16px;
}

/* 右侧内容区 */
.zone-right_content {
  width: 75%;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: hidden;
}

/* 右侧顶部操作栏 */
.zone-right_toolbar {
  background: #fff;
  border-radius: 8px;
  padding: 12px 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.toolbar-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

/* 右侧模块页签 */
.zone-right_module_tabs {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.module-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.module-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 16px;
}

.module-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  padding: 0 16px 16px;
}

/* 统计分析容器 */
.stats-container {
  padding: 16px;
  overflow-y: auto;
  height: 100%;
}

.chart-row {
  margin-top: 16px;
}

/* lc-list 在固定高度容器内的滚动适配 */
.zone-right_module_tabs :deep(.lc-list-container) {
  height: 100%;
}

.zone-right_module_tabs :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.zone-right_module_tabs :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.zone-right_module_tabs :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 左侧底部 tabs 内 lc 组件滚动 */
.zone-left_bottom_tabs :deep(.lc-list-container) {
  height: 100%;
}

.zone-left_bottom_tabs :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.zone-left_bottom_tabs :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.zone-left_bottom_tabs :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 左侧底部待办通知简易列表样式优化 */
.zone-left_bottom_tabs .lc_lctodolist-wrapper .simple-item {
  padding: 12px 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: background-color 0.2s;
}

.zone-left_bottom_tabs .lc_lctodolist-wrapper .simple-item:hover {
  background-color: var(--el-fill-color-light);
}

.zone-left_bottom_tabs .lc_lctodolist-wrapper .simple-item.is-active {
  background-color: var(--el-color-primary-light-9);
  border-left: 3px solid var(--el-color-primary);
}

.zone-left_bottom_tabs .lc_lctodolist-wrapper .simple-item-title {
  font-size: 13px;
  color: var(--el-text-color-primary);
  margin-bottom: 6px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.zone-left_bottom_tabs .lc_lctodolist-wrapper .simple-item-time {
  font-size: 11px;
  color: var(--el-text-color-secondary);
}

/* 左侧底部消息提醒简易模式样式优化 */
.zone-left_bottom_tabs .lc_lcmessagelist-wrapper .message-bell-btn {
  width: 36px;
  height: 36px;
  border: none;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 18px;
}

.zone-left_bottom_tabs .lc_lcmessagelist-wrapper .message-bell-btn:hover {
  background-color: var(--el-fill-color-light);
  color: var(--el-color-primary);
}

/* 右侧内容区卡片列表样式增强 */
.zone-right_module_tabs .lc_lclist-wrapper .lc-card-item {
  border-radius: 12px;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.zone-right_module_tabs .lc_lclist-wrapper .lc-card-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.1);
}

.zone-right_module_tabs .lc_lclist-wrapper .card-header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  border-bottom: 2px solid var(--el-color-primary-light-8);
  padding-bottom: 10px;
  margin-bottom: 12px;
}

.zone-right_module_tabs .lc_lclist-wrapper .card-field-line {
  margin-bottom: 8px;
  font-size: 13px;
}

.zone-right_module_tabs .lc_lclist-wrapper .card-field-label {
  color: var(--el-text-color-secondary);
  font-weight: 500;
  min-width: 80px;
  display: inline-block;
}

.zone-right_module_tabs .lc_lclist-wrapper .card-actions {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

/* 统计分析阶段图表卡片样式增强 */
.stats-container .lc_lcchart-wrapper .lc-chart-container {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.stats-container .lc_lcchart-wrapper .lc-chart-container:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.stats-container .lc_lcchart-wrapper .lc-chart-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 20px;
  padding-left: 12px;
  border-left: 4px solid var(--el-color-primary);
}

/* 统计分析指标卡样式增强 */
.stats-container .lc_lcstats-wrapper .stats-card {
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.stats-container .lc_lcstats-wrapper .stats-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.1);
}

.stats-container .lc_lcstats-wrapper .stats-value {
  font-size: 32px;
  font-weight: 700;
}

.stats-container .lc_lcstats-wrapper .stats-label {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 10px;
}

/* 操作栏按钮样式增强 */
.zone-right_toolbar .lc_lcbutton-wrapper .lc-button {
  border-radius: 8px;
  padding: 10px 20px;
  font-weight: 500;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.zone-right_toolbar .lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
}

/* 阶段页签样式增强 */
.stage-tabs :deep(.el-tabs__item) {
  height: 52px;
  line-height: 52px;
  padding: 0 24px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.2s;
}

.stage-tabs :deep(.el-tabs__item.is-active) {
  background: linear-gradient(90deg, var(--el-color-primary-light-9) 0%, transparent 100%);
  border-right: 3px solid var(--el-color-primary);
  font-weight: 600;
}

.stage-tabs :deep(.el-tabs__item:hover) {
  background-color: var(--el-fill-color-light);
}

/* 模块页签样式增强 */
.module-tabs :deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 500;
  padding: 0 20px;
  height: 44px;
  line-height: 44px;
}

.module-tabs :deep(.el-tabs__item.is-active) {
  font-weight: 600;
}

/* 底部页签样式增强 */
.bottom-tabs :deep(.el-tabs__item) {
  font-size: 13px;
  font-weight: 500;
  padding: 0 16px;
  height: 40px;
  line-height: 40px;
}

.bottom-tabs :deep(.el-tabs__item.is-active) {
  font-weight: 600;
}

/* --- 解包自 lc-lctodolist 类型 --- */
.lc_lctodolist-wrapper .lc-todo-list {
  width: 100%;
}

.lc_lctodolist-wrapper .query-form {
  margin-bottom: 16px;
}

/* 简易版本样式 */
.lc_lctodolist-wrapper .simple-version {
  width: 100%;
}

.lc_lctodolist-wrapper .simple-list {
  width: 100%;
}

.lc_lctodolist-wrapper .simple-item {
  padding: 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: background-color 0.2s;
}

.lc_lctodolist-wrapper .simple-item:hover {
  background-color: var(--el-fill-color-light);
}

.lc_lctodolist-wrapper .simple-item.is-active {
  background-color: var(--el-color-primary-light-9);
}

.lc_lctodolist-wrapper .simple-item-title {
  font-size: 14px;
  color: var(--el-text-color-primary);
  margin-bottom: 8px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lctodolist-wrapper .simple-item-time {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

/* --- 解包自 lc-lcmessagelist 类型 --- */
.lc_lcmessagelist-wrapper .lc-message-list {
  width: 100%;
}

/* 简易模式：闹铃按钮 */
.lc_lcmessagelist-wrapper .message-bell-badge {
  cursor: pointer;
}

.lc_lcmessagelist-wrapper .message-bell-btn {
  width: 40px;
  height: 40px;
  border: none;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 20px;
}

.lc_lcmessagelist-wrapper .message-bell-btn:hover {
  background-color: var(--el-fill-color-light);
  color: var(--el-color-primary);
}


/* popover 为非 scoped，故放在全局样式中 */
.lc_lcmessagelist-wrapper .lc-message-popover {
  padding: 0 !important;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-actions {
  display: flex;
  gap: 4px;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-list {
  max-height: 360px;
  overflow-y: auto;
  min-height: 80px;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item {
  display: flex;
  align-items: flex-start;
  padding: 12px 16px;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  transition: background-color 0.2s;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item:hover {
  background-color: var(--el-fill-color-light);
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-dot {
  width: 8px;
  height: 8px;
  min-width: 8px;
  border-radius: 50%;
  margin-top: 6px;
  margin-right: 10px;
  background-color: transparent;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-dot.unread {
  background-color: var(--el-color-danger);
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-content {
  flex: 1;
  min-width: 0;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-text {
  font-size: 14px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-item-time {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.lc_lcmessagelist-wrapper .lc-message-popover .popover-footer {
  display: flex;
  justify-content: center;
  padding: 10px 16px;
  border-top: 1px solid var(--el-border-color-lighter);
}

/* --- 解包自 lc-lcbutton 类型 --- */
.lc_lcbutton-wrapper .lc-button {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

/* --- 解包自 lc-lclist 类型 --- */
/* ========== 基础样式 ========== */
.lc_lclist-wrapper .lc-list-container {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.lc_lclist-wrapper .lc-list-layout {
  display: flex;
  width: 100%;
  gap: 20px;
  position: relative;
}

.lc_lclist-wrapper .lc-tree-aside {
  width: 240px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  position: relative;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  flex-shrink: 0;
}

.lc_lclist-wrapper .lc-tree-aside.is-collapsed {
  width: 0;
  min-width: 0;
  padding: 0;
  border: none;
  overflow: hidden;
}

.lc_lclist-wrapper .tree-aside-header {
  margin-bottom: 12px;
}

.lc_lclist-wrapper .tree-aside-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: block;
  margin-bottom: 8px;
}

.lc_lclist-wrapper .tree-search-input {
  width: 100%;
}

.lc_lclist-wrapper .tree-aside-body {
  flex: 1;
  overflow: hidden;
  margin-top: 10px;
}

.lc_lclist-wrapper .lc-tree-component {
  background: transparent;
}

.lc_lclist-wrapper .tree-toggle-handle {
  position: absolute;
  top: 50%;
  left: 228px;
  transform: translateY(-50%);
  width: 24px;
  height: 48px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-left: none;
  border-radius: 0 8px 8px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 10;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  color: var(--el-text-color-secondary);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.lc_lclist-wrapper .tree-toggle-handle.is-collapsed {
  left: -10px;
  border-left: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.lc_lclist-wrapper .tree-toggle-handle:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.lc_lclist-wrapper .lc-list-main {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

/* 紧凑模式：嵌入 lc-relate-form-list 等窄容器，高度随内容撑开，由外层滚动 */

.lc_lclist-wrapper .query-form {
  background: var(--el-fill-color-blank);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 18px 18px 0;
  margin-bottom: 15px;
}

.lc_lclist-wrapper :deep(.query-form .el-form-item) {
  margin-right: 18px;
  margin-bottom: 18px;
}

.lc_lclist-wrapper :deep(.query-form .el-form-item__label) {
  white-space: nowrap;
}

.lc_lclist-wrapper :deep(.query-form .el-input),.lc_lclist-wrapper 
:deep(.query-form .el-select),.lc_lclist-wrapper 
:deep(.query-form .el-cascader),.lc_lclist-wrapper 
:deep(.query-form .el-date-picker) {
  width: 180px;
}

.lc_lclist-wrapper .data-view-wrapper {
  overflow-x: auto;
}

.lc_lclist-wrapper :deep(.el-table th),.lc_lclist-wrapper 
:deep(.el-table td) {
  white-space: nowrap;
}

.lc_lclist-wrapper .table-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 15px;
}

.lc_lclist-wrapper .toolbar-left-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.lc_lclist-wrapper .lc-card-item {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: all 0.3s ease;
}

.lc_lclist-wrapper .lc-card-item :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 14px 16px;
}

.lc_lclist-wrapper .card-content-click-area {
  flex: 1;
  cursor: pointer;
  min-height: 0;
}

.lc_lclist-wrapper .card-header-title {
  font-weight: 600;
  font-size: 15px;
  border-bottom: 1px solid var(--el-border-color-light);
  padding-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lclist-wrapper .card-fields {
  font-size: 13px;
  color: var(--el-text-color-regular);
  line-height: 1.8;
  margin-top: 10px;
}

.lc_lclist-wrapper .card-field-line {
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lclist-wrapper .card-field-label {
  font-weight: 500;
  color: var(--el-text-color-secondary);
}

.lc_lclist-wrapper .card-actions {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  align-items: center;
  gap: 6px;
}

.lc_lclist-wrapper .lc-card-item.card-selected {
  border: 2px solid var(--el-color-primary);
  box-shadow: 0 4px 12px rgba(64, 128, 255, 0.2);
}

.lc_lclist-wrapper .lc-card-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* ========== 标准模式 (layout-standard) ========== */
.lc_lclist-wrapper .layout-standard .lc-list-container {
  /* 标准模式：无特殊限制 */
}

/* ========== 紧凑模式 (layout-compact) - 适用于狭窄区域 ========== */

.lc_lclist-wrapper :deep(.lc-form-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
}

.lc_lclist-wrapper :deep(.lc-form-dialog .el-dialog__body) {
  flex: 1;
  overflow-y: auto;
}

/* 解包外层 wrapper 透传宿主固定高度，避免分页被裁切 */
.lc_lclist-wrapper {
  width: 100%;
  min-height: 0;
  box-sizing: border-box;
}
.lc_lclist-wrapper:has(> .lc-list-container.layout-standard) {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lclist-wrapper:has(> .lc-list-container.layout-standard) > .lc-list-container {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lclist-wrapper > .lc-list-container.layout-standard > .lc-list-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
}
.lc_lclist-wrapper .layout-standard > .lc-list-layout > .lc-list-main {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
  overflow: hidden;
}
.lc_lclist-wrapper .layout-standard .data-view-wrapper {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

/* --- 解包自 lc-lcstats 类型 --- */
.lc_lcstats-wrapper .lc-stats {
  width: 100%;
}

/* 简单布局样式 */
.lc_lcstats-wrapper .stats-simple-wrapper {
  width: 100%;
}
.lc_lcstats-wrapper .stats-simple-card {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  border: 1px solid transparent;
}
.lc_lcstats-wrapper .stats-simple-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}
.lc_lcstats-wrapper .stats-simple-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.lc_lcstats-wrapper .stats-simple-info {
  flex: 1;
}
.lc_lcstats-wrapper .stats-simple-title {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  margin-top: 6px;
  font-weight: 500;
}
.lc_lcstats-wrapper .stats-simple-card.glass .stats-simple-title {
  color: #515154;
}
.lc_lcstats-wrapper .stats-simple-card.light .stats-simple-title {
  color: var(--el-text-color-secondary);
}
.lc_lcstats-wrapper .stats-simple-card.dark .stats-simple-title {
  color: #999999;
}
.lc_lcstats-wrapper .stats-simple-value-area {
  display: flex;
  align-items: baseline;
}
.lc_lcstats-wrapper .stats-simple-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  font-family: 'Outfit', 'Inter', sans-serif;
  line-height: 1.2;
}
.lc_lcstats-wrapper .stats-simple-card.glass .stats-simple-value {
  color: #1d1d1f;
}
.lc_lcstats-wrapper .stats-simple-card.light .stats-simple-value {
  color: var(--el-text-color-primary);
}
.lc_lcstats-wrapper .stats-simple-card.dark .stats-simple-value {
  color: #ffffff;
}
.lc_lcstats-wrapper .stats-simple-unit {
  font-size: 14px;
  color: var(--el-text-color-regular);
  margin-left: 4px;
}
.lc_lcstats-wrapper .stats-simple-card.glass .stats-simple-unit {
  color: #1d1d1f;
}
.lc_lcstats-wrapper .stats-simple-card.light .stats-simple-unit {
  color: var(--el-text-color-regular);
}
.lc_lcstats-wrapper .stats-simple-card.dark .stats-simple-unit {
  color: #ffffff;
}
.lc_lcstats-wrapper .stats-simple-icon-box {
  opacity: 0.15;
  margin-left: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.lc_lcstats-wrapper .stats-simple-card.glass .stats-simple-icon-box {
  color: #1d1d1f;
  opacity: 0.2;
}
.lc_lcstats-wrapper .stats-simple-card.light .stats-simple-icon-box {
  color: var(--el-text-color-secondary);
}
.lc_lcstats-wrapper .stats-simple-card.dark .stats-simple-icon-box {
  color: #ffffff;
  opacity: 0.3;
}


/* 网格卡片通用样式 */
.lc_lcstats-wrapper .stats-card {
  border-radius: 12px;
  padding: 20px;
  position: relative;
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-sizing: border-box;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  border: 1px solid transparent;
}

.lc_lcstats-wrapper .stats-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}

.lc_lcstats-wrapper .stats-card-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.lc_lcstats-wrapper .stats-info {
  flex: 1;
}

.lc_lcstats-wrapper .stats-label {
  font-size: 13px;
  margin-bottom: 8px;
  font-weight: 500;
}

.lc_lcstats-wrapper .stats-value-row {
  display: flex;
  align-items: baseline;
  margin-bottom: 6px;
}

.lc_lcstats-wrapper .stats-value {
  font-size: 28px;
  font-weight: 700;
  font-family: 'Outfit', 'Inter', sans-serif;
}

.lc_lcstats-wrapper .stats-unit {
  font-size: 12px;
  margin-left: 4px;
}

.lc_lcstats-wrapper .stats-trend {
  display: flex;
  align-items: center;
  font-size: 11px;
}

.lc_lcstats-wrapper .trend-up {
  color: #67c23a;
  display: inline-flex;
  align-items: center;
  font-weight: bold;
}

.lc_lcstats-wrapper .trend-down {
  color: #f56c6c;
  display: inline-flex;
  align-items: center;
  font-weight: bold;
}

.lc_lcstats-wrapper .trend-text {
  margin-left: 6px;
}

.lc_lcstats-wrapper .stats-icon-box {
  opacity: 0.15;
  margin-left: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 渐变风格定义 */
.lc_lcstats-wrapper .gradient {
  background: linear-gradient(135deg, #ffffff, #f5f7fa);
  border-color: #e4e7ed;
  color: #303133;
}
.lc_lcstats-wrapper .gradient.card-0 {
  background: linear-gradient(135deg, #e0f2fe 0%, #bae6fd 100%);
  border-color: #bae6fd;
}
.lc_lcstats-wrapper .gradient.card-0 .stats-value { color: #0369a1; }
.lc_lcstats-wrapper .gradient.card-0 .stats-label { color: #0c4a6e; }
.lc_lcstats-wrapper .gradient.card-0 .stats-icon-box { color: #0284c7; opacity: 0.25; }

.lc_lcstats-wrapper .gradient.card-1 {
  background: linear-gradient(135deg, #f0fdf4 0%, #dcfce7 100%);
  border-color: #dcfce7;
}
.lc_lcstats-wrapper .gradient.card-1 .stats-value { color: #15803d; }
.lc_lcstats-wrapper .gradient.card-1 .stats-label { color: #14532d; }
.lc_lcstats-wrapper .gradient.card-1 .stats-icon-box { color: #16a34a; opacity: 0.25; }

.lc_lcstats-wrapper .gradient.card-2 {
  background: linear-gradient(135deg, #faf5ff 0%, #f3e8ff 100%);
  border-color: #f3e8ff;
}
.lc_lcstats-wrapper .gradient.card-2 .stats-value { color: #6b21a8; }
.lc_lcstats-wrapper .gradient.card-2 .stats-label { color: #581c87; }
.lc_lcstats-wrapper .gradient.card-2 .stats-icon-box { color: #9333ea; opacity: 0.25; }

.lc_lcstats-wrapper .gradient.card-3 {
  background: linear-gradient(135deg, #fff7ed 0%, #ffedd5 100%);
  border-color: #ffedd5;
}
.lc_lcstats-wrapper .gradient.card-3 .stats-value { color: #c2410c; }
.lc_lcstats-wrapper .gradient.card-3 .stats-label { color: #7c2d12; }
.lc_lcstats-wrapper .gradient.card-3 .stats-icon-box { color: #ea580c; opacity: 0.25; }

/* 亮白风格定义 */
.lc_lcstats-wrapper .light {
  background-color: var(--el-bg-color-overlay);
  border-color: var(--el-border-color-light);
  color: var(--el-text-color-primary);
}
.lc_lcstats-wrapper .light .stats-label { color: var(--el-text-color-secondary); }
.lc_lcstats-wrapper .light .stats-icon-box { color: var(--el-text-color-secondary); }

/* 深色科技风定义 */
.lc_lcstats-wrapper .dark {
  background-color: #1a1a1a;
  border-color: #333333;
  color: #ffffff;
}
.lc_lcstats-wrapper .dark .stats-label { color: #999999; }
.lc_lcstats-wrapper .dark .stats-icon-box { color: #ffffff; opacity: 0.3; }

/* 玻璃拟态设计 */
.lc_lcstats-wrapper .glass {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.25);
  color: #1d1d1f;
}
.lc_lcstats-wrapper .glass .stats-label { color: #515154; }
.lc_lcstats-wrapper .glass .stats-icon-box { color: #1d1d1f; opacity: 0.2; }

/* --- 解包自 lc-lcchart 类型 --- */
.lc_lcchart-wrapper .lc-chart-container {
  width: 100%;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 20px;
  box-sizing: border-box;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}
.lc_lcchart-wrapper .lc-chart-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 16px;
  padding-left: 8px;
  border-left: 4px solid var(--el-color-primary);
}
.lc_lcchart-wrapper .lc-chart-dom {
  width: 100%;
}
</style>
