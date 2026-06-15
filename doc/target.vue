<template>
  <div class="nrfb-page-layout">
    <lc-list
      ref="lcListRef"
      table-name="lc_nrfb"
      show-tree
      tree-table-name="lc_nrfb_nrfb_lanmu"
      tree-relation-field="nrfb_lanmu"
      tree-title="内容栏目"
      :tree-props="{ label: 'name', children: 'children' }"
    >
      <!-- 自定义标题列链接 -->
      <template #title="{ row }">
        <el-button link type="primary" @click="handleView(row)">{{ row.title }}</el-button>
      </template>

      <!-- 自定义附件列展示 -->
      <template #attachment="{ row }">
        <div v-if="row.attachment">
          <template v-if="Array.isArray(row.attachment)">
            <div v-for="(file, idx) in row.attachment" :key="idx" style="margin-bottom: 5px;">
              <template v-if="file.url && (file.url.includes('type=image') || /\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
              </template>
              <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
            </div>
          </template>
          <template v-else-if="typeof row.attachment === 'string' && row.attachment.startsWith('[')">
            <div v-for="(file, idx) in parseJson(row.attachment)" :key="idx" style="margin-bottom: 5px;">
              <template v-if="file.url && (file.url.includes('type=image') || /\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
              </template>
              <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
            </div>
          </template>
          <span v-else>{{ row.attachment }}</span>
        </div>
        <span v-else>-</span>
      </template>

      <!-- 自定义审核状态列 -->
      <template #audit_status="{ row }">
        <el-tag v-if="row.audit_status == '0' || !row.audit_status" type="info">待提交</el-tag>
        <el-tag v-else-if="row.audit_status == '1'" type="warning">审核中</el-tag>
        <el-tag v-else-if="row.audit_status == '2'" type="success">已通过</el-tag>
        <el-tag v-else-if="row.audit_status == '3'" type="danger">已驳回</el-tag>
      </template>

      <!-- 自定义操作列 -->
      <template #operation="{ row }">
        <el-button link type="primary" icon="View" @click="handleView(row)">查看</el-button>
        <el-button link type="primary" icon="Edit" @click="handleUpdate(row)" v-if="!['1', '2'].includes(row.audit_status)">修改</el-button>
        <el-button link type="primary" icon="CopyDocument" @click="handleCopy(row)">复制</el-button>
        <el-button link type="success" icon="Promotion" @click="handleSubmit(row)" v-if="row.audit_status == '0' || !row.audit_status">提交审核</el-button>
        <el-button link type="warning" icon="Checked" @click="handleAudit(row)" v-if="row.audit_status == '1'">审核</el-button>
        <el-button link type="danger" icon="Delete" @click="handleDelete(row)" v-if="!['1', '2'].includes(row.audit_status)">删除</el-button>
      </template>
    </lc-list>

    <!-- 添加/修改/查看模态窗口 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formDialogTitle"
      width="90%"
      top="5vh"
      :close-on-click-modal="false"
      @close="handleDialogClose"
    >
      <div class="iframe-container">
        <dynamic-renderer
          v-if="formDialogVisible"
          :key="formKey"
          :path="getRoutePath(formPagePath)"
          :id="formId"
          :mode="formModeVal"
          @success="handleFormSuccess"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router';
import { ref, reactive, computed, nextTick, onMounted, getCurrentInstance } from 'vue';
import request from '@/utils/request';
import { ElMessage, ElMessageBox } from 'element-plus';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const lcListRef = ref(null);

// 表单弹窗状态
const formDialogVisible = ref(false);
const formDialogTitle = ref('');
const formKey = ref(0);
const formPagePath = ref('/lc_nrfb/form');
const formId = ref(null);
const formModeVal = ref('add');

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};

// 提交表单成功回调
const handleFormSuccess = (data) => {
  formDialogVisible.value = false;
  lcListRef.value?.getList();
};

const handleDialogClose = () => {
  formDialogVisible.value = false;
};

// JSON 解析辅助
const parseJson = (str) => {
  try {
    return JSON.parse(str);
  } catch (e) {
    return [];
  }
};

// 查看
const handleView = (row) => {
  formId.value = row.id;
  formModeVal.value = 'view';
  formDialogTitle.value = '查看';
  formKey.value++;
  formDialogVisible.value = true;
};

// 修改
const handleUpdate = (row) => {
  formId.value = row.id;
  formModeVal.value = 'update';
  formDialogTitle.value = '修改';
  formKey.value++;
  formDialogVisible.value = true;
};

// 复制
const handleCopy = (row) => {
  formId.value = row.id;
  formModeVal.value = 'add';
  formDialogTitle.value = '复制';
  formKey.value++;
  formDialogVisible.value = true;
};

// 提交审核
const handleSubmit = async (row) => {
  try {
    await ElMessageBox.confirm('确认要提交审核吗？', '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: '/api/lc/flow/submit',
      method: 'post',
      data: {
        modelId: '317977809920331776',
        recordId: row.id
      }
    });
    if (res.code === 200) {
      ElMessage.success('提交成功');
      lcListRef.value?.getList();
    }
  } catch (e) {
    if (e !== 'cancel') console.error('提交审核失败:', e);
  }
};

// 审核
const handleAudit = (row) => {
  formId.value = row.id;
  formModeVal.value = 'audit';
  formDialogTitle.value = '流程审核';
  formKey.value++;
  formDialogVisible.value = true;
};

// 删除
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/lc_nrfb/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      lcListRef.value?.getList();
    }
  } catch (e) {
    if (e !== 'cancel') console.error('删除失败:', e);
  }
};

// 附件文件预览
const handleFilePreview = (file) => {
  let url = file.url || '';
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';
  if (url.includes('/lowCode/file/preview') && !url.includes('type=')) {
    url += (url.includes('?') ? '&' : '?') + 'type=' + type;
  }
  window.open(url, '_blank');
};
</script>

<style scoped>
.nrfb-page-layout {
  padding: 10px;
  background: #fff;
  height: 100%;
}
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>