<template>
  <title>课程章节管理 - 在线学习考试系统</title>
  <meta name="keywords" content="课程章节,在线学习,章节管理,网络课程">
  <meta name="description" content="课程章节管理页面，用于维护课程的章节大纲结构，支持树形层级管理，按顺序展示课程内容结构，为课程分配和章节分配提供归属依据。">

  <div class="app-container chapter-page">
    <!-- 左侧部门树区域 -->
    <div class="left-tree-panel">
      <div class="tree-header">
        <i class="fa-solid fa-sitemap"></i>
        <span>所属部门</span>
      </div>
      <!-- LC_DYNAMIC_START: tree_dept -->
      <el-tree
        ref="deptTreeRef"
        :data="deptTreeData"
        :props="deptTreeProps"
        node-key="id"
        default-expand-all
        highlight-current
        :expand-on-click-node="false"
        @node-click="handleDeptNodeClick"
        data-lc-type="tree"
        data-lc-desc="课程章节所属部门树"
        class="dept-tree"
      >
        <template #default="{ data }">
          <span class="tree-node-card" :class="{ 'active-node': currentDeptId === data.id }">
            <i class="fa-solid fa-building" v-if="data.id !== 'all'"></i>
            <i class="fa-solid fa-layer-group" v-else></i>
            <span>{{ data.label }}</span>
          </span>
        </template>
      </el-tree>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区 -->
    <div class="right-content-panel">
      <!-- 查询条件区域 -->
      <!-- LC_DYNAMIC_START: query_lc_zj -->
      <el-form :inline="true" :model="queryParams" class="query-form"
               data-lc-type="query" data-lc-desc="课程章节查询过滤">
        <el-form-item prop="title">
          <el-input
            v-model="queryParams.title"
            placeholder="章节标题"
            clearable
            style="width: 180px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item prop="category_id">
          <el-select
            v-model="queryParams.category_id"
            placeholder="请选择章节类型"
            clearable
            style="width: 180px"
          >
            <el-option label="全部" :value="null" />
            <el-option
              v-for="item in categoryOptions"
              :key="item.id"
              :label="item.name || item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item prop="publish_state">
          <el-select
            v-model="queryParams.publish_state"
            placeholder="请选择发布状态"
            clearable
            style="width: 180px"
          >
            <el-option label="全部" :value="null" />
            <el-option
              v-for="item in publishStateOptions"
              :key="item.id"
              :label="item.name || item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item prop="is_free">
          <el-select
            v-model="queryParams.is_free"
            placeholder="请选择是否免费"
            clearable
            style="width: 180px"
          >
            <el-option label="全部" :value="null" />
            <el-option label="免费" :value="1" />
            <el-option label="收费" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="action-bar">
        <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        <el-button type="warning" plain icon="Filter" @click="drawerVisible = true">高级查询</el-button>
        <el-button type="success" plain icon="Plus" @click="handleAdd">添加</el-button>
        <el-button type="primary" plain icon="Edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
        <el-button type="info" plain icon="View" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
        <el-button type="primary" plain icon="Upload" @click="importDialogVisible = true">导入</el-button>
        <el-button type="warning" plain icon="Download" @click="handleExport">导出</el-button>
        <el-button type="success" plain icon="CircleCheck" :disabled="selectedRows.length === 0" @click="handleBatchPublish">批量发布</el-button>
        <el-button type="danger" plain icon="CircleClose" :disabled="selectedRows.length === 0" @click="handleBatchUnpublish">批量下架</el-button>
        <el-button type="danger" plain icon="Delete" :disabled="selectedRows.length === 0" @click="handleBatchDelete">批量删除</el-button>
      </div>

      <!-- 数据列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_zj -->
      <el-table
        ref="tableRef"
        :data="dataList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        data-lc-type="table"
        data-lc-table="lc_zj"
        data-lc-desc="课程章节列表"
        class="data-table"
        style="width: 100%"
        row-key="id"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="序号" width="70" align="center" type="index" />
        <el-table-column label="章节标题" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" @click="handleViewByRow(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="章节编码" width="140" align="center" />
        <el-table-column label="章节类型" width="130" align="center">
          <template #default="{ row }">
            {{ getCategoryName(row.category_id) }}
          </template>
        </el-table-column>
        <el-table-column label="发布状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="getPublishStateTagType(row.publish_state)" size="small">
              {{ getPublishStateName(row.publish_state) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="是否免费" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.is_free === 1 ? 'success' : 'info'" size="small">
              {{ row.is_free === 1 ? '免费' : '收费' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort_num" label="排序号" width="90" align="center" />
      </el-table>
      <!-- LC_DYNAMIC_END -->

      <!-- 分页 -->
      <Pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      size="420px"
      direction="rtl"
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_zj -->
      <el-form :model="advancedParams" label-width="100px" class="advanced-form"
               data-lc-type="query" data-lc-desc="课程章节高级查询">
        <el-form-item label="章节标题" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入章节标题" clearable />
        </el-form-item>
        <el-form-item label="章节编码" prop="code">
          <el-input v-model="advancedParams.code" placeholder="请输入章节编码" clearable />
        </el-form-item>
        <el-form-item label="章节类型" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择章节类型" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option
              v-for="item in categoryOptions"
              :key="item.id"
              :label="item.name || item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="发布状态" prop="publish_state">
          <el-select v-model="advancedParams.publish_state" placeholder="请选择发布状态" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option
              v-for="item in publishStateOptions"
              :key="item.id"
              :label="item.name || item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="是否免费" prop="is_free">
          <el-select v-model="advancedParams.is_free" placeholder="请选择是否免费" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option label="免费" :value="1" />
            <el-option label="收费" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="学习目标" prop="summary">
          <el-input v-model="advancedParams.summary" placeholder="请输入学习目标关键字" clearable />
        </el-form-item>
        <el-form-item label="排序号" prop="sort_num">
          <el-input-number v-model="advancedParams.sort_num" :min="0" placeholder="排序号" style="width: 100%" />
        </el-form-item>
        <el-form-item label="试看时长" prop="preview_duration">
          <el-input-number v-model="advancedParams.preview_duration" :min="0" placeholder="试看时长(分钟)" style="width: 100%" />
        </el-form-item>
        <el-form-item label="外部链接" prop="external_link">
          <el-input v-model="advancedParams.external_link" placeholder="请输入外部链接" clearable />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="drawerVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">应用查询</el-button>
        <el-button @click="resetAdvancedQuery">重置</el-button>
      </template>
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="dialogTitle"
      :width="dialogWidth"
      :height="dialogHeight"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
      class="chapter-form-dialog"
    >
      <!-- LC_DYNAMIC_START: form_lc_zj -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="110px"
        :disabled="isViewMode"
        data-lc-type="form"
        data-lc-table="lc_zj"
        data-lc-desc="课程章节保存表单"
        class="chapter-form"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="章节标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入章节标题" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节编码" prop="code">
              <el-input v-model="form.code" placeholder="请输入章节编码" maxlength="50" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: tree_lc_zj_category_id -->
            <el-form-item label="章节类型" prop="category_id"
              data-lc-type="tree"
              data-lc-category-type="lc_zj_category_id"
              data-lc-desc="章节类型分类树">
              <el-tree-select
                v-model="form.category_id"
                :data="categoryTreeData"
                :props="categoryTreeProps"
                check-strictly
                :render-after-expand="false"
                placeholder="请选择章节类型"
                style="width: 100%"
              />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布状态" prop="publish_state">
              <el-select v-model="form.publish_state" placeholder="请选择发布状态" style="width: 100%">
                <el-option
                  v-for="item in publishStateOptions"
                  :key="item.id"
                  :label="item.name || item.label"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="是否免费" prop="is_free">
              <el-switch v-model="form.is_free" :active-value="1" :inactive-value="0" active-text="免费" inactive-text="收费" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_num">
              <el-input-number v-model="form.sort_num" :min="0" :max="9999" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="试看时长" prop="preview_duration">
              <el-input-number v-model="form.preview_duration" :min="0" :max="9999" style="width: 100%" />
              <span style="margin-left: 8px; color: #999;">分钟</span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="外部链接" prop="external_link">
              <el-input v-model="form.external_link" placeholder="请输入外部链接" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="学习目标" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入学习目标" maxlength="500" show-word-limit />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学习文件" prop="attachment">
              <FileUpload v-model="form.attachment" :limit="3" :file-size="20" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="参考资料" prop="reference">
              <FileUpload v-model="form.reference" :limit="3" :file-size="20" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="视频文件" prop="video_upload">
              <VideoUpload v-model="form.video_upload" :limit="1" :file-size="500" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="音频文件" prop="audio_upload">
              <AudioUpload v-model="form.audio_upload" :limit="1" :file-size="100" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="章节内容" prop="detail_content">
          <Editor v-model="form.detail_content" :min-height="220" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="!isViewMode" type="primary" @click="submitForm" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入课程章节"
      width="500px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="import-dialog-body">
        <el-button type="primary" plain icon="Download" @click="downloadTemplate">下载模板</el-button>
        <el-upload
          ref="uploadRef"
          :action="uploadUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          :limit="1"
          accept=".xlsx,.xls"
          style="margin-top: 16px; width: 100%;"
        >
          <el-button type="success" plain icon="Upload">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">仅支持xlsx/xls格式，文件大小不超过10MB</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importing">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from "@/components/Pagination";
import FileUpload from "@/components/FileUpload";
import VideoUpload from "@/components/VideoUpload";
import AudioUpload from "@/components/AudioUpload";
import Editor from "@/components/Editor";

const route = useRoute();
const router = useRouter();

// ==================== 常量 ====================
const tableName = 'lc_zj';
const dialogWidth = '90%';
const dialogHeight = '90%';

// ==================== 响应式数据 ====================
const loading = ref(false);
const submitting = ref(false);
const importing = ref(false);
const dataList = ref([]);
const total = ref(0);
const selectedRows = ref([]);
const deptTreeRef = ref(null);
const tableRef = ref(null);
const formRef = ref(null);
const uploadRef = ref(null);

const formDialogVisible = ref(false);
const importDialogVisible = ref(false);
const drawerVisible = ref(false);
const dialogMode = ref('add'); // add | edit | view
const isViewMode = computed(() => dialogMode.value === 'view');
const dialogTitle = computed(() => {
  if (dialogMode.value === 'add') return '添加课程章节';
  if (dialogMode.value === 'edit') return '修改课程章节';
  return '查看课程章节';
});

const currentDeptId = ref('all');
const currentFile = ref(null);

// ==================== 查询参数 ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  category_id: null,
  publish_state: null,
  is_free: null
});

const advancedParams = reactive({
  title: '',
  code: '',
  category_id: null,
  publish_state: null,
  is_free: null,
  summary: '',
  sort_num: null,
  preview_duration: null,
  external_link: ''
});

// ==================== 表单 ====================
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  video_upload: '',
  audio_upload: '',
  sort_num: 0,
  code: '',
  is_free: 0,
  preview_duration: 0,
  external_link: '',
  reference: '',
  publish_state: 1,
  detail_content: ''
});

const rules = {
  title: [{ required: true, message: '请输入章节标题', trigger: 'blur' }],
  code: [{ required: true, message: '请输入章节编码', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择章节类型', trigger: 'change' }],
  publish_state: [{ required: true, message: '请选择发布状态', trigger: 'change' }],
  sort_num: [{ required: true, message: '请输入排序号', trigger: 'blur' }]
};

// ==================== 部门树数据 ====================
const deptTreeProps = { label: 'label', value: 'id', children: 'children' };
const deptTreeData = ref([
  { id: 'all', label: '全部课程章节（所属部门）', children: [
    { id: 100, label: '技术研发部', children: [
      { id: 101, label: '前端开发组' },
      { id: 102, label: '后端开发组' }
    ]},
    { id: 200, label: '内容运营部', children: [
      { id: 201, label: '课程策划组' },
      { id: 202, label: '内容审核组' }
    ]},
    { id: 300, label: '教学管理部', children: [
      { id: 301, label: '课程研发中心' },
      { id: 302, label: '教学督导组' }
    ]},
    { id: 400, label: '市场推广部' },
    { id: 500, label: '客户服务部' }
  ]}
]);

// ==================== 分类树与选项数据 ====================
const categoryTreeProps = { label: 'name', value: 'id', children: 'children' };
const categoryTreeData = ref([]);
const categoryOptions = ref([]);
const publishStateOptions = ref([
  { id: 1, name: '已发布' },
  { id: 0, name: '草稿' },
  { id: 2, name: '已下架' }
]);

// ==================== Mock数据 ====================
const mockData = [
  { id: 1, title: '第一章 课程导学', summary: '了解课程整体框架、学习目标和考核方式', category_id: 11, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_1mb.mp4', audio_upload: '', sort_num: 1, code: 'CH001', is_free: 1, preview_duration: 10, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第一章 课程导学</h2><p>本章主要介绍课程的整体框架、学习目标和考核方式。</p>', deptId: 101 },
  { id: 2, title: '第二章 基础理论', summary: '掌握课程核心基础理论知识', category_id: 12, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_2mb.mp4', audio_upload: '', sort_num: 2, code: 'CH002', is_free: 0, preview_duration: 5, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第二章 基础理论</h2><p>本章讲解核心基础理论知识。</p>', deptId: 101 },
  { id: 3, title: '第三章 实践操作', summary: '通过实际案例进行实践操作练习', category_id: 13, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_3mb.mp4', audio_upload: '', sort_num: 3, code: 'CH003', is_free: 0, preview_duration: 8, external_link: 'https://example.com/chapter3', reference: '', publish_state: 1, detail_content: '<h2>第三章 实践操作</h2><p>本章通过实际案例进行练习。</p>', deptId: 102 },
  { id: 4, title: '第四章 案例分析', summary: '分析行业经典案例，提升实战能力', category_id: 12, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_4mb.mp4', audio_upload: '', sort_num: 4, code: 'CH004', is_free: 0, preview_duration: 6, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第四章 案例分析</h2><p>本章分析行业经典案例。</p>', deptId: 201 },
  { id: 5, title: '第五章 综合测评', summary: '综合测试学员对课程内容的掌握程度', category_id: 14, attachment: '', video_upload: '', audio_upload: '', sort_num: 5, code: 'CH005', is_free: 1, preview_duration: 0, external_link: '', reference: '', publish_state: 0, detail_content: '<h2>第五章 综合测评</h2><p>本章进行综合测试。</p>', deptId: 201 },
  { id: 6, title: '第六章 拓展学习', summary: '提供拓展学习资源和进阶知识', category_id: 15, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_5mb.mp4', audio_upload: '', sort_num: 6, code: 'CH006', is_free: 1, preview_duration: 15, external_link: 'https://example.com/extend', reference: '', publish_state: 1, detail_content: '<h2>第六章 拓展学习</h2><p>本章提供拓展学习资源。</p>', deptId: 301 },
  { id: 7, title: '第七章 项目实战', summary: '通过完整项目实战巩固所学知识', category_id: 13, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_6mb.mp4', audio_upload: '', sort_num: 7, code: 'CH007', is_free: 0, preview_duration: 10, external_link: '', reference: '', publish_state: 2, detail_content: '<h2>第七章 项目实战</h2><p>本章进行完整项目实战。</p>', deptId: 302 },
  { id: 8, title: '第八章 复习总结', summary: '全课程复习要点总结', category_id: 14, attachment: '', video_upload: '', audio_upload: '', sort_num: 8, code: 'CH008', is_free: 0, preview_duration: 0, external_link: '', reference: '', publish_state: 0, detail_content: '<h2>第八章 复习总结</h2><p>本章进行复习总结。</p>', deptId: 302 },
  { id: 9, title: '第九章 进阶专题', summary: '深入探讨课程相关的进阶专题', category_id: 15, attachment: '', video_upload: 'https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_7mb.mp4', audio_upload: '', sort_num: 9, code: 'CH009', is_free: 0, preview_duration: 12, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第九章 进阶专题</h2><p>本章深入探讨进阶专题。</p>', deptId: 400 },
  { id: 10, title: '第十章 结业考核', summary: '课程结业考核与证书发放说明', category_id: 14, attachment: '', video_upload: '', audio_upload: '', sort_num: 10, code: 'CH010', is_free: 1, preview_duration: 0, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第十章 结业考核</h2><p>本章说明结业考核要求。</p>', deptId: 500 },
  { id: 11, title: '第十一章 附录资源', summary: '课程相关附录资源和参考资料汇总', category_id: 15, attachment: '', video_upload: '', audio_upload: '', sort_num: 11, code: 'CH011', is_free: 1, preview_duration: 0, external_link: '', reference: '', publish_state: 0, detail_content: '<h2>第十一章 附录资源</h2><p>本章汇总附录资源。</p>', deptId: 101 },
  { id: 12, title: '第十二章 常见问题', summary: '学员常见问题解答', category_id: 12, attachment: '', video_upload: '', audio_upload: '', sort_num: 12, code: 'CH012', is_free: 0, preview_duration: 3, external_link: '', reference: '', publish_state: 1, detail_content: '<h2>第十二章 常见问题</h2><p>本章解答常见问题。</p>', deptId: 200 }
];

// ==================== 上传配置 ====================
const uploadUrl = computed(() => `/lowCode/data/${tableName}/import`);
const uploadHeaders = computed(() => ({}));

// ==================== 方法 ====================
const getCategoryName = (categoryId) => {
  const findName = (tree) => {
    for (const node of tree) {
      if (node.id === categoryId) return node.name;
      if (node.children && node.children.length > 0) {
        const found = findName(node.children);
        if (found) return found;
      }
    }
    return '';
  };
  return findName(categoryTreeData.value);
};

const getPublishStateName = (state) => {
  const found = publishStateOptions.value.find(item => item.id === state);
  return found ? found.name : '未知';
};

const getPublishStateTagType = (state) => {
  if (state === 1) return 'success';
  if (state === 0) return 'info';
  if (state === 2) return 'danger';
  return 'info';
};

// 获取分类树数据
const fetchCategoryTree = async () => {
  try {
    // 模拟分类树数据
    categoryTreeData.value = [
      { id: 10, name: '基础课程', children: [
        { id: 11, name: '导学章节' },
        { id: 12, name: '理论章节' }
      ]},
      { id: 13, name: '实践课程', children: [
        { id: 14, name: '测评章节' },
        { id: 15, name: '拓展章节' }
      ]}
    ];
    // 扁平化选项
    const flatten = (tree) => {
      let result = [];
      for (const node of tree) {
        result.push({ id: node.id, name: node.name });
        if (node.children && node.children.length > 0) {
          result = result.concat(flatten(node.children));
        }
      }
      return result;
    };
    categoryOptions.value = flatten(categoryTreeData.value);
  } catch (error) {
    ElMessage.error('获取分类树失败');
  }
};

// 获取列表数据
const getList = async () => {
  loading.value = true;
  try {
    // 模拟请求延迟
    await new Promise(resolve => setTimeout(resolve, 300));
    let filtered = [...mockData];
    // 部门过滤
    if (currentDeptId.value !== 'all') {
      filtered = filtered.filter(item => item.deptId === currentDeptId.value);
    }
    // 查询条件过滤
    if (queryParams.title) {
      filtered = filtered.filter(item => item.title && item.title.includes(queryParams.title));
    }
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.publish_state !== null && queryParams.publish_state !== undefined) {
      filtered = filtered.filter(item => item.publish_state === queryParams.publish_state);
    }
    if (queryParams.is_free !== null && queryParams.is_free !== undefined) {
      filtered = filtered.filter(item => item.is_free === queryParams.is_free);
    }
    // 高级查询过滤
    if (advancedParams.code) {
      filtered = filtered.filter(item => item.code && item.code.includes(advancedParams.code));
    }
    if (advancedParams.summary) {
      filtered = filtered.filter(item => item.summary && item.summary.includes(advancedParams.summary));
    }
    if (advancedParams.sort_num !== null && advancedParams.sort_num !== undefined) {
      filtered = filtered.filter(item => item.sort_num === advancedParams.sort_num);
    }
    if (advancedParams.preview_duration !== null && advancedParams.preview_duration !== undefined) {
      filtered = filtered.filter(item => item.preview_duration === advancedParams.preview_duration);
    }
    if (advancedParams.external_link) {
      filtered = filtered.filter(item => item.external_link && item.external_link.includes(advancedParams.external_link));
    }
    // 分页
    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
  } catch (error) {
    ElMessage.error('获取数据失败');
  } finally {
    loading.value = false;
  }
};

// 查询
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

// 重置查询
const resetQuery = () => {
  queryParams.title = '';
  queryParams.category_id = null;
  queryParams.publish_state = null;
  queryParams.is_free = null;
  queryParams.pageNum = 1;
  getList();
};

// 高级查询应用
const handleAdvancedQuery = () => {
  // 将高级查询条件合并到queryParams
  queryParams.title = advancedParams.title || '';
  queryParams.category_id = advancedParams.category_id;
  queryParams.publish_state = advancedParams.publish_state;
  queryParams.is_free = advancedParams.is_free;
  drawerVisible.value = false;
  queryParams.pageNum = 1;
  getList();
};

// 重置高级查询
const resetAdvancedQuery = () => {
  advancedParams.title = '';
  advancedParams.code = '';
  advancedParams.category_id = null;
  advancedParams.publish_state = null;
  advancedParams.is_free = null;
  advancedParams.summary = '';
  advancedParams.sort_num = null;
  advancedParams.preview_duration = null;
  advancedParams.external_link = '';
};

// 部门树点击
const handleDeptNodeClick = (data) => {
  currentDeptId.value = data.id;
  queryParams.pageNum = 1;
  getList();
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 添加
const handleAdd = () => {
  dialogMode.value = 'add';
  Object.keys(form).forEach(key => {
    if (key === 'id') form[key] = null;
    else if (key === 'sort_num') form[key] = 0;
    else if (key === 'preview_duration') form[key] = 0;
    else if (key === 'is_free') form[key] = 0;
    else if (key === 'publish_state') form[key] = 1;
    else form[key] = '';
  });
  formDialogVisible.value = true;
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  dialogMode.value = 'edit';
  Object.assign(form, JSON.parse(JSON.stringify(row)));
  formDialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  dialogMode.value = 'view';
  Object.assign(form, JSON.parse(JSON.stringify(row)));
  formDialogVisible.value = true;
};

// 通过行点击查看
const handleViewByRow = (row) => {
  dialogMode.value = 'view';
  Object.assign(form, JSON.parse(JSON.stringify(row)));
  formDialogVisible.value = true;
};

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    submitting.value = true;
    try {
      await new Promise(resolve => setTimeout(resolve, 500));
      if (dialogMode.value === 'add') {
        const maxId = Math.max(...mockData.map(item => item.id), 0);
        const newRow = { ...form, id: maxId + 1, deptId: 101 };
        mockData.push(newRow);
        ElMessage.success('添加成功');
      } else if (dialogMode.value === 'edit') {
        const index = mockData.findIndex(item => item.id === form.id);
        if (index !== -1) {
          mockData[index] = { ...form, deptId: mockData[index].deptId || 101 };
          ElMessage.success('修改成功');
        }
      }
      formDialogVisible.value = false;
      getList();
    } catch (error) {
      ElMessage.error('保存失败');
    } finally {
      submitting.value = false;
    }
  });
};

// 批量发布
const handleBatchPublish = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要发布的数据');
    return;
  }
  await ElMessageBox.confirm('确认批量发布选中的课程章节吗？', '提示', { type: 'warning' });
  const ids = selectedRows.value.map(row => row.id);
  mockData.forEach(item => {
    if (ids.includes(item.id)) {
      item.publish_state = 1;
    }
  });
  ElMessage.success('批量发布成功');
  getList();
};

// 批量下架
const handleBatchUnpublish = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要下架的数据');
    return;
  }
  await ElMessageBox.confirm('确认批量下架选中的课程章节吗？', '提示', { type: 'warning' });
  const ids = selectedRows.value.map(row => row.id);
  mockData.forEach(item => {
    if (ids.includes(item.id)) {
      item.publish_state = 2;
    }
  });
  ElMessage.success('批量下架成功');
  getList();
};

// 批量删除
const handleBatchDelete = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要删除的数据');
    return;
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selectedRows.value.length} 条数据吗？`, '提示', { type: 'warning' });
  const ids = selectedRows.value.map(row => row.id);
  const removed = [];
  mockData.forEach((item, index) => {
    if (!ids.includes(item.id)) {
      removed.push(item);
    }
  });
  mockData.length = 0;
  mockData.push(...removed);
  selectedRows.value = [];
  ElMessage.success('批量删除成功');
  getList();
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.publish_state !== null && queryParams.publish_state !== undefined) params.append('publish_state', queryParams.publish_state);
  if (queryParams.is_free !== null && queryParams.is_free !== undefined) params.append('is_free', queryParams.is_free);
  const queryString = params.toString();
  const url = `/lowCode/data/${tableName}/export${queryString ? '?' + queryString : ''}`;
  window.open(url, '_blank');
  ElMessage.success('导出已开始');
};

// 下载模板
const downloadTemplate = () => {
  const url = `/lowCode/data/${tableName}/importTemplate`;
  window.open(url, '_blank');
};

// 文件变化
const handleFileChange = (file) => {
  currentFile.value = file;
};

// 文件移除
const handleFileRemove = () => {
  currentFile.value = null;
};

// 导入提交
const handleImportSubmit = async () => {
  if (!currentFile.value) {
    ElMessage.warning('请先选择文件');
    return;
  }
  importing.value = true;
  try {
    await new Promise(resolve => setTimeout(resolve, 800));
    ElMessage.success('导入成功');
    importDialogVisible.value = false;
    getList();
  } catch (error) {
    ElMessage.error('导入失败');
  } finally {
    importing.value = false;
  }
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
};

// 初始化
onMounted(async () => {
  await fetchCategoryTree();
  await getList();
});
</script>

<style scoped>
.app-container.chapter-page {
  display: flex;
  gap: 0;
  height: 100%;
  padding: 0;
  overflow: hidden;
}

/* 左侧部门树 */
.left-tree-panel {
  width: 280px;
  min-width: 280px;
  background: #fff;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  border-bottom: 1px solid #f0f0f0;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8edf3 100%);
}

.tree-header i {
  color: #409EFF;
  font-size: 18px;
}

.dept-tree {
  flex: 1;
  padding: 10px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.dept-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 4px 0;
  margin: 4px 0;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 8px 12px;
  border-radius: 6px;
  border: 1px solid #e0e0e0;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  background: #fafafa;
  transition: all 0.2s;
  font-size: 13px;
  color: #444;
}

.tree-node-card i {
  color: #409EFF;
  font-size: 14px;
}

.tree-node-card.active-node {
  background: #e8f4ff;
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
  color: #409EFF;
  font-weight: 600;
}

/* 右侧内容区 */
.right-content-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  overflow: hidden;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
  margin-bottom: 8px;
}

.action-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.data-table {
  flex: 1;
  border-radius: 4px;
  overflow: auto;
  scrollbar-width: thin;
}

/* 高级查询表单 */
.advanced-form {
  padding: 10px 20px;
}

/* 弹窗表单 */
.chapter-form-dialog :deep(.el-dialog) {
  border-radius: 8px;
}

.chapter-form {
  padding: 16px 20px;
  max-height: calc(90vh - 160px);
  overflow-y: auto;
  scrollbar-width: thin;
}

/* 导入弹窗 */
.import-dialog-body {
  padding: 16px 20px;
}

/* 表格链接 */
.data-table :deep(.el-link) {
  font-weight: 500;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .left-tree-panel {
    width: 220px;
    min-width: 220px;
  }
}
</style>


















































































































































































































































































































































































































































































































