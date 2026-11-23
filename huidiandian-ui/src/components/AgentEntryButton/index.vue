<template>
    <div v-if="isAgentEntryOwner" class="agent-entry-container">
        <!-- 悬浮按钮组 -->
        <transition-group name="agent-float" tag="div" class="agent-float-btns">
            <div
                v-for="item in visibleAgents"
                :key="item.relId || item.agentId"
                class="agent-float-btn"
                :style="buttonInlineStyle(item)"
                :title="item.agentName"
                :aria-label="item.agentName"
                role="button"
                tabindex="0"
                @click="openDrawer(item)"
                @keydown.enter="openDrawer(item)"
                @keydown.space.prevent="openDrawer(item)">
                <el-tooltip :content="item.agentName" placement="left" effect="dark">
                    <div class="float-btn-inner">
                        <el-icon :size="18"><component :is="buttonIcon(item.buttonIcon)" /></el-icon>
                        <span class="float-btn-label">{{ item.agentName }}</span>
                    </div>
                </el-tooltip>
            </div>
        </transition-group>

        <!-- 抽屉 -->
        <AgentDrawer ref="drawerRef" />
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
            const base = {
                relId: rel.id,
                agentId: rel.agentId,
                agentName: rel.buttonLabel || "",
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
                return {
                    ...base,
                    agentName: rel.buttonLabel || agent.agentName || "",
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

function openDrawer(item) {
    drawerRef.value?.open({
        relId: item.relId,
        agentId: item.agentId,
        agentName: item.agentName,
        octopAgentSlug: item.octopAgentSlug,
        octopAgentUrl: item.embedUrl,
        drawerWidth: resolveDrawerWidth(item.drawerWidth),
        drawerDirection: normalizeDrawerDirection(item.drawerPosition)
    });
}

// 路由或唯一渲染权变化时重新加载；pageRel 由 API 层会话缓存去重
watch([resolvedPageId, resolvedPageCode, isAgentEntryOwner], loadAgents);
onMounted(loadAgents);

defineExpose({ reload: loadAgents });
</script>

<style scoped>
.agent-float-btns { pointer-events: auto; }
.agent-float-btn {
    width: 48px; height: 48px; border-radius: 24px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: #fff; display: flex; align-items: center; justify-content: center;
    box-shadow: 0 4px 12px rgba(102, 126, 234, 0.5);
    transition: transform 0.2s ease, box-shadow 0.2s ease;
    overflow: hidden;
}
.agent-float-btn:hover {
    transform: scale(1.05);
    width: auto;
    padding: 0 16px;
    box-shadow: 0 6px 20px rgba(102, 126, 234, 0.7);
}
.float-btn-inner { display: flex; align-items: center; gap: 6px; white-space: nowrap; }
.float-btn-label { font-size: 13px; font-weight: 500; max-width: 120px; overflow: hidden; text-overflow: ellipsis; }
.agent-float-enter-active, .agent-float-leave-active { transition: all 0.3s ease; }
.agent-float-enter-from, .agent-float-leave-to { opacity: 0; transform: scale(0.5) translateY(20px); }
</style>
