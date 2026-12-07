<template>
  <span v-if="isDisabled">{{ labelText }}</span>
  <el-cascader
    v-else
    v-model="val"
    :options="options"
    :props="propsObj"
    @change="handleChange"
    clearable
    filterable
    :placeholder="placeholder"
    style="width: 100%"
  />
</template>

<script setup>
import { regionData, codeToText } from 'element-china-area-data'
import { ref, watch, computed } from 'vue'
import { useFormItem } from 'element-plus'

const props = defineProps({
  modelValue: [String, Array],
  placeholder: {
    type: String,
    default: '请选择省市区'
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

// 获取 elForm / elFormItem 状态（Element Plus 提供）
const { form: elForm, formItem: elFormItem } = useFormItem()

// 综合判断是否禁用
const isDisabled = computed(() => {
  return props.disabled || elForm?.disabled || elFormItem?.disabled
})

const val = ref([])
const options = regionData
const propsObj = {
  label: 'label',
  value: 'value',
  children: 'children'
}

const labelText = computed(() => {
  if (!val.value || val.value.length === 0) return ''
  return val.value.map(code => codeToText[code]).filter(v => v).join(' / ')
})

// 监听外部值变化
watch(() => props.modelValue, (newVal) => {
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
