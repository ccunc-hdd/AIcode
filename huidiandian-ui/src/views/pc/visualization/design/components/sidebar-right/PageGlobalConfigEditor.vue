<template>
  <div class="page-global-panel">
    <el-form label-position="top" size="small">
      <el-form-item label="设计页面名称">
        <el-input v-model="store.template.name" placeholder="请输入页面名称" />
      </el-form-item>

      <el-form-item label="页面标识 / pageName">
        <el-input v-model="store.template.pageName" placeholder="例如：v_add.vue" />
      </el-form-item>

      <el-form-item label="关联业务模型ID">
        <el-input v-model="store.template.moduleId" placeholder="模型模块ID" />
      </el-form-item>

      <el-divider content-position="left">表单全局排版</el-divider>

      <el-form-item label="标签对齐方式">
        <el-radio-group v-model="store.formConf.labelPosition">
          <el-radio-button label="left">左对齐</el-radio-button>
          <el-radio-button label="right">右对齐</el-radio-button>
          <el-radio-button label="top">顶部对齐</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="标签宽度 (px)">
        <el-slider v-model="store.formConf.labelWidth" :min="60" :max="200" />
      </el-form-item>

      <el-form-item label="画布背景色">
        <el-color-picker v-model="store.formConf.bgColor" />
      </el-form-item>

      <el-divider content-position="left">页面生命周期脚本</el-divider>

      <el-form-item label="页面加载完成执行 (onloadJs)">
        <el-input
          v-model="store.formConf.onloadJs"
          type="textarea"
          :rows="4"
          placeholder="// 可以访问 formData 与全局工具&#10;console.log('页面初始化完毕');"
        />
      </el-form-item>

      <el-form-item label="提交前钩子 (beforeSubmitJs)">
        <el-input
          v-model="store.formConf.beforeSubmitJs"
          type="textarea"
          :rows="3"
          placeholder="// 返回 false 可阻止表单提交"
        />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'

const store = useVisualizationDesignerStore()
</script>

<style scoped>
.page-global-panel {
  padding: 8px 0;
}
</style>
