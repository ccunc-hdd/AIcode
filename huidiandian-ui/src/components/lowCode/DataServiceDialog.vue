<template>
    <el-dialog :title="title" v-model="visible" width="800px" append-to-body @open="onOpen">
        <el-form ref="dataServiceRef" :model="form" :rules="rules" label-width="120px">
            <el-row>
                <el-col :span="12">
                    <el-form-item label="服务名称" prop="name">
                        <el-input v-model="form.name" :readonly="readonly" placeholder="请输入接口服务名称" />
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="服务编码" prop="code">
                        <el-input v-model="form.code" :readonly="readonly" placeholder="建议使用全英文，如 getUserList" />
                    </el-form-item>
                </el-col>
            </el-row>

            <el-row>
                <el-col :span="12">
                    <el-form-item label="服务类型" prop="type">
                        <el-radio-group v-model="form.type" :disabled="readonly">
                            <el-radio value="1">基于模型配置</el-radio>
                            <el-radio value="2">自定义SQL查询</el-radio>
                        </el-radio-group>
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="状态" prop="status">
                        <el-radio-group v-model="form.status" :disabled="readonly">
                            <el-radio value="0">正常</el-radio>
                            <el-radio value="1">停用</el-radio>
                        </el-radio-group>
                    </el-form-item>
                </el-col>
            </el-row>

            <div v-if="form.type === '1'">
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="关联模型" prop="modelId">
                            <el-input v-model="form.modelName" placeholder="请选择低代码模型" readonly>
                                <template #append v-if="!readonly">
                                    <el-button icon="Search" @click="handleOpenModelSelect('modelId')">选择</el-button>
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
            </div>

            <div v-if="form.type === '2'">
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="辅助模型" prop="helperModelId" v-if="!readonly">
                            <el-input v-model="helperModelName" placeholder="请选择低代码模型以快速提取字段" readonly>
                                <template #append>
                                    <el-button icon="Search"
                                        @click="handleOpenModelSelect('helperModelId')">选择</el-button>
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row v-if="columnList && columnList.length > 0 && !readonly">
                    <el-col :span="24">
                        <el-form-item label="点击插入字段">
                            <div style="display: flex; flex-wrap: wrap; gap: 8px;">
                                <el-tag v-for="col in columnList" :key="col.id" type="info" style="cursor: pointer;"
                                    @click="insertColumn(col.columnName)" :title="col.columnComment">
                                    {{ col.columnName }} ({{ col.columnComment }})
                                </el-tag>
                            </div>
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-form-item label="功能需求说明" prop="requirementDesc">
                    <el-input v-model="form.requirementDesc" :readonly="readonly" type="textarea" :rows="3"
                        placeholder="请输入接口的功能需求详细说明" />
                </el-form-item>
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="自定义SQL" prop="customSql">
                            <div class="sql-input-box">
                                <el-button type="warning" @click="openAiSqlDialog">AI编写</el-button>

                                <el-input type="textarea" :rows="6" v-model="form.customSql" :readonly="readonly"
                                    placeholder="请输入SQL查询语句。例如：select * from sys_user where user_id = :userId" />
                            </div>
                        </el-form-item>
                    </el-col>
                </el-row>
            </div>

            <el-row>
                <el-col :span="24">
                    <el-row>
                        <el-col :span="12">
                            <el-form-item label="结果缓存" prop="isCache">
                                <el-switch v-model="form.isCache" :disabled="readonly" active-value="1"
                                    inactive-value="0" active-text="开启" inactive-text="关闭" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="form.isCache === '1'">
                            <el-form-item label="缓存时长(秒)" prop="cacheTime"
                                :rules="[{ required: true, message: '请输入缓存时长', trigger: 'blur' }]">
                                <el-input-number v-model="form.cacheTime" :disabled="readonly" :min="1" :step="10" />
                            </el-form-item>
                        </el-col>
                    </el-row>

                    <el-row>
                        <el-col :span="12">
                            <el-form-item label="接口限流" prop="isLimit">
                                <el-switch v-model="form.isLimit" :disabled="readonly" active-value="1"
                                    inactive-value="0" active-text="开启" inactive-text="关闭" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="form.isLimit === '1'">
                            <el-form-item label="限流配置" prop="limitCount"
                                :rules="[{ required: true, message: '请输入限流次数', trigger: 'blur' }]">
                                <div style="display: flex; align-items: center; gap: 8px;">
                                    <el-input-number v-model="form.limitCount" :disabled="readonly" :min="1"
                                        placeholder="次数" style="width: 100px" />
                                    <span>次 /</span>
                                    <el-input-number v-model="form.limitTime" :disabled="readonly" :min="1"
                                        placeholder="秒数" style="width: 100px" />
                                    <span>秒</span>
                                </div>
                            </el-form-item>
                        </el-col>
                    </el-row>

                    <el-form-item label="备注留言" prop="remark">
                        <el-input v-model="form.remark" :readonly="readonly" type="textarea" placeholder="请输入内容" />
                    </el-form-item>
                </el-col>
            </el-row>
        </el-form>
        <template #footer>
            <div class="dialog-footer">
                <el-button v-if="!readonly" type="primary" @click="submitForm">确 定</el-button>
                <el-button @click="visible = false">取 消</el-button>
            </div>
        </template>

        <!-- 模型选择对话框 -->
        <el-dialog title="选择关联模型" v-model="modelSelectOpen" width="800px" append-to-body>
            <el-form :model="modelQueryParams" @submit.prevent>
                <el-row :gutter="20">
                    <el-col :span="9">
                        <el-form-item label="表名称">
                            <el-input v-model="modelQueryParams.tableName" placeholder="请输入表名称" clearable
                                @keyup.enter="handleModelQuery" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="9">
                        <el-form-item label="表描述">
                            <el-input v-model="modelQueryParams.tableComment" placeholder="请输入表描述" clearable
                                @keyup.enter="handleModelQuery" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="6">
                        <el-button type="primary" icon="Search" @click="handleModelQuery">搜索</el-button>
                        <el-button icon="Refresh" @click="resetModelQuery">重置</el-button>
                    </el-col>
                </el-row>
            </el-form>
            <el-table v-loading="modelLoading" :data="modelList" @row-click="handleModelSelect">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedModelId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模型名称" align="center" prop="moduleName" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" align="center" prop="tableName" :show-overflow-tooltip="true" />
            </el-table>
            <div style="margin-top: 15px; display: flex; justify-content: flex-end;">
                <el-pagination v-show="modelTotal > 0" :total="modelTotal"
                    v-model:current-page="modelQueryParams.pageNum" v-model:page-size="modelQueryParams.pageSize"
                    layout="total, prev, pager, next" @current-change="getModelList" />
            </div>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
                    <el-button @click="modelSelectOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- AI 编写 SQL 对话框 -->
        <el-dialog v-model="aiSqlDialog.open" title="AI编写SQL语句" width="960px" append-to-body class="ai-sql-dialog"
            @open="onAiSqlDialogOpen" @close="onAiSqlDialogClose">
            <div class="ai-sql-panel">
                <div class="ai-sql-toolbar" style="display: flex; justify-content: space-between; align-items: center;">
                    <div class="ai-sql-toolbar-left">
                        <el-button class="btn-gen-prompt" @click="handleGeneratePrompt">生成提示词</el-button>
                        <el-button class="btn-ai-rewrite" :loading="aiSqlDialog.rewriting"
                            @click="handleAiRewriteSql">CLI Agent 编写</el-button>
                        <el-button v-if="agentRecoverTaskId" type="warning" plain
                            @click="openRecoverAgentTask">恢复 Agent 任务</el-button>
                    </div>
                    <div class="ai-sql-toolbar-right" style="display: flex; align-items: center; gap: 12px;">
                        <span style="font-size: 13px; color: #f56c6c; margin-right: 8px;">
                            {{ aiSqlDialog.rewriting && aiSqlDialog.agentStatusText
                                ? aiSqlDialog.agentStatusText
                                : aiSqlDialogStatusText }}
                        </span>
                        <el-button @click="aiSqlDialog.open = false">取消</el-button>
                        <el-button type="danger" @click="applyAiSql">确认应用</el-button>
                    </div>
                </div>

                <div class="ai-sql-card">
                    <div class="ai-sql-meta">
                        <span>数据接口名称：</span>
                        <span class="meta-highlight">{{ form.name || '-' }}</span>
                    </div>

                    <div class="ai-sql-module-row">
                        <span class="meta-label">模块名称：</span>
                        <div class="module-select-wrap">
                            <div class="module-tags-box">
                                <el-tag v-for="item in selectedModulesForDisplay" :key="item.id" closable type="info"
                                    @close="removeSelectedModule(item.id)">
                                    {{ item.moduleName }} ({{ item.tableName }})
                                </el-tag>
                                <span v-if="!selectedModulesForDisplay.length" class="module-placeholder">尚未选择模块</span>
                            </div>
                            <el-button type="primary" plain @click="openModulePicker">选择模块</el-button>
                        </div>
                    </div>
                </div>

                <!-- AI 生成配置参数项 -->
                <div class="ai-sql-card" style="margin-top: 12px; padding: 15px;">
                    <div style="font-weight: bold; font-size: 14px; margin-bottom: 15px; color: #303133;">AI 生成配置参数</div>
                    <el-form label-width="110px" size="default">
                        <el-row :gutter="20">
                            <el-col :span="12">
                                <el-form-item label="功能类型">
                                    <el-radio-group v-model="aiSqlDialog.functionType">
                                        <el-radio value="auto">AI自动识别</el-radio>
                                        <el-radio value="insert">写入</el-radio>
                                        <el-radio value="delete">删除</el-radio>
                                        <el-radio value="update">更新</el-radio>
                                        <el-radio value="select">查询</el-radio>
                                        <el-radio value="other">其他</el-radio>
                                    </el-radio-group>
                                    <div style="font-size: 12px; color: #909399; line-height: 1.4; margin-top: 4px;">
                                        推荐「AI自动识别」：由模型根据功能需求说明判定，更准确
                                    </div>
                                </el-form-item>
                            </el-col>
                            <el-col :span="12" v-if="aiSqlDialog.functionType === 'select' || aiSqlDialog.functionType === 'auto'">
                                <el-form-item label="查询输出">
                                    <el-radio-group v-model="aiSqlDialog.queryOutput">
                                        <el-radio value="pagingWithSearch">有查询功能的分页</el-radio>
                                        <el-radio value="pagingNoSearch">无查询功能的分页</el-radio>
                                        <el-radio value="list">数据列表</el-radio>
                                    </el-radio-group>
                                </el-form-item>
                            </el-col>
                        </el-row>
                        <el-row :gutter="20" v-if="aiSqlDialog.functionType === 'select' || aiSqlDialog.functionType === 'auto'">
                            <el-col :span="12" v-if="aiSqlDialog.queryOutput === 'pagingWithSearch' || aiSqlDialog.queryOutput === 'pagingNoSearch'">
                                <el-form-item label="单页显示条数">
                                    <el-input-number v-model="aiSqlDialog.pageSize" :min="1" placeholder="默认10条" style="width: 150px; margin-right: 10px;" />
                                    <span style="font-size: 12px; color: #909399;">条/页</span>
                                </el-form-item>
                            </el-col>
                            <el-col :span="12" v-if="aiSqlDialog.queryOutput === 'list'">
                                <el-form-item label="列表数据条数">
                                    <el-input-number v-model="aiSqlDialog.listSize" :min="0" placeholder="0表示不限制" style="width: 150px; margin-right: 10px;" />
                                    <span style="font-size: 12px; color: #909399;">条（0表示不限制，查出多少显示多少）</span>
                                </el-form-item>
                            </el-col>
                        </el-row>
                    </el-form>
                </div>

                <div class="ai-sql-prompt-box">
                    <div class="prompt-title">
                        <span>提示词</span>
                        <el-button link type="primary" icon="CopyDocument" @click="handleCopyPrompt">复制</el-button>
                    </div>
                    <el-input v-model="aiSqlDialog.promptText" type="textarea" :rows="12"
                        placeholder="点击“生成提示词”后自动填充，也支持手工调整" />
                </div>
                <div class="ai-sql-content-title">
                    <span>AI 返回的 SQL 语句</span>
                </div>

                <div class="ai-sql-content-box">
                    <el-input ref="aiSqlInputRef" v-model="aiSqlDialog.aiSql" type="textarea" :rows="6"
                        placeholder="CLI Agent 生成的 SQL 将显示在这里..." />
                </div>
                <div>
                    <el-button type="primary" plain @click="openSqlTestPage">测试</el-button>
                    <el-button class="btn-clear-sql" @click="clearAiSql">清空SQL</el-button>
                </div>
            </div>


        </el-dialog>

        <!-- CLI Agent 执行日志弹窗 -->
        <el-dialog v-model="agentRunDialog.open" title="CLI Agent 编写 SQL" width="820px" append-to-body
            :close-on-click-modal="false" class="agent-run-dialog" @close="onAgentRunDialogClose">
            <div class="agent-run-panel">
                <el-alert v-if="agentRunDialog.phase === 'blocked'" type="warning" show-icon :closable="false"
                    style="margin-bottom: 10px;"
                    :title="'任务占用中：' + (agentRunDialog.blockedTaskId || agentRunDialog.taskId)"
                    description="同一服务编码已有 Agent 任务在执行。可恢复监控查看进度，或取消阻塞任务后重新提交。" />
                <el-alert v-else-if="agentRunDialog.phase === 'paused'" type="info" show-icon :closable="false"
                    style="margin-bottom: 10px;"
                    title="已暂停日志订阅"
                    description="后台任务可能仍在执行，点击「恢复监控」可重新连接日志。" />
                <div class="agent-run-meta">
                    <span>服务编码：<strong>{{ form.code || '-' }}</strong></span>
                    <span v-if="agentRunDialog.elapsedText" class="agent-run-elapsed">已用时 {{ agentRunDialog.elapsedText }}</span>
                </div>
                <el-progress :percentage="agentRunDialog.percentage" :status="agentRunDialog.progressStatus || undefined"
                    :stroke-width="10" style="margin-bottom: 12px;" />
                <div class="agent-run-status">{{ agentRunDialog.statusText || '准备中...' }}</div>
                <div class="agent-run-log-title">执行日志</div>
                <div ref="agentLogBoxRef" class="agent-run-log-content">
                    <div v-for="(line, idx) in agentRunDialog.logs" :key="idx" class="agent-log-line">{{ line }}</div>
                    <div v-if="!agentRunDialog.logs.length" class="agent-log-placeholder">等待日志输出...</div>
                </div>
                <div v-if="agentRunDialog.phase === 'success' && agentRunDialog.resultSql" class="agent-run-result">
                    <div class="agent-run-result-title">生成的 SQL（已同步至编辑区，可继续修改）</div>
                    <el-input v-model="agentRunDialog.resultSql" type="textarea" :rows="8"
                        @change="syncAgentResultSqlToEditor" />
                </div>
                <div v-if="agentFollowupEnabled" class="agent-followup-box">
                    <el-input
                        v-model="agentRunDialog.followupInput"
                        size="small"
                        :disabled="agentRunDialog.running"
                        placeholder="说明还要改什么，例如：补充分页参数、修正关联条件、去掉多余 JOIN"
                        @keyup.enter="sendAgentFollowup"
                    >
                        <template #append>
                            <el-button :disabled="!agentFollowupEnabled || agentRunDialog.running" type="primary"
                                @click="sendAgentFollowup">继续修改</el-button>
                        </template>
                    </el-input>
                    <el-button type="success" plain :disabled="!agentRunDialog.resultSql && !aiSqlDialog.aiSql"
                        @click="openAgentSqlTest">测试 SQL</el-button>
                </div>
            </div>
            <template #footer>
                <div class="dialog-footer agent-run-footer">
                    <template v-if="agentRunDialog.phase === 'blocked' || agentRunDialog.phase === 'paused'">
                        <el-button type="warning" @click="handleResumeAgentTask">恢复监控</el-button>
                        <el-button type="danger" plain :loading="agentRunDialog.cancelling"
                            @click="handleAbandonBlockingTask">
                            {{ agentRunDialog.phase === 'blocked' ? '取消阻塞任务' : '取消任务' }}
                        </el-button>
                        <el-button @click="agentRunDialog.open = false">关闭</el-button>
                    </template>
                    <template v-else-if="agentRunDialog.running">
                        <el-button @click="handleDisconnectAgentLogs">暂停（断开日志）</el-button>
                        <el-button type="danger" plain :loading="agentRunDialog.cancelling"
                            @click="handleCancelAgentRun">取消任务</el-button>
                    </template>
                    <template v-else>
                        <el-button type="primary" @click="agentRunDialog.open = false">
                            {{ agentRunDialog.phase === 'success' ? '完成' : '关闭' }}
                        </el-button>
                    </template>
                </div>
            </template>
        </el-dialog>

        <el-dialog v-model="modulePicker.open" title="选择模块（可多选）" width="820px" append-to-body
            @open="onModulePickerOpen">
            <el-row :gutter="12" style="margin-bottom: 12px;">
                <el-col :span="16">
                    <el-input v-model="modulePicker.keyword" clearable placeholder="输入模型名称"
                        @keyup.enter="handleModulePickerQuery" />
                </el-col>
                <el-col :span="8" style="display: flex; justify-content: flex-end;">
                    <el-button type="primary" @click="handleModulePickerQuery">搜索</el-button>
                    <el-button @click="resetModulePickerQuery">重置</el-button>
                </el-col>
            </el-row>

            <el-table ref="moduleTableRef" v-loading="modulePicker.loading" :data="aiSqlDialog.moduleOptions"
                row-key="id" height="360px" @selection-change="onModuleTableSelectionChange">
                <el-table-column type="selection" width="55" />
                <el-table-column label="模型名称" prop="moduleName" />
                <el-table-column label="表名称" prop="tableName" />
            </el-table>
            <div style="margin-top: 12px; display: flex; justify-content: flex-end;">
                <el-pagination v-show="modulePicker.total > 0" :total="modulePicker.total"
                    v-model:current-page="modulePicker.pageNum" v-model:page-size="modulePicker.pageSize"
                    layout="total, sizes, prev, pager, next" @current-change="getModulePickerPage"
                    @size-change="getModulePickerPage" />
            </div>

            <template #footer>
                <div class="dialog-footer">
                    <el-button @click="modulePicker.open = false">取消</el-button>
                    <el-button type="primary" @click="confirmModulePicker">确定</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- SQL 测试对话框 -->
        <el-dialog v-model="sqlTestDialog.open" title="SQL 执行测试" width="700px" append-to-body>
            <el-form label-width="100px">
                <el-form-item label="服务名称">
                    <el-input v-model="form.name" disabled />
                </el-form-item>
                <el-form-item label="服务编码">
                    <el-input v-model="form.code" disabled />
                </el-form-item>
                <el-form-item label="测试说明">
                    <div
                        style="background-color: #f8f9fa; padding: 10px; border-radius: 4px; border-left: 4px solid #409eff; font-size: 13px; line-height: 1.6;width: 100%;">
                        <p style="margin: 0; font-weight: bold;">说明：</p>
                        <ul style="margin: 4px 0; padding-left: 20px;">
                            <li>此测试直接执行当前编辑器中的 SQL (支持未保存前的实时预览)。</li>
                            <li>参数请使用标准 JSON 格式，例如：<code>{"userId": 1}</code>。</li>
                            <li>支持 <code>page</code> (页码) 和 <code>perPage</code> (每页数量) 分页参数。</li>
                        </ul>
                    </div>
                </el-form-item>
                <el-form-item label="请求参数">
                    <el-input v-model="sqlTestDialog.params" type="textarea" :rows="5"
                        placeholder='请输入 JSON 格式参数，例如: {"userId": 1, "page": 1, "perPage": 10}' />
                </el-form-item>
                <el-form-item label="返回结果">
                    <el-input v-model="sqlTestDialog.result" type="textarea" :rows="10" disabled
                        placeholder="点击执行后查看结果..." />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button @click="sqlTestDialog.open = false">关 闭</el-button>
                    <el-button type="primary" :loading="sqlTestDialog.loading" @click="handleExecuteSqlTest">执
                        行</el-button>
                </div>
            </template>
        </el-dialog>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed, getCurrentInstance, nextTick, onMounted, onBeforeUnmount } from 'vue';
import request from '@/utils/request';
import { getDataService, addDataService, updateDataService } from "@/api/lowCode/dataService";
import { listModelTable, listModelColumnWithParam } from "@/api/lowCode/model";
import { copyText } from '@/utils/huidiandian';
import { normalizeAiDataServiceSql } from '@/utils/dataServiceSqlNormalizer';
import {
    submitDataServiceSqlAgent,
    followupDataServiceSqlAgent,
    subscribeDataServiceSqlAgentEvents,
    getDataServiceSqlAgentResult,
    getDataServiceSqlAgentStatus,
    cancelDataServiceSqlAgent
} from '@/api/lowCode/dataServiceAgent';

const TERMINAL_AGENT_STATUS = ['SUCCESS', 'FAILED', 'CANCELLED', 'TIMEOUT'];

const props = defineProps({
    modelValue: Boolean,
    title: {
        type: String,
        default: '数据服务配置'
    },
    data: {
        type: Object,
        default: () => ({})
    },
    readonly: {
        type: Boolean,
        default: false
    },
    nodeId: {
        type: String,
        default: ''
    },
    moduleId: {
        type: String,
        default: ''
    },
    templateId: {
        type: String,
        default: ''
    },
    pageId: {
        type: [String, Number],
        default: ''
    }
});

const emit = defineEmits(['update:modelValue', 'success']);
const { proxy } = getCurrentInstance();

const visible = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
});

const form = ref({
    id: undefined,
    name: undefined,
    code: undefined,
    type: "2",
    modelId: undefined,
    modelName: undefined,
    configJson: undefined,
    customSql: undefined,
    status: "0",
    isCache: "0",
    cacheTime: 60,
    isLimit: "0",
    limitCount: 100,
    limitTime: 60,
    requirementDesc: undefined,
    remark: undefined
});

const rules = {
    name: [{ required: true, message: "接口服务名称不能为空", trigger: "blur" }],
    code: [{ required: true, message: "服务编码不能为空", trigger: "blur" }],
    type: [{ required: true, message: "服务类型不能为空", trigger: "change" }],
    modelId: [{ required: true, message: "关联模型ID不能为空", trigger: "blur" }],
    customSql: [{ required: true, message: "自定义SQL不能为空", trigger: "blur" }]
};

const columnList = ref([]);
const helperModelName = ref(null);
const currentSelectField = ref('modelId');

// 模型选择相关
const modelSelectOpen = ref(false);
const modelLoading = ref(false);
const modelList = ref([]);
const modelTotal = ref(0);
const selectedModelId = ref(null);
const selectedModelName = ref(null);
const modelQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined
});

const aiSqlDialog = reactive({
    open: false,
    moduleOptions: [],
    selectedModuleIds: [],
    promptText: '',
    aiSql: '',
    rewriting: false,
    functionType: 'auto',
    queryOutput: 'list',
    listSize: 10,
    pageSize: 10,
    agentStatusText: ''
});

const agentRunDialog = reactive({
    open: false,
    running: false,
    cancelling: false,
    logs: [],
    statusText: '',
    percentage: 0,
    progressStatus: '',
    phase: 'running',
    resultSql: '',
    taskId: '',
    sessionId: '',
    blockedTaskId: '',
    elapsedText: '',
    followupInput: ''
});

const agentFollowupEnabled = computed(() => (
    !agentRunDialog.running
    && !!agentRunDialog.sessionId
    && (agentRunDialog.phase === 'success' || agentRunDialog.phase === 'failed')
));

const allModuleOptions = ref([]);
function loadAllModules() {
    listModelTable({ page: 1, size: 1000 }).then(res => {
        allModuleOptions.value = res.data?.records || res.rows || [];
    });
}

const aiSqlDialogOpened = ref(false);
const aiSqlInputRef = ref(null);
const agentLogBoxRef = ref(null);

let aiAgentAbortController = null;
let agentElapsedTimer = null;
let agentStatusPollTimer = null;
let agentRunStartedAt = 0;
let agentUserStopped = false;

const agentRecoverTaskId = ref('');

function parseBlockingTaskId(message) {
    const matched = String(message || '').match(/blockingTaskId=([0-9a-f-]{36})/i);
    return matched ? matched[1] : '';
}

function agentRecoverKey() {
    return `ds-sql-agent:${form.value.code || 'unknown'}`;
}

function saveAgentRecoverRecord() {
    if (!agentRunDialog.taskId && !agentRunDialog.sessionId) return;
    sessionStorage.setItem(agentRecoverKey(), JSON.stringify({
        taskId: agentRunDialog.taskId,
        sessionId: agentRunDialog.sessionId
    }));
    agentRecoverTaskId.value = agentRunDialog.taskId || agentRecoverTaskId.value;
}

function openRecoverAgentTask() {
    agentRunDialog.open = true;
    const record = loadAgentRecoverRecord();
    if (record?.sessionId) {
        agentRunDialog.sessionId = record.sessionId;
    }
    if (!agentRunDialog.taskId && (agentRecoverTaskId.value || record?.taskId)) {
        agentRunDialog.taskId = agentRecoverTaskId.value || record.taskId;
    }
    if (agentRunDialog.taskId) {
        handleResumeAgentTask();
        return;
    }
    if (agentRunDialog.sessionId) {
        agentRunDialog.phase = 'success';
        agentRunDialog.progressStatus = 'success';
        agentRunDialog.statusText = '可继续修改或测试 SQL';
        agentRunDialog.resultSql = agentRunDialog.resultSql || aiSqlDialog.aiSql || '';
    }
}

function loadAgentRecoverRecord() {
    const raw = sessionStorage.getItem(agentRecoverKey());
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch (e) {
        return null;
    }
}

function clearAgentRecoverRecord() {
    sessionStorage.removeItem(agentRecoverKey());
    agentRecoverTaskId.value = '';
}

function showBlockedAgentState(blockingTaskId, reason) {
    agentRunDialog.blockedTaskId = blockingTaskId;
    agentRunDialog.taskId = blockingTaskId;
    agentRunDialog.phase = 'blocked';
    agentRunDialog.running = false;
    agentRunDialog.progressStatus = 'warning';
    agentRunDialog.statusText = reason || '当前服务编码已有 Agent 任务在执行';
    aiSqlDialog.rewriting = false;
    appendAgentLog(`[系统] 页面锁冲突 blockingTaskId=${blockingTaskId}`);
    appendAgentLog('[系统] 可点击「恢复监控」查看进度，或「取消阻塞任务」后重新提交');
}

/** 自动滚动到底部 */
function scrollToBottom() {
    nextTick(() => {
        if (aiSqlInputRef.value) {
            const textarea = aiSqlInputRef.value.ref || aiSqlInputRef.value.$el.querySelector('textarea');
            if (textarea) {
                textarea.scrollTop = textarea.scrollHeight;
            }
        }
    });
}

// 监听结果变化，自动滚动
watch(() => aiSqlDialog.aiSql, () => {
    if (aiSqlDialog.rewriting) {
        scrollToBottom();
    }
});

const moduleTableRef = ref(null);
const modulePicker = reactive({
    open: false,
    keyword: '',
    selectedRows: [],
    selectedIds: [],
    pageNum: 1,
    pageSize: 10,
    total: 0,
    loading: false
});
const selectedModuleCache = reactive({});

function saveAiConfig() {
    const selectedModules = aiSqlDialog.selectedModuleIds.map(id => {
        return selectedModuleCache[id] || { id, tableName: `ID:${id}`, moduleName: '' };
    });
    const aiConfig = {
        selectedModules,
        functionType: aiSqlDialog.functionType,
        queryOutput: aiSqlDialog.queryOutput,
        pageSize: aiSqlDialog.pageSize,
        listSize: aiSqlDialog.listSize,
        promptText: aiSqlDialog.promptText,
        aiSql: aiSqlDialog.aiSql
    };
    form.value.configJson = JSON.stringify({ aiConfig });
}

function restoreAiConfig() {
    if (form.value.configJson && form.value.type === '2') {
        try {
            const config = JSON.parse(form.value.configJson);
            if (config && config.aiConfig) {
                const aiConfig = config.aiConfig;
                const modules = aiConfig.selectedModules || [];
                aiSqlDialog.selectedModuleIds = modules.map(m => m.id);
                
                // 回填到所选模块的缓存中，保证前端标签能正常显示名称和表名
                modules.forEach(m => {
                    selectedModuleCache[m.id] = m;
                });
                
                aiSqlDialog.functionType = aiConfig.functionType || 'auto';
                if (!['insert', 'delete', 'update', 'select', 'other', 'auto'].includes(aiSqlDialog.functionType)) {
                    aiSqlDialog.functionType = 'auto';
                }
                aiSqlDialog.queryOutput = aiConfig.queryOutput || 'list';
                aiSqlDialog.pageSize = aiConfig.pageSize !== undefined ? aiConfig.pageSize : 10;
                aiSqlDialog.listSize = aiConfig.listSize !== undefined ? aiConfig.listSize : 10;
                aiSqlDialog.promptText = aiConfig.promptText || '';
                aiSqlDialog.aiSql = aiConfig.aiSql || '';
            }
        } catch (e) {
            console.error("解析 AI 配置 JSON 失败:", e);
        }
    }
}

function appendAgentLog(text) {
    if (!text) return;
    agentRunDialog.logs.push(text);
    if (agentRunDialog.logs.length > 500) {
        agentRunDialog.logs.shift();
    }
    nextTick(() => {
        const box = agentLogBoxRef.value;
        if (box) {
            box.scrollTop = box.scrollHeight;
        }
    });
}

function formatElapsed(seconds) {
    const m = Math.floor(seconds / 60);
    const s = seconds % 60;
    return m > 0 ? `${m}分${String(s).padStart(2, '0')}秒` : `${s}秒`;
}

function startAgentTimers(taskId) {
    stopAgentTimers();
    agentRunStartedAt = Date.now();
    agentElapsedTimer = setInterval(() => {
        const sec = Math.floor((Date.now() - agentRunStartedAt) / 1000);
        agentRunDialog.elapsedText = formatElapsed(sec);
    }, 1000);
    agentStatusPollTimer = setInterval(async () => {
        if (!taskId || !agentRunDialog.running) return;
        try {
            const res = await getDataServiceSqlAgentStatus(taskId);
            const data = res?.data || {};
            const status = String(data.status || '').toUpperCase();
            if (status === 'PENDING' && data.queuePosition) {
                agentRunDialog.statusText = `排队中，约第 ${data.queuePosition} 位...`;
            } else if (status === 'RUNNING' && !agentRunDialog.statusText) {
                agentRunDialog.statusText = 'CLI 执行中...';
            }
        } catch (e) {
            // 轮询失败忽略
        }
    }, 3000);
}

function stopAgentTimers() {
    if (agentElapsedTimer) {
        clearInterval(agentElapsedTimer);
        agentElapsedTimer = null;
    }
    if (agentStatusPollTimer) {
        clearInterval(agentStatusPollTimer);
        agentStatusPollTimer = null;
    }
}

function resetAgentRunDialog() {
    agentRunDialog.running = true;
    agentRunDialog.cancelling = false;
    agentRunDialog.logs = [];
    agentRunDialog.statusText = '正在提交任务...';
    agentRunDialog.percentage = 5;
    agentRunDialog.progressStatus = '';
    agentRunDialog.phase = 'running';
    agentRunDialog.resultSql = '';
    agentRunDialog.taskId = '';
    agentRunDialog.sessionId = '';
    agentRunDialog.blockedTaskId = '';
    agentRunDialog.elapsedText = '0秒';
    agentRunDialog.followupInput = '';
    agentUserStopped = false;
}

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

async function pollAgentFinalStatus(taskId, maxAttempts = 90) {
    for (let i = 0; i < maxAttempts; i++) {
        try {
            const res = await getDataServiceSqlAgentStatus(taskId);
            const data = res?.data || {};
            const status = String(data.status || '').toUpperCase();
            if (TERMINAL_AGENT_STATUS.includes(status)) {
                return { status, errorMessage: data.errorMessage };
            }
            if (status === 'PENDING' && data.queuePosition) {
                agentRunDialog.statusText = `排队中，约第 ${data.queuePosition} 位...`;
            } else if (status === 'RUNNING') {
                agentRunDialog.statusText = 'CLI 执行中，等待 Agent 完成...';
            }
        } catch (e) {
            appendAgentLog(`[警告] 状态查询失败: ${e.message || e}`);
        }
        await sleep(2000);
    }
    return { status: 'UNKNOWN', errorMessage: '等待超时，请到 Agent 监控查看任务状态' };
}

function scrollSqlIntoView() {
    nextTick(() => {
        if (aiSqlInputRef.value) {
            const textarea = aiSqlInputRef.value.ref || aiSqlInputRef.value.$el?.querySelector('textarea');
            if (textarea) {
                textarea.scrollIntoView({ behavior: 'smooth', block: 'center' });
                textarea.focus();
            }
        }
    });
}

async function handleAbandonBlockingTask() {
    const taskId = agentRunDialog.blockedTaskId || agentRunDialog.taskId;
    if (!taskId) {
        proxy.$modal.msgWarning('没有可取消的阻塞任务');
        return;
    }
    agentRunDialog.cancelling = true;
    appendAgentLog('[系统] 正在取消阻塞任务...');
    try {
        await cancelDataServiceSqlAgent(taskId);
        const polled = await pollAgentFinalStatus(taskId, 30);
        if (TERMINAL_AGENT_STATUS.includes(polled.status)) {
            agentRunDialog.blockedTaskId = '';
            agentRunDialog.taskId = '';
            agentRunDialog.phase = 'idle';
            agentRunDialog.progressStatus = 'success';
            agentRunDialog.statusText = '阻塞任务已取消，可重新点击「CLI Agent 编写」';
            appendAgentLog('[系统] 阻塞任务已取消');
            clearAgentRecoverRecord();
            proxy.$modal.msgSuccess('阻塞任务已取消，可重新提交');
        } else {
            appendAgentLog('[警告] 任务仍无法释放，请稍后再试');
            proxy.$modal.msgWarning('任务仍无法释放，请稍后再试');
        }
    } catch (e) {
        appendAgentLog(`[错误] 取消失败: ${e.message || e}`);
        proxy.$modal.msgError(e.message || '取消阻塞任务失败');
    } finally {
        agentRunDialog.cancelling = false;
        aiSqlDialog.rewriting = false;
        stopAgentTimers();
    }
}

function handleDisconnectAgentLogs() {
    if (!agentRunDialog.running) return;
    agentUserStopped = true;
    if (aiAgentAbortController) {
        aiAgentAbortController.abort();
        aiAgentAbortController = null;
    }
    agentRunDialog.running = false;
    agentRunDialog.phase = 'paused';
    agentRunDialog.progressStatus = 'warning';
    agentRunDialog.statusText = '已暂停日志订阅（后台任务仍在执行）';
    aiSqlDialog.rewriting = false;
    stopAgentTimers();
    saveAgentRecoverRecord();
    appendAgentLog('[系统] 已暂停日志订阅，可稍后恢复监控');
}

async function monitorAgentTask(taskId) {
    let finalStatus = '';
    let finalError = '';

    agentRunDialog.taskId = taskId;
    agentRunDialog.running = true;
    agentRunDialog.phase = 'running';
    agentUserStopped = false;
    aiSqlDialog.rewriting = true;
    saveAgentRecoverRecord();
    startAgentTimers(taskId);

    if (aiAgentAbortController) {
        aiAgentAbortController.abort();
    }
    aiAgentAbortController = new AbortController();

    try {
        await subscribeDataServiceSqlAgentEvents(taskId, {
            onLog: (line) => appendAgentLog(line),
            onProgress: (payload) => {
                if (payload?.progressPercent != null) {
                    agentRunDialog.percentage = Math.max(agentRunDialog.percentage, Number(payload.progressPercent) || 0);
                }
                const detail = payload?.detail || payload?.stageName;
                if (detail) {
                    agentRunDialog.statusText = detail;
                    aiSqlDialog.agentStatusText = detail;
                }
            },
            onDone: (payload) => {
                if (payload?.status) {
                    finalStatus = String(payload.status).toUpperCase();
                    finalError = payload.errorMessage || '';
                }
            },
            onError: (err) => {
                appendAgentLog(`[警告] 事件流异常: ${err.message || err}`);
            }
        }, aiAgentAbortController.signal);
    } catch (err) {
        if (err.name === 'AbortError' && agentUserStopped) {
            agentRunDialog.phase = 'paused';
            agentRunDialog.running = false;
            agentRunDialog.progressStatus = 'warning';
            agentRunDialog.statusText = '已暂停日志订阅（后台任务仍在执行）';
            aiSqlDialog.rewriting = false;
            stopAgentTimers();
            return { finalStatus: '', finalError: '', paused: true };
        }
        throw err;
    }

    if (!finalStatus) {
        appendAgentLog('[系统] 未收到终态事件，正在轮询任务状态...');
        const polled = await pollAgentFinalStatus(taskId);
        finalStatus = polled.status;
        finalError = polled.errorMessage || '';
    }

    return { finalStatus, finalError, paused: false };
}

async function finalizeAgentSuccess(taskId) {
    agentRunDialog.statusText = '任务成功，正在读取 SQL 产物...';
    agentRunDialog.percentage = 95;
    const resultRes = await getDataServiceSqlAgentResult(taskId);
    const customSql = resultRes.data?.customSql || resultRes.customSql || '';
    if (!customSql) {
        throw new Error('任务完成但未返回 SQL');
    }
    const normalizedSql = applyAiPropertiesFromSql(customSql);
    aiSqlDialog.aiSql = normalizedSql;
    agentRunDialog.resultSql = normalizedSql;
    agentRunDialog.phase = 'success';
    agentRunDialog.progressStatus = 'success';
    agentRunDialog.percentage = 100;
    agentRunDialog.statusText = agentRunDialog.sessionId
        ? '编写完成，可继续修改或测试 SQL'
        : '编写完成，SQL 已回显至编辑区';
    agentRunDialog.blockedTaskId = '';
    aiSqlDialog.agentStatusText = '编写完成';
    appendAgentLog('[系统] SQL 已写入编辑器');
    // 保留 sessionId，供继续修改；仅清理运行中 task 恢复标记
    if (agentRunDialog.sessionId) {
        sessionStorage.setItem(agentRecoverKey(), JSON.stringify({
            taskId: '',
            sessionId: agentRunDialog.sessionId
        }));
        agentRecoverTaskId.value = '';
    } else {
        clearAgentRecoverRecord();
    }
    scrollSqlIntoView();
    proxy.$modal.msgSuccess('CLI Agent SQL 编写完成');
}

function syncAgentResultSqlToEditor() {
    if (!agentRunDialog.resultSql) return;
    aiSqlDialog.aiSql = agentRunDialog.resultSql;
}

function openAgentSqlTest() {
    syncAgentResultSqlToEditor();
    const sql = agentRunDialog.resultSql || aiSqlDialog.aiSql || form.value.customSql || '';
    if (!sql) {
        proxy.$modal.msgWarning('暂无 SQL 可测试');
        return;
    }
    aiSqlDialog.aiSql = sql;
    openSqlTestPage();
}

async function sendAgentFollowup() {
    const message = String(agentRunDialog.followupInput || '').trim();
    if (!message) {
        proxy.$modal.msgWarning('请先填写修改说明');
        return;
    }
    if (!agentRunDialog.sessionId) {
        proxy.$modal.msgWarning('当前没有可续轮的会话，请重新编写');
        return;
    }
    if (agentRunDialog.running) return;

    const followupMessage = [
        '【继续修改】在上一轮生成的 custom_sql 基础上按用户要求增量修改，禁止无关重写。',
        '【产出】仍写入 dataServiceSql/' + (form.value.code || 'service') + '.sql，保持服务编码不变。',
        '【用户要求】',
        message
    ].join('\n');

    agentRunDialog.followupInput = '';
    agentRunDialog.running = true;
    agentRunDialog.cancelling = false;
    agentRunDialog.progressStatus = '';
    agentRunDialog.phase = 'running';
    agentRunDialog.percentage = 5;
    agentRunDialog.statusText = '追问任务已提交，等待调度...';
    agentRunDialog.resultSql = agentRunDialog.resultSql || aiSqlDialog.aiSql || '';
    agentUserStopped = false;
    aiSqlDialog.rewriting = true;
    aiSqlDialog.agentStatusText = '继续修改中...';
    appendAgentLog(`[用户继续修改] ${message}`);

    let taskId = '';
    try {
        const res = await followupDataServiceSqlAgent({
            sessionId: agentRunDialog.sessionId,
            message: followupMessage
        });
        taskId = res?.data?.taskId || res?.taskId;
        if (!taskId) {
            throw new Error(res?.msg || '未返回 taskId');
        }
        appendAgentLog(`[系统] 追问任务已提交 taskId=${taskId}`);
    } catch (err) {
        agentRunDialog.running = false;
        agentRunDialog.phase = 'failed';
        agentRunDialog.progressStatus = 'exception';
        agentRunDialog.statusText = err.message || '追问任务提交失败';
        aiSqlDialog.rewriting = false;
        appendAgentLog('[错误] ' + (err.message || String(err)));
        proxy.$modal.msgError(err.message || '追问任务提交失败');
        return;
    }

    try {
        const { finalStatus, finalError, paused } = await monitorAgentTask(taskId);
        if (paused) {
            return;
        }
        if (finalStatus !== 'SUCCESS') {
            throw new Error(finalError || `继续修改失败（${finalStatus || 'UNKNOWN'}）`);
        }
        await finalizeAgentSuccess(taskId);
    } catch (err) {
        if (err.name === 'AbortError' && agentUserStopped) {
            return;
        }
        console.error('继续修改失败', err);
        agentRunDialog.phase = 'failed';
        agentRunDialog.progressStatus = 'exception';
        agentRunDialog.statusText = err.message || '继续修改失败';
        appendAgentLog('[错误] ' + (err.message || String(err)));
        proxy.$modal.msgError(err.message || '继续修改失败');
    } finally {
        if (agentRunDialog.phase !== 'paused' && agentRunDialog.phase !== 'blocked') {
            agentRunDialog.running = false;
            aiSqlDialog.rewriting = false;
            stopAgentTimers();
        }
        aiAgentAbortController = null;
    }
}

async function handleResumeAgentTask() {
    const taskId = agentRunDialog.blockedTaskId || agentRunDialog.taskId || loadAgentRecoverRecord()?.taskId;
    if (!taskId) {
        proxy.$modal.msgWarning('没有可恢复的任务');
        return;
    }
    agentRunDialog.open = true;
    agentRunDialog.blockedTaskId = '';
    appendAgentLog(`[系统] 正在恢复监控任务 ${taskId}...`);

    try {
        const { finalStatus, finalError, paused } = await monitorAgentTask(taskId);
        if (paused) {
            return;
        }
        if (finalStatus !== 'SUCCESS') {
            throw new Error(finalError || `CLI Agent 任务失败（${finalStatus || 'UNKNOWN'}）`);
        }
        await finalizeAgentSuccess(taskId);
    } catch (err) {
        if (err.name === 'AbortError') {
            return;
        }
        console.error('恢复监控失败', err);
        agentRunDialog.phase = 'failed';
        agentRunDialog.progressStatus = 'exception';
        agentRunDialog.statusText = err.message || '恢复监控失败';
        appendAgentLog('[错误] ' + (err.message || String(err)));
        proxy.$modal.msgError(err.message || '恢复监控失败');
    } finally {
        if (agentRunDialog.phase !== 'paused' && agentRunDialog.phase !== 'blocked') {
            agentRunDialog.running = false;
            aiSqlDialog.rewriting = false;
            stopAgentTimers();
        }
        aiAgentAbortController = null;
    }
}

async function handleCancelAgentRun() {
    if (!agentRunDialog.taskId) {
        agentRunDialog.open = false;
        return;
    }
    agentRunDialog.cancelling = true;
    appendAgentLog('[系统] 正在取消任务...');
    agentUserStopped = true;
    if (aiAgentAbortController) {
        aiAgentAbortController.abort();
    }
    try {
        await cancelDataServiceSqlAgent(agentRunDialog.taskId);
    } catch (e) {
        appendAgentLog(`[警告] 取消请求失败: ${e.message || e}`);
    }
    agentRunDialog.cancelling = false;
    agentRunDialog.running = false;
    agentRunDialog.progressStatus = 'warning';
    agentRunDialog.statusText = '已请求取消';
    agentRunDialog.phase = 'idle';
    agentRunDialog.blockedTaskId = '';
    aiSqlDialog.rewriting = false;
    clearAgentRecoverRecord();
    stopAgentTimers();
}

function onAgentRunDialogClose() {
    if (agentRunDialog.running) {
        handleCancelAgentRun();
    }
}

onBeforeUnmount(() => {
    stopAgentTimers();
    if (aiAgentAbortController) {
        aiAgentAbortController.abort();
    }
});

function resolveAgentAppKey() {
    return sessionStorage.getItem('App-Id') || sessionStorage.getItem('appKey') || '_MAIN_';
}

const aiSqlDialogStatusText = computed(() => {
    if (!aiSqlDialog.selectedModuleIds.length) return "未选择任何模块"
    return `已选择 ${aiSqlDialog.selectedModuleIds.length} 个模块`
});

const sqlTestDialog = reactive({
    open: false,
    params: '{}',
    result: '',
    loading: false
});

const selectedModulesForDisplay = computed(() => {
    return aiSqlDialog.selectedModuleIds.map(id => {
        return selectedModuleCache[id] || {
            id,
            tableName: `ID:${id}`,
            tableComment: ''
        };
    });
});

function onOpen() {
    if (props.data && (props.data.id || props.data.code)) {
        form.value = { ...props.data };
        // 如果没有完整数据，可以异步加载
        if (form.value.id && !form.value.customSql && form.value.type === '2') {
            loadDetail(form.value.id);
        } else {
            restoreAiConfig();
        }
    } else {
        reset();
        if (props.data) {
            form.value = {
                ...form.value,
                ...props.data
            };
            restoreAiConfig();
        }
    }
}

onMounted(() => {
    if (props.modelValue) {
        onOpen();
    }
});

function openAiSqlDialog() {
    aiSqlDialog.open = true;
}

function onAiSqlDialogOpen() {
    aiSqlDialogOpened.value = true;
    if (!aiSqlDialog.functionType) {
        aiSqlDialog.functionType = 'auto';
    }
    if (!aiSqlDialog.moduleOptions.length) {
        loadAiModuleOptions();
    }
    loadAllModules();
    const recover = loadAgentRecoverRecord();
    if (recover?.sessionId) {
        agentRunDialog.sessionId = recover.sessionId;
    }
    if (recover?.taskId) {
        agentRecoverTaskId.value = recover.taskId;
        if (!agentRunDialog.running) {
            agentRunDialog.taskId = recover.taskId;
            agentRunDialog.phase = 'paused';
            agentRunDialog.statusText = '检测到未完成的任务，可恢复监控';
            agentRunDialog.progressStatus = 'warning';
        }
    } else if (recover?.sessionId) {
        agentRecoverTaskId.value = '';
        if (!agentRunDialog.running && agentRunDialog.phase !== 'success') {
            agentRunDialog.phase = 'success';
            agentRunDialog.progressStatus = 'success';
            agentRunDialog.statusText = '可继续修改或测试 SQL';
            agentRunDialog.resultSql = agentRunDialog.resultSql || aiSqlDialog.aiSql || '';
        }
    } else {
        agentRecoverTaskId.value = '';
    }
}

function onAiSqlDialogClose() {
    if (agentRunDialog.running && agentRunDialog.taskId) {
        handleCancelAgentRun();
    }
    agentRunDialog.open = false;
    aiSqlDialog.rewriting = false;
    aiSqlDialog.agentStatusText = '';
    stopAgentTimers();
}

function loadAiModuleOptions() {
    getModulePickerPage();
}

function openModulePicker() {
    modulePicker.open = true;
}

function onModulePickerOpen() {
    modulePicker.keyword = '';
    modulePicker.pageNum = 1;
    modulePicker.selectedRows = [];
    modulePicker.selectedIds = [...aiSqlDialog.selectedModuleIds];
    getModulePickerPage();
}

function onModuleTableSelectionChange(rows) {
    modulePicker.selectedRows = rows;
    const pageIds = aiSqlDialog.moduleOptions.map(item => item.id);
    const selectedOnPage = rows.map(item => item.id);
    const keepIds = modulePicker.selectedIds.filter(id => !pageIds.includes(id));
    modulePicker.selectedIds = [...keepIds, ...selectedOnPage];

    rows.forEach(row => {
        selectedModuleCache[row.id] = row;
    });

    pageIds.forEach(id => {
        if (!modulePicker.selectedIds.includes(id)) {
            delete selectedModuleCache[id];
        }
    });
}

function confirmModulePicker() {
    aiSqlDialog.selectedModuleIds = [...modulePicker.selectedIds];
    modulePicker.open = false;
}

function removeSelectedModule(moduleId) {
    aiSqlDialog.selectedModuleIds = aiSqlDialog.selectedModuleIds.filter(id => id !== moduleId);
    modulePicker.selectedIds = modulePicker.selectedIds.filter(id => id !== moduleId);
    delete selectedModuleCache[moduleId];
}

function handleModulePickerQuery() {
    modulePicker.pageNum = 1;
    getModulePickerPage();
}

function resetModulePickerQuery() {
    modulePicker.keyword = '';
    modulePicker.pageNum = 1;
    getModulePickerPage();
}

function getModulePickerPage() {
    modulePicker.loading = true;
    listModelTable({
        page: modulePicker.pageNum,
        size: modulePicker.pageSize,
        tableName: modulePicker.keyword || undefined,
        tableComment: modulePicker.keyword || undefined
    }).then(res => {
        aiSqlDialog.moduleOptions = res.data?.records || res.rows || [];
        modulePicker.total = Number(res.data?.total || res.total) || 0;

        aiSqlDialog.moduleOptions.forEach(row => {
            if (modulePicker.selectedIds.includes(row.id)) {
                selectedModuleCache[row.id] = row;
            }
        });

        nextTick(() => {
            if (!moduleTableRef.value) return;
            moduleTableRef.value.clearSelection();
            aiSqlDialog.moduleOptions.forEach(row => {
                if (modulePicker.selectedIds.includes(row.id)) {
                    moduleTableRef.value.toggleRowSelection(row, true);
                }
            });
        });
    }).finally(() => {
        modulePicker.loading = false;
    });
}

function handleGeneratePrompt() {
    const promptId = "302723902197600256";
    request({
        url: '/ai/prompt/detail',
        method: 'get',
        params: {
            id: promptId,
            nodeId: props.nodeId || '',
            moduleId: props.moduleId || '',
            templateId: props.templateId || '',
            columnId: '',
            dataServiceId: form.value.id || '',
            selectedModelIds: aiSqlDialog.selectedModuleIds.join(','),
            dataId: form.value.id || ''
        }
    }).then(res => {
        // res.data 即为替换变量后的提示词内容
        let basePrompt = res.content || res.data || '';

        const matchedTables = aiSqlDialog.selectedModuleIds.map(id => {
            const m = selectedModuleCache[id];
            return m ? m.tableName : '';
        }).filter(Boolean);

        const queryOutputMap = {
            'pagingWithSearch': '有查询功能的分页',
            'pagingNoSearch': '无查询功能的分页',
            'list': '数据列表'
        };
        const displayQueryOutput = queryOutputMap[aiSqlDialog.queryOutput] || '数据列表';
        const useAiDetect = !aiSqlDialog.functionType || aiSqlDialog.functionType === 'auto';

        let configRequirement = `\n\n=======================[ 核心设计参数强约束 ]=======================\n`;
        if (form.value.requirementDesc) {
            configRequirement += `0. 用户功能需求说明（最高优先级）：\n${form.value.requirementDesc}\n\n`;
        }

        if (useAiDetect) {
            configRequirement += `1. 功能类型识别（必须由你根据功能需求说明完成）：\n`;
            configRequirement += `   - 取值只能是 insert / delete / update / select / other 之一。\n`;
            configRequirement += `   - 必须把最终判定写入末尾 ai_properties.functionType。\n`;
            configRequirement += `   - 语义含糊时优先选能完整满足需求的类型；确属组合操作时用 other。\n`;
            configRequirement += `   - 【特殊场景：先查询，没有则写入 / 不存在则创建】：数据服务一次只执行一条 SQL，禁止拆成「先 SELECT 再 INSERT」两段。必须写成单条条件写入，functionType 填 insert。标准模板：\n`;
            configRequirement += `     INSERT INTO 表名 (id, 列1, 列2, ...)\n`;
            configRequirement += `     SELECT :id, 值1, 值2, ...\n`;
            configRequirement += `     FROM DUAL\n`;
            configRequirement += `     WHERE NOT EXISTS (\n`;
            configRequirement += `       SELECT 1 FROM 表名 WHERE 唯一业务条件...\n`;
            configRequirement += `     );\n`;
            configRequirement += `     注意：id 必须用 :id（雪花主键）；NOT EXISTS 内必须是 SELECT 1 FROM；关键字间保留空格/换行。\n`;
            configRequirement += `     若需求还要求「写完后返回该条记录」：本服务只负责条件写入；返回记录需另写一个 select 数据服务（或由前端写入后再查），不要在同一条 SQL 里混写两段语句。\n\n`;
            configRequirement += `2. 按你判定的类型遵守对应规则：\n`;
            configRequirement += `   【insert】编写 INSERT（含上述「不存在则写入」模板）；业务表 id 为雪花 BIGINT 主键（无 AUTO_INCREMENT），必须显式包含 id 列且值为 :id（执行引擎自动注入雪花 ID）；禁止省略 id、禁止依赖自增。\n`;
            configRequirement += `   【delete】编写 DELETE，或按模型定义做软删除 UPDATE。\n`;
            configRequirement += `   【update】编写 UPDATE 修改记录。\n`;
            configRequirement += `   【select】编写 SELECT；若用户配置了查询输出偏好，优先遵循：当前偏好为【${displayQueryOutput}】`;
            if (aiSqlDialog.queryOutput === 'pagingWithSearch' || aiSqlDialog.queryOutput === 'pagingNoSearch') {
                configRequirement += `，分页使用 LIMIT :_offset, :_limit，单页约 ${aiSqlDialog.pageSize} 条`;
            } else if (aiSqlDialog.queryOutput === 'list' && aiSqlDialog.listSize > 0) {
                configRequirement += `，列表最多 ${aiSqlDialog.listSize} 条（可加 LIMIT）`;
            }
            configRequirement += `。\n`;
            configRequirement += `   【other】按需求编写合适的自定义 SQL（仅当无法归入以上类型时使用；「先查后写」优先用 insert + NOT EXISTS，不要滥用 other）。\n\n`;
        } else {
            const funcTypeMap = {
                'insert': '写入 (INSERT)',
                'delete': '删除 (DELETE)',
                'update': '更新 (UPDATE)',
                'select': '查询 (SELECT)',
                'other': '其他 (CUSTOM)'
            };
            const displayFuncType = funcTypeMap[aiSqlDialog.functionType] || '其他 (CUSTOM)';
            configRequirement += `1. 功能类型：用户指定为【${displayFuncType}】，请按此类型编写 SQL；若与功能需求明显冲突，以功能需求为准并在 ai_properties.functionType 回写实际类型。\n`;
            if (aiSqlDialog.functionType === 'insert') {
                configRequirement += `   - 请编写 INSERT；业务表 id 为雪花 BIGINT 主键（无 AUTO_INCREMENT），必须显式包含 id 列且值为 :id。\n`;
                configRequirement += `   - 若需求是「先查询，没有则写入」：写成 INSERT ... SELECT ... FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM ...) 单条 SQL，禁止拆成两段。\n`;
            } else if (aiSqlDialog.functionType === 'delete') {
                configRequirement += `   - 请编写 DELETE，或按模型定义做软删除 UPDATE。\n`;
            } else if (aiSqlDialog.functionType === 'update') {
                configRequirement += `   - 请编写 UPDATE 更新语句。\n`;
            } else if (aiSqlDialog.functionType === 'select') {
                configRequirement += `   - 请编写 SELECT。查询输出偏好：【${displayQueryOutput}】。\n`;
                if (aiSqlDialog.queryOutput === 'pagingWithSearch') {
                    configRequirement += `   - 必须提供可选参数过滤，并使用 LIMIT :_offset, :_limit。\n`;
                } else if (aiSqlDialog.queryOutput === 'pagingNoSearch') {
                    configRequirement += `   - 必须使用 LIMIT :_offset, :_limit。\n`;
                } else if (aiSqlDialog.queryOutput === 'list' && aiSqlDialog.listSize > 0) {
                    configRequirement += `   - 请在 SQL 末尾添加 LIMIT ${aiSqlDialog.listSize}。\n`;
                }
            } else {
                configRequirement += `   - 请根据业务描述编写适合的自定义 SQL。\n`;
            }
            configRequirement += `\n`;
        }

        configRequirement += `3. 通用语法规则（所有类型都必须遵守）：\n`;
        configRequirement += `   - 参数一律使用 :paramName，禁止 ? 或 #{param}。\n`;
        configRequirement += `   - SQL 关键字之间必须保留空格或换行（禁止 NOW()FROM、DUALWHERE 这类粘连）。\n`;
        configRequirement += `   - NOT EXISTS / 存在性判断子查询必须写 SELECT 1 FROM，禁止 SELECT FROM。\n`;
        configRequirement += `   - 【与内置 list 的边界】若需求仅为单表按字段等值/不等于/大于小于/区间过滤，应优先使用平台内置 list：GET /lowCode/data/{table}/list 或 lc-list 的 default-query-params，传参约定为物理列名+后缀（col_ne=<>、col_gt=>、col_gte|col_start=>=、col_lt=<、col_lte|col_end=<=；无后缀为等值或 LIKE），不要为此编写自定义 SELECT 数据服务。自定义 SQL 仅用于多表 JOIN、聚合统计、复杂表达式等内置 list 无法表达的场景。\n\n`;

        const functionTypeForProps = useAiDetect
            ? '在此填入你判定的 insert|delete|update|select|other'
            : aiSqlDialog.functionType;

        configRequirement += `4. 属性输出格式要求（非常重要）：请在 SQL 语句的最底部，务必附带以下 XML 标签包裹的 JSON 属性配置（必须使用 SQL 注释 '-- ' 包裹每一行）：\n`;
        configRequirement += `-- <ai_properties>\n`;
        configRequirement += `-- {\n`;
        configRequirement += `--   "functionType": "${functionTypeForProps}",\n`;
        configRequirement += `--   "associatedTables": ${JSON.stringify(matchedTables)},\n`;
        configRequirement += `--   "queryOutput": "${aiSqlDialog.queryOutput}",\n`;
        configRequirement += `--   "pageSize": ${aiSqlDialog.pageSize},\n`;
        configRequirement += `--   "listSize": ${aiSqlDialog.listSize}\n`;
        configRequirement += `-- }\n`;
        configRequirement += `-- </ai_properties>\n`;
        configRequirement += `===================================================================\n`;

        aiSqlDialog.promptText = basePrompt + configRequirement;
    });
}

function handleCopyPrompt() {
    if (!aiSqlDialog.promptText) {
        proxy.$modal.msgWarning("暂无提示词可复制");
        return;
    }
    copyText(aiSqlDialog.promptText).then(() => {
        proxy.$modal.msgSuccess("复制成功");
    });
}

function buildDataServiceAgentPrompt() {
    const lines = [
        '请对项目执行【数据服务 SQL 编写】任务。',
        `service_code: ${form.value.code || ''}`,
        `service_name: ${form.value.name || ''}`,
        '参考 skill：.agent/skills/data-service-sql-write/SKILL.md',
        '',
        '【执行模式】无人值守一次性执行；只编写 custom_sql，禁止落库、禁止写 Vue。',
        '【G1 已通过】目标库由平台 metadata 注入，禁止再列库等待确认。',
        '【零查库】编写阶段禁止 mysql 探路；仅 G4 干跑失败时可针对失败项补查。',
        '【产出】将完整 SQL（含 ai_properties 注释块）写入 dataServiceSql/' + (form.value.code || '') + '.sql',
        '',
        '【提示词正文】',
        aiSqlDialog.promptText
    ];
    if (aiSqlDialog.selectedModuleIds.length) {
        lines.push('', 'selected_model_ids: ' + aiSqlDialog.selectedModuleIds.join(','));
    }
    return lines.join('\n');
}

function applyAiPropertiesFromSql(sqlText) {
    const propRegex = /<ai_properties>([\s\S]*?)<\/ai_properties>/i;
    const match = sqlText.match(propRegex);
    if (!match || !match[1]) {
        return normalizeAiDataServiceSql(sqlText);
    }
    try {
        const jsonStr = match[1].replace(/^\s*--\s*/gm, '').trim();
        const parsedProps = JSON.parse(jsonStr);
        if (parsedProps) {
            if (parsedProps.functionType) {
                const validTypes = ['insert', 'delete', 'update', 'select', 'other'];
                if (validTypes.includes(parsedProps.functionType)) {
                    aiSqlDialog.functionType = parsedProps.functionType;
                }
            }
            if (parsedProps.queryOutput) {
                aiSqlDialog.queryOutput = parsedProps.queryOutput;
            }
            if (parsedProps.pageSize !== undefined) {
                aiSqlDialog.pageSize = Number(parsedProps.pageSize) || 10;
            }
            if (parsedProps.listSize !== undefined) {
                aiSqlDialog.listSize = Number(parsedProps.listSize) || 0;
            }
            if (Array.isArray(parsedProps.associatedTables)) {
                const newIds = [...aiSqlDialog.selectedModuleIds];
                parsedProps.associatedTables.forEach(tName => {
                    const matched = allModuleOptions.value.find(m => m.tableName === tName || m.moduleName === tName);
                    if (matched && !newIds.includes(matched.id)) {
                        newIds.push(matched.id);
                        selectedModuleCache[matched.id] = matched;
                    }
                });
                if (newIds.length > 0) {
                    aiSqlDialog.selectedModuleIds = newIds;
                }
            }
        }
    } catch (e) {
        console.error('自动解析 AI 属性失败:', e);
    }
    return normalizeAiDataServiceSql(
        sqlText
            .replace(/--\s*<ai_properties>[\s\S]*?<\/ai_properties>/gi, '')
            .replace(/<ai_properties>[\s\S]*?<\/ai_properties>/gi, '')
            .replace(/```sql\n?/gi, '')
            .replace(/```/g, '')
            .trim()
    );
}

async function handleAiRewriteSql() {
    if (!aiSqlDialog.promptText) {
        proxy.$modal.msgWarning('请先生成提示词');
        return;
    }
    if (!form.value.code || !/^[A-Za-z0-9_-]+$/.test(form.value.code)) {
        proxy.$modal.msgWarning('请先填写合法的服务编码（全英文）');
        return;
    }

    resetAgentRunDialog();
    agentRunDialog.open = true;
    aiSqlDialog.agentStatusText = 'CLI Agent 执行中...';
    appendAgentLog('[系统] 正在提交数据服务 SQL 编写任务...');

    const agentPrompt = buildDataServiceAgentPrompt();
    const pageIdNum = Number(props.pageId || form.value.pageId || props.templateId || form.value.id || 1);

    try {
        const submitRes = await submitDataServiceSqlAgent({
            appKey: resolveAgentAppKey(),
            serviceCode: form.value.code,
            serviceId: form.value.id ? Number(form.value.id) : undefined,
            pageId: pageIdNum > 0 ? pageIdNum : undefined,
            prompt: agentPrompt,
            selectedModelIds: [...aiSqlDialog.selectedModuleIds]
        });
        const taskId = submitRes.data?.taskId || submitRes.taskId;
        const sessionId = submitRes.data?.sessionId || submitRes.sessionId || '';
        if (!taskId) {
            throw new Error('未获取到任务 ID');
        }
        agentRunDialog.sessionId = sessionId;
        appendAgentLog(`[系统] 任务已提交 taskId=${taskId}`
            + (sessionId ? ` sessionId=${sessionId}` : ''));

        const { finalStatus, finalError, paused } = await monitorAgentTask(taskId);
        if (paused) {
            return;
        }
        if (finalStatus !== 'SUCCESS') {
            throw new Error(finalError || `CLI Agent 任务失败（${finalStatus || 'UNKNOWN'}）`);
        }
        await finalizeAgentSuccess(taskId);
    } catch (err) {
        const blockingTaskId = parseBlockingTaskId(err.message || String(err));
        if (blockingTaskId) {
            showBlockedAgentState(blockingTaskId, err.message);
            return;
        }
        if (err.name === 'AbortError' && agentUserStopped) {
            return;
        }
        console.error('CLI Agent SQL 编写失败', err);
        agentRunDialog.phase = 'failed';
        agentRunDialog.progressStatus = 'exception';
        agentRunDialog.statusText = err.message || 'CLI Agent SQL 编写失败';
        aiSqlDialog.agentStatusText = agentRunDialog.statusText;
        appendAgentLog('[错误] ' + (err.message || String(err)));
        proxy.$modal.msgError(err.message || 'CLI Agent SQL 编写失败，请稍后重试');
    } finally {
        if (agentRunDialog.phase !== 'paused' && agentRunDialog.phase !== 'blocked') {
            agentRunDialog.running = false;
            aiSqlDialog.rewriting = false;
            stopAgentTimers();
        }
        aiAgentAbortController = null;
    }
}

function clearAiSql() {
    aiSqlDialog.aiSql = '';
}

function openSqlTestPage() {
    const sql = aiSqlDialog.aiSql || form.value.customSql || '';
    if (!sql) {
        proxy.$modal.msgWarning("暂无 SQL 可测试");
        return;
    }
    sqlTestDialog.open = true;
    sqlTestDialog.loading = false;
    sqlTestDialog.result = '';
    if (!sqlTestDialog.params || sqlTestDialog.params === '') {
        sqlTestDialog.params = '{}';
    }
}

async function handleExecuteSqlTest() {
    let paramMap = {};
    try {
        if (sqlTestDialog.params && sqlTestDialog.params.trim() !== '') {
            paramMap = JSON.parse(sqlTestDialog.params);
        }
    } catch (e) {
        proxy.$modal.msgError("参数 JSON 格式错误，请检查");
        return;
    }

    sqlTestDialog.loading = true;
    sqlTestDialog.result = '正在执行中...';
    try {
        const res = await request({
            url: '/lowcode/dataService/test',
            method: 'post',
            data: {
                ...form.value,
                customSql: aiSqlDialog.aiSql || form.value.customSql,
                testParams: paramMap
            }
        });
        sqlTestDialog.result = JSON.stringify(res, null, 2);
    } catch (e) {
        sqlTestDialog.result = "执行出错：\n" + (e.message || e);
    } finally {
        sqlTestDialog.loading = false;
    }
}

function applyAiSql() {
    if (!aiSqlDialog.aiSql) {
        proxy.$modal.msgWarning("请先生成 SQL");
        return;
    }
    form.value.customSql = aiSqlDialog.aiSql;
    
    // 保存 AI 相关的配置参数到主表单 configJson 字段
    saveAiConfig();
    
    aiSqlDialog.open = false;
    proxy.$modal.msgSuccess("已应用 AI SQL，原 SQL 已替换");
}

function loadDetail(id) {
    getDataService(id).then(res => {
        form.value = res.data;
        restoreAiConfig();
    });
}

function reset() {
    form.value = {
        id: undefined,
        name: undefined,
        code: undefined,
        type: "2",
        modelId: undefined,
        modelName: undefined,
        configJson: undefined,
        customSql: undefined,
        status: "0",
        isCache: "0",
        cacheTime: 60,
        isLimit: "0",
        limitCount: 100,
        limitTime: 60,
        requirementDesc: undefined,
        remark: undefined
    };
    columnList.value = [];
    helperModelName.value = null;
    
    // 重置 AI 配置与标记
    aiSqlDialogOpened.value = false;
    aiSqlDialog.selectedModuleIds = [];
    aiSqlDialog.promptText = '';
    aiSqlDialog.aiSql = '';
    aiSqlDialog.functionType = 'auto';
    aiSqlDialog.queryOutput = 'list';
    aiSqlDialog.pageSize = 10;
    aiSqlDialog.listSize = 10;
    
    if (proxy.$refs.dataServiceRef) {
        proxy.$refs.dataServiceRef.resetFields();
    }
}

/** 打开模型选择 */
function handleOpenModelSelect(field) {
    currentSelectField.value = field;
    selectedModelId.value = field === 'modelId' ? form.value.modelId : null;
    modelSelectOpen.value = true;
    getModelList();
}

/** 获取模型列表 */
function getModelList() {
    modelLoading.value = true;
    listModelTable(modelQueryParams).then(res => {
        modelList.value = res.data.records || res.rows;
        modelTotal.value = Number(res.data.total || res.total) || 0;
        modelLoading.value = false;
    });
}

function handleModelQuery() {
    modelQueryParams.pageNum = 1;
    getModelList();
}

function resetModelQuery() {
    modelQueryParams.tableName = undefined;
    modelQueryParams.tableComment = undefined;
    handleModelQuery();
}

function handleModelSelect(row) {
    selectedModelId.value = row.id;
    selectedModelName.value = row.tableName; // 注意这里是 tableName
}

function confirmModelSelect() {
    if (!selectedModelId.value) {
        proxy.$modal.msgWarning("请选择一个模型");
        return;
    }
    if (currentSelectField.value === 'modelId') {
        form.value.modelId = selectedModelId.value;
        form.value.modelName = selectedModelName.value;
    } else if (currentSelectField.value === 'helperModelId') {
        helperModelName.value = selectedModelName.value;
        loadColumns(selectedModelId.value);
    }
    modelSelectOpen.value = false;
}

function loadColumns(modelId) {
    columnList.value = [];
    listModelColumnWithParam({ tableId: modelId }).then(res => {
        columnList.value = res.data?.records || res.rows;
    });
}

function insertColumn(columnName) {
    if (!form.value.customSql) {
        form.value.customSql = columnName;
    } else {
        form.value.customSql += " " + columnName;
    }
}

function submitForm() {
    proxy.$refs.dataServiceRef.validate(valid => {
        if (valid) {
            // 如果曾打开编辑过 AI 弹窗，提交前同步最新的配置
            if (aiSqlDialogOpened.value) {
                saveAiConfig();
            }
            const action = form.value.id ? updateDataService : addDataService;
            action(form.value).then(res => {
                proxy.$modal.msgSuccess(form.value.id ? "修改成功" : "新增成功");
                visible.value = false;
                emit('success', form.value);
            });
        }
    });
}
</script>

<style scoped>
.sql-input-box {
    width: 100%;
}

.sql-action-row {
    display: flex;
    justify-content: flex-end;
    margin-top: 8px;
}

.ai-sql-panel {
    background: #f7f8fb;
    border: 1px solid #ebeef5;
    border-radius: 8px;
    padding: 14px;
}

.ai-sql-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
}

.ai-sql-toolbar-left {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
}

.ai-sql-toolbar-right {
    color: #f56c6c;
    font-size: 13px;
}

.ai-sql-card {
    background: #fff;
    border: 1px solid #ebeef5;
    border-radius: 8px;
    padding: 12px;
    margin-bottom: 10px;
}

.ai-sql-meta {
    margin-bottom: 10px;
    color: #606266;
}

.meta-highlight {
    color: #409eff;
    font-weight: 500;
}

.ai-sql-module-row {
    display: flex;
    align-items: center;
    gap: 10px;
}

.meta-label {
    color: #606266;
    white-space: nowrap;
}

.module-select {
    width: 100%;
}

.module-select-wrap {
    width: 100%;
    display: flex;
    align-items: flex-start;
    gap: 10px;
}

.module-tags-box {
    flex: 1;
    min-height: 34px;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    padding: 4px 8px;
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    background: #fff;
}

.module-placeholder {
    color: #909399;
    line-height: 24px;
    font-size: 13px;
}

.ai-sql-content-title {
    background: #f9f0d7;
    border: 1px solid #f3e2b7;
    border-radius: 6px 6px 0 0;
    color: #8a6d3b;
    padding: 8px 12px;
    font-size: 13px;
}

.ai-sql-content-box {
    background: #fff;
    border: 1px solid #f3e2b7;
    border-top: none;
    border-radius: 0 0 6px 6px;
    padding: 8px;
    margin-bottom: 10px;
}

.ai-sql-prompt-box {
    background: #fff;
    border: 1px solid #ebeef5;
    border-radius: 6px;
    padding: 10px;
}

.agent-run-panel {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.agent-run-meta {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 13px;
    color: #606266;
}

.agent-run-elapsed {
    color: #909399;
}

.agent-run-status {
    font-size: 13px;
    color: #e6a23c;
    min-height: 20px;
}

.agent-run-log-title {
    font-size: 13px;
    font-weight: 600;
    color: #303133;
    margin-top: 4px;
}

.agent-run-log-content {
    height: 320px;
    overflow-y: auto;
    padding: 10px 12px;
    border: 1px solid #e4e7ed;
    border-radius: 6px;
    background: #1e1e1e;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    line-height: 1.55;
    color: #d4d4d4;
}

.agent-log-placeholder {
    color: #888;
}

.agent-log-line {
    white-space: pre-wrap;
    word-break: break-all;
    margin-bottom: 2px;
}

.agent-run-result {
    margin-top: 8px;
}

.agent-run-result-title {
    font-size: 13px;
    font-weight: 600;
    color: #67c23a;
    margin-bottom: 6px;
}

.agent-followup-box {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 10px;
}

.agent-followup-box .el-input {
    flex: 1;
    min-width: 0;
}

.prompt-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
    color: #606266;
    margin-bottom: 8px;
    font-size: 13px;
}

.ai-sql-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
}

:deep(.btn-gen-prompt.el-button) {
    background: #6cc04a;
    border-color: #6cc04a;
    color: #fff;
}

:deep(.btn-ai-rewrite.el-button) {
    background: #f5c37d;
    border-color: #f5c37d;
    color: #fff;
}

:deep(.btn-clear-sql.el-button) {
    background: #f56c6c;
    border-color: #f56c6c;
    color: #fff;
}
</style>
