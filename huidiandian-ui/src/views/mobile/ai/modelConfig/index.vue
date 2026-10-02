<template>
  <div class="model-config-page">
    <mobile-page-header title="大模型配置" />

    <div class="page-body">
      <van-search v-model="queryParams.modelName" placeholder="请输入模型名称" shape="round" show-action
        @search="handleQuery" @clear="handleQuery">
        <template #action>
          <div class="search-action" @click="handleQuery">查询</div>
        </template>
      </van-search>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="model-list">
          <div v-for="item in modelConfigList" :key="item.id" class="model-card">
            <div class="model-head">
              <span class="model-name">{{ item.modelName }}</span>
              <van-tag plain :type="item.isDefault === '0' ? 'success' : 'default'">
                {{ item.isDefault === '0' ? '默认模型' : '非默认' }}
              </van-tag>
              <van-tag plain :type="item.status === '0' ? 'success' : 'danger'">
                {{ getStatusLabel(item.status) }}
              </van-tag>
            </div>

            <div class="model-info">
              <div class="info-row">
                <span class="info-label">API Key</span>
                <span class="info-value">{{ item.apiKey || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">Base URL</span>
                <span class="info-value">{{ item.baseUrl || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">创建时间</span>
                <span class="info-value">{{ proxy.parseTime(item.createTime) || '-' }}</span>
              </div>
            </div>

            <div v-if="item.remark" class="model-remark">{{ item.remark }}</div>

            <div class="model-foot">
              <div class="status-switch">
                <span class="switch-label">状态</span>
                <van-switch v-model="item.status" size="24px" active-value="0" inactive-value="1"
                  @change="handleStatusChange(item)" />
              </div>
              <div class="foot-actions">
                <van-button v-hasPermi="['ai:modelConfig:edit']" size="small" round icon="edit" class="foot-btn"
                  @click="handleUpdate(item)">修改</van-button>
                <van-button v-hasPermi="['ai:modelConfig:remove']" size="small" round icon="delete-o"
                  class="foot-btn danger" @click="handleDelete(item)">删除</van-button>
              </div>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && modelConfigList.length === 0" description="暂无大模型配置" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && modelConfigList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['ai:modelConfig:add']" type="primary" round block size="small" icon="plus"
        class="add-btn" @click="handleAdd">添加</van-button>
    </div>

    <!-- 添加或修改大模型配置 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove"
          @touchend.passive="onTouchEnd">
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="modelConfigRef" class="config-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.modelName" label="模型名称" placeholder="如 deepseek-chat" maxlength="100" required
                :rules="[{ required: true, message: '模型名称不能为空' }]" />
              <van-field v-model="form.apiKey" type="password" label="API Key" placeholder="请输入 API Key" maxlength="255"
                required :rules="[{ required: true, message: 'API Key 不能为空' }]" />
              <van-field v-model="form.baseUrl" label="Base URL" placeholder="如 https://api.deepseek.com" maxlength="255"
                required :rules="[{ required: true, message: 'Base URL 不能为空' }]" />
              <van-field label="默认模型">
                <template #input>
                  <van-radio-group v-model="form.isDefault" direction="horizontal" class="radio-group">
                    <van-radio name="0">是</van-radio>
                    <van-radio name="1">否</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.remark" label="备注" type="textarea" rows="3" maxlength="500"
                placeholder="请输入内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileAiModelConfig">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listModelConfig, getModelConfig, delModelConfig, addModelConfig, updateModelConfig
} from '@/api/ai/modelConfig'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const modelConfigList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const modelConfigRef = ref(null)

const open = ref(false)
const saving = ref(false)
const title = ref('')
const form = ref({})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  modelName: undefined,
  status: undefined
})

const hasMore = computed(() => modelConfigList.value.length < total.value)

/** 查询大模型配置列表 */
function getList(isReset = false) {
  if (isReset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listModelConfig(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    modelConfigList.value = isReset ? rows : [...modelConfigList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 状态筛选 */
function setStatus(status) {
  queryParams.status = status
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

/** 字典取值 */
function getStatusLabel(value) {
  const dict = sys_normal_disable.value.find(item => item.value === value)
  return dict ? dict.label : ''
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    modelName: undefined,
    apiKey: undefined,
    baseUrl: undefined,
    isDefault: '1',
    status: '0',
    remark: undefined
  }
  modelConfigRef.value && modelConfigRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加大模型配置'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getModelConfig(row.id).then(res => {
    form.value = res.data
    title.value = '修改大模型配置'
    open.value = true
  }).catch(() => {
    showToast('配置数据加载失败')
  })
}

/** 提交按钮 */
function submitForm() {
  modelConfigRef.value.validate().then(() => {
    saving.value = true
    const data = form.value
    const request = data.id != undefined ? updateModelConfig(data) : addModelConfig(data)
    request.then(() => {
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 弹层关闭后刷新背后数据 */
function handleFormClosed() {
  saving.value = false
  getList(true)
}

/** 下滑关闭手势 */
const touchStartY = ref(0)
function onTouchStart(event) {
  touchStartY.value = event.touches[0].clientY
}
function onTouchMove(event) {
  if (event.touches[0].clientY - touchStartY.value > 80) {
    open.value = false
  }
}
function onTouchEnd() {
  touchStartY.value = 0
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除大模型配置编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delModelConfig(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 状态修改 */
function handleStatusChange(row) {
  const text = row.status === '0' ? '启用' : '停用'
  showConfirmDialog({
    title: '状态确认',
    message: '确认要"' + text + '""' + row.modelName + '"吗？'
  }).then(() => {
    return updateModelConfig(row)
  }).then(() => {
    showSuccessToast(text + '成功')
    getList(true)
  }).catch(() => {
    row.status = row.status === '0' ? '1' : '0'
  })
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.model-config-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.search-action {
  display: flex;
  align-items: center;
  min-height: 44px;
  padding: 0 4px 0 12px;
  color: #3B82F6;
  font-size: 14px;
  font-weight: 600;
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 16px;
    border-radius: 22px;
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

.model-list {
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

.model-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .model-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .model-name {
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

  .model-info {
    margin-top: 10px;

    .info-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;
      font-size: 12px;
      line-height: 18px;

      .info-label {
        flex-shrink: 0;
        width: 62px;
        color: #94A3B8;
      }

      .info-value {
        flex: 1;
        min-width: 0;
        color: #475569;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }

  .model-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .model-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .status-switch {
      display: flex;
      align-items: center;
      gap: 6px;
      min-height: 44px;

      .switch-label {
        font-size: 12px;
        color: #94A3B8;
      }
    }

    .foot-actions {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .foot-btn {
      min-height: 44px;
      padding: 0 14px;
      font-size: 13px;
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

/* 底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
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

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    margin: 0;
    font-size: 16px;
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

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .config-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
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
</style>
