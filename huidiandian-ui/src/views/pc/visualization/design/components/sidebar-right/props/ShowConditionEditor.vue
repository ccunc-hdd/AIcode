<template>
  <div class="show-condition-editor">
    <div class="condition-top-bar">
      <div class="bar-title">
        <span>显隐判定模式</span>
        <span class="bar-subtitle">满足条件时组件显示</span>
      </div>
      <el-radio-group v-model="showConfig.condition" size="small">
        <el-radio-button label="and">全部满足 (AND)</el-radio-button>
        <el-radio-button label="or">任一满足 (OR)</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 规则列表 -->
    <div class="rules-container">
      <div v-if="showConfig.configs.length === 0" class="empty-rules-box">
        <p class="empty-text">当前无显隐联动规则，组件默认常驻显示</p>
      </div>

      <div
        v-for="(rule, idx) in showConfig.configs"
        :key="idx"
        class="rule-card"
      >
        <div class="rule-card-header">
          <span class="rule-tag">条件 #{{ idx + 1 }}</span>
          <el-button type="danger" link size="small" @click="removeRule(idx)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
        <div class="rule-fields">
          <el-input
            v-model="rule.field"
            placeholder="监听字段名 (如 status)"
            size="small"
            style="flex: 1;"
          />
          <el-select v-model="rule.op" placeholder="条件" size="small" style="width: 100px;">
            <el-option label="等于 (=)" value="eq" />
            <el-option label="不等于 (!=)" value="ne" />
            <el-option label="大于 (>)" value="gt" />
            <el-option label="小于 (<)" value="lt" />
            <el-option label="包含 (in)" value="contains" />
            <el-option label="不为空 (notEmpty)" value="notEmpty" />
          </el-select>
          <el-input
            v-if="rule.op !== 'notEmpty'"
            v-model="rule.value"
            placeholder="目标值"
            size="small"
            style="flex: 1;"
          />
        </div>
      </div>

      <el-button
        type="primary"
        plain
        size="small"
        class="add-rule-btn"
        @click="addRule"
      >
        <el-icon><Plus /></el-icon>
        <span>新增显隐判断规则</span>
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ComponentItem, ShowConfig } from '../../../types/designer'
import { Plus, Delete } from '@element-plus/icons-vue'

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
.show-condition-editor {
  padding: 4px 0;
}
.condition-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px dashed #e2e8f0;
}
.bar-title {
  display: flex;
  flex-direction: column;
}
.bar-title span:first-child {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.bar-subtitle {
  font-size: 11px;
  color: #94a3b8;
}

/* 规则列表 */
.rules-container {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.empty-rules-box {
  padding: 16px 12px;
  text-align: center;
  background-color: #f8fafc;
  border: 1px dashed #e2e8f0;
  border-radius: 6px;
}
.empty-text {
  font-size: 12px;
  color: #94a3b8;
  margin: 0;
}
.rule-card {
  padding: 8px 10px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  transition: all 0.2s ease;
}
.rule-card:hover {
  border-color: #cbd5e1;
  background-color: #ffffff;
}
.rule-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.rule-tag {
  font-size: 11px;
  font-weight: 600;
  color: #6366f1;
  background-color: #eef2ff;
  padding: 1px 6px;
  border-radius: 4px;
}
.rule-fields {
  display: flex;
  gap: 4px;
  align-items: center;
}
.add-rule-btn {
  width: 100%;
  margin-top: 4px;
  border-style: dashed;
}
</style>
