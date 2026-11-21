<template>
  <div class="basic-prop-editor">
    <el-form label-position="top" size="small" class="custom-form">
      <!-- 字段来源与新建状态横幅 -->
      <div v-if="item.fromModel" class="field-source-banner from-model-banner">
        <div class="banner-top">
          <el-tag type="success" size="small" effect="dark" round>已绑定模型字段</el-tag>
          <span class="banner-key">{{ item.columnName }}</span>
        </div>
        <div class="banner-desc">该组件直接引用业务模型物理列，保存时无需且不会创建新字段。</div>
      </div>
      <div v-else-if="item.isNewColumn" class="field-source-banner new-column-banner">
        <div class="banner-top">
          <el-tag type="warning" size="small" effect="dark" round>待新建数据库字段</el-tag>
          <span class="banner-hint">组件库拖入</span>
        </div>
        <div class="banner-desc">保存或在线编译时，系统将自动在关联业务模型表中新增该物理列并同步元数据。</div>
      </div>

      <!-- 组件标题与字段名 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>显示标签 (Label)</span>
            <span class="label-hint">表单项左侧文字</span>
          </div>
        </template>
        <el-input v-model="item.nameDisplay" placeholder="例如：用户姓名" clearable />
      </el-form-item>

      <el-form-item v-if="item.fromModel || item.isNewColumn || item.columnName">
        <template #label>
          <div class="form-item-label">
            <span>字段标识 (columnName)</span>
            <span class="label-hint">{{ item.fromModel ? '物理列名 (已锁定)' : '数据库物理列英文键名' }}</span>
          </div>
        </template>
        <el-input
          v-model="item.columnName"
          :disabled="item.fromModel"
          placeholder="例如：user_name"
          clearable
        >
          <template #prefix>
            <span class="field-prefix">#</span>
          </template>
        </el-input>
      </el-form-item>

      <!-- 待新建字段的数据库物理存储类型 -->
      <el-form-item v-if="item.isNewColumn && !item.fromModel">
        <template #label>
          <div class="form-item-label">
            <span>数据库存储类型 (columnType)</span>
            <span class="label-hint">物理表建表类型</span>
          </div>
        </template>
        <el-select v-model="item.columnType" placeholder="请选择字段类型" style="width: 100%;">
          <el-option label="单行字符 (VARCHAR 255)" value="VARCHAR(255)" />
          <el-option label="长文本 / 富文本 (TEXT)" value="TEXT" />
          <el-option label="整数 (INT)" value="INT" />
          <el-option label="大整数 / 关联ID (BIGINT)" value="BIGINT" />
          <el-option label="高精度小数 / 金额 (DECIMAL 18,2)" value="DECIMAL(18,2)" />
          <el-option label="日期时间 (DATETIME)" value="DATETIME" />
          <el-option label="超长字符 (VARCHAR 500)" value="VARCHAR(500)" />
        </el-select>
      </el-form-item>

      <!-- 栅格占比快捷选择与滑块 -->
      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>栅格占比 (宽度)</span>
            <span class="grid-value-pill">{{ isFullWidth ? '固定整行 (24)' : `${gridSpan} / 24 栅格` }}</span>
          </div>
        </template>
        <template v-if="isFullWidth">
          <div class="full-width-hint">
            <el-icon style="margin-right: 4px;"><InfoFilled /></el-icon>
            此类组件固定通栏独占整行 (24 栅格)
          </div>
        </template>
        <template v-else>
          <div class="grid-preset-row">
            <div
              v-for="preset in gridPresets"
              :key="preset.val"
              class="grid-pill"
              :class="{ active: gridSpan === preset.val }"
              @click="gridSpan = preset.val"
            >
              {{ preset.label }}
            </div>
          </div>
          <el-slider
            v-model="gridSpan"
            :min="4"
            :max="24"
            :show-tooltip="true"
            class="custom-slider"
          />
        </template>
      </el-form-item>

      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>占位提示 (Placeholder)</span>
          </div>
        </template>
        <el-input v-model="item.placeholder" placeholder="例如：请输入内容" clearable />
      </el-form-item>

      <el-form-item>
        <template #label>
          <div class="form-item-label">
            <span>默认初始值</span>
          </div>
        </template>
        <el-input v-model="item.defaultValue" placeholder="未输入时的默认值" clearable />
      </el-form-item>

      <!-- 下拉/单选/多选/级联选项配置 -->
      <template v-if="['select', 'radio', 'checkbox', 'checkbox-group', 'cascader', 'transfer'].includes(item.displayType)">
        <div class="options-section-header">
          <span class="section-title">数据选项配置</span>
          <div class="preset-dropdown">
            <el-dropdown trigger="click" @command="applyPresetOptions">
              <el-button link type="primary" size="small">
                <span>预设模板</span>
                <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="yesno">是 / 否</el-dropdown-item>
                  <el-dropdown-item command="gender">男 / 女</el-dropdown-item>
                  <el-dropdown-item command="status">正常 / 停用</el-dropdown-item>
                  <el-dropdown-item command="priority">高 / 中 / 低</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <div class="options-container">
          <div
            v-for="(opt, idx) in item.optionsArray || []"
            :key="idx"
            class="option-card"
          >
            <span class="option-idx">{{ idx + 1 }}</span>
            <el-input v-model="opt.label" placeholder="选项名称" size="small" style="flex: 1;" />
            <el-input v-model="opt.value" placeholder="值" size="small" style="flex: 1;" />
            <el-button
              type="danger"
              link
              size="small"
              class="del-opt-btn"
              @click="removeOption(idx)"
            >
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>

          <el-button
            type="primary"
            plain
            size="small"
            class="add-opt-btn"
            @click="addOption"
          >
            <el-icon><Plus /></el-icon>
            <span>添加选项</span>
          </el-button>
        </div>
      </template>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { Plus, Delete, ArrowDown, InfoFilled } from '@element-plus/icons-vue'

const props = defineProps<{
  item: ComponentItem
}>()

const fullWidthTypes = ['alert', 'divider', 'canvas', 'collapse', 'tabs']
const isFullWidth = computed(() => fullWidthTypes.includes(props.item?.displayType))

const gridSpan = computed<number>({
  get() {
    if (isFullWidth.value) return 24
    let raw = Number(props.item?.span ?? props.item?.w)
    if (!raw || isNaN(raw) || raw < 4) {
      return 12
    }
    return Math.min(24, Math.max(4, Math.round(raw)))
  },
  set(val: number) {
    if (isFullWidth.value) {
      if (props.item) {
        props.item.w = 24
        props.item.span = 24
      }
      return
    }
    const safeVal = Math.min(24, Math.max(4, Math.round(Number(val) || 12)))
    if (props.item) {
      props.item.w = safeVal
      props.item.span = safeVal
    }
  }
})

// 自动检测与修复传入组件的合法栅格，杜绝任何等于 0 或 undefined 的非法状态
watch(
  () => props.item,
  (newItem) => {
    if (!newItem) return
    if (fullWidthTypes.includes(newItem.displayType)) {
      newItem.w = 24
      newItem.span = 24
    } else {
      let raw = Number(newItem.span ?? newItem.w)
      if (!raw || isNaN(raw) || raw < 4) {
        raw = 12
      }
      const safe = Math.min(24, Math.max(4, Math.round(raw)))
      newItem.w = safe
      newItem.span = safe
    }
  },
  { immediate: true }
)

const gridPresets = [
  { label: '1/4行 (6)', val: 6 },
  { label: '1/3行 (8)', val: 8 },
  { label: '半行 (12)', val: 12 },
  { label: '整行 (24)', val: 24 }
]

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

function applyPresetOptions(type: string) {
  if (type === 'yesno') {
    props.item.optionsArray = [
      { label: '是', value: '1' },
      { label: '否', value: '0' }
    ]
  } else if (type === 'gender') {
    props.item.optionsArray = [
      { label: '男', value: '1' },
      { label: '女', value: '2' }
    ]
  } else if (type === 'status') {
    props.item.optionsArray = [
      { label: '正常', value: '0' },
      { label: '停用', value: '1' }
    ]
  } else if (type === 'priority') {
    props.item.optionsArray = [
      { label: '高', value: 'high' },
      { label: '中', value: 'medium' },
      { label: '低', value: 'low' }
    ]
  }
}
</script>

<style scoped>
.basic-prop-editor {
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
.label-hint {
  font-size: 11px;
  color: #94a3b8;
  font-weight: normal;
}
.field-prefix {
  color: #3b82f6;
  font-weight: 700;
  font-size: 13px;
}

/* 栅格预设卡片 */
.grid-value-pill {
  font-size: 11px;
  font-weight: 600;
  color: #2563eb;
  background-color: #eff6ff;
  padding: 1px 6px;
  border-radius: 4px;
}
.grid-preset-row {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
  width: 100%;
}
.grid-pill {
  flex: 1;
  text-align: center;
  font-size: 11px;
  padding: 4px 0;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  border-radius: 4px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.15s ease;
}
.grid-pill:hover {
  border-color: #93c5fd;
  color: #2563eb;
}
.grid-pill.active {
  background-color: #eff6ff;
  border-color: #3b82f6;
  color: #2563eb;
  font-weight: 600;
}
.custom-slider {
  margin-top: -4px;
}

/* 选项区域 */
.options-section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px dashed #e2e8f0;
}
.section-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.options-container {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.option-card {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  transition: border-color 0.2s ease;
}
.option-card:hover {
  border-color: #cbd5e1;
}
.option-idx {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background-color: #e2e8f0;
  color: #64748b;
  font-size: 10px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.del-opt-btn {
  color: #94a3b8;
  padding: 4px;
}
.del-opt-btn:hover {
  color: #ef4444;
}
.add-opt-btn {
  width: 100%;
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border-style: dashed;
}
.full-width-hint {
  font-size: 12px;
  color: #64748b;
  background-color: #f1f5f9;
  border: 1px dashed #cbd5e1;
  padding: 6px 10px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  width: 100%;
  box-sizing: border-box;
}

/* 字段来源横幅样式 */
.field-source-banner {
  padding: 10px 12px;
  border-radius: 8px;
  margin-bottom: 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.from-model-banner {
  background-color: #f0fdf4;
  border: 1px solid #bbf7d0;
}
.new-column-banner {
  background-color: #fffbeb;
  border: 1px solid #fde68a;
}
.banner-top {
  display: flex;
  align-items: center;
  gap: 8px;
}
.banner-key {
  font-size: 12px;
  font-weight: 600;
  font-family: monospace;
  color: #15803d;
}
.banner-hint {
  font-size: 11px;
  color: #b45309;
}
.banner-desc {
  font-size: 11px;
  line-height: 1.4;
  color: #475569;
}
</style>
