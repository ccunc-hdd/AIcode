<template>
  <div class="zjfp-container">
    <title>章节分配管理 - 在线学习考试系统</title>
    <meta name="keywords" content="章节分配,网络课程,学习管理,在线学习,课程章节">
    <meta name="description" content="章节分配管理页面用于维护章节与讲师、教师或授课任务等对象之间的分配关系，支持将章节内容指派给具体讲师或教学任务，明确章节授课责任。">

    <!-- 左右布局 -->
    <el-row :gutter="16" class="zjfp-layout">
      <!-- 左侧树状节点卡片列表区域 -->
      <el-col :span="5" class="zjfp-left-col">
        <!-- LC_DYNAMIC_START: tree_lc_zjfp_assign_type -->
        <div class="tree-card-container"
             data-lc-type="tree"
             data-lc-category-type="lc_zjfp_assign_type"
             data-lc-desc="章节分配-分配方式分类树">
          <div class="tree-card-header">
            <i class="fa-solid fa-sitemap"></i>
            <span>分配方式</span>
          </div>
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="id"
            default-expand-all
            :expand-on-click-node="true"
            highlight-current
            @node-click="handleTreeNodeClick"
            class="zjfp-tree"
          >
            <template #default="{ node, data }">
              <div class="tree-node-custom"
                   :class="{ 'is-active': currentNodeId === data.id }">
                <span class="tree-node-icon">
                  <i :class="data.icon || 'fa-solid fa-tag'"></i>
                </span>
                <span class="tree-node-label">{{ data.name }}</span>
                <span class="tree-node-count" v-if="data.id !== 0">{{ data.count || 0 }}</span>
              </div>
            </template>
          </el-tree>
        </div>
        <!-- LC_DYNAMIC_END -->
      </el-col>

      <!-- 右侧区域 -->
      <el-col :span="19" class="zjfp-right-col">
        <!-- 查询条件区域 -->
        <!-- LC_DYNAMIC_START: query_lc_zjfp -->
        <el-form :inline="true" :model="queryParams"
                 class="zjfp-query-form"
                 data-lc-type="query"
                 data-lc-desc="章节分配查询过滤区域">
          <el-form-item label="用户ID" prop="title">
            <el-input
              v-model="queryParams.title"
              placeholder="请输入用户ID"
              clearable
              style="width: 160px;"
            />
          </el-form-item>
          <el-form-item label="课程ID" prop="course_id">
            <el-select
              v-model="queryParams.course_id"
              placeholder="请选择课程"
              clearable
              style="width: 180px;"
            >
              <el-option label="全部" :value="null" />
              <el-option
                v-for="item in courseOptions"
                :key="item.id"
                :label="item.title"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="章节ID" prop="chapter_id">
            <el-select
              v-model="queryParams.chapter_id"
              placeholder="请选择章节"
              clearable
              style="width: 180px;"
            >
              <el-option label="全部" :value="null" />
              <el-option
                v-for="item in chapterOptions"
                :key="item.id"
                :label="item.title"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="完成状态" prop="category_id">
            <el-select
              v-model="queryParams.category_id"
              placeholder="请选择完成状态"
              clearable
              style="width: 160px;"
            >
              <el-option label="全部" :value="null" />
              <el-option label="未开始" :value="0" />
              <el-option label="进行中" :value="1" />
              <el-option label="已完成" :value="2" />
              <el-option label="已过期" :value="3" />
            </el-select>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区域 -->
        <div class="zjfp-toolbar">
          <el-button type="primary" :icon="'Search'" @click="handleQuery">查询</el-button>
          <el-button :icon="'Refresh'" @click="handleReset">重置</el-button>
          <el-button type="warning" :icon="'Operation'" @click="advancedDrawerVisible = true">高级查询</el-button>
          <el-button type="success" :icon="'Plus'" @click="handleAdd">添加</el-button>
          <el-button type="primary" :icon="'Edit'" @click="handleEdit" :disabled="!selectedRow">修改</el-button>
          <el-button type="info" :icon="'View'" @click="handleView" :disabled="!selectedRow">查看</el-button>
          <el-button type="warning" :icon="'Upload'" @click="importDialogVisible = true">导入</el-button>
          <el-button type="danger" :icon="'Download'" @click="handleExport">导出</el-button>
        </div>

        <!-- 数据分页列表区域 -->
        <!-- LC_DYNAMIC_START: table_lc_zjfp -->
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          border
          stripe
          style="width: 100%"
          @selection-change="handleSelectionChange"
          data-lc-type="table"
          data-lc-table="lc_zjfp"
          data-lc-desc="章节分配数据列表"
        >
          <el-table-column type="selection" width="50" align="center" fixed="left" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="用户ID" prop="title" min-width="140">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewByRow(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="课程ID" prop="course_id" width="100" align="center">
            <template #default="{ row }">
              <el-tag size="small" type="success">{{ row.course_id }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="章节ID" prop="chapter_id" width="100" align="center">
            <template #default="{ row }">
              <el-tag size="small" type="info">{{ row.chapter_id }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="分配方式" prop="assign_type" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="getAssignTypeTag(row.assign_type)" size="small">
                {{ getAssignTypeLabel(row.assign_type) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="学习进度" prop="learn_progress" width="130" align="center">
            <template #default="{ row }">
              <el-progress
                :percentage="row.learn_progress || 0"
                :stroke-width="12"
                :color="row.learn_progress >= 100 ? '#67C23A' : '#409EFF'"
              />
            </template>
          </el-table-column>
          <el-table-column label="是否必修" prop="required_flag" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.required_flag === true || row.required_flag === 1"
                disabled
                active-text="必"
                inactive-text="选"
                style="--el-switch-on-color: #F56C6C; --el-switch-off-color: #909399;"
              />
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页组件 -->
        <div class="zjfp-pagination">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </el-col>
    </el-row>

    <!-- 添加/修改/查看弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      :close-on-click-modal="true"
      @close="handleDialogClose"
      class="zjfp-dialog"
    >
      <div class="dialog-body" v-loading="formLoading">
        <!-- LC_DYNAMIC_START: form_lc_zjfp -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="120px"
          :disabled="dialogMode === 'view'"
          data-lc-type="form"
          data-lc-table="lc_zjfp"
          data-lc-desc="章节分配保存表单"
        >
          <el-row :gutter="20">
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_sys_user -->
              <el-form-item label="用户ID" prop="title"
                            data-lc-type="relate"
                            data-lc-table="sys_user"
                            data-lc-desc="用户ID关联选择">
                <el-input
                  v-model="form.title"
                  placeholder="请输入用户ID"
                  :readonly="dialogMode === 'view'"
                >
                  <template #append>
                    <el-button
                      v-if="dialogMode !== 'view'"
                      :icon="'Search'"
                      @click="userSelectVisible = true"
                    />
                  </template>
                </el-input>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_lc_kc_course -->
              <el-form-item label="课程ID" prop="course_id"
                            data-lc-type="relate"
                            data-lc-table="lc_kc"
                            data-lc-desc="课程ID关联选择">
                <el-input
                  v-model="form.course_id"
                  placeholder="请选择课程"
                  :readonly="dialogMode === 'view'"
                >
                  <template #append>
                    <el-button
                      v-if="dialogMode !== 'view'"
                      :icon="'Search'"
                      @click="courseSelectVisible = true"
                    />
                  </template>
                </el-input>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
            <el-col :span="8">
              <!-- LC_DYNAMIC_START: relate_lc_zj_chapter -->
              <el-form-item label="章节ID" prop="chapter_id"
                            data-lc-type="relate"
                            data-lc-table="lc_zj"
                            data-lc-desc="章节ID关联选择">
                <el-input
                  v-model="form.chapter_id"
                  placeholder="请选择章节"
                  :readonly="dialogMode === 'view'"
                >
                  <template #append>
                    <el-button
                      v-if="dialogMode !== 'view'"
                      :icon="'Search'"
                      @click="chapterSelectVisible = true"
                    />
                  </template>
                </el-input>
              </el-form-item>
              <!-- LC_DYNAMIC_END -->
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="培训班ID" prop="class_id">
                <el-input-number
                  v-model="form.class_id"
                  :min="0"
                  :max="99999"
                  placeholder="请输入培训班ID"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="完成状态" prop="category_id">
                <el-select
                  v-model="form.category_id"
                  placeholder="请选择完成状态"
                  style="width: 100%"
                >
                  <el-option label="未开始" :value="0" />
                  <el-option label="进行中" :value="1" />
                  <el-option label="已完成" :value="2" />
                  <el-option label="已过期" :value="3" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="分配方式" prop="assign_type">
                <el-select
                  v-model="form.assign_type"
                  placeholder="请选择分配方式"
                  style="width: 100%"
                >
                  <el-option label="人工分配" :value="1" />
                  <el-option label="学员申请" :value="2" />
                  <el-option label="系统自动" :value="3" />
                  <el-option label="其他" :value="4" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="开始时间" prop="start_time">
                <el-date-picker
                  v-model="form.start_time"
                  type="datetime"
                  placeholder="请选择开始时间"
                  style="width: 100%"
                  value-format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="结束时间" prop="end_time">
                <el-date-picker
                  v-model="form.end_time"
                  type="datetime"
                  placeholder="请选择结束时间"
                  style="width: 100%"
                  value-format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="上次学习时间" prop="last_study_time">
                <el-date-picker
                  v-model="form.last_study_time"
                  type="datetime"
                  placeholder="请选择上次学习时间"
                  style="width: 100%"
                  value-format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="章节时长(分)" prop="chapter_duration">
                <el-input-number
                  v-model="form.chapter_duration"
                  :min="0"
                  :max="9999"
                  placeholder="章节时长"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="已学时长(分)" prop="learned_duration">
                <el-input-number
                  v-model="form.learned_duration"
                  :min="0"
                  :max="9999"
                  placeholder="已学时长"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="学习进度(%)" prop="learn_progress">
                <el-input-number
                  v-model="form.learn_progress"
                  :min="0"
                  :max="100"
                  placeholder="学习进度"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="是否必修" prop="required_flag">
                <el-switch
                  v-model="form.required_flag"
                  active-text="必修"
                  inactive-text="选修"
                  :active-value="true"
                  :inactive-value="false"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="排序号" prop="sort_no">
                <el-input-number
                  v-model="form.sort_no"
                  :min="0"
                  :max="9999"
                  placeholder="排序号"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="附件" prop="attachment">
                <el-upload
                  v-model:file-list="attachmentList"
                  :auto-upload="false"
                  :limit="3"
                  action="#"
                  multiple
                  :disabled="dialogMode === 'view'"
                >
                  <el-button size="small" :icon="'Upload'">选择文件</el-button>
                </el-upload>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="学习讨论" prop="discuss_ids">
                <el-select
                  v-model="form.discuss_ids"
                  multiple
                  filterable
                  placeholder="请选择学习讨论"
                  style="width: 100%"
                >
                  <el-option
                    v-for="item in discussOptions"
                    :key="item.id"
                    :label="item.title"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="学习笔记" prop="note_ids">
                <el-select
                  v-model="form.note_ids"
                  multiple
                  filterable
                  placeholder="请选择学习笔记"
                  style="width: 100%"
                >
                  <el-option
                    v-for="item in noteOptions"
                    :key="item.id"
                    :label="item.title"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="摘要" prop="summary">
                <el-input
                  v-model="form.summary"
                  type="textarea"
                  :rows="3"
                  placeholder="请输入摘要"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">关 闭</el-button>
          <el-button v-if="dialogMode !== 'view'" type="primary" @click="handleSubmit" :loading="formLoading">
            保 存
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedDrawerVisible"
      title="高级查询"
      size="400px"
      direction="rtl"
      destroy-on-close
      @close="handleAdvancedDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_zjfp -->
      <el-form :model="advancedParams" label-width="100px"
               data-lc-type="query"
               data-lc-desc="章节分配高级查询过滤">
        <el-form-item label="培训班ID" prop="class_id">
          <el-input-number
            v-model="advancedParams.class_id"
            :min="0"
            :max="99999"
            placeholder="请输入培训班ID"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分配方式" prop="assign_type">
          <el-select
            v-model="advancedParams.assign_type"
            placeholder="请选择分配方式"
            clearable
            style="width: 100%"
          >
            <el-option label="人工分配" :value="1" />
            <el-option label="学员申请" :value="2" />
            <el-option label="系统自动" :value="3" />
            <el-option label="其他" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否必修" prop="required_flag">
          <el-select
            v-model="advancedParams.required_flag"
            placeholder="请选择是否必修"
            clearable
            style="width: 100%"
          >
            <el-option label="必修" :value="true" />
            <el-option label="选修" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="start_time">
          <el-date-picker
            v-model="advancedParams.start_time"
            type="datetime"
            placeholder="请选择开始时间"
            style="width: 100%"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="结束时间" prop="end_time">
          <el-date-picker
            v-model="advancedParams.end_time"
            type="datetime"
            placeholder="请选择结束时间"
            style="width: 100%"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="advancedDrawerVisible = false">取 消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查 询</el-button>
      </template>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importDialogVisible"
      title="导入章节分配数据"
      width="550px"
      destroy-on-close
      @close="handleImportDialogClose"
    >
      <div class="import-body">
        <div class="import-tip">
          <i class="fa-solid fa-circle-info"></i>
          <span>请先下载模板，按照模板格式填写数据后上传导入</span>
        </div>
        <el-button
          type="success"
          :icon="'Download'"
          @click="handleDownloadTemplate"
          style="margin-bottom: 16px;"
        >
          下载模板
        </el-button>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          action="#"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          style="width: 100%;"
        >
          <el-button type="primary" :icon="'Upload'">选择文件</el-button>
          <template #tip>
            <div class="el-upload__tip">支持 xlsx、xls 格式文件，大小不超过10MB</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取 消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">
          确认导入
        </el-button>
      </template>
    </el-dialog>

    <!-- 课程选择弹窗 -->
    <el-dialog
      v-model="courseSelectVisible"
      title="选择课程"
      width="700px"
      append-to-body
      destroy-on-close
      @close="handleCourseSelectClose"
    >
      <el-table
        :data="courseSelectList"
        v-loading="courseSelectLoading"
        border
        stripe
        highlight-current-row
        @row-click="handleCourseRowClick"
        style="cursor: pointer;"
      >
        <el-table-column prop="id" label="课程ID" width="100" align="center" />
        <el-table-column prop="title" label="课程名称" min-width="180" />
        <el-table-column prop="duration" label="课程时长" width="100" align="center" />
        <el-table-column prop="teacher" label="讲师" width="120" />
      </el-table>
      <template #footer>
        <el-button @click="courseSelectVisible = false">关 闭</el-button>
      </template>
    </el-dialog>

    <!-- 章节选择弹窗 -->
    <el-dialog
      v-model="chapterSelectVisible"
      title="选择章节"
      width="700px"
      append-to-body
      destroy-on-close
      @close="handleChapterSelectClose"
    >
      <el-table
        :data="chapterSelectList"
        v-loading="chapterSelectLoading"
        border
        stripe
        highlight-current-row
        @row-click="handleChapterRowClick"
        style="cursor: pointer;"
      >
        <el-table-column prop="id" label="章节ID" width="100" align="center" />
        <el-table-column prop="title" label="章节标题" min-width="180" />
        <el-table-column prop="sort_num" label="排序号" width="100" align="center" />
        <el-table-column prop="publish_state" label="发布状态" width="100" align="center" />
      </el-table>
      <template #footer>
        <el-button @click="chapterSelectVisible = false">关 闭</el-button>
      </template>
    </el-dialog>

    <!-- 用户选择弹窗 -->
    <el-dialog
      v-model="userSelectVisible"
      title="选择用户"
      width="700px"
      append-to-body
      destroy-on-close
      @close="handleUserSelectClose"
    >
      <el-table
        :data="userSelectList"
        v-loading="userSelectLoading"
        border
        stripe
        highlight-current-row
        @row-click="handleUserRowClick"
        style="cursor: pointer;"
      >
        <el-table-column prop="id" label="用户ID" width="100" align="center" />
        <el-table-column prop="user_name" label="用户账号" width="140" />
        <el-table-column prop="nick_name" label="用户昵称" min-width="140" />
        <el-table-column prop="dept_id" label="所属部门" width="120" align="center" />
      </el-table>
      <template #footer>
        <el-button @click="userSelectVisible = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';

// ==================== 常量 ====================
const tableName = 'lc_zjfp';
const pageTitle = '章节分配管理';

// ==================== 响应式数据 ====================
// 左侧树
const treeRef = ref(null);
const currentNodeId = ref(0);
const treeProps = { label: 'name', children: 'children' };

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: null,
  course_id: null,
  chapter_id: null,
  category_id: null,
  assign_type: null
});

// 高级查询参数
const advancedParams = reactive({
  class_id: null,
  assign_type: null,
  required_flag: null,
  start_time: null,
  end_time: null
});

// 列表数据
const dataList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRow = ref(null);
const tableRef = ref(null);

// 弹窗控制
const dialogVisible = ref(false);
const dialogMode = ref('add'); // add | edit | view
const dialogTitle = computed(() => {
  const map = { add: '添加章节分配', edit: '修改章节分配', view: '查看章节分配' };
  return map[dialogMode.value] || '章节分配';
});
const formLoading = ref(false);
const formRef = ref(null);

// 高级查询抽屉
const advancedDrawerVisible = ref(false);

// 导入弹窗
const importDialogVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// 选择弹窗
const courseSelectVisible = ref(false);
const chapterSelectVisible = ref(false);
const userSelectVisible = ref(false);
const courseSelectLoading = ref(false);
const chapterSelectLoading = ref(false);
const userSelectLoading = ref(false);

// 表单
const form = reactive({
  title: null,
  summary: null,
  category_id: null,
  attachment: null,
  course_id: null,
  chapter_id: null,
  class_id: null,
  start_time: null,
  end_time: null,
  last_study_time: null,
  chapter_duration: 0,
  learned_duration: 0,
  learn_progress: 0,
  assign_type: null,
  required_flag: false,
  sort_no: 0,
  discuss_ids: [],
  note_ids: []
});

// 表单校验规则
const rules = {
  title: [{ required: true, message: '请输入用户ID', trigger: 'blur' }],
  course_id: [{ required: true, message: '请选择课程', trigger: 'change' }],
  chapter_id: [{ required: true, message: '请选择章节', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

// 附件列表
const attachmentList = ref([]);

// 选项数据
const courseOptions = ref([]);
const chapterOptions = ref([]);
const discussOptions = ref([]);
const noteOptions = ref([]);
const courseSelectList = ref([]);
const chapterSelectList = ref([]);
const userSelectList = ref([]);

// 树数据
const treeData = ref([]);

// ==================== 模拟数据 ====================
const mockAssignTypeLabels = { 1: '人工分配', 2: '学员申请', 3: '系统自动', 4: '其他' };

const mockCourseList = [
  { id: 101, title: 'Vue 3 实战开发', duration: 120, teacher: '张老师' },
  { id: 102, title: 'Spring Boot 微服务', duration: 180, teacher: '李老师' },
  { id: 103, title: 'MySQL 数据库优化', duration: 90, teacher: '王老师' },
  { id: 104, title: 'Redis 缓存架构', duration: 60, teacher: '赵老师' },
  { id: 105, title: 'Docker 容器化部署', duration: 100, teacher: '刘老师' },
  { id: 106, title: 'Kubernetes 集群管理', duration: 150, teacher: '陈老师' }
];

const mockChapterList = [
  { id: 201, title: '第一章 Vue 基础', sort_num: 1, publish_state: 1 },
  { id: 202, title: '第二章 组件开发', sort_num: 2, publish_state: 1 },
  { id: 203, title: '第三章 路由与状态', sort_num: 3, publish_state: 1 },
  { id: 204, title: '第四章 服务端通信', sort_num: 4, publish_state: 1 },
  { id: 205, title: '第五章 部署上线', sort_num: 5, publish_state: 1 },
  { id: 206, title: '第六章 性能优化', sort_num: 6, publish_state: 0 }
];

const mockUserList = [
  { id: 1001, user_name: 'zhangsan', nick_name: '张三', dept_id: 10 },
  { id: 1002, user_name: 'lisi', nick_name: '李四', dept_id: 11 },
  { id: 1003, user_name: 'wangwu', nick_name: '王五', dept_id: 12 },
  { id: 1004, user_name: 'zhaoliu', nick_name: '赵六', dept_id: 13 },
  { id: 1005, user_name: 'sunqi', nick_name: '孙七', dept_id: 14 },
  { id: 1006, user_name: 'zhouba', nick_name: '周八', dept_id: 15 }
];

const mockDiscussList = [
  { id: 301, title: 'Vue 3 组合式API讨论' },
  { id: 302, title: 'Spring Boot 配置中心讨论' },
  { id: 303, title: 'MySQL 索引优化讨论' },
  { id: 304, title: 'Redis 缓存一致性讨论' }
];

const mockNoteList = [
  { id: 401, title: 'Vue 3 学习笔记' },
  { id: 402, title: 'Spring Boot 笔记' },
  { id: 403, title: 'MySQL 调优笔记' },
  { id: 404, title: 'Docker 部署笔记' }
];

// ==================== 方法 ====================
// 获取分配方式标签
const getAssignTypeLabel = (val) => mockAssignTypeLabels[val] || '其他';
const getAssignTypeTag = (val) => {
  const map = { 1: 'primary', 2: 'success', 3: 'warning', 4: 'info' };
  return map[val] || 'info';
};

// 加载树数据
const loadTreeData = () => {
  treeData.value = [
    {
      id: 0,
      name: '全部分配方式',
      icon: 'fa-solid fa-layer-group',
      children: [
        { id: 1, name: '人工分配', icon: 'fa-solid fa-user-gear', count: 12 },
        { id: 2, name: '学员申请', icon: 'fa-solid fa-user-pen', count: 8 },
        { id: 3, name: '系统自动', icon: 'fa-solid fa-robot', count: 5 },
        { id: 4, name: '其他', icon: 'fa-solid fa-ellipsis', count: 3 }
      ]
    }
  ];
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  currentNodeId.value = data.id;
  if (data.id === 0) {
    queryParams.assign_type = null;
  } else {
    queryParams.assign_type = data.id;
  }
  queryParams.pageNum = 1;
  getList();
};

// 加载选项数据
const loadOptions = () => {
  courseOptions.value = mockCourseList;
  chapterOptions.value = mockChapterList;
  discussOptions.value = mockDiscussList;
  noteOptions.value = mockNoteList;
  courseSelectList.value = mockCourseList;
  chapterSelectList.value = mockChapterList;
  userSelectList.value = mockUserList;
};

// 获取列表数据
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    const allData = generateMockData();
    let filtered = [...allData];

    if (queryParams.title) {
      filtered = filtered.filter(item => String(item.title).includes(queryParams.title));
    }
    if (queryParams.course_id) {
      filtered = filtered.filter(item => item.course_id === queryParams.course_id);
    }
    if (queryParams.chapter_id) {
      filtered = filtered.filter(item => item.chapter_id === queryParams.chapter_id);
    }
    if (queryParams.category_id !== null && queryParams.category_id !== undefined) {
      filtered = filtered.filter(item => item.category_id === queryParams.category_id);
    }
    if (queryParams.assign_type) {
      filtered = filtered.filter(item => item.assign_type === queryParams.assign_type);
    }
    if (advancedParams.class_id) {
      filtered = filtered.filter(item => item.class_id === advancedParams.class_id);
    }
    if (advancedParams.assign_type) {
      filtered = filtered.filter(item => item.assign_type === advancedParams.assign_type);
    }
    if (advancedParams.required_flag !== null && advancedParams.required_flag !== undefined) {
      filtered = filtered.filter(item => item.required_flag === advancedParams.required_flag);
    }
    if (advancedParams.start_time) {
      filtered = filtered.filter(item => item.start_time >= advancedParams.start_time);
    }
    if (advancedParams.end_time) {
      filtered = filtered.filter(item => item.end_time <= advancedParams.end_time);
    }

    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    const end = start + queryParams.pageSize;
    dataList.value = filtered.slice(start, end);
    loading.value = false;
  }, 300);
};

// 生成模拟数据
const generateMockData = () => {
  const result = [];
  const assignTypes = [1, 2, 3, 4];
  const statuses = [0, 1, 2, 3];
  const classIds = [0, 2001, 2002, 2003, null];
  const requiredFlags = [true, false];

  for (let i = 1; i <= 28; i++) {
    const course = mockCourseList[i % mockCourseList.length];
    const chapter = mockChapterList[i % mockChapterList.length];
    const user = mockUserList[i % mockUserList.length];
    const assignType = assignTypes[i % 4];
    const status = statuses[i % 4];
    const progress = Math.floor(Math.random() * 101);
    const chapterDuration = 30 + Math.floor(Math.random() * 90);
    const learnedDuration = Math.floor(chapterDuration * progress / 100);

    result.push({
      id: i,
      title: String(user.id),
      summary: `章节分配记录 - ${course.title} / ${chapter.title}`,
      category_id: status,
      attachment: null,
      course_id: course.id,
      chapter_id: chapter.id,
      class_id: classIds[i % 5],
      start_time: `2026-0${(i % 9) + 1}-0${(i % 9) + 1} 09:00:00`,
      end_time: `2026-0${(i % 9) + 1}-2${(i % 9) + 1} 18:00:00`,
      last_study_time: `2026-08-${String((i % 28) + 1).padStart(2, '0')} 14:30:00`,
      chapter_duration: chapterDuration,
      learned_duration: learnedDuration,
      learn_progress: progress,
      assign_type: assignType,
      required_flag: requiredFlags[i % 2],
      sort_no: i,
      discuss_ids: [mockDiscussList[i % 4].id],
      note_ids: [mockNoteList[i % 4].id]
    });
  }
  return result;
};

// 查询
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

// 重置
const handleReset = () => {
  queryParams.title = null;
  queryParams.course_id = null;
  queryParams.chapter_id = null;
  queryParams.category_id = null;
  queryParams.assign_type = null;
  queryParams.pageNum = 1;
  advancedParams.class_id = null;
  advancedParams.assign_type = null;
  advancedParams.required_flag = null;
  advancedParams.start_time = null;
  advancedParams.end_time = null;
  currentNodeId.value = 0;
  if (treeRef.value) {
    treeRef.value.setCurrentKey(0);
  }
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  advancedDrawerVisible.value = false;
  queryParams.pageNum = 1;
  getList();
};

// 高级查询抽屉关闭
const handleAdvancedDrawerClose = () => {
  // 抽屉关闭不触发列表刷新，因为查询需要主动点击
};

// 选择变化
const handleSelectionChange = (selection) => {
  selectedRow.value = selection.length === 1 ? selection[0] : null;
};

// 添加
const handleAdd = () => {
  dialogMode.value = 'add';
  resetForm();
  dialogVisible.value = true;
};

// 修改
const handleEdit = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  dialogMode.value = 'edit';
  fillFormFromRow(selectedRow.value);
  dialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  dialogMode.value = 'view';
  fillFormFromRow(selectedRow.value);
  dialogVisible.value = true;
};

// 通过行数据查看
const handleViewByRow = (row) => {
  dialogMode.value = 'view';
  fillFormFromRow(row);
  dialogVisible.value = true;
};

// 重置表单
const resetForm = () => {
  Object.keys(form).forEach(key => {
    if (key === 'discuss_ids' || key === 'note_ids') {
      form[key] = [];
    } else if (key === 'required_flag') {
      form[key] = false;
    } else if (key === 'chapter_duration' || key === 'learned_duration' || key === 'learn_progress' || key === 'sort_no') {
      form[key] = 0;
    } else if (key === 'class_id') {
      form[key] = null;
    } else {
      form[key] = null;
    }
  });
  attachmentList.value = [];
};

// 从行数据填充表单
const fillFormFromRow = (row) => {
  Object.keys(form).forEach(key => {
    if (key === 'discuss_ids' || key === 'note_ids') {
      form[key] = row[key] ? [...row[key]] : [];
    } else if (key === 'required_flag') {
      form[key] = row[key] === true || row[key] === 1;
    } else {
      form[key] = row[key] !== undefined ? row[key] : null;
    }
  });
  attachmentList.value = [];
};

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    formLoading.value = true;
    setTimeout(() => {
      formLoading.value = false;
      ElMessage.success(dialogMode.value === 'add' ? '新增成功' : '修改成功');
      dialogVisible.value = false;
      getList();
    }, 500);
  } catch (err) {
    ElMessage.error('请填写必填项');
  }
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
};

// 导出
const handleExport = () => {
  const params = new URLSearchParams();
  if (queryParams.title) params.append('title', queryParams.title);
  if (queryParams.course_id) params.append('course_id', queryParams.course_id);
  if (queryParams.chapter_id) params.append('chapter_id', queryParams.chapter_id);
  if (queryParams.category_id !== null && queryParams.category_id !== undefined) params.append('category_id', queryParams.category_id);
  if (queryParams.assign_type) params.append('assign_type', queryParams.assign_type);
  if (advancedParams.class_id) params.append('class_id', advancedParams.class_id);
  if (advancedParams.required_flag !== null && advancedParams.required_flag !== undefined) params.append('required_flag', advancedParams.required_flag);
  if (advancedParams.start_time) params.append('start_time', advancedParams.start_time);
  if (advancedParams.end_time) params.append('end_time', advancedParams.end_time);

  ElMessage.success('正在导出数据...');
  // window.open(`/lowCode/data/${tableName}/export?${params.toString()}`, '_blank');
};

// 导入弹窗关闭
const handleImportDialogClose = () => {
  importFile.value = null;
  if (uploadRef.value) {
    uploadRef.value.clearFiles();
  }
  getList();
};

// 下载模板
const handleDownloadTemplate = () => {
  ElMessage.success('模板下载中...');
  // window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

// 文件选择
const handleFileChange = (file) => {
  importFile.value = file.raw;
};

// 文件移除
const handleFileRemove = () => {
  importFile.value = null;
};

// 导入提交
const handleImportSubmit = () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    importLoading.value = false;
    importDialogVisible.value = false;
    ElMessage.success('导入成功');
    getList();
  }, 800);
};

// 课程选择弹窗关闭
const handleCourseSelectClose = () => {
  // 关闭时不额外操作
};

// 课程行点击
const handleCourseRowClick = (row) => {
  form.course_id = row.id;
  courseSelectVisible.value = false;
};

// 章节选择弹窗关闭
const handleChapterSelectClose = () => {
  // 关闭时不额外操作
};

// 章节行点击
const handleChapterRowClick = (row) => {
  form.chapter_id = row.id;
  chapterSelectVisible.value = false;
};

// 用户选择弹窗关闭
const handleUserSelectClose = () => {
  // 关闭时不额外操作
};

// 用户行点击
const handleUserRowClick = (row) => {
  form.title = String(row.id);
  userSelectVisible.value = false;
};

// ==================== 生命周期 ====================
onMounted(() => {
  loadTreeData();
  loadOptions();
  getList();
});
</script>

<style scoped>
.zjfp-container {
  width: 100%;
  height: 100%;
  padding: 16px;
  box-sizing: border-box;
  background-color: #f5f7fa;
  overflow: hidden;
}

.zjfp-layout {
  height: 100%;
}

.zjfp-left-col {
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
}

.zjfp-right-col {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 左侧树卡片 */
.tree-card-container {
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  padding: 16px 12px;
  margin-bottom: 8px;
}

.tree-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 12px;
}

.tree-card-header i {
  color: #409eff;
  font-size: 16px;
}

.zjfp-tree {
  background: transparent;
}

.zjfp-tree :deep(.el-tree-node__content) {
  height: auto;
  min-height: 44px;
  border-radius: 8px;
  margin-bottom: 4px;
  padding: 4px 8px;
  transition: all 0.3s;
}

.zjfp-tree :deep(.el-tree-node__content:hover) {
  background-color: #ecf5ff;
}

.zjfp-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.tree-node-custom {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 4px 6px;
  border-radius: 8px;
  font-size: 14px;
}

.tree-node-custom.is-active {
  background-color: #409eff;
  color: #ffffff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.35);
}

.tree-node-custom.is-active .tree-node-count {
  background-color: #ffffff;
  color: #409eff;
}

.tree-node-icon {
  font-size: 14px;
  width: 20px;
  text-align: center;
}

.tree-node-label {
  flex: 1;
  font-weight: 500;
}

.tree-node-count {
  background-color: #f0f2f5;
  color: #909399;
  border-radius: 10px;
  padding: 0 8px;
  font-size: 12px;
  line-height: 20px;
}

/* 查询条件 */
.zjfp-query-form {
  background: #ffffff;
  border-radius: 10px;
  padding: 16px 16px 4px;
  margin-bottom: 10px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.zjfp-query-form :deep(.el-form-item) {
  margin-bottom: 12px;
  margin-right: 12px;
}

.zjfp-query-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: #606266;
}

/* 操作按钮 */
.zjfp-toolbar {
  background: #ffffff;
  border-radius: 10px;
  padding: 12px 16px;
  margin-bottom: 10px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.zjfp-toolbar .el-button {
  margin-right: 4px;
}

/* 表格 */
.zjfp-container :deep(.el-table) {
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.zjfp-container :deep(.el-table th.el-table__cell) {
  background-color: #f5f7fa;
  color: #303133;
  font-weight: 600;
}

/* 分页 */
.zjfp-pagination {
  background: #ffffff;
  border-radius: 10px;
  padding: 12px 16px;
  margin-top: 10px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  display: flex;
  justify-content: flex-end;
}

/* 弹窗 */
.zjfp-dialog :deep(.el-dialog__body) {
  padding: 16px 24px;
  max-height: 70vh;
  overflow-y: auto;
  scrollbar-width: thin;
}

.dialog-body {
  min-height: 400px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 导入 */
.import-body {
  padding: 8px 0;
}

.import-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #ecf5ff;
  border-radius: 8px;
  padding: 10px 14px;
  margin-bottom: 16px;
  color: #409eff;
  font-size: 14px;
}

.import-tip i {
  font-size: 16px;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .zjfp-left-col {
    flex: 0 0 180px !important;
    max-width: 180px !important;
  }
  .zjfp-right-col {
    flex: 0 0 calc(100% - 196px) !important;
    max-width: calc(100% - 196px) !important;
  }
}
</style>