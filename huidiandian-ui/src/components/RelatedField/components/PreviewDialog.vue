<template>
  <el-dialog 
    v-model="visible" 
    :title="previewTitle" 
    width="1220px" 
    append-to-body
    destroy-on-close
    class="preview-dialog"
  >
    <div v-if="visible" class="preview-container" style="height: 75vh; overflow: hidden; background: #f8fafc;">
      <iframe :src="previewSrc" frameborder="0" style="width: 100%; height: 100%;"></iframe>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue';

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  previewTitle: {
    type: String,
    default: ''
  },
  previewSrc: {
    type: String,
    default: ''
  }
});

const emit = defineEmits(['update:modelValue']);

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});
</script>
