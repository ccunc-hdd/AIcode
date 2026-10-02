<template>
  <div class="config-page">
    <mobile-page-header title="参数设置">
      <template #right>
        <van-icon name="replay" size="18" v-hasPermi="['system:config:remove']" @click="handleRefreshCache" />
      </template>
    </mobile-page-header>

    <van-tabs v-model:active="activeTab" color="#3B82F6" title-active-color="#3B82F6" background="#fff">
      <!-- 参数列表 -->
      <van-tab title="参数列表" name="list">
        <div class="page-body">
          <van-search v-model="queryParams.configName" placeholder="搜索参数名称" shape="round" @search="handleQuery"
            @clear="handleQuery" />

          <div class="filter-bar">
            <div class="filter-chips">
              <span class="chip" :class="{ active: queryParams.configType === undefined }"
                @click="setConfigType(undefined)">全部</span>
              <span v-for="dict in sys_yes_no" :key="dict.value" class="chip"
                :class="{ active: queryParams.configType === dict.value }"
                @click="setConfigType(dict.value)">{{ dict.label }}</span>
            </div>
            <van-button size="small" round type="primary" icon="plus" v-hasPermi="['system:config:add']"
              @click="handleAdd">添加</van-button>
          </div>

          <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
            <div class="config-list">
              <div v-for="item in configList" :key="item.id" class="config-card">
                <div class="card-head">
                  <span class="card-title">{{ item.configName }}</span>
                  <van-tag plain :type="item.configType === 'Y' ? 'primary' : 'default'">
                    {{ getYesNoLabel(item.configType) }}
                  </van-tag>
                </div>
                <div class="card-key">{{ item.configKey }}</div>
                <div class="card-meta">
                  <span class="meta-item"><van-icon name="clock-o" /> {{ parseTime(item.createTime) }}</span>
                  <div class="card-actions">
                    <span class="card-action" v-hasPermi="['system:config:edit']" @click="handleUpdate(item)">
                      <van-icon name="edit" /> 修改
                    </span>
                    <span class="card-action danger" v-hasPermi="['system:config:remove']"
                      @click="handleDelete(item)">
                      <van-icon name="delete-o" /> 删除
                    </span>
                  </div>
                </div>
              </div>
              <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
              <van-empty v-if="!loading && configList.length === 0" description="暂无参数" />
              <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
            </div>
          </van-pull-refresh>
        </div>
      </van-tab>

      <!-- 页签配置 -->
      <van-tab title="页签配置" name="tabConfig">
        <div class="page-body">
          <van-form @submit="saveTabConfig">
            <div class="form-card">
              <van-field label="登录跳转" class="field-block">
                <template #input>
                  <van-radio-group v-model="tabConfigForm.loginJump" direction="horizontal" class="radio-group">
                    <van-radio name="启用">启用</van-radio>
                    <van-radio name="不启用">不启用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <div class="field-tip">根据“登录跳转”的配置，登录后跳转到指定网址</div>

              <van-field label="首页页签" class="field-block">
                <template #input>
                  <van-radio-group v-model="tabConfigForm.homeTab" direction="horizontal" class="radio-group">
                    <van-radio name="显示">显示</van-radio>
                    <van-radio name="不显示">不显示</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <div class="field-tip">是否展示首页页签</div>

              <van-field v-if="tabConfigForm.loginJump === '启用'" v-model="tabConfigForm.jumpUrl" label="跳转网址"
                placeholder="登录后跳转的网址，为空则跳转默认首页" clearable class="field-block" />
              <div v-if="tabConfigForm.loginJump === '启用'" class="field-tip">
                登录跳转启用时生效，填写完整网址（如 https://example.com）
              </div>
            </div>

            <div class="form-action-bar">
              <van-button round block type="primary" native-type="submit" :loading="tabSaving">保存配置</van-button>
            </div>
          </van-form>
        </div>
      </van-tab>

      <!-- 短信配置 -->
      <van-tab title="短信配置" name="smsConfig">
        <div class="page-body">
          <van-loading v-if="smsLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-form v-else @submit="saveSmsConfig">
            <div class="form-card">
              <van-field v-model="smsConfigForm.username" label="API 账号" placeholder="创蓝云智 API 账号" clearable
                required class="field-block" />
              <van-field v-model="smsConfigForm.password" label="API 密码" placeholder="创蓝云智 API 密码" type="password"
                clearable required class="field-block" />
              <van-field v-model="smsConfigForm.templateId" label="默认模板 ID" placeholder="默认短信模板 ID" clearable
                class="field-block" />
              <div class="field-tip">发送短信时未指定模板则使用此默认模板</div>

              <van-field v-model="smsConfigForm.signature" label="短信签名" placeholder="如：北京苏柏亚科技有限公司（可空）"
                clearable class="field-block" />
              <van-field v-model="smsConfigForm.apiUrl" label="接口地址" placeholder="可空，默认创蓝模板短信接口" clearable
                class="field-block" />
              <div class="field-tip">默认：https://smssh.253.com/msg/sms/v2/tpl/send</div>
            </div>

            <div class="form-action-bar">
              <van-button round block type="primary" native-type="submit" :loading="smsSaving"
                v-hasPermi="['system:config:edit']">保存配置</van-button>
            </div>
          </van-form>
        </div>
      </van-tab>
    </van-tabs>

    <!-- 添加或修改参数配置 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handlePopupClosed">
      <div class="popup-panel">
        <div class="popup-header">
          <h3 class="popup-title">{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="popup-body">
          <van-form @submit="submitForm">
            <div class="popup-card">
              <van-field v-model="form.configName" label="参数名称" placeholder="请输入参数名称" clearable required
                class="field-block" />
              <van-field v-model="form.configKey" label="参数键名" placeholder="请输入参数键名" clearable required
                class="field-block" />
              <van-field v-model="form.configValue" label="参数键值" placeholder="请输入参数键值" type="textarea" rows="3"
                autosize required class="field-block" />
              <van-field label="系统内置" class="field-block">
                <template #input>
                  <van-radio-group v-model="form.configType" direction="horizontal" class="radio-group">
                    <van-radio v-for="dict in sys_yes_no" :key="dict.value" :name="dict.value">{{ dict.label }}
                    </van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.remark" label="备注" placeholder="请输入内容" type="textarea" rows="3" autosize
                class="field-block" />
            </div>
          </van-form>
        </div>

        <div class="popup-action-bar">
          <van-button round block plain native-type="button" @click="cancel">取 消</van-button>
          <van-button round block type="primary" native-type="button" :loading="submitting" @click="submitForm">
            确 定
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showFailToast, showConfirmDialog } from 'vant'
import {
  listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache, getConfigKey, updateConfigByKey
} from '@/api/system/config'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_yes_no } = proxy.useDict('sys_yes_no')

const activeTab = ref('list')
const loading = ref(true)
const refreshing = ref(false)
const submitting = ref(false)
const configList = ref([])
const total = ref(0)
const pageSize = 10
const open = ref(false)
const title = ref('')

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  configName: undefined,
  configKey: undefined,
  configType: undefined
})

const form = ref({})

const hasMore = computed(() => configList.value.length < total.value)

// 页签配置
const SMS_CONFIG_KEY = 'sys.sms.account'
const SMS_DEFAULT_API_URL = 'https://smssh.253.com/msg/sms/v2/tpl/send'

const tabConfigForm = ref({
  loginJump: '启用',
  homeTab: '显示',
  jumpUrl: ''
})
const tabSaving = ref(false)

// 短信配置（sys.sms.account JSON）
const smsLoading = ref(false)
const smsSaving = ref(false)
const smsConfigForm = ref({
  username: '',
  password: '',
  templateId: '',
  signature: '',
  apiUrl: SMS_DEFAULT_API_URL
})

/** 查询参数列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listConfig({ ...queryParams }).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    configList.value = reset ? rows : [...configList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function setConfigType(type) {
  queryParams.configType = type
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

function getYesNoLabel(value) {
  const dict = sys_yes_no.value.find(d => String(d.value) === String(value))
  return dict ? dict.label : '否'
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    configName: undefined,
    configKey: undefined,
    configValue: undefined,
    configType: 'Y',
    remark: undefined
  }
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加参数'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  title.value = '修改参数'
  getConfig(row.id).then(res => {
    form.value = { ...form.value, ...(res.data || {}) }
    open.value = true
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
}

/** 弹层关闭后刷新列表 */
function handlePopupClosed() {
  reset()
  getList(true)
}

/** 提交按钮 */
function submitForm() {
  if (!form.value.configName) {
    showToast('请输入参数名称')
    return
  }
  if (!form.value.configKey) {
    showToast('请输入参数键名')
    return
  }
  if (!form.value.configValue) {
    showToast('请输入参数键值')
    return
  }
  submitting.value = true
  const request = form.value.id != undefined ? updateConfig(form.value) : addConfig(form.value)
  request.then(() => {
    showSuccessToast(form.value.id != undefined ? '修改成功' : '新增成功')
    open.value = false
  }).finally(() => {
    submitting.value = false
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除参数编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delConfig(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  refreshCache().then(() => {
    showSuccessToast('刷新缓存成功')
  })
}

/** 加载页签配置 */
function loadTabConfig() {
  getConfigKey('sys.login.jump').then(res => {
    if (res.msg) {
      tabConfigForm.value.loginJump = res.msg
    }
  })
  getConfigKey('sys.home.tab').then(res => {
    if (res.msg) {
      tabConfigForm.value.homeTab = res.msg
    }
  })
  getConfigKey('sys.login.jump.url').then(res => {
    if (res.msg) {
      tabConfigForm.value.jumpUrl = res.msg
    }
  })
}

/** 保存页签配置 */
function saveTabConfig() {
  tabSaving.value = true
  updateConfigByKey({ configKey: 'sys.login.jump', configValue: tabConfigForm.value.loginJump }).then(() => {
    return updateConfigByKey({ configKey: 'sys.home.tab', configValue: tabConfigForm.value.homeTab })
  }).then(() => {
    return updateConfigByKey({ configKey: 'sys.login.jump.url', configValue: tabConfigForm.value.jumpUrl })
  }).then(() => {
    showSuccessToast('保存成功')
  }).finally(() => {
    tabSaving.value = false
  })
}

/** 加载短信配置 */
function loadSmsConfig() {
  smsLoading.value = true
  getConfigKey(SMS_CONFIG_KEY).then(res => {
    const raw = res.msg || ''
    if (!raw) {
      return
    }
    try {
      const parsed = JSON.parse(raw)
      smsConfigForm.value = {
        username: parsed.username || parsed.account || '',
        password: parsed.password || '',
        templateId: parsed.templateId || '',
        signature: parsed.signature || '',
        apiUrl: parsed.apiUrl || SMS_DEFAULT_API_URL
      }
    } catch (e) {
      showFailToast('短信配置不是合法 JSON，请检查参数列表中的 sys.sms.account')
    }
  }).finally(() => {
    smsLoading.value = false
  })
}

/** 保存短信配置 */
function saveSmsConfig() {
  if (!smsConfigForm.value.username) {
    showToast('API 账号不能为空')
    return
  }
  if (!smsConfigForm.value.password) {
    showToast('API 密码不能为空')
    return
  }
  const payload = {
    username: (smsConfigForm.value.username || '').trim(),
    password: smsConfigForm.value.password || '',
    templateId: (smsConfigForm.value.templateId || '').trim(),
    signature: (smsConfigForm.value.signature || '').trim(),
    apiUrl: (smsConfigForm.value.apiUrl || '').trim() || SMS_DEFAULT_API_URL
  }
  smsSaving.value = true
  updateConfigByKey({
    configKey: SMS_CONFIG_KEY,
    configValue: JSON.stringify(payload)
  }).then(() => {
    showSuccessToast('保存成功')
    smsConfigForm.value.apiUrl = payload.apiUrl
  }).finally(() => {
    smsSaving.value = false
  })
}

onMounted(() => {
  getList(true)
  loadTabConfig()
  loadSmsConfig()
})
</script>

<style lang="scss" scoped>
.config-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;

  :deep(.van-tabs__wrap) {
    position: sticky;
    top: 52px;
    z-index: 9;
  }
}

.page-body {
  padding: 12px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0 12px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  flex: 1;
  min-width: 0;

  .chip {
    padding: 6px 14px;
    border-radius: 16px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.config-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.config-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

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

  .card-key {
    margin-top: 6px;
    font-size: 12px;
    color: #475569;
    word-break: break-all;
  }

  .card-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 10px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }

    .card-actions {
      display: flex;
      align-items: center;
      gap: 16px;
      margin-left: auto;

      .card-action {
        display: inline-flex;
        align-items: center;
        gap: 3px;
        min-height: 44px;
        font-size: 13px;
        color: #3B82F6;

        &.danger {
          color: #EF4444;
        }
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

.form-card,
.popup-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
}

.field-block {
  :deep(.van-field__label) {
    width: 82px;
    color: #0F172A;
    font-size: 14px;
  }
}

.field-tip {
  padding: 0 16px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
}

.radio-group {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;

  :deep(.van-radio__label) {
    font-size: 14px;
    color: #0F172A;
  }
}

.form-action-bar {
  margin-top: 16px;
}

.popup-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;

  .popup-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    padding: 16px;

    .popup-title {
      flex: 1;
      margin: 0;
      font-size: 17px;
      font-weight: 700;
      color: #0F172A;
    }
  }

  .popup-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 12px;
  }

  .popup-action-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-shrink: 0;
    padding: 10px 16px;
    padding-bottom: calc(10px + env(safe-area-inset-bottom));
    background: #fff;
    border-top: 1px solid #F1F5F9;

    > * {
      flex: 1;
    }
  }
}
</style>
