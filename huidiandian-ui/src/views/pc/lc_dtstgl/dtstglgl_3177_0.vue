<template>
  <title>大题试题管理 - 在线学习考试系统</title>
  <meta name="keywords" content="大题试题管理,在线考试,试题关联,组卷策略">
  <meta name="description" content="大题试题管理页面用于聚合展示大题与试题关联数据，支持查询、添加、修改、查看、导入、导出等维护功能，提供左侧大题导航树筛选，便于组卷策略调整。">

  <div class="app-container">
    <el-row :gutter="16">
      <!-- 左侧：所属大题导航树 -->
      <el-col :span="5">
        <div class="tree-panel">
          <div class="panel-header">
            <i class="fa-solid fa-folder-tree"></i>
            <span>所属大题</span>
          </div>
          <!-- LC_DYNAMIC_START: tree_lc_dtgl -->
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="id"
            default-expand-all
            highlight-current
            :expand-on-click-node="false"
            data-lc-type="tree"
            data-lc-table="lc_dtgl"
            data-lc-desc="所属大题导航树"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ data }">
              <div class="tree-node-card" :class="{ 'is-active': data.id === currentNodeId }">
                <i :class="data.id === 'all' ? 'fa-solid fa-layer-group' : 'fa-solid fa-file-lines'"></i>
                <span class="node-label">{{ data.title }}</span>
              </div>
            </template>
          </el-tree>
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-col>

      <!-- 右侧：查询区 + 操作区 + 列表区 -->
      <el-col :span="19">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_lc_dtstgl -->
        <el-form
          :inline="true"
          :model="queryParams"
          class="search-form"
          data-lc-type="query"
          data-lc-desc="大题试题管理查询过滤"
        >
          <el-form-item prop="title">
            <el-input
              v-model="queryParams.title"
              placeholder="请输入试题名称"
              clearable
              prefix-icon="el-icon-search"
              @keyup.enter="handleQuery"
              @clear="handleQuery"
            />
          </el-form-item>
          <el-form-item prop="dt_id">
            <el-select
              v-model="queryParams.dt_id"
              placeholder="请选择所属大题"
              clearable
              style="width: 180px"
              @change="handleQuery"
            >
              <el-option label="全部" :value="null" />
              <el-option
                v-for="item in dtglList"
                :key="item.id"
                :label="item.title"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item prop="stlx">
            <el-select
              v-model="queryParams.stlx"
              placeholder="请选择试题类型"
              clearable
              style="width: 160px"
              @change="handleQuery"
            >
              <el-option label="全部" :value="null" />
              <el-option label="单选题" value="单选题" />
              <el-option label="多选题" value="多选题" />
              <el-option label="判断题" value="判断题" />
              <el-option label="填空题" value="填空题" />
              <el-option label="简答题" value="简答题" />
            </el-select>
          </el-form-item>
          <el-form-item prop="create_time">
            <el-date-picker
              v-model="queryParams.create_time"
              type="daterange"
              range-separator="至"
              start-placeholder="创建时间起"
              end-placeholder="创建时间止"
              value-format="YYYY-MM-DD"
              style="width: 240px"
              @change="handleQuery"
            />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <!-- LC_DYNAMIC_START: query_lc_dtstgl_actions -->
        <div class="action-bar" data-lc-type="query" data-lc-desc="大题试题管理操作按钮">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
          <el-button type="warning" plain icon="el-icon-more" @click="drawerVisible = true">高级查询</el-button>
          <el-button type="success" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="primary" plain icon="el-icon-edit" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" plain icon="el-icon-view" :disabled="selectedRows.length !== 1" @click="handleView">查看</el-button>
          <el-button type="warning" plain icon="el-icon-upload2" @click="importVisible = true">导入</el-button>
          <el-button type="danger" plain icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 列表区块 -->
        <div class="table-panel">
          <div class="panel-header">
            <i class="fa-solid fa-list"></i>
            <span>大题试题列表</span>
            <span class="header-extra">
              <i class="fa-solid fa-database"></i>
              <span>共 {{ total }} 条</span>
            </span>
          </div>
          <!-- LC_DYNAMIC_START: table_lc_dtstgl -->
          <el-table
            ref="tableRef"
            :data="dataList"
            stripe
            border
            style="width: 100%"
            data-lc-type="table"
            data-lc-table="lc_dtstgl"
            data-lc-desc="大题试题管理列表"
            @selection-change="handleSelectionChange"
            @row-click="handleRowClick"
          >
            <el-table-column type="selection" width="45" align="center" />
            <el-table-column label="序号" width="55" align="center" type="index" />
            <el-table-column label="试题名称" min-width="220">
              <template #default="{ row }">
                <el-link type="primary" :underline="false" @click.stop="handleViewByRow(row)">
                  {{ row.stgl_title || row.title }}
                </el-link>
              </template>
            </el-table-column>
            <el-table-column label="所属大题" width="140">
              <template #default="{ row }">
                <el-link type="success" :underline="false" @click.stop="handleViewDtgl(row)">
                  {{ row.dtgl_title || row.dt_id }}
                </el-link>
              </template>
            </el-table-column>
            <el-table-column label="试题类型" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="getStlxTagType(row.stgl_stlx)" size="small">{{ row.stgl_stlx }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="难度等级" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="getNddjTagType(row.stgl_nddj)" size="small">{{ row.stgl_nddj }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="xh" label="序号" width="70" align="center" />
            <el-table-column prop="create_time" label="创建时间" width="160" align="center" />
          </el-table>
          <!-- LC_DYNAMIC_END -->

          <!-- 分页 -->
          <el-pagination
            v-model:current-page="pageNum"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            style="margin-top: 12px; justify-content: flex-end"
            @size-change="handleQuery"
            @current-change="handleQuery"
          />
        </div>
      </el-col>
    </el-row>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      direction="rtl"
      size="420px"
      :before-close="handleDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_lc_dtstgl_advanced -->
      <el-form :model="advancedParams" label-width="90px" data-lc-type="query" data-lc-desc="大题试题管理高级查询">
        <el-form-item label="试题名称" prop="title">
          <el-input v-model="advancedParams.title" placeholder="请输入试题名称" clearable />
        </el-form-item>
        <el-form-item label="所属大题" prop="dt_id">
          <el-select v-model="advancedParams.dt_id" placeholder="请选择所属大题" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option v-for="item in dtglList" :key="item.id" :label="item.title" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="试题类型" prop="stlx">
          <el-select v-model="advancedParams.stlx" placeholder="请选择试题类型" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option label="单选题" value="单选题" />
            <el-option label="多选题" value="多选题" />
            <el-option label="判断题" value="判断题" />
            <el-option label="填空题" value="填空题" />
            <el-option label="简答题" value="简答题" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度等级" prop="nddj">
          <el-select v-model="advancedParams.nddj" placeholder="请选择难度等级" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option label="简单" value="简单" />
            <el-option label="中等" value="中等" />
            <el-option label="困难" value="困难" />
          </el-select>
        </el-form-item>
        <el-form-item label="试题分类" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择试题分类" clearable style="width: 100%">
            <el-option label="全部" :value="null" />
            <el-option label="前端" value="前端" />
            <el-option label="后端" value="后端" />
            <el-option label="数据库" value="数据库" />
            <el-option label="架构" value="架构" />
            <el-option label="算法" value="算法" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间" prop="create_time">
          <el-date-picker
            v-model="advancedParams.create_time"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="序号" prop="xh">
          <el-input-number v-model="advancedParams.xh" :min="1" placeholder="请输入序号" style="width: 100%" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleAdvancedReset">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      :close-on-click-modal="false"
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_dtstgl -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="110px"
        data-lc-type="form"
        data-lc-table="lc_dtstgl"
        data-lc-desc="大题试题管理保存表单"
        :disabled="dialogMode === 'view'"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_dt_id -->
            <el-form-item
              label="所属大题"
              prop="dt_id"
              data-lc-type="relate"
              data-lc-table="lc_dtgl"
              data-lc-desc="所属大题选择"
            >
              <el-select
                v-model="form.dt_id"
                placeholder="请选择所属大题"
                filterable
                style="width: 100%"
                @change="handleDtChange"
              >
                <el-option v-for="item in dtglList" :key="item.id" :label="item.title" :value="item.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="12">
            <!-- LC_DYNAMIC_START: relate_title -->
            <el-form-item
              label="试题"
              prop="title"
              data-lc-type="relate"
              data-lc-table="lc_stgl"
              data-lc-desc="试题选择"
            >
              <el-select
                v-model="form.title"
                placeholder="请选择试题"
                filterable
                style="width: 100%"
                @change="handleStChange"
              >
                <el-option
                  v-for="item in stglList"
                  :key="item.id"
                  :label="`${item.title}（${item.stlx}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="序号" prop="xh">
              <el-input-number v-model="form.xh" :min="1" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 展示关联信息 -->
        <el-divider content-position="left">关联信息预览</el-divider>
        <el-row :gutter="20">
          <el-col :span="6">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="试题名称">{{ currentStgl?.title || '—' }}</el-descriptions-item>
              <el-descriptions-item label="试题类型">{{ currentStgl?.stlx || '—' }}</el-descriptions-item>
              <el-descriptions-item label="难度等级">{{ currentStgl?.nddj || '—' }}</el-descriptions-item>
              <el-descriptions-item label="建议分数">{{ currentStgl?.sjfs || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-col>
          <el-col :span="6">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="大题名称">{{ currentDtgl?.title || '—' }}</el-descriptions-item>
              <el-descriptions-item label="大题编号">{{ currentDtgl?.dtbh || '—' }}</el-descriptions-item>
              <el-descriptions-item label="题型">{{ currentDtgl?.category_id || '—' }}</el-descriptions-item>
              <el-descriptions-item label="题数">{{ currentDtgl?.tmsl || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->

      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button v-if="dialogMode !== 'view'" type="primary" :loading="submitLoading" @click="submitForm">
          保 存
        </el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入大题试题数据"
      width="500px"
      destroy-on-close
      :close-on-click-modal="false"
      @close="handleImportDialogClose"
    >
      <div class="import-content">
        <div class="import-tip">
          <i class="fa-solid fa-circle-info"></i>
          <span>请先下载导入模板，按模板格式填写后上传文件导入。</span>
        </div>
        <div class="import-actions">
          <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">
            下载模板
          </el-button>
        </div>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          style="margin-top: 16px"
        >
          <el-button type="success" icon="el-icon-upload2">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx / .xls 格式，单个文件不超过 10MB</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取 消</el-button>
        <el-button type="primary" :loading="importLoading" :disabled="!uploadFile" @click="handleImportSubmit">
          确认导入
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const route = useRoute();
const router = useRouter();

// ============ 常量与模拟数据 ============
const tableName = ref('lc_dtstgl');

// 大题管理表 mock 数据（lc_dtgl）
const dtglList = ref([
  { id: 1, title: '前端基础', dtbh: 'DT-001', category_id: '单选题', ctfs: '手动出题', mrfz: 5, tmsl: 10, dtpx: 1 },
  { id: 2, title: '后端开发', dtbh: 'DT-002', category_id: '多选题', ctfs: '自动抽题', mrfz: 8, tmsl: 8, dtpx: 2 },
  { id: 3, title: '数据库设计', dtbh: 'DT-003', category_id: '判断题', ctfs: '手动出题', mrfz: 3, tmsl: 12, dtpx: 3 },
  { id: 4, title: '系统架构', dtbh: 'DT-004', category_id: '简答题', ctfs: '手动出题', mrfz: 15, tmsl: 5, dtpx: 4 },
  { id: 5, title: '算法与数据结构', dtbh: 'DT-005', category_id: '填空题', ctfs: '自动抽题', mrfz: 4, tmsl: 10, dtpx: 5 }
]);

// 试题管理表 mock 数据（lc_stgl）
const stglList = ref([
  { id: 101, title: 'Vue 3 生命周期钩子函数有哪些？', stbh: 'ST-001', stlx: '单选题', nddj: '中等', sjfs: 5, sfqy: true, category_id: '前端' },
  { id: 102, title: 'Composition API 与 Options API 的区别', stbh: 'ST-002', stlx: '单选题', nddj: '简单', sjfs: 5, sfqy: true, category_id: '前端' },
  { id: 103, title: 'Vue Router 路由守卫的分类', stbh: 'ST-003', stlx: '多选题', nddj: '中等', sjfs: 8, sfqy: true, category_id: '前端' },
  { id: 104, title: 'Vuex 状态管理的工作流程', stbh: 'ST-004', stlx: '多选题', nddj: '困难', sjfs: 8, sfqy: true, category_id: '前端' },
  { id: 105, title: 'Spring Boot 自动装配原理', stbh: 'ST-005', stlx: '简答题', nddj: '困难', sjfs: 15, sfqy: true, category_id: '后端' },
  { id: 106, title: 'MyBatis 一级缓存和二级缓存的区别', stbh: 'ST-006', stlx: '简答题', nddj: '中等', sjfs: 15, sfqy: true, category_id: '后端' },
  { id: 107, title: 'MySQL 索引类型有哪些？', stbh: 'ST-007', stlx: '多选题', nddj: '中等', sjfs: 8, sfqy: true, category_id: '数据库' },
  { id: 108, title: '事务的 ACID 特性是指什么？', stbh: 'ST-008', stlx: '单选题', nddj: '简单', sjfs: 5, sfqy: true, category_id: '数据库' },
  { id: 109, title: '数据库范式（1NF/2NF/3NF）的定义', stbh: 'ST-009', stlx: '判断题', nddj: '中等', sjfs: 3, sfqy: true, category_id: '数据库' },
  { id: 110, title: 'Redis 持久化机制 RDB 和 AOF 的区别', stbh: 'ST-010', stlx: '简答题', nddj: '困难', sjfs: 15, sfqy: true, category_id: '后端' },
  { id: 111, title: '微服务架构中服务注册与发现的实现方式', stbh: 'ST-011', stlx: '简答题', nddj: '困难', sjfs: 15, sfqy: true, category_id: '架构' },
  { id: 112, title: '负载均衡的常见算法有哪些？', stbh: 'ST-012', stlx: '多选题', nddj: '中等', sjfs: 8, sfqy: true, category_id: '架构' },
  { id: 113, title: 'CAP 定理的核心思想', stbh: 'ST-013', stlx: '判断题', nddj: '简单', sjfs: 3, sfqy: true, category_id: '架构' },
  { id: 114, title: '二分查找算法的时间复杂度', stbh: 'ST-014', stlx: '填空题', nddj: '简单', sjfs: 4, sfqy: true, category_id: '算法' },
  { id: 115, title: '快速排序算法的分区过程描述', stbh: 'ST-015', stlx: '填空题', nddj: '中等', sjfs: 4, sfqy: true, category_id: '算法' },
  { id: 116, title: '动态规划与贪心算法的适用场景对比', stbh: 'ST-016', stlx: '简答题', nddj: '困难', sjfs: 15, sfqy: true, category_id: '算法' },
  { id: 117, title: 'Vue 3 中 ref 和 reactive 的区别', stbh: 'ST-017', stlx: '单选题', nddj: '简单', sjfs: 5, sfqy: true, category_id: '前端' },
  { id: 118, title: 'JavaScript 原型链和原型继承', stbh: 'ST-018', stlx: '多选题', nddj: '中等', sjfs: 8, sfqy: true, category_id: '前端' }
]);

// 大题试题管理表 mock 数据（lc_dtstgl）
const mockData = [
  { id: 1, title: 101, dt_id: 1, xh: 1, create_time: '2026-01-15 09:00:00', stgl_title: 'Vue 3 生命周期钩子函数有哪些？', stgl_stlx: '单选题', stgl_nddj: '中等', dtgl_title: '前端基础' },
  { id: 2, title: 102, dt_id: 1, xh: 2, create_time: '2026-01-15 09:10:00', stgl_title: 'Composition API 与 Options API 的区别', stgl_stlx: '单选题', stgl_nddj: '简单', dtgl_title: '前端基础' },
  { id: 3, title: 103, dt_id: 1, xh: 3, create_time: '2026-01-15 09:20:00', stgl_title: 'Vue Router 路由守卫的分类', stgl_stlx: '多选题', stgl_nddj: '中等', dtgl_title: '前端基础' },
  { id: 4, title: 117, dt_id: 1, xh: 4, create_time: '2026-01-15 09:30:00', stgl_title: 'Vue 3 中 ref 和 reactive 的区别', stgl_stlx: '单选题', stgl_nddj: '简单', dtgl_title: '前端基础' },
  { id: 5, title: 118, dt_id: 1, xh: 5, create_time: '2026-01-15 09:40:00', stgl_title: 'JavaScript 原型链和原型继承', stgl_stlx: '多选题', stgl_nddj: '中等', dtgl_title: '前端基础' },
  { id: 6, title: 104, dt_id: 1, xh: 6, create_time: '2026-01-15 10:00:00', stgl_title: 'Vuex 状态管理的工作流程', stgl_stlx: '多选题', stgl_nddj: '困难', dtgl_title: '前端基础' },
  { id: 7, title: 105, dt_id: 2, xh: 1, create_time: '2026-01-16 08:00:00', stgl_title: 'Spring Boot 自动装配原理', stgl_stlx: '简答题', stgl_nddj: '困难', dtgl_title: '后端开发' },
  { id: 8, title: 106, dt_id: 2, xh: 2, create_time: '2026-01-16 08:15:00', stgl_title: 'MyBatis 一级缓存和二级缓存的区别', stgl_stlx: '简答题', stgl_nddj: '中等', dtgl_title: '后端开发' },
  { id: 9, title: 110, dt_id: 2, xh: 3, create_time: '2026-01-16 08:30:00', stgl_title: 'Redis 持久化机制 RDB 和 AOF 的区别', stgl_stlx: '简答题', stgl_nddj: '困难', dtgl_title: '后端开发' },
  { id: 10, title: 107, dt_id: 3, xh: 1, create_time: '2026-01-17 09:00:00', stgl_title: 'MySQL 索引类型有哪些？', stgl_stlx: '多选题', stgl_nddj: '中等', dtgl_title: '数据库设计' },
  { id: 11, title: 108, dt_id: 3, xh: 2, create_time: '2026-01-17 09:10:00', stgl_title: '事务的 ACID 特性是指什么？', stgl_stlx: '单选题', stgl_nddj: '简单', dtgl_title: '数据库设计' },
  { id: 12, title: 109, dt_id: 3, xh: 3, create_time: '2026-01-17 09:20:00', stgl_title: '数据库范式（1NF/2NF/3NF）的定义', stgl_stlx: '判断题', stgl_nddj: '中等', dtgl_title: '数据库设计' },
  { id: 13, title: 111, dt_id: 4, xh: 1, create_time: '2026-01-18 10:00:00', stgl_title: '微服务架构中服务注册与发现的实现方式', stgl_stlx: '简答题', stgl_nddj: '困难', dtgl_title: '系统架构' },
  { id: 14, title: 112, dt_id: 4, xh: 2, create_time: '2026-01-18 10:15:00', stgl_title: '负载均衡的常见算法有哪些？', stgl_stlx: '多选题', stgl_nddj: '中等', dtgl_title: '系统架构' },
  { id: 15, title: 113, dt_id: 4, xh: 3, create_time: '2026-01-18 10:30:00', stgl_title: 'CAP 定理的核心思想', stgl_stlx: '判断题', stgl_nddj: '简单', dtgl_title: '系统架构' },
  { id: 16, title: 114, dt_id: 5, xh: 1, create_time: '2026-01-19 11:00:00', stgl_title: '二分查找算法的时间复杂度', stgl_stlx: '填空题', stgl_nddj: '简单', dtgl_title: '算法与数据结构' },
  { id: 17, title: 115, dt_id: 5, xh: 2, create_time: '2026-01-19 11:10:00', stgl_title: '快速排序算法的分区过程描述', stgl_stlx: '填空题', stgl_nddj: '中等', dtgl_title: '算法与数据结构' },
  { id: 18, title: 116, dt_id: 5, xh: 3, create_time: '2026-01-19 11:20:00', stgl_title: '动态规划与贪心算法的适用场景对比', stgl_stlx: '简答题', stgl_nddj: '困难', dtgl_title: '算法与数据结构' }
];

// ============ 树形数据 ============
const treeProps = { label: 'title', children: 'children', value: 'id' };
const treeData = computed(() => {
  const children = dtglList.value.map(item => ({
    id: item.id,
    title: item.title,
    dtbh: item.dtbh
  }));
  return [
    { id: 'all', title: '全部大题', children }
  ];
});
const currentNodeId = ref('all');

// ============ 查询参数 ============
const queryParams = reactive({
  title: '',
  dt_id: null,
  stlx: null,
  create_time: null
});

const advancedParams = reactive({
  title: '',
  dt_id: null,
  stlx: null,
  nddj: null,
  category_id: null,
  create_time: null,
  xh: null
});

// ============ 列表数据 ============
const dataList = ref([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const selectedRows = ref([]);
const tableRef = ref(null);

// ============ 表单数据 ============
const dialogVisible = ref(false);
const dialogTitle = ref('');
const dialogMode = ref('add'); // add | edit | view
const formRef = ref(null);
const submitLoading = ref(false);
const form = reactive({
  id: null,
  title: null,
  dt_id: null,
  xh: 1
});

const rules = {
  dt_id: [{ required: true, message: '请选择所属大题', trigger: 'change' }],
  title: [{ required: true, message: '请选择试题', trigger: 'change' }],
  xh: [{ required: true, message: '请输入序号', trigger: 'blur' }]
};

const currentStgl = computed(() => stglList.value.find(item => item.id === form.title) || null);
const currentDtgl = computed(() => dtglList.value.find(item => item.id === form.dt_id) || null);

// ============ 导入 ============
const importVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const uploadFile = ref(null);

// ============ 高级查询抽屉 ============
const drawerVisible = ref(false);

// ============ 方法 ============
const getList = () => {
  let filtered = [...mockData];

  // 基础查询过滤
  if (queryParams.title) {
    const keyword = queryParams.title.toLowerCase();
    filtered = filtered.filter(row =>
      (row.stgl_title || '').toLowerCase().includes(keyword) ||
      String(row.title).includes(keyword)
    );
  }
  if (queryParams.dt_id) {
    filtered = filtered.filter(row => row.dt_id === queryParams.dt_id);
  }
  if (queryParams.stlx) {
    filtered = filtered.filter(row => row.stgl_stlx === queryParams.stlx);
  }
  if (queryParams.create_time && queryParams.create_time.length === 2) {
    const [start, end] = queryParams.create_time;
    filtered = filtered.filter(row => {
      const date = (row.create_time || '').slice(0, 10);
      return date >= start && date <= end;
    });
  }

  total.value = filtered.length;
  const start = (pageNum.value - 1) * pageSize.value;
  dataList.value = filtered.slice(start, start + pageSize.value);
};

const handleQuery = () => {
  pageNum.value = 1;
  getList();
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.dt_id = null;
  queryParams.stlx = null;
  queryParams.create_time = null;
  currentNodeId.value = 'all';
  nextTick(() => {
    if (tableRef.value) tableRef.value.clearSelection();
  });
  handleQuery();
};

const handleAdvancedQuery = () => {
  // 将高级查询参数合并到基础查询
  queryParams.title = advancedParams.title;
  queryParams.dt_id = advancedParams.dt_id;
  queryParams.stlx = advancedParams.stlx;
  // 高级查询扩展参数附加到查询
  Object.assign(queryParams, {
    nddj: advancedParams.nddj,
    category_id: advancedParams.category_id,
    xh: advancedParams.xh
  });
  drawerVisible.value = false;
  handleQuery();
};

const handleAdvancedReset = () => {
  advancedParams.title = '';
  advancedParams.dt_id = null;
  advancedParams.stlx = null;
  advancedParams.nddj = null;
  advancedParams.category_id = null;
  advancedParams.create_time = null;
  advancedParams.xh = null;
};

const handleDrawerClose = () => {
  drawerVisible.value = false;
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  if (data.id === 'all') {
    queryParams.dt_id = null;
  } else {
    queryParams.dt_id = data.id;
  }
  handleQuery();
};

// 表格选择
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleRowClick = (row) => {
  // 点击行时切换选中状态
  if (tableRef.value) {
    const isSelected = selectedRows.value.some(item => item.id === row.id);
    if (isSelected) {
      tableRef.value.toggleRowSelection(row, false);
    } else {
      tableRef.value.toggleRowSelection(row, true);
    }
  }
};

// 添加
const handleAdd = () => {
  dialogMode.value = 'add';
  dialogTitle.value = '新增大题试题关联';
  form.id = null;
  form.title = null;
  form.dt_id = null;
  form.xh = 1;
  dialogVisible.value = true;
  nextTick(() => {
    if (formRef.value) formRef.value.clearValidate();
  });
};

// 修改
const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改');
    return;
  }
  const row = selectedRows.value[0];
  dialogMode.value = 'edit';
  dialogTitle.value = '修改大题试题关联';
  form.id = row.id;
  form.title = row.title;
  form.dt_id = row.dt_id;
  form.xh = row.xh;
  dialogVisible.value = true;
  nextTick(() => {
    if (formRef.value) formRef.value.clearValidate();
  });
};

// 查看
const handleView = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看');
    return;
  }
  const row = selectedRows.value[0];
  openViewDialog(row);
};

const handleViewByRow = (row) => {
  openViewDialog(row);
};

const openViewDialog = (row) => {
  dialogMode.value = 'view';
  dialogTitle.value = '查看大题试题详情';
  form.id = row.id;
  form.title = row.title;
  form.dt_id = row.dt_id;
  form.xh = row.xh;
  dialogVisible.value = true;
};

// 查看大题详情
const handleViewDtgl = (row) => {
  const dtgl = dtglList.value.find(item => item.id === row.dt_id);
  if (dtgl) {
    ElMessageBox.alert(
      `<div style="line-height:1.8;">
        <p><strong>大题名称：</strong>${dtgl.title}</p>
        <p><strong>大题编号：</strong>${dtgl.dtbh}</p>
        <p><strong>题型：</strong>${dtgl.category_id}</p>
        <p><strong>出题方式：</strong>${dtgl.ctfs}</p>
        <p><strong>每题分值：</strong>${dtgl.mrfz}</p>
        <p><strong>题数：</strong>${dtgl.tmsl}</p>
      </div>`,
      '大题详情',
      { dangerouslyUseHTMLString: true }
    );
  }
};

// 大题选择变化
const handleDtChange = (val) => {
  if (val && form.title) {
    // 检查是否已存在相同关联
    const existing = mockData.find(item => item.dt_id === val && item.title === form.title && item.id !== form.id);
    if (existing) {
      ElMessage.warning('该大题下已存在此试题，请勿重复添加');
      form.dt_id = null;
    }
  }
};

// 试题选择变化
const handleStChange = (val) => {
  if (val && form.dt_id) {
    const existing = mockData.find(item => item.dt_id === form.dt_id && item.title === val && item.id !== form.id);
    if (existing) {
      ElMessage.warning('该大题下已存在此试题，请勿重复添加');
      form.title = null;
    }
  }
};

// 保存表单
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch {
    return;
  }

  // 再次校验重复
  const existing = mockData.find(item =>
    item.dt_id === form.dt_id &&
    item.title === form.title &&
    item.id !== form.id
  );
  if (existing) {
    ElMessage.warning('该大题下已存在此试题，请勿重复添加');
    return;
  }

  submitLoading.value = true;
  setTimeout(() => {
    if (dialogMode.value === 'edit') {
      const idx = mockData.findIndex(item => item.id === form.id);
      if (idx !== -1) {
        const stgl = stglList.value.find(s => s.id === form.title);
        const dtgl = dtglList.value.find(d => d.id === form.dt_id);
        mockData[idx] = {
          ...mockData[idx],
          title: form.title,
          dt_id: form.dt_id,
          xh: form.xh,
          stgl_title: stgl?.title || '',
          stgl_stlx: stgl?.stlx || '',
          stgl_nddj: stgl?.nddj || '',
          dtgl_title: dtgl?.title || ''
        };
      }
      ElMessage.success('修改成功');
    } else {
      const stgl = stglList.value.find(s => s.id === form.title);
      const dtgl = dtglList.value.find(d => d.id === form.dt_id);
      const newId = Math.max(...mockData.map(m => m.id)) + 1;
      mockData.push({
        id: newId,
        title: form.title,
        dt_id: form.dt_id,
        xh: form.xh,
        create_time: new Date().toISOString().slice(0, 19).replace('T', ' '),
        stgl_title: stgl?.title || '',
        stgl_stlx: stgl?.stlx || '',
        stgl_nddj: stgl?.nddj || '',
        dtgl_title: dtgl?.title || ''
      });
      ElMessage.success('添加成功');
    }
    submitLoading.value = false;
    dialogVisible.value = false;
    getList();
  }, 500);
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
  if (tableRef.value) tableRef.value.clearSelection();
  selectedRows.value = [];
};

// 导入相关
const handleDownloadTemplate = () => {
  ElMessage.info('正在下载导入模板...');
  // 实际项目中调用接口下载模板
  window.open(`/lowCode/data/${tableName.value}/importTemplate`, '_blank');
};

const handleFileChange = (file) => {
  uploadFile.value = file.raw;
};

const handleFileRemove = () => {
  uploadFile.value = null;
};

const handleImportSubmit = async () => {
  if (!uploadFile.value) {
    ElMessage.warning('请先选择要上传的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    importLoading.value = false;
    importVisible.value = false;
    uploadFile.value = null;
    if (uploadRef.value) uploadRef.value.clearFiles();
    ElMessage.success('导入成功');
    getList();
  }, 800);
};

const handleImportDialogClose = () => {
  if (uploadRef.value) uploadRef.value.clearFiles();
  uploadFile.value = null;
  getList();
};

// 导出
const handleExport = () => {
  if (dataList.value.length === 0) {
    ElMessage.warning('当前无数据可导出');
    return;
  }
  ElMessage.info('正在导出当前查询结果...');
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.dt_id) params.append('dt_id', String(queryParams.dt_id));
  if (queryParams.stlx) params.append('stlx', queryParams.stlx);
  const queryString = params.toString();
  window.open(`/lowCode/data/${tableName.value}/export${queryString ? '?' + queryString : ''}`, '_blank');
};

// 标签类型
const getStlxTagType = (stlx) => {
  const map = {
    '单选题': 'primary',
    '多选题': 'success',
    '判断题': 'info',
    '填空题': 'warning',
    '简答题': 'danger'
  };
  return map[stlx] || 'info';
};

const getNddjTagType = (nddj) => {
  const map = {
    '简单': 'success',
    '中等': 'warning',
    '困难': 'danger'
  };
  return map[nddj] || 'info';
};

// ============ 生命周期 ============
onMounted(() => {
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  min-height: calc(100vh - 84px);
}

/* 左侧树面板 */
.tree-panel {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 12px;
  min-height: 600px;
}

.tree-panel .panel-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  border-radius: 6px;
  font-weight: 600;
}

.tree-panel .panel-header i {
  font-size: 16px;
}

/* 修复 el-tree 节点内容高度，防止卡片重叠 */
:deep(.el-tree-node__content) {
  height: auto;
  min-height: 40px;
  padding: 2px 0;
  box-sizing: border-box;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  margin: 2px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  transition: all 0.25s ease;
  cursor: pointer;
  font-size: 13px;
  width: 100%;
  box-sizing: border-box;
}

.tree-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-card.is-active {
  background: linear-gradient(135deg, #e8f4fd 0%, #d6e9ff 100%);
  border-color: #409eff;
  color: #409eff;
  font-weight: 600;
  box-shadow: 0 2px 10px rgba(64, 158, 255, 0.25);
}

.tree-node-card .node-label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-node-card i {
  font-size: 14px;
  flex-shrink: 0;
}

/* 查询表单 */
.search-form {
  background: #fff;
  padding: 14px 16px 0;
  border-radius: 8px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
  margin-bottom: 12px;
}

.search-form :deep(.el-form-item) {
  margin-bottom: 14px;
  margin-right: 12px;
}

/* 操作按钮栏 */
.action-bar {
  background: #fff;
  padding: 10px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

/* 表格面板 */
.table-panel {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  padding: 12px;
  scrollbar-width: thin;
}

.table-panel .panel-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e9edf5 100%);
  border-radius: 6px;
  font-weight: 600;
  color: #303133;
}

.table-panel .panel-header i {
  color: #409eff;
}

.header-extra {
  margin-left: auto;
  font-size: 12px;
  color: #909399;
  font-weight: 400;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 导入弹窗 */
.import-content {
  padding: 8px 0;
}

.import-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: #f0f9ff;
  border: 1px solid #b3d8ff;
  border-radius: 6px;
  color: #409eff;
  font-size: 13px;
  margin-bottom: 12px;
}

.import-actions {
  margin-bottom: 4px;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .el-col-5 {
    width: 220px;
  }
}
</style>


















































































































































































































































































































































































































































































































