<template>
  <div class="workbench-container">
    <!-- 顶部导航栏 -->
    <div class="workbench-header">
      <div class="header-left">
        <el-icon class="back-icon" @click="handleBack">
          <ArrowLeft />
        </el-icon>
        <span class="workbench-title">页面模板设计工作台</span>
        <el-tag v-if="currentVersion" class="version-tag" style="margin-left: 12px; background: rgba(255,255,255,0.15); border: 1px solid rgba(255,255,255,0.25); color: white;">
          当前版本: {{ currentVersion }}
        </el-tag>
      </div>
      <div class="header-actions">
        <el-button type="primary" bg class="action-btn" icon="DocumentChecked" @click="handleSave">保存</el-button>
        <el-button type="primary" bg class="action-btn" icon="View" @click="handlePreview(form)">预览</el-button>
        <el-dropdown trigger="click">
          <el-button type="primary" bg class="action-btn" icon="Position">
            发布任务 <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item icon="MagicStick" @click="handlePublishTest(form)">编译测试版</el-dropdown-item>
              <el-dropdown-item icon="Position" @click="handlePublish(form)">正式编译发布</el-dropdown-item>
              <el-dropdown-item icon="Document" @click="handleVersionHistory(form)">历史版本</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button type="primary" bg class="action-btn" :icon="form.terminalType === 'pc' ? 'Cellphone' : 'Monitor'"
          @click="handleTerminalSwitch">
          {{ form.terminalType === 'pc' ? '移动端' : '电脑端' }}
        </el-button>
      </div>
    </div>

    <div class="workbench-body">
      <!-- 左侧基础配置 -->
      <div class="workbench-aside">
        <div class="aside-header">
          <el-icon>
            <Setting />
          </el-icon>
          <span>基础信息配置</span>
        </div>
        <div class="aside-content">
          <el-form :model="form" label-position="top" class="config-form">
            <el-form-item label="文件名">
              <el-input v-model="form.pageName" placeholder="页面显示名称" />
            </el-form-item>
            <el-form-item label="模板名称">
              <el-input v-model="form.pageCode" readonly class="readonly-input" />
            </el-form-item>
            <el-form-item label="模板类型">
              <el-tree-select v-model="form.pageCategory" :data="categoryOptions"
                :props="{ children: 'children' }" value-key="id" placeholder="请选择类型" check-strictly
                clearable style="width: 100%" />
            </el-form-item>
            <el-form-item label="适配终端">
              <el-select v-model="form.terminalType" disabled style="width: 100%">
                <el-option label="电脑端" value="pc" />
                <el-option label="移动端" value="mobile" />
              </el-select>
            </el-form-item>
            <el-form-item label="功能类型">
              <el-tree-select v-model="form.pageFunctionType" :data="pageFuncOptions"
                :props="{ children: 'children' }" value-key="id" placeholder="请选择功能" check-strictly
                clearable style="width: 100%" />
            </el-form-item>
            <el-form-item label="当前版本">
              <el-input :model-value="currentVersion || '未发布'" readonly class="readonly-input">
                <template #prefix>
                  <el-icon><Document /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右侧主内容区 -->
      <div class="workbench-main">
        <div class="main-tabs">
          <div v-for="(tab, index) in steps" :key="index" class="tab-item" :class="{ active: currentStep === index }"
            @click="currentStep = index">
            {{ index + 1 }}、{{ tab }}
          </div>
          <div class="tab-extra">
            <el-icon class="full-screen">
              <FullScreen />
            </el-icon>
          </div>
        </div>

        <div class="main-actions">
          <el-button v-if="currentStep === 1" type="warning" plain icon="MagicStick" @click="handleOptimizeRequirement">
            优化需求
          </el-button>
          <el-button v-if="currentStep === 1 && form.terminalType === 'pc'" type="primary" plain icon="Reading" @click="handleRequirementUnderstanding">
            需求理解拆分
          </el-button>
          <el-tooltip v-if="currentStep === 2" effect="dark" placement="top">
            <template #content>
              <div>根据需求分析和系统设计，调用智能体和 AI 大模型对当前页面进行前端开发。</div>
            </template>
            <el-button type="primary" plain icon="EditPen" @click="handleWriteCode">
              前端开发
            </el-button>
          </el-tooltip>
          <!-- CLI Agent（服务器 Claude Code：submit + SSE 日志） -->
          <CliAgentTask
            v-if="currentStep === 2"
            :page="form"
            :ensure-vue-source="ensureVueSourceLoaded"
            @success="handleSkillSuccess"
          />
          <!-- AI 静态转动态（本机 OpenClaw） -->
          <OpenClawSkillStaticToDynamic v-if="currentStep === 2" :page="form" @success="handleSkillSuccess" />
          <!-- 自动演示 -->
          <el-button v-if="currentStep === 5" type="warning" :plain="demoMode !== 'requirement'"
            icon="MagicStick" @click="handleDemoExpandRequirement">
            需求扩展
          </el-button>
          <el-button v-if="currentStep === 5" type="primary" :plain="demoMode !== 'code'"
            icon="EditPen" @click="handleDemoWriteCode">
            代码开发
          </el-button>
          <el-button v-if="currentStep === 5 && demoMode === 'code'" type="success" plain icon="MagicStick"
            @click="handleDemoPublishTest">
            编译测试版
          </el-button>
          <el-button v-if="currentStep === 5 && demoMode === 'code'" type="primary" plain icon="View"
            @click="handleDemoPreview">
            预览
          </el-button>
        </div>

        <div class="main-editor">
          <!-- 步骤 0: 需求概要 -->
          <div v-if="currentStep === 0" class="step-content">
            <el-input v-model="form.remark" type="textarea" :rows="18" placeholder="请输入需求概要内容..."
              class="content-textarea" />
          </div>

          <!-- 步骤 1: 需求分析 / 需求理解拆分 -->
          <div v-if="currentStep === 1" class="step-content">
            <div class="requirement-view-switch">
              <el-radio-group v-model="requirementViewMode" size="small">
                <el-radio-button value="analysis">需求分析</el-radio-button>
                <el-radio-button value="understanding">需求理解拆分</el-radio-button>
              </el-radio-group>
            </div>
            <el-input
              v-if="requirementViewMode === 'analysis'"
              v-model="form.pageDescription"
              type="textarea"
              :rows="18"
              placeholder="请输入需求分析结果..."
              class="content-textarea"
            />
            <el-input
              v-else
              v-model="form.requirementUnderstanding"
              type="textarea"
              :rows="18"
              placeholder="点击「需求理解拆分」生成，或在此手工编辑。按区块整理：显示内容、关联表、页面链接、业务规则。保存后平台会自动在文末追加「字段白名单快照」（请勿手改）。"
              class="content-textarea"
            />
          </div>

          <!-- 步骤 2: 代码编写 -->
          <div v-if="currentStep === 2" class="step-content code-editor-step">
            <div id="editor-wrapper" class="editor-wrapper">
              <div id="normal-editor" class="monaco-editor-wrap">
                <MonacoEditor
                  v-model="editorVueSource"
                  language="html"
                  theme="vs"
                  height="100%"
                />
              </div>
            </div>
          </div>

          <!-- 步骤 3: 组件开发 -->
          <div v-if="currentStep === 3" class="step-content">
            <div class="service-list-container">
              <div class="section-title">
                <div class="title-left">
                  <el-icon>
                    <Connection />
                  </el-icon>
                  <span>数据接口</span>
                </div>
                <div class="title-right" style="display: flex; gap: 10px;">
                  <el-button type="primary" icon="Plus" @click="handleAddService">新增数据服务</el-button>
                  <el-button type="success" plain icon="EditPen" @click="handleOpenSmartWriteService">智能编写数据服务</el-button>
                  <!-- <el-input v-model="serviceQueryParams.code" placeholder="搜索服务编码" clearable prefix-icon="Search"
                    style="width: 240px" @clear="handleServiceQuery" @keyup.enter="handleServiceQuery">
                    <template #append>
                      <el-button icon="Search" @click="handleServiceQuery" />
                    </template>
                  </el-input> -->
                </div>
              </div>

              <el-table v-loading="serviceLoading" :data="associatedServices" border stripe style="width: 100%">
                <el-table-column label="服务名称" prop="name" show-overflow-tooltip />
                <el-table-column label="服务编码" prop="code" width="180" />
                <el-table-column label="状态" width="100" align="center">
                  <template #default="scope">
                    <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                      {{ scope.row.status === '0' ? '正常' : '停用' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="缓存" width="80" align="center">
                  <template #default="scope">
                    <el-icon :color="scope.row.isCache === '1' ? '#67C23A' : '#909399'">
                      <CircleCheckFilled v-if="scope.row.isCache === '1'" />
                      <CircleCloseFilled v-else />
                    </el-icon>
                  </template>
                </el-table-column>
                <el-table-column label="限流" width="80" align="center">
                  <template #default="scope">
                    <el-icon :color="scope.row.isLimit === '1' ? '#E6A23C' : '#909399'">
                      <WarningFilled v-if="scope.row.isLimit === '1'" />
                      <CircleCloseFilled v-else />
                    </el-icon>
                  </template>
                </el-table-column>
                <el-table-column label="创建时间" prop="createTime" width="160">
                  <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="260" align="center" class-name="small-padding fixed-width">
                  <template #default="scope">
                    <el-button link type="primary" icon="VideoPlay" @click="handleTestService(scope.row)">测试</el-button>
                    <el-button link type="primary" icon="DocumentCopy" @click="handleCopyServiceUsage(scope.row)">复制调用</el-button>
                    <el-button link type="primary" icon="Edit" @click="handleEditService(scope.row)">修改</el-button>
                    <el-button link type="danger" icon="Delete" @click="handleDeleteService(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>

              <pagination v-show="serviceTotal > 0" :total="serviceTotal" v-model:page="serviceQueryParams.pageNum"
                v-model:limit="serviceQueryParams.pageSize" @pagination="getAssociatedServices"
                class="service-pagination" />

              <div v-if="!associatedServices.length && !serviceLoading" class="empty-service">
                <el-empty description="暂无关联的自定义SQL数据接口" :image-size="100" />
              </div>
            </div>
          </div>

          <!-- 步骤 4: 前后端开发 -->
          <div v-if="currentStep === 4" class="step-content">
            <div class="placeholder-box" style="flex-direction: column; gap: 20px;">
              <el-icon :size="60" color="#e6e9f0">
                <MagicStick />
              </el-icon>
              <div style="text-align: center; max-width: 650px;">
                <p style="margin-bottom: 15px; color: #606266;">点击下方按钮获取“前后端开发”提示词，将提示词复制到AI开发工具中实现前后端开发</p>
                <el-alert
                  title="导出说明"
                  type="info"
                  :description="exportDescription"
                  show-icon
                  :closable="false"
                  style="margin-bottom: 25px; text-align: left; line-height: 1.6;"
                />
                <div style="display: flex; justify-content: center; gap: 15px;">
                  <el-button type="primary" size="large" icon="MagicStick" @click="handleGetPrompt">获取提示词</el-button>
                  <el-button type="success" size="large" icon="Download" @click="handleExportVue">导出Vue页面</el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 步骤 5: 自动演示 -->
          <div v-if="currentStep === 5" class="step-content" :class="{ 'code-editor-step': demoMode === 'code' }">
            <el-input v-if="demoMode === 'requirement'" v-model="demoRequirementText" type="textarea" :rows="18"
              placeholder="请输入自动演示需求扩展内容（为空时默认展示需求分析内容）..." class="content-textarea" />
            <div v-else id="demo-editor-wrapper" class="editor-wrapper">
              <div class="monaco-editor-wrap">
                <MonacoEditor
                  v-model="editorDemoVueSource"
                  language="html"
                  theme="vs"
                  height="100%"
                />
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 通用 AI 推荐对话框 -->
    <AiRecommendDialog v-model="aiDialog.open" :title="aiDialog.title" :prompt-params="aiDialog.promptParams"
      :show-result="aiDialog.showResult" :alert-config="aiDialog.alertConfig" @confirm="aiDialog.onConfirm" />

    <!-- 发布对话框 -->
    <el-dialog title="发布新版本" v-model="publishOpen" width="500px" append-to-body>
      <el-form ref="publishRef" :model="publishForm" :rules="publishRules" label-width="120px">
        <el-form-item label="目标页面" prop="pageCode">
          <el-input v-model="publishForm.pageCode" disabled />
        </el-form-item>
        <el-form-item label="发布版本号" prop="versionNum">
          <el-input v-model="publishForm.versionNum" placeholder="如: v1.0.0" />
        </el-form-item>
        <el-form-item label="绑定路由路径" prop="routePath">
          <el-input v-model="publishForm.routePath" placeholder="系统自动生成" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitPublish" :loading="publishing">发 布</el-button>
          <el-button @click="publishOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 历史版本对话框 -->
    <el-dialog title="历史版本管理" v-model="versionOpen" width="800px" append-to-body>
      <el-table v-loading="versionLoading" :data="versionList">
        <el-table-column label="版本号" align="center" prop="versionNum" />
        <el-table-column label="产物路径" align="center" prop="modulePath" show-overflow-tooltip />
        <el-table-column label="发布时间" align="center" prop="createTime" width="180">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-button link type="warning" icon="RefreshLeft" @click="handleRollback(scope.row)">回退到此版本</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="versionTotal > 0" :total="versionTotal" v-model:page="versionQueryParams.pageNum"
        v-model:limit="versionQueryParams.pageSize" @pagination="getVersionList" />
    </el-dialog>

    <!-- Agent 运行进度对话框（智能编写数据服务） -->
    <el-dialog :title="agentDialogTitle" v-model="agentDialogOpen" width="650px" append-to-body :close-on-click-modal="false" :close-on-press-escape="false" :show-close="!agentRunning">
      <div class="agent-progress-container" style="padding: 10px;">
        <el-progress :percentage="agentPercentage" :status="agentProgressStatus" :stroke-width="18" striped striped-flow />
        <div class="agent-status-text" style="margin-top: 15px; font-weight: bold; color: #303133; font-size: 15px;">
          {{ agentStatusText }}
        </div>
        <div class="agent-logs-box" style="margin-top: 15px; background-color: #1e1e1e; color: #f5f7fa; padding: 15px; border-radius: 6px; height: 300px; overflow-y: auto; font-family: 'Consolas', 'Courier New', monospace; font-size: 12px; line-height: 1.6; border: 1px solid #333;">
          <div v-for="(log, idx) in agentLogs" :key="idx" style="margin-bottom: 4px;" :style="{ color: log.type === 'error' ? '#f56c6c' : (log.type === 'warning' ? '#e6a23c' : (log.type === 'success' ? '#67c23a' : '#abb2bf')) }">
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button :disabled="agentRunning" type="primary" @click="agentDialogOpen = false">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 数据服务编辑/详情对话框（v-if 推迟异步组件加载） -->
    <DataServiceDialog v-if="dataServiceOpen" v-model="dataServiceOpen" :title="dataServiceTitle" :data="serviceData" :readonly="isView"
      :nodeId="form.pageCategory" :moduleId="form.modelId" :templateId="form.id" :pageId="form.id" @success="getAssociatedServices" />

    <SmartWriteDataServiceDialog v-if="smartWriteOpen" v-model="smartWriteOpen" :nodeId="form.pageCategory" :moduleId="form.modelId"
      :templateId="form.id" :pageId="form.id" @progress="handleSmartWriteProgress" @success="handleSmartWriteSuccess" />

    <ApiTestDialog v-if="testOpen" v-model="testOpen" :data="testData" />

    <!-- 提示词查看对话框 -->
    <el-dialog v-model="promptDialog.open" :title="promptDialog.title" width="800px" append-to-body>
      <div style="background-color: #f8f9fc; padding: 20px; border-radius: 8px;">
        <el-input v-model="promptDialog.content" type="textarea" :rows="20" readonly placeholder="正在获取提示词内容..."
          class="prompt-textarea" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" icon="CopyDocument" @click="handleCopy(promptDialog.content)">复 制</el-button>
          <el-button @click="promptDialog.open = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

  </div>
</template>

<script setup name="Write">
import { ref, onMounted, getCurrentInstance, watch, reactive, computed, nextTick, defineAsyncComponent } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  ArrowLeft, Setting, View, FolderChecked, Cellphone, Monitor,
  DocumentChecked, FullScreen, Position, Document,
  ArrowDown, MagicStick, EditPen, Connection, CircleCheckFilled,
  CircleCloseFilled, WarningFilled, CopyDocument, Delete, Download, Reading
} from '@element-plus/icons-vue';
import {
  getPageSource, savePageSource, listPageSource,
  publishPageVersion, listPageVersions, rollbackPageVersion,
  getNextVersion, getPageRegistry
} from "@/api/lowCode/dynamicPage";
import { listDataService, getDataService, updateDataService, delDataService } from "@/api/lowCode/dataService";
import { listPrompt } from "@/api/ai/prompt";
import { parseTime, getAppPath, copyText } from '@/utils/huidiandian';
import request from '@/utils/request';

const ApiTestDialog = defineAsyncComponent(() => import('@/components/lowCode/ApiTestDialog.vue'));
const DataServiceDialog = defineAsyncComponent(() => import('@/components/lowCode/DataServiceDialog.vue'));
const SmartWriteDataServiceDialog = defineAsyncComponent(() => import('@/components/lowCode/SmartWriteDataServiceDialog.vue'));
const MonacoEditor = defineAsyncComponent(() => import('@/components/lowCode/MonacoEditor.vue'));
const CliAgentTask = defineAsyncComponent(() => import('./components/CliAgentTask.vue'));
const OpenClawSkillStaticToDynamic = defineAsyncComponent(() => import('./components/OpenClawSkillStaticToDynamic.vue'));

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const currentStep = ref(0);
const steps = ['需求概要', '需求分析', '代码编写', '组件开发', '前后端开发', '自动演示'];
const currentVersion = ref('');
/** 自动演示子面板：requirement | code */
const demoMode = ref('requirement');
/** 步骤1：需求分析 / 需求理解拆分 切换 */
const requirementViewMode = ref('analysis');
/** 是否已拉取自动演示 Vue 源码 */
const autoDemoVueSourceLoaded = ref(false);
/** @type {Promise<void>|null} */
let autoDemoVueSourceLoadPromise = null;

// 关联数据服务
const associatedServices = ref([]);
const serviceLoading = ref(false);
const serviceTotal = ref(0);
const serviceQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  code: undefined
});

// AI Agent 进度弹窗相关状态（智能编写数据服务）
const agentRunning = ref(false);
const agentDialogOpen = ref(false);
const agentDialogMode = ref('smartWrite');
const agentDialogTitle = computed(() => {
  if (agentDialogMode.value === 'smartWrite') return '智能编写数据服务';
  return 'AI Agent';
});
const agentPercentage = ref(0);
const agentProgressStatus = ref('');
const agentStatusText = ref('');
const agentLogs = ref([]);
const categoryOptions = ref([]);
const pageFuncOptions = ref([]);
/** 是否已拉取完整 vueSource；lite 首屏为 false */
const vueSourceLoaded = ref(false);
/** @type {Promise<void>|null} */
let vueSourceLoadPromise = null;

// 数据服务内嵌编辑/测试
const dataServiceOpen = ref(false);
const dataServiceTitle = ref("");
const isView = ref(false);
const serviceData = ref({});
const smartWriteOpen = ref(false);

const testOpen = ref(false);
const testData = ref({});

watch(currentStep, (val) => {
  if (val === 2) {
    ensureVueSourceLoaded();
  }
  if (val === 3 && form.value.id) {
    handleServiceQuery();
  }
  if (val === 5 && demoMode.value === 'code') {
    ensureAutoDemoVueSourceLoaded();
  }
});

watch(demoMode, (val) => {
  if (currentStep.value === 5 && val === 'code') {
    ensureAutoDemoVueSourceLoaded();
  }
});

const form = ref({
  id: undefined,
  pageCode: '',
  pageName: '',
  pageCategory: undefined,
  pageFunctionType: undefined,
  terminalType: 'pc',
  modelId: undefined,
  pageDescription: '',
  requirementUnderstanding: '',
  autoDemoRequirement: '',
  autoDemoVueSource: '',
  requirementAnalysis: '',
  vueSource: '',
  testVersion: ''
});

/** 代码为空时编辑器默认展示至少 500 行空白，便于滚动与粘贴 */
const MIN_VUE_SOURCE_LINES = 500;
const editorVueSource = computed({
  get() {
    const src = form.value.vueSource || '';
    if (src.trim()) {
      return src;
    }
    return '\n'.repeat(MIN_VUE_SOURCE_LINES - 1);
  },
  set(val) {
    form.value.vueSource = val && val.trim() ? val : '';
  }
});

/** 自动演示需求扩展：字段为空时回显需求分析内容 */
const demoRequirementText = computed({
  get() {
    return form.value.autoDemoRequirement || form.value.pageDescription || '';
  },
  set(val) {
    form.value.autoDemoRequirement = val;
  }
});

/** 自动演示代码编辑器 */
const editorDemoVueSource = computed({
  get() {
    const src = form.value.autoDemoVueSource || '';
    if (src.trim()) {
      return src;
    }
    return '\n'.repeat(MIN_VUE_SOURCE_LINES - 1);
  },
  set(val) {
    form.value.autoDemoVueSource = val && val.trim() ? val : '';
  }
});

const exportDescription = computed(() => {
  const isMobile = form.value.terminalType === 'mobile';
  const targetPath = isMobile ? 'src/views/mobile/dynamic/' : 'src/views/pc/dynamic/';
  const folderName = form.value.modelTableName || form.value.pageCategory || 'default';
  return `解压下载得到的 ZIP 压缩包，然后将解压出的整个文件夹（如 ${folderName}）直接复制到前端项目的 ${targetPath} 目录下。放入该目录后，系统将自动高优先级直接加载该本地 Vue 页面，支持本地实时热重载开发调试。`;
});

// 发布与版本逻辑
const publishOpen = ref(false);
const versionOpen = ref(false);
const publishing = ref(false);
const versionLoading = ref(false);
const versionList = ref([]);
const versionTotal = ref(0);
const currentPageCode = ref("");
const publishForm = ref({});
const versionQueryParams = ref({
  pageNum: 1,
  pageSize: 10
});

const publishRules = {
  versionNum: [{ required: true, message: "版本号不能为空", trigger: "blur" }],
  routePath: [{ required: true, message: "绑定路由不能为空", trigger: "blur" }]
};

// ==================== 通用 AI 推荐对话框逻辑 ====================
const aiDialog = reactive({
  open: false,
  title: '',
  promptParams: {},
  showResult: true,
  alertConfig: null,
  onConfirm: null
});

/** 提示词对话框逻辑 */
const promptDialog = reactive({
  open: false,
  title: '前后端开发提示词',
  content: ''
});

function openAiDialog(title, promptParams, onConfirm, config = {}) {
  aiDialog.title = title;
  aiDialog.promptParams = promptParams;
  aiDialog.onConfirm = onConfirm;
  aiDialog.showResult = config.showResult !== false;
  aiDialog.alertConfig = config.alertConfig || null;
  aiDialog.open = true;
}

/** 复制代码内容 */
async function handleCopy(text) {
  if (!text) {
    proxy.$modal.msgWarning("暂无内容可复制");
    return;
  }
  try {
    await copyText(text);
    proxy.$modal.msgSuccess("复制成功");
  } catch (e) {
    proxy.$modal.msgError("复制失败，请手动选中内容");
  }
}

onMounted(() => {
  const id = route.params.id;
  if (id) {
    loadData(id);
  }
  getCategoryList();
  getPageFuncList();
});

/** 监听路由变化，重新加载数据 */
watch(() => route.params.id, (newId) => {
  if (newId) {
    loadData(newId);
  }
});

/** 加载页面数据 */
async function loadData(id) {
  loading.value = true;
  vueSourceLoaded.value = false;
  vueSourceLoadPromise = null;
  autoDemoVueSourceLoaded.value = false;
  autoDemoVueSourceLoadPromise = null;
  try {
    const res = await getPageSource(id, true);
    if (res.data) {
      form.value = { ...res.data };
      form.value.remark = res.data.remark || res.data.pageDescription;
      form.value.requirementUnderstanding = res.data.requirementUnderstanding || '';
      form.value.autoDemoRequirement = res.data.autoDemoRequirement || '';
      if (res.data.vueSource) {
        vueSourceLoaded.value = true;
      } else {
        delete form.value.vueSource;
      }
      // lite 不返回自动演示源码
      delete form.value.autoDemoVueSource;
      loadCurrentVersion(res.data.pageCode, res.data.terminalType, res.data.modelId, res.data.pageCategory, res.data.modelTableName);
      if (currentStep.value === 2) {
        ensureVueSourceLoaded();
      }
      if (currentStep.value === 5 && demoMode.value === 'code') {
        ensureAutoDemoVueSourceLoaded();
      }
    }
  } finally {
    loading.value = false;
  }
}

/** 切到代码编写步或保存/导出前再拉 vueSource，避免首屏传输整页源码 */
async function ensureVueSourceLoaded() {
  if (vueSourceLoaded.value || !form.value.id) {
    return;
  }
  if (form.value.vueSource) {
    vueSourceLoaded.value = true;
    return;
  }
  if (vueSourceLoadPromise) {
    return vueSourceLoadPromise;
  }
  const fetchId = form.value.id;
  vueSourceLoadPromise = getPageSource(fetchId).then((res) => {
    if (vueSourceLoaded.value || form.value.id !== fetchId) {
      return;
    }
    if (form.value.vueSource) {
      vueSourceLoaded.value = true;
      return;
    }
    if (res.data) {
      form.value.vueSource = res.data.vueSource || '';
      if (res.data.version != null) {
        form.value.version = res.data.version;
      }
      if (res.data.bindingJson !== undefined) {
        form.value.bindingJson = res.data.bindingJson;
      }
      if (res.data.autoDemoVueSource !== undefined && !autoDemoVueSourceLoaded.value) {
        form.value.autoDemoVueSource = res.data.autoDemoVueSource || '';
        autoDemoVueSourceLoaded.value = true;
      }
      if (res.data.autoDemoRequirement !== undefined && form.value.autoDemoRequirement === undefined) {
        form.value.autoDemoRequirement = res.data.autoDemoRequirement || '';
      }
    }
    vueSourceLoaded.value = true;
  }).catch((e) => {
    console.error('加载页面源码失败:', e);
    vueSourceLoaded.value = true;
  }).finally(() => {
    vueSourceLoadPromise = null;
  });
  return vueSourceLoadPromise;
}

/** 自动演示代码步再拉 autoDemoVueSource */
async function ensureAutoDemoVueSourceLoaded() {
  if (autoDemoVueSourceLoaded.value || !form.value.id) {
    return;
  }
  if (form.value.autoDemoVueSource) {
    autoDemoVueSourceLoaded.value = true;
    return;
  }
  if (autoDemoVueSourceLoadPromise) {
    return autoDemoVueSourceLoadPromise;
  }
  const fetchId = form.value.id;
  autoDemoVueSourceLoadPromise = getPageSource(fetchId).then((res) => {
    if (autoDemoVueSourceLoaded.value || form.value.id !== fetchId) {
      return;
    }
    if (form.value.autoDemoVueSource) {
      autoDemoVueSourceLoaded.value = true;
      return;
    }
    if (res.data) {
      form.value.autoDemoVueSource = res.data.autoDemoVueSource || '';
      if (!vueSourceLoaded.value && res.data.vueSource !== undefined) {
        form.value.vueSource = res.data.vueSource || '';
        vueSourceLoaded.value = true;
      }
      if (res.data.version != null) {
        form.value.version = res.data.version;
      }
    }
    autoDemoVueSourceLoaded.value = true;
  }).catch((e) => {
    console.error('加载自动演示源码失败:', e);
    autoDemoVueSourceLoaded.value = true;
  }).finally(() => {
    autoDemoVueSourceLoadPromise = null;
  });
  return autoDemoVueSourceLoadPromise;
}

/** 加载当前页面版本 */
async function loadCurrentVersion(pageCode, terminalType, modelId, pageCategory, modelTableName) {
  try {
    const moduleName = modelTableName || pageCategory || 'default';
    let routePath = `/dynamic/${moduleName}/${pageCode}`;
    if (terminalType === 'mobile') {
      routePath = `/mobile${routePath}`;
    }
    const res = await getPageRegistry(routePath, undefined, { ignoreGlobalError: true });
    if (res.data && res.data.currentVersion) {
      currentVersion.value = res.data.currentVersion;
    } else {
      currentVersion.value = '未发布';
    }
  } catch (e) {
    console.error("获取当前版本失败:", e);
    currentVersion.value = '未发布';
  }
}

/** 查询分类树列表 */
function getCategoryList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    categoryOptions.value = res.data;
  });
}

/** 查询功能类型树列表 */
function getPageFuncList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'page_func_type' }
  }).then(res => {
    pageFuncOptions.value = res.data;
  });
}

/** 保存 */
async function handleSave() {
  try {
    if (currentStep.value >= 2) {
      await ensureVueSourceLoaded();
    }
    if (currentStep.value === 5 && demoMode.value === 'code') {
      await ensureAutoDemoVueSourceLoaded();
    }
    const payload = { ...form.value };
    if (!vueSourceLoaded.value) {
      payload.vueSource = null;
    }
    if (!autoDemoVueSourceLoaded.value) {
      payload.autoDemoVueSource = null;
    }
    const res = await savePageSource(payload);
    if (res.code === 200) {
      proxy.$modal.msgSuccess("保存成功");
      // 更新表单，获取可能产生的 ID 与字段白名单快照
      if (res.data) {
        if (res.data.id) {
          form.value.id = res.data.id;
        }
        if (res.data.requirementUnderstanding != null) {
          form.value.requirementUnderstanding = res.data.requirementUnderstanding;
        }
      }
    }
  } catch (e) {
    console.error(e);
  }
}

/** 预览操作 */
async function handlePreview(row) {
  // 校验发布状态，获取最近的 20 个版本记录来分辨是否有正式版或测试版
  proxy.$modal.loading("正在校验发布状态...");
  try {
    const res = await listPageVersions({
      pageCode: row.pageCode,
      terminalType: row.terminalType,
      modelId: row.modelId,
      pageNum: 1,
      pageSize: 20
    });
    proxy.$modal.closeLoading();

    const versions = res.rows || [];
    const testVersions = versions.filter(v => v.versionNum.startsWith('test'));
    const officialVersions = versions.filter(v => !v.versionNum.startsWith('test'));

    if (officialVersions.length === 0 && testVersions.length === 0) {
      proxy.$modal.msgWarning("该页面尚未发布，请先执行“正式编译发布”或“编译测试版”操作后再进行预览");
      return;
    }

    const previewAction = (versionNum) => {
      const moduleName = row.modelTableName || row.pageCategory || 'common';
      let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
      if (row.terminalType === 'mobile') {
        routePath = `/mobile${routePath}`;
      }
      const appId = sessionStorage.getItem('App-Id');
      if (appId) {
        routePath = `/app/${appId}${routePath}`;
      }
      if (versionNum && versionNum.startsWith('test')) {
        routePath += `?_version=${versionNum}`;
      }
      window.open(window.location.origin + routePath, "_blank");
    };

    if (form.value.testVersion || testVersions.length > 0) {
      const latestTest = form.value.testVersion || testVersions[0].versionNum;
      proxy.$modal.confirm("检测到最近有编译过测试版，是否预览测试版本？（选“取消”则预览正式版）").then(() => {
        previewAction(latestTest);
      }).catch(() => {
        if (officialVersions.length === 0) {
          proxy.$modal.msgWarning("尚未发布正式版本，无法预览正式版");
          return;
        }
        previewAction();
      });
      return;
    }

    if (officialVersions.length === 0) {
      proxy.$modal.msgWarning("该页面尚未发布，请先执行“正式编译发布”操作后再进行预览");
      return;
    }
    previewAction();
  } catch (e) {
    proxy.$modal.closeLoading();
    console.error("查询校验版本失败", e);
    proxy.$modal.msgError("预览失败，请稍后重试");
  }
}

/** 编译测试版操作 */
async function handlePublishTest(row) {
  // 编译发布前先自动保存
  await handleSave();
  proxy.$modal.loading("正在编译测试版本，请耐心等待...");
  try {
    const moduleName = row.modelTableName || row.pageCategory;
    let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
    if (row.terminalType === 'mobile') {
      routePath = `/mobile${routePath}`;
    }
    const res = await publishPageVersion({
      pageCode: row.pageCode,
      terminalType: row.terminalType,
      modelId: row.modelId,
      pageCategory: row.pageCategory,
      routePath: routePath,
      isTest: true
    });
    proxy.$modal.closeLoading();
    if (res.code === 200) {
      proxy.$modal.msgSuccess("编译测试版成功！");
      form.value.testVersion = res.data;
      currentVersion.value = res.data;
    }
  } catch (e) {
    proxy.$modal.closeLoading();
    console.error(e);
  }
}

/** 发布操作 */
async function handlePublish(row) {
  // 编译发布前先自动保存
  await handleSave();


  const moduleName = row.modelTableName || row.pageCategory;
  // 格式为 /dynamic/模块表名/页面名称 (对应低代码动态页规范)
  let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
  if (row.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`;
  }

  publishForm.value = {
    pageCode: row.pageCode,
    versionNum: "",
    modelId: row.modelId,
    routePath: routePath,
    pageCategory: row.pageCategory,
    terminalType: row.terminalType
  };
  publishOpen.value = true;
  getNextVersion({ pageCode: row.pageCode, terminalType: row.terminalType, modelId: row.modelId }).then(response => {
    publishForm.value.versionNum = response.data;
  });
}

/** 优化需求 */
function handleOptimizeRequirement() {
  if (!openAiDialog) return;
  const promptId = form.value.terminalType === 'pc' ? '148' : '125';
  openAiDialog('优化需求方案', {
    id: promptId,
    nodeId: form.value.pageCategory,
    moduleId: form.value.modelId,
    templateId: form.value.id,
    columnId: '',
    dataId: '',
  }, (resultText) => {
    if (resultText) {
      form.value.pageDescription = resultText;
      requirementViewMode.value = 'analysis';
      proxy.$modal.msgSuccess("需求方案已优化");
    }
  });
}

/** 需求理解拆分：按区块输出显示内容/关联表/页面链接/业务规则，写入 requirementUnderstanding */
function handleRequirementUnderstanding() {
  if (!openAiDialog) return;
  if (!String(form.value.pageDescription || '').trim()) {
    proxy.$modal.msgWarning("请先填写或优化「需求分析」后再进行需求理解拆分");
    return;
  }
  // 提示词正文见 doc/form.vue，库表 ai_prompt.id=351886214099505152
  const promptId = '351886214099505152';
  openAiDialog('需求理解拆分', {
    id: promptId,
    nodeId: form.value.pageCategory,
    moduleId: form.value.modelId,
    templateId: form.value.id,
    columnId: '',
    dataId: '',
  }, (resultText) => {
    if (resultText) {
      form.value.requirementUnderstanding = resultText;
      requirementViewMode.value = 'understanding';
      proxy.$modal.msgSuccess("需求理解拆分已生成，请核对后保存");
    }
  });
}

// 查找分类节点
function findNodeById(list, id) {
  if (!list || !id) return null;
  for (const node of list) {
    if (node.id === id) {
      return node;
    }
    if (node.children && node.children.length > 0) {
      const found = findNodeById(node.children, id);
      if (found) return found;
    }
  }
  return null;
}

/** 前端开发 */
function handleWriteCode() {
  if (!openAiDialog) return;

  const currentNode = findNodeById(categoryOptions.value, form.value.pageCategory);
  const isWorkPortal = currentNode && currentNode.value === 'work_portal';

  if (isWorkPortal) {
    // 提示词：推荐工作门户
    const promptId = "314685957855121408";

      openAiDialog(form.value.terminalType === 'pc' ? '自动编写电脑端' : '自动编写移动端', {
        id: promptId,
        nodeId: form.value.pageCategory,
        moduleId: form.value.modelId,
        templateId: form.value.id,
        columnId: '',
        dataId: '',

      }, (resultText) => {
        if (resultText) {
          // 过滤 ```vue 等 markdown 标识
          const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();
          form.value.vueSource = cleanedCode;
          proxy.$modal.msgSuccess("代码已编写");
        }
      });
  } else {
    const promptId = form.value.terminalType === 'pc' ? '129' : '115';

    openAiDialog(form.value.terminalType === 'pc' ? '自动编写电脑端' : '自动编写移动端', {
      id: promptId,
      nodeId: form.value.pageCategory,
      moduleId: form.value.modelId,
      templateId: form.value.id,
      columnId: '',
      dataId: '',
    }, (resultText) => {
      if (resultText) {
        // 过滤 ```vue 等 markdown 标识
        const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();
        form.value.vueSource = cleanedCode;
        proxy.$modal.msgSuccess("代码已编写");
      }
    });
  }
}

/** 按标题精确解析提示词 ID */
const demoPromptIdCache = Object.create(null);
async function resolvePromptIdByTitle(title) {
  if (demoPromptIdCache[title]) {
    return demoPromptIdCache[title];
  }
  const res = await listPrompt({ title, pageNum: 1, pageSize: 50 });
  const rows = res.rows || res.data || [];
  const exact = rows.find(item => item.title === title);
  if (!exact) {
    throw new Error(`未找到提示词「${title}」，请先在提示词管理中配置`);
  }
  demoPromptIdCache[title] = String(exact.id);
  return demoPromptIdCache[title];
}

/** 自动演示 - 需求扩展 */
async function handleDemoExpandRequirement() {
  demoMode.value = 'requirement';
  try {
    const promptId = await resolvePromptIdByTitle('自动演示需求扩展');
    openAiDialog('自动演示需求扩展', {
      id: promptId,
      nodeId: form.value.pageCategory,
      moduleId: form.value.modelId,
      templateId: form.value.id,
      columnId: '',
      dataId: '',
    }, (resultText) => {
      if (resultText) {
        form.value.autoDemoRequirement = resultText;
        proxy.$modal.msgSuccess("需求扩展已更新");
      }
    });
  } catch (e) {
    console.error(e);
    proxy.$modal.msgError(e.message || '获取提示词失败');
  }
}

/** 自动演示 - 代码开发 */
async function handleDemoWriteCode() {
  demoMode.value = 'code';
  await ensureAutoDemoVueSourceLoaded();
  try {
    const promptId = await resolvePromptIdByTitle('自动演示前端代码开发');
    openAiDialog('自动演示前端代码开发', {
      id: promptId,
      nodeId: form.value.pageCategory,
      moduleId: form.value.modelId,
      templateId: form.value.id,
      columnId: '',
      dataId: '',
    }, (resultText) => {
      if (resultText) {
        const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();
        form.value.autoDemoVueSource = cleanedCode;
        autoDemoVueSourceLoaded.value = true;
        proxy.$modal.msgSuccess("自动演示代码已编写");
      }
    });
  } catch (e) {
    console.error(e);
    proxy.$modal.msgError(e.message || '获取提示词失败');
  }
}

/**
 * 自动演示编译测试版：临时用演示代码发布测试版（不生成菜单），再还原正式 vueSource
 */
async function handleDemoPublishTest() {
  await ensureAutoDemoVueSourceLoaded();
  await ensureVueSourceLoaded();
  const demoCode = (form.value.autoDemoVueSource || '').trim();
  if (!demoCode) {
    proxy.$modal.msgWarning("自动演示代码为空，请先执行代码开发");
    return;
  }

  const backupVueSource = form.value.vueSource || '';

  // 先落库演示代码字段
  await savePageSource({
    ...form.value,
    vueSource: null,
    autoDemoVueSource: demoCode
  });

  proxy.$modal.loading("正在编译自动演示测试版（不生成菜单），请耐心等待...");
  try {
    // 临时把演示代码写入 vue_source 供编译服务读取
    await savePageSource({
      ...form.value,
      vueSource: demoCode,
      autoDemoVueSource: demoCode
    });
    const moduleName = form.value.modelTableName || form.value.pageCategory;
    let routePath = `/dynamic/${moduleName}/${form.value.pageCode}`;
    if (form.value.terminalType === 'mobile') {
      routePath = `/mobile${routePath}`;
    }
    const res = await publishPageVersion({
      pageCode: form.value.pageCode,
      terminalType: form.value.terminalType,
      modelId: form.value.modelId,
      pageCategory: form.value.pageCategory,
      routePath: routePath,
      isTest: true
    });
    if (res.code === 200) {
      form.value.testVersion = res.data;
      currentVersion.value = res.data;
      proxy.$modal.msgSuccess("编译测试版成功！");
    }
  } catch (e) {
    console.error(e);
  } finally {
    // 还原正式源码，避免覆盖「代码编写」页签内容
    form.value.vueSource = backupVueSource;
    vueSourceLoaded.value = true;
    try {
      await savePageSource({
        ...form.value,
        vueSource: backupVueSource,
        autoDemoVueSource: demoCode
      });
    } catch (restoreErr) {
      console.error('还原正式源码失败:', restoreErr);
    }
    proxy.$modal.closeLoading();
  }
}

/** 自动演示预览：优先打开测试版（编译测试版不写菜单） */
async function handleDemoPreview() {
  const row = form.value;
  if (!row.testVersion) {
    proxy.$modal.msgWarning("请先执行「编译测试版」后再预览");
    return;
  }
  const moduleName = row.modelTableName || row.pageCategory || 'common';
  let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
  if (row.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`;
  }
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    routePath = `/app/${appId}${routePath}`;
  }
  routePath += `?_version=${row.testVersion}`;
  window.open(window.location.origin + routePath, "_blank");
}

/** 提交发布 */
function submitPublish() {
  proxy.$refs["publishRef"].validate(async valid => {
    if (!valid) return;

    publishing.value = true;
    proxy.$modal.loading("正在编译并发布，大约需要 10-30 秒，请耐心等待...");

    try {
      await publishPageVersion(publishForm.value);
      publishOpen.value = false;
      proxy.$modal.msgSuccess("编译并发布成功！");
      currentVersion.value = publishForm.value.versionNum;
    } finally {
      proxy.$modal.closeLoading();
      publishing.value = false;
    }
  });
}

/** 历史版本查看 */
function handleVersionHistory(row) {
  versionQueryParams.value.pageCode = row.pageCode;
  versionQueryParams.value.terminalType = row.terminalType;
  versionQueryParams.value.modelId = row.modelId;
  versionQueryParams.value.pageNum = 1;
  versionOpen.value = true;
  getVersionList();
}

/** 查询版本列表 */
function getVersionList() {
  versionLoading.value = true;
  listPageVersions(versionQueryParams.value).then(response => {
    const list = response.rows || [];
    versionList.value = list.filter(item => !item.versionNum.startsWith('test-'));
    versionTotal.value = versionList.value.length;
  }).finally(() => {
    versionLoading.value = false;
  });
}

/** 回退版本 */
function handleRollback(row) {
  proxy.$modal.confirm(`确认要将页面回滚到版本 ${row.versionNum} 吗？`).then(function () {
    return rollbackPageVersion({
      pageCode: row.pageCode,
      versionNum: row.versionNum,
      terminalType: row.terminalType,
      modelId: row.modelId
    });
  }).then(() => {
    proxy.$modal.msgSuccess("回退成功，源码已还原，预览已生效");
    versionOpen.value = false;
    // 重新加载当前页面数据以更新编辑器代码
    if (form.value.id) {
      loadData(form.value.id);
    }
  });

}

/** 切换终端（PC/手机） */
async function handleTerminalSwitch() {
  const targetTerminal = form.value.terminalType === 'pc' ? 'mobile' : 'pc';
  const targetLabel = targetTerminal === 'mobile' ? '手机版' : '电脑端';

  proxy.$modal.loading(`正在切换到${targetLabel}...`);

  try {
    await ensureVueSourceLoaded();
    // 1. 检查是否存在对应终端的页面
    const res = await listPageSource({
      pageCode: form.value.pageCode,
      terminalType: targetTerminal
    });

    let targetId;
    const list = res.rows || res.data?.records || res.data || [];

    if (list.length > 0) {
      targetId = list[0].id;
    } else {
      // 2. 如果不存在，则以当前页面为模板创建一个
      const newData = {
        ...form.value,
        id: undefined,
        terminalType: targetTerminal,
        pageName: form.value.pageName
      };
      const saveRes = await savePageSource(newData);
      // 利用后端返回的 ID (AjaxResult.data)
      targetId = saveRes.data?.id;

      // 如果后端没返回 ID，降级从列表重新查询
      if (!targetId) {
        const resCheck = await listPageSource({
          pageCode: form.value.pageCode,
          terminalType: targetTerminal
        });
        const listCheck = resCheck.rows || resCheck.data?.records || resCheck.data || [];
        if (listCheck.length > 0) {
          targetId = listCheck[0].id;
        }
      }
    }

    if (targetId) {
      router.push(getAppPath(`/ai/write/${targetId}`));
    } else {
      proxy.$modal.msgError(`切换失败，无法确定${targetLabel}页面 ID`);
    }
  } catch (e) {
    console.error(e);
    proxy.$modal.msgError("操作失败");
  } finally {
    proxy.$modal.closeLoading();
  }
}

/** 返回上一页 */
function handleBack() {
  router.back();
}

/** 搜索关联的数据服务 */
function handleServiceQuery() {
  serviceQueryParams.pageNum = 1;
  getAssociatedServices();
}

/** 获取关联的数据服务 */
function getAssociatedServices() {
  if (!form.value.id) return;
  serviceLoading.value = true;
  listDataService({
    ...serviceQueryParams,
    pageId: form.value.id,
    type: '2' // 只显示自定义SQL类型的接口
  }).then(response => {
    associatedServices.value = response.rows || [];
    serviceTotal.value = response.total || 0;
    serviceLoading.value = false;
  }).catch(() => {
    serviceLoading.value = false;
  });
}

/** 新增数据服务 */
function handleAddService() {
  if (!form.value.id) {
    proxy.$modal.msgWarning("请先保存当前页面数据，再添加数据服务");
    return;
  }
  isView.value = false;
  dataServiceTitle.value = "新增数据服务";
  serviceData.value = {
    pageId: form.value.id, // 默认绑定当前页面 ID
    type: '2' // 默认设为自定义SQL类型
  };
  dataServiceOpen.value = true;
}

/** 打开智能编写数据服务 */
function handleOpenSmartWriteService() {
  if (!form.value.id) {
    proxy.$modal.msgWarning("请先保存当前页面数据，再智能编写数据服务");
    return;
  }
  smartWriteOpen.value = true;
}

/** 智能编写进度 → 复用 Agent 进度弹窗 */
function handleSmartWriteProgress(payload) {
  if (!payload) return;
  if (payload.phase === 'start') {
    agentDialogMode.value = 'smartWrite';
    agentDialogOpen.value = true;
    agentRunning.value = true;
    agentPercentage.value = payload.percentage || 5;
    agentProgressStatus.value = '';
    agentStatusText.value = payload.statusText || '正在智能编写数据服务...';
    agentLogs.value = [];
  } else {
    if (payload.percentage !== undefined) {
      agentPercentage.value = payload.percentage;
    }
    if (payload.statusText) {
      agentStatusText.value = payload.statusText;
    }
    if (payload.phase === 'done') {
      agentRunning.value = false;
      agentProgressStatus.value = 'success';
    } else if (payload.phase === 'error') {
      agentRunning.value = false;
      agentProgressStatus.value = 'exception';
    }
  }
  if (payload.log) {
    const time = new Date().toLocaleTimeString();
    agentLogs.value.push({ time, text: payload.log.text, type: payload.log.type || 'info' });
    nextTick(() => {
      const el = document.querySelector('.agent-logs-box');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }
}

/** 智能编写成功后刷新数据服务列表 */
function handleSmartWriteSuccess() {
  serviceQueryParams.code = undefined;
  serviceQueryParams.pageNum = 1;
  getAssociatedServices();
}

/** CLI Agent / OpenClaw 成功回调：刷新页面源码与数据服务列表 */
function handleSkillSuccess() {
  if (form.value.id) {
    loadData(form.value.id);
  }
  handleServiceQuery();
}

/** 修改数据服务 */
function handleEditService(row) {
  const id = row && row.id;
  if (!id) {
    proxy.$modal.msgWarning("缺少数据服务ID，无法修改");
    return;
  }
  getDataService(id).then(response => {
    isView.value = false;
    dataServiceTitle.value = "修改数据服务";
    serviceData.value = response.data || { ...row };
    dataServiceOpen.value = true;
  });
}

/** 复制数据服务接口调用 */
function handleCopyServiceUsage(row) {
  const method = (row.method || 'GET').toLowerCase();
  const paramField = method === 'get' ? 'params' : 'data';
  const codeSnippet = `request({
  url: '/lowcode/api/execute/${row.code}',
  method: '${method}',
  ${paramField}: {}
}).then(res => {
  console.log('数据服务[${row.name}]返回结果:', res);
}).catch(err => {
  console.error(err);
});`;

  copyText(codeSnippet).then(() => {
    proxy.$modal.msgSuccess("接口调用代码已复制至剪贴板");
  }).catch(err => {
    proxy.$modal.msgError("复制失败");
  });
}

/** 删除数据服务 */
function handleDeleteService(row) {
  const id = row.id;
  proxy.$modal.confirm('是否确认删除数据服务名称为 "' + row.name + '" 的数据项？').then(function() {
    return delDataService(id);
  }).then(() => {
    handleServiceQuery();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 测试数据服务 */
function handleTestService(row) {
  testData.value = { ...row };
  testOpen.value = true;
}

/** 获取特定提示词 */
function handleGetPrompt() {
  const promptId = "165";
  proxy.$modal.loading("正在获取提示词...");
  request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: {
      id: promptId,
      nodeId: form.value.pageCategory || '',
      moduleId: form.value.modelId || '',
      templateId: form.value.id || '',
      columnId: ''
    }
  }).then(res => {
    // res.data 即为替换变量后的提示词内容
    promptDialog.content = res.data || res.content || "";
    promptDialog.open = true;
  }).finally(() => {
    proxy.$modal.closeLoading();
  });
}

/** 导出Vue页面 */
async function handleExportVue() {
  await ensureVueSourceLoaded();
  if (!form.value.vueSource) {
    proxy.$modal.msgWarning("暂无页面代码内容，无法导出");
    return;
  }
  // 提取模块结构：有物理表模型则使用表名（modelTableName），无物理表则是子系统分类（pageCategory）
  const moduleName = form.value.modelTableName || form.value.pageCategory || 'default';
  const pageName = form.value.pageCode || form.value.pageName || 'template';

  const isMobile = form.value.terminalType === 'mobile';
  const targetPath = isMobile ? 'huidiandian-ui/src/views/mobile/dynamic/' : 'huidiandian-ui/src/views/pc/dynamic/';

  proxy.$modal.loading("正在压缩并生成导出文件夹...");
  try {
    const { default: JSZip } = await import('jszip');
    const zip = new JSZip();
    // 在 ZIP 压缩包中创建对应文件夹结构，并放入 .vue 文件
    zip.folder(moduleName).file(`${pageName}.vue`, form.value.vueSource);

    const blob = await zip.generateAsync({ type: 'blob' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${moduleName}.zip`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);

    // 弹窗提示用户将解压后的文件夹放入 views 目录下
    proxy.$modal.alert(
      `导出成功！压缩包中已打包好对应的文件夹结构。\n\n请解压该压缩包，并将解压得到的整个文件夹（如 ${moduleName}）直接放入前端项目 ${targetPath} 目录下。\n\n放入该目录后，系统会自动优先读取该本地页面文件，支持本地实时热重载开发！`,
      "导出成功与配置指南"
    );
  } catch (error) {
    console.error("生成压缩包失败:", error);
    proxy.$modal.msgError("导出失败，请重试");
  } finally {
    proxy.$modal.closeLoading();
  }
}
</script>

<style scoped lang="scss">
.workbench-container {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;

  /* 侧栏打开时主区右让位，避免 Diff 被遮挡 */
}

/* 顶部导航 */
.workbench-header {
  height: 60px;
  background: linear-gradient(90deg, #1d6edc 0%, #175bb5 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  color: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  z-index: 100;

  .header-left {
    display: flex;
    align-items: center;

    .back-icon {
      font-size: 20px;
      cursor: pointer;
      margin-right: 15px;
      padding: 5px;
      border-radius: 50%;
      transition: background 0.3s;

      &:hover {
        background: rgba(255, 255, 255, 0.2);
      }
    }

    .workbench-title {
      font-size: 20px;
      font-weight: 600;
      letter-spacing: 1px;
    }
  }

  .header-actions {
    display: flex;
    gap: 12px;

    .action-btn {
      background: rgba(255, 255, 255, 0.15);
      border: 1px solid rgba(255, 255, 255, 0.3);
      color: white;

      &:hover {
        background: rgba(255, 255, 255, 0.25);
        border-color: white;
      }
    }
  }
}

/* 主体内容 */
.workbench-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* 左侧边栏 */
.workbench-aside {
  width: 280px;
  background: white;
  border-right: 1px solid #e6e9f0;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.03);

  .aside-header {
    padding: 18px 20px;
    background-color: #e8f3ff;
    color: #303133;
    font-weight: 700;
    display: flex;
    align-items: center;
    gap: 10px;
    border-bottom: 1px solid #dcdfe6;

    .el-icon {
      font-size: 18px;
      color: #1d6edc;
    }
  }

  .aside-content {
    flex: 1;
    overflow-y: auto;
    padding: 24px 20px;

    .config-form {
      :deep(.el-form-item__label) {
        font-weight: 600;
        color: #606266;
        padding-bottom: 8px;
      }

      .readonly-input {
        :deep(.el-input__wrapper) {
          background-color: #f9fbff;
          box-shadow: none;
          border: 1px dashed #dcdfe6;
        }
      }
    }
  }
}

/* 右侧主区域 */
.workbench-main {
  flex: 1;
  background: #fdfdfd;
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;

  /* 标签页 */
  .main-tabs {
    background: white;
    display: flex;
    align-items: center;
    border-bottom: 1px solid #e6e9f0;
    padding: 0 10px;
    height: 50px;

    .tab-item {
      padding: 0 24px;
      height: 100%;
      display: flex;
      align-items: center;
      cursor: pointer;
      color: #606266;
      font-size: 14px;
      transition: all 0.3s;
      border-bottom: 3px solid transparent;

      &:hover {
        color: #1d6edc;
        background: #f8fbff;
      }

      &.active {
        color: #1d6edc;
        font-weight: 700;
        border-bottom-color: #1d6edc;
        background: #f0f7ff;
      }
    }

    .tab-extra {
      margin-left: auto;
      padding-right: 15px;
      color: #909399;

      .full-screen {
        cursor: pointer;
        padding: 5px;
        border-radius: 4px;

        &:hover {
          background: #f0f2f5;
          color: #303133;
        }
      }
    }
  }

  /* 操作按钮 */
  .main-actions {
    padding: 20px 30px;
    display: flex;
    gap: 15px;
    background: white;
  }

  /* 编辑器/内容区 */
  .main-editor {
    flex: 1;
    padding: 0 30px 30px;
    overflow-y: auto;

    .requirement-view-switch {
      margin-bottom: 12px;
    }

    .content-textarea {
      :deep(.el-textarea__inner) {
        border-radius: 8px;
        padding: 20px;
        font-size: 15px;
        line-height: 1.8;
        color: #333;
        border: 1px solid #e6e9f0;
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.02);
        background-color: white;

        &:focus {
          border-color: #1d6edc;
          box-shadow: 0 0 0 3px rgba(29, 110, 220, 0.1);
        }
      }
    }

    .prompt-textarea {
      :deep(.el-textarea__inner) {
        border: none;
        background-color: transparent;
        padding: 0;
        font-family: 'Courier New', Courier, monospace;
        font-size: 14px;
        line-height: 1.6;
        color: #333;
        resize: none;
      }
    }

    .service-list-container {
      background: white;
      border-radius: 8px;
      padding: 24px;
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
      border: 1px solid #e6e9f0;

      .section-title {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 20px;
        padding-bottom: 12px;
        border-bottom: 1px solid #f0f2f5;

        .title-left {
          display: flex;
          align-items: center;
          gap: 10px;
          font-size: 16px;
          font-weight: 700;
          color: #303133;

          .el-icon {
            color: #1d6edc;
            font-size: 18px;
          }
        }
      }

      .service-pagination {
        margin-top: 20px;
        padding: 0;

        :deep(.el-pagination) {
          justify-content: flex-end;
        }
      }

      .empty-service {
        padding: 40px 0;
      }
    }

    .placeholder-box {
      height: 400px;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 2px dashed #e6e9f0;
      border-radius: 8px;
      color: #909399;
      font-size: 16px;
      background: #fcfcfc;
    }

    .code-editor-step {
      display: flex;
      flex-direction: column;
      height: calc(100vh - 220px);
      min-height: 480px;

      .editor-wrapper {
        flex: 1;
        min-height: 0;
        position: relative;
      }

      .monaco-editor-wrap {
        height: 100%;
        width: 100%;
        border: 1px solid #e6e9f0;
        border-radius: 8px;
        overflow: hidden;
      }
    }

  }
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .workbench-aside {
    width: 240px;
  }
}

</style>

<style lang="scss">
/* 确认对话框表格行标红（el-table row-class-name 挂在外层） */
.zone-map-row-error > td {
  background-color: #fef0f0 !important;
}
.zone-map-row-error > td .cell {
  color: #f56c6c;
}

/* 确认弹窗 z-index 5200/5210/5220，下拉需更高，避免被 dialog 挡住 */
.ai-write-confirm-select-dropdown {
  z-index: 6000 !important;
}

</style>
