<template>
  <div class="suite-detail-container" v-loading="loading">
    <div class="detail-header">
      <div class="header-left">
        <el-button text icon="ArrowLeft" @click="goBack">返回市场</el-button>
        <div class="title-row">
          <div class="suite-icon-wrapper">
            <el-icon v-if="suite.icon" :size="28"><component :is="suite.icon" /></el-icon>
            <span v-else class="icon-fallback">📦</span>
          </div>
          <div>
            <h1>{{ suite.suiteName || '套件详情' }}</h1>
            <div class="sub-line">
              <span class="suite-code">{{ suite.suiteCode }}</span>
              <el-tag :type="getInstallStatusTag(installStatus)" effect="dark" size="small">
                {{ getInstallStatusText(installStatus) }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>
      <div class="header-actions">
        <el-button
          v-if="!installStatus || installStatus === '0'"
          type="primary"
          icon="Download"
          :loading="actionLoading"
          @click="handleInstall"
        >下载并安装</el-button>

        <template v-if="installStatus === '2'">
          <el-button type="warning" icon="Upload" :loading="actionLoading" @click="handleUpgrade">检测升级</el-button>
          <el-button type="danger" plain icon="Delete" @click="handleUninstall">卸载套件</el-button>
        </template>

        <template v-if="installStatus === '3'">
          <el-button type="danger" icon="Warning" @click="showErrorStack">安装失败详情</el-button>
          <el-button type="primary" icon="RefreshRight" :loading="actionLoading" @click="handleInstall">重试安装</el-button>
        </template>

        <el-button v-if="installStatus === '1'" type="info" disabled icon="Loading">正在物理执行中</el-button>
      </div>
    </div>

    <el-row :gutter="16" class="info-row">
      <el-col :span="16">
        <el-card shadow="never" class="info-card">
          <template #header><span>基本信息</span></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="套件名称">{{ suite.suiteName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="套件编码">{{ suite.suiteCode || '-' }}</el-descriptions-item>
            <el-descriptions-item label="研发源头">{{ suite.ownerAppName || '主系统' }}</el-descriptions-item>
            <el-descriptions-item label="最新版本">{{ latestVersion || '-' }}</el-descriptions-item>
            <el-descriptions-item label="已装版本">{{ currentVersion || '未安装' }}</el-descriptions-item>
            <el-descriptions-item label="安装时间">{{ installTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="依赖套件" :span="2">
              <template v-if="dependencies.length">
                <el-tag v-for="dep in dependencies" :key="dep" size="small" class="dep-tag">{{ dep }}</el-tag>
              </template>
              <span v-else>无</span>
            </el-descriptions-item>
            <el-descriptions-item label="套件说明" :span="2">{{ suite.description || '暂无详细描述信息。' }}</el-descriptions-item>
            <el-descriptions-item label="更新说明" :span="2">{{ releaseNote || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" class="info-card">
          <template #header><span>内容概览</span></template>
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
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="fields-card">
      <template #header>
        <div class="fields-header">
          <span>模块字段信息</span>
          <span class="fields-tip">展示套件最新版本中包含的全部业务模块及其字段</span>
        </div>
      </template>

      <el-empty v-if="!models.length" description="暂无模块字段信息（可能尚未发布有效版本或元数据缺失）" />

      <el-collapse v-else v-model="activeModels">
        <el-collapse-item v-for="model in models" :key="model.id || model.tableName" :name="String(model.id || model.tableName)">
          <template #title>
            <div class="model-title">
              <span class="model-name">{{ model.moduleName || model.tableComment || model.tableName }}</span>
              <span class="model-table">{{ model.tableName }}</span>
              <el-tag size="small" type="info">{{ (model.columns || []).length }} 个字段</el-tag>
            </div>
          </template>
          <el-table :data="model.columns || []" border stripe size="small" empty-text="该模块暂无字段">
            <el-table-column prop="columnName" label="字段名" min-width="140" show-overflow-tooltip />
            <el-table-column prop="columnComment" label="字段注释" min-width="140" show-overflow-tooltip />
            <el-table-column prop="columnType" label="列类型" width="120" show-overflow-tooltip />
            <el-table-column prop="javaType" label="Java类型" width="110" show-overflow-tooltip />
            <el-table-column prop="componentType" label="组件类型" width="120" show-overflow-tooltip />
            <el-table-column label="必填" width="70" align="center">
              <template #default="{ row }">
                <el-tag :type="isYes(row.isRequired) ? 'danger' : 'info'" size="small">
                  {{ isYes(row.isRequired) ? '是' : '否' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="唯一" width="70" align="center">
              <template #default="{ row }">
                {{ isYes(row.isUnique) ? '是' : '否' }}
              </template>
            </el-table-column>
            <el-table-column label="列表" width="70" align="center">
              <template #default="{ row }">{{ isYes(row.isList) ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="新增" width="70" align="center">
              <template #default="{ row }">{{ isYes(row.isInsert) ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="编辑" width="70" align="center">
              <template #default="{ row }">{{ isYes(row.isEdit) ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="导入" width="70" align="center">
              <template #default="{ row }">{{ isYes(row.isImport) ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="导出" width="70" align="center">
              <template #default="{ row }">{{ isYes(row.isExport) ? '是' : '否' }}</template>
            </el-table-column>
          </el-table>
        </el-collapse-item>
      </el-collapse>
    </el-card>
  </div>
</template>

<script setup name="SuiteMarketDetail">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getMarketSuiteDetail,
  getSuiteVersions,
  preCheckSuite,
  installSuite,
  upgradeSuite,
  uninstallSuite
} from '@/api/lowCode/suite'
import { getAppPath, parseTime } from '@/utils/huidiandian'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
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

const installTime = computed(() => {
  if (!installTimeRaw.value) return ''
  return parseTime(installTimeRaw.value) || ''
})

const totalFieldCount = computed(() =>
  models.value.reduce((sum, m) => sum + ((m.columns && m.columns.length) || 0), 0)
)

const isYes = (val) => val === 1 || val === '1' || val === true

const getInstallStatusTag = (status) => {
  switch (status) {
    case '1': return 'warning'
    case '2': return 'success'
    case '3': return 'danger'
    default: return 'info'
  }
}

const getInstallStatusText = (status) => {
  switch (status) {
    case '1': return '安装中'
    case '2': return '已安装'
    case '3': return '安装失败'
    default: return '未安装'
  }
}

const loadDetail = async () => {
  const suiteId = route.query.suiteId
  if (!suiteId) {
    ElMessage.error('缺少套件 ID')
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

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push({ path: getAppPath('/lowCode/suite/market') })
}

const handleInstall = () => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && appId === suite.value.ownerSubApp) {
    ElMessage.error('不能安装自己研发并提交的套件！')
    return
  }
  actionLoading.value = true
  getSuiteVersions(suite.value.id).then((verRes) => {
    if (!verRes.data || verRes.data.length === 0) {
      ElMessage.warning('该套件尚未发布任何有效版本，不可安装')
      actionLoading.value = false
      return
    }
    const versionNum = verRes.data[0].versionNum
    preCheckSuite({ suiteId: suite.value.id, versionNum }).then(() => {
      installSuite({ suiteId: suite.value.id, versionNum }).then(() => {
        ElMessage.success(`套件 [${suite.value.suiteName}] 安装成功！`)
        actionLoading.value = false
        loadDetail()
      }).catch(() => {
        actionLoading.value = false
        loadDetail()
      })
    }).catch(() => {
      actionLoading.value = false
      loadDetail()
    })
  }).catch(() => {
    actionLoading.value = false
  })
}

const handleUpgrade = () => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && appId === suite.value.ownerSubApp) {
    ElMessage.error('不能升级自己研发并提交的套件！')
    return
  }
  getSuiteVersions(suite.value.id).then((verRes) => {
    if (!verRes.data || verRes.data.length === 0) return
    const versionNum = verRes.data[0].versionNum
    if (versionNum === currentVersion.value) {
      ElMessage.info('当前已是最新版本，无需升级')
      return
    }
    ElMessageBox.confirm(
      `检测到有新版本 [${versionNum}]，确认进行增量升级吗？升级将跳过您已二次定制的低代码页面。`,
      '升级提示',
      { type: 'info' }
    ).then(() => {
      actionLoading.value = true
      upgradeSuite({ suiteId: suite.value.id, versionNum }).then(() => {
        ElMessage.success(`套件 [${suite.value.suiteName}] 已成功升级至新版 ${versionNum}！`)
        actionLoading.value = false
        loadDetail()
      }).catch(() => {
        actionLoading.value = false
        loadDetail()
      })
    })
  })
}

const handleUninstall = () => {
  ElMessageBox.confirm(
    '请选择卸载模式：\n1. 软卸载（隐藏菜单与路由，保留物理表及数据，防灾推荐）\n2. 硬卸载（彻底清除物理表及元数据）',
    '分级卸载套件',
    {
      distinguishCancelAndClose: true,
      confirmButtonText: '硬 卸 载',
      cancelButtonText: '软 卸 载',
      type: 'warning'
    }
  ).then(() => {
    ElMessageBox.prompt(
      '物理硬卸载会彻底删除数据库里的物理表及所有业务数据，此操作不可逆！请输入大写 "UNINSTALL" 以确认删除：',
      '极其重要警告',
      {
        confirmButtonText: '确认销毁',
        cancelButtonText: '取 消',
        inputPattern: /^UNINSTALL$/,
        inputErrorMessage: '输入验证错误，请输入 UNINSTALL'
      }
    ).then(() => {
      uninstallSuite({ suiteId: suite.value.id, isHard: true }).then(() => {
        ElMessage.success('套件已彻底硬卸载，物理表已销毁！')
        loadDetail()
      })
    })
  }).catch((action) => {
    if (action === 'cancel') {
      uninstallSuite({ suiteId: suite.value.id, isHard: false }).then(() => {
        ElMessage.success('套件软卸载成功，数据与表已隐藏并被妥善保留')
        loadDetail()
      })
    }
  })
}

const showErrorStack = () => {
  ElMessageBox.alert(errorMessage.value || '无错误详情', '物理安装异常堆栈报告', {
    confirmButtonText: '关闭',
    customClass: 'error-stack-box'
  })
}

onMounted(() => {
  loadDetail()
})
</script>

<style scoped>
.suite-detail-container {
  padding: 24px;
  background-color: #f7f9fc;
  min-height: calc(100vh - 84px);
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 16px;
  background: linear-gradient(135deg, #10b981 0%, #1f70e6 100%);
  border-radius: 12px;
  padding: 20px 24px;
  color: #fff;
}

.header-left :deep(.el-button) {
  color: rgba(255, 255, 255, 0.92);
  margin-bottom: 8px;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.suite-icon-wrapper {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
}

.icon-fallback {
  font-size: 28px;
}

.title-row h1 {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
}

.sub-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 6px;
}

.suite-code {
  font-size: 13px;
  opacity: 0.9;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: flex-end;
}

.info-row {
  margin-bottom: 16px;
}

.info-card {
  border-radius: 12px;
  min-height: 100%;
}

.info-card :deep(.el-descriptions__label) {
  width: 96px;
  min-width: 96px;
  white-space: nowrap;
}

.dep-tag {
  margin-right: 6px;
  margin-bottom: 4px;
}

.stat-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.stat-item {
  background: #f8fafc;
  border-radius: 10px;
  padding: 16px 12px;
  text-align: center;
}

.stat-num {
  font-size: 24px;
  font-weight: 700;
  color: #0f766e;
}

.stat-label {
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}

.fields-card {
  border-radius: 12px;
}

.fields-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.fields-tip {
  font-size: 12px;
  color: #94a3b8;
  font-weight: 400;
}

.model-title {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding-right: 12px;
}

.model-name {
  font-weight: 600;
  color: #1e293b;
}

.model-table {
  font-size: 12px;
  color: #94a3b8;
}

:deep(.error-stack-box) {
  width: 600px;
}
:deep(.error-stack-box .el-message-box__message) {
  max-height: 300px;
  overflow-y: auto;
  font-family: monospace;
  background: #fafafa;
  padding: 10px;
  border: 1px solid #eee;
  border-radius: 4px;
  white-space: pre-wrap;
}
</style>
