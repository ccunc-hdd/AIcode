<template>
  <div class="amis-editor-container">
    <ReactEditor :value="schema" :onChange="handleChange" :preview="preview" :isMobile="isMobile" theme="cxd"
      className="is-fixed" />
  </div>
</template>

<script setup>
import { applyPureReactInVue } from 'veaury'
import { Editor } from 'amis-editor'
import { registerEditorPlugin } from 'amis-editor-core'
import { ref, watch } from 'vue'

// 注入拼音库和自定义插件
import * as pinyinPro from 'pinyin-pro'
import { CustomFormPlugin } from './plugins/CustomFormPlugin.js'

window.pinyinPro = pinyinPro
registerEditorPlugin(CustomFormPlugin)

// Import Amis styles
import 'amis/lib/themes/cxd.css'
import 'amis/lib/helper.css'
import 'amis/sdk/iconfont.css'
import 'amis-editor-core/lib/style.css'
import '@fortawesome/fontawesome-free/css/all.css'
import '@fortawesome/fontawesome-free/css/v4-shims.css'

import { setDefaultTheme } from 'amis'
import { setThemeConfig } from 'amis-editor-core'
import themeConfig from 'amis-theme-editor-helper/lib/systemTheme/cxd'

setDefaultTheme('cxd')
setThemeConfig(themeConfig)

// Wrap the React component
const ReactEditor = applyPureReactInVue(Editor)

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({})
  },
  preview: {
    type: Boolean,
    default: false
  },
  isMobile: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const schema = ref(props.modelValue)

watch(() => props.modelValue, (val) => {
  schema.value = val
}, { deep: true })

const handleChange = (newValue) => {
  schema.value = newValue
  emit('update:modelValue', newValue)
  emit('change', newValue)
}
</script>

<style scoped>
.amis-editor-container {
  width: 100%;
  height: 100vh;
  /* Ensure clean slate for Amis styles if needed */
}

/* Override some Amis global styles if they conflict with Element Plus */
:deep(.amis-scope) {
  /* adjustments if necessary */
}
</style>
