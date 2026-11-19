<template>
  <div class="prop-group">
    <el-form label-position="top" size="small">
      <el-form-item label="校验与交互控制">
        <div class="switch-row">
          <span>是否必填</span>
          <el-switch
            :model-value="item.required === 1"
            @update:model-value="item.required = $event ? 1 : 0"
          />
        </div>
        <div class="switch-row">
          <span>是否禁用</span>
          <el-switch
            :model-value="item.disabled === 1"
            @update:model-value="item.disabled = $event ? 1 : 0"
          />
        </div>
        <div class="switch-row">
          <span>是否只读</span>
          <el-switch
            :model-value="item.readonly === 1"
            @update:model-value="item.readonly = $event ? 1 : 0"
          />
        </div>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import type { ComponentItem } from '../../../types/designer'

defineProps<{
  item: ComponentItem
}>()
</script>

<style scoped>
.prop-group {
  padding: 8px 0;
}
.switch-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 0;
  border-bottom: 1px solid #f1f5f9;
  font-size: 13px;
  color: #334155;
}
</style>
