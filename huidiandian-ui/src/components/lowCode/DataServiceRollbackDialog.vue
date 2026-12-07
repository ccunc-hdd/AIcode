<template>
  <el-dialog
    title="确认数据服务回滚"
    v-model="visible"
    width="720px"
    append-to-body
    :close-on-click-modal="false"
  >
    <el-alert
      type="warning"
      show-icon
      :closable="false"
      style="margin-bottom: 12px;"
      title="以下数据服务变更将被回滚。请逐项确认；未勾选项将保留当前数据库状态。"
    />
    <el-table :data="localItems" border size="small" max-height="360">
      <el-table-column width="55" align="center">
        <template #header>
          <el-checkbox v-model="allChecked" :indeterminate="indeterminate" @change="toggleAll" />
        </template>
        <template #default="{ row }">
          <el-checkbox v-model="row.checked" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.action === 'add' ? 'success' : 'warning'" size="small">
            {{ row.action === 'add' ? '新增' : '修改' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="code" label="服务编码" min-width="140" show-overflow-tooltip />
      <el-table-column prop="name" label="服务名称" min-width="120" show-overflow-tooltip />
      <el-table-column prop="actionLabel" label="回滚说明" min-width="160" show-overflow-tooltip />
    </el-table>
    <template #footer>
      <el-button @click="visible = false">取 消</el-button>
      <el-button type="danger" :disabled="selectedCount === 0" @click="handleConfirm">
        确认回滚（{{ selectedCount }} 项）
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue';

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  items: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['update:modelValue', 'confirm']);

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

const localItems = ref([]);

watch(() => props.items, (items) => {
  localItems.value = (items || []).map(item => ({ ...item, checked: item.checked !== false }));
}, { immediate: true, deep: true });

const selectedCount = computed(() => localItems.value.filter(i => i.checked).length);

const allChecked = computed({
  get: () => localItems.value.length > 0 && localItems.value.every(i => i.checked),
  set: () => {}
});

const indeterminate = computed(() => {
  const checked = selectedCount.value;
  return checked > 0 && checked < localItems.value.length;
});

function toggleAll(val) {
  localItems.value.forEach(item => {
    item.checked = val;
  });
}

function handleConfirm() {
  const confirmed = localItems.value.filter(i => i.checked);
  emit('confirm', confirmed);
  visible.value = false;
}
</script>
