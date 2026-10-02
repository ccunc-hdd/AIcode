<template>
  <div class="post-page">
    <mobile-page-header title="岗位管理" />

    <div class="page-body">
      <div class="search-box">
        <van-field v-model="queryParams.postCode" placeholder="请输入岗位编码" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.postName" placeholder="请输入岗位名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">查询</van-button>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="post-list">
          <div v-for="post in postList" :key="post.id" class="post-card" :class="{ selected: isSelected(post) }"
            @click="handleCardClick(post)">
            <div class="post-head">
              <span class="post-name">{{ post.postName }}</span>
              <van-tag plain :type="getStatusTagType(post.status)">{{ getStatusLabel(post.status) }}</van-tag>
            </div>
            <div class="post-meta">
              <span class="meta-item"><van-icon name="label-o" /> {{ post.postCode }}</span>
              <span class="meta-item"><van-icon name="sort" /> 排序 {{ post.postSort ?? 0 }}</span>
            </div>
            <div v-if="post.remark" class="post-remark">{{ post.remark }}</div>
            <div class="post-foot">
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(post.createTime) }}</span>
              <span class="pick-hint">
                <van-icon :name="isSelected(post) ? 'checked' : 'circle'" /> 修改
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && postList.length === 0" description="暂无岗位数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && postList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:post:add']" type="primary" size="small" round icon="plus" class="add-btn"
        @click="handleAdd">添加</van-button>
      <van-button v-hasPermi="['system:post:edit']" size="small" round icon="edit" class="icon-btn"
        :class="{ disabled: selectedIds.length !== 1 }" @click="handleUpdate" />
      <van-button v-hasPermi="['system:post:remove']" size="small" round icon="delete-o" class="icon-btn danger"
        :class="{ disabled: selectedIds.length === 0 }" @click="handleDelete" />
    </div>

    <!-- 新增 / 修改岗位 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="getList">
      <div class="form-panel">
        <div class="panel-header">
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="postFormRef" class="post-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.postName" label="岗位名称" placeholder="请输入岗位名称" maxlength="50" required
                :rules="[{ required: true, message: '岗位名称不能为空' }]" />
              <van-field v-model="form.postCode" label="岗位编码" placeholder="请输入岗位编码" maxlength="64" required
                :rules="[{ required: true, message: '岗位编码不能为空' }]" />
              <van-field label="岗位顺序" required :rules="[{ required: true, message: '岗位顺序不能为空' }]">
                <template #input>
                  <van-stepper v-model="form.postSort" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field label="岗位状态" required>
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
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

<script setup name="MobilePost">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listPost, addPost, delPost, getPost, updatePost } from '@/api/system/post'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const postList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const selectedIds = ref([])
const postFormRef = ref(null)

const open = ref(false)
const saving = ref(false)
const title = ref('')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  postCode: undefined,
  postName: undefined,
  status: undefined
})

const form = ref({})

const hasMore = computed(() => postList.value.length < total.value)

/** 查询岗位列表 */
function getList() {
  loading.value = true
  listPost(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    postList.value = queryParams.pageNum === 1 ? rows : [...postList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  selectedIds.value = []
  getList()
}

/** 状态筛选 */
function setStatus(status) {
  queryParams.status = status
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.pageNum = 1
  selectedIds.value = []
  getList()
}

function isSelected(post) {
  return selectedIds.value.indexOf(post.id) > -1
}

/** 卡片点击：未勾选时直接修改，已勾选时切换勾选状态（供批量删除） */
function handleCardClick(post) {
  if (selectedIds.value.length === 0) {
    handleUpdate(post)
    return
  }
  const index = selectedIds.value.indexOf(post.id)
  if (index > -1) {
    selectedIds.value.splice(index, 1)
  } else {
    selectedIds.value.push(post.id)
  }
}

/** 字典取值 */
function findDict(list, value) {
  return list.find(item => item.value === value)
}

function getStatusLabel(value) {
  const dict = findDict(sys_normal_disable.value, value)
  return dict ? dict.label : '未知'
}

function getStatusTagType(value) {
  return value === '0' ? 'success' : 'danger'
}

function formatTime(time) {
  return time ? time.substring(0, 16) : '-'
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    postCode: undefined,
    postName: undefined,
    postSort: 0,
    status: '0',
    remark: undefined
  }
  postFormRef.value && postFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加岗位'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  const id = row ? row.id : (selectedIds.value.length === 1 ? selectedIds.value[0] : undefined)
  if (!id) {
    showToast('请选择一条岗位数据')
    return
  }
  reset()
  getPost(id).then(res => {
    form.value = { ...res.data, postSort: Number(res.data.postSort) || 0 }
    title.value = '修改岗位'
    open.value = true
  }).catch(() => {
    showToast('岗位数据加载失败')
  })
}

/** 提交按钮 */
function submitForm() {
  postFormRef.value.validate().then(() => {
    saving.value = true
    const data = { ...form.value, postSort: Number(form.value.postSort) || 0 }
    const request = data.id != undefined ? updatePost(data) : addPost(data)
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

/** 删除按钮操作 */
function handleDelete() {
  if (selectedIds.value.length === 0) {
    showToast('请选择要删除的岗位数据')
    return
  }
  const deleteIds = selectedIds.value.join(',')
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除岗位编号为"' + deleteIds + '"的数据项？'
  }).then(() => {
    return delPost(deleteIds)
  }).then(() => {
    showSuccessToast('删除成功')
    selectedIds.value = []
    getList()
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.post-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-btn {
    min-height: 44px;
    margin-top: 6px;
  }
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
    min-height: 36px;
    padding: 0 14px;
    border-radius: 18px;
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

.post-list {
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

.post-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;

  &.selected {
    border-color: #3B82F6;
  }

  .post-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .post-name {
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

  .post-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
  }

  .post-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .post-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .pick-hint {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      min-height: 24px;
      color: #3B82F6;
    }
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-width: 0;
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
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }

  .icon-btn {
    width: 44px;
    min-height: 44px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;

    &.danger {
      color: #EF4444;
      border-color: #FECACA;
      background: #FEF2F2;
    }

    &.disabled {
      opacity: 0.45;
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
  padding: 12px 0;

  .post-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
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
