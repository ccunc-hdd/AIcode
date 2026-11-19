<template>
  <div class="prop-group">
    <el-form label-position="top" size="small">
      <el-form-item label="动态显示条件 (ShowConfig)">
        <div class="condition-header">
          <span>满足以下条件时显示当前控件</span>
          <el-radio-group v-model="showConfig.condition" size="small">
            <el-radio-button label="and">全部(与)</el-radio-button>
            <el-radio-button label="or">任一(或)</el-radio-button>
          </el-radio-group>
        </div>

        <div class="rules-list">
          <div
            v-for="(rule, idx) in showConfig.configs"
            :key="idx"
            class="rule-row"
          >
            <el-input v-model="rule.field" placeholder="依赖字段名" style="flex: 1;" />
            <el-select v-model="rule.op" placeholder="条件" style="width: 90px;">
              <el-option label="等于" value="eq" />
              <el-option label="不等于" value="ne" />
              <el-option label="大于" value="gt" />
              <el-option label="小于" value="lt" />
              <el-option label="包含" value="contains" />
            </el-select>
            <el-input v-model="rule.value" placeholder="目标值" style="flex: 1;" />
            <el-button type="danger" link icon="Delete" @click="removeRule(idx)" />
          </div>

          <el-button type="primary" plain size="small" style="width: 100%; margin-top: 6px;" @click="addRule">
            + 添加显隐规则
          </el-button>
        </div>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ComponentItem, ShowConfig } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const showConfig = computed<ShowConfig>(() => {
  if (!props.item.showConfig) {
    props.item.showConfig = {
      show: true,
      condition: 'and',
      configs: []
    }
  }
  return props.item.showConfig
})

function addRule() {
  showConfig.value.configs.push({
    field: '',
    op: 'eq',
    value: ''
  })
}

function removeRule(idx: number) {
  showConfig.value.configs.splice(idx, 1)
}
</script>

<style scoped>
.prop-group {
  padding: 8px 0;
}
.condition-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 12px;
  color: #64748b;
}
.rules-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.rule-row {
  display: flex;
  gap: 4px;
  align-items: center;
}
</style>
