<template>
    <div v-if="!item.hidden">
        <template
            v-if="hasOneShowingChild(item.children, item) && (!onlyOneChild.children || onlyOneChild.noShowingChildren) && !item.alwaysShow">
            <el-menu-item v-if="onlyOneChild.meta" :index="resolvePath(onlyOneChild.path)" class="center-menu-item">
                <svg-icon :icon-class="onlyOneChild.meta.icon || (item.meta && item.meta.icon)" />
                <template #title>
                    <span class="item-title" :title="hasTitle(onlyOneChild.meta.title)">{{ onlyOneChild.meta.title
                    }}</span>
                </template>
            </el-menu-item>
        </template>

        <el-sub-menu v-else ref="subMenu" :index="resolvePath(item.path)" teleported class="center-sub-nav">
            <template v-if="item.meta" #title>
                <svg-icon :icon-class="item.meta && item.meta.icon" />
                <span class="item-title" :title="hasTitle(item.meta.title)">{{ item.meta.title }}</span>
            </template>
            <user-menu-item v-for="(child, index) in item.children" :key="child.path + index" :is-nest="true"
                :item="child" :base-path="resolvePath(item.path)" />
        </el-sub-menu>
    </div>
</template>

<script setup>
import { ref } from 'vue'
import { isExternal } from '@/utils/validate'
import { getNormalPath, getAppPath } from '@/utils/huidiandian'

const props = defineProps({
    // route object
    item: {
        type: Object,
        required: true
    },
    isNest: {
        type: Boolean,
        default: false
    },
    basePath: {
        type: String,
        default: ''
    }
})

const onlyOneChild = ref(null)

function hasOneShowingChild(children = [], parent) {
    if (!children) {
        children = []
    }
    const showingChildren = children.filter(item => {
        if (item.hidden) {
            return false
        } else {
            // Temp set(will be used if only has one showing child)
            onlyOneChild.value = item
            return true
        }
    })

    // When there is only one child router, the child router is displayed by default
    if (showingChildren.length === 1) {
        return true
    }

    // Show parent if there are no child router to display
    if (showingChildren.length === 0) {
        onlyOneChild.value = { ...parent, noShowingChildren: true }
        return true
    }

    return false
}

// 提取 basePath 中终端根之前的部分（如 /app/x/user-mode/my-work-portal → /app/x/user-mode）
function resolveTerminalRoot(basePath) {
    const match = /^(?:\/app\/[^/]+)?\/(?:user-mode|portal|dev)(?=\/|$)/.exec(basePath || '')
    return match ? match[0] : ''
}

function resolvePath(routePath, routeQuery) {
    if (isExternal(routePath)) {
        return routePath
    }
    if (isExternal(props.basePath)) {
        return props.basePath
    }
    // /dynamic 绝对注册路由：保留终端根，父目录段不再拼进链接
    const isRegistryPath = typeof routePath === 'string' && /^\/(mobile\/)?dynamic\//.test(routePath)
    const target = isRegistryPath
        ? resolveTerminalRoot(props.basePath) + routePath
        : props.basePath + '/' + routePath
    if (routeQuery) {
        let query = JSON.parse(routeQuery)
        return { path: getAppPath(getNormalPath(target)), query: query }
    }
    return getAppPath(getNormalPath(target))
}

function hasTitle(title) {
    if (title && title.length > 5) {
        return title
    } else {
        return ""
    }
}
</script>

<style lang="scss" scoped>
.item-title {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}
</style>
