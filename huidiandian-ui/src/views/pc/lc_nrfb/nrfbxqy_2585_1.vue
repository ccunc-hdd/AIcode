<template>
  <div class="nrfb-detail" v-loading="loading">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="140px" :disabled="isView">
      <!-- 分组一：基础信息与封面 -->
      <el-card shadow="never" class="group-card">
        <template #header>
          <span class="group-title">基础信息与封面</span>
        </template>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="内容标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入内容标题" :maxlength="200" />
            </el-form-item>
            <el-form-item label="所属栏目" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择所属栏目" style="width: 100%">
                <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="内容类型" prop="content_type">
              <el-select v-model="form.content_type" placeholder="请选择内容类型" style="width: 100%">
                <el-option v-for="item in contentTypeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="发布日期" prop="publish_date">
              <el-date-picker v-model="form.publish_date" type="date" value-format="YYYY-MM-DD" placeholder="选择发布日期" style="width: 100%" />
            </el-form-item>
            <el-form-item label="来源" prop="source">
              <el-input v-model="form.source" placeholder="请输入来源" :maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="封面图片" prop="cover_image">
              <div class="cover-wrap">
                <el-image v-if="form.cover_image" :src="previewUrl(form.cover_image)" fit="cover" class="cover-preview" :preview-src-list="[previewUrl(form.cover_image)]" />
                <el-upload
                  :action="getUploadAction()"
                  :headers="uploadHeaders"
                  :show-file-list="false"
                  accept="image/*"
                  :on-success="(res) => onUploadSuccess('cover_image', res)"
                >
                  <el-button :disabled="isView" type="primary" plain>上传封面</el-button>
                </el-upload>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <!-- 分组二：摘要与正文 -->
      <el-card shadow="never" class="group-card">
        <template #header>
          <span class="group-title">摘要与正文</span>
        </template>
        <el-form-item label="副标题" prop="subtitle">
          <el-input v-model="form.subtitle" placeholder="请输入副标题" :maxlength="200" />
        </el-form-item>
        <el-form-item label="内容摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入内容摘要" :maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="正文内容" prop="content">
          <el-input v-if="!isView" v-model="form.content" type="textarea" :rows="10" placeholder="请输入正文内容（支持 HTML 富文本）" />
          <div v-else class="editor-content-view" v-html="form.content || '暂无正文'"></div>
        </el-form-item>
      </el-card>

      <!-- 分组三：视频与音频资源 -->
      <el-card shadow="never" class="group-card">
        <template #header>
          <span class="group-title">视频与音频资源</span>
        </template>
        <el-form-item label="视频文件" prop="video_file">
          <div class="media-wrap">
            <el-upload
              :action="getUploadAction()"
              :headers="uploadHeaders"
              :show-file-list="false"
              accept="video/*"
              :on-success="(res) => onUploadSuccess('video_file', res)"
            >
              <el-button :disabled="isView" type="primary" plain>上传视频</el-button>
            </el-upload>
            <span v-if="form.video_file" class="media-value">
              <el-link type="primary" :href="previewUrl(form.video_file)" target="_blank">预览视频</el-link>
            </span>
          </div>
        </el-form-item>
        <el-form-item label="音频文件" prop="audio_file">
          <div class="media-wrap">
            <el-upload
              :action="getUploadAction()"
              :headers="uploadHeaders"
              :show-file-list="false"
              accept="audio/*"
              :on-success="(res) => onUploadSuccess('audio_file', res)"
            >
              <el-button :disabled="isView" type="primary" plain>上传音频</el-button>
            </el-upload>
            <span v-if="form.audio_file" class="media-value">
              <el-link type="primary" :href="previewUrl(form.audio_file)" target="_blank">播放音频</el-link>
            </span>
          </div>
        </el-form-item>
      </el-card>

      <!-- 分组四：关联链接与附件 -->
      <el-card shadow="never" class="group-card">
        <template #header>
          <span class="group-title">关联链接与附件</span>
        </template>
        <el-form-item label="外链地址" prop="link_url">
          <el-input v-model="form.link_url" placeholder="请输入外链地址" :maxlength="500">
            <template #append>
              <el-link v-if="form.link_url" type="primary" :href="form.link_url" target="_blank">打开</el-link>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="资源链接" prop="resource_url">
          <el-input v-model="form.resource_url" placeholder="请输入资源链接（可关联网络课程/培训班/在线试卷/在线考场）" :maxlength="500">
            <template #append>
              <el-button v-if="form.resource_url" @click="openResourceLink">跳转</el-button>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="附件资料" prop="attachment">
          <el-upload
            :action="getUploadAction()"
            :headers="uploadHeaders"
            :show-file-list="true"
            :file-list="attachmentFileList"
            :on-success="onAttachmentSuccess"
            :on-remove="onAttachmentRemove"
          >
            <el-button :disabled="isView" type="primary" plain>上传附件</el-button>
          </el-upload>
        </el-form-item>
      </el-card>

      <!-- 分组五：审核与发布信息 -->
      <el-card shadow="never" class="group-card">
        <template #header>
          <span class="group-title">审核与发布信息</span>
        </template>
        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="审核状态" prop="audit_state">
              <el-select v-model="form.audit_state" placeholder="请选择审核状态" style="width: 100%">
                <el-option v-for="item in auditStateOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="数据审核状态" prop="audit_status">
              <el-input v-model="form.audit_status" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="浏览量" prop="view_count">
              <el-input-number v-model="form.view_count" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="form.is_top" active-value="1" inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="是否推荐" prop="is_recommend">
              <el-switch v-model="form.is_recommend" active-value="1" inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="作者" prop="author">
              <el-input v-model="form.author" placeholder="请输入作者" :maxlength="100" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="创建者" prop="user_id">
              <el-input v-model="form.user_id" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="创建者部门" prop="dept_id">
              <el-input v-model="form.dept_id" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="创建者单位" prop="unit_id">
              <el-input v-model="form.unit_id" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="创建时间" prop="create_time">
              <el-input v-model="form.create_time" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="修改时间" prop="update_time">
              <el-input v-model="form.update_time" disabled placeholder="系统自动填充" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="8">
            <el-form-item label="逻辑删除标识" prop="del_flag">
              <el-switch v-model="form.del_flag" active-value="1" inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <!-- 底部操作按钮 -->
      <div class="footer-btns" v-if="!isView">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
        <el-button type="success" @click="handleSubmit">提交</el-button>
      </div>
      <div class="footer-btns" v-else>
        <el-button @click="handleCancel">返回</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const TABLE_NAME = 'lc_nrfb'
const route = useRoute()
const router = useRouter()

// 页面状态：add 添加 / edit 修改 / view 查看
const mode = computed(() => route.query.mode || 'add')
const isView = computed(() => mode.value === 'view')
const isAdd = computed(() => mode.value === 'add')
const recordId = computed(() => route.query.id || route.params.id)

const loading = ref(false)
const formRef = ref()

// 文件上传相关
const uploadHeaders = { 'X-App-Id': route.query.appKey || 'nlqp2t' }
const getUploadAction = () => `/lowCode/file/upload/${TABLE_NAME}`
const previewUrl = (fileId) => `/lowCode/file/preview?id=${fileId}`

// 表单对象：字段名与 lc_nrfb 模型列对应
const form = reactive({
  id: null,
  title: '',
  subtitle: '',
  summary: '',
  content: '',
  category_id: null,
  content_type: null,
  source: '',
  user_id: '',
  author: '',
  dept_id: '',
  unit_id: '',
  is_top: '0',
  is_recommend: '0',
  create_time: '',
  publish_date: '',
  update_time: '',
  view_count: 0,
  audit_status: null,
  audit_state: null,
  del_flag: '0',
  link_url: '',
  resource_url: '',
  attachment: '',
  cover_image: '',
  video_file: '',
  audio_file: ''
})

// 校验规则
const rules = {
  title: [{ required: true, message: '请输入内容标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择所属栏目', trigger: 'change' }],
  content_type: [{ required: true, message: '请选择内容类型', trigger: 'change' }]
}

// 字典选项
const categoryOptions = ref([])
const contentTypeOptions = ref([])
const auditStateOptions = ref([])

// 附件列表（回显用）
const attachmentFileList = ref([])

// 加载字典选项
const loadDictOptions = async (categoryType) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType }
  })
  if (res.code === 200) {
    return (res.data && res.data[0] && res.data[0].children) ? res.data[0].children : (res.data || [])
  }
  return []
}

const loadDicts = async () => {
  const [cats, types, audits] = await Promise.all([
    loadDictOptions(`${TABLE_NAME}_category_id`),
    loadDictOptions(`${TABLE_NAME}_content_type`),
    loadDictOptions(`${TABLE_NAME}_audit_state`)
  ])
  categoryOptions.value = cats
  contentTypeOptions.value = types
  auditStateOptions.value = audits
}

// 加载详情（编辑/查看态回显）
const loadDetail = async () => {
  if (!recordId.value) return
  loading.value = true
  try {
    const res = await request({ url: `/lowCode/data/${TABLE_NAME}/${recordId.value}`, method: 'get' })
    if (res.code === 200 && res.data) {
      Object.keys(form).forEach((key) => {
        if (res.data[key] !== undefined && res.data[key] !== null) {
          form[key] = res.data[key]
        }
      })
      // 文件字段归一化：详情接口对 image-upload/upload 类型返回对象数组，统一提取 id 字符串，避免回显/回存为对象
      ;['cover_image', 'video_file', 'audio_file', 'attachment'].forEach((key) => {
        if (Array.isArray(form[key])) {
          form[key] = form[key].map((f) => (f && (f.id || f.value)) || f).filter(Boolean).join(',')
        }
      })
      // 标志位与字典 id 统一转字符串，保证与开关/选项 value 匹配
      ;['is_top', 'is_recommend', 'del_flag', 'category_id', 'content_type', 'audit_state', 'audit_status'].forEach((key) => {
        if (form[key] !== undefined && form[key] !== null && form[key] !== '') {
          form[key] = String(form[key])
        }
      })
      buildAttachmentList()
    }
  } catch (e) {
    ElMessage.error(e.message || '加载详情失败')
  } finally {
    loading.value = false
  }
}

// 上传成功处理（单文件字段）
const onUploadSuccess = (field, res) => {
  const val = res && res.data
  const fileId = (val && (val.id || val.fileId || val.url)) || (res && res.id) || (res && res.url) || val
  if (fileId && typeof fileId === 'string') {
    form[field] = fileId
    ElMessage.success('上传成功')
  } else {
    form[field] = typeof val === 'string' ? val : JSON.stringify(val)
  }
}

// 附件：多文件上传
const buildAttachmentList = () => {
  if (!form.attachment) {
    attachmentFileList.value = []
    return
  }
  const ids = String(form.attachment).split(',').filter(Boolean)
  attachmentFileList.value = ids.map((id, idx) => ({ name: `附件${idx + 1}`, url: id }))
}

const onAttachmentSuccess = (res) => {
  const val = res && res.data
  const fileId = (val && (val.id || val.fileId || val.url)) || (res && res.id) || (res && res.url)
  const current = form.attachment ? String(form.attachment).split(',').filter(Boolean) : []
  if (fileId) current.push(fileId)
  form.attachment = current.join(',')
  buildAttachmentList()
  ElMessage.success('附件上传成功')
}

const onAttachmentRemove = (file) => {
  const removedId = file.url || file.name
  const current = form.attachment ? String(form.attachment).split(',').filter(Boolean) : []
  form.attachment = current.filter((id) => String(id) !== String(removedId)).join(',')
}

// 保存
const doSave = async (isSubmit) => {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    const payload = { ...form }
    // 提交：审核状态置为「待审核」
    if (isSubmit) {
      const pending = auditStateOptions.value.find((o) => o.label === '待审核')
      if (pending) payload.audit_state = pending.id
    }
    const res = isAdd.value
      ? await request({ url: `/lowCode/data/${TABLE_NAME}`, method: 'post', data: payload })
      : await request({ url: `/lowCode/data/${TABLE_NAME}/${recordId.value}`, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success(isSubmit ? '提交成功' : '保存成功')
      closeAndRefresh()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    loading.value = false
  }
}

const handleSave = () => doSave(false)
const handleSubmit = () => doSave(true)

// 打开资源链接（根据内容类型跳转对应模块，此处直接打开资源链接值）
const openResourceLink = () => {
  if (form.resource_url) {
    window.open(form.resource_url, '_blank')
  }
}

// 关闭并通知父页面刷新
const closeAndRefresh = () => {
  if (window.parent && window.parent !== window) {
    try {
      window.parent.postMessage({ type: 'lc-detail-refresh', pageCode: 'nrfbxqy_2585_1' }, '*')
    } catch (e) {
      // 忽略 postMessage 异常
    }
  }
  router.back()
}

const handleCancel = () => {
  closeAndRefresh()
}

onMounted(async () => {
  await loadDicts()
  await loadDetail()
})
</script>

<style scoped>
.nrfb-detail {
  padding: 16px;
}
.group-card {
  margin-bottom: 16px;
}
.group-title {
  font-weight: 600;
  color: #303133;
}
.cover-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
}
.cover-preview {
  width: 120px;
  height: 80px;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
}
.media-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
}
.media-value {
  font-size: 14px;
}
.editor-content-view {
  min-height: 80px;
  padding: 8px 12px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  line-height: 1.6;
  color: #303133;
}
.footer-btns {
  text-align: center;
  padding: 16px 0 8px;
}
</style>

