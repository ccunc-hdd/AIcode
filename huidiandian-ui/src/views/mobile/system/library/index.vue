<template>
  <div class="library-page">
    <div ref="headerRef">
      <mobile-page-header title="文件管理">
        <template #right>
          <van-icon name="replay" size="18" @click="onRefresh" />
        </template>
      </mobile-page-header>
    </div>

    <div class="page-body">
      <div class="sticky-bar" :style="{ top: headerHeight + 'px' }">
        <van-search v-model="queryParams.fileName" placeholder="搜索您的文件" shape="round" @search="handleQuery"
          @clear="handleQuery" />

        <div class="category-chips">
          <span v-for="item in categories" :key="item.value" class="chip"
            :class="{ active: currentCategory === item.value }" @click="handleCategorySelect(item.value)">
            {{ item.label }}
          </span>
        </div>
      </div>

      <div class="path-bar">
        <span v-if="currentFolderId !== 0" class="path-back" @click="handleBackFolder">
          <van-icon name="arrow-left" /> 返回上级
        </span>
        <span v-else class="path-root">全部文件</span>
        <span v-if="breadcrumbs.length > 0" class="path-current">{{ currentFolderName }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="file-list">
          <div v-for="folder in displayFolders" :key="'f' + folder.id" class="file-card"
            @click="enterFolder(folder)" @contextmenu.prevent="openActionSheet(folder, 'folder')">
            <div class="file-icon-wrap folder">
              <van-icon name="folder-o" />
            </div>
            <div class="file-main">
              <div class="file-name">{{ folder.folderName }}</div>
              <div class="file-meta">
                <span class="meta-item">文件夹</span>
                <span class="meta-item"><van-icon name="clock-o" /> {{ folder.createTime }}</span>
              </div>
            </div>
            <van-icon name="arrow" class="file-arrow" />
          </div>

          <div v-for="file in displayFiles" :key="'i' + file.id" class="file-card"
            @click="openActionSheet(file, 'file')" @contextmenu.prevent="openActionSheet(file, 'file')">
            <div class="file-icon-wrap" :class="getFileIconClass(file.fileExt)">
              <van-icon :name="getFileIcon(file.fileExt)" />
            </div>
            <div class="file-main">
              <div class="file-name">{{ file.originalName }}</div>
              <div class="file-meta">
                <span class="meta-item">{{ getTypeLabel(file.fileExt) }}</span>
                <span class="meta-item">{{ formatSize(file.fileSize) }}</span>
              </div>
              <div class="file-meta">
                <span class="meta-item"><van-icon name="clock-o" /> {{ file.createTime }}</span>
              </div>
            </div>
            <van-icon name="arrow" class="file-arrow" />
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && isEmpty" description="暂无文件" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="bottom-bar">
      <van-uploader :after-read="handleUpload" multiple :max-count="9" :preview-image="false" :preview-full-image="false"
        class="uploader-inline">
        <van-button round type="primary" icon="plus" :loading="uploading">上传文件</van-button>
      </van-uploader>
      <van-button round plain icon="add-o" @click="handleAddFolder">新建文件夹</van-button>
    </div>

    <!-- 新建文件夹 / 重命名 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '60%' }" @closed="handlePopupClosed">
      <div class="popup-panel">
        <div class="popup-header">
          <h3 class="popup-title">{{ dialogTitle }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>
        <div class="popup-body">
          <div class="popup-card">
            <van-field v-model="form.name" label="名称" placeholder="请输入名称" clearable required class="field-block">
              <template #label>
                <span>名称</span>
                <span v-if="form.ext" class="label-ext">{{ form.ext }}</span>
              </template>
            </van-field>
            <div v-if="form.ext" class="field-tip">文件后缀不可修改</div>
          </div>
        </div>
        <div class="popup-action-bar">
          <van-button round block plain native-type="button" @click="cancel">取 消</van-button>
          <van-button round block type="primary" native-type="button" :loading="submitting" @click="submitForm">
            确 定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择目标文件夹 -->
    <van-popup v-model:show="moveOpen" position="bottom" round :style="{ height: '78%' }">
      <div class="popup-panel">
        <div class="popup-header">
          <h3 class="popup-title">选择目标文件夹</h3>
          <van-icon name="cross" size="18" @click="moveOpen = false" />
        </div>
        <div class="popup-body no-padding">
          <van-tree-select v-model:active-id="moveTargetId" :items="folderTree" :height="treeHeight" />
        </div>
        <div class="popup-action-bar">
          <van-button round block plain native-type="button" @click="moveOpen = false">取 消</van-button>
          <van-button round block type="primary" native-type="button" :loading="submitting" @click="submitMove">确 定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 文件操作 -->
    <van-action-sheet v-model:show="actionVisible" :actions="actions" cancel-text="取消"
      @select="handleActionSelect" />
  </div>
</template>

<script setup name="MobileFileLibrary">
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'
import {
  listLibrary, addFolder, updateFolder, delFolder, delFile, renameFile, moveFile, getFolderTree
} from '@/api/system/library'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const categories = [
  { label: '全部', value: 'all' },
  { label: '图片', value: 'image' },
  { label: '视频', value: 'video' },
  { label: '文档', value: 'doc' },
  { label: '压缩包', value: 'zip' }
]

const loading = ref(true)
const refreshing = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const uploadPending = ref(0)
const headerRef = ref(null)
const headerHeight = ref(52)

const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const folders = ref([])
const files = ref([])
const breadcrumbs = ref([])
const currentFolderId = ref(0)
const currentCategory = ref('all')
const queryParams = reactive({ fileName: '' })

const open = ref(false)
const dialogTitle = ref('')
const form = ref({ id: null, name: '', ext: '', type: '' })

const moveOpen = ref(false)
const moveTargetId = ref(0)
const folderTree = ref([])

const actionVisible = ref(false)
const actions = ref([])
const currentItem = reactive({ item: null, type: '' })

const hasMore = computed(() => files.value.length + folders.value.length < total.value)

const displayFolders = computed(() => {
  if (currentCategory.value !== 'all') return []
  return folders.value.filter(f => !queryParams.fileName || (f.folderName || '').includes(queryParams.fileName))
})

const displayFiles = computed(() => {
  let filtered = files.value
  if (currentCategory.value !== 'all') {
    filtered = filtered.filter(f => {
      const ext = f.fileExt?.toLowerCase()
      if (currentCategory.value === 'image') return isImage(ext)
      if (currentCategory.value === 'video') return isVideo(ext)
      if (currentCategory.value === 'doc') return isDoc(ext)
      if (currentCategory.value === 'zip') return isZip(ext)
      return true
    })
  }
  if (queryParams.fileName) {
    filtered = filtered.filter(f => (f.originalName || '').includes(queryParams.fileName))
  }
  return filtered
})

const isEmpty = computed(() => displayFolders.value.length === 0 && displayFiles.value.length === 0)

const currentFolderName = computed(() => {
  const last = breadcrumbs.value[breadcrumbs.value.length - 1]
  return last ? last.name : ''
})

const treeHeight = computed(() => {
  return Math.max(200, Math.round(window.innerHeight * 0.78) - 150)
})

/** 查询文件列表 */
function getList(reset = false) {
  if (reset) {
    pageNum.value = 1
  }
  loading.value = true
  listLibrary(currentFolderId.value, pageNum.value, pageSize.value).then(res => {
    const data = res.data || res
    const rows = data.folders || []
    const fileRows = data.files || []
    total.value = Number(data.total || 0)
    folders.value = reset ? rows : [...folders.value, ...rows]
    files.value = reset ? fileRows : [...files.value, ...fileRows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  currentFolderId.value = 0
  breadcrumbs.value = []
  getList(true)
}

function loadMore() {
  pageNum.value++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

function handleCategorySelect(value) {
  currentCategory.value = value
  if (value !== 'all') {
    currentFolderId.value = 0
    breadcrumbs.value = []
  }
  getList(true)
}

function enterFolder(folder) {
  currentFolderId.value = folder.id
  breadcrumbs.value.push({ id: folder.id, name: folder.folderName })
  getList(true)
}

function handleBackFolder() {
  breadcrumbs.value.pop()
  const parent = breadcrumbs.value[breadcrumbs.value.length - 1]
  currentFolderId.value = parent ? parent.id : 0
  getList(true)
}

const isImage = (ext) => ['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext?.toLowerCase())
const isDoc = (ext) => ['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext?.toLowerCase())
const isZip = (ext) => ['zip', 'rar', '7z', 'tar', 'gz'].includes(ext?.toLowerCase())
const isVideo = (ext) => ['mp4', 'avi', 'mov', 'wmv'].includes(ext?.toLowerCase())

function getFileIcon(ext) {
  if (isImage(ext)) return 'photo-o'
  if (isDoc(ext)) return 'description'
  if (isZip(ext)) return 'logistics'
  if (isVideo(ext)) return 'video-o'
  return 'file-o'
}

function getFileIconClass(ext) {
  if (isImage(ext)) return 'image'
  if (isDoc(ext)) return 'doc'
  if (isZip(ext)) return 'zip'
  if (isVideo(ext)) return 'video'
  return 'other'
}

function getTypeLabel(ext) {
  const lower = (ext || '').toLowerCase()
  if (isImage(lower)) return '图片'
  if (isDoc(lower)) return '文档'
  if (isZip(lower)) return '压缩包'
  if (isVideo(lower)) return '视频'
  return '文件'
}

function formatSize(bytes) {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

/** 上传文件 */
function handleUpload(file) {
  const list = Array.isArray(file) ? file : [file]
  if (list.length === 0) return
  const appId = sessionStorage.getItem('App-Id')
  const folderId = currentFolderId.value
  const tasks = list.map(item => {
    const formData = new FormData()
    formData.append('file', item.file)
    formData.append('folderId', folderId)
    let url = '/system/file/upload'
    if (appId) {
      url += '?appId=' + appId
    }
    return request({
      url,
      method: 'post',
      data: formData
    }).then(res => {
      const data = res.data || res || {}
      item.id = data.id
    })
  })
  uploadPending.value += 1
  uploading.value = true
  return Promise.all(tasks).then(() => {
    showSuccessToast('上传成功')
  }).catch(() => {
    showToast('上传失败')
  }).finally(() => {
    uploadPending.value -= 1
    if (uploadPending.value <= 0) {
      uploadPending.value = 0
      uploading.value = false
      getList(true)
    }
  })
}

/** 打开操作菜单 */
function openActionSheet(item, type) {
  currentItem.item = item
  currentItem.type = type
  if (type === 'folder') {
    actions.value = [
      { name: '进入文件夹', key: 'enter' },
      { name: '重命名', key: 'rename' },
      { name: '移动', key: 'move' },
      { name: '删除', key: 'delete', color: '#EF4444' }
    ]
  } else {
    actions.value = [
      { name: '下载', key: 'download' },
      { name: '重命名', key: 'rename' },
      { name: '移动', key: 'move' },
      { name: '删除', key: 'delete', color: '#EF4444' }
    ]
  }
  actionVisible.value = true
}

function handleActionSelect(action) {
  actionVisible.value = false
  const item = currentItem.item
  const type = currentItem.type
  if (!item) return
  if (action.key === 'enter') enterFolder(item)
  else if (action.key === 'rename') openRename(item, type)
  else if (action.key === 'move') openMove()
  else if (action.key === 'delete') handleDelete(item, type)
  else if (action.key === 'download') handleDownload(item)
}

/** 新建文件夹 */
function handleAddFolder() {
  form.value = { id: null, name: '', type: 'folder' }
  dialogTitle.value = '新建文件夹'
  open.value = true
}

/** 重命名 */
function openRename(item, type) {
  if (type === 'folder') {
    form.value = { id: item.id, name: item.folderName, ext: '', type: 'renameFolder' }
  } else {
    const fullName = item.originalName || ''
    const dotIndex = fullName.lastIndexOf('.')
    const baseName = dotIndex > 0 ? fullName.slice(0, dotIndex) : fullName
    const ext = dotIndex > 0 ? fullName.slice(dotIndex) : ''
    form.value = { id: item.id, name: baseName, ext, type: 'renameFile' }
  }
  dialogTitle.value = '重命名'
  open.value = true
}

function cancel() {
  open.value = false
}

function handlePopupClosed() {
  open.value = false
  form.value = { id: null, name: '', ext: '', type: '' }
  getList(true)
}

/** 提交新建/重命名 */
function submitForm() {
  const name = (form.value.name || '').trim()
  if (!name) {
    showToast('请输入名称')
    return
  }
  submitting.value = true
  let task = null
  if (form.value.type === 'folder') {
    task = addFolder({ folderName: name, parentId: currentFolderId.value })
  } else if (form.value.type === 'renameFile') {
    task = renameFile({ id: form.value.id, originalName: name + form.value.ext })
  } else if (form.value.type === 'renameFolder') {
    task = updateFolder({ id: form.value.id, folderName: name })
  }
  if (!task) {
    submitting.value = false
    return
  }
  task.then(() => {
    showSuccessToast(form.value.type === 'folder' ? '新建成功' : '重命名成功')
    open.value = false
    getList(true)
  }).finally(() => {
    submitting.value = false
  })
}

/** 删除 */
function handleDelete(item, type) {
  const label = type === 'folder' ? item.folderName : item.originalName
  showConfirmDialog({
    title: '删除确认',
    message: `确定要删除 ${label} 吗？`
  }).then(() => {
    return type === 'folder' ? delFolder(item.id) : delFile(item.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 下载 */
function handleDownload(item) {
  if (!item || !item.id) return
  const fileName = item.originalName
  const appId = sessionStorage.getItem('App-Id')
  let url = import.meta.env.VITE_APP_BASE_API +
    '/system/file/download?id=' + item.id +
    '&fileName=' + encodeURIComponent(fileName)

  if (appId && !url.includes('appId=')) {
    url += `&appId=${appId}`
  }

  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

/** 移动：打开文件夹树 */
function openMove() {
  moveOpen.value = true
  moveTargetId.value = 0
  getFolderTree().then(res => {
    const list = res.data || res || []
    folderTree.value = [{
      text: '全部文件',
      value: 0,
      children: list.map(item => ({ text: item.folderName, value: item.id }))
    }]
  }).catch(() => {
    folderTree.value = [{ text: '全部文件', value: 0 }]
  })
}

/** 提交移动 */
function submitMove() {
  const item = currentItem.item
  const type = currentItem.type
  if (!item) return
  if (moveTargetId.value === null || moveTargetId.value === undefined) {
    showToast('请选择目标文件夹')
    return
  }
  const targetId = Number(moveTargetId.value)
  if (type === 'folder') {
    if (item.id === targetId) {
      showToast('不能移动到自身')
      return
    }
    submitting.value = true
    updateFolder({ id: item.id, parentId: targetId }).then(() => {
      showSuccessToast('移动成功')
      moveOpen.value = false
      getList(true)
    }).finally(() => {
      submitting.value = false
    })
  } else {
    submitting.value = true
    moveFile({ id: item.id, folderId: targetId }).then(() => {
      showSuccessToast('移动成功')
      moveOpen.value = false
      getList(true)
    }).finally(() => {
      submitting.value = false
    })
  }
}

function updateHeaderHeight() {
  nextTick(() => {
    if (headerRef.value) {
      headerHeight.value = headerRef.value.offsetHeight
    }
  })
}

onMounted(() => {
  updateHeaderHeight()
  getList(true)
})
</script>

<style lang="scss" scoped>
.library-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
  overflow-x: hidden;
}

.sticky-bar {
  position: sticky;
  top: 0;
  z-index: 9;
  background-color: #F8FAFC;
  padding: 4px 12px 0;

  :deep(.van-search) {
    padding: 0;
    background: transparent;
  }
}

.category-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 10px 0 4px;

  .chip {
    display: inline-flex;
    align-items: center;
    min-height: 32px;
    padding: 0 14px;
    border-radius: 16px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.page-body {
  padding: 0 12px;
  overflow-x: hidden;
}

.path-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0 10px;
  font-size: 12px;
  color: #94A3B8;

  .path-back {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    min-height: 44px;
    color: #3B82F6;
    font-size: 13px;
  }

  .path-root {
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    font-size: 13px;
    color: #475569;
  }

  .path-current {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    text-align: right;
  }
}

.file-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.file-card {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #fff;
  border-radius: 16px;
  padding: 12px 14px;

  .file-icon-wrap {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border-radius: 12px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 20px;
    flex-shrink: 0;

    &.folder {
      background: #FEF3C7;
      color: #F59E0B;
    }

    &.image {
      background: #ECFDF5;
      color: #10B981;
    }

    &.doc {
      background: #EFF6FF;
      color: #3B82F6;
    }

    &.zip {
      background: #FFF7ED;
      color: #F97316;
    }

    &.video {
      background: #FEF2F2;
      color: #EF4444;
    }

    &.other {
      background: #F1F5F9;
      color: #94A3B8;
    }
  }

  .file-main {
    flex: 1;
    min-width: 0;
  }

  .file-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .file-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 4px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .file-arrow {
    flex-shrink: 0;
    color: #CBD5E1;
    font-size: 14px;
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;

  > * {
    flex: 1;
    min-width: 0;
  }

  .uploader-inline {
    :deep(.van-uploader__wrapper) {
      width: 100%;
    }

    :deep(.van-button) {
      width: 100%;
    }
  }
}

.popup-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;

  .popup-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    padding: 16px;

    .popup-title {
      flex: 1;
      margin: 0;
      font-size: 17px;
      font-weight: 700;
      color: #0F172A;
    }
  }

  .popup-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 12px;

    &.no-padding {
      padding: 0;
      background: #fff;
    }
  }

  .popup-card {
    background: #fff;
    border-radius: 16px;
    overflow: hidden;
  }

  .popup-action-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-shrink: 0;
    padding: 10px 16px;
    padding-bottom: calc(10px + env(safe-area-inset-bottom));
    background: #fff;
    border-top: 1px solid #F1F5F9;

    > * {
      flex: 1;
    }
  }
}

.field-block {
  :deep(.van-field__label) {
    width: 60px;
    color: #0F172A;
    font-size: 14px;
    white-space: nowrap;
  }
}

.label-ext {
  color: #EF4444;
}

.field-tip {
  padding: 0 16px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
}
</style>
