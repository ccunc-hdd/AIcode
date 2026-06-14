<template>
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
</template>

<script setup>
import { useRouter } from 'vue-router'

const props = defineProps({
  // 按钮名称
  name: {
    type: String,
    default: '跳转链接'
  },
  // 链接地址：支持内部路由路径 (如 /dynamic/lc_cgd/form) 或外部完整 URL (如 http://baidu.com)
  link: {
    type: String,
    required: true
  },
  // 按钮类型，可选值：primary | success | warning | danger | info | text
  type: {
    type: String,
    default: 'primary'
  },
  // 按钮图标 (Element Plus Icon 名称)
  icon: {
    type: String,
    default: ''
  },
  // 是否朴素按钮
  plain: {
    type: Boolean,
    default: false
  },
  // 是否圆角按钮
  round: {
    type: Boolean,
    default: false
  },
  // 是否圆形按钮
  circle: {
    type: Boolean,
    default: false
  },
  // 按钮尺寸，可选值：large | default | small
  size: {
    type: String,
    default: ''
  },
  // 是否禁用状态
  disabled: {
    type: Boolean,
    default: false
  },
  // 打开方式，可选值：_self (当前窗口打开)、_blank (新窗口打开)
  target: {
    type: String,
    default: '_self'
  }
})

const router = useRouter()

// 自动补全应用级路由前缀 (低代码多租户应用支持)
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

const handleNavigate = () => {
  if (!props.link) return

  // 判断是否为外部链接
  const isExternal = /^(https?:)?\/\//.test(props.link)
  
  if (isExternal) {
    if (props.target === '_blank') {
      window.open(props.link, '_blank')
    } else {
      window.location.href = props.link
    }
  } else {
    // 内部页面跳转
    if (props.target === '_blank') {
      const resolved = router.resolve(getRoutePath(props.link))
      window.open(resolved.href, '_blank')
    } else {
      router.push(getRoutePath(props.link))
    }
  }
}

/* 使用说明
# LcButtonLink 按钮链接组件

## 1. 简介
一个低代码平台中极其通用的按钮导航链接组件，可根据提供的链接地址自动识别内部单页面路由跳转与外部 URL 新窗口打开，并且带有微妙悬浮微动画。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | '跳转链接' | 否 | 按钮展示的中文标签名 |
| link | String | - | 是 | 跳转目标地址，如 `/dynamic/lc_cgd/form` 或 `https://www.google.com` |
| type | String | 'primary' | 否 | 按钮样式类型，同 Element Plus 规范 |
| icon | String | '' | 否 | 图标名称，如 `Plus`, `Search`, `Edit`, `Delete` 等 |
| target | String | '_self' | 否 | 打开窗口模式：`_self` (当前窗口跳转)、`_blank` (新窗口打开) |
| size | String | '' | 否 | 按钮尺寸：`large` / `default` / `small` |
| plain | Boolean | false | 否 | 是否为朴素按钮样色 |
| round | Boolean | false | 否 | 是否为圆角按钮 |
| circle | Boolean | false | 否 | 是否为圆形按钮 |
| disabled | Boolean | false | 否 | 是否禁用按钮 |

## 3. 插槽 (Slots)
- `default` 默认插槽：如未设置 `name` 属性，可通过插槽自定义按钮内部显示内容（如文本和复杂标签）。

## 4. 调用示例
```html
<!-- 基础内部路由跳转 -->
<lc-button-link name="新增采购单" link="/dynamic/lc_cgd/form" type="primary" icon="Plus" />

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
