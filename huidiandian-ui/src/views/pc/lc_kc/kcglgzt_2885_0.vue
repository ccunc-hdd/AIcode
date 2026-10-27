<template>
  <div class="kc-workbench">
    <title>课程管理工作台 - 在线学习考试系统</title>
    <meta name="keywords" content="课程管理,课程章节,课程分配,章节分配,课程申请,学习讨论,学习笔记" />
    <meta name="description" content="课程管理工作台面向课程管理员，围绕单条课程聚合课程基本信息、课程章节、学习讨论、学习笔记与结业考试数据，支持AI智能生成、章节编排与讨论回复建议，实现课程全流程闭环管理。" />

    <div class="wb-body">
      <!-- ==================== 左栏：主工作区 ==================== -->
      <section class="wb-left">
        <el-tabs v-model="leftTab" class="wb-tabs">
          <!-- ============ 1. 课程概览 ============ -->
          <el-tab-pane label="课程概览" name="overview">
            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-graduation-cap"></i><span>课程基本信息</span>
                <div class="blk-actions">
                  <el-button size="small" type="primary" @click="openAi('courseDetail')">
                    <i class="fa-solid fa-wand-magic-sparkles"></i>&nbsp;AI生成课程详情
                  </el-button>
                  <el-button size="small" @click="handleSaveDraft">保存草稿</el-button>
                  <el-button size="small" type="warning" @click="handleSubmitAudit">提交审核</el-button>
                  <el-button size="small" type="success" @click="handleOnline">上架</el-button>
                  <el-button size="small" plain @click="handleOffline">下架</el-button>
                  <el-button size="small" type="danger" plain @click="handleLogicDelete">逻辑删除</el-button>
                </div>
              </div>
              <div class="blk-body">
                <!-- LC_DYNAMIC_START: form_lc_kc -->
                <el-form
                  ref="courseFormRef"
                  :model="courseForm"
                  :rules="courseRules"
                  label-width="92px"
                  class="kc-form"
                  data-lc-type="form"
                  data-lc-table="lc_kc"
                  data-lc-desc="课程管理基本信息保存表单"
                >
                  <el-row :gutter="14">
                    <el-col :span="12">
                      <el-form-item label="课程名称" prop="title">
                        <el-input v-model="courseForm.title" placeholder="请输入课程名称" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="课程编号" prop="course_no">
                        <el-input v-model="courseForm.course_no" placeholder="请输入课程编号" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="课程分类" prop="category_id">
                        <!-- LC_DYNAMIC_START: tree_lc_kc_category_id -->
                        <el-tree-select
                          v-model="courseForm.category_id"
                          :data="categoryTree"
                          :props="{ label: 'name', value: 'id', children: 'children' }"
                          check-strictly
                          :render-after-expand="false"
                          placeholder="请选择课程分类"
                          style="width:100%"
                          data-lc-type="tree"
                          data-lc-category-type="lc_kc_category_id"
                          data-lc-desc="课程分类树"
                        />
                        <!-- LC_DYNAMIC_END -->
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="课程时长" prop="duration">
                        <el-input-number v-model="courseForm.duration" :min="0" :max="9999" controls-position="right" style="width:100%" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="收费方式" prop="charge_type">
                        <el-select
                          v-model="courseForm.charge_type"
                          placeholder="请选择收费方式"
                          style="width:100%"
                          data-lc-type="options"
                          data-lc-desc="收费方式选项"
                        >
                          <el-option v-for="it in chargeTypeOptions" :key="it.id" :label="it.name" :value="it.id" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="价格" prop="price">
                        <el-input-number v-model="courseForm.price" :min="0" :precision="2" controls-position="right" style="width:100%" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="讲师" prop="teacher">
                        <el-input v-model="courseForm.teacher" placeholder="请输入讲师" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="负责人" prop="principal">
                        <el-input v-model="courseForm.principal" placeholder="请输入负责人" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="是否公开" prop="is_pub">
                        <el-switch v-model="courseForm.is_pub" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="排序值" prop="sort">
                        <el-input-number v-model="courseForm.sort" :min="0" controls-position="right" style="width:100%" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="状态" prop="status">
                        <el-select
                          v-model="courseForm.status"
                          placeholder="请选择状态"
                          style="width:100%"
                          data-lc-type="options"
                          data-lc-desc="课程状态选项"
                        >
                          <el-option v-for="it in statusOptions" :key="it.id" :label="it.name" :value="it.id" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="审核状态" prop="audit_state">
                        <el-select
                          v-model="courseForm.audit_state"
                          placeholder="请选择审核状态"
                          style="width:100%"
                          data-lc-type="options"
                          data-lc-desc="课程审核状态选项"
                        >
                          <el-option v-for="it in auditStateOptions" :key="it.id" :label="it.name" :value="it.id" />
                        </el-select>
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="热度评分" prop="hot_score">
                        <el-rate v-model="courseForm.hot_score" :max="5" allow-half show-score />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="难度等级" prop="diff_level">
                        <el-slider v-model="courseForm.diff_level" :min="1" :max="5" :step="1" show-stops />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="有效期起" prop="valid_start">
                        <el-date-picker v-model="courseForm.valid_start" type="date" value-format="YYYY-MM-DD" placeholder="选择开始日期" style="width:100%" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="有效期止" prop="valid_end">
                        <el-date-picker v-model="courseForm.valid_end" type="date" value-format="YYYY-MM-DD" placeholder="选择结束日期" style="width:100%" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="24">
                      <el-form-item label="封面图" prop="cover">
                        <div class="cover-row">
                          <el-input v-model="courseForm.cover" placeholder="请输入封面图地址" />
                          <img class="cover-preview" :src="courseForm.cover" alt="课程封面" />
                        </div>
                      </el-form-item>
                    </el-col>

                    <el-col :span="24">
                      <el-form-item label="附件" prop="attachment">
                        <el-input v-model="courseForm.attachment" placeholder="请输入附件地址（如 https://example.com/xxx.pdf）" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="24">
                      <el-form-item label="学习目标" prop="summary">
                        <el-input v-model="courseForm.summary" type="textarea" :rows="3" placeholder="请输入学习目标" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="24">
                      <el-form-item label="课程详情" prop="detail">
                        <el-input v-model="courseForm.detail" type="textarea" :rows="4" placeholder="请输入课程详情" />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="课程章节" prop="chapter_ids">
                        <!-- LC_DYNAMIC_START: relate_lc_kc_chapter_ids -->
                        <el-select
                          v-model="courseForm.chapter_ids"
                          multiple
                          collapse-tags
                          collapse-tags-tooltip
                          placeholder="请选择课程章节"
                          style="width:100%"
                          data-lc-type="relate"
                          data-lc-table="lc_zj"
                          data-lc-desc="课程章节关联选择"
                        >
                          <el-option v-for="it in chapterList" :key="it.id" :label="it.title" :value="it.id" />
                        </el-select>
                        <!-- LC_DYNAMIC_END -->
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="结业考试" prop="kcgl_id">
                        <!-- LC_DYNAMIC_START: relate_lc_kc_kcgl_id -->
                        <el-select
                          v-model="courseForm.kcgl_id"
                          clearable
                          placeholder="请选择结业考试考场"
                          style="width:100%"
                          data-lc-type="relate"
                          data-lc-table="lc_kcgl"
                          data-lc-desc="结业考试考场关联选择"
                        >
                          <el-option v-for="it in examList" :key="it.id" :label="it.title" :value="it.id" />
                        </el-select>
                        <!-- LC_DYNAMIC_END -->
                      </el-form-item>
                    </el-col>
                  </el-row>
                </el-form>
                <!-- LC_DYNAMIC_END -->
              </div>
            </div>
          </el-tab-pane>

          <!-- ============ 2. 章节管理 ============ -->
          <el-tab-pane label="章节管理" name="chapter">
            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-list-ol"></i><span>课程章节列表</span>
                <div class="blk-actions">
                  <el-button size="small" type="primary" @click="openAi('chapterArrange')">
                    <i class="fa-solid fa-wand-magic-sparkles"></i>&nbsp;AI编排章节
                  </el-button>
                  <el-button size="small" type="success" plain @click="handleChapterAdd">新增章节</el-button>
                  <el-button size="small" type="danger" plain :disabled="!chapterSelection.length" @click="handleChapterBatchDelete">批量删除</el-button>
                  <el-button size="small" plain @click="handleExport('lc_zj')">导出</el-button>
                </div>
              </div>
              <div class="blk-body">
                <!-- LC_DYNAMIC_START: table_lc_zj -->
                <el-table
                  :data="chapterList"
                  border
                  stripe
                  max-height="480"
                  @selection-change="onChapterSelectionChange"
                  data-lc-type="table"
                  data-lc-table="lc_zj"
                  data-lc-desc="课程章节列表"
                >
                  <el-table-column type="selection" width="44" />
                  <el-table-column prop="title" label="章节标题" min-width="180" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link type="primary" :underline="false" @click="handleLink('章节详情', scope.row.id)">{{ scope.row.title }}</el-link>
                    </template>
                  </el-table-column>
                  <el-table-column prop="code" label="章节编码" width="110" />
                  <el-table-column prop="category_id" label="章节类型" width="100">
                    <template #default="scope">{{ chapterTypeLabel(scope.row.category_id) }}</template>
                  </el-table-column>
                  <el-table-column prop="chapter_level" label="章节层级" width="96">
                    <template #default="scope">{{ optionLabel(chapterLevelOptions, scope.row.chapter_level) }}</template>
                  </el-table-column>
                  <el-table-column prop="sort_num" label="排序号" width="80" />
                  <el-table-column prop="publish_state" label="发布状态" width="100">
                    <template #default="scope">
                      <el-tag :type="scope.row.publish_state === '1' ? 'success' : scope.row.publish_state === '2' ? 'info' : 'warning'" size="small">
                        {{ optionLabel(publishStateOptions, scope.row.publish_state) }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="is_free" label="是否免费" width="90">
                    <template #default="scope">
                      <el-tag :type="scope.row.is_free ? 'success' : 'info'" size="small">{{ scope.row.is_free ? '免费' : '收费' }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="preview_duration" label="试看时长" width="90" />
                  <el-table-column prop="zjsj" label="章节时长" width="90" />
                  <el-table-column prop="attachment" label="学习文件" width="110" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link v-if="scope.row.attachment" type="primary" :underline="false" @click="handleLink('文件预览', scope.row.attachment)">预览</el-link>
                      <span v-else>-</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="video_upload" label="视频文件" width="110" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link v-if="scope.row.video_upload" type="primary" :underline="false" @click="handleLink('视频预览', scope.row.video_upload)">预览</el-link>
                      <span v-else>-</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="audio_upload" label="音频文件" width="110" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link v-if="scope.row.audio_upload" type="primary" :underline="false" @click="handleLink('音频预览', scope.row.audio_upload)">预览</el-link>
                      <span v-else>-</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="external_link" label="外部链接" width="110" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link v-if="scope.row.external_link" type="primary" :underline="false" @click="handleOpenUrl(scope.row.external_link)">打开</el-link>
                      <span v-else>-</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="reference" label="参考资料" width="120" show-overflow-tooltip />
                  <el-table-column label="操作" width="200" fixed="right">
                    <template #default="scope">
                      <el-button link type="primary" size="small" @click="handleChapterEdit(scope.row)">编辑</el-button>
                      <el-button link type="success" size="small" @click="handleChapterPublish(scope.row)">发布</el-button>
                      <el-button link type="warning" size="small" @click="handleChapterOffline(scope.row)">下架</el-button>
                      <el-button link type="danger" size="small" @click="handleChapterDelete(scope.row)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <!-- LC_DYNAMIC_END -->
              </div>
            </div>
          </el-tab-pane>

          <!-- ============ 3. 讨论笔记 ============ -->
          <el-tab-pane label="讨论笔记" name="discuss">
            <el-tabs v-model="discussSubTab" class="sub-tabs">
              <el-tab-pane label="学习讨论" name="discussTab">
                <div class="blk">
                  <div class="blk-head">
                    <i class="fa-solid fa-comments"></i><span>学习讨论列表</span>
                    <div class="blk-actions">
                      <el-button size="small" type="primary" @click="openAi('replySuggest')">
                        <i class="fa-solid fa-wand-magic-sparkles"></i>&nbsp;AI回复建议
                      </el-button>
                      <el-button size="small" plain @click="handleExport('lc_xxtl')">导出</el-button>
                    </div>
                  </div>
                  <div class="blk-body">
                    <!-- LC_DYNAMIC_START: table_lc_xxtl -->
                    <el-table
                      :data="discussList"
                      border
                      stripe
                      max-height="440"
                      data-lc-type="table"
                      data-lc-table="lc_xxtl"
                      data-lc-desc="学习讨论列表"
                    >
                      <el-table-column prop="title" label="讨论主题" min-width="180" show-overflow-tooltip>
                        <template #default="scope">
                          <el-link type="primary" :underline="false" @click="handleLink('学习讨论详情', scope.row.id)">{{ scope.row.title }}</el-link>
                        </template>
                      </el-table-column>
                      <el-table-column prop="summary" label="内容摘要" min-width="180" show-overflow-tooltip />
                      <el-table-column prop="category_id" label="讨论类型" width="100">
                        <template #default="scope">{{ optionLabel(discussTypeOptions, scope.row.category_id) }}</template>
                      </el-table-column>
                      <el-table-column prop="publish_date" label="发布时间" width="120" />
                      <el-table-column prop="is_top" label="置顶" width="70">
                        <template #default="scope">
                          <el-tag v-if="scope.row.is_top" type="danger" size="small">置顶</el-tag>
                          <span v-else>-</span>
                        </template>
                      </el-table-column>
                      <el-table-column prop="is_elite" label="精华" width="70">
                        <template #default="scope">
                          <el-tag v-if="scope.row.is_elite" type="warning" size="small">精华</el-tag>
                          <span v-else>-</span>
                        </template>
                      </el-table-column>
                      <el-table-column prop="is_anonymous" label="匿名" width="70">
                        <template #default="scope">{{ scope.row.is_anonymous ? '是' : '否' }}</template>
                      </el-table-column>
                      <el-table-column prop="allow_reply" label="允许回复" width="90">
                        <template #default="scope">{{ scope.row.allow_reply ? '允许' : '禁止' }}</template>
                      </el-table-column>
                      <el-table-column prop="like_count" label="点赞数" width="80" />
                      <el-table-column prop="reply_count" label="回复数" width="80" />
                      <el-table-column prop="view_count" label="浏览数" width="80" />
                      <el-table-column prop="audit_state" label="审核状态" width="100">
                        <template #default="scope">
                          <el-tag :type="auditTagType(scope.row.audit_state)" size="small">{{ optionLabel(auditStateOptions, scope.row.audit_state) }}</el-tag>
                        </template>
                      </el-table-column>
                      <el-table-column label="操作" width="240" fixed="right">
                        <template #default="scope">
                          <el-button link type="primary" size="small" @click="handleDiscussTop(scope.row)">置顶</el-button>
                          <el-button link type="warning" size="small" @click="handleDiscussElite(scope.row)">加精</el-button>
                          <el-button link type="success" size="small" @click="handleDiscussAudit(scope.row)">审核</el-button>
                          <el-button link type="info" size="small" @click="handleDiscussReply(scope.row)">回复</el-button>
                          <el-button link type="danger" size="small" @click="handleDiscussDelete(scope.row)">删除</el-button>
                        </template>
                      </el-table-column>
                    </el-table>
                    <!-- LC_DYNAMIC_END -->
                  </div>
                </div>
                <div class="blk">
                  <div class="blk-head">
                    <i class="fa-solid fa-reply"></i><span>回复内容编辑</span>
                  </div>
                  <div class="blk-body">
                    <el-input v-model="replyText" type="textarea" :rows="3" placeholder="请输入回复内容，可使用右上角 AI 回复建议自动填充" />
                    <div class="reply-actions">
                      <el-button size="small" type="primary" @click="handleSubmitReply">提交回复</el-button>
                    </div>
                  </div>
                </div>
              </el-tab-pane>

              <el-tab-pane label="学习笔记" name="noteTab">
                <div class="blk">
                  <div class="blk-head">
                    <i class="fa-solid fa-book-open"></i><span>学习笔记列表</span>
                    <div class="blk-actions">
                      <el-button size="small" plain @click="handleExport('lc_xxbj')">导出</el-button>
                    </div>
                  </div>
                  <div class="blk-body">
                    <!-- LC_DYNAMIC_START: table_lc_xxbj -->
                    <el-table
                      :data="noteList"
                      border
                      stripe
                      max-height="480"
                      data-lc-type="table"
                      data-lc-table="lc_xxbj"
                      data-lc-desc="学习笔记列表"
                    >
                      <el-table-column prop="title" label="笔记标题" min-width="180" show-overflow-tooltip>
                        <template #default="scope">
                          <el-link type="primary" :underline="false" @click="handleLink('学习笔记详情', scope.row.id)">{{ scope.row.title }}</el-link>
                        </template>
                      </el-table-column>
                      <el-table-column prop="summary" label="笔记摘要" min-width="200" show-overflow-tooltip />
                      <el-table-column prop="category_id" label="复习状态" width="110">
                        <template #default="scope">{{ optionLabel(reviewStateOptions, scope.row.category_id) }}</template>
                      </el-table-column>
                      <el-table-column prop="is_public" label="是否公开" width="100">
                        <template #default="scope">
                          <el-tag :type="scope.row.is_public ? 'success' : 'info'" size="small">{{ scope.row.is_public ? '公开' : '私密' }}</el-tag>
                        </template>
                      </el-table-column>
                      <el-table-column prop="note_color" label="笔记颜色" width="110">
                        <template #default="scope">
                          <span class="color-dot" :style="{ background: scope.row.note_color }"></span>
                          <span class="color-text">{{ scope.row.note_color }}</span>
                        </template>
                      </el-table-column>
                      <el-table-column prop="note_content" label="详细内容" min-width="220" show-overflow-tooltip />
                      <el-table-column label="操作" width="160" fixed="right">
                        <template #default="scope">
                          <el-button link type="primary" size="small" @click="handleNoteView(scope.row)">查看</el-button>
                          <el-button link type="warning" size="small" @click="handleNoteTogglePublic(scope.row)">公开状态调整</el-button>
                        </template>
                      </el-table-column>
                    </el-table>
                    <!-- LC_DYNAMIC_END -->
                  </div>
                </div>
              </el-tab-pane>
            </el-tabs>
          </el-tab-pane>

          <!-- ============ 4. 结业考试 ============ -->
          <el-tab-pane label="结业考试" name="exam">
            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-file-pen"></i><span>结业考试关联考场</span>
                <div class="blk-actions">
                  <el-button size="small" type="success" plain @click="handleExamRelate">关联考场</el-button>
                  <el-button size="small" plain @click="handleExamGoto">跳转考场管理</el-button>
                  <el-button size="small" type="primary" plain @click="handleExamStat">成绩统计</el-button>
                </div>
              </div>
              <div class="blk-body">
                <!-- LC_DYNAMIC_START: table_lc_kcgl -->
                <el-table
                  :data="examList"
                  border
                  stripe
                  max-height="440"
                  data-lc-type="table"
                  data-lc-table="lc_kcgl"
                  data-lc-desc="结业考试关联考场列表"
                >
                  <el-table-column prop="title" label="考场名称" min-width="180" show-overflow-tooltip>
                    <template #default="scope">
                      <el-link type="primary" :underline="false" @click="handleLink('考场详情', scope.row.id)">{{ scope.row.title }}</el-link>
                    </template>
                  </el-table-column>
                  <el-table-column prop="kcbh" label="考场编号" width="130" />
                  <el-table-column prop="kssj" label="开始时间" width="150" />
                  <el-table-column prop="jssj" label="结束时间" width="150" />
                  <el-table-column prop="kssc" label="考试时长(分)" width="120" />
                  <el-table-column prop="jgfz" label="及格分数" width="100" />
                  <el-table-column prop="zgfz" label="总分" width="90" />
                  <el-table-column prop="cjcs" label="参考次数" width="100" />
                  <el-table-column prop="sfqy" label="考试状态" width="100">
                    <template #default="scope">
                      <el-tag :type="scope.row.sfqy ? 'success' : 'info'" size="small">{{ scope.row.sfqy ? '启用' : '停用' }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="关联课程" min-width="160" show-overflow-tooltip>
                    <template #default>
                      <el-link type="primary" :underline="false" @click="handleLink('课程详情', courseForm.id)">{{ courseForm.title }}</el-link>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="150" fixed="right">
                    <template #default="scope">
                      <el-button link type="primary" size="small" @click="handleLink('考场详情', scope.row.id)">查看</el-button>
                      <el-button link type="danger" size="small" @click="handleExamUnrelate(scope.row)">取消关联</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <!-- LC_DYNAMIC_END -->
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </section>

      <!-- ==================== 右栏：辅助工作区 ==================== -->
      <aside class="wb-right">
        <el-tabs v-model="rightTab" class="wb-tabs">
          <!-- ============ 1. 智能助手 ============ -->
          <el-tab-pane label="智能助手" name="assistant">
            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-robot"></i><span>AI 能力入口</span>
              </div>
              <div class="blk-body">
                <div class="ai-entry-grid">
                  <div class="ai-entry" @click="openAi('courseDetail')">
                    <i class="fa-solid fa-file-lines"></i><span>课程详情生成</span>
                  </div>
                  <div class="ai-entry" @click="openAi('chapterArrange')">
                    <i class="fa-solid fa-list-check"></i><span>章节编排</span>
                  </div>
                  <div class="ai-entry" @click="openAi('assignRecommend')">
                    <i class="fa-solid fa-user-group"></i><span>分配推荐</span>
                  </div>
                  <div class="ai-entry" @click="openAi('applyAudit')">
                    <i class="fa-solid fa-shield-halved"></i><span>审核辅助</span>
                  </div>
                  <div class="ai-entry" @click="openAi('replySuggest')">
                    <i class="fa-solid fa-comment-dots"></i><span>讨论回复</span>
                  </div>
                </div>
              </div>
            </div>
            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-clock-rotate-left"></i><span>最近对话记录</span>
              </div>
              <div class="blk-body">
                <!-- LC_DYNAMIC_START: list_ai_history -->
                <div class="ai-history">
                  <div v-for="it in aiHistory" :key="it.id" class="ai-history-item">
                    <i class="fa-solid fa-comment"></i>
                    <div class="ai-history-main">
                      <div class="ai-history-title">{{ it.title }}</div>
                      <div class="ai-history-time">{{ it.time }}</div>
                    </div>
                  </div>
                </div>
                <!-- LC_DYNAMIC_END -->
              </div>
            </div>
          </el-tab-pane>

          <!-- ============ 2. 数据统计 ============ -->
          <el-tab-pane label="数据统计" name="stats">
            <!-- LC_DYNAMIC_START: stats_kc_metrics -->
            <div class="stat-grid" data-lc-type="metrics" data-lc-desc="课程核心指标卡">
              <div v-for="it in statsCards" :key="it.label" class="stat-card" :style="{ background: it.bg }" @click="handleStatCardClick(it)">
                <div class="stat-main">
                  <div class="stat-val">{{ it.value }}</div>
                  <div class="stat-label">{{ it.label }}</div>
                </div>
                <i :class="it.icon" class="stat-icon"></i>
              </div>
            </div>
            <!-- LC_DYNAMIC_END -->

            <div class="blk">
              <div class="blk-head">
                <i class="fa-solid fa-chart-column"></i><span>章节学习情况</span>
              </div>
              <div class="blk-body">
                <!-- LC_DYNAMIC_START: chart_kc_chapter_stat -->
                <div
                  v-show="rightTab === 'stats'"
                  ref="chartRef"
                  class="chart-box"
                  data-lc-type="chart"
                  data-lc-desc="课程章节学习人数与完成人数柱状图"
                ></div>
                <!-- LC_DYNAMIC_END -->
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </div>

    <!-- ==================== AI 抽屉 ==================== -->
    <el-drawer
      v-model="aiDrawer"
      :title="aiTitle"
      size="560px"
      direction="rtl"
      @close="handleAiClose"
    >
      <div class="ai-drawer">
        <div ref="aiStreamRef" class="ai-stream">
          <div v-for="(m, i) in aiMessages" :key="i" :class="['ai-msg', 'ai-msg-' + m.type]">
            <span class="ai-tag">{{ aiTypeLabel(m.type) }}</span>
            <div class="ai-text">{{ m.text }}</div>
          </div>
          <div v-if="aiRunning" class="ai-msg ai-msg-think">
            <span class="ai-tag">生成中</span>
            <div class="ai-text">AI 正在思考中...</div>
          </div>
        </div>
        <div class="ai-footer">
          <el-input v-model="aiInput" type="textarea" :rows="2" placeholder="请输入你的问题或补充要求..." />
          <div class="ai-btns">
            <el-button type="primary" size="small" :disabled="aiRunning" @click="startAi">开始</el-button>
            <el-button size="small" :disabled="!aiRunning" @click="stopAi">停止</el-button>
            <el-button size="small" @click="cancelAi">取消</el-button>
            <el-button type="success" size="small" @click="applyAi">确定应用</el-button>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import * as echarts from 'echarts';

/* ================= 基础状态 ================= */
const leftTab = ref('overview');
const rightTab = ref('assistant');
const discussSubTab = ref('discussTab');

/* ================= 字典选项 ================= */
const categoryTree = ref([
  { id: 'c1', name: '前端开发', children: [{ id: 'c11', name: 'Vue 系列' }, { id: 'c12', name: 'React 系列' }] },
  { id: 'c2', name: '后端开发', children: [{ id: 'c21', name: 'Java 系列' }, { id: 'c22', name: 'Python 系列' }] },
  { id: 'c3', name: '产品与设计', children: [] },
  { id: 'c4', name: '通用素养', children: [] }
]);

const chargeTypeOptions = [
  { id: '0', name: '免费' },
  { id: '1', name: '收费' },
  { id: '2', name: '会员免费' }
];
const statusOptions = [
  { id: '0', name: '草稿' },
  { id: '1', name: '已发布' },
  { id: '2', name: '已下架' }
];
const auditStateOptions = [
  { id: '0', name: '待审核' },
  { id: '1', name: '审核中' },
  { id: '2', name: '已通过' },
  { id: '3', name: '已驳回' }
];
const chapterLevelOptions = [
  { id: '1', name: '章' },
  { id: '2', name: '节' },
  { id: '3', name: '小节' },
  { id: '4', name: '点' },
  { id: '5', name: '小点' }
];
const publishStateOptions = [
  { id: '0', name: '未发布' },
  { id: '1', name: '已发布' },
  { id: '2', name: '已下架' }
];
const chapterTypeOptions = [
  { id: '1', name: '视频' },
  { id: '2', name: '音频' },
  { id: '3', name: '文档' },
  { id: '4', name: '图文' },
  { id: '5', name: '直播' },
  { id: '6', name: '考试' },
  { id: '7', name: '作业' },
  { id: '8', name: '讨论' }
];
const discussTypeOptions = [
  { id: '1', name: '课程答疑' },
  { id: '2', name: '经验分享' },
  { id: '3', name: '学习交流' }
];
const reviewStateOptions = [
  { id: '1', name: '未复习' },
  { id: '2', name: '复习中' },
  { id: '3', name: '已掌握' }
];

const optionLabel = (opts, val) => {
  const hit = opts.find((it) => it.id === val);
  return hit ? hit.name : (val ?? '-');
};
const chapterTypeLabel = (val) => optionLabel(chapterTypeOptions, val);
const auditTagType = (val) => {
  if (val === '2') return 'success';
  if (val === '1') return 'warning';
  if (val === '3') return 'danger';
  return 'info';
};

/* ================= 主表：课程管理 lc_kc ================= */
const courseFormRef = ref(null);
const courseForm = reactive({
  id: 1,
  title: 'Vue3 企业级前端开发实战',
  summary: '掌握 Vue3 组合式 API、Pinia 状态管理、Vite 工程化与性能优化，能够独立完成企业级中后台系统的设计与开发。',
  category_id: 'c11',
  attachment: 'https://example.com/files/vue3-course-outline.pdf',
  course_no: 'KC20260001',
  cover: 'https://placehold.co/600x340/409eff/ffffff?text=Vue3',
  duration: 48,
  detail: '本课程从零开始，系统讲解 Vue3 的核心语法、响应式原理、组件通信、路由与状态管理，并结合真实企业项目完成从需求到上线的完整闭环。',
  charge_type: '1',
  price: 299,
  teacher: '李明',
  principal: '王芳',
  is_pub: true,
  sort: 1,
  status: '1',
  audit_state: '2',
  hot_score: 4.5,
  diff_level: 3,
  valid_start: '2026-01-01',
  valid_end: '2026-12-31',
  chapter_ids: [1, 2, 3],
  kcgl_id: 1
});

const courseRules = {
  title: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  course_no: [{ required: true, message: '请输入课程编号', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择课程分类', trigger: 'change' }],
  duration: [{ required: true, message: '请输入课程时长', trigger: 'blur' }]
};

/* ================= 子表数据 ================= */
const chapterList = ref([
  { id: 1, title: '第一章 Vue3 基础入门', code: 'ZJ001', category_id: '1', chapter_level: '1', sort_num: 1, publish_state: '1', is_free: true, preview_duration: 10, zjsj: 120, attachment: 'https://example.com/files/zj001.pdf', video_upload: 'https://example.com/videos/zj001.mp4', audio_upload: '', external_link: '', reference: 'https://example.com/ref/zj001' },
  { id: 2, title: '1.1 组合式 API 快速上手', code: 'ZJ002', category_id: '1', chapter_level: '2', sort_num: 2, publish_state: '1', is_free: true, preview_duration: 8, zjsj: 90, attachment: '', video_upload: 'https://example.com/videos/zj002.mp4', audio_upload: '', external_link: '', reference: '' },
  { id: 3, title: '1.2 响应式原理与 ref/reactive', code: 'ZJ003', category_id: '1', chapter_level: '2', sort_num: 3, publish_state: '1', is_free: false, preview_duration: 5, zjsj: 110, attachment: 'https://example.com/files/zj003.pdf', video_upload: 'https://example.com/videos/zj003.mp4', audio_upload: '', external_link: '', reference: '' },
  { id: 4, title: '第二章 组件化开发', code: 'ZJ004', category_id: '4', chapter_level: '1', sort_num: 4, publish_state: '1', is_free: false, preview_duration: 0, zjsj: 150, attachment: '', video_upload: 'https://example.com/videos/zj004.mp4', audio_upload: '', external_link: '', reference: '' },
  { id: 5, title: '2.1 组件通信与插槽', code: 'ZJ005', category_id: '3', chapter_level: '2', sort_num: 5, publish_state: '0', is_free: false, preview_duration: 0, zjsj: 130, attachment: 'https://example.com/files/zj005.pdf', video_upload: '', audio_upload: '', external_link: 'https://cn.vuejs.org/guide/components/slots.html', reference: '' },
  { id: 6, title: '2.2 状态管理 Pinia 实战', code: 'ZJ006', category_id: '1', chapter_level: '2', sort_num: 6, publish_state: '1', is_free: false, preview_duration: 6, zjsj: 140, attachment: '', video_upload: 'https://example.com/videos/zj006.mp4', audio_upload: '', external_link: '', reference: '' },
  { id: 7, title: '第三章 工程化与性能优化', code: 'ZJ007', category_id: '5', chapter_level: '1', sort_num: 7, publish_state: '0', is_free: false, preview_duration: 0, zjsj: 160, attachment: '', video_upload: '', audio_upload: '', external_link: '', reference: 'https://example.com/ref/zj007' },
  { id: 8, title: '3.1 Vite 构建与打包优化', code: 'ZJ008', category_id: '7', chapter_level: '2', sort_num: 8, publish_state: '1', is_free: false, preview_duration: 0, zjsj: 120, attachment: 'https://example.com/files/zj008.pdf', video_upload: '', audio_upload: '', external_link: '', reference: '' }
]);

const discussList = ref([
  { id: 1, title: '组合式 API 和选项式 API 该如何选择？', summary: '团队老项目迁移，纠结使用哪种写法，希望听听大家的实践经验。', category_id: '1', publish_date: '2026-02-10', is_top: true, is_elite: true, is_anonymous: false, allow_reply: true, like_count: 46, reply_count: 12, view_count: 860, audit_state: '2' },
  { id: 2, title: 'Pinia 在大型项目中的模块拆分实践', summary: '分享我们项目里 Pinia 按业务域拆分的目录结构。', category_id: '2', publish_date: '2026-02-12', is_top: false, is_elite: true, is_anonymous: false, allow_reply: true, like_count: 32, reply_count: 8, view_count: 520, audit_state: '2' },
  { id: 3, title: 'Vite 打包体积过大怎么优化？', summary: '打包后 vendor 包超过 2MB，求优化思路。', category_id: '1', publish_date: '2026-02-14', is_top: false, is_elite: false, is_anonymous: true, allow_reply: true, like_count: 18, reply_count: 5, view_count: 310, audit_state: '1' },
  { id: 4, title: '第二章组件通信课后练习讨论', summary: 'provide/inject 与 props 的适用场景区分。', category_id: '3', publish_date: '2026-02-16', is_top: false, is_elite: false, is_anonymous: false, allow_reply: true, like_count: 12, reply_count: 3, view_count: 180, audit_state: '2' },
  { id: 5, title: '响应式丢失问题排查记录', summary: '解构 props 后失去响应式，记录一下解决过程。', category_id: '2', publish_date: '2026-02-18', is_top: false, is_elite: false, is_anonymous: false, allow_reply: false, like_count: 9, reply_count: 0, view_count: 96, audit_state: '0' }
]);

const noteList = ref([
  { id: 1, title: 'ref 与 reactive 的核心差异', summary: 'ref 适合基础类型，reactive 适合对象；解构 reactive 会丢失响应式。', category_id: '3', is_public: true, note_color: '#409EFF', note_content: 'ref 返回带 .value 的响应式对象；reactive 基于 Proxy 代理对象。两者在模板中都会自动解包。' },
  { id: 2, title: 'Pinia 三大核心概念整理', summary: 'state / getters / actions 的职责划分与组合式写法。', category_id: '2', is_public: true, note_color: '#67C23A', note_content: 'defineStore 支持选项式与组合式两种写法，组合式写法更贴近 setup 语法。' },
  { id: 3, title: 'Vite 常用配置速查', summary: '别名、代理、分包、压缩的常用配置片段。', category_id: '1', is_public: false, note_color: '#E6A23C', note_content: 'build.rollupOptions.output.manualChunks 可用于按依赖拆包。' },
  { id: 4, title: '组件通信六种方式对比', summary: 'props/emit、v-model、provide/inject、事件总线、Pinia、ref 模板引用。', category_id: '3', is_public: true, note_color: '#F56C6C', note_content: '跨层级深层通信优先 provide/inject，跨模块共享状态优先 Pinia。' },
  { id: 5, title: '性能优化清单', summary: '懒加载、虚拟列表、shallowRef、v-once、keep-alive。', category_id: '1', is_public: false, note_color: '#909399', note_content: '大数据量列表渲染优先使用虚拟滚动方案。' }
]);

const examList = ref([
  { id: 1, title: 'Vue3 课程结业考试（第 1 场）', kcbh: 'KC001', kssj: '2026-04-10 09:00', jssj: '2026-04-10 11:00', kssc: 120, jgfz: 60, zgfz: 100, cjcs: 3, sfqy: true },
  { id: 2, title: 'Vue3 课程结业考试（补考）', kcbh: 'KC002', kssj: '2026-04-20 14:00', jssj: '2026-04-20 16:00', kssc: 120, jgfz: 60, zgfz: 100, cjcs: 1, sfqy: true },
  { id: 3, title: 'Vue3 课程阶段测验', kcbh: 'KC003', kssj: '2026-03-15 10:00', jssj: '2026-03-15 11:30', kssc: 90, jgfz: 70, zgfz: 100, cjcs: 2, sfqy: false }
]);

/* ================= 右栏数据 ================= */
const statsCards = ref([
  { label: '课程学习人数', value: '1,286', icon: 'el-icon-user', bg: 'linear-gradient(135deg,#667eea,#764ba2)' },
  { label: '课程完成率', value: '78.4%', icon: 'el-icon-circle-check', bg: 'linear-gradient(135deg,#43cea2,#185a9d)' },
  { label: '平均学习时长', value: '26.5h', icon: 'el-icon-timer', bg: 'linear-gradient(135deg,#f7971e,#ffd200)' },
  { label: '讨论数', value: '342', icon: 'el-icon-chat-dot-round', bg: 'linear-gradient(135deg,#11998e,#38ef7d)' },
  { label: '笔记数', value: '518', icon: 'el-icon-notebook-2', bg: 'linear-gradient(135deg,#fc5c7d,#6a82fb)' },
  { label: '考试通过率', value: '91.2%', icon: 'el-icon-trophy', bg: 'linear-gradient(135deg,#00c6ff,#0072ff)' }
]);

const aiHistory = ref([
  { id: 1, title: '生成《Vue3 企业级前端开发实战》课程详情', time: '2026-02-19 10:12' },
  { id: 2, title: '编排第三章章节结构（含 5 个子章节）', time: '2026-02-18 16:40' },
  { id: 3, title: '推荐 12 名学员加入课程分配', time: '2026-02-18 09:05' },
  { id: 4, title: '辅助审核课程申请 3 条', time: '2026-02-17 15:26' },
  { id: 5, title: '生成讨论回复建议 5 条', time: '2026-02-16 11:03' }
]);

/* ================= 章节选择 ================= */
const chapterSelection = ref([]);
const onChapterSelectionChange = (rows) => {
  chapterSelection.value = rows;
};

/* ================= 数据加载（模拟接口） ================= */
const loading = ref(false);
const reloadList = () => {
  loading.value = true;
  setTimeout(() => {
    loading.value = false;
  }, 200);
};
const loadStats = () => {
  nextTick(() => {
    if (rightTab.value === 'stats') initChart();
  });
};

/* ================= 课程概览操作 ================= */
const handleSaveDraft = () => {
  courseForm.status = '0';
  ElMessage.success('课程草稿已保存');
  reloadList();
  loadStats();
};
const handleSubmitAudit = () => {
  courseForm.audit_state = '1';
  ElMessage.success('已提交审核');
  reloadList();
  loadStats();
};
const handleOnline = () => {
  courseForm.status = '1';
  ElMessage.success('课程已上架');
  reloadList();
  loadStats();
};
const handleOffline = () => {
  courseForm.status = '2';
  ElMessage.success('课程已下架');
  reloadList();
  loadStats();
};
const handleLogicDelete = () => {
  ElMessageBox.confirm('确认逻辑删除当前课程？删除后可在回收站恢复。', '提示', { type: 'warning' })
    .then(() => {
      ElMessage.success('课程已逻辑删除');
      reloadList();
      loadStats();
    })
    .catch(() => {});
};

/* ================= 章节操作 ================= */
const handleChapterAdd = () => {
  const id = Date.now();
  chapterList.value.push({
    id,
    title: `新增章节 ${chapterList.value.length + 1}`,
    code: `ZJ${String(chapterList.value.length + 1).padStart(3, '0')}`,
    category_id: '1',
    chapter_level: '2',
    sort_num: chapterList.value.length + 1,
    publish_state: '0',
    is_free: false,
    preview_duration: 0,
    zjsj: 60,
    attachment: '',
    video_upload: '',
    audio_upload: '',
    external_link: '',
    reference: ''
  });
  ElMessage.success('章节已新增');
  reloadList();
  loadStats();
};
const handleChapterEdit = (row) => {
  ElMessage.success(`进入章节编辑：${row.title}`);
  reloadList();
};
const handleChapterDelete = (row) => {
  ElMessageBox.confirm(`确认删除章节「${row.title}」？`, '提示', { type: 'warning' })
    .then(() => {
      chapterList.value = chapterList.value.filter((it) => it.id !== row.id);
      ElMessage.success('删除成功');
      reloadList();
      loadStats();
    })
    .catch(() => {});
};
const handleChapterBatchDelete = () => {
  if (!chapterSelection.value.length) return;
  ElMessageBox.confirm(`确认删除选中的 ${chapterSelection.value.length} 条章节？`, '提示', { type: 'warning' })
    .then(() => {
      const ids = chapterSelection.value.map((it) => it.id);
      chapterList.value = chapterList.value.filter((it) => !ids.includes(it.id));
      chapterSelection.value = [];
      ElMessage.success('批量删除成功');
      reloadList();
      loadStats();
    })
    .catch(() => {});
};
const handleChapterPublish = (row) => {
  row.publish_state = '1';
  ElMessage.success(`章节「${row.title}」已发布`);
  reloadList();
  loadStats();
};
const handleChapterOffline = (row) => {
  row.publish_state = '2';
  ElMessage.success(`章节「${row.title}」已下架`);
  reloadList();
  loadStats();
};

/* ================= 讨论/笔记操作 ================= */
const replyText = ref('');
const handleDiscussTop = (row) => {
  row.is_top = !row.is_top;
  ElMessage.success(row.is_top ? '已置顶' : '已取消置顶');
  reloadList();
  loadStats();
};
const handleDiscussElite = (row) => {
  row.is_elite = !row.is_elite;
  ElMessage.success(row.is_elite ? '已加精' : '已取消加精');
  reloadList();
  loadStats();
};
const handleDiscussAudit = (row) => {
  row.audit_state = '2';
  ElMessage.success('讨论已审核通过');
  reloadList();
  loadStats();
};
const handleDiscussReply = (row) => {
  replyText.value = `回复《${row.title}》：`;
  ElMessage.success('已定位到回复编辑区');
};
const handleDiscussDelete = (row) => {
  ElMessageBox.confirm(`确认删除讨论「${row.title}」？`, '提示', { type: 'warning' })
    .then(() => {
      discussList.value = discussList.value.filter((it) => it.id !== row.id);
      ElMessage.success('删除成功');
      reloadList();
      loadStats();
    })
    .catch(() => {});
};
const handleSubmitReply = () => {
  if (!replyText.value.trim()) {
    ElMessage.warning('请输入回复内容');
    return;
  }
  replyText.value = '';
  ElMessage.success('回复已提交');
  reloadList();
  loadStats();
};
const handleNoteView = (row) => {
  ElMessage.success(`查看笔记：${row.title}`);
};
const handleNoteTogglePublic = (row) => {
  row.is_public = !row.is_public;
  ElMessage.success(row.is_public ? '笔记已设为公开' : '笔记已设为私密');
  reloadList();
  loadStats();
};

/* ================= 结业考试操作 ================= */
const handleExamRelate = () => {
  if (examList.value.length) {
    courseForm.kcgl_id = examList.value[0].id;
  }
  ElMessage.success('已关联考场');
  reloadList();
  loadStats();
};
const handleExamUnrelate = (row) => {
  ElMessageBox.confirm(`确认取消关联考场「${row.title}」？`, '提示', { type: 'warning' })
    .then(() => {
      examList.value = examList.value.filter((it) => it.id !== row.id);
      if (courseForm.kcgl_id === row.id) courseForm.kcgl_id = null;
      ElMessage.success('已取消关联');
      reloadList();
      loadStats();
    })
    .catch(() => {});
};
const handleExamGoto = () => {
  ElMessage.success('已跳转在线考试考场管理');
};
const handleExamStat = () => {
  rightTab.value = 'stats';
  nextTick(initChart);
  ElMessage.success('已打开成绩统计视图');
};

/* ================= 通用操作 ================= */
const handleLink = (name, id) => {
  ElMessage.success(`跳转${name}：${id ?? ''}`);
};
const handleOpenUrl = (url) => {
  if (!url) return;
  window.open(url, '_blank');
};
const handleExport = (table) => {
  window.open(`/lowCode/data/${table}/export`, '_blank');
};
const handleStatCardClick = (item) => {
  ElMessage.success(`打开数据可视化页：${item.label}`);
};

/* ================= AI 抽屉 ================= */
const aiDrawer = ref(false);
const aiScene = ref('courseDetail');
const aiMessages = ref([]);
const aiInput = ref('');
const aiRunning = ref(false);
const aiStreamRef = ref(null);
let aiTimer = null;

const AI_SCENES = {
  courseDetail: {
    title: 'AI 生成课程详情',
    steps: [
      { type: 'prompt', text: '提示词：请为《Vue3 企业级前端开发实战》生成课程详情、学习目标与适用对象。' },
      { type: 'reason', text: '推理过程：解析课程名称与课程分类 → 匹配前端岗位能力模型 → 拆分知识点层级 → 组织教学语言。' },
      { type: 'think', text: 'AI 思考：课程面向 3 年以内前端工程师，需覆盖组合式 API、工程化、性能优化三大板块。' },
      { type: 'result', text: 'AI 返回内容：课程详情正文已生成，包含 6 个知识模块、48 学时，学习目标 5 条。' },
      { type: 'list', text: '产出结果清单：① 课程详情正文 ② 学习目标 5 条 ③ 适用对象描述 ④ 附件建议清单 ⑤ 学时分配建议' },
      { type: 'next', text: '下一步操作建议：点击「确定应用」回填课程概览表单，或继续追加课后练习题库。' }
    ]
  },
  chapterArrange: {
    title: 'AI 编排章节',
    steps: [
      { type: 'prompt', text: '提示词：基于当前课程学习目标，编排章、节、小节三层结构的章节体系。' },
      { type: 'reason', text: '推理过程：读取课程详情 → 提取知识点 → 按由浅入深排序 → 映射到章节层级与章节类型。' },
      { type: 'think', text: 'AI 思考：基础篇建议以视频为主，进阶篇补充文档与直播，实战篇加入考试与作业。' },
      { type: 'result', text: 'AI 返回内容：已生成 3 个章、8 个节，含视频/文档/直播/考试/作业类型配置。' },
      { type: 'list', text: '产出结果清单：① 章节标题 ② 章节编码 ③ 章节层级 ④ 章节类型 ⑤ 试看时长建议 ⑥ 排序号' },
      { type: 'next', text: '下一步操作建议：点击「确定应用」写入章节列表，再逐条补充视频与音频文件。' }
    ]
  },
  assignRecommend: {
    title: 'AI 推荐分配',
    steps: [
      { type: 'prompt', text: '提示词：根据岗位技能画像与历史学习记录，推荐应分配本课程的学员名单。' },
      { type: 'reason', text: '推理过程：拉取岗位能力标签 → 比对课程知识点覆盖度 → 结合历史完课率加权排序。' },
      { type: 'think', text: 'AI 思考：前端组 8 人优先级最高，测试组 4 人作为第二梯队，建议设定 60 天学习周期。' },
      { type: 'result', text: 'AI 返回内容：推荐 12 名学员，其中必修 8 人、选修 4 人，建议开始时间 2026-03-01。' },
      { type: 'list', text: '产出结果清单：① 学员名单 ② 分配方式 ③ 是否必修 ④ 开始/结束时间 ⑤ 学习进度基线' },
      { type: 'next', text: '下一步操作建议：点击「确定应用」生成分配建议清单，再批量发送学习通知。' }
    ]
  },
  applyAudit: {
    title: 'AI 审核辅助',
    steps: [
      { type: 'prompt', text: '提示词：对当前课程申请进行合规性与合理性校验，输出审核建议。' },
      { type: 'reason', text: '推理过程：校验申请课时与课程总时长一致性 → 校验期望时间与有效期交集 → 校验紧急程度合理性。' },
      { type: 'think', text: 'AI 思考：其中 1 条申请课时 40 小时低于课程 48 学时，存在学习不完整风险。' },
      { type: 'result', text: 'AI 返回内容：3 条建议通过、1 条建议驳回、1 条建议补充材料。' },
      { type: 'list', text: '产出结果清单：① 审核结论 ② 审核意见 ③ 风险提示 ④ 建议课时 ⑤ 建议学习方式' },
      { type: 'next', text: '下一步操作建议：点击「确定应用」生成审核建议清单，交由审核人执行。' }
    ]
  },
  replySuggest: {
    title: 'AI 回复建议',
    steps: [
      { type: 'prompt', text: '提示词：针对「Vite 打包体积过大怎么优化？」生成专业、友好的回复。' },
      { type: 'reason', text: '推理过程：识别问题类型为工程化性能优化 → 检索常见解决方案 → 按优先级组织回答结构。' },
      { type: 'think', text: 'AI 思考：应从分包策略、依赖体积、按需引入、压缩配置四个维度给出建议。' },
      { type: 'result', text: 'AI 返回内容：已生成 4 条优化建议，含 manualChunks 分包、依赖体积分析、按需引入与 gzip 压缩。' },
      { type: 'list', text: '产出结果清单：① 回复正文 ② 参考链接 ③ 推荐工具 ④ 后续学习建议' },
      { type: 'next', text: '下一步操作建议：点击「确定应用」将回复内容回填至回复编辑区，确认后提交。' }
    ]
  }
};

const aiTitle = computed(() => (AI_SCENES[aiScene.value] ? AI_SCENES[aiScene.value].title : 'AI 智能助手'));

const aiTypeLabel = (type) => {
  const map = {
    prompt: '提示词',
    reason: '推理过程',
    think: 'AI 思考',
    result: 'AI 返回内容',
    list: '产出结果清单',
    next: '下一步操作建议'
  };
  return map[type] || '输出';
};

const openAi = (scene) => {
  aiScene.value = scene;
  aiDrawer.value = true;
  nextTick(() => startAi());
};

const startAi = () => {
  stopAi();
  const scene = AI_SCENES[aiScene.value];
  if (!scene) return;
  aiMessages.value = [];
  aiRunning.value = true;
  let idx = 0;
  aiTimer = setInterval(() => {
    if (idx >= scene.steps.length) {
      stopAi();
      return;
    }
    aiMessages.value.push(scene.steps[idx]);
    idx += 1;
    nextTick(() => {
      if (aiStreamRef.value) aiStreamRef.value.scrollTop = aiStreamRef.value.scrollHeight;
    });
  }, 420);
};

const stopAi = () => {
  if (aiTimer) {
    clearInterval(aiTimer);
    aiTimer = null;
  }
  aiRunning.value = false;
};

const cancelAi = () => {
  stopAi();
  aiMessages.value = [];
  aiDrawer.value = false;
  reloadList();
  loadStats();
};

const applyAi = () => {
  stopAi();
  const scene = aiScene.value;
  if (scene === 'courseDetail') {
    courseForm.summary = '掌握 Vue3 组合式 API、响应式原理、组件化开发、路由与状态管理、Vite 工程化与性能优化，能够独立完成企业级中后台系统从需求分析到上线部署的完整闭环。';
    courseForm.detail = '本课程以企业真实项目为主线，分为基础篇、进阶篇、实战篇三大板块：基础篇讲解组合式 API 与响应式原理；进阶篇讲解组件通信、路由与 Pinia 状态管理；实战篇完成一个完整的中后台管理系统，并配套性能优化与部署方案。';
    ElMessage.success('AI 内容已回填至课程概览表单');
  } else if (scene === 'chapterArrange') {
    const base = chapterList.value.length;
    const newChapters = [
      { title: '第四章 路由与权限控制', category_id: '1', chapter_level: '1' },
      { title: '4.1 动态路由与路由守卫', category_id: '1', chapter_level: '2' },
      { title: '4.2 按钮级权限实现方案', category_id: '3', chapter_level: '2' },
      { title: '第五章 项目实战与部署', category_id: '7', chapter_level: '1' },
      { title: '5.1 中后台系统实战', category_id: '1', chapter_level: '2' }
    ];
    newChapters.forEach((it, i) => {
      chapterList.value.push({
        id: Date.now() + i,
        title: it.title,
        code: `ZJ${String(base + i + 1).padStart(3, '0')}`,
        category_id: it.category_id,
        chapter_level: it.chapter_level,
        sort_num: base + i + 1,
        publish_state: '0',
        is_free: false,
        preview_duration: 0,
        zjsj: 100,
        attachment: '',
        video_upload: '',
        audio_upload: '',
        external_link: '',
        reference: ''
      });
    });
    ElMessage.success('AI 编排章节已写入章节列表');
  } else if (scene === 'assignRecommend') {
    ElMessage.success('AI 推荐分配建议已生成，可在分配流程中引用');
  } else if (scene === 'applyAudit') {
    ElMessage.success('AI 审核建议已生成，可交由审核人执行');
  } else if (scene === 'replySuggest') {
    replyText.value = '建议从四个维度优化：1）使用 build.rollupOptions.output.manualChunks 按依赖分包；2）通过 rollup-plugin-visualizer 分析依赖体积，剔除冗余库；3）对组件库采用按需引入；4）开启 gzip / brotli 压缩并配置 CDN 外链。';
    ElMessage.success('AI 回复建议已回填至回复编辑区');
    discussSubTab.value = 'discussTab';
    leftTab.value = 'discuss';
  }
  aiDrawer.value = false;
  reloadList();
  loadStats();
};

const handleAiClose = () => {
  stopAi();
  reloadList();
  loadStats();
};

/* ================= ECharts ================= */
const chartRef = ref(null);
let chartInstance = null;

const initChart = () => {
  if (rightTab.value !== 'stats') return;
  if (!chartRef.value) return;
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
  chartInstance = echarts.init(chartRef.value);
  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['学习人数', '完成人数'], top: 0, textStyle: { fontSize: 11 } },
    grid: { left: 42, right: 12, top: 36, bottom: 26 },
    xAxis: {
      type: 'category',
      data: ['第一章', '第二章', '第三章', '第四章', '第五章', '第六章'],
      axisLabel: { fontSize: 10 }
    },
    yAxis: { type: 'value', axisLabel: { fontSize: 10 } },
    series: [
      {
        name: '学习人数',
        type: 'bar',
        barWidth: 14,
        itemStyle: { color: '#409EFF', borderRadius: [4, 4, 0, 0] },
        data: [1286, 1180, 1024, 890, 760, 640]
      },
      {
        name: '完成人数',
        type: 'bar',
        barWidth: 14,
        itemStyle: { color: '#67C23A', borderRadius: [4, 4, 0, 0] },
        data: [1080, 960, 820, 700, 580, 470]
      }
    ]
  });
};

const handleResize = () => {
  if (chartInstance) chartInstance.resize();
};

watch(rightTab, (val) => {
  if (val === 'stats') {
    nextTick(() => initChart());
  }
});

watch(leftTab, () => {
  reloadList();
});

onMounted(() => {
  window.addEventListener('resize', handleResize);
  reloadList();
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
  stopAi();
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
});
</script>

<style scoped>
.kc-workbench {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #f5f7fb;
  overflow: hidden;
  font-size: 13px;
  color: #2b3a55;
}

.wb-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 10px;
  padding: 10px;
  overflow: hidden;
}

.wb-left {
  width: 70%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  padding: 0 10px 8px;
  overflow: hidden;
}

.wb-right {
  width: 30%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  padding: 0 10px 8px;
  overflow: hidden;
}

.wb-tabs {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.wb-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

.wb-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.wb-tabs :deep(.el-tab-pane) {
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  scrollbar-width: thin;
  padding-right: 4px;
}

.sub-tabs :deep(.el-tabs__header) {
  margin-bottom: 6px;
}

/* 区块 */
.blk {
  margin-bottom: 10px;
  border: 1px solid #eef1f6;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}

.blk-head {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  background: linear-gradient(90deg, #eef4ff, #f8fbff);
  font-weight: 600;
  font-size: 13px;
  color: #2b3a55;
}

.blk-head i {
  color: #409eff;
}

.blk-head .blk-actions {
  margin-left: auto;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.blk-body {
  padding: 10px;
}

/* 表单 */
.kc-form :deep(.el-form-item) {
  margin-bottom: 12px;
}

.cover-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.cover-preview {
  width: 96px;
  height: 54px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
  flex: none;
}

/* 回复区 */
.reply-actions {
  margin-top: 8px;
  text-align: right;
}

/* 颜色点 */
.color-dot {
  display: inline-block;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  vertical-align: middle;
  margin-right: 4px;
  border: 1px solid rgba(0, 0, 0, 0.08);
}

.color-text {
  font-size: 12px;
  color: #7a8ba8;
  vertical-align: middle;
}

/* AI 能力入口 */
.ai-entry-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.ai-entry {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 12px 6px;
  border-radius: 8px;
  background: linear-gradient(135deg, #eef4ff, #f7fbff);
  border: 1px solid #e2ecff;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 12px;
  color: #31558f;
}

.ai-entry:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.18);
}

.ai-entry i {
  font-size: 16px;
  color: #409eff;
}

/* AI 历史记录 */
.ai-history-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 6px;
  border-bottom: 1px dashed #eef1f6;
}

.ai-history-item:last-child {
  border-bottom: none;
}

.ai-history-item i {
  color: #a0b3d0;
  margin-top: 2px;
}

.ai-history-title {
  font-size: 12.5px;
  color: #2b3a55;
  line-height: 1.5;
}

.ai-history-time {
  font-size: 11px;
  color: #9aa9c0;
  margin-top: 2px;
}

/* 指标卡 */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-bottom: 10px;
}

.stat-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 8px;
  color: #fff;
  cursor: pointer;
  transition: transform 0.2s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-val {
  font-size: 18px;
  font-weight: 700;
  line-height: 1.2;
}

.stat-label {
  font-size: 11.5px;
  opacity: 0.92;
  margin-top: 2px;
}

.stat-icon {
  font-size: 20px;
  opacity: 0.75;
}

/* 图表 */
.chart-box {
  width: 100%;
  height: 300px;
}

/* AI 抽屉 */
.ai-drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.ai-stream {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  scrollbar-width: thin;
  padding-right: 4px;
}

.ai-msg {
  margin-bottom: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #f7f9fd;
  border-left: 3px solid #409eff;
}

.ai-msg-prompt {
  border-left-color: #409eff;
}

.ai-msg-reason {
  border-left-color: #e6a23c;
}

.ai-msg-think {
  border-left-color: #909399;
}

.ai-msg-result {
  border-left-color: #67c23a;
}

.ai-msg-list {
  border-left-color: #b37feb;
}

.ai-msg-next {
  border-left-color: #f56c6c;
}

.ai-tag {
  display: inline-block;
  font-size: 11px;
  font-weight: 600;
  color: #409eff;
  margin-bottom: 4px;
}

.ai-text {
  font-size: 12.5px;
  line-height: 1.65;
  color: #33445f;
  word-break: break-word;
}

.ai-footer {
  flex: none;
  padding-top: 10px;
  border-top: 1px solid #eef1f6;
}

.ai-btns {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

/* 滚动条 */
.wb-tabs :deep(.el-tab-pane)::-webkit-scrollbar,
.ai-stream::-webkit-scrollbar {
  width: 6px;
}

.wb-tabs :deep(.el-tab-pane)::-webkit-scrollbar-thumb,
.ai-stream::-webkit-scrollbar-thumb {
  background: #d3dceb;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































