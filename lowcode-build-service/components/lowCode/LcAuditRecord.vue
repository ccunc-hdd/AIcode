<template>
  <div class="lc-audit-record" :class="customClass" :style="customStyle" v-loading="loading">
    <el-scrollbar v-if="auditList.length > 0">
      <el-timeline style="padding: 15px 10px;">
        <el-timeline-item
          v-for="(item, index) in auditList"
          :key="index"
          :timestamp="item.createTime"
          :type="getTimelineItemType(item)"
          :hollow="item.auditStatus === '1'"
        >
          <div class="audit-node-header">
            <span class="node-name">{{ item.nodeName }}</span>
            <el-tag :type="getTagType(item)" size="small" class="status-tag">
              {{ item.auditStatusDesc || getStatusText(item) }}
            </el-tag>
          </div>
          <div class="audit-node-body">
            <div class="operator-info">
              办理人：<span class="operator-name">{{ item.operatorName }}</span>
              <span v-if="item.deptName" class="dept-name"> ({{ item.deptName }})</span>
            </div>
            <div v-if="item.message" class="audit-message-box">
              审批意见：{{ item.message }}
            </div>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-scrollbar>
    <el-empty v-else description="暂无审核流转记录" :image-size="80" />
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import request from '@/utils/request'

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  // 流程实例 ID
  instanceId: {
    type: [String, Number],
    default: ''
  }
})

const loading = ref(false)
const auditList = ref([])

// 获取审批历史
const fetchAuditList = async () => {
  if (!props.instanceId) {
    auditList.value = []
    return
  }
  loading.value = true
  try {
    const res = await request({
      url: `/flow/execute/doneList/${props.instanceId}`,
      method: 'get'
    })
    if (res.code === 200) {
      auditList.value = res.data || []
    }
  } catch (e) {
    console.error('获取审批历史失败:', e)
  } finally {
    loading.value = false
  }
}

// 转换时间线节点的类型色彩
const getTimelineItemType = (item) => {
  if (item.auditStatus === '2') return 'success' // 通过
  if (item.auditStatus === '3') return 'danger'  // 驳回
  if (item.auditStatus === '1') return 'primary' // 审核中
  return 'info'
}

// 转换 Tag 标签的色彩
const getTagType = (item) => {
  if (item.auditStatus === '2') return 'success'
  if (item.auditStatus === '3') return 'danger'
  if (item.auditStatus === '1') return 'warning'
  return 'info'
}

// 兜底流转状态文字
const getStatusText = (item) => {
  if (item.auditStatus === '0') return '待提交'
  if (item.auditStatus === '1') return '审核中'
  if (item.auditStatus === '2') return '已通过'
  if (item.auditStatus === '3') return '已驳回'
  return '已办理'
}

onMounted(() => {
  fetchAuditList()
})

watch(() => props.instanceId, () => {
  fetchAuditList()
})
</script>

<style scoped>
.lc-audit-record {
  width: 100%;
  min-height: 150px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 10px;
  box-sizing: border-box;
}

.audit-node-header {
  display: flex;
  align-items: center;
  margin-bottom: 6px;
}

.node-name {
  font-weight: 600;
  font-size: 14px;
  color: var(--el-text-color-primary);
  margin-right: 8px;
}

.status-tag {
  font-weight: 500;
}

.audit-node-body {
  font-size: 13px;
  color: var(--el-text-color-regular);
  line-height: 1.6;
}

.operator-info {
  margin-bottom: 4px;
}

.operator-name {
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.dept-name {
  color: var(--el-text-color-secondary);
}

.audit-message-box {
  margin-top: 6px;
  background: var(--el-fill-color-light);
  border-left: 3px solid var(--el-border-color);
  padding: 6px 10px;
  border-radius: 0 4px 4px 0;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  word-break: break-all;
}
</style>
