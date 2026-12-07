<template>
  <div class="prompt-manage-page">
    <mobile-page-header title="提示词综合管理">
      <template #right>
        <span class="header-action" @click="handleAdd">
          <van-icon name="plus" size="20" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.title" placeholder="搜索提示词" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 模式切换（仅子应用可用） -->
      <template v-if="!isMainApp">
        <div class="filter-group">
          <span class="filter-label">模式</span>
          <div class="filter-chips">
            <span class="chip" :class="{ active: queryParams.promptMode === '0' }"
              @click="setPromptMode('0')">标准版</span>
            <span class="chip" :class="{ active: queryParams.promptMode === '1' }"
              @click="setPromptMode('1')">精简版</span>
          </div>
        </div>
        <div class="mode-tip">{{ modeTip }}</div>
      </template>

      <!-- 类别筛选：可选项 >= 5，不常驻，点击入口 chip 从左侧抽屉展开 -->
      <div class="filter-group">
        <span class="filter-label">类别</span>
        <div class="filter-chips">
          <span class="chip entry-chip" :class="{ active: !!queryParams.category }"
            @click="categoryDrawerVisible = true">
            <van-icon name="label-o" size="14" />
            <span class="chip-text">{{ categoryFilterLabel }}</span>
            <van-icon name="arrow-down" size="12" />
          </span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="prompt-list">
          <div v-for="item in promptList" :key="item.id" class="prompt-card" @click="handleEdit(item)">
            <div class="card-head">
              <span class="card-title">{{ item.title }}</span>
              <van-tag plain :type="item.status === '0' ? 'success' : 'danger'">
                {{ item.status === '0' ? '正常' : '停用' }}
              </van-tag>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="label-o" /> {{ getCategoryLabel(item.category) }}</span>
              <span class="meta-item">
                <van-icon name="notes-o" /> {{ getOutputTypeLabel(item.outputType) }}
              </span>
            </div>
            <div v-if="item.description" class="card-desc">{{ item.description }}</div>
            <div class="card-foot">
              <span class="op-icon danger" @click.stop="handleDelete(item)">
                <van-icon name="delete-o" />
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

    <!-- 新增 / 编辑提示词 -->
    <van-popup v-model:show="formVisible" position="bottom" round :style="{ height: '90%' }" @closed="refreshList">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(event) => endDragHandle(event, closeForm)">
          <h3>{{ formTitle }}</h3>
          <div class="header-tools">
            <span class="header-text" @click="reset">重置</span>
            <van-icon name="cross" size="18" @click="closeForm" />
          </div>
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
              <van-field v-model="form.description" label="功能描述" type="textarea" rows="2" autosize
                placeholder="请输入描述" />
              <div class="content-tools">
                <span class="tool-btn" @click="openTagPicker">
                  <van-icon name="label-o" /> 插入标识标签
                </span>
              </div>
              <van-field ref="contentFieldRef" v-model="form.content" label="提示词" type="textarea" rows="8"
                placeholder="在此编写提示词内容..." required :rules="[{ required: true, message: '内容不能为空' }]" />
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio name="0">正常</van-radio>
                    <van-radio name="1">停用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="模式">
                <template #input>
                  <van-radio-group v-model="form.promptMode" direction="horizontal" class="radio-group">
                    <van-radio name="0">标准</van-radio>
                    <van-radio name="1">精简</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.remark" label="备注" type="textarea" rows="2" autosize
                placeholder="请输入备注" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="submitting" @click="submitForm">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 类别选择 -->
    <van-popup v-model:show="categoryPickerVisible" position="bottom" round>
      <van-picker title="请选择类别" :columns="categoryColumns" @confirm="onCategoryConfirm"
        @cancel="categoryPickerVisible = false" />
    </van-popup>

    <!-- 标识标签库 -->
    <van-popup v-model:show="tagVisible" position="bottom" round :style="{ height: '78%' }">
      <div class="tag-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(event) => endDragHandle(event, closeTagPicker)">
          <h3>标识标签库</h3>
          <van-icon name="cross" size="18" @click="closeTagPicker" />
        </div>
        <van-search v-model="tagFilter" placeholder="搜索标签" shape="round" />
        <div class="filter-chips tag-groups">
          <span class="chip" :class="{ active: tagGroupKey === '' }" @click="tagGroupKey = ''">全部</span>
          <span v-for="rule in TAG_GROUP_RULES" :key="rule.key" class="chip"
            :class="{ active: tagGroupKey === rule.key }" @click="tagGroupKey = rule.key">{{ rule.label }}</span>
        </div>
        <div class="tag-list">
          <div v-for="dict in filteredTags" :key="dict.value" class="tag-row" @click="insertTag(dict.value)">
            <div class="tag-info">
              <span class="tag-label">{{ dict.label }}</span>
              <span class="tag-value">{{ dict.value }}</span>
            </div>
            <van-icon name="plus" class="tag-add" />
          </div>
          <van-empty v-if="filteredTags.length === 0" description="暂无匹配标签" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeTagPicker">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 类别筛选抽屉（选择类查询条件：侧边弹出） -->
    <van-popup v-model:show="categoryDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="category-panel">
        <div class="category-header">
          <h3>类别</h3>
          <van-icon name="cross" size="18" @click="categoryDrawerVisible = false" />
        </div>
        <div class="category-body">
          <div v-for="item in categoryFilterOptions" :key="item.value === undefined ? 'all' : item.value"
            class="category-item" :class="{ active: queryParams.category === item.value }"
            @click="setCategory(item.value)">
            <span class="category-label">{{ item.text }}</span>
            <van-icon v-if="queryParams.category === item.value" name="success" size="16" color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobilePromptManage">
import { ref, reactive, computed, getCurrentInstance, nextTick, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listPrompt, getPrompt, delPrompt, addPrompt, updatePrompt, syncFromMaster } from '@/api/ai/prompt'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { ai_prompt_category, ai_prompt_tag } = proxy.useDict('ai_prompt_category', 'ai_prompt_tag')

const isMainApp = computed(() => !sessionStorage.getItem('App-Id'))

/** 标签关键词分组规则（按占位符前缀匹配） */
const TAG_GROUP_RULES = [
  { key: 'web', label: '系统信息', match: (v) => v.startsWith('{web_') },
  { key: 'child_nodes', label: '子系统列表', match: (v) => v.startsWith('{child_nodes') },
  { key: 'target_node', label: '当前子系统', match: (v) => v.startsWith('{target_node') },
  { key: 'target_module', label: '当前模块', match: (v) => v.startsWith('{target_module') || v === '{module_comment}' },
  { key: 'target_template', label: '当前模板', match: (v) => v.startsWith('{target_template') },
  { key: 'target_column', label: '当前字段', match: (v) => v.startsWith('{target_column') },
  { key: 'target_data', label: '业务数据', match: (v) => v.startsWith('{target_data') },
  { key: 'data_service', label: '数据服务', match: (v) => v.includes('data_service') || v.includes('date_service') },
  { key: 'selected', label: '已选模块', match: (v) => v.startsWith('{selected_') },
  { key: 'system', label: '系统配置', match: (v) => ['{rules}', '{roles}', '{menus}', '{current_role_name}'].includes(v) },
  { key: 'thirdparty', label: '第三方', match: (v) => v.startsWith('{thirdparty') },
  { key: 'other', label: '其他', match: () => true }
]

/** 查询条件（字段与电脑版一致） */
const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  title: undefined,
  category: undefined,
  promptMode: '0'
})

const loading = ref(true)
const refreshing = ref(false)
const promptList = ref([])
const total = ref(0)

const hasMore = computed(() => promptList.value.length < total.value)

/** 新增 / 编辑表单 */
const formVisible = ref(false)
const formTitle = ref('新增提示词')
const form = ref({})
const formRef = ref(null)
const contentFieldRef = ref(null)
const submitting = ref(false)

/** 类别选择 */
const categoryPickerVisible = ref(false)
const categoryColumns = computed(() => (ai_prompt_category.value || []).map(item => ({
  text: item.label,
  value: item.value
})))

/** 类别筛选抽屉 */
const categoryDrawerVisible = ref(false)

/** 类别筛选项：第一项固定「全部」，其余取自字典 ai_prompt_category */
const categoryFilterOptions = computed(() => [
  { text: '全部', value: undefined },
  ...(ai_prompt_category.value || []).map(item => ({ text: item.label, value: item.value }))
])

/** 筛选入口文案：未选类别时显示条件名称，选中后显示选中项文本 */
const categoryFilterLabel = computed(() => getCategoryLabel(queryParams.category, '类别'))

/** 标识标签库 */
const tagVisible = ref(false)
const tagFilter = ref('')
const tagGroupKey = ref('')

const modeTip = computed(() => queryParams.promptMode === '1'
  ? '精简版：精简了智能化和自动化的功能，生成结果更直接、轻量。'
  : '标准版：完整版提示词，拥有完整的智能化和自动化功能设计。')

const formCategoryLabel = computed(() => (form.value.category ? getCategoryLabel(form.value.category) : ''))

/** 查询列表 */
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

/** 弹层关闭后刷新背后列表 */
function refreshList() {
  getList(true)
}

function handleQuery() {
  getList(true)
}

/** 类别选中：回填、关闭抽屉并触发查询；选「全部」清空筛选 */
function setCategory(value) {
  queryParams.category = value
  categoryDrawerVisible.value = false
  getList(true)
}

/** 模式切换：标准版需先从主库同步 */
function setPromptMode(value) {
  if (queryParams.promptMode === value) return
  queryParams.promptMode = value
  if (value === '0') {
    showToast('正在从主库同步提示词模板')
    syncFromMaster().then(() => {
      showSuccessToast('同步成功')
      getList(true)
    }).catch(() => {
      getList(true)
    })
  } else {
    getList(true)
  }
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
function getCategoryLabel(value, fallback = '未分类') {
  const dict = (ai_prompt_category.value || []).find(item => item.value === value)
  return dict ? dict.label : fallback
}

function getOutputTypeLabel(value) {
  return value === '1' ? '链接' : '文本'
}

/** 表单重置 */
function reset() {
  submitting.value = false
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

/** 新建 */
function handleAdd() {
  reset()
  formTitle.value = '新增提示词'
  formVisible.value = true
}

/** 编辑 */
function handleEdit(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到提示词编号')
    return
  }
  reset()
  getPrompt(id).then(res => {
    form.value = res.data || {}
    formTitle.value = '编辑提示词'
    formVisible.value = true
  }).catch(() => {
    showToast('提示词加载失败')
  })
}

/** 提交 */
function submitForm() {
  formRef.value.validate().then(() => {
    submitting.value = true
    const data = form.value
    const request = data.id != null ? updatePrompt(data) : addPrompt(data)
    request.then(() => {
      showSuccessToast(data.id != null ? '修改成功' : '新增成功')
      submitting.value = false
      formVisible.value = false
    }).catch(() => {
      submitting.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '确认删除 "' + row.title + '" 吗?'
  }).then(() => {
    return delPrompt(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    if (formVisible.value && form.value.id === row.id) {
      formVisible.value = false
    }
    getList(true)
  }).catch(() => {})
}

function onCategoryConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    form.value.category = option.value
  }
  categoryPickerVisible.value = false
}

/** 解析标签所属分类 */
function resolveTagGroupKey(value) {
  for (const rule of TAG_GROUP_RULES) {
    if (rule.key === 'other') continue
    if (rule.match(value)) return rule.key
  }
  return 'other'
}

/** 按分类 + 关键词过滤标签 */
const filteredTags = computed(() => {
  let list = ai_prompt_tag.value || []
  if (tagGroupKey.value) {
    list = list.filter(item => resolveTagGroupKey(item.value) === tagGroupKey.value)
  }
  if (tagFilter.value) {
    const keyword = tagFilter.value
    list = list.filter(item =>
      item.label.includes(keyword) || item.value.includes(keyword) || (item.remark || '').includes(keyword)
    )
  }
  return list
})

/** 打开标识标签库 */
function openTagPicker() {
  tagFilter.value = ''
  tagGroupKey.value = ''
  tagVisible.value = true
}

/** 插入标签到提示词光标位置 */
function insertTag(tagValue) {
  const content = form.value.content || ''
  const textarea = contentFieldRef.value && contentFieldRef.value.$el
    ? contentFieldRef.value.$el.querySelector('textarea')
    : null
  if (!textarea) {
    form.value.content = content + tagValue
    tagVisible.value = false
    showSuccessToast('已插入标签')
    return
  }
  const startPos = textarea.selectionStart || 0
  const endPos = textarea.selectionEnd || 0
  form.value.content = content.substring(0, startPos) + tagValue + content.substring(endPos)
  tagVisible.value = false
  nextTick(() => {
    textarea.focus()
    const newPos = startPos + tagValue.length
    textarea.setSelectionRange(newPos, newPos)
  })
  showSuccessToast('已插入标签')
}

/** 弹层关闭 */
function closeForm() {
  formVisible.value = false
}

function closeTagPicker() {
  tagVisible.value = false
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

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.prompt-manage-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  height: 44px;
  margin-right: -10px;
  color: #fff;
}

.page-body {
  padding: 12px;
}

.filter-group {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 8px;
  min-width: 0;

  .filter-label {
    flex-shrink: 0;
    padding-top: 14px;
    font-size: 12px;
    color: #94A3B8;
    white-space: nowrap;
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

  /* 选择类条件入口 chip：只显示条件名/当前值，点击唤起左侧抽屉 */
  .entry-chip {
    gap: 4px;
    max-width: 100%;

    .chip-text {
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

/* 类别筛选抽屉 */
.category-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;

  .category-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-shrink: 0;
    height: 52px;
    padding: 0 14px;
    background: #fff;

    h3 {
      margin: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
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

  .category-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px;

    .category-item {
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

      .category-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

.mode-tip {
  margin-bottom: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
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
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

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
    color: #64748B;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-foot {
    display: flex;
    justify-content: flex-end;
    margin-top: 6px;

    .op-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      min-width: 44px;
      height: 44px;
      margin-right: -12px;
      margin-bottom: -12px;
      font-size: 18px;
      color: #94A3B8;

      &.danger {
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
  font-size: 12px;
  color: #94A3B8;
}

/* 弹层通用 */
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-shrink: 0;
  min-height: 52px;
  padding: 0 16px;
  border-bottom: 1px solid #F1F5F9;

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

  .header-tools {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-shrink: 0;

    .header-text {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      font-size: 14px;
      color: #3B82F6;
    }
  }
}

.panel-footer {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
  padding: 10px 16px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid #F1F5F9;
  background: #fff;

  .footer-btn {
    flex: 1;
    min-width: 0;
    height: 44px;
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #fff;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  min-width: 0;

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .content-tools {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    padding: 8px 16px;

    .tool-btn {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      min-height: 44px;
      padding: 0 14px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;
    }
  }
}

/* 标签库弹层 */
.tag-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #fff;

  .tag-groups {
    padding: 4px 16px 8px;
  }

  .tag-list {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 16px 16px;
    min-width: 0;
  }

  .tag-row {
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 56px;
    padding: 8px 12px;
    margin-bottom: 8px;
    background: #F8FAFC;
    border: 1px solid #F1F5F9;
    border-radius: 12px;
    min-width: 0;

    .tag-info {
      flex: 1;
      min-width: 0;

      .tag-label {
        display: block;
        font-size: 14px;
        font-weight: 600;
        color: #0F172A;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .tag-value {
        display: block;
        margin-top: 2px;
        font-size: 12px;
        color: #94A3B8;
        font-family: monospace;
        word-break: break-all;
      }
    }

    .tag-add {
      flex-shrink: 0;
      color: #3B82F6;
      font-size: 16px;
    }
  }
}
</style>
