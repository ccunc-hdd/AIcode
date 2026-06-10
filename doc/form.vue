<template>
  <div class="nrfb-detail-page">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <!-- 基本信息页签 -->
      <el-tab-pane label="基本信息" name="basic">
        <!-- LC_DYNAMIC_START: form_lc_nrfb -->
        <div data-lc-type="form" data-lc-table="lc_nrfb" data-lc-desc="内容发布基本信息">
          <el-form ref="formRef" :model="form" :rules="formRules" label-width="120px">
            <div class="form-section" data-lc-desc="基础信息">
              <h4 class="section-title">基础信息</h4>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_title -->
                  <el-form-item label="标题" prop="title" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="标题">
                    <span v-if="isReadOnly">{{ form.title }}</span>
                    <el-input v-else v-model="form.title" placeholder="请输入标题" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_fbt -->
                  <el-form-item label="副标题" prop="fbt" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="副标题">
                    <span v-if="isReadOnly">{{ form.fbt }}</span>
                    <el-input v-else v-model="form.fbt" placeholder="请输入副标题" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_lanmu -->
                  <el-form-item label="内容栏目" prop="nrfb_lanmu" data-lc-type="options" data-lc-table="lc_nrfb" data-lc-desc="内容栏目">
                    <span v-if="isReadOnly">{{ getLabel(nrfbLanmuOptions, form.nrfb_lanmu) }}</span>
                    <el-select v-else v-model="form.nrfb_lanmu" placeholder="请选择内容栏目" style="width: 100%">
                      <el-option v-for="item in nrfbLanmuOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_category_id -->
                  <el-form-item label="来源" prop="category_id" data-lc-type="tree" data-lc-table="lc_nrfb" data-lc-desc="来源">
                    <span v-if="isReadOnly">{{ getLabel(categoryIdOptions, form.category_id) }}</span>
                    <el-cascader
                      v-else
                      v-model="form.category_id"
                      :options="categoryIdOptions"
                      :props="{ label: 'name', value: 'id', children: 'children', emitPath: false }"
                      placeholder="请选择来源"
                      style="width: 100%"
                    />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="发布信息">
              <h4 class="section-title">发布信息</h4>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_zuozhe -->
                  <el-form-item label="作者" prop="nrfb_zuozhe" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="作者">
                    <span v-if="isReadOnly">{{ form.nrfb_zuozhe }}</span>
                    <el-input v-else v-model="form.nrfb_zuozhe" placeholder="请输入作者" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_fabu_riqi -->
                  <el-form-item label="发布日期" prop="nrfb_fabu_riqi" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="发布日期">
                    <span v-if="isReadOnly">{{ form.nrfb_fabu_riqi }}</span>
                    <el-date-picker v-else v-model="form.nrfb_fabu_riqi" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_guanjianci -->
                  <el-form-item label="关键词" prop="nrfb_guanjianci" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="关键词">
                    <span v-if="isReadOnly">{{ form.nrfb_guanjianci }}</span>
                    <el-input v-else v-model="form.nrfb_guanjianci" placeholder="请输入关键词" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_shenhe_zhuangtai -->
                  <el-form-item label="审核状态" prop="nrfb_shenhe_zhuangtai" data-lc-type="options" data-lc-table="lc_nrfb" data-lc-desc="审核状态">
                    <span v-if="isReadOnly">{{ getLabel(nrfbShenheZhuangtaiOptions, form.nrfb_shenhe_zhuangtai) }}</span>
                    <el-select v-else v-model="form.nrfb_shenhe_zhuangtai" placeholder="请选择审核状态" style="width: 100%">
                      <el-option v-for="item in nrfbShenheZhuangtaiOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="摘要信息">
              <h4 class="section-title">摘要信息</h4>
              <el-row :gutter="20">
                <el-col :span="24">
                  <!-- LC_DYNAMIC_START: field_summary -->
                  <el-form-item label="摘要" prop="summary" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="摘要">
                    <span v-if="isReadOnly">{{ form.summary }}</span>
                    <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="内容信息">
              <h4 class="section-title">内容信息</h4>
              <el-row :gutter="20">
                <el-col :span="24">
                  <!-- LC_DYNAMIC_START: field_nrfb_neirong -->
                  <el-form-item label="内容" prop="nrfb_neirong" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="内容">
                    <div v-if="isReadOnly" v-html="form.nrfb_neirong" class="editor-content-view"></div>
                    <Editor v-else v-model="form.nrfb_neirong" :min-height="500" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="缩略图与多媒体资源">
              <h4 class="section-title">缩略图与多媒体资源</h4>
              <el-row :gutter="20">
                <el-col :span="12" class="left-col">
                  <div class="simple-fields">
                    <!-- LC_DYNAMIC_START: field_nrfb_shifou_zhiding -->
                    <el-form-item label="是否置顶" prop="nrfb_shifou_zhiding" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="是否置顶">
                      <el-switch v-model="form.nrfb_shifou_zhiding" :disabled="isReadOnly" />
                    </el-form-item>
                    <!-- LC_DYNAMIC_END -->
                    <!-- LC_DYNAMIC_START: field_nrfb_shifou_tuijian -->
                    <el-form-item label="是否推荐" prop="nrfb_shifou_tuijian" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="是否推荐">
                      <el-switch v-model="form.nrfb_shifou_tuijian" :disabled="isReadOnly" />
                    </el-form-item>
                    <!-- LC_DYNAMIC_END -->
                  </div>
                </el-col>
                <el-col :span="12" class="right-col">
                  <div class="media-fields">
                    <!-- LC_DYNAMIC_START: field_nrfb_suoetu -->
                    <el-form-item label="缩略图" prop="nrfb_suoetu" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="缩略图">
                      <image-upload v-model="form.nrfb_suoetu" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
                    </el-form-item>
                    <!-- LC_DYNAMIC_END -->
                    <!-- LC_DYNAMIC_START: field_nrfb_shipin -->
                    <el-form-item label="视频" prop="nrfb_shipin" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="视频">
                      <audio-upload v-model="form.nrfb_shipin" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
                    </el-form-item>
                    <!-- LC_DYNAMIC_END -->
                    <!-- LC_DYNAMIC_START: field_nrfb_yinpin -->
                    <el-form-item label="音频" prop="nrfb_yinpin" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="音频">
                      <video-upload v-model="form.nrfb_yinpin" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
                    </el-form-item>
                    <!-- LC_DYNAMIC_END -->
                  </div>
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="附件信息">
              <h4 class="section-title">附件信息</h4>
              <el-row :gutter="20">
                <el-col :span="24">
                  <!-- LC_DYNAMIC_START: field_attachment -->
                  <el-form-item label="附件" prop="attachment" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="附件">
                    <file-upload v-model="form.attachment" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-section" data-lc-desc="系统信息">
              <h4 class="section-title">系统信息</h4>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_nrfb_liulanliang -->
                  <el-form-item label="浏览量" prop="nrfb_liulanliang" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="浏览量">
                    <span v-if="isReadOnly">{{ form.nrfb_liulanliang }}</span>
                    <el-input-number v-else v-model="form.nrfb_liulanliang" :min="0" placeholder="请输入浏览量" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_user_id -->
                  <el-form-item label="创建者id" prop="user_id" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="创建者id">
                    <span v-if="isReadOnly">{{ form.user_id }}</span>
                    <el-input-number v-else v-model="form.user_id" placeholder="请输入创建者id" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_dept_id -->
                  <el-form-item label="创建者所在部门id" prop="dept_id" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="创建者所在部门id">
                    <span v-if="isReadOnly">{{ form.dept_id }}</span>
                    <el-input-number v-else v-model="form.dept_id" placeholder="请输入创建者所在部门id" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_unit_id -->
                  <el-form-item label="创建者所在单位id" prop="unit_id" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="创建者所在单位id">
                    <span v-if="isReadOnly">{{ form.unit_id }}</span>
                    <el-input-number v-else v-model="form.unit_id" placeholder="请输入创建者所在单位id" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_create_time -->
                  <el-form-item label="创建时间" prop="create_time" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="创建时间">
                    <span v-if="isReadOnly">{{ form.create_time }}</span>
                    <el-date-picker v-else v-model="form.create_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期" style="width: 100%" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_update_time -->
                  <el-form-item label="修改时间" prop="update_time" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="修改时间">
                    <span v-if="isReadOnly">{{ form.update_time }}</span>
                    <el-date-picker v-else v-model="form.update_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期" style="width: 100%" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <!-- LC_DYNAMIC_START: field_audit_status -->
                  <el-form-item label="数据审核状态" prop="audit_status" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="数据审核状态">
                    <span v-if="isReadOnly">{{ form.audit_status }}</span>
                    <el-input v-else v-model="form.audit_status" placeholder="请输入数据审核状态" />
                  </el-form-item>
                  <!-- LC_DYNAMIC_END -->
                </el-col>
              </el-row>
            </div>

            <div class="form-actions">
              <el-button v-if="!isReadOnly" type="primary" @click="submitForm">提交</el-button>
              <el-button v-if="!isReadOnly" @click="handleReset">重置</el-button>
            </div>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 内容明细页签（工具栏 + 表格由平台按 SFC_DEFAULT_LIST 注入） -->
      <el-tab-pane label="内容明细" name="detail">
        <!-- LC_DYNAMIC_START: table_lc_nrmx -->
        <div data-lc-type="table" data-lc-table="lc_nrmx" data-lc-desc="内容明细子表" data-lc-var-prefix="nrmx" data-lc-parent-key="parent_id">
          <!-- SFC_DEFAULT_LIST -->
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 操作日志页签 -->
      <el-tab-pane label="操作日志" name="log">
        <!-- LC_DYNAMIC_START: timeline_operate_log -->
        <div data-lc-type="timeline" data-lc-table="" data-lc-desc="操作日志">
          <el-timeline v-loading="auditLogLoading">
            <el-timeline-item
              v-for="item in auditLogs"
              :key="item.id"
              :timestamp="item.create_time"
              placement="top"
            >
              <p>{{ item.operator_name }}：{{ item.action_name }}</p>
              <p v-if="item.remark" class="log-remark">{{ item.remark }}</p>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-if="!auditLogLoading && !auditLogs.length" description="暂无操作记录" />
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>

    <!-- 内容明细弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="detailDialogTitle"
      width="70%"
      destroy-on-close
      :close-on-click-modal="false"
      @close="handleDetailDialogClose"
    >
      <dynamic-renderer
        v-if="detailDialogVisible"
        :path="getRoutePath(detailFormPagePath)"
        :id="detailFormId"
        :mode="detailFormMode"
        @success="handleDetailFormSuccess"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});
const emit = defineEmits(['success']);

const route = useRoute();
const router = useRouter();

const activeTab = ref('basic');
const formRef = ref(null);
const tableName = ref('lc_nrfb');

const recordId = computed(() => props.id || route.query.id || route.params.id || '');
const formMode = computed(() => {
  let m = (props.mode || route.query.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});
const isReadOnly = computed(() => formMode.value === 'view');

const form = reactive({
  id: '',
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
  nrfb_suoetu: [],
  nrfb_shipin: [],
  nrfb_yinpin: [],
  attachment: [],
  nrfb_liulanliang: 0,
  user_id: undefined,
  dept_id: undefined,
  unit_id: undefined,
  create_time: '',
  update_time: '',
  audit_status: ''
});

const formRules = reactive({
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  nrfb_lanmu: [{ required: true, message: '请选择内容栏目', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择来源', trigger: 'change' }],
  nrfb_fabu_riqi: [{ required: true, message: '请选择发布日期', trigger: 'change' }],
  nrfb_shenhe_zhuangtai: [{ required: true, message: '请选择审核状态', trigger: 'change' }]
});

const nrfbLanmuOptions = ref([]);
const categoryIdOptions = ref([]);
const nrfbShenheZhuangtaiOptions = ref([]);

const getLabel = (options, value) => {
  if (!options || !options.length || value === undefined || value === null || value === '') return value;
  const stack = [...options];
  while (stack.length) {
    const node = stack.pop();
    if (String(node.id) === String(value)) return node.name || node.label;
    if (node.children?.length) stack.push(...node.children);
  }
  return value;
};

const getUploadAction = (tName) => `${import.meta.env.VITE_APP_BASE_API || ''}/lowCode/file/upload/${tName}`;

const loadNrfbLanmuOptions = async () => {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_nrfb_nrfb_lanmu' } });
  if (res.code === 200) nrfbLanmuOptions.value = res.data || [];
};

const loadCategoryIdOptions = async () => {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_nrfb_category_id' } });
  if (res.code === 200) categoryIdOptions.value = res.data || [];
};

const loadNrfbShenheZhuangtaiOptions = async () => {
  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: 'lc_nrfb_nrfb_shenhe_zhuangtai' } });
  if (res.code === 200) nrfbShenheZhuangtaiOptions.value = res.data || [];
};

const parseUploadFields = (row) => {
  ['nrfb_suoetu', 'attachment', 'nrfb_shipin', 'nrfb_yinpin'].forEach((key) => {
    if (row[key] && typeof row[key] === 'string') {
      try {
        form[key] = JSON.parse(row[key]);
      } catch (e) {
        form[key] = [];
      }
    } else if (!row[key]) {
      form[key] = [];
    }
  });
};

const stringifyUploadFields = (data) => {
  const postData = { ...data };
  ['nrfb_suoetu', 'attachment', 'nrfb_shipin', 'nrfb_yinpin'].forEach((key) => {
    if (Array.isArray(postData[key])) postData[key] = JSON.stringify(postData[key]);
  });
  return postData;
};

const getDetail = async () => {
  if (!recordId.value) return;
  const res = await request.get(`/lowCode/data/lc_nrfb/${recordId.value}`);
  if (res.code === 200 && res.data) {
    parseUploadFields(res.data);
    Object.assign(form, res.data);
  }
};

const submitForm = async () => {
  if (isReadOnly.value || !formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    const isEdit = formMode.value === 'update' || formMode.value === 'edit';
    const postData = stringifyUploadFields(form);
    if (formMode.value === 'copy') delete postData.id;
    const url = isEdit ? `/lowCode/data/lc_nrfb/${recordId.value}` : '/lowCode/data/lc_nrfb';
    const method = isEdit ? 'put' : 'post';
    const res = await request({ url, method, data: postData });
    if (res.code === 200) {
      ElMessage.success(isEdit ? '修改成功' : '保存成功');
      const newId = res.data?.id || res.data || res.id;
      emit('success', newId);
      if (newId && !props.id) {
        router.replace({ path: route.path, query: { ...route.query, mode: 'view', id: newId } });
      } else {
        getDetail();
      }
    }
  });
};

const handleReset = () => {
  formRef.value?.resetFields();
  if (recordId.value) getDetail();
};

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  const p = path.startsWith('/') ? path : `/${path}`;
  return appId ? `/app/${appId}${p}` : p;
};

// ------------- 内容明细子表（lc_nrmx）-------------
const nrmxList = ref([]);
const nrmxTotal = ref(0);
const nrmxLoading = ref(false);
const selectedNrmxList = ref([]);
const nrmxQueryParams = reactive({ pageNum: 1, pageSize: 10, parent_id: '' });

const getNrmxList = async () => {
  if (!form.id && !recordId.value) return;
  nrmxLoading.value = true;
  try {
    nrmxQueryParams.parent_id = form.id || recordId.value;
    const res = await request.get('/lowCode/data/lc_nrmx/list', { params: nrmxQueryParams });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.rows || []);
      nrmxList.value = rows;
      nrmxTotal.value = res.total || rows.length;
    }
  } finally {
    nrmxLoading.value = false;
  }
};

const handleNrmxSelectionChange = (rows) => {
  selectedNrmxList.value = rows;
};

const detailDialogVisible = ref(false);
const detailFormPagePath = ref('/dynamic/lc_nrmx/form');
const detailFormId = ref('');
const detailFormMode = ref('add');
const detailDialogTitle = computed(() => {
  if (detailFormMode.value === 'add') return '新增内容明细';
  if (detailFormMode.value === 'update') return '修改内容明细';
  return '查看内容明细';
});

const handleAddNrmx = () => {
  detailFormId.value = '';
  detailFormMode.value = 'add';
  detailDialogVisible.value = true;
};

const handleEditNrmx = (row) => {
  detailFormId.value = row.id;
  detailFormMode.value = 'update';
  detailDialogVisible.value = true;
};

const handleDeleteNrmx = async (row) => {
  await ElMessageBox.confirm('确认删除该明细？', '提示', { type: 'warning' });
  const res = await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  if (res.code === 200) {
    ElMessage.success('删除成功');
    getNrmxList();
  }
};

const handleBatchDeleteNrmx = async () => {
  if (!selectedNrmxList.value.length) return;
  await ElMessageBox.confirm('确认删除选中明细？', '提示', { type: 'warning' });
  for (const row of selectedNrmxList.value) {
    await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  }
  selectedNrmxList.value = [];
  getNrmxList();
};

const handleDetailFormSuccess = () => {
  detailDialogVisible.value = false;
  getNrmxList();
};

const handleDetailDialogClose = () => {
  getNrmxList();
};

// ------------- 操作日志时间线 -------------
const auditLogs = ref([]);
const auditLogLoading = ref(false);

const loadAuditLogs = async () => {
  if (!recordId.value) return;
  auditLogLoading.value = true;
  try {
    const res = await request.get('/lowCode/data/lc_nrfb/operateLog', { params: { id: recordId.value } });
    if (res.code === 200) {
      auditLogs.value = Array.isArray(res.data) ? res.data : (res.rows || []);
    }
  } finally {
    auditLogLoading.value = false;
  }
};

const handleTabChange = (name) => {
  if (name === 'detail') getNrmxList();
  if (name === 'log') loadAuditLogs();
};

watch(
  () => [recordId.value, formMode.value],
  ([id, mode]) => {
    if (id && !['add', 'copy'].includes(mode)) {
      form.id = id;
      getDetail();
    }
  },
  { immediate: true }
);

onMounted(async () => {
  await Promise.all([loadNrfbLanmuOptions(), loadCategoryIdOptions(), loadNrfbShenheZhuangtaiOptions()]);
  if (activeTab.value === 'detail') getNrmxList();
  if (activeTab.value === 'log') loadAuditLogs();
});
</script>

<style scoped>
.nrfb-detail-page {
  padding: 20px;
}

.form-section {
  margin-bottom: 20px;
  padding: 15px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 15px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
  color: #303133;
}

.left-col,
.right-col {
  display: flex;
  flex-direction: column;
}

.media-fields,
.simple-fields {
  display: flex;
  flex-direction: column;
}

.form-actions {
  padding: 20px 0;
  text-align: center;
  border-top: 1px solid #ebeef5;
}

.sub-table-toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 10px;
}

.log-remark {
  color: #909399;
  font-size: 12px;
}

.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
}
</style>
