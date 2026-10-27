<template>
  <title>试题设计制作工作台 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,试题管理,题库,试题分类,试题设计">
  <meta name="description" content="在线考试管理子系统中的试题设计制作工作台，提供题库分类树维护与试题管理功能，支持试题新增、修改、删除及多条件查询，联动刷新试题列表。">
  <div class="app-container">
    <div class="workbench-container">
      <!-- LC_DYNAMIC_START: tree_lc_stgl_category -->
      <div class="left-panel" data-lc-type="tree" data-lc-category-type="lc_stgl_category_id" data-lc-desc="题库目录树">
        <div class="panel-header">
          <span class="panel-title"><i class="el-icon-folder-opened"></i> 题库目录</span>
          <el-button type="primary" size="small" @click="handleAddRoot">新增根节点</el-button>
        </div>
        <el-tree
          ref="treeRef"
          :data="categoryTree"
          :props="treeProps"
          node-key="id"
          highlight-current
          default-expand-all
          class="category-tree"
          @node-click="handleTreeNodeClick"
        >
          <template #default="{ node, data }">
            <div class="custom-tree-node">
              <span class="node-label">{{ node.label }}</span>
              <span class="tree-actions">
                <el-icon @click.stop="handleAddChild(data)" title="添加下级"><Plus /></el-icon>
                <el-icon @click.stop="handleEditNode(data)" title="修改"><Edit /></el-icon>
                <el-icon @click.stop="handleDeleteNode(data)" title="删除"><Delete /></el-icon>
              </span>
            </div>
          </template>
        </el-tree>
      </div>
      <!-- LC_DYNAMIC_END -->

      <div class="right-panel">
        <!-- LC_DYNAMIC_START: query_lc_stgl -->
        <div class="query-area" data-lc-type="query" data-lc-desc="试题管理查询区">
          <el-form :inline="true" :model="queryParams" class="query-form">
            <el-form-item prop="title">
              <el-input v-model="queryParams.title" placeholder="请输入试题名称" clearable />
            </el-form-item>
            <el-form-item prop="stlx">
              <el-select v-model="queryParams.stlx" placeholder="请选择试题类型" clearable style="width: 160px;">
                <el-option v-for="item in stlxOptions" :key="item.id" :label="item.label" :value="item.label" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
              <el-button @click="showAdvanced = true">高级查询</el-button>
              <el-button type="success" @click="handleAdd">添加</el-button>
              <el-button type="warning" @click="handleEdit">修改</el-button>
              <el-button type="danger" @click="handleDeleteBatch">删除</el-button>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: table_lc_stgl -->
        <el-table
          :data="dataList"
          border
          stripe
          v-loading="loading"
          style="width: 100%"
          height="calc(100vh - 230px)"
          data-lc-type="table"
          data-lc-table="lc_stgl"
          data-lc-desc="试题管理列表"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" />
          <el-table-column label="试题名称" prop="title">
            <template #default="{ row }">
              <el-link type="primary" @click="handleView(row)">{{ row.title || '--' }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="stbh" label="试题编号" width="120">
            <template #default="{ row }">{{ row.stbh || '--' }}</template>
          </el-table-column>
          <el-table-column label="试题类型" width="100">
            <template #default="{ row }">{{ row.stlx || '--' }}</template>
          </el-table-column>
          <el-table-column label="难度等级" width="100">
            <template #default="{ row }">{{ row.nddj || '--' }}</template>
          </el-table-column>
          <el-table-column prop="sjfs" label="建议分数" width="100">
            <template #default="{ row }">{{ row.sjfs ?? '--' }}</template>
          </el-table-column>
          <el-table-column prop="sfqy" label="是否启用" width="100">
            <template #default="{ row }">
              <el-tag :type="isTrue(row.sfqy) ? 'success' : 'danger'">{{ isTrue(row.sfqy) ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <el-pagination
          class="pagination"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvanced" title="高级查询" size="400px" @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: query_lc_stgl_advanced -->
      <el-form :model="advancedParams" label-width="100px" data-lc-type="query" data-lc-desc="高级查询表单">
        <el-form-item label="试题名称" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入试题名称" />
        </el-form-item>
        <el-form-item label="试题编号" prop="stbh">
          <el-input v-model="advancedParams.stbh" placeholder="请输入试题编号" />
        </el-form-item>
        <el-form-item label="试题类型" prop="stlx">
          <el-select v-model="advancedParams.stlx" clearable placeholder="请选择试题类型" style="width:100%">
            <el-option v-for="item in stlxOptions" :key="item.id" :label="item.label" :value="item.label" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度等级" prop="nddj">
          <el-select v-model="advancedParams.nddj" clearable placeholder="请选择难度等级" style="width:100%">
            <el-option v-for="item in nddjOptions" :key="item.id" :label="item.label" :value="item.label" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用" prop="sfqy">
          <el-select v-model="advancedParams.sfqy" clearable placeholder="请选择状态" style="width:100%">
            <el-option label="启用" value="1" />
            <el-option label="停用" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="试题分类" prop="category_id">
          <el-tree-select
            v-model="advancedParams.category_id"
            :data="categoryTree"
            :props="treeProps"
            check-strictly
            clearable
            style="width:100%"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
          <el-button @click="resetAdvanced">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 分类维护弹窗 -->
    <el-dialog v-model="categoryDialogVisible" :title="categoryDialogTitle" width="500px" destroy-on-close @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: form_sys_category_tree -->
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="100px"
               data-lc-type="form" data-lc-table="sys_category_tree" data-lc-desc="题库分类维护表单">
        <el-form-item label="节点名称" prop="node_name">
          <el-input v-model="categoryForm.node_name" placeholder="请输入节点名称" />
        </el-form-item>
        <el-form-item label="显示顺序" prop="order_num">
          <el-input-number v-model="categoryForm.order_num" :min="0" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCategoryForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Edit, Delete } from '@element-plus/icons-vue';
import request from '@/utils/request';

const router = useRouter();

// 本模块数据详情页（添加/修改/查看统一跳转，form_nav.data_detail）
const dataDetailRoute = '/dynamic/lc_stgl/stglxqy_6371_1';

// 子应用前缀
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`;
  return path;
};

const tableName = 'lc_stgl';

// 树相关
const treeRef = ref(null);
const categoryTree = ref([]);
const treeProps = { label: 'label', value: 'label', children: 'children' };
// 分类字典根节点 id（「试题分类」），用于「新增根节点」的 parent_id
const categoryRootId = ref('0');

// 查询参数
const queryParams = reactive({
  title: '',
  stbh: '',
  stlx: '',
  nddj: '',
  sfqy: '',
  category_id: ''
});
const advancedParams = reactive({
  title: '',
  stbh: '',
  stlx: '',
  nddj: '',
  sfqy: '',
  category_id: ''
});

// 列表数据
const dataList = ref([]);
const pageNum = ref(1);
const pageSize = ref(10);
const total = ref(0);
const selectedRows = ref([]);
const loading = ref(false);

const showAdvanced = ref(false);
const categoryDialogVisible = ref(false);
const categoryDialogTitle = ref('');
const categoryForm = reactive({ id: null, parent_id: '0', node_name: '', order_num: 0 });
const categoryFormRef = ref(null);
const categoryRules = {
  node_name: [{ required: true, message: '请输入节点名称', trigger: 'blur' }]
};

// 选项数据（动态加载）
const stlxOptions = ref([]);
const nddjOptions = ref([]);

// 布尔兼容（sfqy 存 '1'/'0'/'' 字符串）
const isTrue = (val) => val === true || val === 1 || val === '1';

// 加载分类树
const loadCategoryTree = async () => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_stgl_category_id' }
  });
  if (res.code === 200) {
    const data = res.data || [];
    categoryTree.value = data;
    if (data.length > 0 && data[0].parentId) {
      categoryRootId.value = data[0].parentId;
    }
  }
};

// 加载试题类型 / 难度等级选项
const loadOptions = async () => {
  const [stlxRes, nddjRes] = await Promise.all([
    request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_stgl_stlx' } }),
    request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_stgl_nddj' } })
  ]);
  if (stlxRes.code === 200) stlxOptions.value = stlxRes.data || [];
  if (nddjRes.code === 200) nddjOptions.value = nddjRes.data || [];
};

// 加载列表
const loadList = async () => {
  loading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/stsjzzgzt_list',
      method: 'post',
      data: {
        title: queryParams.title,
        stbh: queryParams.stbh,
        stlx: queryParams.stlx,
        nddj: queryParams.nddj,
        sfqy: queryParams.sfqy,
        category_id: queryParams.category_id,
        pageNum: pageNum.value,
        pageSize: pageSize.value
      }
    });
    if (res.code === 200) {
      const data = res.data || {};
      if (Array.isArray(data)) {
        dataList.value = data;
        total.value = data.length;
      } else {
        dataList.value = data.rows || [];
        total.value = data.total || 0;
      }
    }
  } finally {
    loading.value = false;
  }
};

// 查询
const handleQuery = () => {
  pageNum.value = 1;
  loadList();
};

// 重置查询
const resetQuery = () => {
  queryParams.title = '';
  queryParams.stbh = '';
  queryParams.stlx = '';
  queryParams.nddj = '';
  queryParams.sfqy = '';
  queryParams.category_id = '';
  pageNum.value = 1;
  loadList();
};

// 高级查询
const handleAdvancedQuery = () => {
  Object.assign(queryParams, advancedParams);
  pageNum.value = 1;
  loadList();
  showAdvanced.value = false;
};

// 重置高级查询
const resetAdvanced = () => {
  advancedParams.title = '';
  advancedParams.stbh = '';
  advancedParams.stlx = '';
  advancedParams.nddj = '';
  advancedParams.sfqy = '';
  advancedParams.category_id = '';
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  queryParams.category_id = data.label;
  pageNum.value = 1;
  loadList();
};

// 添加试题
const handleAdd = () => {
  router.push(getRoutePath(dataDetailRoute + '?mode=add'));
};

// 修改试题
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录进行修改');
    return;
  }
  const row = selectedRows.value[0];
  router.push(getRoutePath(dataDetailRoute + '?id=' + row.id + '&mode=edit'));
};

// 查看试题详情
const handleView = (row) => {
  router.push(getRoutePath(dataDetailRoute + '?id=' + row.id + '&mode=view'));
};

// 批量删除
const handleDeleteBatch = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少选择一条记录');
    return;
  }
  try {
    await ElMessageBox.confirm('确认删除所选试题吗？删除后同步逻辑删除关联选项。', '提示', { type: 'warning' });
    const ids = selectedRows.value.map(item => item.id).join(',');
    await request({ url: '/lowCode/data/' + tableName + '/' + ids, method: 'delete' });
    selectedRows.value = [];
    ElMessage.success('删除成功');
    loadList();
  } catch (e) {
    // 取消删除
  }
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 分页
const handleSizeChange = (val) => {
  pageSize.value = val;
  loadList();
};
const handleCurrentChange = (val) => {
  pageNum.value = val;
  loadList();
};

// 分类树维护操作
const handleAddRoot = () => {
  categoryForm.id = null;
  categoryForm.parent_id = categoryRootId.value;
  categoryForm.node_name = '';
  categoryForm.order_num = 0;
  categoryDialogTitle.value = '新增根节点';
  categoryDialogVisible.value = true;
};

const handleAddChild = (data) => {
  categoryForm.id = null;
  categoryForm.parent_id = data.id;
  categoryForm.node_name = '';
  categoryForm.order_num = 0;
  categoryDialogTitle.value = `添加下级节点（父节点：${data.label}）`;
  categoryDialogVisible.value = true;
};

const handleEditNode = (data) => {
  categoryForm.id = data.id;
  categoryForm.parent_id = data.parentId;
  categoryForm.node_name = data.label;
  categoryForm.order_num = data.sort || 0;
  categoryDialogTitle.value = '修改节点';
  categoryDialogVisible.value = true;
};

const hasChildren = (node) => node.children && node.children.length > 0;

// 校验分类下是否存在有效试题（复用列表数据服务）
const hasQuestions = async (categoryId) => {
  const res = await request({
    url: '/api/lc/data-service/stsjzzgzt_list',
    method: 'post',
    data: { category_id: categoryId, pageNum: 1, pageSize: 1 }
  });
  if (res.code === 200) {
    const data = res.data || {};
    const count = Array.isArray(data) ? data.length : (data.total || 0);
    return Number(count) > 0;
  }
  return false;
};

const handleDeleteNode = async (data) => {
  if (hasChildren(data)) {
    ElMessage.warning('该节点下存在下级节点，不能删除');
    return;
  }
  if (await hasQuestions(data.label)) {
    ElMessage.warning('该分类下存在有效试题，不能删除');
    return;
  }
  try {
    await ElMessageBox.confirm(`确认删除节点“${data.label}”吗？`, '提示', { type: 'warning' });
    await request({ url: '/system/categoryTree/' + data.id, method: 'delete' });
    ElMessage.success('删除成功');
    loadCategoryTree();
    loadList();
  } catch (e) {
    // 取消删除
  }
};

const submitCategoryForm = async () => {
  try {
    await categoryFormRef.value.validate();
  } catch (e) {
    return;
  }
  const payload = {
    nodeName: categoryForm.node_name,
    categoryType: 'lc_stgl_category_id',
    parentId: categoryForm.parent_id,
    orderNum: categoryForm.order_num
  };
  try {
    if (categoryForm.id) {
      payload.id = categoryForm.id;
      await request({ url: '/system/categoryTree', method: 'put', data: payload });
    } else {
      await request({ url: '/system/categoryTree', method: 'post', data: payload });
    }
    ElMessage.success('保存成功');
    categoryDialogVisible.value = false;
    loadCategoryTree();
    loadList();
  } catch (e) {
    // request 拦截器已统一提示
  }
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  loadList();
  loadCategoryTree();
};

onMounted(() => {
  loadCategoryTree();
  loadOptions();
  loadList();
});
</script>

<style scoped>
.app-container {
  height: 100vh;
  padding: 0;
  margin: 0;
  box-sizing: border-box;
}
.workbench-container {
  display: flex;
  height: 100%;
}
.left-panel {
  width: 25%;
  min-width: 280px;
  border-right: 1px solid #e0e0e0;
  padding: 16px;
  overflow-y: auto;
  background: #fafafa;
}
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  background: #fff;
}
.query-area {
  margin-bottom: 16px;
}
.query-form .el-form-item {
  margin-bottom: 0;
  margin-right: 12px;
}
.pagination {
  margin-top: 16px;
  text-align: right;
}
.category-tree {
  background: transparent;
}
.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  padding-right: 8px;
}
.tree-actions {
  opacity: 0;
  display: flex;
  gap: 8px;
}
.custom-tree-node:hover .tree-actions {
  opacity: 1;
}
.tree-actions .el-icon {
  cursor: pointer;
  color: #409EFF;
}
.tree-actions .el-icon:hover {
  color: #66b1ff;
}
</style>
