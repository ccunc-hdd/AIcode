<template>
<div class="content-publish-detail" data-lc-page="standalone_form" data-lc-table="lc_nrfb">
    <el-tabs :model-value="activeTab" type="border-card" @update:model-value="activeTab = $event" @tab-change="handleTabChange">
      <!-- 基本信息 Tab -->
      <el-tab-pane label="基本信息" name="basic">
        <el-form ref="formRef" :model="form" label-width="120px" class="basic-form">
          <!-- 字段分组一：基础信息 -->
          <div class="field-group">
            <h5 class="group-title">基础信息</h5>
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
                <el-form-item label="内容栏目" prop="nrfb_lanmu" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="内容栏目">
                  <span v-if="isReadOnly">{{ getLabel(nrfbLanmuOptions, form.nrfb_lanmu) }}</span>
              <el-select v-else v-model="form.nrfb_lanmu" placeholder="请选择内容栏目" style="width: 100%">
                <el-option v-for="item in nrfbLanmuOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: field_category_id -->
                <el-form-item label="来源" prop="category_id" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="来源">
                  <span v-if="isReadOnly">{{ getLabel(categoryIdOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="categoryIdOptions" :props="{ label: 'name', value: 'id', children: 'children', emitPath: false }" placeholder="请选择来源" style="width: 100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 字段分组二：发布信息 -->
          <div class="field-group">
            <h5 class="group-title">发布信息</h5>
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
              <el-date-picker v-else v-model="form.nrfb_fabu_riqi" type="date" placeholder="选择日期" style="width: 100%" />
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
                <el-form-item label="审核状态" prop="nrfb_shenhe_zhuangtai" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="审核状态">
                  <span v-if="isReadOnly">{{ getLabel(nrfbShenheZhuangtaiOptions, form.nrfb_shenhe_zhuangtai) }}</span>
              <el-select v-else v-model="form.nrfb_shenhe_zhuangtai" placeholder="请选择审核状态" style="width: 100%">
                <el-option v-for="item in nrfbShenheZhuangtaiOptions" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 字段分组三：摘要信息 -->
          <div class="field-group">
            <h5 class="group-title">摘要信息</h5>
            <el-row>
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

          <!-- 字段分组四：内容信息 -->
          <div class="field-group">
            <h5 class="group-title">内容信息</h5>
            <el-row>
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

          <!-- 字段分组五：缩略图与多媒体资源 -->
          <div class="field-group">
            <h5 class="group-title">缩略图与多媒体资源</h5>
            <el-row :gutter="20">
              <el-col :span="12">
                <div class="left-simple-fields">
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
              <el-col :span="12">
                <div class="right-media-fields">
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

          <!-- 字段分组六：附件信息 -->
          <div class="field-group">
            <h5 class="group-title">附件信息</h5>
            <el-row>
              <el-col :span="24">
                <!-- LC_DYNAMIC_START: field_attachment -->
                <el-form-item label="附件" prop="attachment" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="附件">
                  <file-upload v-model="form.attachment" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 字段分组七：系统信息 -->
          <div class="field-group">
            <h5 class="group-title">系统信息</h5>
            <el-row :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: field_nrfb_liulanliang -->
                <el-form-item label="浏览量" prop="nrfb_liulanliang" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="浏览量">
                  <span v-if="isReadOnly">{{ form.nrfb_liulanliang }}</span>
              <el-input-number v-else v-model="form.nrfb_liulanliang" placeholder="请输入浏览量" />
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
              <el-date-picker v-else v-model="form.create_time" type="date" placeholder="选择日期" style="width: 100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: field_update_time -->
                <el-form-item label="修改时间" prop="update_time" data-lc-type="relate" data-lc-table="lc_nrfb" data-lc-desc="修改时间">
                  <span v-if="isReadOnly">{{ form.update_time }}</span>
              <el-date-picker v-else v-model="form.update_time" type="date" placeholder="选择日期" style="width: 100%" />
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

          <!-- 操作按钮 -->
          <div class="form-actions" style="text-align: right; margin-top: 20px;">
            <el-button type="primary" @click="submitForm">提交</el-button>
            <el-button @click="resetForm">重置</el-button>
          </div>
        </el-form>
      </el-tab-pane>

      <!-- 内容明细 Tab -->
      <el-tab-pane label="内容明细" name="details">
        <!-- LC_DYNAMIC_START: table_lc_nrmx -->
          <div data-lc-type="table" data-lc-table="lc_nrmx" data-lc-desc="lc_nrmx">
        <div class="sub-table-toolbar" style="margin-bottom: 10px;">
          <el-button type="primary" icon="Plus" @click="handleAddNrmx">新增</el-button>
          <el-button type="danger" icon="Delete" :disabled="!selectedNrmxList || !selectedNrmxList.length" @click="handleBatchDeleteNrmx">删除</el-button>
        </div>
        <el-table v-loading="nrmxLoading" :data="nrmxList" @selection-change="handleNrmxSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true" />
          <el-table-column label="序号" align="center" prop="xh" :show-overflow-tooltip="true" />
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="160">
            <template #default="scope">
              <el-button link type="primary" icon="Edit" @click="handleEditNrmx(scope.row)">修改</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDeleteNrmx(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="nrmxTotal>0" :total="nrmxTotal" v-model:page="nrmxQueryParams.pageNum" v-model:limit="nrmxQueryParams.pageSize" @pagination="getNrmxList" />
          </div>
          <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 操作日志 Tab -->
      <el-tab-pane label="操作日志" name="logs">
        <!-- LC_DYNAMIC_START: table_lc_nrfb_audit_log -->
          <div data-lc-type="table" data-lc-table="lc_nrfb" data-lc-desc="lc_nrfb">
        <div class="sub-table-toolbar" style="margin-bottom: 10px;">
          <el-button type="primary" icon="Plus" @click="handleAddNrfbAuditLog">新增</el-button>
          <el-button type="danger" icon="Delete" :disabled="!selectedNrfbAuditLogList || !selectedNrfbAuditLogList.length" @click="handleBatchDeleteNrfbAuditLog">删除</el-button>
        </div>
        <el-table v-loading="nrfbAuditLogLoading" :data="nrfbAuditLogList" @selection-change="handleNrfbAuditLogSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true" />
          <el-table-column label="副标题" align="center" prop="fbt" :show-overflow-tooltip="true" />
          <el-table-column label="来源" align="center">
            <template #default="scope">
              <span>{{ getLabel(category_idOptions, scope.row.category_id) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="作者" align="center" prop="nrfb_zuozhe" :show-overflow-tooltip="true" />
          <el-table-column label="摘要" align="center" prop="summary" :show-overflow-tooltip="true" />
          <el-table-column label="关键词" align="center" prop="nrfb_guanjianci" :show-overflow-tooltip="true" />
          <el-table-column label="是否置顶" align="center" prop="nrfb_shifou_zhiding" :show-overflow-tooltip="true" />
          <el-table-column label="是否推荐" align="center" prop="nrfb_shifou_tuijian" :show-overflow-tooltip="true" />
          <el-table-column label="附件" align="center" width="120">
            <template #default="scope">
              <span>{{ scope.row.attachment }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="160">
            <template #default="scope">
              <el-button link type="primary" icon="Edit" @click="handleEditNrfbAuditLog(scope.row)">修改</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDeleteNrfbAuditLog(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="nrfbAuditLogTotal>0" :total="nrfbAuditLogTotal" v-model:page="nrfbAuditLogQueryParams.pageNum" v-model:limit="nrfbAuditLogQueryParams.pageSize" @pagination="getNrfbAuditLogList" />
          </div>
          <!-- LC_DYNAMIC_END -->
      </el-tab-pane>
    </el-tabs>

    <!-- 内容明细增改查弹窗 -->
    <el-dialog :model-value="showDetailDialog" :title="dialogTitle" width="700px" :close-on-click-modal="false" @close="handleDetailDialogClose" @update:model-value="showDetailDialog = $event">
      <dynamic-renderer v-if="showDetailDialog" :path="getRoutePath('/form/lc_nrmx')" :id="detailId" :mode="detailMode" @success="handleDetailSuccess" />
    </el-dialog>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router';
const route = useRoute();

const props = defineProps({ id: [String, Number], mode: { type: String } });
const recordId = computed(() => props.id || route.query.id || route.params.id || '');
const emit = defineEmits(['success']);
const tableName = ref('lc_nrfb');
const deptTree = ref([]);
const loadDeptTree = async () => {
  const res = await request.get('/system/user/deptTree');
  if (res.code === 200) {
    const raw = res.data || res.rows || [];
    deptTree.value = Array.isArray(raw) ? raw : [raw];
  }
};

const resolveTreeNodeLabel = (node) => node?.name || node?.label || node?.deptName || node?.nodeName || '';
const flattenTreeToOptions = (nodes) => {
  const flat = [];
  const traverse = (list) => {
    (list || []).forEach(node => {
      flat.push({ id: node.id, name: resolveTreeNodeLabel(node) });
      if (node.children && node.children.length) traverse(node.children);
    });
  };
  traverse(nodes);
  return flat;
};

/* __LC_PLATFORM_CRUD_START__ */
const formRef = ref(null);
const form = reactive({
  id: '',
  title: '',
  fbt: '',
  category_id: '',
  nrfb_zuozhe: '',
  nrfb_lanmu: '',
  nrfb_fabu_riqi: '',
  summary: '',
  nrfb_guanjianci: '',
  nrfb_liulanliang: '',
  nrfb_shifou_zhiding: '',
  nrfb_shifou_tuijian: '',
  nrfb_shenhe_zhuangtai: '',
  nrfb_suoetu: '',
  attachment: '',
  nrfb_shipin: '',
  nrfb_yinpin: '',
  nrfb_neirong: '',
  related_nrmx: ''
});
const rules = reactive({
});
const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});
const isReadOnly = computed(() => formMode.value === 'view');
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};

const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`;

const getDetail = async () => {
  if (!recordId.value) return;
  const res = await request.get(`/lowCode/data/lc_nrfb/${recordId.value}`);
  if (res.code === 200 && res.data) {
    if (res.data.nrfb_suoetu && typeof res.data.nrfb_suoetu === 'string') {
      try { form.nrfb_suoetu = JSON.parse(res.data.nrfb_suoetu); } catch (e) { form.nrfb_suoetu = []; }
    } else if (!res.data.nrfb_suoetu) { form.nrfb_suoetu = []; }
    if (res.data.attachment && typeof res.data.attachment === 'string') {
      try { form.attachment = JSON.parse(res.data.attachment); } catch (e) { form.attachment = []; }
    } else if (!res.data.attachment) { form.attachment = []; }
    Object.assign(form, res.data);
      // __LC_GETDETAIL_ENRICH_PATCHED__
      await (typeof enrichSystemDisplayFields === 'function' ? enrichSystemDisplayFields() : __lcEnrichSystemDisplayFields());
  }
};
const handleReset = () => {
  formRef.value?.resetFields?.();
  if (typeof getDetail === 'function') getDetail();
};
const submitForm = async () => {
  if (formMode.value === 'view') return;
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    const postData = { ...form };
    if (Array.isArray(postData.nrfb_suoetu)) postData.nrfb_suoetu = JSON.stringify(postData.nrfb_suoetu);
    if (Array.isArray(postData.attachment)) postData.attachment = JSON.stringify(postData.attachment);
    const isEdit = formMode.value === 'update' || formMode.value === 'edit';
    if (formMode.value === 'copy') delete postData.id;
    const res = await request({ url: `/lowCode/data/lc_nrfb`, method: isEdit ? 'put' : 'post', data: postData });
    if (res.code === 200) {
      ElMessage.success(isEdit ? '修改成功' : '保存成功');
    const newId = res.data?.id || res.data || res.id;
    if (newId) form.id = newId;
    getDetail();
    emit('success', newId);
    }
  });
};
const nrmxList = ref([]);
const nrmxTotal = ref(0);
const nrmxLoading = ref(false);
const selectedNrmxList = ref([]);
const nrmxQueryParams = reactive({ pageNum: 1, pageSize: 10, nrfb_id: '' });
const getNrmxList = async () => {
  nrmxLoading.value = true;
  try {
    const fk = form.id || (typeof recordId !== 'undefined' ? recordId?.value : null) || selectedRow?.value?.id;
    nrmxQueryParams.nrfb_id = fk || '';
    const res = await request.get(`/lowCode/data/lc_nrmx/list`, { params: nrmxQueryParams });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.rows || []);
      nrmxList.value = rows;
      nrmxTotal.value = res.total || rows.length;
    }
  } finally {
    nrmxLoading.value = false;
  }
};
const handleNrmxSelectionChange = (rows) => { selectedNrmxList.value = rows; };
const handleAddNrmx = () => { /* 子表新增由平台列表工具栏触发 */ };
const handleEditNrmx = (row) => { /* 子表修改 */ };
const handleDeleteNrmx = async (row) => {
  if (!row?.id) return;
  const res = await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  if (res.code === 200) { ElMessage.success('删除成功'); getNrmxList(); }
};
const handleBatchDeleteNrmx = async () => {
  for (const row of selectedNrmxList.value) {
    await request.delete(`/lowCode/data/lc_nrmx/${row.id}`);
  }
  selectedNrmxList.value = [];
  getNrmxList();
};
const nrfbAuditLogList = ref([]);
const nrfbAuditLogTotal = ref(0);
const nrfbAuditLogLoading = ref(false);
const selectedNrfbAuditLogList = ref([]);
const nrfbAuditLogQueryParams = reactive({ pageNum: 1, pageSize: 10, nrfb_id: '' });
const getNrfbAuditLogList = async () => {
  nrfbAuditLogLoading.value = true;
  try {
    const fk = form.id || (typeof recordId !== 'undefined' ? recordId?.value : null) || selectedRow?.value?.id;
    nrfbAuditLogQueryParams.nrfb_id = fk || '';
    const res = await request.get(`/lowCode/data/lc_nrfb_audit_log/list`, { params: nrfbAuditLogQueryParams });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.rows || []);
      nrfbAuditLogList.value = rows;
      nrfbAuditLogTotal.value = res.total || rows.length;
    }
  } finally {
    nrfbAuditLogLoading.value = false;
  }
};
const handleNrfbAuditLogSelectionChange = (rows) => { selectedNrfbAuditLogList.value = rows; };
const handleAddNrfbAuditLog = () => { /* 子表新增由平台列表工具栏触发 */ };
const handleEditNrfbAuditLog = (row) => { /* 子表修改 */ };
const handleDeleteNrfbAuditLog = async (row) => {
  if (!row?.id) return;
  const res = await request.delete(`/lowCode/data/lc_nrfb_audit_log/${row.id}`);
  if (res.code === 200) { ElMessage.success('删除成功'); getNrfbAuditLogList(); }
};
const handleBatchDeleteNrfbAuditLog = async () => {
  for (const row of selectedNrfbAuditLogList.value) {
    await request.delete(`/lowCode/data/lc_nrfb_audit_log/${row.id}`);
  }
  selectedNrfbAuditLogList.value = [];
  getNrfbAuditLogList();
};
/* __LC_PLATFORM_CRUD_END__ */

import { watch,  ref, reactive, onMounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_END__ */

/* __LC_CUSTOM_START__ */

/* __LC_CUSTOM_END__ */
/* __LC_CUSTOM_END__ */

const activeTab = ref('basic');
const handleTabChange = (tabName) => { activeTab.value = tabName; };
const resetForm = () => { formRef.value?.resetFields?.(); };
const nrfbLanmuOptions = ref([]);
const categoryIdOptions = ref([]);
const nrfbShenheZhuangtaiOptions = ref([]);
const category_idOptions = ref([]);
const loading = ref(false);
const total = ref(0);
const loadNrmxList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("Nrmx") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      nrmxList.value = res.rows;
    }
  } catch (error) {
    console.error('加载Nrmx列表失败:', error);
  }
};
const loadNrfbAuditLogList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("NrfbAuditLog") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      nrfbAuditLogList.value = res.rows;
    }
  } catch (error) {
    console.error('加载NrfbAuditLog列表失败:', error);
  }
};
const loadSelectedNrmxList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("SelectedNrmx") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      selectedNrmxList.value = res.rows;
    }
  } catch (error) {
    console.error('加载SelectedNrmx列表失败:', error);
  }
};
const loadGetNrmxList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("GetNrmx") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      getNrmxList.value = res.rows;
    }
  } catch (error) {
    console.error('加载GetNrmx列表失败:', error);
  }
};
const loadSelectedNrfbAuditLogList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("SelectedNrfbAuditLog") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      selectedNrfbAuditLogList.value = res.rows;
    }
  } catch (error) {
    console.error('加载SelectedNrfbAuditLog列表失败:', error);
  }
};
const loadGetNrfbAuditLogList = async () => {
  try {
    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase("GetNrfbAuditLog") + '/list', {
      params: { pageNum: 1, pageSize: 10 }
    });
    if (res.rows) {
      getNrfbAuditLogList.value = res.rows;
    }
  } catch (error) {
    console.error('加载GetNrfbAuditLog列表失败:', error);
  }
};
const handleDetailDialogClose = () => { getDetail(); };
const handleDetailSuccess = () => {};

const handleFormSubmitSuccess = (savedId) => {
  const targetId = savedId || recordId.value;
  emit('success', targetId);
  if (!props.id) {
    router.replace({ path: route.path, query: { ...route.query, mode: 'view', id: targetId } });
  }
};


// __LC_SYSTEM_INFO_FILL__
let __lcDeptTreeCache = null;
function __lcResolveDeptTreeLabel(tree, id) {
  if (id === undefined || id === null || id === '' || !tree?.length) return '';
  const stack = [...tree];
  while (stack.length) {
    const node = stack.pop();
    if (String(node.id) === String(id)) return node.label || node.deptName || node.name || '';
    if (node.children?.length) stack.push(...node.children);
  }
  return '';
}
async function __lcLoadDeptTreeCache() {
  if (__lcDeptTreeCache) return __lcDeptTreeCache;
  try {
    const res = await request.get('/system/user/deptTree');
    if (res.code === 200) __lcDeptTreeCache = res.data || [];
  } catch (e) { /* ignore */ }
  return __lcDeptTreeCache || [];
}
function __lcFirstExistingKey(obj, keys) {
  for (const k of keys) {
    if (k && Object.prototype.hasOwnProperty.call(obj, k)) return k;
  }
  return '';
}
function __lcIsEmpty(v) { return v === undefined || v === null || v === ''; }
function __lcTryFillDisplayFromId(tree, idKey, idVal) {
  const m = String(idKey).match(/^(.*?)(?:_id|Id)$/);
  if (!m) return;
  const prefix = m[1];
  if (!prefix) return;
  const candidates = [
    prefix + '_name',
    prefix + 'Name',
    prefix + '_label',
    prefix + 'Label',
  ];
  const nameKey = __lcFirstExistingKey(form, candidates);
  if (!nameKey) return;
  if (!__lcIsEmpty(form[nameKey])) return;
  const label = __lcResolveDeptTreeLabel(tree, idVal);
  if (!__lcIsEmpty(label)) form[nameKey] = label;
}
async function __lcEnrichSystemDisplayFields() {
  const tree = await __lcLoadDeptTreeCache();
  Object.keys(form || {}).forEach((key) => {
    if (!key || !/(?:_id|Id)$/.test(key)) return;
    const idVal = form[key];
    if (__lcIsEmpty(idVal)) return;
    __lcTryFillDisplayFromId(tree, key, idVal);
  });
}
async function __lcFillSystemDisplayFieldsForAdd() {
  try {
    const res = await request.get('/getInfo');
    if (res.code !== 200 || !res.user) return;
    const user = res.user;
    const tree = await __lcLoadDeptTreeCache();
    const creatorKey = __lcFirstExistingKey(form, ['create_by', 'createBy', 'creator', 'creatorName']);
    if (creatorKey && __lcIsEmpty(form[creatorKey])) form[creatorKey] = user.userName || user.nickName || '';
    // 常见 id 字段回填（如果表单存在对应字段再赋值，避免写死强依赖）
    const deptIdKey = __lcFirstExistingKey(form, ['dept_id', 'deptId']);
    if (deptIdKey && user.deptId && __lcIsEmpty(form[deptIdKey])) form[deptIdKey] = user.deptId;
    const unitIdKey = __lcFirstExistingKey(form, ['unit_id', 'unitId', 'org_id', 'orgId']);
    if (unitIdKey && user.unitId && __lcIsEmpty(form[unitIdKey])) form[unitIdKey] = user.unitId;
    const userIdKey = __lcFirstExistingKey(form, ['user_id', 'userId', 'create_user_id', 'createUserId']);
    if (userIdKey && user.id && __lcIsEmpty(form[userIdKey])) form[userIdKey] = user.id;
    // 将新增模式补齐的 id 再统一回填显示字段
    Object.keys(form || {}).forEach((key) => {
      if (!key || !/(?:_id|Id)$/.test(key)) return;
      const idVal = form[key];
      if (__lcIsEmpty(idVal)) return;
      __lcTryFillDisplayFromId(tree, key, idVal);
    });
  } catch (e) { /* ignore */ }
}
watch(() => formMode.value, (mode) => {
  if (mode === 'add' || mode === 'copy') {
    if (typeof fillSystemDisplayFieldsForAdd === 'function') fillSystemDisplayFieldsForAdd();
    else __lcFillSystemDisplayFieldsForAdd();
  }
}, { immediate: true });
watch(() => [recordId.value, formMode.value], ([newId, newMode]) => {
  if (typeof isReadonly !== 'undefined') isReadonly.value = newMode === 'view';
  if (newId && !['add', 'relate'].includes(newMode)) {
    form.id = newId;
    if (typeof isNew !== 'undefined') isNew.value = false;
    if (typeof getDetail === 'function') getDetail();
    else if (typeof loadDetail === 'function') loadDetail();
  }
}, { immediate: true });
</script>

<style scoped>
.content-publish-detail {
  padding: 20px;
}
.field-group {
  margin-bottom: 20px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 15px;
  background-color: #fff;
}
.group-title {
  margin: 0 0 15px 0;
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  border-bottom: 1px solid #e4e7ed;
  padding-bottom: 8px;
}
.basic-form .el-form-item {
  margin-bottom: 18px;
}
.form-actions {
  margin-top: 30px;
}
.pagination-wrapper {
  margin-top: 15px;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>