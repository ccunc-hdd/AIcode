<template>
  <title>在线考试考场管理详情页 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,考场管理,考场详情,考试安排">
  <meta name="description" content="在线考试考场管理详情页，用于维护考场基础信息、考试安排、监考人员、附件资料等，支持保存、提交和返回操作。">

  <div class="kcgl-detail-container">
    <!-- LC_DYNAMIC_START: form_lc_kcgl -->
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
      class="kcgl-form"
      data-lc-type="form"
      data-lc-table="lc_kcgl"
      data-lc-desc="在线考试考场管理详情表单"
    >
      <!-- 基础信息分组 -->
      <div class="section-group">
        <div class="section-header" @click="toggleSection('base')">
          <span class="section-icon"><i class="fa fa-info-circle"></i></span>
          <span class="section-title">基础信息</span>
          <span class="section-toggle">
            <i :class="activeSections.includes('base') ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="activeSections.includes('base')" class="section-content">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="考场名称" prop="title">
                  <el-input v-model="form.title" placeholder="请输入考场名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="考场编号" prop="kcbh">
                  <el-input v-model="form.kcbh" placeholder="请输入考场编号" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: options_lc_kcgl_category_id -->
                <el-form-item label="考试类型" prop="category_id" data-lc-type="options" data-lc-desc="考试类型下拉选项">
                  <el-select v-model="form.category_id" placeholder="请选择考试类型" style="width: 100%">
                    <el-option
                      v-for="item in examTypeOptions"
                      :key="item.id"
                      :label="item.name"
                      :value="item.id"
                    />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否启用" prop="sfqy">
                  <el-switch v-model="form.sfqy" :active-value="'1'" :inactive-value="'0'" active-text="启用" inactive-text="停用" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="是否监考" prop="sfjk">
                  <el-switch v-model="form.sfjk" :active-value="'1'" :inactive-value="'0'" active-text="是" inactive-text="否" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="显示答案" prop="sfxsda">
                  <el-switch v-model="form.sfxsda" :active-value="'1'" :inactive-value="'0'" active-text="是" inactive-text="否" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <!-- 占位保持布局 -->
              </el-col>
            </el-row>
          </div>
        </el-collapse-transition>
      </div>

      <!-- 考试安排分组 -->
      <div class="section-group">
        <div class="section-header" @click="toggleSection('exam')">
          <span class="section-icon"><i class="fa fa-calendar-check-o"></i></span>
          <span class="section-title">考试安排</span>
          <span class="section-toggle">
            <i :class="activeSections.includes('exam') ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="activeSections.includes('exam')" class="section-content">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="开始时间" prop="kssj">
                  <el-date-picker
                    v-model="form.kssj"
                    type="date"
                    value-format="yyyy-MM-dd"
                    placeholder="选择开始日期"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="结束时间" prop="jssj">
                  <el-date-picker
                    v-model="form.jssj"
                    type="date"
                    value-format="yyyy-MM-dd"
                    placeholder="选择结束日期"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="6">
                <el-form-item label="考试时长" prop="kssc">
                  <el-input-number v-model="form.kssc" :min="0" :step="1" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="总分" prop="zgfz">
                  <el-input-number v-model="form.zgfz" :min="0" :step="1" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="及格分数" prop="jgfz">
                  <el-input-number v-model="form.jgfz" :min="0" :step="1" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="参考次数" prop="cjcs">
                  <el-input-number v-model="form.cjcs" :min="0" :step="1" controls-position="right" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>
        </el-collapse-transition>
      </div>

      <!-- 人员与附件分组 -->
      <div class="section-group">
        <div class="section-header" @click="toggleSection('person')">
          <span class="section-icon"><i class="fa fa-users"></i></span>
          <span class="section-title">人员与附件</span>
          <span class="section-toggle">
            <i :class="activeSections.includes('person') ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"></i>
          </span>
        </div>
        <el-collapse-transition>
          <div v-show="activeSections.includes('person')" class="section-content">
            <el-row :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_jkry -->
                <el-form-item label="监考人员" prop="jkry" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="监考人员选择">
                  <el-select v-model="form.jkry" multiple filterable placeholder="请选择监考人员" style="width: 100%">
                    <el-option
                      v-for="user in userOptions"
                      :key="user.id"
                      :label="user.nick_name"
                      :value="user.id"
                    />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_yjry -->
                <el-form-item label="阅卷人员" prop="yjry" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="阅卷人员选择">
                  <el-select v-model="form.yjry" multiple filterable placeholder="请选择阅卷人员" style="width: 100%">
                    <el-option
                      v-for="user in userOptions"
                      :key="user.id"
                      :label="user.nick_name"
                      :value="user.id"
                    />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="备注说明" prop="summary">
                  <el-input
                    v-model="form.summary"
                    type="textarea"
                    :rows="4"
                    placeholder="请输入备注说明"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="附件资料" prop="attachment">
                  <!-- LC_DYNAMIC_START: form_lc_kcgl_attachment -->
                  <el-upload
                    v-model:file-list="attachmentList"
                    action="#"
                    :auto-upload="false"
                    :limit="5"
                    multiple
                    style="width: 100%"
                    data-lc-type="form"
                    data-lc-table="lc_kcgl"
                    data-lc-desc="附件资料上传"
                  >
                    <el-button type="primary" plain icon="el-icon-upload2">选择附件</el-button>
                    <template #tip>
                      <div class="el-upload__tip">支持上传多个文件，单个文件不超过10MB</div>
                    </template>
                  </el-upload>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>
        </el-collapse-transition>
      </div>

      <!-- 操作按钮 -->
      <div class="form-actions">
        <el-button type="primary" icon="el-icon-check" @click="handleSave">保存</el-button>
        <el-button type="success" icon="el-icon-s-promotion" @click="handleSubmit">提交</el-button>
        <el-button icon="el-icon-back" @click="handleBack">返回</el-button>
      </div>
    </el-form>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();
const formRef = ref(null);
const activeSections = ref(['base', 'exam', 'person']);

// 监考/阅卷人员选项（从用户列表动态加载）
const userOptions = ref([]);

// 考试类型字典选项（从数据字典动态加载，存储值为字典名称文本）
const examTypeOptions = ref([]);

// 附件列表
const attachmentList = ref([]);

// 表单数据（字段名严格按照附录 A lc_kcgl）
const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  kcbh: '',
  kssj: '',
  jssj: '',
  kssc: 0,
  jgfz: 0,
  zgfz: 0,
  cjcs: 0,
  jkry: [],
  yjry: [],
  sfjk: '1',
  sfxsda: '0',
  sfqy: '1'
});

// 校验规则
const rules = {
  title: [{ required: true, message: '请输入考场名称', trigger: 'blur' }],
  kcbh: [{ required: true, message: '请输入考场编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  kssj: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  jssj: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  kssc: [{ required: true, message: '请输入考试时长', trigger: 'blur' }],
  zgfz: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  jgfz: [{ required: true, message: '请输入及格分数', trigger: 'blur' }],
  cjcs: [{ required: true, message: '请输入参考次数', trigger: 'blur' }]
};

// 折叠分组切换
const toggleSection = (section) => {
  const index = activeSections.value.indexOf(section);
  if (index > -1) {
    activeSections.value.splice(index, 1);
  } else {
    activeSections.value.push(section);
  }
};

// 加载监考/阅卷人员用户选项
const loadUserOptions = async () => {
  try {
    const res = await request({
      url: '/system/user/list',
      method: 'get',
      params: { pageNum: 1, pageSize: 1000 }
    });
    if (res.code === 200) {
      const rows = res.rows || [];
      userOptions.value = rows.map(u => ({
        id: u.userId ?? u.id,
        nick_name: u.nickName ?? u.nick_name,
        user_name: u.userName ?? u.user_name
      }));
    }
  } catch (e) {
    // 忽略用户选项加载失败，不影响表单其他功能
  }
};

// 加载考试类型字典选项
const loadExamTypeOptions = async () => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: 'lc_kcgl_category_id' }
    });
    if (res.code === 200) {
      const data = Array.isArray(res.data) ? res.data : [];
      // 考试类型字段存储的是字典名称文本；过滤平台默认占位分类（分类1/分类2）
      examTypeOptions.value = data
        .filter(item => item.label && !/^分类/.test(item.label))
        .map(item => ({ id: item.label, name: item.label }));
    }
  } catch (e) {
    // 忽略字典加载失败，不影响表单其他功能
  }
};

// 加载详情数据
const getDetail = async () => {
  const mode = route.query.mode || 'view';
  const id = route.query.id;

  if (mode === 'add') {
    // 新增模式，清空表单
    resetForm();
    return;
  }

  if (!id) {
    ElMessage.error('缺少考场ID');
    return;
  }

  try {
    const res = await request({
      url: `/lowCode/data/lc_kcgl/${id}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
      form.id = row.id ?? null;
      form.title = row.title || '';
      form.summary = row.summary || '';
      form.category_id = row.category_id || '';
      form.attachment = row.attachment || '';
      form.kcbh = row.kcbh || '';
      form.kssj = row.kssj || '';
      form.jssj = row.jssj || '';
      form.kssc = (row.kssc === '' || row.kssc === null || row.kssc === undefined) ? 0 : Number(row.kssc);
      form.jgfz = (row.jgfz === '' || row.jgfz === null || row.jgfz === undefined) ? 0 : Number(row.jgfz);
      form.zgfz = (row.zgfz === '' || row.zgfz === null || row.zgfz === undefined) ? 0 : Number(row.zgfz);
      form.cjcs = (row.cjcs === '' || row.cjcs === null || row.cjcs === undefined) ? 0 : Number(row.cjcs);
      // 相关字段由详情接口聚合返回逗号分隔字符串，转数组供多选组件回显
      form.jkry = row.jkry ? String(row.jkry).split(',').filter(Boolean).map(Number) : [];
      form.yjry = row.yjry ? String(row.yjry).split(',').filter(Boolean).map(Number) : [];
      form.sfjk = row.sfjk === '1' ? '1' : '0';
      form.sfxsda = row.sfxsda === '1' ? '1' : '0';
      form.sfqy = row.sfqy === '1' ? '1' : '0';
      // 附件列表回显
      attachmentList.value = row.attachment ? [{ name: row.attachment, url: row.attachment }] : [];
    } else {
      ElMessage.error(res.msg || '加载详情失败');
    }
  } catch (e) {
    ElMessage.error('加载详情失败');
  }
};

// 重置表单
const resetForm = () => {
  Object.keys(form).forEach(key => {
    if (key === 'jkry' || key === 'yjry') {
      form[key] = [];
    } else if (key === 'sfjk' || key === 'sfqy') {
      form[key] = '1';
    } else if (key === 'sfxsda') {
      form[key] = '0';
    } else if (key === 'kssc' || key === 'jgfz' || key === 'zgfz' || key === 'cjcs') {
      form[key] = 0;
    } else {
      form[key] = '';
    }
  });
  attachmentList.value = [];
};

// 组装提交数据
const buildSubmitData = () => {
  const data = { ...form };
  data.attachment = attachmentList.value.length
    ? attachmentList.value.map(f => f.name).join(',')
    : '';
  return data;
};

// 保存（暂存校验）
const handleSave = async () => {
  try {
    await formRef.value.validate();
    const data = buildSubmitData();
    const isEdit = !!form.id;
    const res = await request({
      url: isEdit ? `/lowCode/data/lc_kcgl/${form.id}` : '/lowCode/data/lc_kcgl',
      method: isEdit ? 'put' : 'post',
      data
    });
    if (res.code === 200) {
      ElMessage.success('保存成功');
      getDetail();
    } else {
      ElMessage.error(res.msg || '保存失败');
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error('请完善必填字段');
    }
  }
};

// 提交（业务规则校验后更新）
const handleSubmit = async () => {
  try {
    await formRef.value.validate();

    // 额外业务规则校验：结束时间必须大于开始时间
    if (form.kssj && form.jssj && new Date(form.jssj) < new Date(form.kssj)) {
      ElMessage.error('结束时间不能早于开始时间');
      return;
    }
    // 及格分数不能大于总分
    if (form.jgfz > form.zgfz) {
      ElMessage.error('及格分数不能大于总分');
      return;
    }

    const data = buildSubmitData();
    const isEdit = !!form.id;
    const res = await request({
      url: isEdit ? `/lowCode/data/lc_kcgl/${form.id}` : '/lowCode/data/lc_kcgl',
      method: isEdit ? 'put' : 'post',
      data
    });
    if (res.code === 200) {
      ElMessage.success('提交成功');
      getDetail();
    } else {
      ElMessage.error(res.msg || '提交失败');
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error('请检查表单填写');
    }
  }
};

// 返回
const handleBack = () => {
  router.back();
};

onMounted(() => {
  loadUserOptions();
  loadExamTypeOptions();
  getDetail();
});
</script>

<style scoped>
.kcgl-detail-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 100px);
}

.kcgl-form {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.section-group {
  margin-bottom: 20px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #ebeef5;
}

.section-header {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: linear-gradient(135deg, #f0f7ff 0%, #e6f2ff 100%);
  cursor: pointer;
  user-select: none;
  transition: background 0.3s;
}

.section-header:hover {
  background: linear-gradient(135deg, #e0efff 0%, #d0e8ff 100%);
}

.section-icon {
  margin-right: 8px;
  color: #409eff;
  font-size: 16px;
}

.section-title {
  flex: 1;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.section-toggle {
  color: #909399;
  font-size: 14px;
}

.section-content {
  padding: 16px 20px 0;
  background: #fff;
}

.form-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.el-form-item {
  margin-bottom: 18px;
}

.el-upload__tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
</style>
