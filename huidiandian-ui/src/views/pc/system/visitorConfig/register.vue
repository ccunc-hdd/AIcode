<template>
  <div class="app-container">
    <el-card shadow="never">
      <el-empty description="「自定义注册」功能建设中，敬请期待">
        <template #image>
          <svg class="empty-icon" viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
            <path
              d="M512 64C264.6 64 64 264.6 64 512s200.6 448 448 448 448-200.6 448-448S759.4 64 512 64zm0 820c-205.4 0-372-166.6-372-372s166.6-372 372-372 372 166.6 372 372-166.6 372-372 372z" />
            <path
              d="M464 336a48 48 0 1 0 96 0 48 48 0 1 0-96 0zm72 112h-48c-4.4 0-8 3.6-8 8v272c0 4.4 3.6 8 8 8h48c4.4 0 8-3.6 8-8V456c0-4.4-3.6-8-8-8z" />
          </svg>
        </template>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup>
// 占位页：自定义注册（面向游客端的账号注册流程，待后续版本实现）
</script>

<style scoped>
.empty-icon {
  width: 96px;
  height: 96px;
  fill: #c0c4cc;
}
</style>
