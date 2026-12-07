<template>
  <van-popup v-model:show="show" position="bottom" round :style="{ height: '85%' }" teleport="body" @open="handleOpen"
    @closed="handleClosed">
    <div class="user-picker-panel">
      <!-- 顶部：标题 + 关闭按钮；头部区域支持下滑手势关闭弹层 -->
      <mobile-page-header class="picker-header" :title="title" :show-back="false" @touchstart="panelSwipe.start"
        @touchmove="panelSwipe.move" @touchend="panelSwipe.end">
        <template #right>
          <van-icon name="cross" size="18" @click="closePanel" />
        </template>
      </mobile-page-header>

      <!-- 搜索：用户姓名 / 用户账号 -->
      <div class="search-box">
        <van-field v-model="queryParams.nickName" placeholder="用户姓名" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.userName" placeholder="用户账号" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">搜索</van-button>
          <van-button round block size="small" class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <!-- 部门筛选入口（部门树不常驻，点击从左侧抽屉弹出） -->
      <div class="dept-bar">
        <span class="dept-current" @click="openDeptDrawer">
          <van-icon name="cluster-o" />
          <span class="dept-current__text">{{ currentDeptLabel }}</span>
          <van-icon name="arrow-down" size="12" />
        </span>
        <span class="dept-count">已选择（{{ selectedUsers.length }}）</span>
      </div>

      <!-- 已选用户：可逐个移除，与电脑版已选面板口径一致 -->
      <div v-if="selectedUsers.length > 0" class="selected-bar">
        <span v-for="user in selectedUsers" :key="user.id" class="selected-chip">
          {{ user.nickName || user.userName }}
          <van-icon name="cross" @click="removeUser(user.id)" />
        </span>
      </div>

      <div class="panel-body">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
          <div class="user-list">
            <div v-for="user in userList" :key="user.id" class="user-card" :class="{ selected: isSelected(user.id) }"
              @click="toggleUser(user)">
              <van-checkbox class="user-checkbox" :model-value="isSelected(user.id)" checked-color="#3B82F6"
                @click.stop="toggleUser(user)" />
              <div class="user-info">
                <div class="user-head">
                  <span class="user-nick">{{ user.nickName || user.userName }}</span>
                </div>
                <div class="user-meta">
                  <span class="meta-item"><van-icon name="user-o" /> {{ user.userName }}</span>
                  <span v-if="getDeptName(user)" class="meta-item">
                    <van-icon name="cluster-o" /> {{ getDeptName(user) }}
                  </span>
                </div>
              </div>
            </div>

            <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
            <van-empty v-if="!loading && userList.length === 0" description="暂无用户数据" />
            <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
            <div v-if="!hasMore && !loading && userList.length > 0" class="list-end">共 {{ total }} 条数据</div>
          </div>
        </van-pull-refresh>
      </div>

      <div class="panel-footer">
        <van-button round block plain class="footer-btn" @click="closePanel">取消</van-button>
        <van-button round block type="primary" class="footer-btn" @click="submitSelect">确定</van-button>
      </div>
    </div>

    <!-- 部门树筛选抽屉 -->
    <van-popup v-model:show="deptDrawerVisible" position="left" round :style="{ width: '78%' }" teleport="body">
      <div class="dept-drawer">
        <div class="drawer-header">
          <h3>部门筛选</h3>
          <van-icon name="cross" size="18" @click="deptDrawerVisible = false" />
        </div>
        <van-search v-model="deptName" placeholder="请输入部门名称" shape="round" />
        <div class="dept-list">
          <div class="dept-item" :class="{ active: queryParams.deptId === undefined }" @click="handleDeptSelect(null)">
            全部部门
          </div>
          <div v-for="dept in filteredDeptList" :key="dept.id" class="dept-item"
            :class="{ active: String(queryParams.deptId) === String(dept.id) }"
            :style="{ paddingLeft: 12 + dept.depth * 14 + 'px' }" @click="handleDeptSelect(dept.id)">
            {{ dept.label }}
          </div>
          <van-empty v-if="filteredDeptList.length === 0" description="暂无部门数据" />
        </div>
      </div>
    </van-popup>
  </van-popup>
</template>

<script setup name="AppUserPicker">
import { ref, reactive, computed } from 'vue'
import { showToast } from 'vant'
import { listUser, deptTreeSelect } from '@/api/system/user'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const props = defineProps({
  modelValue: Boolean,
  title: {
    type: String,
    default: '选择用户'
  },
  multiple: {
    type: Boolean,
    default: false
  },
  /** 初始已选用户 [{ id, userName, nickName }] */
  modelUsers: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

/** 弹层显隐：与父页面 v-model 双向同步，遮罩点击等关闭路径同样生效 */
const show = computed({
  get: () => !!props.modelValue,
  set: value => emit('update:modelValue', value)
})

const loading = ref(false)
const refreshing = ref(false)
const total = ref(0)
const userList = ref([])
const deptList = ref([])
const deptName = ref('')
const deptDrawerVisible = ref(false)
const selectedUsers = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  userName: undefined,
  nickName: undefined,
  status: '0',
  deptId: undefined
})

const hasMore = computed(() => userList.value.length < total.value)

const currentDeptLabel = computed(() => {
  if (queryParams.deptId === undefined || queryParams.deptId === null) {
    return '全部部门'
  }
  const dept = deptList.value.find(item => String(item.id) === String(queryParams.deptId))
  return dept ? dept.label : '全部部门'
})

/** 部门名称过滤，与电脑版树 filter-node-method 一致：按 label 包含匹配 */
const filteredDeptList = computed(() => {
  const keyword = (deptName.value || '').trim()
  if (!keyword) {
    return deptList.value
  }
  return deptList.value.filter(dept => dept.label.indexOf(keyword) !== -1)
})

function isSelected(id) {
  return selectedUsers.value.some(u => String(u.id) === String(id))
}

function getDeptName(user) {
  return (user.dept && user.dept.deptName) || ''
}

/** 打开弹层时初始化，与电脑版 @open 口径一致 */
function handleOpen() {
  selectedUsers.value = (props.modelUsers || []).map(u => ({ ...u }))
  deptName.value = ''
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.nickName = undefined
  queryParams.deptId = undefined
  userList.value = []
  total.value = 0
  getDeptTree()
  getList()
}

/** 弹层关闭后清空状态，等价保留电脑版 destroy-on-close 的重置效果 */
function handleClosed() {
  userList.value = []
  total.value = 0
  selectedUsers.value = []
  deptList.value = []
  deptName.value = ''
  deptDrawerVisible.value = false
  queryParams.pageNum = 1
  queryParams.userName = undefined
  queryParams.nickName = undefined
  queryParams.deptId = undefined
  loading.value = false
  refreshing.value = false
}

/** 查询部门树结构 */
function getDeptTree() {
  deptTreeSelect().then(res => {
    deptList.value = flattenDeptTree(res.data || [])
  }).catch(() => {
    deptList.value = []
  })
}

/** 部门树拍平为带层级的列表，供抽屉内缩进展示 */
function flattenDeptTree(nodes, depth = 0) {
  const result = []
  ;(nodes || []).forEach(node => {
    result.push({ id: node.id, label: node.label, depth })
    flattenDeptTree(node.children, depth + 1).forEach(item => result.push(item))
  })
  return result
}

/** 查询用户列表 */
function getList() {
  loading.value = true
  listUser(queryParams).then(res => {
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
  getList()
}

function resetQuery() {
  queryParams.userName = undefined
  queryParams.nickName = undefined
  queryParams.deptId = undefined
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

/** 打开部门抽屉 */
function openDeptDrawer() {
  deptDrawerVisible.value = true
}

/** 选择部门后按真实字段 deptId 过滤 */
function handleDeptSelect(deptId) {
  queryParams.deptId = deptId === null ? undefined : deptId
  deptDrawerVisible.value = false
  handleQuery()
}

/** 勾选 / 取消勾选用户，多选与单选语义与电脑版一致 */
function toggleUser(row) {
  const exists = isSelected(row.id)
  if (props.multiple) {
    if (exists) {
      selectedUsers.value = selectedUsers.value.filter(u => String(u.id) !== String(row.id))
    } else {
      selectedUsers.value.push({
        id: row.id,
        userName: row.userName,
        nickName: row.nickName
      })
    }
  } else {
    selectedUsers.value = exists ? [] : [{
      id: row.id,
      userName: row.userName,
      nickName: row.nickName
    }]
  }
}

function removeUser(id) {
  selectedUsers.value = selectedUsers.value.filter(u => String(u.id) !== String(id))
}

function submitSelect() {
  if (!props.multiple && selectedUsers.value.length === 0) {
    showToast('请选择用户')
    return
  }
  if (!props.multiple && selectedUsers.value.length > 1) {
    showToast('只能选择一个用户')
    return
  }
  emit('confirm', selectedUsers.value.map(u => ({ ...u })))
  closePanel()
}

function closePanel() {
  show.value = false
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
</script>

<style lang="scss" scoped>
.user-picker-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.picker-header {
  flex-shrink: 0;

  :deep(.van-icon) {
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
  }
}

.search-box {
  flex-shrink: 0;
  margin: 12px 12px 0;
  padding: 8px 12px 12px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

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
    flex-wrap: nowrap;
    gap: 10px;
    margin-top: 6px;

    .search-btn {
      flex: 1;
      min-height: 44px;
    }
  }
}

.dept-bar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: nowrap;
  gap: 8px;
  margin: 10px 12px 0;
  padding: 0 12px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .dept-current {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    min-width: 0;
    font-size: 13px;
    color: #3B82F6;

    .dept-current__text {
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .dept-count {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }
}

.selected-bar {
  flex-shrink: 0;
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 10px 12px 0;
  -webkit-overflow-scrolling: touch;

  .selected-chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 32px;
    padding: 0 10px;
    border-radius: 16px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 12px;
    white-space: nowrap;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 10px 12px 12px;
  min-width: 0;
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
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 44px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid transparent;
  min-width: 0;

  &.selected {
    border-color: #3B82F6;
    background: #EFF6FF;
  }

  .user-checkbox {
    flex-shrink: 0;
  }

  .user-info {
    flex: 1;
    min-width: 0;
  }

  .user-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .user-nick {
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
    margin-top: 4px;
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
  flex-shrink: 0;
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}

.dept-drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .drawer-header {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    height: 52px;
    padding: 0 16px;
    background: #fff;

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

  .dept-list {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 4px 0 12px;
    min-width: 0;
  }

  .dept-item {
    display: flex;
    align-items: center;
    min-height: 44px;
    padding-right: 12px;
    font-size: 14px;
    color: #334155;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.active {
      color: #3B82F6;
      font-weight: 600;
      background: #EFF6FF;
    }
  }
}
</style>
