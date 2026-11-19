<template>
  <div class="prop-group">
    <el-form label-position="top" size="small">
      <el-form-item label="组件显示名称">
        <el-input v-model="item.nameDisplay" placeholder="例如：用户姓名" />
      </el-form-item>

      <el-form-item label="字段标识 (columnName)">
        <el-input v-model="item.columnName" placeholder="例如：user_name" />
      </el-form-item>

      <el-form-item label="栅格宽度 (1-24)">
        <el-slider v-model="item.w" :min="1" :max="24" :marks="{ 6: '1/4', 12: '半行', 24: '整行' }" />
      </el-form-item>

      <el-form-item label="占位提示文字 (placeholder)">
        <el-input v-model="item.placeholder" placeholder="请输入占位提示" />
      </el-form-item>

      <el-form-item label="默认值">
        <el-input v-model="item.defaultValue" placeholder="请输入默认值" />
      </el-form-item>

      <!-- 下拉/单选/多选的选项配置 -->
      <template v-if="['select', 'radio', 'checkbox'].includes(item.displayType)">
        <el-divider content-position="left">静态选项列表</el-divider>
        <div class="options-manager">
          <div
            v-for="(opt, idx) in item.optionsArray || []"
            :key="idx"
            class="option-row"
          >
            <el-input v-model="opt.label" placeholder="标签" style="flex: 1;" />
            <el-input v-model="opt.value" placeholder="值" style="flex: 1;" />
            <el-button
              type="danger"
              link
              icon="Delete"
              @click="removeOption(idx)"
            />
          </div>
          <el-button type="primary" plain size="small" style="width: 100%; margin-top: 6px;" @click="addOption">
            添加选项
          </el-button>
        </div>
      </template>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

function addOption() {
  if (!props.item.optionsArray) {
    props.item.optionsArray = []
  }
  const idx = props.item.optionsArray.length + 1
  props.item.optionsArray.push({
    label: `选项${idx}`,
    value: `${idx}`
  })
}

function removeOption(idx: number) {
  props.item.optionsArray?.splice(idx, 1)
}
</script>

<style scoped>
.prop-group {
  padding: 8px 0;
}
.options-manager {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.option-row {
  display: flex;
  gap: 6px;
  align-items: center;
}
</style>
