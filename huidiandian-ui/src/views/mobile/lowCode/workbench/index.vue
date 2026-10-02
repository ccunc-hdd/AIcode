<template>
  <div class="workbench-page">
    <mobile-page-header title="通用工作台">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['lowcode:workbench:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.workbenchName" placeholder="搜索工作台名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 列表操作 -->
      <div class="list-toolbar">
        <span class="toolbar-tip">已选 {{ selectedRows.length }} 条</span>
        <div class="toolbar-actions">
          <span v-if="selectedRows.length > 0" class="toolbar-btn" @click="clearSelection">取消选择</span>
          <span v-hasPermi="['lowcode:workbench:remove']" class="toolbar-btn danger"
            :class="{ disabled: selectedRows.length === 0 }" @click="handleDelete()">删除</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="wb-list">
          <div v-for="row in dataList" :key="row.id" class="wb-card" :class="{ selected: isSelected(row) }"
            @click="handleCardClick(row)">
            <div class="card-head">
              <span class="wb-name">{{ row.workbenchName }}</span>
              <van-tag :type="row.publishStatus === '1' ? 'success' : 'default'" plain>
                {{ row.publishStatus === '1' ? '已生成' : '未生成' }}
              </van-tag>
            </div>

            <div class="card-meta">
              <span class="meta-item"><van-icon name="apps-o" /> {{ row.mainModelName || '未选主模块' }}</span>
              <span class="meta-item"><van-icon name="cluster-o" />
                {{ layoutStyleMap[row.layoutStyle] || row.layoutStyle || '-' }}</span>
            </div>
            <div class="card-meta">
              <span class="meta-item">分类配置：{{ row.categoryEnabled === '1' ? '启用' : '不启用' }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ parseTime(row.createTime) }}</span>
            </div>

            <div class="card-actions">
              <span v-hasPermi="['lowcode:workbench:edit']" class="card-action primary"
                @click.stop="handleUpdate(row)">配置</span>
              <span class="card-action" @click.stop="handlePreview(row)">预览</span>
              <span class="card-action" @click.stop="toggleMore(row)">
                {{ moreId === row.id ? '收起' : '更多' }}
              </span>
            </div>

            <div v-if="moreId === row.id" class="card-more">
              <span v-hasPermi="['lowcode:workbench:generate']" class="more-item"
                @click.stop="handleGenerate(row)">生成</span>
              <span v-hasPermi="['lowcode:workbench:edit']" class="more-item"
                @click.stop="handleGoWrite(row)">代码编写</span>
              <span v-hasPermi="['lowcode:workbench:remove']" class="more-item danger"
                @click.stop="handleDelete(row)">删除</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && dataList.length === 0" description="暂无通用工作台" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && dataList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['lowcode:workbench:add']" type="primary" size="small" round icon="plus"
        class="add-btn" @click="handleAdd">新增</van-button>
      <van-button size="small" round icon="edit" class="icon-btn"
        :class="{ disabled: selectedRows.length !== 1 }" @click="handleUpdate(selectedRows[0])" />
      <van-button size="small" round icon="delete-o" class="icon-btn danger"
        :class="{ disabled: selectedRows.length === 0 }" @click="handleDelete()" />
    </div>

    <!-- 新增 / 配置通用工作台 -->
    <van-popup v-model:show="open" position="bottom" round :style="popupStyle('form', '92%')" @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="formRef" class="wb-form" :scroll-to-error="false">
            <div class="section-title">基础信息</div>
            <van-cell-group :border="false">
              <van-field v-model="form.workbenchName" label="工作台名称" placeholder="请输入名称" required
                :rules="[{ required: true, message: '请输入工作台名称' }]" />
              <van-field :model-value="layoutStyleMap[form.layoutStyle] || ''" label="样式方案" placeholder="请选择"
                readonly is-link required :rules="[{ required: true, message: '请选择样式方案' }]"
                @click="stylePickerVisible = true" />
              <van-field :model-value="form.mainModelName || ''" label="主模块" placeholder="请选择主模块" readonly is-link
                required :rules="[{ required: true, message: '请选择主模块' }]" @click="openMainModelPicker" />
            </van-cell-group>

            <div class="section-title">左右数据列表</div>
            <van-cell-group :border="false">
              <van-field :model-value="modelDisplayName(form.leftModelId)" label="左侧数据列表" placeholder="请选择子模块"
                readonly is-link :disabled="!form.mainModelId" @click="openSubModelPicker('left')" />
              <van-field :model-value="modelDisplayName(form.rightModelId)" label="右侧数据列表" placeholder="请选择孙模块"
                readonly is-link :disabled="!form.leftModelId" @click="openSubModelPicker('right')" />
            </van-cell-group>

            <div class="section-title">分类配置</div>
            <van-cell-group :border="false">
              <van-field label="分类配置">
                <template #input>
                  <van-switch v-model="form.categoryEnabled" size="20" active-value="1" inactive-value="0" />
                  <span class="switch-text">{{ form.categoryEnabled === '1' ? '启用' : '不启用' }}</span>
                </template>
              </van-field>
            </van-cell-group>

            <div v-if="form.categoryEnabled === '1'" class="category-box">
              <div v-for="(cat, idx) in form.categories" :key="cat._tabKey" class="category-card">
                <div class="category-head">
                  <span class="category-index">分类 {{ idx + 1 }}</span>
                  <span class="category-del" @click="removeCategory(idx)">
                    <van-icon name="delete-o" /> 删除
                  </span>
                </div>
                <van-cell-group :border="false">
                  <van-field v-model="cat.categoryName" label="分类名称" placeholder="请输入分类名称" required
                    :rules="[{ required: true, message: '请填写全部分类名称' }]" />
                  <van-field v-model="cat.orderNum" type="digit" label="排序" placeholder="请输入排序" />
                  <van-field :model-value="categorySubModelText(cat)" label="子模块" placeholder="请选择子模块" readonly
                    is-link :disabled="!form.mainModelId" @click="openCategoryPicker(idx)" />
                </van-cell-group>
              </div>

              <van-empty v-if="form.categories.length === 0" description="暂未添加分类，请新增分类并选择模块" />

              <div class="category-add">
                <van-button class="category-add-btn" round block plain type="primary" icon="plus"
                  :disabled="!form.mainModelId" @click="addCategory">新增分类</van-button>
                <div v-if="!form.mainModelId" class="section-hint">请先选择主模块后再新增分类</div>
              </div>
            </div>

            <div class="section-title">备注</div>
            <van-cell-group :border="false">
              <van-field v-model="form.remark" type="textarea" rows="2" autosize maxlength="500" label="备注"
                placeholder="请输入备注" />
            </van-cell-group>

            <div class="section-hint wb-reduce-hint">
              手机版已收敛：左右数据穿梭、可视化列配置等复杂配置请在电脑上完成（电脑端「低代码 - 通用工作台 - 配置」）。
            </div>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择模块（主模块 / 左侧 / 右侧） -->
    <van-popup v-model:show="modelPickerVisible" position="bottom" round :style="popupStyle('model', '82%')">
      <div class="pick-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'model')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ modelPickerTitle }}</h3>
          <span class="panel-action" @click="modelPickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="pick-search">
          <van-search v-model="modelKeyword" shape="round" placeholder="搜索模块名称" @search="filterModelList"
            @clear="filterModelList" />
        </div>

        <div class="pick-body">
          <van-loading v-if="modelPickerLoading" class="list-loading" size="20px">加载中...</van-loading>
          <template v-else>
            <div v-for="m in pagedModelOptions" :key="m.id" class="pick-card"
              :class="{ active: isSameModelId(m.id, modelPickerSelectedId) }" @click="modelPickerSelectedId = modelIdKey(m.id)">
              <div class="pick-card-main">
                <span class="pick-card-name">{{ m.moduleName }}</span>
                <van-icon v-if="isSameModelId(m.id, modelPickerSelectedId)" name="success" class="pick-card-check" />
              </div>
              <div class="pick-card-sub">{{ m.tableComment || m.tableName || '无描述' }}</div>
            </div>
            <van-empty v-if="modelFilteredOptions.length === 0" description="暂无可选模块" />
            <div v-if="modelHasMore" class="load-more" @click="modelPickerPage++">加载更多</div>
          </template>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="modelPickerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmModelPicker">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择子模块（分类多选，已配置子模块置灰） -->
    <van-popup v-model:show="subPickerVisible" position="bottom" round :style="popupStyle('sub', '80%')">
      <div class="pick-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'sub')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择子模块</h3>
          <span class="panel-action" @click="subPickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="pick-tip">同一个子模块只能配置在一个分类中，已配置项不可重复选择。</div>

        <div class="pick-body">
          <van-checkbox-group v-model="subPickerValue">
            <van-cell-group :border="false">
              <van-cell v-for="m in subModelOptions" :key="m.id" :title="m.moduleName"
                :label="subPickerDisabled(m) ? '已配置在其他分类' : (m.tableComment || '')" clickable
                @click="toggleSubModel(m)">
                <template #right-icon>
                  <van-checkbox :name="modelIdKey(m.id)" :disabled="subPickerDisabled(m)" @click.stop />
                </template>
              </van-cell>
            </van-cell-group>
          </van-checkbox-group>
          <van-empty v-if="subModelOptions.length === 0" description="暂无可选子模块" />
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="subPickerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmSubPicker">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 样式方案选择 -->
    <van-popup v-model:show="stylePickerVisible" position="bottom" round :style="popupStyle('style', '60%')">
      <div class="pick-panel style-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'style')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择样式方案</h3>
          <span class="panel-action" @click="stylePickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="pick-body">
          <van-cell-group :border="false">
            <van-cell v-for="item in layoutStyleOptions" :key="item.value" :title="item.label" clickable
              @click="handleStyleSelect(item.value)">
              <template #right-icon>
                <van-icon v-if="form.layoutStyle === item.value" name="success" class="pick-card-check" />
              </template>
            </van-cell>
          </van-cell-group>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileWorkbench">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listWorkbench,
  getWorkbench,
  addWorkbench,
  updateWorkbench,
  delWorkbench,
  generateWorkbench,
  getWorkbenchConfigJson,
  listWorkbenchRelatedModels
} from '@/api/lowCode/workbench'
import { listPortalModels, listPortalSubModels } from '@/api/lowCode/workPortal'
import { getPageSource } from '@/api/lowCode/dynamicPage'
import { getAppPath } from '@/utils/huidiandian'
import { buildWorkbenchSfcTemplate } from '@/utils/sfcGenerator'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const router = useRouter()
const route = useRoute()

/** 样式方案与电脑版保持同一套取值与文案 */
const layoutStyleMap = { top_left: '顶部+左侧页签', top_top: '顶部+顶部页签', left: '左侧页签', top: '顶部页签' }
const layoutStyleOptions = [
  { label: '顶部+左侧页签', value: 'top_left' },
  { label: '顶部+顶部页签', value: 'top_top' },
  { label: '左侧页签', value: 'left' },
  { label: '顶部页签', value: 'top' }
]

const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const dataList = ref([])
const total = ref(0)
const selectedRows = ref([])
const moreId = ref('')
const open = ref(false)
const title = ref('')
const formRef = ref(null)

const queryParams = reactive({ pageNum: 1, pageSize: 15, workbenchName: undefined })
const form = ref({})
const subModelOptions = ref([])
const grandchildOptions = ref([])
let categoryTabKeySeed = 0

/** 模块选择弹层 */
const modelPickerVisible = ref(false)
const modelPickerTarget = ref('main')
const modelPickerTitle = ref('选择主模块')
const modelPickerLoading = ref(false)
const modelPickerSelectedId = ref('')
const modelListAll = ref([])
const modelKeyword = ref('')
const modelPickerPage = ref(1)
const modelPickerPageSize = 10

/** 分类子模块多选弹层 */
const subPickerVisible = ref(false)
const subPickerIndex = ref(-1)
const subPickerValue = ref([])

/** 样式方案弹层 */
const stylePickerVisible = ref(false)

const hasMore = computed(() => dataList.value.length < total.value)

const modelFilteredOptions = computed(() => {
  const keyword = (modelKeyword.value || '').trim().toLowerCase()
  if (!keyword) return modelListAll.value
  return modelListAll.value.filter(m => (m.moduleName || '').toLowerCase().includes(keyword))
})

const pagedModelOptions = computed(() => modelFilteredOptions.value.slice(0, modelPickerPage.value * modelPickerPageSize))

const modelHasMore = computed(() => pagedModelOptions.value.length < modelFilteredOptions.value.length)

function modelIdKey(idOrRow) {
  const id = idOrRow && typeof idOrRow === 'object' ? idOrRow.id : idOrRow
  return id === null || id === undefined || id === '' ? '' : String(id)
}

function isSameModelId(a, b) {
  return modelIdKey(a) === modelIdKey(b)
}

/** 模块 ID 文案（左侧 / 右侧数据列表） */
function modelDisplayName(id) {
  if (!id) return ''
  const hit = [...subModelOptions.value, ...grandchildOptions.value].find(m => isSameModelId(m.id, id))
  return hit ? hit.moduleName : ''
}

/** 查询通用工作台列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listWorkbench(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    dataList.value = queryParams.pageNum === 1 ? rows : [...dataList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  selectedRows.value = []
  moreId.value = ''
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  selectedRows.value = []
  moreId.value = ''
  getList(true)
}

function isSelected(row) {
  return selectedRows.value.some(item => item.id === row.id)
}

function toggleSelect(row) {
  const index = selectedRows.value.findIndex(item => item.id === row.id)
  if (index > -1) {
    selectedRows.value.splice(index, 1)
  } else {
    selectedRows.value.push(row)
  }
}

function clearSelection() {
  selectedRows.value = []
}

/** 卡片点击：未选中时进入配置，已选中时切换选中状态 */
function handleCardClick(row) {
  if (selectedRows.value.length === 0) {
    handleUpdate(row)
    return
  }
  toggleSelect(row)
}

function toggleMore(row) {
  moreId.value = moreId.value === row.id ? '' : row.id
}

// ---- 模块选择 ----

function openModelPicker(target) {
  modelPickerTarget.value = target
  modelPickerTitle.value = target === 'main' ? '选择主模块' : '选择数据列表模块'
  modelKeyword.value = ''
  modelPickerPage.value = 1
  modelPickerSelectedId.value = ''
  modelPickerVisible.value = true
  if (target === 'main') {
    modelPickerLoading.value = true
    listPortalModels().then(res => {
      modelListAll.value = res.data || []
      modelPickerSelectedId.value = modelIdKey(form.value.mainModelId)
    }).catch(() => {
      modelListAll.value = []
    }).finally(() => {
      modelPickerLoading.value = false
    })
    return
  }
  modelPickerLoading.value = false
  modelListAll.value = target === 'left' ? subModelOptions.value : grandchildOptions.value
  modelPickerSelectedId.value = modelIdKey(target === 'left' ? form.value.leftModelId : form.value.rightModelId)
}

function openMainModelPicker() {
  openModelPicker('main')
}

function filterModelList() {
  modelPickerPage.value = 1
}

function confirmModelPicker() {
  if (!modelPickerSelectedId.value) {
    showToast('请选择模块')
    return
  }
  if (modelPickerTarget.value === 'main') {
    const changed = !isSameModelId(form.value.mainModelId, modelPickerSelectedId.value)
    form.value.mainModelId = modelPickerSelectedId.value
    const hit = modelListAll.value.find(m => isSameModelId(m.id, modelPickerSelectedId.value))
    form.value.mainModelName = hit ? hit.moduleName : ''
    modelPickerVisible.value = false
    onMainModelChange(form.value.mainModelId, !changed)
    return
  }
  if (modelPickerTarget.value === 'left') {
    form.value.leftModelId = modelPickerSelectedId.value
    form.value.rightModelId = null
    loadGrandchildOptions(form.value.leftModelId)
  } else {
    form.value.rightModelId = modelPickerSelectedId.value
  }
  modelPickerVisible.value = false
  modelListAll.value = []
}

/** 主模块变更：重取关联子模块，并清理左右数据列表与分类子模块 */
function onMainModelChange(val, keepSub = false) {
  if (!keepSub) {
    form.value.leftModelId = null
    form.value.rightModelId = null
    grandchildOptions.value = []
    if (form.value.categories) {
      form.value.categories.forEach(c => { c.subModelIdArr = [] })
    }
  }
  if (!val) {
    subModelOptions.value = []
    return Promise.resolve()
  }
  return listPortalSubModels(val).then(res => {
    subModelOptions.value = (res.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
  })
}

/** 右侧数据列表候选：左模块的孙模块 */
function loadGrandchildOptions(leftModelId) {
  grandchildOptions.value = []
  if (!leftModelId) return
  listWorkbenchRelatedModels(leftModelId).then(res => {
    grandchildOptions.value = (res.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
  })
}

function openSubModelPicker(target) {
  if (target === 'left' && !form.value.mainModelId) {
    showToast('请先选择主模块')
    return
  }
  if (target === 'right' && !form.value.leftModelId) {
    showToast('请先选择左侧数据列表')
    return
  }
  openModelPicker(target)
}

// ---- 分类配置 ----

function addCategory() {
  if (!form.value.mainModelId) {
    showToast('请先选择主模块')
    return
  }
  if (!form.value.categories) form.value.categories = []
  form.value.categories.push({
    _tabKey: ++categoryTabKeySeed,
    categoryName: '',
    orderNum: form.value.categories.length + 1,
    subModelIdArr: []
  })
}

function removeCategory(index) {
  form.value.categories.splice(index, 1)
}

/** 子模块是否已被其他分类占用 */
function isSubModelTaken(modelId, currentCat) {
  return (form.value.categories || []).some(cat => {
    if (cat === currentCat || cat._tabKey === currentCat._tabKey) return false
    return (cat.subModelIdArr || []).some(id => String(id) === String(modelId))
  })
}

function subPickerDisabled(m) {
  const cat = form.value.categories[subPickerIndex.value]
  if (!cat) return false
  return isSubModelTaken(m.id, cat)
}

function categorySubModelText(cat) {
  const ids = cat.subModelIdArr || []
  if (ids.length === 0) return ''
  const names = ids.map(id => {
    const hit = subModelOptions.value.find(m => isSameModelId(m.id, id))
    return hit ? hit.moduleName : String(id)
  })
  return names.join('、')
}

function openCategoryPicker(index) {
  if (!form.value.mainModelId) {
    showToast('请先选择主模块')
    return
  }
  subPickerIndex.value = index
  const cat = form.value.categories[index]
  subPickerValue.value = cat ? [...(cat.subModelIdArr || [])] : []
  subPickerVisible.value = true
}

function toggleSubModel(m) {
  if (subPickerDisabled(m)) {
    showToast('该子模块已配置在其他分类')
    return
  }
  const key = modelIdKey(m.id)
  const index = subPickerValue.value.indexOf(key)
  if (index > -1) {
    subPickerValue.value.splice(index, 1)
  } else {
    subPickerValue.value.push(key)
  }
}

function confirmSubPicker() {
  const cat = form.value.categories[subPickerIndex.value]
  if (cat) {
    cat.subModelIdArr = [...subPickerValue.value]
  }
  subPickerVisible.value = false
}

function handleStyleSelect(value) {
  form.value.layoutStyle = value
  stylePickerVisible.value = false
}

// ---- 表单 ----

function resetForm() {
  form.value = {
    workbenchName: '',
    mainModelId: null,
    mainModelName: '',
    layoutStyle: 'top_left',
    categoryEnabled: '0',
    leftModelId: null,
    rightModelId: null,
    remark: '',
    categories: []
  }
  grandchildOptions.value = []
  subModelOptions.value = []
  moreId.value = ''
}

function handleAdd() {
  resetForm()
  title.value = '新增通用工作台'
  open.value = true
}

/** 解析分类子模块 ID 数组：雪花 ID 以字符串保留 */
function parseModelIdArray(jsonStr) {
  if (!jsonStr) {
    return []
  }
  try {
    const quoted = String(jsonStr).replace(/([{,\[\s])(-?\d{15,})(?=\s*[,\]}])/g, '$1"$2"')
    const arr = JSON.parse(quoted)
    if (!Array.isArray(arr)) {
      return []
    }
    return arr.map(v => (v === null || v === undefined || v === '' ? '' : String(v))).filter(Boolean)
  } catch {
    return []
  }
}

function handleUpdate(row) {
  const id = row ? row.id : (selectedRows.value.length === 1 ? selectedRows.value[0].id : undefined)
  if (!id) {
    showToast('请选择一条通用工作台数据')
    return
  }
  getWorkbench(id).then(res => {
    const data = res.data || {}
    if (!data.categoryEnabled) data.categoryEnabled = '0'
    if (!data.mainModelName) data.mainModelName = data.mainModelName || ''
    data.categories = (data.categories || []).map(c => ({
      ...c,
      _tabKey: ++categoryTabKeySeed,
      subModelIdArr: parseModelIdArray(c.subModelIds)
    }))
    if (data.mainModelId != null) data.mainModelId = modelIdKey(data.mainModelId)
    if (data.leftModelId != null) data.leftModelId = modelIdKey(data.leftModelId)
    if (data.rightModelId != null) data.rightModelId = modelIdKey(data.rightModelId)
    form.value = data
    if (data.mainModelId) onMainModelChange(data.mainModelId, true)
    if (data.leftModelId) loadGrandchildOptions(data.leftModelId)
    title.value = '配置通用工作台'
    open.value = true
  }).catch(() => {
    showToast('工作台配置加载失败')
  })
}

/** 表单弹层关闭后刷新背后数据（四条关闭路径均走此处） */
function onFormClosed() {
  saving.value = false
  resetForm()
  getList()
}

function submitForm() {
  formRef.value.validate().then(() => {
    if (form.value.categoryEnabled === '1') {
      const emptyName = (form.value.categories || []).find(c => !c.categoryName || !c.categoryName.trim())
      if (emptyName) {
        showToast('请填写全部分类名称')
        return
      }
    }
    const data = { ...form.value }
    data.categories = (data.categories || []).map(c => {
      const item = { ...c }
      item.subModelIds = JSON.stringify((item.subModelIdArr || []).map(id => String(id)).filter(Boolean))
      delete item.subModelIdArr
      delete item._tabKey
      return item
    })
    if (data.categoryEnabled !== '1') {
      data.categories = []
    }
    delete data.subModelIds
    delete data.subModelIdArr
    saving.value = true
    const request = data.id ? updateWorkbench(data) : addWorkbench(data)
    request.then(() => {
      showSuccessToast(data.id ? '修改成功' : '新增成功')
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

// ---- 列表操作 ----

function handleDelete(row) {
  const targetRows = row ? [row] : selectedRows.value
  if (targetRows.length === 0) {
    showToast('请选择要删除的通用工作台')
    return
  }
  const delIds = targetRows.map(item => item.id)
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除编号为"' + delIds.join(',') + '"的数据项？'
  }).then(() => {
    return delWorkbench(delIds.join(','))
  }).then(() => {
    showSuccessToast('删除成功')
    selectedRows.value = []
    moreId.value = ''
    getList()
  }).catch(() => {})
}

function handleGenerate(row) {
  showConfirmDialog({
    title: '生成确认',
    message: '确认生成工作台页面？将由前端组装页面源码并自动编译发布。'
  }).then(() => {
    return getWorkbenchConfigJson(row.id)
  }).then(res => {
    const vueSource = buildWorkbenchSfcTemplate(res.data || {})
    return generateWorkbench(row.id, vueSource)
  }).then(res => {
    showSuccessToast(res.msg || '生成成功')
    getList()
  }).catch(() => {})
}

function handleGoWrite(row) {
  if (!row.pageId) {
    showToast('请先生成工作台页面后再进行代码编写')
    return
  }
  router.push(getAppPath(`/ai/write/${row.pageId}`))
}

async function handlePreview(row) {
  if (!row.pageId || row.publishStatus !== '1') {
    showToast('请先生成工作台页面后再预览')
    return
  }
  try {
    const res = await getPageSource(row.pageId, true)
    const page = res.data
    if (!page || !page.pageCode) {
      showToast('页面信息不完整，请重新生成后再预览')
      return
    }
    const moduleName = page.modelTableName || 'module'
    let routePath = `/dynamic/${moduleName}/${page.pageCode}`
    if (page.terminalType === 'mobile') {
      routePath = `/mobile${routePath}`
    }
    const appId = sessionStorage.getItem('App-Id')
    if (appId) {
      routePath = `/app/${appId}${routePath}`
    }
    const opened = window.open(window.location.origin + routePath, '_blank')
    if (!opened) {
      showToast('预览窗口被拦截，请在电脑端预览工作台页面')
    }
  } catch (e) {
    showToast('预览失败，请稍后重试')
  }
}

// ---- 手势下拉关闭 ----

const dragTarget = ref('')
const dragOffset = ref(0)
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragTarget.value) return
  const target = dragTarget.value
  const closedByDrag = dragOffset.value > 80
  dragTarget.value = ''
  dragOffset.value = 0
  if (!closedByDrag) return
  if (target === 'form') {
    open.value = false
  } else if (target === 'model') {
    modelPickerVisible.value = false
  } else if (target === 'sub') {
    subPickerVisible.value = false
  } else if (target === 'style') {
    stylePickerVisible.value = false
  }
}

onMounted(() => {
  getList(true)
  const configId = route.query.configId
  if (configId) {
    handleUpdate({ id: configId })
  }
})
</script>

<style lang="scss" scoped>
.workbench-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: #fff;
}

.page-body {
  padding: 12px;
}

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 2px 10px;

  .toolbar-tip {
    font-size: 12px;
    color: #94A3B8;
  }

  .toolbar-actions {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .toolbar-btn {
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 12px;
    border-radius: 17px;
    background: #fff;
    font-size: 12px;
    color: #64748B;

    &.danger {
      color: #EF4444;
      background: #FEF2F2;
    }

    &.disabled {
      opacity: 0.45;
    }
  }
}

.wb-list {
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

.wb-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  min-width: 0;

  &.selected {
    border-color: #3B82F6;
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .wb-name {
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
    gap: 6px 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
    min-width: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
  }

  .card-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .card-action {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-height: 36px;
      padding: 0 14px;
      border-radius: 18px;
      background: #F1F5F9;
      font-size: 12px;
      color: #64748B;

      &.primary {
        background: #EFF6FF;
        color: #3B82F6;
      }
    }
  }

  .card-more {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px dashed #E2E8F0;

    .more-item {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      flex: 1 1 30%;
      min-width: 0;
      min-height: 44px;
      padding: 0 10px;
      border-radius: 10px;
      background: #F8FAFC;
      font-size: 13px;
      color: #334155;

      &.danger {
        color: #EF4444;
        background: #FEF2F2;
      }
    }
  }
}

.load-more {
  text-align: center;
  padding: 14px 0;
  min-height: 44px;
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
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }

  .icon-btn {
    width: 44px;
    min-height: 44px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;

    &.danger {
      color: #EF4444;
      border-color: #FECACA;
      background: #FEF2F2;
    }

    &.disabled {
      opacity: 0.45;
    }
  }
}

/* 弹层公共结构 */
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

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
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;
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
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.wb-form {
  :deep(.van-field__label) {
    width: 96px;
    font-size: 13px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  :deep(.van-field__control) {
    font-size: 13px;
    min-width: 0;
  }

  .switch-text {
    margin-left: 10px;
    font-size: 13px;
    color: #64748B;
  }

  .section-title {
    padding: 4px 16px 8px;
    font-size: 12px;
    color: #94A3B8;
  }

  .section-hint {
    padding: 8px 16px 0;
    font-size: 12px;
    line-height: 1.6;
    color: #94A3B8;
  }

  .wb-reduce-hint {
    padding: 14px 16px 20px;
  }

  .category-box {
    padding: 0 12px;
  }

  .category-card {
    margin-top: 10px;
    padding: 8px 10px 4px;
    border: 1px solid #F1F5F9;
    border-radius: 12px;
    background: #fff;
    min-width: 0;

    :deep(.van-field) {
      padding-left: 0;
      padding-right: 0;
      background: transparent;
    }

    :deep(.van-field__label) {
      width: 76px;
    }

    .category-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      min-height: 44px;

      .category-index {
        font-size: 13px;
        font-weight: 600;
        color: #0F172A;
      }

      .category-del {
        display: inline-flex;
        align-items: center;
        gap: 3px;
        min-height: 44px;
        padding: 0 6px;
        font-size: 12px;
        color: #EF4444;
      }
    }
  }

  .category-add {
    margin-top: 12px;

    .category-add-btn {
      min-height: 44px;
      font-size: 13px;
    }
  }
}

:deep(.van-switch) {
  flex-shrink: 0;
}

:deep(.van-checkbox) {
  flex-shrink: 0;
}

/* 选择弹层 */
.pick-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .pick-search {
    flex-shrink: 0;
    background: #F8FAFC;
  }

  .pick-tip {
    flex-shrink: 0;
    padding: 10px 16px 0;
    font-size: 12px;
    line-height: 1.6;
    color: #94A3B8;
  }

  .pick-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px 12px 12px;

    .list-loading {
      display: flex;
      justify-content: center;
      padding: 24px 0;
    }
  }
}

.pick-panel.style-panel .pick-body {
  padding: 8px 0 12px;
}

.pick-card {
  padding: 12px 14px;
  margin-bottom: 10px;
  background: #fff;
  border: 1px solid transparent;
  border-radius: 16px;
  min-width: 0;

  &.active {
    border-color: #3B82F6;
    background: #EFF6FF;
  }

  .pick-card-main {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .pick-card-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }

  .pick-card-sub {
    margin-top: 4px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}

.pick-card-check {
  flex-shrink: 0;
  font-size: 16px;
  color: #3B82F6;
}
</style>
