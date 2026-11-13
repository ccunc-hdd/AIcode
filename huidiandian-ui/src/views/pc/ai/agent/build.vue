<template>
    <div class="app-container">
        <!-- 头部信息 -->
        <div class="design-header mb16">
            <div class="header-left">
                <el-button icon="Back" @click="goBack">返回</el-button>
                <el-divider direction="vertical" />
                <h3 style="margin:0">构建部署：{{ agentInfo.agentName }}</h3>
                <el-tag v-if="agentInfo.octopAgentId" type="success" style="margin-left:8px">OCTOP ID: {{ agentInfo.octopAgentId }}</el-tag>
                <el-tag v-else type="info" style="margin-left:8px">未构建</el-tag>
            </div>
            <div class="header-right">
                <el-button type="primary" icon="Upload" :loading="building" :disabled="building" @click="handleBuild">
                    {{ building ? '构建中...' : '一键构建' }}
                </el-button>
                <el-button v-if="agentInfo.octopAgentId" type="warning" icon="Refresh" @click="handleReload">重载</el-button>
                <el-button v-if="agentInfo.octopAgentId" type="danger" icon="VideoPause" @click="handleStop">停止</el-button>
            </div>
        </div>

        <!-- 构建状态 -->
        <el-row :gutter="20" v-if="latestBuild">
            <el-col :span="6">
                <el-card shadow="hover">
                    <div class="stat-label">构建版本</div>
                    <div class="stat-value">v{{ latestBuild.buildVersion }}</div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover">
                    <div class="stat-label">状态</div>
                    <div class="stat-value">
                        <el-tag :type="buildStatusTagType(latestBuild.buildStatus)" size="large">
                            {{ buildStatusText(latestBuild.buildStatus) }}
                        </el-tag>
                    </div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover">
                    <div class="stat-label">耗时</div>
                    <div class="stat-value">{{ formatDuration(latestBuild.buildDurationMs) }}</div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover">
                    <div class="stat-label">OCTOP Agent ID</div>
                    <div class="stat-value mono">{{ latestBuild.octopAgentId || '-' }}</div>
                </el-card>
            </el-col>
        </el-row>

        <!-- 构建步骤进度 -->
        <el-card class="mt16" shadow="never" v-if="latestBuild">
            <div class="section-title">7 步构建流程</div>
            <el-steps :active="activeStep" :process-status="stepProcessStatus" :finish-status="'success'" simple>
                <el-step title="创建Agent" :status="stepState(latestBuild.octopAgentCreated)" />
                <el-step title="同步配置" />
                <el-step title="配置Skill" :status="stepState(latestBuild.octopSkillsConfigured)" />
                <el-step title="注册MCP" :status="stepState(latestBuild.octopMcpConfigured)" />
                <el-step title="上传知识库" :status="stepState(latestBuild.octopKnowledgeUploaded)" />
                <el-step title="启动Agent" :status="latestBuild.buildStatus === 'SUCCESS' ? 'success' : (latestBuild.buildStatus === 'FAILED' ? 'error' : 'wait')" />
            </el-steps>
        </el-card>

        <!-- 构建日志 -->
        <el-card class="mt16" shadow="never">
            <template #header>
                <div class="section-title-row">
                    <span>构建日志</span>
                    <el-button link type="primary" @click="loadAllBuilds">刷新记录</el-button>
                </div>
            </template>
            <div v-if="latestBuild && latestBuild.buildLog" class="build-log">
                <pre>{{ latestBuild.buildLog }}</pre>
            </div>
            <div v-else class="empty-log">暂无构建日志，点击「一键构建」开始</div>
            <div v-if="latestBuild && latestBuild.buildErrorMsg" class="error-log">
                <strong>错误：</strong>{{ latestBuild.buildErrorMsg }}
            </div>
        </el-card>

        <!-- 历史构建 -->
        <el-card class="mt16" shadow="never">
            <template #header><span>历史构建记录</span></template>
            <el-table :data="buildRecords" style="width:100%">
                <el-table-column label="版本" prop="buildVersion" width="80" align="center" />
                <el-table-column label="状态" width="110" align="center">
                    <template #default="scope">
                        <el-tag :type="buildStatusTagType(scope.row.buildStatus)">{{ buildStatusText(scope.row.buildStatus) }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="触发方式" prop="buildTrigger" width="120" />
                <el-table-column label="耗时" width="120" align="center">
                    <template #default="scope">{{ formatDuration(scope.row.buildDurationMs) }}</template>
                </el-table-column>
                <el-table-column label="OCTOP ID" prop="octopAgentId" width="160" />
                <el-table-column label="开始时间" prop="buildStartTime" width="180" />
                <el-table-column label="结束时间" prop="buildEndTime" width="180" />
                <el-table-column label="操作" width="80" fixed="right">
                    <template #default="scope">
                        <el-button link type="primary" @click="showBuildDetail(scope.row)">详情</el-button>
                    </template>
                </el-table-column>
            </el-table>
        </el-card>

        <!-- OCTOP 对话链接 -->
        <el-card class="mt16" shadow="never" v-if="agentInfo.octopAgentId && agentInfo.octopAgentId > 0">
            <template #header><span>OCTOP 对话入口</span></template>
            <div>
                <el-link type="primary" :href="octopAgentUrl" target="_blank">{{ octopAgentUrl }}</el-link>
                <el-tag style="margin-left:8px">独立调用</el-tag>
                <el-button type="primary" size="small" icon="Link" style="margin-left:12px" @click="handleOpenOctop">在新窗口打开</el-button>
            </div>
        </el-card>
    </div>
</template>

<script setup name="AgentBuild">
import { getAgent } from "@/api/ai/agent";
import { buildAgent, stopAgent, reloadAgent, listBuildRecords } from "@/api/ai/agent";

const route = useRoute();
const router = useRouter();
const { proxy } = getCurrentInstance();
const agentId = route.params.agentId;

const agentInfo = ref({});
const latestBuild = ref(null);
const buildRecords = ref([]);
const building = ref(false);

const octopAgentUrl = computed(() => {
    if (agentInfo.value.octopAgentId && agentInfo.value.octopAgentId > 0) {
        return "http://localhost:8088/agents/" + agentInfo.value.octopAgentId;
    }
    return "";
});

function buildStatusTagType(s) {
    const m = { PENDING: "info", BUILDING: "warning", SUCCESS: "success", FAILED: "danger", CANCELLED: "info" };
    return m[s] || "info";
}
function buildStatusText(s) {
    const m = { PENDING: "待构建", BUILDING: "构建中", SUCCESS: "成功", FAILED: "失败", CANCELLED: "已取消" };
    return m[s] || s;
}
function stepState(flag) {
    if (flag === "1") return "success";
    if (flag === "0") return "wait";
    return "wait";
}
function formatDuration(ms) {
    if (!ms) return "-";
    if (ms < 1000) return ms + "ms";
    return (ms / 1000).toFixed(1) + "s";
}

const activeStep = computed(() => {
    if (!latestBuild.value) return 0;
    const b = latestBuild.value;
    if (b.buildStatus === "FAILED") return 6;
    if (b.buildStatus === "SUCCESS") return 6;
    if (b.octopKnowledgeUploaded === "1") return 5;
    if (b.octopMcpConfigured === "1") return 4;
    if (b.octopSkillsConfigured === "1") return 3;
    if (b.octopAgentCreated === "1") return 2;
    return 1;
});
const stepProcessStatus = computed(() => {
    if (!latestBuild.value) return "process";
    return latestBuild.value.buildStatus === "BUILDING" ? "process" : "finish";
});

function loadAll() {
    getAgent(agentId).then(r => { agentInfo.value = r.data || {}; });
    listBuildRecords(agentId).then(r => {
        buildRecords.value = r.data || [];
        latestBuild.value = buildRecords.value.length > 0 ? buildRecords.value[0] : null;
    });
}
function loadAllBuilds() { loadAll(); }

function handleBuild() {
    building.value = true;
    proxy.$modal.loading("执行构建流程...");
    buildAgent(agentId).then(r => {
        proxy.$modal.closeLoading();
        building.value = false;
        latestBuild.value = r.data;
        loadAll();
        if (r.data.buildStatus === "SUCCESS") {
            proxy.$modal.msgSuccess("构建成功！");
        } else {
            proxy.$modal.msgError("构建失败：" + (r.data.buildErrorMsg || "未知错误"));
        }
    }).catch(err => {
        proxy.$modal.closeLoading();
        building.value = false;
        proxy.$modal.msgError("构建异常：" + err.msg);
    });
}

function handleStop() {
    proxy.$modal.confirm("确认停止该智能体？").then(() => {
        return stopAgent(agentId);
    }).then(() => { proxy.$modal.msgSuccess("已停止"); loadAll(); }).catch(() => {});
}

function handleReload() {
    proxy.$modal.confirm("确认重载该智能体？会重新加载配置和技能").then(() => {
        return reloadAgent(agentId);
    }).then(() => { proxy.$modal.msgSuccess("已重载"); loadAll(); }).catch(() => {});
}

function handleOpenOctop() {
    if (octopAgentUrl.value) {
        window.open(octopAgentUrl.value, "_blank");
    }
}

function showBuildDetail(row) {
    latestBuild.value = row;
}

function goBack() { router.push("/agent"); }

onMounted(() => { loadAll(); });
</script>

<style scoped>
.app-container { padding: 20px; }
.design-header { display: flex; justify-content: space-between; align-items: center; padding: 12px 16px; background: #f5f7fa; border-radius: 6px; }
.header-left { display: flex; align-items: center; }
.header-right { display: flex; gap: 8px; }
.mt16 { margin-top: 16px; }
.mb16 { margin-bottom: 16px; }
.stat-label { font-size: 13px; color: #999; margin-bottom: 6px; }
.stat-value { font-size: 22px; font-weight: 600; color: #303133; }
.stat-value.mono { font-family: monospace; font-size: 16px; }
.section-title { font-size: 14px; font-weight: 600; margin-bottom: 12px; }
.section-title-row { display: flex; justify-content: space-between; align-items: center; }
.build-log { background: #1e1e1e; color: #d4d4d4; padding: 16px; border-radius: 6px; max-height: 400px; overflow: auto; }
.build-log pre { margin: 0; white-space: pre-wrap; font-family: Consolas, monospace; font-size: 12.5px; line-height: 1.6; }
.empty-log { text-align: center; color: #999; padding: 40px; }
.error-log { margin-top: 12px; padding: 12px; background: #fef0f0; border-radius: 4px; color: #f56c6c; }
</style>
