<template>
  <div class="app-container course-assign-detail">
    <title>课程分配详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="课程分配,学习讨论,学习笔记,在线学习">
    <meta name="description" content="课程分配详情页用于维护课程分配信息，管理关联的学习讨论和学习笔记数据，支持课程资源的定向分配与学习进度跟踪。">

    <el-tabs v-model="activeTab" class="detail-tabs">
      <!-- 课程分配信息页签 -->
      <el-tab-pane label="课程分配信息" name="info" lazy>
        <!-- LC_DYNAMIC_START: form_lc_kcfp -->
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
                 class="assign-form" data-lc-type="form" data-lc-table="lc_kcfp"
                 data-lc-desc="课程分配详情表单">
          <!-- 基础信息分组 -->
          <div class="form-group-card">
            <div class="group-title"><i class="el-icon-user"></i> 基础信息</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: options_assign_user -->
                <el-form-item label="用户" prop="title" data-lc-type="options" data-lc-desc="用户选择下拉">
                  <el-select v-model="form.title" filterable placeholder="请选择用户" style="width:100%" @change="handleUserChange">
                    <el-option v-for="u in userOptions" :key="u.id" :label="u.label" :value="u.value" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: options_assign_course -->
                <el-form-item label="课程" prop="course_id" data-lc-type="options" data-lc-desc="课程选择下拉">
                  <el-select v-model="form.course_id" filterable placeholder="请选择课程" style="width:100%" @change="handleCourseChange">
                    <el-option v-for="c in courseOptions" :key="c.id" :label="c.label" :value="c.value" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: options_assign_class -->
                <el-form-item label="培训班" prop="class_id" data-lc-type="options" data-lc-desc="培训班选择下拉">
                  <el-select v-model="form.class_id" filterable clearable placeholder="请选择培训班" style="width:100%">
                    <el-option v-for="t in trainOptions" :key="t.id" :label="t.label" :value="t.value" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: options_assign_type -->
                <el-form-item label="分配方式" prop="assign_type" data-lc-type="options" data-lc-desc="分配方式下拉">
                  <el-select v-model="form.assign_type" placeholder="请选择分配方式" style="width:100%">
                    <el-option label="人工分配" value="人工分配" />
                    <el-option label="学员申请" value="学员申请" />
                    <el-option label="其他" value="其他" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="8">
                <!-- LC_DYNAMIC_START: options_finish_status -->
                <el-form-item label="完成状态" prop="category_id" data-lc-type="options" data-lc-desc="完成状态下拉">
                  <el-select v-model="form.category_id" placeholder="请选择完成状态" style="width:100%">
                    <el-option label="未完成" value="未完成" />
                    <el-option label="已完成" value="已完成" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 学习进度信息分组 -->
          <div class="form-group-card">
            <div class="group-title"><i class="el-icon-data-line"></i> 学习进度信息</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="课程时长(分)" prop="course_duration">
                  <el-input-number v-model="form.course_duration" :min="0" :max="99999" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="已学时长(分)" prop="learned_duration">
                  <el-input-number v-model="form.learned_duration" :min="0" :max="99999" style="width:100%" @change="recalcProgress" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="学习进度(%)" prop="learn_progress">
                  <el-slider v-model="form.learn_progress" :min="0" :max="100" show-input :show-input-controls="false" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="上次学习时间" prop="last_study_time">
                  <el-date-picker v-model="form.last_study_time" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择上次学习时间" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="开始时间" prop="start_time">
                  <el-date-picker v-model="form.start_time" type="date" value-format="YYYY-MM-DD" placeholder="选择开始时间" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="结束时间" prop="end_time">
                  <el-date-picker v-model="form.end_time" type="date" value-format="YYYY-MM-DD" placeholder="选择结束时间" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <!-- 摘要与附件分组 -->
          <div class="form-group-card">
            <div class="group-title"><i class="el-icon-document"></i> 摘要与附件</div>
            <el-form-item label="摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请输入课程分配摘要说明" />
            </el-form-item>
            <el-form-item label="附件" prop="attachment">
              <FileUpload v-model="form.attachment" :limit="5" :file-size="10" />
            </el-form-item>
          </div>

          <!-- 操作按钮 -->
          <div class="form-actions">
            <el-button type="primary" :loading="saving" @click="submitForm">
              <i class="el-icon-check"></i> 保存
            </el-button>
            <el-button @click="resetForm">
              <i class="el-icon-refresh"></i> 重置
            </el-button>
            <el-button @click="goBack">
              <i class="el-icon-back"></i> 返回
            </el-button>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 学习讨论页签 -->
      <el-tab-pane label="学习讨论" name="discuss" lazy>
        <div v-if="activeTab === 'discuss'" class="tab-content">
          <!-- LC_DYNAMIC_START: table_lc_xxtl -->
          <div class="table-toolbar" data-lc-type="list" data-lc-desc="学习讨论操作按钮区">
            <el-button type="primary" size="small" @click="openAddDiscuss">
              <i class="el-icon-plus"></i> 添加讨论
            </el-button>
            <el-button type="success" size="small" @click="openSelectDiscuss">
              <i class="el-icon-folder-add"></i> 选择讨论
            </el-button>
            <el-button type="warning" size="small" :disabled="discussSelection.length !== 1" @click="openEditDiscuss">
              <i class="el-icon-edit"></i> 修改
            </el-button>
            <el-button type="info" size="small" :disabled="discussSelection.length !== 1" @click="openViewDiscuss">
              <i class="el-icon-view"></i> 查看
            </el-button>
            <el-button type="danger" size="small" :disabled="discussSelection.length === 0" @click="handleDeleteDiscuss">
              <i class="el-icon-delete"></i> 删除
            </el-button>
          </div>
          <el-table :data="discussList" border stripe height="420"
                    data-lc-type="table" data-lc-table="lc_xxtl" data-lc-desc="学习讨论关联列表"
                    @selection-change="handleDiscussSelectionChange">
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column prop="title" label="讨论主题" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">
                <el-link type="primary" @click="openViewDiscuss(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="category_id" label="讨论类型" width="110" align="center">
              <template #default="{ row }">
                <el-tag size="small">{{ row.category_id || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="publish_date" label="发布时间" width="160" align="center" />
            <el-table-column prop="is_top" label="是否置顶" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.is_top === true || row.is_top === 1" type="warning" size="small">置顶</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="reply_count" label="回复数" width="80" align="center" />
            <el-table-column prop="like_count" label="点赞数" width="80" align="center" />
          </el-table>
          <el-pagination class="pagination" background layout="total, prev, pager, next, jumper"
                         :total="discussTotal" :page-size="discussPageSize" :current-page="discussPage"
                         @current-change="handleDiscussPageChange" />
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>

      <!-- 学习笔记页签 -->
      <el-tab-pane label="学习笔记" name="note" lazy>
        <div v-if="activeTab === 'note'" class="tab-content">
          <!-- LC_DYNAMIC_START: table_lc_xxbj -->
          <div class="table-toolbar" data-lc-type="list" data-lc-desc="学习笔记操作按钮区">
            <el-button type="primary" size="small" @click="openAddNote">
              <i class="el-icon-plus"></i> 添加笔记
            </el-button>
            <el-button type="success" size="small" @click="openSelectNote">
              <i class="el-icon-folder-add"></i> 选择笔记
            </el-button>
            <el-button type="warning" size="small" :disabled="noteSelection.length !== 1" @click="openEditNote">
              <i class="el-icon-edit"></i> 修改
            </el-button>
            <el-button type="info" size="small" :disabled="noteSelection.length !== 1" @click="openViewNote">
              <i class="el-icon-view"></i> 查看
            </el-button>
            <el-button type="danger" size="small" :disabled="noteSelection.length === 0" @click="handleDeleteNote">
              <i class="el-icon-delete"></i> 删除
            </el-button>
          </div>
          <el-table :data="noteList" border stripe height="420"
                    data-lc-type="table" data-lc-table="lc_xxbj" data-lc-desc="学习笔记关联列表"
                    @selection-change="handleNoteSelectionChange">
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column prop="title" label="笔记标题" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">
                <el-link type="primary" @click="openViewNote(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="summary" label="笔记摘要" min-width="200" show-overflow-tooltip />
            <el-table-column prop="category_id" label="复习状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.category_id === '已复习' ? 'success' : 'info'" size="small">{{ row.category_id || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="is_public" label="是否公开" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.is_public === true || row.is_public === 1" type="success" size="small">公开</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="note_color" label="笔记颜色" width="90" align="center">
              <template #default="{ row }">
                <span v-if="row.note_color" class="color-dot" :style="{ background: row.note_color }"></span>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination class="pagination" background layout="total, prev, pager, next, jumper"
                         :total="noteTotal" :page-size="notePageSize" :current-page="notePage"
                         @current-change="handleNotePageChange" />
          <!-- LC_DYNAMIC_END -->
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 学习讨论 - 添加/修改/查看弹窗 -->
    <el-dialog v-model="discussDialogVisible" :title="discussDialogTitle" width="720px" destroy-on-close
               @close="handleDiscussDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xxtl_dialog -->
      <el-form ref="discussFormRef" :model="discussForm" :rules="discussRules" label-width="110px"
               :disabled="discussDialogMode === 'view'"
               data-lc-type="form" data-lc-table="lc_xxtl" data-lc-desc="学习讨论表单弹窗">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="讨论主题" prop="title">
              <el-input v-model="discussForm.title" placeholder="请输入讨论主题" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="讨论类型" prop="category_id">
              <el-select v-model="discussForm.category_id" placeholder="请选择讨论类型" style="width:100%">
                <el-option label="课程内容讨论" value="课程内容讨论" />
                <el-option label="学习疑问" value="学习疑问" />
                <el-option label="经验分享" value="经验分享" />
                <el-option label="考试答疑" value="考试答疑" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publish_date">
              <el-date-picker v-model="discussForm.publish_date" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择发布时间" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_no">
              <el-input-number v-model="discussForm.sort_no" :min="0" :max="9999" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="内容摘要" prop="summary">
          <el-input v-model="discussForm.summary" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="请输入内容摘要" />
        </el-form-item>
        <el-form-item label="讨论内容" prop="content">
          <Editor v-model="discussForm.content" :min-height="180" placeholder="请输入讨论内容" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="是否置顶" prop="is_top">
              <el-switch v-model="discussForm.is_top" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="是否精华" prop="is_elite">
              <el-switch v-model="discussForm.is_elite" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="是否匿名" prop="is_anonymous">
              <el-switch v-model="discussForm.is_anonymous" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="允许回复" prop="allow_reply">
              <el-switch v-model="discussForm.allow_reply" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="附件" prop="attachment">
          <FileUpload v-model="discussForm.attachment" :limit="3" :file-size="10" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="discussDialogVisible = false">取消</el-button>
        <el-button v-if="discussDialogMode !== 'view'" type="primary" :loading="discussSaving" @click="submitDiscussForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 学习讨论 - 选择弹窗 -->
    <el-dialog v-model="selectDiscussVisible" title="选择学习讨论" width="860px" destroy-on-close
               @close="handleSelectDiscussClose">
      <!-- LC_DYNAMIC_START: table_lc_xxtl_select -->
      <el-table :data="allDiscussList" border stripe height="420" data-lc-type="table" data-lc-table="lc_xxtl"
                data-lc-desc="选择已有学习讨论列表" @selection-change="handleSelectDiscussChange" ref="selectDiscussTableRef">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="title" label="讨论主题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="category_id" label="讨论类型" width="110" align="center" />
        <el-table-column prop="publish_date" label="发布时间" width="160" align="center" />
        <el-table-column prop="reply_count" label="回复数" width="80" align="center" />
        <el-table-column prop="like_count" label="点赞数" width="80" align="center" />
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="selectDiscussVisible = false">取消</el-button>
        <el-button type="primary" :disabled="selectedDiscussRows.length === 0" @click="confirmSelectDiscuss">确定选择</el-button>
      </template>
    </el-dialog>

    <!-- 学习笔记 - 添加/修改/查看弹窗 -->
    <el-dialog v-model="noteDialogVisible" :title="noteDialogTitle" width="720px" destroy-on-close
               @close="handleNoteDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xxbj_dialog -->
      <el-form ref="noteFormRef" :model="noteForm" :rules="noteRules" label-width="110px"
               :disabled="noteDialogMode === 'view'"
               data-lc-type="form" data-lc-table="lc_xxbj" data-lc-desc="学习笔记表单弹窗">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="笔记标题" prop="title">
              <el-input v-model="noteForm.title" placeholder="请输入笔记标题" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复习状态" prop="category_id">
              <el-select v-model="noteForm.category_id" placeholder="请选择复习状态" style="width:100%">
                <el-option label="未复习" value="未复习" />
                <el-option label="已复习" value="已复习" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="笔记摘要" prop="summary">
          <el-input v-model="noteForm.summary" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="请输入笔记摘要" />
        </el-form-item>
        <el-form-item label="详细内容" prop="note_content">
          <Editor v-model="noteForm.note_content" :min-height="180" placeholder="请输入笔记详细内容" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="是否公开" prop="is_public">
              <el-switch v-model="noteForm.is_public" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="笔记颜色" prop="note_color">
              <el-color-picker v-model="noteForm.note_color" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="附件" prop="attachment">
              <FileUpload v-model="noteForm.attachment" :limit="3" :file-size="10" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="noteDialogVisible = false">取消</el-button>
        <el-button v-if="noteDialogMode !== 'view'" type="primary" :loading="noteSaving" @click="submitNoteForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 学习笔记 - 选择弹窗 -->
    <el-dialog v-model="selectNoteVisible" title="选择学习笔记" width="860px" destroy-on-close
               @close="handleSelectNoteClose">
      <!-- LC_DYNAMIC_START: table_lc_xxbj_select -->
      <el-table :data="allNoteList" border stripe height="420" data-lc-type="table" data-lc-table="lc_xxbj"
                data-lc-desc="选择已有学习笔记列表" @selection-change="handleSelectNoteChange" ref="selectNoteTableRef">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="title" label="笔记标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="summary" label="笔记摘要" min-width="200" show-overflow-tooltip />
        <el-table-column prop="category_id" label="复习状态" width="100" align="center" />
        <el-table-column prop="is_public" label="是否公开" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.is_public === true || row.is_public === 1" type="success" size="small">公开</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="selectNoteVisible = false">取消</el-button>
        <el-button type="primary" :disabled="selectedNoteRows.length === 0" @click="confirmSelectNote">确定选择</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileUpload from '@/components/FileUpload';
import Editor from '@/components/Editor';

const route = useRoute();
const router = useRouter();

const tableName = 'lc_kcfp';
const activeTab = ref('info');
const saving = ref(false);

// ============ 课程分配表单 ============
const formRef = ref(null);
const form = reactive({
  id: null,
  title: '',
  course_id: null,
  class_id: null,
  assign_type: '',
  category_id: '',
  course_duration: 0,
  learned_duration: 0,
  learn_progress: 0,
  last_study_time: '',
  start_time: '',
  end_time: '',
  summary: '',
  attachment: '',
  discuss_ids: [],
  note_ids: []
});

const rules = {
  title: [{ required: true, message: '请选择用户', trigger: 'change' }],
  course_id: [{ required: true, message: '请选择课程', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }],
  category_id: [{ required: true, message: '请选择完成状态', trigger: 'change' }]
};

// 模拟下拉选项数据
const userOptions = ref([
  { id: 1, label: '张三', value: '张三' },
  { id: 2, label: '李四', value: '李四' },
  { id: 3, label: '王五', value: '王五' },
  { id: 4, label: '赵六', value: '赵六' },
  { id: 5, label: '孙七', value: '孙七' }
]);

const courseOptions = ref([
  { id: 1, label: 'Vue3 实战教程', value: 1 },
  { id: 2, label: 'Java 从入门到精通', value: 2 },
  { id: 3, label: 'Python 数据分析', value: 3 },
  { id: 4, label: '数据库原理与应用', value: 4 },
  { id: 5, label: '网络安全基础', value: 5 }
]);

const trainOptions = ref([
  { id: 1, label: '2026年春季培训班', value: 1 },
  { id: 2, label: '2026年夏季培训班', value: 2 },
  { id: 3, label: '网络安全专项培训', value: 3 },
  { id: 4, label: '新员工入职培训', value: 4 }
]);

// ============ 学习讨论数据 ============
const discussList = ref([]);
const discussTotal = ref(0);
const discussPage = ref(1);
const discussPageSize = ref(10);
const discussSelection = ref([]);
const discussDialogVisible = ref(false);
const discussDialogMode = ref('add'); // add | edit | view
const discussSaving = ref(false);
const discussFormRef = ref(null);
const discussForm = reactive({
  id: null,
  title: '',
  category_id: '',
  summary: '',
  content: '',
  publish_date: '',
  is_top: false,
  is_elite: false,
  is_anonymous: false,
  allow_reply: true,
  sort_no: 0,
  attachment: '',
  like_count: 0,
  reply_count: 0,
  view_count: 0,
  audit_state: ''
});

const discussRules = {
  title: [{ required: true, message: '请输入讨论主题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择讨论类型', trigger: 'change' }]
};

const selectDiscussVisible = ref(false);
const allDiscussList = ref([]);
const selectedDiscussRows = ref([]);
const selectDiscussTableRef = ref(null);

// ============ 学习笔记数据 ============
const noteList = ref([]);
const noteTotal = ref(0);
const notePage = ref(1);
const notePageSize = ref(10);
const noteSelection = ref([]);
const noteDialogVisible = ref(false);
const noteDialogMode = ref('add'); // add | edit | view
const noteSaving = ref(false);
const noteFormRef = ref(null);
const noteForm = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  note_content: '',
  is_public: false,
  note_color: '#409EFF',
  attachment: ''
});

const noteRules = {
  title: [{ required: true, message: '请输入笔记标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择复习状态', trigger: 'change' }]
};

const selectNoteVisible = ref(false);
const allNoteList = ref([]);
const selectedNoteRows = ref([]);
const selectNoteTableRef = ref(null);

// ============ 计算属性 ============
const discussDialogTitle = computed(() => {
  if (discussDialogMode.value === 'add') return '添加学习讨论';
  if (discussDialogMode.value === 'edit') return '修改学习讨论';
  return '查看学习讨论';
});

const noteDialogTitle = computed(() => {
  if (noteDialogMode.value === 'add') return '添加学习笔记';
  if (noteDialogMode.value === 'edit') return '修改学习笔记';
  return '查看学习笔记';
});

// ============ 方法 ============
const getDetail = async () => {
  const id = route.query.id;
  if (!id) {
    // 模拟详情数据
    Object.assign(form, {
      id: 1,
      title: '张三',
      course_id: 1,
      class_id: 1,
      assign_type: '人工分配',
      category_id: '未完成',
      course_duration: 120,
      learned_duration: 35,
      learn_progress: 29,
      last_study_time: '2026-08-20 14:30:00',
      start_time: '2026-07-01',
      end_time: '2026-09-30',
      summary: '为张三分配Vue3实战教程课程，用于提升前端开发能力。',
      attachment: '',
      discuss_ids: [1, 2, 3],
      note_ids: [1, 2]
    });
    return;
  }

  try {
    // 实际项目中应调用接口
    // const res = await request.get(`/lowCode/data/${tableName}/${id}`);
    // if (res.code === 200) Object.assign(form, res.data);
    // 模拟数据
    Object.assign(form, {
      id: Number(id),
      title: '张三',
      course_id: 1,
      class_id: 1,
      assign_type: '人工分配',
      category_id: '未完成',
      course_duration: 120,
      learned_duration: 35,
      learn_progress: 29,
      last_study_time: '2026-08-20 14:30:00',
      start_time: '2026-07-01',
      end_time: '2026-09-30',
      summary: '为张三分配Vue3实战教程课程，用于提升前端开发能力。',
      attachment: '',
      discuss_ids: [1, 2, 3],
      note_ids: [1, 2]
    });
  } catch (e) {
    ElMessage.error('加载详情失败');
  }
};

const recalcProgress = () => {
  if (form.course_duration > 0 && form.learned_duration >= 0) {
    form.learn_progress = Math.min(100, Math.round((form.learned_duration / form.course_duration) * 100));
    if (form.learn_progress >= 100) {
      form.category_id = '已完成';
    }
  }
};

const handleUserChange = (val) => {
  console.log('选择用户:', val);
};

const handleCourseChange = (val) => {
  // 从课程中自动带出课程时长
  const course = courseOptions.value.find(c => c.value === val);
  if (course) {
    const durations = { 1: 120, 2: 200, 3: 150, 4: 80, 5: 60 };
    form.course_duration = durations[val] || 0;
    if (form.course_duration > 0 && form.learned_duration > 0) {
      recalcProgress();
    }
  }
};

const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (e) {
    ElMessage.warning('请完善必填项');
    return;
  }
  saving.value = true;
  try {
    // 实际项目中应调用接口
    // const res = await request.put(`/lowCode/data/${tableName}`, form);
    // if (res.code === 200) {
    await new Promise(resolve => setTimeout(resolve, 500));
    ElMessage.success('保存成功');
    getDetail();
    // }
  } catch (e) {
    ElMessage.error('保存失败');
  } finally {
    saving.value = false;
  }
};

const resetForm = () => {
  getDetail();
  ElMessage.info('已重置为最近保存的数据');
};

const goBack = () => {
  router.back();
};

// ============ 学习讨论相关方法 ============
const loadDiscussList = async () => {
  // 模拟数据 - 实际项目中调用接口
  // const res = await request.get(`/lowCode/data/lc_xxtl/list`, { params: { page: discussPage.value, pageSize: discussPageSize.value } });
  const mockDiscusses = [
    { id: 1, title: 'Vue3组合式API讨论', category_id: '课程内容讨论', publish_date: '2026-08-15 10:00:00', is_top: true, reply_count: 12, like_count: 35, summary: '关于Vue3组合式API的使用探讨', content: '<p>大家有没有遇到过生命周期钩子的使用问题？</p>', sort_no: 1, is_elite: true, is_anonymous: false, allow_reply: true, view_count: 200, audit_state: '已通过' },
    { id: 2, title: '关于ref和reactive的选择', category_id: '学习疑问', publish_date: '2026-08-16 09:30:00', is_top: false, reply_count: 8, like_count: 22, summary: 'ref和reactive的使用场景', content: '<p>什么时候用ref，什么时候用reactive？</p>', sort_no: 2, is_elite: false, is_anonymous: false, allow_reply: true, view_count: 150, audit_state: '已通过' },
    { id: 3, title: '实战项目经验分享', category_id: '经验分享', publish_date: '2026-08-17 14:00:00', is_top: false, reply_count: 20, like_count: 50, summary: '分享一个完整的Vue3项目经验', content: '<p>分享一下我最近做的项目...</p>', sort_no: 3, is_elite: true, is_anonymous: true, allow_reply: true, view_count: 320, audit_state: '已通过' },
    { id: 4, title: '期末考试重点答疑', category_id: '考试答疑', publish_date: '2026-08-18 16:20:00', is_top: false, reply_count: 15, like_count: 28, summary: '期末考试复习答疑', content: '<p>有哪些重点需要复习？</p>', sort_no: 4, is_elite: false, is_anonymous: false, allow_reply: true, view_count: 180, audit_state: '已通过' },
    { id: 5, title: '组件通信方式总结', category_id: '课程内容讨论', publish_date: '2026-08-19 11:45:00', is_top: false, reply_count: 6, like_count: 15, summary: '组件通信方式总结', content: '<p>props、emit、provide/inject等</p>', sort_no: 5, is_elite: false, is_anonymous: false, allow_reply: true, view_count: 100, audit_state: '待审核' }
  ];
  const filtered = mockDiscusses.filter(d => form.discuss_ids.includes(d.id));
  discussTotal.value = filtered.length;
  const start = (discussPage.value - 1) * discussPageSize.value;
  discussList.value = filtered.slice(start, start + discussPageSize.value);
};

const handleDiscussSelectionChange = (selection) => {
  discussSelection.value = selection;
};

const handleDiscussPageChange = (page) => {
  discussPage.value = page;
  loadDiscussList();
};

const openAddDiscuss = () => {
  discussDialogMode.value = 'add';
  Object.assign(discussForm, {
    id: null,
    title: '',
    category_id: '',
    summary: '',
    content: '',
    publish_date: new Date().toISOString().slice(0, 19).replace('T', ' '),
    is_top: false,
    is_elite: false,
    is_anonymous: false,
    allow_reply: true,
    sort_no: 0,
    attachment: '',
    like_count: 0,
    reply_count: 0,
    view_count: 0,
    audit_state: ''
  });
  discussDialogVisible.value = true;
};

const openEditDiscuss = (row) => {
  const target = row || discussSelection.value[0];
  if (!target) {
    ElMessage.warning('请先选择一条讨论数据');
    return;
  }
  discussDialogMode.value = 'edit';
  Object.assign(discussForm, JSON.parse(JSON.stringify(target)));
  discussDialogVisible.value = true;
};

const openViewDiscuss = (row) => {
  const target = row || discussSelection.value[0];
  if (!target) {
    ElMessage.warning('请先选择一条讨论数据');
    return;
  }
  discussDialogMode.value = 'view';
  Object.assign(discussForm, JSON.parse(JSON.stringify(target)));
  discussDialogVisible.value = true;
};

const submitDiscussForm = async () => {
  if (!discussFormRef.value) return;
  try {
    await discussFormRef.value.validate();
  } catch (e) {
    ElMessage.warning('请完善必填项');
    return;
  }
  discussSaving.value = true;
  try {
    await new Promise(resolve => setTimeout(resolve, 400));
    if (discussDialogMode.value === 'add') {
      // 模拟新增，获取新ID
      const newId = Math.max(...discussList.value.map(d => d.id), 0) + 1;
      discussForm.id = newId;
      if (!form.discuss_ids.includes(newId)) {
        form.discuss_ids.push(newId);
      }
      // 更新讨论列表
      discussList.value.push(JSON.parse(JSON.stringify(discussForm)));
      discussTotal.value = form.discuss_ids.length;
      ElMessage.success('添加讨论成功');
    } else {
      ElMessage.success('修改讨论成功');
    }
    discussDialogVisible.value = false;
    loadDiscussList();
  } catch (e) {
    ElMessage.error('操作失败');
  } finally {
    discussSaving.value = false;
  }
};

const handleDiscussDialogClose = () => {
  loadDiscussList();
  if (discussFormRef.value) {
    discussFormRef.value.clearValidate();
  }
};

const openSelectDiscuss = () => {
  // 模拟所有讨论数据
  allDiscussList.value = [
    { id: 1, title: 'Vue3组合式API讨论', category_id: '课程内容讨论', publish_date: '2026-08-15 10:00:00', reply_count: 12, like_count: 35 },
    { id: 2, title: '关于ref和reactive的选择', category_id: '学习疑问', publish_date: '2026-08-16 09:30:00', reply_count: 8, like_count: 22 },
    { id: 3, title: '实战项目经验分享', category_id: '经验分享', publish_date: '2026-08-17 14:00:00', reply_count: 20, like_count: 50 },
    { id: 4, title: '期末考试重点答疑', category_id: '考试答疑', publish_date: '2026-08-18 16:20:00', reply_count: 15, like_count: 28 },
    { id: 5, title: '组件通信方式总结', category_id: '课程内容讨论', publish_date: '2026-08-19 11:45:00', reply_count: 6, like_count: 15 },
    { id: 6, title: 'TypeScript与Vue3', category_id: '课程内容讨论', publish_date: '2026-08-20 08:00:00', reply_count: 10, like_count: 18 },
    { id: 7, title: 'Pinia状态管理', category_id: '学习疑问', publish_date: '2026-08-21 10:30:00', reply_count: 5, like_count: 12 }
  ];
  selectedDiscussRows.value = [];
  selectDiscussVisible.value = true;
};

const handleSelectDiscussChange = (selection) => {
  selectedDiscussRows.value = selection;
};

const confirmSelectDiscuss = () => {
  const newIds = selectedDiscussRows.value.map(r => r.id);
  let added = 0;
  newIds.forEach(id => {
    if (!form.discuss_ids.includes(id)) {
      form.discuss_ids.push(id);
      added++;
    }
  });
  ElMessage.success(`成功添加 ${added} 条讨论关联`);
  selectDiscussVisible.value = false;
  loadDiscussList();
};

const handleSelectDiscussClose = () => {
  loadDiscussList();
};

const handleDeleteDiscuss = async () => {
  if (discussSelection.value.length === 0) {
    ElMessage.warning('请先选择要删除的讨论');
    return;
  }
  try {
    await ElMessageBox.confirm('确认移除所选讨论与当前课程分配的关联吗？不会删除原始讨论数据。', '提示', { type: 'warning' });
    const idsToRemove = discussSelection.value.map(r => r.id);
    form.discuss_ids = form.discuss_ids.filter(id => !idsToRemove.includes(id));
    ElMessage.success('移除关联成功');
    loadDiscussList();
  } catch (e) {
    // 用户取消
  }
};

// ============ 学习笔记相关方法 ============
const loadNoteList = async () => {
  const mockNotes = [
    { id: 1, title: 'Vue3响应式原理笔记', summary: '记录Vue3响应式系统的核心原理', category_id: '已复习', is_public: true, note_color: '#409EFF', note_content: '<p>Vue3使用Proxy实现响应式...</p>', attachment: '' },
    { id: 2, title: '组合式API学习要点', summary: '组合式API的使用技巧', category_id: '未复习', is_public: false, note_color: '#F56C6C', note_content: '<p>setup函数中...</p>', attachment: '' },
    { id: 3, title: '组件生命周期总结', summary: '生命周期钩子函数总结', category_id: '已复习', is_public: true, note_color: '#67C23A', note_content: '<p>onMounted、onUnmounted等...</p>', attachment: '' },
    { id: 4, title: '路由守卫学习笔记', summary: 'Vue Router导航守卫', category_id: '未复习', is_public: false, note_color: '#E6A23C', note_content: '<p>全局守卫、路由守卫...</p>', attachment: '' },
    { id: 5, title: 'Pinia核心概念', summary: 'Pinia状态管理核心概念', category_id: '已复习', is_public: true, note_color: '#909399', note_content: '<p>store、state、actions...</p>', attachment: '' }
  ];
  const filtered = mockNotes.filter(n => form.note_ids.includes(n.id));
  noteTotal.value = filtered.length;
  const start = (notePage.value - 1) * notePageSize.value;
  noteList.value = filtered.slice(start, start + notePageSize.value);
};

const handleNoteSelectionChange = (selection) => {
  noteSelection.value = selection;
};

const handleNotePageChange = (page) => {
  notePage.value = page;
  loadNoteList();
};

const openAddNote = () => {
  noteDialogMode.value = 'add';
  Object.assign(noteForm, {
    id: null,
    title: '',
    summary: '',
    category_id: '未复习',
    note_content: '',
    is_public: false,
    note_color: '#409EFF',
    attachment: ''
  });
  noteDialogVisible.value = true;
};

const openEditNote = (row) => {
  const target = row || noteSelection.value[0];
  if (!target) {
    ElMessage.warning('请先选择一条笔记数据');
    return;
  }
  noteDialogMode.value = 'edit';
  Object.assign(noteForm, JSON.parse(JSON.stringify(target)));
  noteDialogVisible.value = true;
};

const openViewNote = (row) => {
  const target = row || noteSelection.value[0];
  if (!target) {
    ElMessage.warning('请先选择一条笔记数据');
    return;
  }
  noteDialogMode.value = 'view';
  Object.assign(noteForm, JSON.parse(JSON.stringify(target)));
  noteDialogVisible.value = true;
};

const submitNoteForm = async () => {
  if (!noteFormRef.value) return;
  try {
    await noteFormRef.value.validate();
  } catch (e) {
    ElMessage.warning('请完善必填项');
    return;
  }
  noteSaving.value = true;
  try {
    await new Promise(resolve => setTimeout(resolve, 400));
    if (noteDialogMode.value === 'add') {
      const newId = Math.max(...noteList.value.map(n => n.id), 0) + 1;
      noteForm.id = newId;
      if (!form.note_ids.includes(newId)) {
        form.note_ids.push(newId);
      }
      noteList.value.push(JSON.parse(JSON.stringify(noteForm)));
      noteTotal.value = form.note_ids.length;
      ElMessage.success('添加笔记成功');
    } else {
      ElMessage.success('修改笔记成功');
    }
    noteDialogVisible.value = false;
    loadNoteList();
  } catch (e) {
    ElMessage.error('操作失败');
  } finally {
    noteSaving.value = false;
  }
};

const handleNoteDialogClose = () => {
  loadNoteList();
  if (noteFormRef.value) {
    noteFormRef.value.clearValidate();
  }
};

const openSelectNote = () => {
  allNoteList.value = [
    { id: 1, title: 'Vue3响应式原理笔记', summary: '记录Vue3响应式系统的核心原理', category_id: '已复习', is_public: true },
    { id: 2, title: '组合式API学习要点', summary: '组合式API的使用技巧', category_id: '未复习', is_public: false },
    { id: 3, title: '组件生命周期总结', summary: '生命周期钩子函数总结', category_id: '已复习', is_public: true },
    { id: 4, title: '路由守卫学习笔记', summary: 'Vue Router导航守卫', category_id: '未复习', is_public: false },
    { id: 5, title: 'Pinia核心概念', summary: 'Pinia状态管理核心概念', category_id: '已复习', is_public: true },
    { id: 6, title: 'TypeScript类型体操', summary: 'TS高级类型学习', category_id: '未复习', is_public: false },
    { id: 7, title: 'CSS布局技巧', summary: '常用CSS布局方法', category_id: '已复习', is_public: true }
  ];
  selectedNoteRows.value = [];
  selectNoteVisible.value = true;
};

const handleSelectNoteChange = (selection) => {
  selectedNoteRows.value = selection;
};

const confirmSelectNote = () => {
  const newIds = selectedNoteRows.value.map(r => r.id);
  let added = 0;
  newIds.forEach(id => {
    if (!form.note_ids.includes(id)) {
      form.note_ids.push(id);
      added++;
    }
  });
  ElMessage.success(`成功添加 ${added} 条笔记关联`);
  selectNoteVisible.value = false;
  loadNoteList();
};

const handleSelectNoteClose = () => {
  loadNoteList();
};

const handleDeleteNote = async () => {
  if (noteSelection.value.length === 0) {
    ElMessage.warning('请先选择要删除的笔记');
    return;
  }
  try {
    await ElMessageBox.confirm('确认移除所选笔记与当前课程分配的关联吗？不会删除原始笔记数据。', '提示', { type: 'warning' });
    const idsToRemove = noteSelection.value.map(r => r.id);
    form.note_ids = form.note_ids.filter(id => !idsToRemove.includes(id));
    ElMessage.success('移除关联成功');
    loadNoteList();
  } catch (e) {
    // 用户取消
  }
};

// ============ 生命周期 ============
onMounted(() => {
  getDetail();
  nextTick(() => {
    loadDiscussList();
    loadNoteList();
  });
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.detail-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 8px 16px 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.assign-form {
  padding: 16px 8px;
}

.form-group-card {
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 16px 16px 4px;
  margin-bottom: 20px;
}

.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 2px solid #409EFF;
  display: flex;
  align-items: center;
  gap: 6px;
}

.group-title i {
  color: #409EFF;
}

.form-actions {
  padding: 16px 0 8px;
  text-align: center;
  border-top: 1px dashed #dcdfe6;
}

.tab-content {
  padding: 12px 0;
}

.table-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.pagination {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.color-dot {
  display: inline-block;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  vertical-align: middle;
}

:deep(.el-tabs__header) {
  margin-bottom: 8px;
}

:deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 500;
}

:deep(.el-table) {
  scrollbar-width: thin;
}

:deep(.el-table .el-table__body-wrapper) {
  scrollbar-width: thin;
}

@media (max-width: 1200px) {
  .form-group-card .el-col {
    flex: 0 0 50%;
    max-width: 50%;
  }
}

@media (max-width: 768px) {
  .form-group-card .el-col {
    flex: 0 0 100%;
    max-width: 100%;
  }
}
</style>