<template>
  <div class="mobile-dashboard">
    <!-- Immersive Header -->
    <header class="dashboard-header">
      <div class="header-content">
        <div class="user-row">
          <div class="user-info">
            <span class="welcome-text">欢迎回来,</span>
            <h2 class="user-name">{{ userStore.nickName }}</h2>
          </div>
          <div class="action-icons">
            <van-badge :content="unreadCount" :max="99" :show-zero="false" color="#F43F5E">
              <van-icon name="bell" size="22" color="#fff" />
            </van-badge>
            <van-image round width="40" height="40" :src="userStore.avatar" class="header-avatar" />
          </div>
        </div>

        <!-- Hero Card: 通用数据统计 -->
        <div class="hero-card">
          <div class="card-bg">
            <img src="@/assets/images/mobile-dashboard-hero.png" alt="Hero" />
          </div>
          <div class="card-content">
            <div class="stat-col" @click="goToMoreTodo">
              <span class="stat-value">{{ todoTotal }}</span>
              <span class="stat-label">待办工作</span>
            </div>
            <div class="stat-col" @click="goToMoreMessage">
              <span class="stat-value">{{ unreadCount }}</span>
              <span class="stat-label">未读消息</span>
            </div>
            <div class="stat-col" @click="goToMoreNotice">
              <span class="stat-value">{{ noticeUnreadCount }}</span>
              <span class="stat-label">未读公告</span>
            </div>
          </div>
        </div>
      </div>
    </header>

    <!-- Main Content -->
    <main class="dashboard-main">
      <!-- 常用功能 -->
      <section class="section">
        <div class="section-header">
          <h3 class="section-title">常用功能</h3>
          <div class="section-tools" v-if="!shortcuts">
            <span class="section-more" @click="showSettingsPopup = true">
              <van-icon name="setting-o" /> 设置
            </span>
            <span class="section-more" @click="showAllMenus = true">全部</span>
          </div>
        </div>
        <!-- 应用固定入口（sys_config: sys.mobile.home.shortcuts 有配置时优先） -->
        <div class="apps-grid" v-if="shortcuts">
          <div class="app-item" v-for="(item, index) in shortcuts" :key="item.label" @click="handleShortcut(item)">
            <div class="app-icon-wrap" :style="{ background: item.color || gradients[index % gradients.length] }">
              <svg-icon :icon-class="item.icon || 'form'" style="font-size: 24px; color: #fff" />
            </div>
            <span class="app-name">{{ item.label }}</span>
          </div>
        </div>
        <!-- 未配置时保持原有个性化常用功能 -->
        <template v-else>
          <div class="apps-grid">
            <div class="app-item" v-for="(item, index) in currentFunctions" :key="item.id" @click="handleNavClick(item)">
              <div class="app-icon-wrap" :style="{ background: gradients[index % gradients.length] }">
                <svg-icon :icon-class="item.icon || 'form'" style="font-size: 24px; color: #fff" />
              </div>
              <span class="app-name">{{ item.name }}</span>
            </div>
          </div>
          <div v-if="currentFunctions.length === 0" class="empty-tip">暂无常用功能，点击右上角设置添加</div>
        </template>
      </section>

      <!-- 通知公告 -->
      <section class="section">
        <div class="section-header">
          <h3 class="section-title">通知公告</h3>
          <span class="section-more" @click="goToMoreNotice">更多</span>
        </div>
        <div class="card-list">
          <div class="notice-item" v-for="notice in noticeList" :key="notice.id" @click="viewNoticeDetail(notice)">
            <div class="notice-title">{{ notice.title }}</div>
            <div class="notice-date">{{ notice.publishDate }}</div>
          </div>
          <div v-if="noticeList.length === 0" class="empty-tip">暂无公告</div>
        </div>
      </section>

      <!-- 消息提醒 -->
      <section class="section">
        <div class="section-header">
          <div class="section-title-wrap">
            <h3 class="section-title">消息提醒</h3>
            <van-badge v-if="unreadCount > 0" :content="unreadCount" :max="99" />
          </div>
          <span class="section-more" @click="goToMoreMessage">更多</span>
        </div>
        <div class="card-list">
          <div class="msg-item" :class="{ 'msg-unread': !msg.isRead }" v-for="msg in messageList" :key="msg.id"
            @click="viewMessageDetail(msg)">
            <van-icon :name="getMessageTypeIcon(msg.type)" class="msg-icon" />
            <div class="msg-body">
              <div class="msg-head">
                <span class="msg-sender">{{ msg.senderName || '系统' }}</span>
                <span v-if="msg.priority && msg.priority !== 'normal'" class="msg-priority"
                  :class="'tag-' + msg.priority">{{ msg.priorityText }}</span>
              </div>
              <div class="msg-summary">{{ msg.summary }}</div>
              <div class="msg-time">{{ msg.receiveTime }}</div>
            </div>
          </div>
          <div v-if="messageList.length === 0" class="empty-tip">暂无消息</div>
          <van-button v-if="unreadCount > 0" size="small" plain round type="primary" block class="mark-read-btn"
            @click="markAllAsRead">全部标为已读</van-button>
        </div>
      </section>

      <!-- 待办工作 -->
      <section class="section">
        <div class="section-header">
          <div class="section-title-wrap">
            <h3 class="section-title">待办工作</h3>
            <van-badge v-if="todoTotal > 0" :content="todoTotal" :max="99" />
          </div>
          <span class="section-more" @click="goToMoreTodo">更多</span>
        </div>
        <div class="card-list">
          <div class="todo-item" v-for="todo in todoList" :key="todo.id">
            <div class="todo-head">
              <div class="todo-name">{{ todo.name }}</div>
              <van-button size="mini" type="primary" class="todo-handle-btn" @click="handleFlowTask(todo)">办理</van-button>
            </div>
            <div class="todo-meta">
              <van-tag plain :type="getPriorityType(todo.priority)">{{ todo.priorityText }}</van-tag>
              <span class="todo-source">{{ todo.source }}</span>
              <span class="todo-date">{{ todo.planDate }}</span>
            </div>
          </div>
          <div v-if="todoList.length === 0" class="empty-tip">暂无待办</div>
          <div class="pagination-bar" v-if="todoTotal > pageSize">
            <van-button size="mini" :disabled="currentPage <= 1" @click="prevPage">上一页</van-button>
            <span class="page-info">{{ currentPage }}/{{ totalPages }}</span>
            <van-button size="mini" :disabled="currentPage >= totalPages" @click="nextPage">下一页</van-button>
          </div>
        </div>
      </section>
    </main>

    <!-- 常用功能设置弹窗 -->
    <van-popup v-model:show="showSettingsPopup" position="bottom" round class="settings-popup">
      <div class="settings-panel">
        <div class="panel-header">
          <h3>个性化设置</h3>
          <van-icon name="cross" @click="showSettingsPopup = false" />
        </div>
        <div class="settings-body">
          <div class="settings-section">
            <h4 class="settings-title">全部功能列表</h4>
            <div class="settings-grid">
              <div v-for="func in allFunctions" :key="func.id" class="settings-item"
                :class="{ selected: isSelected(func.id), disabled: selectedFunctions.length >= 8 && !isSelected(func.id) }"
                @click="toggleFunction(func)">
                <svg-icon :icon-class="func.icon || 'form'" class="settings-icon" />
                <span class="settings-name">{{ func.name }}</span>
                <van-icon v-if="isSelected(func.id)" name="success" class="settings-check" />
              </div>
            </div>
          </div>
          <div class="settings-section">
            <h4 class="settings-title">常用功能栏（已选 {{ selectedFunctions.length }}/8）</h4>
            <div class="settings-grid">
              <div v-for="func in selectedFunctions" :key="func.id" class="settings-item selected">
                <svg-icon :icon-class="func.icon || 'form'" class="settings-icon" />
                <span class="settings-name">{{ func.name }}</span>
                <van-icon name="cross" class="settings-remove" @click.stop="removeFunction(func.id)" />
              </div>
              <div v-if="selectedFunctions.length === 0" class="empty-tip">请从上方添加功能</div>
            </div>
          </div>
        </div>
        <div class="settings-footer">
          <van-button block plain round type="primary" @click="resetToDefault">恢复默认</van-button>
          <van-button block round type="primary" @click="saveSettings">保存</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 通知公告预览弹窗 -->
    <van-popup v-model:show="noticePreviewVisible" position="bottom" round class="preview-popup">
      <div class="preview-panel">
        <div class="panel-header">
          <h3 class="preview-title">{{ noticePreviewTitle }}</h3>
          <van-icon name="cross" @click="noticePreviewVisible = false" />
        </div>
        <div class="preview-meta">
          <van-tag plain :type="noticePreviewType === '1' ? 'warning' : 'success'">
            {{ noticePreviewType === '1' ? '通知' : '公告' }}
          </van-tag>
          <span class="preview-info"><van-icon name="user-o" /> {{ noticePreviewCreateBy }}</span>
          <span class="preview-info"><van-icon name="clock-o" /> {{ noticePreviewCreateTime }}</span>
        </div>
        <div class="preview-content" v-html="noticePreviewContent"></div>
      </div>
    </van-popup>

    <!-- 消息详情预览弹窗 -->
    <van-popup v-model:show="msgPreviewVisible" position="bottom" round class="preview-popup" @closed="fetchInbox">
      <div class="preview-panel">
        <div class="panel-header">
          <h3 class="preview-title">{{ msgPreviewData.subject || '消息详情' }}</h3>
          <van-icon name="cross" @click="msgPreviewVisible = false" />
        </div>
        <div class="preview-meta">
          <span v-if="msgPreviewData.priority" class="msg-priority" :class="'tag-' + msgPreviewData.priority">{{ msgPriorityText }}</span>
          <span v-if="msgPreviewData.typeText" class="msg-type-tag">{{ msgPreviewData.typeText }}</span>
          <span v-if="msgPreviewData.senderName" class="preview-info"><van-icon name="user-o" /> {{ msgPreviewData.senderName }}</span>
          <span v-if="msgPreviewData.createTime" class="preview-info"><van-icon name="clock-o" /> {{ msgPreviewData.createTime }}</span>
        </div>
        <div v-if="msgPreviewData.attachments && msgPreviewData.attachments.length > 0" class="preview-attachments">
          <span v-for="att in msgPreviewData.attachments" :key="att.id" class="attachment-item">
            <van-icon name="description" /> {{ att.fileName }}
          </span>
        </div>
        <div class="preview-content">
          <p style="white-space: pre-wrap;">{{ msgPreviewData.content || '暂无内容' }}</p>
        </div>
      </div>
    </van-popup>

    <!-- All Menus Popup -->
    <van-popup v-model:show="showAllMenus" position="bottom" round closeable class="all-menus-popup">
      <div class="popup-content">
        <div class="popup-header">
          <h2>功能导航</h2>
          <div class="header-line"></div>
        </div>

        <div class="menu-groups">
          <div v-for="group in menuGroups" :key="group.path" class="menu-group">
            <h3 class="group-title">{{ group.meta?.title }}</h3>
            <div class="menu-grid">
              <div v-for="child in group.children" :key="child.path" class="menu-item"
                @click="navigateTo(group, child)">
                <div class="menu-icon-bg">
                  <svg-icon :icon-class="child.meta?.icon || 'component'" />
                </div>
                <span class="menu-name">{{ child.meta?.title }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- App Switcher Popup -->
    <van-popup v-model:show="showAppSwitcher" position="right"
      :style="{ width: '80%', height: '100%', backgroundColor: '#F8FAFC' }">
      <div class="app-switcher-content">
        <div class="switcher-header">
          <h3>切换应用空间</h3>
          <van-icon name="cross" @click="showAppSwitcher = false" />
        </div>
        <div class="app-list">
          <div class="app-card" :class="{ active: currentAppId === 'main' || !currentAppId }" @click="switchApp(null)">
            <div class="app-logo main-logo">主</div>
            <div class="app-info">
              <span class="app-title">主管理端</span>
              <span class="app-desc">系统管理与全局配置</span>
            </div>
          </div>

          <div v-for="app in activeApps" :key="app.appKey" class="app-card"
            :class="{ active: currentAppId === app.appKey }" @click="switchApp(app)">
            <van-image round width="44" height="44" :src="baseApi + app.img" class="app-logo">
              <template #error>
                <div class="app-logo-initial">{{ app.appName.substring(0, 1) }}</div>
              </template>
            </van-image>
            <div class="app-info">
              <span class="app-title">{{ app.appName }}</span>
              <span class="app-desc">{{ app.appKey }}</span>
            </div>
            <van-tag v-if="app.status === '0'" type="success" plain size="mini">运行中</van-tag>
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import useSettingsStore from '@/store/modules/settings'
import { getAppPath } from '@/utils/huidiandian'
import { listActiveApp } from '@/api/system/app'
import { listNoticeTop, markNoticeRead, getNotice } from '@/api/system/notice'
import { listInbox, markAllRead as markAllAsReadApi, markAsRead, getMessage } from '@/api/system/message'
import { toDoPage } from '@/api/flow/execute'
import { getAdminRouters } from '@/api/menu'
import { getPortalConfig, savePortalConfig } from '@/api/system/user'
import { showToast, showSuccessToast, showFailToast } from 'vant'

const baseApi = import.meta.env.VITE_APP_BASE_API
const router = useRouter()
const userStore = useUserStore()
const permissionStore = usePermissionStore()
const settingsStore = useSettingsStore()

const showAllMenus = ref(false)
const showAppSwitcher = ref(false)
const activeApps = ref([])
const currentAppId = ref(sessionStorage.getItem('App-Id') || 'main')

const gradients = [
  'linear-gradient(135deg, #3B82F6, #60A5FA)',
  'linear-gradient(135deg, #10B981, #34D399)',
  'linear-gradient(135deg, #F59E0B, #FBBF24)',
  'linear-gradient(135deg, #8B5CF6, #A78BFA)'
]

// 应用级固定快捷入口：sys_config 的 sys.mobile.home.shortcuts（JSON 数组），未配置时回退个性化常用功能
// 各应用独立库配置，互不影响；条目格式 { label, icon, url, color? }
const shortcuts = ref(null)
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)
// 终端入口路径由路由守卫按终端动态生成，不参与可达性检查
const TERMINAL_ENTRY_PATHS = ['/user-mode', '/portal', '/dev']
// 过滤掉当前角色无权限的入口：菜单按角色授权，配置里可能写了某些角色看不到的路径，点击会落到 404
const isReachable = (url) => {
  const path = String(url || '').split('?')[0]
  if (!path) return false
  if (TERMINAL_ENTRY_PATHS.some(p => path === p || path.startsWith(p + '/'))) return true
  const resolved = router.resolve(path)
  const last = resolved.matched[resolved.matched.length - 1]
  return !!last && last.path !== '/:pathMatch(.*)*'
}
const loadShortcuts = async () => {
  try {
    const appId = sessionStorage.getItem('App-Id')
    const resp = await fetch(apiUrl('/system/config/configKey/sys.mobile.home.shortcuts'), {
      headers: appId ? { 'X-App-Id': appId } : {}
    })
    const json = await resp.json()
    if (json.code !== 200 || !json.msg || json.msg === 'false') return
    const list = JSON.parse(json.msg)
    if (!Array.isArray(list)) return
    const reachable = list.filter(item => item && isReachable(item.url))
    if (reachable.length > 0) shortcuts.value = reachable
  } catch (e) { /* 未配置或格式错误时保持原有逻辑 */ }
}
const handleShortcut = (item) => {
  if (!item || !item.url) return
  router.push(getAppPath(item.url))
}

// 手机端菜单过滤：仅展示「手机端=是」的菜单（父级勾选后子级一并展示）
function filterMobileRouters(routes, parentMobile) {
  const result = []
  for (const route of routes) {
    if (route.hidden) continue
    const isMobile = parentMobile || route.meta?.isMobile === '0'
    if (route.children && route.children.length > 0) {
      const children = filterMobileRouters(route.children, isMobile)
      if (children.length > 0) {
        result.push({ ...route, children })
      }
    } else if (isMobile) {
      result.push(route)
    }
  }
  return result
}

// 过滤出有子节点的菜单组作为平铺展示（仅手机端已配置的页面）
const menuGroups = computed(() => {
  return filterMobileRouters(permissionStore.sidebarRouters).filter(item => item.children && item.children.length > 0)
})

// ===== 常用功能（与管理端首页共用个性化配置） =====
const allFunctions = ref([])
const selectedFunctions = ref([])
const currentFunctions = ref([])
const showSettingsPopup = ref(false)

// 扁平化路由树为函数列表
function flattenRouters(routes, parentPath) {
  const result = []
  for (const route of routes) {
    if (route.hidden) continue
    const absPath = route.path.startsWith('/')
      ? route.path
      : (parentPath + '/' + route.path).replace(/\/+/g, '/')
    if (route.children && route.children.length > 0) {
      result.push(...flattenRouters(route.children, absPath))
    } else {
      const comp = route.component
      if (comp && comp !== 'ParentView' && comp !== 'Layout' && comp !== 'InnerLink') {
        result.push({
          id: route.name || absPath,
          name: route.meta?.title || route.path.split('/').pop() || '未命名',
          icon: route.meta?.icon || 'form',
          path: absPath
        })
      }
    }
  }
  return result
}

function loadMenuFunctions() {
  let routes = permissionStore.sidebarRouters
  if (routes && routes.length > 0) {
    processRoutes(routes)
  } else {
    getAdminRouters().then(res => {
      processRoutes(res.data || [])
    }).catch(() => {})
  }
}

function processRoutes(routes) {
  const flat = flattenRouters(filterMobileRouters(routes), '')
  // 去重
  const seen = new Set()
  allFunctions.value = flat.filter(f => {
    if (seen.has(f.id)) return false
    seen.add(f.id)
    return true
  })
  loadSavedSettings()
}

function loadSavedSettings() {
  getPortalConfig().then(res => {
    const configJson = res.configJson
    if (configJson) {
      try {
        const ids = JSON.parse(configJson)
        selectedFunctions.value = allFunctions.value.filter(f => ids.includes(f.id))
        currentFunctions.value = [...selectedFunctions.value]
        return
      } catch (e) {}
    }
    // 默认取前5个
    selectedFunctions.value = allFunctions.value.slice(0, 5)
    currentFunctions.value = [...selectedFunctions.value]
  }).catch(() => {
    // API 失败时兜底：取前5个
    selectedFunctions.value = allFunctions.value.slice(0, 5)
    currentFunctions.value = [...selectedFunctions.value]
  })
}

const isSelected = (id) => {
  return selectedFunctions.value.some(f => f.id === id)
}

const toggleFunction = (func) => {
  if (selectedFunctions.value.length >= 8 && !isSelected(func.id)) {
    showToast('最多只能选择8个功能')
    return
  }
  if (isSelected(func.id)) {
    selectedFunctions.value = selectedFunctions.value.filter(f => f.id !== func.id)
  } else {
    selectedFunctions.value.push(func)
  }
}

const removeFunction = (id) => {
  selectedFunctions.value = selectedFunctions.value.filter(f => f.id !== id)
}

const resetToDefault = () => {
  selectedFunctions.value = allFunctions.value.slice(0, 5)
  showToast('已恢复默认配置')
}

const saveSettings = () => {
  currentFunctions.value = [...selectedFunctions.value]
  const configJson = JSON.stringify(selectedFunctions.value.map(f => f.id))
  savePortalConfig({ configJson }).then(() => {
    showSettingsPopup.value = false
    showSuccessToast('设置已保存')
  }).catch(() => {
    showFailToast('保存配置失败')
  })
}

// ===== 通知公告 =====
const noticeList = ref([])
// 顶部统计卡：公告未读数
const noticeUnreadCount = ref(0)
const noticePreviewVisible = ref(false)
const noticePreviewTitle = ref('')
const noticePreviewContent = ref('')
const noticePreviewType = ref('')
const noticePreviewCreateBy = ref('')
const noticePreviewCreateTime = ref('')

const viewNoticeDetail = (notice) => {
  markNoticeRead(notice.id).then(() => {
    // 未读公告点开后同步递减统计卡未读数
    if (!notice.isRead) {
      notice.isRead = true
      if (noticeUnreadCount.value > 0) noticeUnreadCount.value--
    }
  }).catch(() => {})
  getNotice(notice.id).then(res => {
    const data = res.data
    noticePreviewTitle.value = data.noticeTitle
    noticePreviewContent.value = data.noticeContent
    noticePreviewType.value = data.noticeType
    noticePreviewCreateBy.value = data.createBy
    noticePreviewCreateTime.value = data.createTime
    noticePreviewVisible.value = true
  })
}

// ===== 消息提醒 =====
const messageList = ref([])
const unreadCount = ref(0)
const msgPreviewVisible = ref(false)
const msgPreviewData = ref({})

const msgPriorityText = computed(() => {
  const map = { normal: '普通', important: '重要', urgent: '紧急' }
  return map[msgPreviewData.value.priority] || msgPreviewData.value.priority || '普通'
})

const getMessageTypeIcon = (type) => {
  const icons = {
    system: 'setting-o',
    cooperation: 'friends-o',
    approval: 'passed'
  }
  return icons[type] || 'bell'
}

const fetchInbox = () => {
  listInbox({ pageNum: 1, pageSize: 5, filter: 'unread' }).then(res => {
    const rows = res.rows || []
    unreadCount.value = res.total || 0
    const priorityMap = { normal: '普通', important: '重要', urgent: '紧急' }
    const typeMap = { system: '系统消息', cooperation: '协作消息', approval: '审批消息', personal: '个人消息' }
    messageList.value = rows.map(m => ({
      id: m.id,
      type: ['system', 'cooperation', 'approval'].includes(m.messageType) ? m.messageType : 'system',
      subject: m.subject || m.summary || '',
      summary: m.summary || m.subject || '',
      senderName: m.senderName || '',
      priority: m.priority || 'normal',
      priorityText: m.priorityText || priorityMap[m.priority] || '普通',
      typeText: m.typeText || typeMap[m.messageType] || '',
      receiveTime: m.createTime || '',
      isRead: m.isRead !== undefined ? m.isRead : false
    }))
  }).catch(() => {})
}

const viewMessageDetail = (msg) => {
  markAsRead([msg.id]).catch(() => {})
  getMessage(msg.id).then(res => {
    const data = res.data
    msgPreviewData.value = {
      ...data,
      subject: data.subject || msg.subject || msg.summary || '',
      content: data.content || (data.params && data.params.content) || '',
      priority: data.priority || msg.priority || 'normal',
      senderName: data.senderName || msg.senderName || '',
      createTime: data.createTime || msg.receiveTime || '',
      typeText: msg.typeText || '',
      attachments: data.attachments || (data.params && data.params.attachments) || []
    }
    msgPreviewVisible.value = true
  })
}

const markAllAsRead = () => {
  markAllAsReadApi().then(() => {
    messageList.value.forEach(m => { m.isRead = true })
    showSuccessToast('已全部标记为已读')
  }).catch(() => {
    showFailToast('标记已读失败')
  })
}

// ===== 待办工作 =====
const todoList = ref([])
const todoTotal = ref(0)
const currentPage = ref(1)
const pageSize = 5
const totalPages = computed(() => Math.ceil(todoTotal.value / pageSize))

const fetchTodoPage = () => {
  toDoPage({ pageNum: currentPage.value, pageSize: pageSize }).then(res => {
    const rows = res.rows || []
    todoList.value = rows.map(t => {
      const pMap = { '0': 'low', '1': 'medium', '2': 'high', '3': 'urgent' }
      const ptMap = { '0': '低', '1': '中', '2': '高', '3': '紧急' }
      return {
        id: t.id,
        name: t.nodeName || t.flowName || '',
        source: t.flowName || '工作流',
        priority: pMap[t.flowStatus] || 'medium',
        priorityText: ptMap[t.flowStatus] || '中',
        planDate: t.createTime ? t.createTime.substring(0, 10) : ''
      }
    })
    todoTotal.value = res.total || 0
  }).catch(() => {})
}

const getPriorityType = (priority) => {
  const types = { high: 'danger', urgent: 'danger', medium: 'warning', low: 'primary' }
  return types[priority] || 'primary'
}

// 移动端无内嵌审批组件，跳转待办列表页办理
const handleFlowTask = () => {
  router.push(getAppPath('/flow/todo'))
}

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value--
    fetchTodoPage()
  }
}

const nextPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value++
    fetchTodoPage()
  }
}

const goToMoreNotice = () => {
  router.push(getAppPath('/flow/noticeList'))
}

const goToMoreMessage = () => {
  router.push(getAppPath('/flow/messageCenter'))
}

const goToMoreTodo = () => {
  router.push(getAppPath('/flow/todo'))
}

// ===== 数据加载与导航 =====
const fetchData = () => {
  listNoticeTop().then(res => {
    noticeList.value = (res.data || []).slice(0, 5).map(n => ({
      id: n.id,
      title: n.noticeTitle,
      publishDate: n.createTime ? n.createTime.substring(0, 10) : '',
      isRead: n.isRead
    }))
    noticeUnreadCount.value = res.unreadCount || 0
  }).catch(() => {})

  fetchInbox()
  fetchTodoPage()
}

onMounted(() => {
  // 获取系统名称配置
  settingsStore.getSystemName()

  // 只有处于主应用时才请求应用列表
  if (!sessionStorage.getItem('App-Id')) {
    fetchApps()
  }

  loadShortcuts()
  loadMenuFunctions()
  fetchData()
})

const fetchApps = () => {
  listActiveApp().then(res => {
    activeApps.value = res.data
  })
}

const switchApp = (app) => {
  const targetId = app ? app.appKey : ''
  if (targetId === (sessionStorage.getItem('App-Id') || '')) {
    showAppSwitcher.value = false
    return
  }

  showToast.loading({ message: '切换应用中...', forbidClick: true })

  if (targetId) {
    sessionStorage.setItem('App-Id', targetId)
  } else {
    sessionStorage.removeItem('App-Id')
  }

  // 重新生成路由并重载
  permissionStore.generateRoutes('admin').then(() => {
    showAppSwitcher.value = false
    window.location.reload() // 重载以确保所有微前端拦截器更新 context
  })
}

const handleNavClick = (item) => {
  if (item.path) {
    router.push(getAppPath(item.path))
  }
}

const navigateTo = (parent, child) => {
  showAllMenus.value = false
  let path = child.path
  if (!path.startsWith('/')) {
    path = (parent.path + '/' + path).replace(/\/+/g, '/')
  }
  router.push(getAppPath(path))
}
</script>

<style lang="scss" scoped>
.mobile-dashboard {
  min-height: 100vh;
  padding-bottom: 80px;
  background-color: #F8FAFC;
}

/* Header */
.dashboard-header {
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  padding: 40px 20px 80px;
  color: #fff;
  border-bottom-left-radius: 40px;
  border-bottom-right-radius: 40px;

  .header-content {
    display: flex;
    flex-direction: column;
    gap: 24px;
  }

  .user-row {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .welcome-text {
      font-size: 14px;
      color: #94A3B8;
    }

    .user-name {
      font-size: 22px;
      font-weight: 800;
      margin: 4px 0 0;
    }

    .action-icons {
      display: flex;
      align-items: center;
      gap: 16px;

      .header-avatar {
        border: 2px solid rgba(255, 255, 255, 0.2);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
      }
    }
  }
}

/* Hero Card */
.hero-card {
  position: relative;
  height: 140px;
  border-radius: 24px;
  background: #FFF;
  overflow: hidden;
  box-shadow: 0 20px 40px -10px rgba(0, 0, 0, 0.3);
  margin-bottom: -110px; // Negative margin to overlap with header
  z-index: 10;

  .card-bg {
    position: absolute;
    inset: 0;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      opacity: 0.15;
    }

    background: linear-gradient(135deg, #3B82F6, #2563EB);
  }

  .card-content {
    position: relative;
    z-index: 2;
    padding: 24px 16px;
    height: 100%;
    display: flex;
    align-items: center;
    color: #fff;

    .stat-col {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 6px;
      cursor: pointer;

      &:active {
        opacity: 0.7;
      }

      .stat-value {
        font-size: 32px;
        font-weight: 800;
        line-height: 1;
      }

      .stat-label {
        font-size: 13px;
        opacity: 0.8;
        font-weight: 600;
      }
    }
  }
}

/* Main Content */
.dashboard-main {
  padding: 60px 20px 20px;
}

.section {
  margin-bottom: 32px;

  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    padding: 0 4px;

    .section-title-wrap {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .section-title {
      font-size: 18px;
      font-weight: 800;
      color: #1E293B;
      margin: 0;
    }

    .section-tools {
      display: flex;
      align-items: center;
      gap: 16px;
    }

    .section-more {
      font-size: 13px;
      color: #3B82F6;
      font-weight: 600;
      display: flex;
      align-items: center;
      gap: 2px;
    }
  }
}

/* App Grid */
.apps-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;

  .app-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;

    .app-icon-wrap {
      width: 56px;
      height: 56px;
      border-radius: 18px;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 8px 16px rgba(0, 0, 0, 0.05);
      transition: all 0.2s;

      &:active {
        transform: scale(0.92);
      }
    }

    .app-name {
      font-size: 11px;
      font-weight: 700;
      color: #64748B;
      text-align: center;
      line-height: 1.2;
      word-break: break-all;
    }
  }
}

/* Card List 通用卡片列表 */
.card-list {
  background: #fff;
  border-radius: 20px;
  padding: 4px 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);
}

.empty-tip {
  padding: 24px 0;
  text-align: center;
  font-size: 12px;
  color: #94A3B8;
}

/* 通知公告 */
.notice-item {
  padding: 14px 0;
  border-bottom: 1px solid #F1F5F9;

  &:last-of-type {
    border-bottom: none;
  }

  &:active {
    opacity: 0.7;
  }

  .notice-title {
    font-size: 14px;
    color: #1E293B;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .notice-date {
    margin-top: 4px;
    font-size: 12px;
    color: #94A3B8;
  }
}

/* 消息提醒 */
.msg-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 14px 0;
  border-bottom: 1px solid #F1F5F9;

  &:last-of-type {
    border-bottom: none;
  }

  &.msg-unread {
    .msg-icon {
      color: #3B82F6;
    }

    .msg-summary {
      font-weight: 700;
      color: #1E293B;
    }
  }

  .msg-icon {
    font-size: 20px;
    color: #94A3B8;
    margin-top: 2px;
    flex-shrink: 0;
  }

  .msg-body {
    flex: 1;
    min-width: 0;
  }

  .msg-head {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .msg-sender {
    font-size: 13px;
    font-weight: 700;
    color: #334155;
  }

  .msg-summary {
    margin-top: 4px;
    font-size: 13px;
    color: #475569;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .msg-time {
    margin-top: 4px;
    font-size: 11px;
    color: #94A3B8;
  }
}

.msg-priority {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 11px;
  line-height: 1.4;

  &.tag-urgent { background: #FCE4EC; color: #F44336; }
  &.tag-important { background: #FFF3E0; color: #FF9800; }
  &.tag-normal { background: #E8F5E9; color: #4CAF50; }
}

.msg-type-tag {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 11px;
  background: #E3F2FD;
  color: #1976D2;
}

.mark-read-btn {
  margin: 10px 0 14px;
}

/* 待办工作 */
.todo-item {
  padding: 14px 0;
  border-bottom: 1px solid #F1F5F9;

  &:last-of-type {
    border-bottom: none;
  }

  .todo-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
  }

  .todo-name {
    flex: 1;
    font-size: 14px;
    font-weight: 600;
    color: #1E293B;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .todo-handle-btn {
    flex-shrink: 0;
  }

  .todo-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 8px;

    .todo-source {
      font-size: 12px;
      color: #64748B;
      background: #F1F5F9;
      padding: 2px 6px;
      border-radius: 3px;
    }

    .todo-date {
      margin-left: auto;
      font-size: 12px;
      color: #94A3B8;
    }
  }
}

.pagination-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  padding: 12px 0 14px;

  .page-info {
    font-size: 13px;
    color: #64748B;
  }
}

/* 个性化设置 / 预览弹窗 通用面板 */
.settings-popup {
  height: 80vh;
  background-color: #F8FAFC !important;
}

.preview-popup {
  height: 80vh;
  background-color: #F8FAFC !important;
}

.settings-panel,
.preview-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 20px 12px;
  flex-shrink: 0;

  h3 {
    font-size: 18px;
    font-weight: 800;
    color: #1E293B;
    margin: 0;
  }

  .van-icon {
    font-size: 20px;
    color: #94A3B8;
  }
}

.preview-panel {
  .preview-title {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    padding-right: 12px;
  }
}

.settings-body {
  flex: 1;
  overflow-y: auto;
  padding: 0 20px;

  .settings-section {
    margin-bottom: 24px;
  }

  .settings-title {
    font-size: 13px;
    font-weight: 700;
    color: #64748B;
    margin: 0 0 12px;
  }

  .settings-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 10px;
  }

  .settings-item {
    position: relative;
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px;
    background: #fff;
    border-radius: 12px;
    border: 2px solid transparent;
    transition: all 0.2s;

    &.selected {
      border-color: #3B82F6;
      background: #EFF6FF;
    }

    &.disabled {
      opacity: 0.5;
    }

    .settings-icon {
      font-size: 18px;
      color: #3B82F6;
      flex-shrink: 0;
    }

    .settings-name {
      flex: 1;
      font-size: 13px;
      font-weight: 600;
      color: #334155;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .settings-check {
      color: #3B82F6;
      font-size: 16px;
      flex-shrink: 0;
    }

    .settings-remove {
      color: #F43F5E;
      font-size: 16px;
      flex-shrink: 0;
    }
  }
}

.settings-footer {
  display: flex;
  gap: 12px;
  padding: 12px 20px calc(20px + env(safe-area-inset-bottom));
  flex-shrink: 0;
}

/* 预览弹窗内容 */
.preview-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding: 0 20px 12px;
  font-size: 12px;
  color: #94A3B8;
  flex-shrink: 0;

  .preview-info {
    display: flex;
    align-items: center;
    gap: 4px;
  }
}

.preview-attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 20px 12px;
  flex-shrink: 0;

  .attachment-item {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 3px 8px;
    background: #fff;
    border-radius: 6px;
    font-size: 12px;
    color: #334155;
  }
}

.preview-content {
  flex: 1;
  overflow-y: auto;
  margin: 0 20px calc(20px + env(safe-area-inset-bottom));
  padding: 16px;
  background: #fff;
  border-radius: 16px;
  font-size: 14px;
  line-height: 1.85;
  color: #2D3748;
  word-break: break-word;

  img {
    max-width: 100%;
    border-radius: 4px;
  }

  p {
    margin: 0 0 1em;
  }
}

/* All Menus Popup Styling */
.all-menus-popup {
  height: 85vh;
  background-color: #F8FAFC !important;

  .popup-content {
    padding: 32px 20px;
    height: 100%;
    overflow-y: auto;
  }

  .popup-header {
    margin-bottom: 24px;
    text-align: center;

    h2 {
      font-size: 20px;
      font-weight: 800;
      color: #1E293B;
      margin-bottom: 8px;
    }

    .header-line {
      width: 40px;
      height: 3px;
      background: #3B82F6;
      margin: 0 auto;
      border-radius: 2px;
    }
  }

  .menu-groups {
    display: flex;
    flex-direction: column;
    gap: 32px;
  }

  .group-title {
    font-size: 14px;
    font-weight: 800;
    color: #94A3B8;
    text-transform: uppercase;
    letter-spacing: 0.1em;
    margin-bottom: 16px;
    padding-left: 4px;
  }

  .menu-grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 20px 12px;

    .menu-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;

      &:active {
        transform: scale(0.95);
      }

      .menu-icon-bg {
        width: 52px;
        height: 52px;
        background: #FFFFFF;
        border-radius: 16px;
        display: flex;
        align-items: center;
        justify-content: center;
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
        border: 1px solid rgba(0, 0, 0, 0.02);

        .svg-icon {
          font-size: 24px;
          color: #3B82F6;
        }
      }

      .menu-name {
        font-size: 12px;
        font-weight: 600;
        color: #64748B;
        text-align: center;
        line-height: 1.2;
        word-break: break-all;
      }
    }
  }
}

/* App Switcher Styling */
.app-switcher-content {
  padding: 40px 20px;
  height: 100%;
  display: flex;
  flex-direction: column;

  .switcher-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 32px;

    h3 {
      font-size: 20px;
      font-weight: 800;
      color: #1E293B;
      margin: 0;
    }

    .van-icon {
      font-size: 24px;
      color: #94A3B8;
    }
  }

  .app-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
    overflow-y: auto;
  }

  .app-card {
    background: #fff;
    border-radius: 20px;
    padding: 16px;
    display: flex;
    align-items: center;
    gap: 16px;
    border: 2px solid transparent;
    transition: all 0.3s;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.02);

    &.active {
      border-color: #3B82F6;
      background: #EFF6FF;
    }

    .app-logo {
      flex-shrink: 0;
      border: 2px solid #fff;
      box-shadow: 0 4px 8px rgba(0, 0, 0, 0.05);
    }

    .main-logo {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      background: linear-gradient(135deg, #3B82F6, #1E3A8A);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 20px;
    }

    .app-logo-initial {
      width: 100%;
      height: 100%;
      background: #F1F5F9;
      color: #64748B;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 18px;
    }

    .app-info {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 2px;

      .app-title {
        font-size: 15px;
        font-weight: 700;
        color: #1E293B;
      }

      .app-desc {
        font-size: 11px;
        color: #94A3B8;
        font-weight: 600;
      }
    }
  }
}
</style>