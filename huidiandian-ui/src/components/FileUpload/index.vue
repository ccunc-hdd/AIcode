<template>
  <div class="upload-file">
    <el-upload
      multiple
      :action="uploadFileUrl"
      :before-upload="handleBeforeUpload"
      :file-list="fileList"
      :data="data"
      :limit="limit"
      :on-error="handleUploadError"
      :on-exceed="handleExceed"
      :on-success="handleUploadSuccess"
      :show-file-list="false"
      :headers="headers"
      class="upload-file-uploader"
      ref="fileUpload"
      v-if="!realDisabled"
    >
      <!-- 上传按钮 -->
      <el-button type="primary">选取文件</el-button>
    </el-upload>
    <!-- 上传提示 -->
    <div class="el-upload__tip" v-if="showTip && !realDisabled">
      请上传
      <template v-if="fileSize > 0"> 大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b> </template>
      <template v-if="fileTotalSize > 0"> 合计不超过 <b style="color: #f56c6c">{{ fileTotalSize }}MB</b> </template>
      <template v-if="fileType?.length"> 格式为 <b style="color: #f56c6c">{{ fileType.join("/") }}</b> </template>
      的文件
    </div>
    <!-- 文件列表 -->
    <transition-group ref="uploadFileList" class="upload-file-list el-upload-list el-upload-list--text" name="el-fade-in-linear" tag="ul">
      <li :key="file.uid" class="el-upload-list__item ele-upload-list__item-content" v-for="(file, index) in fileList">
        <el-link underline="never" @click="handlePreview(file)">
          <span class="el-icon-document"> {{ getFileName(file.name) }} </span>
        </el-link>
        <div class="ele-upload-list__item-content-action" v-if="!realDisabled">
          <el-link underline="never" @click="handleDelete(index)" type="danger" >&nbsp;删除</el-link>
        </div>
      </li>
    </transition-group>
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
  // 数量限制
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
    default: () => ["doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "pdf"]
  },
  // 是否显示提示
  isShowTip: {
    type: Boolean,
    default: true
  },
  // 禁用组件（仅查看文件）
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
const uploadFileUrl = computed(() => import.meta.env.VITE_APP_BASE_API + props.action) // 上传文件服务器地址
const headers = computed(() => {
  const h = {
    Authorization: "Bearer " + getToken(),
    Accept: "application/json"
  };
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

watch(() => props.modelValue, val => {
  if (val) {
    // 记录是否需要同步格式（如果是数组，则需要显式 emit 字符串以便父组件规范化）
    const needsSync = Array.isArray(val);
    // 首先将值转为数组
    const list = Array.isArray(val)
      ? val
      : (typeof val === 'string'
        ? val.split(',')
        : (val && typeof val === 'object' ? [val] : [String(val)]))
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
          newItem = { name: decodeURIComponent(nameParam[1]), url: item, fileId: item.match(/[?&]id=(\d+)/)?.[1] };
        } else if (/^\d+$/.test(item)) {
          newItem = { name: item, url: `/lowCode/preview/viewer?id=${item}`, fileId: item };
        } else {
          newItem = { name: item, url: item };
        }
      } else {
        newItem = { ...item }
      }
      
      // 兼容后端返回的对象结构 { id/value, name, url }
      if (newItem.id || newItem.value) {
        newItem.fileId = newItem.id || newItem.value;
      }

      // 如果是低代码预览地址，则处理预览/渲染隔离
      if (newItem.url) {
        newItem.url = getPreviewUrl(newItem.url);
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

// 上传前校检格式和大小
async function handleBeforeUpload(file) {
  // 黑名单校验（系统全局禁止上传的扩展名）
  if (await isBlacklisted(file.name)) {
    proxy.$modal.msgError(`该文件格式已被系统禁止上传!`)
    return false
  }
  // 校检文件类型
  if (props.fileType.length) {
    const fileName = file.name.split('.')
    const fileExt = fileName[fileName.length - 1]
    const isTypeOk = props.fileType.indexOf(fileExt) >= 0
    if (!isTypeOk) {
      proxy.$modal.msgError(`文件格式不正确，请上传${props.fileType.join("/")}格式文件!`)
      return false
    }
  }
  // 校检文件名是否包含特殊字符
  if (file.name.includes(',')) {
    proxy.$modal.msgError('文件名不正确，不能包含英文逗号!')
    return false
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt = file.size / 1024 / 1024 < props.fileSize
    if (!isLt) {
      proxy.$modal.msgError(`上传文件大小不能超过 ${props.fileSize} MB!`)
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
  proxy.$modal.loading("正在上传文件，请稍候...")
  number.value++
  return true
}

// 文件个数超出
function handleExceed() {
  proxy.$modal.msgError(`上传文件数量不能超过 ${props.limit} 个!`)
}

// 上传失败
function handleUploadError(err, file) {
  pendingSize.value = Math.max(0, pendingSize.value - (file?.size || 0))
  proxy.$modal.msgError("上传文件失败")
  proxy.$modal.closeLoading()
}

// 上传成功回调
async function handleUploadSuccess(res, file) {
  if (res.code === 200) {
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
    const data = res.data || res;
    const fileId = data.id || data.value || data.fileName || data.url;
    const url = data.url || data.fileName || `/lowCode/preview/viewer?id=${fileId}`;
    const fileName = data.originalFilename || data.fileName || file.name;
    const item = { name: fileName, url, fileId, size: file.size };

    uploadList.value.push(item)
    uploadedSuccessfully()
  } else {
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
    number.value--
    proxy.$modal.closeLoading()
    proxy.$modal.msgError(res.msg)
    proxy.$refs.fileUpload.handleRemove(file)
    uploadedSuccessfully()
  }
}

// 删除文件
function handleDelete(index) {
  if (realDisabled.value) return;
  fileList.value.splice(index, 1)
  emit("update:modelValue", listToString(fileList.value))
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

// 预览
function handlePreview(file) {
  let url = getPreviewUrl(file.url);
  const name = file.name || "";
  const ext = name.split('.').pop().toLowerCase();
  
  // 确定预览类型
  let type = "file";
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = "image";
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = "video";
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = "doc";
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = "zip";

  // 转换 API URL 为前端 Viewer 页面 URL，解决同名路由冲突
 if (!url.includes('type=')) {
      url += (url.includes('?') ? '&' : '?') + 'type=' + type;
  }
  console.log(url)
  previewTitle.value = name || "文件预览";
  previewSrc.value = url;
  previewOpen.value = true;
}

// 获取文件预览地址
function getPreviewUrl(url) {
  if (!url) return '';
  if (url.startsWith('http') || url.startsWith('blob:')) return url;
  
  // 处理多应用预览地址
  const appId = sessionStorage.getItem('App-Id');
  if (appId && url.startsWith('/') && !url.includes('appId=')) {
     return url + (url.includes('?') ? '&' : '?') + 'appId=' + appId;
  }
  return url;
}

// 获取文件名称
function getFileName(name) {
  // 如果是url那么取最后的名字 如果不是直接返回
  if (name.lastIndexOf("/") > -1) {
    return name.slice(name.lastIndexOf("/") + 1)
  } else {
    return name
  }
}

// 对象转成指定字符串分隔
function listToString(list, separator) {
  let strs = ""
  separator = separator || ","
  for (let i in list) {
    // 优先使用 fileId，若无则使用 url（去掉 baseUrl 后的相对路径）
    const val = list[i].fileId || (list[i].url ? list[i].url.replace(baseUrl, "") : "");
    if (val && val.indexOf("blob:") !== 0) {
      strs += val + separator
    }
  }
  return strs != '' ? strs.substr(0, strs.length - 1) : ''
}

// 初始化拖拽排序
onMounted(() => {
  if (props.drag && !props.disabled) {
    nextTick(() => {
      const element = proxy.$refs.uploadFileList?.$el || proxy.$refs.uploadFileList
      Sortable.create(element, {
        ghostClass: 'file-upload-darg',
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
.file-upload-darg {
  opacity: 0.5;
  background: #c8ebfb;
}
.upload-file-uploader {
  margin-bottom: 5px;
}
.upload-file-list .el-upload-list__item {
  border: 1px solid #e4e7ed;
  line-height: 2;
  margin-bottom: 10px;
  position: relative;
  transition: none !important;
}
.upload-file-list .ele-upload-list__item-content {
padding: 0 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: inherit;
}
.ele-upload-list__item-content-action .el-link {
  margin-right: 10px;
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
