<template>
  <div class="lc-button-link-container" :class="customClass" :style="customStyle" style="display: inline-block;">
    <el-button
      :type="type"
      :icon="icon"
      :plain="plain"
      :round="round"
      :circle="circle"
      :size="size"
      :disabled="disabled"
      class="lc-button-link"
      @click="handleNavigate"
    >
      <slot>{{ name }}</slot>
    </el-button>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle || name"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-button-link-dialog"
    >
      <DynamicRenderer
        v-if="dialogVisible"
        :key="`dialog_${dialogPath}`"
        :path="dialogPath"
        @close="dialogVisible = false"
        @success="handleDialogSuccess"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import DynamicRenderer from './DynamicRenderer.vue'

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
    default: '跳转链接'
  },
  link: {
    type: String,
    required: true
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
  target: {
    type: String,
    default: 'dialog',
    validator: (value) => ['_self', '_blank', 'dialog'].includes(value)
  },
  dialogTitle: {
    type: String,
    default: ''
  }
})

const dialogVisible = ref(false)
const dialogPath = ref('')

const router = useRouter()

// 自动补全应用级路由前缀 (低代码多租户应用支持)
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

const handleNavigate = () => {
  if (!props.link) return

  const isExternal = /^(https?:)?\/\//.test(props.link)
  
  if (props.target === '_blank') {
    if (isExternal) {
      window.open(props.link, '_blank')
    } else {
      const resolved = router.resolve(getRoutePath(props.link))
      window.open(resolved.href, '_blank')
    }
  } else if (props.target === '_self') {
    if (isExternal) {
      window.location.href = props.link
    } else {
      router.push(getRoutePath(props.link))
    }
  } else {
    dialogPath.value = isExternal ? props.link : getRoutePath(props.link)
    dialogVisible.value = true
  }
}

const handleDialogSuccess = () => {
  dialogVisible.value = false
}

/* 使用说明
# LcButtonLink 按钮链接组件

## 1. 简介
一个低代码平台中极其通用的按钮导航链接组件，可根据提供的链接地址自动识别内部单页面路由跳转与外部 URL 新窗口打开，并且带有微妙悬浮微动画。默认使用 dialog 弹窗打开内部页面。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | '跳转链接' | 否 | 按钮展示的中文标签名 |
| link | String | - | 是 | 跳转目标地址，如 `/dynamic/lc_cgd/form` 或 `https://www.google.com` |
| type | String | 'primary' | 否 | 按钮样式类型，同 Element Plus 规范 |
| icon | String | '' | 否 | 图标名称，如 `Plus`, `Search`, `Edit`, `Delete` 等 |
| target | String | 'dialog' | 否 | 打开窗口模式：`dialog` (弹窗打开，默认)、`_self` (当前窗口跳转)、`_blank` (新窗口打开) |
| dialogTitle | String | '' | 否 | 弹窗标题，未设置时使用 name 属性 |
| size | String | '' | 否 | 按钮尺寸：`large` / `default` / `small` |
| plain | Boolean | false | 否 | 是否为朴素按钮样色 |
| round | Boolean | false | 否 | 是否为圆角按钮 |
| circle | Boolean | false | 否 | 是否为圆形按钮 |
| disabled | Boolean | false | 否 | 是否禁用按钮 |

## 3. 插槽 (Slots)
- `default` 默认插槽：如未设置 `name` 属性，可通过插槽自定义按钮内部显示内容（如文本和复杂标签）。

## 4. 调用示例
```html
<!-- 默认弹窗打开内部页面 -->
<lc-button-link name="新增采购单" link="/dynamic/lc_cgd/form" type="primary" icon="Plus" />

<!-- 自定义弹窗标题 -->
<lc-button-link name="新增" link="/dynamic/lc_cgd/form" dialog-title="新增采购单" type="primary" />

<!-- 当前窗口跳转 -->
<lc-button-link name="返回列表" link="/dynamic/lc_cgd/list" target="_self" type="info" />

<!-- 外部网站新开窗口 -->
<lc-button-link name="访问官网" link="https://www.example.com" type="success" target="_blank" />

<!-- 插槽自定义内容 -->
<lc-button-link link="/dynamic/lc_cgd/list" type="warning" plain>
  <el-icon><Fold /></el-icon>
  <span>查看列表</span>
</lc-button-link>
```
*/
</script>

<style scoped>
.lc-button-link {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc-button-link:hover:not(.is-disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}
</style>
