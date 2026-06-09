<template>
  <div class="component-upload-image">
    <el-upload
      multiple
      :disabled="realDisabled"
      :action="uploadImgUrl"
      list-type="picture-card"
      :on-success="handleUploadSuccess"
      :before-upload="handleBeforeUpload"
      :data="data"
      :limit="limit"
      :on-error="handleUploadError"
      :on-exceed="handleExceed"
      ref="imageUpload"
      :before-remove="handleDelete"
      :show-file-list="true"
      :headers="headers"
      :file-list="fileList"
      :on-preview="handlePictureCardPreview"
      :class="{ hide: fileList.length >= limit }"
    >
      <el-icon class="avatar-uploader-icon"><plus /></el-icon>
    </el-upload>
    <!-- 上传提示 -->
    <div class="el-upload__tip" v-if="showTip && !realDisabled">
      请上传
      <template v-if="fileSize">
        大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b>
      </template>
      <template v-if="fileType">
        格式为 <b style="color: #f56c6c">{{ fileType.join("/") }}</b>
      </template>
      文件的
    </div>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { getToken } from "@/utils/auth"
import { isExternal } from "@/utils/validate"
import Sortable from 'sortablejs'
import { useFormItem } from 'element-plus'
import { getLcFileTicket } from "@/api/lowCode/file"

const props = defineProps({
  modelValue: [String, Object, Array],
  // 上传接口地址
  action: {
    type: String,
    default: "/common/upload"
  },
  // 上传携带的参数
  data: {
    type: Object
  },
  // 图片数量限制
  limit: {
    type: Number,
    default: 5
  },
  // 大小限制(MB)
  fileSize: {
    type: Number,
    default: 5
  },
  // 文件类型, 例如['png', 'jpg', 'jpeg']
  fileType: {
    type: Array,
    default: () => ["png", "jpg", "jpeg"]
  },
  // 是否显示提示
  isShowTip: {
    type: Boolean,
    default: true
  },
  // 禁用组件（仅查看图片）
  disabled: {
    type: Boolean,
    default: false
  },
  // 拖动排序
  drag: {
    type: Boolean,
    default: true
  }
})

const { proxy } = getCurrentInstance()
const { form } = useFormItem()
const realDisabled = computed(() => props.disabled || form?.disabled)
const emit = defineEmits()
const number = ref(0)
const uploadList = ref([])
const baseUrl = import.meta.env.VITE_APP_BASE_API
const uploadImgUrl = computed(() => import.meta.env.VITE_APP_BASE_API + props.action) // 上传的图片服务器地址
const headers = computed(() => {
  const h = { Authorization: "Bearer " + getToken(), Accept: "application/json" };
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    h['X-App-Id'] = appId;
  }
  return h;
})
const fileList = ref([])
const showTip = computed(
  () => props.isShowTip && (props.fileType || props.fileSize)
)

// 预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

// 获取完整显示路径 (保留原始，用于新开窗口预览)
function getPreviewUrl(url) {
  if (!url) return "";
  if (url.indexOf("http") === 0 || url.indexOf("https") === 0 || url.indexOf("blob:") === 0) return url;
  
  // 处理多应用预览路径
  const appId = sessionStorage.getItem('App-Id');
  if (appId && url.startsWith('/') && !url.includes('appId=')) {
     return url + (url.includes('?') ? '&' : '?') + 'appId=' + appId;
  }
  return url;
}

watch(() => props.modelValue, val => {
  if (val) {
    // 记录是否需要同步格式（如果是数组，则需要显式 emit 字符串以便父组件规范化）
    const needsSync = Array.isArray(val);
    // 首先将值转为数组
    const list = Array.isArray(val) ? val : props.modelValue.split(",")
    // 然后将数组转为对象数组
    fileList.value = list.map(item => {
      let newItem = {}
      if (typeof item === "string") {
        // 如果是纯 ID (数字)，尝试从现有列表中获取名称，防止上传后被 modelValue 覆盖为 ID
        const existingFile = fileList.value.find(f => (f.fileId === item || f.url === item));
        if (existingFile && existingFile.name && existingFile.name !== existingFile.fileId) {
          return existingFile;
        }
        // 如果是预览路径中包含 name 参数，优先取 name
        const nameParam = item.match(/[?&]name=([^&]+)/);
        if (nameParam) {
           newItem = { name: decodeURIComponent(nameParam[1]), url: getPreviewUrl(item), fileId: item.match(/[?&]id=(\d+)/)?.[1] };
        } else if (/^\d+$/.test(item)) {
           newItem = { name: item, url: getPreviewUrl(`/lowCode/preview/viewer?id=${item}&type=image`), fileId: item };
        } else {
           newItem = { name: item, url: getPreviewUrl(item) }
        }
      } else {
        newItem = { ...item }
      }
      
      // 兼容后端返回的对象结构 { id/value, name, url }
      if (newItem.id || newItem.value) {
        newItem.fileId = newItem.id || newItem.value;
      }
      // 区分预览 URL 和渲染 URL
      if (newItem.url) {
        newItem.url = getPreviewUrl(newItem.url);
        // 如果 url 是跳转预览页面的形式，则将其设为 previewUrl
        if (newItem.url.includes('/lowCode/preview/viewer') && !newItem.url.includes('ticket=') && newItem.fileId) {
          if (!newItem.previewUrl) {
            newItem.previewUrl = newItem.url;
          }
          // 异步获取渲染地址 (这里会更新原本映射后的对象)
          handleFetchRenderUrl(newItem);
        }
      }
      return newItem
    })

    // 如果初始化传入的是数组，主动同步回逗号字符串，防止二次提交时仍为数组
    if (needsSync) {
      nextTick(() => {
        emit("update:modelValue", listToString(fileList.value));
      });
    }
  } else {
    fileList.value = []
    return []
  }
},{ deep: true, immediate: true })

// 异步获取渲染流地址
async function handleFetchRenderUrl(item) {
  if (!item.fileId) return;
  try {
    const res = await getLcFileTicket(item.fileId);
    if (res.code === 200 && res.data) {
      item.url = `${baseUrl}/lowCode/file/preview?ticket=${res.data}&type=image`;
      // 关键：修改对象属性后强制触发 fileList 的重新赋值，以确保 el-upload 渲染刷新
      fileList.value = [...fileList.value];
    }
  } catch (err) {
    console.error('获取文件凭证失败', err);
  }
}

// 上传前loading加载
function handleBeforeUpload(file) {
  let isImg = false
  if (props.fileType.length) {
    let fileExtension = ""
    if (file.name.lastIndexOf(".") > -1) {
      fileExtension = file.name.slice(file.name.lastIndexOf(".") + 1)
    }
    isImg = props.fileType.some(type => {
      if (file.type.indexOf(type) > -1) return true
      if (fileExtension && fileExtension.indexOf(type) > -1) return true
      return false
    })
  } else {
    isImg = file.type.indexOf("image") > -1
  }
  if (!isImg) {
    proxy.$modal.msgError(`文件格式不正确，请上传${props.fileType.join("/")}图片格式文件!`)
    return false
  }
  if (file.name.includes(',')) {
    proxy.$modal.msgError('文件名不正确，不能包含英文逗号!')
    return false
  }
  if (props.fileSize) {
    const isLt = file.size / 1024 / 1024 < props.fileSize
    if (!isLt) {
      proxy.$modal.msgError(`上传头像图片大小不能超过 ${props.fileSize} MB!`)
      return false
    }
  }
  proxy.$modal.loading("正在上传图片，请稍候...")
  number.value++
}

// 文件个数超出
function handleExceed() {
  proxy.$modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
}

// 上传成功回调
async function handleUploadSuccess(res, file) {
  if (res.code === 200) {
    const data = res.data || res;
    const fileId = data.id || data.value || data.fileName || data.url;
    let previewUrl = data.url || data.fileName || `/lowCode/preview/viewer?id=${fileId}&type=image`;
    previewUrl = getPreviewUrl(previewUrl);
    const fileName = data.originalFilename || data.fileName || file.name;
    const item = { name: fileName, url: previewUrl, fileId: fileId };
    
    // 如果是低代码图片预览地址，获取渲染凭证
    if (previewUrl.includes('/lowCode/preview/viewer')) {
       item.previewUrl = previewUrl;
       await handleFetchRenderUrl(item);
    }
    
    uploadList.value.push(item)
    uploadedSuccessfully()
  } else {
    number.value--
    proxy.$modal.closeLoading()
    proxy.$modal.msgError(res.msg)
    proxy.$refs.imageUpload.handleRemove(file)
    uploadedSuccessfully()
  }
}

// 删除图片
function handleDelete(file) {
  if (realDisabled.value) return false;
  const findex = fileList.value.map(f => f.name).indexOf(file.name)
  if (findex > -1 && uploadList.value.length === number.value) {
    fileList.value.splice(findex, 1)
    emit("update:modelValue", listToString(fileList.value))
    return false
  }
}

// 上传结束处理
function uploadedSuccessfully() {
  if (number.value > 0 && uploadList.value.length === number.value) {
    fileList.value = fileList.value.filter(f => f.url !== undefined).concat(uploadList.value)
    uploadList.value = []
    number.value = 0
    emit("update:modelValue", listToString(fileList.value))
    proxy.$modal.closeLoading()
  }
}

// 上传失败
function handleUploadError() {
  proxy.$modal.msgError("上传图片失败")
  proxy.$modal.closeLoading()
}

// 预览
function handlePictureCardPreview(file) {
  let url = getPreviewUrl(file.previewUrl || file.url);
  // 转换 API URL 为前端 Viewer 页面 URL，避免同名路由冲突且增强预览功能
  if (url.includes('/lowCode/file/preview') && !url.includes('ticket=')) {
    url = url.replace('/lowCode/file/preview', '/lowCode/preview/viewer');
  }
  if (!url.includes('type=')) {
      url += (url.includes('?') ? '&' : '?') + 'type=image';
  }
  console.log(url)
  previewTitle.value = file.name || "图片预览";
  previewSrc.value = url;
  previewOpen.value = true;
}

// 对象转成指定字符串分隔
function listToString(list, separator) {
  let strs = ""
  separator = separator || ","
  for (let i in list) {
    if (undefined !== list[i].url && list[i].url.indexOf("blob:") !== 0) {
      const val = list[i].fileId || list[i].url.replace(baseUrl, "");
      strs += val + separator
    }
  }
  return strs != "" ? strs.substr(0, strs.length - 1) : ""
}

// 初始化拖拽排序
onMounted(() => {
  if (props.drag && !props.disabled) {
    nextTick(() => {
      const element = proxy.$refs.imageUpload?.$el?.querySelector('.el-upload-list')
      Sortable.create(element, {
        onEnd: (evt) => {
          const movedItem = fileList.value.splice(evt.oldIndex, 1)[0]
          fileList.value.splice(evt.newIndex, 0, movedItem)
          emit('update:modelValue', listToString(fileList.value))
        }
      })
    })
  }
})
</script>

<style scoped lang="scss">
// .el-upload--picture-card 控制加号部分
:deep(.hide .el-upload--picture-card) {
    display: none;
}

:deep(.el-upload.el-upload--picture-card.is-disabled) {
  display: none !important;
} 

// 预览弹窗
:deep(.preview-dialog) {
  .el-dialog__body {
    padding: 0 !important;
    overflow: hidden;
  }

  .el-dialog__header {
    margin: 0;
    padding: 15px 20px;
    border-bottom: 1px solid #f2f2f2;
  }
}

.preview-container {
  flex: 1;
  width: 100%;
  height: 100%;
  background: #f7f7f7;
  
  iframe {
    width: 100% !important;
    height: 85vh !important;
    display: block;
    border: none;
  }
}
</style>