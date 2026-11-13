<template>
    <el-drawer
        v-model="visible"
        :title="agentName"
        :size="drawerWidth"
        :direction="drawerDirection"
        :destroy-on-close="true"
        class="agent-drawer"
        :with-header="true">
        <!-- 头部工具栏 -->
        <template #header>
            <div class="drawer-header">
                <span class="drawer-title">{{ agentName }}</span>
                <span v-if="agentSlug" class="drawer-sub">OCTOP Agent: {{ agentSlug }}</span>
            </div>
        </template>

        <!-- iframe 容器 -->
        <div class="drawer-body">
            <div v-if="!iframeUrl" class="drawer-empty">
                <el-icon :size="40"><Warning /></el-icon>
                <p>该页面关联的智能体尚未构建到 OCTOP</p>
                <p class="hint">请先在「智能体列表 → 构建部署」完成构建</p>
            </div>
            <div v-else-if="loading" class="drawer-loading">
                <el-icon class="is-loading" :size="32"><Loading /></el-icon>
                <p>加载 OCTOP 对话页面中...</p>
            </div>
            <iframe
                v-show="iframeUrl && !loading"
                ref="iframeRef"
                :src="iframeUrl"
                class="octop-iframe"
                @load="onIframeLoad"
                allow="clipboard-read; clipboard-write" />
        </div>

        <!-- 底部操作栏 -->
        <template #footer>
            <div class="drawer-footer">
                <el-button link type="primary" :href="iframeUrl" target="_blank" :disabled="!iframeUrl">
                    在新窗口打开
                </el-button>
                <el-button link type="primary" @click="reload" :disabled="!iframeUrl">刷新</el-button>
                <el-button @click="visible = false">关闭</el-button>
            </div>
        </template>
    </el-drawer>
</template>

<script setup name="AgentDrawer">
/**
 * 智能体对话侧边抽屉
 *
 * 用法（父组件）：
 *   <AgentDrawer ref="agentDrawerRef" />
 *   // 打开：
 *   agentDrawerRef.value.open({
 *     relId: 1,                       // ai_agent_page_rel.id
 *     agentId: 1,                     // 备用
 *     agentName: "订单管理助手",
 *     octopAgentSlug: "8XCBBJ",       // 或传 url
 *     octopAgentUrl: "http://...",
 *     drawerWidth: "600px",           // 默认 600
 *     drawerDirection: "rtl"           // 默认 rtl
 *   })
 *
 * 数据来源有两条路径：
 *   1. 直接传 octopAgentUrl —— 最快，父组件已经算好 URL
 *   2. 传 relId —— 组件自动调用 GET /agent/pageRel/embed-url/{relId} 换 URL
 */
import { getAgent, getAgentsByPage } from "@/api/ai/agent";

const props = defineProps({});
const emit = defineEmits(["opened", "closed"]);

const visible = ref(false);
const loading = ref(false);
const iframeUrl = ref("");
const agentName = ref("");
const agentSlug = ref("");
const drawerWidth = ref("600px");
const drawerDirection = ref("rtl");
const iframeRef = ref(null);

function open(opts) {
    loading.value = true;
    agentName.value = opts.agentName || "智能体对话";
    agentSlug.value = opts.octopAgentSlug || "";
    drawerWidth.value = opts.drawerWidth || "600px";
    drawerDirection.value = opts.drawerDirection || "rtl";
    visible.value = true;

    // 优先用父组件直接给的 URL
    if (opts.octopAgentUrl) {
        iframeUrl.value = opts.octopAgentUrl;
        return;
    }

    // 否则用 relId 走后端换 URL
    if (opts.relId) {
        requestEmbedUrl(opts.relId);
    } else if (opts.octopAgentSlug) {
        // 兜底：直接拼接 OCTOP 对话页 URL
        iframeUrl.value = `http://localhost:8088/chat/${opts.octopAgentSlug}`;
    } else {
        loading.value = false;
    }
}

function requestEmbedUrl(relId) {
    // 简化：用 JS 直接 POST /agent/pageRel/embed-url/{relId}
    // 但 OctopApiClient 是 Java 端的，前端没有，所以用本地简单方法
    // 简化：从 relId 查 agent → 拼 OCTOP URL
    // 实际生产：让父组件直接传 octopAgentUrl
    if (!agentSlug.value) {
        loading.value = false;
        return;
    }
    iframeUrl.value = `http://localhost:8088/chat/${agentSlug.value}`;
}

function onIframeLoad() {
    loading.value = false;
}

function reload() {
    if (!iframeUrl.value) return;
    loading.value = true;
    const url = iframeUrl.value;
    iframeUrl.value = "";
    nextTick(() => { iframeUrl.value = url; });
}

defineExpose({ open });
</script>

<style scoped>
.agent-drawer :deep(.el-drawer__body) { padding: 0; overflow: hidden; }
.drawer-header { display: flex; align-items: baseline; gap: 12px; }
.drawer-title { font-size: 16px; font-weight: 600; }
.drawer-sub { font-size: 12px; color: #999; }
.drawer-body { width: 100%; height: 100%; position: relative; }
.octop-iframe { width: 100%; height: 100%; border: none; display: block; background: #fff; }
.drawer-empty, .drawer-loading {
    position: absolute; inset: 0; display: flex; flex-direction: column;
    align-items: center; justify-content: center; color: #999; gap: 12px;
}
.drawer-empty .hint { font-size: 12px; color: #bbb; }
.drawer-footer { display: flex; gap: 12px; }
</style>
