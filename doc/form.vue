<template>
<div class="gzjh-detail-page">
    <el-tabs v-model="activeTab" class="detail-tabs">
      <!-- 基本信息页签 -->
      <el-tab-pane label="基本信息" name="basic">
        <!-- LC_BLOCK: tab_basic_info -->
        <lc-form :key="recordId" table-name="lc_gzjh" :id="recordId" :mode="formMode" layout-:mode="formMode" @success="handleFormSuccess" />
        <!-- /LC_BLOCK -->
      </el-tab-pane>

      <!-- 计划事项页签 -->
      <el-tab-pane label="计划事项" name="planItems">
        <!-- LC_BLOCK: tab_plan_items -->
        <lc-list
          v-if="recordId"
          ref="planItemsListRef"
          table-name="lc_jhsx"
          :default-query-params="{ gzlc: recordId }"
          :toolbar-buttons="['add']"
          :row-buttons="['view', 'edit', 'delete']"
          :show-advanced="false"
          form-open-type="dialog"
          layout-mode="standard"
        />
        <!-- /LC_BLOCK -->
        <div v-else class="empty-tip">请先保存基本信息后再管理计划事项</div>
      </el-tab-pane>

      <!-- 审批记录页签 -->
      <el-tab-pane label="审批记录" name="auditRecord">
        <!-- LC_BLOCK: tab_audit_record -->
        <lc-audit-record
          v-if="recordId"
          :instance-id="instanceId"
        />
        <!-- /LC_BLOCK -->
        <div v-else class="empty-tip">暂无审批记录</div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
const props = defineProps({
  id: [String, Number],
  mode: { type: String, default: 'add' }
});
const emit = defineEmits(['success', 'cancel']);
const route = useRoute();
const router = useRouter();



const recordId = computed(() => props.id || route.query.id || route.params.id || '');

const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});





const activeTab = ref('basic');
const instanceId = computed(() => route.query.instanceId || '');

const planItemsListRef = ref(null);

const handleFormSuccess = () => {
  router.back();
};
</script>

<style scoped>
.gzjh-detail-page {
  width: 100%;
  height: calc(100vh - 84px);
  overflow-y: auto;
  padding: 16px;
  box-sizing: border-box;
}

.detail-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.detail-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

.detail-tabs :deep(.el-tab-pane) {
  height: 100%;
}

.empty-tip {
  text-align: center;
  padding: 40px 0;
  color: #909399;
  font-size: 14px;
}
</style>
