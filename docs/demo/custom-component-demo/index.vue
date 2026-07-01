<template>
  <div class="demo-custom-component">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>{{ componentName }}（组件编码: {{ componentCode }}）</span>
        </div>
      </template>
      
      <div class="content-body">
        <el-alert title="这是一个通过 ZIP 包导入的自定义组件，支持前后端 Groovy 脚本联动及数据库 DDL 自动初始化。" type="success" :closable="false" show-icon />
        
        <div class="action-section mt15">
          <el-form :inline="true" :model="form">
            <el-form-item label="您的名字">
              <el-input v-model="form.name" placeholder="请输入名字" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="callBackend">调用后端脚本</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div v-if="backendResult" class="result-section mt15">
          <h4>后端执行结果：</h4>
          <pre class="result-code">{{ JSON.stringify(backendResult, null, 2) }}</pre>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance } from 'vue'
import request from '@/utils/request'

const { proxy } = getCurrentInstance()

const componentCode = 'demo_custom_component'
const componentName = '示例自定义组件'

const form = reactive({
  name: '低代码开发者'
})

const backendResult = ref(null)

// 调用组件绑定的后端 Groovy 脚本方法
function callBackend() {
  if (!form.name) {
    proxy.$modal.msgWarning('名字不能为空')
    return
  }
  
  // 统一网关：POST /api/lc/component/execute/{componentCode}/{actionName}
  request({
    url: `/api/lc/component/execute/${componentCode}/helloAction`,
    method: 'post',
    data: {
      name: form.name
    }
  }).then(res => {
    if (res.code === 200 || res.code === 0) {
      backendResult.value = res.data || res
      proxy.$modal.msgSuccess('后端脚本调用成功')
    } else {
      proxy.$modal.msgError(res.msg || '调用失败')
    }
  }).catch(err => {
    console.error(err)
    proxy.$modal.msgError('请求发生异常')
  })
}
</script>

<style scoped>
.demo-custom-component {
  margin: 10px 0;
}
.mt15 {
  margin-top: 15px;
}
.result-section {
  background-color: #f8fafc;
  padding: 12px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
}
.result-code {
  margin: 8px 0 0 0;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  color: #334155;
}
</style>
