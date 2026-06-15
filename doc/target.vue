<template>
<div class="content-publish-workbench" data-lc-zone="page-root">
    <!-- 左侧区域 35% -->
    <div class="left-panel" data-lc-zone="left-panel">
      <el-tabs v-model="leftActiveTab" class="left-tabs">
        <!-- 页签一：内容列表 -->
        <el-tab-pane label="内容列表" name="list">
          <div class="tab-content" data-lc-zone="left-tab-list">
            <!-- LC_DYNAMIC_START: table_lc_nrfb -->
            <lc-list
              ref="contentListRef"
              table-name="lc_nrfb"
              form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
              form-open-type="dialog"
              @row-click="handleRowClick"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签二：统计概览 -->
        <el-tab-pane label="统计概览" name="stats">
          <div class="tab-content" data-lc-zone="left-tab-stats">
            <!-- LC_DYNAMIC_START: stats_overview -->
            <div class="stats-container">
              <div class="stats-card" v-for="item in statsFields" :key="item.value">
                <div class="stats-label">{{ item.label }}</div>
                <div class="stats-value">{{ statsData[item.value] || 0 }}</div>
              </div>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签三：快捷操作 -->
        <el-tab-pane label="快捷操作" name="quickActions">
          <div class="tab-content" data-lc-zone="left-tab-actions">
            <!-- LC_DYNAMIC_START: quick_actions -->
            <div class="quick-actions">
              <el-button @click="handleBatchAudit">批量审核</el-button>
              <p class="hint-text">选择多条内容后可进行批量操作</p>
              <el-button @click="handleBatchTop">批量置顶</el-button>
              <p class="hint-text">选择多条内容后可进行批量操作</p>
              <el-button @click="handleBatchRecommend">批量推荐</el-button>
              <p class="hint-text">选择多条内容后可进行批量操作</p>
              <el-button @click="handleBatchDelete">批量删除</el-button>
              <p class="hint-text">选择多条内容后可进行批量操作</p>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 右侧区域 65% -->
    <div class="right-panel" data-lc-zone="right-panel">
      <el-tabs v-model="rightActiveTab" class="right-tabs">
        <!-- 页签一：内容编辑 -->
        <el-tab-pane label="内容编辑" name="edit">
          <div class="tab-content" data-lc-zone="right-tab-edit">
            <!-- LC_DYNAMIC_START: form_lc_nrfb -->
            <el-form :model="formData" :rules="formRules" ref="formRef" label-width="120px">
              <!-- 基本信息 -->
              <el-divider content-position="left">基本信息</el-divider>
              <el-form-item label="标题" prop="title" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ form.title }}</span>
<el-input v-else v-model="form.title" placeholder="请输入标题" />
              </el-form-item>
              <el-form-item label="副标题" prop="fbt" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ form.fbt }}</span>
<el-input v-else v-model="form.fbt" placeholder="请输入副标题" />
              </el-form-item>
              <el-form-item label="来源" prop="category_id" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
<el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'name', value: 'id', children: 'children', emitPath: false }" placeholder="请选择来源" style="width: 100%" />
              </el-form-item>
              <el-form-item label="作者" prop="nrfb_zuozhe" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ form.nrfb_zuozhe }}</span>
<el-input v-else v-model="form.nrfb_zuozhe" placeholder="请输入作者" />
              </el-form-item>
              <el-form-item label="内容栏目" prop="nrfb_lanmu" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ getLabel(nrfb_lanmuOptions, form.nrfb_lanmu) }}</span>
<el-select v-else v-model="form.nrfb_lanmu" placeholder="请选择内容栏目" style="width: 100%">
  <el-option v-for="item in nrfb_lanmuOptions" :key="item.id" :label="item.name" :value="item.id" />
</el-select>
              </el-form-item>
              <el-form-item label="发布日期" prop="nrfb_fabu_riqi" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ form.nrfb_fabu_riqi }}</span>
<el-date-picker v-else v-model="form.nrfb_fabu_riqi" type="date" placeholder="选择日期" style="width: 100%" />
              </el-form-item>
              <el-form-item label="是否置顶" prop="nrfb_shifou_zhiding" data-lc-type="field" data-lc-table="lc_nrfb">
                <el-switch v-model="form.nrfb_shifou_zhiding" :disabled="isReadOnly" />
              </el-form-item>
              <el-form-item label="是否推荐" prop="nrfb_shifou_tuijian" data-lc-type="field" data-lc-table="lc_nrfb">
                <el-switch v-model="form.nrfb_shifou_tuijian" :disabled="isReadOnly" />
              </el-form-item>

              <!-- 摘要与关键词 -->
              <el-divider content-position="left">摘要与关键词</el-divider>
              <el-form-item label="摘要" prop="summary" data-lc-type="field" data-lc-table="lc_nrfb">
                <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
<el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
              </el-form-item>
              <el-form-item label="关键词" prop="nrfb_guanjianci" data-lc-type="field" data-lc-table="lc_nrfb">
                <span v-if="isReadOnly">{{ form.nrfb_guanjianci }}</span>
<el-input v-else v-model="form.nrfb_guanjianci" placeholder="请输入关键词" />
              </el-form-item>

              <!-- 多媒体附件 -->
              <el-divider content-position="left">多媒体附件</el-divider>
              <el-form-item label="缩略图" prop="nrfb_suoetu" data-lc-type="field" data-lc-table="lc_nrfb">
                <image-upload v-model="form.nrfb_suoetu" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
              </el-form-item>
              <el-form-item label="附件" prop="attachment" data-lc-type="field" data-lc-table="lc_nrfb">
                <file-upload v-model="form.attachment" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
              </el-form-item>
              <el-form-item label="视频" prop="nrfb_shipin" data-lc-type="field" data-lc-table="lc_nrfb">
                <audio-upload v-model="form.nrfb_shipin" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
              </el-form-item>
              <el-form-item label="音频" prop="nrfb_yinpin" data-lc-type="field" data-lc-table="lc_nrfb">
                <video-upload v-model="form.nrfb_yinpin" :action="getUploadAction('lc_nrfb')" :disabled="isReadOnly" />
              </el-form-item>

              <!-- 内容详情 -->
              <el-divider content-position="left">内容详情</el-divider>
              <el-form-item label="内容" prop="nrfb_neirong" data-lc-type="field" data-lc-table="lc_nrfb">
                <div v-if="isReadOnly" v-html="form.nrfb_neirong" class="editor-content-view"></div>
<Editor v-else v-model="form.nrfb_neirong" :min-height="500" />
              </el-form-item>

              <!-- 关联内容明细 -->
              <el-divider content-position="left">关联内容明细</el-divider>
              <!-- LC_DYNAMIC_START: table_lc_nrmx -->
              <div data-lc-type="table" data-lc-var-prefix="nrmx" data-lc-parent-key="nrfb_id">
                <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="标题" align="center" prop="title">
            <template #default="scope">
              <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.title }}</el-button>
            </template>
          </el-table-column>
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
          <el-table-column label="附件" align="center" width="150">
            <template #default="scope">
              <div v-if="scope.row.attachment">
                <template v-if="Array.isArray(scope.row.attachment)">
                  <div v-for="(file, idx) in scope.row.attachment" :key="idx" style="margin-bottom: 5px;">
                    <template v-if="file.url && (file.url.includes('type=image') || /\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                    </template>
                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
                  </div>
                </template>
                <span v-else>{{ scope.row.attachment }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="审核状态" align="center" prop="audit_status">
            <template #default="scope">
              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="280">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="handleView(scope.row)">查看</el-button>
              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">修改</el-button>
              <el-button link type="primary" icon="CopyDocument" @click="handleCopy(scope.row)">复制</el-button>
              <el-button link type="success" icon="Promotion" @click="handleSubmit(scope.row)" v-if="scope.row.audit_status == '0' || !scope.row.audit_status">提交审核</el-button>
              <el-button link type="warning" icon="Checked" @click="handleAudit(scope.row)" v-if="scope.row.audit_status == '1'">审核</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
              </div>
              <!-- LC_DYNAMIC_END -->

              <!-- 底部按钮 -->
              <div class="form-actions">
                <el-button type="primary" @click="handleSave">保存</el-button>
                <el-button type="success" @click="handleSubmitAudit">提交审核</el-button>
                <el-button @click="handleCancel">取消</el-button>
              </div>
            </el-form>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签二：审核记录 -->
        <el-tab-pane label="审核记录" name="auditLog">
          <div class="tab-content" data-lc-zone="right-tab-audit">
            <!-- LC_DYNAMIC_START: audit_log -->
            <div class="audit-placeholder">
              <p>审核记录功能需依赖工作流引擎或独立审核历史表，当前阶段标记为“需扩展”。</p>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签三：预览 -->
        <el-tab-pane label="预览" name="preview">
          <div class="tab-content" data-lc-zone="right-tab-preview">
            <!-- LC_DYNAMIC_START: preview -->
            <div class="preview-placeholder">
              <p>预览功能基于表单当前数据渲染，由 lc-form 组件内部处理。</p>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import request from '@/utils/request';
const route = useRoute();
const router = useRouter();
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

/* __LC_CUSTOM_START__ */
const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});

const emit = defineEmits(['success', 'cancel']);

const leftActiveTab = ref('list');
const rightActiveTab = ref('edit');
const form = ref({});
const formData = ref({});
const formRules = ref({});
const formRef = ref(null);
const isReadOnly = ref(false);
const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const category_idOptions = ref([]);
const nrfb_lanmuOptions = ref([]);
const statsFields = ref([]);
const statsData = ref({});

const getLabel = (options, value) => {
  if (!options || !value) return '';
  const findLabel = (opts, val) => {
    for (const opt of opts) {
      if (opt.id === val) return opt.name;
      if (opt.children) {
        const label = findLabel(opt.children, val);
        if (label) return label;
      }
    }
    return '';
  };
  return findLabel(options, value);
};

const getUploadAction = (tableName) => {
  return `/api/lc/data-service/upload?table=${tableName}`;
};

const handleRowClick = (row) => {
  console.log('row clicked', row);
};

const handleBatchAudit = () => {
  console.log('batch audit');
};

const handleBatchTop = () => {
  console.log('batch top');
};

const handleBatchRecommend = () => {
  console.log('batch recommend');
};

const handleBatchDelete = () => {
  console.log('batch delete');
};

const handleView = (row) => {
  console.log('view', row);
};

const handleUpdate = (row) => {
  console.log('update', row);
};

const handleCopy = (row) => {
  console.log('copy', row);
};

const handleSubmit = (row) => {
  console.log('submit', row);
};

const handleAudit = (row) => {
  console.log('audit', row);
};

const handleDelete = (row) => {
  console.log('delete', row);
};

const handleFilePreview = (file) => {
  console.log('file preview', file);
};

const handleSelectionChange = (selection) => {
  console.log('selection change', selection);
};

const handleSubmitAudit = () => {
  console.log('submit audit');
};

const handleSave = () => {
  if (formRef.value) {
    formRef.value.validate((valid) => {
      if (valid) {
        console.log('save form', formData.value);
      }
    });
  }
};

const handleCancel = () => {
  emit('cancel');
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await request.post('/api/lc/data-service/api_lc_nrfb_list', {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    if (res.code === 200) {
      dataList.value = res.data.records || res.data || [];
      total.value = res.data.total || 0;
    }
  } catch (e) {
    console.error('获取列表失败', e);
  } finally {
    loading.value = false;
  }
};

const loadStatsNrfbOverview = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_stats_nrfb_overview', {}, { headers: { repeatSubmit: false } });
    if (res.code === 200) {
      statsData.value = res.data || res;
    }
  } catch (e) {
    console.error('加载统计概览失败', e);
  }
};

watch(leftActiveTab, (newTab) => {
  if (newTab === 'stats') {
    nextTick(() => {
      loadStatsNrfbOverview();
    });
  }
});

onMounted(() => {
  if (leftActiveTab.value === 'stats') {
    nextTick(() => {
      loadStatsNrfbOverview();
    });
  }
  getList();
});
/* __LC_CUSTOM_END__ */
</script>

<style scoped>
.content-publish-workbench {
  display: flex;
  height: 100%;
  overflow: hidden;
}

.left-panel {
  width: 35%;
  height: 100%;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}

.right-panel {
  width: 65%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.left-tabs,
.right-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.left-tabs :deep(.el-tabs__content),
.right-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.tab-content {
  height: 100%;
  overflow-y: auto;
  padding: 16px;
}

.toolbar {
  margin-bottom: 12px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hint-text {
  color: #909399;
  font-size: 12px;
  margin: 0 0 8px 0;
}

.audit-placeholder,
.preview-placeholder {
  padding: 20px;
  color: #909399;
  text-align: center;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>