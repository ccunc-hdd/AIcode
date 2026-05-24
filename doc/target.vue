<template>
  <div class="person-detail-container">
    <el-tabs v-model="activeTab" class="detail-tabs" @tab-change="handleTabChange">
      <!-- 人员基本信息页签 -->
      <el-tab-pane label="人员基本信息" name="basic">
        <div class="tab-content">
          <!-- 基础信息分组 -->
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-user section-icon"></i>
              <span class="section-title">基础信息</span>
            </div>
            <div class="section-body">
              <div class="basic-info-grid">
                <div class="basic-info-left">
                  <el-form-item label="人员姓名">
                    <el-input v-model="formData.name" placeholder="请输入人员姓名" />
                  </el-form-item>
                  <el-form-item label="工号编码">
                    <el-input v-model="formData.employeeCode" placeholder="请输入工号编码" />
                  </el-form-item>
                  <el-form-item label="性别">
                    <el-select v-model="formData.gender" placeholder="请选择性别" clearable>
                      <el-option
                        v-for="item in genderOptions"
                        :key="item.id"
                        :label="item.name"
                        :value="item.id"
                      />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="出生日期">
                    <el-date-picker
                      v-model="formData.birthDate"
                      type="date"
                      placeholder="选择日期"
                      format="YYYY-MM-DD"
                      value-format="YYYY-MM-DD"
                    />
                  </el-form-item>
                  <el-form-item label="所属部门">
                    <el-tree-select
                      v-model="formData.department"
                      :data="departmentOptions"
                      placeholder="请选择所属部门"
                      check-strictly
                      :props="{ label: 'label', value: 'id', children: 'children' }"
                    />
                  </el-form-item>
                </div>
                <div class="basic-info-right">
                  <el-form-item label="人员照片">
                    <div class="photo-upload-area">
                      <ImageUpload
                        v-model="formData.photo"
                        :limit="1"
                        :fileSize="5"
                        accept=".jpg,.jpeg,.png"
                      />
                    </div>
                  </el-form-item>
                </div>
              </div>
            </div>
          </div>

          <!-- 职业信息分组 -->
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-briefcase section-icon"></i>
              <span class="section-title">职业信息</span>
            </div>
            <div class="section-body">
              <div class="career-info-grid">
                <div class="career-field-row">
                  <el-form-item label="入职日期">
                    <el-date-picker
                      v-model="formData.entryDate"
                      type="date"
                      placeholder="选择日期"
                      format="YYYY-MM-DD"
                      value-format="YYYY-MM-DD"
                    />
                  </el-form-item>
                  <el-form-item label="职位岗位">
                    <el-input v-model="formData.position" placeholder="请输入职位岗位" />
                  </el-form-item>
                  <el-form-item label="职级等级">
                    <el-select v-model="formData.rankLevel" placeholder="请选择职级" clearable>
                      <el-option
                        v-for="item in rankLevelOptions"
                        :key="item.id"
                        :label="item.name"
                        :value="item.id"
                      />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="工作城市">
                    <el-input v-model="formData.workCity" placeholder="请输入工作城市" />
                  </el-form-item>
                </div>
                <div class="career-field-row">
                  <el-form-item label="学历">
                    <el-select v-model="formData.education" placeholder="请选择学历" clearable>
                      <el-option
                        v-for="item in educationOptions"
                        :key="item.id"
                        :label="item.name"
                        :value="item.id"
                      />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="毕业院校">
                    <el-input v-model="formData.school" placeholder="请输入毕业院校" />
                  </el-form-item>
                  <el-form-item label="专业">
                    <el-input v-model="formData.major" placeholder="请输入专业" />
                  </el-form-item>
                </div>
                <el-form-item label="岗位职责" class="full-width">
                  <RelatedField
                    v-model="formData.jobResponsibilities"
                    placeholder="请选择岗位职责"
                    :table-name="'lc_gwzz'"
                    :multiple="true"
                    @callback="handleJobResponsibilityCallback"
                  />
                </el-form-item>
              </div>
            </div>
          </div>

          <!-- 联系信息分组 -->
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-address-book section-icon"></i>
              <span class="section-title">联系信息</span>
            </div>
            <div class="section-body">
              <div class="contact-info-grid">
                <el-form-item label="手机号码">
                  <el-input v-model="formData.phone" placeholder="请输入手机号码" />
                </el-form-item>
                <el-form-item label="电子邮箱">
                  <el-input v-model="formData.email" placeholder="请输入电子邮箱" />
                </el-form-item>
                <el-form-item label="紧急联系人">
                  <el-input v-model="formData.emergencyContact" placeholder="请输入紧急联系人" />
                </el-form-item>
                <el-form-item label="紧急电话">
                  <el-input v-model="formData.emergencyPhone" placeholder="请输入紧急电话" />
                </el-form-item>
                <el-form-item label="备注" class="full-width">
                  <el-input
                    v-model="formData.remark"
                    type="textarea"
                    :rows="3"
                    placeholder="请输入备注信息"
                  />
                </el-form-item>
                <el-form-item label="附件" class="full-width">
                  <FileUpload v-model="formData.attachments" :limit="10" />
                </el-form-item>
              </div>
            </div>
          </div>

          <!-- 底部按钮 -->
          <div class="form-footer" v-if="props.mode !== 'view'">
            <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
              <i class="fas fa-save"></i> 提交
            </el-button>
            <el-button @click="handleReset">
              <i class="fas fa-undo"></i> 重置
            </el-button>
          </div>
        </div>
      </el-tab-pane>

      <!-- 岗位职责页签 -->
      <el-tab-pane label="岗位职责" name="responsibility">
        <div class="tab-content">
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-tasks section-icon"></i>
              <span class="section-title">岗位职责列表</span>
              <el-button type="primary" size="small" class="header-action" @click="handleAddResponsibility">
                <i class="fas fa-plus"></i> 添加
              </el-button>
            </div>
            <div class="section-body">
              <el-table :data="responsibilityList" style="width: 100%" v-loading="responsibilityLoading">
                <el-table-column prop="jobName" label="岗位名称" />
                <el-table-column prop="jobCode" label="岗位编码" />
                <el-table-column prop="jobLevel" label="岗位层级">
                  <template #default="{ row }">
                    <DictTag :value="row.jobLevel" :options="jobLevelOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="jobCategory" label="岗位类别">
                  <template #default="{ row }">
                    <DictTag :value="row.jobCategory" :options="jobCategoryOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="department" label="所属部门" />
                <el-table-column label="操作" width="200" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="handleViewResponsibility(row)">查看详情</el-button>
                    <el-button link type="primary" @click="handleEditResponsibility(row)">编辑</el-button>
                    <el-button link type="danger" @click="handleDeleteResponsibility(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 任务管理页签 -->
      <el-tab-pane label="任务管理" name="task">
        <div class="tab-content">
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-list-check section-icon"></i>
              <span class="section-title">任务列表</span>
              <el-button type="primary" size="small" class="header-action" @click="handleAddTask">
                <i class="fas fa-plus"></i> 添加任务
              </el-button>
            </div>
            <div class="section-body">
              <el-table :data="taskList" style="width: 100%" v-loading="taskLoading">
                <el-table-column prop="taskName" label="任务名称" />
                <el-table-column prop="priority" label="优先级">
                  <template #default="{ row }">
                    <DictTag :value="row.priority" :options="priorityOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="taskType" label="任务类型">
                  <template #default="{ row }">
                    <DictTag :value="row.taskType" :options="taskTypeOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="planStart" label="计划开始" />
                <el-table-column prop="planEnd" label="计划结束" />
                <el-table-column prop="progress" label="完成进度">
                  <template #default="{ row }">
                    <el-progress :percentage="row.progress || 0" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="200" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="handleViewTask(row)">查看详情</el-button>
                    <el-button link type="primary" @click="handleEditTask(row)">编辑</el-button>
                    <el-button link type="danger" @click="handleDeleteTask(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 工作日程页签 -->
      <el-tab-pane label="工作日程" name="schedule">
        <div class="tab-content">
          <div class="section-block">
            <div class="section-header">
              <i class="fas fa-calendar-alt section-icon"></i>
              <span class="section-title">日程列表</span>
              <el-button type="primary" size="small" class="header-action" @click="handleAddSchedule">
                <i class="fas fa-plus"></i> 添加日程
              </el-button>
            </div>
            <div class="section-body">
              <el-table :data="scheduleList" style="width: 100%" v-loading="scheduleLoading">
                <el-table-column prop="title" label="日程标题" />
                <el-table-column prop="scheduleType" label="日程类型">
                  <template #default="{ row }">
                    <DictTag :value="row.scheduleType" :options="scheduleTypeOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="startTime" label="开始时间" />
                <el-table-column prop="endTime" label="结束时间" />
                <el-table-column prop="location" label="地点位置" />
                <el-table-column label="操作" width="200" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="handleViewSchedule(row)">查看详情</el-button>
                    <el-button link type="primary" @click="handleEditSchedule(row)">编辑</el-button>
                    <el-button link type="danger" @click="handleDeleteSchedule(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 模态窗口 - 使用 dynamic-renderer -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      :close-on-click-modal="false"
      class="detail-dialog"
      @closed="handleDialogClosed"
    >
      <dynamic-renderer
        v-if="dialogVisible && formPath"
        :path="formPath"
        :mode="formMode"
        :id="formId"
        @success="handleFormSuccess"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import Pagination from '@/components/Pagination';
import DictTag from '@/components/DictTag';
import FileUpload from '@/components/FileUpload';
import ImageUpload from '@/components/ImageUpload';
import ImagePreview from '@/components/ImagePreview';
import RelatedField from '@/components/RelatedField';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const props = defineProps({
  id: {
    type: [String, Number],
    default: ''
  },
  mode: {
    type: String,
    default: 'view'
  }
});

const activeTab = ref('basic');
const submitLoading = ref(false);
const dialogVisible = ref(false);
const dialogTitle = ref('');
const formPath = ref('');
const formMode = ref('view');
const formId = ref('');

const formData = reactive({
  name: '',
  employeeCode: '',
  gender: '',
  birthDate: '',
  department: '',
  photo: '',
  entryDate: '',
  position: '',
  rankLevel: '',
  workCity: '',
  education: '',
  school: '',
  major: '',
  jobResponsibilities: '',
  phone: '',
  email: '',
  emergencyContact: '',
  emergencyPhone: '',
  remark: '',
  attachments: ''
});

const originalFormData = ref({});

const departmentOptions = ref([]);

const genderOptions = ref([]);
const rankLevelOptions = ref([]);
const educationOptions = ref([]);
const jobLevelOptions = ref([]);
const jobCategoryOptions = ref([]);
const priorityOptions = ref([]);
const taskTypeOptions = ref([]);
const scheduleTypeOptions = ref([]);

const responsibilityLoading = ref(false);
const taskLoading = ref(false);
const scheduleLoading = ref(false);

const responsibilityList = ref([]);
const taskList = ref([]);
const scheduleList = ref([]);

const personId = computed(() => props.id || route.query.id || '');

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`;
  }
  return `/main${path}`;
};

const getFormPath = (tableName) => {
  return getRoutePath(`/dynamic/${tableName}/form`);
};

const fetchCategoryOptions = async (categoryType) => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType }
    });
    if (res.code === 200 && res.data) {
      const children = res.data?.[0]?.children || res.data || [];
      return children.map(item => ({
        id: item.id,
        name: item.name
      }));
    }
    return [];
  } catch (error) {
    console.error(`获取分类选项失败 [${categoryType}]:`, error);
    return [];
  }
};

const fetchDepartmentTree = async () => {
  try {
    const res = await request({
      url: '/system/dept/list',
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      departmentOptions.value = res.data || [];
    }
  } catch (error) {
    console.error('获取部门树失败:', error);
  }
};

const initCategoryOptions = async () => {
  const [
    genderData,
    rankLevelData,
    educationData,
    jobLevelData,
    jobCategoryData,
    priorityData,
    taskTypeData,
    scheduleTypeData
  ] = await Promise.all([
    fetchCategoryOptions('lc_ryxx_category_id'),
    fetchCategoryOptions('lc_ryxx_job_level'),
    fetchCategoryOptions('lc_ryxx_education'),
    fetchCategoryOptions('lc_gwzz_category_id'),
    fetchCategoryOptions('lc_gwzz_gw_type'),
    fetchCategoryOptions('lc_rwgl_category_id'),
    fetchCategoryOptions('lc_rwgl_rw_type'),
    fetchCategoryOptions('lc_gzrc_category_id')
  ]);

  genderOptions.value = genderData;
  rankLevelOptions.value = rankLevelData;
  educationOptions.value = educationData;
  jobLevelOptions.value = jobLevelData;
  jobCategoryOptions.value = jobCategoryData;
  priorityOptions.value = priorityData;
  taskTypeOptions.value = taskTypeData;
  scheduleTypeOptions.value = scheduleTypeData;
};

const handleTabChange = (tabName) => {
  activeTab.value = tabName;
  switch (tabName) {
    case 'responsibility':
      loadResponsibilityList();
      break;
    case 'task':
      loadTaskList();
      break;
    case 'schedule':
      loadScheduleList();
      break;
  }
};

const loadPersonInfo = async () => {
  if (!personId.value) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_person_detail_2841',
      method: 'get',
      params: { id: personId.value }
    });
    if (res.code === 200 && res.data) {
      const data = res.data;
      Object.assign(formData, {
        name: data.name || '',
        employeeCode: data.employeeCode || '',
        gender: data.gender || '',
        birthDate: data.birthDate || '',
        department: data.department || '',
        photo: data.photo || '',
        entryDate: data.entryDate || '',
        position: data.position || '',
        rankLevel: data.rankLevel || '',
        workCity: data.workCity || '',
        education: data.education || '',
        school: data.school || '',
        major: data.major || '',
        jobResponsibilities: data.jobResponsibilities || '',
        phone: data.phone || '',
        email: data.email || '',
        emergencyContact: data.emergencyContact || '',
        emergencyPhone: data.emergencyPhone || '',
        remark: data.remark || '',
        attachments: data.attachments || ''
      });
      Object.assign(originalFormData.value, JSON.parse(JSON.stringify(formData)));
    }
  } catch (error) {
    console.error('加载人员信息失败:', error);
    ElMessage.error('加载人员信息失败');
  }
};

const loadResponsibilityList = async () => {
  if (!personId.value) return;
  responsibilityLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_person_gwzz_list_6732',
      method: 'get',
      params: { personId: personId.value }
    });
    if (res.code === 200) {
      responsibilityList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载岗位职责列表失败:', error);
    ElMessage.error('加载岗位职责列表失败');
  } finally {
    responsibilityLoading.value = false;
  }
};

const loadTaskList = async () => {
  if (!personId.value) return;
  taskLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_person_rwgl_list_4591',
      method: 'get',
      params: { personId: personId.value }
    });
    if (res.code === 200) {
      taskList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载任务列表失败:', error);
    ElMessage.error('加载任务列表失败');
  } finally {
    taskLoading.value = false;
  }
};

const loadScheduleList = async () => {
  if (!personId.value) return;
  scheduleLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/get_person_gzrc_list_8912',
      method: 'get',
      params: { personId: personId.value }
    });
    if (res.code === 200) {
      scheduleList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载工作日程列表失败:', error);
    ElMessage.error('加载工作日程列表失败');
  } finally {
    scheduleLoading.value = false;
  }
};

const handleSubmit = async () => {
  submitLoading.value = true;
  try {
    const res = await request({
      url: `/lowCode/data/lc_ryxx/${personId.value}`,
      method: 'put',
      data: {
        title: formData.name,
        ry_code: formData.employeeCode,
        category_id: formData.gender,
        birth_date: formData.birthDate,
        ssbm: formData.department,
        ry_photo: formData.photo,
        entry_date: formData.entryDate,
        position: formData.position,
        job_level: formData.rankLevel,
        work_city: formData.workCity,
        education: formData.education,
        graduate_school: formData.school,
        major: formData.major,
        gwzz_ids: formData.jobResponsibilities,
        phone: formData.phone,
        email: formData.email,
        emergency_contact: formData.emergencyContact,
        emergency_phone: formData.emergencyPhone,
        summary: formData.remark,
        attachment: formData.attachments
      }
    });
    if (res.code === 200) {
      ElMessage.success('保存成功');
      Object.assign(originalFormData.value, JSON.parse(JSON.stringify(formData)));
      await loadPersonInfo();
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    console.error('保存失败:', error);
    ElMessage.error('保存失败');
  } finally {
    submitLoading.value = false;
  }
};

const handleReset = () => {
  Object.assign(formData, JSON.parse(JSON.stringify(originalFormData.value)));
  ElMessage.info('已恢复未保存状态');
};

const handleJobResponsibilityCallback = (data) => {
  console.log('Job responsibility selected:', data);
};

const openDialog = (tableName, mode, id = '') => {
  formPath.value = getFormPath(tableName);
  formMode.value = mode;
  formId.value = id;
  dialogVisible.value = true;
  switch (mode) {
    case 'add':
      dialogTitle.value = `添加${getTableLabel(tableName)}`;
      break;
    case 'update':
      dialogTitle.value = `编辑${getTableLabel(tableName)}`;
      break;
    case 'view':
      dialogTitle.value = `查看${getTableLabel(tableName)}详情`;
      break;
  }
};

const getTableLabel = (tableName) => {
  const labels = {
    lc_gwzz: '岗位职责',
    lc_rwgl: '任务',
    lc_gzrc: '日程'
  };
  return labels[tableName] || '';
};

const handleDialogClosed = () => {
  formPath.value = '';
  formId.value = '';
  switch (activeTab.value) {
    case 'responsibility':
      loadResponsibilityList();
      break;
    case 'task':
      loadTaskList();
      break;
    case 'schedule':
      loadScheduleList();
      break;
  }
};

const handleFormSuccess = () => {
  dialogVisible.value = false;
  ElMessage.success('操作成功');
};

const handleAddResponsibility = () => {
  openDialog('lc_gwzz', 'add');
};

const handleViewResponsibility = (row) => {
  openDialog('lc_gwzz', 'view', row.id);
};

const handleEditResponsibility = (row) => {
  openDialog('lc_gwzz', 'update', row.id);
};

const handleDeleteResponsibility = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该岗位职责吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/lc_gwzz/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      loadResponsibilityList();
    } else {
      ElMessage.error(res.msg || '删除失败');
    }
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      console.error('删除失败:', error);
      ElMessage.error('删除失败');
    }
  }
};

const handleAddTask = () => {
  openDialog('lc_rwgl', 'add');
};

const handleViewTask = (row) => {
  openDialog('lc_rwgl', 'view', row.id);
};

const handleEditTask = (row) => {
  openDialog('lc_rwgl', 'update', row.id);
};

const handleDeleteTask = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该任务吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/lc_rwgl/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      loadTaskList();
    } else {
      ElMessage.error(res.msg || '删除失败');
    }
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      console.error('删除失败:', error);
      ElMessage.error('删除失败');
    }
  }
};

const handleAddSchedule = () => {
  openDialog('lc_gzrc', 'add');
};

const handleViewSchedule = (row) => {
  openDialog('lc_gzrc', 'view', row.id);
};

const handleEditSchedule = (row) => {
  openDialog('lc_gzrc', 'update', row.id);
};

const handleDeleteSchedule = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该日程吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/lc_gzrc/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      loadScheduleList();
    } else {
      ElMessage.error(res.msg || '删除失败');
    }
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      console.error('删除失败:', error);
      ElMessage.error('删除失败');
    }
  }
};

onMounted(async () => {
  await Promise.all([
    fetchDepartmentTree(),
    initCategoryOptions()
  ]);
  if (personId.value) {
    await loadPersonInfo();
  }
});
</script>

<style scoped>
.person-detail-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 120px);
}

.detail-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

:deep(.el-tabs__header) {
  margin-bottom: 20px;
}

:deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 500;
  height: 45px;
  line-height: 45px;
}

:deep(.el-tabs__item.is-active) {
  color: #409eff;
}

:deep(.el-tabs__nav-wrap::after) {
  height: 1px;
}

:deep(.el-tabs__active-bar) {
  height: 3px;
}

.tab-content {
  padding: 0;
}

.section-block {
  margin-bottom: 20px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
}

.section-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: linear-gradient(135deg, #f0f9ff 0%, #e8f4ff 100%);
  border-bottom: 1px solid #ebeef5;
}

.section-icon {
  font-size: 16px;
  color: #409eff;
  margin-right: 8px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  flex: 1;
}

.header-action {
  margin-left: auto;
}

.section-body {
  padding: 20px;
  background: #fff;
}

.basic-info-grid {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 20px;
}

.basic-info-left :deep(.el-form-item) {
  margin-bottom: 18px;
}

.basic-info-right :deep(.el-form-item) {
  margin-bottom: 0;
}

.photo-upload-area {
  width: 100%;
  height: 200px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafafa;
}

.career-info-grid {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.career-field-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}

.career-field-row :deep(.el-form-item) {
  margin-bottom: 0;
}

.full-width {
  width: 100%;
}

.full-width :deep(.el-form-item__content) {
  width: 100%;
}

.contact-info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}

.contact-info-grid :deep(.el-form-item) {
  margin-bottom: 0;
}

.form-footer {
  display: flex;
  justify-content: center;
  gap: 15px;
  padding: 20px;
  border-top: 1px solid #ebeef5;
  background: #fafafa;
  margin-top: 20px;
}

.form-footer .el-button {
  min-width: 100px;
}

.form-footer .el-button i {
  margin-right: 5px;
}

.detail-dialog :deep(.el-dialog__body) {
  padding: 0;
  height: calc(90vh - 120px);
  overflow: auto;
}

:deep(.el-table) {
  font-size: 14px;
}

:deep(.el-table th) {
  background-color: #fafafa;
  color: #606266;
  font-weight: 600;
}

:deep(.el-progress) {
  width: 90%;
}

:deep(.el-progress__text) {
  font-size: 12px !important;
}

@media (max-width: 1200px) {
  .basic-info-grid {
    grid-template-columns: 1fr;
  }

  .career-field-row {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .career-field-row {
    grid-template-columns: 1fr;
  }

  .contact-info-grid {
    grid-template-columns: 1fr;
  }
}
</style>