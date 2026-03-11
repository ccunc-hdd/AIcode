<template>
  <div class="app-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span class="title">需求分析详情</span>
          <div class="actions">
            <el-button type="primary" :loading="loading" @click="handleSave">保存修改</el-button>
            <el-button @click="handleRefresh">刷新</el-button>
          </div>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" v-loading="loading" label-width="120px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="项目名称" prop="projectName">
              <el-input v-model="form.projectName" placeholder="请输入项目名称" />
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="系统功能简介" prop="summary">
              <el-input 
                v-model="form.summary" 
                type="textarea" 
                :rows="4" 
                placeholder="作为 {web_summary} 占位符的内容来源" 
              />
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="需求内容" prop="requirementContent">
              <el-input 
                v-model="form.requirementContent" 
                type="textarea" 
                :rows="12" 
                placeholder="请输入详细的需求描述" 
              />
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="需求响应说明" prop="responseContent">
              <el-input 
                v-model="form.responseContent" 
                type="textarea" 
                :rows="12" 
                placeholder="对应 {target_node_xqxy} 占位符" 
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
  </div>
</template>

<script setup name="RequirementAnalysis">
import { getDetail, updateRecord } from "@/api/ai/requirementAnalysis";
import { ref, onMounted, getCurrentInstance } from 'vue';
import { useRoute } from 'vue-router';

const { proxy } = getCurrentInstance();
const route = useRoute();

const loading = ref(false);
const formRef = ref(null);

const form = ref({
  id: 1,
  projectName: '',
  summary: '',
  requirementContent: '',
  responseContent: ''
});

const rules = {
  projectName: [
    { required: true, message: "项目名称不能为空", trigger: "blur" }
  ]
};

/** 查询详情 */
function getData() {
  loading.value = true;
  getDetail().then(response => {
    if (response.data) {
      form.value = response.data;
    }
  }).finally(() => {
    loading.value = false;
  });
}

/** 保存提交 */
function handleSave() {
  proxy.$refs.formRef.validate(valid => {
    if (valid) {
      loading.value = true;
      updateRecord(form.value).then(response => {
        proxy.$modal.msgSuccess("保存成功");
        getData();
      }).finally(() => {
        loading.value = false;
      });
    }
  });
}

/** 刷新 */
function handleRefresh() {
  getData();
}

onMounted(() => {
  getData();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  background-color: #f8f9fa;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
}

.box-card {
  max-width: 1200px;
  margin: 0 auto;
}

:deep(.el-form-item__label) {
  font-weight: 600;
}
</style>
