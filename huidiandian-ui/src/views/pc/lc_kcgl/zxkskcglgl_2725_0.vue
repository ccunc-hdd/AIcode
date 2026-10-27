<template>
  <div class="app-container">
    <!-- SEO -->
    <title>在线考试考场 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,考场管理,考试类型,考场分配,答卷记录">
    <meta name="description" content="在线考试考场管理页面，用于维护考场基础信息，包括考场名称、考试形式、考场地址、容量、考试时间范围、监考人员、防作弊设置和考场状态，支持考场新增、修改、停用、复制及考场分配等操作。">

    <div class="page-layout">
      <!-- 左侧区域：考试类型数据字典节点树 -->
      <div class="left-panel">
        <!-- LC_DYNAMIC_START: tree_lc_kcgl_category -->
        <div class="tree-card" data-lc-type="tree" data-lc-category-type="lc_kcgl_category_id" data-lc-desc="考试类型数据字典节点树">
          <div class="tree-header">
            <i class="el-icon-folder-opened"></i>
            <span>考试类型</span>
          </div>
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="id"
            default-expand-all
            highlight-current
            :expand-on-click-node="false"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <span class="tree-node-card" :class="{ 'active-node': currentNodeId === data.id }">
                <i :class="data.id === 'all' ? 'el-icon-menu' : 'el-icon-document'"></i>
                <span>{{ data.label }}</span>
              </span>
            </template>
          </el-tree>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧区域 -->
      <div class="right-panel">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_lc_kcgl -->
        <div class="query-section" data-lc-type="query" data-lc-desc="在线考试考场查询过滤">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item label="考场名称" prop="title">
              <el-input v-model="queryParams.title" placeholder="请输入考场名称" clearable style="width: 180px;" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="考试类型" prop="category_id">
              <el-select v-model="queryParams.category_id" placeholder="请选择考试类型" clearable style="width: 160px;">
                <el-option label="全部" :value="null" />
                <el-option v-for="c in categoryOptions" :key="c.id" :label="c.label" :value="c.label" />
              </el-select>
            </el-form-item>
            <el-form-item label="考场编号" prop="kcbh">
              <el-input v-model="queryParams.kcbh" placeholder="请输入考场编号" clearable style="width: 160px;" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="是否启用" prop="sfqy">
              <el-select v-model="queryParams.sfqy" placeholder="请选择是否启用" clearable style="width: 150px;">
                <el-option label="全部" :value="null" />
                <el-option label="启用" :value="1" />
                <el-option label="停用" :value="0" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-bar">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button icon="el-icon-s-operation" @click="openAdvancedDrawer">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="warning" icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button icon="el-icon-upload2" @click="openImportDialog">导入</el-button>
          <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
          <el-button type="success" icon="el-icon-check" :disabled="selectedRows.length === 0" @click="handleBatchEnable">启用</el-button>
          <el-button type="danger" icon="el-icon-close" :disabled="selectedRows.length === 0" @click="handleBatchDisable">停用</el-button>
          <el-button type="primary" icon="el-icon-s-grid" :disabled="selectedRows.length !== 1" @click="handleRoomAllocation">考场分配</el-button>
        </div>

        <!-- 数据分页列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_kcgl -->
        <div class="table-section" data-lc-type="table" data-lc-table="lc_kcgl" data-lc-desc="在线考试考场管理列表">
          <el-table
            ref="tableRef"
            :data="dataList"
            v-loading="loading"
            style="width: 100%"
            @selection-change="handleSelectionChange"
            @row-click="handleRowClick"
            :row-key="(row) => row.id"
          >
            <el-table-column type="selection" width="45" align="center" reserve-selection />
            <el-table-column type="index" label="序号" width="60" align="center" />
            <el-table-column label="考场名称" min-width="200">
              <template #default="{ row }">
                <el-link type="primary" @click.stop="handleViewRow(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="kcbh" label="考场编号" width="130" align="center" />
            <el-table-column prop="category_id" label="考试类型" width="120" align="center" />
            <el-table-column prop="kssj" label="开始时间" width="160" align="center">
              <template #default="{ row }">{{ formatDateTime(row.kssj) }}</template>
            </el-table-column>
            <el-table-column prop="jssj" label="结束时间" width="160" align="center">
              <template #default="{ row }">{{ formatDateTime(row.jssj) }}</template>
            </el-table-column>
            <el-table-column prop="kssc" label="考试时长(分钟)" width="120" align="center" />
          </el-table>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页 -->
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      :size="480"
      destroy-on-close
      @close="handleAdvancedDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_lc_kcgl_advanced -->
      <div class="advanced-query" data-lc-type="query" data-lc-desc="在线考试考场高级查询">
        <el-form ref="advancedFormRef" :model="advancedParams" label-width="110px">
          <el-form-item label="考场名称" prop="title">
            <el-input v-model="advancedParams.title" placeholder="请输入考场名称" clearable />
          </el-form-item>
          <el-form-item label="考场编号" prop="kcbh">
            <el-input v-model="advancedParams.kcbh" placeholder="请输入考场编号" clearable />
          </el-form-item>
          <el-form-item label="考试类型" prop="category_id">
            <el-select v-model="advancedParams.category_id" placeholder="请选择考试类型" clearable style="width: 100%;">
              <el-option v-for="c in categoryOptions" :key="c.id" :label="c.label" :value="c.label" />
            </el-select>
          </el-form-item>
          <el-form-item label="开始时间" prop="kssj">
            <el-date-picker v-model="advancedParams.kssj" type="datetime" placeholder="请选择开始时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="结束时间" prop="jssj">
            <el-date-picker v-model="advancedParams.jssj" type="datetime" placeholder="请选择结束时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="考试时长(分)" prop="kssc">
            <el-input-number v-model="advancedParams.kssc" :min="0" :max="720" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="及格分数" prop="jgfz">
            <el-input-number v-model="advancedParams.jgfz" :min="0" :max="100" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="总分" prop="zgfz">
            <el-input-number v-model="advancedParams.zgfz" :min="0" :max="500" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="参考次数" prop="cjcs">
            <el-input-number v-model="advancedParams.cjcs" :min="0" :max="99" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="是否监考" prop="sfjk">
            <el-select v-model="advancedParams.sfjk" placeholder="请选择是否监考" clearable style="width: 100%;">
              <el-option label="监考" :value="1" />
              <el-option label="不监考" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="显示答案" prop="sfxsda">
            <el-select v-model="advancedParams.sfxsda" placeholder="请选择是否显示答案" clearable style="width: 100%;">
              <el-option label="显示" :value="1" />
              <el-option label="不显示" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否启用" prop="sfqy">
            <el-select v-model="advancedParams.sfqy" placeholder="请选择是否启用" clearable style="width: 100%;">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </el-form>
        <div class="advanced-actions">
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleAdvancedReset">重置</el-button>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入考场数据"
      width="500px"
      destroy-on-close
      :close-on-click-modal="false"
      @close="handleImportDialogClose"
    >
      <div class="import-content">
        <div class="import-template">
          <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">下载导入模板</el-button>
          <span class="template-tip">请先下载模板，按格式填写后上传</span>
        </div>
        <el-upload
          ref="uploadRef"
          :action="importUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-exceed="handleExceed"
          drag
          style="margin-top: 16px;"
        >
          <i class="el-icon-upload"></i>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持xlsx/xls格式文件，单次上传1个文件</div>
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
import { ref, reactive, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const router = useRouter();

// ============ 常量与数据 ============
const tableName = 'lc_kcgl';
const importUrl = `/lowCode/data/${tableName}/import`;

// 左侧树数据 + 考试类型选项（category_id 实际存中文值，value 用 label）
const treeData = ref([]);
const categoryOptions = ref([]);
const treeProps = { label: 'label', children: 'children' };
const treeRef = ref(null);
const currentNodeId = ref('all');

// ============ 查询参数 ============
const queryParams = reactive({
  title: '',
  category_id: null,
  kcbh: '',
  sfqy: null,
  pageNum: 1,
  pageSize: 10
});

const advancedParams = reactive({
  title: '',
  kcbh: '',
  category_id: null,
  kssj: null,
  jssj: null,
  kssc: null,
  jgfz: null,
  zgfz: null,
  cjcs: null,
  sfjk: null,
  sfxsda: null,
  sfqy: null
});

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);
const tableRef = ref(null);

// ============ 高级查询抽屉 ============
const advancedDrawerVisible = ref(false);
const advancedFormRef = ref(null);

// ============ 导入弹窗 ============
const importDialogVisible = ref(false);
const importLoading = ref(false);
const importFile = ref(null);
const uploadRef = ref(null);
const uploadHeaders = { Authorization: `Bearer ${localStorage.getItem('token') || ''}` };

// ============ 辅助方法 ============
const formatDateTime = (val) => (val ? String(val).replace('T', ' ').slice(0, 19) : '--');

// ============ 考试类型字典树加载 ============
const loadCategoryTree = async () => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: 'lc_kcgl_category_id' }
    });
    if (res.code === 200 && res.data) {
      const data = Array.isArray(res.data) ? res.data : [];
      // 过滤「分类1/分类2/考试类型分类」等结构节点，仅保留正式考试/模拟考试/练习模式/竞赛模式
      const examTypes = data.filter((n) => n && n.label && !/分类/.test(n.label));
      categoryOptions.value = examTypes;
      treeData.value = [
        {
          id: 'all',
          label: '全部考试类型',
          children: examTypes.map((n) => ({ id: n.id, label: n.label }))
        }
      ];
    }
  } catch (e) {
    // 树加载失败不阻断列表展示
  }
};

// ============ 列表加载 ============
const getList = async () => {
  loading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/api_zxkskcglgl_list',
      method: 'post',
      data: {
        title: queryParams.title || null,
        kcbh: queryParams.kcbh || null,
        category_id: queryParams.category_id || null,
        sfqy: queryParams.sfqy,
        sfjk: advancedParams.sfjk,
        sfxsda: advancedParams.sfxsda,
        kssc: advancedParams.kssc,
        jgfz: advancedParams.jgfz,
        zgfz: advancedParams.zgfz,
        cjcs: advancedParams.cjcs,
        kssj: advancedParams.kssj,
        jssj: advancedParams.jssj,
        pageNum: queryParams.pageNum,
        pageSize: queryParams.pageSize
      }
    });
    if (res.code === 200) {
      const d = res.data;
      if (d && typeof d === 'object' && Array.isArray(d.rows)) {
        total.value = d.total || 0;
        dataList.value = d.rows;
      } else if (Array.isArray(d)) {
        total.value = d.length;
        dataList.value = d;
      } else {
        total.value = 0;
        dataList.value = [];
      }
    }
  } finally {
    loading.value = false;
  }
};

// ============ 树节点点击 ============
const handleTreeNodeClick = (data) => {
  if (data.id === 'all') {
    currentNodeId.value = 'all';
    queryParams.category_id = null;
  } else {
    currentNodeId.value = data.id;
    queryParams.category_id = data.label;
  }
  queryParams.pageNum = 1;
  getList();
};

// ============ 查询与重置 ============
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.category_id = null;
  queryParams.kcbh = '';
  queryParams.sfqy = null;
  queryParams.pageNum = 1;
  Object.assign(advancedParams, {
    title: '',
    kcbh: '',
    category_id: null,
    kssj: null,
    jssj: null,
    kssc: null,
    jgfz: null,
    zgfz: null,
    cjcs: null,
    sfjk: null,
    sfxsda: null,
    sfqy: null
  });
  currentNodeId.value = 'all';
  if (treeRef.value) {
    treeRef.value.setCurrentKey('all');
  }
  getList();
};

// ============ 高级查询 ============
const openAdvancedDrawer = () => {
  advancedDrawerVisible.value = true;
};

const handleAdvancedDrawerClose = () => {
  getList();
};

const handleAdvancedQuery = () => {
  queryParams.title = advancedParams.title || '';
  queryParams.kcbh = advancedParams.kcbh || '';
  queryParams.category_id = advancedParams.category_id || null;
  queryParams.sfqy = advancedParams.sfqy !== null && advancedParams.sfqy !== undefined ? advancedParams.sfqy : null;
  queryParams.pageNum = 1;
  advancedDrawerVisible.value = false;
  getList();
};

const handleAdvancedReset = () => {
  Object.assign(advancedParams, {
    title: '',
    kcbh: '',
    category_id: null,
    kssj: null,
    jssj: null,
    kssc: null,
    jgfz: null,
    zgfz: null,
    cjcs: null,
    sfjk: null,
    sfxsda: null,
    sfqy: null
  });
};

// ============ 表格选择 ============
const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
};

const handleRowClick = () => {
  // 点击行时也可以切换选择
};

// ============ 添加/修改/查看（跳转详情页） ============
const handleAdd = () => {
  router.push({ path: '/dynamic/lc_kcgl/zxkskcglxqy_2725_1', query: { mode: 'add' } });
};

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条考场数据');
    return;
  }
  const row = selectedRows.value[0];
  router.push({ path: '/dynamic/lc_kcgl/zxkskcglxqy_2725_1', query: { mode: 'edit', id: row.id } });
};

const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条考场数据');
    return;
  }
  handleViewRow(selectedRows.value[0]);
};

const handleViewRow = (row) => {
  router.push({ path: '/dynamic/lc_kcgl/zxkskcglxqy_2725_1', query: { mode: 'view', id: row.id } });
};

// ============ 批量启用/停用 ============
const handleBatchEnable = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要启用的考场');
    return;
  }
  try {
    await ElMessageBox.confirm(`确认启用选中的 ${selectedRows.value.length} 个考场？`, '批量启用', { type: 'warning' });
    const body = selectedRows.value.map((r) => ({ id: r.id, sfqy: '1' }));
    await request({ url: `/lowCode/data/${tableName}/batch`, method: 'put', data: body });
    ElMessage.success('启用成功');
    getList();
  } catch (err) {
    // 用户取消或失败
  }
};

const handleBatchDisable = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请选择要停用的考场');
    return;
  }
  try {
    await ElMessageBox.confirm(`确认停用选中的 ${selectedRows.value.length} 个考场？`, '批量停用', { type: 'warning' });
    const body = selectedRows.value.map((r) => ({ id: r.id, sfqy: '0' }));
    await request({ url: `/lowCode/data/${tableName}/batch`, method: 'put', data: body });
    ElMessage.success('停用成功');
    getList();
  } catch (err) {
    // 用户取消或失败
  }
};

// ============ 考场分配跳转 ============
const handleRoomAllocation = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条考场数据');
    return;
  }
  const row = selectedRows.value[0];
  // 跳转至考场分配工作台(kcfpgzt_7187_0)，并按考场ID筛选
  router.push({
    path: '/dynamic/347962374285824000/kcfpgzt_7187_0',
    query: { id: row.id }
  });
};

// ============ 导入 ============
const openImportDialog = () => {
  importDialogVisible.value = true;
  importFile.value = null;
};

const handleImportDialogClose = () => {
  getList();
};

const handleDownloadTemplate = () => {
  window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

const handleFileChange = (file) => {
  importFile.value = file.raw || null;
};

const handleExceed = () => {
  ElMessage.warning('只能上传1个文件，请先移除已有文件');
};

const handleImportSubmit = async () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  try {
    const formData = new FormData();
    formData.append('file', importFile.value);
    await request({
      url: `/lowCode/data/${tableName}/import`,
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    ElMessage.success('导入成功');
    importLoading.value = false;
    importDialogVisible.value = false;
    getList();
  } catch (err) {
    importLoading.value = false;
    ElMessage.error('导入失败，请检查文件格式');
  }
};

// ============ 导出 ============
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.kcbh) params.append('kcbh', queryParams.kcbh);
  if (queryParams.category_id) params.append('category_id', queryParams.category_id);
  if (queryParams.sfqy !== null && queryParams.sfqy !== undefined) params.append('sfqy', queryParams.sfqy);
  const queryString = params.toString();
  const url = queryString ? `/lowCode/data/${tableName}/export?${queryString}` : `/lowCode/data/${tableName}/export`;
  window.open(url, '_blank');
  ElMessage.success('导出任务已提交，请查看下载');
};

// ============ 生命周期 ============
onMounted(() => {
  loadCategoryTree();
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  min-height: calc(100vh - 80px);
  background: #f5f7fa;
}

/* 页面布局 */
.page-layout {
  display: flex;
  gap: 16px;
  height: 100%;
}

/* 左侧面板 */
.left-panel {
  flex: 0 0 220px;
  max-width: 220px;
  min-width: 180px;
}

.tree-card {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 4px 8px;
  overflow: hidden;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 8px 8px;
  font-weight: 600;
  color: #303133;
  border-bottom: 2px solid #e4e7ed;
  margin-bottom: 8px;
}

.tree-header i {
  color: #409eff;
  font-size: 18px;
}

.tree-card :deep(.el-tree) {
  background: transparent;
}

.tree-card :deep(.el-tree-node__content) {
  height: 40px;
  border-radius: 6px;
  margin: 3px 4px;
  border: 1px solid transparent;
  transition: all 0.2s;
}

.tree-card :deep(.el-tree-node__content:hover) {
  background: #ecf5ff;
  border-color: #d9ecff;
}

.tree-card :deep(.el-tree-node__content.active-node) {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  width: 100%;
  padding: 0 4px;
}

.tree-node-card i {
  font-size: 15px;
}

.active-node .tree-node-card {
  color: #fff;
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
.query-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px 0;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.query-form :deep(.el-form-item) {
  margin-bottom: 16px;
  margin-right: 16px;
}

.query-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: #606266;
}

/* 操作按钮区域 */
.action-bar {
  background: #fff;
  border-radius: 8px;
  padding: 12px 20px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.action-bar .el-button {
  margin-left: 0;
}

/* 表格区域 */
.table-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px 20px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  flex: 1;
  overflow: auto;
  scrollbar-width: thin;
}

.table-section :deep(.el-table) {
  border-radius: 6px;
}

.table-section :deep(.el-table th) {
  background: #f5f7fa;
  font-weight: 600;
  color: #303133;
}

.table-section :deep(.el-table .el-link) {
  font-weight: 500;
}

/* 分页 */
.pagination-container {
  background: #fff;
  border-radius: 8px;
  padding: 12px 20px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  justify-content: flex-end;
}

/* 高级查询 */
.advanced-query {
  padding: 8px 4px;
}

.advanced-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

/* 导入弹窗 */
.import-content {
  padding: 8px 0;
}

.import-template {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 6px;
}

.template-tip {
  color: #909399;
  font-size: 13px;
}

/* 响应式 */
@media (max-width: 1200px) {
  .left-panel {
    flex: 0 0 180px;
    max-width: 180px;
  }
}
</style>
