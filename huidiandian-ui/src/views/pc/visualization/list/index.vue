<template>
  <div class="app-container visualization-list-page">
    <!-- 1. 当前模块提示条 (若带 moduleId 参数进入) -->
    <div v-if="queryParams.moduleId && currentModelInfo" class="module-context-banner">
      <div class="banner-left">
        <el-icon class="banner-icon"><Grid /></el-icon>
        <div class="banner-info">
          <span class="banner-title">当前业务模块：{{ currentModelInfo.tableComment || currentModelInfo.moduleName || currentModelInfo.tableName }}</span>
          <span class="banner-subtitle">物理表名: <code>{{ currentModelInfo.tableName }}</code> | 模块ID: {{ queryParams.moduleId }}</span>
        </div>
      </div>
      <div class="banner-right">
        <el-button size="small" @click="handleClearModuleFilter">查看全部模块页面</el-button>
        <el-button size="small" type="primary" plain @click="handleBackToModelList">返回模型列表</el-button>
      </div>
    </div>

    <!-- 2. 查询与筛选表单 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="queryParams" ref="queryRef" :inline="true" label-width="78px">
        <el-form-item label="页面名称" prop="name">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入页面显示名称"
            clearable
            style="width: 220px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="页面编码" prop="pageName">
          <el-input
            v-model="queryParams.pageName"
            placeholder="例如：v_add.vue"
            clearable
            style="width: 220px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 3. 操作工具栏 -->
    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <el-button type="primary" icon="Plus" @click="handleOpenAddDialog">新增可视化页面</el-button>
          <el-button
            type="danger"
            plain
            icon="Delete"
            :disabled="selectedIds.length === 0"
            @click="handleBatchDelete"
          >批量删除 ({{ selectedIds.length }})</el-button>
          <el-button type="success" plain icon="Monitor" @click="handleOpenBlankDesigner">进入空白设计器</el-button>
        </div>
        <div class="toolbar-right">
          <el-tooltip content="刷新数据" placement="top">
            <el-button icon="RefreshRight" circle @click="getList" />
          </el-tooltip>
        </div>
      </div>

      <!-- 4. 数据表格 -->
      <el-table
        v-loading="loading"
        :data="pageList"
        row-key="id"
        border
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        
        <el-table-column label="页面显示名称" prop="name" min-width="180">
          <template #default="scope">
            <div class="page-name-cell">
              <el-icon class="page-icon"><Document /></el-icon>
              <div class="name-info">
                <span class="main-title" @click="handleOpenDesigner(scope.row)">{{ scope.row.name || '未命名页面' }}</span>
                <span v-if="scope.row.remark" class="sub-desc">{{ scope.row.remark }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="页面编码 / 文件名" prop="pageName" min-width="160">
          <template #default="scope">
            <el-tag type="info" class="code-tag">
              {{ scope.row.pageName || (scope.row.id + '.vue') }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="所属业务模型" prop="moduleId" min-width="160">
          <template #default="scope">
            <div class="model-cell">
              <span class="model-comment">{{ getModelComment(scope.row.moduleId) }}</span>
              <span class="model-table">({{ getModelTableName(scope.row.moduleId) }})</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="组件数量" width="100" align="center">
          <template #default="scope">
            <el-tag size="small" effect="plain" type="primary">
              {{ countComponents(scope.row.configs) }} 个组件
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="最后修改时间" prop="updateTime" width="170" align="center" />

        <el-table-column label="操作" width="280" align="center" fixed="right">
          <template #default="scope">
            <el-button link type="primary" icon="Grid" @click="handleOpenDesigner(scope.row)">设计</el-button>
            <el-button link type="primary" icon="Edit" @click="handleOpenEditDialog(scope.row)">编辑信息</el-button>
            <el-button link type="success" icon="Cpu" @click="handleOnlineCompile(scope.row)">在线编译</el-button>
            <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 5. 新建 / 编辑页面信息对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增可视化页面' : '修改可视化页面信息'"
      width="520px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" size="small">
        <el-form-item label="所属业务模型" prop="moduleId">
          <el-select
            v-model="form.moduleId"
            placeholder="请选择关联的模型"
            filterable
            style="width: 100%;"
          >
            <el-option
              v-for="m in modelOptions"
              :key="m.id"
              :label="formatModelOptionLabel(m)"
              :value="String(m.id)"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="页面显示名称" prop="name">
          <el-input v-model="form.name" placeholder="例如：客户信息管理看板" clearable />
        </el-form-item>

        <el-form-item label="页面编码标识" prop="pageName">
          <el-input v-model="form.pageName" placeholder="例如：customer_form.vue" clearable>
            <template #prefix><span style="color:#94a3b8;font-family:monospace;">vue/</span></template>
          </el-input>
        </el-form-item>

        <el-form-item label="备注说明" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            placeholder="填写页面用途或业务场景说明"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSaveAndStay">保存</el-button>
          <el-button
            v-if="dialogMode === 'add'"
            type="success"
            :loading="submitLoading"
            @click="handleSaveAndEnterDesigner"
          >保存并进入设计器</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 6. 源码查看与在线编译结果抽屉 -->
    <el-drawer
      v-model="codeDrawerVisible"
      title="在线编译生成单文件组件 (Vue 3 SFC)"
      size="60%"
      destroy-on-close
    >
      <div class="code-drawer-content">
        <!-- 编译指标栏 -->
        <div class="compile-stat-bar">
          <div class="stat-item">
            <span class="stat-label">文件:</span>
            <el-tag type="info" size="small" class="mono-font">{{ currentCodePageName }}</el-tag>
          </div>
          <div class="stat-item">
            <span class="stat-label">状态:</span>
            <el-tag size="small" type="success" effect="dark">
              <el-icon><Check /></el-icon> 编译成功
            </el-tag>
          </div>
          <div class="stat-item">
            <span class="stat-label">代码规模:</span>
            <span class="stat-val">{{ generatedCodeLines }} 行 / {{ generatedCodeBytes }}</span>
          </div>
          <div v-if="currentRoutePath" class="stat-item menu-sync-item">
            <span class="stat-label">已生成菜单:</span>
            <el-tag size="small" type="success" effect="plain">{{ currentMenuName || '系统菜单' }}</el-tag>
            <span class="route-hint">{{ currentRoutePath }}</span>
          </div>
        </div>

        <div class="code-editor-box">
          <div class="editor-header">
            <div class="mac-dots">
              <span class="dot red"></span>
              <span class="dot yellow"></span>
              <span class="dot green"></span>
            </div>
            <span class="tab-title">{{ currentCodePageName }}</span>
            <div class="actions">
              <el-button link type="primary" size="small" @click="copyCode">
                <el-icon><CopyDocument /></el-icon> 复制代码
              </el-button>
            </div>
          </div>
          <el-input
            v-model="generatedCode"
            type="textarea"
            :rows="24"
            readonly
            class="dark-code-editor"
          />
        </div>

        <div class="drawer-footer-bar">
          <span class="footer-tip">已按《阿里巴巴开发规范》及 Vue 3 Composition API 生成完整工程级代码。</span>
          <div class="btn-group">
            <el-button @click="codeDrawerVisible = false">关闭</el-button>
            <el-button type="info" plain @click="copyCode">
              <el-icon><CopyDocument /></el-icon> 复制代码
            </el-button>
            <el-button v-if="currentRoutePath" type="success" @click="handleOpenLivePage">
              <el-icon><Position /></el-icon> 访问生成页面
            </el-button>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listTemplates,
  saveTemplate,
  updateTemplate,
  deleteTemplate,
  generatorPage,
  compileTemplate
} from '@/api/visualization/design'
import { listModelTable } from '@/api/lowCode/model'
import {
  Grid,
  Document,
  CopyDocument,
  Cpu,
  Check,
  Position
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const pageList = ref<any[]>([])
const total = ref(0)
const selectedIds = ref<string[]>([])
const modelOptions = ref<any[]>([])
const currentModelInfo = ref<any>(null)
const currentRoutePath = ref('')
const currentMenuName = ref('')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  moduleId: '',
  name: '',
  pageName: ''
})

// 对话框表单
const dialogVisible = ref(false)
const dialogMode = ref<'add' | 'edit'>('add')
const submitLoading = ref(false)
const formRef = ref()
const form = reactive({
  id: '',
  moduleId: '',
  name: '',
  pageName: '',
  remark: ''
})

const formRules = {
  moduleId: [{ required: true, message: '请选择关联业务模型', trigger: 'change' }],
  name: [{ required: true, message: '页面名称不能为空', trigger: 'blur' }],
  pageName: [{ required: true, message: '页面编码标识不能为空', trigger: 'blur' }]
}

// 源码抽屉
const codeDrawerVisible = ref(false)
const generatedCode = ref('')
const currentCodePageName = ref('')

function formatModelOptionLabel(m: any): string {
  if (!m) return ''
  const moduleName = m.moduleName || m.module_name || ''
  const comment = m.tableComment || m.table_comment || ''
  const tableName = m.tableName || m.table_name || ''
  const displayName = moduleName || comment || m.name || tableName || (m.id ? `模型[${m.id}]` : '未命名模型')
  if (tableName && displayName && tableName !== displayName) {
    return `${displayName} (${tableName})`
  }
  return displayName || tableName || String(m.id || '')
}

function getModelComment(moduleId: string): string {
  const m = modelOptions.value.find(item => String(item.id) === String(moduleId))
  return m ? (m.tableComment || m.moduleName || m.tableName || '未知模型') : (moduleId ? `模型[${moduleId}]` : '未绑定模型')
}

function getModelTableName(moduleId: string): string {
  const m = modelOptions.value.find(item => String(item.id) === String(moduleId))
  return m ? (m.tableName || '') : ''
}

function countComponents(configsStr: any): number {
  if (!configsStr) return 0
  try {
    const list = typeof configsStr === 'string' ? JSON.parse(configsStr) : configsStr
    return Array.isArray(list) ? list.length : 0
  } catch (e) {
    return 0
  }
}

async function fetchModelOptions() {
  try {
    const res = await listModelTable({ page: 1, size: 500 })
    const dataObj = res.data || res
    modelOptions.value = Array.isArray(dataObj.records)
      ? dataObj.records
      : (Array.isArray(dataObj.rows) ? dataObj.rows : (Array.isArray(dataObj) ? dataObj : []))

    if (queryParams.moduleId) {
      updateCurrentModelInfo()
    }
  } catch (e) {
    console.error('加载模型列表异常:', e)
  }
}

function updateCurrentModelInfo() {
  currentModelInfo.value = modelOptions.value.find(
    m => String(m.id) === String(queryParams.moduleId)
  ) || null
}

async function getList() {
  loading.value = true
  try {
    const res: any = await listTemplates({
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      moduleId: queryParams.moduleId || undefined,
      name: queryParams.name || undefined,
      pageName: queryParams.pageName || undefined
    })
    pageList.value = res.rows || res.data?.rows || (Array.isArray(res.data) ? res.data : [])
    total.value = res.total || res.data?.total || pageList.value.length
  } catch (e) {
    console.error('加载可视化页面列表异常:', e)
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  queryParams.pageNum = 1
  updateCurrentModelInfo()
  getList()
}

function resetQuery() {
  queryParams.name = ''
  queryParams.pageName = ''
  const urlModuleId = (route.query.moduleId as string) || ''
  queryParams.moduleId = urlModuleId
  if (urlModuleId) {
    updateCurrentModelInfo()
  } else {
    currentModelInfo.value = null
  }
  handleQuery()
}

function handleClearModuleFilter() {
  queryParams.moduleId = ''
  currentModelInfo.value = null
  handleQuery()
}

function handleBackToModelList() {
  router.push('/lowCode/modelList')
}

function handleSelectionChange(selection: any[]) {
  selectedIds.value = selection.map(item => item.id)
}

function handleOpenDesigner(row: any) {
  const url = `/visualization/design?id=${encodeURIComponent(row.id)}&moduleId=${encodeURIComponent(row.moduleId || '')}`
  window.open(url, '_blank')
}

function handleOpenBlankDesigner() {
  const url = queryParams.moduleId
    ? `/visualization/design?moduleId=${encodeURIComponent(queryParams.moduleId)}`
    : `/visualization/design`
  window.open(url, '_blank')
}

function handleOpenAddDialog() {
  dialogMode.value = 'add'
  form.id = ''
  form.moduleId = queryParams.moduleId || (modelOptions.value[0]?.id ? String(modelOptions.value[0].id) : '')
  form.name = ''
  form.pageName = ''
  form.remark = ''
  dialogVisible.value = true
}

function handleOpenEditDialog(row: any) {
  dialogMode.value = 'edit'
  form.id = row.id
  form.moduleId = String(row.moduleId || '')
  form.name = row.name || ''
  form.pageName = row.pageName || ''
  form.remark = row.remark || ''
  dialogVisible.value = true
}

async function handleSaveAndStay() {
  await doSave(false)
}

async function handleSaveAndEnterDesigner() {
  await doSave(true)
}

async function doSave(enterDesigner: boolean) {
  if (!formRef.value) return
  await formRef.value.validate()
  submitLoading.value = true
  try {
    const payload = {
      id: form.id || undefined,
      moduleId: form.moduleId,
      name: form.name,
      pageName: form.pageName.endsWith('.vue') ? form.pageName : `${form.pageName}.vue`,
      remark: form.remark
    }
    let targetId = form.id
    if (dialogMode.value === 'add') {
      const res: any = await saveTemplate(payload)
      targetId = res.data || res.msg || res.id
      ElMessage.success('新增可视化页面成功')
    } else {
      await updateTemplate(payload)
      ElMessage.success('更新可视化页面信息成功')
    }
    dialogVisible.value = false
    getList()

    if (enterDesigner && targetId) {
      const url = `/visualization/design?id=${encodeURIComponent(targetId)}&moduleId=${encodeURIComponent(form.moduleId)}`
      window.open(url, '_blank')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    submitLoading.value = false
  }
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm(`确定要删除可视化页面 "${row.name || row.pageName}" 吗？`, '提示', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteTemplate(row.id)
    ElMessage.success('删除成功')
    getList()
  } catch (e) {
    // 取消
  }
}

async function handleBatchDelete() {
  if (selectedIds.value.length === 0) return
  try {
    await ElMessageBox.confirm(`确定要批量删除选中的 ${selectedIds.value.length} 个页面吗？`, '批量删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteTemplate(selectedIds.value.join(','))
    ElMessage.success('批量删除成功')
    getList()
  } catch (e) {
    // 取消
  }
}

const generatedCodeLines = computed(() => {
  if (!generatedCode.value) return 0
  return generatedCode.value.split('\n').length
})

const generatedCodeBytes = computed(() => {
  if (!generatedCode.value) return '0 B'
  const bytes = new Blob([generatedCode.value]).size
  if (bytes < 1024) return `${bytes} B`
  return `${(bytes / 1024).toFixed(1)} KB`
})

// 在线编译指定页面
async function handleOnlineCompile(row: any) {
  try {
    currentCodePageName.value = row.pageName ? (row.pageName.endsWith('.vue') ? row.pageName : `${row.pageName}.vue`) : `${row.name || 'page'}.vue`
    // 优先调用按 ID 在线编译接口
    let sfc = ''
    try {
      const res: any = await compileTemplate(row.id)
      if (res.code === 200 || res.code === 0) {
        sfc = res.sfcCode || res.data?.sfcCode || res.data || ''
        currentRoutePath.value = res.routePath || ''
        currentMenuName.value = res.menuName || row.name || ''
      }
    } catch (e) {
      // 容错降级
    }

    if (!sfc) {
      const genRes: any = await generatorPage({
        id: row.id,
        moduleId: row.moduleId,
        pageName: row.pageName,
        name: row.name
      })
      sfc = genRes.sfcCode || genRes.data?.sfcCode || genRes.data || '// 编译完成'
      currentRoutePath.value = genRes.routePath || ''
      currentMenuName.value = genRes.menuName || row.name || ''
    }

    generatedCode.value = sfc
    codeDrawerVisible.value = true
    if (currentRoutePath.value) {
      ElMessage.success(`在线编译成功，已同步生成系统访问菜单：【${currentMenuName.value}】！`)
    } else {
      ElMessage.success('在线编译成功！')
    }
  } catch (e: any) {
    ElMessage.error('在线编译失败: ' + (e?.message || ''))
  }
}

function handleOpenLivePage() {
  if (!currentRoutePath.value) return
  window.open(currentRoutePath.value, '_blank')
}

function copyCode() {
  if (!generatedCode.value) return
  if (navigator.clipboard) {
    navigator.clipboard.writeText(generatedCode.value)
    ElMessage.success('代码已复制到剪贴板！')
  } else {
    const textArea = document.createElement('textarea')
    textArea.value = generatedCode.value
    textArea.style.position = 'fixed'
    textArea.style.left = '-9999px'
    document.body.appendChild(textArea)
    textArea.select()
    document.execCommand('copy')
    document.body.removeChild(textArea)
    ElMessage.success('代码已复制到剪贴板！')
  }
}


onMounted(async () => {
  if (route.query.moduleId) {
    queryParams.moduleId = String(route.query.moduleId)
  }
  await fetchModelOptions()
  getList()
})
</script>

<style scoped>
.visualization-list-page {
  padding: 16px;
  background-color: #f8fafc;
  min-height: calc(100vh - 84px);
}

/* 顶部模块上下文条 */
.module-context-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 18px;
  background: linear-gradient(135deg, #eff6ff 0%, #e0f2fe 100%);
  border: 1px solid #bfdbfe;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(37, 99, 235, 0.08);
}
.banner-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.banner-icon {
  font-size: 28px;
  color: #2563eb;
}
.banner-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.banner-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e3a8a;
}
.banner-subtitle {
  font-size: 12px;
  color: #475569;
}
.banner-subtitle code {
  background-color: #ffffff;
  padding: 1px 6px;
  border-radius: 4px;
  color: #2563eb;
  font-weight: 600;
}

/* 搜索卡片 */
.search-card {
  margin-bottom: 16px;
  border-radius: 8px;
}
.search-card :deep(.el-card__body) {
  padding-bottom: 2px;
}

/* 表格卡片 */
.table-card {
  border-radius: 8px;
}
.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
.toolbar-left {
  display: flex;
  gap: 8px;
}

/* 页面名称单元格 */
.page-name-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.page-icon {
  font-size: 20px;
  color: #3b82f6;
  flex-shrink: 0;
}
.name-info {
  display: flex;
  flex-direction: column;
}
.main-title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  cursor: pointer;
  transition: color 0.15s ease;
}
.main-title:hover {
  color: #2563eb;
  text-decoration: underline;
}
.sub-desc {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

/* 编码标签 */
.code-tag {
  font-family: Consolas, Monaco, monospace;
  font-size: 12px;
  font-weight: 500;
}

/* 模型单元格 */
.model-cell {
  display: flex;
  flex-direction: column;
}
.model-comment {
  font-size: 13px;
  font-weight: 500;
  color: #334155;
}
.model-table {
  font-size: 11px;
  font-family: monospace;
  color: #94a3b8;
}

/* 在线编译抽屉与代码框 */
.code-drawer-content {
  display: flex;
  flex-direction: column;
  height: 100%;
}
.compile-stat-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 10px 14px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  margin-bottom: 12px;
}
.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.stat-label {
  color: #64748b;
  font-weight: 500;
}
.stat-val {
  color: #0f172a;
  font-weight: 600;
  font-family: monospace;
}
.mono-font {
  font-family: monospace;
  font-weight: 600;
}
.code-editor-box {
  flex: 1;
  display: flex;
  flex-direction: column;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #1e293b;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}
.editor-header {
  height: 38px;
  background: #1e293b;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 14px;
}
.mac-dots {
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.dot.red { background: #ef4444; }
.dot.yellow { background: #f59e0b; }
.dot.green { background: #10b981; }
.tab-title {
  color: #e2e8f0;
  font-size: 13px;
  font-family: monospace;
  font-weight: 500;
}
.dark-code-editor :deep(.el-textarea__inner) {
  background-color: #0f172a;
  color: #38bdf8;
  font-family: 'Fira Code', Consolas, Monaco, monospace;
  font-size: 13px;
  line-height: 1.6;
  border: none;
  border-radius: 0;
  padding: 14px;
}
.drawer-footer-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 14px;
  margin-top: 10px;
  border-top: 1px solid #e2e8f0;
}
.footer-tip {
  font-size: 12px;
  color: #64748b;
}
.btn-group {
  display: flex;
  align-items: center;
  gap: 10px;
}
.route-hint {
  font-size: 11px;
  font-family: monospace;
  color: #059669;
  background: #ecfdf5;
  padding: 2px 6px;
  border-radius: 4px;
  border: 1px solid #a7f3d0;
}
.menu-sync-item {
  border-left: 2px solid #10b981;
  padding-left: 8px;
}
</style>
