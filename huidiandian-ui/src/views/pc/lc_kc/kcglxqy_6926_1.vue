<template>
  <title>课程管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="课程管理,在线学习,考试系统">
  <meta name="description" content="课程管理详情页，维护课程核心信息，整合课程章节与结业考试关联数据，实现在线学习考试系统中课程数据的集中维护。">
  <div class="app-container">
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 课程基本信息页签 -->
      <el-tab-pane label="课程基本信息" name="basic">
        <!-- LC_DYNAMIC_START: form_lc_kc -->
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
                 data-lc-type="form" data-lc-table="lc_kc" data-lc-desc="课程管理详情表单">
          <!-- 课程基本设置与封面分组 -->
          <el-card shadow="never" class="section-card">
            <template #header>
              <span><i class="fa fa-cog"></i> 课程基本设置</span>
            </template>
            <el-row :gutter="20">
              <el-col :span="16">
                <el-form-item label="课程名称" prop="title">
                  <el-input v-model="form.title" placeholder="请输入课程名称" />
                </el-form-item>
                <el-form-item label="课程编号" prop="course_no">
                  <el-input v-model="form.course_no" placeholder="请输入课程编号" />
                </el-form-item>
                <el-form-item label="课程分类" prop="category_id">
                  <!-- LC_DYNAMIC_START: options_category_id -->
                  <el-select v-model="form.category_id" placeholder="请选择课程分类" style="width:100%"
                             data-lc-type="options" data-lc-desc="课程分类下拉选项">
                    <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
                  </el-select>
                  <!-- LC_DYNAMIC_END -->
                </el-form-item>
                <el-form-item label="收费方式" prop="charge_type">
                  <!-- LC_DYNAMIC_START: options_charge_type -->
                  <el-select v-model="form.charge_type" placeholder="请选择收费方式" style="width:100%"
                             data-lc-type="options" data-lc-desc="收费方式下拉选项">
                    <el-option v-for="item in chargeTypeOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
                  </el-select>
                  <!-- LC_DYNAMIC_END -->
                </el-form-item>
                <el-form-item label="价格" prop="price">
                  <el-input-number v-model="form.price" :min="0" :precision="2" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="封面图" prop="cover">
                  <!-- LC_DYNAMIC_START: form_lc_kc_cover -->
                  <image-upload v-model="form.cover" :limit="1" :action="getUploadAction('lc_kc')"
                               data-lc-type="form" data-lc-table="lc_kc" data-lc-desc="课程封面图上传" />
                  <!-- LC_DYNAMIC_END -->
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 课程教学与发布信息分组 -->
          <el-card shadow="never" class="section-card">
            <template #header>
              <span><i class="fa fa-line-chart"></i> 课程教学与发布信息</span>
            </template>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="课程时长" prop="duration">
                  <el-input-number v-model="form.duration" :min="0" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="讲师" prop="teacher">
                  <el-input v-model="form.teacher" placeholder="请输入讲师" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="负责人" prop="principal">
                  <el-input v-model="form.principal" placeholder="请输入负责人" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="难度等级" prop="diff_level">
                  <el-slider v-model="form.diff_level" :min="1" :max="5" :step="1" show-input />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="热度评分" prop="hot_score">
                  <el-rate v-model="form.hot_score" allow-half />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="是否公开" prop="is_pub">
                  <el-switch v-model="form.is_pub" :active-value="'1'" :inactive-value="'0'" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="排序值" prop="sort">
                  <el-input-number v-model="form.sort" :min="0" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="状态" prop="status">
                  <!-- LC_DYNAMIC_START: options_status -->
                  <el-select v-model="form.status" placeholder="请选择状态" style="width:100%"
                             data-lc-type="options" data-lc-desc="课程状态下拉选项">
                    <el-option v-for="item in statusOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
                  </el-select>
                  <!-- LC_DYNAMIC_END -->
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="审核状态" prop="audit_state">
                  <!-- LC_DYNAMIC_START: options_audit_state -->
                  <el-select v-model="form.audit_state" placeholder="请选择审核状态" style="width:100%"
                             data-lc-type="options" data-lc-desc="审核状态下拉选项">
                    <el-option v-for="item in auditStateOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
                  </el-select>
                  <!-- LC_DYNAMIC_END -->
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="有效期起" prop="valid_start">
                  <el-date-picker v-model="form.valid_start" type="date" value-format="YYYY-MM-DD" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="有效期止" prop="valid_end">
                  <el-date-picker v-model="form.valid_end" type="date" value-format="YYYY-MM-DD" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 课程内容与附件分组 -->
          <el-card shadow="never" class="section-card">
            <template #header>
              <span><i class="fa fa-file-text"></i> 课程内容与附件</span>
            </template>
            <el-form-item label="学习目标" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4" placeholder="请输入学习目标，每行一条" />
            </el-form-item>
            <el-form-item label="附件" prop="attachment">
              <!-- LC_DYNAMIC_START: form_lc_kc_attachment -->
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_kc')"
                          data-lc-type="form" data-lc-table="lc_kc" data-lc-desc="课程附件上传" />
              <!-- LC_DYNAMIC_END -->
            </el-form-item>
            <el-form-item label="课程详情" prop="detail">
              <!-- LC_DYNAMIC_START: form_lc_kc_detail -->
              <Editor v-model="form.detail" style="width:100%;height:600px;"
                      data-lc-type="form" data-lc-table="lc_kc" data-lc-desc="课程详情富文本编辑" />
              <!-- LC_DYNAMIC_END -->
            </el-form-item>
          </el-card>

          <!-- 创建与审核信息分组 -->
          <el-card shadow="never" class="section-card">
            <template #header>
              <span><i class="fa fa-info-circle"></i> 创建与审核信息</span>
            </template>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="审核状态" prop="audit_state">
                  <el-tag type="info">{{ getCategoryName(form.audit_state, auditStateOptions) }}</el-tag>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="状态" prop="status">
                  <el-tag type="info">{{ getCategoryName(form.status, statusOptions) }}</el-tag>
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>
        </el-form>
        <!-- LC_DYNAMIC_END -->
        <div class="form-actions">
          <el-button type="primary" :loading="saving" @click="submitForm">
            <i class="fa fa-save"></i> 保存
          </el-button>
        </div>
      </el-tab-pane>

      <!-- 课程章节页签 -->
      <el-tab-pane label="课程章节" name="chapters">
        <div class="toolbar">
          <el-button type="primary" icon="el-icon-plus" @click="openChapterDialog('add')">添加章节</el-button>
          <el-button type="success" icon="el-icon-edit" :disabled="selectedChapterRows.length !== 1" @click="openChapterDialog('edit', selectedChapterRows[0])">修改章节</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedChapterRows.length !== 1" @click="openChapterDialog('view', selectedChapterRows[0])">查看章节</el-button>
          <el-button type="danger" icon="el-icon-delete" :disabled="selectedChapterRows.length === 0" @click="handleBatchDeleteChapters">删除章节</el-button>
          <el-button type="warning" icon="el-icon-top" :disabled="selectedChapterRows.length !== 1" @click="handleChapterUp(selectedChapterRows[0])">上移</el-button>
          <el-button type="warning" icon="el-icon-bottom" :disabled="selectedChapterRows.length !== 1" @click="handleChapterDown(selectedChapterRows[0])">下移</el-button>
        </div>
        <!-- LC_DYNAMIC_START: table_lc_zj -->
        <el-table :data="chapterList" style="width:100%" border stripe
                  @selection-change="handleChapterSelectionChange"
                  data-lc-type="table" data-lc-table="lc_zj" data-lc-desc="课程章节列表">
          <el-table-column type="selection" width="55" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="title" label="章节标题" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="openChapterDialog('view', row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="章节类型" width="120">
            <template #default="{ row }">
              {{ row.category_idName || getCategoryName(row.category_id, chapterCategoryOptions) }}
            </template>
          </el-table-column>
          <el-table-column prop="sort_num" label="排序号" width="80" />
          <el-table-column prop="is_free" label="是否免费" width="90">
            <template #default="{ row }">
              <el-tag :type="isTrue(row.is_free) ? 'success' : 'info'">{{ isTrue(row.is_free) ? '免费' : '收费' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="preview_duration" label="试看时长" width="100" />
          <el-table-column prop="publish_state" label="发布状态" width="100">
            <template #default="{ row }">
              <el-tag type="info">{{ row.publish_stateName || getCategoryName(row.publish_state, publishStateOptions) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openChapterDialog('edit', row)">修改</el-button>
              <el-button link type="danger" @click="handleChapterDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 结业考试页签 -->
      <el-tab-pane label="结业考试" name="exam">
        <div class="toolbar">
          <el-button type="primary" icon="el-icon-plus" @click="openSelectExamDialog">选择考试</el-button>
          <el-button type="success" icon="el-icon-view" :disabled="!examInfo" @click="openExamDetailDialog(examInfo)">查看考试</el-button>
          <el-button type="danger" icon="el-icon-unlink" :disabled="!form.kcgl_id" @click="unbindExam">解除关联</el-button>
        </div>
        <template v-if="examInfo">
          <!-- LC_DYNAMIC_START: form_lc_kcgl -->
          <el-card shadow="never" class="section-card"
                   data-lc-type="form" data-lc-table="lc_kcgl" data-lc-desc="结业考试信息">
            <el-descriptions :column="3" border>
              <el-descriptions-item label="考试名称">{{ examInfo.title }}</el-descriptions-item>
              <el-descriptions-item label="考试编号">{{ examInfo.kcbh }}</el-descriptions-item>
              <el-descriptions-item label="考试时长">{{ examInfo.kssc }} 分钟</el-descriptions-item>
              <el-descriptions-item label="及格分数">{{ examInfo.jgfz }} 分</el-descriptions-item>
              <el-descriptions-item label="开始时间">{{ examInfo.kssj }}</el-descriptions-item>
              <el-descriptions-item label="结束时间">{{ examInfo.jssj }}</el-descriptions-item>
              <el-descriptions-item label="状态">
                <el-tag :type="isTrue(examInfo.sfqy) ? 'success' : 'info'">{{ isTrue(examInfo.sfqy) ? '已启用' : '未启用' }}</el-tag>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>
          <!-- LC_DYNAMIC_END -->
        </template>
        <el-empty v-else description="暂无关联结业考试" />
      </el-tab-pane>
    </el-tabs>

    <!-- 章节表单弹窗 -->
    <el-dialog v-model="chapterDialogVisible" :title="chapterDialogTitle" width="800px" destroy-on-close @close="handleChapterDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_zj -->
      <el-form ref="chapterFormRef" :model="chapterForm" :rules="chapterRules" label-width="120px"
               :disabled="chapterDialogMode === 'view'"
               data-lc-type="form" data-lc-table="lc_zj" data-lc-desc="课程章节表单">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="章节标题" prop="title">
              <el-input v-model="chapterForm.title" placeholder="请输入章节标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节编码" prop="code">
              <el-input v-model="chapterForm.code" placeholder="请输入章节编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节类型" prop="category_id">
              <el-select v-model="chapterForm.category_id" placeholder="请选择章节类型" style="width:100%">
                <el-option v-for="item in chapterCategoryOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_num">
              <el-input-number v-model="chapterForm.sort_num" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否免费" prop="is_free">
              <el-switch v-model="chapterForm.is_free" :active-value="'1'" :inactive-value="'0'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试看时长" prop="preview_duration">
              <el-input-number v-model="chapterForm.preview_duration" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布状态" prop="publish_state">
              <el-select v-model="chapterForm.publish_state" placeholder="请选择发布状态" style="width:100%">
                <el-option v-for="item in publishStateOptions" :key="item.id" :label="item.name || item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学习目标" prop="summary">
              <el-input v-model="chapterForm.summary" type="textarea" :rows="2" placeholder="请输入学习目标" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习文件" prop="attachment">
              <file-upload v-model="chapterForm.attachment" :action="getUploadAction('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="视频文件" prop="video_upload">
              <video-upload v-model="chapterForm.video_upload" :action="getUploadAction('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="音频文件" prop="audio_upload">
              <audio-upload v-model="chapterForm.audio_upload" :action="getUploadAction('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="外部链接" prop="external_link">
              <el-input v-model="chapterForm.external_link" placeholder="请输入外部链接" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="参考资料" prop="reference">
              <file-upload v-model="chapterForm.reference" :action="getUploadAction('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="章节内容" prop="detail_content">
              <Editor v-model="chapterForm.detail_content" style="width:100%;height:300px;" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button v-if="chapterDialogMode !== 'view'" type="primary" @click="handleChapterSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 选择考试弹窗 -->
    <el-dialog v-model="selectExamVisible" title="选择结业考试" width="900px" destroy-on-close @close="handleSelectExamDialogClose">
      <!-- LC_DYNAMIC_START: table_lc_kcgl_select -->
      <el-table :data="examList" style="width:100%" border stripe
                data-lc-type="table" data-lc-table="lc_kcgl" data-lc-desc="在线考试考场管理选择列表">
        <el-table-column prop="title" label="考试名称" min-width="180" />
        <el-table-column prop="kcbh" label="考试编号" width="140" />
        <el-table-column prop="category_id" label="考试类型" width="120" />
        <el-table-column prop="sfqy" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="isTrue(row.sfqy) ? 'success' : 'info'">{{ isTrue(row.sfqy) ? '已启用' : '未启用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="selectExam(row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>

    <!-- 考试详情弹窗 -->
    <el-dialog v-model="examDetailVisible" title="考试详情" width="600px" destroy-on-close @close="handleExamDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_kcgl_view -->
      <el-descriptions :column="2" border
                       data-lc-type="form" data-lc-table="lc_kcgl" data-lc-desc="结业考试详情">
        <el-descriptions-item label="考试名称">{{ examDetail.title }}</el-descriptions-item>
        <el-descriptions-item label="考试编号">{{ examDetail.kcbh }}</el-descriptions-item>
        <el-descriptions-item label="考试时长">{{ examDetail.kssc }} 分钟</el-descriptions-item>
        <el-descriptions-item label="及格分数">{{ examDetail.jgfz }} 分</el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ examDetail.kssj }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ examDetail.jssj }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="isTrue(examDetail.sfqy) ? 'success' : 'info'">{{ isTrue(examDetail.sfqy) ? '已启用' : '未启用' }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const route = useRoute();

// 当前课程 ID（来自路由 query/params）
const courseId = computed(() => route.query.id || route.params.id || '');

// 上传组件 action（补 base API 前缀，供全局上传组件使用）
const getUploadAction = (tableName) => `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tableName}`;

// 布尔字段兼容（VARCHAR '0'/'1' 序列化为字符串，'0' 是 truthy，须用本函数判断）
const isTrue = (val) => val === true || val === 1 || val === '1';

// 响应式状态
const activeTab = ref('basic');
const saving = ref(false);
const formRef = ref(null);
const chapterFormRef = ref(null);

// 表单数据
const form = reactive({
  id: null,
  title: '',
  course_no: '',
  category_id: null,
  cover: '',
  charge_type: null,
  price: 0,
  duration: 0,
  teacher: '',
  principal: '',
  diff_level: 1,
  hot_score: 0,
  is_pub: '0',
  sort: 0,
  status: null,
  audit_state: null,
  valid_start: '',
  valid_end: '',
  summary: '',
  detail: '',
  attachment: [],
  chapter_ids: [],
  kcgl_id: null
});

const rules = {
  title: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  course_no: [{ required: true, message: '请输入课程编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择课程分类', trigger: 'change' }],
  charge_type: [{ required: true, message: '请选择收费方式', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  audit_state: [{ required: true, message: '请选择审核状态', trigger: 'change' }]
};

// 分类选项
const categoryOptions = ref([]);
const chargeTypeOptions = ref([]);
const statusOptions = ref([]);
const auditStateOptions = ref([]);
const chapterCategoryOptions = ref([]);
const publishStateOptions = ref([]);

// 章节
const chapterList = ref([]);
const selectedChapterRows = ref([]);
const chapterDialogVisible = ref(false);
const chapterDialogMode = ref('add');
const chapterDialogTitle = computed(() => {
  if (chapterDialogMode.value === 'add') return '添加章节';
  if (chapterDialogMode.value === 'edit') return '修改章节';
  return '查看章节';
});
const chapterForm = reactive({
  id: null,
  title: '',
  category_id: null,
  sort_num: 1,
  is_free: '0',
  preview_duration: 0,
  publish_state: null,
  summary: '',
  detail_content: '',
  attachment: [],
  video_upload: '',
  audio_upload: '',
  external_link: '',
  reference: [],
  code: ''
});
const chapterRules = {
  title: [{ required: true, message: '请输入章节标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择章节类型', trigger: 'change' }]
};

// 结业考试
const examInfo = ref(null);
const selectExamVisible = ref(false);
const examList = ref([]);
const examDetailVisible = ref(false);
const examDetail = reactive({});

// 分类选项工具
const getCategoryName = (id, options) => {
  if (id === null || id === undefined || id === '') return '';
  const item = options.find(opt => String(opt.id) === String(id));
  return item ? (item.label || item.name) : String(id);
};

// 加载单个分类树选项
const loadCategoryOptions = async (categoryType, target) => {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
  if (res.code === 200) {
    const data = res.data || [];
    target.value = (data[0] && Array.isArray(data[0].children)) ? data[0].children : data;
  }
};

// 加载所有字典
const loadCategoryTree = async () => {
  await Promise.all([
    loadCategoryOptions('lc_kc_category_id', categoryOptions),
    loadCategoryOptions('lc_kc_charge_type', chargeTypeOptions),
    loadCategoryOptions('lc_kc_status', statusOptions),
    loadCategoryOptions('lc_kc_audit_state', auditStateOptions),
    loadCategoryOptions('lc_zj_category_id', chapterCategoryOptions),
    loadCategoryOptions('lc_zj_publish_state', publishStateOptions)
  ]);
};

// 加载课程详情
const loadCourseDetail = async () => {
  if (!courseId.value) return;
  try {
    const res = await request({ url: `/lowCode/data/lc_kc/${courseId.value}`, method: 'get' });
    if (res.code === 200 && res.data) {
      Object.assign(form, res.data);
      await loadExamInfo();
    }
  } catch (e) {
    ElMessage.error('课程详情加载失败');
  }
};

// 加载章节列表（数据服务：通过关系中间表按当前课程ID过滤 lc_zj）
const loadChapterList = async () => {
  if (!courseId.value) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/kcgl_chapter_list',
      method: 'post',
      data: { main_id: courseId.value }
    });
    if (res.code === 200) {
      chapterList.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
    }
  } catch (e) {
    ElMessage.error('章节列表加载失败');
  }
};

// 加载考试列表（通用列表接口，lc_kcgl 不在数据服务白名单内）
const loadExamList = async () => {
  try {
    const res = await request({ url: '/lowCode/data/lc_kcgl/list', method: 'get', params: { pageNum: 1, pageSize: 100 } });
    if (res.code === 200) {
      examList.value = res.rows || [];
    }
  } catch (e) {
    ElMessage.error('考试列表加载失败');
  }
};

// 加载关联考试信息
const loadExamInfo = async () => {
  const examId = form.kcgl_id;
  if (examId && String(examId) !== '') {
    try {
      const res = await request({ url: `/lowCode/data/lc_kcgl/${examId}`, method: 'get' });
      if (res.code === 200 && res.data) {
        examInfo.value = res.data;
      } else {
        examInfo.value = null;
      }
    } catch (e) {
      examInfo.value = null;
    }
  } else {
    examInfo.value = null;
  }
};

// 提交课程表单
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (e) {
    return;
  }
  saving.value = true;
  try {
    const res = form.id
      ? await request({ url: `/lowCode/data/lc_kc/${form.id}`, method: 'put', data: form })
      : await request({ url: '/lowCode/data/lc_kc', method: 'post', data: form });
    if (res.code === 200) {
      ElMessage.success('保存成功');
      await loadCourseDetail();
    }
  } finally {
    saving.value = false;
  }
};

// 章节操作
const openChapterDialog = (mode, row) => {
  chapterDialogMode.value = mode;
  if (row) {
    Object.assign(chapterForm, row);
  } else {
    Object.assign(chapterForm, {
      id: null,
      title: '',
      category_id: null,
      sort_num: chapterList.value.length + 1,
      is_free: '0',
      preview_duration: 0,
      publish_state: null,
      summary: '',
      detail_content: '',
      attachment: [],
      video_upload: '',
      audio_upload: '',
      external_link: '',
      reference: [],
      code: ''
    });
  }
  chapterDialogVisible.value = true;
};

const handleChapterSave = async () => {
  if (!chapterFormRef.value) return;
  try {
    await chapterFormRef.value.validate();
  } catch (e) {
    return;
  }
  try {
    if (chapterForm.id) {
      await request({ url: `/lowCode/data/lc_zj/${chapterForm.id}`, method: 'put', data: chapterForm });
    } else {
      const res = await request({ url: '/lowCode/data/lc_zj', method: 'post', data: chapterForm });
      const newId = res.data?.id || res.data;
      if (newId) {
        await request({ url: '/lowCode/data/relations/bind', method: 'post', data: {
          mainTable: 'lc_kc', mainId: courseId.value, fieldName: 'chapter_ids', relateTable: 'lc_zj', relateIds: [newId]
        }});
      }
    }
    ElMessage.success('章节保存成功');
    chapterDialogVisible.value = false;
    await loadChapterList();
  } catch (e) {
    ElMessage.error('章节保存失败');
  }
};

const handleChapterDelete = async (row) => {
  await ElMessageBox.confirm(`确认删除章节「${row.title}」？`, '提示', { type: 'warning' });
  await request({ url: `/lowCode/data/lc_zj/${row.id}`, method: 'delete' });
  ElMessage.success('删除成功');
  await loadChapterList();
};

const handleBatchDeleteChapters = async () => {
  if (selectedChapterRows.value.length === 0) {
    ElMessage.warning('请选择要删除的章节');
    return;
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selectedChapterRows.value.length} 个章节？`, '提示', { type: 'warning' });
  for (const row of selectedChapterRows.value) {
    await request({ url: `/lowCode/data/lc_zj/${row.id}`, method: 'delete' });
  }
  ElMessage.success('批量删除成功');
  await loadChapterList();
};

const handleChapterSelectionChange = (rows) => {
  selectedChapterRows.value = rows;
};

const handleChapterUp = async (row) => {
  const index = chapterList.value.findIndex(item => item.id === row.id);
  if (index <= 0) return;
  const prev = chapterList.value[index - 1];
  const tempSort = prev.sort_num;
  prev.sort_num = row.sort_num;
  row.sort_num = tempSort;
  await request({ url: `/lowCode/data/lc_zj/${row.id}`, method: 'put', data: { id: row.id, sort_num: row.sort_num } });
  await request({ url: `/lowCode/data/lc_zj/${prev.id}`, method: 'put', data: { id: prev.id, sort_num: prev.sort_num } });
  ElMessage.success('上移成功');
  await loadChapterList();
};

const handleChapterDown = async (row) => {
  const index = chapterList.value.findIndex(item => item.id === row.id);
  if (index < chapterList.value.length - 1) {
    const next = chapterList.value[index + 1];
    const tempSort = next.sort_num;
    next.sort_num = row.sort_num;
    row.sort_num = tempSort;
    await request({ url: `/lowCode/data/lc_zj/${row.id}`, method: 'put', data: { id: row.id, sort_num: row.sort_num } });
    await request({ url: `/lowCode/data/lc_zj/${next.id}`, method: 'put', data: { id: next.id, sort_num: next.sort_num } });
    ElMessage.success('下移成功');
    await loadChapterList();
  }
};

const handleChapterDialogClose = () => {
  loadChapterList();
};

// 考试操作
const openSelectExamDialog = () => {
  loadExamList();
  selectExamVisible.value = true;
};

const selectExam = async (row) => {
  await request({ url: '/lowCode/data/relations/bind', method: 'post', data: {
    mainTable: 'lc_kc', mainId: courseId.value, fieldName: 'kcgl_id', relateTable: 'lc_kcgl', relateIds: [row.id]
  }});
  selectExamVisible.value = false;
  ElMessage.success(`已选择考试「${row.title}」`);
  await loadCourseDetail();
};

const openExamDetailDialog = (row) => {
  Object.assign(examDetail, row);
  examDetailVisible.value = true;
};

const unbindExam = async () => {
  await ElMessageBox.confirm('确认解除当前课程与考试的绑定？', '提示', { type: 'warning' });
  const relateIds = form.kcgl_id ? [form.kcgl_id] : [];
  await request({ url: '/lowCode/data/relations/unbind', method: 'post', data: {
    mainTable: 'lc_kc', mainId: courseId.value, fieldName: 'kcgl_id', relateTable: 'lc_kcgl', relateIds
  }});
  form.kcgl_id = null;
  examInfo.value = null;
  ElMessage.success('已解除关联');
  await loadCourseDetail();
};

const handleSelectExamDialogClose = () => {
  loadExamList();
};

const handleExamDialogClose = () => {
  loadExamInfo();
};

// 页面初始化
onMounted(async () => {
  await loadCategoryTree();
  await loadCourseDetail();
  await loadChapterList();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.section-card {
  margin-bottom: 20px;
}
.section-card .el-card__header {
  background: linear-gradient(90deg, #f0f9ff 0%, #e6f7ff 100%);
  font-weight: 600;
}
.toolbar {
  margin-bottom: 16px;
}
.form-actions {
  text-align: center;
  padding: 20px 0;
}
.el-form-item {
  margin-bottom: 18px;
}
</style>
