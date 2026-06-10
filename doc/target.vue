<template>
  <div class="detail-page">
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 页签一：基本信息 -->
      <el-tab-pane label="基本信息" name="basic">
        <!-- LC_DYNAMIC_START: form_lc_nrfb -->
        <div data-lc-type="form" data-lc-table="lc_nrfb" data-lc-desc="内容发布信息">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="140px" size="default">
            <!-- 基础信息分组 -->
            <el-divider content-position="left">基础信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="标题" prop="title">
                  <!-- SFC_FIELD:title -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="副标题" prop="fbt">
                  <!-- SFC_FIELD:fbt -->
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="内容栏目" prop="nrfb_lanmu">
                  <!-- SFC_FIELD:nrfb_lanmu -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="来源" prop="category_id">
                  <!-- SFC_FIELD:category_id -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 发布信息分组 -->
            <el-divider content-position="left">发布信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="作者" prop="nrfb_zuozhe">
                  <!-- SFC_FIELD:nrfb_zuozhe -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="发布日期" prop="nrfb_fabu_riqi">
                  <!-- SFC_FIELD:nrfb_fabu_riqi -->
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="关键词" prop="nrfb_guanjianci">
                  <!-- SFC_FIELD:nrfb_guanjianci -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="审核状态" prop="nrfb_shenhe_zhuangtai">
                  <!-- SFC_FIELD:nrfb_shenhe_zhuangtai -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 摘要信息分组 -->
            <el-divider content-position="left">摘要信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="摘要" prop="summary">
                  <!-- SFC_FIELD:summary -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 内容信息分组 -->
            <el-divider content-position="left">内容信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="内容" prop="nrfb_neirong">
                  <!-- SFC_FIELD:nrfb_neirong -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 缩略图与多媒体资源分组 -->
            <el-divider content-position="left">缩略图与多媒体资源</el-divider>
            <el-row :gutter="20">
              <!-- 左栏简易字段 -->
              <el-col :span="12">
                <el-form-item label="是否置顶" prop="nrfb_shifou_zhiding">
                  <!-- SFC_FIELD:nrfb_shifou_zhiding -->
                </el-form-item>
                <el-form-item label="是否推荐" prop="nrfb_shifou_tuijian">
                  <!-- SFC_FIELD:nrfb_shifou_tuijian -->
                </el-form-item>
              </el-col>
              <!-- 右栏多媒体字段 -->
              <el-col :span="12">
                <el-form-item label="缩略图" prop="nrfb_suoetu">
                  <!-- SFC_FIELD:nrfb_suoetu -->
                </el-form-item>
                <el-form-item label="视频" prop="nrfb_shipin">
                  <!-- SFC_FIELD:nrfb_shipin -->
                </el-form-item>
                <el-form-item label="音频" prop="nrfb_yinpin">
                  <!-- SFC_FIELD:nrfb_yinpin -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 附件信息分组 -->
            <el-divider content-position="left">附件信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="附件" prop="attachment">
                  <!-- SFC_FIELD:attachment -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 系统信息分组（只读） -->
            <el-divider content-position="left">系统信息</el-divider>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="浏览量" prop="nrfb_liulanliang">
                  <!-- SFC_FIELD:nrfb_liulanliang -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="创建者ID" prop="user_id">
                  <!-- SFC_FIELD:user_id -->
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="创建者部门ID" prop="dept_id">
                  <!-- SFC_FIELD:dept_id -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="创建者单位ID" prop="unit_id">
                  <!-- SFC_FIELD:unit_id -->
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="创建时间" prop="create_time">
                  <!-- SFC_FIELD:create_time -->
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="修改时间" prop="update_time">
                  <!-- SFC_FIELD:update_time -->
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="数据审核状态" prop="audit_status">
                  <!-- SFC_FIELD:audit_status -->
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 操作按钮 -->
            <el-form-item style="text-align: center; margin-top: 20px;">
              <el-button type="primary" @click="submitForm">提交</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 页签二：内容明细 -->
      <el-tab-pane label="内容明细" name="child">
        <div class="child-table-toolbar">
          <el-button type="primary" @click="handleAddChild">添加明细</el-button>
          <el-button :disabled="!selectedChildIds.length" @click="handleEditChild">修改明细</el-button>
          <el-button :disabled="!selectedChildIds.length" @click="handleDeleteChild">删除明细</el-button>
          <el-button :disabled="!selectedChildIds.length" @click="handleViewChild">查看明细</el-button>
        </div>
        <!-- LC_DYNAMIC_START: table_lc_nrmx -->
        <div data-lc-type="table" data-lc-table="lc_nrmx" data-lc-desc="内容明细列表">
          <!-- SFC_DEFAULT_LIST -->
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 内容明细弹窗 -->
        <el-dialog
          v-model="childDialogVisible"
          :title="childDialogTitle"
          width="60%"
          top="5vh"
          destroy-on-close
          @close="handleChildDialogClose"
        >
          <dynamic-renderer
            v-if="childDialogVisible"
            :path="getRoutePath(childFormPagePath)"
            :id="currentChildId"
            :mode="childFormMode"
            @success="handleChildFormSuccess"
          />
        </el-dialog>
      </el-tab-pane>

      <!-- 页签三：操作日志 -->
      <el-tab-pane label="操作日志" name="log">
        <!-- LC_DYNAMIC_START: table_operate_log -->
        <!-- 操作日志无对应物理表，暂用占位列表，数据可能为空 -->
        <div data-lc-type="table" data-lc-table="" data-lc-desc="操作日志">
          <!-- SFC_DEFAULT_LIST -->
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

/**
 * 详情页页面类型为独立的表单页面，通过路由参数 recordId 接收主表ID
 */
const props = defineProps({
  recordId: {
    type: [String, Number],
    required: true
  }
});

const activeTab = ref('basic');
const formRef = ref(null);

// ------------- 主表表单相关 -------------
const form = reactive({
  title: '',
  fbt: '',
  nrfb_lanmu: '',
  category_id: '',
  nrfb_zuozhe: '',
  nrfb_fabu_riqi: '',
  nrfb_guanjianci: '',
  nrfb_shenhe_zhuangtai: '',
  summary: '',
  nrfb_neirong: '',
  nrfb_shifou_zhiding: false,
  nrfb_shifou_tuijian: false,
  nrfb_suoetu: '',
  nrfb_shipin: '',
  nrfb_yinpin: '',
  attachment: '',
  nrfb_liulanliang: 0,
  user_id: '',
  dept_id: '',
  unit_id: '',
  create_time: '',
  update_time: '',
  audit_status: ''
});

const rules = {
  title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  nrfb_lanmu: [{ required: true, message: '内容栏目不能为空', trigger: 'change' }],
  category_id: [{ required: true, message: '来源不能为空', trigger: 'change' }],
  nrfb_fabu_riqi: [{ required: true, message: '发布日期不能为空', trigger: 'change' }],
  nrfb_shenhe_zhuangtai: [{ required: true, message: '审核状态不能为空', trigger: 'change' }]
};

// 获取详情
const getDetail = async () => {
  if (!props.recordId) return;
  try {
    const res = await request.get(`/lowCode/data/lc_nrfb/${props.recordId}`);
    if (res.data) {
      const data = res.data;
      Object.keys(form).forEach(key => {
        if (data[key] !== undefined) {
          form[key] = data[key];
        }
      });
    }
  } catch (error) {
    console.error('获取内容发布详情失败', error);
  }
};

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    const params = { ...form };
    // 新增或修改判断，如果 props.recordId 存在则为修改
    if (props.recordId) {
      await request.put(`/lowCode/data/lc_nrfb/${props.recordId}`, params);
      ElMessage.success('修改成功');
    } else {
      await request.post(`/lowCode/data/lc_nrfb`, params);
      ElMessage.success('新增成功');
    }
    // 刷新详情
    getDetail();
    // 如果处于内容明细页签，也可重新加载子表
    if (activeTab.value === 'child') {
      loadChildTable();
    }
  } catch (error) {
    if (error !== false && error?.message) {
      ElMessage.error(error.message || '提交失败');
    }
  }
};

// 重置表单
const resetForm = () => {
  if (!formRef.value) return;
  formRef.value.resetFields();
  getDetail();
};

// ------------- 内容明细子表相关 -------------
const selectedChildIds = ref([]);
const childTableRef = ref(null); // 假设默认列表组件提供 ref 以获取选中行，但这里只是占位，结构上保留变量

const childDialogVisible = ref(false);
const childFormPagePath = 'lc_nrmx'; // 内容明细的表单路径或页面编码
const currentChildId = ref(null);
const childFormMode = ref('add');

const childDialogTitle = computed(() => {
  if (childFormMode.value === 'add') return '添加内容明细';
  if (childFormMode.value === 'edit') return '修改内容明细';
  if (childFormMode.value === 'view') return '查看内容明细';
  return '内容明细';
});

// 加载子表数据（由平台列表负责，此处用于刷新标识）
const loadChildTable = () => {
  // 通过默认列表的刷新方法或者重新请求，具体由平台注入
  // 目前仅做占位，实际可在下级步骤通过平台机制触发
  if (childTableRef.value) {
    // childTableRef.value.refresh(); // 假设默认列表暴露 refresh 方法
  }
};

const handleAddChild = () => {
  currentChildId.value = null;
  childFormMode.value = 'add';
  childDialogVisible.value = true;
};

const handleEditChild = () => {
  if (!selectedChildIds.value.length) {
    ElMessage.warning('请选择一条内容明细');
    return;
  }
  currentChildId.value = selectedChildIds.value[0];
  childFormMode.value = 'edit';
  childDialogVisible.value = true;
};

const handleViewChild = () => {
  if (!selectedChildIds.value.length) {
    ElMessage.warning('请选择一条内容明细');
    return;
  }
  currentChildId.value = selectedChildIds.value[0];
  childFormMode.value = 'view';
  childDialogVisible.value = true;
};

const handleDeleteChild = () => {
  if (!selectedChildIds.value.length) {
    ElMessage.warning('请选择至少一条内容明细');
    return;
  }
  ElMessageBox.confirm('确定要删除选中的内容明细吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      // 假设平台提供批量删除接口或循环调用
      const ids = selectedChildIds.value.join(',');
      await request.delete(`/lowCode/data/lc_nrmx/${ids}`);
      ElMessage.success('删除成功');
      loadChildTable();
    } catch (error) {
      ElMessage.error('删除失败');
    }
  }).catch(() => {});
};

const handleChildFormSuccess = () => {
  childDialogVisible.value = false;
  ElMessage.success('操作成功');
  loadChildTable();
};

const handleChildDialogClose = () => {
  // 弹窗关闭后，如果之前有操作，确保刷新列表
  loadChildTable();
};

// 路由路径生成方法，用于 dynamic-renderer
const getRoutePath = (path) => {
  // 根据实际路由配置返回正确的路径
  return `/form/${path}`;
};

// 生命周期
onMounted(() => {
  if (props.recordId) {
    getDetail();
  }
});
</script>

<style scoped>
.detail-page {
  padding: 20px;
}
.child-table-toolbar {
  margin-bottom: 15px;
}
</style>