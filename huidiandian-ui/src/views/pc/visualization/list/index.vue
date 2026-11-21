<template>
  <div class="app-container visualization-list-page">
    <!-- 1. 当前模块提示条 (若带 moduleId 参数进入) -->
    <div v-if="queryParams.moduleId && currentModelInfo" class="module-context-banner">
      <div class="banner-left">
        <el-icon class="banner-icon"><Grid /></el-icon>
        <div class="banner-info">
          <span class="banner-title">当前业务模块：{{ currentModelInfo.tableComment || currentModelInfo.moduleName || currentModelInfo.tableName }}</span>
          <span class="banner-subtitle">物理表名: <code>{{ currentModelInfo.tableName }}</code></span>
        </div>
      </div>
      <div class="banner-right">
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

        <el-table-column label="发布版本" width="110" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.currentVersion" size="small" type="success" effect="plain" class="version-badge">
              {{ scope.row.currentVersion }}
            </el-tag>
            <el-tag v-else size="small" type="info" effect="plain">未发布</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="最后修改时间" prop="updateTime" width="170" align="center" />

        <el-table-column label="操作" width="190" align="center" fixed="right">
          <template #default="scope">
            <div class="action-buttons-wrap">
              <el-button link type="primary" icon="Grid" @click="handleOpenDesigner(scope.row)">设计</el-button>
              <el-button link type="success" icon="View" @click="handlePreviewPage(scope.row)">预览</el-button>
              <el-dropdown trigger="click" @command="(cmd: string) => handleDropdownCommand(cmd, scope.row)">
                <el-button link type="info" class="more-action-btn">
                  更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu class="table-action-dropdown">
                    <el-dropdown-item command="compile">
                      <el-icon><Cpu /></el-icon> 在线编译
                    </el-dropdown-item>
                    <el-dropdown-item command="version">
                      <el-icon><Clock /></el-icon> 版本管理
                    </el-dropdown-item>
                    <el-dropdown-item command="edit">
                      <el-icon><Edit /></el-icon> 编辑信息
                    </el-dropdown-item>
                    <el-dropdown-item command="newTab">
                      <el-icon><Position /></el-icon> 新窗口打开
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" divided style="color: #f56c6c;">
                      <el-icon><Delete /></el-icon> 删除页面
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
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
        <!-- 新增模式：不需要手动选择，自动给默认值并只读展示 -->
        <el-form-item v-if="dialogMode === 'add'" label="所属业务模型">
          <div class="default-model-wrapper">
            <el-tag type="primary" effect="plain" class="default-model-tag">
              <el-icon style="margin-right: 4px;"><Connection /></el-icon>
              <span>{{ getModelComment(form.moduleId) || '系统默认模型' }}</span>
              <span v-if="getModelTableName(form.moduleId)" style="color:#64748b;margin-left:4px;">({{ getModelTableName(form.moduleId) }})</span>
            </el-tag>
            <span class="default-model-hint">（已自动分配默认业务模型，无需手动选择）</span>
          </div>
        </el-form-item>

        <!-- 编辑模式：保留下拉选择以支持按需调整模型 -->
        <el-form-item v-else label="所属业务模型" prop="moduleId">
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

    <!-- 7. 历史版本管理对话框 -->
    <el-dialog
      v-model="versionDialogVisible"
      :title="'历史版本管理 - ' + (currentVersionPage?.name || currentVersionPage?.pageName || '')"
      width="880px"
      append-to-body
      destroy-on-close
    >
      <div class="version-dialog-content">
        <div class="version-dialog-header">
          <div class="header-tip">
            <el-icon style="color: #409eff; margin-right: 4px;"><InfoFilled /></el-icon>
            每次在设计器或列表点击“在线编译”，系统会自动递增版本号并留存 SFC 源码快照，支持随时回退与查看。
          </div>
          <el-tag v-if="currentVersionPage?.currentVersion" type="success" effect="light">
            当前生效版本：{{ currentVersionPage.currentVersion }}
          </el-tag>
        </div>

        <el-table
          v-loading="versionLoading"
          :data="versionList"
          border
          size="small"
          style="width: 100%; margin-top: 12px;"
        >
          <el-table-column label="版本号" prop="versionNum" width="130" align="center">
            <template #default="{ row }">
              <span style="font-weight: 600;">{{ row.versionNum }}</span>
              <el-tag
                v-if="row.versionNum === currentVersionPage?.currentVersion"
                size="small"
                type="success"
                effect="dark"
                style="margin-left: 6px; transform: scale(0.85);"
              >当前</el-tag>
            </template>
          </el-table-column>

          <el-table-column label="路由 / 模块路径" prop="modulePath" min-width="180" show-overflow-tooltip />

          <el-table-column label="源码大小" width="100" align="center">
            <template #default="{ row }">
              <span>{{ formatBytes(row.sourceLength) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="发布时间" prop="createTime" width="160" align="center" />

          <el-table-column label="操作人" prop="createBy" width="110" align="center" show-overflow-tooltip />

          <el-table-column label="操作" width="200" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" icon="View" @click="handleViewVersionSource(row)">查看源码</el-button>
              <el-button
                link
                type="warning"
                icon="RefreshLeft"
                :disabled="row.versionNum === currentVersionPage?.currentVersion"
                @click="handleRollbackVersion(row)"
              >回退到此版本</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!versionLoading && versionList.length === 0" description="暂无历史版本记录，请先点击在线编译发布" />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="versionDialogVisible = false">关闭</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 8. 版本源码查看对话框 -->
    <el-dialog
      v-model="sourceViewVisible"
      :title="'版本源码快照 - ' + viewingVersionNum"
      width="900px"
      append-to-body
      destroy-on-close
    >
      <div class="code-editor-box">
        <div class="editor-header">
          <span class="tab-title">{{ currentVersionPage?.pageName }} ({{ viewingVersionNum }})</span>
          <div class="actions">
            <el-button link type="primary" size="small" @click="copyVersionSource">
              <el-icon><CopyDocument /></el-icon> 复制代码
            </el-button>
          </div>
        </div>
        <el-input
          v-model="viewingSourceCode"
          type="textarea"
          :rows="20"
          readonly
          class="dark-code-editor"
        />
      </div>
    </el-dialog>

    <!-- 9. 页面实时预览对话框 -->
    <el-dialog
      v-model="previewDialogVisible"
      :title="'页面实时预览 - ' + (previewPage?.name || previewPage?.pageName || '')"
      width="85%"
      top="4vh"
      append-to-body
      destroy-on-close
      class="preview-dialog"
    >
      <div class="preview-dialog-header">
        <div class="header-left">
          <span class="route-badge">访问路由：<code>{{ previewRoutePath }}</code></span>
          <el-tag v-if="previewPage?.currentVersion" size="small" type="success" effect="plain" style="margin-left: 8px;">
            生效版本：{{ previewPage.currentVersion }}
          </el-tag>
          <el-tag v-else size="small" type="warning" effect="plain" style="margin-left: 8px;">
            未编译发布
          </el-tag>
        </div>
        <div class="header-right">
          <el-button size="small" type="primary" plain icon="Position" @click="handleOpenInNewTab(previewPage)">
            新窗口全屏打开
          </el-button>
        </div>
      </div>
      <div class="preview-dialog-body">
        <dynamic-renderer
          v-if="previewDialogVisible && previewRoutePath"
          :path="previewRoutePath"
          :key="previewRoutePath + '-' + previewDialogKey"
        />
      </div>
    </el-dialog>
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
  compileTemplate,
  getTemplateVersions,
  rollbackTemplateVersion
} from '@/api/visualization/design'
import { listModelTable } from '@/api/lowCode/model'
import {
  Grid,
  Document,
  CopyDocument,
  Cpu,
  Check,
  Position,
  Clock,
  View,
  RefreshLeft,
  InfoFilled,
  Edit,
  Delete,
  ArrowDown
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

// 页面实时预览相关状态
const previewDialogVisible = ref(false)
const previewPage = ref<any>(null)
const previewDialogKey = ref(0)

const previewRoutePath = computed(() => {
  if (!previewPage.value) return ''
  return getPageRoutePath(previewPage.value)
})

// 版本管理相关状态
const versionDialogVisible = ref(false)
const versionLoading = ref(false)
const versionList = ref<any[]>([])
const currentVersionPage = ref<any>(null)
const sourceViewVisible = ref(false)
const viewingVersionNum = ref('')
const viewingSourceCode = ref('')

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
  moduleId: [
    {
      validator: (rule: any, value: any, callback: any) => {
        // 新增模式下自动填充默认值，无需手动选择；编辑模式下校验必须有值
        if (dialogMode.value === 'add' || value) {
          callback()
        } else {
          callback(new Error('请选择关联业务模型'))
        }
      },
      trigger: 'change'
    }
  ],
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

function resolveDefaultModuleId(): string {
  // 1. 优先使用当前列表过滤条件中指定的模型ID
  if (queryParams.moduleId) {
    return String(queryParams.moduleId)
  }
  // 2. 其次使用路由 URL 中的 moduleId 参数
  const routeModId = (route.query.moduleId as string) || ''
  if (routeModId) {
    return String(routeModId)
  }
  // 3. 再次默认使用可用业务模型的第一项
  if (modelOptions.value.length > 0 && modelOptions.value[0]?.id) {
    return String(modelOptions.value[0].id)
  }
  // 4. 兜底默认值
  return '1'
}

async function fetchModelOptions() {
  try {
    const res = await listModelTable({ page: 1, size: 500 })
    const dataObj = res.data || res
    modelOptions.value = Array.isArray(dataObj.records)
      ? dataObj.records
      : (Array.isArray(dataObj.rows) ? dataObj.rows : (Array.isArray(dataObj) ? dataObj : []))

    // 若当前正在新增对话框中且尚未填入模型，自动设置默认值
    if (dialogMode.value === 'add' && (!form.moduleId || form.moduleId === '1')) {
      form.moduleId = resolveDefaultModuleId()
    }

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

function getPageRoutePath(row: any): string {
  if (!row) return ''
  const tableName = getModelTableName(row.moduleId) || 'common'
  const pName = row.pageName || (row.id + '.vue')
  const pageCode = pName.replace(/\.vue$/i, '').trim()
  return `/dynamic/${tableName}/${pageCode}`
}

function handlePreviewPage(row: any) {
  previewPage.value = row
  previewDialogKey.value++
  previewDialogVisible.value = true
}

function handleOpenInNewTab(row: any) {
  if (!row) return
  const path = getPageRoutePath(row)
  window.open(path, '_blank')
}

function handleDropdownCommand(command: string, row: any) {
  switch (command) {
    case 'compile':
      handleOnlineCompile(row)
      break
    case 'version':
      handleOpenVersionHistory(row)
      break
    case 'edit':
      handleOpenEditDialog(row)
      break
    case 'newTab':
      handleOpenInNewTab(row)
      break
    case 'delete':
      handleDelete(row)
      break
  }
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
  form.moduleId = resolveDefaultModuleId()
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
  if (!form.moduleId) {
    form.moduleId = resolveDefaultModuleId()
  }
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
    let publishedVer = ''
    try {
      const res: any = await compileTemplate(row.id)
      if (res.code === 200 || res.code === 0) {
        sfc = res.sfcCode || res.data?.sfcCode || res.data || ''
        currentRoutePath.value = res.routePath || ''
        currentMenuName.value = res.menuName || row.name || ''
        publishedVer = res.version || res.data?.version || ''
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
      publishedVer = genRes.version || genRes.data?.version || ''
    }

    generatedCode.value = sfc
    codeDrawerVisible.value = true
    const verTip = publishedVer ? `（新版本：${publishedVer}）` : ''
    if (currentRoutePath.value) {
      ElMessage.success(`在线编译发布成功${verTip}，已同步生成系统访问菜单：【${currentMenuName.value}】！`)
    } else {
      ElMessage.success(`在线编译发布成功${verTip}！`)
    }
    // 自动刷新列表，显示最新版本号
    getList()
  } catch (e: any) {
    ElMessage.error('在线编译失败: ' + (e?.message || ''))
  }
}

// 打开版本历史管理弹窗
async function handleOpenVersionHistory(row: any) {
  currentVersionPage.value = row
  versionDialogVisible.value = true
  loadVersionList(row.id)
}

// 加载历史版本列表
async function loadVersionList(templateId: string) {
  versionLoading.value = true
  try {
    const res: any = await getTemplateVersions(templateId)
    versionList.value = res.data || []
  } catch (e: any) {
    ElMessage.error('加载历史版本列表失败: ' + (e?.message || ''))
    versionList.value = []
  } finally {
    versionLoading.value = false
  }
}

// 查看指定版本的 Vue SFC 源码快照
function handleViewVersionSource(row: any) {
  viewingVersionNum.value = row.versionNum || ''
  viewingSourceCode.value = row.vueSource || '// 暂无源码'
  sourceViewVisible.value = true
}

// 复制代码快照
function copyVersionSource() {
  if (!viewingSourceCode.value) return
  if (navigator.clipboard) {
    navigator.clipboard.writeText(viewingSourceCode.value)
    ElMessage.success('版本源码已复制到剪贴板！')
  } else {
    const textArea = document.createElement('textarea')
    textArea.value = viewingSourceCode.value
    document.body.appendChild(textArea)
    textArea.select()
    document.execCommand('copy')
    document.body.removeChild(textArea)
    ElMessage.success('版本源码已复制到剪贴板！')
  }
}

// 回退到指定历史版本
async function handleRollbackVersion(row: any) {
  try {
    await ElMessageBox.confirm(
      `确定要将页面回退到历史版本【${row.versionNum}】吗？回退后系统将恢复该版本的 Vue 页面源码并立即生效！`,
      '确认版本回滚',
      {
        confirmButtonText: '确定回退',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    versionLoading.value = true
    await rollbackTemplateVersion(currentVersionPage.value.id, row.versionNum)
    ElMessage.success(`回滚成功！已成功恢复至版本【${row.versionNum}】`)
    if (currentVersionPage.value) {
      currentVersionPage.value.currentVersion = row.versionNum
    }
    // 重新获取列表与刷新当前版本
    getList()
    loadVersionList(currentVersionPage.value.id)
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error('版本回滚失败: ' + (e?.message || ''))
    }
  } finally {
    versionLoading.value = false
  }
}

function formatBytes(bytes: number) {
  if (!bytes) return '0 B'
  if (bytes < 1024) return `${bytes} B`
  return `${(bytes / 1024).toFixed(1)} KB`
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

/* 默认模型只读显示 */
.default-model-wrapper {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.default-model-tag {
  display: inline-flex;
  align-items: center;
  font-size: 13px;
  padding: 4px 10px;
  border-radius: 6px;
}
.default-model-hint {
  font-size: 12px;
  color: #64748b;
}

/* 版本管理弹窗样式 */
.version-badge {
  font-weight: 600;
  border-radius: 4px;
}
.version-dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #f8fafc;
  padding: 10px 14px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
}
.header-tip {
  font-size: 12px;
  color: #475569;
  display: flex;
  align-items: center;
}

/* 操作列与更多下拉菜单 */
.action-buttons-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}
.more-action-btn {
  display: inline-flex;
  align-items: center;
  color: #64748b !important;
  font-size: 13px;
  padding: 0 4px;
}
.more-action-btn:hover {
  color: #409eff !important;
}

/* 预览弹窗样式 */
.preview-dialog :deep(.el-dialog__body) {
  padding: 12px 20px 20px;
  background-color: #f8fafc;
}
.preview-dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 10px 16px;
  border-radius: 8px;
  margin-bottom: 12px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}
.preview-dialog-header .header-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.preview-dialog-header .route-badge {
  font-size: 13px;
  color: #334155;
}
.preview-dialog-header .route-badge code {
  background-color: #f1f5f9;
  padding: 2px 8px;
  border-radius: 4px;
  color: #0284c7;
  font-family: monospace;
  font-weight: 600;
}
.preview-dialog-body {
  min-height: 560px;
  max-height: 76vh;
  overflow-y: auto;
  background: #ffffff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}
</style>
