<template>
  <el-cascader
    v-model="val"
    :options="options"
    :props="props"
    @change="handleChange"
    clearable
    filterable
    :placeholder="placeholder"
    style="width: 100%"
  />
</template>

<script setup>
import { regionData, codeToText } from 'element-china-area-data'
import { ref, watch } from 'vue'

const propsData = defineProps({
  modelValue: [String, Array],
  placeholder: {
    type: String,
    default: '请选择省市区'
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const val = ref([])
const options = regionData
const props = {
  label: 'label',
  value: 'value',
  children: 'children'
}

// 监听外部值变化
watch(() => propsData.modelValue, (newVal) => {
  if (newVal) {
    val.value = Array.isArray(newVal) ? newVal : newVal.split(',')
  } else {
    val.value = []
  }
}, { immediate: true })

const handleChange = (value) => {
  const result = value ? value.join(',') : ''
  emit('update:modelValue', result)
  emit('change', result)
}
</script>
