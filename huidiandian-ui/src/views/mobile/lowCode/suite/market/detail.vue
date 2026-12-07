<template>
  <div class="market-detail-page">
    <mobile-page-header title="套件详情" />

    <div class="page-body" v-if="!loading">
      <div class="hero-card">
        <div class="hero-top">
          <div class="suite-icon"><van-icon name="apps-o" size="22" /></div>
          <div class="hero-text">
            <div class="suite-name">{{ suite.suiteName || '-' }}</div>
            <div class="suite-code">{{ suite.suiteCode || '-' }}</div>
          </div>
          <van-tag plain :type="getInstallStatusTag(installStatus)">
            {{ getInstallStatusText(installStatus) }}
          </van-tag>
        </div>
        <p class="hero-desc">{{ suite.description || '暂无详细描述信息。' }}</p>
      </div>

      <div class="section-card">
        <div class="section-title">安装与版本</div>
        <van-cell title="研发源头" :value="suite.ownerAppName || '主系统'" />
        <van-cell title="最新版本" :value="latestVersion || '-'" />
        <van-cell title="已装版本" :value="currentVersion || '未安装'" />
        <van-cell title="安装时间" :value="installTimeText || '-'" />
        <van-cell title="依赖套件" :value="dependencies.length ? dependencies.join('、') : '无'" />
        <van-cell title="更新说明" :label="releaseNote || '-'" />
      </div>

      <div class="section-card">
        <div class="section-title">内容概览</div>
        <div class="stat-grid">
          <div class="stat-item">
            <div class="stat-num">{{ suiteMetadata.modelCount ?? models.length }}</div>
            <div class="stat-label">业务模块</div>
          </div>
          <div class="stat-item">
            <div class="stat-num">{{ suiteMetadata.pageCount ?? 0 }}</div>
            <div class="stat-label">关联页面</div>
          </div>
          <div class="stat-item">
            <div class="stat-num">{{ suiteMetadata.dataServiceCount ?? 0 }}</div>
            <div class="stat-label">数据服务</div>
          </div>
          <div class="stat-item">
            <div class="stat-num">{{ totalFieldCount }}</div>
            <div class="stat-label">字段总数</div>
          </div>
        </div>
      </div>

      <div class="section-card">
        <div class="section-title">模块字段信息</div>
        <van-empty v-if="!models.length" description="暂无模块字段信息" />
        <van-collapse v-else v-model="activeModels">
          <van-collapse-item
            v-for="model in models"
            :key="model.id || model.tableName"
            :name="String(model.id || model.tableName)"
            :title="model.moduleName || model.tableComment || model.tableName"
            :label="`${model.tableName} · ${(model.columns || []).length} 个字段`"
          >
            <div v-for="col in (model.columns || [])" :key="col.columnName" class="field-item">
              <div class="field-name">
                <span>{{ col.columnComment || col.columnName }}</span>
                <van-tag v-if="isYes(col.isRequired)" type="danger" plain size="medium">必填</van-tag>
              </div>
              <div class="field-meta">
                {{ col.columnName }} · {{ col.columnType || '-' }} · {{ col.componentType || '-' }}
              </div>
            </div>
            <van-empty v-if="!(model.columns || []).length" description="该模块暂无字段" image-size="60" />
          </van-collapse-item>
        </van-collapse>
      </div>
    </div>

    <div v-else class="loading-wrap">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div class="action-bar">
      <template v-if="!installStatus || installStatus === '0'">
        <van-button round block type="primary" :loading="actionLoading" @click="handleInstall">下载并安装</van-button>
      </template>
      <template v-else-if="installStatus === '2'">
        <van-button round class="half-btn" type="primary" :loading="actionLoading" @click="handleUpgrade">检测升级</van-button>
        <van-button round class="half-btn" type="danger" plain @click="openUninstall">卸载套件</van-button>
      </template>
      <template v-else-if="installStatus === '3'">
        <van-button round class="half-btn" type="danger" plain @click="showError">失败详情</van-button>
        <van-button round class="half-btn" type="primary" :loading="actionLoading" @click="handleInstall">重试安装</van-button>
      </template>
      <template v-else>
        <van-button round block type="default" disabled>正在物理执行中</van-button>
      </template>
    </div>

    <van-dialog v-model:show="errorVisible" title="安装失败详情" confirm-button-text="关闭">
      <div class="error-box">{{ errorMessage || '无错误详情' }}</div>
    </van-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import {
  getMarketSuiteDetail,
  getSuiteVersions,
  preCheckSuite,
  installSuite,
  upgradeSuite,
  uninstallSuite
} from '@/api/lowCode/suite'
import { parseTime } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const route = useRoute()

const loading = ref(true)
const actionLoading = ref(false)
const suite = ref({})
const installStatus = ref('0')
const currentVersion = ref('')
const errorMessage = ref('')
const installTimeRaw = ref(null)
const latestVersion = ref('')
const releaseNote = ref('')
const dependencies = ref([])
const suiteMetadata = ref({})
const models = ref([])
const activeModels = ref([])
const errorVisible = ref(false)

const installTimeText = computed(() => parseTime(installTimeRaw.value) || '')
const totalFieldCount = computed(() =>
  models.value.reduce((sum, m) => sum + ((m.columns && m.columns.length) || 0), 0)
)

const isYes = (val) => val === 1 || val === '1' || val === true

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

async function loadDetail() {
  const suiteId = route.query.suiteId
  if (!suiteId) {
    showToast('缺少套件 ID')
    return
  }
  loading.value = true
  try {
    const res = await getMarketSuiteDetail(suiteId)
    const data = res.data || {}
    suite.value = data.suite || {}
    installStatus.value = data.installStatus || '0'
    currentVersion.value = data.currentVersion || ''
    errorMessage.value = data.errorMessage || ''
    installTimeRaw.value = data.installTime
    latestVersion.value = data.latestVersion || ''
    releaseNote.value = data.releaseNote || ''
    dependencies.value = data.dependencies || []
    suiteMetadata.value = data.suiteMetadata || {}
    models.value = data.models || []
    activeModels.value = models.value.slice(0, 1).map((m) => String(m.id || m.tableName))
  } finally {
    loading.value = false
  }
}

function isSelfSuite() {
  const appId = sessionStorage.getItem('App-Id')
  return !!(appId && appId === suite.value.ownerSubApp)
}

function handleInstall() {
  if (isSelfSuite()) {
    showToast('不能安装自己研发并提交的套件')
    return
  }
  actionLoading.value = true
  getSuiteVersions(suite.value.id).then((verRes) => {
    actionLoading.value = false
    const versionList = verRes.data || []
    if (!versionList.length) {
      showToast('该套件尚未发布任何有效版本，不可安装')
      return
    }
    const versionNum = versionList[0].versionNum
    showConfirmDialog({
      title: '安装确认',
      message: `确认下载并安装套件「${suite.value.suiteName}」的版本 ${versionNum} 吗？`,
      confirmButtonText: '确认安装'
    }).then(() => {
      actionLoading.value = true
      preCheckSuite({ suiteId: suite.value.id, versionNum })
        .then(() => installSuite({ suiteId: suite.value.id, versionNum }))
        .then(() => showSuccessToast(`套件「${suite.value.suiteName}」安装成功`))
        .catch(() => {})
        .finally(() => {
          actionLoading.value = false
          loadDetail()
        })
    }).catch(() => {})
  }).catch(() => {
    actionLoading.value = false
  })
}

function handleUpgrade() {
  if (isSelfSuite()) {
    showToast('不能升级自己研发并提交的套件')
    return
  }
  getSuiteVersions(suite.value.id).then((verRes) => {
    const versionList = verRes.data || []
    if (!versionList.length) return
    const versionNum = versionList[0].versionNum
    if (versionNum === currentVersion.value) {
      showToast('当前已是最新版本，无需升级')
      return
    }
    showConfirmDialog({
      title: '升级提示',
      message: `检测到有新版本「${versionNum}」，确认进行增量升级吗？`,
      confirmButtonText: '确认升级'
    }).then(() => {
      actionLoading.value = true
      upgradeSuite({ suiteId: suite.value.id, versionNum })
        .then(() => showSuccessToast(`已升级至新版 ${versionNum}`))
        .catch(() => {})
        .finally(() => {
          actionLoading.value = false
          loadDetail()
        })
    }).catch(() => {})
  })
}

function openUninstall() {
  showConfirmDialog({
    title: '分级卸载',
    message: '软卸载保留物理表与数据；硬卸载将彻底删除。请选择：',
    confirmButtonText: '软卸载',
    cancelButtonText: '硬卸载'
  }).then(() => {
    uninstallSuite({ suiteId: suite.value.id, isHard: false })
      .then(() => {
        showSuccessToast('套件软卸载成功')
        loadDetail()
      })
  }).catch((action) => {
    if (action === 'cancel') {
      showConfirmDialog({
        title: '硬卸载确认',
        message: '此操作不可逆。请再次确认彻底硬卸载。',
        confirmButtonText: '确认销毁'
      }).then(() => {
        uninstallSuite({ suiteId: suite.value.id, isHard: true })
          .then(() => {
            showSuccessToast('套件已彻底硬卸载')
            loadDetail()
          })
      }).catch(() => {})
    }
  })
}

function showError() {
  errorVisible.value = true
}

onMounted(() => {
  loadDetail()
})
</script>

<style scoped>
.market-detail-page {
  min-height: 100vh;
  background: #f5f7fb;
  padding-bottom: 84px;
}

.page-body {
  padding: 12px;
}

.hero-card,
.section-card {
  background: #fff;
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 12px;
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.suite-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  background: #ecfdf5;
  color: #059669;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-text {
  flex: 1;
  min-width: 0;
}

.suite-name {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.suite-code {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 2px;
}

.hero-desc {
  margin: 10px 0 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 8px;
}

.stat-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.stat-item {
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px 8px;
  text-align: center;
}

.stat-num {
  font-size: 20px;
  font-weight: 700;
  color: #0f766e;
}

.stat-label {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
}

.field-item {
  padding: 10px 0;
  border-bottom: 1px solid #f1f5f9;
}

.field-item:last-child {
  border-bottom: none;
}

.field-name {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 14px;
  color: #1e293b;
  font-weight: 500;
}

.field-meta {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.loading-wrap {
  padding: 48px 0;
  text-align: center;
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -4px 16px rgba(15, 23, 42, 0.06);
}

.half-btn {
  flex: 1;
}

.error-box {
  max-height: 260px;
  overflow: auto;
  margin: 12px 16px 4px;
  padding: 10px;
  background: #f8fafc;
  border-radius: 8px;
  white-space: pre-wrap;
  font-family: monospace;
  font-size: 12px;
  color: #334155;
}
</style>
