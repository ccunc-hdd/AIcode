<template>
  <title>答卷大题记录管理 - 在线学习考试系统</title>
  <meta name="keywords" content="答卷大题记录,在线考试,大题管理,阅卷管理,答题状态">
  <meta name="description" content="答卷大题记录管理页面，用于集中展示、查询和维护在线考试管理子系统中的答卷大题记录数据，支持按大题类型、答题状态、阅卷状态等条件进行过滤，支持添加、修改、查看、导入、导出等操作。">

  <div class="app-container">
    <div class="layout-wrapper">
      <!-- 左侧分类树 -->
      <div class="left-tree-panel">
        <!-- LC_DYNAMIC_START: tree_lc_djdtjl_category -->
        <el-card shadow="hover" class="tree-card"
                 data-lc-type="tree"
                 data-lc-category-type="lc_djdtjl_category_id"
                 data-lc-desc="答卷大题记录大题类型分类树">
          <template #header>
            <div class="tree-header">
              <i class="fa-solid fa-layer-group" style="margin-right:6px;color:#409eff;"></i>
              <span>大题类型</span>
            </div>
          </template>
          <el-tree
            ref="categoryTreeRef"
            :data="categoryTreeData"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            node-key="id"
            default-expand-all
            highlight-current
            :current-node-key="currentCategoryNodeKey"
            @node-click="handleTreeNodeClick"
          />
        </el-card>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧主区域 -->
      <div class="right-panel">
        <!-- 查询条件区 -->
        <!-- LC_DYNAMIC_START: query_lc_djdtjl -->
        <el-form :inline="true" :model="queryParams" class="query-form"
                 data-lc-type="query" data-lc-desc="答卷大题记录查询过滤">
          <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入答卷ID" clearable style="width:180px;" />
          </el-form-item>
          <el-form-item prop="dtmc">
            <el-input v-model="queryParams.dtmc" placeholder="请输入大题名称" clearable style="width:180px;" />
          </el-form-item>
          <el-form-item prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择大题类型" clearable style="width:180px;">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="dtzt">
            <el-select v-model="queryParams.dtzt" placeholder="请选择答题状态" clearable style="width:180px;">
              <el-option label="全部" :value="null" />
              <el-option v-for="item in dtztOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区 -->
        <div class="action-bar">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button icon="el-icon-more" @click="advancedDrawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button icon="el-icon-upload2" @click="importDialogVisible = true">导入</el-button>
          <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>

        <!-- 数据列表区 -->
        <!-- LC_DYNAMIC_START: table_lc_djdtjl -->
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          stripe
          border
          style="width:100%;margin-top:12px;"
          data-lc-type="table"
          data-lc-table="lc_djdtjl"
          data-lc-desc="答卷大题记录数据列表"
          @selection-change="handleSelectionChange"
          @row-click="handleRowClick"
        >
          <el-table-column type="selection" width="50" fixed="left" />
          <el-table-column type="index" label="序号" width="60" fixed="left" />
          <el-table-column prop="title" label="答卷ID" min-width="120">
            <template #default="{ row }">
              <el-link type="primary" @click.stop="handleViewDetail(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="dtmc" label="大题名称" width="160" show-overflow-tooltip />
          <el-table-column prop="category_id" label="大题类型" width="110">
            <template #default="{ row }">
              <el-tag size="small" type="info">{{ getCategoryName(row.category_id) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="mrfz" label="满分" width="80" align="center" />
          <el-table-column prop="dtdf" label="得分" width="80" align="center">
            <template #default="{ row }">
              <span :style="{ color: row.dtdf >= row.mrfz * 0.6 ? '#67c23a' : '#e6a23c', fontWeight: 'bold' }">{{ row.dtdf }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="dtzt" label="答题状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getDtztTagType(row.dtzt)" size="small">{{ getDtztName(row.dtzt) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="yjzt" label="阅卷状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getYjztTagType(row.yjzt)" size="small">{{ getYjztName(row.yjzt) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页 -->
        <Pagination
          v-show="total > 0"
          :total="total"
          :page="queryParams.pageNum"
          :limit="queryParams.pageSize"
          @pagination="handlePageChange"
          style="margin-top:12px;"
        />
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
      class="form-dialog"
    >
      <div class="dialog-body">
        <!-- LC_DYNAMIC_START: form_lc_djdtjl -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          :disabled="formMode === 'view'"
          label-width="110px"
          data-lc-type="form"
          data-lc-table="lc_djdtjl"
          data-lc-desc="答卷大题记录保存表单"
        >
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="答卷ID" prop="title">
                <el-input v-model="form.title" placeholder="请输入答卷ID" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_dtid -->
              <el-form-item label="大题ID" prop="dtid"
                            data-lc-type="relate" data-lc-table="lc_dtgl" data-lc-desc="关联大题管理">
                <el-select v-model="form.dtid" placeholder="请选择大题" filterable clearable style="width:100%;">
                  <el-option v-for="item in dtglOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <el-form-item label="大题名称" prop="dtmc">
                <el-input v-model="form.dtmc" placeholder="请输入大题名称" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="大题类型" prop="category_id">
                <el-select v-model="form.category_id" placeholder="请选择大题类型" clearable style="width:100%;">
                  <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="大题序号" prop="dtpx">
                <el-input-number v-model="form.dtpx" :min="1" :max="100" style="width:100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="满分" prop="mrfz">
                <el-input-number v-model="form.mrfz" :min="0" :max="200" :precision="1" style="width:100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="得分" prop="dtdf">
                <el-input-number v-model="form.dtdf" :min="0" :max="200" :precision="1" style="width:100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="答题状态" prop="dtzt">
                <el-select v-model="form.dtzt" placeholder="请选择答题状态" clearable style="width:100%;">
                  <el-option v-for="item in dtztOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- LC_DYNAMIC_START: relate_yjr -->
              <el-form-item label="阅卷人" prop="yjr"
                            data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="关联用户表阅卷人">
                <el-select v-model="form.yjr" placeholder="请选择阅卷人" filterable clearable style="width:100%;">
                  <el-option v-for="item in yjrOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="12">
              <el-form-item label="阅卷状态" prop="yjzt">
                <el-select v-model="form.yjzt" placeholder="请选择阅卷状态" clearable style="width:100%;">
                  <el-option v-for="item in yjztOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="阅卷时间" prop="yjsj">
                <el-date-picker v-model="form.yjsj" type="datetime" placeholder="请选择阅卷时间" style="width:100%;" value-format="YYYY-MM-DD HH:mm:ss" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="阅卷评语" prop="yjpy">
                <el-input v-model="form.yjpy" type="textarea" :rows="2" placeholder="请输入阅卷评语" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="阅卷备注" prop="yjbz">
                <el-input v-model="form.yjbz" type="textarea" :rows="2" placeholder="请输入阅卷备注" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="备注说明" prop="summary">
                <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="请输入备注说明" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      size="480px"
      @close="handleAdvancedDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_djdtjl -->
      <el-form :model="advancedParams" label-width="110px"
               data-lc-type="query" data-lc-desc="答卷大题记录高级查询">
        <el-form-item label="答卷ID" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入答卷ID" clearable />
        </el-form-item>
        <el-form-item label="大题名称" prop="dtmc">
          <el-input v-model="advancedParams.dtmc" placeholder="请输入大题名称" clearable />
        </el-form-item>
        <el-form-item label="大题类型" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择大题类型" clearable style="width:100%;">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="大题序号" prop="dtpx">
          <el-input-number v-model="advancedParams.dtpx" :min="1" :max="100" style="width:100%;" />
        </el-form-item>
        <el-form-item label="答题状态" prop="dtzt">
          <el-select v-model="advancedParams.dtzt" placeholder="请选择答题状态" clearable style="width:100%;">
            <el-option v-for="item in dtztOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="阅卷状态" prop="yjzt">
          <el-select v-model="advancedParams.yjzt" placeholder="请选择阅卷状态" clearable style="width:100%;">
            <el-option v-for="item in yjztOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="阅卷人" prop="yjr">
          <el-select v-model="advancedParams.yjr" placeholder="请选择阅卷人" filterable clearable style="width:100%;">
            <el-option v-for="item in yjrOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="阅卷时间" prop="yjsj">
          <el-date-picker v-model="advancedParams.yjsjRange" type="datetimerange" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" style="width:100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="handleAdvancedReset">重置</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入答卷大题记录"
      width="560px"
      destroy-on-close
      @close="handleImportDialogClose"
    >
      <div class="import-content">
        <el-alert type="info" :closable="false" show-icon title="请先下载导入模板，按模板格式填写数据后上传。导入时需校验答卷ID、大题ID、大题类型、答题状态、阅卷状态等字段的合法性。" style="margin-bottom:16px;" />
        <div class="import-actions">
          <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">下载模板</el-button>
        </div>
        <el-upload
          ref="uploadRef"
          drag
          action="#"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls,.csv"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          style="margin-top:12px;"
        >
          <i class="el-icon-upload" style="font-size:40px;color:#c0c4cc;"></i>
          <div class="el-upload__text">将文件拖到此处，或<em>点击选择文件</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx / .xls / .csv 格式文件</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="importLoading" :disabled="!importFile" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Pagination from "@/components/Pagination";

const route = useRoute();
const router = useRouter();
const tableName = ref('lc_djdtjl');

// ============ 模拟数据 ============
const mockData = [
  { id: 1, title: 'DJ2026082001', dtid: 'DT001', dtmc: '单选题部分', category_id: 3, dtpx: 1, mrfz: 20, dtdf: 18, dtzt: '1', yjr: 1001, yjzt: '1', yjsj: '2026-08-20 10:30:00', yjpy: '答题规范，得分合理', yjbz: '', summary: '' },
  { id: 2, title: 'DJ2026082001', dtid: 'DT002', dtmc: '多选题部分', category_id: 4, dtpx: 2, mrfz: 30, dtdf: 26, dtzt: '1', yjr: 1002, yjzt: '1', yjsj: '2026-08-20 10:35:00', yjpy: '整体良好', yjbz: '', summary: '' },
  { id: 3, title: 'DJ2026082001', dtid: 'DT003', dtmc: '判断题部分', category_id: 5, dtpx: 3, mrfz: 15, dtdf: 12, dtzt: '1', yjr: 1001, yjzt: '1', yjsj: '2026-08-20 10:40:00', yjpy: '', yjbz: '有1题判断错误', summary: '' },
  { id: 4, title: 'DJ2026082002', dtid: 'DT004', dtmc: '填空题部分', category_id: 6, dtpx: 1, mrfz: 20, dtdf: 15, dtzt: '1', yjr: 1003, yjzt: '1', yjsj: '2026-08-20 14:00:00', yjpy: '填空题得分偏低', yjbz: '', summary: '' },
  { id: 5, title: 'DJ2026082002', dtid: 'DT005', dtmc: '简答题部分', category_id: 7, dtpx: 2, mrfz: 25, dtdf: 22, dtzt: '1', yjr: 1002, yjzt: '1', yjsj: '2026-08-20 14:20:00', yjpy: '论述清晰', yjbz: '', summary: '' },
  { id: 6, title: 'DJ2026082003', dtid: 'DT006', dtmc: '综合题部分', category_id: 8, dtpx: 1, mrfz: 50, dtdf: 42, dtzt: '1', yjr: 1001, yjzt: '1', yjsj: '2026-08-21 09:00:00', yjpy: '综合分析能力强', yjbz: '', summary: '' },
  { id: 7, title: 'DJ2026082004', dtid: 'DT001', dtmc: '单选题部分', category_id: 3, dtpx: 1, mrfz: 20, dtdf: 10, dtzt: '0', yjr: null, yjzt: '0', yjsj: null, yjpy: '', yjbz: '', summary: '' },
  { id: 8, title: 'DJ2026082004', dtid: 'DT002', dtmc: '多选题部分', category_id: 4, dtpx: 2, mrfz: 30, dtdf: 0, dtzt: '0', yjr: null, yjzt: '0', yjsj: null, yjpy: '', yjbz: '', summary: '' },
  { id: 9, title: 'DJ2026082005', dtid: 'DT003', dtmc: '判断题部分', category_id: 5, dtpx: 1, mrfz: 15, dtdf: 13, dtzt: '1', yjr: 1002, yjzt: '2', yjsj: null, yjpy: '', yjbz: '正在评阅中', summary: '' },
  { id: 10, title: 'DJ2026082006', dtid: 'DT004', dtmc: '填空题部分', category_id: 6, dtpx: 1, mrfz: 20, dtdf: 17, dtzt: '1', yjr: 1003, yjzt: '3', yjsj: '2026-08-21 11:00:00', yjpy: '部分填空题答案不规范', yjbz: '需复核', summary: '' },
  { id: 11, title: 'DJ2026082007', dtid: 'DT005', dtmc: '简答题部分', category_id: 7, dtpx: 1, mrfz: 25, dtdf: 20, dtzt: '1', yjr: 1001, yjzt: '1', yjsj: '2026-08-21 15:30:00', yjpy: '要点齐全', yjbz: '', summary: '' },
  { id: 12, title: 'DJ2026082008', dtid: 'DT006', dtmc: '综合题部分', category_id: 8, dtpx: 1, mrfz: 50, dtdf: 35, dtzt: '2', yjr: 1002, yjzt: '2', yjsj: null, yjpy: '', yjbz: '', summary: '' }
];

// ============ 分类树数据 ============
const categoryTreeData = ref([
  { id: 0, name: '全部大题类型', children: [
    { id: 1, name: '分类1' },
    { id: 2, name: '分类2' },
    { id: 3, name: '单选题' },
    { id: 4, name: '多选题' },
    { id: 5, name: '判断题' },
    { id: 6, name: '填空题' },
    { id: 7, name: '简答题' },
    { id: 8, name: '综合题' }
  ]}
]);

const categoryOptions = ref([
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' },
  { id: 3, name: '单选题' },
  { id: 4, name: '多选题' },
  { id: 5, name: '判断题' },
  { id: 6, name: '填空题' },
  { id: 7, name: '简答题' },
  { id: 8, name: '综合题' }
]);

const dtztOptions = ref([
  { id: '0', name: '未作答' },
  { id: '1', name: '已作答' },
  { id: '2', name: '部分作答' }
]);

const yjztOptions = ref([
  { id: '0', name: '未阅卷' },
  { id: '1', name: '已阅卷' },
  { id: '2', name: '阅卷中' },
  { id: '3', name: '已驳回' }
]);

const dtglOptions = ref([
  { id: 'DT001', name: '单选题部分' },
  { id: 'DT002', name: '多选题部分' },
  { id: 'DT003', name: '判断题部分' },
  { id: 'DT004', name: '填空题部分' },
  { id: 'DT005', name: '简答题部分' },
  { id: 'DT006', name: '综合题部分' }
]);

const yjrOptions = ref([
  { id: 1001, name: '张老师' },
  { id: 1002, name: '李老师' },
  { id: 1003, name: '王老师' }
]);

// ============ 查询参数 ============
const queryParams = reactive({
  title: '',
  dtmc: '',
  category_id: null,
  dtzt: null,
  pageNum: 1,
  pageSize: 10
});

const advancedParams = reactive({
  title: '',
  dtmc: '',
  category_id: null,
  dtpx: null,
  dtzt: null,
  yjzt: null,
  yjr: null,
  yjsjRange: null
});

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);
const tableRef = ref(null);
const categoryTreeRef = ref(null);
const currentCategoryNodeKey = ref(0);

// ============ 表单 ============
const dialogVisible = ref(false);
const dialogTitle = ref('');
const formMode = ref('add');
const submitLoading = ref(false);
const formRef = ref(null);

const emptyForm = {
  id: null,
  title: '',
  dtid: '',
  dtmc: '',
  category_id: null,
  dtpx: 1,
  mrfz: 0,
  dtdf: 0,
  dtzt: '0',
  yjr: null,
  yjzt: '0',
  yjsj: null,
  yjpy: '',
  yjbz: '',
  summary: ''
};

const form = reactive({ ...emptyForm });

const rules = {
  title: [{ required: true, message: '请输入答卷ID', trigger: 'blur' }],
  dtid: [{ required: true, message: '请选择大题ID', trigger: 'change' }],
  dtmc: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择大题类型', trigger: 'change' }],
  dtpx: [{ required: true, message: '请输入大题序号', trigger: 'blur' }],
  mrfz: [{ required: true, message: '请输入满分', trigger: 'blur' }],
  dtdf: [{ required: true, message: '请输入得分', trigger: 'blur' }],
  dtzt: [{ required: true, message: '请选择答题状态', trigger: 'change' }],
  yjzt: [{ required: true, message: '请选择阅卷状态', trigger: 'change' }]
};

// ============ 导入 ============
const importDialogVisible = ref(false);
const importLoading = ref(false);
const importFile = ref(null);
const uploadRef = ref(null);

// ============ 高级查询抽屉 ============
const advancedDrawerVisible = ref(false);

// ============ 方法 ============
const getCategoryName = (id) => {
  const item = categoryOptions.value.find(o => o.id === id);
  return item ? item.name : (id || '');
};

const getDtztName = (val) => {
  const item = dtztOptions.value.find(o => o.id === val);
  return item ? item.name : (val || '');
};

const getDtztTagType = (val) => {
  if (val === '1') return 'success';
  if (val === '0') return 'info';
  if (val === '2') return 'warning';
  return 'info';
};

const getYjztName = (val) => {
  const item = yjztOptions.value.find(o => o.id === val);
  return item ? item.name : (val || '');
};

const getYjztTagType = (val) => {
  if (val === '1') return 'success';
  if (val === '0') return 'info';
  if (val === '2') return 'warning';
  if (val === '3') return 'danger';
  return 'info';
};

const buildFilteredData = () => {
  let filtered = [...mockData];
  if (queryParams.title) {
    filtered = filtered.filter(item => item.title.includes(queryParams.title));
  }
  if (queryParams.dtmc) {
    filtered = filtered.filter(item => item.dtmc.includes(queryParams.dtmc));
  }
  if (queryParams.category_id) {
    filtered = filtered.filter(item => item.category_id === queryParams.category_id);
  }
  if (queryParams.dtzt) {
    filtered = filtered.filter(item => item.dtzt === queryParams.dtzt);
  }
  return filtered;
};

const getList = () => {
  loading.value = true;
  setTimeout(() => {
    const filtered = buildFilteredData();
    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.dtmc = '';
  queryParams.category_id = null;
  queryParams.dtzt = null;
  queryParams.pageNum = 1;
  currentCategoryNodeKey.value = 0;
  if (categoryTreeRef.value) {
    categoryTreeRef.value.setCurrentKey(0);
  }
  getList();
};

const handleTreeNodeClick = (data) => {
  currentCategoryNodeKey.value = data.id;
  if (data.id === 0) {
    queryParams.category_id = null;
  } else {
    queryParams.category_id = data.id;
  }
  queryParams.pageNum = 1;
  getList();
};

const handlePageChange = ({ page, limit }) => {
  queryParams.pageNum = page;
  queryParams.pageSize = limit;
  getList();
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleRowClick = (row) => {
  if (selectedRows.value.length === 1 && selectedRows.value[0].id === row.id) {
    tableRef.value.clearSelection();
  } else {
    tableRef.value.clearSelection();
    tableRef.value.toggleRowSelection(row, true);
  }
};

const openFormDialog = (mode, row) => {
  formMode.value = mode;
  if (mode === 'add') {
    dialogTitle.value = '添加答卷大题记录';
    Object.assign(form, emptyForm, { id: null });
  } else if (mode === 'edit') {
    dialogTitle.value = '修改答卷大题记录';
    Object.assign(form, row);
  } else if (mode === 'view') {
    dialogTitle.value = '查看答卷大题记录';
    Object.assign(form, row);
  }
  dialogVisible.value = true;
  nextTick(() => {
    if (formRef.value) {
      formRef.value.clearValidate();
    }
  });
};

const handleAdd = () => {
  openFormDialog('add');
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  openFormDialog('edit', selectedRows.value[0]);
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  openFormDialog('view', selectedRows.value[0]);
};

const handleViewDetail = (row) => {
  openFormDialog('view', row);
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    submitLoading.value = true;
    setTimeout(() => {
      if (formMode.value === 'add') {
        const newId = Math.max(...mockData.map(d => d.id), 0) + 1;
        const newRow = { ...form, id: newId };
        mockData.push(newRow);
        ElMessage.success('添加成功');
      } else if (formMode.value === 'edit') {
        const idx = mockData.findIndex(d => d.id === form.id);
        if (idx >= 0) {
          mockData[idx] = { ...form };
        }
        ElMessage.success('修改成功');
      }
      submitLoading.value = false;
      dialogVisible.value = false;
      getList();
    }, 500);
  });
};

const handleDialogClose = () => {
  getList();
};

const handleExport = () => {
  const filtered = buildFilteredData();
  if (filtered.length === 0) {
    ElMessage.warning('当前没有可导出的数据');
    return;
  }
  const headers = ['答卷ID', '大题ID', '大题名称', '大题类型', '大题序号', '满分', '得分', '答题状态', '阅卷人', '阅卷状态', '阅卷时间', '阅卷评语', '阅卷备注'];
  const rows = filtered.map(row => [
    row.title, row.dtid, row.dtmc, getCategoryName(row.category_id), row.dtpx, row.mrfz, row.dtdf,
    getDtztName(row.dtzt), row.yjr ? `用户${row.yjr}` : '', getYjztName(row.yjzt), row.yjsj || '', row.yjpy, row.yjbz
  ]);
  const csvContent = '\uFEFF' + [headers.join(',')].concat(rows.map(r => r.join(','))).join('\n');
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = '答卷大题记录导出.csv';
  link.click();
  URL.revokeObjectURL(link.href);
  ElMessage.success('导出成功');
};

const handleAdvancedQuery = () => {
  // 将高级查询参数合并到基础查询参数
  if (advancedParams.title !== '') queryParams.title = advancedParams.title;
  if (advancedParams.dtmc !== '') queryParams.dtmc = advancedParams.dtmc;
  if (advancedParams.category_id) queryParams.category_id = advancedParams.category_id;
  if (advancedParams.dtzt) queryParams.dtzt = advancedParams.dtzt;
  if (advancedParams.dtpx) {
    // 大题序号过滤
    const filteredByDtpx = mockData.filter(item => item.dtpx === advancedParams.dtpx);
    queryParams._dtpxFilter = advancedParams.dtpx;
  }
  if (advancedParams.yjzt) {
    queryParams._yjztFilter = advancedParams.yjzt;
  }
  if (advancedParams.yjr) {
    queryParams._yjrFilter = advancedParams.yjr;
  }
  queryParams.pageNum = 1;
  advancedDrawerVisible.value = false;
  getList();
  // 清除高级过滤标记
  setTimeout(() => {
    delete queryParams._dtpxFilter;
    delete queryParams._yjztFilter;
    delete queryParams._yjrFilter;
  }, 100);
};

const handleAdvancedReset = () => {
  advancedParams.title = '';
  advancedParams.dtmc = '';
  advancedParams.category_id = null;
  advancedParams.dtpx = null;
  advancedParams.dtzt = null;
  advancedParams.yjzt = null;
  advancedParams.yjr = null;
  advancedParams.yjsjRange = null;
};

const handleAdvancedDrawerClose = () => {
  // 抽屉关闭不强制刷新，但确保UI同步
};

const handleDownloadTemplate = () => {
  const headers = ['答卷ID', '大题ID', '大题名称', '大题类型', '大题序号', '满分', '得分', '答题状态', '阅卷人', '阅卷状态', '阅卷时间', '阅卷评语', '阅卷备注'];
  const exampleRows = [
    ['DJ2026082001', 'DT001', '单选题部分', '单选题', 1, 20, 18, '已作答', '张老师', '已阅卷', '2026-08-20 10:30:00', '', ''],
    ['DJ2026082001', 'DT002', '多选题部分', '多选题', 2, 30, 26, '已作答', '李老师', '已阅卷', '2026-08-20 10:35:00', '', '']
  ];
  const csvContent = '\uFEFF' + [headers.join(',')].concat(exampleRows.map(r => r.join(','))).join('\n');
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = '答卷大题记录导入模板.csv';
  link.click();
  URL.revokeObjectURL(link.href);
  ElMessage.success('模板下载成功');
};

const handleFileChange = (file) => {
  importFile.value = file.raw;
};

const handleFileRemove = () => {
  importFile.value = null;
};

const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    importLoading.value = false;
    importDialogVisible.value = false;
    importFile.value = null;
    if (uploadRef.value) {
      uploadRef.value.clearFiles();
    }
    ElMessage.success('导入成功');
    getList();
  }, 800);
};

const handleImportDialogClose = () => {
  getList();
};

// ============ 初始化 ============
onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 0;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
}

.layout-wrapper {
  display: flex;
  gap: 16px;
  padding: 16px;
  align-items: flex-start;
}

/* 左侧树面板 */
.left-tree-panel {
  flex: 0 0 240px;
  min-width: 240px;
  position: sticky;
  top: 16px;
}

.tree-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  border: 1px solid #e4e7ed;
}

.tree-card :deep(.el-card__header) {
  padding: 14px 16px;
  background: linear-gradient(135deg, #f0f7ff 0%, #e8f4fd 100%);
  border-bottom: 1px solid #d9ecff;
  border-radius: 8px 8px 0 0;
}

.tree-header {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
  display: flex;
  align-items: center;
}

.tree-card :deep(.el-tree) {
  padding: 8px 4px;
  scrollbar-width: thin;
}

.tree-card :deep(.el-tree-node__content) {
  height: 36px;
  border-radius: 6px;
  margin: 2px 0;
  padding: 0 8px;
  transition: all 0.2s;
}

.tree-card :deep(.el-tree-node__content:hover) {
  background: #ecf5ff;
}

.tree-card :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: #409eff;
  color: #fff;
  border-radius: 6px;
}

.tree-card :deep(.el-tree-node.is-current > .el-tree-node__content .el-tree-node__expand-icon) {
  color: #fff;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 0;
  padding-bottom: 4px;
}

.query-form :deep(.el-form-item) {
  margin-right: 12px;
  margin-bottom: 4px;
}

.action-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px 0;
  border-top: 1px solid #ebeef5;
  border-bottom: 1px solid #ebeef5;
}

.action-bar .el-button {
  margin-left: 0;
}

/* 弹窗 */
.form-dialog :deep(.el-dialog__body) {
  padding: 16px 24px;
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.dialog-body {
  padding: 0 4px;
}

.import-content {
  padding: 8px 0;
}

.import-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

/* 滚动条 */
.dialog-body::-webkit-scrollbar,
.tree-card :deep(.el-tree)::-webkit-scrollbar {
  width: 6px;
}

.dialog-body::-webkit-scrollbar-thumb,
.tree-card :deep(.el-tree)::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

/* 响应式 */
@media (max-width: 992px) {
  .layout-wrapper {
    flex-direction: column;
  }
  .left-tree-panel {
    flex: 1 1 auto;
    width: 100%;
    position: static;
  }
}
</style>


















































































































































































































































































































































































































































































































