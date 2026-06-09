<template>
  <title>工作计划详情页 - 企业综合管理系统</title>
  <meta name="keywords" content="工作计划,计划事项,审批记录,企业综合管理系统">
  <meta name="description" content="工作计划详情页集中展示和维护工作计划的基本信息、关联计划事项及审批流转记录，支持数据编辑、关联数据管理与审批流程追溯。">

  <div class="workplan-detail-container">
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 基本信息页签 -->
      <el-tab-pane label="基本信息" name="basic">
        <!-- LC_DYNAMIC_START: form_lc_gzjh -->
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
                 data-lc-type="form" data-lc-table="lc_gzjh" data-lc-desc="工作计划基本信息表单">
          
          <!-- 分组1：计划概览 -->
          <div class="form-section">
            <div class="section-header">
              <i class="fa fa-info-circle"></i> 计划概览
            </div>
            <el-row :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_title -->
                <el-form-item label="计划名称" prop="title" data-lc-type="relate" data-lc-table="lc_gzjh" data-lc-desc="计划名称">
                  <el-input v-model="form.title" placeholder="请输入计划名称" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
                <!-- LC_DYNAMIC_START: tree_lc_gzjh_category -->
                <el-form-item label="优先级" prop="category_id" data-lc-type="tree" data-lc-category-type="lc_gzjh_category_id" data-lc-desc="优先级">
                  <el-select v-model="form.category_id" placeholder="请选择优先级" style="width: 100%">
                    <el-option label="高" value="high" />
                    <el-option label="中" value="medium" />
                    <el-option label="低" value="low" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
                <!-- LC_DYNAMIC_START: relate_zzbm -->
                <el-form-item label="主责部门" prop="zzbm" data-lc-type="relate" data-lc-table="sys_dept" data-lc-desc="主责部门">
                  <el-select v-model="form.zzbm" placeholder="请选择部门" style="width: 100%">
                    <el-option label="安全部" value="dept_01" />
                    <el-option label="技术部" value="dept_02" />
                    <el-option label="行政部" value="dept_03" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
                <!-- LC_DYNAMIC_START: relate_zrr -->
                <el-form-item label="主责人" prop="zrr" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="主责人">
                  <el-select v-model="form.zrr" placeholder="请选择主责人" style="width: 100%">
                    <el-option label="张三" value="user_01" />
                    <el-option label="李四" value="user_02" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
                <!-- LC_DYNAMIC_START: relate_shzt -->
                <el-form-item label="审核状态" prop="shzt" data-lc-type="relate" data-lc-table="lc_gzjh" data-lc-desc="审核状态">
                  <el-input :model-value="form.shzt === 'draft' ? '草稿' : '待审核'" disabled />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_attachment -->
                <el-form-item label="执行附件" prop="attachment" data-lc-type="relate" data-lc-table="lc_gzjh" data-lc-desc="执行附件">
                  <FileUpload v-model="form.attachment" :limit="5" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 分组2：时间与进度 -->
          <div class="form-section">
            <div class="section-header">
              <i class="fa fa-calendar"></i> 时间与进度
            </div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="开始日期" prop="kssj">
                  <el-date-picker v-model="form.kssj" type="date" placeholder="选择开始日期" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="结束日期" prop="jssj">
                  <el-date-picker v-model="form.jssj" type="date" placeholder="选择结束日期" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="完成进度" prop="wcjd">
                  <el-slider v-model="form.wcjd" :min="0" :max="100" :format-tooltip="(val) => val + '%'" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_sjgzjh -->
                <el-form-item label="上级计划" prop="sjgzjh" data-lc-type="relate" data-lc-table="lc_gzjh" data-lc-desc="上级计划">
                  <el-input v-model="form.sjgzjh" placeholder="请选择上级计划" readonly>
                    <template #append>
                      <el-button @click="openPlanSelector">选择</el-button>
                    </template>
                  </el-input>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 分组3：工作内容与目标 -->
          <div class="form-section">
            <div class="section-header">
              <i class="fa fa-tasks"></i> 工作内容与目标
            </div>
            <el-form-item label="工作内容" prop="gzjh_nr">
              <Editor v-model="form.gzjh_nr" :min-height="192" />
            </el-form-item>
            <el-form-item label="目标" prop="gzjh_mb">
              <Editor v-model="form.gzjh_mb" :min-height="192" />
            </el-form-item>
            <el-form-item label="备注" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="填写补充说明信息" />
            </el-form-item>
          </div>

          <!-- 分组4：系统信息 -->
          <div class="form-section">
            <div class="section-header">
              <i class="fa fa-database"></i> 系统信息
            </div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="创建者">
                  <el-input value="admin" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="创建者部门">
                  <el-input value="安全部" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="创建者单位">
                  <el-input value="集团总部" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="创建时间">
                  <el-input value="2024-01-15 09:30:00" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="修改时间">
                  <el-input value="2024-01-20 14:22:10" disabled />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <!-- 底部操作按钮 -->
          <div class="form-actions">
            <el-button type="primary" @click="handleSubmit">提交</el-button>
            <el-button type="success" @click="handleSaveDraft">保存草稿</el-button>
            <el-button @click="handleBack">返回列表</el-button>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 计划事项页签 -->
      <el-tab-pane label="计划事项" name="items">
        <div class="tab-content">
          <!-- LC_DYNAMIC_START: table_lc_jhsx -->
          <div data-lc-type="table" data-lc-table="lc_jhsx" data-lc-desc="计划事项列表">
            <div class="table-toolbar">
              <el-button type="primary" icon="el-icon-plus" @click="handleAddItem">添加计划事项</el-button>
              <el-button type="danger" icon="el-icon-delete" :disabled="!selectedItems.length" @click="handleDeleteItem">删除</el-button>
            </div>
            <el-table :data="itemList" border stripe style="width: 100%" @selection-change="handleItemSelect">
              <el-table-column type="selection" width="55" />
              <el-table-column prop="title" label="事项名称" />
              <el-table-column prop="fzbmmc" label="负责部门" />
              <el-table-column prop="fzr" label="负责人" />
              <el-table-column prop="wcjd" label="完成进度">
                <template #default="scope">
                  <el-progress :percentage="scope.row.wcjd" />
                </template>
              </el-table-column>
              <el-table-column prop="shzt" label="审核状态">
                <template #default="scope">
                  <el-tag :type="scope.row.shzt === '待审核' ? 'warning' : 'info'">{{ scope.row.shzt }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180">
                <template #default="scope">
                  <el-button link type="primary" @click="handleEditItem(scope.row)">修改</el-button>
                  <el-button link type="danger" @click="handleDeleteItem(scope.row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <!-- LC_DYNAMIC_END -->
            <!-- LC_DYNAMIC_START: pagination_jhsx -->
            <Pagination
              v-model:page="queryParams.pageNum"
              v-model:limit="queryParams.pageSize"
              :total="total"
              @pagination="getItemList"
              data-lc-type="list" data-lc-desc="计划事项分页"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </div>

        <!-- 新增/修改计划事项对话框 -->
        <el-dialog v-model="itemDialogVisible" :title="itemDialogTitle" width="600px" destroy-on-close @close="handleDialogClose">
          <!-- LC_DYNAMIC_START: form_lc_jhsx_item -->
          <el-form ref="itemFormRef" :model="itemForm" :rules="itemRules" label-width="100px"
                   data-lc-type="form" data-lc-table="lc_jhsx" data-lc-desc="计划事项新增编辑表单">
            <el-form-item label="事项名称" prop="title">
              <el-input v-model="itemForm.title" />
            </el-form-item>
            <el-form-item label="优先级" prop="category_id">
              <el-select v-model="itemForm.category_id" style="width: 100%">
                <el-option label="高" value="high" />
                <el-option label="中" value="medium" />
                <el-option label="低" value="low" />
              </el-select>
            </el-form-item>
            <el-form-item label="负责部门" prop="fzbmmc">
              <el-select v-model="itemForm.fzbmmc" style="width: 100%">
                <el-option label="安全部" value="安全部" />
                <el-option label="技术部" value="技术部" />
              </el-select>
            </el-form-item>
            <el-form-item label="负责人" prop="fzr">
              <el-input v-model="itemForm.fzr" />
            </el-form-item>
            <el-form-item label="开始日期" prop="kssj">
              <el-date-picker v-model="itemForm.kssj" type="date" style="width: 100%" />
            </el-form-item>
            <el-form-item label="结束日期" prop="jssj">
              <el-date-picker v-model="itemForm.jssj" type="date" style="width: 100%" />
            </el-form-item>
            <el-form-item label="完成进度" prop="wcjd">
              <el-slider v-model="itemForm.wcjd" :min="0" :max="100" />
            </el-form-item>
            <el-form-item label="事项内容" prop="jhsx_nr">
              <el-input v-model="itemForm.jhsx_nr" type="textarea" :rows="3" />
            </el-form-item>
            <el-form-item label="目标" prop="mb">
              <el-input v-model="itemForm.mb" type="textarea" :rows="3" />
            </el-form-item>
            <el-form-item label="备注" prop="summary">
              <el-input v-model="itemForm.summary" type="textarea" :rows="2" />
            </el-form-item>
          </el-form>
          <!-- LC_DYNAMIC_END -->
          <template #footer>
            <el-button @click="itemDialogVisible = false">取消</el-button>
            <el-button type="primary" @click="handleSaveItem">保存</el-button>
          </template>
        </el-dialog>
      </el-tab-pane>

      <!-- 审批记录页签 -->
      <el-tab-pane label="审批记录" name="audit">
        <div class="tab-content">
          <el-timeline>
            <el-timeline-item
              v-for="(activity, index) in auditLogs"
              :key="index"
              :timestamp="activity.time"
              :type="activity.type"
              placement="top"
            >
              <el-card>
                <h4>{{ activity.operation }}</h4>
                <p>{{ activity.content }}</p>
                <span>操作人: {{ activity.user }}</span>
              </el-card>
            </el-timeline-item>
          </el-timeline>
          
          <!-- ECharts 审核趋势图 -->
          <div v-if="activeTab === 'audit'" ref="auditChartRef" style="width: 100%; height: 300px; margin-top: 20px;"></div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 上级计划选择对话框 -->
    <el-dialog v-model="planSelectorVisible" title="选择上级计划" width="700px" destroy-on-close @close="handleDialogClose">
      <el-input v-model="planSearch" placeholder="模糊搜索计划名称" style="margin-bottom: 15px;" />
      <el-table :data="filteredPlanList" highlight-current-row @current-change="handleSelectPlan">
        <el-table-column prop="title" label="计划名称" />
        <el-table-column prop="zzbm" label="主责部门" />
        <el-table-column prop="kssj" label="开始日期" />
        <el-table-column prop="jssj" label="结束日期" />
      </el-table>
      <template #footer>
        <el-button @click="planSelectorVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelectPlan">确认选择</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import * as echarts from 'echarts';
import Editor from "@/components/Editor";
import FileUpload from "@/components/FileUpload";
import Pagination from "@/components/Pagination";

const router = useRouter();
const activeTab = ref('basic');

// ------------------------------------------------------------
// 基本信息表单数据 (lc_gzjh)
// ------------------------------------------------------------
const formRef = ref(null);
const form = reactive({
  title: '2024年度Q1安全生产检查计划',
  summary: '本次检查旨在全面排查生产现场安全隐患，提升全员安全意识，确保Q1生产零事故。',
  category_id: 'high', // 优先级
  attachment: [
    { name: '检查方案.pdf', url: 'https://example.com/checklist.pdf' },
    { name: '责任书.docx', url: 'https://example.com/responsibility.docx' }
  ],
  gzjh_nr: '<p>1. 组织安全生产培训。</p><p>2. 开展现场隐患排查。</p><p>3. 建立隐患整改台账。</p>',
  gzjh_mb: '<p>实现Q1季度安全生产零事故，隐患整改率达到100%。</p>',
  kssj: '2024-01-01',
  jssj: '2024-03-31',
  wcjd: 25,
  zzbm: 'dept_01',
  zrr: 'user_01',
  sjgzjh: '上级计划A',
  shzt: 'draft' // 审核状态：draft 草稿, pending 待审核
});

const rules = {
  title: [{ required: true, message: '请输入计划名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择优先级', trigger: 'change' }],
  kssj: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  jssj: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
};

const handleSubmit = () => {
  formRef.value.validate((valid) => {
    if (valid) {
      ElMessageBox.confirm('确认提交进入审批流程？', '提示', { type: 'warning' }).then(() => {
        form.shzt = 'pending';
        ElMessage.success('提交成功，审核状态已变更为待审核');
        // 实际开发中调用 PUT /lowCode/data/lc_gzjh
      }).catch(() => {});
    }
  });
};

const handleSaveDraft = () => {
  form.shzt = 'draft';
  ElMessage.success('草稿保存成功');
  // 实际开发中调用 PUT /lowCode/data/lc_gzjh
};

const handleBack = () => {
  router.back();
};

// ------------------------------------------------------------
// 上级计划选择逻辑
// ------------------------------------------------------------
const planSelectorVisible = ref(false);
const planSearch = ref('');
const selectedPlan = ref(null);
const planList = ref([
  { id: 1, title: '2023年度安全生产总计划', zzbm: '安全部', kssj: '2023-01-01', jssj: '2023-12-31' },
  { id: 2, title: '2024年度行政管理工作方案', zzbm: '行政部', kssj: '2024-01-01', jssj: '2024-12-31' }
]);

const filteredPlanList = computed(() => {
  return planList.value.filter(item => item.title.includes(planSearch.value));
});

const openPlanSelector = () => {
  planSelectorVisible.value = true;
  planSearch.value = '';
};

const handleSelectPlan = (row) => {
  selectedPlan.value = row;
};

const confirmSelectPlan = () => {
  if (selectedPlan.value) {
    form.sjgzjh = selectedPlan.value.title;
    planSelectorVisible.value = false;
    ElMessage.success('上级计划选择成功');
  } else {
    ElMessage.warning('请选择一条上级计划');
  }
};

// ------------------------------------------------------------
// 计划事项管理 (lc_jhsx)
// ------------------------------------------------------------
const itemList = ref([]);
const selectedItems = ref([]);
const itemDialogVisible = ref(false);
const itemDialogTitle = ref('');
const itemFormRef = ref(null);
const isEditItem = ref(false);
const total = ref(0);
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

const itemForm = reactive({
  id: null,
  title: '',
  category_id: 'medium',
  fzbmmc: '',
  fzr: '',
  kssj: '',
  jssj: '',
  wcjd: 0,
  jhsx_nr: '',
  mb: '',
  summary: '',
  shzt: '草稿'
});

const itemRules = {
  title: [{ required: true, message: '请输入事项名称', trigger: 'blur' }]
};

// 模拟数据
const mockItems = [
  { id: 1, title: '制定检查清单', fzbmmc: '安全部', fzr: '张三', wcjd: 80, shzt: '已完成', kssj: '2024-01-01', jssj: '2024-01-10', category_id: 'high', jhsx_nr: '制定详细的安全生产检查清单', mb: '清单覆盖所有检查项' },
  { id: 2, title: '组织安全培训', fzbmmc: '人力资源部', fzr: '李四', wcjd: 30, shzt: '进行中', kssj: '2024-01-15', jssj: '2024-01-30', category_id: 'medium', jhsx_nr: '组织全员安全知识培训', mb: '培训覆盖率达到100%' },
  { id: 3, title: '现场隐患排查', fzbmmc: '安全部', fzr: '王五', wcjd: 10, shzt: '待审核', kssj: '2024-02-01', jssj: '2024-02-20', category_id: 'low', jhsx_nr: '对生产车间进行全面隐患排查', mb: '隐患整改率100%' }
];

const getItemList = () => {
  // 模拟接口请求
  total.value = mockItems.length;
  itemList.value = mockItems.slice((queryParams.pageNum - 1) * queryParams.pageSize, queryParams.pageNum * queryParams.pageSize);
};

const handleItemSelect = (selection) => {
  selectedItems.value = selection;
};

const resetItemForm = () => {
  Object.assign(itemForm, {
    id: null,
    title: '',
    category_id: 'medium',
    fzbmmc: '',
    fzr: '',
    kssj: '',
    jssj: '',
    wcjd: 0,
    jhsx_nr: '',
    mb: '',
    summary: '',
    shzt: '草稿'
  });
};

const handleAddItem = () => {
  resetItemForm();
  isEditItem.value = false;
  itemDialogTitle.value = '添加计划事项';
  itemDialogVisible.value = true;
};

const handleEditItem = (row) => {
  isEditItem.value = true;
  itemDialogTitle.value = '修改计划事项';
  Object.assign(itemForm, row);
  itemDialogVisible.value = true;
};

const handleSaveItem = () => {
  itemFormRef.value.validate((valid) => {
    if (valid) {
      if (isEditItem.value) {
        const index = mockItems.findIndex(item => item.id === itemForm.id);
        if (index !== -1) mockItems.splice(index, 1, { ...itemForm });
        ElMessage.success('修改成功');
      } else {
        itemForm.id = mockItems.length + 1;
        mockItems.push({ ...itemForm });
        ElMessage.success('添加成功');
      }
      itemDialogVisible.value = false;
      getItemList(); // 刷新列表
    }
  });
};

const handleDeleteItem = (row) => {
  const ids = row.id ? [row.id] : selectedItems.value.map(item => item.id);
  if (!ids.length) {
    ElMessage.warning('请选择要删除的计划事项');
    return;
  }
  ElMessageBox.confirm('确认删除选中的计划事项？', '提示', { type: 'warning' }).then(() => {
    ids.forEach(id => {
      const index = mockItems.findIndex(item => item.id === id);
      if (index !== -1) mockItems.splice(index, 1);
    });
    ElMessage.success('删除成功');
    getItemList(); // 刷新列表
  }).catch(() => {});
};

// 对话框关闭刷新
const handleDialogClose = () => {
  getItemList();
};

// ------------------------------------------------------------
// 审批记录 (lc_gzjh 审核流转)
// ------------------------------------------------------------
const auditLogs = ref([
  { time: '2024-01-15 09:30:00', operation: '创建计划', content: '计划创建成功，状态为草稿。', user: 'admin', type: 'primary' },
  { time: '2024-01-20 14:22:10', operation: '提交审核', content: '提交计划进入审核流程。', user: '张三', type: 'warning' },
  { time: '2024-01-21 10:05:00', operation: '部门主管审核', content: '审核通过，进入下一步。', user: '李四', type: 'success' },
  { time: '2024-01-22 16:30:00', operation: '安全总监审核', content: '审核通过，计划进入执行阶段。', user: '王五', type: 'success' }
]);

const auditChartRef = ref(null);
const initAuditChart = () => {
  nextTick(() => {
    if (auditChartRef.value) {
      const chart = echarts.init(auditChartRef.value);
      chart.setOption({
        tooltip: { trigger: 'axis' },
        legend: { data: ['提交次数', '通过次数'] },
        xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月'] },
        yAxis: { type: 'value' },
        series: [
          { name: '提交次数', type: 'line', data: [5, 12, 8, 15, 9, 13] },
          { name: '通过次数', type: 'line', data: [4, 10, 7, 14, 8, 12] }
        ]
      });
      window.addEventListener('resize', () => chart.resize());
    }
  });
};

watch(activeTab, (val) => {
  if (val === 'audit') {
    initAuditChart();
  }
});

// ------------------------------------------------------------
// 生命周期
// ------------------------------------------------------------
onMounted(() => {
  getItemList();
  if (activeTab.value === 'audit') {
    initAuditChart();
  }
});
</script>

<style scoped lang="scss">
.workplan-detail-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}

.form-section {
  background: #fff;
  padding: 15px 20px;
  margin-bottom: 15px;
  border-radius: 4px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
  
  .section-header {
    font-size: 16px;
    font-weight: bold;
    margin-bottom: 15px;
    padding-bottom: 10px;
    border-bottom: 1px solid #ebeef5;
    color: #303133;
    
    i {
      margin-right: 5px;
      color: #409eff;
    }
  }
}

.form-actions {
  text-align: right;
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px solid #ebeef5;
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.tab-content {
  padding: 10px 0;
}

:deep(.el-tabs__content) {
  padding: 0 15px;
}

/* 覆盖 element-plus 某些样式，保证布局整洁 */
:deep(.el-tabs--border-card) {
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.1);
  border-radius: 4px;
}

:deep(.el-timeline-item__content) {
  margin-left: 10px;
}

:deep(.el-timeline-item__wrapper) {
  padding-left: 28px;
}
</style>