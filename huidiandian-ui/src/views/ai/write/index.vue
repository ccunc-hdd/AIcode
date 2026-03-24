<template>
  <div class="workbench-container">
    <!-- 顶部导航栏 -->
    <div class="workbench-header">
      <div class="header-left">
        <el-icon class="back-icon" @click="handleBack"><ArrowLeft /></el-icon>
        <span class="workbench-title">页面模板设计工作台</span>
      </div>
      <div class="header-actions">
        <el-button type="primary" bg class="action-btn" icon="View" @click="handlePreview(form)">预览</el-button>
        <el-dropdown trigger="click">
          <el-button type="primary" bg class="action-btn" icon="Position">
            发布任务 <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item icon="Position" @click="handlePublish(form)">编译发布</el-dropdown-item>
              <el-dropdown-item icon="Document" @click="handleVersionHistory(form)">历史版本</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button 
            type="primary" 
            bg 
            class="action-btn" 
            :icon="form.terminalType === 'pc' ? 'Cellphone' : 'Monitor'"
            @click="handleTerminalSwitch"
        >
            {{ form.terminalType === 'pc' ? '移动端' : '电脑端' }}
        </el-button>
      </div>
    </div>

    <div class="workbench-body">
      <!-- 左侧基础配置 -->
      <div class="workbench-aside">
        <div class="aside-header">
          <el-icon><Setting /></el-icon>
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
              <el-tree-select 
                v-model="form.pageCategory" 
                :data="categoryOptions"
                :props="{ label: 'name', children: 'children' }" 
                value-key="id" 
                placeholder="请选择类型"
                check-strictly 
                clearable 
                style="width: 100%" 
              />
            </el-form-item>
            <el-form-item label="适配终端">
              <el-select v-model="form.terminalType" disabled style="width: 100%">
                <el-option label="电脑端" value="pc" />
                <el-option label="移动端" value="mobile" />
              </el-select>
            </el-form-item>
            <el-form-item label="功能类型">
                <el-tree-select 
                    v-model="form.pageFunctionType" 
                    :data="pageFuncOptions"
                    :props="{ label: 'name', children: 'children' }" 
                    value-key="id" 
                    placeholder="请选择功能" 
                    check-strictly
                    clearable 
                    style="width: 100%" 
                />
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右侧主内容区 -->
      <div class="workbench-main">
        <div class="main-tabs">
          <div 
            v-for="(tab, index) in steps" 
            :key="index" 
            class="tab-item" 
            :class="{ active: currentStep === index }"
            @click="currentStep = index"
          >
            {{ index + 1 }}、{{ tab }}
          </div>
          <div class="tab-extra">
            <el-icon class="full-screen"><FullScreen /></el-icon>
          </div>
        </div>

        <div class="main-actions">
          <el-button v-if="currentStep > 0" icon="ArrowLeft" @click="handlePrev">上一步</el-button>
          <el-button type="primary" icon="DocumentChecked" @click="handleSave">保存</el-button>
          <el-button 
            v-if="currentStep === 1" 
            type="warning" 
            plain 
            icon="MagicStick" 
            @click="handleOptimizeRequirement"
          >
            优化需求
          </el-button>
          <el-button 
            v-if="currentStep === 2" 
            type="primary" 
            plain 
            icon="EditPen" 
            @click="handleWriteCode"
          >
            编写代码
          </el-button>
          <el-button v-if="currentStep < steps.length - 1" type="primary" class="next-btn" @click="handleNext">
            下一步 <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div class="main-editor">
          <!-- 步骤 0: 需求概要 -->
          <div v-if="currentStep === 0" class="step-content">
            <el-input
              v-model="form.remark"
              type="textarea"
              :rows="20"
              placeholder="请输入需求概要内容..."
              class="content-textarea"
            />
          </div>

          <!-- 步骤 1: 需求分析 -->
          <div v-if="currentStep === 1" class="step-content">
            <el-input
              v-model="form.pageDescription"
              type="textarea"
              :rows="20"
              placeholder="请输入需求分析结果..."
              class="content-textarea"
            />
          </div>

          <!-- 步骤 2: 代码编写 -->
          <div v-if="currentStep === 2" class="step-content">
            <el-input
              v-model="form.vueSource"
              type="textarea"
              :rows="20"
              placeholder="这里是代码编写区域..."
              class="content-textarea"
            />
          </div>

          <!-- 步骤 3: 组件开发 -->
          <div v-if="currentStep === 3" class="step-content">
             <div class="service-list-container">
                <div class="section-title">
                  <div class="title-left">
                    <el-icon><Connection /></el-icon>
                    <span>关联本页面的数据接口 (自定义SQL)</span>
                  </div>
                  <div class="title-right" style="display: flex; gap: 10px;">
                    <el-button type="primary" plain icon="MagicStick" @click="handleOpenDevWizard">动态接口开发</el-button>
                    <el-input
                      v-model="serviceQueryParams.name"
                      placeholder="搜索接口名称"
                      clearable
                      prefix-icon="Search"
                      style="width: 240px"
                      @clear="handleServiceQuery"
                      @keyup.enter="handleServiceQuery"
                    >
                      <template #append>
                        <el-button icon="Search" @click="handleServiceQuery" />
                      </template>
                    </el-input>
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
                  <el-table-column label="操作" width="200" align="center" class-name="small-padding fixed-width">
                    <template #default="scope">
                      <el-button link type="primary" icon="VideoPlay" @click="handleTestService(scope.row)">测试</el-button>
                      <el-button link type="primary" icon="Edit" @click="handleEditService(scope.row)">修改</el-button>
                    </template>
                  </el-table-column>
               </el-table>

               <pagination
                 v-show="serviceTotal > 0"
                 :total="serviceTotal"
                 v-model:page="serviceQueryParams.pageNum"
                 v-model:limit="serviceQueryParams.pageSize"
                 @pagination="getAssociatedServices"
                 class="service-pagination"
               />
               
               <div v-if="!associatedServices.length && !serviceLoading" class="empty-service">
                 <el-empty description="暂无关联的自定义SQL数据接口" :image-size="100" />
               </div>
             </div>
          </div>

          <!-- 步骤 4: 前后端开发 -->
          <div v-if="currentStep === 4" class="step-content">
             <div class="placeholder-box">前后端接口对接模块正在规划中...</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 通用 AI 推荐对话框 -->
    <AiRecommendDialog 
        v-model="aiDialog.open" 
        :title="aiDialog.title" 
        :prompt-params="aiDialog.promptParams"
        :show-result="aiDialog.showResult" 
        :alert-config="aiDialog.alertConfig"
        @confirm="aiDialog.onConfirm" 
    />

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
                    <el-button link type="warning" icon="RefreshLeft"
                        @click="handleRollback(scope.row)">回退到此版本</el-button>
                </template>
            </el-table-column>
        </el-table>
        <pagination v-show="versionTotal > 0" :total="versionTotal" v-model:page="versionQueryParams.pageNum"
            v-model:limit="versionQueryParams.pageSize" @pagination="getVersionList" />
    </el-dialog>

    <!-- 静态转动态 向导对话框 -->
    <el-dialog title="静态转动态" v-model="wizardOpen" width="900px" append-to-body custom-class="wizard-dialog">
        <div class="wizard-header">
            <div class="wizard-steps">
                <div v-for="(s, i) in wizardSteps" :key="i" class="wizard-step-item" :class="{ active: currentWizardStep >= i, current: currentWizardStep === i }">
                    <div class="step-num">{{ i + 1 }}</div>
                    <div class="step-text">{{ s }}</div>
                    <div v-if="i < wizardSteps.length - 1" class="step-line"></div>
                </div>
            </div>
        </div>

        <div class="wizard-body">
            <div class="step-indicator">
                <el-icon><Document /></el-icon>
                <span>第 {{ currentWizardStep + 1 }} 步：{{ wizardSteps[currentWizardStep] }}</span>
            </div>
            
            <div v-if="currentWizardStep === 0" class="step-one-container">
                <div class="question-box">
                    <div class="box-label">
                        <span>提问内容:</span>
                        <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制</el-button>
                    </div>
                    <el-input
                        v-model="wizardContent"
                        type="textarea"
                        :rows="6"
                        placeholder="请输入相关说明..."
                        class="wizard-textarea"
                    />
                </div>
                <div style="display: flex; gap: 15px; margin-top: 15px;">
                    <div class="code-box" style="flex: 1;">
                        <div class="box-label">Vue 代码:</div>
                        <el-input
                            v-model="wizardVueCode"
                            type="textarea"
                            :rows="10"
                            placeholder="请粘贴 AI 返回的 Vue 代码..."
                            class="wizard-textarea"
                        />
                    </div>
                    <div class="code-box" style="flex: 1;">
                        <div class="box-label">JSON 配置:</div>
                        <el-input
                            v-model="wizardJsonConfig"
                            type="textarea"
                            :rows="10"
                            placeholder="请粘贴 AI 返回的 JSON 配置..."
                            class="wizard-textarea"
                        />
                    </div>
                </div>
            </div>

            <div v-else-if="currentWizardStep === 1" class="step-two-container">
                <div class="box-label">解析后的 SQL 列表:</div>
                <el-table :data="wizardSqlList" border stripe row-key="code" preserve-expanded-content style="width: 100%; margin-top: 10px;">
                    <el-table-column type="expand">
                        <template #default="props">
                            <div style="padding: 15px; background-color: #f8f9fc; border-radius: 4px;">
                                <div class="box-label">SQL 语句修改:</div>
                                <el-input
                                    v-model="props.row.customSql"
                                    type="textarea"
                                    :rows="8"
                                    placeholder="请输入 SQL 语句..."
                                />
                            </div>
                        </template>
                    </el-table-column>
                    <el-table-column label="服务名称" prop="name"  />
                    <el-table-column label="服务编码" prop="code"  />
                </el-table>
            </div>
        </div>

        <template #footer>
            <div class="wizard-footer">
                <div class="footer-left">
                    当前步骤: <span class="highlight">第 {{ currentWizardStep + 1 }} 步 / 共 {{ wizardSteps.length }} 步</span>
                </div>
                <div class="footer-right">
                    <el-button v-if="currentWizardStep > 0" @click="currentWizardStep--">上一步</el-button>
                    <el-button type="primary" @click="handleWizardNext">
                        <el-icon v-if="currentWizardStep < wizardSteps.length - 1"><ArrowRight /></el-icon>
                        {{ currentWizardStep === wizardSteps.length - 1 ? '确 定' : '下一步' }}
                    </el-button>
                    <el-button @click="wizardOpen = false">关 闭</el-button>
                </div>
            </div>
        </template>
    </el-dialog>
    
    <!-- 数据服务编辑/详情对话框 -->
    <el-dialog :title="dataServiceTitle" v-model="dataServiceOpen" width="800px" append-to-body>
        <el-form ref="dataServiceRef" :model="dataServiceForm" :rules="dataServiceRules" label-width="120px">
            <el-row>
                <el-col :span="12">
                    <el-form-item label="服务名称" prop="name">
                        <el-input v-model="dataServiceForm.name" :readonly="isView" placeholder="请输入接口服务名称" />
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="服务编码" prop="code">
                        <el-input v-model="dataServiceForm.code" :readonly="isView" placeholder="建议使用全英文" />
                    </el-form-item>
                </el-col>
            </el-row>
            <el-row>
                <el-col :span="24">
                    <el-form-item label="自定义SQL" prop="customSql">
                        <el-input type="textarea" :rows="6" v-model="dataServiceForm.customSql" :readonly="isView"
                            placeholder="请输入SQL查询语句" />
                    </el-form-item>
                </el-col>
            </el-row>
            <el-row>
                <el-col :span="12">
                    <el-form-item label="结果缓存" prop="isCache">
                        <el-switch v-model="dataServiceForm.isCache" :disabled="isView" active-value="1" inactive-value="0" />
                    </el-form-item>
                </el-col>
                <el-col :span="12" v-if="dataServiceForm.isCache === '1'">
                    <el-form-item label="缓存时长(秒)" prop="cacheTime">
                        <el-input-number v-model="dataServiceForm.cacheTime" :disabled="isView" :min="1" />
                    </el-form-item>
                </el-col>
            </el-row>
            <el-form-item label="备注留言" prop="remark">
                <el-input v-model="dataServiceForm.remark" :readonly="isView" type="textarea" placeholder="请输入内容" />
            </el-form-item>
        </el-form>
        <template #footer>
            <div class="dialog-footer">
                <el-button v-if="!isView" type="primary" @click="submitDataServiceForm">确 定</el-button>
                <el-button @click="dataServiceOpen = false">取 消</el-button>
            </div>
        </template>
    </el-dialog>

    <!-- API 接口测试 对话框 -->
    <el-dialog title="API 接口测试" v-model="testOpen" width="700px" append-to-body>
        <el-form label-width="100px">
            <el-form-item label="服务名称">
                <el-input v-model="testForm.name" disabled />
            </el-form-item>
            <el-form-item label="服务编码">
                <el-input v-model="testForm.code" disabled />
            </el-form-item>
            <el-form-item label="请求方式">
                <el-radio-group v-model="testForm.method">
                    <el-radio value="GET">GET</el-radio>
                    <el-radio value="POST">POST</el-radio>
                </el-radio-group>
            </el-form-item>
            <el-form-item label="请求参数">
                <el-input type="textarea" :rows="5" v-model="testForm.paramsStr" placeholder="请输入JSON格式参数" />
            </el-form-item>
            <el-form-item label="返回结果">
                <el-input type="textarea" :rows="10" v-model="testForm.response" disabled />
            </el-form-item>
        </el-form>
        <template #footer>
            <div class="dialog-footer">
                <el-button type="primary" @click="handleExecuteTest" :loading="testLoading">执 行</el-button>
                <el-button @click="testOpen = false">关 闭</el-button>
            </div>
        </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { 
  ArrowLeft, Setting, View, FolderChecked, Cellphone, Monitor,
  DocumentChecked, ArrowRight, FullScreen, Position, Document,
  ArrowDown, MagicStick, EditPen, Connection, CircleCheckFilled, 
  CircleCloseFilled, WarningFilled, CopyDocument
} from '@element-plus/icons-vue';
import { 
    getPageSource, savePageSource, listPageSource, 
    publishPageVersion, listPageVersions, rollbackPageVersion, 
    getNextVersion 
} from "@/api/lowCode/dynamicPage";
import { listModelTable } from "@/api/lowCode/model";
import { listDataService, batchAddDataService, getDataService, updateDataService, executeDataService } from "@/api/lowCode/dataService";
import { parseTime } from '@/utils/huidiandian';
import request from '@/utils/request';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const currentStep = ref(0);
const steps = ['需求概要', '需求分析', '代码编写', '组件开发', '前后端开发'];

// 关联数据服务
const associatedServices = ref([]);
const serviceLoading = ref(false);
const serviceTotal = ref(0);
const serviceQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: undefined
});

// 静态转动态向导
const wizardOpen = ref(false);
const currentWizardStep = ref(0);
const wizardSteps = ['静态数据转换', 'sql编写'];
const wizardContent = ref('');
const wizardVueCode = ref('');
const wizardJsonConfig = ref('');
const wizardSqlList = ref([]);

// 数据服务内嵌编辑/测试
const dataServiceOpen = ref(false);
const dataServiceTitle = ref("");
const isView = ref(false);
const dataServiceForm = ref({});
const dataServiceRules = {
    name: [{ required: true, message: "接口服务名称不能为空", trigger: "blur" }],
    code: [{ required: true, message: "服务编码不能为空", trigger: "blur" }],
    customSql: [{ required: true, message: "自定义SQL不能为空", trigger: "blur" }]
};

const testOpen = ref(false);
const testLoading = ref(false);
const testForm = reactive({
    name: '',
    code: '',
    method: 'GET',
    paramsStr: '{\n  "page": 1,\n  "perPage": 10\n}',
    response: ''
});

const wizardDefaultContent = [
    `1、静态数据转换说明：将页面中的 Hardcode 静态数据，转换为调用数据接口的动态绑定...`,
    `2、SQL 编写说明：根据页面需求，编写对应的后端查询 SQL 语句...`
];

watch(currentStep, (val) => {
  if (val === 3 && form.value.id) {
    handleServiceQuery();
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
  requirementAnalysis: '',
  vueSource: ''
});

const categoryOptions = ref([]);
const pageFuncOptions = ref([]);
const modelOptions = ref([]);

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
        await navigator.clipboard.writeText(text);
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
  getModelList();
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
  try {
    const res = await getPageSource(id);
    if (res.data) {
      form.value = { ...res.data };
      form.value.remark = res.data.remark || res.data.pageDescription;
    }
  } finally {
    loading.value = false;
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

/** 查询模型列表 */
function getModelList() {
  listModelTable({ page: 1, size: 100 }).then(response => {
    modelOptions.value = response.data.records || [];
  });
}

/** 保存 */
async function handleSave() {
  try {
    const res = await savePageSource(form.value);
    if (res.code === 200) {
        proxy.$modal.msgSuccess("保存成功");
        // 更新表单，获取可能产生的 ID
        if (res.data && res.data.id) {
            form.value.id = res.data.id;
        }
    }
  } catch (e) {
    console.error(e);
  }
}

/** 预览操作 */
function handlePreview(row) {
    const moduleName = row.modelTableName || 'default';
    const routePath = `/dynamic/${moduleName}/${row.pageCode}`;
    window.open(window.location.origin + routePath, "_blank");
}

/** 发布操作 */
async function handlePublish(row) {
    // 编译发布前先自动保存
    await handleSave();

    if (row.terminalType !== 'pc') {
        proxy.$modal.msgWarning("目前编译发布功能仅支持电脑端页面");
        return;
    }
    const moduleName = row.modelTableName || 'default';
    // 格式为 /dynamic/模块表名/页面名称 (对应低代码动态页规范)
    const routePath = `/dynamic/${moduleName}/${row.pageCode}`;

    publishForm.value = {
        pageCode: row.pageCode,
        versionNum: "", 
        routePath: routePath,
        terminalType: row.terminalType
    };
    publishOpen.value = true;
    getNextVersion({ pageCode: row.pageCode, terminalType: row.terminalType }).then(response => {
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
        templateId: '',
        columnId: '',
        dataId: '',
    }, (resultText) => {
        if (resultText) {
            form.value.pageDescription = resultText;
            proxy.$modal.msgSuccess("需求方案已优化");
        }
    });
}

/** 编写代码 */
function handleWriteCode() {
    if (!openAiDialog) return;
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

/** 提交发布 */
function submitPublish() {
    proxy.$refs["publishRef"].validate(valid => {
        if (valid) {
            publishing.value = true;
            publishPageVersion(publishForm.value).then(response => {
                proxy.$modal.msgSuccess("编译并发布成功！");
                publishOpen.value = false;
            }).finally(() => {
                publishing.value = false;
            });
        }
    });
}

/** 历史版本查看 */
function handleVersionHistory(row) {
    currentPageCode.value = row.pageCode;
    versionOpen.value = true;
    versionQueryParams.pageCode = row.pageCode;
    versionQueryParams.terminalType = row.terminalType;
    versionQueryParams.pageNum = 1; // Reset page number when opening history
    getVersionList();
}

/** 查询版本列表 */
function getVersionList() {
    versionLoading.value = true;
    listPageVersions(versionQueryParams).then(response => {
        versionList.value = response.data || [];
        versionTotal.value = response.total || 0;
    }).finally(() => {
        versionLoading.value = false;
    });
}

/** 回退版本 */
function handleRollback(row) {
    proxy.$modal.confirm(`确认要回退到版本 ${row.versionNum} 吗？`).then(() => {
        rollbackPageVersion({
            pageCode: row.pageCode,
            versionNum: row.versionNum,
            terminalType: row.terminalType
        }).then(() => {
            proxy.$modal.msgSuccess("版本切换成功");
            getVersionList();
        });
    });
}

/** 下一步 */
function handleNext() {
  if (currentStep.value < steps.length - 1) {
    currentStep.value++;
  }
}

/** 切换终端（PC/手机） */
async function handleTerminalSwitch() {
  const targetTerminal = form.value.terminalType === 'pc' ? 'mobile' : 'pc';
  const targetLabel = targetTerminal === 'mobile' ? '手机版' : '电脑端';
  
  proxy.$modal.loading(`正在切换到${targetLabel}...`);
  
  try {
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
      router.push(`/ai/write/${targetId}`);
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

/** 上一步 */
function handlePrev() {
  if (currentStep.value > 0) {
    currentStep.value--;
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

/** 修改数据服务 */
function handleEditService(row) {
    isView.value = false;
    dataServiceTitle.value = "修改数据服务";
    getDataService(row.id).then(res => {
        dataServiceForm.value = res.data;
        dataServiceOpen.value = true;
    });
}

/** 提交数据服务修改 */
function submitDataServiceForm() {
    proxy.$refs["dataServiceRef"].validate(valid => {
        if (valid) {
            updateDataService(dataServiceForm.value).then(response => {
                proxy.$modal.msgSuccess("修改成功");
                dataServiceOpen.value = false;
                getAssociatedServices();
            });
        }
    });
}

/** 测试数据服务 */
function handleTestService(row) {
    testForm.name = row.name;
    testForm.code = row.code;
    testForm.method = 'GET';
    testForm.paramsStr = '{\n  "page": 1,\n  "perPage": 10\n}';
    testForm.response = '';
    testOpen.value = true;
}

/** 执行接口测试 */
function handleExecuteTest() {
    let params = {};
    if (testForm.paramsStr) {
        try {
            params = JSON.parse(testForm.paramsStr);
        } catch (e) {
            proxy.$modal.msgError("JSON参数格式错误: " + e.message);
            return;
        }
    }
    testLoading.value = true;
    executeDataService(testForm.code, testForm.method, params).then(res => {
        testLoading.value = false;
        testForm.response = JSON.stringify(res, null, 2);
    }).catch(err => {
        testLoading.value = false;
        testForm.response = JSON.stringify(err, null, 2);
    });
}

/** 打开开发向导 */
function handleOpenDevWizard() {
    currentWizardStep.value = 0;
    wizardVueCode.value = '';
    wizardJsonConfig.value = '';
    wizardSqlList.value = [];
    wizardOpen.value = true;

    // 提示词：页面静态数据转动态
    request({
        url: '/ai/prompt/detail',
        method: 'get',
        params: { 
            id: '113', 
            nodeId: form.value.pageCategory || '', 
            moduleId: form.value.modelId || '', 
            templateId: form.value.id || '', 
            columnId: '', 
            dataId: '' 
        }
    }).then(res => {
        // 将获取到的提示词内容填充到向导第一步的文本框
        wizardContent.value = res.content;
    }).catch(e => {
        console.error("加载提示词失败", e);
        // 回退到默认说明
        wizardContent.value = wizardDefaultContent[0];
    });
}

/** 向导下一步 */
function handleWizardNext() {
    if (currentWizardStep.value === 0) {
        if (!wizardJsonConfig.value) {
            proxy.$modal.msgWarning("请粘贴 JSON 配置以便解析");
            return;
        }
        try {
            const list = JSON.parse(wizardJsonConfig.value);
            if (!Array.isArray(list)) {
                throw new Error("格式必须为 JSON 数组");
            }
            wizardSqlList.value = list;
            currentWizardStep.value++;
            wizardContent.value = wizardDefaultContent[currentWizardStep.value] || '';
        } catch (e) {
            proxy.$modal.msgError("JSON 解析失败: " + e.message);
        }
    } else if (currentWizardStep.value < wizardSteps.length - 1) {
        currentWizardStep.value++;
        wizardContent.value = wizardDefaultContent[currentWizardStep.value] || '';
    } else {
        // 完成向导，将更新后的 Vue 代码回填
        if (wizardVueCode.value) {
            form.value.vueSource = wizardVueCode.value;
        }
        
        // 补全属性并批量提交数据服务
        if (wizardSqlList.value && wizardSqlList.value.length > 0) {
            const finalData = wizardSqlList.value.map(item => ({
                ...item,
                status:0,
                type: '2', // 默认类型为 2 (自定义 SQL)
                pageId: form.value.id // 当前页面 ID
            }));

            batchAddDataService(finalData).then(response => {
                proxy.$modal.msgSuccess("配置已生成，并成功批量新增数据服务");
                wizardOpen.value = false;
                handleServiceQuery(); // 刷新数据服务列表
            }).catch(e => {
                proxy.$modal.msgError("批量新增失败: " + e.message);
            });
        } else {
            wizardOpen.value = false;
            proxy.$modal.msgWarning("由于没有解析到 SQL 配置，仅关闭向导");
        }
    }
}
</script>

<style scoped lang="scss">
.workbench-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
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
  box-shadow: 2px 0 8px rgba(0,0,0,0.03);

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
    
    .next-btn {
      background: #1d6edc;
      border-color: #1d6edc;
      
      .el-icon {
        margin-left: 5px;
      }
    }
  }

  /* 编辑器/内容区 */
  .main-editor {
    flex: 1;
    padding: 0 30px 30px;
    overflow-y: auto;

    .content-textarea {
      :deep(.el-textarea__inner) {
        border-radius: 8px;
        padding: 20px;
        font-size: 15px;
        line-height: 1.8;
        color: #333;
        border: 1px solid #e6e9f0;
        box-shadow: 0 2px 12px rgba(0,0,0,0.02);
        background-color: white;
        
        &:focus {
          border-color: #1d6edc;
          box-shadow: 0 0 0 3px rgba(29, 110, 220, 0.1);
        }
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
  }
}

/* 向导对话框样式 */
.wizard-dialog {
    :deep(.el-dialog__body) {
        padding: 0;
    }
}

.wizard-header {
    background-color: #f8f9fb;
    padding: 30px 40px;
    border-bottom: 1px solid #eef0f4;

    .wizard-steps {
        display: flex;
        justify-content: space-between;
        align-items: center;
        max-width: 800px;
        margin: 0 auto;

        .wizard-step-item {
            position: relative;
            display: flex;
            flex-direction: column;
            align-items: center;
            flex: 1;
            gap: 10px;

            .step-num {
                width: 32px;
                height: 32px;
                border-radius: 50%;
                background: white;
                border: 2px solid #dcdfe6;
                display: flex;
                align-items: center;
                justify-content: center;
                font-weight: bold;
                color: #909399;
                z-index: 2;
                transition: all 0.3s;
            }

            .step-text {
                font-size: 14px;
                color: #909399;
                transition: all 0.3s;
            }

            .step-line {
                position: absolute;
                top: 16px;
                left: calc(50% + 20px);
                right: calc(-50% + 20px);
                height: 2px;
                background: #ebedf0;
                z-index: 1;
            }

            &.active {
                .step-num {
                    border-color: #1d6edc;
                    color: #1d6edc;
                }
                .step-text {
                    color: #303133;
                }
                .step-line {
                    background: #1d6edc;
                }
            }

            &.current {
                .step-num {
                    background: #1d6edc;
                    color: white;
                }
                .step-text {
                    color: #1d6edc;
                    font-weight: bold;
                }
            }
        }
    }
}

.wizard-body {
    padding: 24px 40px;

    .step-indicator {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #1d6edc;
        font-weight: bold;
        font-size: 16px;
        margin-bottom: 20px;

        .el-icon {
            font-size: 18px;
        }
    }

    .box-label {
        font-size: 14px;
        color: #606266;
        margin-bottom: 12px;
        font-weight: 500;
        display: flex;
        justify-content: space-between;
        align-items: center;
    }

    .code-box {
        background-color: #f7f9ff;
        border: 1px solid #e1e8ff;
        border-radius: 8px;
        padding: 20px;
    }

    .question-box {
        background-color: #f7f9ff;
        border: 1px solid #e1e8ff;
        border-radius: 8px;
        padding: 20px;

        .wizard-textarea {
            :deep(.el-textarea__inner) {
                background-color: white;
                border-color: #dcdfe6;
                color: #333;
                font-size: 14px;
                line-height: 1.6;
                padding: 15px;

                &:focus {
                    border-color: #1d6edc;
                }
            }
        }
    }
}

.wizard-footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 20px 0;

    .footer-left {
        font-size: 14px;
        color: #909399;

        .highlight {
            color: #1d6edc;
            font-weight: bold;
        }
    }

    .footer-right {
        display: flex;
        gap: 12px;
    }
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .workbench-aside {
    width: 240px;
  }
}
</style>
