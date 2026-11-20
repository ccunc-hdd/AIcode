<template>
  <div class="style-prop-editor">
    <el-form label-position="top" size="small" class="custom-form">
      <!-- 背景颜色与快速调色板 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>背景颜色</span>
            <span class="color-hex-text">{{ style['background-color'] || '默认透明' }}</span>
          </div>
        </template>
        <div class="color-picker-row">
          <el-color-picker v-model="style['background-color']" show-alpha />
          <div class="palette-chips">
            <span
              v-for="c in presetColors"
              :key="c"
              class="color-chip"
              :style="{ backgroundColor: c }"
              :title="c"
              @click="style['background-color'] = c"
            />
          </div>
        </div>
      </el-form-item>

      <!-- 边框圆角快捷阶梯 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>边框圆角 (border-radius)</span>
          </div>
        </template>
        <div class="radius-presets">
          <div
            v-for="r in radiusPresets"
            :key="r.val"
            class="radius-pill"
            :class="{ active: style['border-radius'] === r.val }"
            @click="style['border-radius'] = r.val"
          >
            {{ r.label }}
          </div>
        </div>
        <el-input v-model="style['border-radius']" placeholder="自定义圆角，例如 6px" clearable style="margin-top: 6px;" />
      </el-form-item>

      <!-- 文字排版对齐 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>文本对齐方式</span>
          </div>
        </template>
        <div class="align-group">
          <div
            v-for="a in alignOptions"
            :key="a.val"
            class="align-btn"
            :class="{ active: (style['text-align'] || 'left') === a.val }"
            @click="style['text-align'] = a.val"
          >
            {{ a.label }}
          </div>
        </div>
      </el-form-item>

      <!-- 阴影预设卡片 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>立体阴影 (box-shadow)</span>
          </div>
        </template>
        <el-select v-model="style['box-shadow']" placeholder="选择阴影模式" style="width: 100%;">
          <el-option label="无阴影 (扁平无凹凸)" value="none" />
          <el-option label="极简微阴影 (0 1px 3px rgba(0,0,0,0.06))" value="0 1px 3px 0 rgba(0, 0, 0, 0.06)" />
          <el-option label="柔和立体投影 (0 2px 12px rgba(0,0,0,0.08))" value="0 2px 12px 0 rgba(0,0,0,0.08)" />
          <el-option label="卡片悬浮高光 (0 8px 24px rgba(0,0,0,0.12))" value="0 8px 24px 0 rgba(0,0,0,0.12)" />
        </el-select>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const style = computed(() => {
  if (!props.item.style) {
    props.item.style = {}
  }
  return props.item.style
})

const presetColors = [
  '#ffffff',
  '#f8fafc',
  '#eff6ff',
  '#f0fdf4',
  '#fefce8',
  '#fef2f2',
  '#faf5ff'
]

const radiusPresets = [
  { label: '直角 0px', val: '0px' },
  { label: '圆角 4px', val: '4px' },
  { label: '圆润 8px', val: '8px' },
  { label: '胶囊 16px', val: '16px' }
]

const alignOptions = [
  { label: '居左', val: 'left' },
  { label: '居中', val: 'center' },
  { label: '居右', val: 'right' }
]
</script>

<style scoped>
.style-prop-editor {
  padding: 4px 0;
}
.custom-form :deep(.el-form-item) {
  margin-bottom: 14px;
}
.form-item-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  font-size: 12px;
  font-weight: 500;
  color: #475569;
}
.color-hex-text {
  font-size: 11px;
  font-family: monospace;
  color: #94a3b8;
}

/* 颜色选择行 */
.color-picker-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.palette-chips {
  display: flex;
  gap: 6px;
  flex: 1;
}
.color-chip {
  width: 22px;
  height: 22px;
  border-radius: 4px;
  border: 1px solid #cbd5e1;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.color-chip:hover {
  transform: scale(1.15);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
}

/* 圆角预设 */
.radius-presets {
  display: flex;
  gap: 6px;
  width: 100%;
}
.radius-pill {
  flex: 1;
  text-align: center;
  font-size: 11px;
  padding: 5px 0;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  border-radius: 4px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.15s ease;
}
.radius-pill:hover {
  border-color: #93c5fd;
  color: #2563eb;
}
.radius-pill.active {
  background-color: #eff6ff;
  border-color: #3b82f6;
  color: #2563eb;
  font-weight: 600;
}

/* 对齐组 */
.align-group {
  display: flex;
  gap: 6px;
  width: 100%;
}
.align-btn {
  flex: 1;
  text-align: center;
  font-size: 12px;
  padding: 6px 0;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  border-radius: 6px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.15s ease;
}
.align-btn:hover {
  border-color: #cbd5e1;
  color: #334155;
}
.align-btn.active {
  background-color: #eff6ff;
  border-color: #3b82f6;
  color: #2563eb;
  font-weight: 600;
}
</style>
