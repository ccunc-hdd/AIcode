<template>
  <div class="component-page">
    <mobile-page-header title="组件查询" />

    <div class="page-body">
      <van-search v-model="searchQuery" placeholder="组件名、标签名或简介" shape="round"
        @update:model-value="handleQuery" @search="handleQuery" @clear="handleQuery" />

      <div class="publish-row">
        <span class="publish-entry" @click="openPublishDoc">
          <van-icon name="notes-o" /> 组件上架说明
        </span>
      </div>

      <!-- 组件分类筛选：选择类条件（5 项）不常驻，点击入口 chip 唤起左侧抽屉 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: activeCategory !== 'all' }" @click="categoryDrawerVisible = true">
          <van-icon name="apps-o" size="14" />{{ categoryFilterLabel }}
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="component-list">
          <div v-for="item in visibleComponents" :key="item.id" class="component-card" @click="openDetail(item)">
            <div class="card-head">
              <div class="card-icon" :class="item.category">
                <van-icon :name="getCategoryIcon(item.category)" />
              </div>
              <div class="card-title-group">
                <span class="card-name">{{ item.componentName }}</span>
                <span class="card-code">&lt;{{ item.componentCode }}&gt;</span>
              </div>
            </div>
            <div class="card-description">{{ item.description || '暂无组件简要介绍' }}</div>
            <div class="card-footer">
              <van-tag plain :type="getCategoryTagType(item.category)">{{ getCategoryLabel(item.category) }}</van-tag>
              <span class="more-info">查看文档 <van-icon name="arrow" /></span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <template v-else>
            <van-empty v-if="componentList.length === 0" description="暂无组件数据" />
            <van-empty v-else-if="filteredComponents.length === 0" description="未找到匹配的组件" />
            <div v-else-if="hasMore" class="load-more" @click="loadMore">加载更多</div>
            <div v-else class="list-end">共 {{ filteredComponents.length }} 个组件</div>
          </template>
        </div>
      </van-pull-refresh>

      <p class="page-note">
        手机端仅提供组件查询与说明查看，组件的新增、修改、删除请在电脑端「低代码 &gt; 组件管理」菜单操作。
      </p>
    </div>

    <!-- 组件详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '88%' }"
      @closed="handleDetailClosed">
      <div class="detail-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ currentComponent.componentName || '组件详情' }}</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="readonly-row">
            <span class="row-label">组件名称</span>
            <span class="row-value">{{ currentComponent.componentName || '-' }}</span>
          </div>
          <div class="readonly-row">
            <span class="row-label">组件编码</span>
            <span class="row-value row-code">&lt;{{ currentComponent.componentCode || '-' }}&gt;</span>
          </div>
          <div class="readonly-row">
            <span class="row-label">组件分类</span>
            <span class="row-value">{{ getCategoryLabel(currentComponent.category) }}</span>
          </div>
          <div class="readonly-row">
            <span class="row-label">组件简介</span>
            <span class="row-value">{{ currentComponent.description || '暂无组件简要介绍' }}</span>
          </div>

          <div class="doc-title">使用说明</div>
          <div class="markdown-body" v-html="detailDocHtml"></div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="detailVisible = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 组件上架说明 -->
    <van-popup v-model:show="publishVisible" position="bottom" round :style="{ height: '88%' }"
      @closed="handlePublishClosed">
      <div class="detail-panel">
        <div class="panel-header">
          <h3 class="panel-title">组件开发规范与上架流程</h3>
          <span class="panel-action" @click="publishVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="markdown-body" v-html="publishDocHtml"></div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="publishVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="publishVisible = false">我已了解</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 组件分类筛选抽屉（选择类条件：侧边弹出） -->
    <van-popup v-model:show="categoryDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="category-panel">
        <div class="category-header">
          <h3>组件分类</h3>
          <van-icon name="cross" size="18" @click="categoryDrawerVisible = false" />
        </div>
        <div class="category-body">
          <div v-for="item in categoryOptions" :key="item.value" class="category-item"
            :class="{ active: activeCategory === item.value }" @click="selectCategory(item.value)">
            <span class="category-label">{{ item.label }}</span>
            <van-icon v-if="activeCategory === item.value" name="success" size="16" color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { showToast } from 'vant'
import { marked } from 'marked'
import { listComponent } from '@/api/lowCode/component'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const pageSize = 10

/** 组件分类（与电脑版左侧分类树取值一致） */
const categoryOptions = [
  { label: '全部组件', value: 'all' },
  { label: '布局组件', value: 'layout' },
  { label: '基础输入', value: 'basic' },
  { label: '数据展示', value: 'data' },
  { label: '高级/业务组件', value: 'advanced' }
]

const loading = ref(true)
const refreshing = ref(false)
const componentList = ref([])
const activeCategory = ref('all')
const searchQuery = ref('')
const pageNum = ref(1)

/** 分类筛选抽屉 */
const categoryDrawerVisible = ref(false)

/** 分类入口文案：未筛选时显示条件名称，筛选后显示当前选中项 */
const categoryFilterLabel = computed(() => {
  const current = categoryOptions.find(item => item.value === activeCategory.value)
  return current ? current.label : '组件分类'
})

const detailVisible = ref(false)
const currentComponent = ref({})
const publishVisible = ref(false)

/** 上架说明静态 Markdown */
const publishDocMarkdown = `
# 组件开发规范与上架流程

## 一、组件开发规范

1. **存放路径**：所有低代码通用组件必须存放在 \`src/components/lowCode/\` 目录下。
2. **组件命名**：采用 PascalCase（大驼峰）命名法，且统一以 \`Lc\` 作为前缀，如 \`LcForm.vue\`、\`LcList.vue\`。
3. **数据绑定**：组件必须支持 \`v-model\` 数据双向绑定，用于将组件输入/交互产生的数据传递给外层的表单容器。
4. **元数据配置**：组件需要定义 \`config\` 属性，用于接收系统传入的列定义、必填选项、字典编码等元数据。
5. **事件暴露**：在关键操作点需暴露相应事件（如 \`change\`、\`click\` 等），方便页面脚本捕获和交互逻辑编排。

## 二、上架流程说明

1. **功能开发**：在 \`src/components/lowCode/\` 下编写好 Vue 组件代码，并完成本地功能验证。
2. **渲染器注册**：在系统全局或者在 \`DynamicRenderer.vue\`（动态渲染组件）中注册该标签，以便系统解析到组件编码时能正确实例化该组件。
3. **元数据录入**：登录智能开发平台，进入 **低代码 > 组件管理** 菜单，点击 **新增**：
   - 填写 **组件名称**（中文，如：城市选择器）
   - 填写 **组件编码**（标签英文名，如：\`CitySelect\`）
   - 选择 **组件分类**（如：基础输入）
   - 填写 **简要介绍** 与 **详细参数说明文档**（支持 Markdown）
4. **发布使用**：录入成功后，实施人员在设计表单字段时，在“控件类型”中直接填写/选择该组件编码，系统即可在运行期动态渲染该组件。
`;

/** 分类过滤与文本检索 */
const filteredComponents = computed(() => {
  let list = componentList.value
  if (activeCategory.value !== 'all') {
    list = list.filter(item => item.category === activeCategory.value)
  }
  const query = searchQuery.value.trim().toLowerCase()
  if (query) {
    list = list.filter(item =>
      (item.componentName && item.componentName.toLowerCase().includes(query)) ||
      (item.componentCode && item.componentCode.toLowerCase().includes(query)) ||
      (item.description && item.description.toLowerCase().includes(query))
    )
  }
  return list
})

/** 当前已加载到屏幕上的组件（点击加载更多时追加） */
const visibleComponents = computed(() => filteredComponents.value.slice(0, pageNum.value * pageSize))

const hasMore = computed(() => visibleComponents.value.length < filteredComponents.value.length)

/** 组件详情 Markdown 渲染结果 */
const detailDocHtml = computed(() => {
  if (!currentComponent.value.docContent) {
    return '<p>暂无该组件的详细说明文档。</p>'
  }
  return marked.parse(currentComponent.value.docContent)
})

/** 上架说明 Markdown 渲染结果 */
const publishDocHtml = computed(() => marked.parse(publishDocMarkdown))

/** 加载组件列表 */
function getList(silent = false) {
  if (!silent) {
    loading.value = true
  }
  listComponent().then(response => {
    // 接口返回普通 list
    componentList.value = response.data || response || []
  }).catch(() => {
    showToast('组件列表加载失败')
  }).finally(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 搜索词变化：回到第一页 */
function handleQuery() {
  pageNum.value = 1
}

/** 分类切换 */
function setCategory(value) {
  activeCategory.value = value
  pageNum.value = 1
}

/** 分类选中：回填、关闭抽屉并触发查询 */
function selectCategory(value) {
  setCategory(value)
  categoryDrawerVisible.value = false
  handleQuery()
}

/** 加载更多 */
function loadMore() {
  pageNum.value++
}

/** 下拉刷新 */
function onRefresh() {
  refreshing.value = true
  pageNum.value = 1
  getList(true)
}

/** 点击卡片查看详情 */
function openDetail(item) {
  currentComponent.value = item
  if (!item.docContent) {
    showToast('该组件暂无详细说明文档')
  }
  detailVisible.value = true
}

/** 详情关闭后清空数据并刷新背后列表 */
function handleDetailClosed() {
  currentComponent.value = {}
  getList(true)
}

/** 打开组件上架说明 */
function openPublishDoc() {
  publishVisible.value = true
}

/** 上架说明关闭后刷新背后列表 */
function handlePublishClosed() {
  getList(true)
}

/** 分类中文名称翻译（与电脑版一致） */
function getCategoryLabel(category) {
  const map = {
    layout: '布局组件',
    basic: '基础输入',
    data: '数据展示',
    advanced: '高级/业务组件'
  }
  return map[category] || '未分类'
}

/** 分类标签类型（与电脑版一致） */
function getCategoryTagType(category) {
  const map = {
    layout: 'primary',
    basic: 'success',
    data: 'warning',
    advanced: 'danger'
  }
  return map[category] || 'default'
}

/** 分类图标 */
function getCategoryIcon(category) {
  const map = {
    layout: 'apps-o',
    basic: 'edit',
    data: 'bar-chart-o',
    advanced: 'setting-o'
  }
  return map[category] || 'label-o'
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.component-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.publish-row {
  display: flex;
  justify-content: flex-end;
  padding-bottom: 10px;
}

.publish-entry {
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

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 0 12px;

  .chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    max-width: 100%;
    min-height: 44px;
    padding: 0 14px;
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

/* 分类筛选抽屉 */
.category-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .category-header {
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
    gap: 12px;
    min-width: 0;
  }

  .card-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    border-radius: 12px;
    font-size: 20px;
    flex-shrink: 0;

    &.layout {
      background-color: #EFF6FF;
      color: #3B82F6;
    }

    &.basic {
      background-color: #F0FDF4;
      color: #22C55E;
    }

    &.data {
      background-color: #FFFBEF;
      color: #EAB308;
    }

    &.advanced {
      background-color: #FEF2F2;
      color: #EF4444;
    }
  }

  .card-title-group {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;
  }

  .card-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-code {
    margin-top: 2px;
    font-size: 12px;
    color: #64748B;
    font-family: Consolas, Monaco, monospace;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-description {
    margin-top: 10px;
    font-size: 13px;
    line-height: 1.5;
    color: #64748B;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
    word-break: break-word;
  }

  .card-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;
  }

  .more-info {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    min-height: 44px;
    font-size: 12px;
    font-weight: 500;
    color: #3B82F6;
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

.page-note {
  margin: 12px 0 0;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fff;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
}

/* 弹层通用 */
.detail-panel {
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

  .panel-title {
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
  padding: 12px;

  .readonly-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 10px 12px;
    margin-bottom: 8px;
    border-radius: 10px;
    background: #F1F5F9;

    .row-label {
      width: 72px;
      flex-shrink: 0;
      font-size: 13px;
      color: #94A3B8;
    }

    .row-value {
      flex: 1;
      min-width: 0;
      font-size: 13px;
      color: #475569;
      word-break: break-word;
    }

    .row-code {
      font-family: Consolas, Monaco, monospace;
      word-break: break-all;
    }
  }

  .doc-title {
    padding: 12px 2px 8px;
    font-size: 14px;
    font-weight: 700;
    color: #0F172A;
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

/* Markdown 说明文档 */
.markdown-body {
  padding: 12px;
  border-radius: 12px;
  background: #fff;
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
  word-break: break-word;

  :deep(h1),
  :deep(h2),
  :deep(h3) {
    margin: 14px 0 10px;
    font-weight: 700;
    line-height: 1.35;
    color: #0F172A;
    border-bottom: 1px solid #E2E8F0;
    padding-bottom: 6px;
  }

  :deep(h1) {
    font-size: 17px;
  }

  :deep(h2) {
    font-size: 15px;
  }

  :deep(h3) {
    font-size: 14px;
  }

  :deep(p) {
    margin: 0 0 10px;
  }

  :deep(code) {
    padding: 1px 5px;
    border-radius: 4px;
    background-color: #F1F5F9;
    color: #EF4444;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    word-break: break-all;
  }

  :deep(pre) {
    margin: 0 0 12px;
    padding: 10px;
    border: 1px solid #E2E8F0;
    border-radius: 10px;
    background-color: #F8FAFC;
    white-space: pre-wrap;
    word-break: break-all;
    overflow-x: hidden;
  }

  :deep(pre code) {
    padding: 0;
    background-color: transparent;
    color: #334155;
  }

  :deep(table) {
    width: 100%;
    table-layout: fixed;
    border-collapse: collapse;
    margin-bottom: 12px;
    font-size: 12px;
  }

  :deep(th),
  :deep(td) {
    padding: 6px 8px;
    border: 1px solid #E2E8F0;
    text-align: left;
    word-break: break-all;
  }

  :deep(th) {
    background-color: #F8FAFC;
    font-weight: 600;
    color: #1E293B;
  }

  :deep(ul),
  :deep(ol) {
    margin: 0 0 10px;
    padding-left: 18px;
  }

  :deep(li) {
    margin-bottom: 5px;
  }

  :deep(img) {
    max-width: 100%;
    height: auto;
  }
}
</style>
