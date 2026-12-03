<template>
    <div v-if="isAgentEntryOwner" class="agent-entry-container">
        <!-- 悬浮按钮组：抽屉打开时隐藏 -->
        <transition-group v-show="!drawerOpen" name="agent-float" tag="div" class="agent-float-btns">
            <div
                v-for="item in visibleAgents"
                :key="item.relId || item.agentId"
                class="agent-float-btn"
                :style="buttonInlineStyle(item)"
                :title="item.buttonLabel || item.agentName"
                :aria-label="item.buttonLabel || item.agentName"
                role="button"
                tabindex="0"
                @click="openDrawer(item)"
                @keydown.enter="openDrawer(item)"
                @keydown.space.prevent="openDrawer(item)">
                <div class="float-btn-inner">
                    <el-icon :size="18"><component :is="buttonIcon(item.buttonIcon)" /></el-icon>
                    <span class="float-btn-label">{{ item.buttonLabel || item.agentName }}</span>
                </div>
            </div>
        </transition-group>

        <!-- 抽屉 -->
        <AgentDrawer
            ref="drawerRef"
            @opened="drawerOpen = true"
            @closed="drawerOpen = false" />
    </div>
</template>

<script setup name="AgentEntryButton">
/**
 * 智能体悬浮入口按钮（伴随时调用）
 *
 * PC / 手机布局对已发布动态页统一挂载；renderer 保留用于预览路径。
 * 多个实例同时存在时由模块级注册表保证全站仅一个入口容器。
 */
import AgentDrawer from "@/components/AgentDrawer/index.vue";
import { getAgent, listPageRelForEntry } from "@/api/ai/agent";
import { resolveAgentEntryPageCode, useAgentEntryRegistry } from "@/utils/agentEntry";
import { buildOctopEnterUrl } from "@/utils/octopCompanion";
import {
    getOctopHostContext,
    publishFromRoute,
    scrapeAndPublishPageContext
} from "@/utils/octopHostContext";
import { getToken } from "@/utils/auth";
import useUserStore from "@/store/modules/user";

const props = defineProps({
    /** 当前页面 ID（低代码页面页面） */
    pageId: { type: [Number, String], default: null },
    /** 当前页面编码（低代码页面渲染器可直接传 pageCode，免查 pageId） */
    pageCode: { type: String, default: "" },
    /** 悬浮位置（行配置为空时兜底） */
    position: { type: String, default: "bottom-right" },
    /** 抽屉宽度（行配置为空时兜底） */
    drawerWidth: { type: String, default: "600px" }
});

const route = useRoute();
const drawerRef = ref(null);
const drawerOpen = ref(false);
const agentList = ref([]);
const { isAgentEntryOwner } = useAgentEntryRegistry();
let loadSerial = 0;

// 查询优先级：pageId > pageCode
const resolvedPageId = computed(() => {
    if (props.pageId) return props.pageId;
    return route.meta?.pageId || null;
});

const resolvedPageCode = computed(() => {
    if (props.pageCode) return props.pageCode;
    return resolveAgentEntryPageCode(route);
});

// 有 slug 或后端已下发的对话地址，且启用中才显示
const visibleAgents = computed(() => agentList.value.filter(a => (a.octopAgentSlug || a.embedUrl) && a.enabled !== "0"));

function buttonIcon(iconName) {
    if (!iconName) return "ChatDotRound";
    const iconMap = { robot: "Cpu", chat: "ChatDotRound", assistant: "MagicStick", ai: "MagicStick" };
    return iconMap[iconName.toLowerCase()] || "ChatDotRound";
}

function normalizeButtonPosition(value) {
    const position = String(value || "").trim().toLowerCase().replace(/[\s_]+/g, "-");
    const aliases = { right: "bottom-right", left: "bottom-left", top: "top-right", bottom: "bottom-right" };
    const normalized = aliases[position] || position;
    return ["bottom-right", "bottom-left", "top-right", "top-left"].includes(normalized) ? normalized : "bottom-right";
}

function normalizeDrawerDirection(value) {
    const position = String(value || "").trim().toLowerCase();
    const directions = {
        rtl: "rtl", right: "rtl",
        ltr: "ltr", left: "ltr",
        ttb: "ttb", top: "ttb",
        btt: "btt", bottom: "btt"
    };
    return directions[position] || "rtl";
}

function resolveDrawerWidth(value) {
    const width = value || props.drawerWidth || "600px";
    return /^\d+(\.\d+)?$/.test(String(width)) ? `${width}px` : String(width);
}

function buttonInlineStyle(item) {
    const base = { position: "fixed", zIndex: 2100, cursor: "pointer" };
    const position = normalizeButtonPosition(item.buttonPosition || props.position);
    const index = Math.max(visibleAgents.value.indexOf(item), 0);
    const offset = `calc(120px + ${index * 56}px)`;
    if (position.includes("right")) base.right = "24px";
    else base.left = "24px";
    if (position.includes("bottom")) base.bottom = offset;
    else base.top = offset;
    return base;
}

async function loadAgents() {
    const serial = ++loadSerial;
    const pageId = resolvedPageId.value;
    const pageCode = resolvedPageCode.value;
    if (!isAgentEntryOwner.value || (!pageId && !pageCode)) {
        agentList.value = [];
        return;
    }

    try {
        const res = await listPageRelForEntry(pageId, pageCode);
        const rels = Array.isArray(res.data) ? res.data : [];
        // embedUrl 由后端按平台 octop.base-url 下发；getAgent 仅补充名称与 slug
        const items = await Promise.all(rels.map(async rel => {
            const shortLabel = String(rel.buttonLabel || rel.button_label || "").trim();
            const base = {
                relId: rel.id,
                agentId: rel.agentId,
                buttonLabel: shortLabel,
                agentName: shortLabel,
                octopAgentSlug: "",
                embedUrl: rel.embedUrl || "",
                buttonIcon: rel.buttonIcon,
                enabled: rel.enabled,
                sortOrder: rel.sortOrder,
                drawerWidth: rel.drawerWidth,
                drawerPosition: rel.drawerPosition,
                buttonPosition: rel.buttonPosition
            };
            if (!rel.agentId) return base;
            try {
                const ar = await getAgent(rel.agentId, { headers: { ignoreGlobalError: true } });
                const agent = ar.data || {};
                const fullName = String(agent.agentName || "").trim();
                return {
                    ...base,
                    // 悬浮按钮优先短标签；抽屉标题可用全称
                    buttonLabel: shortLabel || fullName,
                    agentName: shortLabel || fullName,
                    octopAgentSlug: agent.octopAgentSlug || ""
                };
            } catch (e) {
                return base;
            }
        }));
        if (serial === loadSerial && isAgentEntryOwner.value) {
            agentList.value = items.filter(Boolean).sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
        }
    } catch (e) {
        // 智能体接口异常不影响业务页面
        if (serial === loadSerial) agentList.value = [];
    }
}

function resolveCompanionUrl(item) {
    const slug = String(item.octopAgentSlug || "").trim();
    if (!slug) return item.embedUrl || "";
    try {
        const userStore = useUserStore();
        const externalUserId = String(userStore.id || userStore.userId || "").trim();
        return buildOctopEnterUrl({
            agentId: slug,
            externalUserId: externalUserId || "anonymous",
            displayName: userStore.nickName || userStore.name || externalUserId || "用户",
            backUrl: typeof window !== "undefined" ? window.location.href : undefined,
            token: getToken() || undefined
        });
    } catch (e) {
        return item.embedUrl || "";
    }
}

function resolveHostContext() {
    const meta = {
        pageId: resolvedPageId.value,
        pageCode: resolvedPageCode.value || "",
        pageName: route.meta?.title || ""
    };
    // 详情/编辑路由 ?id= 优先
    publishFromRoute(route, meta);
    // 再刮取列表勾选 / 打开中的表单记录
    scrapeAndPublishPageContext(meta);
    return getOctopHostContext();
}

function openDrawer(item) {
    drawerOpen.value = true;
    drawerRef.value?.open({
        relId: item.relId,
        agentId: item.agentId,
        agentName: item.buttonLabel || item.agentName,
        octopAgentSlug: item.octopAgentSlug,
        // 优先 SSO enter（免登 + embed），失败再回退后端直链
        octopAgentUrl: resolveCompanionUrl(item),
        drawerWidth: resolveDrawerWidth(item.drawerWidth),
        drawerDirection: normalizeDrawerDirection(item.drawerPosition),
        hostContext: resolveHostContext()
    });
}

// 路由或唯一渲染权变化时重新加载；pageRel 由 API 层会话缓存去重
watch([resolvedPageId, resolvedPageCode, isAgentEntryOwner], loadAgents);
watch(
    () => [route.fullPath, route.query?.id, route.query?.dataId],
    () => {
        if (!isAgentEntryOwner.value) return;
        resolveHostContext();
        if (drawerOpen.value) {
            drawerRef.value?.pushHostContext?.(getOctopHostContext());
        }
    }
);
function hideWorkbenchDuplicateFabs() {
    // 工作台内嵌 szcb-ai-fab 与伴随入口重复；统一隐藏，避免长专家名按钮叠影
    if (typeof document === "undefined") return;
    if (document.getElementById("szcb-ai-fab-unify-hide")) return;
    const style = document.createElement("style");
    style.id = "szcb-ai-fab-unify-hide";
    style.textContent = ".szcb-ai-fab{display:none!important}";
    (document.head || document.documentElement).appendChild(style);
}

onMounted(() => {
    hideWorkbenchDuplicateFabs();
    loadAgents();
    resolveHostContext();
});

defineExpose({ reload: loadAgents });
</script>

<style scoped>
.agent-float-btns { pointer-events: auto; }
.agent-float-btn {
    width: 48px; height: 48px; border-radius: 24px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: #fff; display: flex; align-items: center; justify-content: center;
    box-shadow: 0 4px 12px rgba(102, 126, 234, 0.5);
    transition: width 0.2s ease, padding 0.2s ease, transform 0.2s ease, box-shadow 0.2s ease;
    overflow: hidden;
}
.agent-float-btn:hover {
    transform: scale(1.05);
    width: auto;
    max-width: 220px;
    padding: 0 14px;
    box-shadow: 0 6px 20px rgba(102, 126, 234, 0.7);
}
.float-btn-inner {
    display: flex; align-items: center; justify-content: center;
    gap: 0; white-space: nowrap; min-width: 0;
}
.agent-float-btn:hover .float-btn-inner { gap: 6px; }
.float-btn-label {
    font-size: 13px; font-weight: 500; line-height: 1;
    max-width: 0; opacity: 0; overflow: hidden;
    transition: max-width 0.2s ease, opacity 0.15s ease;
}
.agent-float-btn:hover .float-btn-label {
    max-width: 160px; opacity: 1;
    text-overflow: ellipsis;
}
.agent-float-enter-active, .agent-float-leave-active { transition: all 0.3s ease; }
.agent-float-enter-from, .agent-float-leave-to { opacity: 0; transform: scale(0.5) translateY(20px); }
</style>
