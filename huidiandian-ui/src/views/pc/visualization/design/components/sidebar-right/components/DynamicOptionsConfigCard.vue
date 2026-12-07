<template>
  <div class="dynamic-options-config-card">
    <!-- 数据来源模式切换 -->
    <el-form-item label="数据来源模式">
      <el-radio-group v-model="ensureProps().dataSourceMode" size="small" @change="handleModeChange">
        <el-radio-button label="category">数据类别接口</el-radio-button>
        <el-radio-button label="customApi">第三方接口</el-radio-button>
        <el-radio-button label="static">静态选项列表</el-radio-button>
        <el-radio-button label="dict">系统数据字典</el-radio-button>
      </el-radio-group>
    </el-form-item>

    <!-- 1. 项目数据类别接口配置 -->
    <template v-if="(ensureProps().dataSourceMode || 'category') === 'category'">
      <div class="api-config-box">
        <!-- 接口格式提示规范卡片 -->
        <div class="api-format-tip">
          <div class="tip-title">
            <el-icon><InfoFilled /></el-icon>
            <span>项目数据类别接口规范说明</span>
          </div>
          <div class="tip-content">
            <p><strong>层级树接口格式：</strong><code>/system/categoryTree/tree?categoryType={类别编码}</code></p>
            <p><strong>平铺列表格式：</strong><code>/system/categoryTree/list?categoryType={类别编码}</code></p>
            <p class="tip-desc">适用于级联选择器（树形层级）、下拉框、单选/复选框（平铺类别）。支持匿名直接访问，标准返回 id, label, value, children。</p>
          </div>
        </div>

        <!-- 常用类别快捷选择与输入 -->
        <el-form-item label="快捷选择类别">
          <el-select
            v-model="ensureProps().categoryType"
            placeholder="选择或输入数据类别编码"
            filterable
            allow-create
            clearable
            style="width: 100%;"
            @change="handleCategoryTypeChange"
          >
            <el-option label="培训类别 (train_mode)" value="train_mode" />
            <el-option label="培训计划类型 (plan_type)" value="plan_type" />
            <el-option label="班级培训方式 (lc_training_class_cl_train_mode)" value="lc_training_class_cl_train_mode" />
            <el-option label="题目类型 (lc_question_rs_question_type)" value="lc_question_rs_question_type" />
            <el-option label="预算科目 (lc_plan_project_pl_budget_subject)" value="lc_plan_project_pl_budget_subject" />
          </el-select>
        </el-form-item>

        <el-form-item label="完整接口地址 (apiUrl)">
          <el-input
            v-model="ensureProps().apiUrl"
            placeholder="例如：/system/categoryTree/tree?categoryType=train_mode"
            clearable
          >
            <template #prepend>GET</template>
          </el-input>
        </el-form-item>
      </div>
    </template>

    <!-- 2. 第三方/自定义接口配置 -->
    <template v-else-if="ensureProps().dataSourceMode === 'customApi'">
      <div class="api-config-box">
        <div class="api-format-tip warning-tip">
          <div class="tip-title">
            <el-icon><InfoFilled /></el-icon>
            <span>第三方/自定义接口说明</span>
          </div>
          <div class="tip-content">
            <p><strong>接口地址规范：</strong>支持 <code>/api/...</code> 相对路径或 <code>http(s)://...</code> 完整地址。</p>
            <p class="tip-desc">返回的数据格式须为 JSON 数组，或包含 <code>data</code> / <code>rows</code> 数组的响应体。请务必配置下方的数据字段映射关系。</p>
          </div>
        </div>

        <el-form-item label="请求方式">
          <el-radio-group v-model="ensureProps().apiMethod" size="small">
            <el-radio-button label="get">GET</el-radio-button>
            <el-radio-button label="post">POST</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="接口请求URL">
          <el-input
            v-model="ensureProps().apiUrl"
            placeholder="例如：/api/system/user/list 或 http://..."
            clearable
          />
        </el-form-item>
      </div>
    </template>

    <!-- 3. 数据字典配置 -->
    <template v-else-if="ensureProps().dataSourceMode === 'dict'">
      <div class="api-config-box">
        <el-form-item label="系统字典编码 (dictType)">
          <el-input
            v-model="ensureProps().dictType"
            placeholder="例如：sys_user_sex / sys_normal_disable"
            clearable
          />
        </el-form-item>
        <p class="dict-tip">系统将自动从数据字典缓存中解析对应的字典选项列表。</p>
      </div>
    </template>

    <!-- 4. 静态选项配置 -->
    <template v-else-if="ensureProps().dataSourceMode === 'static'">
      <div class="options-manager-card">
        <div class="opt-header">
          <span class="opt-title">静态选项列表 ({{ ensureOptions().length }})</span>
          <el-button type="primary" link size="small" @click="addOption">
            <el-icon><Plus /></el-icon> 添加选项
          </el-button>
        </div>
        <div class="opt-list">
          <div v-for="(opt, idx) in ensureOptions()" :key="idx" class="opt-row">
            <el-input v-model="opt.label" placeholder="选项标签" size="small" class="opt-input-label" />
            <el-input v-model="opt.value" placeholder="选项键值" size="small" class="opt-input-value" />
            <el-button link type="danger" size="small" :disabled="ensureOptions().length <= 1" @click="removeOption(idx)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
      </div>
    </template>

    <!-- 动态模式下的数据映射关系与取数测试 -->
    <div v-if="['category', 'customApi'].includes(ensureProps().dataSourceMode || 'category')" class="mapping-section">
      <div class="section-sub-title">数据字段映射关系 (必填)</div>
      
      <div class="grid-2col">
        <el-form-item label="标签列 (labelField)">
          <el-input v-model="ensureProps().labelField" placeholder="默认 label" clearable />
        </el-form-item>
        <el-form-item label="键值列 (valueField)">
          <el-input v-model="ensureProps().valueField" placeholder="默认 value" clearable />
        </el-form-item>
      </div>

      <el-form-item v-if="isTree" label="子级列 (childrenField)">
        <el-input v-model="ensureProps().childrenField" placeholder="级联树子节点属性，默认 children" clearable />
      </el-form-item>

      <!-- 接口测试与实时联动按钮 -->
      <div class="test-action-bar">
        <el-button
          size="small"
          type="success"
          plain
          :loading="testing"
          :disabled="!ensureProps().apiUrl"
          @click="testApiExecution"
        >
          <el-icon><Connection /></el-icon> 测试接口取数
        </el-button>
        <span v-if="testResult" class="test-success-tag">成功获取 {{ testResult.length }} 条数据</span>
      </div>

      <!-- 测试结果就地预览与字段快捷映射 -->
      <div v-if="testResult" class="ds-preview-box">
        <div class="ds-preview-header">
          <span class="preview-title">接口数据预览</span>
          <el-button link type="primary" size="small" @click="testResult = null">收起</el-button>
        </div>
        <div v-if="detectedFields.length" class="ds-preview-fields">
          <span class="fields-label">检测到字段 (点击快捷映射):</span>
          <el-tag
            v-for="col in detectedFields"
            :key="col"
            size="small"
            effect="plain"
            class="field-tag"
            style="cursor: pointer;"
            @click="applyFieldMapping(col)"
          >{{ col }}</el-tag>
        </div>
        <pre class="ds-json-view">{{ JSON.stringify(testResult.slice(0, 2), null, 2) }}</pre>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus, Delete, InfoFilled, Connection } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import type { ComponentItem } from '../../../types/designer'

const props = withDefaults(
  defineProps<{
    item: ComponentItem
    isTree?: boolean
  }>(),
  {
    isTree: false
  }
)

const testing = ref(false)
const testResult = ref<any[] | null>(null)
const detectedFields = ref<string[]>([])

function ensureProps(): Record<string, any> {
  if (!props.item.props) {
    props.item.props = {}
  }
  const p = props.item.props
  // 级联选择器默认动态模式推荐 category
  if (!p.dataSourceMode) {
    p.dataSourceMode = props.isTree ? 'category' : 'static'
  }
  if (!p.labelField) p.labelField = 'label'
  if (!p.valueField) p.valueField = 'value'
  if (props.isTree && !p.childrenField) p.childrenField = 'children'
  if (p.dataSourceMode === 'category' && !p.apiUrl) {
    p.apiUrl = props.isTree ? '/system/categoryTree/tree' : '/system/categoryTree/list'
  }
  return p
}

function ensureOptions(): any[] {
  if (!Array.isArray(props.item.optionsArray)) {
    props.item.optionsArray = [
      { label: '选项一', value: '1' },
      { label: '选项二', value: '2' }
    ]
  }
  return props.item.optionsArray
}

function handleModeChange(mode: string) {
  const p = ensureProps()
  testResult.value = null
  detectedFields.value = []
  if (mode === 'category') {
    if (!p.apiUrl || p.apiUrl.includes('/api/')) {
      p.apiUrl = props.isTree
        ? `/system/categoryTree/tree${p.categoryType ? '?categoryType=' + p.categoryType : ''}`
        : `/system/categoryTree/list${p.categoryType ? '?categoryType=' + p.categoryType : ''}`
    }
  }
}

function handleCategoryTypeChange(val: string) {
  const p = ensureProps()
  const base = props.isTree ? '/system/categoryTree/tree' : '/system/categoryTree/list'
  p.apiUrl = val ? `${base}?categoryType=${val.trim()}` : base
}

function addOption() {
  const opts = ensureOptions()
  const nextIdx = opts.length + 1
  opts.push({
    label: `选项${nextIdx}`,
    value: String(nextIdx)
  })
}

function removeOption(idx: number) {
  const opts = ensureOptions()
  if (opts.length > 1) {
    opts.splice(idx, 1)
  }
}

function applyFieldMapping(col: string) {
  const p = ensureProps()
  if (!p.labelField || p.labelField === 'label') {
    p.labelField = col
    ElMessage.success(`已设 [${col}] 为标签列`)
  } else if (!p.valueField || p.valueField === 'value') {
    p.valueField = col
    ElMessage.success(`已设 [${col}] 为键值列`)
  } else if (props.isTree && (!p.childrenField || p.childrenField === 'children')) {
    p.childrenField = col
    ElMessage.success(`已设 [${col}] 为子级列`)
  } else {
    p.labelField = col
    ElMessage.success(`更新标签列为 [${col}]`)
  }
}

async function testApiExecution() {
  const p = ensureProps()
  if (!p.apiUrl) {
    ElMessage.warning('请先输入接口地址')
    return
  }
  testing.value = true
  testResult.value = null
  detectedFields.value = []
  try {
    const res: any = await request({
      url: p.apiUrl,
      method: p.apiMethod || 'get'
    })
    const list = res.data || res.rows || (Array.isArray(res) ? res : [])
    if (Array.isArray(list) && list.length > 0) {
      testResult.value = list
      detectedFields.value = Object.keys(list[0])
      // 同步测试数据到当前组件在画布上的预览
      const lblKey = p.labelField || 'label'
      const valKey = p.valueField || 'value'
      props.item.optionsArray = list.slice(0, 10).map((row: any) => ({
        label: row[lblKey] || row.label || row.name || row.title || String(row[valKey]),
        value: String(row[valKey] !== undefined ? row[valKey] : (row.value || row.id)),
        children: row[p.childrenField || 'children']
      }))
      ElMessage.success(`接口请求成功，返回 ${list.length} 条数据，已同步到画布预览`)
    } else {
      ElMessage.info('接口调用完成，返回数据为空或非列表')
    }
  } catch (e: any) {
    ElMessage.error('测试接口失败: ' + (e?.message || '网络异常'))
  } finally {
    testing.value = false
  }
}

onMounted(() => {
  ensureProps()
})
</script>

<style scoped>
.dynamic-options-config-card {
  width: 100%;
}
.api-config-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  margin-bottom: 10px;
}
.api-format-tip {
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 10px;
}
.warning-tip {
  background: #fffbeb;
  border-color: #fde68a;
}
.tip-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #1e40af;
  margin-bottom: 4px;
}
.warning-tip .tip-title {
  color: #b45309;
}
.tip-content p {
  margin: 2px 0;
  font-size: 11px;
  color: #334155;
  line-height: 1.5;
}
.tip-content code {
  background: #dbeafe;
  color: #1e3a8a;
  padding: 1px 4px;
  border-radius: 3px;
  font-family: monospace;
}
.tip-desc {
  color: #64748b !important;
  font-size: 11px;
}
.mapping-section {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  margin-top: 8px;
  margin-bottom: 10px;
}
.section-sub-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}
.grid-2col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.test-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
  margin-bottom: 8px;
}
.test-success-tag {
  font-size: 11px;
  color: #10b981;
  font-weight: 500;
}
.dict-tip {
  font-size: 11px;
  color: #64748b;
  margin: 4px 0 0 0;
}

/* 选项列表管理卡片 */
.options-manager-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  margin-bottom: 10px;
}
.opt-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.opt-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.opt-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.opt-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.opt-input-label {
  flex: 1.2;
}
.opt-input-value {
  flex: 1;
}

/* 数据预览区 */
.ds-preview-box {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  padding: 8px 10px;
  margin-top: 6px;
}
.ds-preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.preview-title {
  font-size: 11px;
  font-weight: 600;
  color: #334155;
}
.ds-preview-fields {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: 6px;
}
.fields-label {
  font-size: 11px;
  color: #64748b;
}
.field-tag {
  font-size: 10px;
  height: 18px;
  line-height: 16px;
  padding: 0 4px;
}
.ds-json-view {
  margin: 0;
  background: #0f172a;
  color: #38bdf8;
  padding: 8px;
  border-radius: 4px;
  font-size: 11px;
  font-family: Consolas, monospace;
  max-height: 120px;
  overflow-y: auto;
}
</style>
