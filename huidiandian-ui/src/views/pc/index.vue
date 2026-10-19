<template>
  <div class="work-portal-container">
    <!-- 顶部功能导航区 -->
    <div class="portal-header">
      <div class="card-header">
        <i class="fas fa-star card-icon"></i>
        <span class="card-title">常用功能</span>
        <el-button type="text" class="settings-btn" @click="showSettingsDialog = true">
          <i class="fas fa-cog"></i>
        </el-button>
      </div>
      <div class="nav-buttons-area">
        <div class="nav-button-item" v-for="item in currentFunctions" :key="item.id" @click="handleNavClick(item)">
          <svg-icon :icon-class="item.icon || 'form'" style="font-size: 40px; margin-bottom: 6px;color:#667eea;" />
          <span>{{ item.name }}</span>
        </div>
      </div>
    </div>

    <!-- 三列卡片区 -->
    <div class="cards-container">
      <!-- 通知公告区块 -->
      <div class="card-block">
        <div class="card-header">
          <i class="fas fa-bullhorn card-icon"></i>
          <span class="card-title">通知公告</span>
          <el-button type="text" class="more-link" @click="goToMoreNotice">更多<i class="fas fa-angle-right"></i></el-button>
        </div>
        <div class="card-content">
          <div class="notice-list">
            <div class="notice-item" v-for="notice in noticeList" :key="notice.id" @click="viewNoticeDetail(notice)">
              <div class="notice-title">{{ notice.title }}</div>
              <div class="notice-date">{{ notice.publishDate }}</div>
            </div>
            <div v-if="noticeList.length === 0" class="empty-placeholder">
              <el-icon size="32px" color="#bbb"><Box /></el-icon><br>暂无公告
            </div>
          </div>
        </div>
      </div>

      <!-- 消息提醒区块 -->
      <div class="card-block">
        <div class="card-header">
          <i class="fas fa-envelope card-icon"></i>
          <span class="card-title">消息提醒</span>
          <el-badge :value="unreadCount" :max="99" class="unread-badge" />
          <el-button type="text" class="more-link" @click="goToMoreMessage">更多<i class="fas fa-angle-right"></i></el-button>
        </div>
        <div class="card-content">
          <div class="message-list">
            <div class="message-item" v-for="msg in filteredMessageList" :key="msg.id" @click="viewMessageDetail(msg)" :class="{ 'msg-unread': msg.isRead === false }">
              <i :class="getMessageTypeIcon(msg.type)"></i>
              <div class="message-info">
                <div class="message-header-row">
                  <span class="message-sender">{{ msg.senderName || '系统' }}</span>
                  <span v-if="msg.priority && msg.priority !== 'normal'" class="msg-priority-mini" :class="'tag-' + msg.priority">{{ msg.priorityText }}</span>
                </div>
                <div class="message-summary">{{ msg.summary }}</div>
                <div class="message-time">{{ msg.receiveTime }}</div>
              </div>
            </div>
            <div v-if="filteredMessageList.length === 0" class="empty-placeholder">
              <el-icon size="32px" color="#bbb"><Box /></el-icon><br>暂无消息
            </div>
          </div>
          <el-button v-if="unreadCount > 0" class="mark-all-read-btn" @click="markAllAsRead">全部标为已读</el-button>
        </div>
      </div>

      <!-- 待办工作区块 -->
      <div class="card-block">
        <div class="card-header">
          <i class="fas fa-tasks card-icon"></i>
          <span class="card-title">待办工作</span>
          <el-badge :value="todoTotal" :max="99" class="todo-badge" />
          <el-button type="text" class="more-link" @click="goToMoreTodo">更多<i class="fas fa-angle-right"></i></el-button>
        </div>
        <div class="card-content">
          <div class="todo-list">
            <div class="todo-item" v-for="todo in todoList" :key="todo.id">
              <div class="todo-item-header">
                <div class="todo-name">{{ todo.name }}</div>
                <el-button size="small" type="primary" class="todo-handle-btn" @click.stop="handleFlowTask(todo)">办理</el-button>
              </div>
              <div class="todo-meta">
                <el-tag size="small" :type="getPriorityType(todo.priority)">{{ todo.priorityText }}</el-tag>
                <span class="todo-source">{{ todo.source }}</span>
                <span class="todo-deadline">{{ todo.planDate }}</span>
              </div>
            </div>
            <div v-if="todoList.length === 0" class="empty-placeholder">
              <el-icon size="32px" color="#bbb"><Box /></el-icon><br>暂无待办
            </div>
          </div>
          <div class="pagination-bar" v-if="todoTotal > pageSize">
            <el-button size="small" :disabled="currentPage <= 1" @click="prevPage">上一页</el-button>
            <span class="page-info">{{ currentPage }}/{{ totalPages }}</span>
            <el-button size="small" :disabled="currentPage >= totalPages" @click="nextPage">下一页</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 个性化设置抽屉 -->
    <el-drawer v-model="showSettingsDialog" title="个性化设置" size="500px" direction="rtl">
      <div class="settings-content">
        <div class="settings-section">
          <h3 class="settings-title">全部功能列表</h3>
          <div class="all-functions">
            <div
              v-for="func in allFunctions"
              :key="func.id"
              class="function-item"
              :class="{ disabled: selectedFunctions.length >= 8 && !isSelected(func.id) }"
              @click="toggleFunction(func)"
            >
              <svg-icon :icon-class="func.icon || 'form'" style="font-size: 18px; margin-right: 8px;" />
              <span>{{ func.name }}</span>
              <i v-if="isSelected(func.id)" class="fas fa-check selected-check"></i>
            </div>
          </div>
        </div>
        <div class="settings-section">
          <h3 class="settings-title">常用功能栏（已选 {{ selectedFunctions.length }}/8）</h3>
          <div class="selected-functions">
            <div
              v-for="(func, index) in selectedFunctions"
              :key="func.id"
              class="function-item selected"
              draggable="true"
              @dragstart="onDragStart(index)"
              @dragover.prevent
              @drop="onDragDrop(index)"
            >
              <svg-icon :icon-class="func.icon || 'form'" style="font-size: 18px; margin-right: 8px;" />
              <span>{{ func.name }}</span>
              <i class="fas fa-times remove-icon" @click.stop="removeFunction(func.id)"></i>
            </div>
            <div v-if="selectedFunctions.length === 0" class="empty-tips">请从左侧添加功能</div>
          </div>
        </div>
      </div>
      <div class="drawer-footer">
        <el-button @click="resetToDefault">恢复默认</el-button>
        <el-button type="primary" @click="saveSettings">保存</el-button>
      </div>
    </el-drawer>

    <!-- 通知公告预览弹窗 -->
    <el-dialog :title="noticePreviewTitle" v-model="noticePreviewVisible" width="680px" append-to-body class="notice-preview-dialog">
      <div class="notice-preview-meta">
        <el-tag size="small" :type="noticePreviewType === '1' ? 'warning' : 'success'">
          {{ noticePreviewType === '1' ? '通知' : '公告' }}
        </el-tag>
        <span class="notice-preview-info"><el-icon><User /></el-icon> {{ noticePreviewCreateBy }}</span>
        <span class="notice-preview-info"><el-icon><Clock /></el-icon> {{ noticePreviewCreateTime }}</span>
      </div>
      <div class="notice-preview-divider"></div>
      <div class="notice-preview-content" v-html="noticePreviewContent"></div>
    </el-dialog>

    <!-- 加载进度弹窗 -->
    <el-dialog v-model="loadingDialogVisible" title="处理中" width="400px" :close-on-click-modal="false" show-close>
      <div class="loading-content">
        <el-progress :percentage="loadingProgress" :stroke-width="20" status="success" />
        <p class="loading-text">{{ loadingText }}</p>
      </div>
    </el-dialog>

    <!-- 消息详情预览弹窗 -->
    <el-dialog :title="msgPreviewData.subject || '消息详情'" v-model="msgPreviewVisible" width="680px" append-to-body class="message-preview-dialog" @close="fetchInbox">
      <div class="msg-preview-meta">
        <span v-if="msgPreviewData.priority" class="msg-priority-tag" :class="'tag-' + msgPreviewData.priority">{{ msgPriorityText }}</span>
        <span v-if="msgPreviewData.typeText" class="msg-type-tag">{{ msgPreviewData.typeText }}</span>
        <span class="msg-preview-info"><el-icon><User /></el-icon> {{ msgPreviewData.senderName || '-' }}</span>
        <span v-if="msgPreviewData.senderDept" class="msg-preview-info msg-sender-dept">({{ msgPreviewData.senderDept }})</span>
        <span class="msg-preview-info"><el-icon><Clock /></el-icon> {{ msgPreviewData.createTime || '-' }}</span>
      </div>
      <div v-if="msgPreviewData.attachments && msgPreviewData.attachments.length > 0" class="msg-preview-attachments">
        <span class="msg-attachment-label"><i class="fas fa-paperclip"></i> 附件：</span>
        <span v-for="att in msgPreviewData.attachments" :key="att.id" class="msg-attachment-item">{{ att.fileName }}</span>
      </div>
      <div class="msg-preview-divider"></div>
      <div class="msg-preview-content">
        <p style="white-space: pre-wrap;">{{ msgPreviewData.content || '暂无内容' }}</p>
      </div>
      <template #footer>
        <el-button @click="msgPreviewVisible = false">关闭</el-button>
        <el-button v-if="canGoHandle" type="primary" @click="goToHandle">去办理</el-button>
      </template>
    </el-dialog>

    <!-- 工作流办理组件 -->
    <component :is="flowApproveComponent" v-model="flowBusinessId" :type="'0'" :taskId="flowTaskId" :showAnyNode="flowShowAnyNode" :formId="flowFormPath" @refresh="fetchTodoPage"></component>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, shallowRef, defineAsyncComponent } from 'vue';
import { User, Clock, Box } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { listNoticeTop, markNoticeRead, getNotice } from '@/api/system/notice'
import { listInbox, markAllRead as markAllAsReadApi, markAsRead, getMessage } from '@/api/system/message'
import { toDoPage } from '@/api/flow/execute'
import { batchTaskStatus } from '@/api/lowCode/flow'
import {getAppPath} from "@/utils/huidiandian.js";
import usePermissionStore from '@/store/modules/permission'
import { getAdminRouters } from '@/api/menu'
import { getPortalConfig, savePortalConfig } from '@/api/system/user'

const router = useRouter();

const permissionStore = usePermissionStore()

const noticeList = ref([]);

const messageList = ref([]);

const messageFilter = ref('unread');

const filteredMessageList = computed(() => {
  if (!Array.isArray(messageList.value)) return [];
  let result = [...messageList.value];
  if (messageFilter.value) {
    switch (messageFilter.value) {
      case 'unread':
        result = result.filter(m => !m.isRead);
        break;
      case 'read':
        result = result.filter(m => m.isRead);
        break;
    }
  }
  return result;
});

const unreadCount = ref(0);

const todoList = ref([]);

const todoTotal = ref(0);
const currentPage = ref(1);
const pageSize = 5;
const totalPages = computed(() => Math.ceil(todoTotal.value / pageSize));

const allFunctions = ref([]);
const functionsLoaded = ref(false);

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
      routes = res.data || []
      processRoutes(routes)
    }).catch((err) => {
      const msg = err?.message || ''
      if (msg.includes('无权访问')) {
        return
      }
      ElMessage.error('加载菜单失败')
    })
  }
}

function processRoutes(routes) {
  const flat = flattenRouters(routes, '')
  // 去重
  const seen = new Set()
  allFunctions.value = flat.filter(f => {
    if (seen.has(f.id)) return false
    seen.add(f.id)
    return true
  })
  functionsLoaded.value = true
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

const currentFunctions = ref([]);
const selectedFunctions = ref([]);
const showSettingsDialog = ref(false);



const noticePreviewVisible = ref(false);
const noticePreviewTitle = ref('');
const noticePreviewContent = ref('');
const noticePreviewType = ref('');
const noticePreviewCreateBy = ref('');
const noticePreviewCreateTime = ref('');

const msgPreviewVisible = ref(false);
const msgPreviewData = ref({});

// 工作流消息"去办理"：任务仍待办时缓存流程上下文（仅校验通过后赋值，与待办区块"办理"弹窗一致）
const msgFlowBizData = ref(null);
const canGoHandle = computed(() => !!msgFlowBizData.value);

const loadingDialogVisible = ref(false);
const loadingProgress = ref(0);
const loadingText = ref('');

const dragIndex = ref(-1);

// 工作流任务相关变量
const flowTaskId = ref('');
const flowBusinessId = ref('');
const flowShowAnyNode = ref(false);
const flowFormPath = ref('');
const flowApproveComponent = shallowRef(null);

// 异步组件导入映射（排除 _local：本地开发挂载源码，不进入 build:prod 产物）
const modules = import.meta.glob(['../**/*.vue', '!../**/dynamic/_local/**/*.vue'])

onMounted(() => {
  loadMenuFunctions();
  fetchData();
  document.body.classList.add('home-page-no-scroll');
});

onUnmounted(() => {
  document.body.classList.remove('home-page-no-scroll');
});

const fetchData = () => {
  // 获取通知公告
  listNoticeTop().then(res => {
    noticeList.value = (res.data || []).slice(0, 8).map(n => ({
      id: n.id,
      title: n.noticeTitle,
      publishDate: n.createTime ? n.createTime.substring(0, 10) : ''
    }));
  }).catch(() => {});

  // 获取消息提醒
  fetchInbox();

  // 获取待办工作
  fetchTodoPage();
};

const fetchInbox = () => {
  listInbox({pageNum: 1, pageSize: 8, filter: 'unread'}).then(res => {
    const rows = res.rows || [];
    unreadCount.value = res.total || 0;
    const priorityMap = { normal: '普通', important: '重要', urgent: '紧急' };
    const typeMap = { system: '系统消息', cooperation: '协作消息', approval: '审批消息', personal: '个人消息' };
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
      isRead: m.isRead !== undefined ? m.isRead : false,
      hasAttachment: m.hasAttachment
    }));
  }).catch(() => {});
};

const fetchTodoPage = () => {
  toDoPage({ pageNum: currentPage.value, pageSize: pageSize }).then(res => {
    const rows = res.rows || [];
    todoList.value = rows.map(t => {
      const pMap = { '0': 'low', '1': 'medium', '2': 'high', '3': 'urgent' };
      const ptMap = { '0': '低', '1': '中', '2': '高', '3': '紧急' };
      const priority = pMap[t.flowStatus] || 'medium';
      const priorityText = ptMap[t.flowStatus] || '中';
      return {
        id: t.id,
        name: t.nodeName || t.flowName || '',
        source: t.flowName || '工作流',
        priority,
        priorityText,
        planDate: t.createTime ? t.createTime.substring(0, 10) : '',
        businessId: t.businessId || '',
        formPath: t.formPath || '',
        formCustom: t.formCustom
      };
    });
    todoTotal.value = res.total || 0;
  }).catch(() => {});
};

const isSelected = (id) => {
  return selectedFunctions.value.some(f => f.id === id);
};

const toggleFunction = (func) => {
  if (selectedFunctions.value.length >= 8 && !isSelected(func.id)) {
    ElMessage.warning('最多只能选择8个功能');
    return;
  }
  if (isSelected(func.id)) {
    selectedFunctions.value = selectedFunctions.value.filter(f => f.id !== func.id);
  } else {
    selectedFunctions.value.push(func);
  }
};

const removeFunction = (id) => {
  selectedFunctions.value = selectedFunctions.value.filter(f => f.id !== id);
};

const onDragStart = (index) => {
  dragIndex.value = index;
};

const onDragDrop = (dropIndex) => {
  if (dragIndex.value === -1 || dragIndex.value === dropIndex) return;
  const item = selectedFunctions.value.splice(dragIndex.value, 1)[0];
  selectedFunctions.value.splice(dropIndex, 0, item);
  dragIndex.value = -1;
};

const resetToDefault = () => {
  selectedFunctions.value = allFunctions.value.slice(0, 5);
  ElMessage.success('已恢复默认配置');
};

const saveSettings = () => {
  currentFunctions.value = [...selectedFunctions.value];
  const configJson = JSON.stringify(selectedFunctions.value.map(f => f.id));
  savePortalConfig({ configJson }).then(() => {
    showSettingsDialog.value = false;
    ElMessage.success('设置已保存');
  }).catch(() => {
    ElMessage.error('保存配置失败');
  });
};

const getMessageTypeIcon = (type) => {
  const icons = {
    system: 'fas fa-cog message-type-icon',
    cooperation: 'fas fa-handshake message-type-icon',
    approval: 'fas fa-check-circle message-type-icon'
  };
  return icons[type] || 'fas fa-bell';
};

const getPriorityType = (priority) => {
  const types = {
    high: 'danger',
    medium: 'warning',
    low: 'info'
  };
  return types[priority] || 'info';
};

const msgPriorityText = computed(() => {
  const map = { normal: '普通', important: '重要', urgent: '紧急' };
  return map[msgPreviewData.value.priority] || msgPreviewData.value.priority || '普通';
});

const handleNavClick = (item) => {
  if (item.path) {
    router.push(getAppPath(item.path));
  }
};

const viewNoticeDetail = (notice) => {
  markNoticeRead(notice.id).catch(() => {});
  getNotice(notice.id).then(res => {
    const data = res.data;
    noticePreviewTitle.value = data.noticeTitle;
    noticePreviewContent.value = data.noticeContent;
    noticePreviewType.value = data.noticeType;
    noticePreviewCreateBy.value = data.createBy;
    noticePreviewCreateTime.value = data.createTime;
    noticePreviewVisible.value = true;
  });
};

const viewMessageDetail = (msg) => {
  markAsRead([msg.id]).catch(() => {});
  // 重置工作流"去办理"状态，避免上一条消息残留
  msgFlowBizData.value = null;
  getMessage(msg.id).then(res => {
    const data = res.data;
    msgPreviewData.value = {
      ...data,
      subject: data.subject || msg.subject || msg.summary || '',
      content: data.content || (data.params && data.params.content) || '',
      priority: data.priority || msg.priority || 'normal',
      senderName: data.senderName || msg.senderName || '',
      senderDept: data.senderDept || '',
      createTime: data.createTime || msg.receiveTime || '',
      typeText: msg.typeText || '',
      attachments: data.attachments || (data.params && data.params.attachments) || [],
      recipients: data.recipients || []
    };
    msgPreviewVisible.value = true;
    // 工作流消息：任务仍待办时准备"去办理"入口
    prepareMsgFlowHandle(data);
  });
};

// 工作流消息：校验任务仍待办，缓存流程上下文（"去办理"弹窗办理用）
const prepareMsgFlowHandle = (data) => {
  if (!data || data.bizType !== 'workflow' || !data.bizData) return;
  let bizData = data.bizData;
  if (typeof bizData === 'string') {
    try {
      bizData = JSON.parse(bizData);
    } catch (e) {
      return;
    }
  }
  const taskId = bizData && bizData.taskId;
  const businessId = String((bizData && bizData.businessId) || '');
  if (!taskId || !businessId.includes(':')) return;
  batchTaskStatus([taskId]).then(res => {
    const map = res.data || res || {};
    if (map[taskId] !== true) return;
    msgFlowBizData.value = bizData;
  }).catch(() => {});
};

// 工作流消息"去办理"：与待办区块"办理"一致，打开办理弹窗
const goToHandle = () => {
  const bizData = msgFlowBizData.value;
  if (!bizData) return;
  msgPreviewVisible.value = false;
  handleFlowTask({
    id: String(bizData.taskId),
    businessId: bizData.businessId || '',
    formPath: bizData.formPath || '',
    formCustom: bizData.formCustom
  });
};

const handleFlowTask = (todo) => {
  flowTaskId.value = todo.id;
  flowBusinessId.value = todo.businessId || '';
  flowShowAnyNode.value = false;

  const formPath = todo.formPath || 'system/leave/approve.vue';

  if (todo.businessId && todo.businessId.includes(':')) {
    // 低代码页面
    flowFormPath.value = formPath;
    flowApproveComponent.value = defineAsyncComponent(() => import('@/views/pc/lowCode/approve/index.vue'));
  } else if (todo.formCustom === 'N') {
    // 传统自定义表单
    const path = `../${formPath}`;
    if (modules[path]) {
      flowApproveComponent.value = defineAsyncComponent(modules[path]);
    }
  } else if (todo.formCustom === 'Y') {
    // 表单设计器
    flowFormPath.value = formPath;
    flowApproveComponent.value = defineAsyncComponent(() => import('@/views/pc/form/definition/formDialog.vue'));
  }
};

const markAllAsRead = () => {
  markAllAsReadApi().then(() => {
    // 更新本地所有消息的 isRead 状态
    messageList.value.forEach(m => { m.isRead = true; });
    ElMessage.success('已全部标记为已读');
  }).catch(() => {
    ElMessage.error('标记已读失败');
  });
};

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value--;
    fetchTodoPage();
  }
};

const nextPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value++;
    fetchTodoPage();
  }
};

const goToMoreNotice = () => {
  router.push(getAppPath('/flow/noticeList'));
};

const goToMoreMessage = () => {
  router.push(getAppPath('/flow/messageCenter'));
};

const goToMoreTodo = () => {
  router.push(getAppPath('/flow/todo'));
};
</script>

<style>
.work-portal-wrapper {
  height: 100%;
  overflow: hidden;
}
</style>

<style scoped>
.work-portal-container {
  padding: 20px;
  background-color: #f5f7fa;
  height: calc(100vh - 80px);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  position: relative;
}

.portal-header {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  overflow: hidden;
}

.card-header {
  height: 40px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  background: linear-gradient(135deg, #e8ecf4 0%, #dde3eb 100%);
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
  box-sizing: border-box;
}

.card-icon {
  font-size: 16px;
  color: #667eea;
  margin-right: 8px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.settings-btn {
  margin-left: auto;
  padding: 4px 8px;
  color: #667eea;
}

.settings-btn:hover {
  color: #764ba2;
  background: rgba(102, 126, 234, 0.1);
}

.more-link {
  margin-left: auto;
  color: #667eea;
  font-size: 14px;
  text-decoration: none;
}

.more-link:hover {
  color: #764ba2;
}

.unread-badge,
.todo-badge {
  margin-left: 8px;
}

.nav-buttons-area {
  display: flex;
  justify-content: flex-start;
  gap: 16px;
  flex-wrap: wrap;
  padding: 12px 16px;
  box-sizing: border-box;
  flex-shrink: 0;
}

.nav-button-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
  transition: all 0.3s;
  padding: 10px 16px;
  border-radius: 8px;
  min-width: 70px;
  box-sizing: border-box;
}

.nav-button-item:hover {
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
}

.nav-button-item i {
  font-size: 50px;
  color: #667eea;
  margin-bottom: 6px;
}

.nav-button-item span {
  font-size: 14px;
  color: #303133;
  white-space: nowrap;
}

.nav-button-item:hover i {
  color: #764ba2;
}

.nav-button-item:hover span {
  color: #764ba2;
}

.cards-container {
  display: flex;
  gap: 20px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  box-sizing: border-box;
}

.card-block {
  flex: 1;
  min-width: 0;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-sizing: border-box;
}

.card-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 10px 12px;
  scrollbar-width: thin;
  min-height: 0;
  box-sizing: border-box;
}

.card-content::-webkit-scrollbar {
  width: 6px;
}

.card-content::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

.card-content::-webkit-scrollbar-track {
  background: #f5f7fa;
}

.notice-list {
  display: flex;
  flex-direction: column;
}

.notice-item {
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background 0.2s;
}

.notice-item:hover {
  background: #f5f7fa;
  padding-left: 6px;
  border-radius: 4px;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-title {
  font-size: 14px;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-date {
  font-size: 12px;
  color: #909399;
}

.message-list {
  display: flex;
  flex-direction: column;
}

.message-item {
  display: flex;
  align-items: flex-start;
  padding: 10px 6px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background 0.2s;
}

.message-item:hover {
  background: #f5f7fa;
  border-radius: 4px;
}

.message-item:last-child {
  border-bottom: none;
}

.message-type-icon {
  font-size: 18px;
  color: #667eea;
  margin-right: 10px;
  flex-shrink: 0;
}

.message-info {
  flex: 1;
  min-width: 0;
}

.message-item.msg-unread {
  padding-left: 3px;
}

.message-item.msg-unread:hover {
  background: #e6edfe;
}

.message-header-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}

.message-sender {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}

.msg-priority-mini {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 11px;
  line-height: 1.4;
  &.tag-urgent { background: #fce4ec; color: #f44336; }
  &.tag-important { background: #fff3e0; color: #ff9800; }
  &.tag-normal { background: #e8f5e9; color: #4caf50; }
}

.message-summary {
  font-size: 14px;
  color: #303133;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-time {
  font-size: 12px;
  color: #909399;
}

.empty-placeholder {
  padding: 24px;
  text-align: center;
  color: #bbb;
  font-size: 12px;
  line-height: 1.8;
}

.mark-all-read-btn {
  width: 100%;
  margin-top: 10px;
  color: #667eea;
  border: 1px solid #667eea;
}

.mark-all-read-btn:hover {
  background: rgba(102, 126, 234, 0.1);
}

.todo-list {
  display: flex;
  flex-direction: column;
}

.todo-item {
  padding: 10px 6px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background 0.2s;
  display: flex;
  flex-direction: column;
}

.todo-item:hover {
  background: #f5f7fa;
  border-radius: 4px;
}

.todo-item:last-child {
  border-bottom: none;
}

.todo-name {
  font-size: 14px;
  color: #303133;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-top: 6px;
}

.todo-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.todo-source {
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
  padding: 2px 6px;
  border-radius: 3px;
}

.todo-deadline {
  font-size: 12px;
  color: #909399;
  margin-left: auto;
}

.pagination-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}

.page-info {
  font-size: 14px;
  color: #606266;
}

.settings-content {
  padding: 0 16px 68px;
}

.settings-section {
  margin-bottom: 24px;
}

.settings-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
}

.all-functions,
.selected-functions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.function-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  border: 2px solid transparent;
}

.function-item:hover {
  background: #e8ecf4;
}

.function-item.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.function-item.selected {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #ffffff;
}

.function-item i:first-child {
  margin-right: 8px;
  font-size: 16px;
}

.selected-check {
  margin-left: auto;
  color: #67c23a;
}

.selected .selected-check {
  color: #ffffff;
}

.remove-icon {
  margin-left: auto;
  color: #f56c6c;
  cursor: pointer;
}

.selected .remove-icon {
  color: rgba(255, 255, 255, 0.8);
}

.selected .remove-icon:hover {
  color: #ffffff;
}

.empty-tips {
  text-align: center;
  color: #909399;
  padding: 20px 0;
  font-size: 14px;
}

.drawer-footer {
  padding: 16px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
}

.detail-iframe {
  width: 100%;
  height: 70vh;
  border: none;
}

.loading-content {
  text-align: center;
  padding: 20px 0;
}

.loading-text {
  margin-top: 16px;
  color: #606266;
  font-size: 14px;
}
</style>

<style lang="scss">
.notice-preview-dialog {
  .el-dialog__body {
    padding: 0 20px 20px;
  }
  .notice-preview-meta {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 0;
    font-size: 12px;
    color: #888;
    .notice-preview-info {
      display: flex;
      align-items: center;
      gap: 4px;
    }
  }
  .notice-preview-divider {
    height: 1px;
    background: linear-gradient(to right, transparent, #e2e8f0, transparent);
    margin-bottom: 16px;
  }
  .notice-preview-content {
    font-size: 14px;
    line-height: 1.85;
    color: #2d3748;
    word-break: break-word;
    img {
      max-width: 100%;
      border-radius: 4px;
    }
    p {
      margin: 0 0 1em;
    }
    a {
      color: #409EFF;
      text-decoration: underline;
    }
  }
}

.message-preview-dialog {
  .el-dialog__body {
    padding: 0 20px 20px;
  }
  .msg-preview-meta {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 0;
    font-size: 12px;
    color: #888;
    .msg-preview-info {
      display: flex;
      align-items: center;
      gap: 4px;
    }
    .msg-priority-tag {
      display: inline-block;
      padding: 2px 8px;
      border-radius: 3px;
      font-size: 11px;
      &.tag-normal { background: #e8f5e9; color: #4caf50; }
      &.tag-important { background: #fff3e0; color: #ff9800; }
      &.tag-urgent { background: #fce4ec; color: #f44336; }
    }
  }
  .msg-type-tag {
    display: inline-block;
    padding: 2px 8px;
    border-radius: 3px;
    font-size: 11px;
    background: #e3f2fd;
    color: #1976d2;
  }

  .msg-sender-dept {
    color: #999;
  }

  .msg-preview-attachments {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    padding: 8px 0;
    font-size: 12px;
    color: #666;
    .msg-attachment-label {
      color: #888;
    }
    .msg-attachment-item {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 2px 8px;
      background: #f5f7fa;
      border-radius: 4px;
      color: #303133;
      i {
        color: #667eea;
        font-size: 11px;
      }
    }
  }

  .msg-preview-divider {
    height: 1px;
    background: linear-gradient(to right, transparent, #e2e8f0, transparent);
    margin-bottom: 16px;
  }
  .msg-preview-content {
    font-size: 14px;
    line-height: 1.85;
    color: #2d3748;
    word-break: break-word;
  }
}
</style>
