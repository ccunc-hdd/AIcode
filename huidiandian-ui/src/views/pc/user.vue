<template>
    <div class="user-layout-center">
        <!-- Soft Airy Background -->
        <div class="center-bg-gradient"></div>

        <div class="center-stage-container">
            <!-- Functional Soft Sidebar -->
            <aside class="center-sidebar">
                <div class="sidebar-user-anchor">
                    <div class="anchor-avatar-wrap">
                        <el-avatar :size="64" :src="userStore.avatar" class="anchor-avatar" />
                        <div class="status-indicator-online"></div>
                    </div>
                    <div class="anchor-info">
                        <h3 class="anchor-name">{{ userStore.nickName }}</h3>
                    </div>
                </div>

                <nav class="center-nav-list">
                    <el-menu :default-active="activeMenu" class="soft-sidebar-menu" @select="handleUserMenuSelect">
                        <el-menu-item :index="getAppPath('/user-mode')" class="center-menu-item">
                            <svg-icon icon-class="dashboard" />
                            <template #title><span class="item-title">首页</span></template>
                        </el-menu-item>
                        <user-menu-item v-for="route in userSidebarRouters" :key="route.path" :item="route"
                            :base-path="getAppPath('/user-mode')" />
                    </el-menu>
                </nav>
            </aside>

            <!-- Content Area -->
            <main class="center-main-viewport">
                <header class="center-header">
                    <div class="center-breadcrumb">
                        <span class="root home-link" @click="router.push(getAppPath('/user-mode'))">首页</span>
                        <el-icon class="sep">
                            <ArrowRight />
                        </el-icon>
                        <span class="current">{{ activeTitle }}</span>
                    </div>
                    <div class="center-header-actions">
                        <el-dropdown @command="handleWorkspaceCommand">
                            <span class="header-icon workspace-trigger">
                                <el-icon>
                                    <Monitor />
                                </el-icon>
                                <span class="workspace-label">切换</span>
                            </span>
                            <template #dropdown>
                                <el-dropdown-menu>
                                    <el-dropdown-item command="index">管理端</el-dropdown-item>
                                    <el-dropdown-item command="dev">开发端</el-dropdown-item>
                                    <el-dropdown-item command="portal">首页</el-dropdown-item>
                                </el-dropdown-menu>
                            </template>
                        </el-dropdown>
                        <el-divider direction="vertical" />
                        <el-button link class="logout-btn-header" @click="logout">
                            <el-icon class="header-icon">
                                <SwitchButton />
                            </el-icon>
                            <span class="logout-text">退出</span>
                        </el-button>
                    </div>
                </header>

                <section class="center-content">
                    <Transition name="center-fade" mode="out-in">
                        <div v-if="isHomePage" class="center-overview-card">
                            <div class="overview-hero">
                                <div class="hero-text">
                                    <h1>欢迎回来，{{ userStore.nickName }}</h1>
                                    <p>您的个人工作空间已同步，随时可以开始管理。</p>
                                </div>
                                <div class="hero-illustration">
                                    <div class="abstract-shape"></div>
                                </div>
                            </div>
                            <div class="stats-row">
                                <div class="mini-stat-card">
                                    <div class="stat-icon b-blue"><el-icon>
                                            <Folder />
                                        </el-icon></div>
                                    <div class="stat-body">
                                        <span class="s-val">{{ permissionStore.sidebarRouters.length }}</span>
                                        <span class="s-lbl">资源项</span>
                                    </div>
                                </div>
                                <div class="mini-stat-card">
                                    <div class="stat-icon b-green"><el-icon>
                                            <User />
                                        </el-icon></div>
                                    <div class="stat-body">
                                        <span class="s-val">{{ userStore.roles.length }}</span>
                                        <span class="s-lbl">角色权限</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                        <div v-else class="feature-canvas-card">
                            <router-view v-slot="{ Component }">
                                <transition name="center-fade" mode="out-in">
                                    <component :is="Component" />
                                </transition>
                            </router-view>
                        </div>
                    </Transition>
                </section>
            </main>
        </div>
    </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import useUserStore from '@/store/modules/user'
import useAppStore from '@/store/modules/app'
import usePermissionStore from '@/store/modules/permission'
import { useRouter, useRoute } from 'vue-router'
import { constantRoutes } from '@/router'
import { ElMessageBox } from 'element-plus'
import UserMenuItem from './UserMenuItem'
import { SwitchButton, ArrowRight, Bell, Monitor, Folder, User } from '@element-plus/icons-vue'
import useTagsViewStore from '@/store/modules/tagsView'
import { getAppPath } from '@/utils/huidiandian'
import { isExternal } from '@/utils/validate'

const userStore = useUserStore()
const permissionStore = usePermissionStore()
const router = useRouter()
const route = useRoute()
const tagsViewStore = useTagsViewStore()

const activeMenu = ref(route.path)
const activeTitle = ref('首页')

const isHomePage = computed(() => {
    return route.path === getAppPath('/user-mode')
})

// 只显示动态加载的用户端路由（过滤掉 constantRoutes 中的管理端固定路由）
const constantPaths = new Set(constantRoutes.map(r => r.path))
const userSidebarRouters = computed(() =>
    permissionStore.sidebarRouters.filter(r => !constantPaths.has(r.path))
)

onMounted(() => {
    if (permissionStore.sidebarRouters.length <= constantRoutes.length) {
        permissionStore.generateRoutes('user')
    }
})

watch(() => route.path, (newPath) => {
    activeMenu.value = newPath
    // 直接从路由元信息获取标题，比递归查找更可靠
    activeTitle.value = route.meta?.title || '首页'
}, { immediate: true })

// 菜单选中事件：index 就是 UserMenuItem 生成的完整路径（如 /user-mode/flow/definition）
// 只调用 el-menu-item 的告导航，不会触发 el-sub-menu 的头部点击
function handleUserMenuSelect(index) {
    if (!index) return
    if (isExternal(index)) {
        window.open(index, '_blank')
        return
    }
    if (index.includes('/user-mode') === false) return
    router.push(index)
}

const handleWorkspaceCommand = (command) => {
    if (command === 'user') return

    useTagsViewStore().delAllViews()

    // 各终端对应的 role 和跳转目标路径
    const terminalMap = {
        index: { role: 'admin', targetPath: '/index' },
        admin: { role: 'admin', targetPath: '/index' },
        dev:   { role: 'dev',   targetPath: '/dev' },
        portal: { role: 'portal', targetPath: '/portal' },
    }
    const { role, targetPath } = terminalMap[command] || { role: command, targetPath: '/' + command }

    // 与 Navbar.handleRoleSwitch 保持一致：先同步更新 context，再生成路由，再跳转
    const appKey = sessionStorage.getItem('App-Id') || null
    useAppStore().setContext({ appKey, terminal: role })

    permissionStore.generateRoutes(role).then(() => {
        const finalUrl = getAppPath(targetPath)
        if (import.meta.env.PROD) {
            location.href = finalUrl
        } else {
            router.push(finalUrl)
        }
    })
}

function findRouteByPath(routes, path) {
    for (const r of routes) {
        if (r.path === path) return r
        if (r.children) {
            const found = findRouteByPath(r.children, path)
            if (found) return found
        }
    }
    return null
}

function logout() {
    ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(() => {
        userStore.logOut().then((appId) => {
            if (appId) {
                location.href = `/app/${appId}/login`
            } else {
                location.href = '/login'
            }
        })
    }).catch(() => { });
}
</script>

<style lang="scss" scoped>
.user-layout-center {
    min-height: 100vh;
    width: 100vw;
    background-color: #F0F7FF;
    color: #1E293B;
    font-family: 'Inter', sans-serif;
    display: flex;
    justify-content: center;
    align-items: center;
    position: relative;
    overflow: hidden;
}

.center-bg-gradient {
    position: absolute;
    inset: 0;
    background: radial-gradient(circle at 0% 0%, #E0F2FE 0%, transparent 50%),
        radial-gradient(circle at 100% 100%, #DBEAFE 0%, transparent 50%);
    opacity: 0.6;
    z-index: 1;
}

.center-stage-container {
    position: relative;
    z-index: 10;
    width: 96vw;
    max-width: 1400px;
    height: 92vh;
    background: rgba(255, 255, 255, 0.4);
    backdrop-filter: blur(20px);
    border: 1px solid rgba(255, 255, 255, 0.5);
    border-radius: 32px;
    display: grid;
    grid-template-columns: 280px 1fr;
    box-shadow: 0 40px 100px -20px rgba(96, 165, 250, 0.2);
    overflow: hidden;
}

/* --- Sidebar --- */
.center-sidebar {
    background: rgba(255, 255, 255, 0.6);
    border-right: 1px solid rgba(0, 0, 0, 0.03);
    display: flex;
    flex-direction: column;
    padding: 40px 20px;
}

.sidebar-user-anchor {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    margin-bottom: 40px;
    padding: 0 12px;
    text-align: center;

    .anchor-avatar-wrap {
        position: relative;

        .anchor-avatar {
            border: 2px solid #fff;
            box-shadow: 0 8px 16px rgba(0, 0, 0, 0.05);
        }

        .status-indicator-online {
            position: absolute;
            bottom: 2px;
            right: 2px;
            width: 12px;
            height: 12px;
            background: #10B981;
            border: 2px solid #fff;
            border-radius: 50%;
        }
    }

    .anchor-info {
        .anchor-name {
            font-size: 16px;
            font-weight: 700;
            margin: 0;
            color: #1E293B;
        }

        .anchor-id {
            font-size: 11px;
            font-weight: 600;
            color: #64748B;
            margin: 2px 0 0;
        }
    }
}

.nav-group-title {
    font-size: 11px;
    font-weight: 800;
    color: #94A3B8;
    letter-spacing: 0.15em;
    margin-bottom: 24px;
    padding-left: 12px;
}

.soft-sidebar-menu {
    background: transparent !important;
    border: none !important;

    :deep(.el-menu-item),
    :deep(.el-sub-menu__title) {
        height: 48px !important;
        line-height: 48px !important;
        border-radius: 12px;
        margin-bottom: 4px;
        color: #64748B !important;
        font-weight: 600;
        font-size: 14px;
        transition: all 0.3s;

        &:hover {
            background: #fff !important;
            color: #60A5FA !important;
        }

        svg {
            font-size: 18px;
            margin-right: 12px;
        }
    }

    :deep(.el-menu-item.is-active) {
        background: #fff !important;
        color: #3B82F6 !important;
        font-weight: 700;
        box-shadow: 0 4px 12px rgba(96, 165, 250, 0.15);
    }
}

.sidebar-bottom-meta {
    margin-top: auto;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 12px;

    .meta-tag {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 10px;
        font-weight: 700;
        color: #94A3B8;

        .dot {
            width: 5px;
            height: 5px;
            border-radius: 50%;
            background: #60A5FA;
        }
    }

    .logout-btn-center {
        color: #F43F5E !important;
        font-size: 18px;
    }
}

/* --- Main Area --- */
.center-main-viewport {
    display: flex;
    flex-direction: column;
    overflow: hidden;
}

.center-header {
    height: 80px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 40px;
    border-bottom: 1px solid rgba(0, 0, 0, 0.03);
}

.center-breadcrumb {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 13px;
    font-weight: 600;

    .root {
        color: #94A3B8;
    }

    .home-link {
        cursor: pointer;
        transition: color 0.2s;

        &:hover {
            color: #3B82F6;
        }
    }

    .sep {
        font-size: 10px;
        color: #CBD5E1;
    }

    .current {
        color: #1E293B;
    }
}

.center-header-actions {
    display: flex;
    align-items: center;
    gap: 20px;

    .header-icon {
        font-size: 20px;
        color: #64748B;
        cursor: pointer;
        transition: 0.2s;

        &:hover {
            color: #3B82F6;
        }
    }

    .workspace-trigger {
        display: flex;
        align-items: center;
        gap: 6px;
        outline: none;
        padding: 4px 8px;
        border-radius: 8px;
        transition: 0.2s;

        &:hover {
            background: rgba(59, 130, 246, 0.05);
            color: #3B82F6;
        }

        .workspace-label {
            font-size: 13px;
            font-weight: 600;
        }
    }

    .logout-btn-header {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: 0 4px;
        color: #64748B !important;
        font-weight: 600;
        transition: 0.2s;

        &:hover {
            color: #F43F5E !important;

            .header-icon {
                color: #F43F5E;
            }
        }

        .logout-text {
            font-size: 13px;
        }
    }
}

.center-content {
    flex: 1;
    padding: 40px;
    overflow-y: auto;
}

.center-overview-card {
    .overview-hero {
        background: linear-gradient(135deg, #3B82F6, #60A5FA);
        border-radius: 24px;
        padding: 40px;
        display: flex;
        justify-content: space-between;
        align-items: center;
        color: #fff;
        margin-bottom: 32px;
        box-shadow: 0 20px 40px -10px rgba(59, 130, 246, 0.4);

        h1 {
            font-family: 'Plus Jakarta Sans', sans-serif;
            font-size: 32px;
            font-weight: 800;
            margin: 0 0 12px;
        }

        p {
            font-size: 16px;
            opacity: 0.9;
            font-weight: 500;
        }
    }
}

.stats-row {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 24px;

    .mini-stat-card {
        background: #fff;
        border-radius: 20px;
        padding: 24px;
        display: flex;
        align-items: center;
        gap: 20px;
        box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);

        .stat-icon {
            width: 48px;
            height: 48px;
            border-radius: 12px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 20px;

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
            font-size: 20px;
            font-weight: 800;
            color: #1E293B;
        }

        .s-lbl {
            font-size: 12px;
            font-weight: 600;
            color: #94A3B8;
            text-transform: uppercase;
            letter-spacing: 0.05em;
        }
    }
}

.feature-canvas-card {
    background: #fff;
    border-radius: 24px;
    padding: 32px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);
    height: 100%;

    .canvas-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 32px;

        .title-strip {
            display: flex;
            align-items: center;
            gap: 12px;

            .blue-bar {
                width: 4px;
                height: 24px;
                background: #3B82F6;
                border-radius: 2px;
            }

            h2 {
                font-size: 24px;
                font-weight: 800;
                margin: 0;
                color: #1E293B;
            }
        }
    }
}

.iframe-wrapper {
    padding: 0 !important;
    overflow: hidden;
    display: flex;
    flex-direction: column;

    .content-iframe {
        width: 100%;
        height: 100%;
        flex: 1;
        border: none;
        border-radius: 24px;
    }
}

.center-soft-table {
    :deep(.el-table__header-wrapper) th {
        background: #F8FAFC !important;
        color: #64748B;
        font-weight: 700;
        border-bottom: none;
        font-size: 11px;
    }

    :deep(.el-table__row) {
        color: #1E293B;
        font-weight: 500;

        &:hover td {
            background: #F8FAFC !important;
        }
    }

    :deep(td) {
        border-bottom: 1px solid #F1F5F9;
    }
}

.row-action-btn {
    font-weight: 700 !important;
    color: #3B82F6 !important;
}

/* --- Transition --- */
.center-fade-enter-active,
.center-fade-leave-active {
    transition: all 0.3s ease;
}

.center-fade-enter-from {
    opacity: 0;
    transform: translateY(10px);
}

.center-fade-leave-to {
    opacity: 0;
    transform: translateY(-10px);
}
</style>
