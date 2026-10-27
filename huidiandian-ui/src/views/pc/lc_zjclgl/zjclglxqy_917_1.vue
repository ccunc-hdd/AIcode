<template>
  <title>组卷策略管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="组卷策略,在线考试,试卷管理,抽题规则,难度等级">
  <meta name="description" content="组卷策略管理详情页，用于维护组卷策略的配置信息，包括策略编号、策略名称、试题库选择、难度等级、抽题数量及备注说明等，支持保存修改并返回列表页。">

  <div class="app-container" v-loading="pageLoading">
    <!-- LC_DYNAMIC_START: form_lc_zjclgl -->
    <el-form ref="formRef" :model="form" :rules="rules" label-width="140px"
             data-lc-type="form" data-lc-table="lc_zjclgl" data-lc-desc="组卷策略管理保存表单"
             :disabled="formMode === 'view'">

      <!-- 基本信息分组 -->
      <div class="field-group">
        <div class="group-header" @click="toggleGroup('basic')">
          <span class="group-title">
            <i class="fa fa-file-text-o" style="color:#409EFF;margin-right:8px;"></i>基本信息
          </span>
          <i :class="groupStates.basic ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle-icon"></i>
        </div>
        <el-row v-show="groupStates.basic" :gutter="20" class="group-body">
          <el-col :span="8">
            <el-form-item label="策略编号" prop="clbh">
              <el-input v-model="form.clbh" placeholder="请输入策略编号" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="策略名称" prop="title">
              <el-input v-model="form.title" placeholder="请输入策略名称" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <!-- LC_DYNAMIC_START: tree_lc_zjclgl_category_id -->
            <el-form-item label="选择试题库" prop="category_id"
              data-lc-type="tree" data-lc-category-type="lc_zjclgl_category_id" data-lc-desc="选择试题库树">
              <el-cascader v-model="form.category_id" :options="categoryOptions"
                :props="cascaderProps" placeholder="请选择试题库" clearable
                style="width:100%" />
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="8">
            <!-- LC_DYNAMIC_START: options_nddj -->
            <el-form-item label="难度等级" prop="nddj"
              data-lc-type="options" data-lc-desc="难度等级下拉选项">
              <el-select v-model="form.nddj" placeholder="请选择难度等级" clearable style="width:100%">
                <el-option label="简单" :value="1" />
                <el-option label="中等" :value="2" />
                <el-option label="困难" :value="3" />
                <el-option label="极难" :value="4" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="8">
            <el-form-item label="抽题数量" prop="cjsl">
              <el-input-number v-model="form.cjsl" :min="1" :max="500" :step="1" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 备注信息分组 -->
      <div class="field-group">
        <div class="group-header" @click="toggleGroup('remark')">
          <span class="group-title">
            <i class="fa fa-sticky-note-o" style="color:#67C23A;margin-right:8px;"></i>备注信息
          </span>
          <i :class="groupStates.remark ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle-icon"></i>
        </div>
        <el-row v-show="groupStates.remark" :gutter="20" class="group-body">
          <el-col :span="24">
            <el-form-item label="备注说明" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4"
                placeholder="请输入备注说明" maxlength="500" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 系统信息分组（只读展示） -->
      <div class="field-group">
        <div class="group-header" @click="toggleGroup('system')">
          <span class="group-title">
            <i class="fa fa-cogs" style="color:#E6A23C;margin-right:8px;"></i>系统信息
          </span>
          <i :class="groupStates.system ? 'fa fa-chevron-up' : 'fa fa-chevron-down'" class="group-toggle-icon"></i>
        </div>
        <div v-show="groupStates.system" class="group-body system-info">
          <el-descriptions :column="3" border>
            <el-descriptions-item label="创建人">系统管理员</el-descriptions-item>
            <el-descriptions-item label="创建时间">2025-01-15 10:30:00</el-descriptions-item>
            <el-descriptions-item label="修改时间">2025-06-20 14:45:00</el-descriptions-item>
            <el-descriptions-item label="审核状态">
              <el-tag type="success" size="small">已通过</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="逻辑删除标识">
              <el-tag type="info" size="small">否</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="数据版本">V2.1</el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->

    <!-- 操作按钮区 -->
    <div class="footer-actions">
      <el-button type="primary" :loading="saveLoading" @click="handleSave" v-if="formMode !== 'view'">
        <i class="fa fa-save" style="margin-right:6px;"></i>保存
      </el-button>
      <el-button @click="handleCancel">
        <i class="fa fa-arrow-left" style="margin-right:6px;"></i>返回列表
      </el-button>
      <el-button v-if="formMode === 'view'" type="primary" plain @click="switchToEdit">
        <i class="fa fa-pencil" style="margin-right:6px;"></i>编辑
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();

const tableName = 'lc_zjclgl';
const formRef = ref(null);
const pageLoading = ref(false);
const saveLoading = ref(false);

// 表单模式：view（只读）/ edit（编辑）
const formMode = ref(route.query.mode === 'view' ? 'view' : 'edit');

// 分组展开状态
const groupStates = reactive({
  basic: true,
  remark: true,
  system: true
});

// 表单数据 - 字段严格来自附录A: lc_zjclgl
const form = reactive({
  id: null,
  clbh: '',
  title: '',
  category_id: null,
  nddj: null,
  cjsl: 10,
  summary: ''
});

// 校验规则 - 键名与物理列名一致
const rules = reactive({
  clbh: [{ required: true, message: '请输入策略编号', trigger: 'blur' }],
  title: [{ required: true, message: '请输入策略名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题库', trigger: 'change' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  cjsl: [{ required: true, message: '请输入抽题数量', trigger: 'blur' }]
});

// 级联选择器配置
const cascaderProps = { label: 'name', value: 'id', children: 'children', checkStrictly: true };

// 分类树选项
const categoryOptions = ref([]);

// 模拟分类树数据
const mockCategoryTree = [
  {
    id: 1,
    name: '计算机基础',
    children: [
      { id: 11, name: '计算机网络', children: [] },
      { id: 12, name: '操作系统', children: [] },
      { id: 13, name: '数据结构', children: [] }
    ]
  },
  {
    id: 2,
    name: '编程语言',
    children: [
      { id: 21, name: 'Java', children: [] },
      { id: 22, name: 'Python', children: [] },
      { id: 23, name: 'JavaScript', children: [] }
    ]
  },
  {
    id: 3,
    name: '数据库',
    children: [
      { id: 31, name: 'MySQL', children: [] },
      { id: 32, name: 'Redis', children: [] },
      { id: 33, name: 'MongoDB', children: [] }
    ]
  }
];

// 切换分组展开/收起
const toggleGroup = (key) => {
  groupStates[key] = !groupStates[key];
};

// 加载分类树数据
const loadCategoryTree = async () => {
  try {
    // 调用分类树接口
    const res = await request.get('/system/categoryTree/tree', { params: { category_type: 'lc_zjclgl_category_id' } });
    if (res.code === 200 && res.data && res.data.length > 0) {
      categoryOptions.value = res.data;
    } else {
      // 接口无数据时使用模拟数据兜底
      categoryOptions.value = mockCategoryTree;
    }
  } catch (e) {
    console.warn('分类树加载失败，使用模拟数据', e);
    categoryOptions.value = mockCategoryTree;
  }
};

// 加载详情数据
const getDetail = async () => {
  const id = route.query.id;
  if (!id) {
    // 新增模式，初始化默认值
    form.cjsl = 10;
    return;
  }
  pageLoading.value = true;
  try {
    const res = await request.get(`/lowCode/data/${tableName}/${id}`);
    if (res.code === 200 && res.data) {
      Object.assign(form, res.data);
      // 确保category_id为数组格式（级联选择器需要）
      if (form.category_id && !Array.isArray(form.category_id)) {
        form.category_id = [form.category_id];
      }
    } else {
      ElMessage.error(res.msg || '获取详情失败');
    }
  } catch (e) {
    console.error('获取详情失败', e);
    ElMessage.error('获取详情失败，请检查网络');
  } finally {
    pageLoading.value = false;
  }
};

// 保存表单
const handleSave = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (e) {
    ElMessage.warning('请完善必填字段');
    return;
  }

  saveLoading.value = true;
  try {
    const submitData = { ...form };
    // 级联选择器值转换：如果category_id是数组，取最后一个元素作为实际值
    if (Array.isArray(submitData.category_id)) {
      submitData.category_id = submitData.category_id[submitData.category_id.length - 1] || null;
    }

    let res;
    if (form.id) {
      res = await request.put(`/lowCode/data/${tableName}`, submitData);
    } else {
      res = await request.post(`/lowCode/data/${tableName}`, submitData);
    }

    if (res.code === 200) {
      ElMessage.success('保存成功');
      // 返回列表页
      router.push({ path: '/zjclgl', query: { noLayout: 1 } });
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (e) {
    console.error('保存失败', e);
    ElMessage.error('保存失败，请稍后重试');
  } finally {
    saveLoading.value = false;
  }
};

// 取消/返回列表
const handleCancel = () => {
  // 返回列表页，优先使用浏览器回退
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push({ path: '/zjclgl', query: { noLayout: 1 } });
  }
};

// 切换为编辑模式
const switchToEdit = () => {
  formMode.value = 'edit';
  // 更新路由参数但不刷新页面
  router.replace({ query: { ...route.query, mode: 'edit' } });
};

onMounted(async () => {
  await loadCategoryTree();
  await getDetail();
});

onUnmounted(() => {
  // 清理逻辑（如有需要）
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
  border-radius: 8px;
}

.field-group {
  background: #ffffff;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow: hidden;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  cursor: pointer;
  background: linear-gradient(90deg, #f0f7ff 0%, #f8fbff 60%, #ffffff 100%);
  border-bottom: 1px solid #e8edf4;
  transition: background 0.3s;
  user-select: none;
}

.group-header:hover {
  background: linear-gradient(90deg, #e8f2ff 0%, #f0f6ff 60%, #fafcff 100%);
}

.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
}

.group-toggle-icon {
  color: #909399;
  font-size: 14px;
  transition: transform 0.3s;
}

.group-body {
  padding: 20px 20px 4px;
}

.system-info {
  padding: 16px 20px;
}

.footer-actions {
  padding: 16px 0;
  display: flex;
  align-items: center;
  gap: 12px;
  justify-content: flex-start;
}

/* 滚动条美化 */
.group-body {
  scrollbar-width: thin;
}

/* 表单禁用状态样式 */
:deep(.el-form--inline .el-form-item) {
  margin-bottom: 16px;
}

:deep(.el-form-item__label) {
  font-weight: 500;
  color: #555;
}

/* 级联选择器下拉面板样式 */
:deep(.el-cascader-panel) {
  max-height: 300px;
  overflow-y: auto;
  scrollbar-width: thin;
}
</style>


















































































































































































































































































































































































































































































































