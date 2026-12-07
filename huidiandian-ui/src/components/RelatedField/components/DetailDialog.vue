<template>
  <el-dialog
    v-model="visible"
    width="1120px"
    append-to-body
    destroy-on-close
    :show-close="false"
    class="detail-preview-dialog"
  >
    <div class="detail-wrapper" style="min-height: 400px; padding: 0;">
      <DynamicRenderer
        v-if="visible"
        :key="`detail_${detailParams.id}`"
        :path="detailParams.path"
        :id="detailParams.id"
        :mode="detailParams.mode"
        @close="handleClose"
        @success="handleSuccess"
        @switch-mode="handleSwitchMode"
      />
    </div>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue';
import DynamicRenderer from "@/components/lowCode/DynamicRenderer.vue";

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  detailParams: {
    type: Object,
    default: () => ({})
  }
});

const emit = defineEmits(['update:modelValue', 'update:detailParams', 'success']);

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

function handleClose() {
  visible.value = false;
}

function handleSuccess(data) {
  visible.value = false;
  // 编辑保存成功：继续向上抛出，供父组件刷新关联列表数据
  emit('success', data);
}

function handleSwitchMode(m, i) {
  const newParams = { ...props.detailParams, mode: m };
  if (i) {
    newParams.id = i;
  }
  emit('update:detailParams', newParams);
}
</script>
