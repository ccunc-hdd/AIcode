<template>
  <div class="prompt-page">
    <mobile-page-header title="提示词管理" />

    <div class="page-body">
      <van-search v-model="queryParams.title" placeholder="请输入标题" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 类别筛选入口（左侧抽屉） -->
      <div class="category-entry" @click="categoryDrawerVisible = true">
        <span class="entry-label">类别</span>
        <span class="entry-value">{{ currentCategoryLabel }}</span>
        <van-icon name="arrow" />
      </div>

      <!-- 输出方式筛选 -->
      <div class="filter-group">
        <span class="filter-label">输出方式</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.outputType === undefined }"
            @click="setOutputType(undefined)">全部</span>
          <span v-for="item in outputTypeOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.outputType === item.value }"
            @click="setOutputType(item.value)">{{ item.label }}</span>
        </div>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-group">
        <span class="filter-label">状态</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.status === undefined }"
            @click="setStatus(undefined)">全部</span>
          <span v-for="item in statusOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.status === item.value }" @click="setStatus(item.value)">{{ item.label }}</span>
        </div>
      </div>

      <div class="list-toolbar">
        <span class="reset-link" @click="resetQuery"><van-icon name="replay" /> 重置</span>
        <span class="toolbar-total">共 {{ total }} 条</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="prompt-list">
          <div v-for="item in promptList" :key="item.id" class="prompt-card" @click="handleUpdate(item)">
            <div class="card-head">
              <span class="card-title">{{ item.title }}</span>
              <van-tag plain :type="item.outputType === '1' ? 'success' : 'primary'">
                {{ getOutputTypeLabel(item.outputType) }}
              </van-tag>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="label-o" /> {{ getCategoryLabel(item.category) }}</span>
            </div>
            <div class="card-desc">{{ item.description || '暂无功能描述' }}</div>
            <div class="card-foot">
              <span class="switch-wrap"
                @click.stop="handleStatusChange(item, item.status === '0' ? '1' : '0')">
                <van-switch :model-value="item.status" size="22px" active-value="0" inactive-value="1" />
              </span>
              <span class="foot-actions">
                <span v-hasPermi="['ai:prompt:list']" class="op-btn" @click.stop="copyPromptContent(item)">
                  <van-icon name="link-o" /> 复制
                </span>
                <span v-hasPermi="['ai:prompt:edit']" class="op-icon" @click.stop="handleUpdate(item)">
                  <van-icon name="edit" />
                </span>
                <span v-hasPermi="['ai:prompt:remove']" class="op-icon danger" @click.stop="handleDelete(item)">
                  <van-icon name="delete-o" />
                </span>
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && promptList.length === 0" description="暂无提示词" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && promptList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['ai:prompt:add']" type="primary" round icon="plus" class="add-btn"
        @click="handleAdd">新增提示词</van-button>
    </div>

    <!-- 类别抽屉 -->
    <van-popup v-model:show="categoryDrawerVisible" position="left" :style="{ width: '78%' }"
      @closed="refreshList">
      <div class="drawer-panel" @touchstart="startDragX" @touchend="endDragX">
        <div class="panel-header">
          <h3>选择类别</h3>
          <van-icon name="cross" size="18" @click="categoryDrawerVisible = false" />
        </div>
        <div class="drawer-body">
          <div class="pick-row" :class="{ active: queryParams.category === undefined }"
            @click="selectCategory(undefined)">
            <span class="pick-label">所有类别</span>
            <van-icon v-if="queryParams.category === undefined" name="success" class="pick-check" />
          </div>
          <div v-for="dict in ai_prompt_category" :key="dict.value" class="pick-row"
            :class="{ active: queryParams.category === dict.value }" @click="selectCategory(dict.value)">
            <span class="pick-label">{{ dict.label }}</span>
            <van-icon v-if="queryParams.category === dict.value" name="success" class="pick-check" />
          </div>
          <van-empty v-if="ai_prompt_category.length === 0" description="暂无可选类别" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="categoryDrawerVisible = false">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改提示词 -->
    <van-popup v-model:show="formVisible" position="bottom" round :style="{ height: '90%' }" @closed="refreshList">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(event) => endDragHandle(event, closeForm)">
          <h3>{{ formTitle }}</h3>
          <van-icon name="cross" size="18" @click="closeForm" />
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.title" label="标题" placeholder="请输入标题" required
                :rules="[{ required: true, message: '标题不能为空' }]" />
              <van-field :model-value="formCategoryLabel" label="类别" placeholder="请选择类别" readonly is-link
                @click="categoryPickerVisible = true" />
              <van-field label="输出方式">
                <template #input>
                  <van-radio-group v-model="form.outputType" direction="horizontal" class="radio-group">
                    <van-radio name="0">文本</van-radio>
                    <van-radio name="1">链接</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="模式">
                <template #input>
                  <van-radio-group v-model="form.promptMode" direction="horizontal" class="radio-group">
                    <van-radio name="0">标准版</van-radio>
                    <van-radio name="1">精简版</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.description" label="功能描述" type="textarea" rows="3" autosize
                placeholder="请输入内容" />
              <div class="content-tools">
                <span class="tool-btn" @click="openTagPicker"><van-icon name="setting-o" /> 插入变量</span>
                <span class="tool-btn" @click="copyFormContent"><van-icon name="link-o" /> 复制提示词</span>
              </div>
              <van-field ref="contentFieldRef" v-model="form.content" label="提示词" type="textarea" rows="6"
                placeholder="请输入提示词内容" required :rules="[{ required: true, message: '提示词内容不能为空' }]" />
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio v-for="item in statusOptions" :key="item.value" :name="item.value">{{ item.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.remark" label="备注" type="textarea" rows="3" autosize
                placeholder="请输入内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 类别选择 -->
    <van-popup v-model:show="categoryPickerVisible" position="bottom" round>
      <van-picker title="请选择类别" :columns="categoryColumns" @confirm="onCategoryConfirm"
        @cancel="categoryPickerVisible = false" />
    </van-popup>

    <!-- 变量标记选择 -->
    <van-popup v-model:show="tagPickerVisible" position="bottom" round :style="{ height: '75%' }">
      <div class="tag-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(event) => endDragHandle(event, closeTagPicker)">
          <h3>插入变量</h3>
          <van-icon name="cross" size="18" @click="closeTagPicker" />
        </div>
        <div class="tag-search">
          <van-search v-model="tagKeyword" placeholder="搜索变量名称或占位符" shape="round" />
        </div>
        <div class="tag-list">
          <div v-for="dict in filteredTags" :key="dict.value" class="tag-row" @click="insertTag(dict.value)">
            <div class="tag-info">
              <span class="tag-label">{{ dict.label }}</span>
              <span class="tag-value">{{ dict.value }}</span>
              <span v-if="dict.remark" class="tag-remark">{{ dict.remark }}</span>
            </div>
            <van-icon name="plus" class="tag-add" />
          </div>
          <van-empty v-if="filteredTags.length === 0" description="暂无可用变量" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeTagPicker">取消</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobilePrompt">
import { ref, reactive, computed, getCurrentInstance, nextTick, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listPrompt, getPrompt, delPrompt, addPrompt, updatePrompt } from '@/api/ai/prompt'
import { copyText } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { ai_prompt_category, ai_prompt_tag } = proxy.useDict('ai_prompt_category', 'ai_prompt_tag')

/** 输出方式与状态选项（与电脑版一致） */
const outputTypeOptions = [
  { label: '文本', value: '0' },
  { label: '链接', value: '1' }
]

const statusOptions = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' }
]

const loading = ref(true)
const refreshing = ref(false)
const promptList = ref([])
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: undefined,
  category: undefined,
  outputType: undefined,
  status: undefined,
  promptMode: '0'
})

const hasMore = computed(() => promptList.value.length < total.value)

/** 类别筛选抽屉 */
const categoryDrawerVisible = ref(false)

/** 类别选择（表单字段） */
const categoryPickerVisible = ref(false)
const categoryColumns = computed(() => (ai_prompt_category.value || []).map(item => ({
  text: item.label,
  value: item.value
})))

/** 变量标记选择 */
const tagPickerVisible = ref(false)
const tagKeyword = ref('')
const filteredTags = computed(() => {
  const keyword = tagKeyword.value.trim().toLowerCase()
  const list = ai_prompt_tag.value || []
  if (!keyword) return list
  return list.filter(item =>
    (item.label || '').toLowerCase().includes(keyword) ||
    (item.value || '').toLowerCase().includes(keyword) ||
    (item.remark || '').toLowerCase().includes(keyword)
  )
})

/** 新增 / 修改表单 */
const formVisible = ref(false)
const formTitle = ref('')
const form = ref({})
const formRef = ref(null)
const contentFieldRef = ref(null)
const saving = ref(false)

const currentCategoryLabel = computed(() => {
  if (!queryParams.category) return '所有类别'
  return getCategoryLabel(queryParams.category)
})

const formCategoryLabel = computed(() => {
  if (!form.value.category) return '请选择类别'
  return getCategoryLabel(form.value.category)
})

/** 查询提示词列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listPrompt(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    promptList.value = reset ? rows : [...promptList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 弹层关闭后回到第一页刷新背后列表 */
function refreshList() {
  getList(true)
}

function handleQuery() {
  getList(true)
}

/** 重置查询条件 */
function resetQuery() {
  queryParams.title = undefined
  queryParams.category = undefined
  queryParams.outputType = undefined
  queryParams.status = undefined
  queryParams.promptMode = '0'
  getList(true)
}

function setOutputType(value) {
  queryParams.outputType = value
  getList(true)
}

function setStatus(value) {
  queryParams.status = value
  getList(true)
}

function selectCategory(value) {
  queryParams.category = value
  categoryDrawerVisible.value = false
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 字典翻译 */
function getCategoryLabel(value) {
  const dict = (ai_prompt_category.value || []).find(item => item.value === value)
  return dict ? dict.label : '未分类'
}

function getOutputTypeLabel(value) {
  return value === '1' ? '链接' : '文本'
}

/** 表单重置 */
function resetForm() {
  saving.value = false
  form.value = {
    id: undefined,
    title: undefined,
    category: undefined,
    outputType: '0',
    description: undefined,
    content: undefined,
    status: '0',
    promptMode: queryParams.promptMode || '0',
    remark: undefined
  }
  formRef.value && formRef.value.resetValidation()
}

/** 新增 */
function handleAdd() {
  resetForm()
  formTitle.value = '添加AI提示词'
  formVisible.value = true
}

/** 修改 */
function handleUpdate(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到提示词编号')
    return
  }
  resetForm()
  getPrompt(id).then(res => {
    form.value = res.data || {}
    formTitle.value = '修改AI提示词'
    formVisible.value = true
  }).catch(() => {
    showToast('提示词加载失败')
  })
}

/** 提交 */
function submitForm() {
  formRef.value.validate().then(() => {
    saving.value = true
    const data = form.value
    const request = data.id != null ? updatePrompt(data) : addPrompt(data)
    request.then(() => {
      showSuccessToast(data.id != null ? '修改成功' : '新增成功')
      formVisible.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 状态修改 */
function handleStatusChange(row, value) {
  const text = value === '0' ? '启用' : '停用'
  showConfirmDialog({
    title: '状态确认',
    message: '确认要' + text + '「' + row.title + '」提示词吗？'
  }).then(() => {
    return updatePrompt({ ...row, status: value })
  }).then(() => {
    row.status = value
    showSuccessToast(text + '成功')
  }).catch(() => {})
}

/** 删除 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除AI提示词编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delPrompt(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 复制提示词内容 */
function copyPromptContent(row) {
  if (!row.content) {
    showToast('该提示词内容为空')
    return
  }
  copyText(row.content).then(() => {
    showSuccessToast('复制成功')
  }).catch(() => {
    showToast('复制失败，请手动复制')
  })
}

/** 复制表单中的提示词内容 */
function copyFormContent() {
  if (!form.value.content) {
    showToast('请输入提示词内容')
    return
  }
  copyText(form.value.content).then(() => {
    showSuccessToast('复制成功')
  }).catch(() => {
    showToast('复制失败，请手动复制')
  })
}

function onCategoryConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    form.value.category = option.value
  }
  categoryPickerVisible.value = false
}

/** 打开变量选择 */
function openTagPicker() {
  tagKeyword.value = ''
  tagPickerVisible.value = true
}

/** 插入变量到提示词光标位置 */
function insertTag(tagValue) {
  const content = form.value.content || ''
  const textarea = contentFieldRef.value && contentFieldRef.value.$el
    ? contentFieldRef.value.$el.querySelector('textarea')
    : null
  if (!textarea) {
    form.value.content = content + tagValue
    tagPickerVisible.value = false
    showSuccessToast('已插入变量')
    return
  }
  const startPos = textarea.selectionStart || 0
  const endPos = textarea.selectionEnd || 0
  form.value.content = content.substring(0, startPos) + tagValue + content.substring(endPos)
  tagPickerVisible.value = false
  nextTick(() => {
    textarea.focus()
    const newPos = startPos + tagValue.length
    textarea.setSelectionRange(newPos, newPos)
  })
  showSuccessToast('已插入变量')
}

/** 弹层关闭 */
function closeForm() {
  formVisible.value = false
}

function closeTagPicker() {
  tagPickerVisible.value = false
}

/** 底部弹层顶部下拉手势关闭 */
const dragStartY = ref(0)

function startDragHandle(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDragHandle(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

/** 左侧抽屉左滑手势关闭 */
const dragStartX = ref(0)

function startDragX(event) {
  dragStartX.value = event.touches[0].clientX
}

function endDragX(event) {
  if (dragStartX.value - event.changedTouches[0].clientX > 60) {
    categoryDrawerVisible.value = false
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.prompt-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.category-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 14px;
  margin-bottom: 10px;
  border-radius: 16px;
  background: #fff;
  font-size: 13px;

  .entry-label {
    flex-shrink: 0;
    color: #94A3B8;
  }

  .entry-value {
    flex: 1;
    min-width: 0;
    font-weight: 600;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .van-icon {
    flex-shrink: 0;
    color: #94A3B8;
  }
}

.filter-group {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 8px;

  .filter-label {
    flex-shrink: 0;
    width: 56px;
    padding-top: 14px;
    font-size: 12px;
    color: #94A3B8;
  }
}

.filter-chips {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;

  .chip {
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 44px;
  font-size: 12px;
  color: #94A3B8;

  .reset-link {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    color: #3B82F6;
    font-size: 13px;
  }
}

.prompt-list {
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

.prompt-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .card-title {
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

  .card-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }
  }

  .card-desc {
    margin-top: 6px;
    font-size: 12px;
    line-height: 1.5;
    color: #94A3B8;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
    word-break: break-word;
  }

  .card-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .foot-actions {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      flex-shrink: 0;
    }

    .switch-wrap {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding-right: 10px;
      flex-shrink: 0;
    }
  }
}

.op-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: 44px;
  padding: 0 6px;
  color: #3B82F6;
  font-size: 13px;
}

.op-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
  color: #3B82F6;
  font-size: 16px;

  &.danger {
    color: #EF4444;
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
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 弹层通用 */
.form-panel,
.tag-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.drawer-panel {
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
  min-height: 52px;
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

  .van-icon {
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
  padding: 12px 0;

  .van-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
  }
}

.content-tools {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 6px 16px 0;
  background: #fff;
  font-size: 13px;

  .tool-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    color: #3B82F6;
    font-weight: 600;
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

/* 类别抽屉 */
.drawer-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;
}

.pick-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 48px;
  padding: 0 12px;
  margin-bottom: 8px;
  border-radius: 12px;
  background: #fff;

  &.active {
    background: #EFF6FF;

    .pick-label {
      color: #3B82F6;
      font-weight: 600;
    }
  }

  .pick-label {
    flex: 1;
    min-width: 0;
    font-size: 14px;
    color: #334155;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .pick-check {
    flex-shrink: 0;
    color: #3B82F6;
  }
}

/* 变量选择 */
.tag-search {
  background: #fff;
  flex-shrink: 0;
}

.tag-list {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;
}

.tag-row {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 56px;
  padding: 10px 12px;
  margin-bottom: 8px;
  border-radius: 12px;
  background: #fff;

  .tag-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    flex: 1;
    min-width: 0;
  }

  .tag-label {
    font-size: 14px;
    font-weight: 600;
    color: #0F172A;
    word-break: break-all;
  }

  .tag-value {
    font-size: 12px;
    font-family: Consolas, Monaco, monospace;
    color: #3B82F6;
    word-break: break-all;
  }

  .tag-remark {
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }

  .tag-add {
    flex-shrink: 0;
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #3B82F6;
    font-size: 16px;
  }
}
</style>
