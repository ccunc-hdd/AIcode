<template>
  <div class="app-container training-detail-page">
    <!-- 页面Title -->
    <title>{{ pageTitle }}</title>
    <meta name="keywords" :content="pageKeywords" />
    <meta name="description" :content="pageDescription" />

    <!-- 主布局：左右两栏 -->
    <el-row :gutter="24" class="main-row">
      <!-- 左侧区域 (40%) -->
      <el-col :span="9" class="left-panel">
        <el-tabs v-model="leftActiveTab" type="card" class="panel-tabs">
          <!-- 页签一：培训班基本信息 -->
          <el-tab-pane label="基本信息" name="basicInfo">
            <div class="tab-content-wrapper">
              <el-form ref="basicInfoFormRef" :disabled="isView" :model="trainingClassForm" label-width="100px" class="basic-info-form">
                <el-form-item label="培训班名称" prop="className">
                  <el-input v-model="trainingClassForm.className" placeholder="请输入培训班名称" />
                </el-form-item>
                <el-form-item label="对象描述" prop="objectDesc">
                  <el-input v-model="trainingClassForm.objectDesc" type="textarea" :rows="2" placeholder="请输入对象描述" />
                </el-form-item>
                <el-form-item label="培训类型" prop="trainingType">
                  <el-select v-model="trainingClassForm.trainingType" placeholder="请选择培训类型" style="width: 100%">
                    <el-option v-for="item in trainingTypeOptions" :key="item.id" :label="item.name"
                      :value="String(item.id)" />
                  </el-select>
                </el-form-item>
                <el-form-item label="附件" prop="attachments">
                  <FileUpload v-model="trainingClassForm.attachments" />
                </el-form-item>
                <el-form-item label="培训班编号" prop="classCode">
                  <el-input v-model="trainingClassForm.classCode" readonly placeholder="自动生成" />
                </el-form-item>
                <el-form-item label="所属计划" prop="planId">
                  <el-select v-model="trainingClassForm.planId" placeholder="请选择所属计划" style="width: 100%" clearable>
                    <el-option v-for="item in planOptions" :key="item.id" :label="item.title || item.name"
                      :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="负责人" prop="personInCharge">
                  <el-input v-model="trainingClassForm.personInCharge" placeholder="请输入负责人" />
                </el-form-item>
                <el-form-item label="培训地点" prop="location">
                  <el-input v-model="trainingClassForm.location" placeholder="请输入培训地点" />
                </el-form-item>
                <el-form-item label="培训年度" prop="year">
                  <el-select v-model="trainingClassForm.year" placeholder="请选择培训年度" style="width: 100%">
                    <el-option v-for="item in yearOptions" :key="item.id" :label="item.name" :value="String(item.id)" />
                  </el-select>
                </el-form-item>
                <el-form-item label="审核状态" prop="auditStatus">
                  <el-select v-model="trainingClassForm.auditStatus" placeholder="请选择审核状态" style="width: 100%">
                    <el-option v-for="item in auditStatusOptions" :key="item.dictValue" :label="item.dictLabel"
                      :value="item.dictValue" />
                  </el-select>
                </el-form-item>
                <el-form-item label="开始日期" prop="startDate">
                  <el-date-picker v-model="trainingClassForm.startDate" type="date" placeholder="请选择开始日期"
                    format="YYYY-MM-DD" value-format="YYYY-MM-DD" style="width: 100%" />
                </el-form-item>
                <el-form-item label="结束日期" prop="endDate">
                  <el-date-picker v-model="trainingClassForm.endDate" type="date" placeholder="请选择结束日期"
                    format="YYYY-MM-DD" value-format="YYYY-MM-DD" style="width: 100%" />
                </el-form-item>
                <el-form-item label="名额" prop="quota">
                  <el-input-number v-model="trainingClassForm.quota" :min="0" style="width: 100%" />
                </el-form-item>
                <el-form-item label="已报名数" prop="registeredCount">
                  <el-input v-model="trainingClassForm.registeredCount" readonly />
                </el-form-item>
                <el-form-item label="已签到数" prop="checkedInCount">
                  <el-input v-model="trainingClassForm.checkedInCount" readonly />
                </el-form-item>
                <el-form-item label="内容简介" prop="contentIntro">
                  <Editor v-model="trainingClassForm.contentIntro" />
                </el-form-item>
                <el-form-item class="form-buttons">
                  <el-button v-if="!isView" type="primary" @click="handleSubmit">提交</el-button>
                  <el-button v-if="!isView" @click="handleSaveDraft">保存草稿</el-button>
                  <el-button @click="handleCancel">{{ isView ? '返回' : '取消' }}</el-button>
                </el-form-item>
              </el-form>
            </div>
          </el-tab-pane>

          <!-- 页签二：关联培训资料 -->
          <el-tab-pane label="培训资料" name="trainingMaterials">
            <div class="tab-content-wrapper">
              <div v-if="!isView" class="toolbar">
                <el-button type="primary" :icon="Plus" @click="openMaterialSelectDialog">添加资料</el-button>
              </div>
              <el-table :data="materialsList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="materialName" label="资料名称" show-overflow-tooltip />
                <el-table-column prop="materialType" label="资料类型" width="120">
                  <template #default="{ row }">
                    <DictTag :options="materialTypeOptions" :value="row.materialType" />
                  </template>
                </el-table-column>
                <el-table-column prop="author" label="作者" width="120" />
                <el-table-column prop="uploadDate" label="上传日期" width="120" />
                <el-table-column label="操作" :width="isView ? 100 : 180" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewMaterialDetail(row)">查看详情</el-button>
                    <el-button v-if="!isView" link type="danger" size="small" @click="removeMaterial(row)">移除关联</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <!-- 页签三：关联开班通知 -->
          <el-tab-pane label="开班通知" name="openingNotice">
            <div class="tab-content-wrapper">
              <div v-if="!isView" class="toolbar">
                <el-button type="primary" :icon="Plus" @click="openNoticeSelectDialog">添加通知</el-button>
              </div>
              <el-table :data="noticeList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="noticeTitle" label="标题" show-overflow-tooltip />
                <el-table-column prop="category" label="类别" width="120">
                  <template #default="{ row }">
                    <DictTag :options="noticeCategoryOptions" :value="row.category" />
                  </template>
                </el-table-column>
                <el-table-column prop="summary" label="摘要" show-overflow-tooltip />
                <el-table-column label="操作" :width="isView ? 100 : 180" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewNoticeDetail(row)">查看详情</el-button>
                    <el-button v-if="!isView" link type="danger" size="small" @click="removeNotice(row)">移除关联</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-col>

      <!-- 右侧区域 (60%) -->
      <el-col :span="15" class="right-panel">
        <el-tabs v-model="rightActiveTab" type="card" class="panel-tabs">
          <!-- 页签一：培训班报名学员 -->
          <el-tab-pane label="报名学员" name="enrolledStudents">
            <div class="tab-content-wrapper">
              <div v-if="!isView" class="toolbar">
                <el-button type="primary" :icon="Plus" @click="openStudentAddDialog">添加学员</el-button>
                <el-button type="success" :icon="Upload" @click="handleBatchImport">批量导入</el-button>
              </div>
              <el-table :data="studentList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="studentName" label="学员姓名" width="100" />
                <el-table-column prop="gender" label="性别" width="80">
                  <template #default="{ row }">
                    <DictTag :options="genderOptions" :value="row.gender" />
                  </template>
                </el-table-column>
                <el-table-column prop="workUnit" label="工作单位" show-overflow-tooltip />
                <el-table-column prop="registrationMethod" label="报名方式" width="100">
                  <template #default="{ row }">
                    <DictTag :options="registrationMethodOptions" :value="row.registrationMethod" />
                  </template>
                </el-table-column>
                <el-table-column prop="auditStatus" label="审核状态" width="100">
                  <template #default="{ row }">
                    <DictTag :options="auditStatusOptions" :value="row.auditStatus" />
                  </template>
                </el-table-column>
                <el-table-column prop="registrationTime" label="报名时间" width="120" />
                <el-table-column label="操作" :width="isView ? 80 : 120" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewStudentDetail(row)">查看</el-button>
                    <el-button v-if="!isView" link type="danger" size="small" @click="deleteStudent(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <!-- 页签二：签到记录 -->
          <el-tab-pane label="签到记录" name="checkInRecords">
            <div class="tab-content-wrapper">
              <div v-if="!isView" class="toolbar">
                <el-button type="primary" :icon="Edit" @click="openPaperCheckInDialog">纸质签到补录</el-button>
              </div>
              <el-table :data="checkInList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="studentName" label="学员姓名" width="100" />
                <el-table-column prop="checkInMethod" label="签到方式" width="120">
                  <template #default="{ row }">
                    <DictTag :options="checkInMethodOptions" :value="row.checkInMethod" />
                  </template>
                </el-table-column>
                <el-table-column prop="checkInTime" label="签到时间" width="160" />
                <el-table-column prop="checkInLocation" label="签到地点" show-overflow-tooltip />
                <el-table-column prop="checkInStatus" label="签到状态" width="100">
                  <template #default="{ row }">
                    <DictTag :options="checkInStatusOptions" :value="row.checkInStatus" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="100" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewCheckInDetail(row)">查看</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <!-- 页签三：培训班评价 -->
          <el-tab-pane label="培训班评价" name="classEvaluation">
            <div class="tab-content-wrapper">
              <div class="toolbar">
                <el-button type="primary" :icon="Download" @click="exportEvaluationData">导出评价</el-button>
              </div>
              <el-table :data="evaluationList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="studentName" label="学员姓名" width="100" />
                <el-table-column prop="overallEvaluation" label="总体评价" width="120">
                  <template #default="{ row }">
                    <DictTag :options="evaluationLevelOptions" :value="row.overallEvaluation" />
                  </template>
                </el-table-column>
                <el-table-column prop="evaluationTime" label="评价时间" width="120" />
                <el-table-column label="操作" width="100" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewEvaluationDetail(row)">查看</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <!-- 页签四：培训记录汇总 -->
          <el-tab-pane label="记录汇总" name="recordSummary">
            <div class="tab-content-wrapper">
              <div class="toolbar">
                <el-button type="primary" :icon="Refresh" @click="refreshRecordSummary">刷新同步</el-button>
              </div>
              <el-table :data="recordSummaryList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="studentName" label="学员姓名" width="100" />
                <el-table-column prop="trainingYear" label="培训年度" width="100" />
                <el-table-column prop="checkInStatus" label="签到状态" width="100">
                  <template #default="{ row }">
                    <DictTag :options="checkInStatusOptions" :value="row.checkInStatus" />
                  </template>
                </el-table-column>
                <el-table-column prop="score" label="评分" width="80" />
                <el-table-column prop="certificateStatus" label="证书状态" width="120">
                  <template #default="{ row }">
                    <DictTag :options="certificateStatusOptions" :value="row.certificateStatus" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="100" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="viewRecordSummaryDetail(row)">查看</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>

          <!-- 页签五：培训证书 -->
          <el-tab-pane label="培训证书" name="trainingCertificates">
            <div class="tab-content-wrapper">
              <div v-if="!isView" class="toolbar">
                <el-button type="primary" :icon="Plus" @click="openIssueCertificateDialog">发放证书</el-button>
              </div>
              <el-table :data="certificateList" height="calc(100% - 50px)" style="width: 100%">
                <el-table-column prop="certificateName" label="证书名称" show-overflow-tooltip />
                <el-table-column prop="studentName" label="学员姓名" width="100" />
                <el-table-column prop="certificateCode" label="证书编号" width="150" />
                <el-table-column prop="issueTime" label="发放时间" width="120" />
                <el-table-column prop="validityPeriod" label="有效期至" width="120" />
                <el-table-column label="操作" :width="isView ? 120 : 180" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="downloadCertificate(row)">下载</el-button>
                    <el-button link type="primary" size="small" @click="viewCertificateDetail(row)">查看</el-button>
                    <el-button v-if="!isView" link type="danger" size="small" @click="voidCertificate(row)">作废</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-col>
    </el-row>

    <!-- 模态窗口：资料选择 -->
    <el-dialog v-model="materialSelectDialogVisible" title="选择培训资料" width="90%" top="5vh" draggable>
      <i-frame v-if="materialSelectDialogVisible"
        :src="getFormPath() + '?noLayout=1&tableName=lc_pxzl&multiSelect=1'" />
      <template #footer>
        <el-button @click="materialSelectDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 模态窗口：通知选择 -->
    <el-dialog v-model="noticeSelectDialogVisible" title="选择开班通知" width="90%" top="5vh" draggable>
      <i-frame v-if="noticeSelectDialogVisible" :src="getFormPath() + '?noLayout=1&tableName=lc_kbtz&multiSelect=1'" />
      <template #footer>
        <el-button @click="noticeSelectDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 模态窗口：学员报名表单 -->
    <el-dialog v-model="studentAddDialogVisible" title="添加学员报名" width="90%" top="5vh" draggable>
      <DynamicRenderer 
        v-if="studentAddDialogVisible"
        :path="getAppPath('/dynamic/lc_xybm/pxbbmxqy_6077_1')" 
        mode="add"
        :projectId="currentClassId"
        @success="confirmStudentAdd"
      />
      <template #footer>
        <el-button @click="studentAddDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 模态窗口：纸质签到补录 -->
    <el-dialog v-model="paperCheckInDialogVisible" title="纸质签到补录" width="90%" top="5vh" draggable>
      <DynamicRenderer 
        v-if="paperCheckInDialogVisible"
        :path="getAppPath('/dynamic/lc_zzqdbl/zzqdblxqy_4411_1')" 
        mode="add"
        :projectId="currentClassId"
        @success="confirmPaperCheckIn"
      />
      <template #footer>
        <el-button @click="paperCheckInDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 模态窗口：证书发放 -->
    <el-dialog v-model="issueCertificateDialogVisible" title="发放培训证书" width="90%" top="5vh" draggable>
      <i-frame v-if="issueCertificateDialogVisible"
        :src="getFormPath() + '?noLayout=1&tableName=lc_pxzs&projectId=' + currentClassId" />
      <template #footer>
        <el-button @click="issueCertificateDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>


    <!-- 模态窗口：使用低代码动态渲染组件加载详情 -->
    <el-dialog v-model="detailDialogVisible" :title="currentDetailTitle" width="85%" top="5vh" draggable>
      <DynamicRenderer 
        v-if="detailDialogVisible && currentDetailPath" 
        :path="currentDetailPath" 
        mode="view" 
        :id="currentDetailId" 
        :key="currentDetailPath + '_' + currentDetailId"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Plus, Upload, Edit, Download, Refresh, View,
  User, Document, Bell, Check, Medal, Files
} from '@element-plus/icons-vue';
import request from '@/utils/request';
import useUserStore from '@/store/modules/user';
import Pagination from "@/components/Pagination";
import DictTag from "@/components/DictTag";
import FileUpload from "@/components/FileUpload";
import ImageUpload from "@/components/ImageUpload";
import ImagePreview from "@/components/ImagePreview";
import AudioUpload from "@/components/AudioUpload";
import VideoUpload from "@/components/VideoUpload";
import Editor from "@/components/Editor";
import RelatedField from "@/components/RelatedField";
import RightToolbar from "@/components/RightToolbar";
import Breadcrumb from "@/components/Breadcrumb";
import Hamburger from "@/components/Hamburger";
import TopNav from "@/components/TopNav";
import HeaderSearch from "@/components/HeaderSearch";
import Screenfull from "@/components/Screenfull";
import SizeSelect from "@/components/SizeSelect";
import SvgIcon from "@/components/SvgIcon";
import ThemePicker from "@/components/ThemePicker";
import DictData from "@/components/DictData";
import IconSelect from "@/components/IconSelect";
import Crontab from "@/components/Crontab";
import ParentView from "@/components/ParentView";
import iFrame from "@/components/iFrame";
const props = defineProps({
  mode: {
    type: String,
    default: ''
  },
  id: {
    type: [String, Number],
    default: ''
  }
});

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();
const userStore = useUserStore();

// 页面SEO信息
const pageTitle = ref('培训班详情 - XX省审计厅培训管理系统');
const pageKeywords = ref('培训班,培训管理,审计厅,培训详情,报名,签到,评价');
const pageDescription = ref('XX省审计厅培训管理系统培训班详情页面，用于集中处理和展示单个培训班的详细信息、报名学员、签到记录、评价反馈及证书发放情况。');

// 左侧页签激活状态
const leftActiveTab = ref('basicInfo');
// 右侧页签激活状态
const rightActiveTab = ref('enrolledStudents');
// Retrieve helper functions for parameters
const getClassIdFromAllSources = () => {
  let id = props.id || route.params.id || route.query.id;
  if (!id) {
    const urlParams = new URLSearchParams(window.location.search);
    id = urlParams.get('id');
  }
  if (!id) {
    const hash = window.location.hash;
    const hashIndex = hash.indexOf('?');
    if (hashIndex !== -1) {
      const hashParams = new URLSearchParams(hash.substring(hashIndex));
      id = hashParams.get('id');
    }
  }
  return id || '';
};

const getModeFromAllSources = (classId) => {
  let mode = props.mode || route.query.mode || route.params.mode;
  if (!mode) {
    const urlParams = new URLSearchParams(window.location.search);
    mode = urlParams.get('mode');
  }
  if (!mode) {
    const hash = window.location.hash;
    const hashIndex = hash.indexOf('?');
    if (hashIndex !== -1) {
      const hashParams = new URLSearchParams(hash.substring(hashIndex));
      mode = hashParams.get('mode');
    }
  }
  return mode || (classId ? 'edit' : 'add');
};

// Retrieve parameters with fallback to all sources
const currentClassId = ref(getClassIdFromAllSources());
const currentMode = ref(getModeFromAllSources(currentClassId.value));

// Mode computes
const isView = computed(() => currentMode.value === 'view');

// 培训班基本信息表单
const basicInfoFormRef = ref(null);
const trainingClassForm = reactive({
  id: '',
  className: '',
  objectDesc: '',
  trainingType: '',
  attachments: [],
  classCode: '',
  planId: '',
  planName: '',
  personInCharge: '',
  location: '',
  year: '',
  auditStatus: 'pending',
  startDate: '',
  endDate: '',
  quota: 0,
  registeredCount: 0,
  checkedInCount: 0,
  contentIntro: ''
});

// 分类选项数据
const trainingTypeOptions = ref([]);
const yearOptions = ref([]);
const planOptions = ref([]);
const materialTypeOptions = ref([]);
const noticeCategoryOptions = ref([]);
const genderOptions = ref([]);
const registrationMethodOptions = ref([]);
const auditStatusOptions = ref([]);
const checkInMethodOptions = ref([]);
const checkInStatusOptions = ref([]);
const evaluationLevelOptions = ref([]);
const certificateStatusOptions = ref([]);

// 左侧面板数据
const materialsList = ref([]);
const noticeList = ref([]);

// 右侧面板数据
const studentList = ref([]);
const checkInList = ref([]);
const evaluationList = ref([]);
const recordSummaryList = ref([]);
const certificateList = ref([]);

// 模态窗口控制
const materialSelectDialogVisible = ref(false);
const noticeSelectDialogVisible = ref(false);
const studentAddDialogVisible = ref(false);
const paperCheckInDialogVisible = ref(false);
const issueCertificateDialogVisible = ref(false);
const detailDialogVisible = ref(false);
const currentDetailTitle = ref('');
const currentDetailUrl = ref('');
const currentDetailPath = ref('');
const currentDetailId = ref('');

// 分页参数
const studentPagination = reactive({
  page: 1,
  perPage: 10,
  total: 0
});

// 获取表单路径的方法
const getFormPath = () => {
  const tableName = ref('');
  const path = `/dynamic/${tableName.value}/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`;
  }
  return `/main${path}`;
};

// 获取包含多应用前缀的路径
const getAppPath = (path) => {
  if (!path || typeof path !== 'string') return path;
  if (path.startsWith('http') || path.startsWith('//')) {
    return path;
  }
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) {
    const normalizedPath = path.startsWith('/') ? path : '/' + path;
    return `/app/${appId}${normalizedPath}`;
  }
  return path;
};

// 加载分类数据
const loadCategoryOptions = async (categoryType, optionsRef) => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType }
    });
    if (res.code === 200) {
      optionsRef.value = res.data?.[0]?.children || res.data || [];
    }
  } catch (error) {
    console.error(`加载分类数据失败 ${categoryType}:`, error);
  }
};

// 加载培训计划列表
const loadPlanOptions = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/get_training_plan_list_0001',
      method: 'get'
    });
    if (res.code === 200) {
      planOptions.value = res.data || [];
    }
  } catch (error) {
    console.error('加载培训计划列表失败:', error);
  }
};

// 加载培训班基本信息
const loadTrainingClassInfo = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_training_class_info_8372',
      method: 'get',
      params: { id: classId }
    });
    if (res.code === 200 && res.data?.[0]) {
      const data = res.data[0];
      trainingClassForm.id = data.id || classId;
      trainingClassForm.className = data.className || '';
      trainingClassForm.objectDesc = data.objectDesc || '';
      trainingClassForm.trainingType = String(data.trainingType || '');
      trainingClassForm.attachments = data.attachments ? (typeof data.attachments === 'string' ? JSON.parse(data.attachments) : data.attachments) : [];
      trainingClassForm.classCode = data.classCode || '';
      trainingClassForm.planId = data.planId || '';
      trainingClassForm.planName = data.planName || '';
      trainingClassForm.personInCharge = data.personInCharge || '';
      trainingClassForm.location = data.location || '';
      trainingClassForm.year = String(data.year || '');
      trainingClassForm.auditStatus = data.auditStatus || 'pending';
      trainingClassForm.startDate = data.startDate || '';
      trainingClassForm.endDate = data.endDate || '';
      trainingClassForm.quota = data.quota || 0;
      trainingClassForm.registeredCount = data.registeredCount || 0;
      trainingClassForm.contentIntro = data.contentIntro || '';
    }
  } catch (error) {
    console.error('加载培训班信息失败:', error);
    ElMessage.error('加载培训班信息失败');
  }
};

// 加载已签到数
const loadCheckedInCount = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_checkedin_count_4821',
      method: 'get',
      params: { pxbid: classId }
    });
    if (res.code === 200 && res.data?.[0]) {
      trainingClassForm.checkedInCount = res.data[0].checkedInCount || 0;
    }
  } catch (error) {
    console.error('加载已签到数失败:', error);
  }
};

// 加载培训资料列表
const loadMaterialsList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_training_materials_7394',
      method: 'get',
      params: { classId }
    });
    if (res.code === 200) {
      materialsList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载培训资料列表失败:', error);
  }
};

// 加载开班通知列表
const loadNoticeList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_opening_notices_2156',
      method: 'get',
      params: { classId }
    });
    if (res.code === 200) {
      noticeList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载开班通知列表失败:', error);
  }
};

// 加载报名学员列表
const loadStudentList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_enrolled_students_5683',
      method: 'get',
      params: {
        projectId: classId,
        page: studentPagination.page,
        perPage: studentPagination.perPage
      }
    });
    if (res.code === 200) {
      studentList.value = res.rows || res.data || [];
      studentPagination.total = res.total || (res.rows ? res.rows.length : 0);
    }
  } catch (error) {
    console.error('加载报名学员列表失败:', error);
  }
};

// 加载签到记录列表
const loadCheckInList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_checkin_records_3947',
      method: 'get',
      params: { pxbid: classId }
    });
    if (res.code === 200) {
      checkInList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载签到记录列表失败:', error);
  }
};

// 加载评价列表
const loadEvaluationList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_class_evaluations_1829',
      method: 'get',
      params: { projectId: classId }
    });
    if (res.code === 200) {
      evaluationList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载评价列表失败:', error);
  }
};

// 加载记录汇总列表
const loadRecordSummaryList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_record_summary_7265',
      method: 'get',
      params: { projectId: classId }
    });
    if (res.code === 200) {
      recordSummaryList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载记录汇总列表失败:', error);
  }
};

// 加载证书列表
const loadCertificateList = async (classId) => {
  if (!classId) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_training_certificates_4501',
      method: 'get',
      params: { projectId: classId }
    });
    if (res.code === 200) {
      certificateList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载证书列表失败:', error);
  }
};

// 加载所有数据
const loadAllData = async (classId) => {
  await Promise.all([
    loadTrainingClassInfo(classId),
    loadCheckedInCount(classId),
    loadMaterialsList(classId),
    loadNoticeList(classId),
    loadStudentList(classId),
    loadCheckInList(classId),
    loadEvaluationList(classId),
    loadRecordSummaryList(classId),
    loadCertificateList(classId)
  ]);
};

// 左侧基本信息操作
const handleSubmit = async () => {
  try {
    const id = trainingClassForm.id || currentClassId.value;
    const res = await request({
      url: id ? `/lowCode/data/lc_pxxm/${id}` : '/lowCode/data/lc_pxxm',
      method: id ? 'put' : 'post',
      data: {
        title: trainingClassForm.className,
        summary: trainingClassForm.objectDesc,
        category_id: trainingClassForm.trainingType,
        attachment: typeof trainingClassForm.attachments === 'object' ? JSON.stringify(trainingClassForm.attachments) : trainingClassForm.attachments,
        plan_id: trainingClassForm.planId,
        fzr: trainingClassForm.personInCharge,
        pxdd: trainingClassForm.location,
        pxnd: trainingClassForm.year,
        shzt: trainingClassForm.auditStatus,
        ksrq: trainingClassForm.startDate,
        jsrq: trainingClassForm.endDate,
        me: trainingClassForm.quota,
        pxnrjj: trainingClassForm.contentIntro
      }
    });
    if (res.code === 200) {
      ElMessage.success('提交成功');
      let newId = null;
      if (res.data) {
        if (typeof res.data === 'object') {
          newId = res.data.id;
        } else {
          newId = res.data;
        }
      }
      if (newId) {
        trainingClassForm.id = newId;
        currentClassId.value = newId;
      }
      await loadAllData(currentClassId.value);
    } else {
      ElMessage.error(res.msg || '提交失败');
    }
  } catch (error) {
    console.error('提交失败:', error);
    ElMessage.error('提交失败，请重试');
  }
};

const handleSaveDraft = async () => {
  try {
    const id = trainingClassForm.id || currentClassId.value;
    const res = await request({
      url: id ? `/lowCode/data/lc_pxxm/${id}` : '/lowCode/data/lc_pxxm',
      method: id ? 'put' : 'post',
      data: {
        title: trainingClassForm.className,
        summary: trainingClassForm.objectDesc,
        category_id: trainingClassForm.trainingType,
        attachment: typeof trainingClassForm.attachments === 'object' ? JSON.stringify(trainingClassForm.attachments) : trainingClassForm.attachments,
        plan_id: trainingClassForm.planId,
        fzr: trainingClassForm.personInCharge,
        pxdd: trainingClassForm.location,
        pxnd: trainingClassForm.year,
        shzt: trainingClassForm.auditStatus,
        ksrq: trainingClassForm.startDate,
        jsrq: trainingClassForm.endDate,
        me: trainingClassForm.quota,
        pxnrjj: trainingClassForm.contentIntro
      }
    });
    if (res.code === 200) {
      ElMessage.success('草稿保存成功');
      let newId = null;
      if (res.data) {
        if (typeof res.data === 'object') {
          newId = res.data.id;
        } else {
          newId = res.data;
        }
      }
      if (newId) {
        trainingClassForm.id = newId;
        currentClassId.value = newId;
      }
      await loadAllData(currentClassId.value);
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    console.error('保存草稿失败:', error);
    ElMessage.error('保存草稿失败，请重试');
  }
};

const handleCancel = () => {
  router.back();
};

// 左侧培训资料操作
const openMaterialSelectDialog = () => {
  materialSelectDialogVisible.value = true;
};

const confirmMaterialSelection = async () => {
  materialSelectDialogVisible.value = false;
  ElMessage.success('资料关联成功');
  await loadMaterialsList(currentClassId.value);
};

const viewMaterialDetail = (row) => {
  currentDetailTitle.value = '培训资料详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_pxzl/pxzlxqy_9502_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

const removeMaterial = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要移除资料 "${row.materialName}" 的关联吗？`, '提示', { type: 'warning' });
    const res = await request({
      url: `/lowCode/data/lc_pxzm/${currentClassId.value}`,
      method: 'put',
      data: {
        id: currentClassId.value,
        materialRemoveId: row.id
      }
    });
    ElMessage.success('移除成功');
    await loadMaterialsList(currentClassId.value);
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除关联失败:', error);
      ElMessage.error('移除关联失败');
    }
  }
};

// 左侧开班通知操作
const openNoticeSelectDialog = () => {
  noticeSelectDialogVisible.value = true;
};

const confirmNoticeSelection = async () => {
  noticeSelectDialogVisible.value = false;
  ElMessage.success('通知关联成功');
  await loadNoticeList(currentClassId.value);
};

const viewNoticeDetail = (row) => {
  currentDetailTitle.value = '开班通知详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_kbtz/kbtzxqy_865_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

const removeNotice = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要移除通知 "${row.noticeTitle}" 的关联吗？`, '提示', { type: 'warning' });
    const res = await request({
      url: `/lowCode/data/lc_pxxm/${currentClassId.value}`,
      method: 'put',
      data: {
        id: currentClassId.value,
        noticeRemoveId: row.id
      }
    });
    ElMessage.success('移除成功');
    await loadNoticeList(currentClassId.value);
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除关联失败:', error);
      ElMessage.error('移除关联失败');
    }
  }
};

// 右侧报名学员操作
const openStudentAddDialog = () => {
  studentAddDialogVisible.value = true;
};

const confirmStudentAdd = async () => {
  studentAddDialogVisible.value = false;
  ElMessage.success('学员添加成功');
  await loadStudentList(currentClassId.value);
};

const handleBatchImport = () => {
  if (proxy) {
    proxy.download('/lowCode/data/lc_xybm/import', {}, '培训班报名导入模板.xlsx');
  }
  ElMessage.info('请下载导入模板，按格式填写后上传');
};

const viewStudentDetail = (row) => {
  currentDetailTitle.value = '学员报名详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_xybm/pxbbmxqy_6077_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

const deleteStudent = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除学员 "${row.studentName}" 的报名记录吗？`, '提示', { type: 'warning' });
    const res = await request({
      url: `/lowCode/data/lc_xybm/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      await loadStudentList(currentClassId.value);
    } else {
      ElMessage.error(res.msg || '删除失败');
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除学员失败:', error);
      ElMessage.error('删除失败，请重试');
    }
  }
};

// 右侧签到记录操作
const openPaperCheckInDialog = () => {
  paperCheckInDialogVisible.value = true;
};

const confirmPaperCheckIn = async () => {
  paperCheckInDialogVisible.value = false;
  ElMessage.success('纸质签到补录成功');
  await loadCheckInList(currentClassId.value);
  await loadCheckedInCount(currentClassId.value);
};

const viewCheckInDetail = (row) => {
  currentDetailTitle.value = '签到记录详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_xsqd/xsqdxqy_0001');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

// 右侧评价操作
const exportEvaluationData = () => {
  if (proxy) {
    proxy.download('/lowCode/data/lc_pxxmpj/export', { projectId: currentClassId.value }, '培训班评价数据.xlsx');
  }
  ElMessage.success('评价数据导出任务已启动，请前往下载中心查看');
};

const viewEvaluationDetail = (row) => {
  currentDetailTitle.value = '培训班评价详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_pxxmpj/pxbpjxqy_4378_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

// 右侧记录汇总操作
const refreshRecordSummary = async () => {
  ElMessage.info('正在从培训记录汇总模块同步最新数据...');
  await loadRecordSummaryList(currentClassId.value);
  ElMessage.success('数据同步完成');
};

const viewRecordSummaryDetail = (row) => {
  currentDetailTitle.value = '培训记录汇总详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_pxjlhz/pxjlhzxqy_1206_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

// 右侧证书操作
const openIssueCertificateDialog = () => {
  issueCertificateDialogVisible.value = true;
};

const confirmIssueCertificate = async () => {
  issueCertificateDialogVisible.value = false;
  ElMessage.success('证书发放成功');
  await loadCertificateList(currentClassId.value);
};

const downloadCertificate = (row) => {
  if (row.attachment) {
    window.open(row.attachment, '_blank');
  } else {
    ElMessage.warning('暂无可下载的证书文件');
  }
};

const viewCertificateDetail = (row) => {
  currentDetailTitle.value = '培训证书详情';
  currentDetailPath.value = getAppPath('/dynamic/lc_pxzs/pxzsxqy_4306_1');
  currentDetailId.value = row.id;
  detailDialogVisible.value = true;
};

const voidCertificate = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要将证书 "${row.certificateName}" (${row.certificateCode}) 作废吗？此操作不可恢复。`, '警告', { type: 'error' });
    const res = await request({
      url: `/lowCode/data/lc_pxzs/${row.id}`,
      method: 'put',
      data: {
        category_id: 'voided'
      }
    });
    if (res.code === 200) {
      ElMessage.success('证书已作废');
      await loadCertificateList(currentClassId.value);
    } else {
      ElMessage.error(res.msg || '作废失败');
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('作废证书失败:', error);
      ElMessage.error('作废失败，请重试');
    }
  }
};

// Watch for props changes to support dynamic data loading
watch(() => props.id, (newVal) => {
  currentClassId.value = newVal || getClassIdFromAllSources();
  if (currentClassId.value) {
    loadAllData(currentClassId.value);
  } else {
    resetFormData();
  }
});

watch(() => props.mode, (newVal) => {
  currentMode.value = newVal || getModeFromAllSources(currentClassId.value);
});

// Reset form data helper
const resetFormData = () => {
  Object.assign(trainingClassForm, {
    id: '',
    className: '',
    objectDesc: '',
    trainingType: '',
    attachments: [],
    classCode: '',
    planId: '',
    planName: '',
    personInCharge: '',
    location: '',
    year: '',
    auditStatus: 'pending',
    startDate: '',
    endDate: '',
    quota: 0,
    registeredCount: 0,
    checkedInCount: 0,
    contentIntro: ''
  });
  materialsList.value = [];
  noticeList.value = [];
  studentList.value = [];
  checkInList.value = [];
  evaluationList.value = [];
  recordSummaryList.value = [];
  certificateList.value = [];
};

// 页面加载初始化
onMounted(async () => {
  console.log('加载数据的 classId:', currentClassId.value);
  
  // 无条件加载所有下拉选项，避免新增模式下基础表单下拉框为空
  await Promise.all([
    loadCategoryOptions('lc_pxxm_category_id', trainingTypeOptions),
    loadCategoryOptions('lc_pxxm_pxnd', yearOptions),
    loadCategoryOptions('lc_pxzl_category_id', materialTypeOptions),
    loadCategoryOptions('lc_kbtz_category_id', noticeCategoryOptions),
    loadCategoryOptions('lc_xybm_category_id', genderOptions),
    loadCategoryOptions('lc_xybm_baoming_fangshi', registrationMethodOptions),
    loadCategoryOptions('lc_xybm_shenhe_zhuangtai', auditStatusOptions),
    loadCategoryOptions('lc_xsqd_category_id', checkInMethodOptions),
    loadCategoryOptions('lc_pxjlhz_qdzt', checkInStatusOptions),
    loadCategoryOptions('lc_pxxmpj_category_id', evaluationLevelOptions),
    loadCategoryOptions('lc_pxzs_category_id', certificateStatusOptions),
    loadPlanOptions()
  ]);

  // 如果有 id 才去加载关联的子业务列表数据
  if (currentClassId.value) {
    await loadAllData(currentClassId.value);
  }
});
</script>

<style lang="scss" scoped>
.training-detail-page {
  height: 100%;
  background-color: #f0f2f5;
  padding: 16px;
  box-sizing: border-box;

  .main-row {
    height: calc(100% - 32px);
    margin: 0 !important;

    .el-col {
      height: 100%;
      display: flex;
      flex-direction: column;
    }
  }

  .left-panel,
  .right-panel {
    background-color: #fff;
    border-radius: 4px;
    box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
    overflow: hidden;
  }

  .panel-tabs {
    height: 100%;
    display: flex;
    flex-direction: column;

    :deep(.el-tabs__header) {
      margin-bottom: 0;
      padding: 0 16px;
      background-color: #fafafa;
      border-bottom: 1px solid #e4e7ed;
    }

    :deep(.el-tabs__nav-wrap) {
      &::after {
        height: 0;
      }
    }

    :deep(.el-tabs__item) {
      height: 40px;
      line-height: 40px;
      font-size: 14px;

      &.is-active {
        font-weight: bold;
      }
    }

    :deep(.el-tabs__content) {
      flex: 1;
      overflow: hidden;
      padding: 0;
    }

    .tab-content-wrapper {
      height: 100%;
      display: flex;
      flex-direction: column;
      padding: 16px;
      box-sizing: border-box;

      .toolbar {
        margin-bottom: 12px;
        flex-shrink: 0;
      }

      .el-form.basic-info-form {
        height: 100%;
        overflow-y: auto;
        padding-right: 10px;
        scrollbar-width: thin;

        &::-webkit-scrollbar {
          width: 6px;
        }

        &::-webkit-scrollbar-thumb {
          background-color: #dcdfe6;
          border-radius: 3px;
        }

        .form-buttons {
          position: sticky;
          bottom: 0;
          background-color: #fff;
          padding-top: 10px;
          border-top: 1px solid #eee;
        }
      }

      .el-table {
        flex: 1;
        overflow: hidden;
        scrollbar-width: thin;

        &::-webkit-scrollbar {
          width: 6px;
          height: 6px;
        }

        &::-webkit-scrollbar-thumb {
          background-color: #dcdfe6;
          border-radius: 3px;
        }
      }
    }
  }

  :deep(.el-icon) {
    vertical-align: middle;
  }
}

:global(html),
:global(body) {
  scrollbar-width: thin;
}

:global(::-webkit-scrollbar) {
  width: 8px;
  height: 8px;
}

:global(::-webkit-scrollbar-thumb) {
  background-color: #c0c4cc;
  border-radius: 4px;
}

:global(::-webkit-scrollbar-track) {
  background-color: #f5f7fa;
}
</style>