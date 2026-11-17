<template>
    <div class="agent-entry-container">
        <!-- 悬浮按钮组 -->
        <transition-group name="agent-float" tag="div" class="agent-float-btns">
            <div
                v-for="item in visibleAgents"
                :key="item.agentId"
                class="agent-float-btn"
                :style="buttonInlineStyle(item)"
                @click="openDrawer(item)"
                :title="'打开 ' + item.agentName + ' 对话'">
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
 * 使用方式：
 *   // 全局引入（App.vue 或 Layout 中）
 *   <AgentEntryButton />
 *
 *   // 低代码页面手动指定 pageId（推荐）
 *   <AgentEntryButton :page-id="currentPageId" />
 *
 * 数据来源：
 *   1. prop pageId  → 调 GET /agent/byPage/{pageId}
 *   2. route.meta.pageId → 同上
 *   3. 都没有 → 不渲染（安全兜底）
 */
import AgentDrawer from "@/components/AgentDrawer/index.vue";
import { listPageRelByPage, listPageRelByPageCode } from "@/api/ai/agent";
import { getAgent } from "@/api/ai/agent";

const props = defineProps({
    /** 当前页面 ID（低代码页面页面） */
    pageId: { type: [Number, String], default: null },
    /** 当前页面编码（低代码页面渲染器可直接传 pageCode，免查 pageId） */
    pageCode: { type: String, default: "" },
    /** 悬浮位置 */
    position: { type: String, default: "bottom-right" },
    /** 抽屉宽度 */
    drawerWidth: { type: String, default: "600px" }
});

const drawerRef = ref(null);
const agentList = ref([]); // [{relId, agentId, agentName, octopAgentSlug, octopAgentUrl, buttonLabel, buttonIcon}]

// 从 prop 或 meta 取 pageId
const resolvedPageId = computed(() => {
    if (props.pageId) return props.pageId;
    const route = useRoute();
    if (route.meta && route.meta.pageId) return route.meta.pageId;
    return null;
});

// 页面编码：优先用 prop；否则从路由最后一段取（/dynamic/{table}/{pageCode}）
const resolvedPageCode = computed(() => {
    if (props.pageCode) return props.pageCode;
    const route = useRoute();
    if (route.meta && route.meta.pageCode) return route.meta.pageCode;
    const parts = (route.path || "").split("/").filter(Boolean);
    return parts.length ? parts[parts.length - 1] : "";
});

// 过滤：有 slug 或后端已下发的对话地址 + 启用中才显示
const visibleAgents = computed(() => agentList.value.filter(a => (a.octopAgentSlug || a.octopAgentUrl) && a.enabled !== "0"));

function buttonIcon(iconName) {
    if (!iconName) return "ChatDotRound";
    const iconMap = { robot: "Cpu", chat: "ChatDotRound", assistant: "MagicStick", ai: "MagicStick" };
    return iconMap[iconName.toLowerCase()] || "ChatDotRound";
}

function buttonInlineStyle(item) {
    const base = { position: "fixed", zIndex: 2100, cursor: "pointer" };
    const pos = props.position;
    if (pos.includes("right")) base.right = "24px";
    else base.left = "24px";
    if (pos.includes("bottom")) base.bottom = "calc(120px + " + (visibleAgents.value.indexOf(item) || 0) * "56px)";
    else base.top = "120px";
    return base;
}

function loadAgents() {
    const pageId = resolvedPageId.value;
    const pageCode = resolvedPageCode.value;
    if (!pageId && !pageCode) { agentList.value = []; return; }

    const request = pageId ? listPageRelByPage(pageId) : listPageRelByPageCode(pageCode);
    request.then(res => {
        const rels = res.data || [];
        // embedUrl 由后端按平台 octop.base-url 下发；getAgent 仅用于补充 slug 展示信息
        const promises = rels.map(rel => {
            const base = {
                relId: rel.id,
                agentId: rel.agentId,
                agentName: rel.buttonLabel || "",
                octopAgentSlug: "",
                octopAgentUrl: rel.embedUrl || "",
                buttonLabel: rel.buttonLabel,
                buttonIcon: rel.buttonIcon,
                enabled: rel.enabled,
                sortOrder: rel.sortOrder
            };
            if (!rel.agentId) return Promise.resolve(base);
            return getAgent(rel.agentId).then(ar => {
                const agent = ar.data || {};
                return {
                    ...base,
                    agentName: rel.buttonLabel || agent.agentName || "",
                    octopAgentSlug: agent.octopAgentSlug || ""
                };
            }).catch(() => base);
        });
        Promise.all(promises).then(items => {
            agentList.value = items.filter(x => x).sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
        });
    });
}

function openDrawer(item) {
    drawerRef.value?.open({
        relId: item.relId,
        agentId: item.agentId,
        agentName: item.agentName,
        octopAgentSlug: item.octopAgentSlug,
        octopAgentUrl: item.octopAgentUrl,
        drawerWidth: props.drawerWidth,
        drawerDirection: "rtl"
    });
}

// 路由变化时重新加载
watch([resolvedPageId, resolvedPageCode], ([newId, newCode], [oldId, oldCode]) => {
    if (newId !== oldId || newCode !== oldCode) loadAgents();
});

onMounted(() => loadAgents());

// 暴露给父组件：强制刷新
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
