<template>
<div class="gzjh-detail-page">
    <el-tabs v-model="activeTab" class="detail-tabs">
      <!-- 基本信息页签 -->
      <el-tab-pane label="基本信息" name="basic">
        <!-- LC_BLOCK: tab-基本信息 -->
        <lc-form ref="basicFormRef" table-name="lc_gzjh" :id="recordId" :mode="formMode" layout-mode="standard" @success="handleFormSuccess" />
        <!-- /LC_BLOCK -->
      </el-tab-pane>

      <!-- 计划事项页签 -->
      <el-tab-pane label="计划事项" name="items">
        <!-- LC_BLOCK: tab-计划事项 -->
        <lc-relate-form-list
          v-if="recordId"
          table-name="lc_gzjh"
          :id="recordId"
          :main-id="recordId"
        />
        <!-- /LC_BLOCK -->
        <div v-else class="empty-tip">请先保存基本信息后再管理计划事项</div>
      </el-tab-pane>

      <!-- 审批记录页签 -->
      <el-tab-pane label="审批记录" name="audit">
        <!-- LC_BLOCK: tab-审批记录 -->
        <lc-audit-record
          v-if="recordId"
          :instance-id="recordId"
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
const basicFormRef = ref(null);

const handleFormSuccess = (data) => {
  const newId = (data && typeof data === 'object') ? data.id : data;
  if (newId) {
    router.replace({
      path: route.path,
      query: { ...route.query, id: newId, mode: 'edit' }
    });
  } else {
    router.back();
  }
};
</script>

<style scoped>
.gzjh-detail-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
}

.detail-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.detail-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 20px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}

.detail-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.empty-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 200px;
  color: #909399;
  font-size: 14px;
}
</style>
