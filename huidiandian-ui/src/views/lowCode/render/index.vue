<template>
    <div class="lowcode-render-container" v-loading="loading">
        <template v-if="!loading">
            <template v-if="pageSchema">
                <AmisRenderer :schema="pageSchema" type="preview" />
            </template>
            <div v-else class="error-wrapper">
                <el-empty :description="errorMessage || '页面未找到或配置无法解析'"></el-empty>
            </div>
        </template>
    </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getPageByPath } from '@/api/lowCode/page'
import { getCurrentUserPermission } from '@/api/lowCode/modelRole'
import AmisRenderer from '@/components/lowCode/AmisRenderer.vue'
import useSettingsStore from '@/store/modules/settings'
import useTagsViewStore from '@/store/modules/tagsView'

const route = useRoute()
const settingsStore = useSettingsStore()
const tagsViewStore = useTagsViewStore()
const loading = ref(true)
const pageSchema = ref(null)
const errorMessage = ref('')

const loadPageSchema = async (path) => {
    if (!path) return
    loading.value = true
    errorMessage.value = ''
    pageSchema.value = null
    try {
        const res = await getPageByPath(path)
        if (res.code === 200 && res.data) {
            if (res.data.pageName) {
                route.meta.title = res.data.pageName
                settingsStore.setTitle(res.data.pageName)
                tagsViewStore.updateVisitedView(Object.assign({}, route, { title: res.data.pageName }))
            }
            if (res.data.schema) {
                try {
                    let parsedSchema = typeof res.data.schema === 'string'
                        ? JSON.parse(res.data.schema)
                        : res.data.schema

                    if (res.data.modelId) {
                        try {
                            const permRes = await getCurrentUserPermission(res.data.modelId)
                            if (permRes.code === 200 && permRes.data) {
                                if (permRes.data.canView === 0) {
                                    errorMessage.value = '抱歉，您没有对应的自定义模块数据查看权限'
                                    loading.value = false
                                    return
                                }
                                parsedSchema.data = {
                                    ...(parsedSchema.data || {}),
                                    _lc_permissions: permRes.data
                                }
                            }
                        } catch (permError) {
                            console.error('Failed to get model permissions', permError)
                        }
                    }

                    pageSchema.value = parsedSchema
                } catch (e) {
                    console.error('schema parse error', e)
                    errorMessage.value = '页面解析出错：JSON Schema 格式异常'
                }
            } else {
                errorMessage.value = '该页面尚未配置内容，请在设计器中完成配置'
            }
        } else {
            errorMessage.value = res.msg || '页面查无该路由'
        }
    } catch (error) {
        errorMessage.value = error.message || '网络请求出错'
    } finally {
        loading.value = false
    }
}

watch(() => route.params.pagePath, (newPath) => {
    if (route.path.startsWith('/lc/') && newPath) {
        if (route.query.pageName) {
            route.meta.title = route.query.pageName
            settingsStore.setTitle(route.query.pageName)
            tagsViewStore.updateVisitedView(Object.assign({}, route, { title: route.query.pageName }))
        }
        loadPageSchema(newPath)
    }
})

onMounted(() => {
    const path = route.params.pagePath
    if (path) {
        if (route.query.pageName) {
            route.meta.title = route.query.pageName
            settingsStore.setTitle(route.query.pageName)
            tagsViewStore.updateVisitedView(Object.assign({}, route, { title: route.query.pageName }))
        }
        loadPageSchema(path)
    } else {
        loading.value = false
        errorMessage.value = '未能提取到目标页面路径'
    }
})
</script>

<style scoped>
.lowcode-render-container {
    width: 100%;
    height: 100%;
    min-height: calc(100vh - 84px);
    /* 视乎你的 Layout */
    background-color: var(--el-bg-color, #ffffff);
}

.error-wrapper {
    padding-top: 10vh;
}
</style>
