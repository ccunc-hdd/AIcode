<template>
  <div class="app-container">
    <title>培训班详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班,在线培训,课程配置,结业考试">
    <meta name="description" content="在线学习考试系统培训班详情页，用于管理线上培训班信息，包括基本信息、课程配置、考试配置的集中维护与查看，支持培训班创建、课程配置、发布到执行的全过程管理。">

    <el-tabs v-model="activeTab" class="detail-tabs">
      <!-- 页签一：培训班基本信息 -->
      <el-tab-pane label="培训班基本信息" name="basic">
        <!-- 分组1：基础信息与封面 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-info"></i>
            <span class="section-title">基础信息与封面</span>
          </div>
          <!-- LC_DYNAMIC_START: form_lc_pxb_basic -->
          <el-form ref="basicFormRef" :model="form" :rules="rules" :disabled="isViewMode" label-width="120px"
                   data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班基础信息与封面表单">
            <el-row :gutter="24">
              <el-col :span="16">
                <el-form-item label="培训班名称" prop="title">
                  <el-input v-model="form.title" placeholder="请输入培训班名称" />
                </el-form-item>
                <el-form-item label="培训班编号" prop="pxb_code">
                  <el-input v-model="form.pxb_code" placeholder="请输入培训班编号" />
                </el-form-item>
                <!-- LC_DYNAMIC_START: tree_lc_pxb_category -->
                <el-form-item label="培训分类" prop="category_id"
                              data-lc-type="tree" data-lc-category-type="lc_pxb_category_id" data-lc-desc="培训班培训分类树">
                  <el-tree-select v-model="form.category_id" :data="categoryTreeOptions"
                                  :props="{ label: 'name', value: 'id', children: 'children' }"
                                  check-strictly placeholder="请选择培训分类" style="width: 100%;" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
                <el-form-item label="培训方式" prop="pxb_mode">
                  <el-select v-model="form.pxb_mode" placeholder="请选择培训方式" style="width: 100%;">
                    <el-option v-for="item in pxbModeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="审核状态" prop="pxb_audit_state">
                  <el-radio-group v-model="form.pxb_audit_state">
                    <el-radio v-for="item in auditStateOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: relate_pxb_cover -->
                <el-form-item label="封面图片" prop="pxb_cover"
                              data-lc-type="relate" data-lc-table="sys_file" data-lc-desc="培训班封面图片">
                  <ImageUpload v-model="form.pxb_cover" :disabled="isViewMode" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 分组2：培训安排信息 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-calendar"></i>
            <span class="section-title">培训安排信息</span>
          </div>
          <!-- LC_DYNAMIC_START: form_lc_pxb_schedule -->
          <el-form :model="form" :disabled="isViewMode" label-width="120px"
                   data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班安排信息表单">
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="培训开始日期" prop="pxb_start_date">
                  <el-date-picker v-model="form.pxb_start_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="培训结束日期" prop="pxb_end_date">
                  <el-date-picker v-model="form.pxb_end_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="报名开始日期" prop="pxb_sign_start_date">
                  <el-date-picker v-model="form.pxb_sign_start_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="报名截止日期" prop="pxb_sign_end_date">
                  <el-date-picker v-model="form.pxb_sign_end_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="培训学时" prop="pxb_duration">
                  <el-input-number v-model="form.pxb_duration" :min="0" :max="999" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="人数上限" prop="pxb_max_students">
                  <el-input-number v-model="form.pxb_max_students" :min="0" :max="9999" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="培训地点" prop="pxb_location">
                  <el-input v-model="form.pxb_location" placeholder="请输入培训地点" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="培训讲师" prop="pxb_teacher">
                  <el-input v-model="form.pxb_teacher" placeholder="请输入培训讲师" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_pxb_owner_user -->
                <el-form-item label="负责人" prop="pxb_owner_user"
                              data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="培训班负责人">
                  <el-select v-model="form.pxb_owner_user" placeholder="请选择负责人" filterable clearable style="width: 100%;">
                    <el-option v-for="user in userOptions" :key="user.id" :label="user.label" :value="user.id" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_pxb_dept -->
                <el-form-item label="所属部门" prop="pxb_dept"
                              data-lc-type="relate" data-lc-table="sys_dept" data-lc-desc="培训班所属部门">
                  <el-tree-select v-model="form.pxb_dept" :data="deptTreeData"
                                  :props="{ label: 'label', value: 'id', children: 'children' }"
                                  check-strictly placeholder="请选择所属部门" style="width: 100%;" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 分组3：培训属性与报名考核信息 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-setting"></i>
            <span class="section-title">培训属性与报名考核信息</span>
          </div>
          <!-- LC_DYNAMIC_START: form_lc_pxb_attributes -->
          <el-form :model="form" :disabled="isViewMode" label-width="120px"
                   data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班属性与报名考核信息表单">
            <el-row :gutter="24">
              <el-col :span="24">
                <el-form-item label="培训标签" prop="pxb_tags">
                  <el-checkbox-group v-model="form.pxb_tags">
                    <el-checkbox v-for="tag in tagOptions" :key="tag.value" :value="tag.value">{{ tag.label }}</el-checkbox>
                  </el-checkbox-group>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否启用" prop="pxb_enabled">
                  <el-switch v-model="form.pxb_enabled" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否公开" prop="pxb_public">
                  <el-switch v-model="form.pxb_public" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="报名方式" prop="pxb_sign_mode">
                  <el-select v-model="form.pxb_sign_mode" placeholder="请选择报名方式" style="width: 100%;">
                    <el-option v-for="item in pxbSignModeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="考核方式" prop="pxb_exam_mode">
                  <el-select v-model="form.pxb_exam_mode" placeholder="请选择考核方式" style="width: 100%;">
                    <el-option v-for="item in pxbExamModeOptions" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="发放证书" prop="pxb_certificate">
                  <el-switch v-model="form.pxb_certificate" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="允许回看" prop="pxb_allow_replay">
                  <el-switch v-model="form.pxb_allow_replay" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="排序号" prop="pxb_sort">
                  <el-input-number v-model="form.pxb_sort" :min="0" :max="9999" style="width: 100%;" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 分组4：培训简介与培训内容 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-document"></i>
            <span class="section-title">培训简介与培训内容</span>
          </div>
          <!-- LC_DYNAMIC_START: form_lc_pxb_content -->
          <el-form :model="form" :disabled="isViewMode" label-width="120px"
                   data-lc-type="form" data-lc-table="lc_pxb" data-lc-desc="培训班简介与内容表单">
            <el-form-item label="培训简介" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入培训简介" />
            </el-form-item>
            <el-form-item label="培训内容" prop="pxb_content">
              <Editor v-model="form.pxb_content" :height="600" :width="'100%'" :disabled="isViewMode" />
            </el-form-item>
            <el-form-item label="培训资料" prop="attachment">
              <FileUpload v-model="form.attachment" :disabled="isViewMode" />
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- 页签二：课程配置 -->
      <el-tab-pane label="课程配置" name="courses">
        <!-- 必修课配置 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-star-on"></i>
            <span class="section-title">必修课配置</span>
            <div class="section-actions">
              <el-button type="primary" size="small" @click="openAddCourseDialog('required')">添加必修课</el-button>
            </div>
          </div>
          <!-- LC_DYNAMIC_START: table_lc_kc_required -->
          <el-table :data="requiredCourses" border stripe
                    data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="培训班必修课课程列表">
            <el-table-column prop="title" label="课程名称" min-width="180">
              <template #default="{ row }">
                <el-link type="primary" @click="handleCourseLink(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="category_id" label="课程分类" min-width="120" />
            <el-table-column prop="teacher" label="讲师" min-width="100" />
            <el-table-column prop="duration" label="学时" min-width="80" align="center" />
            <el-table-column prop="valid_start" label="创建时间" min-width="120" />
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="danger" size="small" link @click="handleRemoveCourse(row, 'required')">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 选修课配置 -->
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-star-off"></i>
            <span class="section-title">选修课配置</span>
            <div class="section-actions">
              <el-button type="primary" size="small" @click="openAddCourseDialog('elective')">添加选修课</el-button>
            </div>
          </div>
          <!-- LC_DYNAMIC_START: table_lc_kc_elective -->
          <el-table :data="electiveCourses" border stripe
                    data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="培训班选修课课程列表">
            <el-table-column prop="title" label="课程名称" min-width="180">
              <template #default="{ row }">
                <el-link type="primary" @click="handleCourseLink(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="category_id" label="课程分类" min-width="120" />
            <el-table-column prop="teacher" label="讲师" min-width="100" />
            <el-table-column prop="duration" label="学时" min-width="80" align="center" />
            <el-table-column prop="valid_start" label="创建时间" min-width="120" />
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="danger" size="small" link @click="handleRemoveCourse(row, 'elective')">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- 页签三：考试配置 -->
      <el-tab-pane label="考试配置" name="exam">
        <div class="section-block">
          <div class="section-header">
            <i class="el-icon-edit-outline"></i>
            <span class="section-title">结业考试配置</span>
            <div class="section-actions">
              <el-button type="primary" size="small" @click="openExamDialog">选择结业考试</el-button>
              <el-button type="danger" size="small" @click="clearExam">清除关联</el-button>
            </div>
          </div>
          <!-- LC_DYNAMIC_START: form_lc_kcgl_exam -->
          <el-form label-width="120px" :disabled="isViewMode"
                   data-lc-type="form" data-lc-table="lc_kcgl" data-lc-desc="培训班结业考试配置表单">
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="考场名称">
                  <el-input :model-value="examInfo?.title || ''" placeholder="未关联结业考试" readonly />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="考试开始时间">
                  <el-input :model-value="examInfo?.kssj || ''" placeholder="未关联" readonly />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="考试结束时间">
                  <el-input :model-value="examInfo?.jssj || ''" placeholder="未关联" readonly />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="考试时长">
                  <el-input :model-value="examInfo?.kssc ? examInfo.kssc + ' 分钟' : ''" placeholder="未关联" readonly />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="试卷名称">
                  <el-input :model-value="examInfo?.summary || ''" placeholder="未关联" readonly />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 底部操作栏 -->
    <div class="footer-actions">
      <el-button type="primary" :loading="saveLoading" @click="handleSave">{{ isViewMode ? '编辑' : '保存' }}</el-button>
      <el-button @click="handleBack">返回</el-button>
    </div>

    <!-- 添加课程对话框 -->
    <el-dialog v-model="courseDialogVisible" :title="courseDialogTitle" width="800px" destroy-on-close @close="handleCourseDialogClose">
      <!-- LC_DYNAMIC_START: table_lc_kc_selector -->
      <el-table :data="availableCourses" border stripe @selection-change="handleCourseSelectionChange"
                data-lc-type="table" data-lc-table="lc_kc" data-lc-desc="课程选择列表">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="title" label="课程名称" min-width="180">
          <template #default="{ row }">
            <el-link type="primary" @click="handleCourseLink(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="category_id" label="课程分类" min-width="120" />
        <el-table-column prop="teacher" label="讲师" min-width="100" />
        <el-table-column prop="duration" label="学时" min-width="80" align="center" />
        <el-table-column prop="valid_start" label="创建时间" min-width="120" />
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="courseDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddCourses">确定</el-button>
      </template>
    </el-dialog>

    <!-- 选择结业考试对话框 -->
    <el-dialog v-model="examDialogVisible" title="选择结业考试" width="700px" destroy-on-close @close="handleExamDialogClose">
      <!-- LC_DYNAMIC_START: table_lc_kcgl_selector -->
      <el-table :data="availableExams" border stripe highlight-current-row @current-change="handleExamSelectChange"
                data-lc-type="table" data-lc-table="lc_kcgl" data-lc-desc="考场选择列表">
        <el-table-column label="选择" width="50" align="center">
          <template #default="{ row }">
            <el-radio :model-value="selectedExamId" :value="row.id" @change="handleExamSelectChange(row)"></el-radio>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="考场名称" min-width="180">
          <template #default="{ row }">
            <el-link type="primary" @click="handleExamLink(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="kssj" label="考试开始时间" min-width="140" />
        <el-table-column prop="jssj" label="考试结束时间" min-width="140" />
        <el-table-column prop="kssc" label="考试时长(分钟)" min-width="100" align="center" />
        <el-table-column prop="summary" label="试卷名称" min-width="120" />
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="examDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelectExam">确定</el-button>
      </template>
    </el-dialog>

    <!-- 部门选择对话框 -->
    <el-dialog v-model="deptDialogVisible" title="选择所属部门" width="400px" destroy-on-close @close="handleDeptDialogClose">
      <el-tree :data="deptTreeData" :props="{ label: 'label', value: 'id', children: 'children' }"
               node-key="id" highlight-current @node-click="handleDeptNodeClick" />
      <template #footer>
        <el-button @click="deptDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Editor from '@/components/Editor';
import ImageUpload from '@/components/ImageUpload';
import FileUpload from '@/components/FileUpload';

const route = useRoute();
const router = useRouter();

const activeTab = ref('basic');
const isViewMode = ref(false);
const saveLoading = ref(false);

// 表单数据
const form = reactive({
  title: '',
  summary: '',
  category_id: null,
  attachment: [],
  pxb_code: '',
  pxb_mode: '',
  pxb_start_date: '',
  pxb_end_date: '',
  pxb_sign_start_date: '',
  pxb_sign_end_date: '',
  pxb_duration: 0,
  pxb_max_students: 0,
  pxb_location: '',
  pxb_teacher: '',
  pxb_owner_user: null,
  pxb_dept: null,
  pxb_cover: '',
  pxb_tags: [],
  pxb_audit_state: 0,
  pxb_enabled: true,
  pxb_public: true,
  pxb_sign_mode: '',
  pxb_exam_mode: '',
  pxb_certificate: false,
  pxb_allow_replay: false,
  pxb_sort: 1,
  pxb_content: '',
  kcgl_ids: null,
  required_course_ids: [],
  elective_course_ids: []
});

const rules = reactive({
  title: [{ required: true, message: '请输入培训班名称', trigger: 'blur' }],
  pxb_code: [{ required: true, message: '请输入培训班编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择培训分类', trigger: 'change' }],
  pxb_mode: [{ required: true, message: '请选择培训方式', trigger: 'change' }],
  pxb_start_date: [{ required: true, message: '请选择培训开始日期', trigger: 'change' }],
  pxb_end_date: [{ required: true, message: '请选择培训结束日期', trigger: 'change' }]
});

// 选项数据
const pxbModeOptions = [
  { label: '线上', value: 'online' },
  { label: '线下', value: 'offline' },
  { label: '混合', value: 'hybrid' }
];
const pxbSignModeOptions = [
  { label: '线上报名', value: 'online' },
  { label: '线下报名', value: 'offline' },
  { label: '混合报名', value: 'hybrid' }
];
const pxbExamModeOptions = [
  { label: '在线考试', value: 'online_exam' },
  { label: '论文考核', value: 'paper' },
  { label: '实践考核', value: 'practice' },
  { label: '不考核', value: 'none' }
];
const auditStateOptions = [
  { label: '待提交', value: 0 },
  { label: '审核中', value: 1 },
  { label: '已通过', value: 2 },
  { label: '已驳回', value: 3 }
];
const tagOptions = [
  { label: '新员工培训', value: 'new_employee' },
  { label: '技能提升', value: 'skill_upgrade' },
  { label: '管理培训', value: 'management' },
  { label: '安全培训', value: 'safety' },
  { label: '认证培训', value: 'certification' }
];

// 用户选项
const userOptions = [
  { id: 1, label: '张老师' },
  { id: 2, label: '李老师' },
  { id: 3, label: '王老师' },
  { id: 4, label: '赵老师' },
  { id: 5, label: '孙老师' }
];

// 部门树数据
const deptTreeData = ref([
  { id: 1, label: '总公司', children: [
    { id: 101, label: '人力资源部' },
    { id: 102, label: '培训部' },
    { id: 103, label: '技术部' }
  ]},
  { id: 2, label: '分公司A', children: [
    { id: 201, label: '综合部' },
    { id: 202, label: '市场部' }
  ]},
  { id: 3, label: '分公司B', children: [
    { id: 301, label: '客服部' }
  ]}
]);

// 分类树选项
const categoryTreeOptions = ref([
  { id: 1, name: '管理培训', children: [
    { id: 11, name: '领导力培训' },
    { id: 12, name: '项目管理' }
  ]},
  { id: 2, name: '技术培训', children: [
    { id: 21, name: '编程开发' },
    { id: 22, name: '数据分析' }
  ]},
  { id: 3, name: '软技能', children: [
    { id: 31, name: '沟通技巧' },
    { id: 32, name: '团队协作' }
  ]}
]);

// 课程相关数据
const requiredCourses = ref([]);
const electiveCourses = ref([]);
const availableCourses = ref([
  { id: 1, title: '企业文化与价值观', category_id: '管理培训', teacher: '李老师', duration: 8, valid_start: '2026-08-15', status: 1 },
  { id: 2, title: '职场沟通技巧', category_id: '软技能', teacher: '王老师', duration: 12, valid_start: '2026-08-18', status: 1 },
  { id: 3, title: 'Excel数据分析', category_id: '技术培训', teacher: '赵老师', duration: 16, valid_start: '2026-08-20', status: 1 },
  { id: 4, title: 'Python编程基础', category_id: '技术培训', teacher: '孙老师', duration: 20, valid_start: '2026-08-22', status: 1 },
  { id: 5, title: '项目管理入门', category_id: '管理培训', teacher: '周老师', duration: 10, valid_start: '2026-08-25', status: 1 },
  { id: 6, title: '团队协作与领导力', category_id: '软技能', teacher: '吴老师', duration: 14, valid_start: '2026-08-28', status: 1 }
]);

// 考试相关数据
const examInfo = ref(null);
const availableExams = ref([
  { id: 1, title: '2026年度新员工培训结业考试', kssj: '2026-09-15 09:00', jssj: '2026-09-15 10:30', kssc: 90, summary: '结业考试试卷A', zgfz: 100, jgfz: 60 },
  { id: 2, title: '2026年度技能考核', kssj: '2026-09-20 14:00', jssj: '2026-09-20 15:30', kssc: 90, summary: '技能考核试卷B', zgfz: 100, jgfz: 60 },
  { id: 3, title: '2026年度综合能力测试', kssj: '2026-09-25 10:00', jssj: '2026-09-25 11:30', kssc: 90, summary: '综合测试试卷C', zgfz: 100, jgfz: 60 }
]);

// 对话框状态
const courseDialogVisible = ref(false);
const courseDialogTitle = ref('');
const courseDialogType = ref('required');
const selectedCourses = ref([]);

const examDialogVisible = ref(false);
const selectedExamId = ref(null);

const deptDialogVisible = ref(false);
const selectedDeptId = ref(null);

// 页面ID
const detailId = computed(() => route.query.id || '');

// 初始化加载
onMounted(async () => {
  const mode = route.query.mode || 'edit';
  isViewMode.value = mode === 'view';
  await loadDetail();
  await loadRequiredCourses();
  await loadElectiveCourses();
  await loadExamInfo();
});

// 加载详情
const loadDetail = async () => {
  try {
    // 模拟数据加载
    if (detailId.value) {
      Object.assign(form, {
        title: '2026年度新员工线上培训班',
        summary: '面向2026年度新入职员工的线上综合培训，涵盖企业文化、职场技能、团队协作等核心内容。',
        category_id: 2,
        attachment: [
          { name: '培训大纲.pdf', url: 'https://example.com/outline.pdf' },
          { name: '课程安排表.xlsx', url: 'https://example.com/schedule.xlsx' }
        ],
        pxb_code: 'PX-2026-001',
        pxb_mode: 'online',
        pxb_start_date: '2026-09-01',
        pxb_end_date: '2026-09-15',
        pxb_sign_start_date: '2026-08-01',
        pxb_sign_end_date: '2026-08-25',
        pxb_duration: 40,
        pxb_max_students: 100,
        pxb_location: '线上培训平台',
        pxb_teacher: '张老师',
        pxb_owner_user: 1,
        pxb_dept: 102,
        pxb_cover: 'https://placehold.co/400x300/667eea/ffffff?text=培训班封面',
        pxb_tags: ['new_employee', 'skill_upgrade'],
        pxb_audit_state: 1,
        pxb_enabled: true,
        pxb_public: true,
        pxb_sign_mode: 'online',
        pxb_exam_mode: 'online_exam',
        pxb_certificate: true,
        pxb_allow_replay: true,
        pxb_sort: 1,
        pxb_content: '<p>本培训班面向新入职员工，提供系统化的线上培训课程，涵盖以下模块：</p><ul><li>企业文化与价值观</li><li>职场沟通技巧</li><li>Excel数据分析</li><li>团队协作与领导力</li></ul><p>完成全部必修课程并通过结业考试后颁发结业证书。</p>',
        kcgl_ids: 1,
        required_course_ids: [1, 2],
        elective_course_ids: [3]
      });
    }
  } catch (error) {
    ElMessage.error('加载详情失败');
  }
};

// 加载必修课
const loadRequiredCourses = async () => {
  try {
    const ids = form.required_course_ids || [];
    requiredCourses.value = availableCourses.value.filter(c => ids.includes(c.id));
  } catch (error) {
    ElMessage.error('加载必修课失败');
  }
};

// 加载选修课
const loadElectiveCourses = async () => {
  try {
    const ids = form.elective_course_ids || [];
    electiveCourses.value = availableCourses.value.filter(c => ids.includes(c.id));
  } catch (error) {
    ElMessage.error('加载选修课失败');
  }
};

// 加载考试信息
const loadExamInfo = async () => {
  try {
    const examId = form.kcgl_ids;
    if (examId) {
      examInfo.value = availableExams.value.find(e => e.id === examId) || null;
    } else {
      examInfo.value = null;
    }
  } catch (error) {
    ElMessage.error('加载考试信息失败');
  }
};

// 保存
const handleSave = async () => {
  if (isViewMode.value) {
    isViewMode.value = false;
    ElMessage.info('已切换到编辑模式');
    return;
  }
  try {
    saveLoading.value = true;
    // 模拟保存
    await new Promise(resolve => setTimeout(resolve, 800));
    ElMessage.success('保存成功');
    await loadDetail();
    await loadRequiredCourses();
    await loadElectiveCourses();
    await loadExamInfo();
  } catch (error) {
    ElMessage.error('保存失败');
  } finally {
    saveLoading.value = false;
  }
};

// 返回
const handleBack = () => {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/training/pxb');
  }
};

// 打开添加课程对话框
const openAddCourseDialog = (type) => {
  courseDialogType.value = type;
  courseDialogTitle.value = type === 'required' ? '添加必修课' : '添加选修课';
  selectedCourses.value = [];
  courseDialogVisible.value = true;
};

// 课程对话框关闭
const handleCourseDialogClose = () => {
  selectedCourses.value = [];
};

// 课程选择变更
const handleCourseSelectionChange = (selection) => {
  selectedCourses.value = selection.map(item => item.id);
};

// 确认添加课程
const confirmAddCourses = () => {
  if (selectedCourses.value.length === 0) {
    ElMessage.warning('请至少选择一门课程');
    return;
  }
  if (courseDialogType.value === 'required') {
    const existing = new Set(form.required_course_ids);
    selectedCourses.value.forEach(id => {
      if (!existing.has(id)) {
        form.required_course_ids.push(id);
      }
    });
  } else {
    const existing = new Set(form.elective_course_ids);
    selectedCourses.value.forEach(id => {
      if (!existing.has(id)) {
        form.elective_course_ids.push(id);
      }
    });
  }
  courseDialogVisible.value = false;
  ElMessage.success('课程添加成功');
  loadRequiredCourses();
  loadElectiveCourses();
};

// 移除课程
const handleRemoveCourse = async (row, type) => {
  try {
    await ElMessageBox.confirm(`确认移除课程「${row.title}」？`, '提示', { type: 'warning' });
    if (type === 'required') {
      form.required_course_ids = form.required_course_ids.filter(id => id !== row.id);
      loadRequiredCourses();
    } else {
      form.elective_course_ids = form.elective_course_ids.filter(id => id !== row.id);
      loadElectiveCourses();
    }
    ElMessage.success('移除成功');
  } catch (error) {
    // 取消
  }
};

// 课程链接
const handleCourseLink = (row) => {
  ElMessage.info(`跳转到课程详情页: ${row.title}`);
  // router.push(`/course/detail?id=${row.id}&noLayout=1`);
};

// 打开考试对话框
const openExamDialog = () => {
  selectedExamId.value = form.kcgl_ids || null;
  examDialogVisible.value = true;
};

// 考试对话框关闭
const handleExamDialogClose = () => {
  // 关闭时刷新考试信息
  loadExamInfo();
};

// 考试选择
const handleExamSelectChange = (row) => {
  if (row) {
    selectedExamId.value = row.id;
  }
};

// 确认选择考试
const confirmSelectExam = () => {
  if (!selectedExamId.value) {
    ElMessage.warning('请选择一个考场');
    return;
  }
  form.kcgl_ids = selectedExamId.value;
  examDialogVisible.value = false;
  ElMessage.success('考试关联成功');
  loadExamInfo();
};

// 清除考试
const clearExam = async () => {
  try {
    await ElMessageBox.confirm('确认清除已关联的结业考试？', '提示', { type: 'warning' });
    form.kcgl_ids = null;
    examInfo.value = null;
    ElMessage.success('已清除关联');
  } catch (error) {
    // 取消
  }
};

// 考场链接
const handleExamLink = (row) => {
  ElMessage.info(`跳转到考场详情页: ${row.title}`);
  // router.push(`/exam/kcgl/detail?id=${row.id}&noLayout=1`);
};

// 部门对话框关闭
const handleDeptDialogClose = () => {
  selectedDeptId.value = null;
};

// 部门节点点击
const handleDeptNodeClick = (data) => {
  form.pxb_dept = data.id;
  deptDialogVisible.value = false;
  ElMessage.success(`已选择部门: ${data.label}`);
};
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100vh;
}

.detail-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 8px 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.section-block {
  margin-bottom: 24px;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.04);
}

.section-header {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  margin-bottom: 16px;
  background: linear-gradient(135deg, #f0f4f8 0%, #e4e9f0 100%);
  border-radius: 6px;
  gap: 8px;
}

.section-header .el-icon-info,
.section-header .el-icon-calendar,
.section-header .el-icon-setting,
.section-header .el-icon-document,
.section-header .el-icon-star-on,
.section-header .el-icon-star-off,
.section-header .el-icon-edit-outline {
  color: #409eff;
  font-size: 18px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.section-actions {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.footer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 0;
  background: transparent;
}

.el-form-item {
  margin-bottom: 18px;
}

.el-table {
  width: 100%;
}

/* 滚动条样式 */
.el-table ::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.el-table ::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

.el-table ::-webkit-scrollbar-track {
  background: #f0f2f5;
}

/* 图片上传组件样式调整 */
:deep(.el-upload) {
  border-radius: 6px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .el-col-12 {
    width: 100%;
  }
  .el-col-16 {
    width: 100%;
  }
  .el-col-8 {
    width: 100%;
  }
}
</style>