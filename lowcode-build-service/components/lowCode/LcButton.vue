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
    :class="customClass"
    :style="customStyle"
    @click="handleClick"
  >
    <slot>{{ name }}</slot>
  </el-button>
</template>

<script setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import * as ElementPlusIconsVue from '@element-plus/icons-vue';

const props = defineProps({
  customClass: {
    type: String,
    default: ''
  },
  customStyle: {
    type: [String, Object],
    default: ''
  },
  name: {
    type: String,
    default: ''
  },
  link: {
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
const router = useRouter();

const iconComponent = computed(() => {
  if (!props.icon)
    return undefined;
  const iconName = props.icon.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[props.icon];
});

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

const handleClick = (event) => {
  if (props.link) {
    const isExternal = /^(https?:)?\/\//.test(props.link)
    if (isExternal) {
      window.open(props.link, '_blank')
    } else {
      router.push(getRoutePath(props.link))
    }
  } else {
    emit('click', event);
  }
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
