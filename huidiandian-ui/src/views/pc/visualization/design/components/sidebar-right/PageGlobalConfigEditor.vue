<template>
  <div class="page-global-panel">
    <el-form label-position="top" size="small" class="custom-form">
      <!-- 1. 页面基本信息分组 -->
      <div class="config-section">
        <div class="section-badge">
          <el-icon class="section-icon"><Document /></el-icon>
          <span>基础页面标识</span>
        </div>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>页面显示名称</span>
            </div>
          </template>
          <el-input v-model="store.template.name" placeholder="例如：用户管理页面" clearable />
        </el-form-item>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>页面编码 / pageName</span>
              <span class="label-hint">用于生成 SFC 文件名</span>
            </div>
          </template>
          <el-input v-model="store.template.pageName" placeholder="例如：user_manage.vue" clearable>
            <template #prefix><span class="code-prefix">vue/</span></template>
          </el-input>
        </el-form-item>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>关联业务模型</span>
              <span v-if="store.template.moduleId" class="model-id-pill">ID: {{ store.template.moduleId }}</span>
            </div>
          </template>
          <el-select
            v-model="store.template.moduleId"
            placeholder="请选择关联的业务模型"
            filterable
            clearable
            style="width: 100%;"
          >
            <el-option
              v-for="m in modelList"
              :key="String(m.id || m.tableName || Math.random())"
              :label="formatModelLabel(m)"
              :value="String(m.id || '')"
            >
              <div class="model-option-item">
                <span class="model-opt-name">{{ getModelDisplayName(m) }}</span>
                <span v-if="getModelTableStr(m)" class="model-opt-table">({{ getModelTableStr(m) }})</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
      </div>

      <!-- 2. 表单全局排版与画布布局 -->
      <div class="config-section">
        <div class="section-badge">
          <el-icon class="section-icon"><Brush /></el-icon>
          <span>表单排版与风格</span>
        </div>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>标签对齐方式 (labelPosition)</span>
            </div>
          </template>
          <div class="align-pills">
            <div
              v-for="pos in labelPositions"
              :key="pos.val"
              class="align-pill"
              :class="{ active: (store.formConf.labelPosition || 'right') === pos.val }"
              @click="store.formConf.labelPosition = pos.val"
            >
              {{ pos.label }}
            </div>
          </div>
        </el-form-item>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>全局标签宽度</span>
              <span class="value-badge">{{ store.formConf.labelWidth || 100 }} px</span>
            </div>
          </template>
          <el-slider
            v-model="store.formConf.labelWidth"
            :min="60"
            :max="180"
            :step="5"
            class="custom-slider"
          />
        </el-form-item>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>画布全局背景色</span>
            </div>
          </template>
          <div class="bg-picker-row">
            <el-color-picker v-model="store.formConf.bgColor" />
            <div class="bg-presets">
              <span
                v-for="bg in bgPresets"
                :key="bg.color"
                class="bg-chip"
                :style="{ backgroundColor: bg.color }"
                :title="bg.name"
                @click="store.formConf.bgColor = bg.color"
              />
            </div>
          </div>
        </el-form-item>
      </div>

      <!-- 3. 生命周期自定义脚本 -->
      <div class="config-section">
        <div class="section-badge">
          <el-icon class="section-icon"><Tickets /></el-icon>
          <span>生命周期业务逻辑</span>
        </div>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>页面装载完成执行 (onloadJs)</span>
              <el-button link type="primary" size="small" @click="insertOnloadSample">插入示例</el-button>
            </div>
          </template>
          <div class="code-editor-wrapper">
            <el-input
              v-model="store.formConf.onloadJs"
              type="textarea"
              :rows="4"
              class="code-textarea"
              placeholder="// 可访问 formData 与当前页面上下文&#10;console.log('页面初始化完毕');"
            />
          </div>
        </el-form-item>

        <el-form-item>
          <template #label>
            <div class="form-item-label">
              <span>提交前钩子 (beforeSubmitJs)</span>
              <el-button link type="primary" size="small" @click="insertBeforeSubmitSample">插入示例</el-button>
            </div>
          </template>
          <div class="code-editor-wrapper">
            <el-input
              v-model="store.formConf.beforeSubmitJs"
              type="textarea"
              :rows="4"
              class="code-textarea"
              placeholder="// 返回 false 可阻止表单保存&#10;if (!formData.name) return false;"
            />
          </div>
        </el-form-item>
      </div>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import { Document, Connection, Brush, Tickets } from '@element-plus/icons-vue'
import { listModelTable } from '@/api/lowCode/model'

const store = useVisualizationDesignerStore()
const modelList = ref<any[]>([])

function cleanStr(val: any): string {
  if (val === undefined || val === null) return ''
  const s = String(val).trim()
  if (s === 'undefined' || s === 'null') return ''
  return s
}

function getModelDisplayName(m: any): string {
  if (!m) return '未命名模型'
  const comment = cleanStr(m.tableComment || m.table_comment)
  const moduleName = cleanStr(m.moduleName || m.module_name)
  const name = cleanStr(m.name)
  const tableName = cleanStr(m.tableName || m.table_name)
  const idStr = cleanStr(m.id)

  return comment || moduleName || name || tableName || (idStr ? `业务模型[${idStr}]` : '未命名模型')
}

function getModelTableStr(m: any): string {
  if (!m) return ''
  const t = cleanStr(m.tableName || m.table_name)
  const d = getModelDisplayName(m)
  if (t === d) return ''
  return t
}

function formatModelLabel(m: any): string {
  if (!m) return ''
  const displayName = getModelDisplayName(m)
  const tableStr = getModelTableStr(m)
  if (tableStr) {
    return `${displayName} (${tableStr})`
  }
  return displayName || cleanStr(m.id) || '业务模型'
}

async function fetchModelList() {
  try {
    const res = await listModelTable({ page: 1, size: 200 })
    const dataObj = res.data || res
    const rawList = Array.isArray(dataObj.records)
      ? dataObj.records
      : (Array.isArray(dataObj.rows) ? dataObj.rows : (Array.isArray(dataObj) ? dataObj : []))
    modelList.value = rawList || []
    if (!store.template.moduleId && modelList.value.length > 0) {
      store.template.moduleId = String(modelList.value[0].id)
    }
  } catch (e) {
    console.error('加载模型列表失败:', e)
  }
}

onMounted(() => {
  fetchModelList()
})

const labelPositions = [
  { label: '右对齐 (推荐)', val: 'right' },
  { label: '左对齐', val: 'left' },
  { label: '顶部对齐', val: 'top' }
]

const bgPresets = [
  { name: '极简白', color: '#ffffff' },
  { name: '浅雅灰', color: '#f8fafc' },
  { name: '静谧蓝', color: '#f0f9ff' },
  { name: '象牙米', color: '#fafaf9' },
  { name: '薄荷绿', color: '#f0fdf4' }
]

function insertOnloadSample() {
  store.formConf.onloadJs = `// 页面初始化完成回调
console.log('当前表单数据对象:', formData);
// 示例：动态为特定字段赋初值
if (!formData.createTime) {
  formData.createTime = new Date().toISOString().slice(0, 10);
}`
}

function insertBeforeSubmitSample() {
  store.formConf.beforeSubmitJs = `// 表单提交前校验拦截
// 返回 false 或抛出异常均可阻止提交保存
if (formData.title && formData.title.length < 2) {
  ElMessage.warning('标题长度不能少于2个字符');
  return false;
}
return true;`
}
</script>

<style scoped>
.page-global-panel {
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
.code-prefix {
  font-family: monospace;
  font-size: 11px;
  color: #94a3b8;
}
.model-id-pill {
  font-family: monospace;
  font-size: 11px;
  color: #2563eb;
  background-color: #eff6ff;
  padding: 1px 6px;
  border-radius: 4px;
}

/* 分组小节 */
.config-section {
  background-color: #ffffff;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  padding: 12px 14px;
  margin-bottom: 14px;
  box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.03);
}
.section-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f1f5f9;
}
.section-icon {
  font-size: 16px;
  color: #3b82f6;
}

/* 标签对齐分段药丸 */
.align-pills {
  display: flex;
  gap: 6px;
  width: 100%;
}
.align-pill {
  flex: 1;
  text-align: center;
  font-size: 11px;
  padding: 6px 0;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  border-radius: 6px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.15s ease;
}
.align-pill:hover {
  border-color: #93c5fd;
  color: #2563eb;
}
.align-pill.active {
  background-color: #eff6ff;
  border-color: #3b82f6;
  color: #2563eb;
  font-weight: 600;
}
.value-badge {
  font-size: 11px;
  font-weight: 600;
  color: #2563eb;
  background-color: #eff6ff;
  padding: 1px 6px;
  border-radius: 4px;
}
.custom-slider {
  margin-top: -4px;
}

/* 背景预设 */
.bg-picker-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.bg-presets {
  display: flex;
  gap: 6px;
  flex: 1;
}
.bg-chip {
  width: 22px;
  height: 22px;
  border-radius: 4px;
  border: 1px solid #cbd5e1;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.bg-chip:hover {
  transform: scale(1.15);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
}

.model-option-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.model-opt-name {
  font-weight: 500;
  color: #1e293b;
}
.model-opt-table {
  font-size: 11px;
  color: #94a3b8;
  margin-left: 8px;
}

/* 深色代码文本框 */
.code-editor-wrapper {
  border-radius: 6px;
  overflow: hidden;
}
.code-textarea :deep(.el-textarea__inner) {
  background-color: #0f172a;
  color: #38bdf8;
  font-family: Consolas, 'Fira Code', Monaco, monospace;
  font-size: 12px;
  line-height: 1.6;
  border: 1px solid #334155;
  border-radius: 6px;
}
.code-textarea :deep(.el-textarea__inner:focus) {
  border-color: #38bdf8;
  box-shadow: 0 0 0 1px #38bdf8;
}
</style>
