<template>
  <title>答卷试题记录管理 - 在线学习考试系统</title>
  <meta name="keywords" content="答卷试题记录,在线考试,阅卷管理,试题作答明细">
  <meta name="description" content="答卷试题记录管理页面，集中展示所有答卷下的试题作答明细数据，支持查询筛选、批量阅卷和导出等操作，是在线考试管理子系统中对考生答题情况进行管理和监督的核心页面。">

  <div class="page-container">
    <!-- 左侧节点树区域 -->
    <div class="left-panel">
      <!-- LC_DYNAMIC_START: tree_lc_dtgl -->
      <el-tree
        ref="treeRef"
        :data="treeData"
        node-key="id"
        :props="{ label: 'label', children: 'children' }"
        :default-expand-all="true"
        :highlight-current="true"
        :expand-on-click-node="false"
        @node-click="handleTreeNodeClick"
        class="dt-tree"
        data-lc-type="tree"
        data-lc-category-type="lc_dtgl_title"
        data-lc-desc="大题名称分类树"
      >
        <template #default="{ node, data }">
          <div class="tree-node-card" :class="{ 'is-selected': currentNodeId === data.id }">
            <i class="fa" :class="data.id === 0 ? 'fa-folder-open' : 'fa-file-text-o'"></i>
            <span class="tree-node-label">{{ node.label }}</span>
          </div>
        </template>
      </el-tree>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-panel">
      <!-- 查询条件区域 -->
      <!-- LC_DYNAMIC_START: query_lc_djstjl -->
      <div class="query-area" data-lc-type="query" data-lc-desc="答卷试题记录查询过滤">
        <el-form :inline="true" :model="queryParams" class="query-form">
          <el-form-item>
            <el-input
              v-model="queryParams.title"
              placeholder="请输入答卷编号"
              clearable
              @keyup.enter="handleQuery"
              style="width: 180px"
            />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="queryParams.stmc"
              placeholder="请输入试题内容"
              clearable
              @keyup.enter="handleQuery"
              style="width: 180px"
            />
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.category_id" placeholder="请选择试题类型" clearable style="width: 160px">
              <el-option label="单选题" value="单选题" />
              <el-option label="多选题" value="多选题" />
              <el-option label="判断题" value="判断题" />
              <el-option label="填空题" value="填空题" />
              <el-option label="简答题" value="简答题" />
              <el-option label="综合题" value="综合题" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.yjzt" placeholder="请选择阅卷状态" clearable style="width: 160px">
              <el-option label="待阅" value="待阅" />
              <el-option label="阅卷中" value="阅卷中" />
              <el-option label="已阅" value="已阅" />
              <el-option label="复核中" value="复核中" />
              <el-option label="已复核" value="已复核" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="action-area">
        <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
        <el-button icon="Refresh" @click="handleReset">重置</el-button>
        <el-button type="info" icon="Operation" @click="drawerVisible = true">高级查询</el-button>
        <el-button
          type="warning"
          icon="EditPen"
          :disabled="selectedRows.length === 0 || !selectedRows.some(r => r.yjzt === '待阅')"
          @click="handleBatchMarking"
        >
          批量阅卷
        </el-button>
        <el-button type="success" icon="Download" @click="handleExport">导出</el-button>
      </div>

      <!-- 数据列表区域 -->
      <!-- LC_DYNAMIC_START: table_lc_djstjl -->
      <div class="table-card" data-lc-type="table" data-lc-table="lc_djstjl" data-lc-desc="答卷试题记录列表">
        <div class="table-header">
          <i class="fa fa-list-alt"></i>
          <span>答卷试题记录列表</span>
        </div>
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          border
          stripe
          style="width: 100%"
          @selection-change="handleSelectionChange"
          @row-click="handleRowClick"
        >
          <el-table-column type="selection" width="50" align="center" fixed="left" />
          <el-table-column type="index" label="序号" width="60" align="center" fixed="left" />
          <el-table-column prop="title" label="答卷编号" width="120" align="center">
            <template #default="{ row }">
              <el-link type="primary" @click.stop="handleViewAnswerRecord(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="dtmc" label="大题名称" width="120" align="center" show-overflow-tooltip />
          <el-table-column prop="category_id" label="试题类型" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="getStlxTagType(row.category_id)" size="small">{{ row.category_id }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="stmc" label="试题内容" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              <el-link type="info" @click.stop="handleViewDetail(row)">{{ truncateText(row.stmc, 20) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="mrfz" label="满分" width="60" align="center" />
          <el-table-column prop="dtdf" label="得分" width="60" align="center">
            <template #default="{ row }">
              <span :style="{ color: row.dtdf > 0 ? '#67c23a' : '#f56c6c', fontWeight: 'bold' }">{{ row.dtdf }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="sfzq" label="是否正确" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.sfzq ? 'success' : 'danger'" size="small">{{ row.sfzq ? '正确' : '错误' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="yjzt" label="阅卷状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="getYjztTagType(row.yjzt)" size="small">{{ row.yjzt }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- 分页控件 -->
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="pageNum"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>

  <!-- 高级查询抽屉 -->
  <el-drawer v-model="drawerVisible" title="高级查询" size="400px" direction="rtl" @close="handleDrawerClose">
    <el-form :model="advancedParams" label-width="100px" class="advanced-form">
      <el-form-item label="考生姓名">
        <el-input v-model="advancedParams.ksmc" placeholder="请输入考生姓名" clearable />
      </el-form-item>
      <el-form-item label="考场名称">
        <el-input v-model="advancedParams.kcmc" placeholder="请输入考场名称" clearable />
      </el-form-item>
      <el-form-item label="开始时间范围">
        <el-date-picker
          v-model="advancedParams.kssjRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          style="width: 100%"
          value-format="YYYY-MM-DD HH:mm:ss"
        />
      </el-form-item>
      <el-form-item label="结束时间范围">
        <el-date-picker
          v-model="advancedParams.jssjRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          style="width: 100%"
          value-format="YYYY-MM-DD HH:mm:ss"
        />
      </el-form-item>
      <el-form-item label="是否正确">
        <el-select v-model="advancedParams.sfzq" placeholder="请选择" clearable style="width: 100%">
          <el-option label="正确" :value="true" />
          <el-option label="错误" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item label="分数段">
        <div style="display: flex; gap: 8px; width: 100%">
          <el-input-number v-model="advancedParams.dtdfMin" :min="0" :max="100" placeholder="最小分" style="flex: 1" />
          <span style="line-height: 32px">至</span>
          <el-input-number v-model="advancedParams.dtdfMax" :min="0" :max="100" placeholder="最大分" style="flex: 1" />
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleAdvancedReset">重置</el-button>
      <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
    </template>
  </el-drawer>

  <!-- 批量阅卷弹窗 -->
  <el-dialog
    v-model="batchDialogVisible"
    title="批量阅卷"
    width="70%"
    top="5vh"
    destroy-on-close
    @close="handleDialogClose"
  >
    <div v-if="batchMarkingList.length > 0">
      <el-table :data="batchMarkingList" border stripe style="width: 100%">
        <el-table-column type="index" label="序号" width="50" align="center" />
        <el-table-column prop="stmc" label="试题内容" min-width="200" show-overflow-tooltip />
        <el-table-column prop="yhd" label="考生答案" width="150" show-overflow-tooltip />
        <el-table-column prop="xxda" label="参考答案" width="150" show-overflow-tooltip />
        <el-table-column prop="mrfz" label="满分" width="60" align="center" />
        <el-table-column label="得分" width="100" align="center">
          <template #default="{ row }">
            <el-input-number v-model="row.dtdf" :min="0" :max="row.mrfz" size="small" style="width: 80px" />
          </template>
        </el-table-column>
        <el-table-column label="阅卷状态" width="110" align="center">
          <template #default="{ row }">
            <el-select v-model="row.yjzt" size="small" style="width: 100px">
              <el-option label="已阅" value="已阅" />
              <el-option label="阅卷中" value="阅卷中" />
              <el-option label="复核中" value="复核中" />
              <el-option label="已复核" value="已复核" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="阅卷评语" width="180">
          <template #default="{ row }">
            <el-input v-model="row.yjpy" placeholder="请输入评语" size="small" />
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-empty v-else description="暂无待阅试题" />
    <template #footer>
      <el-button @click="batchDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="batchSubmitting" @click="handleBatchSubmit">确认提交</el-button>
    </template>
  </el-dialog>

  <!-- 答卷试题记录详情弹窗（阅卷操作） -->
  <el-dialog
    v-model="detailDialogVisible"
    title="答卷试题记录详情"
    width="90%"
    top="5vh"
    destroy-on-close
    @close="handleDialogClose"
    class="detail-dialog"
  >
    <div v-if="currentDetail" class="detail-container">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="答卷编号">{{ currentDetail.title }}</el-descriptions-item>
        <el-descriptions-item label="大题名称">{{ currentDetail.dtmc }}</el-descriptions-item>
        <el-descriptions-item label="试题类型">{{ currentDetail.category_id }}</el-descriptions-item>
        <el-descriptions-item label="试题序号">{{ currentDetail.stpx }}</el-descriptions-item>
        <el-descriptions-item label="满分">{{ currentDetail.mrfz }}</el-descriptions-item>
        <el-descriptions-item label="答题用时">{{ currentDetail.yhsj }}秒</el-descriptions-item>
        <el-descriptions-item label="考生姓名">{{ currentDetail.ksmc }}</el-descriptions-item>
        <el-descriptions-item label="是否正确">
          <el-tag :type="currentDetail.sfzq ? 'success' : 'danger'" size="small">
            {{ currentDetail.sfzq ? '正确' : '错误' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="阅卷人">{{ currentDetail.yjr || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div class="detail-section">
        <div class="detail-label">试题内容</div>
        <div class="detail-content">{{ currentDetail.stmc }}</div>
      </div>
      <div class="detail-section">
        <div class="detail-label">考生答案</div>
        <div class="detail-content">{{ currentDetail.yhd || currentDetail.stnr || '未作答' }}</div>
      </div>
      <div class="detail-section">
        <div class="detail-label">参考答案</div>
        <div class="detail-content">{{ currentDetail.xxda || '无' }}</div>
      </div>

      <el-divider content-position="left">阅卷操作</el-divider>
      <!-- LC_DYNAMIC_START: form_lc_djstjl -->
      <el-form
        ref="markingFormRef"
        :model="markingForm"
        :rules="markingRules"
        label-width="100px"
        data-lc-type="form"
        data-lc-table="lc_djstjl"
        data-lc-desc="答卷试题记录阅卷表单"
        style="max-width: 600px"
      >
        <el-form-item label="得分" prop="dtdf">
          <el-input-number v-model="markingForm.dtdf" :min="0" :max="markingForm.mrfz" style="width: 200px" />
        </el-form-item>
        <el-form-item label="阅卷状态" prop="yjzt">
          <el-select v-model="markingForm.yjzt" placeholder="请选择阅卷状态" style="width: 200px">
            <el-option label="待阅" value="待阅" />
            <el-option label="阅卷中" value="阅卷中" />
            <el-option label="已阅" value="已阅" />
            <el-option label="复核中" value="复核中" />
            <el-option label="已复核" value="已复核" />
          </el-select>
        </el-form-item>
        <el-form-item label="阅卷评语" prop="yjpy">
          <el-input v-model="markingForm.yjpy" type="textarea" :rows="3" placeholder="请输入阅卷评语" />
        </el-form-item>
        <el-form-item label="阅卷备注" prop="yjbz">
          <el-input v-model="markingForm.yjbz" type="textarea" :rows="2" placeholder="请输入阅卷备注" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </div>
    <template #footer>
      <el-button @click="detailDialogVisible = false">关闭</el-button>
      <el-button type="primary" :loading="detailSubmitting" @click="handleMarkingSubmit">保存阅卷</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Refresh, Operation, EditPen, Download } from '@element-plus/icons-vue';

const route = useRoute();
const router = useRouter();
const tableName = ref('lc_djstjl');

// ==================== 数据状态 ====================
const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const selectedRows = ref([]);
const treeRef = ref(null);
const currentNodeId = ref(0);

// 查询参数
const queryParams = reactive({
  title: '',
  stmc: '',
  category_id: '',
  yjzt: ''
});

// 高级查询参数
const advancedParams = reactive({
  ksmc: '',
  kcmc: '',
  kssjRange: null,
  jssjRange: null,
  sfzq: null,
  dtdfMin: null,
  dtdfMax: null
});

// 抽屉
const drawerVisible = ref(false);

// 批量阅卷
const batchDialogVisible = ref(false);
const batchMarkingList = ref([]);
const batchSubmitting = ref(false);

// 详情弹窗
const detailDialogVisible = ref(false);
const currentDetail = ref(null);
const detailSubmitting = ref(false);
const markingFormRef = ref(null);
const markingForm = reactive({
  id: null,
  title: '',
  dtid: '',
  stid: '',
  stpx: null,
  category_id: '',
  mrfz: 0,
  dtdf: 0,
  sfzq: true,
  yjzt: '待阅',
  yjr: '',
  yjsj: '',
  yjpy: '',
  yjbz: '',
  yhd: '',
  xxda: '',
  yhsj: 0,
  summary: '',
  stnr: '',
  dtmc: '',
  stmc: '',
  ksmc: ''
});

const markingRules = {
  dtdf: [{ required: true, message: '请输入得分', trigger: 'blur' }],
  yjzt: [{ required: true, message: '请选择阅卷状态', trigger: 'change' }]
};

// 树形数据（关联大题管理表 lc_dtgl）
const treeData = ref([
  {
    id: 0,
    label: '全部大题',
    children: [
      { id: 1, label: '第一大题：基础知识', dtid: 'DT001' },
      { id: 2, label: '第二大题：综合应用', dtid: 'DT002' },
      { id: 3, label: '第三大题：案例分析', dtid: 'DT003' },
      { id: 4, label: '第四大题：论述题', dtid: 'DT004' },
      { id: 5, label: '第五大题：实操题', dtid: 'DT005' }
    ]
  }
]);

// ==================== Mock 数据 ====================
const allMockData = ref([
  {
    id: 1, title: 'DJ20260801001', dtid: 'DT001', stid: 'ST001', stpx: 1,
    category_id: '单选题', mrfz: 5, dtdf: 5, sfzq: true, yjzt: '已阅',
    dtmc: '第一大题：基础知识', stmc: '下列哪个是Vue 3的组合式API函数？', ksmc: '张三',
    yjr: '李老师', yjsj: '2026-08-20 14:30', yjpy: '回答正确', yjbz: '',
    yhd: 'A', xxda: 'A', yhsj: 30, summary: '', stnr: 'A. ref()'
  },
  {
    id: 2, title: 'DJ20260801001', dtid: 'DT001', stid: 'ST002', stpx: 2,
    category_id: '多选题', mrfz: 6, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第一大题：基础知识', stmc: '以下哪些属于Vue 3的响应式API？', ksmc: '张三',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: 'A,B', xxda: 'A,B,C', yhsj: 45, summary: '', stnr: 'A. ref B. reactive C. computed'
  },
  {
    id: 3, title: 'DJ20260801001', dtid: 'DT001', stid: 'ST003', stpx: 3,
    category_id: '判断题', mrfz: 3, dtdf: 3, sfzq: true, yjzt: '已阅',
    dtmc: '第一大题：基础知识', stmc: 'Vue 3使用Proxy实现响应式。', ksmc: '张三',
    yjr: '李老师', yjsj: '2026-08-20 14:32', yjpy: '正确', yjbz: '',
    yhd: '√', xxda: '√', yhsj: 15, summary: '', stnr: '正确'
  },
  {
    id: 4, title: 'DJ20260801002', dtid: 'DT002', stid: 'ST010', stpx: 1,
    category_id: '填空题', mrfz: 4, dtdf: 4, sfzq: true, yjzt: '已阅',
    dtmc: '第二大题：综合应用', stmc: 'Vue 3中创建响应式对象使用___函数。', ksmc: '李四',
    yjr: '王老师', yjsj: '2026-08-21 09:15', yjpy: '回答完整', yjbz: '',
    yhd: 'reactive', xxda: 'reactive', yhsj: 25, summary: '', stnr: 'reactive'
  },
  {
    id: 5, title: 'DJ20260801002', dtid: 'DT002', stid: 'ST011', stpx: 2,
    category_id: '简答题', mrfz: 10, dtdf: 8, sfzq: true, yjzt: '已阅',
    dtmc: '第二大题：综合应用', stmc: '简述Vue 3中computed和watch的区别。', ksmc: '李四',
    yjr: '王老师', yjsj: '2026-08-21 09:20', yjpy: '论述基本正确，可适当展开', yjbz: '建议补充使用场景',
    yhd: 'computed是有缓存的，watch是监听变化执行副作用。', xxda: 'computed基于依赖缓存，watch用于执行副作用操作。', yhsj: 180, summary: '', stnr: 'computed是有缓存的，watch是监听变化执行副作用。'
  },
  {
    id: 6, title: 'DJ20260801003', dtid: 'DT003', stid: 'ST020', stpx: 1,
    category_id: '综合题', mrfz: 15, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第三大题：案例分析', stmc: '请设计一个使用Vue 3 + Element Plus的中后台管理系统架构，并说明关键设计点。', ksmc: '王五',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: '采用Vue 3组合式API，使用Pinia状态管理，Vue Router路由，Element Plus UI库...', xxda: '应包含项目结构、状态管理方案、路由设计、权限控制等。', yhsj: 600, summary: '', stnr: '采用Vue 3组合式API，使用Pinia状态管理，Vue Router路由，Element Plus UI库...'
  },
  {
    id: 7, title: 'DJ20260802001', dtid: 'DT001', stid: 'ST001', stpx: 1,
    category_id: '单选题', mrfz: 5, dtdf: 5, sfzq: true, yjzt: '已复核',
    dtmc: '第一大题：基础知识', stmc: '下列哪个是Vue 3的组合式API函数？', ksmc: '赵六',
    yjr: '陈老师', yjsj: '2026-08-22 10:00', yjpy: '回答正确，已复核', yjbz: '',
    yhd: 'A', xxda: 'A', yhsj: 28, summary: '', stnr: 'A. ref()'
  },
  {
    id: 8, title: 'DJ20260802001', dtid: 'DT001', stid: 'ST004', stpx: 4,
    category_id: '单选题', mrfz: 5, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第一大题：基础知识', stmc: 'Vue 3中用于创建全局状态管理的推荐方案是？', ksmc: '赵六',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: 'B', xxda: 'C', yhsj: 40, summary: '', stnr: 'B. Vuex'
  },
  {
    id: 9, title: 'DJ20260802002', dtid: 'DT004', stid: 'ST030', stpx: 1,
    category_id: '简答题', mrfz: 12, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第四大题：论述题', stmc: '论述组件通信的几种方式及其适用场景。', ksmc: '钱七',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: '父子组件通过props和emit通信，兄弟组件通过事件总线...', xxda: '包括props/emit、provide/inject、Pinia、事件总线等。', yhsj: 240, summary: '', stnr: '父子组件通过props和emit通信，兄弟组件通过事件总线...'
  },
  {
    id: 10, title: 'DJ20260803001', dtid: 'DT002', stid: 'ST012', stpx: 3,
    category_id: '多选题', mrfz: 6, dtdf: 6, sfzq: true, yjzt: '已阅',
    dtmc: '第二大题：综合应用', stmc: 'Vue Router支持哪些导航守卫？', ksmc: '孙八',
    yjr: '李老师', yjsj: '2026-08-23 15:45', yjpy: '全部答对', yjbz: '',
    yhd: 'A,B,C', xxda: 'A,B,C', yhsj: 50, summary: '', stnr: 'A. 全局守卫 B. 路由独享守卫 C. 组件内守卫'
  },
  {
    id: 11, title: 'DJ20260803002', dtid: 'DT005', stid: 'ST040', stpx: 1,
    category_id: '综合题', mrfz: 20, dtdf: 16, sfzq: true, yjzt: '阅卷中',
    dtmc: '第五大题：实操题', stmc: '请编写一个Vue 3自定义指令，实现点击元素外部触发回调。', ksmc: '周九',
    yjr: '李老师', yjsj: '', yjpy: '基本实现，建议补充卸载时清理', yjbz: '待复核',
    yhd: 'const clickOutside = { mounted(el, binding) { ... } }', xxda: '需包含mounted和unmounted生命周期。', yhsj: 300, summary: '', stnr: 'const clickOutside = { mounted(el, binding) { ... } }'
  },
  {
    id: 12, title: 'DJ20260804001', dtid: 'DT001', stid: 'ST005', stpx: 5,
    category_id: '判断题', mrfz: 3, dtdf: 3, sfzq: true, yjzt: '已复核',
    dtmc: '第一大题：基础知识', stmc: 'Vue 3中setup函数是必需的。', ksmc: '吴十',
    yjr: '陈老师', yjsj: '2026-08-24 11:20', yjpy: '回答正确', yjbz: '',
    yhd: '×', xxda: '×', yhsj: 12, summary: '', stnr: '错误'
  },
  {
    id: 13, title: 'DJ20260804001', dtid: 'DT003', stid: 'ST021', stpx: 2,
    category_id: '综合题', mrfz: 15, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第三大题：案例分析', stmc: '分析虚拟DOM的工作原理及优缺点。', ksmc: '吴十',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: '虚拟DOM是用JS对象模拟DOM结构，通过diff算法减少操作...', xxda: '虚拟DOM减少真实DOM操作，但有一定内存开销。', yhsj: 420, summary: '', stnr: '虚拟DOM是用JS对象模拟DOM结构，通过diff算法减少操作...'
  },
  {
    id: 14, title: 'DJ20260805001', dtid: 'DT002', stid: 'ST013', stpx: 4,
    category_id: '填空题', mrfz: 4, dtdf: 4, sfzq: true, yjzt: '已阅',
    dtmc: '第二大题：综合应用', stmc: 'Vue 3中使用___函数创建只读响应式对象。', ksmc: '郑十一',
    yjr: '王老师', yjsj: '2026-08-25 08:50', yjpy: '正确', yjbz: '',
    yhd: 'readonly', xxda: 'readonly', yhsj: 20, summary: '', stnr: 'readonly'
  },
  {
    id: 15, title: 'DJ20260805002', dtid: 'DT004', stid: 'ST031', stpx: 2,
    category_id: '简答题', mrfz: 12, dtdf: 0, sfzq: false, yjzt: '待阅',
    dtmc: '第四大题：论述题', stmc: '说明Vue 3中Teleport组件的作用及使用场景。', ksmc: '冯十二',
    yjr: '', yjsj: '', yjpy: '', yjbz: '',
    yhd: 'Teleport可以将组件渲染到指定的DOM位置...', xxda: 'Teleport用于将组件内容渲染到指定DOM节点。', yhsj: 200, summary: '', stnr: 'Teleport可以将组件渲染到指定的DOM位置...'
  }
]);

// ==================== 方法 ====================
// 获取列表数据（使用mock数据模拟）
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    let filtered = [...allMockData.value];
    // 基础查询过滤
    if (queryParams.title) {
      filtered = filtered.filter(item => item.title.includes(queryParams.title));
    }
    if (queryParams.stmc) {
      filtered = filtered.filter(item => item.stmc.includes(queryParams.stmc));
    }
    if (queryParams.category_id) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.yjzt) {
      filtered = filtered.filter(item => item.yjzt === queryParams.yjzt);
    }
    // 树节点过滤（按大题）
    if (currentNodeId.value !== 0) {
      const node = treeData.value[0].children.find(n => n.id === currentNodeId.value);
      if (node) {
        filtered = filtered.filter(item => item.dtmc === node.label);
      }
    }
    // 高级查询过滤
    if (advancedParams.ksmc) {
      filtered = filtered.filter(item => item.ksmc && item.ksmc.includes(advancedParams.ksmc));
    }
    if (advancedParams.kcmc) {
      filtered = filtered.filter(item => item.title && item.title.includes(advancedParams.kcmc));
    }
    if (advancedParams.sfzq !== null && advancedParams.sfzq !== undefined && advancedParams.sfzq !== '') {
      filtered = filtered.filter(item => item.sfzq === advancedParams.sfzq);
    }
    if (advancedParams.dtdfMin !== null && advancedParams.dtdfMin !== undefined) {
      filtered = filtered.filter(item => item.dtdf >= advancedParams.dtdfMin);
    }
    if (advancedParams.dtdfMax !== null && advancedParams.dtdfMax !== undefined) {
      filtered = filtered.filter(item => item.dtdf <= advancedParams.dtdfMax);
    }

    // 按id倒序排列（模拟创建时间倒序）
    filtered.sort((a, b) => b.id - a.id);

    total.value = filtered.length;
    const start = (pageNum.value - 1) * pageSize.value;
    dataList.value = filtered.slice(start, start + pageSize.value);
    loading.value = false;
  }, 300);
};

// 查询
const handleQuery = () => {
  pageNum.value = 1;
  getList();
};

// 重置
const handleReset = () => {
  queryParams.title = '';
  queryParams.stmc = '';
  queryParams.category_id = '';
  queryParams.yjzt = '';
  pageNum.value = 1;
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  pageNum.value = 1;
  drawerVisible.value = false;
  getList();
};

// 高级查询重置
const handleAdvancedReset = () => {
  advancedParams.ksmc = '';
  advancedParams.kcmc = '';
  advancedParams.kssjRange = null;
  advancedParams.jssjRange = null;
  advancedParams.sfzq = null;
  advancedParams.dtdfMin = null;
  advancedParams.dtdfMax = null;
};

// 抽屉关闭
const handleDrawerClose = () => {
  // 关闭时不自动查询，保持当前列表
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  pageNum.value = 1;
  getList();
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 行点击
const handleRowClick = (row) => {
  // 行点击默认不做特殊操作，避免与链接点击冲突
};

// 分页
const handleSizeChange = (size) => {
  pageSize.value = size;
  pageNum.value = 1;
  getList();
};

const handlePageChange = (page) => {
  pageNum.value = page;
  getList();
};

// 查看答卷记录详情
const handleViewAnswerRecord = (row) => {
  // 跳转到答卷记录详情页
  router.push({
    path: route.path,
    query: { mode: 'view', id: row.id, noLayout: 1 }
  }).catch(() => {});
  ElMessage.info(`跳转到答卷记录详情页：${row.title}`);
};

// 查看详情（试题内容列点击）
const handleViewDetail = (row) => {
  currentDetail.value = { ...row };
  // 填充阅卷表单
  markingForm.id = row.id;
  markingForm.title = row.title;
  markingForm.dtid = row.dtid;
  markingForm.stid = row.stid;
  markingForm.stpx = row.stpx;
  markingForm.category_id = row.category_id;
  markingForm.mrfz = row.mrfz;
  markingForm.dtdf = row.dtdf;
  markingForm.sfzq = row.sfzq;
  markingForm.yjzt = row.yjzt;
  markingForm.yjr = row.yjr;
  markingForm.yjsj = row.yjsj;
  markingForm.yjpy = row.yjpy;
  markingForm.yjbz = row.yjbz;
  markingForm.yhd = row.yhd;
  markingForm.xxda = row.xxda;
  markingForm.yhsj = row.yhsj;
  markingForm.summary = row.summary;
  markingForm.stnr = row.stnr;
  markingForm.dtmc = row.dtmc;
  markingForm.stmc = row.stmc;
  markingForm.ksmc = row.ksmc;
  detailDialogVisible.value = true;
};

// 批量阅卷
const handleBatchMarking = () => {
  batchMarkingList.value = selectedRows.value.filter(r => r.yjzt === '待阅').map(r => ({ ...r }));
  batchDialogVisible.value = true;
};

// 批量阅卷提交
const handleBatchSubmit = async () => {
  if (batchMarkingList.value.length === 0) {
    ElMessage.warning('暂无可提交的阅卷数据');
    return;
  }
  batchSubmitting.value = true;
  setTimeout(() => {
    // 更新mock数据
    batchMarkingList.value.forEach(item => {
      const idx = allMockData.value.findIndex(d => d.id === item.id);
      if (idx > -1) {
        allMockData.value[idx].dtdf = item.dtdf;
        allMockData.value[idx].yjzt = item.yjzt || '已阅';
        allMockData.value[idx].yjpy = item.yjpy || '';
        allMockData.value[idx].sfzq = item.dtdf > 0;
        allMockData.value[idx].yjsj = new Date().toISOString().replace('T', ' ').substring(0, 19);
      }
    });
    batchSubmitting.value = false;
    batchDialogVisible.value = false;
    ElMessage.success('批量阅卷提交成功');
    getList();
  }, 500);
};

// 阅卷保存
const handleMarkingSubmit = async () => {
  if (!markingFormRef.value) return;
  try {
    await markingFormRef.value.validate();
    detailSubmitting.value = true;
    setTimeout(() => {
      const idx = allMockData.value.findIndex(d => d.id === markingForm.id);
      if (idx > -1) {
        allMockData.value[idx].dtdf = markingForm.dtdf;
        allMockData.value[idx].yjzt = markingForm.yjzt;
        allMockData.value[idx].yjpy = markingForm.yjpy;
        allMockData.value[idx].yjbz = markingForm.yjbz;
        allMockData.value[idx].sfzq = markingForm.dtdf > 0;
        allMockData.value[idx].yjsj = new Date().toISOString().replace('T', ' ').substring(0, 19);
        if (currentDetail.value) {
          currentDetail.value.dtdf = markingForm.dtdf;
          currentDetail.value.yjzt = markingForm.yjzt;
          currentDetail.value.yjpy = markingForm.yjpy;
          currentDetail.value.yjbz = markingForm.yjbz;
          currentDetail.value.sfzq = markingForm.dtdf > 0;
        }
      }
      detailSubmitting.value = false;
      detailDialogVisible.value = false;
      ElMessage.success('阅卷保存成功');
      getList();
    }, 500);
  } catch {
    // 校验失败
  }
};

// 导出
const handleExport = () => {
  // 构建查询参数
  const params = new URLSearchParams();
  params.append('tableName', tableName.value);
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.stmc) params.append('stmc', queryParams.stmc);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.yjzt) params.append('yjzt', queryParams.yjzt);
  const url = `/lowCode/data/${tableName.value}/export?${params.toString()}`;
  window.open(url, '_blank');
  ElMessage.success('导出请求已发送');
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
};

// 工具方法：截取文本
const truncateText = (text, length) => {
  if (!text) return '';
  return text.length > length ? text.substring(0, length) + '...' : text;
};

// 获取试题类型标签颜色
const getStlxTagType = (type) => {
  const map = {
    '单选题': 'primary',
    '多选题': 'success',
    '判断题': 'warning',
    '填空题': 'info',
    '简答题': 'danger',
    '综合题': ''
  };
  return map[type] || 'info';
};

// 获取阅卷状态标签颜色
const getYjztTagType = (status) => {
  const map = {
    '待阅': 'danger',
    '阅卷中': 'warning',
    '已阅': 'success',
    '复核中': 'warning',
    '已复核': 'info'
  };
  return map[status] || 'info';
};

// 初始化
onMounted(() => {
  getList();
});
</script>

<style scoped>
.page-container {
  display: flex;
  gap: 16px;
  min-height: calc(100vh - 80px);
  padding: 16px;
  background-color: #f0f2f5;
}

/* 左侧面板 */
.left-panel {
  width: 240px;
  min-width: 240px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 12px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.dt-tree {
  --el-tree-node-content-height: auto;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  margin-bottom: 4px;
  cursor: pointer;
  transition: all 0.2s;
  width: 100%;
  box-sizing: border-box;
  font-size: 13px;
  color: #333;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.tree-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-card.is-selected {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.3);
}

.tree-node-card .fa {
  font-size: 14px;
}

.tree-node-label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 查询区域 */
.query-area {
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.query-form {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 0;
  margin-right: 16px;
}

/* 操作按钮区域 */
.action-area {
  display: flex;
  gap: 8px;
  background: #fff;
  border-radius: 8px;
  padding: 12px 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

/* 表格卡片 */
.table-card {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 16px 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.table-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 12px;
  margin-bottom: 12px;
  border-bottom: 2px solid #f0f2f5;
  background: linear-gradient(90deg, #f8fafc 0%, #ffffff 100%);
}

.table-header .fa {
  color: #409eff;
  font-size: 16px;
}

/* 分页 */
.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
  margin-top: 12px;
  border-top: 1px solid #f0f2f5;
}

/* 高级查询抽屉 */
.advanced-form {
  padding: 8px 0;
}

/* 详情弹窗 */
.detail-dialog :deep(.el-dialog__body) {
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.detail-container {
  padding: 4px;
}

.detail-section {
  margin-top: 16px;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 6px;
  border-left: 3px solid #409eff;
}

.detail-label {
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  font-size: 14px;
}

.detail-content {
  color: #555;
  line-height: 1.6;
  font-size: 14px;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 响应式 */
@media (max-width: 1200px) {
  .left-panel {
    width: 200px;
    min-width: 200px;
  }
}

@media (max-width: 768px) {
  .page-container {
    flex-direction: column;
  }
  .left-panel {
    width: 100%;
    min-width: unset;
    max-height: 200px;
  }
  .right-panel {
    min-width: unset;
  }
  .query-form {
    flex-direction: column;
  }
  .query-form :deep(.el-form-item) {
    margin-right: 0;
    margin-bottom: 8px;
  }
}
</style>


















































































































































































































































































































































































































































































































