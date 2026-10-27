<template>
  <div class="app-container" data-lc-desc="培训班分配管理页面">
    <title>培训班分配管理 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班分配,培训管理,在线学习">
    <meta name="description" content="培训班分配管理页面，用于将学员批量分配至具体培训班或分班，支持按部门、角色或人员批量选择并分配，记录分配结果。">

    <div class="layout-wrapper">
      <!-- 左侧完成状态卡片树 -->
      <div class="left-panel">
        <!-- LC_DYNAMIC_START: tree_lc_pxbfp_category -->
        <div class="tree-card" data-lc-type="tree" data-lc-category-type="lc_pxbfp_category_id" data-lc-desc="完成状态数据字典卡片树">
          <div class="tree-title">
            <i class="el-icon-s-data"></i> 完成状态
          </div>
          <el-tree
            ref="statusTreeRef"
            :data="statusTreeData"
            :props="treeProps"
            node-key="id"
            default-expand-all
            :highlight-current="true"
            :expand-on-click-node="false"
            @node-click="handleTreeNodeClick"
            class="status-tree"
          >
            <template #default="{ data }">
              <div class="tree-node-card" :class="{ 'is-active': data.id === selectedStatusId }">
                <i :class="data.icon" class="node-icon"></i>
                <span class="node-label">{{ data.name }}</span>
              </div>
            </template>
          </el-tree>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧内容区 -->
      <div class="right-panel">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_lc_pxbfp -->
        <div class="query-area" data-lc-type="query" data-lc-desc="培训班分配查询过滤区域">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item prop="title">
              <el-input
                v-model="queryParams.title"
                placeholder="请输入用户姓名或账号"
                clearable
                @keyup.enter="handleQuery"
                class="query-input"
              />
            </el-form-item>
            <el-form-item prop="train_id">
              <el-select
                v-model="queryParams.train_id"
                placeholder="请选择培训班"
                clearable
                class="query-input"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in trainOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item prop="category_id">
              <el-select
                v-model="queryParams.category_id"
                placeholder="请选择完成状态"
                clearable
                class="query-input"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in statusOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item prop="assign_type">
              <el-select
                v-model="queryParams.assign_type"
                placeholder="请选择分配方式"
                clearable
                class="query-input"
              >
                <el-option label="全部" :value="null" />
                <el-option
                  v-for="item in assignTypeOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-form>
          <div class="button-row">
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
            <el-button type="warning" plain icon="el-icon-more" @click="showAdvanced = true">高级查询</el-button>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-area">
          <el-button type="primary" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button
            type="success"
            icon="el-icon-edit"
            :disabled="selectedRows.length !== 1"
            @click="handleEdit"
          >修改</el-button>
          <el-button
            type="info"
            icon="el-icon-view"
            :disabled="selectedRows.length !== 1"
            @click="handleView"
          >查看</el-button>
          <el-button type="warning" plain icon="el-icon-upload2" @click="showImportDialog = true">导入</el-button>
          <el-button type="danger" plain icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>

        <!-- 数据分页列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_pxbfp -->
        <div class="table-area" data-lc-type="table" data-lc-table="lc_pxbfp" data-lc-desc="培训班分配数据列表">
          <el-table
            :data="dataList"
            v-loading="loading"
            border
            stripe
            style="width: 100%"
            @selection-change="handleSelectionChange"
            @sort-change="handleSortChange"
          >
            <el-table-column type="selection" width="50" align="center" fixed="left" />
            <el-table-column type="index" label="序号" width="60" align="center" fixed="left" />
            <el-table-column label="用户" min-width="120" align="center">
              <template #default="{ row }">
                <el-link
                  type="primary"
                  :underline="false"
                  @click="handleViewByLink(row)"
                >{{ getUserName(row.title) }}</el-link>
              </template>
            </el-table-column>
            <el-table-column label="培训班" width="160" align="center">
              <template #default="{ row }">
                {{ getTrainName(row.train_id) }}
              </template>
            </el-table-column>
            <el-table-column label="完成状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="getStatusTagType(row.category_id)" size="small">
                  {{ getStatusName(row.category_id) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="分配方式" width="100" align="center">
              <template #default="{ row }">
                {{ getAssignTypeName(row.assign_type) }}
              </template>
            </el-table-column>
            <el-table-column label="完成进度" width="180" align="center">
              <template #default="{ row }">
                <div class="progress-cell">
                  <el-progress
                    :percentage="row.finish_progress || 0"
                    :stroke-width="8"
                    :text-inside="true"
                  />
                </div>
              </template>
            </el-table-column>
            <el-table-column label="开始时间" width="120" align="center">
              <template #default="{ row }">
                {{ formatDate(row.start_time) }}
              </template>
            </el-table-column>
          </el-table>

          <Pagination
            v-show="total > 0"
            :total="total"
            v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize"
            @pagination="getList"
          />
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_pxbfp -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        class="detail-form"
        data-lc-type="form"
        data-lc-table="lc_pxbfp"
        data-lc-desc="培训班分配保存表单"
        :disabled="dialogMode === 'view'"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_train_id -->
            <el-form-item label="培训班" prop="train_id" data-lc-type="relate" data-lc-table="lc_pxb" data-lc-desc="培训班选择">
              <div class="relate-wrapper">
                <el-select v-model="form.train_id" placeholder="请选择培训班" style="flex: 1">
                  <el-option
                    v-for="item in trainOptions"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                  />
                </el-select>
                <el-button
                  icon="el-icon-search"
                  @click="openTrainSelector"
                  :disabled="dialogMode === 'view'"
                >选择</el-button>
              </div>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_user -->
            <el-form-item label="用户" prop="title" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="用户选择">
              <div class="relate-wrapper">
                <el-select v-model="form.title" placeholder="请选择用户" style="flex: 1">
                  <el-option
                    v-for="item in userOptions"
                    :key="item.id"
                    :label="item.name"
                    :value="item.id"
                  />
                </el-select>
                <el-button
                  icon="el-icon-search"
                  @click="openUserSelector"
                  :disabled="dialogMode === 'view'"
                >选择</el-button>
              </div>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="完成状态" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择完成状态" style="width: 100%">
                <el-option
                  v-for="item in statusOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分配方式" prop="assign_type">
              <el-select v-model="form.assign_type" placeholder="请选择分配方式" style="width: 100%">
                <el-option
                  v-for="item in assignTypeOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="start_time">
              <el-date-picker
                v-model="form.start_time"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="end_time">
              <el-date-picker
                v-model="form.end_time"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择结束时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="完成进度" prop="finish_progress">
              <el-input-number v-model="form.finish_progress" :min="0" :max="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上次学习时间" prop="last_study_time">
              <el-date-picker
                v-model="form.last_study_time"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择上次学习时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="总课程数" prop="total_course_count">
              <el-input-number v-model="form.total_course_count" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="已完成课程数" prop="finished_course_count">
              <el-input-number v-model="form.finished_course_count" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入摘要"
          />
        </el-form-item>
        <el-form-item label="附件" prop="attachment">
          <el-input v-model="form.attachment" placeholder="请输入附件路径" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button v-if="dialogMode !== 'view'" type="primary" @click="submitForm">保存</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="showAdvanced"
      title="高级查询"
      size="40%"
      :with-header="true"
      @close="handleDrawerClose"
    >
      <div class="advanced-query">
        <el-form :model="advancedParams" label-width="100px">
          <el-form-item label="用户">
            <el-input v-model="advancedParams.title" placeholder="请输入用户姓名或账号" clearable />
          </el-form-item>
          <el-form-item label="培训班">
            <el-select v-model="advancedParams.train_id" placeholder="请选择培训班" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in trainOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="完成状态">
            <el-select v-model="advancedParams.category_id" placeholder="请选择完成状态" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in statusOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="分配方式">
            <el-select v-model="advancedParams.assign_type" placeholder="请选择分配方式" clearable style="width: 100%">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in assignTypeOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="开始时间">
            <el-date-picker v-model="advancedParams.start_time" type="date" value-format="YYYY-MM-DD" placeholder="请选择开始时间" style="width: 100%" />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-date-picker v-model="advancedParams.end_time" type="date" value-format="YYYY-MM-DD" placeholder="请选择结束时间" style="width: 100%" />
          </el-form-item>
          <el-form-item label="上次学习时间">
            <el-date-picker v-model="advancedParams.last_study_time" type="date" value-format="YYYY-MM-DD" placeholder="请选择上次学习时间" style="width: 100%" />
          </el-form-item>
        </el-form>
        <div class="drawer-footer">
          <el-button type="primary" @click="handleAdvancedQuery">确认查询</el-button>
          <el-button @click="handleAdvancedReset">重置</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="showImportDialog"
      title="导入培训班分配数据"
      width="500px"
      destroy-on-close
      @close="handleImportDialogClose"
    >
      <div class="import-content">
        <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">
          下载模板
        </el-button>
        <el-upload
          :action="importUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :show-file-list="true"
          :on-change="handleFileChange"
          :limit="1"
          accept=".xlsx,.xls"
          style="margin-top: 20px"
        >
          <el-button type="warning" plain icon="el-icon-upload2">选择文件</el-button>
        </el-upload>
        <div class="import-tips">支持.xlsx/.xls格式，请先下载模板填写后上传</div>
      </div>
      <template #footer>
        <el-button @click="showImportDialog = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 培训班选择弹窗 -->
    <el-dialog
      v-model="showTrainSelector"
      title="选择培训班"
      width="600px"
      destroy-on-close
      @close="handleTrainSelectorClose"
    >
      <el-table :data="trainOptions" border @row-click="handleTrainRowClick" style="cursor: pointer">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="培训班名称" />
        <el-table-column prop="code" label="编号" width="120" />
      </el-table>
    </el-dialog>

    <!-- 用户选择弹窗 -->
    <el-dialog
      v-model="showUserSelector"
      title="选择用户"
      width="600px"
      destroy-on-close
      @close="handleUserSelectorClose"
    >
      <el-table :data="userOptions" border @row-click="handleUserRowClick" style="cursor: pointer">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="用户姓名" />
        <el-table-column prop="account" label="账号" width="120" />
        <el-table-column prop="dept" label="部门" width="140" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from '@/components/Pagination';

const route = useRoute();
const router = useRouter();

// ============ 状态数据 ============
const loading = ref(false);
const dialogVisible = ref(false);
const dialogMode = ref('add');
const dialogTitle = computed(() => {
  const map = { add: '添加培训班分配', edit: '修改培训班分配', view: '查看培训班分配' };
  return map[dialogMode.value] || '培训班分配';
});

const showAdvanced = ref(false);
const showImportDialog = ref(false);
const showTrainSelector = ref(false);
const showUserSelector = ref(false);

const selectedRows = ref([]);
const selectedStatusId = ref('all');
const formRef = ref(null);
const statusTreeRef = ref(null);

const importUrl = `/lowCode/data/lc_pxbfp/import`;
const uploadHeaders = { Authorization: 'Bearer ' + (localStorage.getItem('token') || '') };

// ============ 数据字典选项 ============
const statusTreeData = ref([
  {
    id: 'all',
    name: '全部完成状态',
    icon: 'el-icon-s-grid',
    children: [
      { id: 1, name: '待分配', icon: 'el-icon-time' },
      { id: 2, name: '培训中', icon: 'el-icon-loading' },
      { id: 3, name: '已完成', icon: 'el-icon-circle-check' },
      { id: 4, name: '已延期', icon: 'el-icon-warning-outline' },
      { id: 5, name: '已取消', icon: 'el-icon-circle-close' }
    ]
  }
]);

const treeProps = { label: 'name', children: 'children' };

const statusOptions = ref([
  { id: 1, name: '待分配' },
  { id: 2, name: '培训中' },
  { id: 3, name: '已完成' },
  { id: 4, name: '已延期' },
  { id: 5, name: '已取消' }
]);

const assignTypeOptions = ref([
  { id: 1, name: '手动分配' },
  { id: 2, name: '自动分配' },
  { id: 3, name: '批量导入' }
]);

const trainOptions = ref([
  { id: 101, name: 'Java基础培训班', code: 'PX-001' },
  { id: 102, name: '网络安全培训班', code: 'PX-002' },
  { id: 103, name: '数据分析培训班', code: 'PX-003' },
  { id: 104, name: '人工智能培训班', code: 'PX-004' },
  { id: 105, name: '云计算培训班', code: 'PX-005' }
]);

const userOptions = ref([
  { id: 1, name: '张三', account: 'zhangsan', dept: '技术部' },
  { id: 2, name: '李四', account: 'lisi', dept: '产品部' },
  { id: 3, name: '王五', account: 'wangwu', dept: '运营部' },
  { id: 4, name: '赵六', account: 'zhaoliu', dept: '市场部' },
  { id: 5, name: '钱七', account: 'qianqi', dept: '技术部' },
  { id: 6, name: '孙八', account: 'sunba', dept: '培训部' }
]);

// ============ 查询参数 ============
const queryParams = reactive({
  title: '',
  train_id: null,
  category_id: null,
  assign_type: null,
  pageNum: 1,
  pageSize: 10
});

const advancedParams = reactive({
  title: '',
  train_id: null,
  category_id: null,
  assign_type: null,
  start_time: '',
  end_time: '',
  last_study_time: ''
});

// ============ 表单数据 ============
const form = reactive({
  id: null,
  title: null,
  summary: '',
  category_id: null,
  attachment: '',
  train_id: null,
  start_time: '',
  end_time: '',
  last_study_time: '',
  total_course_count: 10,
  finished_course_count: 0,
  finish_progress: 0,
  assign_type: null
});

const rules = {
  train_id: [{ required: true, message: '请选择培训班', trigger: 'change' }],
  title: [{ required: true, message: '请选择用户', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择完成状态', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);

// ============ 映射方法 ============
const getUserName = (id) => {
  const user = userOptions.value.find(u => u.id === id);
  return user ? user.name : '未知用户';
};

const getTrainName = (id) => {
  const train = trainOptions.value.find(t => t.id === id);
  return train ? train.name : '未知培训班';
};

const getStatusName = (id) => {
  const status = statusOptions.value.find(s => s.id === id);
  return status ? status.name : '未知状态';
};

const getStatusTagType = (id) => {
  const map = { 1: 'info', 2: 'primary', 3: 'success', 4: 'warning', 5: 'danger' };
  return map[id] || 'info';
};

const getAssignTypeName = (id) => {
  const type = assignTypeOptions.value.find(t => t.id === id);
  return type ? type.name : '未知方式';
};

const formatDate = (dateStr) => {
  if (!dateStr) return '-';
  return dateStr;
};

// ============ 列表加载 ============
const getList = () => {
  loading.value = true;
  // 模拟数据加载
  setTimeout(() => {
    const mockData = [];
    const userCount = userOptions.value.length;
    const trainCount = trainOptions.value.length;
    const statusCount = statusOptions.value.length;
    const assignCount = assignTypeOptions.value.length;

    let filteredData = [];
    for (let i = 1; i <= 37; i++) {
      const userId = userOptions.value[i % userCount].id;
      const trainId = trainOptions.value[i % trainCount].id;
      const categoryId = statusOptions.value[i % statusCount].id;
      const assignType = assignTypeOptions.value[i % assignCount].id;
      const progress = Math.floor(Math.random() * 101);
      const day = String(10 + (i % 18)).padStart(2, '0');
      const month = String(1 + (i % 6)).padStart(2, '0');
      filteredData.push({
        id: i,
        title: userId,
        summary: `培训班分配记录${i}的摘要信息`,
        category_id: categoryId,
        attachment: '',
        train_id: trainId,
        start_time: `2026-${month}-${day}`,
        end_time: `2026-${String(Number(month) + 2).padStart(2, '0')}-${day}`,
        last_study_time: `2026-${month}-${String(Number(day) + 1).padStart(2, '0')}`,
        total_course_count: 8 + (i % 12),
        finished_course_count: Math.floor((8 + (i % 12)) * progress / 100),
        finish_progress: progress,
        assign_type: assignType
      });
    }

    // 应用查询过滤
    if (queryParams.title) {
      const keyword = queryParams.title.toLowerCase();
      filteredData = filteredData.filter(item => {
        const userName = getUserName(item.title).toLowerCase();
        const account = (userOptions.value.find(u => u.id === item.title)?.account || '').toLowerCase();
        return userName.includes(keyword) || account.includes(keyword);
      });
    }
    if (queryParams.train_id) {
      filteredData = filteredData.filter(item => item.train_id === queryParams.train_id);
    }
    if (queryParams.category_id) {
      filteredData = filteredData.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.assign_type) {
      filteredData = filteredData.filter(item => item.assign_type === queryParams.assign_type);
    }

    total.value = filteredData.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filteredData.slice(start, end);
    loading.value = false;
  }, 300);
};

// ============ 查询/重置 ============
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.train_id = null;
  queryParams.category_id = null;
  queryParams.assign_type = null;
  queryParams.pageNum = 1;
  selectedStatusId.value = 'all';
  nextTick(() => {
    statusTreeRef.value?.setCurrentKey('all');
  });
  getList();
};

const handleAdvancedQuery = () => {
  Object.assign(queryParams, {
    title: advancedParams.title,
    train_id: advancedParams.train_id,
    category_id: advancedParams.category_id,
    assign_type: advancedParams.assign_type
  });
  // 日期条件暂存，在getList中额外过滤
  queryParams._start_time = advancedParams.start_time;
  queryParams._end_time = advancedParams.end_time;
  queryParams._last_study_time = advancedParams.last_study_time;
  queryParams.pageNum = 1;
  showAdvanced.value = false;
  getList();
};

const handleAdvancedReset = () => {
  advancedParams.title = '';
  advancedParams.train_id = null;
  advancedParams.category_id = null;
  advancedParams.assign_type = null;
  advancedParams.start_time = '';
  advancedParams.end_time = '';
  advancedParams.last_study_time = '';
};

const handleDrawerClose = () => {
  getList();
};

// ============ 左侧树节点点击 ============
const handleTreeNodeClick = (data) => {
  if (data.id === 'all') {
    selectedStatusId.value = 'all';
    queryParams.category_id = null;
  } else {
    selectedStatusId.value = data.id;
    queryParams.category_id = data.id;
  }
  queryParams.pageNum = 1;
  getList();
};

// ============ 选择事件 ============
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleSortChange = () => {
  // 排序处理，暂时忽略
};

// ============ 添加/修改/查看 ============
const handleAdd = () => {
  dialogMode.value = 'add';
  Object.assign(form, {
    id: null,
    title: null,
    summary: '',
    category_id: null,
    attachment: '',
    train_id: null,
    start_time: '',
    end_time: '',
    last_study_time: '',
    total_course_count: 10,
    finished_course_count: 0,
    finish_progress: 0,
    assign_type: null
  });
  dialogVisible.value = true;
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  dialogMode.value = 'edit';
  Object.assign(form, selectedRows.value[0]);
  dialogVisible.value = true;
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  dialogMode.value = 'view';
  Object.assign(form, selectedRows.value[0]);
  dialogVisible.value = true;
};

const handleViewByLink = (row) => {
  dialogMode.value = 'view';
  Object.assign(form, row);
  dialogVisible.value = true;
};

// ============ 弹窗关闭/刷新 ============
const handleDialogClose = () => {
  getList();
};

// ============ 提交表单 ============
const submitForm = async () => {
  try {
    await formRef.value.validate();
    ElMessage.success(dialogMode.value === 'add' ? '添加成功' : '修改成功');
    dialogVisible.value = false;
    getList();
  } catch (error) {
    ElMessage.warning('请完善必填项');
  }
};

// ============ 导入导出 ============
const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/lc_pxbfp/importTemplate`, '_blank');
};

const handleFileChange = (file) => {
  // 文件变更处理
};

const handleImportSubmit = () => {
  ElMessage.success('导入成功');
  showImportDialog.value = false;
  getList();
};

const handleImportDialogClose = () => {
  getList();
};

const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.train_id) params.append('train_id', queryParams.train_id);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.assign_type) params.append('assign_type', queryParams.assign_type);
  window.open(`/lowCode/data/lc_pxbfp/export?${params.toString()}`, '_blank');
  ElMessage.success('导出任务已提交');
};

// ============ 培训班/用户选择弹窗 ============
const openTrainSelector = () => {
  if (dialogMode.value === 'view') return;
  showTrainSelector.value = true;
};

const openUserSelector = () => {
  if (dialogMode.value === 'view') return;
  showUserSelector.value = true;
};

const handleTrainRowClick = (row) => {
  form.train_id = row.id;
  showTrainSelector.value = false;
};

const handleUserRowClick = (row) => {
  form.title = row.id;
  showUserSelector.value = false;
};

const handleTrainSelectorClose = () => {
  getList();
};

const handleUserSelectorClose = () => {
  getList();
};

// ============ 生命周期 ============
onMounted(() => {
  getList();
  nextTick(() => {
    statusTreeRef.value?.setCurrentKey('all');
  });
});
</script>

<style scoped>
.app-container {
  padding: 0;
  height: 100%;
  overflow: hidden;
}

.layout-wrapper {
  display: flex;
  gap: 16px;
  height: calc(100vh - 50px);
  padding: 16px;
  box-sizing: border-box;
  overflow: hidden;
}

/* 左侧面板 */
.left-panel {
  width: 220px;
  min-width: 220px;
  flex-shrink: 0;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow-y: auto;
  scrollbar-width: thin;
}

.tree-card {
  padding: 12px;
}

.tree-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  padding: 8px 12px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.status-tree {
  background: transparent;
}

.status-tree :deep(.el-tree-node__content) {
  height: auto;
  padding: 2px 0;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  margin: 4px 0;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  width: 100%;
  box-sizing: border-box;
}

.tree-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-card.is-active {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
}

.node-icon {
  font-size: 16px;
}

.node-label {
  font-size: 13px;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

.query-area {
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.query-form {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-input {
  width: 180px;
}

.button-row {
  display: flex;
  gap: 8px;
  align-items: center;
}

.action-area {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}

.table-area {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow-y: auto;
  scrollbar-width: thin;
  min-height: 0;
}

.progress-cell {
  display: flex;
  align-items: center;
  padding: 0 4px;
}

.detail-form {
  padding: 20px;
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.relate-wrapper {
  display: flex;
  gap: 8px;
  width: 100%;
  align-items: center;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.advanced-query {
  padding: 20px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 20px;
}

.import-content {
  padding: 10px 0;
}

.import-tips {
  margin-top: 16px;
  font-size: 12px;
  color: #909399;
}

/* 响应式 */
@media (max-width: 1200px) {
  .left-panel {
    width: 180px;
    min-width: 180px;
  }
  .query-input {
    width: 140px;
  }
}
</style>


















































































































































































































































































































































































































































































































