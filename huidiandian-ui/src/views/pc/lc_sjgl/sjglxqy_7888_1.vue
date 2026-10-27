<template>
  <div class="exam-paper-detail-page">
    <!-- SEO -->
    <title>试卷管理详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,试卷管理,试题管理,组卷策略,在线学习">
    <meta name="description" content="试卷管理详情页，用于在线学习考试系统中试卷基础信息维护、大题管理、试题关联与附件资料集中管理，支持新增、编辑、查看试卷数据。">

    <!-- 页签布局 -->
    <el-tabs v-model="activeTab" class="paper-tabs" type="border-card">
      <!-- ==================== 基本信息页签 ==================== -->
      <el-tab-pane label="基本信息" name="baseInfo" lazy>
        <!-- LC_DYNAMIC_START: form_lc_sjgl -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          :disabled="isViewMode"
          class="paper-form"
          data-lc-type="form"
          data-lc-table="lc_sjgl"
          data-lc-desc="试卷管理基本信息表单"
        >
          <!-- 分组一：基本信息 -->
          <div class="form-group-card" v-show="basicGroupExpanded">
            <div class="group-header" @click="basicGroupExpanded = !basicGroupExpanded">
              <span class="group-title">
                <i class="el-icon-info"></i> 基本信息
              </span>
              <i :class="basicGroupExpanded ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div class="group-body" v-show="basicGroupExpanded">
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="试卷名称" prop="title">
                    <el-input v-model="form.title" placeholder="请输入试卷名称" maxlength="100" show-word-limit />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="试卷分类" prop="category_id">
                    <!-- LC_DYNAMIC_START: options_lc_sjgl_category_id -->
                    <el-select
                      v-model="form.category_id"
                      placeholder="请选择试卷分类"
                      style="width: 100%"
                      data-lc-type="options"
                      data-lc-desc="试卷分类下拉选项"
                      clearable
                      filterable
                    >
                      <el-option v-for="opt in paperCategoryOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="考试类型" prop="kslx">
                    <!-- LC_DYNAMIC_START: options_lc_sjgl_kslx -->
                    <el-select
                      v-model="form.kslx"
                      placeholder="请选择考试类型"
                      style="width: 100%"
                      data-lc-type="options"
                      data-lc-desc="考试类型下拉选项"
                      clearable
                      filterable
                    >
                      <el-option v-for="opt in examTypeOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
                    </el-select>
                    <!-- LC_DYNAMIC_END -->
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="试卷编号" prop="sgbh">
                    <el-input v-model="form.sgbh" placeholder="系统自动生成" readonly />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="总分" prop="zjfs">
                    <el-input-number
                      v-model="form.zjfs"
                      :min="0"
                      :max="999"
                      :precision="0"
                      placeholder="请输入总分"
                      style="width: 100%"
                      controls-position="right"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="及格分数" prop="jgx">
                    <el-input-number
                      v-model="form.jgx"
                      :min="0"
                      :max="999"
                      :precision="0"
                      placeholder="请输入及格分数"
                      style="width: 100%"
                      controls-position="right"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="考试时长（分钟）" prop="kssc">
                    <el-input-number
                      v-model="form.kssc"
                      :min="1"
                      :max="9999"
                      :precision="0"
                      placeholder="请输入考试时长"
                      style="width: 100%"
                      controls-position="right"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 分组二：扩展设置 -->
          <div class="form-group-card" style="margin-top: 24px" v-show="extGroupExpanded">
            <div class="group-header" @click="extGroupExpanded = !extGroupExpanded">
              <span class="group-title">
                <i class="el-icon-setting"></i> 扩展设置
              </span>
              <i :class="extGroupExpanded ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="group-toggle-icon"></i>
            </div>
            <div class="group-body" v-show="extGroupExpanded">
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="是否计时" prop="sfjs">
                    <el-switch v-model="form.sfjs" active-text="计时" inactive-text="不计时" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="显示答案" prop="sfxads">
                    <el-switch v-model="form.sfxads" active-text="显示" inactive-text="不显示" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="是否启用" prop="sfqy">
                    <el-switch v-model="form.sfqy" active-text="启用" inactive-text="禁用" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="24">
                <el-col :span="24">
                  <el-form-item label="备注说明" prop="summary">
                    <el-input
                      v-model="form.summary"
                      type="textarea"
                      :rows="4"
                      placeholder="请输入备注说明"
                      maxlength="500"
                      show-word-limit
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- ==================== 大题信息页签 ==================== -->
      <el-tab-pane label="大题信息" name="bigQuestion" lazy>
        <div class="tab-content-wrapper">
          <!-- 操作按钮区 -->
          <div class="tab-toolbar">
            <el-button type="primary" icon="el-icon-plus" @click="handleAddBigQuestion" :disabled="isViewMode">
              添加大题
            </el-button>
            <span class="total-count">共 {{ bigQuestionList.length }} 道大题</span>
          </div>

          <!-- LC_DYNAMIC_START: table_lc_dtgl -->
          <el-table
            :data="bigQuestionList"
            stripe
            border
            style="width: 100%; margin-top: 16px"
            data-lc-type="table"
            data-lc-table="lc_dtgl"
            data-lc-desc="试卷关联大题列表"
            empty-text="暂无大题数据"
          >
            <el-table-column type="index" label="大题序号" width="90" align="center" />
            <el-table-column label="大题名称" min-width="160">
              <template #default="{ row }">
                <el-link type="primary" @click="handleViewBigQuestionDetail(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="category_id" label="题型" width="110" align="center">
              <template #default="{ row }">
                {{ getQuestionTypeText(row.category_id) }}
              </template>
            </el-table-column>
            <el-table-column prop="ctfs" label="出题方式" width="110" align="center">
              <template #default="{ row }">
                {{ getQuestionMethodText(row.ctfs) }}
              </template>
            </el-table-column>
            <el-table-column prop="mrfz" label="每题分值" width="100" align="center" />
            <el-table-column prop="tmsl" label="题数" width="80" align="center" />
            <el-table-column label="满分" width="90" align="center">
              <template #default="{ row }">
                <span class="full-score">{{ (row.mrfz || 0) * (row.tmsl || 0) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="dtpx" label="排序" width="80" align="center" />
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="text" icon="el-icon-edit" @click="handleEditBigQuestion(row)" :disabled="isViewMode">
                  修改
                </el-button>
                <el-button type="text" icon="el-icon-delete" class="danger-text" @click="handleDeleteBigQuestion(row)" :disabled="isViewMode">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- ==================== 附件资料页签 ==================== -->
      <el-tab-pane label="附件资料" name="attachment" lazy>
        <div class="tab-content-wrapper">
          <div class="tab-toolbar">
            <el-upload
              :show-file-list="false"
              :action="getUploadAction('lc_sjgl')"
              :headers="uploadHeaders"
              :before-upload="handleBeforeUpload"
              :on-success="handleUploadSuccess"
              :on-error="handleUploadError"
              accept=".pdf,.doc,.docx,.xls,.xlsx,.png,.jpg,.jpeg,.gif"
              :disabled="isViewMode"
            >
              <el-button type="primary" icon="el-icon-upload2" :disabled="isViewMode">上传附件</el-button>
            </el-upload>
            <span class="total-count">共 {{ attachmentList.length }} 个附件</span>
          </div>

          <!-- LC_DYNAMIC_START: list_attachment -->
          <el-table
            :data="attachmentList"
            stripe
            border
            style="width: 100%; margin-top: 16px"
            data-lc-type="list"
            data-lc-desc="试卷关联附件资料列表"
            empty-text="暂无附件"
          >
            <el-table-column label="附件名称" min-width="200">
              <template #default="{ row }">
                <el-link type="primary" @click="handleDownloadAttachment(row)">
                  <i class="el-icon-paperclip"></i> {{ row.original_name }}
                </el-link>
              </template>
            </el-table-column>
            <el-table-column label="文件大小" width="120" align="center">
              <template #default="{ row }">
                {{ formatFileSize(row.file_size) }}
              </template>
            </el-table-column>
            <el-table-column prop="upload_time" label="上传时间" width="180" align="center" />
            <el-table-column prop="file_ext" label="附件类型" width="110" align="center">
              <template #default="{ row }">
                <el-tag size="small" type="info">{{ row.file_ext?.toUpperCase() }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  type="text"
                  icon="el-icon-view"
                  @click="handlePreviewAttachment(row)"
                  :disabled="!canPreview(row.file_ext)"
                >
                  预览
                </el-button>
                <el-button type="text" icon="el-icon-download" @click="handleDownloadAttachment(row)">下载</el-button>
                <el-button type="text" icon="el-icon-delete" class="danger-text" @click="handleDeleteAttachment(row)" :disabled="isViewMode">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 底部固定操作按钮区 -->
    <div class="footer-actions">
      <el-button type="primary" icon="el-icon-check" :loading="saveLoading" @click="handleSave">
        保存
      </el-button>
      <el-button icon="el-icon-close" @click="handleCancel">取消</el-button>
    </div>

    <!-- ==================== 大题添加/修改弹窗 ==================== -->
    <el-dialog
      v-model="bigQuestionDialogVisible"
      :title="bigQuestionDialogTitle"
      width="80%"
      top="10vh"
      destroy-on-close
      @close="handleBigQuestionDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_dtgl_dialog -->
      <el-form
        ref="bigQuestionFormRef"
        :model="bigQuestionForm"
        :rules="bigQuestionRules"
        label-width="110px"
        class="dialog-form"
        data-lc-type="form"
        data-lc-table="lc_dtgl"
        data-lc-desc="大题管理保存表单"
      >
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="大题名称" prop="title">
              <el-input v-model="bigQuestionForm.title" placeholder="请输入大题名称" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题型" prop="category_id">
              <el-select v-model="bigQuestionForm.category_id" placeholder="请选择题型" style="width: 100%" clearable filterable>
                <el-option v-for="opt in dtTypeOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="出题方式" prop="ctfs">
              <el-select v-model="bigQuestionForm.ctfs" placeholder="请选择出题方式" style="width: 100%" clearable filterable>
                <el-option v-for="opt in questionMethodOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="大题编号" prop="dtbh">
              <el-input v-model="bigQuestionForm.dtbh" placeholder="系统自动生成" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="每题分值" prop="mrfz">
              <el-input-number v-model="bigQuestionForm.mrfz" :min="0" :max="100" :precision="1" placeholder="请输入每题分值" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题数" prop="tmsl">
              <el-input-number v-model="bigQuestionForm.tmsl" :min="0" :max="999" :precision="0" placeholder="请输入题数" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="排序" prop="dtpx">
              <el-input-number v-model="bigQuestionForm.dtpx" :min="0" :max="999" :precision="0" placeholder="请输入排序" style="width: 100%" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="24">
          <el-col :span="24">
            <el-form-item label="答题说明" prop="summary">
              <el-input v-model="bigQuestionForm.summary" type="textarea" :rows="3" placeholder="请输入答题说明" maxlength="500" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="bigQuestionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="bigQuestionSaveLoading" @click="handleSaveBigQuestion">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 大题详情弹窗 ==================== -->
    <el-dialog
      v-model="bigQuestionDetailVisible"
      title="大题详情"
      width="80%"
      top="10vh"
      destroy-on-close
      @close="handleBigQuestionDetailClose"
    >
      <div class="detail-dialog-content" v-if="currentBigQuestionDetail">
        <el-descriptions :column="2" border size="medium" style="margin-bottom: 20px">
          <el-descriptions-item label="大题名称">{{ currentBigQuestionDetail.title }}</el-descriptions-item>
          <el-descriptions-item label="题型">{{ getQuestionTypeText(currentBigQuestionDetail.category_id) }}</el-descriptions-item>
          <el-descriptions-item label="出题方式">{{ getQuestionMethodText(currentBigQuestionDetail.ctfs) }}</el-descriptions-item>
          <el-descriptions-item label="每题分值">{{ currentBigQuestionDetail.mrfz }}</el-descriptions-item>
          <el-descriptions-item label="题数">{{ currentBigQuestionDetail.tmsl }}</el-descriptions-item>
          <el-descriptions-item label="满分">{{ (currentBigQuestionDetail.mrfz || 0) * (currentBigQuestionDetail.tmsl || 0) }}</el-descriptions-item>
          <el-descriptions-item label="排序">{{ currentBigQuestionDetail.dtpx }}</el-descriptions-item>
          <el-descriptions-item label="大题编号">{{ currentBigQuestionDetail.dtbh }}</el-descriptions-item>
          <el-descriptions-item label="答题说明" :span="2">{{ currentBigQuestionDetail.summary || '-' }}</el-descriptions-item>
        </el-descriptions>

        <h4 class="section-subtitle">关联试题列表（共 {{ bigQuestionDetailQuestions.length }} 题）</h4>
        <!-- LC_DYNAMIC_START: table_lc_stgl -->
        <el-table
          :data="bigQuestionDetailQuestions"
          stripe
          border
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_stgl"
          data-lc-desc="大题详情关联试题列表"
          empty-text="暂无试题"
        >
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="试题名称" min-width="180">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewQuestionDetail(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="stlx" label="试题类型" width="100" align="center">
            <template #default="{ row }">
              {{ getStTypeText(row.stlx) }}
            </template>
          </el-table-column>
          <el-table-column prop="nddj" label="难度等级" width="100" align="center">
            <template #default="{ row }">
              {{ getDifficultyText(row.nddj) }}
            </template>
          </el-table-column>
          <el-table-column prop="sjfs" label="建议分数" width="100" align="center" />
        </el-table>
        <!-- LC_DYNAMIC_END -->
      </div>
      <template #footer>
        <el-button @click="bigQuestionDetailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 试题详情弹窗 ==================== -->
    <el-dialog
      v-model="questionDetailVisible"
      title="试题详情"
      width="80%"
      top="10vh"
      destroy-on-close
      @close="handleQuestionDetailClose"
    >
      <div class="detail-dialog-content" v-if="currentQuestionDetail">
        <el-descriptions :column="2" border size="medium" style="margin-bottom: 20px">
          <el-descriptions-item label="试题名称">{{ currentQuestionDetail.title }}</el-descriptions-item>
          <el-descriptions-item label="试题编号">{{ currentQuestionDetail.stbh }}</el-descriptions-item>
          <el-descriptions-item label="试题类型">{{ getStTypeText(currentQuestionDetail.stlx) }}</el-descriptions-item>
          <el-descriptions-item label="难度等级">{{ getDifficultyText(currentQuestionDetail.nddj) }}</el-descriptions-item>
          <el-descriptions-item label="建议分数">{{ currentQuestionDetail.sjfs }}</el-descriptions-item>
          <el-descriptions-item label="是否启用">
            <el-tag :type="currentQuestionDetail.sfqy ? 'success' : 'danger'" size="small">
              {{ currentQuestionDetail.sfqy ? '启用' : '禁用' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <h4 class="section-subtitle">试题内容</h4>
        <div class="rich-content-box" v-html="currentQuestionDetail.stnr || '<p>暂无试题内容</p>'"></div>

        <h4 class="section-subtitle">试题选项（共 {{ currentQuestionOptions.length }} 项）</h4>
        <!-- LC_DYNAMIC_START: table_lc_stxx -->
        <el-table
          :data="currentQuestionOptions"
          stripe
          border
          style="width: 100%"
          data-lc-type="table"
          data-lc-table="lc_stxx"
          data-lc-desc="试题选项列表"
          empty-text="暂无选项"
        >
          <el-table-column prop="xxbh" label="选项编号" width="100" align="center" />
          <el-table-column prop="xxnr" label="选项内容" min-width="200" />
          <el-table-column label="是否正确" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.sfzq ? 'success' : 'info'" size="small">{{ row.sfzq ? '正确' : '错误' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="xxpx" label="排序" width="80" align="center" />
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <h4 class="section-subtitle">参考答案</h4>
        <div class="rich-content-box" v-html="currentQuestionDetail.da || '<p>暂无参考答案</p>'"></div>

        <h4 class="section-subtitle">解析</h4>
        <div class="rich-content-box" v-html="currentQuestionDetail.jx || '<p>暂无解析</p>'"></div>
      </div>
      <template #footer>
        <el-button @click="questionDetailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 附件预览弹窗 ==================== -->
    <el-dialog
      v-model="attachmentPreviewVisible"
      title="附件预览"
      width="80%"
      top="5vh"
      destroy-on-close
      @close="handleAttachmentPreviewClose"
    >
      <div class="attachment-preview-box" v-if="currentPreviewAttachment">
        <template v-if="canPreview(currentPreviewAttachment.file_ext)">
          <img
            v-if="isImageFile(currentPreviewAttachment.file_ext)"
            :src="currentPreviewAttachment.preview_url || currentPreviewAttachment.file_path || 'https://placehold.co/600x400?text=Preview'"
            alt="附件预览"
            class="preview-image"
          />
          <iframe
            v-else
            :src="currentPreviewAttachment.preview_url || currentPreviewAttachment.file_path || 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf'"
            class="preview-iframe"
            frameborder="0"
          ></iframe>
        </template>
        <el-empty v-else description="该文件类型不支持预览" />
      </div>
      <template #footer>
        <el-button @click="attachmentPreviewVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

// ==================== 路由 ====================
const route = useRoute();
const router = useRouter();

// ==================== 页面状态 ====================
const activeTab = ref('baseInfo');
const formRef = ref(null);
const bigQuestionFormRef = ref(null);
const saveLoading = ref(false);
const bigQuestionSaveLoading = ref(false);

// 展开收起状态
const basicGroupExpanded = ref(true);
const extGroupExpanded = ref(true);

// 模式判断
const isViewMode = computed(() => route.query.mode === 'view');
const isEditMode = computed(() => route.query.mode === 'edit' || route.query.mode === 'update');
const isNewMode = computed(() => !route.query.id || route.query.id === '0' || route.query.id === 'null' || route.query.id === 'undefined');

// ==================== 表单数据 ====================
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  sgbh: '',
  kslx: null,
  zjfs: null,
  jgx: null,
  kssc: null,
  sfjs: true,
  sfxads: false,
  sfqy: true,
  dtgl_ids: []
});

const rules = {
  title: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试卷分类', trigger: 'change' }],
  kslx: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  zjfs: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  jgx: [{ required: true, message: '请输入及格分数', trigger: 'blur' }],
  kssc: [{ required: true, message: '请输入考试时长', trigger: 'blur' }]
};

// ==================== 下拉选项（字典动态加载） ====================
const paperCategoryOptions = ref([]);
const examTypeOptions = ref([]);
const dtTypeOptions = ref([]);
const questionMethodOptions = ref([]);
const stTypeOptions = ref([]);
const difficultyOptions = ref([]);

async function loadCategoryOptions(categoryType, target) {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find((item) => !item.parentId || item.parentId === 0);
    const children = (root && Array.isArray(root.children) ? root.children : data) || [];
    // 字典字段实际存中文值（部分脏数据存字典ID）：option 的 id/name 用中文 label 作为选中值，rawId 保留字典ID用于展示兼容
    target.value = children.map((item) => ({ id: item.label || item.name, name: item.label || item.name, rawId: item.id }));
  }
}

// ==================== 大题数据 ====================
const bigQuestionList = ref([]);
const bigQuestionDialogVisible = ref(false);
const bigQuestionDetailVisible = ref(false);
const bigQuestionDialogTitle = ref('添加大题');
const editingBigQuestionId = ref(null);

const bigQuestionForm = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  dtbh: '',
  ctfs: null,
  mrfz: null,
  tmsl: null,
  dtpx: null,
  zjclgl_ids: []
});

const bigQuestionRules = {
  title: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择题型', trigger: 'change' }],
  ctfs: [{ required: true, message: '请选择出题方式', trigger: 'change' }],
  mrfz: [{ required: true, message: '请输入每题分值', trigger: 'blur' }],
  tmsl: [{ required: true, message: '请输入题数', trigger: 'blur' }]
};

// ==================== 大题详情相关 ====================
const currentBigQuestionDetail = ref(null);
const bigQuestionDetailQuestions = ref([]);

// ==================== 试题详情相关 ====================
const questionDetailVisible = ref(false);
const currentQuestionDetail = ref(null);
const currentQuestionOptions = ref([]);

// ==================== 附件数据 ====================
const attachmentList = ref([]);
const attachmentPreviewVisible = ref(false);
const currentPreviewAttachment = ref(null);
const uploadHeaders = ref({ 'X-App-Id': sessionStorage.getItem('App-Id') || '' });

// ==================== 工具方法 ====================
const generatePaperCode = () => {
  const now = new Date();
  const timestamp = now.getFullYear().toString() +
    (now.getMonth() + 1).toString().padStart(2, '0') +
    now.getDate().toString().padStart(2, '0') +
    now.getHours().toString().padStart(2, '0') +
    now.getMinutes().toString().padStart(2, '0') +
    now.getSeconds().toString().padStart(2, '0');
  const random = Math.floor(1000 + Math.random() * 9000).toString();
  return `SJ${timestamp}${random}`;
};

const generateBigQuestionCode = () => {
  const now = new Date();
  const timestamp = now.getFullYear().toString() +
    (now.getMonth() + 1).toString().padStart(2, '0') +
    now.getDate().toString().padStart(2, '0') +
    now.getHours().toString().padStart(2, '0') +
    now.getMinutes().toString().padStart(2, '0') +
    now.getSeconds().toString().padStart(2, '0');
  const random = Math.floor(100 + Math.random() * 900).toString();
  return `DT${timestamp}${random}`;
};

function isTrue(val) {
  return val === true || val === 1 || val === '1';
}

function safeJsonParse(str) {
  if (!str) return [];
  if (Array.isArray(str)) return str;
  if (typeof str === 'string') {
    try { return JSON.parse(str); } catch (e) { return []; }
  }
  return [];
}

function findOptionText(options, val) {
  if (val === null || val === undefined || val === '') return '-';
  const found = options.find((item) =>
    String(item.id) === String(val) || String(item.name) === String(val) || String(item.rawId) === String(val)
  );
  return found ? found.name : String(val);
}

const getQuestionTypeText = (typeId) => findOptionText(dtTypeOptions.value, typeId);
const getStTypeText = (typeId) => findOptionText(stTypeOptions.value, typeId);
const getQuestionMethodText = (methodId) => findOptionText(questionMethodOptions.value, methodId);
const getDifficultyText = (levelId) => findOptionText(difficultyOptions.value, levelId);

const getUploadAction = (tableName) => `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tableName}`;

const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB'];
  const index = Math.floor(Math.log(bytes) / Math.log(1024));
  return `${(bytes / Math.pow(1024, index)).toFixed(1)} ${units[index]}`;
};

const canPreview = (fileExt) => {
  return ['pdf', 'png', 'jpg', 'jpeg', 'gif'].includes(fileExt?.toLowerCase());
};

const isImageFile = (fileExt) => {
  return ['png', 'jpg', 'jpeg', 'gif'].includes(fileExt?.toLowerCase());
};

// ==================== 数据加载方法 ====================
const loadPaperDetail = async () => {
  const paperId = route.query.id;
  if (paperId && !isNewMode.value) {
    try {
      const res = await request({ url: `/lowCode/data/lc_sjgl/${paperId}`, method: 'get' });
      if (res.code === 200 && res.data) {
        const row = res.data;
        Object.assign(form, row);
        form.sfjs = isTrue(form.sfjs);
        form.sfxads = isTrue(form.sfxads);
        form.sfqy = isTrue(form.sfqy);
        form.zjfs = row.zjfs === null || row.zjfs === undefined || row.zjfs === '' ? null : Number(row.zjfs);
        form.jgx = row.jgx === null || row.jgx === undefined || row.jgx === '' ? null : Number(row.jgx);
        form.kssc = row.kssc === null || row.kssc === undefined || row.kssc === '' ? null : Number(row.kssc);
        attachmentList.value = safeJsonParse(form.attachment);
      }
    } catch (error) {
      // 加载失败静默处理，页面保持空表单
    }
  } else {
    // 新增模式：自动生成试卷编号
    form.sgbh = generatePaperCode();
    attachmentList.value = [];
  }
};

const loadBigQuestions = async () => {
  const paperId = route.query.id;
  if (!paperId || isNewMode.value) {
    bigQuestionList.value = [];
    return;
  }
  try {
    const res = await request({
      url: '/api/lc/data-service/sjglxqy_dtgl_list',
      method: 'post',
      data: { mainId: paperId }
    });
    if (res.code === 200) {
      bigQuestionList.value = Array.isArray(res.data) ? res.data : [];
    }
  } catch (error) {
    bigQuestionList.value = [];
  }
};

const loadAttachments = () => {
  attachmentList.value = safeJsonParse(form.attachment);
};

// ==================== 基本信息保存/取消 ====================
const handleSave = async () => {
  if (isViewMode.value) {
    ElMessage.info('当前为查看模式，无法保存');
    return;
  }
  try {
    await formRef.value.validate();
    saveLoading.value = true;
    const postData = { ...form };
    postData.attachment = JSON.stringify(attachmentList.value);
    postData.sfjs = form.sfjs ? '1' : '0';
    postData.sfxads = form.sfxads ? '1' : '0';
    postData.sfqy = form.sfqy ? '1' : '0';
    const isEdit = !isNewMode.value && !!form.id;
    const url = isEdit ? `/lowCode/data/lc_sjgl/${form.id}` : '/lowCode/data/lc_sjgl';
    const method = isEdit ? 'put' : 'post';
    const res = await request({ url, method, data: postData });
    if (res.code === 200) {
      ElMessage.success(isNewMode.value ? '新增成功' : '修改成功');
      router.push('/dynamic/lc_sjgl/sjglgl_7888_0');
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    // 表单校验失败或请求异常时不额外提示
  } finally {
    saveLoading.value = false;
  }
};

const handleCancel = () => {
  router.push('/dynamic/lc_sjgl/sjglgl_7888_0');
};

// ==================== 大题管理方法 ====================
const handleAddBigQuestion = () => {
  if (isViewMode.value) return;
  editingBigQuestionId.value = null;
  bigQuestionDialogTitle.value = '添加大题';
  Object.keys(bigQuestionForm).forEach((key) => {
    bigQuestionForm[key] = key === 'dtpx' ? (bigQuestionList.value.length + 1) : null;
  });
  bigQuestionForm.title = '';
  bigQuestionForm.summary = '';
  bigQuestionForm.category_id = null;
  bigQuestionForm.ctfs = null;
  bigQuestionForm.mrfz = null;
  bigQuestionForm.tmsl = null;
  bigQuestionForm.dtbh = generateBigQuestionCode();
  bigQuestionDialogVisible.value = true;
};

const handleEditBigQuestion = (row) => {
  if (isViewMode.value) return;
  editingBigQuestionId.value = row.id;
  bigQuestionDialogTitle.value = '修改大题';
  bigQuestionForm.id = row.id;
  bigQuestionForm.title = row.title;
  bigQuestionForm.summary = row.summary;
  bigQuestionForm.category_id = row.category_id;
  bigQuestionForm.dtbh = row.dtbh;
  bigQuestionForm.ctfs = row.ctfs;
  bigQuestionForm.mrfz = row.mrfz;
  bigQuestionForm.tmsl = row.tmsl;
  bigQuestionForm.dtpx = row.dtpx;
  bigQuestionForm.zjclgl_ids = row.zjclgl_ids || [];
  bigQuestionDialogVisible.value = true;
};

const handleSaveBigQuestion = async () => {
  try {
    await bigQuestionFormRef.value.validate();
    bigQuestionSaveLoading.value = true;
    const isEdit = !!editingBigQuestionId.value;
    const postData = { ...bigQuestionForm };
    if (isEdit) {
      delete postData.id;
    }
    const url = isEdit ? `/lowCode/data/lc_dtgl/${editingBigQuestionId.value}` : '/lowCode/data/lc_dtgl';
    const method = isEdit ? 'put' : 'post';
    const res = await request({ url, method, data: postData });
    if (res.code === 200) {
      if (!isEdit && form.id) {
        // 新增大题后关联到当前试卷（dtgl_ids）
        const newId = res.data && typeof res.data === 'object' ? res.data.id : res.data;
        if (newId) {
          const ids = Array.isArray(form.dtgl_ids) ? form.dtgl_ids.slice() : [];
          if (!ids.some((x) => String(x) === String(newId))) {
            ids.push(String(newId));
            await request({ url: `/lowCode/data/lc_sjgl/${form.id}`, method: 'put', data: { ...form, dtgl_ids: ids } });
          }
        }
      }
      ElMessage.success(isEdit ? '大题修改成功' : '大题添加成功');
      bigQuestionDialogVisible.value = false;
      loadBigQuestions();
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    // 校验失败或请求异常时不额外提示
  } finally {
    bigQuestionSaveLoading.value = false;
  }
};

const handleDeleteBigQuestion = (row) => {
  if (isViewMode.value) return;
  ElMessageBox.confirm(`确认删除大题「${row.title}」吗？删除后关联的试题数据将同步删除。`, '删除确认', {
    confirmButtonText: '确认删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      await request({ url: `/lowCode/data/lc_dtgl/${row.id}`, method: 'delete' });
      ElMessage.success('大题删除成功');
      loadBigQuestions();
    })
    .catch(() => {});
};

// ==================== 大题详情方法 ====================
const handleViewBigQuestionDetail = async (row) => {
  currentBigQuestionDetail.value = row;
  bigQuestionDetailQuestions.value = [];
  bigQuestionDetailVisible.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/sjglxqy_stgl_list',
      method: 'post',
      data: { dtId: row.id }
    });
    if (res.code === 200) {
      bigQuestionDetailQuestions.value = Array.isArray(res.data) ? res.data : [];
    }
  } catch (error) {
    bigQuestionDetailQuestions.value = [];
  }
};

const handleBigQuestionDialogClose = () => {
  loadBigQuestions();
};

const handleBigQuestionDetailClose = () => {
  currentBigQuestionDetail.value = null;
  bigQuestionDetailQuestions.value = [];
  loadBigQuestions();
};

// ==================== 试题详情方法 ====================
const handleViewQuestionDetail = async (question) => {
  currentQuestionDetail.value = question;
  currentQuestionOptions.value = [];
  questionDetailVisible.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/sjglxqy_stxx_list',
      method: 'post',
      data: { stId: question.id }
    });
    if (res.code === 200) {
      currentQuestionOptions.value = Array.isArray(res.data) ? res.data : [];
    }
  } catch (error) {
    currentQuestionOptions.value = [];
  }
};

const handleQuestionDetailClose = () => {
  currentQuestionDetail.value = null;
  currentQuestionOptions.value = [];
};

// ==================== 附件管理方法 ====================
const handleBeforeUpload = (file) => {
  const allowExt = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'png', 'jpg', 'jpeg', 'gif'];
  const ext = (file.name.split('.').pop() || '').toLowerCase();
  if (!allowExt.includes(ext)) {
    ElMessage.warning('不支持该文件类型');
    return false;
  }
  return true;
};

const handleUploadSuccess = (response, file) => {
  if (response && response.code === 200) {
    const data = response.data || {};
    attachmentList.value.unshift({
      original_name: data.original_name || data.file_name || data.name || file.name,
      file_path: data.file_path || data.url || '',
      file_size: data.file_size || data.size || file.size,
      file_ext: data.file_ext || data.ext || (file.name.split('.').pop() || '').toLowerCase(),
      upload_time: data.upload_time || data.create_time || ''
    });
    ElMessage.success('附件上传成功');
  } else {
    ElMessage.error((response && response.msg) || '附件上传失败');
  }
};

const handleUploadError = () => {
  ElMessage.error('附件上传失败');
};

const handleDownloadAttachment = (row) => {
  const url = row.file_path || row.url || row.preview_url;
  if (url) {
    window.open(url, '_blank');
  } else {
    ElMessage.warning('文件地址不存在');
  }
};

const handlePreviewAttachment = (row) => {
  if (!canPreview(row.file_ext)) {
    ElMessage.warning('该文件类型不支持预览');
    return;
  }
  currentPreviewAttachment.value = row;
  attachmentPreviewVisible.value = true;
};

const handleDeleteAttachment = (row) => {
  if (isViewMode.value) return;
  ElMessageBox.confirm(`确认删除附件「${row.original_name}」吗？`, '删除确认', {
    confirmButtonText: '确认删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      attachmentList.value = attachmentList.value.filter((item) => item !== row);
      ElMessage.success('附件已移除，点击保存后生效');
    })
    .catch(() => {});
};

const handleAttachmentPreviewClose = () => {
  currentPreviewAttachment.value = null;
};

// ==================== 生命周期 ====================
onMounted(() => {
  // 默认选中基本信息页签
  activeTab.value = 'baseInfo';
  loadCategoryOptions('lc_sjgl_category_id', paperCategoryOptions);
  loadCategoryOptions('lc_sjgl_kslx', examTypeOptions);
  loadCategoryOptions('lc_dtgl_category_id', dtTypeOptions);
  loadCategoryOptions('lc_dtgl_ctfs', questionMethodOptions);
  loadCategoryOptions('lc_stgl_stlx', stTypeOptions);
  loadCategoryOptions('lc_stgl_nddj', difficultyOptions);
  loadPaperDetail();
  loadBigQuestions();
});
</script>

<style scoped>
.exam-paper-detail-page {
  min-height: calc(100vh - 120px);
  padding: 16px 20px 100px;
  background: #ffffff;
  position: relative;
}

.paper-tabs {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.paper-tabs :deep(.el-tabs__header) {
  background: #f8fafc;
  border-bottom: 1px solid #e4e7ed;
}

.paper-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 500;
  padding: 0 28px;
  height: 48px;
  line-height: 48px;
}

.paper-tabs :deep(.el-tabs__item.is-active) {
  color: #4a90d9;
  font-weight: 600;
}

.paper-tabs :deep(.el-tabs__content) {
  padding: 0;
}

.paper-form {
  padding: 20px 24px;
}

.form-group-card {
  border: 1px solid #e8ecf1;
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 8px;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 18px;
  background: linear-gradient(to right, #e8f4fd 0%, #ffffff 100%);
  cursor: pointer;
  user-select: none;
  transition: background 0.3s;
}

.group-header:hover {
  background: linear-gradient(to right, #dceefd 0%, #fafcff 100%);
}

.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #2c3e50;
  display: flex;
  align-items: center;
  gap: 8px;
}

.group-title i {
  color: #4a90d9;
  font-size: 16px;
}

.group-toggle-icon {
  font-size: 14px;
  color: #8c9bab;
  transition: transform 0.3s;
}

.group-body {
  padding: 18px 18px 4px;
  background: #ffffff;
}

.tab-content-wrapper {
  padding: 20px 24px;
}

.tab-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 4px;
}

.total-count {
  color: #606266;
  font-size: 14px;
  font-weight: 500;
}

.footer-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  justify-content: center;
  gap: 16px;
  padding: 16px 24px;
  background: #ffffff;
  border-top: 1px solid #e4e7ed;
  box-shadow: 0 -4px 16px rgba(0, 0, 0, 0.08);
  z-index: 100;
}

.dialog-form {
  padding: 8px 4px;
}

.section-subtitle {
  font-size: 15px;
  font-weight: 600;
  color: #2c3e50;
  margin: 20px 0 12px;
  padding-left: 10px;
  border-left: 3px solid #4a90d9;
}

.rich-content-box {
  padding: 14px 16px;
  background: #f8fafc;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  min-height: 50px;
  line-height: 1.7;
  font-size: 14px;
  color: #333;
}

.rich-content-box :deep(p) {
  margin: 0 0 8px;
  line-height: 1.7;
}

.danger-text {
  color: #f56c6c;
}

.danger-text:hover {
  color: #e04545;
}

.full-score {
  font-weight: 600;
  color: #e6a23c;
}

.attachment-preview-box {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  background: #f5f7fa;
  border-radius: 6px;
  overflow: hidden;
}

.preview-image {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
  border-radius: 4px;
}

.preview-iframe {
  width: 100%;
  height: 70vh;
  border: none;
  background: #ffffff;
}

.detail-dialog-content {
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

/* Element Plus 样式微调 */
:deep(.el-form-item__label) {
  font-weight: 500;
  color: #4a5568;
}

:deep(.el-input-number) {
  width: 100%;
}

:deep(.el-switch__label) {
  font-size: 13px;
}

:deep(.el-tag) {
  font-weight: 500;
}

@media (max-width: 768px) {
  .paper-form {
    padding: 12px 8px;
  }
  .tab-content-wrapper {
    padding: 12px 8px;
  }
  .footer-actions {
    padding: 12px 8px;
  }
  .group-body {
    padding: 12px 8px 0;
  }
}
</style>
