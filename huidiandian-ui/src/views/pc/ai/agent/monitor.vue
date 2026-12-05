<template>
    <div class="monitor-container">
        <!-- 顶部概览卡 -->
        <el-row :gutter="16" class="overview-row">
            <el-col :span="6">
                <el-card shadow="hover" class="stat-card">
                    <div class="stat-num running">{{ stats.running }}</div>
                    <div class="stat-label">运行中</div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover" class="stat-card">
                    <div class="stat-num built">{{ stats.built }}</div>
                    <div class="stat-label">已构建</div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover" class="stat-card">
                    <div class="stat-num stopped">{{ stats.stopped }}</div>
                    <div class="stat-label">已停止</div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card shadow="hover" class="stat-card">
                    <div class="stat-num error">{{ stats.error }}</div>
                    <div class="stat-label">异常</div>
                </el-card>
            </el-col>
        </el-row>

        <!-- 工具栏 -->
        <el-card class="toolbar-card">
            <el-button type="primary" :loading="refreshing" @click="refreshAll">
                <el-icon><Refresh /></el-icon> 立即刷新全部状态
            </el-button>
            <el-tag type="info" class="muted">定时任务每 30s 自动轮询智能体AI中台状态</el-tag>
        </el-card>

        <!-- 监测表 -->
        <el-card class="table-card">
            <el-table :data="overviewList" border stripe>
                <el-table-column prop="agentName" label="智能体" width="160" />
                <el-table-column prop="octopAgentSlug" label="智能体AI中台 Slug" width="120" />
                <el-table-column label="健康" width="80">
                    <template #default="{ row }">
                        <el-tag :type="row.healthy === '1' ? 'success' : 'danger'" effect="dark">
                            {{ row.healthy === '1' ? '健康' : '异常' }}
                        </el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="智能体AI中台 状态" width="120">
                    <template #default="{ row }">
                        <el-tag :type="octopTagType(row.octopState)">{{ row.octopState || 'unknown' }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="本地状态" width="100">
                    <template #default="{ row }">
                        <el-tag>{{ row.localState || '-' }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column prop="checkMethod" label="检查方式" width="120" />
                <el-table-column prop="monitorTime" label="监测时间" width="170" />
                <el-table-column prop="lastErrorMsg" label="错误">
                    <template #default="{ row }">
                        <span v-if="row.lastErrorMsg" class="error-text" :title="row.lastErrorMsg">
                            {{ row.lastErrorMsg.length > 40 ? row.lastErrorMsg.substring(0, 40) + '...' : row.lastErrorMsg }}
                        </span>
                        <span v-else class="muted">-</span>
                    </template>
                </el-table-column>
                <el-table-column label="操作" width="200" fixed="right">
                    <template #default="{ row }">
                        <el-button link type="primary" size="small" @click="refreshOne(row)">刷新</el-button>
                        <el-button link size="small" @click="openHistory(row)">历史</el-button>
                    </template>
                </el-table-column>
            </el-table>
        </el-card>

        <!-- 历史抽屉 -->
        <el-drawer v-model="historyVisible" :title="currentName + ' - 运行历史'" :size="720">
            <el-table :data="historyList" border size="small">
                <el-table-column prop="monitorTime" label="时间" width="170" />
                <el-table-column label="健康" width="80">
                    <template #default="{ row }">
                        <el-tag :type="row.healthy === '1' ? 'success' : 'danger'" size="small">
                            {{ row.healthy === '1' ? '✓' : '✗' }}
                        </el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="状态" width="150">
                    <template #default="{ row }">
                        {{ row.octopState || '-' }} → {{ row.localState || '-' }}
                    </template>
                </el-table-column>
                <el-table-column prop="lastErrorMsg" label="错误" show-overflow-tooltip />
            </el-table>
        </el-drawer>
    </div>
</template>

<script setup name="MonitorView">
import { getAgentMonitorOverview, refreshAllAgentMonitor, refreshAgentMonitor, getAgentMonitorHistory } from "@/api/ai/agent";

const overviewList = ref([]);
const stats = reactive({ running: 0, built: 0, stopped: 0, error: 0 });
const refreshing = ref(false);
const historyVisible = ref(false);
const historyList = ref([]);
const currentName = ref("");

function octopTagType(state) {
    if (!state) return "info";
    const s = state.toLowerCase();
    if (s === "running") return "success";
    if (s === "stopped" || s === "idle") return "info";
    if (s === "error" || s === "exception") return "danger";
    return "warning";
}

function calcStats(list) {
    stats.running = list.filter(x => x.localState === "RUNNING").length;
    stats.stopped = list.filter(x => x.localState === "STOPPED").length;
    stats.built = list.filter(x => x.localState === "BUILT").length;
    stats.error = list.filter(x => x.healthy !== "1" && x.localState !== "STOPPED").length;
}

function load() {
    getAgentMonitorOverview().then(res => {
        overviewList.value = res.data || [];
        calcStats(overviewList.value);
    });
}

function refreshAll() {
    refreshing.value = true;
    refreshAllAgentMonitor().then(() => { load(); }).finally(() => refreshing.value = false);
}

function refreshOne(row) {
    refreshAgentMonitor(row.agentId).then(() => { load(); });
}

function openHistory(row) {
    currentName.value = row.agentName;
    getAgentMonitorHistory(row.agentId).then(res => {
        historyList.value = res.data || [];
        historyVisible.value = true;
    });
}

onMounted(load);
// 页面每 60s 自动刷一次（配合后端 30s 定时任务，前端只做展示）
let t;
onMounted(() => { t = setInterval(load, 60_000); });
onUnmounted(() => clearInterval(t));
</script>

<style scoped>
.monitor-container { padding: 16px; }
.overview-row { margin-bottom: 16px; }
.stat-card { text-align: center; }
.stat-num { font-size: 32px; font-weight: 700; line-height: 1.2; }
.stat-num.running { color: #67c23a; }
.stat-num.built { color: #409eff; }
.stat-num.stopped { color: #909399; }
.stat-num.error { color: #f56c6c; }
.stat-label { font-size: 13px; color: #999; margin-top: 4px; }
.toolbar-card { margin-bottom: 16px; }
.muted { color: #999; margin-left: 16px; }
.error-text { color: #f56c6c; cursor: default; }
</style>
