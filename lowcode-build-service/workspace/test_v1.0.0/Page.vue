<template>
  <div class="user-info-page">
    <el-card class="box-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span>当前用户信息</span>
          <el-button type="primary" :loading="loading" @click="fetchUserInfo">点击获取信息</el-button>
        </div>
      </template>
      
      <div v-if="userInfo.user" class="info-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户账号">{{ userInfo.user.userName }}</el-descriptions-item>
          <el-descriptions-item label="用户昵称">{{ userInfo.user.nickName }}</el-descriptions-item>
          <el-descriptions-item label="所属部门">{{ userInfo.user.dept?.deptName }}</el-descriptions-item>
          <el-descriptions-item label="手机号码">{{ userInfo.user.phonenumber || '未绑定' }}</el-descriptions-item>
          <el-descriptions-item label="权限角色">
            <el-tag v-for="role in userInfo.roles" :key="role" size="small" class="mr-1">
              {{ role }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="系统版本">{{ userInfo.version || 'v1.0.0' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      
      <el-empty v-else description="暂无数据，请点击按钮获取" />
    </el-card>
  </div>
</template>

<script setup>
/**
 * 核心：直接从 @/utils/request 导入主应用的请求工具
 * 这将共享主应用的 Token 和拦截器逻辑
 */
const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); })
import { ref, reactive } from 'vue'

const loading = ref(false)
const userInfo = reactive({
  user: null,
  roles: [],
  permissions: []
})

/** 获取用户信息的方法 */
const fetchUserInfo = () => {
  loading.value = true
  // 调用若依/惠点点系统的基础接口 /getInfo
  request({
    url: '/getInfo',
    method: 'get'
  }).then(res => {
    userInfo.user = res.user
    userInfo.roles = res.roles
    userInfo.permissions = res.permissions
    userInfo.version = res.version
    loading.value = false
    console.log("用户信息获取成功:", res)
  }).catch(err => {
    loading.value = false
    console.error("加载失败:", err)
  })
}
</script>

<style scoped>
.user-info-page {
  padding: 20px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.info-content {
  margin-top: 10px;
}
.mr-1 {
  margin-right: 5px;
}
</style>
