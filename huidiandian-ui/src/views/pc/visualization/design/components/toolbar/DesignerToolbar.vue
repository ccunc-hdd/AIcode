<template>
  <div class="designer-toolbar">
    <div class="toolbar-left">
      <div class="brand-title">
        <el-icon class="brand-icon"><Grid /></el-icon>
        <span>可视化页面设计器</span>
      </div>
      <el-tag size="small" type="primary" class="version-tag">Vue 3 原生版</el-tag>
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

      <el-button size="small" type="warning" @click="handlePreview">
        <el-icon><View /></el-icon> 预览代码
      </el-button>

      <el-button size="small" type="primary" :loading="saving" @click="handleSave">
        <el-icon><FolderChecked /></el-icon> 保存设计
      </el-button>
    </div>

    <!-- 预览代码弹窗 -->
    <el-dialog
      v-model="previewDialogVisible"
      title="动态编译生成代码 (Vue 3 SFC)"
      width="75%"
      destroy-on-close
    >
      <el-input
        v-model="previewCode"
        type="textarea"
        :rows="18"
        readonly
        style="font-family: monospace;"
      />
      <template #footer>
        <el-button @click="previewDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="handleCopyCode">复制代码</el-button>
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
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Grid,
  Monitor,
  Iphone,
  Back,
  Right,
  Download,
  Upload,
  Delete,
  View,
  FolderChecked
} from '@element-plus/icons-vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import { saveTemplate, generatorPage } from '@/api/visualization/design'

const store = useVisualizationDesignerStore()
const saving = ref(false)
const previewDialogVisible = ref(false)
const previewCode = ref('')
const importDialogVisible = ref(false)
const importJsonStr = ref('')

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

async function handlePreview() {
  try {
    const payload = {
      ...store.template,
      result: {
        html: store.layout,
        form: store.formConf
      }
    }
    const res = await generatorPage(payload)
    if (res.code === 200 || res.code === 0) {
      previewCode.value = res.code || res.data?.code || '暂无生成源码'
      previewDialogVisible.value = true
    } else {
      ElMessage.error(res.msg || '编译代码失败')
    }
  } catch (e) {
    ElMessage.error('请求编译服务异常')
  }
}

function handleCopyCode() {
  navigator.clipboard.writeText(previewCode.value)
  ElMessage.success('代码已复制到剪贴板')
}

async function handleSave() {
  saving.value = true
  try {
    const payload = {
      ...store.template,
      result: {
        html: store.layout,
        form: store.formConf
      }
    }
    const res = await saveTemplate(payload)
    if (res.code === 200 || res.code === 0) {
      ElMessage.success('页面设计保存成功')
      if (res.data) {
        store.template.id = res.data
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
</style>
