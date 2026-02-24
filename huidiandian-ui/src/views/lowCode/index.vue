<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <div class="header">
          <h1>低代码编辑器</h1>
          <div class="actions">
            <el-button type="primary" @click="saveSchema">保存</el-button>
            <el-button @click="preview">预览</el-button>
          </div>
        </div>
        <div class="editor-wrapper">
          <AmisRenderer
            ref="editorRenderer"
            type="editor"
            :schema="currentSchema"
            :onSchemaChange="handleSchemaChange"
            class="editor-container"
          />
        </div>
        <el-dialog
          v-model="previewVisible"
          title="预览"
          width="80%"
          height="80vh"
        >
          <AmisRenderer
            type="preview"
            :schema="currentSchema"
            class="preview-container"
          />
        </el-dialog>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import AmisRenderer from '@/components/lowCode/AmisRenderer.vue'
import { addPage, getPage } from '@/api/lowCode/page'

const { proxy } = getCurrentInstance()
const editorRenderer = ref(null)
const previewVisible = ref(false)
const currentSchema = ref({
  type: 'page',
  title: '页面标题',
  body: [
    {
      type: 'form',
      mode: 'horizontal',
      body: [
        {
          type: 'text',
          name: 'name',
          label: '姓名'
        },
        {
          type: 'text',
          name: 'email',
          label: '邮箱'
        }
      ]
    }
  ]
})

const handleSchemaChange = (schema) => {
  console.log('Schema changed:', schema)
  currentSchema.value = schema
}

const saveSchema = async () => {
  try {
    // 生成唯一的页面代码
    const timestamp = new Date().getTime()
    const pageCode = 'index_' + timestamp
    
    // 调用后端保存接口
    const data = {
      pageName: '首页',
      pagePath: '/index',
      pageCode: pageCode,
      schema: JSON.stringify(currentSchema.value),
      status: 1
    }
    
    const response = await addPage(data)
    
    if (response.code === 200) {
      proxy.$modal.msgSuccess('保存成功')
    } else {
      proxy.$modal.msgError(response.msg || '保存失败')
    }
  } catch (error) {
    console.error('Save error:', error)
    proxy.$modal.msgError('保存失败，请重试')
  }
}

const preview = () => {
  previewVisible.value = true
}

const loadSchema = async () => {
  try {
    // 从后端获取页面配置
    const data = await getPage()
    if (data.code === 200 && data.data.schema) {
      try {
        // 解析从数据库获取的 JSON 字符串
        currentSchema.value = JSON.parse(data.data.schema)
      } catch (parseError) {
        console.error('Error parsing schema:', parseError)
        // 如果解析失败，使用默认 schema
        currentSchema.value = {
          type: 'page',
          title: '页面标题',
          body: [
            {
              type: 'form',
              mode: 'horizontal',
              body: [
                {
                  type: 'text',
                  name: 'name',
                  label: '姓名'
                },
                {
                  type: 'text',
                  name: 'email',
                  label: '邮箱'
                }
              ]
            }
          ]
        }
      }
    }
  } catch (error) {
    console.error('Load schema error:', error)
    proxy.$modal.msgError('加载页面配置失败')
  }
}

onMounted(async () => {
  await loadSchema()
})
</script>

<style scoped>
.app-container {
  padding: 20px;
  height: 100vh;
  background-color: #f5f7fa;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background-color: #fff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
  border-radius: 4px;
}

.header h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.actions {
  display: flex;
  gap: 12px;
}

.editor-wrapper {
  height: calc(100vh - 120px);
  background-color: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.editor-container {
  height: 100%;
  overflow: hidden;
}

.preview-container {
  height: 100%;
  overflow: auto;
  padding: 20px;
  background-color: #f5f7fa;
}
</style>