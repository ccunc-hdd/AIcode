<template>
  <div class="app-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>{{ title }}</span>
          <el-button class="button" type="primary" @click="submitForm">保存提交</el-button>
        </div>
      </template>
      <el-form ref="subsystemRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="子系统名称" prop="subsystemName">
              <el-input v-model="form.subsystemName" placeholder="请输入子系统名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属类别" prop="categoryId">
              <el-tree-select v-model="form.categoryId" :data="categoryOptions"
                :props="{ value: 'id', label: 'name', children: 'children' }" value-key="id" placeholder="请选择类别"
                check-strictly style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="项目需求" prop="projectRequirement">
              <editor v-model="form.projectRequirement" :min-height="300" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="需求响应" prop="requirementResponse">
              <editor v-model="form.requirementResponse" :min-height="300" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="功能模块" prop="functionalModule">
              <editor v-model="form.functionalModule" :min-height="300" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" rows="3"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div style="text-align: center; margin-top: 20px;">
        <el-button type="primary" @click="submitForm">保存提交</el-button>
        <el-button @click="handleClose">返回列表</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup name="SubsystemDetail">
import { getSubsystem, addSubsystem, updateSubsystem, listSubsystem } from "@/api/lowCode/subsystem";
import request from '@/utils/request'
import { getCurrentInstance, onMounted, reactive, ref, toRefs } from "vue";
import { useRoute, useRouter } from 'vue-router';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const title = ref("子系统详情");
const categoryOptions = ref([]);

const data = reactive({
  form: {
    status: "0"
  },
  rules: {
    subsystemName: [{ required: true, message: "子系统名称不能为空", trigger: "blur" }],
    categoryId: [{ required: true, message: "所属类别不能为空", trigger: "change" }]
  }
});

const { form, rules } = toRefs(data);

/** 查询类别树 */
function getCategoryTree() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(response => {
    categoryOptions.value = response.data;
  });
}

/** 初始化数据 */
function init() {
  const { id, cagetoryId } = route.query;
  
  if (id) {
    title.value = "修改子系统";
    getSubsystem(id).then(response => {
      form.value = response.data || {};
    });
  } else if (cagetoryId) {
    title.value = "新增子系统";
    form.value.categoryId = cagetoryId;
    // 如果传入的是类别ID，尝试查询该类别下是否已有记录，若有则进入修改模式
    listSubsystem({ categoryId: cagetoryId }).then(response => {
        if (response.rows && response.rows.length > 0) {
            const firstId = response.rows[0].id;
            router.replace({ path: route.path, query: { id: firstId } });
            getSubsystem(firstId).then(res => {
                form.value = res.data || {};
                title.value = "修改子系统";
            });
        }
    });
  } else {
    title.value = "新增子系统";
  }
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["subsystemRef"].validate(valid => {
    if (valid) {
      if (form.value.id != undefined) {
        updateSubsystem(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          handleClose();
        });
      } else {
        addSubsystem(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功");
          handleClose();
        });
      }
    }
  });
}

/** 关闭/返回 */
function handleClose() {
  const obj = { path: "/ai/assist" };
  proxy.$tab.closeOpenPage(obj);
}

onMounted(() => {
  getCategoryTree();
  init();
});
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.box-card {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}
</style>
