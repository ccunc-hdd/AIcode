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
                <span v-if="agentSlug" class="drawer-sub">智能体AI中台 Agent: {{ agentSlug }}</span>
            </div>
        </template>

        <!-- iframe 容器 -->
        <div class="drawer-body">
            <div v-if="loading" class="drawer-loading">
                <el-icon class="is-loading" :size="32"><Loading /></el-icon>
                <p>加载智能体AI中台对话页面中...</p>
            </div>
            <div v-else-if="!iframeUrl" class="drawer-empty">
                <el-icon :size="40"><Warning /></el-icon>
                <p>{{ errorMsg || "该页面关联的智能体尚未构建到智能体AI中台" }}</p>
                <p class="hint">{{ errorMsg ? "请检查智能体AI中台服务配置后重试" : "请先在「智能体列表 → 构建部署」完成构建" }}</p>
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
                <el-button link type="primary" :disabled="!iframeUrl" @click="openInNewWindow">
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
 *   1. 直接传 octopAgentUrl —— 最快，父组件已经算好 URL（后端 embedUrl）
 *   2. 传 relId —— 组件自动调用 GET /agent/pageRel/embed-url/{relId} 换 URL
 * 组件不自行拼接 OCTOP 服务地址，避免远程浏览器指向 localhost。
 */
import { getPageRelEmbedUrl } from "@/api/ai/agent";

const props = defineProps({});
const emit = defineEmits(["opened", "closed"]);

const visible = ref(false);
const loading = ref(false);
const iframeUrl = ref("");
const errorMsg = ref("");
const agentName = ref("");
const agentSlug = ref("");
const drawerWidth = ref("600px");
const drawerDirection = ref("rtl");
const iframeRef = ref(null);

function open(opts) {
    loading.value = true;
    errorMsg.value = "";
    iframeUrl.value = "";
    agentName.value = opts.agentName || "智能体对话";
    agentSlug.value = opts.octopAgentSlug || "";
    drawerWidth.value = opts.drawerWidth || "600px";
    drawerDirection.value = opts.drawerDirection || "rtl";
    visible.value = true;

    // 优先用父组件直接给的 URL（后端按平台配置生成）
    if (opts.octopAgentUrl) {
        iframeUrl.value = opts.octopAgentUrl;
        return;
    }

    // 否则用 relId 走后端换 URL
    if (opts.relId) {
        requestEmbedUrl(opts.relId);
    } else {
        loading.value = false;
        errorMsg.value = "未获取到智能体对话地址";
    }
}

function requestEmbedUrl(relId) {
    getPageRelEmbedUrl(relId).then(res => {
        if (res.url) {
            iframeUrl.value = res.url;
        } else {
            loading.value = false;
            errorMsg.value = res.msg || "获取智能体对话地址失败";
        }
    }).catch(() => {
        loading.value = false;
        errorMsg.value = "获取智能体对话地址失败，请检查智能体AI中台配置";
    });
}

function openInNewWindow() {
    if (iframeUrl.value) {
        window.open(iframeUrl.value, "_blank");
    }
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
