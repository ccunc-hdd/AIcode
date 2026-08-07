<template>
  <div class="app-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span class="title">需求分析详情</span>
          <div class="actions">
            <el-button type="warning" plain icon="MagicStick" @click="handleAutoWrite">自动编写</el-button>
            <el-button type="primary" :loading="loading" @click="handleSave">保存修改</el-button>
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
            <el-form-item label="系统需求分析" prop="responseContent">
              <el-input 
                v-model="form.responseContent" 
                type="textarea" 
                :rows="12" 
                placeholder="请输入系统需求分析" 
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <!-- 通用 AI 推荐对话框 -->
    <AiRecommendDialog 
        v-model="aiDialog.open" 
        :title="aiDialog.title" 
        :prompt-params="aiDialog.promptParams"
        :show-result="aiDialog.showResult" 
        :alert-config="aiDialog.alertConfig"
        @confirm="aiDialog.onConfirm" 
    />
  </div>
</template>


<script setup name="RequirementAnalysis">
import { getDetail, updateRecord } from "@/api/ai/requirementAnalysis";
import { listRole } from "@/api/system/role";
import { listCategoryTree } from "@/api/system/categoryTree";
import { ref, reactive, onMounted, getCurrentInstance } from 'vue';

import { useRoute } from 'vue-router';
import { MagicStick } from '@element-plus/icons-vue';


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

// ==================== 通用 AI 推荐对话框逻辑 ====================
const aiDialog = reactive({
    open: false,
    title: '',
    promptParams: {},
    showResult: true,
    alertConfig: null,
    onConfirm: null
});

function openAiDialog(title, promptParams, onConfirm, config = {}) {
    aiDialog.title = title;
    aiDialog.promptParams = promptParams;
    aiDialog.onConfirm = onConfirm;
    aiDialog.showResult = config.showResult !== false;
    aiDialog.alertConfig = config.alertConfig || null;
    aiDialog.open = true;
}

/** 过滤 AI 结果中的无效编号（如 undefined.） */
function sanitizeAiText(text) {
    if (!text || typeof text !== 'string') return text;
    return text.replace(/\bundefined\.\s*/g, '');
}

/** 自动编写 */
function handleAutoWrite() {
    // 自动编写前先保存数据，确保 AI 变量替换时能拿到最新内容
    proxy.$refs.formRef.validate(valid => {
        if (valid) {
            loading.value = true;
            updateRecord(form.value).then(() => {
                const promptId = "313256934906138624";
                openAiDialog('自动生成需求分析', {
                    id: promptId,
                    nodeId: '',
                    moduleId: '',
                    templateId: '',
                    columnId: '',
                    dataServiceId: '',
                    selectedModelIds: '',
                    dataId: ''
                }, (resultText) => {
                    if (resultText) {
                        try {
                            // 尝试解析 JSON 格式
                            const content = resultText.replace(/```json/g, '').replace(/```/g, '').trim();
                            const data = JSON.parse(content);
                            if (data.summary) form.value.requirementContent = sanitizeAiText(data.summary);
                            if (data.responseContent) form.value.responseContent = sanitizeAiText(data.responseContent);
                            proxy.$modal.msgSuccess("需求分析已生成并填入");
                        } catch (e) {
                            // 解析失败则直接填入主内容字段
                            form.value.responseContent = sanitizeAiText(resultText);
                            proxy.$modal.msgSuccess("需求分析已生成并填入");
                        }
                    }
                });
            }).finally(() => {
                loading.value = false;
            });
        }
    });
}


/** 查询详情 */

function getData() {
  loading.value = true;
  getDetail().then(response => {
    if (response.data) {
      form.value = response.data;
      
      // 如果 summary 为空，则设置默认值
      if (!form.value.summary) {
        Promise.all([
          listRole({ pageNum: 1, pageSize: 100 }),
          listCategoryTree({ categoryType: 'module_type', status: '0' })
        ]).then(([roleRes, categoryRes]) => {
          const roles = roleRes.rows || [];
          const roleNames = roles.map(r => r.roleName).filter(Boolean).join('、');

          const nodes = categoryRes.data || [];
          const rootNode = nodes.find(n => n.value === 'module_type_root');
          const rootId = rootNode ? rootNode.id : 1;
          const subsystemNames = nodes
            .filter(n => n.parentId === rootId)
            .map(n => n.label)
            .filter(Boolean)
            .join('、');

          const lines = [];
          if (roleNames) {
            lines.push(`系统有以下几个主要业务角色：${roleNames}`);
          }
          if (subsystemNames) {
            lines.push(`系统有以下几个主要子系统：${subsystemNames}`);
          }
          if (lines.length) {
            form.value.summary = lines.join('\n');
          }
        });
      }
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
