<template>
    <el-drawer
        v-model="visible"
        :title="agentName"
        :size="drawerWidth"
        :direction="drawerDirection"
        :destroy-on-close="true"
        class="agent-drawer"
        :with-header="true"
        @opened="emit('opened')"
        @closed="emit('closed')">
        <!-- 头部工具栏 -->
        <template #header>
            <div class="drawer-header">
                <span class="drawer-title">{{ agentName }}</span>
            </div>
        </template>

        <!-- iframe 容器 -->
        <div class="drawer-body">
            <div v-if="!iframeUrl" class="drawer-empty">
                <el-icon :size="40"><Warning /></el-icon>
                <p>{{ errorMsg || "该页面关联的智能体尚未构建到 OCTOP" }}</p>
                <p class="hint">{{ errorMsg ? "请检查 OCTOP 服务配置后重试" : "请先在「智能体列表 → 构建部署」完成构建" }}</p>
            </div>
            <iframe
                ref="iframeRef"
                v-show="iframeUrl"
                :src="iframeUrl"
                class="octop-iframe"
                allow="clipboard-read; clipboard-write"
                @load="onIframeLoad" />
        </div>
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
 *     drawerDirection: "rtl",
 *     hostContext: { recordId, ... }  // 可选：当前业务记录
 *   })
 *
 * 数据来源有两条路径：
 *   1. 直接传 octopAgentUrl —— 最快，父组件已经算好 URL（后端 embedUrl）
 *   2. 传 relId —— 组件自动调用 GET /agent/pageRel/embed-url/{relId} 换 URL
 * 组件不自行拼接 OCTOP 服务地址，避免远程浏览器指向 localhost。
 */
import { getPageRelEmbedUrl } from "@/api/ai/agent";
import { buildOctopEnterUrl } from "@/utils/octopCompanion";
import {
    OCTOP_HOST_CONTEXT_EVENT,
    getOctopHostContext,
    postHostContextToIframe
} from "@/utils/octopHostContext";
import { getToken } from "@/utils/auth";
import useUserStore from "@/store/modules/user";

function toSsoEnterUrl(slug, fallbackUrl) {
    const existing = String(fallbackUrl || "");
    // 已是 SSO enter 深链时不要再包一层
    if (existing.includes("/api/sso/enter")) return existing;
    const clean = String(slug || "").trim();
    if (!clean) return existing;
    try {
        const userStore = useUserStore();
        const externalUserId = String(userStore.id || userStore.userId || "").trim();
        return buildOctopEnterUrl({
            agentId: clean,
            externalUserId: externalUserId || "anonymous",
            displayName: userStore.nickName || userStore.name || externalUserId || "用户",
            backUrl: typeof window !== "undefined" ? window.location.href : undefined,
            token: getToken() || undefined
        });
    } catch (e) {
        return fallbackUrl || "";
    }
}

const props = defineProps({});
const emit = defineEmits(["opened", "closed"]);

const visible = ref(false);
const iframeUrl = ref("");
const errorMsg = ref("");
const agentName = ref("");
const drawerWidth = ref("600px");
const drawerDirection = ref("rtl");
const iframeRef = ref(null);
const hostContext = ref(null);
let pushTimer = null;

function open(opts) {
    errorMsg.value = "";
    iframeUrl.value = "";
    agentName.value = opts.agentName || "智能体对话";
    drawerWidth.value = opts.drawerWidth || "600px";
    drawerDirection.value = opts.drawerDirection || "rtl";
    hostContext.value = opts.hostContext || getOctopHostContext();
    visible.value = true;

    // 父组件已给 URL：若带 slug 则改写为 SSO enter，避免直链 /chat 要求登录
    if (opts.octopAgentUrl) {
        iframeUrl.value = toSsoEnterUrl(opts.octopAgentSlug, opts.octopAgentUrl) || opts.octopAgentUrl;
        scheduleContextPush();
        return;
    }

    // 否则用 relId 走后端换 URL，再包一层 SSO
    if (opts.relId) {
        requestEmbedUrl(opts.relId, opts.octopAgentSlug);
    } else if (opts.octopAgentSlug) {
        iframeUrl.value = toSsoEnterUrl(opts.octopAgentSlug, "");
        if (!iframeUrl.value) {
            errorMsg.value = "未获取到智能体对话地址";
        } else {
            scheduleContextPush();
        }
    } else {
        errorMsg.value = "未获取到智能体对话地址";
    }
}

function requestEmbedUrl(relId, slug) {
    getPageRelEmbedUrl(relId).then(res => {
        const raw = res.url || "";
        const enter = toSsoEnterUrl(slug || res.octopAgentSlug, raw);
        if (enter) {
            iframeUrl.value = enter;
            scheduleContextPush();
        } else {
            errorMsg.value = res.msg || "获取智能体对话地址失败";
        }
    }).catch(() => {
        errorMsg.value = "获取智能体对话地址失败，请检查 OCTOP 配置";
    });
}

function pushHostContext(ctx = hostContext.value) {
    hostContext.value = ctx || getOctopHostContext();
    postHostContextToIframe(iframeRef.value, hostContext.value);
}

function scheduleContextPush() {
    if (pushTimer) clearTimeout(pushTimer);
    // iframe 跨域 SSO 跳转后需多次尝试，等 Chat 挂上 listener
    let tries = 0;
    const tick = () => {
        pushHostContext();
        tries += 1;
        if (tries < 8 && visible.value) {
            pushTimer = setTimeout(tick, 700);
        }
    };
    pushTimer = setTimeout(tick, 400);
}

function onIframeLoad() {
    pushHostContext();
    scheduleContextPush();
}

function onHostContextEvent(ev) {
    if (!visible.value) return;
    hostContext.value = ev?.detail || getOctopHostContext();
    pushHostContext(hostContext.value);
}

onMounted(() => {
    window.addEventListener(OCTOP_HOST_CONTEXT_EVENT, onHostContextEvent);
});

onBeforeUnmount(() => {
    window.removeEventListener(OCTOP_HOST_CONTEXT_EVENT, onHostContextEvent);
    if (pushTimer) clearTimeout(pushTimer);
});

defineExpose({ open, pushHostContext });
</script>

<style scoped>
.agent-drawer :deep(.el-drawer__body) { padding: 0; overflow: hidden; }
.drawer-header { display: flex; align-items: baseline; gap: 12px; }
.drawer-title { font-size: 16px; font-weight: 600; }
.drawer-body { width: 100%; height: 100%; position: relative; }
.octop-iframe { width: 100%; height: 100%; border: none; display: block; background: #fff; }
.drawer-empty {
    position: absolute; inset: 0; display: flex; flex-direction: column;
    align-items: center; justify-content: center; color: #999; gap: 12px;
}
.drawer-empty .hint { font-size: 12px; color: #bbb; }
</style>
