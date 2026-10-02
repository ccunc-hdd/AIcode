<template>
  <div class="assign-page">
    <mobile-page-header title="自定义sql配置" />

    <div class="page-body">
      <van-search v-model="queryParams.name" placeholder="请输入配置名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="assign-list">
          <div v-for="item in configList" :key="item.id" class="assign-card">
            <div class="card-head">
              <van-checkbox v-if="canRemove" class="card-check" :model-value="selectedIds.includes(item.id)"
                shape="square" @click.stop="toggleSelect(item)" />
              <span class="card-name">{{ item.name }}</span>
              <van-button v-hasPermi="['flow:assign:edit']" size="small" round plain type="primary" class="edit-btn"
                @click="handleUpdate(item)">修改</van-button>
            </div>
            <div class="card-sql">{{ item.sqlContent }}</div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(item.createTime) }}</span>
            </div>
            <div v-if="item.remark" class="card-remark">备注：{{ item.remark }}</div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && configList.length === 0" description="暂无SQL配置" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && configList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['flow:assign:add']" type="primary" round block icon="plus" class="bar-btn"
        @click="handleAdd">新增SQL配置</van-button>
      <van-button v-hasPermi="['flow:assign:remove']" round block :disabled="selectedIds.length === 0"
        class="bar-btn danger" @click="handleBatchDelete">删除</van-button>
    </div>

    <!-- 新增 / 修改配置 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handlePopupClosed">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="closeForm" />
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.name" label="配置名称" placeholder="请输入配置名称，如：查询部门主管" maxlength="200"
                required :rules="[{ required: true, message: '配置名称不能为空' }]" />
              <van-field v-model="form.sqlContent" type="textarea" rows="6" autosize label="SQL内容"
                placeholder="请输入自定义SQL，支持占位符：{startUserId}、{currentApproverId}、{businessId}" maxlength="2000"
                show-word-limit required :rules="[{ required: true, message: 'SQL内容不能为空' }]" />
              <van-field v-model="form.remark" type="textarea" rows="2" autosize label="备注" placeholder="备注信息"
                maxlength="500" show-word-limit />
            </van-cell-group>
          </van-form>

          <!-- 占位符说明 -->
          <div class="tips-card">
            <div class="tips-title">占位符说明</div>
            <div class="tips-item">
              <span class="tips-key">{startUserId}</span>
              <span class="tips-text">流程发起者编号</span>
            </div>
            <div class="tips-item">
              <span class="tips-key">{currentApproverId}</span>
              <span class="tips-text">当前审核人编号</span>
            </div>
            <div class="tips-item">
              <span class="tips-key">{businessId}</span>
              <span class="tips-text">审核数据编号</span>
            </div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block class="footer-btn" @click="closeForm">取消</van-button>
          <van-button type="primary" round block class="footer-btn" :loading="submitting"
            @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileFlowAssign">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listSqlConfig, getSqlConfig, addSqlConfig, updateSqlConfig, delSqlConfig } from '@/api/flow/assign'
import { checkPermi } from '@/utils/permission'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()

const loading = ref(true)
const refreshing = ref(false)
const submitting = ref(false)
const configList = ref([])
const total = ref(0)
const pageSize = 10
const selectedIds = ref([])

/** 是否具备批量删除权限（数据驱动的列表操作需用 checkPermi 判断） */
const canRemove = computed(() => checkPermi(['flow:assign:remove']))

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  name: undefined
})

const open = ref(false)
const title = ref('')
const formRef = ref(null)

const form = reactive({
  id: null,
  name: '',
  sqlContent: '',
  remark: ''
})

const hasMore = computed(() => configList.value.length < total.value)

/** 分页查询配置列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = { ...queryParams }
  if (params.name === '') params.name = undefined
  listSqlConfig(params).then(res => {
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

/** 搜索按钮操作 */
function handleQuery() {
  selectedIds.value = []
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  selectedIds.value = []
  getList(true)
}

function formatTime(time) {
  return time ? String(time).substring(0, 16) : ''
}

/** 表单重置 */
function resetForm() {
  form.id = null
  form.name = ''
  form.sqlContent = ''
  form.remark = ''
}

/** 新增按钮操作 */
function handleAdd() {
  resetForm()
  title.value = '新增SQL配置'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  resetForm()
  getSqlConfig(row.id).then(res => {
    const data = res.data || {}
    form.id = data.id
    form.name = data.name
    form.sqlContent = data.sqlContent
    form.remark = data.remark
    title.value = '修改SQL配置'
    open.value = true
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate().then(() => {
    const data = {
      id: form.id,
      name: form.name,
      sqlContent: form.sqlContent,
      remark: form.remark
    }
    submitting.value = true
    const request = data.id != null ? updateSqlConfig(data) : addSqlConfig(data)
    request.then(() => {
      showSuccessToast(data.id != null ? '修改成功' : '新增成功')
      open.value = false
    }).catch(() => {
      submitting.value = false
    })
  }).catch(() => {})
}

/** 弹层关闭后刷新列表 */
function handlePopupClosed() {
  submitting.value = false
  resetForm()
  selectedIds.value = []
  getList(true)
}

/** 取消按钮 / 右上角关闭按钮 */
function closeForm() {
  open.value = false
}

/** 选择 / 取消选择一条配置 */
function toggleSelect(row) {
  const index = selectedIds.value.indexOf(row.id)
  if (index > -1) {
    selectedIds.value.splice(index, 1)
  } else {
    selectedIds.value.push(row.id)
  }
}

/** 删除按钮操作（含批量选中） */
function handleDelete(ids) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除该SQL配置？'
  }).then(() => {
    return delSqlConfig(ids)
  }).then(() => {
    selectedIds.value = []
    getList(true)
    showSuccessToast('删除成功')
  }).catch(() => {})
}

/** 批量删除按钮操作 */
function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    showToast('请先选择要删除的配置')
    return
  }
  handleDelete(selectedIds.value.join(','))
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.assign-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.assign-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.assign-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .card-check {
      flex-shrink: 0;
      padding: 12px 2px 12px 0;
      min-height: 44px;
      display: flex;
      align-items: center;
    }

    .card-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .edit-btn {
      flex-shrink: 0;
      min-height: 36px;
      padding: 0 12px;
      font-size: 12px;
    }
  }

  .card-sql {
    margin-top: 8px;
    padding: 8px 10px;
    border-radius: 10px;
    background: #F1F5F9;
    color: #334155;
    font-size: 12px;
    line-height: 1.6;
    word-break: break-all;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
    overflow: hidden;
  }

  .card-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }
  }

  .card-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #64748B;
    line-height: 1.6;
    word-break: break-all;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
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

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -2px 10px rgba(15, 23, 42, 0.06);

  .bar-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 14px;

    &.danger {
      color: #EF4444;
      border-color: #EF4444;
    }

    &.van-button--disabled {
      color: #94A3B8;
      border-color: #E2E8F0;
    }
  }
}

.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;

  .panel-header {
    position: relative;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    height: 52px;
    padding: 0 16px;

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
      position: absolute;
      right: 12px;
      padding: 12px;
      color: #94A3B8;
    }
  }

  .panel-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 12px 12px;

    :deep(.van-cell-group) {
      border-radius: 12px;
      overflow: hidden;
    }

    :deep(.van-field__label) {
      font-size: 13px;
      color: #334155;
    }

    :deep(.van-field__control) {
      font-size: 14px;
      color: #0F172A;
    }
  }

  .panel-footer {
    flex-shrink: 0;
    display: flex;
    flex-wrap: nowrap;
    gap: 10px;
    padding: 10px 12px;
    padding-bottom: calc(10px + env(safe-area-inset-bottom));
    box-shadow: 0 -2px 10px rgba(15, 23, 42, 0.06);

    .footer-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      font-size: 14px;
    }
  }
}

.tips-card {
  margin-top: 12px;
  padding: 12px;
  border-radius: 12px;
  background: #F1F5F9;

  .tips-title {
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 600;
    color: #334155;
  }

  .tips-item {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    margin-top: 6px;
  }

  .tips-key {
    flex-shrink: 0;
    padding: 2px 8px;
    border-radius: 6px;
    background: #fff;
    font-size: 12px;
    line-height: 1.6;
    color: #3B82F6;
    word-break: break-all;
  }

  .tips-text {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    line-height: 1.9;
    color: #64748B;
  }
}

@media (max-width: 360px) {
  .assign-card .card-head .edit-btn {
    padding: 0 8px;
  }

  .action-bar,
  .form-panel .panel-footer {
    gap: 6px;
  }
}
</style>
