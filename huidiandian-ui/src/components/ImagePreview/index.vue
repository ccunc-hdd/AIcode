<template>
  <el-image
    :src="`${realSrc}`"
    fit="cover"
    :style="`width:${realWidth};height:${realHeight};`"
    :preview-src-list="realSrcList"
    preview-teleported
  >
    <template #error>
      <div class="image-slot">
        <el-icon><picture-filled /></el-icon>
      </div>
    </template>
  </el-image>
</template>

<script setup>
import { isExternal } from "@/utils/validate"

const props = defineProps({
  src: {
    type: String,
    default: ""
  },
  width: {
    type: [Number, String],
    default: ""
  },
  height: {
    type: [Number, String],
    default: ""
  }
})

const realSrc = computed(() => {
  if (!props.src) {
    return
  }
  let real_src = ""
  if (Array.isArray(props.src)) {
    // 如果是对象数组，取第一个
    real_src = props.src[0]?.url || props.src[0]
  } else if (typeof props.src === 'object') {
    real_src = props.src.url || props.src
  } else {
    real_src = props.src.split(",")[0]
  }
  
  if (typeof real_src !== 'string') return ""
  
  if (isExternal(real_src)) {
    return real_src
  }
  // 如果是纯 ID，构造预览地址
  if (/^\d+$/.test(real_src)) {
    return import.meta.env.VITE_APP_BASE_API + "/system/file/preview?id=" + real_src;
  }
  return import.meta.env.VITE_APP_BASE_API + real_src
})

const realSrcList = computed(() => {
  if (!props.src) {
    return
  }
  let list = []
  if (Array.isArray(props.src)) {
     list = props.src.map(item => (typeof item === 'object' ? item.url : item))
  } else if (typeof props.src === 'object') {
     list = [props.src.url || props.src]
  } else {
     list = props.src.split(",")
  }
  
  let srcList = []
  list.forEach(item => {
    if (typeof item !== 'string') return
    if (isExternal(item)) {
      srcList.push(item)
    } else if (/^\d+$/.test(item)) {
      srcList.push(import.meta.env.VITE_APP_BASE_API + "/system/file/preview?id=" + item)
    } else {
      srcList.push(import.meta.env.VITE_APP_BASE_API + item)
    }
  })
  return srcList
})

const realWidth = computed(() =>
  typeof props.width == "string" ? props.width : `${props.width}px`
)

const realHeight = computed(() =>
  typeof props.height == "string" ? props.height : `${props.height}px`
)
</script>

<style lang="scss" scoped>
.el-image {
  border-radius: 5px;
  background-color: #ebeef5;
  box-shadow: 0 0 5px 1px #ccc;
  :deep(.el-image__inner) {
    transition: all 0.3s;
    cursor: pointer;
    &:hover {
      transform: scale(1.2);
    }
  }
  :deep(.image-slot) {
    display: flex;
    justify-content: center;
    align-items: center;
    width: 100%;
    height: 100%;
    color: #909399;
    font-size: 30px;
  }
}
</style>
