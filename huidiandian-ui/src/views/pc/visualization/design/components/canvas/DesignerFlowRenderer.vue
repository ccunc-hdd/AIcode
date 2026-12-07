<template>
  <div class="designer-flow-card">
    <!-- 顶部状态栏与数据源徽标 -->
    <div class="flow-top-bar">
      <div class="flow-title-area">
        <span class="flow-title-text">{{ item.props?.title || item.nameDisplay }}</span>
        <span v-if="item.props?.subTitle" class="flow-subtitle-text">{{ item.props?.subTitle }}</span>
      </div>
      <div class="flow-status-area">
        <el-tag v-if="hasService" size="small" type="success" effect="plain" class="source-tag">
          <el-icon><Connection /></el-icon>
          <span :title="'数据服务: ' + serviceCode">服务: {{ serviceCode.replace('flow_', '') }}</span>
        </el-tag>
        <el-tag v-else size="small" type="info" effect="plain" class="source-tag">
          <span>静态演示数据</span>
        </el-tag>
      </div>
    </div>

    <!-- 1. 工作流进度 (audit) -->
    <div v-if="item.displayType === 'audit'" class="flow-content audit-view" v-loading="loading">
      <div class="audit-status-badge">
        <span class="label">当前流转状态:</span>
        <el-tag size="small" :type="auditInfo.statusType" effect="light">{{ auditInfo.statusText }}</el-tag>
      </div>
      <div class="audit-steps-track">
        <div
          v-for="(st, idx) in auditInfo.steps"
          :key="idx"
          class="step-item"
          :class="{
            done: st.status === 'done',
            active: st.status === 'active',
            pending: st.status === 'pending'
          }"
        >
          <div class="step-dot-wrap">
            <span class="dot-inner">
              <el-icon v-if="st.status === 'done'"><Check /></el-icon>
              <span v-else>{{ idx + 1 }}</span>
            </span>
            <div v-if="idx < auditInfo.steps.length - 1" class="step-connect-line" :class="{ active: st.status === 'done' }"></div>
          </div>
          <div class="step-text-wrap">
            <span class="step-name">{{ st.name }}</span>
            <span v-if="st.time" class="step-time">{{ st.time }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 2. 审核待办列表 (task) -->
    <div v-else-if="item.displayType === 'task'" class="flow-content task-view" v-loading="loading">
      <div class="task-summary-bar">
        <span class="sub-tip">待审批业务流程</span>
        <el-badge :value="taskList.length" type="danger" class="badge-item">
          <span class="badge-text">待办事项</span>
        </el-badge>
      </div>
      <div class="task-items-list" :style="{ maxHeight: contentHeight + 'px' }">
        <div v-for="(task, idx) in taskList" :key="task.id || idx" class="task-row">
          <div class="task-left">
            <span class="task-tag" :class="task.levelClass || 'normal'">{{ task.badge || '一般' }}</span>
            <span class="task-name" :title="task.title">{{ task.title }}</span>
          </div>
          <div class="task-right">
            <span v-if="task.user" class="task-user">{{ task.user }}</span>
            <span class="task-time">{{ task.time }}</span>
          </div>
        </div>
        <el-empty v-if="taskList.length === 0" description="暂无待办事项" :image-size="60" />
      </div>
    </div>

    <!-- 3. 业务规则卡 (rule) -->
    <div v-else-if="item.displayType === 'rule'" class="flow-content rule-view" v-loading="loading">
      <div class="rule-box">
        <div class="rule-icon-state" :class="ruleData.status">
          <el-icon><Check v-if="ruleData.status === 'pass'" /><Warning v-else /></el-icon>
        </div>
        <div class="rule-main">
          <div class="rule-title-row">
            <span class="rule-name">{{ ruleData.ruleName }}</span>
            <el-tag size="small" :type="ruleData.status === 'pass' ? 'success' : 'warning'">
              {{ ruleData.status === 'pass' ? '规则校验通过' : '规则预警触发' }}
            </el-tag>
          </div>
          <div class="rule-desc">{{ ruleData.desc }}</div>
          <div v-if="ruleData.details && ruleData.details.length" class="rule-details-tags">
            <span v-for="(d, di) in ruleData.details" :key="di" class="rule-tag-item">{{ d }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 4. 空间资源网格 (spaceResource) -->
    <div v-else-if="item.displayType === 'spaceResource'" class="flow-content space-view" v-loading="loading">
      <div class="space-legend-bar">
        <span class="space-summary">总工位/网格: <strong>{{ spaceGridData.length }}</strong></span>
        <div class="legend-items">
          <span class="legend-pill occupied"><span class="dot"></span> 已占用 ({{ spaceOccupiedCount }})</span>
          <span class="legend-pill free"><span class="dot"></span> 空闲 ({{ spaceFreeCount }})</span>
        </div>
      </div>
      <div class="space-matrix-grid" :style="{ maxHeight: contentHeight + 'px' }">
        <div
          v-for="(cell, ci) in spaceGridData"
          :key="cell.id || ci"
          class="space-cell"
          :class="cell.status || 'free'"
          :title="`${cell.name} - ${cell.status === 'occupied' ? (cell.user || '已占用') : '空闲'}`"
        >
          <span class="cell-label">{{ cell.name }}</span>
          <span class="cell-status-text">{{ cell.status === 'occupied' ? (cell.user || '占用') : '空闲' }}</span>
        </div>
      </div>
    </div>

    <!-- 5. 时间资源排程 (timeResource) -->
    <div v-else-if="item.displayType === 'timeResource'" class="flow-content time-view" v-loading="loading">
      <div class="time-header-bar">
        <span class="date-label">今日资源调度排程</span>
        <el-tag size="small" type="info" effect="plain">{{ scheduleList.length }} 项排程</el-tag>
      </div>
      <div class="time-schedule-wrapper">
        <div class="time-ruler">
          <span>09:00</span>
          <span>11:00</span>
          <span>13:00</span>
          <span>15:00</span>
          <span>17:00</span>
          <span>19:00</span>
        </div>
        <div class="time-track-list">
          <div
            v-for="(item, idx) in scheduleList"
            :key="item.id || idx"
            class="schedule-track-row"
          >
            <div
              class="schedule-bar-item"
              :class="'type-' + (idx % 3)"
              :style="item.style || {}"
            >
              <span class="bar-title">{{ item.name }}</span>
              <span class="bar-range">{{ item.timeRange }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { Connection, Check, Warning } from '@element-plus/icons-vue'
import request from '@/utils/request'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const loading = ref(false)
const remoteData = ref<any>(null)

const serviceCode = computed(() => props.item.props?.serviceCode || '')
const hasService = computed(() => !!serviceCode.value && props.item.props?.dataSourceMode !== 'mock')
const contentHeight = computed(() => {
  const h = Number(props.item.props?.height)
  return (Number.isFinite(h) && h > 100 ? h : 220)
})

// 加载数据服务数据
async function fetchDataService() {
  if (!serviceCode.value || !hasService.value) {
    remoteData.value = null
    return
  }
  loading.value = true
  try {
    const res: any = await request({
      url: `/api/lc/data-service/${serviceCode.value}`,
      method: 'post',
      headers: { repeatSubmit: false },
      data: props.item.props?.params || {}
    })
    let payload = res?.data || res?.rows || res
    if (typeof payload === 'string') {
      try { payload = JSON.parse(payload) } catch (_) {}
    }
    remoteData.value = payload
  } catch (err) {
    console.warn('[DesignerFlowRenderer] fetch failed:', err)
  } finally {
    loading.value = false
  }
}

watch(() => [props.item.props?.serviceCode, props.item.props?.dataSourceMode], () => {
  fetchDataService()
}, { immediate: true })

// 1. audit 工作流进度数据计算
const auditInfo = computed(() => {
  if (remoteData.value) {
    if (Array.isArray(remoteData.value)) {
      const steps = remoteData.value.map((r, i) => ({
        name: r.step || r.name || r.nodeName || `步骤 ${i + 1}`,
        status: r.status || (i === 0 ? 'done' : i === 1 ? 'active' : 'pending'),
        time: r.time || r.createTime || ''
      }))
      const hasActive = steps.some(s => s.status === 'active')
      return {
        statusText: hasActive ? '审批进行中' : '流转已完成',
        statusType: (hasActive ? 'warning' : 'success') as 'warning' | 'success',
        steps
      }
    } else if (typeof remoteData.value === 'object') {
      const cur = Number(remoteData.value.currentStep ?? 2)
      const rawSteps = remoteData.value.steps || ['提交申请', '部门审批', '财务复核', '办结归档']
      const steps = rawSteps.map((name: string, idx: number) => ({
        name: typeof name === 'string' ? name : (name as any).name,
        status: idx < cur ? 'done' : idx === cur ? 'active' : 'pending',
        time: (name as any)?.time || ''
      }))
      return {
        statusText: remoteData.value.statusText || (cur >= steps.length ? '已办结' : '审批进行中'),
        statusType: (cur >= steps.length ? 'success' : 'warning') as 'warning' | 'success',
        steps
      }
    }
  }

  // 演示默认数据
  const stepsDef = props.item.props?.steps || ['提交申请', '部门审批', '财务复核', '办结归档']
  const cur = Number(props.item.props?.currentStep ?? 1)
  return {
    statusText: '部门审批中',
    statusType: 'warning' as const,
    steps: stepsDef.map((st: string, idx: number) => ({
      name: st,
      status: idx < cur ? 'done' : idx === cur ? 'active' : 'pending',
      time: idx === 0 ? '09:30' : idx === 1 ? '11:15' : ''
    }))
  }
})

// 2. task 待办任务数据计算
const taskList = computed(() => {
  if (remoteData.value) {
    let arr = []
    if (Array.isArray(remoteData.value)) {
      arr = remoteData.value
    } else if (Array.isArray(remoteData.value.list || remoteData.value.tasks || remoteData.value.records)) {
      arr = remoteData.value.list || remoteData.value.tasks || remoteData.value.records
    }
    if (arr.length > 0) {
      return arr.map((r, i) => {
        const badge = r.badge || r.priority || (r.urgent ? '加急' : '一般')
        return {
          id: r.id || i,
          title: r.title || r.taskName || r.name || `待办审批事项 ${i + 1}`,
          badge: badge,
          levelClass: (badge === '加急' || badge === '紧急') ? 'urgent' : 'normal',
          user: r.user || r.applyUser || r.creator || '',
          time: r.time || r.createTime || '刚刚'
        }
      })
    }
  }

  // 演示默认数据
  return [
    { id: 1, title: '[采购审批] 数字化展厅多媒体设备采购', badge: '紧急', levelClass: 'urgent', user: '张采购', time: '10分钟前' },
    { id: 2, title: '[请假申请] 研发一部技术主管年假申请', badge: '一般', levelClass: 'normal', user: '李研发', time: '1小时前' },
    { id: 3, title: '[合同评审] 2026年度大数据云平台维护框架', badge: '重点', levelClass: 'urgent', user: '王法务', time: '3小时前' }
  ]
})

// 3. rule 业务规则数据计算
const ruleData = computed(() => {
  if (remoteData.value && typeof remoteData.value === 'object') {
    const raw = Array.isArray(remoteData.value) ? remoteData.value[0] : remoteData.value
    if (raw) {
      return {
        ruleName: raw.ruleName || raw.name || props.item.props?.ruleName || '表单业务校验与联动规则',
        status: raw.status === 'warn' || raw.status === 'error' ? 'warn' : 'pass',
        desc: raw.desc || raw.description || '当前业务流规则前置依赖与字段校验全部有效执行。',
        details: Array.isArray(raw.details) ? raw.details : ['数据完整性检查: OK', '权限范围验证: OK', '流程引擎挂载: OK']
      }
    }
  }
  return {
    ruleName: props.item.props?.ruleName || '表单业务校验与联动规则',
    status: 'pass',
    desc: '系统规则引擎自动对表单提交参数进行白名单校验、权限过滤与流转策略判定。',
    details: ['字段合法性校验通过', '单笔金额上限控制通过', '多节点串审条件满足']
  }
})

// 4. spaceResource 空间资源网格数据计算
const spaceGridData = computed(() => {
  if (remoteData.value) {
    let arr = []
    if (Array.isArray(remoteData.value)) {
      arr = remoteData.value
    } else if (Array.isArray(remoteData.value.grid || remoteData.value.list || remoteData.value.data)) {
      arr = remoteData.value.grid || remoteData.value.list || remoteData.value.data
    }
    if (arr.length > 0) {
      return arr.map((r, i) => ({
        id: r.id || i,
        name: r.name || r.grid_name || r.seat_code || `工位 ${i + 1}`,
        status: (r.status === 'occupied' || r.occupied || r.status === '1') ? 'occupied' : 'free',
        user: r.user || r.user_name || ''
      }))
    }
  }
  // 演示默认数据 16个单元
  return Array.from({ length: 16 }).map((_, i) => ({
    id: i + 1,
    name: `工位 A-${i + 1}`,
    status: (i % 3 === 0 || i === 7) ? 'occupied' : 'free',
    user: (i % 3 === 0 || i === 7) ? `员工${i + 1}` : ''
  }))
})

const spaceOccupiedCount = computed(() => spaceGridData.value.filter(c => c.status === 'occupied').length)
const spaceFreeCount = computed(() => spaceGridData.value.filter(c => c.status !== 'occupied').length)

// 5. timeResource 时间资源排程数据计算
const scheduleList = computed(() => {
  if (remoteData.value) {
    let arr = []
    if (Array.isArray(remoteData.value)) {
      arr = remoteData.value
    } else if (Array.isArray(remoteData.value.schedule || remoteData.value.list)) {
      arr = remoteData.value.schedule || remoteData.value.list
    }
    if (arr.length > 0) {
      return arr.map((r, i) => ({
        id: r.id || i,
        name: r.name || r.title || `排程任务 ${i + 1}`,
        timeRange: r.timeRange || `${r.startTime || '09:00'} - ${r.endTime || '11:00'}`,
        style: {
          marginLeft: r.left || (i === 0 ? '4%' : i === 1 ? '36%' : '60%'),
          width: r.width || (i === 0 ? '42%' : i === 1 ? '38%' : '36%'),
          minWidth: '130px'
        }
      }))
    }
  }
  return [
    { id: 1, name: '数字化底座研发例会', timeRange: '09:30 - 11:00', style: { marginLeft: '5%', width: '30%' } },
    { id: 2, name: '大屏可视化方案专家评审', timeRange: '14:00 - 16:30', style: { marginLeft: '45%', width: '40%' } }
  ]
})
</script>

<style scoped>
.designer-flow-card {
  width: 100%;
  background: #ffffff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  padding: 14px 16px;
  box-sizing: border-box;
}

.flow-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  border-bottom: 1px dashed #f1f5f9;
  padding-bottom: 8px;
  gap: 8px;
}
.flow-title-area {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.flow-title-text {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: inline-block;
  max-width: 100%;
}
.flow-subtitle-text {
  font-size: 11px;
  color: #94a3b8;
  margin-left: 6px;
}
.flow-status-area {
  flex-shrink: 0;
  margin-left: 12px;
}
.source-tag {
  white-space: nowrap !important;
  display: inline-flex !important;
  align-items: center !important;
  flex-shrink: 0 !important;
  height: 24px !important;
  line-height: 24px !important;
  padding: 0 8px !important;
  font-size: 11px;
}
:deep(.source-tag .el-tag__content) {
  display: inline-flex !important;
  align-items: center !important;
  white-space: nowrap !important;
  gap: 4px !important;
}

/* 1. audit 样式 */
.audit-status-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #64748b;
}
.audit-steps-track {
  display: flex;
  align-items: flex-start;
  width: 100%;
  overflow-x: auto;
  padding: 6px 0 12px 0;
}
.step-item {
  flex: 1;
  min-width: 90px;
  display: flex;
  flex-direction: column;
}
.step-dot-wrap {
  display: flex;
  align-items: center;
  width: 100%;
  position: relative;
}
.dot-inner {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #f1f5f9;
  border: 2px solid #cbd5e1;
  color: #64748b;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  z-index: 2;
  transition: all 0.3s;
}
.step-item.done .dot-inner {
  background: #3b82f6;
  border-color: #3b82f6;
  color: #ffffff;
}
.step-item.active .dot-inner {
  background: #ffffff;
  border-color: #f59e0b;
  color: #f59e0b;
  box-shadow: 0 0 0 3px rgba(245, 158, 11, 0.2);
}
.step-connect-line {
  flex: 1;
  height: 2px;
  background: #e2e8f0;
  margin: 0 4px;
}
.step-connect-line.active {
  background: #3b82f6;
}
.step-text-wrap {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
}
.step-name {
  font-size: 12px;
  font-weight: 500;
  color: #334155;
}
.step-item.active .step-name {
  color: #f59e0b;
  font-weight: 600;
}
.step-time {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

/* 2. task 样式 */
.task-summary-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.sub-tip {
  font-size: 12px;
  color: #64748b;
}
.badge-item {
  margin-right: 12px;
}
.badge-text {
  font-size: 12px;
  color: #475569;
  padding-right: 4px;
}
.task-items-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow-y: auto;
}
.task-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: #f8fafc;
  border-radius: 6px;
  border-left: 3px solid #3b82f6;
  transition: background 0.2s;
}
.task-row:hover {
  background: #f1f5f9;
}
.task-left {
  display: flex;
  align-items: center;
  gap: 8px;
  overflow: hidden;
}
.task-tag {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 3px;
  flex-shrink: 0;
}
.task-tag.urgent {
  background: #fee2e2;
  color: #ef4444;
}
.task-tag.normal {
  background: #e0f2fe;
  color: #0284c7;
}
.task-name {
  font-size: 12px;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.task-right {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: #94a3b8;
  flex-shrink: 0;
}
.task-user {
  background: #e2e8f0;
  padding: 1px 5px;
  border-radius: 3px;
  color: #475569;
}

/* 3. rule 样式 */
.rule-box {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
}
.rule-icon-state {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}
.rule-icon-state.pass {
  background: #dcfce7;
  color: #16a34a;
}
.rule-icon-state.warn {
  background: #fef3c7;
  color: #d97706;
}
.rule-main {
  flex: 1;
}
.rule-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.rule-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.rule-desc {
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
  margin-bottom: 8px;
}
.rule-details-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.rule-tag-item {
  font-size: 11px;
  background: #e2e8f0;
  color: #334155;
  padding: 2px 8px;
  border-radius: 4px;
}

/* 4. spaceResource 样式 */
.space-legend-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 12px;
  color: #64748b;
}
.legend-items {
  display: flex;
  gap: 12px;
}
.legend-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.legend-pill .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.legend-pill.occupied .dot {
  background: #ef4444;
}
.legend-pill.free .dot {
  background: #10b981;
}
.space-matrix-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  overflow-y: auto;
}
.space-cell {
  padding: 10px 8px;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  transition: all 0.2s;
  cursor: pointer;
}
.space-cell.occupied {
  background: #fee2e2;
  border: 1px solid #fca5a5;
  color: #b91c1c;
}
.space-cell.free {
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
}
.cell-label {
  font-weight: 600;
}
.cell-status-text {
  font-size: 10px;
  opacity: 0.85;
}

/* 5. timeResource 样式 */
.time-header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 12px;
  color: #64748b;
}
.time-schedule-wrapper {
  background: #f8fafc;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  padding: 12px 14px;
}
.time-ruler {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 10px;
  border-bottom: 1px dashed #cbd5e1;
  padding-bottom: 4px;
}
.time-track-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.schedule-track-row {
  width: 100%;
  height: 32px;
  background: #f1f5f9;
  border-radius: 6px;
  display: flex;
  align-items: center;
  position: relative;
  overflow: hidden;
}
.schedule-bar-item {
  height: 26px;
  min-width: 130px;
  max-width: 95%;
  padding: 0 8px;
  border-radius: 4px;
  color: #ffffff;
  font-size: 11px;
  display: inline-flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  white-space: nowrap;
  box-sizing: border-box;
  overflow: hidden;
}
.schedule-bar-item.type-0 {
  background: linear-gradient(90deg, #3b82f6, #60a5fa);
}
.schedule-bar-item.type-1 {
  background: linear-gradient(90deg, #8b5cf6, #a78bfa);
}
.schedule-bar-item.type-2 {
  background: linear-gradient(90deg, #10b981, #34d399);
}
.bar-title {
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}
.bar-range {
  font-size: 10px;
  opacity: 0.95;
  flex-shrink: 0;
  margin-left: 6px;
}
</style>
