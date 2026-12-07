<template>
  <van-popup v-model:show="visible" position="bottom" round :style="{ height: '90%' }" @closed="handleClosed">
    <div class="scope-panel">
      <div class="panel-header">
        <span class="drag-indicator"></span>
        <h3>分配数据范围</h3>
        <van-icon name="cross" size="18" @click="visible = false" />
      </div>

      <div class="panel-body">
        <!-- 角色与统计 -->
        <div class="role-card">
          <div class="role-head">
            <span class="role-name">{{ roleTitle }}</span>
            <van-tag plain type="primary" class="role-id-tag">角色编号 {{ currentRoleId ?? '-' }}</van-tag>
          </div>
          <div class="role-stat">
            <span class="stat-item">模块 {{ moduleCount }}</span>
            <span class="stat-item">已设置 {{ dataScopeCount }}</span>
            <span class="stat-item">未设置 {{ unsetCount }}</span>
          </div>
        </div>

        <van-loading v-if="loading" class="panel-loading" size="20px">加载中...</van-loading>

        <van-empty v-else-if="categoryList.length === 0" description="暂无模块数据" />

        <div v-else class="category-list">
          <div v-for="category in categoryList" :key="category.catId" class="category-card">
            <div class="category-head" @click="toggleExpand(category.catId)">
              <van-icon class="category-arrow" :class="{ expanded: isExpanded(category.catId) }" name="arrow-down" />
              <span class="category-name">{{ category.name }}</span>
              <span class="category-count">{{ setCount(category) }}/{{ category.modules.length }}</span>
            </div>

            <div class="category-tools">
              <span class="tool-btn" @click="openBatchPicker(category)">本分类批量设置</span>
              <span class="tool-btn plain" @click="toggleExpand(category.catId)">
                {{ isExpanded(category.catId) ? '收起' : '展开' }}
              </span>
            </div>

            <div v-show="isExpanded(category.catId)" class="module-list">
              <div v-for="module in category.modules" :key="module.id" class="module-row" @click="openModulePicker(module)">
                <span class="module-name">{{ module.name }}</span>
                <span class="module-scope" :class="{ unset: !isScopeSet(module.dataScope) }">
                  {{ scopeLabel(module.dataScope) }}
                </span>
                <van-icon class="module-arrow" name="arrow" />
              </div>
            </div>

            <div v-show="isExpanded(category.catId) && category.modules.length === 0" class="module-empty">
              该分类下暂无模块
            </div>
          </div>
        </div>
      </div>

      <div class="panel-footer">
        <van-button round block plain class="footer-btn" @click="visible = false">取消</van-button>
        <van-button round block type="primary" class="footer-btn" :loading="submitLoading" @click="submitForm">
          保存
        </van-button>
      </div>
    </div>

    <!-- 数据范围选择 -->
    <van-popup v-model:show="pickerVisible" position="bottom" round @closed="afterPickerClosed">
      <div class="picker-header">
        <span class="picker-title">{{ pickerTitle }}</span>
        <van-icon name="cross" size="18" @click="pickerVisible = false" />
      </div>
      <van-picker class="scope-picker" :columns="scopeColumns" :model-value="pickerValue" @confirm="handleScopeConfirm"
        @cancel="pickerVisible = false" />
    </van-popup>
  </van-popup>
</template>

<script setup name="MobileModelDataScope">
import { ref, computed, getCurrentInstance } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import { listModelTable } from '@/api/lowCode/model'
import { listRoleDataScope, saveRoleDataScope } from '@/api/lowCode/modelDataScope'
import { listCategoryTree } from '@/api/system/categoryTree'

const { proxy } = getCurrentInstance()
const { sys_lc_data_scope } = proxy.useDict('sys_lc_data_scope')

const emit = defineEmits(['success'])

const visible = ref(false)
const loading = ref(false)
const submitLoading = ref(false)
const currentRoleId = ref()
const currentRoleName = ref('')

/** 扁平节点（字段与 PC 版逐字一致） */
const flatNodes = ref([])
/** 按分类分组的展示结构 */
const categoryList = ref([])
const expandedIds = ref([])

const pickerVisible = ref(false)
const pickerValue = ref([])
const pickerTitle = ref('选择数据范围')
const activeModule = ref(null)
const activeCategory = ref(null)

const scopeColumns = computed(() => (sys_lc_data_scope.value || []).map(dict => ({
  text: dict.label,
  value: dict.value
})))

const roleTitle = computed(() => currentRoleName.value || (currentRoleId.value != undefined ? `角色 ${currentRoleId.value}` : '角色'))

const moduleCount = computed(() => flatNodes.value.filter(node => node.isModel).length)

const dataScopeCount = computed(() => flatNodes.value.filter(node => node.isModel && isScopeSet(node.dataScope)).length)

const unsetCount = computed(() => moduleCount.value - dataScopeCount.value)

function isScopeSet(value) {
  return value !== null && value !== undefined && value !== ''
}

function scopeLabel(value) {
  if (!isScopeSet(value)) {
    return '未设置'
  }
  const dict = (sys_lc_data_scope.value || []).find(item => item.value === value)
  return dict ? dict.label : '已设置'
}

/** 打开面板 */
function open(roleId, roleName) {
  currentRoleId.value = roleId
  currentRoleName.value = roleName || ''
  loadData()
  visible.value = true
}

/** 加载模块、分类和已有范围数据 */
function loadData() {
  loading.value = true

  Promise.all([
    listCategoryTree({ categoryType: 'module_type' }),
    listModelTable({ page: 1, size: 9999 }),
    listRoleDataScope(currentRoleId.value)
  ]).then(([resCat, resMod, resScope]) => {
    const categories = resCat.data || []
    const models = (resMod.data && resMod.data.records) || []
    const scopes = resScope.data || []

    const allNodes = []

    // 1. 处理分类节点（目录）
    categories.forEach(c => {
      allNodes.push({
        id: `cat_${c.id}`, // 加前缀防止主键冲突
        originalId: c.id,
        parentId: c.parentId == 0 ? 0 : `cat_${c.parentId}`,
        isModel: false,
        name: c.label,
        dataScope: null
      })
    })

    // 2. 处理模型节点（叶子）
    models.forEach(m => {
      const scopeObj = scopes.find(p => p.modelId === m.id)
      allNodes.push({
        id: `mod_${m.id}`,
        modelId: m.id, // 后续提交流程需要
        parentId: m.categoryId ? `cat_${m.categoryId}` : 0, // 挂载到对应分类下，为空则挂最顶层
        isModel: true,
        name: m.moduleName,
        dataScope: scopeObj ? scopeObj.dataScope : null
      })
    })

    flatNodes.value = allNodes
    buildCategoryList(allNodes)

    loading.value = false
  }).catch(() => {
    flatNodes.value = []
    categoryList.value = []
    loading.value = false
  })
}

/** 组装分类分组结构：分类可嵌套，模块挂在所属分类下，游离模块归入「未分类」 */
function buildCategoryList(nodes) {
  const categoryNodes = nodes.filter(node => !node.isModel)
  const modelNodes = nodes.filter(node => node.isModel)
  const catMap = {}
  const roots = []

  categoryNodes.forEach(node => {
    catMap[node.id] = { catId: node.id, name: node.name, modules: [], children: [] }
  })

  categoryNodes.forEach(node => {
    const current = catMap[node.id]
    const parent = catMap[node.parentId]
    if (parent) {
      parent.children.push(current)
    } else {
      roots.push(current)
    }
  })

  const attached = {}
  modelNodes.forEach(node => {
    const parent = catMap[node.parentId]
    if (parent) {
      parent.modules.push(node)
      attached[node.id] = true
    }
  })

  const orphanModules = modelNodes.filter(node => !attached[node.id])
  if (orphanModules.length > 0) {
    roots.push({ catId: 'cat_unassigned', name: '未分类', modules: orphanModules, children: [] })
  }

  categoryList.value = roots
  expandedIds.value = roots.map(item => item.catId)
}

function isExpanded(catId) {
  return expandedIds.value.indexOf(catId) > -1
}

function toggleExpand(catId) {
  expandedIds.value = isExpanded(catId)
    ? expandedIds.value.filter(id => id !== catId)
    : [...expandedIds.value, catId]
}

/** 收集分类自身及其子分类下的全部模块 */
function collectModules(category, result) {
  category.modules.forEach(module => result.push(module))
  category.children.forEach(child => collectModules(child, result))
  return result
}

/** 当前分类已设置的模块数（只统计直接挂载的模块） */
function setCount(category) {
  return category.modules.filter(module => isScopeSet(module.dataScope)).length
}

/** 点击模块 → 底部弹出单选选择器 */
function openModulePicker(module) {
  activeModule.value = module
  activeCategory.value = null
  pickerTitle.value = module.name
  pickerValue.value = isScopeSet(module.dataScope) ? [module.dataScope] : []
  pickerVisible.value = true
}

/** 本分类批量设置 */
function openBatchPicker(category) {
  const modules = collectModules(category, [])
  if (modules.length === 0) {
    showToast('该分类下暂无模块')
    return
  }
  activeModule.value = null
  activeCategory.value = category
  pickerTitle.value = `批量设置：${category.name}`
  pickerValue.value = []
  pickerVisible.value = true
}

/** 选择确认，即时回填到卡片 */
function handleScopeConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (!option) {
    pickerVisible.value = false
    return
  }
  if (activeModule.value) {
    activeModule.value.dataScope = option.value
  }
  if (activeCategory.value) {
    collectModules(activeCategory.value, []).forEach(module => {
      module.dataScope = option.value
    })
  }
  pickerVisible.value = false
}

/** 选择器关闭后清空上下文，避免误回填 */
function afterPickerClosed() {
  activeModule.value = null
  activeCategory.value = null
}

/** 提交表单：只提交 dataScope 非空（不等于 null 与 空串）的模块 */
function submitForm() {
  submitLoading.value = true
  const payload = flatNodes.value
    .filter(n => n.isModel && n.dataScope !== null && n.dataScope !== '')
    .map(item => ({
      modelId: item.modelId,
      dataScope: item.dataScope
    }))

  saveRoleDataScope(currentRoleId.value, payload).then(() => {
    showSuccessToast('保存成功')
    submitLoading.value = false
    visible.value = false
    emit('success')
  }).catch(() => {
    submitLoading.value = false
  })
}

function handleClosed() {
  flatNodes.value = []
  categoryList.value = []
  expandedIds.value = []
  pickerVisible.value = false
  pickerValue.value = []
  activeModule.value = null
  activeCategory.value = null
}

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.scope-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  /* 顶部拖拽条：支持下滑手势关闭弹层 */
  .drag-indicator {
    position: absolute;
    top: 6px;
    left: 50%;
    transform: translateX(-50%);
    width: 36px;
    height: 4px;
    border-radius: 2px;
    background: #E2E8F0;
  }

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .van-icon {
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;
  min-width: 0;

  .panel-loading {
    display: flex;
    justify-content: center;
    padding: 32px 0;
  }
}

.role-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 10px;
  min-width: 0;

  .role-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .role-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .role-id-tag {
      flex-shrink: 0;
    }
  }

  .role-stat {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .stat-item {
      display: inline-flex;
      align-items: center;
      min-height: 24px;
    }
  }
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.category-card {
  background: #fff;
  border-radius: 16px;
  padding: 4px 0 8px;
  min-width: 0;

  .category-head {
    display: flex;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    padding: 0 14px;

    .category-arrow {
      flex-shrink: 0;
      font-size: 14px;
      color: #64748B;
      transition: transform 0.2s;

      &.expanded {
        transform: rotate(180deg);
      }
    }

    .category-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .category-count {
      flex-shrink: 0;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .category-tools {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    padding: 0 14px 6px;

    .tool-btn {
      display: inline-flex;
      align-items: center;
      min-height: 36px;
      padding: 0 12px;
      border-radius: 18px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 12px;
      font-weight: 600;

      &.plain {
        background: #F1F5F9;
        color: #64748B;
        font-weight: 400;
      }
    }
  }

  .module-list {
    display: flex;
    flex-direction: column;
    min-width: 0;
    border-top: 1px solid #F1F5F9;
    padding-top: 4px;
  }

  .module-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 52px;
    padding: 0 14px;
    min-width: 0;

    & + .module-row {
      border-top: 1px solid #F8FAFC;
    }

    .module-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .module-scope {
      flex-shrink: 0;
      max-width: 46%;
      padding: 3px 10px;
      border-radius: 12px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 12px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;

      &.unset {
        background: #F1F5F9;
        color: #94A3B8;
      }
    }

    .module-arrow {
      flex-shrink: 0;
      font-size: 14px;
      color: #CBD5E1;
    }
  }

  .module-empty {
    padding: 10px 14px 4px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;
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

.scope-picker {
  min-width: 0;

  :deep(.van-picker__toolbar) {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  :deep(.van-picker__cancel),
  :deep(.van-picker__confirm) {
    flex: 1;
    min-height: 44px;
    padding: 0;
  }

  :deep(.van-picker__title) {
    flex: 1;
    min-width: 0;
    text-align: center;
  }
}

.picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 52px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

  .picker-title {
    flex: 1;
    min-width: 0;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .van-icon {
    flex-shrink: 0;
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
  }
}
</style>
