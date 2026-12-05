<template>
    <div class="app-container">
        <!-- 头部信息栏 -->
        <div class="design-header mb16">
            <div class="header-left">
                <el-button icon="Back" @click="goBack">返回列表</el-button>
                <el-divider direction="vertical" />
                <h3 style="margin:0">智能体详细设计：{{ agentInfo.agentName }}</h3>
                <el-tag type="info" style="margin-left:8px">{{ agentInfo.agentCode }}</el-tag>
                <el-tag v-if="agentInfo.status === 'RUNNING'" type="success" style="margin-left:8px">运行中</el-tag>
                <el-tag v-else type="warning" style="margin-left:8px">{{ statusText(agentInfo.status) }}</el-tag>
            </div>
            <div class="header-right">
                <el-button type="primary" icon="Check" @click="saveAll">保存全部设计</el-button>
                <el-button type="success" plain icon="Upload" @click="handleBuild">构建部署</el-button>
            </div>
        </div>

        <!-- Tab 内容区 -->
        <el-tabs v-model="activeTab" class="design-tabs">

            <!-- ============ Tab 1: 提示词 ============ -->
            <el-tab-pane label="角色设定与提示词" name="prompt">
                <el-form ref="promptRef" :model="promptForm" :rules="promptRules" label-width="110px">
                    <el-row :gutter="20">
                        <el-col :span="12">
                            <el-form-item label="默认模型" prop="configModel">
                                <el-select v-model="promptForm.configModel" placeholder="请选择模型" style="width:100%">
                                    <el-option label="deepseek-chat" value="deepseek-chat" />
                                    <el-option label="deepseek-reasoner" value="deepseek-reasoner" />
                                    <el-option label="gpt-4o" value="gpt-4o" />
                                    <el-option label="qwen-plus" value="qwen-plus" />
                                </el-select>
                            </el-form-item>
                        </el-col>
                        <el-col :span="6">
                            <el-form-item label="温度">
                                <el-input-number v-model="promptForm.configTemperature" :min="0" :max="2" :step="0.1" :precision="2" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="6">
                            <el-form-item label="最大Token">
                                <el-input-number v-model="promptForm.configMaxTokens" :min="256" :max="65536" :step="256" />
                            </el-form-item>
                        </el-col>
                    </el-row>
                    <el-form-item label="角色设定 Persona" prop="promptRole">
                        <el-input v-model="promptForm.promptRole" type="textarea" :rows="3"
                            placeholder="描述这个智能体是谁，具备什么专业能力和性格特征..." />
                    </el-form-item>
                    <el-form-item label="System Prompt" prop="promptSystem">
                        <el-input v-model="promptForm.promptSystem" type="textarea" :rows="8"
                            placeholder="详细描述智能体的工作流程、操作规范、禁止事项等..." />
                    </el-form-item>
                    <el-form-item label="欢迎语">
                        <el-input v-model="promptForm.promptWelcome" placeholder="用户首次对话时智能体说的第一句话" />
                    </el-form-item>
                    <el-form-item label="快捷提问">
                        <div style="width:100%">
                            <div v-for="(item, idx) in quickPrompts" :key="idx" style="display:flex;gap:8px;margin-bottom:6px">
                                <el-input v-model="quickPrompts[idx]" placeholder="用户可一键发送的快捷问题" />
                                <el-button type="danger" icon="Delete" circle @click="quickPrompts.splice(idx,1)" />
                            </div>
                            <el-button type="primary" plain icon="Plus" size="small" @click="quickPrompts.push('')">添加快捷提问</el-button>
                        </div>
                    </el-form-item>
                    <el-form-item>
                        <el-button type="primary" @click="savePrompt">保存提示词</el-button>
                    </el-form-item>
                </el-form>
            </el-tab-pane>

            <!-- ============ Tab 2: Skill 技能 ============ -->
            <el-tab-pane label="Skill 技能" name="skill">
                <div class="section-toolbar">
                    <el-button type="primary" plain icon="Plus" @click="handleAddSkill">新增Skill</el-button>
                </div>
                <el-table ref="skillTableRef" v-loading="skillLoading" :data="skillList" style="width:100%">
                    <el-table-column type="index" label="序号" width="60" align="center" />
                    <el-table-column label="技能名称" prop="skillName" :show-overflow-tooltip="true" />
                    <el-table-column label="标识slug" prop="skillSlug" width="160" />
                    <el-table-column label="来源" prop="skillSource" width="100">
                        <template #default="scope">
                            <el-tag :type="skillSourceTagType(scope.row.skillSource)">{{ scope.row.skillSource }}</el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="类型" prop="skillType" width="90" />
                    <el-table-column label="描述" prop="skillDescription" :show-overflow-tooltip="true" />
                    <el-table-column label="启用" width="80" align="center">
                        <template #default="scope">
                            <el-switch v-model="scope.row.enabled" active-value="1" inactive-value="0"
                                @change="handleSkillToggle(scope.row)" />
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="160" fixed="right">
                        <template #default="scope">
                            <el-button link type="primary" icon="Edit" @click="handleEditSkill(scope.row)">编辑</el-button>
                            <el-button link type="danger" icon="Delete" @click="handleDelSkill(scope.row)">删除</el-button>
                        </template>
                    </el-table-column>
                </el-table>
            </el-tab-pane>

            <!-- ============ Tab 3: MCP 工具 ============ -->
            <el-tab-pane label="MCP 工具" name="mcp">
                <div class="section-toolbar">
                    <el-button type="primary" plain icon="Plus" @click="handleAddMcp">新增MCP</el-button>
                </div>
                <el-table v-loading="mcpLoading" :data="mcpList" style="width:100%">
                    <el-table-column type="index" label="序号" width="60" align="center" />
                    <el-table-column label="MCP名称" prop="mcpName" :show-overflow-tooltip="true" />
                    <el-table-column label="传输类型" prop="mcpType" width="140">
                        <template #default="scope">
                            <el-tag>{{ scope.row.mcpType }}</el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="服务地址/命令" min-width="200" show-overflow-tooltip>
                        <template #default="scope">
                            <span v-if="scope.row.mcpUrl">{{ scope.row.mcpUrl }}</span>
                            <span v-else-if="scope.row.mcpCommand" style="color:#67c23a">{{ scope.row.mcpCommand }}</span>
                            <span v-else style="color:#999">-</span>
                        </template>
                    </el-table-column>
                    <el-table-column label="关联后端API" prop="backendApiPath" :show-overflow-tooltip="true" />
                    <el-table-column label="启用" width="80" align="center">
                        <template #default="scope">
                            <el-switch v-model="scope.row.enabled" active-value="1" inactive-value="0" />
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="160" fixed="right">
                        <template #default="scope">
                            <el-button link type="primary" icon="Edit" @click="handleEditMcp(scope.row)">编辑</el-button>
                            <el-button link type="danger" icon="Delete" @click="handleDelMcp(scope.row)">删除</el-button>
                        </template>
                    </el-table-column>
                </el-table>
            </el-tab-pane>

            <!-- ============ Tab 4: 知识库 ============ -->
            <el-tab-pane label="知识库文件" name="knowledge">
                <div class="section-toolbar">
                    <el-button type="primary" plain icon="Plus" @click="handleAddKnowledge">新增文件</el-button>
                </div>
                <el-table v-loading="knowledgeLoading" :data="knowledgeList" style="width:100%">
                    <el-table-column type="index" label="序号" width="60" align="center" />
                    <el-table-column label="文件名称" prop="knowledgeName" :show-overflow-tooltip="true" />
                    <el-table-column label="类型" prop="knowledgeType" width="110">
                        <template #default="scope">
                            <el-tag>{{ scope.row.knowledgeType }}</el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="分类" prop="knowledgeCategory" width="120" />
                    <el-table-column label="大小" width="100" align="right">
                        <template #default="scope">{{ formatSize(scope.row.knowledgeFileSize) }}</template>
                    </el-table-column>
                    <el-table-column label="向量化状态" width="120" align="center">
                        <template #default="scope">
                            <el-tag :type="embeddingTagType(scope.row.octopEmbeddingStatus)">
                                {{ embeddingText(scope.row.octopEmbeddingStatus) }}
                            </el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="160" fixed="right">
                        <template #default="scope">
                            <el-button link type="primary" icon="Edit" @click="handleEditKnowledge(scope.row)">编辑</el-button>
                            <el-button link type="danger" icon="Delete" @click="handleDelKnowledge(scope.row)">删除</el-button>
                        </template>
                    </el-table-column>
                </el-table>
            </el-tab-pane>

        </el-tabs>

        <!-- ============ Skill 新增/编辑弹窗 ============ -->
        <el-dialog :title="skillTitle" v-model="skillOpen" width="680px" append-to-body>
            <el-form ref="skillRef" :model="skillForm" :rules="skillRules" label-width="100px">
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="技能名称" prop="skillName">
                            <el-input v-model="skillForm.skillName" placeholder="如：订单金额计算" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="标识slug" prop="skillSlug">
                            <el-input v-model="skillForm.skillSlug" placeholder="如 order-calc"
                                :disabled="skillForm.id != null" />
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="来源">
                            <el-select v-model="skillForm.skillSource" style="width:100%">
                                <el-option label="自定义 CUSTOM" value="CUSTOM" />
                                <el-option label="内置 BUILTIN" value="BUILTIN" />
                                <el-option label="市场 HUB" value="HUB" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="类型">
                            <el-select v-model="skillForm.skillType" style="width:100%">
                                <el-option label="单个技能 SKILL" value="SKILL" />
                                <el-option label="技能包 PACKAGE" value="PACKAGE" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="技能说明">
                    <el-input v-model="skillForm.skillDescription" type="textarea" :rows="2" />
                </el-form-item>
                <el-form-item label="SKILL.md 内容">
                    <el-input v-model="skillForm.skillContent" type="textarea" :rows="8"
                        placeholder="# 技能名称&#10;&#10;## 功能&#10;描述这个技能做什么&#10;&#10;## 使用示例&#10;..." />
                </el-form-item>
                <el-form-item label="排序">
                    <el-input-number v-model="skillForm.sortOrder" :min="0" />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="skillOpen = false; skillForm = {}">取 消</el-button>
                <el-button type="primary" @click="submitSkill">确 定</el-button>
            </template>
        </el-dialog>

        <!-- ============ MCP 新增/编辑弹窗 ============ -->
        <el-dialog :title="mcpTitle" v-model="mcpOpen" width="700px" append-to-body>
            <el-form ref="mcpRef" :model="mcpForm" :rules="mcpRules" label-width="120px">
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="MCP名称" prop="mcpName">
                            <el-input v-model="mcpForm.mcpName" placeholder="如：订单管理MCP" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="传输类型" prop="mcpType">
                            <el-select v-model="mcpForm.mcpType" style="width:100%">
                                <el-option label="HTTP" value="HTTP" />
                                <el-option label="STREAMABLE_HTTP" value="STREAMABLE_HTTP" />
                                <el-option label="STDIO" value="STDIO" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="服务地址" v-if="mcpForm.mcpType !== 'STDIO'">
                    <el-input v-model="mcpForm.mcpUrl" placeholder="如 http://localhost:8080/mcp/order" />
                </el-form-item>
                <el-form-item label="启动命令" v-if="mcpForm.mcpType === 'STDIO'">
                    <el-input v-model="mcpForm.mcpCommand" placeholder="如 python mcp_server.py" />
                </el-form-item>
                <el-form-item label="关联后端API路径">
                    <el-input v-model="mcpForm.backendApiPath" placeholder="如 /order/ /customer/" />
                </el-form-item>
                <el-form-item label="允许的HTTP方法">
                    <el-input v-model="mcpForm.backendApiMethods" placeholder="如 GET,POST,PUT,DELETE" />
                </el-form-item>
                <el-form-item label="MCP工具清单(JSON)">
                    <el-input v-model="mcpForm.mcpTools" type="textarea" :rows="5"
                        placeholder='[{"name":"list_orders","description":"查询订单列表",...}]' />
                </el-form-item>
                <el-form-item label="说明">
                    <el-input v-model="mcpForm.mcpDescription" type="textarea" :rows="2" />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="mcpOpen = false; mcpForm = {}">取 消</el-button>
                <el-button type="primary" @click="submitMcp">确 定</el-button>
            </template>
        </el-dialog>

        <!-- ============ 知识库 新增/编辑弹窗 ============ -->
        <el-dialog :title="knowledgeTitle" v-model="knowledgeOpen" width="720px" append-to-body>
            <el-form ref="knowledgeRef" :model="knowledgeForm" :rules="knowledgeRules" label-width="110px">
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="文件名称" prop="knowledgeName">
                            <el-input v-model="knowledgeForm.knowledgeName" placeholder="如：订单业务规则" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="6">
                        <el-form-item label="文件类型">
                            <el-select v-model="knowledgeForm.knowledgeType" style="width:100%">
                                <el-option label="MARKDOWN" value="MARKDOWN" />
                                <el-option label="TEXT" value="TEXT" />
                                <el-option label="JSON" value="JSON" />
                                <el-option label="CSV" value="CSV" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="6">
                        <el-form-item label="分类">
                            <el-select v-model="knowledgeForm.knowledgeCategory" style="width:100%">
                                <el-option label="业务规则" value="业务规则" />
                                <el-option label="操作手册" value="操作手册" />
                                <el-option label="数据字典" value="数据字典" />
                                <el-option label="接口文档" value="接口文档" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="文件内容">
                    <el-input v-model="knowledgeForm.knowledgeContent" type="textarea" :rows="12"
                        placeholder="在此粘贴Markdown/文本/JSON内容，或在阶段4构建时上传文件..." />
                </el-form-item>
                <el-form-item label="排序">
                    <el-input-number v-model="knowledgeForm.sortOrder" :min="0" />
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="knowledgeOpen = false; knowledgeForm = {}">取 消</el-button>
                <el-button type="primary" @click="submitKnowledge">确 定</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="AgentDesign">
import {
    getAgent, getAgentDesign, saveAgentDesign,
    listAgentSkills, addAgentSkill, updateAgentSkill, delAgentSkill,
    listAgentMcps, addAgentMcp, updateAgentMcp, delAgentMcp,
    listAgentKnowledge, addAgentKnowledge, updateAgentKnowledge, delAgentKnowledge
} from "@/api/ai/agent";
import { buildAgent } from "@/api/ai/agent";

const route = useRoute();
const router = useRouter();
const { proxy } = getCurrentInstance();
const agentId = route.params.agentId;

const activeTab = ref("prompt");
const agentInfo = ref({});

// ============ 提示词 ============
const promptForm = ref({});
const quickPrompts = ref([]);
const promptRules = {
    configModel: [{ required: true, message: "请选择默认模型", trigger: "change" }],
    promptRole: [{ required: true, message: "请填写角色设定", trigger: "blur" }]
};

// ============ Skill ============
const skillList = ref([]);
const skillLoading = ref(false);
const skillOpen = ref(false);
const skillTitle = ref("");
const skillForm = ref({});
const skillRules = {
    skillName: [{ required: true, message: "技能名称不能为空", trigger: "blur" }],
    skillSlug: [{ required: true, message: "标识slug不能为空", trigger: "blur" }]
};

// ============ MCP ============
const mcpList = ref([]);
const mcpLoading = ref(false);
const mcpOpen = ref(false);
const mcpTitle = ref("");
const mcpForm = ref({});
const mcpRules = {
    mcpName: [{ required: true, message: "MCP名称不能为空", trigger: "blur" }],
    mcpType: [{ required: true, message: "请选择传输类型", trigger: "change" }]
};

// ============ Knowledge ============
const knowledgeList = ref([]);
const knowledgeLoading = ref(false);
const knowledgeOpen = ref(false);
const knowledgeTitle = ref("");
const knowledgeForm = ref({});
const knowledgeRules = {
    knowledgeName: [{ required: true, message: "文件名称不能为空", trigger: "blur" }],
    knowledgeType: [{ required: true, message: "请选择文件类型", trigger: "change" }]
};

// ============ 公共方法 ============
function statusText(s) {
    const m = { DRAFT: "草稿", DESIGNED: "已设计", BUILT: "已构建", RUNNING: "运行中", STOPPED: "已停止" };
    return m[s] || s;
}
function skillSourceTagType(v) {
    return v === "CUSTOM" ? "" : v === "BUILTIN" ? "success" : "warning";
}
function embeddingTagType(s) {
    const m = { PENDING: "info", PROCESSING: "warning", COMPLETED: "success", FAILED: "danger" };
    return m[s] || "info";
}
function embeddingText(s) {
    const m = { PENDING: "待处理", PROCESSING: "处理中", COMPLETED: "已完成", FAILED: "失败" };
    return m[s] || s || "待处理";
}
function formatSize(bytes) {
    if (!bytes) return "0 B";
    if (bytes < 1024) return bytes + " B";
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + " KB";
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
}

// ============ 数据加载 ============
function loadAll() {
    // 智能体基本信息
    getAgent(agentId).then(r => { agentInfo.value = r.data || {}; });
    // 最新设计
    getAgentDesign(agentId).then(r => {
        const d = r.data || {};
        promptForm.value = {
            id: d.id, agentId: Number(agentId),
            configModel: d.configModel || "deepseek-chat",
            configTemperature: d.configTemperature || 0.70,
            configMaxTokens: d.configMaxTokens || 4096,
            configHitlPolicy: d.configHitlPolicy || "ask",
            promptRole: d.promptRole || "",
            promptSystem: d.promptSystem || "",
            promptWelcome: d.promptWelcome || ""
        };
        // 解析快捷提问
        try { quickPrompts.value = d.promptQuickPrompts ? JSON.parse(d.promptQuickPrompts) : []; }
        catch (e) { quickPrompts.value = []; }
    });
    // 各Tab列表
    loadSkills(); loadMcps(); loadKnowledge();
}

function loadSkills() {
    skillLoading.value = true;
    listAgentSkills(agentId).then(r => { skillList.value = r.data || []; skillLoading.value = false; });
}
function loadMcps() {
    mcpLoading.value = true;
    listAgentMcps(agentId).then(r => { mcpList.value = r.data || []; mcpLoading.value = false; });
}
function loadKnowledge() {
    knowledgeLoading.value = true;
    listAgentKnowledge(agentId).then(r => { knowledgeList.value = r.data || []; knowledgeLoading.value = false; });
}

// ============ 提示词 ============
function savePrompt() {
    proxy.$refs["promptRef"].validate(valid => {
        if (!valid) return;
        const payload = { ...promptForm.value };
        payload.promptQuickPrompts = JSON.stringify(quickPrompts.value.filter(x => x && x.trim()));
        payload.designStatus = "DRAFT";
        saveAgentDesign(payload).then(() => {
            proxy.$modal.msgSuccess("提示词已保存");
            // 刷新 promptForm.id
            getAgentDesign(agentId).then(r => { if (r.data) promptForm.value.id = r.data.id; });
        });
    });
}

// ============ Skill ============
function handleAddSkill() {
    skillTitle.value = "新增Skill";
    skillForm.value = { agentId: Number(agentId), skillSource: "CUSTOM", skillType: "SKILL", enabled: "1", sortOrder: 0 };
    skillOpen.value = true;
}
function handleEditSkill(row) {
    skillTitle.value = "编辑Skill：" + row.skillName;
    skillForm.value = { ...row };
    skillOpen.value = true;
}
function handleDelSkill(row) {
    proxy.$modal.confirm('确认删除Skill "' + row.skillName + '" 吗？').then(() => {
        return delAgentSkill(row.id);
    }).then(() => { proxy.$modal.msgSuccess("删除成功"); loadSkills(); }).catch(() => {});
}
function handleSkillToggle(row) {
    updateAgentSkill({ id: row.id, enabled: row.enabled }).catch(() => { row.enabled = row.enabled === "1" ? "0" : "1"; });
}
function submitSkill() {
    proxy.$refs["skillRef"].validate(valid => {
        if (!valid) return;
        const api = skillForm.value.id != null ? updateAgentSkill : addAgentSkill;
        api(skillForm.value).then(() => {
            proxy.$modal.msgSuccess("保存成功");
            skillOpen.value = false;
            loadSkills();
        });
    });
}

// ============ MCP ============
function handleAddMcp() {
    mcpTitle.value = "新增MCP工具";
    mcpForm.value = { agentId: Number(agentId), mcpType: "STREAMABLE_HTTP", authType: "TOKEN", enabled: "1" };
    mcpOpen.value = true;
}
function handleEditMcp(row) {
    mcpTitle.value = "编辑MCP：" + row.mcpName;
    mcpForm.value = { ...row };
    mcpOpen.value = true;
}
function handleDelMcp(row) {
    proxy.$modal.confirm('确认删除MCP "' + row.mcpName + '" 吗？').then(() => {
        return delAgentMcp(row.id);
    }).then(() => { proxy.$modal.msgSuccess("删除成功"); loadMcps(); }).catch(() => {});
}
function submitMcp() {
    proxy.$refs["mcpRef"].validate(valid => {
        if (!valid) return;
        const api = mcpForm.value.id != null ? updateAgentMcp : addAgentMcp;
        api(mcpForm.value).then(() => {
            proxy.$modal.msgSuccess("保存成功");
            mcpOpen.value = false;
            loadMcps();
        });
    });
}

// ============ Knowledge ============
function handleAddKnowledge() {
    knowledgeTitle.value = "新增知识库文件";
    knowledgeForm.value = { agentId: Number(agentId), knowledgeType: "MARKDOWN", knowledgeCategory: "业务规则", sortOrder: 0 };
    knowledgeOpen.value = true;
}
function handleEditKnowledge(row) {
    knowledgeTitle.value = "编辑文件：" + row.knowledgeName;
    knowledgeForm.value = { ...row };
    knowledgeOpen.value = true;
}
function handleDelKnowledge(row) {
    proxy.$modal.confirm('确认删除知识库文件 "' + row.knowledgeName + '" 吗？').then(() => {
        return delAgentKnowledge(row.id);
    }).then(() => { proxy.$modal.msgSuccess("删除成功"); loadKnowledge(); }).catch(() => {});
}
function submitKnowledge() {
    proxy.$refs["knowledgeRef"].validate(valid => {
        if (!valid) return;
        const api = knowledgeForm.value.id != null ? updateAgentKnowledge : addAgentKnowledge;
        api(knowledgeForm.value).then(() => {
            proxy.$modal.msgSuccess("保存成功");
            knowledgeOpen.value = false;
            loadKnowledge();
        });
    });
}

// ============ 头部操作 ============
function saveAll() {
    savePrompt();
}

function handleBuild() {
    proxy.$modal.confirm('是否立即构建该智能体到智能体AI中台？').then(() => {
        proxy.$modal.loading("正在构建...");
        return buildAgent(agentId);
    }).then(() => {
        proxy.$modal.closeLoading();
        proxy.$modal.msgSuccess("构建已提交（骨架阶段仅创建记录）");
    }).catch(() => { proxy.$modal.closeLoading(); });
}

function goBack() {
    router.push("/agent");
}

onMounted(() => {
    loadAll();
});
</script>

<style scoped>
.app-container { padding: 20px; }
.design-header { display: flex; justify-content: space-between; align-items: center; padding: 12px 16px; background: #f5f7fa; border-radius: 6px; }
.header-left { display: flex; align-items: center; }
.section-toolbar { margin-bottom: 12px; }
.design-tabs { padding: 0 4px; }
.mb16 { margin-bottom: 16px; }
</style>
