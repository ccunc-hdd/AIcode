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
      <template v-if="fileSize > 0">
        大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b>
      </template>
      <template v-if="fileTotalSize > 0">
        合计不超过 <b style="color: #f56c6c">{{ fileTotalSize }}MB</b>
      </template>
      <template v-if="fileType?.length">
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
import { isBlacklisted } from '@/utils/uploadConfig'
import { isExternal } from "@/utils/validate"
import Sortable from 'sortablejs'
import { useFormItem } from 'element-plus'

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
  // 合计大小限制(MB)
  fileTotalSize: {
    type: Number,
    default: 0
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
// 本批已通过校验、尚未并入 fileList 的字节数，用于合计大小校验
const pendingSize = ref(0)
const showTip = computed(
  () => props.isShowTip && (props.fileType?.length > 0 || props.fileSize > 0 || props.fileTotalSize > 0)
)

// 预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

// 低代码上传场景判定：文件落子库 sys_file，回显必须走 /lowCode/file/preview 流接口
const isLcUpload = () => props.action.includes('/lowCode/file/upload');

// viewer 是前端预览页路由（返回 HTML），媒体资源 src 必须转成后端流接口
function toStreamUrl(url) {
  if (!url) return "";
  return url.includes('/lowCode/preview/viewer') ? url.replace('/lowCode/preview/viewer', '/lowCode/file/preview') : url;
}

// 纯 ID 回显时按上传场景回填媒体流地址
function backfillUrl(fileId) {
  return isLcUpload()
    ? `/lowCode/file/preview?id=${fileId}&type=image`
    : `/system/file/preview?id=${fileId}`;
}

// 获取完整显示路径（相对路径必须经 VITE_APP_BASE_API，否则 /profile 会被前端 SPA 当成页面返回 HTML）
function getPreviewUrl(url) {
  if (!url) return "";
  if (url.indexOf("blob:") === 0) return url;

  // 后端常返回 http://host:8080/profile/...，统一改走前端 baseApi 代理，避免直连端口或落到 SPA
  if (url.indexOf("http://") === 0 || url.indexOf("https://") === 0) {
    try {
      const u = new URL(url);
      if (u.pathname.startsWith("/profile/") || u.pathname.startsWith("/system/file/")) {
        url = u.pathname + u.search;
      } else {
        return url;
      }
    } catch (e) {
      return url;
    }
  }

  let path = url;
  if (!(baseUrl && path.startsWith(baseUrl + "/"))) {
    path = path.startsWith("/") ? baseUrl + path : baseUrl + "/" + path;
  }

  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.includes('appId=')) {
    path += (path.includes('?') ? '&' : '?') + 'appId=' + appId;
  }
  return path;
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
        const existingFile = fileList.value.find(f => (f.fileId === item || f.url === item));
        if (existingFile && existingFile.name && existingFile.name !== existingFile.fileId) {
          return existingFile;
        }
        const nameParam = item.match(/[?&]name=([^&]+)/);
        if (nameParam) {
           // 数据接口回传的 preview/viewer 是前端路由页地址，图片 src 必须转流接口
           newItem = { name: decodeURIComponent(nameParam[1]), url: getPreviewUrl(toStreamUrl(item)), fileId: item.match(/[?&]id=(\d+)/)?.[1] };
        } else if (/^\d+$/.test(item)) {
           // 纯 ID：按上传场景回填流接口地址（低代码子库文件必须走 /lowCode/file/preview）
           newItem = { name: item, url: getPreviewUrl(backfillUrl(item)), fileId: item };
        } else {
           newItem = { name: item, url: getPreviewUrl(item) }
        }
      } else {
        newItem = { ...item }
      }
      if (newItem.id || newItem.value) {
        newItem.fileId = newItem.id || newItem.value;
      }
      if (newItem.url) {
        // 兼容数据接口返回对象数组：url 可能是 /lowCode/preview/viewer 页地址，须转媒体流接口
        newItem.url = getPreviewUrl(toStreamUrl(newItem.url));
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


// 上传前loading加载
async function handleBeforeUpload(file) {
  // 黑名单校验（系统全局禁止上传的扩展名）
  if (await isBlacklisted(file.name)) {
    proxy.$modal.msgError(`该文件格式已被系统禁止上传!`)
    return false
  }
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
  // 校检所有文件合计大小
  if (props.fileTotalSize > 0) {
    const existingSize = fileList.value.reduce((sum, f) => sum + (f.size || 0), 0)
    if ((existingSize + pendingSize.value + file.size) / 1024 / 1024 > props.fileTotalSize) {
      proxy.$modal.msgError(`上传文件合计大小不能超过 ${props.fileTotalSize} MB!`)
      return false
    }
    pendingSize.value += file.size
  }
  proxy.$modal.loading("正在上传图片，请稍候...")
  number.value++
}

// 文件个数超出
function handleExceed() {
  proxy.$modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
}

function handleUploadSuccess(res, file) {
  if (res.code === 200) {
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
    const data = res.data || res;
    const fileId = data.id || data.value || data.fileName || data.url;
    const previewUrl = getPreviewUrl(toStreamUrl(data.url) || backfillUrl(fileId));
    const fileName = data.originalFilename || data.fileName || file.name;
    const item = { name: fileName, url: previewUrl, fileId: fileId, size: file.size };
    uploadList.value.push(item)
    uploadedSuccessfully()
  } else {
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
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
function handleUploadError(err, file) {
  pendingSize.value = Math.max(0, pendingSize.value - (file?.size || 0))
  proxy.$modal.msgError("上传图片失败")
  proxy.$modal.closeLoading()
}

// 预览
function handlePictureCardPreview(file) {
  let url = getPreviewUrl(file.previewUrl || file.url);
  // viewer 是前端路由页（返回 HTML）：必须去掉 baseApi 前缀才能被 SPA 处理，否则 /common 前缀会被代理打到后端 404
  if (url.includes('/lowCode/file/preview')) {
    url = url.replace('/lowCode/file/preview', '/lowCode/preview/viewer').replace(import.meta.env.VITE_APP_BASE_API, '');
  } else if (url.includes('/lowCode/preview/viewer')) {
    url = url.replace(import.meta.env.VITE_APP_BASE_API, '');
  }
  if (!url.includes('type=')) {
    url += (url.includes('?') ? '&' : '?') + 'type=image';
  }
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