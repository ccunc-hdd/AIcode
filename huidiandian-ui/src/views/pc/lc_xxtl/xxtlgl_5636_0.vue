<template>
  <div class="app-container">
    <!-- SEO -->
    <title>学习讨论管理 - 在线学习考试系统</title>
    <meta name="keywords" content="学习讨论,在线学习,课程讨论,讨论管理,学习交流">
    <meta name="description" content="学习讨论管理页面，用于管理课程学习过程中的学员讨论交流功能，支持讨论主题的发布、回复、置顶、精华标记及讨论分类管理等操作。">

    <div class="discussion-layout">
      <!-- 左侧分类卡片列表 -->
      <div class="left-sidebar">
        <!-- LC_DYNAMIC_START: tree_lc_xxtl_category -->
        <div
          class="category-card-list"
          data-lc-type="tree"
          data-lc-category-type="lc_xxtl_category_id"
          data-lc-desc="学习讨论类型分类卡片列表"
        >
          <div
            v-for="cat in categoryCards"
            :key="cat.id"
            class="category-card"
            :class="{ active: activeCategory === cat.id }"
            @click="handleCategoryClick(cat)"
          >
            <div class="category-card-inner">
              <span class="category-icon">
                <i :class="cat.id === null ? 'el-icon-menu' : 'el-icon-folder'" />
              </span>
              <span class="category-name">{{ cat.name }}</span>
              <span v-if="cat.id !== null" class="category-count">{{ getCategoryCount(cat.id) }}</span>
            </div>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧主区域 -->
      <div class="right-main">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_lc_xxtl -->
        <div class="query-area" data-lc-type="query" data-lc-desc="学习讨论查询过滤区域">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item prop="title">
              <el-input
                v-model="queryParams.title"
                placeholder="请输入讨论主题"
                clearable
                style="width: 200px"
                @keyup.enter="handleQuery"
              />
            </el-form-item>
            <el-form-item prop="category_id">
              <el-select
                v-model="queryParams.category_id"
                placeholder="请选择讨论类型"
                clearable
                style="width: 180px"
              >
                <el-option label="全部" :value="null" />
                <el-option label="分类1" :value="1" />
                <el-option label="分类2" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item prop="audit_state">
              <el-select
                v-model="queryParams.audit_state"
                placeholder="请选择审核状态"
                clearable
                style="width: 180px"
              >
                <el-option label="全部" :value="null" />
                <el-option label="待审核" :value="0" />
                <el-option label="已通过" :value="1" />
                <el-option label="已驳回" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item prop="publish_date">
              <el-date-picker
                v-model="queryParams.publish_date"
                type="date"
                placeholder="请选择发布时间"
                value-format="YYYY-MM-DD"
                style="width: 180px"
              />
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-area">
          <el-button type="primary" size="small" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button size="small" icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button size="small" icon="el-icon-more" @click="advancedQueryVisible = true">高级查询</el-button>
          <el-button type="success" size="small" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" size="small" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" size="small" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button type="primary" size="small" icon="el-icon-upload2" @click="importVisible = true">导入</el-button>
          <el-button size="small" icon="el-icon-download" @click="handleExport">导出</el-button>
          <el-button type="success" size="small" icon="el-icon-check" :disabled="selectedRows.length === 0" @click="handleAuditPass">审核通过</el-button>
          <el-button type="danger" size="small" icon="el-icon-close" :disabled="selectedRows.length === 0" @click="handleAuditReject">审核不通过</el-button>
          <el-button type="warning" size="small" icon="el-icon-top" :disabled="selectedRows.length === 0" @click="handleTop(true)">置顶</el-button>
          <el-button type="info" size="small" icon="el-icon-bottom" :disabled="selectedRows.length === 0" @click="handleTop(false)">取消置顶</el-button>
          <el-button type="warning" size="small" icon="el-icon-star-on" :disabled="selectedRows.length === 0" @click="handleElite(true)">加精</el-button>
          <el-button type="info" size="small" icon="el-icon-star-off" :disabled="selectedRows.length === 0" @click="handleElite(false)">取消加精</el-button>
        </div>

        <!-- 数据表格区域 -->
        <!-- LC_DYNAMIC_START: table_lc_xxtl -->
        <div class="table-area" data-lc-type="table" data-lc-table="lc_xxtl" data-lc-desc="学习讨论数据列表">
          <el-table
            v-loading="loading"
            :data="dataList"
            style="width: 100%"
            @selection-change="handleSelectionChange"
            row-key="id"
          >
            <el-table-column type="selection" width="50" align="center" fixed="left" />
            <el-table-column label="序号" width="60" align="center" fixed="left">
              <template #default="scope">
                {{ (pageNum - 1) * pageSize + scope.$index + 1 }}
              </template>
            </el-table-column>
            <el-table-column label="讨论主题" min-width="280">
              <template #default="scope">
                <el-link type="primary" @click="handleViewDetail(scope.row)">
                  {{ scope.row.title }}
                </el-link>
              </template>
            </el-table-column>
            <el-table-column label="讨论类型" width="120" align="center">
              <template #default="scope">
                <el-tag size="small" type="info">{{ getCategoryName(scope.row.category_id) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getAuditTagType(scope.row.audit_state)" size="small">
                  {{ getAuditName(scope.row.audit_state) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" width="160" align="center">
              <template #default="scope">{{ scope.row.publish_date || '-' }}</template>
            </el-table-column>
            <el-table-column label="回复数" width="80" align="center">
              <template #default="scope">
                <span class="count-badge">{{ scope.row.reply_count }}</span>
              </template>
            </el-table-column>
            <el-table-column label="浏览数" width="80" align="center">
              <template #default="scope">
                <span class="count-badge">{{ scope.row.view_count }}</span>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <pagination
            v-show="total > 0"
            :total="total"
            :page.sync="pageNum"
            :limit.sync="pageSize"
            @pagination="getList"
          />
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 添加/修改表单弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formMode === 'add' ? '添加学习讨论' : formMode === 'edit' ? '修改学习讨论' : '查看学习讨论'"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_xxtl -->
      <div class="form-dialog-body" data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="学习讨论表单">
        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          label-width="110px"
          :disabled="formMode === 'view'"
        >
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="讨论主题" prop="title">
                <el-input v-model="formData.title" placeholder="请输入讨论主题" maxlength="200" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="讨论类型" prop="category_id">
                <el-select v-model="formData.category_id" placeholder="请选择讨论类型" style="width: 100%">
                  <el-option label="分类1" :value="1" />
                  <el-option label="分类2" :value="2" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="发布时间" prop="publish_date">
                <el-date-picker
                  v-model="formData.publish_date"
                  type="datetime"
                  placeholder="请选择发布时间"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="排序号" prop="sort_no">
                <el-input-number v-model="formData.sort_no" :min="0" :max="9999" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="内容摘要" prop="summary">
                <el-input v-model="formData.summary" type="textarea" :rows="2" placeholder="请输入内容摘要" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="讨论内容" prop="content">
                <el-input v-model="formData.content" type="textarea" :rows="5" placeholder="请输入讨论内容" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachment">
                <el-input v-model="formData.attachment" placeholder="附件地址" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否置顶" prop="is_top">
                <el-switch v-model="formData.is_top" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否精华" prop="is_elite">
                <el-switch v-model="formData.is_elite" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="是否匿名" prop="is_anonymous">
                <el-switch v-model="formData.is_anonymous" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="允许回复" prop="allow_reply">
                <el-switch v-model="formData.allow_reply" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="点赞数" prop="like_count">
                <el-input-number v-model="formData.like_count" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="回复数" prop="reply_count">
                <el-input-number v-model="formData.reply_count" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="浏览数" prop="view_count">
                <el-input-number v-model="formData.view_count" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="审核状态" prop="audit_state">
                <el-select v-model="formData.audit_state" placeholder="请选择审核状态" style="width: 100%">
                  <el-option label="待审核" :value="0" />
                  <el-option label="已通过" :value="1" />
                  <el-option label="已驳回" :value="2" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedQueryVisible"
      title="高级查询"
      size="450px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: query_lc_xxtl_advanced -->
      <div class="advanced-query-body" data-lc-type="query" data-lc-desc="学习讨论高级查询条件">
        <el-form :model="advancedParams" label-width="120px">
          <el-form-item label="讨论主题">
            <el-input v-model="advancedParams.title" placeholder="请输入讨论主题" clearable />
          </el-form-item>
          <el-form-item label="讨论类型">
            <el-select v-model="advancedParams.category_id" placeholder="请选择讨论类型" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option label="分类1" :value="1" />
              <el-option label="分类2" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="审核状态">
            <el-select v-model="advancedParams.audit_state" placeholder="请选择审核状态" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option label="待审核" :value="0" />
              <el-option label="已通过" :value="1" />
              <el-option label="已驳回" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="发布时间">
            <el-date-picker
              v-model="advancedParams.publish_date"
              type="date"
              placeholder="请选择发布时间"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="是否置顶">
            <el-switch v-model="advancedParams.is_top" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="是否精华">
            <el-switch v-model="advancedParams.is_elite" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="是否匿名">
            <el-switch v-model="advancedParams.is_anonymous" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="允许回复">
            <el-switch v-model="advancedParams.allow_reply" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="数据审核状态">
            <el-select v-model="advancedParams.audit_state" placeholder="请选择数据审核状态" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option label="待审核" :value="0" />
              <el-option label="已通过" :value="1" />
              <el-option label="已驳回" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="逻辑删除标识">
            <el-select v-model="advancedParams.del_flag" placeholder="请选择逻辑删除标识" clearable style="width: 100%">
              <el-option label="正常" :value="0" />
              <el-option label="已删除" :value="1" />
            </el-select>
          </el-form-item>
          <el-form-item label="创建者">
            <el-input v-model="advancedParams.create_by" placeholder="请输入创建者" clearable />
          </el-form-item>
          <el-form-item label="创建者部门">
            <el-input v-model="advancedParams.create_dept" placeholder="请输入创建者所在部门" clearable />
          </el-form-item>
          <el-form-item label="创建者单位">
            <el-input v-model="advancedParams.create_unit" placeholder="请输入创建者所在单位" clearable />
          </el-form-item>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="advancedQueryVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">确定</el-button>
      </template>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入学习讨论数据"
      width="500px"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="import-body">
        <el-upload
          drag
          action="#"
          :auto-upload="false"
          :on-change="handleFileChange"
          :limit="1"
          accept=".xlsx,.xls"
        >
          <i class="el-icon-upload" />
          <div class="el-upload__text">将文件拖到此处，或<em>点击选择文件</em></div>
          <template #tip>
            <div class="el-upload__tip">支持 .xlsx / .xls 格式，文件大小不超过10MB</div>
          </template>
        </el-upload>
        <div class="import-actions">
          <el-button size="small" icon="el-icon-download" @click="handleDownloadTemplate">下载模板</el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" :disabled="!uploadFile" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from '@/components/Pagination';

const router = useRouter();
const tableName = 'lc_xxtl';

// 分类卡片数据
const categoryCards = [
  { id: null, name: '全部讨论类型' },
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' }
];
const activeCategory = ref(null);

// 查询参数
const queryParams = reactive({
  title: '',
  category_id: null,
  audit_state: null,
  publish_date: null
});

// 高级查询参数
const advancedParams = reactive({
  title: '',
  category_id: null,
  audit_state: null,
  publish_date: null,
  is_top: 0,
  is_elite: 0,
  is_anonymous: 0,
  allow_reply: 0,
  del_flag: 0,
  create_by: '',
  create_dept: '',
  create_unit: ''
});

// 列表数据
const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const selectedRows = ref([]);

// 表单弹窗
const formDialogVisible = ref(false);
const formMode = ref('add');
const formData = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  sort_no: 0,
  content: '',
  publish_date: '',
  is_top: 0,
  is_elite: 0,
  is_anonymous: 0,
  allow_reply: 1,
  like_count: 0,
  reply_count: 0,
  view_count: 0,
  audit_state: 0
});
const formRef = ref(null);
const submitting = ref(false);

const formRules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择讨论类型', trigger: 'change' }]
};

// 高级查询抽屉
const advancedQueryVisible = ref(false);

// 导入弹窗
const importVisible = ref(false);
const uploadFile = ref(null);
const importing = ref(false);

// Mock数据
const mockData = [
  { id: 1, title: '如何高效学习Vue 3组合式API？', summary: '分享Vue 3组合式API的学习心得', category_id: 1, attachment: '', sort_no: 1, content: '最近在学习Vue 3的组合式API，有一些心得体会分享给大家...', publish_date: '2026-08-20 09:30:00', is_top: 1, is_elite: 1, is_anonymous: 0, allow_reply: 1, like_count: 25, reply_count: 8, view_count: 156, audit_state: 1, create_by: '张三', create_dept: '技术部', create_unit: '总公司', del_flag: 0 },
  { id: 2, title: '课程《数据结构》第三章课后讨论', summary: '关于二叉树的遍历问题', category_id: 2, attachment: '', sort_no: 2, content: '二叉树的中序遍历和先序遍历有什么区别？求解答...', publish_date: '2026-08-21 14:20:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 12, reply_count: 5, view_count: 89, audit_state: 1, create_by: '李四', create_dept: '计算机学院', create_unit: '分校', del_flag: 0 },
  { id: 3, title: '学习笔记分享：Java多线程编程', summary: '多线程基础知识和实战经验', category_id: 1, attachment: '', sort_no: 3, content: 'Java多线程编程是Java开发中的重要内容...', publish_date: '2026-08-22 10:00:00', is_top: 0, is_elite: 1, is_anonymous: 0, allow_reply: 1, like_count: 30, reply_count: 10, view_count: 210, audit_state: 1, create_by: '王五', create_dept: '软件工程系', create_unit: '总公司', del_flag: 0 },
  { id: 4, title: '关于课程作业提交时间的讨论', summary: '讨论作业提交截止时间', category_id: 2, attachment: '', sort_no: 4, content: '本周课程的作业提交截止时间是什么时候？', publish_date: '2026-08-23 16:45:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 5, reply_count: 3, view_count: 45, audit_state: 0, create_by: '赵六', create_dept: '信息管理系', create_unit: '分校', del_flag: 0 },
  { id: 5, title: '求推荐好用的前端开发工具', summary: '征集大家常用的开发工具', category_id: 1, attachment: '', sort_no: 5, content: '大家平时开发前端都用什么工具？VSCode还是WebStorm？', publish_date: '2026-08-24 11:15:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 18, reply_count: 12, view_count: 178, audit_state: 1, create_by: '孙七', create_dept: '前端组', create_unit: '总公司', del_flag: 0 },
  { id: 6, title: '数据库设计课程疑问汇总', summary: '关于ER图设计的疑问', category_id: 2, attachment: '', sort_no: 6, content: '在设计数据库ER图时，如何处理多对多关系？', publish_date: '2026-08-25 08:50:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 0, like_count: 8, reply_count: 0, view_count: 67, audit_state: 2, create_by: '周八', create_dept: '数据库教研室', create_unit: '分校', del_flag: 0 },
  { id: 7, title: 'Python数据分析实战经验帖', summary: '分享数据分析项目经验', category_id: 1, attachment: '', sort_no: 7, content: '用Python做数据分析的一些实用技巧...', publish_date: '2026-08-25 15:30:00', is_top: 1, is_elite: 1, is_anonymous: 0, allow_reply: 1, like_count: 42, reply_count: 15, view_count: 320, audit_state: 1, create_by: '吴九', create_dept: '数据科学系', create_unit: '总公司', del_flag: 0 },
  { id: 8, title: '计算机网络课程学习小组招募', summary: '组建学习小组共同进步', category_id: 2, attachment: '', sort_no: 8, content: '想找几个同学一起学习计算机网络，互相监督...', publish_date: '2026-08-26 19:20:00', is_top: 0, is_elite: 0, is_anonymous: 1, allow_reply: 1, like_count: 3, reply_count: 2, view_count: 28, audit_state: 0, create_by: '郑十', create_dept: '网络工程系', create_unit: '分校', del_flag: 0 },
  { id: 9, title: '操作系统课程期末复习要点', summary: '整理期末复习重点', category_id: 1, attachment: '', sort_no: 9, content: '操作系统课程期末复习的重点知识点...', publish_date: '2026-08-26 21:00:00', is_top: 0, is_elite: 1, is_anonymous: 0, allow_reply: 1, like_count: 20, reply_count: 6, view_count: 145, audit_state: 1, create_by: '冯十一', create_dept: '计算机系', create_unit: '总公司', del_flag: 0 },
  { id: 10, title: '关于在线考试系统的使用反馈', summary: '收集使用体验和建议', category_id: 2, attachment: '', sort_no: 10, content: '大家对在线考试系统有什么建议吗？', publish_date: '2026-08-27 07:40:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 7, reply_count: 4, view_count: 52, audit_state: 1, create_by: '陈十二', create_dept: '教务处', create_unit: '总公司', del_flag: 0 },
  { id: 11, title: 'Web开发实战项目经验交流', summary: '分享项目开发踩坑记录', category_id: 1, attachment: '', sort_no: 11, content: '在Web开发项目中遇到的一些问题和解决方案...', publish_date: '2026-08-27 10:10:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 15, reply_count: 7, view_count: 98, audit_state: 0, create_by: '林十三', create_dept: '软件工程系', create_unit: '分校', del_flag: 0 },
  { id: 12, title: '机器学习入门学习路线讨论', summary: '交流ML学习路径', category_id: 1, attachment: '', sort_no: 12, content: '机器学习应该从哪些基础知识开始学起？', publish_date: '2026-08-27 13:25:00', is_top: 0, is_elite: 0, is_anonymous: 0, allow_reply: 1, like_count: 22, reply_count: 9, view_count: 187, audit_state: 1, create_by: '黄十四', create_dept: '人工智能系', create_unit: '总公司', del_flag: 0 }
];

// 获取分类名称
const getCategoryName = (categoryId) => {
  const map = { 1: '分类1', 2: '分类2' };
  return map[categoryId] || '未分类';
};

// 获取分类下的数量
const getCategoryCount = (categoryId) => {
  return mockData.filter(item => item.category_id === categoryId).length;
};

// 获取审核状态名称
const getAuditName = (auditState) => {
  const map = { 0: '待审核', 1: '已通过', 2: '已驳回' };
  return map[auditState] ?? '未知';
};

// 获取审核状态标签类型
const getAuditTagType = (auditState) => {
  const map = { 0: 'warning', 1: 'success', 2: 'danger' };
  return map[auditState] || 'info';
};

// 左侧分类点击
const handleCategoryClick = (cat) => {
  activeCategory.value = cat.id;
  queryParams.category_id = cat.id;
  pageNum.value = 1;
  getList();
};

// 查询
const handleQuery = () => {
  pageNum.value = 1;
  getList();
};

// 重置
const handleReset = () => {
  queryParams.title = '';
  queryParams.category_id = null;
  queryParams.audit_state = null;
  queryParams.publish_date = null;
  activeCategory.value = null;
  pageNum.value = 1;
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  Object.assign(queryParams, {
    title: advancedParams.title,
    category_id: advancedParams.category_id,
    audit_state: advancedParams.audit_state,
    publish_date: advancedParams.publish_date,
    is_top: advancedParams.is_top,
    is_elite: advancedParams.is_elite,
    is_anonymous: advancedParams.is_anonymous,
    allow_reply: advancedParams.allow_reply,
    del_flag: advancedParams.del_flag,
    create_by: advancedParams.create_by,
    create_dept: advancedParams.create_dept,
    create_unit: advancedParams.create_unit
  });
  advancedQueryVisible.value = false;
  pageNum.value = 1;
  getList();
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 获取列表数据
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...mockData];

    if (queryParams.title) {
      filtered = filtered.filter(item => item.title.includes(queryParams.title));
    }
    if (queryParams.category_id !== null && queryParams.category_id !== undefined && queryParams.category_id !== '') {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.audit_state !== null && queryParams.audit_state !== undefined && queryParams.audit_state !== '') {
      filtered = filtered.filter(item => item.audit_state === queryParams.audit_state);
    }
    if (queryParams.publish_date) {
      filtered = filtered.filter(item => item.publish_date && item.publish_date.startsWith(queryParams.publish_date));
    }
    if (queryParams.is_top !== undefined && queryParams.is_top !== null && queryParams.is_top !== 0) {
      filtered = filtered.filter(item => item.is_top === 1);
    }
    if (queryParams.is_elite !== undefined && queryParams.is_elite !== null && queryParams.is_elite !== 0) {
      filtered = filtered.filter(item => item.is_elite === 1);
    }
    if (queryParams.is_anonymous !== undefined && queryParams.is_anonymous !== null && queryParams.is_anonymous !== 0) {
      filtered = filtered.filter(item => item.is_anonymous === 1);
    }
    if (queryParams.allow_reply !== undefined && queryParams.allow_reply !== null && queryParams.allow_reply !== 0) {
      filtered = filtered.filter(item => item.allow_reply === 1);
    }
    if (queryParams.del_flag !== undefined && queryParams.del_flag !== null && queryParams.del_flag !== 0) {
      filtered = filtered.filter(item => item.del_flag === 1);
    }

    total.value = filtered.length;
    const start = (pageNum.value - 1) * pageSize.value;
    const end = start + pageSize.value;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

// 添加
const handleAdd = () => {
  formMode.value = 'add';
  Object.assign(formData, {
    id: null,
    title: '',
    summary: '',
    category_id: null,
    attachment: '',
    sort_no: 0,
    content: '',
    publish_date: '',
    is_top: 0,
    is_elite: 0,
    is_anonymous: 0,
    allow_reply: 1,
    like_count: 0,
    reply_count: 0,
    view_count: 0,
    audit_state: 0
  });
  formDialogVisible.value = true;
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  formMode.value = 'edit';
  const row = selectedRows.value[0];
  Object.assign(formData, { ...row });
  formDialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  formMode.value = 'view';
  const row = selectedRows.value[0];
  Object.assign(formData, { ...row });
  formDialogVisible.value = true;
};

// 查看详情（跳转）
const handleViewDetail = (row) => {
  router.push({
    path: '/lc/discussion-detail',
    query: { id: row.id, noLayout: 1, mode: 'view' }
  });
};

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate();
  submitting.value = true;
  setTimeout(() => {
    if (formMode.value === 'add') {
      const newId = Math.max(...mockData.map(item => item.id)) + 1;
      const newRow = { ...formData, id: newId };
      mockData.unshift(newRow);
      ElMessage.success('添加成功');
    } else if (formMode.value === 'edit') {
      const index = mockData.findIndex(item => item.id === formData.id);
      if (index !== -1) {
        mockData[index] = { ...formData };
      }
      ElMessage.success('修改成功');
    }
    submitting.value = false;
    formDialogVisible.value = false;
    getList();
  }, 500);
};

// 审核通过
const handleAuditPass = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择数据');
    return;
  }
  ElMessageBox.confirm(`确认将选中的 ${selectedRows.value.length} 条数据审核通过？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const item = mockData.find(d => d.id === row.id);
        if (item) item.audit_state = 1;
      });
      ElMessage.success('审核通过成功');
      selectedRows.value = [];
      getList();
    })
    .catch(() => {});
};

// 审核不通过
const handleAuditReject = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择数据');
    return;
  }
  ElMessageBox.confirm(`确认将选中的 ${selectedRows.value.length} 条数据审核不通过？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const item = mockData.find(d => d.id === row.id);
        if (item) item.audit_state = 2;
      });
      ElMessage.success('审核不通过操作完成');
      selectedRows.value = [];
      getList();
    })
    .catch(() => {});
};

// 置顶/取消置顶
const handleTop = (isTop) => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择数据');
    return;
  }
  const action = isTop ? '置顶' : '取消置顶';
  ElMessageBox.confirm(`确认${action}选中的 ${selectedRows.value.length} 条数据？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const item = mockData.find(d => d.id === row.id);
        if (item) item.is_top = isTop ? 1 : 0;
      });
      ElMessage.success(`${action}成功`);
      selectedRows.value = [];
      getList();
    })
    .catch(() => {});
};

// 加精/取消加精
const handleElite = (isElite) => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择数据');
    return;
  }
  const action = isElite ? '加精' : '取消加精';
  ElMessageBox.confirm(`确认${action}选中的 ${selectedRows.value.length} 条数据？`, '提示', { type: 'warning' })
    .then(() => {
      selectedRows.value.forEach(row => {
        const item = mockData.find(d => d.id === row.id);
        if (item) item.is_elite = isElite ? 1 : 0;
      });
      ElMessage.success(`${action}成功`);
      selectedRows.value = [];
      getList();
    })
    .catch(() => {});
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.category_id !== null && queryParams.category_id !== undefined) params.append('category_id', queryParams.category_id);
  if (queryParams.audit_state !== null && queryParams.audit_state !== undefined) params.append('audit_state', queryParams.audit_state);
  if (queryParams.publish_date) params.append('publish_date', queryParams.publish_date);
  const url = `/lowCode/data/${tableName}/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出请求已发送');
};

// 下载导入模板
const handleDownloadTemplate = () => {
  const url = `/lowCode/data/${tableName}/importTemplate`;
  window.open(url, '_blank');
};

// 文件选择
const handleFileChange = (file) => {
  uploadFile.value = file.raw;
};

// 导入提交
const handleImportSubmit = () => {
  if (!uploadFile.value) {
    ElMessage.warning('请选择文件');
    return;
  }
  importing.value = true;
  setTimeout(() => {
    importing.value = false;
    importVisible.value = false;
    uploadFile.value = null;
    ElMessage.success('导入成功');
    getList();
  }, 1000);
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
};

// 初始化
onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

.discussion-layout {
  display: flex;
  gap: 16px;
  min-height: calc(100vh - 116px);
}

/* 左侧分类卡片 */
.left-sidebar {
  width: 220px;
  flex-shrink: 0;
}

.category-card-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.category-card {
  background: #fff;
  border: 2px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.25s ease;
  margin: 4px 8px;
}

.category-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.15);
  transform: translateY(-2px);
}

.category-card.active {
  border-color: #409eff;
  background: linear-gradient(135deg, #ecf5ff 0%, #f0f9ff 100%);
  box-shadow: 0 4px 20px rgba(64, 158, 255, 0.2);
}

.category-card-inner {
  display: flex;
  align-items: center;
  gap: 10px;
}

.category-icon {
  font-size: 18px;
  color: #409eff;
  flex-shrink: 0;
}

.category-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  flex: 1;
}

.category-count {
  font-size: 12px;
  color: #909399;
  background: #f4f4f5;
  padding: 2px 8px;
  border-radius: 10px;
}

/* 右侧主区域 */
.right-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

.query-area {
  background: #fff;
  padding: 14px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.query-form {
  margin-bottom: 0;
}

.query-form .el-form-item {
  margin-bottom: 0;
  margin-right: 12px;
}

.action-area {
  background: #fff;
  padding: 12px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.action-area .el-button {
  margin-left: 0;
}

.table-area {
  background: #fff;
  padding: 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.table-area .el-table {
  flex: 1;
}

.count-badge {
  display: inline-block;
  min-width: 24px;
  padding: 2px 8px;
  background: #f0f2f5;
  color: #606266;
  border-radius: 12px;
  font-size: 12px;
  text-align: center;
}

/* 表单弹窗 */
.form-dialog-body {
  max-height: 65vh;
  overflow-y: auto;
  padding: 8px 4px;
  scrollbar-width: thin;
}

.form-dialog-body::-webkit-scrollbar {
  width: 6px;
}

.form-dialog-body::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}

/* 高级查询 */
.advanced-query-body {
  padding: 8px 4px;
}

/* 导入 */
.import-body {
  padding: 8px 4px;
}

.import-actions {
  margin-top: 16px;
  text-align: center;
}

/* 响应式 */
@media (max-width: 1200px) {
  .discussion-layout {
    flex-direction: column;
  }
  .left-sidebar {
    width: 100%;
  }
  .category-card-list {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .category-card {
    min-width: 140px;
  }
}
</style>


















































































































































































































































































































































































































































































































