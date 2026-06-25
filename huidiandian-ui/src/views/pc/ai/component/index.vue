<template>
  <div class="app-container component-query-container">
    <el-row :gutter="20">
      <!-- 左侧分类树 -->
      <el-col :span="5" :xs="24">
        <div class="category-card">
          <div class="category-header">
            <el-icon><Menu /></el-icon>
            <span>组件分类</span>
          </div>
          <el-menu
            :default-active="activeCategory"
            class="category-menu"
            @select="handleCategorySelect"
          >
            <el-menu-item index="all">
              <el-icon><Grid /></el-icon>
              <span>全部组件</span>
            </el-menu-item>
            <el-menu-item index="layout">
              <el-icon><FolderOpened /></el-icon>
              <span>布局组件</span>
            </el-menu-item>
            <el-menu-item index="basic">
              <el-icon><EditPen /></el-icon>
              <span>基础输入</span>
            </el-menu-item>
            <el-menu-item index="data">
              <el-icon><DataLine /></el-icon>
              <span>数据展示</span>
            </el-menu-item>
            <el-menu-item index="advanced">
              <el-icon><Connection /></el-icon>
              <span>高级/业务组件</span>
            </el-menu-item>
          </el-menu>
        </div>
      </el-col>

      <!-- 右侧卡片展示区域 -->
      <el-col :span="19" :xs="24">
        <div class="main-card">
          <!-- 搜索与操作栏 -->
          <div class="search-bar">
            <el-form :model="queryParams" ref="queryRef" :inline="true">
              <el-form-item label="组件搜索" prop="searchQuery">
                <el-input
                  v-model="queryParams.searchQuery"
                  placeholder="组件名、标签名或简介"
                  clearable
                  prefix-icon="Search"
                  style="width: 260px"
                  @input="handleSearch"
                />
              </el-form-item>
            </el-form>
            <el-button
              type="primary"
              class="btn-gradient-publish"
              icon="UploadFilled"
              @click="showPublishDoc = true"
            >
              组件上架说明
            </el-button>
          </div>

          <!-- 卡片列表 -->
          <div v-loading="loading" class="card-list-wrapper">
            <el-empty v-if="filteredComponents.length === 0" description="未找到匹配的组件" />
            <el-row :gutter="20" v-else>
              <el-col
                v-for="item in filteredComponents"
                :key="item.id"
                :span="8"
                :md="8"
                :sm="12"
                :xs="24"
                class="card-col"
              >
                <el-card class="component-card-premium" shadow="hover" @click="handleCardClick(item)">
                  <div class="card-inner">
                    <div class="card-icon-badge" :class="item.category">
                      <el-icon><component :is="item.icon || 'Document'" /></el-icon>
                    </div>
                    <div class="card-title-group">
                      <div class="card-name">{{ item.componentName }}</div>
                      <div class="card-code">&lt;{{ item.componentCode }}&gt;</div>
                    </div>
                  </div>
                  <div class="card-description">{{ item.description || '暂无组件简要介绍' }}</div>
                  <div class="card-footer">
                    <el-tag :type="getCategoryType(item.category)" size="small">
                      {{ getCategoryLabel(item.category) }}
                    </el-tag>
                    <span class="btn-more-info">
                      查看文档
                      <el-icon><ArrowRight /></el-icon>
                    </span>
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 详细说明抽屉 (ElDrawer) -->
    <el-drawer
      v-model="drawerVisible"
      :title="detailTitle"
      size="45%"
      destroy-on-close
      class="premium-drawer"
    >
      <div class="drawer-content markdown-body" v-html="detailDocHtml"></div>
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="drawerVisible = false">关 闭</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 组件上架说明对话框 (ElDialog) -->
    <el-dialog
      title="组件开发规范与上架流程"
      v-model="showPublishDoc"
      width="800px"
      append-to-body
      class="premium-dialog"
    >
      <div class="dialog-content markdown-body" v-html="publishDocHtml"></div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="showPublishDoc = false">我已了解</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="ComponentQuery">
import { listComponent } from "@/api/lowCode/component";
import { ref, computed, onMounted } from "vue";
import { marked } from "marked";

const loading = ref(true);
const componentsList = ref([]);
const activeCategory = ref("all");
const drawerVisible = ref(false);
const showPublishDoc = ref(false);
const currentComponent = ref({});

const queryParams = ref({
  searchQuery: ""
});

// 上架说明静态 Markdown
const publishDocMarkdown = `
# 🚀 组件开发规范与上架流程

## 一、组件开发规范

1. **存放路径**：所有低代码通用组件必须存放在 \`src/components/lowCode/\` 目录下。
2. **组件命名**：采用 PascalCase（大驼峰）命名法，且统一以 \`Lc\` 作为前缀，如 \`LcForm.vue\`、\`LcList.vue\`。
3. **数据绑定**：组件必须支持 \`v-model\` 数据双向绑定，用于将组件输入/交互产生的数据传递给外层的表单容器。
4. **元数据配置**：组件需要定义 \`config\` 属性，用于接收系统传入的列定义、必填选项、字典编码等元数据。
5. **事件暴露**：在关键操作点需暴露相应事件（如 \`change\`、\`click\` 等），方便页面脚本捕获和交互逻辑编排。

## 二、上架流程说明

1. **功能开发**：在 \`src/components/lowCode/\` 下编写好 Vue 组件代码，并完成本地功能验证。
2. **渲染器注册**：在系统全局或者在 \`DynamicRenderer.vue\`（动态渲染组件）中注册该标签，以便系统解析到组件编码时能正确实例化该组件。
3. **元数据录入**：登录智能开发平台，进入 **低代码 > 组件管理** 菜单，点击 **新增**：
   - 填写 **组件名称**（中文，如：城市选择器）
   - 填写 **组件编码**（标签英文名，如：\`CitySelect\`）
   - 选择 **组件分类**（如：基础输入）
   - 填写 **简要介绍** 与 **详细参数说明文档**（支持 Markdown）
4. **发布使用**：录入成功后，实施人员在设计表单字段时，在“控件类型”中直接填写/选择该组件编码，系统即可在运行期动态渲染该组件。
`;

// 计算 Markdown 渲染后的上架流程 HTML
const publishDocHtml = computed(() => {
  return marked.parse(publishDocMarkdown);
});

// 计算选中的组件详细 Markdown HTML
const detailDocHtml = computed(() => {
  if (!currentComponent.value.docContent) {
    return "<p>暂无该组件的详细说明文档。</p>";
  }
  return marked.parse(currentComponent.value.docContent);
});

// 抽屉头部标题
const detailTitle = computed(() => {
  if (!currentComponent.value.componentName) return "组件详情";
  return `${currentComponent.value.componentName} <${currentComponent.value.componentCode}>`;
});

/** 加载数据 */
function getList() {
  loading.value = true;
  listComponent().then(response => {
    // 接口返回普通 list
    componentsList.value = response.data || response || [];
    loading.value = false;
  }).catch(error => {
    console.error("加载组件列表失败:", error);
    loading.value = false;
  });
}

/** 分类选择 */
function handleCategorySelect(index) {
  activeCategory.value = index;
}

/** 搜索框输入过滤 */
function handleSearch() {
  // 仅在前端通过 computed 进行实时检索过滤，以提供极速的输入响应体验
}

/** 组件分类过滤与文本检索 */
const filteredComponents = computed(() => {
  let list = componentsList.value;
  
  // 1. 分类过滤
  if (activeCategory.value !== "all") {
    list = list.filter(item => item.category === activeCategory.value);
  }
  
  // 2. 文本模糊检索
  const query = queryParams.value.searchQuery.trim().toLowerCase();
  if (query) {
    list = list.filter(item => 
      (item.componentName && item.componentName.toLowerCase().includes(query)) ||
      (item.componentCode && item.componentCode.toLowerCase().includes(query)) ||
      (item.description && item.description.toLowerCase().includes(query))
    );
  }
  
  return list;
});

/** 点击卡片查看详情 */
function handleCardClick(item) {
  currentComponent.value = item;
  drawerVisible.value = true;
}

/** 分类中文名称翻译 */
function getCategoryLabel(category) {
  const map = {
    layout: '布局组件',
    basic: '基础输入',
    data: '数据展示',
    advanced: '高级/业务组件'
  };
  return map[category] || category;
}

/** 获取分类Tag类型 */
function getCategoryType(category) {
  const map = {
    layout: 'primary',
    basic: 'success',
    data: 'warning',
    advanced: 'danger'
  };
  return map[category] || '';
}

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
.component-query-container {
  padding: 20px;
  background-color: #f8fafc;
  min-height: calc(100vh - 84px);
}

.category-card {
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
  border: 1px solid #eef2f6;
  padding: 15px 0;
  height: 100%;
}

.category-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 20px 15px 20px;
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
  border-bottom: 1px solid #f1f5f9;
}

.category-menu {
  border-right: none;
  
  :deep(.el-menu-item) {
    height: 50px;
    line-height: 50px;
    font-size: 14px;
    color: #475569;
    
    &:hover {
      background-color: #f1f5f9;
      color: #3b82f6;
    }
    
    &.is-active {
      color: #3b82f6;
      background-color: #eff6ff;
      font-weight: 600;
      border-right: 3px solid #3b82f6;
    }
  }
}

.main-card {
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
  border: 1px solid #eef2f6;
  padding: 20px;
  min-height: 500px;
}

.search-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  border-bottom: 1px solid #f1f5f9;
  padding-bottom: 15px;
  
  .el-form-item {
    margin-bottom: 0;
  }
}

.btn-gradient-publish {
  background: linear-gradient(135deg, #3b82f6 0%, #1d4ed8 100%) !important;
  border: none !important;
  font-weight: 600;
  box-shadow: 0 4px 10px rgba(59, 130, 246, 0.2);
  transition: all 0.3s;
  
  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 14px rgba(59, 130, 246, 0.3);
  }
}

.card-list-wrapper {
  margin-top: 10px;
}

.card-col {
  margin-bottom: 20px;
}

.component-card-premium {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: #ffffff;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  height: 200px;
  
  :deep(.el-card__body) {
    padding: 18px;
    height: 100%;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    box-sizing: border-box;
  }

  &:hover {
    transform: translateY(-5px);
    border-color: #93c5fd;
    box-shadow: 0 10px 20px rgba(59, 130, 246, 0.08) !important;
    
    .card-title-group .card-name {
      color: #2563eb;
    }
    
    .btn-more-info {
      color: #2563eb;
      
      .el-icon {
        transform: translateX(3px);
      }
    }
  }
}

.card-inner {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.card-icon-badge {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  
  &.layout {
    background-color: #eff6ff;
    color: #3b82f6;
  }
  &.basic {
    background-color: #f0fdf4;
    color: #22c55e;
  }
  &.data {
    background-color: #fffbef;
    color: #eab308;
  }
  &.advanced {
    background-color: #fef2f2;
    color: #ef4444;
  }
}

.card-title-group {
  display: flex;
  flex-direction: column;
  
  .card-name {
    font-size: 15px;
    font-weight: 600;
    color: #1e293b;
    transition: color 0.2s;
  }
  
  .card-code {
    font-size: 12px;
    color: #64748b;
    font-family: Consolas, Monaco, monospace;
    margin-top: 2px;
  }
}

.card-description {
  font-size: 13px;
  color: #64748b;
  line-height: 1.5;
  margin-bottom: 15px;
  height: 40px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-top: 1px solid #f1f5f9;
  padding-top: 12px;
}

.btn-more-info {
  font-size: 12px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 2px;
  font-weight: 500;
  transition: color 0.2s;
  
  .el-icon {
    transition: transform 0.2s;
  }
}

.drawer-footer, .dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

/* Markdown 美化样式 */
.markdown-body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  line-height: 1.6;
  color: #334155;
  padding: 10px;
  
  :deep(h1), :deep(h2), :deep(h3) {
    margin-top: 20px;
    margin-bottom: 12px;
    font-weight: 600;
    line-height: 1.3;
    color: #0f172a;
    border-bottom: 1px solid #e2e8f0;
    padding-bottom: 8px;
  }
  
  :deep(h1) { font-size: 20px; }
  :deep(h2) { font-size: 17px; }
  :deep(h3) { font-size: 15px; }
  
  :deep(p) {
    margin-top: 0;
    margin-bottom: 12px;
    font-size: 14px;
  }
  
  :deep(code) {
    padding: 2px 6px;
    margin: 0;
    font-size: 90%;
    background-color: #f1f5f9;
    border-radius: 4px;
    color: #ef4444;
    font-family: Consolas, Monaco, monospace;
  }
  
  :deep(pre) {
    padding: 14px;
    overflow: auto;
    font-size: 85%;
    line-height: 1.5;
    background-color: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 14px;
    
    code {
      background-color: transparent;
      padding: 0;
      color: #334155;
      font-size: 100%;
    }
  }
  
  :deep(table) {
    border-collapse: collapse;
    width: 100%;
    margin-bottom: 14px;
    font-size: 13px;
    
    th, td {
      padding: 8px 12px;
      border: 1px solid #e2e8f0;
      text-align: left;
    }
    
    th {
      background-color: #f8fafc;
      font-weight: 600;
      color: #1e293b;
    }
    
    tr:nth-child(2n) {
      background-color: #f8fafc;
    }
  }
  
  :deep(ul), :deep(ol) {
    margin-top: 0;
    margin-bottom: 12px;
    padding-left: 20px;
    font-size: 14px;
    
    li {
      margin-bottom: 6px;
    }
  }
}

/* 弹窗与抽屉美化与滚动限制 */
:deep(.premium-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
  margin-top: 10vh !important;
  border-radius: 12px;
  overflow: hidden;
  
  .el-dialog__body {
    flex: 1;
    overflow-y: auto;
    padding: 20px 24px;
  }
}

:deep(.premium-drawer) {
  .el-drawer__body {
    overflow-y: auto;
    padding: 20px;
  }
}
</style>
