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
            <van-badge :content="0" color="#F43F5E">
              <van-icon name="bell" size="22" color="#fff" />
            </van-badge>
            <van-image round width="40" height="40" :src="userStore.avatar" class="header-avatar" />
          </div>
        </div>

        <!-- Hero Card -->
        <div class="hero-card">
          <div class="card-bg">
            <img src="@/assets/images/mobile-dashboard-hero.png" alt="Hero" />
          </div>
          <div class="card-content">
            <div class="stat-main">
              <span class="stat-label">当前应用空间</span>
              <span class="stat-value">{{ currentAppName ||"惠点点智能开发平台"}}</span>
            </div>
            <div class="stat-sub">
              <p>资源项: {{ permissionStore.sidebarRouters.length }}</p>
              <!-- <van-button size="mini" plain round hair-line class="card-btn" @click="showAppSwitcher = true">切换应用</van-button> -->
            </div>
          </div>
        </div>
      </div>
    </header>

    <!-- Main Content -->
    <main class="dashboard-main">
      <!-- Notice Section -->
      <section class="section">
        <van-notice-bar mode="link" left-icon="volume-o" background="rgba(59, 130, 246, 0.05)" color="#3B82F6"
          text="新版本 v1.5.0 已发布，新增移动端低代码预览功能。" class="custom-notice" />
      </section>

      <!-- Quick Actions -->
      <section class="section">
        <div class="section-header">
          <h3 class="section-title">常用功能</h3>
          <span class="section-more" @click="showAllMenus = true">全部</span>
        </div>
        <div class="apps-grid">
          <div class="app-item" v-for="item in quickApps" :key="item.name" @click="handleAppClick(item)">
            <div class="app-icon-wrap" :style="{ background: item.bg }">
              <svg-icon :icon-class="item.icon" style="font-size: 24px; color: #fff" />
            </div>
            <span class="app-name">{{ item.name }}</span>
          </div>
        </div>
      </section>

      <!-- System Stats -->
      <section class="section">
        <div class="section-header">
          <h3 class="section-title">系统状态</h3>
        </div>
        <div class="stats-row">
          <div class="stat-card">
            <div class="stat-icon-wrap b-blue">
              <van-icon name="shield-check" />
            </div>
            <div class="stat-info">
              <span class="s-val">{{ userStore.roles.length }}</span>
              <span class="s-lbl">权限角色</span>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon-wrap b-green">
              <van-icon name="cluster-o" />
            </div>
            <div class="stat-info">
              <span class="s-val">99.8%</span>
              <span class="s-lbl">系统可用性</span>
            </div>
          </div>
        </div>
      </section>

      <!-- Recent Activity -->
      <section class="section">
        <div class="section-header">
          <h3 class="section-title">最近动态</h3>
        </div>
        <div class="activity-list">
          <van-cell title="模型字段更新" label="10分钟前 · 系统底层更新" icon="records" is-link />
          <van-cell title="流转日志审核" label="1小时前 · 流程管理" icon="todo-list-o" is-link />
        </div>
      </section>
    </main>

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
import { showToast } from 'vant'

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

const currentAppName = computed(() => {
  if (currentAppId.value === 'main' || !currentAppId.value) {
    return settingsStore.systemName || '系统主管理端'
  }
  const app = activeApps.value.find(a => a.appKey === currentAppId.value)
  return app ? app.appName : currentAppId.value
})

const quickApps = computed(() => {
  const routers = permissionStore.sidebarRouters.filter(r => !r.hidden && r.children && r.children.length > 0)
  if (routers.length === 0) return []

  // 取第一个目录的前四个子菜单
  const firstDir = routers[1]
  return firstDir.children.slice(0, 4).map((child, index) => {
    let fullPath = child.path
    if (!fullPath.startsWith('/')) {
      fullPath = (firstDir.path + '/' + child.path).replace(/\/+/g, '/')
    }
    return {
      name: child.meta?.title || '未命名',
      icon: child.meta?.icon || 'apps-o',
      bg: gradients[index % gradients.length],
      path: fullPath
    }
  })
})

// 过滤出有子节点的菜单组作为平铺展示
const menuGroups = computed(() => {
  return permissionStore.sidebarRouters.filter(item => !item.hidden && item.children && item.children.length > 0)
})

onMounted(() => {
  // 获取系统名称配置
  settingsStore.getSystemName()
  
  // 只有处于主应用时才请求应用列表
  if (!sessionStorage.getItem('App-Id')) {
    fetchApps()
  }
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

const handleAppClick = (app) => {
  if (app.path) {
    router.push(getAppPath(app.path))
  }
}

const navigateTo = (parent, child) => {
  showAllMenus.value = false
  let path = child.path
  if (!path.startsWith('/')) {
    path = (parent.path + '/' + child.path).replace(/\/+/g, '/')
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
    padding: 24px;
    height: 100%;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    color: #fff;

    .stat-label {
      font-size: 13px;
      opacity: 0.8;
      font-weight: 600;
    }

    .stat-value {
      display: block;
      font-size: 32px;
      font-weight: 800;
      margin-top: 4px;
    }

    .stat-sub {
      display: flex;
      justify-content: space-between;
      align-items: flex-end;

      p {
        font-size: 11px;
        margin: 0;
        opacity: 0.8;
      }

      .card-btn {
        background: rgba(255, 255, 255, 0.2);
        border: rgba(255, 255, 255, 0.4);
        color: #fff;
        padding: 0 10px;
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

    .section-title {
      font-size: 18px;
      font-weight: 800;
      color: #1E293B;
      margin: 0;
    }

    .section-more {
      font-size: 13px;
      color: #3B82F6;
      font-weight: 600;
    }
  }
}

.custom-notice {
  border-radius: 12px;
  overflow: hidden;
  font-weight: 500;
  height: 36px;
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
    }
  }
}

/* Stats Row */
.stats-row {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;

  .stat-card {
    background: #fff;
    border-radius: 20px;
    padding: 20px;
    display: flex;
    align-items: center;
    gap: 12px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);

    .stat-icon-wrap {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 18px;

      &.b-blue {
        background: #EFF6FF;
        color: #3B82F6;
      }

      &.b-green {
        background: #ECFDF5;
        color: #10B981;
      }
    }

    .s-val {
      display: block;
      font-size: 16px;
      font-weight: 800;
      color: #1E293B;
    }

    .s-lbl {
      font-size: 10px;
      font-weight: 600;
      color: #94A3B8;
      text-transform: uppercase;
    }
  }
}

/* Activity List */
.activity-list {
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);

  :deep(.van-cell) {
    padding: 16px 20px;

    .van-cell__title {
      font-weight: 700;
      color: #1E293B;
    }

    .van-cell__label {
      font-weight: 500;
    }

    .van-icon {
      color: #3B82F6;
      font-size: 20px;
      margin-right: 8px;
    }
  }
}

/* Tabbar */
.custom-tabbar {
  height: 70px;
  border-top-left-radius: 24px;
  border-top-right-radius: 24px;
  box-shadow: 0 -10px 30px rgba(0, 0, 0, 0.03);

  :deep(.van-tabbar-item__icon) {
    font-size: 22px;
    margin-bottom: 4px;
  }

  :deep(.van-tabbar-item__text) {
    font-weight: 700;
    font-size: 11px;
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
