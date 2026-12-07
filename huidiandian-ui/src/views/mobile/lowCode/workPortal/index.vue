<template>
  <div class="work-portal-page">
    <mobile-page-header title="通用工作门户">
      <template #right>
        <div class="header-actions">
          <span class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.portalName" placeholder="搜索工作门户名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="portal-list">
          <div v-for="portal in portalList" :key="portal.id" class="portal-card" @click="openActionSheet(portal)">
            <div class="card-head">
              <span class="portal-name">{{ portal.portalName }}</span>
              <van-tag :type="portal.publishStatus === '1' ? 'success' : 'info'">
                {{ portal.publishStatus === '1' ? '已生成' : '未生成' }}
              </van-tag>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="apps-o" /> {{ portal.categoryName || '未归属子系统' }}</span>
              <span class="meta-item"><van-icon name="cluster-o" /> {{ portal.mainModelName || '未配置主模块' }}</span>
            </div>
            <div class="card-foot">
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(portal.createTime) }}</span>
              <span class="card-hint"><van-icon name="ellipsis" /> 操作</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && portalList.length === 0" description="暂无工作门户配置" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && portalList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 列表操作面板 -->
    <van-popup v-model:show="actionVisible" position="bottom" round :style="popupStyle('action', 'auto')"
      @closed="handleActionClosed">
      <div class="action-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'action')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ currentPortal.portalName || '门户操作' }}</h3>
          <span class="panel-action" @click="actionVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="action-body">
          <van-cell title="所属子系统" :value="currentPortal.categoryName || '未归属子系统'" />
          <van-cell title="主模块" :value="currentPortal.mainModelName || '未配置主模块'" />
          <van-cell title="发布状态" :value="currentPortal.publishStatus === '1' ? '已生成' : '未生成'" />
          <van-cell title="创建时间" :value="formatTime(currentPortal.createTime) || '暂无'" />
        </div>
        <div class="panel-footer action-footer">
          <van-button v-hasPermi="['lowcode:workPortal:edit']" size="small" round class="op-btn"
            @click="handleConfig(currentPortal)">配置</van-button>
          <van-button size="small" round class="op-btn" @click="handlePreview(currentPortal)">预览门户</van-button>
          <van-button v-hasPermi="['lowcode:workPortal:remove']" size="small" round class="op-btn danger"
            @click="handleDelete(currentPortal)">删除配置</van-button>
          <van-popover v-if="getMoreActions().length" :show="morePortalId === currentPortal.id"
            :actions="getMoreActions()" placement="top-end"
            @update:show="(v) => (morePortalId = v ? currentPortal.id : null)" @select="handleMoreSelect">
            <template #reference>
              <van-button size="small" round class="op-btn">
                更多操作<van-icon name="arrow-down" size="12" />
              </van-button>
            </template>
          </van-popover>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改门户配置 -->
    <van-popup v-model:show="open" position="bottom" round :style="popupStyle('form', '90%')" @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="cancel">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false" class="portal-form">
            <div class="section-title">基础信息</div>
            <van-cell-group :border="false">
              <van-field v-model="form.portalName" label="门户名称" placeholder="请输入工作门户名称" maxlength="100" required
                :rules="[{ required: true, message: '工作门户名称不能为空' }]" />
              <van-field :model-value="form.mainModelName" label="主模块" placeholder="点击选择主模块" readonly is-link required
                :rules="[{ required: true, message: '请选择主模块' }]" @click="openModelDialog" />
              <van-field v-model="form.remark" label="备注说明" type="textarea" rows="3" maxlength="500"
                placeholder="请输入备注" />
            </van-cell-group>

            <div class="section-title">
              业务阶段配置
              <span class="section-count">{{ stageCount }} 个阶段</span>
            </div>
            <van-collapse v-if="form.bizStages && form.bizStages.length" v-model="activeStageNames" class="stage-collapse">
              <van-collapse-item v-for="(stage, idx) in form.bizStages" :key="stage._stageKey"
                :name="String(stage._stageKey)">
                <template #title>
                  <span class="stage-title">{{ stageLabel(stage, idx) }}</span>
                </template>
                <div class="stage-body">
                  <div class="stage-row">
                    <span class="stage-label">排序序号</span>
                    <span class="stage-value">{{ stage.orderNum == null ? '未设置' : stage.orderNum }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">主模块分页</span>
                    <span class="stage-value">{{ yesNoText(stage.showMainPagination) }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">主模块查询区域</span>
                    <span class="stage-value">{{ yesNoText(stage.showMainQuery) }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">主模块数据</span>
                    <span class="stage-value">{{ cardColumnsText(stage.mainCardColumns) }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">子模块</span>
                    <span class="stage-value">{{ idCountText(stage.subModelIds) }}，子模块链接：{{
                      subLinkTypeText(stage.subLinkType) }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">关联模块</span>
                    <span class="stage-value">{{ idCountText(stage.otherModelIds) }}</span>
                  </div>
                  <div class="stage-row">
                    <span class="stage-label">工作台</span>
                    <span class="stage-value">{{ stage.workbenchPageId ? '已指定工作台页面' : '未指定' }}</span>
                  </div>
                  <div class="stage-row column">
                    <span class="stage-label">数据查询条件</span>
                    <span class="stage-value condition">{{ stage.mainQueryCondition || '未设置' }}</span>
                  </div>
                  <div class="stage-row column">
                    <span class="stage-label">备注说明</span>
                    <span class="stage-value condition">{{ stage.remark || '未填写' }}</span>
                  </div>
                  <div class="stage-actions">
                    <van-button size="small" round plain type="danger" class="stage-btn"
                      @click="removeBizStage(idx)">删除该阶段</van-button>
                  </div>
                </div>
              </van-collapse-item>
            </van-collapse>
            <div v-else class="stage-empty">暂未配置业务阶段，可直接在电脑端新增阶段后重新生成页面</div>

            <div class="tip-card">
              <div class="tip-title">
                <van-icon name="info-o" /> 以下配置请前往电脑端完成
              </div>
              <p class="tip-line">以下配置项仅支持在电脑端修改：业务阶段的增删改、主模块查询条件、子模块与关联模块多选、工作台页面绑定、主模块数据一行一个 / 一行两个。</p>
              <p class="tip-line">替代路径：电脑端「低代码 - 通用工作门户」，在门户列表点击「配置」打开配置窗口完成上述设置并保存。</p>
              <p class="tip-line">手机端已保留修改门户名称与备注、选择主模块、删除已有阶段、生成页面、预览门户与代码编写等能力。</p>
            </div>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="cancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择主模块 -->
    <van-popup v-model:show="modelDialogOpen" position="bottom" round :style="popupStyle('model', '85%')"
      @closed="handleModelDialogClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'model')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择主模块</h3>
          <span class="panel-action" @click="modelDialogOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <van-search v-model="modelKeyword" placeholder="搜索模块名称或表名称" shape="round" />
          <van-loading v-if="modelLoading" class="list-loading" size="20px">加载中...</van-loading>
          <div v-else class="model-list">
            <div v-for="item in filteredModelList" :key="modelIdKey(item.id)" class="model-card"
              :class="{ active: isSameModelId(item.id, selectedModelId) }" @click="handleModelSelect(item)">
              <div class="model-head">
                <span class="model-name">{{ item.moduleName }}</span>
                <van-icon v-if="isSameModelId(item.id, selectedModelId)" name="success" class="model-check" />
              </div>
              <div class="model-meta">{{ item.tableName || '-' }}</div>
              <div class="model-desc">{{ item.tableComment || '暂无描述' }}</div>
            </div>
            <van-empty v-if="filteredModelList.length === 0" description="暂无可选业务模块" />
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="modelDialogOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmModelSelect">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listWorkPortal, getWorkPortal, addWorkPortal, updateWorkPortal,
  delWorkPortal, generateWorkPortalPage, getPortalConfigJson, listPortalModels
} from '@/api/lowCode/workPortal'
import { getPageSource } from '@/api/lowCode/dynamicPage'
import { buildWorkPortalSfcTemplate } from '@/utils/sfcGenerator'
import { getAppPath } from '@/utils/huidiandian'
import { idKey } from '@/utils/aiAutoConfig'
import { checkPermi } from '@/utils/permission'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const portalList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const total = ref(0)
const title = ref('')
const open = ref(false)
const formRef = ref(null)
const activeStageNames = ref([])
let stageKeySeed = 0

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  portalName: undefined
})

const form = ref({})

// 列表操作面板
const actionVisible = ref(false)
const currentPortal = ref({})

/**
 * 当前展开「更多操作」下拉的门户 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const morePortalId = ref(null)

// 主模块选择
const modelDialogOpen = ref(false)
const modelLoading = ref(false)
const modelList = ref([])
const modelKeyword = ref('')
const selectedModelId = ref(undefined)
const selectedModelName = ref('')

const hasMore = computed(() => portalList.value.length < total.value)
const stageCount = computed(() => (form.value.bizStages || []).length)

const filteredModelList = computed(() => {
  const keyword = (modelKeyword.value || '').trim().toLowerCase()
  if (!keyword) return modelList.value
  return modelList.value.filter(item =>
    (item.moduleName || '').toLowerCase().includes(keyword) ||
    (item.tableName || '').toLowerCase().includes(keyword)
  )
})

function modelIdKey(id) {
  return id === null || id === undefined || id === '' ? '' : String(id)
}

function isSameModelId(a, b) {
  return modelIdKey(a) === modelIdKey(b)
}

/** 查询门户配置列表 */
function getList() {
  loading.value = true
  listWorkPortal(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    portalList.value = queryParams.pageNum === 1 ? rows : [...portalList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.pageNum = 1
  getList()
}

function formatTime(time) {
  return time ? String(time).substring(0, 16) : ''
}

function stageLabel(stage, idx) {
  return (stage.stageName || '').trim() || `阶段 ${idx + 1}`
}

function yesNoText(value) {
  return value === '0' ? '不显示' : '显示'
}

function cardColumnsText(value) {
  return value === '1' ? '一行一个' : '一行两个'
}

function subLinkTypeText(value) {
  return value === '1' ? '子模块数据' : '主模块数据（激活子模块页签）'
}

/** 后端以 JSON 字符串保存的 ID 集合，仅统计条数用于展示 */
function idCountText(rawIds) {
  if (!rawIds) return '未选择'
  try {
    const quoted = String(rawIds).replace(/([{,\[\s])(-?\d{15,})(?=\s*[,\]}])/g, '$1"$2"')
    const arr = JSON.parse(quoted)
    return Array.isArray(arr) && arr.length ? `已选择 ${arr.length} 个` : '未选择'
  } catch (e) {
    return '未选择'
  }
}

/** 打开列表操作面板 */
function openActionSheet(portal) {
  currentPortal.value = portal
  actionVisible.value = true
}

/** 操作面板关闭后刷新背后数据，遮罩 / 关闭按钮 / 手势 / 面板内操作四条路径共用 */
function handleActionClosed() {
  morePortalId.value = null
  getList()
}

/** 「更多操作」下拉项：按权限码与门户状态动态生成，权限码与电脑版逐字一致 */
function getMoreActions() {
  const actions = []
  if (checkPermi(['lowcode:workPortal:generate'])) {
    actions.push({
      text: currentPortal.value.publishStatus === '1' ? '重新生成页面' : '生成页面',
      key: 'generate'
    })
  }
  if (checkPermi(['lowcode:workPortal:edit'])) {
    actions.push({ text: '代码编写', key: 'goWrite' })
  }
  return actions
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action) {
  morePortalId.value = null
  const handlers = {
    generate: handleGenerate,
    goWrite: handleGoWrite
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(currentPortal.value)
  }
}

function resetFormData() {
  activeStageNames.value = []
  form.value = {
    id: undefined,
    portalName: undefined,
    mainModelId: undefined,
    mainModelName: undefined,
    remark: undefined,
    bizStages: []
  }
}

function handleAdd() {
  resetFormData()
  title.value = '新增通用工作门户配置'
  open.value = true
}

function handleConfig(portal) {
  actionVisible.value = false
  resetFormData()
  const id = portal.id
  getWorkPortal(id).then(res => {
    const data = res.data || {}
    form.value = {
      ...data,
      bizStages: (data.bizStages || []).map(stage => ({
        ...stage,
        _stageKey: ++stageKeySeed
      }))
    }
    title.value = '修改通用工作门户配置'
    open.value = true
  }).catch(() => {
    showToast('门户配置加载失败')
  })
}

function cancel() {
  open.value = false
}

/** 表单弹层关闭后刷新背后数据 */
function onFormClosed() {
  resetFormData()
  getList()
}

/** 打开主模块选择弹层 */
function openModelDialog() {
  selectedModelId.value = form.value.mainModelId
  selectedModelName.value = form.value.mainModelName || ''
  modelKeyword.value = ''
  modelDialogOpen.value = true
  loadModelList()
}

function loadModelList() {
  modelLoading.value = true
  listPortalModels().then(res => {
    modelList.value = res.data || []
    modelLoading.value = false
  }).catch(() => {
    modelList.value = []
    modelLoading.value = false
  })
}

function handleModelSelect(item) {
  selectedModelId.value = item.id
  selectedModelName.value = item.moduleName
}

function confirmModelSelect() {
  if (!selectedModelId.value) {
    showToast('请选择主模块')
    return
  }
  form.value.mainModelId = selectedModelId.value
  form.value.mainModelName = selectedModelName.value
  modelDialogOpen.value = false
}

/** 主模块弹层关闭后清空搜索词 */
function handleModelDialogClosed() {
  modelKeyword.value = ''
}

/** 删除业务阶段（保存后生效） */
function removeBizStage(index) {
  const stages = form.value.bizStages || []
  const stage = stages[index]
  if (!stage) return
  showConfirmDialog({
    title: '删除阶段',
    message: `确定删除阶段「${stageLabel(stage, index)}」吗？需点击确定保存后生效。`
  }).then(() => {
    stages.splice(index, 1)
    activeStageNames.value = activeStageNames.value.filter(name => name !== String(stage._stageKey))
    showToast('已移除，保存后生效')
  }).catch(() => {})
}

/** 组装提交数据：沿用电脑版字段口径 */
function buildSubmitData() {
  const payload = { ...form.value }
  payload.bizStages = (payload.bizStages || []).map(stage => {
    const { _stageKey, ...rest } = stage
    return rest
  })
  return payload
}

/** 提交表单 */
function submitForm() {
  formRef.value.validate().then(() => {
    saving.value = true
    const payload = buildSubmitData()
    const req = payload.id ? updateWorkPortal(payload) : addWorkPortal(payload)
    req.then(() => {
      showSuccessToast(payload.id ? '修改成功' : '新增成功')
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 生成页面（列表操作面板调用） */
function handleGenerate(row) {
  if (!row || !row.id) {
    showToast('请选择要生成的门户配置')
    return
  }
  showConfirmDialog({
    title: '生成页面',
    message: '将根据当前配置生成工作门户页面、数据服务并自动编译发布，是否继续？'
  }).then(() => {
    return getPortalConfigJson(row.id)
  }).then(res => {
    const configJson = res.data
    if (!configJson || !configJson.bizStages || !configJson.bizStages.length) {
      showToast('请先配置业务阶段后再生成页面')
      return Promise.reject(new Error('未配置业务阶段'))
    }
    const servicePrefix = configJson.servicePrefix || ('api_wp_' + row.id)
    const vueSource = buildWorkPortalSfcTemplate(configJson, servicePrefix)
    return generateWorkPortalPage(row.id, vueSource)
  }).then(() => {
    showSuccessToast('页面生成并发布成功')
    actionVisible.value = false
  }).catch(() => {})
}

/** 预览门户 */
function handlePreview(row) {
  if (!row || !row.pageId || row.publishStatus !== '1') {
    showToast('请先生成工作门户页面后再预览')
    return
  }
  getPageSource(row.pageId, true).then(res => {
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
    window.open(window.location.origin + routePath, '_blank')
  }).catch(() => {
    showToast('预览失败，请稍后重试')
  })
}

/** 代码编写：复用电脑版编辑入口 */
function handleGoWrite(row) {
  if (!row || !row.pageId) {
    showToast('请先生成工作门户页面后再进行代码编写')
    return
  }
  window.open(window.location.origin + getAppPath(`/ai/write/${row.pageId}`), '_blank')
}

/** 删除门户配置 */
function handleDelete(row) {
  if (!row || !row.id) {
    showToast('请选择要删除的门户配置')
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: `是否确认删除门户配置「${row.portalName}」？`
  }).then(() => {
    return delWorkPortal(idKey(row.id))
  }).then(() => {
    showSuccessToast('删除成功')
    actionVisible.value = false
  }).catch(() => {})
}

/** 手势下拉关闭：拖动距离记录 */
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
    modelDialogOpen.value = false
  } else if (target === 'action') {
    actionVisible.value = false
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.work-portal-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.header-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
}

.page-body {
  padding: 12px;
}

.portal-list {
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

.portal-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .portal-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
  }

  .card-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 6px 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .card-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .card-hint {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      min-height: 24px;
      color: #3B82F6;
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

/* 弹层通用 */
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  .panel-title {
    margin: 0;
    min-width: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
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

/* 列表操作面板 */
.action-panel {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
  background: #F8FAFC;
}

.action-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: 12px;
}

/* 按钮区规范：固定一行（最多三个常显 + 「更多操作」下拉），320px 窄屏不横向滚动 */
.panel-footer.action-footer {
  flex-direction: row;
  flex-wrap: nowrap;
  align-items: center;
  gap: 6px;

  .op-btn {
    flex: none;
    min-height: 36px;
    padding: 0 8px;
    font-size: 12px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;

    &.danger {
      color: #EF4444;
      border-color: #FECACA;
      background: #FEF2F2;
    }
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-body {
  flex: 1;
  overflow-x: hidden;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: 12px;

  :deep(.van-field__label) {
    width: 84px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.portal-form {
  min-width: 0;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 14px 16px 8px;
  font-size: 13px;
  font-weight: 600;
  color: #64748B;

  .section-count {
    font-size: 12px;
    font-weight: 400;
    color: #94A3B8;
  }
}

.stage-collapse {
  margin: 0 12px;
  border-radius: 12px;
  overflow: hidden;

  :deep(.van-collapse-item__content) {
    padding: 12px;
    background: #fff;
  }

  .stage-title {
    font-size: 14px;
    font-weight: 600;
    color: #0F172A;
  }

  .stage-body {
    min-width: 0;
  }

  .stage-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 4px 0;
    font-size: 13px;

    &.column {
      flex-direction: column;
      gap: 4px;
    }

    .stage-label {
      flex-shrink: 0;
      width: 92px;
      color: #94A3B8;
      font-size: 12px;
      line-height: 20px;
    }

    .stage-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      line-height: 20px;
      word-break: break-all;

      &.condition {
        width: 100%;
        padding: 6px 8px;
        background: #F8FAFC;
        border-radius: 8px;
        font-family: inherit;
        white-space: pre-wrap;
      }
    }
  }

  .stage-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 8px;

    .stage-btn {
      min-height: 36px;
      padding: 0 14px;
    }
  }
}

.stage-empty {
  margin: 0 12px;
  padding: 14px 16px;
  background: #fff;
  border-radius: 12px;
  font-size: 13px;
  color: #94A3B8;
  line-height: 20px;
}

.tip-card {
  margin: 12px;
  padding: 12px 14px;
  background: #EFF6FF;
  border-radius: 12px;

  .tip-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: #3B82F6;
  }

  .tip-line {
    margin: 6px 0 0;
    font-size: 12px;
    line-height: 1.7;
    color: #475569;
    word-break: break-all;
  }
}

/* 主模块选择 */
.model-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 0 12px;
  min-width: 0;
}

.model-card {
  background: #fff;
  border-radius: 12px;
  border: 1px solid transparent;
  padding: 12px 14px;

  &.active {
    border-color: #3B82F6;
    background: #EFF6FF;
  }

  .model-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .model-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .model-check {
      color: #3B82F6;
      font-size: 16px;
    }
  }

  .model-meta {
    margin-top: 6px;
    font-size: 12px;
    color: #3B82F6;
    word-break: break-all;
  }

  .model-desc {
    margin-top: 4px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}
</style>
