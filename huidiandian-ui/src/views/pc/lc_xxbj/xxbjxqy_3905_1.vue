<template>
  <title>学习笔记详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="学习笔记,在线学习,笔记详情,课程笔记">
  <meta name="description" content="学习笔记详情页，用于查看和编辑学员在学习课程过程中记录的笔记内容，支持标题、摘要、复习状态、公开设置、颜色标记、附件上传和富文本详细内容编辑。">

  <div class="app-container">
    <!-- 顶部操作按钮区 -->
    <!-- LC_DYNAMIC_START: query_note_actions -->
    <el-card shadow="never" class="action-card" data-lc-type="query" data-lc-desc="学习笔记详情操作按钮区">
      <div class="action-bar">
        <el-button icon="el-icon-back" @click="handleBack">返回列表</el-button>
        <el-button type="primary" icon="el-icon-check" :loading="saveLoading" @click="handleSave">保存</el-button>
        <el-button type="success" icon="el-icon-s-promotion" :loading="submitLoading" @click="handleSubmit">提交</el-button>
      </div>
    </el-card>
    <!-- LC_DYNAMIC_END -->

    <!-- 基本信息分组 -->
    <!-- LC_DYNAMIC_START: form_lc_xxbj_base -->
    <el-card shadow="never" class="section-card" data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记基本信息分组">
      <template #header>
        <div class="section-header">
          <i class="fa-solid fa-circle-info"></i>
          <span>基本信息</span>
        </div>
      </template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" :disabled="isReadonly">
        <el-row :gutter="20">
          <el-col :span="16">
            <el-form-item label="笔记标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入笔记标题" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <!-- LC_DYNAMIC_START: options_lc_xxbj_category -->
            <el-form-item label="复习状态" prop="category_id" data-lc-type="options" data-lc-desc="复习状态下拉选项">
              <el-select v-model="form.category_id" placeholder="请选择复习状态" style="width:100%" clearable
                data-lc-category-type="lc_xxbj_category_id">
                <el-option
                  v-for="item in reviewStatusOptions"
                  :key="item.id"
                  :label="item.name || item.label"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="是否公开" prop="is_public">
              <el-switch v-model="form.is_public" active-text="公开" inactive-text="私密"
                active-value="1" inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="笔记颜色" prop="note_color">
              <el-color-picker v-model="form.note_color" />
            </el-form-item>
          </el-col>
          <el-col :span="8"></el-col>
        </el-row>
      </el-form>
    </el-card>
    <!-- LC_DYNAMIC_END -->

    <!-- 摘要与附件分组 -->
    <!-- LC_DYNAMIC_START: form_lc_xxbj_summary_attach -->
    <el-card shadow="never" class="section-card" data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记摘要与附件分组">
      <template #header>
        <div class="section-header">
          <i class="fa-solid fa-paperclip"></i>
          <span>摘要与附件</span>
        </div>
      </template>
      <el-form ref="summaryFormRef" :model="form" label-width="100px" :disabled="isReadonly">
        <el-form-item label="笔记摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请简要描述笔记内容" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="附件上传" prop="attachment">
          <FileUpload v-model="form.attachment" :disabled="isReadonly" />
        </el-form-item>
      </el-form>
    </el-card>
    <!-- LC_DYNAMIC_END -->

    <!-- 笔记详细内容分组 -->
    <!-- LC_DYNAMIC_START: form_lc_xxbj_content -->
    <el-card shadow="never" class="section-card" data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记详细内容分组">
      <template #header>
        <div class="section-header">
          <i class="fa-solid fa-file-lines"></i>
          <span>笔记详细内容</span>
        </div>
      </template>
      <el-form :model="form" label-width="100px" :disabled="isReadonly">
        <el-form-item label="详细内容" prop="note_content" label-position="top">
          <Editor v-model="form.note_content" :min-height="600" :disabled="isReadonly" />
        </el-form-item>
      </el-form>
    </el-card>
    <!-- LC_DYNAMIC_END -->

    <!-- 系统信息分组 -->
    <!-- LC_DYNAMIC_START: form_lc_xxbj_sysinfo -->
    <el-card shadow="never" class="section-card sys-info-card" data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记系统信息分组">
      <template #header>
        <div class="section-header">
          <i class="fa-solid fa-server"></i>
          <span>系统信息</span>
        </div>
      </template>
      <el-form :model="form" label-width="120px" disabled>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="创建者">
              <el-link type="primary" :underline="false" @click="goToUserDetail(form.create_by)">
                {{ form.create_by_name || form.create_by }}
              </el-link>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="创建者部门">
              <el-link type="primary" :underline="false" @click="goToDeptDetail(form.create_dept)">
                {{ form.create_dept_name || form.create_dept }}
              </el-link>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="创建者单位">
              <span>{{ form.create_org_name || form.create_org || '-' }}</span>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="创建时间">
              <span>{{ form.create_time || '-' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="修改时间">
              <span>{{ form.update_time || '-' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="数据审核状态">
              <el-tag :type="auditStatusTagType" size="small">{{ auditStatusText }}</el-tag>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="逻辑删除标识">
              <span>{{ form.del_flag === '1' ? '已删除' : '正常' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="16"></el-col>
        </el-row>
      </el-form>
    </el-card>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';
import Editor from '@/components/Editor';

const route = useRoute();
const router = useRouter();

const formRef = ref(null);
const summaryFormRef = ref(null);
const saveLoading = ref(false);
const submitLoading = ref(false);
const loading = ref(false);

// 复习状态选项（分类1、分类2），实际从分类树接口获取
const reviewStatusOptions = ref([
  { id: 1, name: '分类1' },
  { id: 2, name: '分类2' }
]);

// 表单数据 - 字段名严格对应附录A lc_xxbj 表
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  note_content: '',
  is_public: '0',
  note_color: '#409EFF',
  // 系统信息字段（只读）
  create_by: '',
  create_by_name: '',
  create_dept: '',
  create_dept_name: '',
  create_org: '',
  create_org_name: '',
  create_time: '',
  update_time: '',
  audit_status: '0',
  del_flag: '0'
});

const isReadonly = computed(() => {
  const mode = route.query.mode;
  return mode === 'view';
});

// 校验规则 - 键名与物理列名一致
const rules = {
  title: [
    { required: true, message: '请输入笔记标题', trigger: 'blur' },
    { min: 1, max: 200, message: '长度在1到200个字符', trigger: 'blur' }
  ],
  category_id: [
    { required: true, message: '请选择复习状态', trigger: 'change' }
  ]
};

// 审核状态文本与标签类型
const auditStatusText = computed(() => {
  const statusMap = {
    '0': '待提交',
    '1': '待审核',
    '2': '已通过',
    '3': '已驳回'
  };
  return statusMap[form.audit_status] || '待提交';
});

const auditStatusTagType = computed(() => {
  const typeMap = {
    '0': 'info',
    '1': 'warning',
    '2': 'success',
    '3': 'danger'
  };
  return typeMap[form.audit_status] || 'info';
});

// 加载详情数据
const getDetail = async () => {
  loading.value = true;
  try {
    const noteId = route.query.id;
    if (!noteId) {
      ElMessage.warning('缺少笔记ID参数');
      loading.value = false;
      return;
    }

    // 模拟API调用 - 实际项目中调用 GET /lowCode/data/lc_xxbj/{id}
    await new Promise(resolve => setTimeout(resolve, 400));

    // 模拟返回数据（字段名与附录A lc_xxbj 一致）
    Object.assign(form, {
      id: noteId,
      title: 'Vue 3 组合式API学习笔记',
      summary: '记录Vue 3组合式API的核心概念、响应式原理及常见使用场景，包括ref、reactive、computed、watch等关键API的用法总结。',
      category_id: 1,
      attachment: JSON.stringify([
        { name: 'vue3-notes.pdf', url: 'https://example.com/files/vue3-notes.pdf', size: 245760 }
      ]),
      note_content: '<h2>Vue 3 组合式API核心要点</h2><p><strong>ref</strong>：用于基本类型数据的响应式包装。</p><p><strong>reactive</strong>：用于对象类型的响应式代理。</p><p><strong>computed</strong>：计算属性，依赖变化时自动更新。</p><p><strong>watch</strong>：侦听器，支持深度监听和立即执行。</p><p><img src="https://placehold.co/600x300/4A90D9/white?text=Vue3+Architecture" alt="Vue3架构图" /></p><table border="1" cellpadding="5"><tr><th>API</th><th>用途</th></tr><tr><td>ref</td><td>基本类型响应式</td></tr><tr><td>reactive</td><td>对象响应式</td></tr></table>',
      is_public: '1',
      note_color: '#409EFF',
      create_by: '1001',
      create_by_name: '张三',
      create_dept: '2001',
      create_dept_name: '技术研发部',
      create_org: '3001',
      create_org_name: '某某科技有限公司',
      create_time: '2026-08-15 10:30:00',
      update_time: '2026-08-25 14:20:00',
      audit_status: '2',
      del_flag: '0'
    });
  } catch (error) {
    console.error('加载详情失败:', error);
    ElMessage.error('加载详情数据失败');
  } finally {
    loading.value = false;
  }
};

// 获取分类树数据（复习状态选项）
const getCategoryOptions = async () => {
  try {
    // 实际项目中调用 /system/categoryTree/tree 接口
    // 这里模拟数据
    reviewStatusOptions.value = [
      { id: 1, name: '分类1', children: [] },
      { id: 2, name: '分类2', children: [] }
    ];
  } catch (error) {
    console.error('获取分类树失败:', error);
  }
};

// 返回列表
const handleBack = () => {
  router.push({ path: '/online-learning/learning-notes', query: { noLayout: 1 } });
};

// 保存
const handleSave = async () => {
  if (isReadonly.value) {
    ElMessage.warning('当前为只读模式，无法保存');
    return;
  }
  try {
    await formRef.value.validate();
    saveLoading.value = true;

    // 更新修改时间
    form.update_time = formatDateTime(new Date());

    // 实际项目中调用 PUT /lowCode/data/lc_xxbj
    await new Promise(resolve => setTimeout(resolve, 500));

    ElMessage.success('保存成功');
    await getDetail();
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      console.error('保存失败:', error);
      ElMessage.error('保存失败');
    }
  } finally {
    saveLoading.value = false;
  }
};

// 提交
const handleSubmit = async () => {
  if (isReadonly.value) {
    ElMessage.warning('当前为只读模式，无法提交');
    return;
  }
  try {
    await formRef.value.validate();
    await ElMessageBox.confirm('确认提交审核？提交后数据审核状态将变为待审核。', '提交确认', {
      confirmButtonText: '确认提交',
      cancelButtonText: '取消',
      type: 'warning'
    });

    submitLoading.value = true;

    // 更新修改时间和审核状态
    form.update_time = formatDateTime(new Date());
    form.audit_status = '1';

    // 实际项目中调用 PUT /lowCode/data/lc_xxbj
    await new Promise(resolve => setTimeout(resolve, 500));

    ElMessage.success('提交成功，等待审核');
    await getDetail();
  } catch (error) {
    if (error === 'cancel' || error?.message === 'cancel') {
      return;
    }
    console.error('提交失败:', error);
    ElMessage.error('提交失败');
  } finally {
    submitLoading.value = false;
  }
};

// 跳转用户详情
const goToUserDetail = (userId) => {
  if (!userId) return;
  router.push({ path: '/system/user/detail', query: { id: userId, noLayout: 1 } });
};

// 跳转部门详情
const goToDeptDetail = (deptId) => {
  if (!deptId) return;
  router.push({ path: '/system/dept/detail', query: { id: deptId, noLayout: 1 } });
};

// 格式化日期时间
const formatDateTime = (date) => {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
};

onMounted(() => {
  nextTick(() => {
    getDetail();
    getCategoryOptions();
  });
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100vh;
}

.action-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.action-bar {
  display: flex;
  gap: 12px;
  align-items: center;
}

.section-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.section-card :deep(.el-card__header) {
  background: linear-gradient(135deg, #f0f4ff 0%, #e8f0fe 100%);
  border-bottom: 1px solid #d4e0f0;
  padding: 12px 20px;
  border-radius: 8px 8px 0 0;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}

.section-header i {
  color: #409EFF;
  font-size: 16px;
}

.sys-info-card {
  background: #fafbfc;
}

.sys-info-card :deep(.el-form-item) {
  margin-bottom: 12px;
}

.sys-info-card :deep(.el-form-item__label) {
  color: #909399;
  font-weight: normal;
}

/* 内部滚动条 */
.el-card {
  scrollbar-width: thin;
}

@media (max-width: 768px) {
  .app-container {
    padding: 8px;
  }
}
</style>


















































































































































































































































































































































































































































































































