<template>
  <van-popup v-model:show="visible" position="bottom" round :style="{ height: '90%' }" @closed="handleClosed">
    <div class="perm-page">
      <div class="panel-header" @touchstart="mainSwipe.start" @touchmove="mainSwipe.move" @touchend="mainSwipe.end">
        <span class="drag-indicator"></span>
        <h3>模块权限</h3>
        <van-icon name="cross" size="18" @click="closePanel" />
      </div>

      <div class="panel-body">
        <!-- 角色与统计 -->
        <div class="role-card">
          <div class="role-head">
            <span class="role-name">{{ roleTitle }}</span>
            <van-tag plain type="primary" class="role-id-tag">角色编号 {{ currentRoleId ?? '-' }}</van-tag>
          </div>
          <div class="role-stat">
            <span class="stat-item">已配置 {{ configuredCount }} 个模块</span>
            <span class="stat-item">共 {{ modelCount }} 个模块</span>
          </div>
        </div>

        <van-loading v-if="loading" class="panel-loading" size="20px">加载中...</van-loading>

        <van-empty v-else-if="flatCategories.length === 0" description="暂无模块数据" />

        <div v-else class="category-list">
          <div v-for="category in flatCategories" :key="category.catId" class="category-card">
            <div class="category-head" @click="toggleExpand(category.catId)">
              <span class="category-indent" :style="{ width: category.depth * 12 + 'px' }"></span>
              <van-icon class="category-arrow" :class="{ expanded: isExpanded(category.catId) }" name="arrow-down" />
              <span class="category-name">{{ category.name }}</span>
              <span class="category-count">{{ setCount(category) }}/{{ subtreeModuleCount(category) }}</span>
            </div>

            <div v-show="isExpanded(category.catId)" class="category-body">
              <div class="category-tools">
                <span class="tool-btn" @click="openBatchPanel(category)">本分类批量设置</span>
              </div>

              <div v-if="category.modules.length === 0" class="module-empty">该分类下暂无直接模块，请查看子分类</div>

              <div v-for="module in category.modules" :key="module.id" class="module-card"
                @click="openModulePanel(module)">
                <div class="module-main">
                  <span class="module-name">{{ module.name }}</span>
                  <van-icon class="module-arrow" name="arrow" />
                </div>
                <div v-if="configuredLabels(module).length > 0" class="module-tags">
                  <van-tag v-for="label in configuredLabels(module)" :key="label" plain type="primary" class="perm-tag">
                    {{ label }}
                  </van-tag>
                </div>
                <div v-else class="module-tags">
                  <span class="module-unset">未配置</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="panel-footer">
        <van-button round block plain class="footer-btn" @click="closePanel">取消</van-button>
        <van-button round block type="primary" class="footer-btn" :loading="submitLoading" @click="submitForm">
          保存
        </van-button>
      </div>
    </div>

    <!-- 权限配置面板 -->
    <van-popup v-model:show="permPanelVisible" position="bottom" round :z-index="2200" :style="{ height: '62%' }"
      @closed="handlePermPanelClosed">
      <div class="perm-panel">
        <div class="panel-header" @touchstart="permSwipe.start" @touchmove="permSwipe.move" @touchend="permSwipe.end">
          <span class="drag-indicator"></span>
          <h3>{{ permPanelTitle }}</h3>
          <van-icon name="cross" size="18" @click="permPanelVisible = false" />
        </div>

        <div class="perm-body">
          <div class="perm-hint">{{ permPanelHint }}</div>

          <div class="perm-quick">
            <span class="quick-btn" @click="checkAllPerms">全选</span>
            <span class="quick-btn plain" @click="clearPerms">清空</span>
            <span class="quick-count">已选 {{ permPanelChecked.length }}/{{ permFields.length }}</span>
          </div>

          <van-checkbox-group v-model="permPanelChecked" class="perm-grid">
            <van-checkbox v-for="item in permFields" :key="item.field" :name="item.field" shape="square"
              class="perm-item">
              {{ item.label }}
            </van-checkbox>
          </van-checkbox-group>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="permPanelVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmPermPanel">确定</van-button>
        </div>
      </div>
    </van-popup>
  </van-popup>
</template>

<script setup name="MobileRoleModelPermissions">
import { ref, computed } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import { listModelTable } from '@/api/lowCode/model'
import { listRoleModel, saveRoleModel } from '@/api/lowCode/modelRole'
import { listCategoryTree } from '@/api/system/categoryTree'

const emit = defineEmits(['success'])

/** 权限字段（与 PC 版逐字一致） */
const permFields = [
  { field: 'canList', label: '列表' },
  { field: 'canView', label: '详情' },
  { field: 'canAdd', label: '新增' },
  { field: 'canEdit', label: '修改' },
  { field: 'canDelete', label: '删除' },
  { field: 'canDownload', label: '下载' },
  { field: 'canPreview', label: '预览' },
  { field: 'canImport', label: '导入' },
  { field: 'canExport', label: '导出' }
]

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

const permPanelVisible = ref(false)
const permPanelTitle = ref('')
const permPanelHint = ref('')
const permPanelChecked = ref([])
/** 当前权限面板作用的目标模块 */
const permTargets = ref([])

const roleTitle = computed(() => currentRoleName.value || (currentRoleId.value != undefined ? `角色 ${currentRoleId.value}` : '角色'))

const modelCount = computed(() => flatNodes.value.filter(node => node.isModel).length)

const configuredCount = computed(() => flatNodes.value.filter(node => node.isModel && isConfigured(node)).length)

/** 当前可见的分类分组（受祖先折叠影响，无模块的分类不展示） */
const flatCategories = computed(() => {
  const rows = []
  appendVisibleCategories(categoryList.value, 0, rows)
  return rows
})

function appendVisibleCategories(list, depth, rows) {
  list.forEach(item => {
    if (subtreeModuleCount(item) === 0) {
      return
    }
    rows.push({ ...item, depth })
    if (isExpanded(item.catId)) {
      appendVisibleCategories(item.children, depth + 1, rows)
    }
  })
}

/** 至少启用一项权限即为已配置 */
function isConfigured(node) {
  return permFields.some(item => node[item.field] === 1)
}

/** 已启用权限的中文摘要 */
function configuredLabels(node) {
  return permFields.filter(item => node[item.field] === 1).map(item => item.label)
}

/** 打开面板 */
function open(roleId, roleName) {
  currentRoleId.value = roleId
  currentRoleName.value = roleName || ''
  permPanelVisible.value = false
  loadData()
  visible.value = true
}

/** 加载模块、分类和已有权限数据 */
function loadData() {
  loading.value = true

  Promise.all([
    listCategoryTree({ categoryType: 'module_type' }),
    listModelTable({ page: 1, size: 9999 }),
    listRoleModel(currentRoleId.value)
  ]).then(([resCat, resMod, resPerm]) => {
    const categories = resCat.data || []
    const models = (resMod.data && resMod.data.records) || []
    const perms = resPerm.data || []

    const allNodes = []

    // 1. 处理分类节点（目录）
    categories.forEach(c => {
      allNodes.push({
        id: `cat_${c.id}`, // 加前缀防止主键冲突
        originalId: c.id,
        parentId: c.parentId == 0 ? 0 : `cat_${c.parentId}`,
        isModel: false,
        name: c.label
      })
    })

    // 2. 处理模型节点（叶子）
    models.forEach(m => {
      const perm = perms.find(p => p.modelId === m.id)
      allNodes.push({
        id: `mod_${m.id}`,
        modelId: m.id, // 后续提交流程需要
        parentId: m.categoryId ? `cat_${m.categoryId}` : 0, // 挂载到对应分类下，为空则挂最顶层
        isModel: true,
        name: m.moduleName,
        tableName: m.tableName,
        tableComment: m.tableComment,
        canList: perm ? perm.canList : 0,
        canAdd: perm ? perm.canAdd : 0,
        canEdit: perm ? perm.canEdit : 0,
        canView: perm ? perm.canView : 0,
        canDelete: perm ? perm.canDelete : 0,
        canDownload: perm ? perm.canDownload : 0,
        canPreview: perm ? perm.canPreview : 0,
        canImport: perm ? perm.canImport : 0,
        canExport: perm ? perm.canExport : 0
      })
    })

    flatNodes.value = allNodes
    // 从响应式代理上取节点，保证权限勾选后卡片摘要即时刷新
    buildCategoryList(flatNodes.value)

    loading.value = false
  }).catch(() => {
    showToast('模块权限数据加载失败')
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
  expandedIds.value = collectCategoryIds(roots, [])
}

/** 收集全部分类标识，默认全部展开（与 PC 版默认展开一致） */
function collectCategoryIds(list, result) {
  list.forEach(item => {
    result.push(item.catId)
    collectCategoryIds(item.children, result)
  })
  return result
}

/** 收集分类自身及其子分类下的全部模块 */
function collectModules(category, result) {
  category.modules.forEach(module => result.push(module))
  category.children.forEach(child => collectModules(child, result))
  return result
}

/** 分类（含子分类）下的模块总数 */
function subtreeModuleCount(category) {
  return collectModules(category, []).length
}

/** 分类（含子分类）下已配置的模块数 */
function setCount(category) {
  return collectModules(category, []).filter(isConfigured).length
}

function isExpanded(catId) {
  return expandedIds.value.indexOf(catId) > -1
}

function toggleExpand(catId) {
  expandedIds.value = isExpanded(catId)
    ? expandedIds.value.filter(id => id !== catId)
    : [...expandedIds.value, catId]
}

/** 点击模块卡片 → 底部弹出该模块的权限配置面板 */
function openModulePanel(module) {
  permTargets.value = [module]
  permPanelTitle.value = module.name
  permPanelHint.value = '勾选该模块允许的权限项，保存后生效'
  permPanelChecked.value = enabledFields(module)
  permPanelVisible.value = true
}

/** 本分类批量设置：入口作用于该分类自身及子分类下的全部模块 */
function openBatchPanel(category) {
  const modules = collectModules(category, [])
  permTargets.value = modules
  permPanelTitle.value = `批量设置 · ${category.name}`
  permPanelHint.value = `将把下方勾选结果统一应用到该分类下的 ${modules.length} 个模块`
  permPanelChecked.value = permFields
    .filter(item => modules.every(module => module[item.field] === 1))
    .map(item => item.field)
  permPanelVisible.value = true
}

function enabledFields(node) {
  return permFields.filter(item => node[item.field] === 1).map(item => item.field)
}

function checkAllPerms() {
  permPanelChecked.value = permFields.map(item => item.field)
}

function clearPerms() {
  permPanelChecked.value = []
}

/** 权限面板确定：把勾选结果写回目标模块 */
function confirmPermPanel() {
  const checked = permPanelChecked.value
  permTargets.value.forEach(module => {
    permFields.forEach(item => {
      module[item.field] = checked.indexOf(item.field) > -1 ? 1 : 0
    })
  })
  permPanelVisible.value = false
}

function handlePermPanelClosed() {
  permTargets.value = []
  permPanelChecked.value = []
}

/** 关闭主面板 */
function closePanel() {
  permPanelVisible.value = false
  visible.value = false
}

/** 弹层关闭后清理数据 */
function handleClosed() {
  flatNodes.value = []
  categoryList.value = []
  expandedIds.value = []
  permPanelVisible.value = false
  permTargets.value = []
  permPanelChecked.value = []
  loading.value = false
  submitLoading.value = false
}

/** 顶部下滑手势关闭弹层 */
function createSwipeClose(close) {
  let startY = 0
  let offset = 0
  return {
    start(event) {
      const touch = event.touches && event.touches[0]
      if (!touch) {
        return
      }
      startY = touch.clientY
      offset = 0
    },
    move(event) {
      const touch = event.touches && event.touches[0]
      if (!touch) {
        return
      }
      offset = touch.clientY - startY
    },
    end() {
      if (offset > 60) {
        close()
      }
      offset = 0
    }
  }
}

const mainSwipe = createSwipeClose(closePanel)
const permSwipe = createSwipeClose(() => {
  permPanelVisible.value = false
})

/** 提交表单：只提交至少一项权限为 1 的模块，payload 结构与 PC 版一致 */
function submitForm() {
  submitLoading.value = true
  const modelNodes = flatNodes.value.filter(n => n.isModel)
  const payload = modelNodes.map(item => ({
    modelId: item.modelId,
    canList: item.canList,
    canAdd: item.canAdd,
    canEdit: item.canEdit,
    canView: item.canView,
    canDelete: item.canDelete,
    canDownload: item.canDownload,
    canPreview: item.canPreview,
    canImport: item.canImport,
    canExport: item.canExport
  })).filter(item =>
    item.canList === 1 || item.canAdd === 1 || item.canEdit === 1 || item.canView === 1 || item.canDelete === 1 ||
    item.canDownload === 1 || item.canPreview === 1 || item.canImport === 1 || item.canExport === 1
  ) // 只保存选中的设定

  saveRoleModel(currentRoleId.value, payload).then(() => {
    showSuccessToast('保存成功')
    submitLoading.value = false
    closePanel()
    emit('success')
  }).catch(() => {
    submitLoading.value = false
  })
}

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.perm-page {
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
  gap: 8px;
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
    flex-shrink: 0;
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
    min-width: 0;

    .category-indent {
      flex-shrink: 0;
    }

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
      min-height: 44px;
      padding: 0 14px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 12px;
      font-weight: 600;
    }
  }

  .module-empty {
    padding: 10px 14px 4px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;
  }

  .module-card {
    padding: 10px 14px;
    min-width: 0;
    border-top: 1px solid #F1F5F9;

    .module-main {
      display: flex;
      align-items: center;
      gap: 8px;
      min-height: 24px;
      min-width: 0;

      .module-name {
        flex: 1;
        min-width: 0;
        font-size: 15px;
        font-weight: 700;
        color: #0F172A;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .module-arrow {
        flex-shrink: 0;
        font-size: 14px;
        color: #CBD5E1;
      }
    }

    .module-tags {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 6px;
      margin-top: 6px;
      min-width: 0;

      .perm-tag {
        max-width: 100%;
      }

      .module-unset {
        font-size: 12px;
        color: #94A3B8;
      }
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

/* 权限配置弹层 */
.perm-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.perm-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;
  min-width: 0;

  .perm-hint {
    padding: 10px 12px;
    background: #EFF6FF;
    border-radius: 12px;
    font-size: 12px;
    color: #3B82F6;
    min-width: 0;
    word-break: break-all;
  }

  .perm-quick {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin: 10px 0;

    .quick-btn {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding: 0 16px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;
      font-weight: 600;

      &.plain {
        background: #F1F5F9;
        color: #64748B;
        font-weight: 400;
      }
    }

    .quick-count {
      flex: 1;
      min-width: 0;
      text-align: right;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .perm-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
    min-width: 0;

    .perm-item {
      display: flex;
      align-items: center;
      min-height: 44px;
      padding: 0 12px;
      background: #fff;
      border-radius: 12px;
      min-width: 0;

      :deep(.van-checkbox__label) {
        font-size: 14px;
        color: #0F172A;
        min-width: 0;
        word-break: break-all;
      }
    }
  }
}
</style>
