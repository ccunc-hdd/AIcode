<template>
  <div class="component-page">
    <mobile-page-header title="组件管理" />

    <div class="page-body">
      <!-- 搜索 -->
      <div class="search-box">
        <van-field v-model="queryParams.componentName" placeholder="请输入组件中文名" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.componentCode" placeholder="请输入组件编码" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button size="small" round plain class="search-btn" @click="resetQuery">重置</van-button>
          <van-button size="small" round type="primary" class="search-btn" @click="handleQuery">查询</van-button>
        </div>
      </div>

      <!-- 组件分类筛选：选项 5 个，不常驻平铺，点击唤起左侧抽屉 -->
      <div class="filter-label">组件分类</div>
      <div class="filter-chips">
        <span class="chip" :class="{ active: !!queryParams.category }" @click="categoryDrawerVisible = true">
          <van-icon name="label-o" size="14" />{{ categoryFilterLabel }}
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <!-- 组件状态筛选 -->
      <div class="filter-label">组件状态</div>
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }"
          @click="setStatus(undefined)">全部</span>
        <span class="chip" :class="{ active: queryParams.status === '0' }" @click="setStatus('0')">正常</span>
        <span class="chip" :class="{ active: queryParams.status === '1' }" @click="setStatus('1')">停用</span>
      </div>

      <div class="entry-row">
        <span class="entry-pill" @click="handleDownloadDemo">
          <van-icon name="down" /> 下载组件包
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="component-list">
          <div v-for="item in componentList" :key="item.id" class="component-card">
            <div class="card-head">
              <span class="card-name">{{ item.componentName }}</span>
              <van-tag plain :type="item.status === '0' ? 'success' : 'danger'">{{ getStatusLabel(item.status) }}</van-tag>
            </div>
            <div class="card-code">&lt;{{ item.componentCode }}&gt;</div>
            <div class="card-desc">{{ item.description || '暂无组件简介' }}</div>
            <div class="card-meta">
              <van-tag plain :type="getCategoryTagType(item.category)">{{ getCategoryLabel(item.category) }}</van-tag>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(item.createTime) }}</span>
            </div>
            <div v-if="canEditOrRemove" class="card-foot">
              <span v-hasPermi="['lowcode:component:edit']" class="op-btn" @click="handleUpdate(item)">
                <van-icon name="edit" /> 修改
              </span>
              <span v-hasPermi="['lowcode:component:remove']" class="op-btn danger" @click="handleDelete(item)">
                <van-icon name="delete-o" /> 删除
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && componentList.length === 0" description="暂无组件数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && componentList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 组件分类筛选抽屉（选择类条件：侧边弹出） -->
    <van-popup v-model:show="categoryDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="filter-panel">
        <div class="filter-panel-header">
          <h3>组件分类</h3>
          <span class="panel-action" @click="categoryDrawerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="filter-panel-body">
          <div class="filter-item" :class="{ active: queryParams.category === undefined }"
            @click="setCategory(undefined)">
            <span class="filter-item-label">全部</span>
            <van-icon v-if="queryParams.category === undefined" name="success" size="16" color="#3B82F6" />
          </div>
          <div v-for="item in categoryOptions" :key="item.value" class="filter-item"
            :class="{ active: queryParams.category === item.value }" @click="setCategory(item.value)">
            <span class="filter-item-label">{{ item.text }}</span>
            <van-icon v-if="queryParams.category === item.value" name="success" size="16" color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['lowcode:component:add']" type="primary" round icon="plus" class="add-btn"
        @click="handleAdd">添加</van-button>
      <van-button v-hasPermi="['lowcode:component:edit']" round icon="upload" class="icon-btn"
        @click="handleImport">导入组件</van-button>
    </div>

    <!-- 添加 / 修改组件 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(e) => endDragHandle(e, closeForm)">
          <h3>{{ title }}</h3>
          <span class="panel-action" @click="closeForm">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="componentFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.componentName" label="组件名称" placeholder="请输入组件中文名" required
                :rules="[{ required: true, message: '组件中文名不能为空' }]" />
              <van-field v-model="form.componentCode" label="组件编码" placeholder="请输入组件标签编码" required
                :rules="[{ required: true, message: '组件标签编码不能为空' }]" />
              <van-field label="组件分类" readonly is-link required
                :model-value="form.category ? getCategoryLabel(form.category) : ''" placeholder="请选择分类"
                :rules="[{ required: true, message: '组件分类不能为空' }]" @click="categoryPickerVisible = true" />
              <van-field v-model="form.icon" label="组件图标" placeholder="请输入图标名称 (如Document, Edit)" />
              <van-field label="组件状态" required>
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio name="0">正常</van-radio>
                    <van-radio name="1">停用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="显示排序" required>
                <template #input>
                  <van-stepper v-model="form.orderNum" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field v-model="form.description" label="简要介绍" type="textarea" rows="2" autosize
                placeholder="请输入组件简介" />
              <van-field v-model="form.docContent" label="详细说明" type="textarea" rows="8" autosize
                placeholder="请输入组件详细说明 (支持Markdown格式)" />
              <van-field v-model="form.remark" label="备注" type="textarea" rows="2" autosize placeholder="请输入备注内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 组件分类选择 -->
    <van-popup v-model:show="categoryPickerVisible" position="bottom" round>
      <van-picker title="选择组件分类" :columns="categoryOptions" :model-value="categoryPickerValue"
        @confirm="onCategoryConfirm" @cancel="categoryPickerVisible = false" />
    </van-popup>

    <!-- 导入低代码组件 -->
    <van-popup v-model:show="upload.open" position="bottom" round :style="{ height: '70%' }" @closed="handleImportClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(e) => endDragHandle(e, closeImport)">
          <h3>{{ upload.title }}</h3>
          <span class="panel-action" @click="closeImport">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="import-body">
            <input ref="fileInputRef" class="native-file-input" type="file" accept=".zip"
              @change="handleNativeFileChange" />
            <van-button icon="plus" type="primary" round class="import-pick" @click="chooseImportFile">选择文件</van-button>
            <div v-if="upload.fileName" class="import-file">
              <van-icon name="description" />
              <span class="import-file-name">{{ upload.fileName }}</span>
              <span class="import-file-remove" @click="clearImportFile">
                <van-icon name="cross" />
              </span>
            </div>
            <p class="import-tip">仅允许导入 .zip 格式文件，确定后开始上传。</p>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeImport">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="upload.isUploading"
            @click="submitFileForm">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileLowCodeComponent">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listComponentPage, getComponent, addComponent, updateComponent, delComponent } from '@/api/lowCode/component'
import { getToken } from '@/utils/auth'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()

/** 组件分类（与电脑版同一套取值） */
const categoryOptions = [
  { text: '布局组件', value: 'layout' },
  { text: '基础输入', value: 'basic' },
  { text: '数据展示', value: 'data' },
  { text: '高级/业务组件', value: 'advanced' }
]

const componentList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)

const open = ref(false)
const saving = ref(false)
const title = ref('')
const componentFormRef = ref(null)
const form = ref({})

const categoryPickerVisible = ref(false)
const fileInputRef = ref(null)

/** 组件分类筛选抽屉（选择类条件：侧边弹出） */
const categoryDrawerVisible = ref(false)

const upload = reactive({
  open: false,
  title: '',
  isUploading: false,
  fileName: '',
  file: null,
  headers: {
    Authorization: 'Bearer ' + getToken(),
    'X-App-Id': sessionStorage.getItem('App-Id') || 'main'
  },
  url: import.meta.env.VITE_APP_BASE_API + '/api/lc/component/import'
})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  componentName: undefined,
  componentCode: undefined,
  category: undefined,
  status: undefined
})

const hasMore = computed(() => componentList.value.length < total.value)

/** 有修改或删除权限时才展示卡片操作区 */
const canEditOrRemove = computed(() => proxy.$auth.hasPermiOr(['lowcode:component:edit', 'lowcode:component:remove']))

const categoryPickerValue = computed(() => (form.value.category ? [form.value.category] : []))

/** 筛选入口文案：未选分类时显示条件名称，选中后显示选中项文本 */
const categoryFilterLabel = computed(() =>
  queryParams.category ? getCategoryLabel(queryParams.category) : '组件分类'
)

/** 查询组件列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = {
    page: queryParams.pageNum,
    size: queryParams.pageSize,
    componentName: queryParams.componentName,
    componentCode: queryParams.componentCode,
    category: queryParams.category,
    status: queryParams.status
  }
  listComponentPage(params).then(response => {
    const dataObj = response.data || response
    const records = Array.isArray(dataObj.records) ? dataObj.records : []
    total.value = Number(dataObj.total !== undefined ? dataObj.total : 0)
    componentList.value = queryParams.pageNum === 1 ? records : [...componentList.value, ...records]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function resetQuery() {
  queryParams.componentName = undefined
  queryParams.componentCode = undefined
  queryParams.category = undefined
  queryParams.status = undefined
  handleQuery()
}

/** 组件分类选中：回填、关闭抽屉并触发查询；选「全部」清空筛选 */
function setCategory(category) {
  queryParams.category = category
  categoryDrawerVisible.value = false
  handleQuery()
}

function setStatus(status) {
  queryParams.status = status
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 分类名称翻译 */
function getCategoryLabel(category) {
  const map = {
    layout: '布局组件',
    basic: '基础输入',
    data: '数据展示',
    advanced: '高级/业务组件'
  }
  return map[category] || category || '-'
}

/** 分类标签类型 */
function getCategoryTagType(category) {
  const map = {
    layout: 'primary',
    basic: 'success',
    data: 'warning',
    advanced: 'danger'
  }
  return map[category] || 'default'
}

function getStatusLabel(status) {
  return status === '0' ? '正常' : '停用'
}

function formatTime(time) {
  return time ? proxy.parseTime(time, '{y}-{m}-{d} {h}:{i}') : '-'
}

function onCategoryConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  form.value.category = option ? option.value : undefined
  categoryPickerVisible.value = false
}

/** 表单重置 */
function resetForm() {
  form.value = {
    id: undefined,
    componentName: undefined,
    componentCode: undefined,
    category: undefined,
    icon: undefined,
    description: undefined,
    docContent: undefined,
    status: '0',
    orderNum: 0,
    remark: undefined
  }
  componentFormRef.value && componentFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd() {
  resetForm()
  title.value = '添加低代码组件'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到组件编号')
    return
  }
  resetForm()
  getComponent(id).then(res => {
    const detail = res.data || {}
    form.value = { ...detail, orderNum: Number(detail.orderNum) || 0 }
    title.value = '修改低代码组件属性'
    open.value = true
  }).catch(() => {
    showToast('组件数据加载失败')
  })
}

/** 提交按钮 */
function submitForm() {
  componentFormRef.value.validate().then(() => {
    saving.value = true
    const data = { ...form.value, orderNum: Number(form.value.orderNum) || 0 }
    const request = data.id != undefined ? updateComponent(data) : addComponent(data)
    request.then(() => {
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
      saving.value = false
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除组件「' + row.componentName + '」？'
  }).then(() => {
    return delComponent(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 表单弹层关闭：清空表单并刷新背后列表 */
function handleFormClosed() {
  resetForm()
  saving.value = false
  categoryPickerVisible.value = false
  getList(true)
}

function closeForm() {
  open.value = false
}

/** 导入组件按钮操作 */
function handleImport() {
  upload.title = '导入低代码组件'
  upload.open = true
  upload.isUploading = false
  upload.fileName = ''
  upload.file = null
}

/** 唤起系统文件选择 */
function chooseImportFile() {
  if (upload.isUploading) return
  const input = fileInputRef.value
  if (!input) {
    showToast('文件选择组件未就绪，请重新打开')
    return
  }
  input.value = ''
  input.click()
}

/** 校验并记录所选文件 */
function handleNativeFileChange(event) {
  const file = event.target.files && event.target.files[0]
  if (!file) return
  if (!(file.name || '').toLowerCase().endsWith('.zip')) {
    showToast('请选择后缀为 "zip" 的文件')
    event.target.value = ''
    return
  }
  upload.file = file
  upload.fileName = file.name
}

/** 清除所选文件 */
function clearImportFile() {
  upload.file = null
  upload.fileName = ''
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

/** 关闭导入弹层 */
function closeImport() {
  upload.open = false
}

/** 导入弹层关闭：清理待上传文件并刷新背后列表 */
function handleImportClosed() {
  upload.file = null
  upload.fileName = ''
  upload.isUploading = false
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
  getList(true)
}

/** 提交上传文件：沿用电脑版同一上传地址与请求头 */
function submitFileForm() {
  if (!upload.file) {
    showToast('请选择后缀为 "zip" 的文件')
    return
  }
  upload.isUploading = true
  const formData = new FormData()
  formData.append('file', upload.file)
  const xhr = new XMLHttpRequest()
  xhr.open('post', upload.url, true)
  Object.keys(upload.headers).forEach(key => {
    xhr.setRequestHeader(key, upload.headers[key])
  })
  xhr.onload = () => {
    upload.isUploading = false
    let result = {}
    try {
      result = JSON.parse(xhr.responseText)
    } catch (e) {
      result = {}
    }
    if (result.code === 200 || result.code === 0) {
      showSuccessToast(result.msg || '导入成功')
      upload.open = false
    } else {
      showToast(result.msg || '导入失败，请检查文件内容')
    }
  }
  xhr.onerror = () => {
    upload.isUploading = false
    showToast('导入失败，请检查网络后重试')
  }
  xhr.send(formData)
}

/** 下载组件包 */
function handleDownloadDemo() {
  const a = document.createElement('a')
  a.href = import.meta.env.BASE_URL + 'demo_custom_component.zip'
  a.download = 'demo_custom_component.zip'
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  showSuccessToast('已开始下载组件包')
}

/** 弹层顶部下拉手势关闭 */
const dragStartY = ref(0)

function startDragHandle(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDragHandle(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.component-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    gap: 10px;
    margin-top: 6px;
  }

  .search-btn {
    flex: 1;
    min-height: 44px;
    font-size: 14px;
  }
}

.filter-label {
  padding: 0 4px 6px;
  font-size: 12px;
  color: #94A3B8;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 0 10px;

  .chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    max-width: 100%;
    min-height: 44px;
    padding: 0 16px;
    border-radius: 22px;
    background: #fff;
    color: #64748B;
    font-size: 13px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

/* 组件分类筛选抽屉 */
.filter-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .filter-panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 52px;
    padding: 0 14px;
    background: #fff;
    flex-shrink: 0;

    h3 {
      margin: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
    }

    .panel-action {
      display: flex;
      align-items: center;
      justify-content: flex-end;
      min-width: 44px;
      min-height: 44px;
      color: #64748B;
    }
  }

  .filter-panel-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px;

    .filter-item {
      display: flex;
      align-items: center;
      gap: 6px;
      min-height: 44px;
      padding: 0 12px;
      margin-bottom: 6px;
      border-radius: 10px;
      background: #fff;
      color: #334155;
      font-size: 13px;

      &.active {
        background: #EFF6FF;
        color: #3B82F6;
        font-weight: 600;
      }

      .filter-item-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

.entry-row {
  display: flex;
  justify-content: flex-end;
  padding-bottom: 10px;

  .entry-pill {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 13px;
    font-weight: 600;
  }
}

.component-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.component-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .card-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-code {
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;
    font-family: Consolas, Monaco, monospace;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-desc {
    margin-top: 8px;
    font-size: 13px;
    line-height: 1.5;
    color: #64748B;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
    word-break: break-word;
  }

  .card-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 10px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }
  }

  .card-foot {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .op-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      min-width: 72px;
      min-height: 44px;
      padding: 0 14px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;
      font-weight: 600;

      &.danger {
        background: #FEF2F2;
        color: #EF4444;
      }
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }

  .icon-btn {
    min-height: 44px;
    padding: 0 16px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;
    font-size: 14px;
  }
}

/* 表单与导入弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 0;

  :deep(.van-field__label) {
    width: 76px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
  }

  .import-body {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    margin: 8px 12px 0;
    padding: 16px;
    background: #fff;
    border-radius: 16px;

    .native-file-input {
      display: none;
    }

    .import-pick {
      min-height: 44px;
      padding: 0 20px;
      font-size: 14px;
    }

    .import-file {
      display: flex;
      align-items: center;
      gap: 8px;
      width: 100%;
      min-width: 0;
      padding: 10px 12px;
      background: #F8FAFC;
      border-radius: 10px;
      font-size: 13px;
      color: #3B82F6;

      .import-file-name {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
        color: #334155;
      }

      .import-file-remove {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 32px;
        min-height: 32px;
        color: #94A3B8;
      }
    }

    .import-tip {
      margin: 0;
      font-size: 12px;
      color: #94A3B8;
      text-align: center;
    }
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}
</style>
