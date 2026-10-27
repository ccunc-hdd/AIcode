<template>
  <div class="kcsjzzgzt-container" v-loading="loading">
    <!-- 顶部主模块信息栏 -->
    <div class="top-bar">
      <div class="top-left">
        <div class="top-title">
          <span class="course-name">{{ course.title || '--' }}</span>
          <el-tag v-if="course.category_id" size="small" type="info">{{ getLabel(categoryOptions, course.category_id) }}</el-tag>
        </div>
        <div class="top-sub">
          <span class="sub-item">课程编号：{{ course.course_no || '--' }}</span>
          <span class="sub-item">学时：{{ course.duration != null ? course.duration : '--' }}</span>
          <span class="sub-item">授课讲师：{{ course.teacher || '--' }}</span>
          <span class="sub-item">可见范围：{{ isPubText }}</span>
          <span class="sub-item">状态：{{ getLabel(statusOptions, course.status) }}</span>
        </div>
      </div>
      <div class="top-right">
        <el-button type="primary" @click="viewDetail">查看详情</el-button>
      </div>
    </div>

    <!-- 下方左右结构工作区 -->
    <div class="workspace">
      <!-- 左侧子模块页签区 -->
      <div class="left-tabs">
        <div
          v-for="tab in tabs"
          :key="tab.key"
          class="tab-card"
          :class="{ 'tab-active': activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          <span class="tab-label">{{ tab.label }}</span>
        </div>
      </div>

      <!-- 右侧对应子模块内容操作区 -->
      <div class="right-content">
        <!-- 页签1：课程基本信息 -->
        <div v-show="activeTab === 'basic'" class="tab-panel">
          <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="课程名称" prop="title">
                  <el-input v-model="form.title" placeholder="请输入课程名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="课程编号">
                  <el-input v-model="form.course_no" disabled placeholder="系统自动生成" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="培训分类" prop="category_id">
                  <el-select v-model="form.category_id" placeholder="请选择培训分类" clearable style="width: 100%">
                    <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="学时" prop="duration">
                  <el-input-number v-model="form.duration" :min="0" :precision="0" :step="1" style="width: 100%" placeholder="请输入学时" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="授课讲师">
                  <el-input v-model="form.teacher" placeholder="请输入讲师姓名" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="可见范围">
                  <el-radio-group v-model="form.is_pub">
                    <el-radio label="1">公开</el-radio>
                    <el-radio label="0">不公开</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="学习要求">
                  <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入学习要求" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="课程封面">
                  <image-upload v-model="form.cover" :action="getUploadAction('lc_kc')" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="课程简介">
                  <Editor v-model="form.detail" :min-height="300" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <el-button type="primary" :loading="submitLoading" @click="saveCourse">保存</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 页签2：课程章节 -->
        <div v-show="activeTab === 'chapter'" class="tab-panel">
          <div class="toolbar">
            <el-button type="primary" @click="addChapter">新增章节</el-button>
            <el-button type="danger" :disabled="!chapterSelection.length" @click="batchDeleteChapters">批量删除</el-button>
            <el-input
              v-model="chapterSearch"
              placeholder="按章节名称模糊搜索"
              clearable
              style="width: 240px"
              @input="filterChapters"
            />
          </div>
          <el-table
            :data="filteredChapters"
            v-loading="chapterLoading"
            @selection-change="handleChapterSelection"
          >
            <el-table-column type="selection" width="50" />
            <el-table-column prop="sort_num" label="排序号" width="80" />
            <el-table-column prop="code" label="章节编号" width="150" />
            <el-table-column prop="title" label="章节标题" min-width="200" />
            <el-table-column label="资源类型" width="130">
              <template #default="{ row }">{{ getLabel(zjCategoryOptions, row.category_id) }}</template>
            </el-table-column>
            <el-table-column label="是否免费" width="100">
              <template #default="{ row }">{{ isFreeText(row.is_free) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="editChapter(row)">编辑</el-button>
                <el-button link type="danger" @click="deleteChapter(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 页签3：结业考试 -->
        <div v-show="activeTab === 'exam'" class="tab-panel">
          <el-form label-width="100px">
            <el-form-item label="绑定考场">
              <RelatedField
                v-model="form.kcgl_id"
                table-name="lc_kc"
                column-name="kcgl_id"
                dialog-type="select"
                show-type="title"
                placeholder="请选择考场"
                style="width: 320px"
              />
            </el-form-item>
            <el-form-item label="考场信息">
              <div v-if="examInfo" class="exam-info">
                <div class="exam-info-item">考场名称：{{ examInfo.title || '--' }}</div>
                <div class="exam-info-item">考场编号：{{ examInfo.kcbh || '--' }}</div>
                <div class="exam-info-item">考试时长：{{ examInfo.kssc != null ? examInfo.kssc : '--' }}</div>
              </div>
              <span v-else class="exam-empty">暂未关联考场</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitLoading" @click="saveExam">保存绑定</el-button>
              <el-button type="danger" :disabled="!form.kcgl_id" @click="clearExam">清除绑定</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()

// 当前课程ID（工作门户列表携带进入）
const courseId = ref(route.query.courseId || route.query.course_id || route.query.id || '')

// 顶部信息栏
const course = ref({})
const loading = ref(false)

// 页签
const activeTab = ref('basic')
const tabs = [
  { key: 'basic', label: '课程基本信息' },
  { key: 'chapter', label: '课程章节' },
  { key: 'exam', label: '结业考试' }
]

// 字典选项
const categoryOptions = ref([])   // lc_kc_category_id 课程分类
const statusOptions = ref([])     // lc_kc_status 状态
const zjCategoryOptions = ref([]) // lc_zj_category_id 章节类型

// 课程基本信息表单
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({})
let formSnapshot = {}

const rules = {
  title: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入学时', trigger: 'blur' }]
}

// 课程章节
const chapterList = ref([])
const chapterLoading = ref(false)
const chapterSearch = ref('')
const chapterSelection = ref([])

// 结业考试
const examInfo = ref(null)

// 可见范围文本
const isPubText = computed(() => {
  const v = course.value.is_pub
  return v === '1' || v === 1 ? '公开' : '不公开'
})

// 子应用前缀路由
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}

// 附件上传 action
const getUploadAction = (tableName) => `/lowCode/file/upload/${tableName}`

// 选项字段 id → 文本
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
  let valArr = value
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value) } catch (e) { valArr = value }
  }
  const resolve = (val) => {
    const stack = [...options]
    while (stack.length > 0) {
      const node = stack.pop()
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.label
      if (node.children && node.children.length) stack.push(...node.children)
    }
    return val
  }
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ')
  return resolve(valArr)
}

// 是否免费文本
const isFreeText = (v) => (v === '1' || v === 1 ? '是' : '否')

// 加载字典选项
const loadOptions = async (categoryType, targetRef) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType }
  })
  if (res.code === 200) {
    targetRef.value = (res.data && res.data[0] && res.data[0].children) ? res.data[0].children : (res.data || [])
  }
}

// 加载课程详情
const loadCourse = async () => {
  if (!courseId.value) {
    ElMessage.error('缺少课程ID，无法加载课程信息')
    return
  }
  loading.value = true
  try {
    const res = await request({ url: `/lowCode/data/lc_kc/${courseId.value}`, method: 'get' })
    if (res.code === 200 && res.data) {
      course.value = res.data
      const row = { ...res.data }
      if (row.duration != null && row.duration !== '') row.duration = Number(row.duration)
      Object.assign(form, row)
      formSnapshot = JSON.parse(JSON.stringify(row))
      loadExamInfo()
    } else {
      ElMessage.error(res.msg || '加载课程信息失败')
    }
  } catch (err) {
    ElMessage.error(err.message || '加载课程信息失败')
  } finally {
    loading.value = false
  }
}

// 保存课程基本信息
const saveCourse = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      const res = await request({
        url: `/lowCode/data/lc_kc/${courseId.value}`,
        method: 'put',
        data: form
      })
      if (res.code === 200) {
        ElMessage.success('保存成功')
        await loadCourse()
      } else {
        ElMessage.error(res.msg || '保存失败')
      }
    } catch (err) {
      ElMessage.error(err.message || '保存失败')
    } finally {
      submitLoading.value = false
    }
  })
}

// 重置表单（恢复最近一次保存后数据）
const resetForm = () => {
  Object.assign(form, formSnapshot)
  ElMessage.info('已重置为最近一次保存的数据')
}

// 查看课程详情（跳转课程管理数据详情页）
const viewDetail = () => {
  router.push(getRoutePath(`/dynamic/lc_kc/kcglxqy_6926_1?id=${courseId.value}&mode=view`))
}

// 加载章节列表：先取课程关联的章节ID，再逐个取章节详情
const loadChapters = async () => {
  chapterLoading.value = true
  try {
    // 1. 查当前课程的章节关联关系（平台接口封装 relation，返回 relateId 列表）
    const relRes = await request({
      url: `/lowCode/data/lc_kc/${courseId.value}/relations/chapter_ids`,
      method: 'get'
    })
    const relateIds = (relRes.data || []).map(r => r.relateId).filter(Boolean)
    if (!relateIds.length) {
      chapterList.value = []
      return
    }
    // 2. 逐个查章节详情（含 sort_num/code/title/category_id/is_free）
    const list = []
    for (const id of relateIds) {
      const res = await request({ url: `/lowCode/data/lc_zj/${id}`, method: 'get' })
      if (res.code === 200 && res.data) list.push(res.data)
    }
    list.sort((a, b) => (Number(a.sort_num) || 0) - (Number(b.sort_num) || 0))
    chapterList.value = list
  } catch (err) {
    ElMessage.error(err.message || '加载章节列表失败')
    chapterList.value = []
  } finally {
    chapterLoading.value = false
  }
}

// 章节模糊搜索过滤
const filteredChapters = computed(() => {
  if (!chapterSearch.value) return chapterList.value
  const kw = chapterSearch.value.toLowerCase()
  return chapterList.value.filter(item => String(item.title || '').toLowerCase().includes(kw))
})

const filterChapters = () => {}

const handleChapterSelection = (sel) => {
  chapterSelection.value = sel
}

// 新增章节（跳转章节数据详情页）
const addChapter = () => {
  router.push(getRoutePath('/dynamic/lc_zj/kczjxqy_8212_1?mode=add'))
}

// 编辑章节（跳转章节数据详情页）
const editChapter = (row) => {
  router.push(getRoutePath(`/dynamic/lc_zj/kczjxqy_8212_1?id=${row.id}&mode=edit`))
}

// 删除章节（逻辑删除）
const deleteChapter = (row) => {
  ElMessageBox.confirm('是否确认删除该章节？', '提示', { type: 'warning' })
    .then(() => request({ url: `/lowCode/data/lc_zj/${row.id}`, method: 'delete' }))
    .then(() => {
      ElMessage.success('删除成功')
      loadChapters()
    })
    .catch(() => {})
}

// 批量删除章节
const batchDeleteChapters = () => {
  const ids = chapterSelection.value.map(item => item.id)
  if (!ids.length) {
    ElMessage.warning('请先选择要删除的章节')
    return
  }
  const delIds = ids.join(',')
  ElMessageBox.confirm(`是否确认删除选中的 ${ids.length} 个章节？`, '提示', { type: 'warning' })
    .then(() => request({ url: `/lowCode/data/lc_zj/${delIds}`, method: 'delete' }))
    .then(() => {
      ElMessage.success('删除成功')
      loadChapters()
    })
    .catch(() => {})
}

// 加载结业考试考场详情
const loadExamInfo = async () => {
  const kcglId = form.kcgl_id
  if (!kcglId) {
    examInfo.value = null
    return
  }
  try {
    const res = await request({ url: `/lowCode/data/lc_kcgl/${kcglId}`, method: 'get' })
    if (res.code === 200 && res.data) {
      examInfo.value = res.data
    } else {
      examInfo.value = null
    }
  } catch (err) {
    examInfo.value = null
  }
}

// 保存考场绑定
const saveExam = async () => {
  submitLoading.value = true
  try {
    const res = await request({
      url: `/lowCode/data/lc_kc/${courseId.value}`,
      method: 'put',
      data: form
    })
    if (res.code === 200) {
      ElMessage.success('考场绑定成功')
      await loadCourse()
    } else {
      ElMessage.error(res.msg || '考场绑定失败')
    }
  } catch (err) {
    ElMessage.error(err.message || '考场绑定失败')
  } finally {
    submitLoading.value = false
  }
}

// 清除考场绑定
const clearExam = () => {
  ElMessageBox.confirm('是否确认解除当前考场绑定？', '提示', { type: 'warning' })
    .then(() => request({
      url: `/lowCode/data/lc_kc/${courseId.value}`,
      method: 'put',
      data: { ...form, kcgl_id: null }
    }))
    .then(() => {
      ElMessage.success('已解除考场绑定')
      form.kcgl_id = null
      examInfo.value = null
      loadCourse()
    })
    .catch(() => {})
}

onMounted(() => {
  loadCourse()
  loadOptions('lc_kc_category_id', categoryOptions)
  loadOptions('lc_kc_status', statusOptions)
  loadOptions('lc_zj_category_id', zjCategoryOptions)
  loadChapters()
})
</script>

<style scoped>
.kcsjzzgzt-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 12px;
  box-sizing: border-box;
  background: #f5f7fa;
}

/* 顶部信息栏 */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 90px;
  padding: 0 20px;
  background: #ffffff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  flex-shrink: 0;
}

.top-left {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.top-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.course-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.top-sub {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.sub-item {
  white-space: nowrap;
}

/* 工作区 */
.workspace {
  display: flex;
  flex: 1;
  min-height: 0;
  margin-top: 12px;
}

.left-tabs {
  width: 25%;
  padding-right: 12px;
  box-sizing: border-box;
  overflow-y: auto;
}

.tab-card {
  padding: 16px 18px;
  margin-bottom: 12px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  cursor: pointer;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  transition: all 0.2s;
}

.tab-card:hover {
  border-color: #409eff;
}

.tab-active {
  border-color: #409eff;
  background: #ecf5ff;
}

.tab-label {
  font-size: 14px;
  color: #303133;
}

.tab-active .tab-label {
  color: #409eff;
  font-weight: 600;
}

.right-content {
  width: 75%;
  background: #ffffff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  overflow-y: auto;
  padding: 20px;
  box-sizing: border-box;
}

.tab-panel {
  min-height: 100%;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.exam-info {
  line-height: 1.9;
  color: #606266;
}

.exam-info-item {
  font-size: 14px;
}

.exam-empty {
  color: #909399;
  font-size: 14px;
}
</style>
