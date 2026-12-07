<template>
  <div class="designer-toolbar">
    <div class="toolbar-left">
      <el-button link size="small" class="back-btn" @click="handleBackToList">
        <el-icon><ArrowLeft /></el-icon> 返回列表
      </el-button>
      <div class="brand-title">
        <el-icon class="brand-icon"><Grid /></el-icon>
        <span>可视化页面设计器</span>
      </div>
    </div>

    <!-- 中间：终端模式切换与撤销重做 -->
    <div class="toolbar-center">
      <el-radio-group
        :model-value="store.deviceMode"
        size="small"
        @update:model-value="handleDeviceChange"
      >
        <el-radio-button label="pc">
          <el-icon><Monitor /></el-icon> 电脑版
        </el-radio-button>
        <el-radio-button label="mobile">
          <el-icon><Iphone /></el-icon> 移动版
        </el-radio-button>
      </el-radio-group>

      <el-divider direction="vertical" />

      <el-tooltip content="撤销 (Ctrl+Z)" placement="bottom">
        <el-button
          circle
          size="small"
          :disabled="!store.canUndo"
          @click="store.undo"
        >
          <el-icon><Back /></el-icon>
        </el-button>
      </el-tooltip>

      <el-tooltip content="重做 (Ctrl+Y)" placement="bottom">
        <el-button
          circle
          size="small"
          :disabled="!store.canRedo"
          @click="store.redo"
        >
          <el-icon><Right /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- 右侧：功能操作动作 -->
    <div class="toolbar-right">
      <el-button size="small" @click="handleExportJson">
        <el-icon><Download /></el-icon> 导出JSON
      </el-button>

      <el-button size="small" @click="handleImportJson">
        <el-icon><Upload /></el-icon> 导入JSON
      </el-button>

      <el-button size="small" type="danger" plain @click="handleClear">
        <el-icon><Delete /></el-icon> 清空
      </el-button>

      <el-button size="small" type="primary" :loading="saving" @click="handleSave">
        <el-icon><FolderChecked /></el-icon> 保存设计
      </el-button>

      <el-button size="small" type="warning" plain :loading="compiling" @click="handleOpenPreviewDialog">
        <el-icon><View /></el-icon> 实时预览
      </el-button>

      <el-button size="small" type="success" :loading="compiling" class="compile-btn" @click="handleOnlineCompile">
        <el-icon><Cpu /></el-icon> 在线编译
      </el-button>
    </div>

    <!-- 在线编译生成代码 (Vue 3 SFC) 模态窗 -->
    <el-dialog
      v-model="compileDialogVisible"
      title="在线编译生成单文件组件 (Vue 3 SFC)"
      width="80%"
      top="6vh"
      destroy-on-close
      class="compile-modal"
    >
      <div class="compile-info-bar">
        <div class="info-item">
          <span class="info-label">编译状态:</span>
          <el-tag type="success" size="small" effect="dark">
            <el-icon><Check /></el-icon> 编译成功
          </el-tag>
        </div>
        <div v-if="publishedVersion" class="info-item">
          <span class="info-label">发布版本:</span>
          <el-tag type="success" size="small" effect="plain" class="mono-font" style="font-weight: 600;">
            {{ publishedVersion }}
          </el-tag>
        </div>
        <div class="info-item">
          <span class="info-label">生成文件名:</span>
          <el-tag type="info" size="small" class="mono-font">{{ targetFileName }}</el-tag>
        </div>
        <div class="info-item">
          <span class="info-label">代码规模:</span>
          <span class="info-val">{{ codeLineCount }} 行 / {{ codeByteSize }}</span>
        </div>
        <div v-if="targetRoutePath" class="info-item menu-sync-item">
          <span class="info-label">已生成菜单:</span>
          <el-tag type="success" size="small" effect="plain">
            <el-icon><Menu /></el-icon> {{ targetMenuName || store.template.name || '系统菜单' }}
          </el-tag>
          <span class="route-hint">{{ targetRoutePath }}</span>
        </div>
      </div>

      <div class="code-preview-wrapper">
        <div class="code-header">
          <div class="mac-dots">
            <span class="dot red"></span>
            <span class="dot yellow"></span>
            <span class="dot green"></span>
          </div>
          <span class="file-tab">{{ targetFileName }}</span>
          <div class="header-actions">
            <el-button link type="primary" size="small" @click="handleCopyCode">
              <el-icon><DocumentCopy /></el-icon> 复制代码
            </el-button>
          </div>
        </div>
        <el-input
          v-model="compileCode"
          type="textarea"
          :rows="22"
          readonly
          class="dark-code-editor"
        />
      </div>

      <template #footer>
        <div class="modal-footer">
          <div class="footer-hint">
            <el-icon><InfoFilled /></el-icon>
            <span>编译生成的 .vue 文件可直接放置在项目的 views 目录，或通过动态路由即刻访问。</span>
          </div>
          <div class="footer-btns">
            <el-button @click="compileDialogVisible = false">关闭</el-button>
            <el-button type="info" plain @click="handleCopyCode">
              <el-icon><DocumentCopy /></el-icon> 复制代码
            </el-button>
            <el-button v-if="targetRoutePath" type="success" @click="handleOpenLivePage">
              <el-icon><Position /></el-icon> 访问生成页面
            </el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 导入 JSON 弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入页面配置 JSON"
      width="50%"
    >
      <el-input
        v-model="importJsonStr"
        type="textarea"
        :rows="10"
        placeholder="粘贴导出的页面配置 JSON 字符串"
      />
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmImport">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 实时预览对话框 -->
    <el-dialog
      v-model="previewDialogVisible"
      :title="'页面实时运行预览 - ' + (store.template.name || '可视化页面')"
      width="85%"
      top="4vh"
      append-to-body
      destroy-on-close
      class="preview-dialog"
    >
      <div class="preview-dialog-header" style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;padding-bottom:10px;border-bottom:1px solid #e2e8f0;">
        <div>
          <span style="font-size:13px;color:#64748b;">访问路由：<code style="background:#f1f5f9;padding:2px 6px;border-radius:4px;color:#0f172a;">{{ previewRoute }}</code></span>
        </div>
        <div>
          <el-button size="small" type="primary" plain @click="handleOpenLivePage">
            <el-icon><Position /></el-icon> 新窗口全屏打开
          </el-button>
        </div>
      </div>
      <div class="preview-dialog-body" style="min-height:500px;max-height:75vh;overflow-y:auto;">
        <dynamic-renderer
          v-if="previewDialogVisible && previewRoute"
          :path="previewRoute"
          :key="previewRoute + '-' + previewDialogKey"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  Grid,
  Monitor,
  Iphone,
  Back,
  Right,
  Download,
  Upload,
  Delete,
  FolderChecked,
  Cpu,
  Check,
  DocumentCopy,
  InfoFilled,
  Menu,
  Position,
  View
} from '@element-plus/icons-vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import { saveTemplate, generatorPage } from '@/api/visualization/design'

const router = useRouter()
const route = useRoute()
const store = useVisualizationDesignerStore()
const saving = ref(false)
const compiling = ref(false)
const compileDialogVisible = ref(false)
const compileCode = ref('')
const targetMenuName = ref('')
const targetRoutePath = ref('')
const publishedVersion = ref('')
const importDialogVisible = ref(false)
const importJsonStr = ref('')
const previewDialogVisible = ref(false)
const previewRoute = ref('')
const previewDialogKey = ref(0)

const targetFileName = computed(() => {
  const pName = store.template.pageName || ''
  if (pName.endsWith('.vue')) return pName
  return pName ? `${pName}.vue` : `${store.template.name || 'visualization_page'}.vue`
})

const codeLineCount = computed(() => {
  if (!compileCode.value) return 0
  return compileCode.value.split('\n').length
})

const codeByteSize = computed(() => {
  if (!compileCode.value) return '0 B'
  const bytes = new Blob([compileCode.value]).size
  if (bytes < 1024) return `${bytes} B`
  return `${(bytes / 1024).toFixed(1)} KB`
})

function handleBackToList() {
  const moduleId = store.template.moduleId || (route.query.moduleId as string) || ''
  if (moduleId) {
    router.push(`/visualization/list?moduleId=${encodeURIComponent(moduleId)}`)
  } else {
    router.push('/visualization/list')
  }
}

function handleDeviceChange(val: string | number | boolean | undefined) {
  store.setDeviceMode(val === 'mobile' ? 'mobile' : 'pc')
}

function handleClear() {
  ElMessageBox.confirm('确定要清空画布中的所有组件吗？', '提示', {
    type: 'warning'
  }).then(() => {
    store.clearLayout()
    ElMessage.success('画布已清空')
  }).catch(() => {})
}

function handleExportJson() {
  const data = {
    template: store.template,
    html: store.layout,
    form: store.formConf
  }
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${store.template.name || 'visualization'}_config.json`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出配置 JSON')
}

function handleImportJson() {
  importJsonStr.value = ''
  importDialogVisible.value = true
}

function confirmImport() {
  if (!importJsonStr.value.trim()) {
    ElMessage.warning('请输入配置 JSON 内容')
    return
  }
  try {
    const parsed = JSON.parse(importJsonStr.value)
    if (parsed.html) store.layout = parsed.html
    if (parsed.form) store.formConf = parsed.form
    if (parsed.template) Object.assign(store.template, parsed.template)
    importDialogVisible.value = false
    ElMessage.success('配置导入成功')
  } catch (e) {
    ElMessage.error('JSON 格式错误，请检查输入')
  }
}

// 在线编译核心处理逻辑
async function handleOnlineCompile() {
  compiling.value = true
  try {
    // 1. 构建当前设计的完整数据结构
    const resultObj = {
      html: store.layout,
      form: store.formConf
    }
    const payload = {
      ...store.template,
      result: resultObj,
      configs: JSON.stringify(resultObj)
    }

    // 2. 调用后端编译器引擎生成 Vue 3 SFC 代码
    const res: any = await generatorPage(payload)
    if (res.code === 200 || res.code === 0) {
      compileCode.value = res.sfcCode || res.data?.sfcCode || res.data?.code || (typeof res.data === 'string' ? res.data : '') || ''
      targetMenuName.value = res.menuName || store.template.name || ''
      targetRoutePath.value = res.routePath || ''
      publishedVersion.value = res.version || res.data?.version || ''
      compileDialogVisible.value = true
      
      const verText = publishedVersion.value ? `（发布版本：${publishedVersion.value}）` : ''
      if (res.routePath) {
        ElMessage.success(`在线编译成功${verText}，已同步生成系统访问菜单：【${targetMenuName.value}】！`)
      } else {
        ElMessage.success(`在线编译成功${verText}，已生成 Vue 3 SFC 单文件源码！`)
      }

      // 如果返回了持久化的 ID 则自动同步
      const savedId = res.data?.id || res.id
      if (savedId && !store.template.id) {
        store.template.id = savedId
        router.replace({
          query: {
            ...route.query,
            id: savedId
          }
        })
      }
    } else {
      ElMessage.error(res.msg || '在线编译失败')
    }
  } catch (e) {
    console.error('编译异常:', e)
    ElMessage.error('请求在线编译服务异常')
  } finally {
    compiling.value = false
  }
}

function handleOpenLivePage() {
  const path = targetRoutePath.value || previewRoute.value
  if (!path) return
  const match = route.path.match(/^\/app\/([^/]+)/)
  const appPrefix = match ? match[0] : ''
  const liveUrl = appPrefix ? `${appPrefix}${path}` : path
  window.open(liveUrl, '_blank')
}

function handleOpenPreviewDialog() {
  const pName = store.template.pageName || ''
  const pageCode = pName.replace(/\.vue$/i, '').trim()
  if (targetRoutePath.value) {
    previewRoute.value = targetRoutePath.value
  } else if (pageCode) {
    previewRoute.value = `/dynamic/lc_annual_plan_pl/${pageCode}`
  } else {
    ElMessage.warning('请先点击在线编译生成页面路由')
    return
  }
  previewDialogKey.value++
  previewDialogVisible.value = true
}

// 复制代码
function handleCopyCode() {
  if (!compileCode.value) {
    ElMessage.warning('暂无内容可复制')
    return
  }
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(compileCode.value).then(() => {
      ElMessage.success('SFC 源码已复制到剪贴板！')
    }).catch(() => {
      fallbackCopyText(compileCode.value)
    })
  } else {
    fallbackCopyText(compileCode.value)
  }
}

function fallbackCopyText(text: string) {
  const textArea = document.createElement('textarea')
  textArea.value = text
  textArea.style.position = 'fixed'
  textArea.style.left = '-9999px'
  document.body.appendChild(textArea)
  textArea.focus()
  textArea.select()
  try {
    document.execCommand('copy')
    ElMessage.success('SFC 源码已复制到剪贴板！')
  } catch (err) {
    ElMessage.error('复制失败，请手动选中文本复制')
  }
  document.body.removeChild(textArea)
}


async function handleSave() {
  saving.value = true
  try {
    const resultObj = {
      html: store.layout,
      form: store.formConf
    }
    const payload = {
      ...store.template,
      result: resultObj,
      configs: JSON.stringify(resultObj)
    }
    const res = await saveTemplate(payload)
    if (res.code === 200 || res.code === 0) {
      ElMessage.success('页面设计保存成功')
      const savedId = res.data || res.id
      if (savedId) {
        store.template.id = savedId
        // 将新保存的 ID 更新到当前浏览器地址栏，确保刷新/重新加载后能正确加载
        router.replace({
          query: {
            ...route.query,
            id: savedId
          }
        })
      }
    } else {
      ElMessage.error(res.msg || '保存失败')
    }
  } catch (e) {
    ElMessage.error('保存请求异常')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.designer-toolbar {
  height: 52px;
  background-color: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px;
  user-select: none;
}
.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.back-btn {
  font-size: 13px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 4px;
}
.back-btn:hover {
  color: #157ae3;
}
.brand-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}
.brand-icon {
  font-size: 18px;
  color: #3b82f6;
}
.toolbar-center {
  display: flex;
  align-items: center;
  gap: 8px;
}
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.compile-btn {
  font-weight: 600;
  background: linear-gradient(135deg, #10b981 0%, #059669 100%);
  border-color: #059669;
  box-shadow: 0 2px 6px rgba(16, 185, 129, 0.25);
  transition: all 0.2s ease;
}
.compile-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 10px rgba(16, 185, 129, 0.35);
}

/* 编译弹窗信息栏与代码框 */
.compile-info-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
  padding: 10px 14px;
  background: #f8fafc;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  margin-bottom: 14px;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.info-label {
  color: #64748b;
  font-weight: 500;
}
.info-val {
  color: #0f172a;
  font-weight: 600;
  font-family: monospace;
}
.mono-font {
  font-family: monospace;
  font-weight: 600;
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
.code-preview-wrapper {
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #1e293b;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}
.code-header {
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
  width: 11px;
  height: 11px;
  border-radius: 50%;
}
.dot.red { background: #ef4444; }
.dot.yellow { background: #f59e0b; }
.dot.green { background: #10b981; }
.file-tab {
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
.modal-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.footer-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #64748b;
}
.footer-btns {
  display: flex;
  align-items: center;
  gap: 10px;
}
</style>
