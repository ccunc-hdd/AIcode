<template>
  <div class="prop-group">
    <el-form label-position="top" size="small">
      <el-form-item label="背景颜色">
        <el-color-picker v-model="style['background-color']" show-alpha />
      </el-form-item>

      <el-form-item label="边框圆角">
        <el-input v-model="style['border-radius']" placeholder="例如：4px 或 8px" />
      </el-form-item>

      <el-form-item label="文字对齐">
        <el-radio-group v-model="style['text-align']">
          <el-radio-button label="left">居左</el-radio-button>
          <el-radio-button label="center">居中</el-radio-button>
          <el-radio-button label="right">居右</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="阴影效果">
        <el-select v-model="style['box-shadow']" placeholder="选择阴影模式">
          <el-option label="无阴影" value="none" />
          <el-option label="柔和投影" value="0 2px 12px 0 rgba(0,0,0,0.06)" />
          <el-option label="浮动高光" value="0 4px 16px 0 rgba(0,0,0,0.12)" />
        </el-select>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const style = computed(() => {
  if (!props.item.style) {
    props.item.style = {}
  }
  return props.item.style
})
</script>

<style scoped>
.prop-group {
  padding: 8px 0;
}
</style>
