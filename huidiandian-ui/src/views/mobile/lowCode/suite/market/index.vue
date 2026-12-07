<template>
  <div class="market-page">
    <mobile-page-header title="套件市场" />

    <div class="page-body">
      <!-- 简介与入口收敛提示 -->
      <div class="intro-card">
        <h4 class="intro-title">套件应用市场</h4>
        <p class="intro-desc">支持物理 DDL 自动执行及元数据幂等导入，内置二次定制升级保护，可在此一键升级或分级卸载套件。</p>
        <p class="intro-tip">安装、重试安装与检测升级使用卡片内按钮；卸载套件收敛到底部操作条，点选已安装卡片后执行；硬卸载的 UNINSTALL 口令校验在卸载弹层内完成。</p>
      </div>

      <!-- 搜索 -->
      <div class="search-box">
        <van-search v-model="queryParams.suiteName" placeholder="搜索套件名称" shape="round" @search="handleQuery"
          @clear="handleQuery" />
        <van-field v-model="queryParams.suiteCode" placeholder="搜索套件唯一编码" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button round type="primary" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round plain class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="suite-list">
          <div v-for="item in suiteList" :key="item.id" class="suite-card"
            :class="{ selected: selectedId === item.id }" @click="toggleSelect(item)">
            <div class="card-head">
              <div class="suite-icon">
                <van-icon name="apps-o" size="20" />
              </div>
              <div class="head-text">
                <span class="suite-name">{{ item.suiteName }}</span>
                <span class="suite-code">{{ item.suiteCode }}</span>
              </div>
              <van-tag plain :type="getInstallStatusTag(item.installStatus)">
                {{ getInstallStatusText(item.installStatus) }}
              </van-tag>
            </div>

            <p class="card-desc">{{ item.description || '暂无详细描述信息。' }}</p>

            <div class="card-footer">
              <span class="meta-item"><van-icon name="bag-o" /> {{ item.ownerAppName || '主系统' }}</span>
              <span class="meta-item"><van-icon name="label-o" /> {{ item.currentVersion || '未安装' }}</span>
              <span class="pick-hint">
                <van-icon :name="selectedId === item.id ? 'checked' : 'circle'" /> 选择
              </span>
            </div>

            <div class="card-actions" @click.stop>
              <van-button round plain class="card-btn" @click="goDetail(item)">查看详情</van-button>
              <!-- 常显按钮：最多三个（未安装 / 已安装 / 安装失败各留一个主操作） -->
              <template v-if="!item.installStatus || item.installStatus === '0'">
                <van-button round type="primary" class="card-btn" :loading="!!installLoading[item.id]"
                  @click="handleInstall(item)">下载并安装</van-button>
              </template>
              <template v-else-if="item.installStatus === '2'">
                <van-button round type="primary" class="card-btn" :loading="!!installLoading[item.id]"
                  @click="handleUpgrade(item)">检测升级</van-button>
              </template>
              <template v-else-if="item.installStatus === '3'">
                <van-button round type="primary" class="card-btn" :loading="!!installLoading[item.id]"
                  @click="handleInstall(item)">重试安装</van-button>
              </template>
              <!-- 其余操作收进「更多操作」下拉，同一时刻只展开一个 -->
              <van-popover v-if="getMoreActions(item).length" :show="moreSuiteId === item.id"
                :actions="getMoreActions(item)" placement="top-end"
                @update:show="(v) => (moreSuiteId = v ? item.id : null)"
                @select="(action) => handleMoreSelect(action, item)">
                <template #reference>
                  <van-button round class="card-btn">
                    更多操作<van-icon name="arrow-down" size="12" />
                  </van-button>
                </template>
              </van-popover>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && suiteList.length === 0" description="套件市场暂无符合条件的上架产品" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && suiteList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条：卸载入口 -->
    <div class="action-bar">
      <div class="action-info">
        <span class="action-name">{{ selectedSuite ? selectedSuite.suiteName : '未选择套件' }}</span>
        <span class="action-tip">{{ actionTip }}</span>
      </div>
      <van-button round type="danger" class="uninstall-btn" :class="{ disabled: !canUninstall }"
        @click="handleUninstall">卸载套件</van-button>
    </div>

    <!-- 分级卸载套件 -->
    <van-popup v-model:show="uninstallVisible" position="bottom" round :style="popupStyle('uninstall', '76%')"
      @closed="handleUninstallClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'uninstall')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">分级卸载套件</h3>
          <span class="panel-action" @click="uninstallVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-cell title="套件名称" :value="uninstallSuiteName || '-'" />
            <van-cell title="当前版本" :value="(selectedSuite && selectedSuite.currentVersion) || '未安装'" />
          </van-cell-group>

          <div class="section-title">卸载模式</div>
          <van-radio-group v-model="uninstallMode" class="mode-group">
            <div class="mode-item" @click="uninstallMode = 'soft'">
              <van-radio name="soft" icon-size="18">软卸载</van-radio>
              <p class="mode-desc">隐藏菜单与路由，保留物理表及数据，防灾推荐。</p>
            </div>
            <div class="mode-item" @click="uninstallMode = 'hard'">
              <van-radio name="hard" icon-size="18">硬卸载</van-radio>
              <p class="mode-desc">彻底清除物理表及元数据，操作不可逆。</p>
            </div>
          </van-radio-group>

          <van-form v-if="uninstallMode === 'hard'" ref="uninstallFormRef" :scroll-to-error="false" class="hard-form">
            <van-cell-group :border="false">
              <van-field v-model="uninstallKeyword" label="确认口令" placeholder="请输入大写 UNINSTALL" required
                :rules="[{ pattern: /^UNINSTALL$/, message: '输入验证错误，请输入 UNINSTALL' }]" />
            </van-cell-group>
            <p class="hard-tip">物理硬卸载会彻底删除数据库里的物理表及所有业务数据，此操作不可逆。</p>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="uninstallVisible = false">取消</van-button>
          <van-button round block class="footer-btn" :type="uninstallMode === 'hard' ? 'danger' : 'primary'"
            :loading="uninstallSaving" @click="submitUninstall">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 安装失败详情 -->
    <van-popup v-model:show="errorVisible" position="bottom" round :style="popupStyle('error', '70%')"
      @closed="handleErrorClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'error')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">物理安装异常堆栈报告</h3>
          <span class="panel-action" @click="errorVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="error-suite">
            <span class="error-suite-name">{{ errorSuite.suiteName }}</span>
            <span class="error-suite-code">{{ errorSuite.suiteCode }}</span>
          </div>
          <pre class="error-stack">{{ errorSuite.errorMessage || '暂无异常信息' }}</pre>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="errorVisible = false">关闭</van-button>
          <van-button round block type="primary" class="footer-btn" @click="retryInstallFromError">重试安装</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listMarketSuite, listAllInstalls, preCheckSuite, installSuite,
  upgradeSuite, uninstallSuite, getSuiteVersions
} from '@/api/lowCode/suite'
import { getAppPath } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const router = useRouter()

const loading = ref(true)
const refreshing = ref(false)
const suiteList = ref([])
const total = ref(0)
const pageSize = 10
const installLoading = ref({})
const selectedId = ref(undefined)

// 卸载弹层
const uninstallVisible = ref(false)
const uninstallMode = ref('soft')
const uninstallKeyword = ref('')
const uninstallSaving = ref(false)
const uninstallSuiteName = ref('')
const uninstallFormRef = ref(null)

// 安装失败详情弹层
const errorVisible = ref(false)
const errorSuite = ref({})

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  suiteName: '',
  suiteCode: ''
})

const hasMore = computed(() => suiteList.value.length < total.value)
const selectedSuite = computed(() => suiteList.value.find(item => item.id === selectedId.value))
const canUninstall = computed(() => !!selectedSuite.value && selectedSuite.value.installStatus === '2')
const actionTip = computed(() => {
  if (!selectedSuite.value) return '点选卡片后可执行卸载'
  if (selectedSuite.value.installStatus !== '2') return '仅已安装的套件可卸载'
  return '软卸载与硬卸载口令校验在弹层内完成'
})

/** 查询套件市场列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listMarketSuite(queryParams).then(res => {
    const rows = res.rows || []
    // 不分页拉取所有安装关联记录，按 suiteId 匹配安装状态（与电脑版同一口径）
    listAllInstalls().then(instRes => {
      const instList = instRes.data || []
      const instMap = {}
      instList.forEach(item => {
        instMap[item.suiteId] = item
      })
      const merged = rows.map(item => {
        const inst = instMap[item.id]
        return {
          ...item,
          installStatus: inst ? inst.installStatus : '0',
          currentVersion: inst ? inst.currentVersion : '',
          errorMessage: inst ? inst.errorMessage : ''
        }
      })
      suiteList.value = reset ? merged : [...suiteList.value, ...merged]
      total.value = res.total || 0
      loading.value = false
      refreshing.value = false
    }).catch(() => {
      loading.value = false
      refreshing.value = false
    })
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  selectedId.value = undefined
  getList(true)
}

function resetQuery() {
  queryParams.suiteName = ''
  queryParams.suiteCode = ''
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  selectedId.value = undefined
  getList(true)
}

/** 安装状态文案与标签色 */
function getInstallStatusTag(status) {
  switch (status) {
    case '1': return 'warning'
    case '2': return 'success'
    case '3': return 'danger'
    default: return 'primary'
  }
}

function getInstallStatusText(status) {
  switch (status) {
    case '1': return '安装中'
    case '2': return '已安装'
    case '3': return '安装失败'
    default: return '未安装'
  }
}

/** 卡片点选：选中后由底部操作条执行卸载 */
function toggleSelect(item) {
  selectedId.value = selectedId.value === item.id ? undefined : item.id
}

/** 进入套件详情查看页 */
function goDetail(suite) {
  if (!suite || !suite.id) return
  router.push({
    path: getAppPath('/lowCode/suite/market/detail'),
    query: { suiteId: suite.id }
  })
}

/** 是否为自己研发并提交的套件 */
function isSelfSuite(suite) {
  const appId = sessionStorage.getItem('App-Id')
  return !!(appId && appId === suite.ownerSubApp)
}

/** 下载并安装（重试安装共用）：先确认，再自检，最后物理安装 */
function handleInstall(suite) {
  if (isSelfSuite(suite)) {
    showToast('不能安装自己研发并提交的套件')
    return
  }
  installLoading.value[suite.id] = true
  getSuiteVersions(suite.id).then(verRes => {
    installLoading.value[suite.id] = false
    const versionList = verRes.data || []
    if (versionList.length === 0) {
      showToast('该套件尚未发布任何有效版本，不可安装')
      return
    }
    const latestVersion = versionList[0].versionNum
    showConfirmDialog({
      title: '安装确认',
      message: `确认下载并安装套件「${suite.suiteName}」的版本 ${latestVersion} 吗？安装将执行物理 DDL 与元数据导入。`,
      confirmButtonText: '确认安装'
    }).then(() => {
      installLoading.value[suite.id] = true
      preCheckSuite({ suiteId: suite.id, versionNum: latestVersion })
        .then(() => installSuite({ suiteId: suite.id, versionNum: latestVersion }))
        .then(() => {
          showSuccessToast(`套件「${suite.suiteName}」安装成功`)
        })
        .catch(() => { })
        .finally(() => {
          installLoading.value[suite.id] = false
          getList(true)
        })
    }).catch(() => { })
  }).catch(() => {
    installLoading.value[suite.id] = false
  })
}

/** 检测并升级套件 */
function handleUpgrade(suite) {
  if (isSelfSuite(suite)) {
    showToast('不能升级自己研发并提交的套件')
    return
  }
  installLoading.value[suite.id] = true
  getSuiteVersions(suite.id).then(verRes => {
    installLoading.value[suite.id] = false
    const versionList = verRes.data || []
    if (versionList.length === 0) return
    const latestVersion = versionList[0].versionNum
    if (latestVersion === suite.currentVersion) {
      showToast('当前已是最新版本，无需升级')
      return
    }
    showConfirmDialog({
      title: '升级提示',
      message: `检测到有新版本「${latestVersion}」，确认进行增量升级吗？升级将跳过您已二次定制的低代码页面。`,
      confirmButtonText: '确认升级'
    }).then(() => {
      installLoading.value[suite.id] = true
      upgradeSuite({ suiteId: suite.id, versionNum: latestVersion })
        .then(() => {
          showSuccessToast(`套件「${suite.suiteName}」已升级至新版 ${latestVersion}`)
        })
        .catch(() => { })
        .finally(() => {
          installLoading.value[suite.id] = false
          getList(true)
        })
    }).catch(() => { })
  }).catch(() => {
    installLoading.value[suite.id] = false
  })
}

/**
 * 当前展开「更多操作」下拉的套件 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreSuiteId = ref(null)

/**
 * 「更多操作」下拉项：按安装状态动态生成，等价保留原按钮的状态分支
 * 本页卡片按钮在电脑版与手机版均未配置权限码，故不做权限过滤，不新建权限点。
 */
function getMoreActions(item) {
  const actions = []
  if (item.installStatus === '1') {
    // 物理执行中为不可点状态提示，等价保留原 disabled 分支
    actions.push({ text: '正在物理执行中', key: 'installing', disabled: true })
  }
  if (item.installStatus === '3') {
    actions.push({ text: '失败详情', key: 'errorStack', color: '#EF4444' })
  }
  return actions
}

/** 「更多操作」选中处理：分发到原有处理函数 */
function handleMoreSelect(action, item) {
  moreSuiteId.value = null
  const handlers = {
    errorStack: showErrorStack
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(item)
  }
}

/** 打开分级卸载弹层（入口收敛在底部操作条） */
function handleUninstall() {
  if (!selectedSuite.value) {
    showToast('请先点选要卸载的套件卡片')
    return
  }
  if (selectedSuite.value.installStatus !== '2') {
    showToast('仅已安装的套件可执行卸载')
    return
  }
  uninstallSuiteName.value = selectedSuite.value.suiteName
  uninstallMode.value = 'soft'
  uninstallKeyword.value = ''
  uninstallVisible.value = true
}

/** 提交卸载：软卸载直接执行，硬卸载需通过 UNINSTALL 口令校验 */
function submitUninstall() {
  if (uninstallMode.value === 'hard') {
    uninstallFormRef.value.validate().then(() => {
      doUninstall(true)
    }).catch(() => {
      showToast('请输入 UNINSTALL 确认口令')
    })
    return
  }
  doUninstall(false)
}

function doUninstall(isHard) {
  if (!selectedSuite.value) {
    uninstallVisible.value = false
    return
  }
  uninstallSaving.value = true
  uninstallSuite({ suiteId: selectedSuite.value.id, isHard })
    .then(() => {
      showSuccessToast(isHard ? '套件已彻底硬卸载，物理表已销毁' : '套件软卸载成功，数据与表已隐藏并被妥善保留')
      uninstallVisible.value = false
    })
    .catch(() => { })
    .finally(() => {
      uninstallSaving.value = false
    })
}

/** 卸载弹层关闭后复位并刷新背后数据 */
function handleUninstallClosed() {
  uninstallMode.value = 'soft'
  uninstallKeyword.value = ''
  uninstallSaving.value = false
  selectedId.value = undefined
  getList(true)
}

/** 打开安装失败详情弹层 */
function showErrorStack(suite) {
  errorSuite.value = suite
  errorVisible.value = true
}

/** 详情弹层内重试安装 */
function retryInstallFromError() {
  const suite = errorSuite.value
  errorVisible.value = false
  handleInstall(suite)
}

/** 失败详情弹层关闭后刷新背后数据 */
function handleErrorClosed() {
  getList(true)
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
  if (target === 'uninstall') {
    uninstallVisible.value = false
  } else if (target === 'error') {
    errorVisible.value = false
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.market-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 顶部简介 */
.intro-card {
  background: linear-gradient(135deg, #10B981 0%, #1F70E6 100%);
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 12px;
  color: #fff;

  .intro-title {
    margin: 0 0 6px;
    font-size: 17px;
    font-weight: 700;
  }

  .intro-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.6;
    opacity: 0.92;
  }

  .intro-tip {
    margin: 8px 0 0;
    padding-top: 8px;
    border-top: 1px solid rgba(255, 255, 255, 0.3);
    font-size: 12px;
    line-height: 1.6;
    opacity: 0.92;
  }
}

/* 搜索 */
.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 4px 12px 12px;
  margin-bottom: 10px;
  min-width: 0;

  :deep(.van-search) {
    padding: 6px 0;
    background: transparent;
  }

  .search-field {
    padding: 10px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: 10px;
    min-width: 0;

    .search-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      margin: 0;
      font-size: 15px;
    }
  }
}

.suite-list {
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

.suite-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;
  min-width: 0;

  &.selected {
    border-color: #3B82F6;
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;

    .suite-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 38px;
      height: 38px;
      border-radius: 12px;
      background: #ECFDF5;
      color: #10B981;
      flex-shrink: 0;
    }

    .head-text {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;

      .suite-name {
        font-size: 15px;
        font-weight: 700;
        color: #0F172A;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }

      .suite-code {
        font-size: 12px;
        color: #94A3B8;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
    }
  }

  .card-desc {
    margin: 10px 0 0;
    font-size: 13px;
    line-height: 1.6;
    color: #64748B;
    word-break: break-all;
  }

  .card-footer {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px 12px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .pick-hint {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      margin-left: auto;
      min-height: 24px;
      color: #3B82F6;
      flex-shrink: 0;
    }
  }

  .card-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
    flex-wrap: nowrap;
    gap: 6px;
    margin-top: 8px;

    .card-btn {
      min-height: 36px;
      padding: 0 8px;
      font-size: 12px;
      flex-shrink: 0;
    }
  }
}

.load-more {
  display: flex;
  align-items: center;
  justify-content: center;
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

  .action-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;

    .action-name {
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .action-tip {
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
  }

  .uninstall-btn {
    min-height: 44px;
    padding: 0 18px;
    font-size: 14px;
    flex-shrink: 0;

    &.disabled {
      opacity: 0.45;
    }
  }
}

/* 弹层通用 */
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
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  .panel-title {
    margin: 0;
    font-size: 16px;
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

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0 16px;
  min-width: 0;

  .section-title {
    padding: 12px 16px 6px;
    font-size: 13px;
    font-weight: 600;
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
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 卸载弹层 */
.mode-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 0 12px;

  .mode-item {
    background: #fff;
    border-radius: 12px;
    padding: 12px 14px;

    :deep(.van-radio__label) {
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
    }

    .mode-desc {
      margin: 4px 0 0;
      font-size: 12px;
      line-height: 1.6;
      color: #94A3B8;
    }
  }
}

.hard-form {
  margin-top: 12px;

  :deep(.van-field__label) {
    width: 76px;
  }

  .hard-tip {
    margin: 8px 16px 0;
    font-size: 12px;
    line-height: 1.6;
    color: #EF4444;
  }
}

/* 失败详情弹层 */
.error-suite {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 16px 10px;

  .error-suite-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .error-suite-code {
    font-size: 12px;
    color: #94A3B8;
    flex-shrink: 0;
  }
}

.error-stack {
  margin: 0 12px;
  padding: 12px;
  max-height: 100%;
  background: #FFF7F7;
  border: 1px solid #FECACA;
  border-radius: 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #B91C1C;
  white-space: pre-wrap;
  word-break: break-all;
  overflow-x: hidden;
}
</style>
