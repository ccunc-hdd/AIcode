<template>
  <div class="workbench-container">
    <!-- 顶部导航栏 -->
    <div class="workbench-header">
      <div class="header-left">
        <el-icon class="back-icon" @click="handleBack"><ArrowLeft /></el-icon>
        <span class="workbench-title">页面模板设计工作台</span>
      </div>
      <div class="header-actions">
        <el-button type="primary" bg class="action-btn" icon="View">预览</el-button>
        <el-button type="primary" bg class="action-btn" icon="FolderChecked">备份</el-button>
        <el-button type="primary" bg class="action-btn" icon="Cellphone">手机版</el-button>
      </div>
    </div>

    <div class="workbench-body">
      <!-- 左侧基础配置 -->
      <div class="workbench-aside">
        <div class="aside-header">
          <el-icon><Setting /></el-icon>
          <span>基础信息配置</span>
        </div>
        <div class="aside-content">
          <el-form :model="form" label-position="top" class="config-form">
            <el-form-item label="模板名称">
              <el-input v-model="form.pageCode" readonly class="readonly-input" />
            </el-form-item>
            <el-form-item label="模板类型">
              <el-tree-select 
                v-model="form.pageCategory" 
                :data="categoryOptions"
                :props="{ label: 'name', children: 'children' }" 
                value-key="id" 
                placeholder="请选择类型"
                check-strictly 
                clearable 
                style="width: 100%" 
              />
            </el-form-item>
            <el-form-item label="适配终端">
              <el-select v-model="form.terminalType" disabled style="width: 100%">
                <el-option label="PC" value="pc" />
                <el-option label="Mobile" value="mobile" />
              </el-select>
            </el-form-item>
            <el-form-item label="功能类型">
                <el-tree-select 
                    v-model="form.pageFunctionType" 
                    :data="pageFuncOptions"
                    :props="{ label: 'name', children: 'children' }" 
                    value-key="id" 
                    placeholder="请选择功能" 
                    check-strictly
                    clearable 
                    style="width: 100%" 
                />
            </el-form-item>
            <el-form-item label="所属模块">
              <el-select v-model="form.modelId" placeholder="选择模块" clearable style="width: 100%">
                <el-option v-for="item in modelOptions" :key="item.id" :label="item.tableName" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="文件名">
              <el-input v-model="form.pageName" placeholder="页面显示名称" />
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右侧主内容区 -->
      <div class="workbench-main">
        <div class="main-tabs">
          <div 
            v-for="(tab, index) in steps" 
            :key="index" 
            class="tab-item" 
            :class="{ active: currentStep === index }"
            @click="currentStep = index"
          >
            {{ index + 1 }}、{{ tab }}
          </div>
          <div class="tab-extra">
            <el-icon class="full-screen"><FullScreen /></el-icon>
          </div>
        </div>

        <div class="main-actions">
          <el-button type="primary" icon="DocumentChecked" @click="handleSave">保存</el-button>
          <el-button type="primary" class="next-btn" @click="handleNext">
            下一步 <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div class="main-editor">
          <el-input
            v-model="form.pageDescription"
            type="textarea"
            :rows="20"
            placeholder="请输入需求概要内容..."
            class="content-textarea"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { 
  ArrowLeft, Setting, View, FolderChecked, Cellphone, 
  DocumentChecked, ArrowRight, FullScreen 
} from '@element-plus/icons-vue';
import { getPageSource, savePageSource } from "@/api/lowCode/dynamicPage";
import { listModelTable } from "@/api/lowCode/model";
import request from '@/utils/request';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const currentStep = ref(0);
const steps = ['需求概要', '需求分析', '代码编写', '组件开发', '前后端开发'];

const form = ref({
  id: undefined,
  pageCode: '',
  pageName: '',
  pageCategory: undefined,
  pageFunctionType: undefined,
  terminalType: 'pc',
  modelId: undefined,
  pageDescription: '',
  vueSource: ''
});

const categoryOptions = ref([]);
const pageFuncOptions = ref([]);
const modelOptions = ref([]);

onMounted(() => {
  const id = route.params.id;
  if (id) {
    loadData(id);
  }
  getCategoryList();
  getPageFuncList();
  getModelList();
});

/** 加载页面数据 */
async function loadData(id) {
  loading.value = true;
  try {
    const res = await getPageSource(id);
    if (res.data) {
      form.value = { ...res.data };
    }
  } finally {
    loading.value = false;
  }
}

/** 查询分类树列表 */
function getCategoryList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    categoryOptions.value = res.data;
  });
}

/** 查询功能类型树列表 */
function getPageFuncList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'page_func_type' }
  }).then(res => {
    pageFuncOptions.value = res.data;
  });
}

/** 查询模型列表 */
function getModelList() {
  listModelTable({ page: 1, size: 100 }).then(response => {
    modelOptions.value = response.data.records || [];
  });
}

/** 保存 */
async function handleSave() {
  try {
    await savePageSource(form.value);
    proxy.$modal.msgSuccess("保存成功");
  } catch (e) {
    console.error(e);
  }
}

/** 下一步 */
function handleNext() {
  if (currentStep.value < steps.length - 1) {
    currentStep.value++;
  }
}

/** 返回上一页 */
function handleBack() {
  router.back();
}
</script>

<style scoped lang="scss">
.workbench-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

/* 顶部导航 */
.workbench-header {
  height: 60px;
  background: linear-gradient(90deg, #1d6edc 0%, #175bb5 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  color: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  z-index: 100;

  .header-left {
    display: flex;
    align-items: center;
    
    .back-icon {
      font-size: 20px;
      cursor: pointer;
      margin-right: 15px;
      padding: 5px;
      border-radius: 50%;
      transition: background 0.3s;
      
      &:hover {
        background: rgba(255, 255, 255, 0.2);
      }
    }
    
    .workbench-title {
      font-size: 20px;
      font-weight: 600;
      letter-spacing: 1px;
    }
  }

  .header-actions {
    display: flex;
    gap: 12px;
    
    .action-btn {
      background: rgba(255, 255, 255, 0.15);
      border: 1px solid rgba(255, 255, 255, 0.3);
      color: white;
      
      &:hover {
        background: rgba(255, 255, 255, 0.25);
        border-color: white;
      }
    }
  }
}

/* 主体内容 */
.workbench-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* 左侧边栏 */
.workbench-aside {
  width: 280px;
  background: white;
  border-right: 1px solid #e6e9f0;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 8px rgba(0,0,0,0.03);

  .aside-header {
    padding: 18px 20px;
    background-color: #e8f3ff;
    color: #303133;
    font-weight: 700;
    display: flex;
    align-items: center;
    gap: 10px;
    border-bottom: 1px solid #dcdfe6;
    
    .el-icon {
      font-size: 18px;
      color: #1d6edc;
    }
  }

  .aside-content {
    flex: 1;
    overflow-y: auto;
    padding: 24px 20px;

    .config-form {
      :deep(.el-form-item__label) {
        font-weight: 600;
        color: #606266;
        padding-bottom: 8px;
      }

      .readonly-input {
        :deep(.el-input__wrapper) {
          background-color: #f9fbff;
          box-shadow: none;
          border: 1px dashed #dcdfe6;
        }
      }
    }
  }
}

/* 右侧主区域 */
.workbench-main {
  flex: 1;
  background: #fdfdfd;
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;

  /* 标签页 */
  .main-tabs {
    background: white;
    display: flex;
    align-items: center;
    border-bottom: 1px solid #e6e9f0;
    padding: 0 10px;
    height: 50px;

    .tab-item {
      padding: 0 24px;
      height: 100%;
      display: flex;
      align-items: center;
      cursor: pointer;
      color: #606266;
      font-size: 14px;
      transition: all 0.3s;
      border-bottom: 3px solid transparent;

      &:hover {
        color: #1d6edc;
        background: #f8fbff;
      }

      &.active {
        color: #1d6edc;
        font-weight: 700;
        border-bottom-color: #1d6edc;
        background: #f0f7ff;
      }
    }

    .tab-extra {
      margin-left: auto;
      padding-right: 15px;
      color: #909399;
      
      .full-screen {
        cursor: pointer;
        padding: 5px;
        border-radius: 4px;
        
        &:hover {
          background: #f0f2f5;
          color: #303133;
        }
      }
    }
  }

  /* 操作按钮 */
  .main-actions {
    padding: 20px 30px;
    display: flex;
    gap: 15px;
    background: white;
    
    .next-btn {
      background: #1d6edc;
      border-color: #1d6edc;
      
      .el-icon {
        margin-left: 5px;
      }
    }
  }

  /* 编辑器/内容区 */
  .main-editor {
    flex: 1;
    padding: 0 30px 30px;
    overflow-y: auto;

    .content-textarea {
      :deep(.el-textarea__inner) {
        border-radius: 8px;
        padding: 20px;
        font-size: 15px;
        line-height: 1.8;
        color: #333;
        border: 1px solid #e6e9f0;
        box-shadow: 0 2px 12px rgba(0,0,0,0.02);
        background-color: white;
        
        &:focus {
          border-color: #1d6edc;
          box-shadow: 0 0 0 3px rgba(29, 110, 220, 0.1);
        }
      }
    }
  }
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .workbench-aside {
    width: 240px;
  }
}
</style>
