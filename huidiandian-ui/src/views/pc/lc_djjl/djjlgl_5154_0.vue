<template>
  <title>答卷记录管理 - 在线学习考试系统</title>
  <meta name="keywords" content="答卷记录,在线考试,阅卷管理,考试状态,成绩管理">
  <meta name="description" content="答卷记录管理页面，用于集中管理和维护所有考生的答卷数据，支持答卷状态实时监控、阅卷管理、成绩查询和数据导出。">

  <div class="page-container">
    <!-- 左侧答卷状态树状区域 -->
    <div class="left-panel" :style="{ width: leftPanelWidth + 'px' }">
      <!-- LC_DYNAMIC_START: tree_djjl_category -->
      <div class="tree-header" data-lc-type="tree" data-lc-table="lc_djjl" data-lc-category-type="lc_djjl_category_id" data-lc-desc="答卷状态分类树">
        <span class="tree-title">答卷状态</span>
      </div>
      <div class="tree-body">
        <!-- 根节点 -->
        <div class="tree-node root-node" :class="{ active: selectedNode === 'all' }" @click="handleTreeNodeClick('all')">
          <div class="node-content">
            <span class="node-label">全部答卷（答卷状态）</span>
            <span class="node-badge">{{ totalCount }}</span>
          </div>
        </div>
        <!-- 子节点 -->
        <div v-for="node in statusNodes" :key="node.value" class="tree-node child-node" :class="{ active: selectedNode === node.value }" @click="handleTreeNodeClick(node.value)">
          <div class="node-content">
            <span class="node-label">{{ node.label }}</span>
            <span class="node-badge">{{ node.count }}</span>
          </div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 拖拽分隔条 -->
    <div class="drag-handle" @mousedown.prevent="startDrag" @touchstart.prevent="startDrag">
      <div class="drag-line"></div>
    </div>

    <!-- 右侧主区域 -->
    <div class="right-panel">
      <!-- LC_DYNAMIC_START: query_lc_djjl -->
      <div class="query-area" data-lc-type="query" data-lc-desc="答卷记录查询过滤">
        <div class="query-row">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item>
              <el-input v-model="queryParams.ksmc" placeholder="请输入考生姓名" clearable style="width: 160px;" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="queryParams.sjmc" placeholder="请输入试卷名称" clearable style="width: 160px;" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
              <el-date-picker v-model="queryParams.kssjRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" placeholder="请选择考试日期" value-format="YYYY-MM-DD" style="width: 240px;" />
            </el-form-item>
            <el-form-item>
              <el-select v-model="queryParams.yjzt" placeholder="请选择阅卷状态" clearable style="width: 150px;">
                <el-option label="全部" value="" />
                <el-option label="待阅" value="待阅" />
                <el-option label="阅卷中" value="阅卷中" />
                <el-option label="已阅" value="已阅" />
                <el-option label="复核中" value="复核中" />
                <el-option label="已复核" value="已复核" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
        <div class="btn-row">
          <el-button type="primary" @click="handleQuery">
            <el-icon><Search /></el-icon> 查询
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon> 重置
          </el-button>
          <el-button @click="advancedDrawerVisible = true">
            <el-icon><Operation /></el-icon> 高级查询
          </el-button>
          <el-button type="success" @click="openAddDialog">
            <el-icon><Plus /></el-icon> 添加
          </el-button>
          <el-button type="warning" :disabled="selectedRows.length !== 1" @click="openEditDialog">
            <el-icon><Edit /></el-icon> 修改
          </el-button>
          <el-button type="info" :disabled="selectedRows.length !== 1" @click="openDetailDialog">
            <el-icon><View /></el-icon> 查看详情
          </el-button>
          <el-button type="primary" @click="handleExport">
            <el-icon><Download /></el-icon> 导出
          </el-button>
          <el-button type="danger" :disabled="!canBatchMark" @click="openBatchMarkDialog">
            <el-icon><Checked /></el-icon> 批量阅卷
          </el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- LC_DYNAMIC_START: table_lc_djjl -->
      <div class="table-area" data-lc-type="table" data-lc-table="lc_djjl" data-lc-desc="答卷记录列表">
        <el-table :data="paginatedData" style="width: 100%;" :border="false" @selection-change="handleSelectionChange" row-key="id">
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column label="序号" width="70" align="center">
            <template #default="scope">
              <el-link type="primary" @click="openDetailDialogByRow(scope.row)">{{ (currentPage - 1) * pageSize + scope.$index + 1 }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="考生姓名" width="120" align="center">
            <template #default="scope">
              <el-link type="primary" @click="openUserDetail(scope.row)">{{ scope.row.ksmc || getStudentName(scope.row.ksid) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="试卷名称" width="140" align="center">
            <template #default="scope">
              <el-link type="primary" @click="openPaperDetail(scope.row)">{{ scope.row.sjmc || getPaperName(scope.row.title) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="考场名称" width="140" align="center">
            <template #default="scope">
              <el-link type="primary" @click="openRoomDetail(scope.row)">{{ scope.row.kcmc || getRoomName(scope.row.kcid) }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="答卷状态" width="110" align="center">
            <template #default="scope">
              <el-tag :type="getAnswerStatusTag(scope.row.category_id)" effect="light">{{ scope.row.category_id }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="总分/得分" width="100" align="center">
            <template #default="scope">
              <span class="score-text">{{ scope.row.dqfz }}/{{ scope.row.zdf }}</span>
            </template>
          </el-table-column>
          <el-table-column label="是否及格" width="100" align="center">
            <template #default="scope">
              <el-tag :type="scope.row.sfjg ? 'success' : 'danger'" effect="light">{{ scope.row.sfjg ? '及格' : '不及格' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="阅卷状态" width="110" align="center">
            <template #default="scope">
              <el-tag :type="getMarkStatusTag(scope.row.yjzt)" effect="light">{{ scope.row.yjzt }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination-area">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[15, 30, 50]"
            :total="filteredData.length"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleQuery"
            @current-change="handleQuery"
          />
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>

  <!-- 添加弹窗 -->
  <el-dialog v-model="addDialogVisible" title="添加答卷记录" width="90%" top="5vh" destroy-on-close @close="handleDialogClose">
    <!-- LC_DYNAMIC_START: form_lc_djjl_add -->
    <el-form ref="addFormRef" :model="addForm" :rules="addRules" label-width="120px" data-lc-type="form" data-lc-table="lc_djjl" data-lc-desc="答卷记录添加表单">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="考生姓名" prop="ksid">
            <el-select v-model="addForm.ksid" placeholder="请选择考生" filterable style="width: 100%;" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="考生选择">
              <el-option v-for="user in mockUsers" :key="user.id" :label="user.label" :value="user.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="试卷名称" prop="title">
            <el-select v-model="addForm.title" placeholder="请选择试卷" filterable style="width: 100%;" data-lc-type="relate" data-lc-table="lc_sjgl" data-lc-desc="试卷选择">
              <el-option v-for="paper in mockPapers" :key="paper.id" :label="paper.label" :value="paper.id" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="考场名称" prop="kcid">
            <el-select v-model="addForm.kcid" placeholder="请选择考场" filterable style="width: 100%;" data-lc-type="relate" data-lc-table="lc_kcgl" data-lc-desc="考场选择">
              <el-option v-for="room in mockRooms" :key="room.id" :label="room.label" :value="room.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="备注说明" prop="summary">
            <el-input v-model="addForm.summary" type="textarea" :rows="3" placeholder="请输入备注说明" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <!-- LC_DYNAMIC_END -->
    <template #footer>
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleAddSubmit">保存</el-button>
    </template>
  </el-dialog>

  <!-- 修改弹窗 -->
  <el-dialog v-model="editDialogVisible" title="修改答卷记录" width="90%" top="5vh" destroy-on-close @close="handleDialogClose">
    <!-- LC_DYNAMIC_START: form_lc_djjl_edit -->
    <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="120px" data-lc-type="form" data-lc-table="lc_djjl" data-lc-desc="答卷记录修改表单">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="答卷状态" prop="category_id">
            <el-select v-model="editForm.category_id" placeholder="请选择答卷状态" style="width: 100%;">
              <el-option label="未答" value="未答" />
              <el-option label="作答中" value="作答中" />
              <el-option label="已交卷" value="已交卷" />
              <el-option label="超时交卷" value="超时交卷" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="交卷时间" prop="jjsj">
            <el-date-picker v-model="editForm.jjsj" type="datetime" placeholder="请选择交卷时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%;" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="备注说明" prop="summary">
            <el-input v-model="editForm.summary" type="textarea" :rows="3" placeholder="请输入备注说明" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="监考备注" prop="yjbz">
            <el-input v-model="editForm.yjbz" type="textarea" :rows="3" placeholder="请输入监考备注" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <!-- LC_DYNAMIC_END -->
    <template #footer>
      <el-button @click="editDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleEditSubmit">保存</el-button>
    </template>
  </el-dialog>

  <!-- 查看详情弹窗 -->
  <el-dialog v-model="detailDialogVisible" title="答卷记录详情" width="90%" top="5vh" destroy-on-close @close="handleDialogClose">
    <div v-if="detailRow" class="detail-container">
      <!-- 基础信息 -->
      <el-descriptions :column="3" border>
        <el-descriptions-item label="考生姓名">{{ detailRow.ksmc || getStudentName(detailRow.ksid) }}</el-descriptions-item>
        <el-descriptions-item label="试卷名称">{{ detailRow.sjmc || getPaperName(detailRow.title) }}</el-descriptions-item>
        <el-descriptions-item label="考场名称">{{ detailRow.kcmc || getRoomName(detailRow.kcid) }}</el-descriptions-item>
        <el-descriptions-item label="答卷状态">
          <el-tag :type="getAnswerStatusTag(detailRow.category_id)">{{ detailRow.category_id }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ detailRow.kssj }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ detailRow.jssj }}</el-descriptions-item>
        <el-descriptions-item label="交卷时间">{{ detailRow.jjsj }}</el-descriptions-item>
        <el-descriptions-item label="用时(分钟)">{{ detailRow.sysj }}</el-descriptions-item>
        <el-descriptions-item label="总分">{{ detailRow.zdf }}</el-descriptions-item>
        <el-descriptions-item label="得分">{{ detailRow.dqfz }}</el-descriptions-item>
        <el-descriptions-item label="及格分">{{ detailRow.jgfz }}</el-descriptions-item>
        <el-descriptions-item label="是否及格">
          <el-tag :type="detailRow.sfjg ? 'success' : 'danger'">{{ detailRow.sfjg ? '及格' : '不及格' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="阅卷人">{{ detailRow.yjr ? getStudentName(detailRow.yjr) : '-' }}</el-descriptions-item>
        <el-descriptions-item label="阅卷状态">
          <el-tag :type="getMarkStatusTag(detailRow.yjzt)">{{ detailRow.yjzt }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="阅卷时间">{{ detailRow.yjsj || '-' }}</el-descriptions-item>
        <el-descriptions-item label="阅卷评语" :span="2">{{ detailRow.yjpy || '-' }}</el-descriptions-item>
        <el-descriptions-item label="阅卷备注" :span="3">{{ detailRow.yjbz || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ detailRow.summary || '-' }}</el-descriptions-item>
      </el-descriptions>
      <!-- 子模块页签 -->
      <el-tabs v-model="detailActiveTab" class="detail-tabs">
        <!-- 答卷大题记录 -->
        <el-tab-pane label="答卷大题记录" name="bigQuestions" lazy>
          <!-- LC_DYNAMIC_START: table_lc_djdtjl -->
          <el-table :data="mockBigQuestionRecords" style="width: 100%;" data-lc-type="table" data-lc-table="lc_djdtjl" data-lc-desc="答卷大题记录列表">
            <el-table-column prop="dtmc" label="大题名称" width="180" />
            <el-table-column prop="dtpx" label="大题序号" width="90" align="center" />
            <el-table-column prop="mrfz" label="满分" width="90" align="center" />
            <el-table-column prop="dtdf" label="得分" width="90" align="center" />
            <el-table-column prop="dtzt" label="答题状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="scope.row.dtzt === '已完成' ? 'success' : 'warning'">{{ scope.row.dtzt }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="yjzt" label="阅卷状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getMarkStatusTag(scope.row.yjzt)">{{ scope.row.yjzt }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="yjpy" label="阅卷评语" min-width="120" />
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>
        <!-- 答卷试题记录 -->
        <el-tab-pane label="答卷试题记录" name="questions" lazy>
          <!-- LC_DYNAMIC_START: table_lc_djstjl -->
          <el-table :data="mockQuestionRecords" style="width: 100%;" data-lc-type="table" data-lc-table="lc_djstjl" data-lc-desc="答卷试题记录列表">
            <el-table-column prop="stid" label="试题ID" width="100" align="center" />
            <el-table-column prop="stpx" label="试题序号" width="90" align="center" />
            <el-table-column prop="mrfz" label="满分" width="80" align="center" />
            <el-table-column prop="dtdf" label="得分" width="80" align="center" />
            <el-table-column prop="yhd" label="用户选项" width="120" align="center" />
            <el-table-column prop="xxda" label="选项答案" width="120" align="center" />
            <el-table-column prop="sfzq" label="是否正确" width="90" align="center">
              <template #default="scope">
                <el-tag :type="scope.row.sfzq ? 'success' : 'danger'">{{ scope.row.sfzq ? '正确' : '错误' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="yhsj" label="答题用时(秒)" width="110" align="center" />
            <el-table-column prop="yjzt" label="阅卷状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getMarkStatusTag(scope.row.yjzt)">{{ scope.row.yjzt }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </el-tab-pane>
      </el-tabs>
    </div>
    <template #footer>
      <el-button type="primary" @click="detailDialogVisible = false">关闭</el-button>
    </template>
  </el-dialog>

  <!-- 高级查询抽屉 -->
  <el-drawer v-model="advancedDrawerVisible" title="高级查询" direction="rtl" size="400px" @close="handleDialogClose">
    <!-- LC_DYNAMIC_START: query_lc_djjl_advanced -->
    <el-form :model="advancedParams" label-width="100px" data-lc-type="query" data-lc-desc="答卷记录高级查询">
      <el-form-item label="考生姓名">
        <el-input v-model="advancedParams.ksmc" placeholder="请输入考生姓名" clearable />
      </el-form-item>
      <el-form-item label="试卷名称">
        <el-input v-model="advancedParams.sjmc" placeholder="请输入试卷名称" clearable />
      </el-form-item>
      <el-form-item label="考场名称">
        <el-input v-model="advancedParams.kcmc" placeholder="请输入考场名称" clearable />
      </el-form-item>
      <el-form-item label="考试日期">
        <el-date-picker v-model="advancedParams.kssjRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 100%;" />
      </el-form-item>
      <el-form-item label="总分范围">
        <div class="range-input-group">
          <el-input-number v-model="advancedParams.zdfMin" :min="0" :max="1000" placeholder="起始分" style="width: 45%;" />
          <span class="range-separator">至</span>
          <el-input-number v-model="advancedParams.zdfMax" :min="0" :max="1000" placeholder="结束分" style="width: 45%;" />
        </div>
      </el-form-item>
      <el-form-item label="得分范围">
        <div class="range-input-group">
          <el-input-number v-model="advancedParams.dqfzMin" :min="0" :max="1000" placeholder="起始分" style="width: 45%;" />
          <span class="range-separator">至</span>
          <el-input-number v-model="advancedParams.dqfzMax" :min="0" :max="1000" placeholder="结束分" style="width: 45%;" />
        </div>
      </el-form-item>
      <el-form-item label="是否及格">
        <el-select v-model="advancedParams.sfjg" placeholder="请选择" clearable style="width: 100%;">
          <el-option label="全部" value="" />
          <el-option label="及格" value="1" />
          <el-option label="不及格" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="阅卷状态">
        <el-select v-model="advancedParams.yjzt" placeholder="请选择" clearable style="width: 100%;">
          <el-option label="全部" value="" />
          <el-option label="待阅" value="待阅" />
          <el-option label="阅卷中" value="阅卷中" />
          <el-option label="已阅" value="已阅" />
          <el-option label="复核中" value="复核中" />
          <el-option label="已复核" value="已复核" />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间">
        <el-date-picker v-model="advancedParams.jjsjRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 100%;" />
      </el-form-item>
    </el-form>
    <!-- LC_DYNAMIC_END -->
    <template #footer>
      <el-button @click="handleAdvancedReset">重置</el-button>
      <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
    </template>
  </el-drawer>

  <!-- 批量阅卷弹窗 -->
  <el-dialog v-model="batchMarkDialogVisible" title="批量阅卷" width="50%" top="15vh" destroy-on-close @close="handleDialogClose">
    <el-form label-width="120px">
      <el-form-item label="已选答卷">
        <el-tag v-for="row in selectedRows" :key="row.id" class="selected-tag">{{ row.ksmc || getStudentName(row.ksid) }}</el-tag>
      </el-form-item>
      <el-form-item label="大题得分">
        <el-input-number v-model="batchMarkForm.dtdf" :min="0" :max="100" placeholder="请输入大题得分" />
      </el-form-item>
      <el-form-item label="阅卷评语">
        <el-input v-model="batchMarkForm.yjpy" type="textarea" :rows="3" placeholder="请输入阅卷评语" />
      </el-form-item>
      <el-form-item label="阅卷状态">
        <el-select v-model="batchMarkForm.yjzt" placeholder="请选择阅卷状态" style="width: 200px;">
          <el-option label="已阅" value="已阅" />
          <el-option label="复核中" value="复核中" />
          <el-option label="已复核" value="已复核" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="batchMarkDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleBatchMarkSubmit">确认阅卷</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Operation, Plus, Edit, View, Download, Checked } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

// ============ 常量定义 ============
const tableName = 'lc_djjl'
const detailPageRoute = '/exam/answerDetail' // {template_detail_page} 占位替换

// 答卷状态节点
const statusNodes = ref([
  { label: '未答', value: '未答', count: 0 },
  { label: '作答中', value: '作答中', count: 0 },
  { label: '已交卷', value: '已交卷', count: 0 },
  { label: '超时交卷', value: '超时交卷', count: 0 }
])

// ============ 左侧面板拖拽 ============
const leftPanelWidth = ref(260)
const isDragging = ref(false)
let dragStartX = 0
let dragStartWidth = 0

const startDrag = (e) => {
  isDragging.value = true
  dragStartX = e.clientX || e.touches[0].clientX
  dragStartWidth = leftPanelWidth.value
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
  document.addEventListener('touchmove', onDragTouch)
  document.addEventListener('touchend', stopDrag)
}

const onDrag = (e) => {
  if (!isDragging.value) return
  const delta = e.clientX - dragStartX
  const newWidth = Math.max(200, dragStartWidth + delta)
  leftPanelWidth.value = newWidth
}

const onDragTouch = (e) => {
  if (!isDragging.value) return
  const delta = e.touches[0].clientX - dragStartX
  const newWidth = Math.max(200, dragStartWidth + delta)
  leftPanelWidth.value = newWidth
}

const stopDrag = () => {
  isDragging.value = false
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', stopDrag)
  document.removeEventListener('touchmove', onDragTouch)
  document.removeEventListener('touchend', stopDrag)
}

// ============ Mock 关联数据 ============
const mockUsers = [
  { id: 1, label: '张伟' },
  { id: 2, label: '李娜' },
  { id: 3, label: '王强' },
  { id: 4, label: '刘敏' },
  { id: 5, label: '陈杰' },
  { id: 6, label: '杨丽' },
  { id: 7, label: '赵磊' },
  { id: 8, label: '孙悦' }
]

const mockPapers = [
  { id: 'P001', label: '高等数学期末试卷A' },
  { id: 'P002', label: '大学物理期中试卷B' },
  { id: 'P003', label: '英语四级模拟试卷C' },
  { id: 'P004', label: '计算机基础考试卷D' },
  { id: 'P005', label: '数据结构考试卷E' },
  { id: 'P006', label: '线性代数测试卷F' }
]

const mockRooms = [
  { id: 'R001', label: '第一考场' },
  { id: 'R002', label: '第二考场' },
  { id: 'R003', label: '第三考场' },
  { id: 'R004', label: '第四考场' },
  { id: 'R005', label: '第五考场' }
]

// Mock 关联映射
const userMap = {}
mockUsers.forEach(u => { userMap[u.id] = u.label })
const paperMap = {}
mockPapers.forEach(p => { paperMap[p.id] = p.label })
const roomMap = {}
mockRooms.forEach(r => { roomMap[r.id] = r.label })

const getStudentName = (id) => userMap[id] || `考生${id}`
const getPaperName = (id) => paperMap[id] || `试卷${id}`
const getRoomName = (id) => roomMap[id] || `考场${id}`

// ============ 查询参数 ============
const queryParams = reactive({
  ksmc: '',
  sjmc: '',
  kssjRange: [],
  yjzt: ''
})

const advancedParams = reactive({
  ksmc: '',
  sjmc: '',
  kcmc: '',
  kssjRange: [],
  zdfMin: null,
  zdfMax: null,
  dqfzMin: null,
  dqfzMax: null,
  sfjg: '',
  yjzt: '',
  jjsjRange: []
})

// ============ 左侧树选中状态 ============
const selectedNode = ref('all')

// ============ Mock 主数据 ============
const mockDataList = ref([])

const generateMockData = () => {
  const data = []
  const answerStatuses = ['未答', '作答中', '已交卷', '超时交卷', '已交卷', '已交卷', '作答中', '已交卷', '超时交卷', '已交卷', '已交卷', '作答中', '已交卷', '已交卷', '未答', '已交卷', '已交卷', '超时交卷', '已交卷', '作答中']
  const markStatuses = ['待阅', '阅卷中', '已阅', '复核中', '已复核', '待阅', '阅卷中', '已阅', '已复核', '待阅', '已阅', '复核中', '待阅', '阅卷中', '已阅', '待阅', '已阅', '复核中', '待阅', '已复核']
  const studentIds = [1, 2, 3, 4, 5, 6, 7, 8, 1, 3, 5, 7, 2, 4, 6, 8, 1, 3, 5, 7]
  const paperIds = ['P001', 'P002', 'P003', 'P004', 'P005', 'P006', 'P001', 'P002', 'P003', 'P004', 'P005', 'P006', 'P001', 'P002', 'P003', 'P004', 'P005', 'P006', 'P001', 'P002']
  const roomIds = ['R001', 'R002', 'R003', 'R004', 'R005', 'R001', 'R002', 'R003', 'R004', 'R005', 'R001', 'R002', 'R003', 'R004', 'R005', 'R001', 'R002', 'R003', 'R004', 'R005']

  for (let i = 0; i < 20; i++) {
    const zdf = [100, 120, 150, 100, 80, 100][i % 6]
    const jgfz = Math.round(zdf * 0.6)
    const dqfz = Math.floor(Math.random() * (zdf - 20)) + 15
    const sfjg = dqfz >= jgfz
    const kssj = `2026-0${(i % 8) + 1}-${String((i * 3) % 28 + 1).padStart(2, '0')} 0${i % 5 + 1}:30:00`
    const jjsj = `2026-0${(i % 8) + 1}-${String((i * 3) % 28 + 1).padStart(2, '0')} ${String(10 + (i % 6)).padStart(2, '0')}:${String((i * 7) % 60).padStart(2, '0')}:00`
    const sysj = Math.floor(Math.random() * 90) + 30
    const yjr = [1, 3, 5, 7][i % 4]
    const yjsj = markStatuses[i] === '已阅' || markStatuses[i] === '已复核' || markStatuses[i] === '复核中' ? `2026-0${(i % 8) + 1}-${String((i * 3) % 28 + 1).padStart(2, '0')} 20:00:00` : null

    data.push({
      id: i + 1,
      ksid: studentIds[i],
      title: paperIds[i],
      kcid: roomIds[i],
      category_id: answerStatuses[i],
      summary: i % 5 === 0 ? `备注说明${i + 1}` : '',
      yjzt: markStatuses[i],
      zdf: zdf,
      dqfz: dqfz,
      jgfz: jgfz,
      sfjg: sfjg,
      kssj: kssj,
      jssj: `2026-0${(i % 8) + 1}-${String((i * 3) % 28 + 1).padStart(2, '0')} ${String(9 + (i % 5)).padStart(2, '0')}:00:00`,
      jjsj: jjsj,
      sysj: sysj,
      yjr: yjr,
      yjsj: yjsj,
      yjpy: markStatuses[i] === '已阅' || markStatuses[i] === '已复核' ? `阅卷评语${i + 1}` : '',
      yjbz: i % 4 === 0 ? `监考备注${i + 1}` : '',
      attachment: '',
      // 关联显示字段（mock）
      ksmc: getStudentName(studentIds[i]),
      sjmc: getPaperName(paperIds[i]),
      kcmc: getRoomName(roomIds[i])
    })
  }
  return data
}

// ============ 筛选后的数据 ============
const filteredData = computed(() => {
  let data = [...mockDataList.value]

  // 左侧树节点筛选
  if (selectedNode.value !== 'all') {
    data = data.filter(item => item.category_id === selectedNode.value)
  }

  // 主查询条件
  if (queryParams.ksmc) {
    data = data.filter(item => item.ksmc.includes(queryParams.ksmc))
  }
  if (queryParams.sjmc) {
    data = data.filter(item => item.sjmc.includes(queryParams.sjmc))
  }
  if (queryParams.kssjRange && queryParams.kssjRange.length === 2) {
    const start = queryParams.kssjRange[0]
    const end = queryParams.kssjRange[1]
    data = data.filter(item => item.kssj >= start && item.kssj <= end)
  }
  if (queryParams.yjzt) {
    data = data.filter(item => item.yjzt === queryParams.yjzt)
  }

  // 高级查询条件
  if (advancedParams.ksmc) {
    data = data.filter(item => item.ksmc.includes(advancedParams.ksmc))
  }
  if (advancedParams.sjmc) {
    data = data.filter(item => item.sjmc.includes(advancedParams.sjmc))
  }
  if (advancedParams.kcmc) {
    data = data.filter(item => item.kcmc.includes(advancedParams.kcmc))
  }
  if (advancedParams.kssjRange && advancedParams.kssjRange.length === 2) {
    data = data.filter(item => item.kssj >= advancedParams.kssjRange[0] && item.kssj <= advancedParams.kssjRange[1])
  }
  if (advancedParams.zdfMin !== null && advancedParams.zdfMin !== undefined) {
    data = data.filter(item => item.zdf >= advancedParams.zdfMin)
  }
  if (advancedParams.zdfMax !== null && advancedParams.zdfMax !== undefined) {
    data = data.filter(item => item.zdf <= advancedParams.zdfMax)
  }
  if (advancedParams.dqfzMin !== null && advancedParams.dqfzMin !== undefined) {
    data = data.filter(item => item.dqfz >= advancedParams.dqfzMin)
  }
  if (advancedParams.dqfzMax !== null && advancedParams.dqfzMax !== undefined) {
    data = data.filter(item => item.dqfz <= advancedParams.dqfzMax)
  }
  if (advancedParams.sfjg !== '' && advancedParams.sfjg !== null && advancedParams.sfjg !== undefined) {
    const val = advancedParams.sfjg === '1'
    data = data.filter(item => item.sfjg === val)
  }
  if (advancedParams.yjzt) {
    data = data.filter(item => item.yjzt === advancedParams.yjzt)
  }
  if (advancedParams.jjsjRange && advancedParams.jjsjRange.length === 2) {
    data = data.filter(item => item.jjsj >= advancedParams.jjsjRange[0] && item.jjsj <= advancedParams.jjsjRange[1])
  }

  return data
})

// ============ 分页 ============
const currentPage = ref(1)
const pageSize = ref(15)

const paginatedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredData.value.slice(start, end)
})

const totalCount = computed(() => mockDataList.value.length)

// ============ 更新状态节点计数 ============
const updateStatusCounts = () => {
  const counts = { '未答': 0, '作答中': 0, '已交卷': 0, '超时交卷': 0 }
  mockDataList.value.forEach(item => {
    if (counts[item.category_id] !== undefined) {
      counts[item.category_id]++
    }
  })
  statusNodes.value.forEach(node => {
    node.count = counts[node.value] || 0
  })
}

// ============ 树节点点击 ============
const handleTreeNodeClick = (value) => {
  selectedNode.value = value
  currentPage.value = 1
  handleQuery()
}

// ============ 查询与重置 ============
const handleQuery = () => {
  currentPage.value = 1
  // 数据已在 computed 中筛选
}

const handleReset = () => {
  queryParams.ksmc = ''
  queryParams.sjmc = ''
  queryParams.kssjRange = []
  queryParams.yjzt = ''
  advancedParams.ksmc = ''
  advancedParams.sjmc = ''
  advancedParams.kcmc = ''
  advancedParams.kssjRange = []
  advancedParams.zdfMin = null
  advancedParams.zdfMax = null
  advancedParams.dqfzMin = null
  advancedParams.dqfzMax = null
  advancedParams.sfjg = ''
  advancedParams.yjzt = ''
  advancedParams.jjsjRange = []
  selectedNode.value = 'all'
  currentPage.value = 1
  handleQuery()
}

const handleAdvancedReset = () => {
  advancedParams.ksmc = ''
  advancedParams.sjmc = ''
  advancedParams.kcmc = ''
  advancedParams.kssjRange = []
  advancedParams.zdfMin = null
  advancedParams.zdfMax = null
  advancedParams.dqfzMin = null
  advancedParams.dqfzMax = null
  advancedParams.sfjg = ''
  advancedParams.yjzt = ''
  advancedParams.jjsjRange = []
}

const handleAdvancedQuery = () => {
  advancedDrawerVisible.value = false
  currentPage.value = 1
  handleQuery()
  ElMessage.success('高级查询完成')
}

// ============ 列表选择 ============
const selectedRows = ref([])

const handleSelectionChange = (selection) => {
  selectedRows.value = selection
}

const canBatchMark = computed(() => {
  if (selectedRows.value.length === 0) return false
  return selectedRows.value.every(row => row.yjzt === '待阅' || row.yjzt === '阅卷中')
})

// ============ 标签类型映射 ============
const getAnswerStatusTag = (status) => {
  const map = {
    '未答': 'info',
    '作答中': 'warning',
    '已交卷': 'success',
    '超时交卷': 'danger'
  }
  return map[status] || 'info'
}

const getMarkStatusTag = (status) => {
  const map = {
    '待阅': 'warning',
    '阅卷中': 'primary',
    '已阅': 'success',
    '复核中': 'info',
    '已复核': 'success'
  }
  return map[status] || 'info'
}

// ============ 添加弹窗 ============
const addDialogVisible = ref(false)
const addFormRef = ref(null)
const addForm = reactive({
  ksid: null,
  title: '',
  kcid: '',
  summary: ''
})

const addRules = {
  ksid: [{ required: true, message: '请选择考生', trigger: 'change' }],
  title: [{ required: true, message: '请选择试卷', trigger: 'change' }],
  kcid: [{ required: true, message: '请选择考场', trigger: 'change' }]
}

const openAddDialog = () => {
  addForm.ksid = null
  addForm.title = ''
  addForm.kcid = ''
  addForm.summary = ''
  addDialogVisible.value = true
}

const handleAddSubmit = async () => {
  try {
    await addFormRef.value.validate()
    const newRecord = {
      id: mockDataList.value.length + 1,
      ksid: addForm.ksid,
      title: addForm.title,
      kcid: addForm.kcid,
      summary: addForm.summary,
      category_id: '未答',
      yjzt: '待阅',
      zdf: 100,
      dqfz: 0,
      jgfz: 60,
      sfjg: false,
      kssj: '',
      jssj: '',
      jjsj: '',
      sysj: 0,
      yjr: null,
      yjsj: null,
      yjpy: '',
      yjbz: '',
      attachment: '',
      ksmc: getStudentName(addForm.ksid),
      sjmc: getPaperName(addForm.title),
      kcmc: getRoomName(addForm.kcid)
    }
    mockDataList.value.unshift(newRecord)
    updateStatusCounts()
    addDialogVisible.value = false
    ElMessage.success('添加成功')
  } catch (error) {
    console.error('表单校验失败', error)
  }
}

// ============ 修改弹窗 ============
const editDialogVisible = ref(false)
const editFormRef = ref(null)
const editForm = reactive({
  id: null,
  category_id: '',
  summary: '',
  jjsj: '',
  yjbz: ''
})

const editRules = {
  category_id: [{ required: true, message: '请选择答卷状态', trigger: 'change' }]
}

const openEditDialog = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据')
    return
  }
  const row = selectedRows.value[0]
  editForm.id = row.id
  editForm.category_id = row.category_id
  editForm.summary = row.summary || ''
  editForm.jjsj = row.jjsj || ''
  editForm.yjbz = row.yjbz || ''
  editDialogVisible.value = true
}

const handleEditSubmit = async () => {
  try {
    await editFormRef.value.validate()
    const idx = mockDataList.value.findIndex(item => item.id === editForm.id)
    if (idx !== -1) {
      mockDataList.value[idx].category_id = editForm.category_id
      mockDataList.value[idx].summary = editForm.summary
      mockDataList.value[idx].jjsj = editForm.jjsj
      mockDataList.value[idx].yjbz = editForm.yjbz
    }
    updateStatusCounts()
    editDialogVisible.value = false
    ElMessage.success('修改成功')
  } catch (error) {
    console.error('表单校验失败', error)
  }
}

// ============ 查看详情弹窗 ============
const detailDialogVisible = ref(false)
const detailRow = ref(null)
const detailActiveTab = ref('bigQuestions')

const openDetailDialog = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据')
    return
  }
  detailRow.value = selectedRows.value[0]
  detailActiveTab.value = 'bigQuestions'
  detailDialogVisible.value = true
}

const openDetailDialogByRow = (row) => {
  detailRow.value = row
  detailActiveTab.value = 'bigQuestions'
  detailDialogVisible.value = true
}

// Mock 子模块数据
const mockBigQuestionRecords = ref([
  { id: 1, dtmc: '选择题', dtpx: 1, mrfz: 40, dtdf: 32, dtzt: '已完成', yjzt: '已阅', yjpy: '选择题得分较好' },
  { id: 2, dtmc: '填空题', dtpx: 2, mrfz: 20, dtdf: 15, dtzt: '已完成', yjzt: '已阅', yjpy: '填空题部分错误' },
  { id: 3, dtmc: '简答题', dtpx: 3, mrfz: 40, dtdf: 35, dtzt: '已完成', yjzt: '已阅', yjpy: '简答题逻辑清晰' }
])

const mockQuestionRecords = ref([
  { id: 1, stid: 'ST001', stpx: 1, mrfz: 5, dtdf: 5, yhd: 'A', xxda: 'A', sfzq: true, yhsj: 30, yjzt: '已阅' },
  { id: 2, stid: 'ST002', stpx: 2, mrfz: 5, dtdf: 5, yhd: 'B', xxda: 'B', sfzq: true, yhsj: 25, yjzt: '已阅' },
  { id: 3, stid: 'ST003', stpx: 3, mrfz: 5, dtdf: 0, yhd: 'C', xxda: 'A', sfzq: false, yhsj: 40, yjzt: '已阅' },
  { id: 4, stid: 'ST004', stpx: 4, mrfz: 5, dtdf: 5, yhd: 'D', xxda: 'D', sfzq: true, yhsj: 20, yjzt: '已阅' },
  { id: 5, stid: 'ST005', stpx: 5, mrfz: 10, dtdf: 8, yhd: 'AB', xxda: 'AB', sfzq: true, yhsj: 60, yjzt: '已阅' },
  { id: 6, stid: 'ST006', stpx: 6, mrfz: 10, dtdf: 7, yhd: 'AC', xxda: 'AB', sfzq: false, yhsj: 75, yjzt: '已阅' }
])

// ============ 导出 ============
const handleExport = () => {
  ElMessage.loading({ message: '正在导出...', duration: 1500 })
  setTimeout(() => {
    ElMessage.success('导出成功')
  }, 1500)
}

// ============ 批量阅卷 ============
const batchMarkDialogVisible = ref(false)
const batchMarkForm = reactive({
  dtdf: null,
  yjpy: '',
  yjzt: '已阅'
})

const openBatchMarkDialog = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请勾选一条或多条待阅/阅卷中的数据')
    return
  }
  if (!canBatchMark.value) {
    ElMessage.warning('只能批量阅卷状态为待阅或阅卷中的数据')
    return
  }
  batchMarkForm.dtdf = null
  batchMarkForm.yjpy = ''
  batchMarkForm.yjzt = '已阅'
  batchMarkDialogVisible.value = true
}

const handleBatchMarkSubmit = () => {
  if (!batchMarkForm.dtdf) {
    ElMessage.warning('请设置大题得分')
    return
  }
  selectedRows.value.forEach(row => {
    const idx = mockDataList.value.findIndex(item => item.id === row.id)
    if (idx !== -1) {
      mockDataList.value[idx].yjzt = batchMarkForm.yjzt
      mockDataList.value[idx].yjpy = batchMarkForm.yjpy
      mockDataList.value[idx].yjsj = new Date().toISOString().replace('T', ' ').substring(0, 19)
      mockDataList.value[idx].dqfz = batchMarkForm.dtdf
      mockDataList.value[idx].sfjg = batchMarkForm.dtdf >= mockDataList.value[idx].jgfz
    }
  })
  batchMarkDialogVisible.value = false
  ElMessage.success('批量阅卷完成')
}

// ============ 关联详情跳转（mock） ============
const openUserDetail = (row) => {
  ElMessage.info(`打开考生详情：${row.ksmc || getStudentName(row.ksid)}`)
}

const openPaperDetail = (row) => {
  ElMessage.info(`打开试卷详情：${row.sjmc || getPaperName(row.title)}`)
}

const openRoomDetail = (row) => {
  ElMessage.info(`打开考场详情：${row.kcmc || getRoomName(row.kcid)}`)
}

// ============ 高级查询抽屉 ============
const advancedDrawerVisible = ref(false)

// ============ 弹窗关闭统一刷新 ============
const handleDialogClose = () => {
  // 弹窗关闭后重新加载数据（mock 场景下刷新列表和状态计数）
  updateStatusCounts()
  handleQuery()
  // 在实际场景中会调用 getList()
  console.log('弹窗关闭，刷新列表数据')
}

// ============ 初始化 ============
onMounted(() => {
  mockDataList.value = generateMockData()
  updateStatusCounts()
})

onUnmounted(() => {
  stopDrag()
})
</script>

<style scoped>
.page-container {
  display: flex;
  width: 100%;
  height: 100%;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
  overflow: hidden;
}

/* 左侧面板 */
.left-panel {
  flex-shrink: 0;
  min-width: 200px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  padding: 16px 12px;
  overflow-y: auto;
  transition: width 0.1s ease;
}

.tree-header {
  margin-bottom: 16px;
}

.tree-title {
  font-size: 20px;
  font-weight: 700;
  color: #1d2129;
  letter-spacing: 1px;
}

.tree-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tree-node {
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 12px 14px;
  cursor: pointer;
  transition: all 0.25s ease;
  background: #fff;
}

.tree-node:hover {
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.12);
  transform: translateY(-1px);
}

.tree-node.active {
  background: linear-gradient(135deg, #e0f3ff, #cce8ff);
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.25);
}

.root-node {
  border-left: 4px solid #409eff;
}

.child-node {
  border-left: 4px solid #a0cfff;
}

.child-node.active {
  border-left-color: #409eff;
}

.node-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.node-label {
  font-size: 14px;
  color: #333;
  font-weight: 500;
}

.node-badge {
  background: #409eff;
  color: #fff;
  border-radius: 12px;
  padding: 2px 10px;
  font-size: 12px;
  font-weight: 600;
  min-width: 28px;
  text-align: center;
}

.root-node .node-badge {
  background: #409eff;
}

.child-node .node-badge {
  background: #909399;
}

.child-node.active .node-badge {
  background: #409eff;
}

/* 拖拽手柄 */
.drag-handle {
  flex-shrink: 0;
  width: 6px;
  cursor: col-resize;
  background: #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  transition: background 0.2s;
}

.drag-handle:hover {
  background: #c0c4cc;
}

.drag-line {
  width: 2px;
  height: 40px;
  background: #b0b3b8;
  border-radius: 1px;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 16px;
  overflow: hidden;
}

/* 查询区域 */
.query-area {
  background: #fff;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.query-row {
  margin-bottom: 10px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.query-form .el-form-item {
  margin-right: 8px;
  margin-bottom: 0;
}

.btn-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.btn-row .el-button {
  margin-left: 0;
}

/* 表格区域 */
.table-area {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 12px 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.table-area .el-table {
  flex: 1;
  min-height: 0;
}

.score-text {
  font-weight: 600;
  color: #409eff;
}

.pagination-area {
  padding-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 详情弹窗 */
.detail-container {
  overflow-y: auto;
  scrollbar-width: thin;
}

.detail-tabs {
  margin-top: 20px;
}

/* 高级查询抽屉 */
.range-input-group {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.range-separator {
  color: #909399;
  font-size: 13px;
  white-space: nowrap;
}

/* 批量阅卷 */
.selected-tag {
  margin-right: 8px;
  margin-bottom: 4px;
}

/* 滚动条样式 */
.detail-container::-webkit-scrollbar,
.tree-body::-webkit-scrollbar {
  width: 4px;
}

.detail-container::-webkit-scrollbar-thumb,
.tree-body::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 2px;
}

.detail-container::-webkit-scrollbar-track,
.tree-body::-webkit-scrollbar-track {
  background: transparent;
}
</style>


















































































































































































































































































































































































































































































































