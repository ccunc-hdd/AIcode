<template>
  <div class="news-manage-page">
    <title>新闻资讯管理 - 在线学习考试系统</title>
    <meta name="keywords" content="新闻资讯,门户网站,在线学习考试系统">
    <meta name="description" content="新闻资讯管理页面，用于新闻资讯数据的聚合展示、查询、筛选、添加、修改、查看、导入、导出、审核与发布等集中维护。">

    <el-container class="page-container">
      <!-- 左侧分类树 -->
      <el-aside width="280px" class="left-aside">
        <!-- LC_DYNAMIC_START: tree_lc_xwzx_category -->
        <div class="tree-card" data-lc-type="tree" data-lc-category-type="lc_xwzx_category_id" data-lc-desc="新闻分类节点树">
          <div class="tree-card-header">
            <i class="fas fa-folder-tree"></i>
            <span>新闻分类</span>
          </div>
          <el-tree
            :data="categoryTreeData"
            :props="treeProps"
            node-key="id"
            highlight-current
            default-expand-all
            :current-node-key="selectedCategoryId"
            :indent="14"
            @node-click="handleTreeNodeClick"
          >
            <template #default="{ node, data }">
              <div class="tree-node-card" :class="{ 'is-active': String(data.id) === String(selectedCategoryId) }">
                <span class="node-name">{{ data.name }}</span>
                <span class="node-count">{{ getCategoryCount(data.id) }}</span>
              </div>
            </template>
          </el-tree>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-aside>

      <!-- 右侧主区域 -->
      <el-main class="right-main">
        <!-- 常规查询区 -->
        <!-- LC_DYNAMIC_START: query_lc_xwzx_basic -->
        <el-form :inline="true" :model="queryParams" class="query-form" data-lc-type="query" data-lc-desc="新闻资讯常规查询过滤">
          <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入新闻标题" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择新闻分类" clearable style="width:180px">
              <el-option label="全部" value="" />
              <el-option v-for="cat in categoryOptions" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="audit_state">
            <el-select v-model="queryParams.audit_state" placeholder="请选择审核状态" clearable style="width:160px">
              <el-option label="全部" value="" />
              <el-option v-for="opt in auditStateOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
          <el-form-item prop="publish_date">
            <el-date-picker
              v-model="queryParams.publish_date"
              type="date"
              placeholder="请选择发布日期"
              value-format="YYYY-MM-DD"
              clearable
              style="width:180px"
            />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="action-bar">
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button @click="openAdvanced">高级查询</el-button>
          <el-divider direction="vertical" />
          <el-button type="success" @click="handleAdd">添加</el-button>
          <el-button type="warning" :disabled="selectedRows.length !== 1" @click="handleEdit">修改</el-button>
          <el-button type="info" :disabled="selectedRows.length !== 1" @click="handleView(selectedRows[0])">查看</el-button>
          <el-button type="primary" plain @click="openImport">导入</el-button>
          <el-button type="primary" plain @click="handleExport">导出</el-button>
          <el-divider direction="vertical" />
          <el-button type="success" plain :disabled="selectedRows.length === 0" @click="handleAuditPass">审核通过</el-button>
          <el-button type="danger" plain :disabled="selectedRows.length === 0" @click="handleAuditReject">审核驳回</el-button>
          <el-button type="success" plain :disabled="selectedRows.length === 0" @click="handlePublish">发布</el-button>
          <el-button type="warning" plain :disabled="selectedRows.length === 0" @click="handleUnpublish">取消发布</el-button>
          <el-button type="danger" :disabled="selectedRows.length === 0" @click="handleDelete">删除</el-button>
        </div>

        <!-- 数据列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_xwzx -->
        <el-table
          :data="dataList"
          v-loading="loading"
          data-lc-type="table"
          data-lc-table="lc_xwzx"
          data-lc-desc="新闻资讯数据分页列表"
          style="width:100%"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="title" label="新闻标题" min-width="200">
            <template #default="{ row }">
              <el-link type="primary" @click="handleView(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="新闻分类" width="120">
            <template #default="{ row }">
              {{ row.category_idName || getCategoryName(row.category_id) }}
            </template>
          </el-table-column>
          <el-table-column prop="news_source" label="来源" width="120" />
          <el-table-column prop="news_author" label="作者" width="120" />
          <el-table-column prop="publish_date" label="发布日期" width="120" />
          <el-table-column prop="audit_state" label="审核状态" width="100">
            <template #default="{ row }">
              <el-tag :type="auditTagType(row.audit_state)">{{ auditStateLabel(row.audit_state) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="pagination.page"
            v-model:page-size="pagination.limit"
            :total="pagination.total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </el-main>
    </el-container>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="advancedDrawer" title="高级查询" direction="rtl" size="500px" :before-close="handleAdvancedClose">
      <div class="advanced-query-body">
        <!-- LC_DYNAMIC_START: query_lc_xwzx_advanced -->
        <el-form :model="advancedParams" label-width="100px" data-lc-type="query" data-lc-desc="新闻资讯高级查询条件">
          <el-divider content-position="left">基础信息</el-divider>
          <el-form-item label="新闻标题" prop="title">
            <el-input v-model="advancedParams.title" placeholder="请输入新闻标题" clearable />
          </el-form-item>
          <el-form-item label="新闻分类" prop="category_id">
            <el-select v-model="advancedParams.category_id" placeholder="请选择新闻分类" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option v-for="cat in categoryOptions" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="审核状态" prop="audit_state">
            <el-select v-model="advancedParams.audit_state" placeholder="请选择审核状态" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option v-for="opt in auditStateOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="发布日期" prop="publish_date">
            <el-date-picker
              v-model="advancedParams.publish_date"
              type="date"
              placeholder="请选择发布日期"
              value-format="YYYY-MM-DD"
              clearable
              style="width:100%"
            />
          </el-form-item>
          <el-form-item label="来源" prop="news_source">
            <el-input v-model="advancedParams.news_source" placeholder="请输入来源" clearable />
          </el-form-item>
          <el-form-item label="作者" prop="news_author">
            <el-input v-model="advancedParams.news_author" placeholder="请输入作者" clearable />
          </el-form-item>

          <el-divider content-position="left">开关项</el-divider>
          <el-form-item label="是否置顶" prop="is_top">
            <el-select v-model="advancedParams.is_top" placeholder="请选择" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否推荐" prop="is_recommend">
            <el-select v-model="advancedParams.is_recommend" placeholder="请选择" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否轮播" prop="is_carousel">
            <el-select v-model="advancedParams.is_carousel" placeholder="请选择" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否发布" prop="is_publish">
            <el-select v-model="advancedParams.is_publish" placeholder="请选择" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>

          <el-divider content-position="left">其他</el-divider>
          <el-form-item label="所在城市" prop="news_city">
            <el-input v-model="advancedParams.news_city" placeholder="请输入城市" clearable />
          </el-form-item>
          <el-form-item label="标签" prop="news_label">
            <el-input v-model="advancedParams.news_label" placeholder="请输入标签" clearable />
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>
      <div class="advanced-drawer-footer">
        <el-button @click="resetAdvanced">重置</el-button>
        <el-button type="primary" @click="applyAdvancedQuery">查询</el-button>
      </div>
    </el-drawer>

    <!-- 添加/修改模态窗口 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formMode === 'add' ? '添加新闻资讯' : '修改新闻资讯'"
      width="90%"
      align-center
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_xwzx -->
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px" data-lc-type="form" data-lc-table="lc_xwzx" data-lc-desc="新闻资讯新增/修改表单">
        <el-tabs v-model="activeFormTab">
          <el-tab-pane label="基础信息" name="base">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="新闻标题" prop="title">
                  <el-input v-model="form.title" placeholder="请输入新闻标题" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="新闻分类" prop="category_id">
                  <el-select v-model="form.category_id" placeholder="请选择新闻分类" style="width:100%">
                    <el-option v-for="cat in categoryOptions" :key="cat.id" :label="cat.name" :value="cat.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="来源" prop="news_source">
                  <el-input v-model="form.news_source" placeholder="请输入来源" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="作者" prop="news_author">
                  <el-input v-model="form.news_author" placeholder="请输入作者" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="发布日期" prop="publish_date">
                  <el-date-picker v-model="form.publish_date" type="date" value-format="YYYY-MM-DD" placeholder="请选择发布日期" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="新闻编号" prop="news_code">
                  <el-input v-model="form.news_code" placeholder="自动生成" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否置顶" prop="is_top">
                  <el-switch v-model="form.is_top" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否推荐" prop="is_recommend">
                  <el-switch v-model="form.is_recommend" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否轮播" prop="is_carousel">
                  <el-switch v-model="form.is_carousel" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否发布" prop="is_publish">
                  <el-switch v-model="form.is_publish" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="排序号" prop="sort_no">
                  <el-input-number v-model="form.sort_no" :min="0" :max="9999" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="标签" prop="news_label">
                  <el-input v-model="form.news_label" placeholder="请输入标签，逗号分隔" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="所在城市" prop="news_city">
                  <el-input v-model="form.news_city" placeholder="请输入所在城市" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="审核状态" prop="audit_state">
                  <el-select v-model="form.audit_state" style="width:100%">
                    <el-option v-for="opt in auditStateOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
          <el-tab-pane label="内容详情" name="content">
            <el-form-item label="摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
            <el-form-item label="内容" prop="news_content">
              <Editor v-model="form.news_content" />
            </el-form-item>
          </el-tab-pane>
          <el-tab-pane label="多媒体与附件" name="media">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="封面图" prop="cover_image">
                  <ImageUpload v-model="form.cover_image" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="轮播图" prop="carousel_image">
                  <ImageUpload v-model="form.carousel_image" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="视频" prop="news_video">
                  <VideoUpload v-model="form.news_video" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="附件" prop="attachment">
                  <FileUpload v-model="form.attachment" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
          <el-tab-pane label="统计信息" name="stats">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="浏览数" prop="view_count">
                  <el-input-number v-model="form.view_count" :min="0" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="点赞数" prop="like_count">
                  <el-input-number v-model="form.like_count" :min="0" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="评论数" prop="comment_count">
                  <el-input-number v-model="form.comment_count" :min="0" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-tab-pane>
        </el-tabs>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>

    <!-- 查看模态窗口 -->
    <el-dialog v-model="viewDialogVisible" title="查看新闻资讯详情" width="80%" align-center destroy-on-close @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xwzx_view -->
      <el-descriptions :column="2" border data-lc-type="form" data-lc-table="lc_xwzx" data-lc-desc="新闻资讯只读详情">
        <el-descriptions-item label="新闻标题">{{ currentViewRow.title }}</el-descriptions-item>
        <el-descriptions-item label="新闻分类">{{ currentViewRow.category_idName || getCategoryName(currentViewRow.category_id) }}</el-descriptions-item>
        <el-descriptions-item label="新闻编号">{{ currentViewRow.news_code }}</el-descriptions-item>
        <el-descriptions-item label="来源">{{ currentViewRow.news_source }}</el-descriptions-item>
        <el-descriptions-item label="作者">{{ currentViewRow.news_author }}</el-descriptions-item>
        <el-descriptions-item label="发布日期">{{ currentViewRow.publish_date }}</el-descriptions-item>
        <el-descriptions-item label="是否置顶">{{ isTrue(currentViewRow.is_top) ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="是否推荐">{{ isTrue(currentViewRow.is_recommend) ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="是否轮播">{{ isTrue(currentViewRow.is_carousel) ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="是否发布">{{ isTrue(currentViewRow.is_publish) ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="审核状态">
          <el-tag :type="auditTagType(currentViewRow.audit_state)">{{ auditStateLabel(currentViewRow.audit_state) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="排序号">{{ currentViewRow.sort_no }}</el-descriptions-item>
        <el-descriptions-item label="标签">{{ currentViewRow.news_label }}</el-descriptions-item>
        <el-descriptions-item label="所在城市">{{ currentViewRow.news_city }}</el-descriptions-item>
        <el-descriptions-item label="浏览数">{{ currentViewRow.view_count }}</el-descriptions-item>
        <el-descriptions-item label="点赞数">{{ currentViewRow.like_count }}</el-descriptions-item>
        <el-descriptions-item label="评论数">{{ currentViewRow.comment_count }}</el-descriptions-item>
        <el-descriptions-item label="摘要" :span="2">{{ currentViewRow.summary }}</el-descriptions-item>
        <el-descriptions-item label="封面图" :span="2">
          <el-image v-if="currentViewRow.cover_image" :src="currentViewRow.cover_image" style="width:120px;height:80px" fit="cover" />
        </el-descriptions-item>
        <el-descriptions-item label="轮播图" :span="2">
          <el-image v-if="currentViewRow.carousel_image" :src="currentViewRow.carousel_image" style="width:120px;height:80px" fit="cover" />
        </el-descriptions-item>
        <el-descriptions-item label="视频" :span="2">
          <video v-if="currentViewRow.news_video" :src="currentViewRow.news_video" controls style="width:200px" />
        </el-descriptions-item>
        <el-descriptions-item label="附件" :span="2">
          <el-link v-if="currentViewRow.attachment" :href="currentViewRow.attachment" target="_blank">下载附件</el-link>
        </el-descriptions-item>
      </el-descriptions>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>

    <!-- 导入模态窗口 -->
    <el-dialog v-model="importDialogVisible" title="导入新闻资讯数据" width="500px" align-center destroy-on-close @close="handleDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xwzx_import -->
      <div class="import-body" data-lc-type="form" data-lc-table="lc_xwzx" data-lc-desc="新闻资讯批量导入">
        <el-button type="primary" plain @click="downloadTemplate">下载模板</el-button>
        <el-divider />
        <el-upload
          :action="importUrl"
          :headers="importHeaders"
          name="file"
          :show-file-list="false"
          accept=".xlsx,.xls"
          :on-success="handleImportSuccess"
          :on-error="handleImportError"
          style="width:100%"
        >
          <el-button type="success">选择Excel文件上传</el-button>
        </el-upload>
        <div class="import-tip">支持 .xlsx / .xls 格式，请先下载模板填写后上传</div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import FileUpload from '@/components/FileUpload'
import ImageUpload from '@/components/ImageUpload'
import VideoUpload from '@/components/VideoUpload'
import Editor from '@/components/Editor'

const route = useRoute()
const router = useRouter()

// ==================== 字典选项（动态加载） ====================
const categoryOptions = ref([])
const auditStateOptions = ref([])
const pendingAuditId = ref('')
const passAuditId = ref('')
const rejectAuditId = ref('')

async function loadCategoryOptions() {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_xwzx_category_id' }
  })
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data]
    const root = data.find(item => !item.parentId || item.parentId === 0)
    const children = (root && Array.isArray(root.children) ? root.children : data) || []
    categoryOptions.value = children.map(c => ({ id: String(c.id), name: c.name }))
  }
}

async function loadAuditStateOptions() {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_xwzx_audit_state' }
  })
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data]
    const root = data.find(item => !item.parentId || item.parentId === 0)
    const children = (root && Array.isArray(root.children) ? root.children : data) || []
    auditStateOptions.value = children.map(c => ({ value: String(c.id), label: c.name }))
    pendingAuditId.value = auditStateOptions.value.find(o => o.label === '待审核')?.value || ''
    passAuditId.value = auditStateOptions.value.find(o => o.label === '审核通过')?.value || ''
    rejectAuditId.value = auditStateOptions.value.find(o => o.label === '审核驳回')?.value || ''
  }
}

// ==================== 左侧分类节点树（数据服务动态获取） ====================
const categoryTreeData = ref([])
const selectedCategoryId = ref('0')
const treeProps = { label: 'name', value: 'id', children: 'children' }

const loadCategoryTree = async () => {
  const res = await request({
    url: '/api/lc/data-service/lc_xwzx_category_tree',
    method: 'post',
    data: {}
  })
  if (res.code === 200 && Array.isArray(res.data)) {
    const rows = res.data
    const root = rows.find(r => String(r.id) === '0') || { id: 0, name: '全部新闻分类', news_count: 0 }
    const children = rows
      .filter(r => String(r.id) !== '0')
      .map(r => ({ id: String(r.id), name: r.name, news_count: Number(r.news_count) || 0 }))
    categoryTreeData.value = [{ id: '0', name: root.name, news_count: Number(root.news_count) || 0, children }]
  }
}

const getCategoryCount = (id) => {
  const tree = categoryTreeData.value[0]
  if (!tree) return 0
  if (String(id) === '0') return Number(tree.news_count) || 0
  const node = (tree.children || []).find(c => String(c.id) === String(id))
  return node ? (Number(node.news_count) || 0) : 0
}

const getCategoryName = (id) => {
  if (id === null || id === undefined || id === '') return ''
  const found = categoryOptions.value.find(c => c.id === String(id))
  return found ? found.name : '未知分类'
}

const auditStateLabel = (state) => {
  if (state === null || state === undefined || state === '') return '未知'
  const found = auditStateOptions.value.find(o => o.value === String(state))
  return found ? found.label : '未知'
}

const auditTagType = (state) => {
  if (String(state) === passAuditId.value) return 'success'
  if (String(state) === rejectAuditId.value) return 'danger'
  return 'warning'
}

const isTrue = (val) => val === true || val === 1 || val === '1'

// ==================== 查询相关 ====================
const queryParams = reactive({
  title: '',
  category_id: '',
  audit_state: '',
  publish_date: ''
})

const advancedParams = reactive({
  title: '',
  category_id: '',
  audit_state: '',
  publish_date: '',
  news_source: '',
  news_author: '',
  is_top: '',
  is_recommend: '',
  is_carousel: '',
  is_publish: '',
  news_city: '',
  news_label: ''
})

const advancedDrawer = ref(false)

// ==================== 列表相关 ====================
const dataList = ref([])
const loading = ref(false)
const selectedRows = ref([])
const pagination = reactive({
  page: 1,
  limit: 10,
  total: 0
})

// 获取列表（数据服务动态获取 + 分页）
const getList = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      perPage: pagination.limit,
      ...queryParams,
      ...advancedParams
    }
    const res = await request({
      url: '/api/lc/data-service/lc_xwzx_list',
      method: 'post',
      data: params
    })
    if (res.code === 200) {
      const data = res.data
      if (Array.isArray(data)) {
        dataList.value = data
        pagination.total = data.length
      } else if (data && Array.isArray(data.rows)) {
        dataList.value = data.rows
        pagination.total = data.total || 0
      } else {
        dataList.value = []
        pagination.total = 0
      }
    }
  } finally {
    loading.value = false
  }
}

const refreshAfterChange = () => {
  getList()
  loadCategoryTree()
}

const handleQuery = () => {
  pagination.page = 1
  getList()
}

const resetQuery = () => {
  queryParams.title = ''
  queryParams.category_id = ''
  queryParams.audit_state = ''
  queryParams.publish_date = ''
  pagination.page = 1
  getList()
}

const resetAdvanced = () => {
  Object.keys(advancedParams).forEach(key => { advancedParams[key] = '' })
}

const openAdvanced = () => {
  advancedDrawer.value = true
}

const applyAdvancedQuery = () => {
  advancedDrawer.value = false
  pagination.page = 1
  getList()
}

const handleAdvancedClose = (done) => {
  advancedDrawer.value = false
}

const handleTreeNodeClick = (data) => {
  selectedCategoryId.value = String(data.id)
  if (String(data.id) === '0') {
    queryParams.category_id = ''
  } else {
    queryParams.category_id = String(data.id)
  }
  pagination.page = 1
  getList()
}

const handleSelectionChange = (val) => {
  selectedRows.value = val
}

// ==================== 表单相关 ====================
const formDialogVisible = ref(false)
const viewDialogVisible = ref(false)
const importDialogVisible = ref(false)
const formMode = ref('add')
const submitting = ref(false)
const activeFormTab = ref('base')
const formRef = ref(null)
const currentViewRow = ref({})

const defaultForm = () => ({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  news_code: '',
  cover_image: '',
  news_source: '',
  news_author: '',
  publish_date: '',
  is_top: '0',
  is_recommend: '0',
  is_carousel: '0',
  carousel_image: '',
  is_publish: '1',
  audit_state: '',
  news_video: '',
  news_label: '',
  news_city: '',
  sort_no: 0,
  view_count: 0,
  like_count: 0,
  comment_count: 0,
  news_content: ''
})

const form = reactive(defaultForm())

const formRules = {
  title: [{ required: true, message: '请输入新闻标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择新闻分类', trigger: 'change' }],
  news_source: [{ required: true, message: '请输入来源', trigger: 'blur' }],
  news_author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  publish_date: [{ required: true, message: '请选择发布日期', trigger: 'change' }]
}

const resetForm = () => {
  Object.assign(form, defaultForm())
  activeFormTab.value = 'base'
}

const handleAdd = () => {
  formMode.value = 'add'
  resetForm()
  if (!form.audit_state && pendingAuditId.value) {
    form.audit_state = pendingAuditId.value
  }
  formDialogVisible.value = true
}

const handleEdit = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请勾选一条数据')
    return
  }
  formMode.value = 'edit'
  resetForm()
  Object.assign(form, selectedRows.value[0])
  formDialogVisible.value = true
}

const handleView = (row) => {
  if (!row) {
    if (selectedRows.value.length !== 1) {
      ElMessage.warning('请勾选一条数据')
      return
    }
    row = selectedRows.value[0]
  }
  currentViewRow.value = { ...row }
  viewDialogVisible.value = true
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  try {
    const postData = reactive({ ...form })
    // 移除列表接口返回的展示字段，避免提交多余字段
    delete postData.category_idName
    delete postData.audit_stateName
    delete postData.create_time
    delete postData.update_time
    delete postData.news_count
    // 多媒体/附件字段数组序列化
    ;['cover_image', 'carousel_image', 'news_video', 'attachment'].forEach(key => {
      if (Array.isArray(postData[key])) postData[key] = JSON.stringify(postData[key])
      if (postData[key] === null) postData[key] = ''
    })
    const isEdit = formMode.value === 'edit'
    const url = isEdit ? `/lowCode/data/lc_xwzx/${form.id}` : '/lowCode/data/lc_xwzx'
    const res = await request({
      url,
      method: isEdit ? 'put' : 'post',
      data: postData
    })
    if (res.code === 200) {
      ElMessage.success(isEdit ? '修改成功' : '新增成功')
      formDialogVisible.value = false
      refreshAfterChange()
    } else {
      ElMessage.error(res.msg || '提交失败')
    }
  } catch (e) {
    ElMessage.error('提交失败，请检查表单必填项')
  } finally {
    submitting.value = false
  }
}

// ==================== 删除/审核/发布（数据处理类数据服务） ====================
const handleDelete = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请勾选数据')
    return
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selectedRows.value.length} 条新闻资讯吗？`, '提示', { type: 'warning' })
  const ids = selectedRows.value.map(i => i.id).join(',')
  const res = await request({
    url: '/api/lc/data-service/lc_xwzx_batch_delete',
    method: 'post',
    data: { ids }
  })
  if (res.code === 200) {
    ElMessage.success('删除成功')
    if (selectedRows.value.length >= pagination.total && pagination.page > 1) {
      pagination.page -= 1
    }
    refreshAfterChange()
  } else {
    ElMessage.error(res.msg || '删除失败')
  }
}

const handleAuditPass = () => {
  batchUpdate('audit_state', passAuditId.value, '审核通过')
}
const handleAuditReject = () => {
  batchUpdate('audit_state', rejectAuditId.value, '审核驳回')
}
const handlePublish = () => {
  batchUpdate('is_publish', '1', '发布成功')
}
const handleUnpublish = () => {
  batchUpdate('is_publish', '0', '取消发布')
}

const batchUpdate = async (field, value, successMsg) => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请勾选数据')
    return
  }
  const ids = selectedRows.value.map(i => i.id).join(',')
  const code = field === 'audit_state' ? 'lc_xwzx_batch_audit' : 'lc_xwzx_batch_publish'
  const data = { ids }
  if (field === 'audit_state') {
    data.audit_state = value
  } else {
    data.is_publish = value
  }
  const res = await request({
    url: `/api/lc/data-service/${code}`,
    method: 'post',
    data
  })
  if (res.code === 200) {
    ElMessage.success(successMsg)
    refreshAfterChange()
  } else {
    ElMessage.error(res.msg || '操作失败')
  }
}

// ==================== 导入导出 ====================
const openImport = () => {
  importDialogVisible.value = true
}

const downloadTemplate = () => {
  window.open(`/lowCode/data/lc_xwzx/importTemplate`, '_blank')
}

const importUrl = `${import.meta.env.VITE_APP_BASE_API || ''}/lowCode/data/lc_xwzx/importData`
// 读取登录令牌（Admin-Token cookie / 全局 store），供导入上传请求头使用。
// 注意：不得声明名为 getToken 的变量/导入，避免与远程构建注入的同名辅助函数冲突导致编译失败。
const getAuthToken = () => {
  const m = document.cookie.match(/Admin-Token=([^;]+)/)
  return m ? decodeURIComponent(m[1]) : ((window.__HC_STORES__ && window.__HC_STORES__.user && window.__HC_STORES__.user.token) || '')
}
const buildImportHeaders = () => {
  const h = { Authorization: 'Bearer ' + getAuthToken(), Accept: 'application/json' }
  const appId = sessionStorage.getItem('App-Id')
  if (appId) h['X-App-Id'] = appId
  return h
}
const importHeaders = buildImportHeaders()

const handleImportSuccess = (res) => {
  if (res && res.code === 200) {
    ElMessage.success('导入成功')
    importDialogVisible.value = false
    refreshAfterChange()
  } else {
    ElMessage.error((res && res.msg) || '导入失败')
  }
}

const handleImportError = () => {
  ElMessage.error('导入失败，请检查文件格式')
}

const handleExport = () => {
  const params = new URLSearchParams()
  Object.keys(queryParams).forEach(key => {
    if (queryParams[key] !== '' && queryParams[key] !== null) {
      params.append(key, queryParams[key])
    }
  })
  Object.keys(advancedParams).forEach(key => {
    if (advancedParams[key] !== '' && advancedParams[key] !== null) {
      params.append(key, advancedParams[key])
    }
  })
  window.open(`/lowCode/data/lc_xwzx/export?${params.toString()}`, '_blank')
}

// ==================== 弹窗关闭统一刷新 ====================
const handleDialogClose = () => {
  if (formDialogVisible.value) formDialogVisible.value = false
  if (viewDialogVisible.value) viewDialogVisible.value = false
  if (importDialogVisible.value) importDialogVisible.value = false
}

// ==================== 初始化 ====================
onMounted(() => {
  loadCategoryOptions()
  loadAuditStateOptions()
  loadCategoryTree()
  getList()
})
</script>

<style scoped>
.news-manage-page {
  padding: 0;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}
.page-container {
  height: 100%;
}
.left-aside {
  padding: 16px 12px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  box-shadow: 2px 0 8px rgba(0,0,0,0.04);
}
.tree-card {
  background: #f9fafc;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.tree-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #303133;
}
.tree-card-header i {
  color: #409EFF;
}
/* 修复左侧分类树卡片重叠：让树节点内容高度自适应，节点之间留出间距 */
.left-aside :deep(.el-tree-node__content) {
  height: auto;
  min-height: 36px;
  padding: 2px 0;
}
.left-aside :deep(.el-tree-node) {
  margin-bottom: 4px;
}
.left-aside :deep(.el-tree-node__children) {
  overflow: visible;
}
.tree-node-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 12px;
  margin: 2px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.04);
  cursor: pointer;
  transition: all 0.2s;
  box-sizing: border-box;
}
.tree-node-card:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64,158,255,0.15);
}
.tree-node-card.is-active {
  border-color: #409EFF;
  background: #ecf5ff;
  box-shadow: 0 2px 8px rgba(64,158,255,0.25);
}
.node-name {
  font-size: 14px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.node-count {
  flex-shrink: 0;
  background: #f0f2f5;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
  color: #606266;
}
.right-main {
  padding: 16px;
  background: #fff;
  overflow-y: auto;
}
.query-form {
  margin-bottom: 12px;
}
.action-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
  padding: 8px 0;
  border-bottom: 1px solid #ebeef5;
}
.pagination-wrapper {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.advanced-query-body {
  padding: 0 10px;
}
.advanced-drawer-footer {
  padding: 12px 20px;
  text-align: right;
  border-top: 1px solid #ebeef5;
}
.import-body {
  text-align: center;
  padding: 20px;
}
.import-tip {
  margin-top: 12px;
  color: #909399;
  font-size: 13px;
}
</style>