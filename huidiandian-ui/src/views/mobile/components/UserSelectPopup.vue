<template>
  <van-popup :show="show" position="bottom" round :style="{ height: '85%' }" teleport="body"
    @update:show="(v) => emit('update:show', v)">
    <div class="user-select-popup">
      <!-- 头部 -->
      <div class="popup-header">
        <h3>{{ title }}</h3>
        <van-icon name="cross" size="18" @click="handleClose" />
      </div>

      <!-- 已选人员 -->
      <div v-if="selectedUsers.length > 0" class="selected-bar">
        <span v-for="user in selectedUsers" :key="user.id" class="selected-chip">
          {{ user.name }}
          <van-icon name="cross" @click="removeSelected(user.id)" />
        </span>
      </div>

      <!-- 搜索 -->
      <van-search v-model="keyword" placeholder="搜索人员名称" shape="round" background="#fff"
        @search="handleSearch" @clear="handleSearch" />

      <!-- 部门筛选 -->
      <div class="dept-chips">
        <span class="dept-chip" :class="{ active: activeDeptId === null }" @click="selectDept(null)">全部</span>
        <span v-for="dept in depts" :key="dept.id" class="dept-chip" :class="{ active: activeDeptId === dept.id }"
          @click="selectDept(dept.id)">{{ dept.label }}</span>
      </div>

      <!-- 用户列表 -->
      <div class="user-list">
        <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
        <template v-else>
          <div v-for="user in displayUsers" :key="user.id" class="user-item"
            :class="{ checked: isChecked(user) }" @click="toggleUser(user)">
            <van-checkbox :model-value="isChecked(user)" checked-color="#3B82F6" @click.stop="toggleUser(user)" />
            <div class="user-info">
              <span class="user-name">{{ user.name }}</span>
              <span v-if="user.department" class="user-dept">{{ user.department }}</span>
            </div>
          </div>
          <van-empty v-if="displayUsers.length === 0" description="暂无人员" />
          <div v-if="hasMore" class="load-more" @click="loadUsers()">加载更多</div>
        </template>
      </div>

      <!-- 底部操作 -->
      <div class="popup-footer">
        <span class="footer-tip">已选 {{ selectedUsers.length }} 人</span>
        <van-button type="primary" round class="confirm-btn" :disabled="selectedUsers.length === 0"
          @click="confirm">确认</van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { listDepartments, listUsers } from '@/api/system/message'
import { interactiveTypeSysUser } from '@/api/flow/execute'

const props = defineProps({
  show: {
    type: Boolean,
    default: false
  },
  /** 弹窗标题 */
  title: {
    type: String,
    default: '选择人员'
  },
  /** 模式：transfer=流程转办（查询候选办理人），recipient=消息收件人 */
  mode: {
    type: String,
    default: 'recipient'
  },
  /** 任务ID（transfer 模式必传） */
  taskId: {
    type: [String, Number],
    default: ''
  },
  /** 操作类型（transfer 模式查询候选：1=转办） */
  operatorType: {
    type: [String, Number],
    default: '1'
  },
  /** 是否多选 */
  multiple: {
    type: Boolean,
    default: true
  },
  /** 初始已选人员ID列表 */
  selectedIds: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:show', 'confirm'])

const depts = ref([])
const activeDeptId = ref(null)
const keyword = ref('')
const loading = ref(false)
const userList = ref([])
const pageNum = ref(1)
const pageSize = 30
const total = ref(0)
const selectedUsers = ref([])

const displayUsers = computed(() => {
  if (props.mode === 'transfer' && keyword.value) {
    const kw = keyword.value.toLowerCase()
    return userList.value.filter(u => u.name.toLowerCase().includes(kw))
  }
  return userList.value
})

const hasMore = computed(() => userList.value.length < total.value)

/** 扁平化部门树 */
const flattenDepts = (tree, result = []) => {
  for (const node of tree || []) {
    if (node.id !== undefined && node.label) {
      result.push({ id: node.id, label: node.label })
    }
    if (node.children && node.children.length > 0) {
      flattenDepts(node.children, result)
    }
  }
  return result
}

const loadDepts = () => {
  listDepartments().then(res => {
    depts.value = flattenDepts(res.data || [])
  }).catch(() => {
    depts.value = []
  })
}

const loadUsers = (reset = false) => {
  if (loading.value) return
  if (reset) {
    pageNum.value = 1
    userList.value = []
  }
  loading.value = true
  const params = {
    pageNum: pageNum.value,
    pageSize
  }
  if (activeDeptId.value) {
    params.deptId = activeDeptId.value
  }
  if (props.mode === 'transfer') {
    params.taskId = props.taskId
    params.operatorType = props.operatorType
  } else if (keyword.value) {
    params.userName = keyword.value
  }
  const request = props.mode === 'transfer'
    ? interactiveTypeSysUser(params)
    : listUsers(params)
  request.then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    const list = rows.map(u => ({
      id: u.userId || u.id,
      name: u.userName || u.nickName || u.name || '',
      department: u.dept?.deptName || u.deptName || u.department || ''
    }))
    userList.value = reset ? list : [...userList.value, ...list]
    pageNum.value++
    syncSelectedNames()
  }).catch(() => {}).finally(() => {
    loading.value = false
  })
}

/** 用户列表加载后同步已选人员的名称 */
const syncSelectedNames = () => {
  for (const selected of selectedUsers.value) {
    const matched = userList.value.find(u => String(u.id) === String(selected.id))
    if (matched && matched.name && selected.name !== matched.name) {
      selected.name = matched.name
    }
  }
}

const isChecked = (user) => selectedUsers.value.some(s => String(s.id) === String(user.id))

const toggleUser = (user) => {
  const index = selectedUsers.value.findIndex(s => String(s.id) === String(user.id))
  if (props.multiple) {
    if (index === -1) {
      selectedUsers.value.push({ id: user.id, name: user.name })
    } else {
      selectedUsers.value.splice(index, 1)
    }
  } else {
    if (index === -1) {
      selectedUsers.value = [{ id: user.id, name: user.name }]
    } else {
      selectedUsers.value = []
    }
  }
}

const removeSelected = (id) => {
  const index = selectedUsers.value.findIndex(s => String(s.id) === String(id))
  if (index !== -1) {
    selectedUsers.value.splice(index, 1)
  }
}

const selectDept = (deptId) => {
  if (activeDeptId.value === deptId) return
  activeDeptId.value = deptId
  loadUsers(true)
}

const handleSearch = () => {
  loadUsers(true)
}

const handleClose = () => {
  emit('update:show', false)
}

const confirm = () => {
  emit('confirm', [...selectedUsers.value])
  handleClose()
}

/** 打开弹窗时初始化 */
watch(() => props.show, (val) => {
  if (!val) return
  keyword.value = ''
  activeDeptId.value = null
  selectedUsers.value = props.selectedIds.map(id => ({ id, name: String(id) }))
  if (depts.value.length === 0) {
    loadDepts()
  }
  loadUsers(true)
})
</script>

<style lang="scss" scoped>
.user-select-popup {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
}

.popup-header {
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
}

.selected-bar {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;
  flex-shrink: 0;

  .selected-chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 10px;
    border-radius: 14px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 12px;
    white-space: nowrap;
  }
}

.dept-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;
  flex-shrink: 0;
  -webkit-overflow-scrolling: touch;

  .dept-chip {
    flex-shrink: 0;
    padding: 4px 12px;
    border-radius: 14px;
    background: #F1F5F9;
    color: #64748B;
    font-size: 12px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.user-list {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 12px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 40px 0;
  }

  .user-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 12px;

    &.checked {
      background: #EFF6FF;
    }

    .user-info {
      display: flex;
      flex-direction: column;
      gap: 2px;
      min-width: 0;
    }

    .user-name {
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
    }

    .user-dept {
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .load-more {
    text-align: center;
    padding: 12px 0;
    color: #3B82F6;
    font-size: 13px;
  }
}

.popup-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -4px 16px rgba(0, 0, 0, 0.04);
  flex-shrink: 0;

  .footer-tip {
    font-size: 13px;
    color: #64748B;
  }

  .confirm-btn {
    min-width: 140px;
  }
}
</style>
