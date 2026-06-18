<template>
  <el-button
    :type="type"
    :icon="iconComponent"
    :plain="plain"
    :round="round"
    :circle="circle"
    :size="size"
    :disabled="disabled"
    :loading="loading"
    :autofocus="autofocus"
    :native-type="nativeType"
    class="lc-button"
    @click="handleClick"
  >
    <slot>{{ name }}</slot>
  </el-button>
</template>

<script setup>import { computed } from 'vue';
import * as ElementPlusIconsVue from '@element-plus/icons-vue';
const props = defineProps({
 name: {
 type: String,
 default: ''
 },
 type: {
 type: String,
 default: 'primary'
 },
 icon: {
 type: String,
 default: ''
 },
 plain: {
 type: Boolean,
 default: false
 },
 round: {
 type: Boolean,
 default: false
 },
 circle: {
 type: Boolean,
 default: false
 },
 size: {
 type: String,
 default: ''
 },
 disabled: {
 type: Boolean,
 default: false
 },
 loading: {
 type: Boolean,
 default: false
 },
 autofocus: {
 type: Boolean,
 default: false
 },
 nativeType: {
 type: String,
 default: 'button'
 }
});
const emit = defineEmits(['click']);
const iconComponent = computed(() => {
 if (!props.icon)
 return undefined;
 const iconName = props.icon.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
 return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[props.icon];
});
const handleClick = (event) => {
 emit('click', event);
};
</script>

<style scoped>
.lc-button {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}
</style>
