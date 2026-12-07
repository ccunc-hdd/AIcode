<template>
  <van-popup v-model:show="visible" position="bottom" round :style="{ height: '80%' }" @closed="handleClosed">
    <div class="select-user-panel">
      <div class="panel-header" @touchstart="panelSwipe.start" @touchmove="panelSwipe.move" @touchend="panelSwipe.end">
        <span class="drag-indicator"></span>
        <h3>选择用户</h3>
        <van-icon name="cross" size="18" @click="closePanel" />
      </div>

      <div class="search-box">
        <van-field v-model="queryParams.userName" placeholder="请输入用户名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.phonenumber" placeholder="请输入手机号码" type="tel" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round block size="small" class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <div class="select-bar">
        <span class="select-count">已选 {{ selectedIds.length }} 人</span>
        <span v-if="selectedIds.length > 0" class="select-clear" @click="clearSelection">清空</span>
      </div>

      <div class="panel-body">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <div class="user-list">
            <div v-for="user in userList" :key="user.id" class="user-card" :class="{ selected: isSelected(user.id) }"
              @click="toggleSelect(user)">
              <div class="user-head">
                <span class="user-name">{{ user.userName }}</span>
                <van-tag plain :type="getStatusTagType(user.status)">{{ getStatusLabel(user.status) }}</van-tag>
                <van-icon class="user-check" :class="{ checked: isSelected(user.id) }"
                  :name="isSelected(user.id) ? 'checked' : 'circle'" />
              </div>
              <div class="user-nickname">昵称：{{ user.nickName || '未填写' }}</div>
              <div class="user-meta">
                <span class="meta-item"><van-icon name="envelop-o" /> {{ user.email || '未填写' }}</span>
                <span class="meta-item"><van-icon name="phone-o" /> {{ user.phonenumber || '未填写' }}</span>
              </div>
            </div>

            <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
            <van-empty v-if="!loading && userList.length === 0" description="暂无可分配用户" />
            <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
            <div v-if="!hasMore && !loading && userList.length > 0" class="list-end">共 {{ total }} 条数据</div>
          </div>
        </van-pull-refresh>
      </div>

      <div class="panel-footer">
        <van-button round block plain class="footer-btn" @click="closePanel">取消</van-button>
        <van-button round block type="primary" class="footer-btn" :loading="submitLoading" @click="handleSelectUser">
          确定
        </van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup name="MobileRoleSelectUser">
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import { unallocatedUserList, authUserSelectAll } from '@/api/system/role'

const emit = defineEmits(['ok', 'success', 'close'])

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const visible = ref(false)
const loading = ref(false)
const refreshing = ref(false)
const submitLoading = ref(false)
const total = ref(0)
const userList = ref([])
const selectedIds = ref([])
const currentRoleId = ref()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  roleId: undefined,
  userName: undefined,
  phonenumber: undefined
})

const hasMore = computed(() => userList.value.length < total.value)

/** 打开弹层，记录父组件传入的角色 ID */
function open(roleId) {
  currentRoleId.value = roleId
  queryParams.roleId = roleId
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.phonenumber = undefined
  userList.value = []
  total.value = 0
  selectedIds.value = []
  getList()
  visible.value = true
}

/** 查询未授权用户列表 */
function getList() {
  loading.value = true
  unallocatedUserList(queryParams).then(res => {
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

function handleQuery() {
  queryParams.pageNum = 1
  selectedIds.value = []
  getList()
}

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

function isSelected(userId) {
  return selectedIds.value.indexOf(userId) > -1
}

function toggleSelect(user) {
  selectedIds.value = isSelected(user.id)
    ? selectedIds.value.filter(id => id !== user.id)
    : [...selectedIds.value, user.id]
}

function clearSelection() {
  selectedIds.value = []
  showToast('已清空选择')
}

function getStatusLabel(value) {
  const dict = (sys_normal_disable.value || []).find(item => item.value === value)
  return dict ? dict.label : '未知'
}

function getStatusTagType(value) {
  return value === '0' ? 'success' : 'danger'
}

/** 选择授权用户 */
function handleSelectUser() {
  const uIds = selectedIds.value.join(',')
  if (uIds === '') {
    showToast('请选择要分配的用户')
    return
  }
  submitLoading.value = true
  authUserSelectAll({ id: currentRoleId.value, userIds: uIds }).then(res => {
    showSuccessToast((res && res.msg) || '分配成功')
    submitLoading.value = false
    visible.value = false
    emit('ok')
    emit('success')
  }).catch(() => {
    submitLoading.value = false
  })
}

function closePanel() {
  visible.value = false
}

/** 弹层关闭后清理数据，并通知弹层场景的父级 */
function handleClosed() {
  userList.value = []
  total.value = 0
  selectedIds.value = []
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.phonenumber = undefined
  loading.value = false
  refreshing.value = false
  submitLoading.value = false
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

const panelSwipe = createSwipeClose(closePanel)

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.select-user-panel {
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
  height: 52px;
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

  h3 {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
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

.search-box {
  margin: 12px 12px 0;
  padding: 8px 12px 12px;
  background: #fff;
  border-radius: 16px;
  flex-shrink: 0;

  .search-field {
    min-height: 44px;
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
      min-width: 0;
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

.select-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 4px 16px 0;
  flex-shrink: 0;
  min-width: 0;

  .select-count {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    color: #64748B;
  }

  .select-clear {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 8px;
    font-size: 13px;
    color: #3B82F6;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 12px 12px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.user-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.user-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;
  border: 1px solid transparent;

  &.selected {
    border-color: #3B82F6;
    background: #EFF6FF;
  }

  .user-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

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

    .van-tag {
      flex-shrink: 0;
    }

    .user-check {
      flex-shrink: 0;
      font-size: 20px;
      color: #CBD5E1;

      &.checked {
        color: #3B82F6;
      }
    }
  }

  .user-nickname {
    margin-top: 6px;
    font-size: 12px;
    color: #64748B;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .user-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      max-width: 100%;
      word-break: break-all;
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
