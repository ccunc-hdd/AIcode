<template>
  <div class="suite-market-container">
    <!-- 头部横幅：采用和谐的蓝绿渐变与微阴影，营造高级感 -->
    <div class="header-banner">
      <div class="banner-content">
        <h1>🛒 套件应用市场</h1>
        <p>支持物理 DDL 自动执行及元数据幂等导入，内置二次定制升级保护，可在此一键升级或分级卸载套件。</p>
      </div>
      <el-button type="success" size="large" class="glow-button" icon="Refresh" @click="handleOpenRefactor">
        功能重构向导
      </el-button>
    </div>

    <!-- 过滤搜索栏 -->
    <div class="filter-wrapper">
      <div class="search-box">
        <el-input
          v-model="queryParams.suiteName"
          placeholder="搜索套件名称..."
          clearable
          prefix-icon="Search"
          class="custom-input"
          style="width: 280px; margin-right: 15px;"
          @input="getList"
        />
        <el-input
          v-model="queryParams.suiteCode"
          placeholder="搜索套件唯一编码..."
          clearable
          prefix-icon="Key"
          class="custom-input"
          style="width: 280px;"
          @input="getList"
        />
      </div>
    </div>

    <!-- 套件卡片网格 -->
    <el-skeleton :loading="loading" animated :count="3">
      <template #template>
        <div class="skeleton-card-grid">
          <div class="skeleton-card" v-for="i in 3" :key="i">
            <el-skeleton-item variant="image" class="sk-img" />
            <el-skeleton-item variant="h3" class="sk-h" />
            <el-skeleton-item variant="text" class="sk-t" />
          </div>
        </div>
      </template>
      <template #default>
        <div v-if="suiteList.length === 0" class="empty-state">
          <el-empty description="套件市场暂无符合条件的上架产品" />
        </div>
        <div v-else class="suite-card-grid">
          <div v-for="item in suiteList" :key="item.id" class="suite-card animate-pop">
            <div class="card-header">
              <div class="suite-icon-wrapper">
                <el-icon v-if="item.icon" :size="24"><component :is="item.icon" /></el-icon>
                <span v-else class="icon-fallback">📦</span>
              </div>
              <div class="header-text">
                <h3>{{ item.suiteName }}</h3>
                <span class="suite-code">{{ item.suiteCode }}</span>
              </div>
              <el-tag :type="getInstallStatusTag(item.installStatus)" class="status-tag">
                {{ getInstallStatusText(item.installStatus) }}
              </el-tag>
            </div>
            <p class="card-desc">{{ item.description || '暂无详细描述信息。' }}</p>
            
            <div class="card-meta">
              <div class="meta-item">
                <span class="label">研发源头:</span>
                <span class="val">{{ item.ownerAppName || '主系统' }}</span>
              </div>
              <div class="meta-item">
                <span class="label">当前版本:</span>
                <span class="val">{{ item.currentVersion || '未安装' }}</span>
              </div>
            </div>

            <!-- 卡片操作行 -->
            <div class="card-actions">
              <!-- 未安装时 -->
              <el-button 
                v-if="!item.installStatus || item.installStatus === '0'"
                type="primary" 
                size="small" 
                icon="Download" 
                :loading="installLoading[item.id]"
                @click="handleInstall(item)"
              >
                下载并安装
              </el-button>

              <!-- 已安装时 -->
              <template v-if="item.installStatus === '2'">
                <el-button 
                  type="warning" 
                  size="small" 
                  icon="Upload" 
                  :loading="installLoading[item.id]"
                  @click="handleUpgrade(item)"
                >
                  检测升级
                </el-button>
                <el-button 
                  type="danger" 
                  size="small" 
                  plain
                  icon="Delete" 
                  @click="handleUninstall(item)"
                >
                  卸载套件
                </el-button>
              </template>

              <!-- 安装失败时 -->
              <template v-if="item.installStatus === '3'">
                <el-tooltip :content="item.errorMessage" placement="top">
                  <el-button type="danger" size="small" icon="Warning" @click="showErrorStack(item)">
                    安装失败详情
                  </el-button>
                </el-tooltip>
                <el-button 
                  type="primary" 
                  size="small" 
                  icon="RefreshRight" 
                  :loading="installLoading[item.id]"
                  @click="handleInstall(item)"
                >
                  重试安装
                </el-button>
              </template>

              <!-- 安装中 -->
              <el-button 
                v-if="item.installStatus === '1'"
                type="info" 
                size="small" 
                disabled 
                icon="Loading"
              >
                正在物理执行中
              </el-button>
            </div>
          </div>
        </div>
      </template>
    </el-skeleton>

    <!-- 分页 -->
    <div class="pagination-container" v-if="total > 0">
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :page-sizes="[6, 12, 18, 24]"
        @pagination="getList"
      />
    </div>

    <!-- 功能一键重构向导 Dialog -->
    <el-dialog
      v-model="refactorVisible"
      title="🔄 低代码功能一键套件化重构向导"
      width="700px"
      destroy-on-close
      class="custom-dialog"
    >
      <div class="steps-wrapper">
        <el-steps :active="refactorStep" finish-status="success" align-center>
          <el-step title="定义编码" />
          <el-step title="重命名确认" />
          <el-step title="级联重构" />
        </el-steps>
      </div>

      <!-- 步骤一：录入编码 -->
      <div v-if="refactorStep === 0" class="step-content">
        <el-alert
          title="什么是功能重构？"
          type="info"
          description="针对创建初期表名未加规范前缀的前端低代码业务（如未加前缀的表 lc_attendance），重构向导会物理重命名数据库表，并级联修改列属性外键、树分类结构、页面Vue源码表名引用及数据服务SQL，最后在本地绑定该套件的生命周期凭证。"
          show-icon
          :closable="false"
          style="margin-bottom: 20px;"
        />
        <el-form :model="refactorForm" :rules="refactorRules" ref="refactorFormRef" label-width="110px">
          <el-form-item label="旧物理表名" prop="oldTableName">
            <el-input v-model="refactorForm.oldTableName" placeholder="如: lc_attendance" />
          </el-form-item>
          <el-form-item label="新套件编码" prop="suiteCode">
            <el-input v-model="refactorForm.suiteCode" placeholder="如: kq (重构后新表名将为: lc_kq_attendance)" />
          </el-form-item>
          <el-form-item label="新套件名称" prop="suiteName">
            <el-input v-model="refactorForm.suiteName" placeholder="如: 考勤套件" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 步骤二：重构预览与物理警告 -->
      <div v-if="refactorStep === 1" class="step-content">
        <el-alert
          title="物理重构警告！"
          type="warning"
          description="该重构会执行数据库 RENAME TABLE 物理操作，同时会全链路精准正则重写 sys_lc_page_source.vue_source 大文本里的表名，请确保在此期间没有高并发读写。"
          show-icon
          :closable="false"
          style="margin-bottom: 20px;"
        />
        <div class="refactor-preview">
          <p><strong>物理重命名: </strong> <code>{{ refactorForm.oldTableName }}</code> ➔ <code>lc_{{ refactorForm.suiteCode }}_{{ refactorForm.oldTableName.replace(/^lc_/, '') }}</code></p>
          <p><strong>级联更新范围:</strong></p>
          <ul>
            <li>模型表名字段 (sys_lc_model_table.table_name)</li>
            <li>列字段外键关联 (sys_lc_model_column.relate)</li>
            <li>选项分类树前缀 (sys_category_tree.category_type)</li>
            <li>页面 Vue 源码匹配表名属性替换 (is_customized 保护不受干扰)</li>
            <li>数据服务中的 execute_sql 语句</li>
          </ul>
        </div>
      </div>

      <!-- 步骤三：重构中/成功效果 -->
      <div v-if="refactorStep === 2" class="step-content refactor-executing">
        <div v-if="refactorProgress.status === 'executing'" class="loading-box">
          <el-icon class="is-loading" :size="48" color="#409eff"><Loading /></el-icon>
          <h3>正在全链路级联正则重构中，请勿关闭窗口...</h3>
        </div>
        <div v-else class="success-box">
          <el-icon :size="64" color="#67c23a"><CircleCheck /></el-icon>
          <h3>低代码功能重构成功！</h3>
          <p>新物理表及级联元数据已生效，并已在当前子应用本地绑定首发套件历史 v1.0.0。</p>
        </div>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button v-if="refactorStep < 2" @click="refactorVisible = false">取 消</el-button>
          <el-button v-if="refactorStep === 1" @click="refactorStep = 0">上一步</el-button>
          <el-button v-if="refactorStep === 0" type="primary" @click="nextStep">下一步</el-button>
          <el-button v-if="refactorStep === 1" type="danger" @click="submitRefactor">一键套件化重构</el-button>
          <el-button v-if="refactorStep === 2 && refactorProgress.status === 'success'" type="success" @click="refactorVisible = false">完 成</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMarketSuite, listAllInstalls, preCheckSuite, installSuite, upgradeSuite, uninstallSuite, refactorSuite, getSuiteVersions } from '@/api/lowCode/suite'
import Pagination from '@/components/Pagination'

const loading = ref(false)
const suiteList = ref([])
const total = ref(0)
const installLoading = ref({})

const queryParams = ref({
  pageNum: 1,
  pageSize: 12,
  suiteName: '',
  suiteCode: ''
})

const getList = () => {
  loading.value = true
  listMarketSuite(queryParams.value).then(res => {
    const list = res.rows
    // 不分页拉取所有安装关联记录（专供市场页匹配 installStatus，避免分页后第 11 条之后丢失状态）
    listAllInstalls().then(instRes => {
      const instMap = {}
      instRes.data.forEach(item => {
        instMap[item.suiteId] = item
      })
      // 把安装关联记录合并到市场列表里展示
      suiteList.value = list.map(item => {
        const inst = instMap[item.id]
        return {
          ...item,
          installStatus: inst ? inst.installStatus : '0',
          currentVersion: inst ? inst.currentVersion : '',
          errorMessage: inst ? inst.errorMessage : ''
        }
      })
      total.value = res.total
      loading.value = false
    })
  }).catch(() => {
    loading.value = false
  })
}

// 状态文字及标签适配
const getInstallStatusTag = (status) => {
  switch (status) {
    case '1': return 'warning' // 安装中
    case '2': return 'success' // 已安装
    case '3': return 'danger'  // 安装失败
    default: return 'info'    // 未安装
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

// 物理安装套件
const handleInstall = (suite) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && appId === suite.ownerSubApp) {
    ElMessage.error('不能安装自己研发并提交的套件！')
    return
  }
  installLoading.value[suite.id] = true
  
  // 拉取版本列表，默认安装最新上架版本
  getSuiteVersions(suite.id).then(verRes => {
    if (verRes.data.length === 0) {
      ElMessage.warning('该套件尚未发布任何有效版本，不可安装')
      installLoading.value[suite.id] = false
      return
    }
    const latestVersion = verRes.data[0].versionNum

    // 1. 进行冲突与依赖前置自检
    preCheckSuite({ suiteId: suite.id, versionNum: latestVersion }).then(() => {
      // 2. 自检通过，执行物理安装
      installSuite({ suiteId: suite.id, versionNum: latestVersion }).then(() => {
        ElMessage({
          message: `🎉 套件 [${suite.suiteName}] 安装成功！`,
          type: 'success',
          duration: 3000
        })
        installLoading.value[suite.id] = false
        getList()
      }).catch(err => {
        installLoading.value[suite.id] = false
        getList()
      })
    }).catch(err => {
      // 出现前置冲突或缺失依赖，前置拦截报错
      installLoading.value[suite.id] = false
      getList()
    })
  }).catch(() => {
    installLoading.value[suite.id] = false
  })
}

// 升级套件
const handleUpgrade = (suite) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && appId === suite.ownerSubApp) {
    ElMessage.error('不能升级自己研发并提交的套件！')
    return
  }
  getSuiteVersions(suite.id).then(verRes => {
    if (verRes.data.length === 0) return
    const latestVersion = verRes.data[0].versionNum
    if (latestVersion === suite.currentVersion) {
      ElMessage.info('当前已是最新版本，无需升级')
      return
    }

    ElMessageBox.confirm(`检测到有新版本 [${latestVersion}]，确认进行增量升级吗？升级将跳过您已二次定制的低代码页面。`, '升级提示', {
      type: 'info'
    }).then(() => {
      installLoading.value[suite.id] = true
      // 升级物理流水线
      upgradeSuite({ suiteId: suite.id, versionNum: latestVersion }).then(() => {
        ElMessage.success(`🎉 套件 [${suite.suiteName}] 已成功升级至新版 ${latestVersion}！`)
        installLoading.value[suite.id] = false
        getList()
      }).catch(() => {
        installLoading.value[suite.id] = false
        getList()
      })
    })
  })
}

// 分级卸载套件
const handleUninstall = (suite) => {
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
    // 硬卸载二次校验
    ElMessageBox.prompt('物理硬卸载会彻底删除数据库里的物理表及所有业务数据，此操作不可逆！请输入大写 "UNINSTALL" 以确认删除：', '极其重要警告', {
      confirmButtonText: '确认销毁',
      cancelButtonText: '取 消',
      inputPattern: /^UNINSTALL$/,
      inputErrorMessage: '输入验证错误，请输入 UNINSTALL'
    }).then(() => {
      uninstallSuite({ suiteId: suite.id, isHard: true }).then(() => {
        ElMessage.success('套件已彻底硬卸载，物理表已销毁！')
        getList()
      })
    })
  }).catch((action) => {
    if (action === 'cancel') {
      // 软卸载
      uninstallSuite({ suiteId: suite.id, isHard: false }).then(() => {
        ElMessage.success('套件软卸载成功，数据与表已隐藏并被妥善保留')
        getList()
      })
    }
  })
}

// 安装失败报错详情弹窗
const showErrorStack = (suite) => {
  ElMessageBox.alert(suite.errorMessage, '物理安装异常堆栈报告', {
    confirmButtonText: '关闭',
    customClass: 'error-stack-box'
  })
}

// 功能一键重构向导
const refactorVisible = ref(false)
const refactorStep = ref(0)
const refactorFormRef = ref(null)
const refactorForm = ref({
  oldTableName: '',
  suiteCode: '',
  suiteName: ''
})
const refactorRules = {
  oldTableName: [{ required: true, message: '请输入旧物理表名', trigger: 'blur' }],
  suiteCode: [{ required: true, message: '请输入新套件编码', trigger: 'blur' }],
  suiteName: [{ required: true, message: '请输入新套件中文名', trigger: 'blur' }]
}
const refactorProgress = ref({
  status: 'executing'
})

const handleOpenRefactor = () => {
  refactorForm.value = {
    oldTableName: '',
    suiteCode: '',
    suiteName: ''
  }
  refactorStep.value = 0
  refactorVisible.value = true
}

const nextStep = () => {
  refactorFormRef.value.validate(valid => {
    if (valid) {
      refactorStep.value = 1
    }
  })
}

const submitRefactor = () => {
  refactorStep.value = 2
  refactorProgress.value.status = 'executing'
  
  refactorSuite(refactorForm.value).then(() => {
    refactorProgress.value.status = 'success'
    getList()
  }).catch(() => {
    refactorStep.value = 1
  })
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.suite-market-container {
  padding: 24px;
  background-color: #f7f9fc;
  min-height: calc(100vh - 84px);
}

.header-banner {
  background: linear-gradient(135deg, #10b981 0%, #1f70e6 100%);
  border-radius: 12px;
  padding: 30px;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  box-shadow: 0 8px 24px rgba(16, 185, 129, 0.15);
}

.banner-content h1 {
  font-size: 26px;
  margin: 0 0 10px 0;
  font-weight: 700;
}

.banner-content p {
  font-size: 14px;
  margin: 0;
  opacity: 0.9;
}

.glow-button {
  box-shadow: 0 4px 15px rgba(255, 255, 255, 0.3);
  transition: all 0.3s ease;
}
.glow-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(255, 255, 255, 0.4);
}

.filter-wrapper {
  margin-bottom: 20px;
}

.custom-input :deep(.el-input__wrapper) {
  border-radius: 8px;
}

.suite-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.suite-card {
  background-color: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  display: flex;
  flex-direction: column;
}
.suite-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}

.card-header {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  position: relative;
}

.suite-icon-wrapper {
  width: 48px;
  height: 48px;
  background-color: #ecfdf5;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #10b981;
  margin-right: 12px;
}

.icon-fallback {
  font-size: 24px;
}

.header-text h3 {
  font-size: 16px;
  margin: 0;
  font-weight: 600;
  color: #2c3e50;
}

.suite-code {
  font-size: 12px;
  color: #94a3b8;
}

.status-tag {
  margin-left: auto;
  font-weight: 600;
}

.card-desc {
  font-size: 13px;
  color: #64748b;
  margin: 0 0 16px 0;
  line-height: 1.6;
  flex-grow: 1;
}

.card-meta {
  border-top: 1px solid #f1f5f9;
  border-bottom: 1px solid #f1f5f9;
  padding: 10px 0;
  margin-bottom: 16px;
  display: flex;
  justify-content: space-between;
}

.meta-item {
  font-size: 12px;
}
.meta-item .label {
  color: #94a3b8;
  margin-right: 4px;
}
.meta-item .val {
  color: #475569;
  font-weight: 600;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.animate-pop {
  animation: popIn 0.4s ease-out;
}

@keyframes popIn {
  0% { transform: scale(0.95); opacity: 0; }
  100% { transform: scale(1); opacity: 1; }
}

.skeleton-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}
.skeleton-card {
  background: white;
  padding: 20px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}
.sk-img {
  width: 48px;
  height: 48px;
  margin-bottom: 12px;
}
.sk-h {
  width: 60%;
  height: 20px;
  margin-bottom: 8px;
}
.sk-t {
  width: 100%;
  height: 40px;
}

.steps-wrapper {
  padding: 10px 0 24px 0;
  border-bottom: 1px solid #e2e8f0;
  margin-bottom: 24px;
}

.step-content {
  padding: 10px 0;
}

.refactor-preview {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  font-size: 14px;
  color: #334155;
  line-height: 1.6;
}

.refactor-preview ul {
  padding-left: 20px;
  margin: 8px 0 0 0;
}

.refactor-executing {
  padding: 40px 0;
  text-align: center;
}

.loading-box h3, .success-box h3 {
  font-size: 18px;
  color: #334155;
  margin: 16px 0 8px 0;
}

.success-box p {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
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
