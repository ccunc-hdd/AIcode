<template>
  <div class="app-container baidu-disk-style">
    <el-container class="main-container">
      <!-- 左侧侧边栏 -->
      <el-aside width="200px" class="aside-menu">
        <div class="aside-header">
          <span class="title">我的文件</span>
        </div>
        <el-menu default-active="all" class="category-menu" @select="handleCategorySelect">
          <el-menu-item index="all">
            <el-icon>
              <Files />
            </el-icon>
            <span>全部文件</span>
          </el-menu-item>
          <el-menu-item index="image">
            <el-icon>
              <Picture />
            </el-icon>
            <span>图片</span>
          </el-menu-item>
          <el-menu-item index="video">
            <el-icon>
              <VideoCamera />
            </el-icon>
            <span>视频</span>
          </el-menu-item>
          <el-menu-item index="doc">
            <el-icon>
              <Document />
            </el-icon>
            <span>文档</span>
          </el-menu-item>
          <el-menu-item index="zip">
            <el-icon>
              <Box />
            </el-icon>
            <span>压缩包</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <!-- 主要内容区 -->
      <el-main class="content-main">
        <div class="main-nav-bar">
          <div class="top-row">
            <div class="action-buttons">
              <el-upload class="upload-inline" :action="uploadUrl" :headers="headers"
                :data="{ folderId: currentFolderId }" :on-success="handleUploadSuccess" :show-file-list="false">
                <el-button type="primary" class="baidu-btn primary">
                  <el-icon>
                    <Upload />
                  </el-icon> 上传
                </el-button>
              </el-upload>
              <el-button class="baidu-btn outline" @click="handleAddFolder">
                <el-icon>
                  <FolderAdd />
                </el-icon> 新建文件夹
              </el-button>
            </div>

            <div class="view-ops">
              <el-input v-model="queryParams.fileName" placeholder="搜索您的文件" class="search-input" prefix-icon="Search"
                clearable @input="handleSearch" />
              <el-button-group class="view-type-toggle">
                <el-button :type="viewType === 'grid' ? 'primary' : 'default'" size="small" @click="viewType = 'grid'">
                  <el-icon>
                    <Menu />
                  </el-icon>
                </el-button>
                <el-button :type="viewType === 'list' ? 'primary' : 'default'" size="small" @click="viewType = 'list'">
                  <el-icon>
                    <List />
                  </el-icon>
                </el-button>
              </el-button-group>
            </div>
          </div>

          <div class="breadcrumb-row">
            <el-breadcrumb separator-class="el-icon-arrow-right">
              <el-breadcrumb-item @click.native="handleBreadcrumb(0)">全部文件</el-breadcrumb-item>
              <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index"
                @click.native="handleBreadcrumb(item.id)">
                {{ item.name }}
              </el-breadcrumb-item>
            </el-breadcrumb>
          </div>
        </div>

        <div class="file-display-area" v-loading="loading">
          <div class="display-content" :class="{ 'is-empty': isEmpty }">
            <template v-if="!isEmpty">
              <!-- 网格视图 -->
              <el-row :gutter="10" v-if="viewType === 'grid'" class="file-grid">
                <el-col :xs="8" :sm="6" :md="4" :lg="3" v-for="item in displayFolders" :key="'f' + item.id"
                  class="grid-item">
                  <div class="item-card" @click="enterFolder(item)"
                    @contextmenu.prevent="showContextMenu($event, item, 'folder')">
                    <div class="icon-box folder">
                      <el-icon>
                        <Folder />
                      </el-icon>
                    </div>
                    <div class="name-text" :title="item.folderName">{{ item.folderName }}</div>
                  </div>
                </el-col>

                <el-col :xs="8" :sm="6" :md="4" :lg="3" v-for="item in displayFiles" :key="'i' + item.id"
                  class="grid-item">
                  <div class="item-card" @click="previewFile(item)"
                    @contextmenu.prevent="showContextMenu($event, item, 'file')">
                    <div class="icon-box">
                      <el-icon v-if="isImage(item.fileExt)" class="img-icon">
                        <Picture />
                      </el-icon>
                      <el-icon v-else-if="isDoc(item.fileExt)" class="doc-icon">
                        <Document />
                      </el-icon>
                      <el-icon v-else-if="isZip(item.fileExt)" class="zip-icon">
                        <Box />
                      </el-icon>
                      <el-icon v-else-if="isVideo(item.fileExt)" class="video-icon">
                        <VideoCamera />
                      </el-icon>
                      <el-icon v-else class="file-icon">
                        <Files />
                      </el-icon>
                    </div>
                    <div class="name-text" :title="item.originalName">{{ item.originalName }}</div>
                  </div>
                </el-col>
              </el-row>

              <!-- 列表视图 -->
              <el-table v-else
                :data="[...displayFolders.map(f => ({ ...f, isFolder: true })), ...displayFiles.map(f => ({ ...f, isFolder: false }))]"
                class="file-table" @row-click="handleRowClick" @row-contextmenu="handleRowContextMenu">
                <el-table-column label="文件名" min-width="400">
                  <template #default="scope">
                    <div class="table-name-cell">
                      <el-icon v-if="scope.row.isFolder" class="folder-icon">
                        <Folder />
                      </el-icon>
                      <el-icon v-else-if="isImage(scope.row.fileExt)" class="img-icon">
                        <Picture />
                      </el-icon>
                      <el-icon v-else-if="isDoc(scope.row.fileExt)" class="doc-icon">
                        <Document />
                      </el-icon>
                      <el-icon v-else-if="isZip(scope.row.fileExt)" class="zip-icon">
                        <Box />
                      </el-icon>
                      <el-icon v-else-if="isVideo(scope.row.fileExt)" class="video-icon">
                        <VideoCamera />
                      </el-icon>
                      <el-icon v-else class="file-icon">
                        <Files />
                      </el-icon>
                      <span class="file-name">{{ scope.row.isFolder ? scope.row.folderName : scope.row.originalName
                      }}</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="大小" width="150" align="right">
                  <template #default="scope">
                    {{ scope.row.isFolder ? '-' : formatSize(scope.row.fileSize) }}
                  </template>
                </el-table-column>
                <el-table-column label="修改日期" width="200" align="right">
                  <template #default="scope">
                    {{ scope.row.createTime }}
                  </template>
                </el-table-column>
              </el-table>
            </template>
            <el-empty v-else description="暂无文件" />
          </div>

          <!-- 统一分页 -->
          <div class="pagination-bar" v-if="total >= 0">
            <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total"
              :page-sizes="[20, 50, 100]" layout="total, sizes, prev, pager, next" @size-change="handleSizeChange"
              @current-change="handleCurrentChange" />
          </div>
        </div>
      </el-main>
    </el-container>

    <!-- 操作对话框 -->
    <el-dialog :title="dialogTitle" v-model="open" width="400px" class="baidu-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入名称" autocomplete="off">
            <template v-if="form.ext" #append>
              <span style="color: #999; font-size: 13px;">{{ form.ext }}</span>
            </template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cancel">取 消</el-button>
          <el-button type="primary" @click="submitForm" class="baidu-btn primary">确 定</el-button>
        </div>
      </template>
    </el-dialog>



    <!-- 右键操作菜单 -->
    <div v-if="contextMenu.visible" class="context-menu"
      :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }" @mouseleave="contextMenu.visible = false">
      <div class="context-menu-item" @click="handleRename">
        <el-icon>
          <Edit />
        </el-icon> 重命名
      </div>
      <div v-if="contextMenu.type === 'file'" class="context-menu-item" @click="handleDownload">
        <el-icon>
          <Download />
        </el-icon> 下载
      </div>
      <div class="context-menu-item" @click="handleMove">
        <el-icon>
          <Rank />
        </el-icon> 移动
      </div>
      <div class="context-menu-item danger" @click="handleDelete">
        <el-icon>
          <Delete />
        </el-icon> 删除
      </div>
    </div>

    <!-- 移动文件夹/文件对话框 -->
    <el-dialog title="选择目标文件夹" v-model="moveOpen" width="400px" class="baidu-dialog">
      <div class="move-tree-container" v-loading="treeLoading">
        <el-tree :data="folderTree" :props="defaultProps" node-key="id" ref="treeRef" highlight-current
          @node-click="handleTreeNodeClick" :default-expanded-keys="[0]" :expand-on-click-node="false">
          <template #default="{ node }">
            <span class="custom-tree-node">
              <el-icon style="vertical-align: middle; margin-right: 5px; color: #ffca28;">
                <Folder />
              </el-icon>
              <span style="vertical-align: middle;">{{ node.label }}</span>
            </span>
          </template>
        </el-tree>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="moveOpen = false">取 消</el-button>
          <el-button type="primary" @click="submitMove" class="baidu-btn primary" :disabled="!selectedTargetFolder">确
            定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" destroy-on-close>
      <div class="preview-container">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="FileLibrary">
import { ref, onMounted, computed, reactive } from 'vue';
import { useRouter } from 'vue-router';
import { getToken } from "@/utils/auth";
import { listLibrary, addFolder, delFolder, delFile, renameFile, moveFile, getFolderTree, getFileTicket } from "@/api/system/library";
import FileTypeUtils from "@/utils/file";
import { handleTree } from "@/utils/huidiandian";
import { ElMessage, ElMessageBox } from 'element-plus';

const router = useRouter();
const loading = ref(false);
const pageNum = ref(1);
const pageSize = ref(20);
const total = ref(0);
const folders = ref([]);
const files = ref([]);
const breadcrumbs = ref([]);
const currentFolderId = ref(0);
const viewType = ref('grid'); // 'grid' or 'list'
const currentCategory = ref('all');
const queryParams = reactive({ fileName: "" });
const hasLocalFolderIcon = ref(false);
const uploadUrl = computed(() => {
  let url = import.meta.env.VITE_APP_BASE_API + "/system/file/upload";
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    url += (url.includes('?') ? '&' : '?') + 'appId=' + appId;
  }
  return url;
});
const headers = computed(() => ({ 
  Authorization: "Bearer " + getToken(),
  "X-App-Id": sessionStorage.getItem('App-Id')
}));
const open = ref(false);
const dialogTitle = ref("");
const form = ref({ id: null, name: "", ext: "", type: "" });
const rules = { name: [{ required: true, message: "名称不能为空", trigger: "blur" }] };

// 右键菜单
const contextMenu = reactive({ visible: false, x: 0, y: 0, item: null, type: '' });

// 文件预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

// 处理数据显示（过滤和分类）
const displayFolders = computed(() => {
  if (currentCategory.value !== 'all') return [];
  return folders.value.filter(f => !queryParams.fileName || f.folderName.includes(queryParams.fileName));
});

const displayFiles = computed(() => {
  let filtered = files.value;
  if (currentCategory.value !== 'all') {
    filtered = filtered.filter(f => {
      const ext = f.fileExt?.toLowerCase();
      if (currentCategory.value === 'image') return isImage(ext);
      if (currentCategory.value === 'video') return isVideo(ext);
      if (currentCategory.value === 'doc') return isDoc(ext);
      if (currentCategory.value === 'zip') return isZip(ext);
      return true;
    });
  }
  if (queryParams.fileName) {
    filtered = filtered.filter(f => f.originalName.includes(queryParams.fileName));
  }
  return filtered;
});

const isEmpty = computed(() => displayFolders.value.length === 0 && displayFiles.value.length === 0);

const getList = () => {
  loading.value = true;
  listLibrary(currentFolderId.value, pageNum.value, pageSize.value).then(res => {
    const data = res.data || res;
    folders.value = data.folders || [];
    files.value = data.files || [];
    total.value = Number(data.total || 0);
    loading.value = false;
  }).catch((err) => {
    console.error('Failed to load file library:', err);
    loading.value = false;
  });
};

const handleCurrentChange = (val) => {
  pageNum.value = val;
  getList();
};

const handleSizeChange = (val) => {
  pageSize.value = val;
  pageNum.value = 1;
  getList();
};

const enterFolder = (folder) => {
  currentFolderId.value = folder.id;
  breadcrumbs.value.push({ id: folder.id, name: folder.folderName });
  pageNum.value = 1;
  getList();
};

const handleBreadcrumb = (id) => {
  currentFolderId.value = id;
  if (id === 0) {
    breadcrumbs.value = [];
  } else {
    const index = breadcrumbs.value.findIndex(b => b.id === id);
    if (index !== -1) {
      breadcrumbs.value = breadcrumbs.value.slice(0, index + 1);
    }
  }
  pageNum.value = 1;
  getList();
};

const handleCategorySelect = (key) => {
  currentCategory.value = key;
  if (key !== 'all') {
    currentFolderId.value = 0;
    breadcrumbs.value = [];
  }
  pageNum.value = 1;
  getList();
};

const handleAddFolder = () => {
  form.value = { id: null, name: "", type: "folder" };
  dialogTitle.value = "新建文件夹";
  open.value = true;
};

const handleUploadSuccess = () => {
  ElMessage.success("上传成功");
  getList();
};

const handleRowClick = (row) => {
  if (row.isFolder) enterFolder(row);
  else previewFile(row);
};

const previewFile = (item) => {
  const ext = (item.fileExt || '').toLowerCase();
  let type = FileTypeUtils.getPreviewType(ext);

  // 获取票据后
  const appId = sessionStorage.getItem('App-Id');
  getFileTicket(item.id).then(res => {
    const ticket = res.data || res;
    const routeUrl = router.resolve({
      path: '/system/library/preview',
      query: {
        id: item.id,
        ticket: ticket,
        type: type,
        name: item.originalName || '',
        appId: appId // 传递多应用标识
      }
    });
    
    previewTitle.value = item.originalName;
    previewSrc.value = routeUrl.href;
    previewOpen.value = true;
  });
};

const handleDownload = () => {
  contextMenu.visible = false;
  const item = contextMenu.item;
  if (!item || item.isFolder) return;

  const fileName = item.originalName;
  const appId = sessionStorage.getItem('App-Id');
  getFileTicket(item.id).then(res => {
    const ticket = res.data || res;
    let url = import.meta.env.VITE_APP_BASE_API +
      '/system/file/download?ticket=' + ticket +
      '&fileName=' + encodeURIComponent(fileName);
    
    if (appId && !url.includes('appId=')) {
        url += `&appId=${appId}`;
    }

    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  });
};

const handleRowContextMenu = (row, column, event) => {
  event.preventDefault();
  showContextMenu(event, row, row.isFolder ? 'folder' : 'file');
};

const isImage = (ext) => ['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext?.toLowerCase());
const isDoc = (ext) => ['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext?.toLowerCase());
const isZip = (ext) => ['zip', 'rar', '7z', 'tar', 'gz'].includes(ext?.toLowerCase());
const isVideo = (ext) => ['mp4', 'avi', 'mov', 'wmv'].includes(ext?.toLowerCase());

const formatSize = (bytes) => {
  if (!bytes) return '0 B';
  const k = 1024;
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB'];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
};

const showContextMenu = (event, item, type) => {
  contextMenu.visible = true;
  contextMenu.x = event.clientX;
  contextMenu.y = event.clientY;
  contextMenu.item = item;
  contextMenu.type = type;
};

const handleRename = () => {
  contextMenu.visible = false;
  const item = contextMenu.item;
  const type = contextMenu.type;
  if (type === 'folder') {
    form.value = { id: item.id, name: item.folderName, ext: '', type: 'renameFolder' };
  } else {
    // 分离主名和后缀
    const fullName = item.originalName || '';
    const dotIndex = fullName.lastIndexOf('.');
    const baseName = dotIndex > 0 ? fullName.slice(0, dotIndex) : fullName;
    const ext = dotIndex > 0 ? fullName.slice(dotIndex) : '';
    form.value = { id: item.id, name: baseName, ext, type: 'renameFile' };
  }
  dialogTitle.value = '重命名';
  open.value = true;
};

const handleDelete = () => {
  contextMenu.visible = false;
  const item = contextMenu.item;
  const type = contextMenu.type;
  ElMessageBox.confirm(`确定要删除 ${type === 'folder' ? item.folderName : item.originalName} 吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    if (type === 'folder') {
      delFolder(item.id).then(() => { ElMessage.success("删除成功"); getList(); });
    } else {
      delFile(item.id).then(() => { ElMessage.success("删除成功"); getList(); });
    }
  });
};

const submitForm = () => {
  if (form.value.type === 'folder') {
    const data = { folderName: form.value.name, parentId: currentFolderId.value };
    addFolder(data).then(() => { ElMessage.success("操作成功"); open.value = false; getList(); });
  } else if (form.value.type === 'renameFile') {
    const finalName = form.value.name + form.value.ext;
    renameFile({ id: form.value.id, originalName: finalName })
      .then(() => { ElMessage.success("重命名成功"); open.value = false; getList(); });
  } else if (form.value.type === 'renameFolder') {
    // 文件夹重命名：复用 updateFolder
    import('@/api/system/library').then(({ updateFolder }) => {
      updateFolder({ id: form.value.id, folderName: form.value.name })
        .then(() => { ElMessage.success("重命名成功"); open.value = false; getList(); });
    });
  }
};

const cancel = () => { open.value = false; };

onMounted(() => {
  getList();
  document.addEventListener('click', () => { contextMenu.visible = false; });
});

// 移动相关状态
const moveOpen = ref(false);
const treeLoading = ref(false);
const folderTree = ref([]);
const selectedTargetFolder = ref(null);
const defaultProps = { children: 'children', label: 'folderName' };

const handleMove = () => {
  contextMenu.visible = false;
  moveOpen.value = true;
  treeLoading.value = true;
  selectedTargetFolder.value = null;
  getFolderTree().then(res => {
    const list = res.data || res;
    const allFolders = [{ id: 0, folderName: '全部文件', parentId: -1 }, ...list];
    folderTree.value = handleTree(allFolders, "id", "parentId");
    treeLoading.value = false;
  }).catch(() => {
    treeLoading.value = false;
  });
};

const handleTreeNodeClick = (data) => {
  selectedTargetFolder.value = data;
};

const submitMove = () => {
  const target = selectedTargetFolder.value;
  if (!target) return;

  const item = contextMenu.item;
  const type = contextMenu.type;

  if (type === 'folder') {
    if (item.id === target.id) {
      ElMessage.warning("不能移动到自身");
      return;
    }
    import('@/api/system/library').then(({ updateFolder }) => {
      updateFolder({ id: item.id, parentId: target.id }).then(() => {
        ElMessage.success("移动成功");
        moveOpen.value = false;
        getList();
      });
    });
  } else {
    moveFile({ id: item.id, folderId: target.id }).then(() => {
      ElMessage.success("移动成功");
      moveOpen.value = false;
      getList();
    });
  }
};
</script>

<style scoped lang="scss">
.baidu-disk-style {
  height: calc(100vh - 84px);
  padding: 0 !important;
  margin: 0;
  background: #f7f7f7;
  display: flex;

  .main-container {
    height: 100%;
    width: 100%;
    margin-left: 0 !important;
    padding: 0;
    justify-content: flex-start;

    .aside-menu {
      background: #fafafc;
      border-right: 1px solid #ebedf0;

      .aside-header {
        padding: 24px 20px 10px;

        .title {
          font-size: 16px;
          font-weight: 600;
          color: #333;
        }
      }

      .category-menu {
        border-right: none;
        background: transparent;

        :deep(.el-menu-item) {
          height: 40px;
          line-height: 40px;
          margin: 4px 12px;
          border-radius: 8px;

          &:hover,
          &.is-active {
            background: #e6f7ff;
            color: #06a7ff;
          }

          .el-icon {
            font-size: 18px;
            margin-right: 10px;
          }
        }
      }
    }

    .content-main {
      padding: 0;
      background: #fff;
      display: flex;
      flex-direction: column;

      .main-nav-bar {
        padding: 16px 24px;
        border-bottom: 1px solid #f2f2f2;

        .top-row {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 12px;

          .action-buttons {
            display: flex;
            gap: 12px;
          }

          .view-ops {
            display: flex;
            align-items: center;
            gap: 16px;

            .search-input {
              width: 240px;
            }
          }
        }

        .breadcrumb-row {
          :deep(.el-breadcrumb) {
            font-size: 13px;

            .el-breadcrumb__inner {
              cursor: pointer !important;
              color: #666;

              &:hover {
                color: #06a7ff;
              }
            }
          }
        }
      }

      .file-display-area {
        flex: 1;
        display: flex;
        flex-direction: column;
        background: #fff;
        overflow: hidden;

        .display-content {
          flex: 1;
          overflow-y: auto;
          padding: 12px 24px;
          width: 100%;
          display: flex;
          flex-direction: column;

          &.is-empty {
            justify-content: center;
            align-items: center;
            padding: 0;
          }

          :deep(.el-empty) {
            margin: 0;
          }
        }

        .file-grid {
          width: 100%;

          .grid-item {
            margin-bottom: 12px;

            .item-card {
              padding: 12px;
              border-radius: 12px;
              text-align: left;
              cursor: pointer;
              transition: all 0.2s;
              border: 1px solid transparent;

              &:hover {
                background: #f0faff;
                border-color: #ccefff;
              }

              .icon-box {
                width: 64px;
                height: 64px;
                margin: 0 0 10px 0;
                display: flex;
                align-items: center;
                justify-content: flex-start;
                font-size: 48px;

                &.folder {
                  color: #ffca28;
                }

                .doc-icon {
                  color: #4facfe;
                }

                .img-icon {
                  color: #26c6a0;
                }

                .zip-icon {
                  color: #ffa726;
                }

                .video-icon {
                  color: #ef5350;
                }

                .file-icon {
                  color: #90a4ae;
                }

                .img-thumb {
                  width: 100%;
                  height: 100%;
                  border-radius: 4px;
                  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
                }
              }

              .name-text {
                font-size: 12px;
                color: #424e67;
                overflow: hidden;
                text-overflow: ellipsis;
                white-space: nowrap;
                padding: 0 4px;
              }
            }
          }
        }

        .file-table {
          width: 100%;

          .table-name-cell {
            display: flex;
            align-items: center;
            gap: 10px;

            .el-icon {
              font-size: 24px;
            }

            .folder-icon {
              color: #ffca28;
            }

            .file-icon {
              color: #90a4ae;
            }

            .file-name {
              color: #424e67;
              font-size: 14px;
            }
          }

          :deep(.el-table__row) {
            cursor: pointer;
          }
        }

        .pagination-bar {
          padding: 12px 24px;
          display: flex;
          justify-content: flex-end;
          border-top: 1px solid #f2f2f2;
          background: #fff;
        }
      }
    }
  }
}

/* 百度风格按钮 */
.baidu-btn {
  border-radius: 20px;
  padding: 8px 24px;
  font-weight: 500;
  border: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;

  .el-icon {
    margin-right: 8px;
    font-size: 16px;
  }

  &.primary {
    background: #06a7ff;
    color: #fff;

    &:hover {
      background: #38b9ff;
    }
  }

  &.outline {
    background: #fff;
    color: #06a7ff;
    border: 1px solid #06a7ff;

    &:hover {
      background: #f0faff;
    }
  }
}

.baidu-dialog {
  :deep(.el-dialog__header) {
    padding: 20px 24px;
    border-bottom: 1px solid #f2f2f2;

    .el-dialog__title {
      font-size: 16px;
      font-weight: 600;
    }
  }

  :deep(.el-dialog__footer) {
    padding: 16px 24px;
    border-top: 1px solid #f2f2f2;
  }
}

.context-menu {
  position: fixed;
  z-index: 9999;
  background: #fff;
  border: 1px solid #ebedf0;
  border-radius: 8px;
  padding: 4px 0;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  min-width: 120px;

  .context-menu-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    font-size: 13px;
    color: #424e67;
    cursor: pointer;
    transition: background 0.15s;

    &:hover {
      background: #f0faff;
      color: #06a7ff;
    }

    &.danger {
      color: #f56c6c;

      &:hover {
        background: #fff2f2;
        color: #f56c6c;
      }
    }
  }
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
