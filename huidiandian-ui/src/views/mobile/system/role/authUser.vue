<template>
  <van-popup v-model:show="visible" position="bottom" round :style="{ height: '90%' }" @closed="handleClosed">
    <div class="auth-page">
      <div class="panel-header" @touchstart="swipeClose.start" @touchmove="swipeClose.move" @touchend="swipeClose.end">
        <span class="drag-indicator"></span>
        <div class="header-main">
          <h3>分配用户</h3>
          <span class="header-role">{{ roleTitle }}</span>
        </div>
        <van-icon name="cross" size="18" @click="closePanel" />
      </div>

      <div class="panel-body">
        <!-- 搜索区 -->
        <div class="search-box">
          <van-field v-model="queryParams.userName" placeholder="请输入用户名称" clearable class="search-field"
            @keyup.enter="handleQuery" />
          <van-field v-model="queryParams.phonenumber" placeholder="请输入手机号码" clearable class="search-field"
            @keyup.enter="handleQuery" />
          <div class="search-actions">
            <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">查询</van-button>
            <van-button round block size="small" class="search-btn" @click="resetQuery">重置</van-button>
          </div>
        </div>

        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <van-checkbox-group v-model="selectedIds" class="user-list">
            <div v-for="user in userList" :key="user.id" class="user-card" :class="{ selectable: multiSelect }"
              @click="handleCardClick(user)">
              <div class="user-head">
                <van-checkbox v-if="multiSelect" :name="user.id" shape="square" class="user-check" @click.stop />
                <span class="user-name">{{ user.userName }}</span>
                <van-tag plain :type="getStatusTagType(user.status)">{{ getStatusLabel(user.status) }}</van-tag>
              </div>
              <div class="user-meta">
                <span class="meta-item"><van-icon name="user-o" /> {{ user.nickName || '-' }}</span>
                <span class="meta-item"><van-icon name="phone-o" /> {{ user.phonenumber || '-' }}</span>
              </div>
              <div class="user-meta">
                <span class="meta-item"><van-icon name="envelop-o" /> {{ user.email || '-' }}</span>
              </div>
              <div class="user-meta">
                <span class="meta-item"><van-icon name="clock-o" /> {{ proxy.parseTime(user.createTime) }}</span>
              </div>
              <div class="user-foot">
                <van-button v-hasPermi="['system:role:remove']" size="small" round class="op-btn danger"
                  @click.stop="cancelAuthUser(user)">取消授权</van-button>
              </div>
            </div>
          </van-checkbox-group>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && userList.length === 0" description="暂无已授权用户" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && userList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </van-pull-refresh>
      </div>

      <!-- 底部固定操作条 -->
      <div v-if="!multiSelect" class="panel-footer">
        <van-button v-hasPermi="['system:role:add']" round block type="primary" class="footer-btn"
          @click="openSelectUser">添加用户</van-button>
        <van-button round block plain class="footer-btn" @click="toggleMultiSelect">多选</van-button>
        <van-button round block plain class="footer-btn" @click="closePanel">关闭</van-button>
      </div>
      <div v-else class="panel-footer multi">
        <div class="footer-row">
          <span class="footer-hint">已选 {{ selectedIds.length }} 人</span>
          <van-button round plain class="exit-btn" @click="toggleMultiSelect">退出多选</van-button>
        </div>
        <van-button v-hasPermi="['system:role:remove']" round block type="danger" class="footer-btn"
          :disabled="selectedIds.length === 0" :loading="batchLoading" @click="cancelAuthUserAll">批量取消授权</van-button>
      </div>
    </div>

    <!-- 添加用户（未授权用户列表）弹层 -->
    <select-user ref="selectUserRef" @ok="handleQuery" />
  </van-popup>
</template>

<script setup name="MobileRoleAuthUser">
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { showSuccessToast, showConfirmDialog } from 'vant'
import { allocatedUserList, authUserCancel, authUserCancelAll } from '@/api/system/role'
import SelectUser from '@/views/mobile/system/role/selectUser.vue'

const emit = defineEmits(['success', 'close'])

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const visible = ref(false)
const loading = ref(false)
const refreshing = ref(false)
const batchLoading = ref(false)
const multiSelect = ref(false)
const currentRoleId = ref()
const currentRoleName = ref('')
const userList = ref([])
const selectedIds = ref([])
const total = ref(0)
const selectUserRef = ref(null)

/** 查询参数与 PC 版逐字一致 */
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  roleId: undefined,
  userName: undefined,
  phonenumber: undefined
})

const roleTitle = computed(() => currentRoleName.value || (currentRoleId.value != undefined ? `角色 ${currentRoleId.value}` : '角色'))

const hasMore = computed(() => userList.value.length < total.value)

/** 查询已授权用户列表 */
function getList() {
  loading.value = true
  allocatedUserList(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    userList.value = queryParams.pageNum === 1 ? rows : [...userList.value, ...rows]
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
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.userName = undefined
  queryParams.phonenumber = undefined
  handleQuery()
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

function getStatusLabel(value) {
  const dict = sys_normal_disable.value.find(item => item.value === value)
  return dict ? dict.label : '未知'
}

function getStatusTagType(value) {
  return value === '0' ? 'success' : 'danger'
}

/** 多选模式切换，退出时清空选中集合 */
function toggleMultiSelect() {
  multiSelect.value = !multiSelect.value
  selectedIds.value = []
}

/** 多选模式下点击卡片即勾选/取消勾选 */
function handleCardClick(user) {
  if (!multiSelect.value) {
    return
  }
  const id = user.id
  selectedIds.value = selectedIds.value.indexOf(id) > -1
    ? selectedIds.value.filter(item => item !== id)
    : [...selectedIds.value, id]
}

/** 取消授权按钮操作 */
function cancelAuthUser(user) {
  showConfirmDialog({
    title: '取消授权',
    message: '确认要取消该用户"' + user.userName + '"角色吗？'
  }).then(() => {
    return authUserCancel({ userId: user.id, roleId: queryParams.roleId })
  }).then(() => {
    showSuccessToast('取消授权成功')
    getList()
  }).catch(() => {})
}

/** 批量取消授权按钮操作 */
function cancelAuthUserAll() {
  const uIds = selectedIds.value.join(',')
  showConfirmDialog({
    title: '批量取消授权',
    message: '是否取消选中用户授权数据项?'
  }).then(() => {
    batchLoading.value = true
    return authUserCancelAll({ id: queryParams.roleId, userIds: uIds })
  }).then(() => {
    batchLoading.value = false
    showSuccessToast('取消授权成功')
    multiSelect.value = false
    selectedIds.value = []
    getList()
  }).catch(() => {
    batchLoading.value = false
  })
}

/** 打开添加用户子弹层（子组件约定 open(roleId)，@ok 后刷新本列表） */
function openSelectUser() {
  selectUserRef.value?.open(currentRoleId.value)
}

/** 关闭面板 */
function closePanel() {
  visible.value = false
}

/** 弹层关闭后清理数据并通知父级 */
function handleClosed() {
  userList.value = []
  selectedIds.value = []
  total.value = 0
  multiSelect.value = false
  loading.value = false
  refreshing.value = false
  batchLoading.value = false
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.phonenumber = undefined
  emit('success')
  emit('close')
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

const swipeClose = createSwipeClose(closePanel)

/** 打开面板 */
function open(roleId, roleName) {
  currentRoleId.value = roleId
  currentRoleName.value = roleName || ''
  queryParams.roleId = roleId
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.phonenumber = undefined
  userList.value = []
  selectedIds.value = []
  total.value = 0
  multiSelect.value = false
  getList()
  visible.value = true
}

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.auth-page {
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
  min-height: 52px;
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

  .header-main {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: baseline;
    gap: 8px;

    h3 {
      flex-shrink: 0;
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
    }

    .header-role {
      flex: 1;
      min-width: 0;
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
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
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;
  min-width: 0;

  .search-field {
    min-height: 44px;
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 6px;

    .search-btn {
      flex: 1;
      min-height: 44px;
    }
  }
}

.user-list {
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

.user-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  &.selectable {
    border: 1px solid #BFDBFE;
  }

  .user-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .user-check {
      flex-shrink: 0;
    }

    .user-name {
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

  .user-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      max-width: 100%;
      word-break: break-all;
    }
  }

  .user-foot {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .op-btn {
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

/* 底部固定操作条 */
.panel-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  &.multi {
    flex-direction: column;
    align-items: stretch;
    gap: 8px;
  }

  .footer-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    min-width: 0;
  }

  .footer-hint {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }

  .exit-btn {
    flex-shrink: 0;
    min-height: 44px;
    padding: 0 16px;
    font-size: 13px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;
  }

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 13px;
  }
}
</style>
