<template>
  <div class="app-container">
    <title>答卷试题记录详情页 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,答卷试题,阅卷评分,试题记录,错题分析">
    <meta name="description" content="答卷试题记录详情页用于阅卷人员对考生单道试题作答情况进行评阅、批注和分数录入，支持查看试题详情、答卷大题记录和答卷记录等关联数据。">

    <el-tabs v-model="activeTab" type="border-card">
      <!-- 第一个页签：答卷试题记录 -->
      <el-tab-pane label="答卷试题记录" name="record">
        <!-- LC_DYNAMIC_START: form_lc_djstjl -->
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px"
                 data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="答卷试题记录阅卷评分表单">
          <!-- 分组1：基本信息 -->
          <div class="section-group">
            <div class="section-header">
              <span class="section-icon"><i class="el-icon-document"></i></span>
              <span class="section-title">基本信息</span>
              <span class="section-toggle" @click="toggleSection('basic')">
                <i :class="sectionCollapsed.basic ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"></i>
              </span>
            </div>
            <el-row v-show="!sectionCollapsed.basic" :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_lc_djjl_title -->
                <el-form-item label="答卷编号" prop="title"
                              data-lc-type="relate" data-lc-table="lc_djjl" data-lc-desc="关联答卷记录的答卷编号">
                  <el-input v-model="form.title" disabled placeholder="答卷编号" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_lc_dtgl_title -->
                <el-form-item label="大题名称"
                              data-lc-type="relate" data-lc-table="lc_dtgl" data-lc-desc="关联大题管理的大题名称">
                  <el-input v-model="relatedInfo.dtmc" disabled placeholder="大题名称" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: options_lc_djstjl_category_id -->
                <el-form-item label="试题类型" prop="category_id"
                              data-lc-type="options" data-lc-desc="试题类型下拉选择">
                  <el-select v-model="form.category_id" disabled placeholder="请选择试题类型" style="width:100%">
                    <el-option label="单选题" :value="1" />
                    <el-option label="多选题" :value="2" />
                    <el-option label="判断题" :value="3" />
                    <el-option label="填空题" :value="4" />
                    <el-option label="简答题" :value="5" />
                    <el-option label="综合题" :value="6" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_dtid -->
                <el-form-item label="大题ID" prop="dtid"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="大题ID字段">
                  <el-input v-model="form.dtid" disabled placeholder="大题ID" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_stid -->
                <el-form-item label="试题ID" prop="stid"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="试题ID字段">
                  <el-input v-model="form.stid" disabled placeholder="试题ID" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_stpx -->
                <el-form-item label="试题序号" prop="stpx"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="试题序号字段">
                  <el-input-number v-model="form.stpx" disabled :min="1" style="width:100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 分组2：答题信息 -->
          <div class="section-group">
            <div class="section-header">
              <span class="section-icon"><i class="el-icon-edit-outline"></i></span>
              <span class="section-title">答题信息</span>
              <span class="section-toggle" @click="toggleSection('answer')">
                <i :class="sectionCollapsed.answer ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"></i>
              </span>
            </div>
            <el-row v-show="!sectionCollapsed.answer" :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_mrfz -->
                <el-form-item label="满分" prop="mrfz"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="满分字段">
                  <el-input-number v-model="form.mrfz" disabled :min="0" style="width:100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_dtdf -->
                <el-form-item label="得分" prop="dtdf"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="得分字段（阅卷可修改）">
                  <el-input-number v-model="form.dtdf" :min="0" :max="form.mrfz" style="width:100%" @change="handleScoreChange" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_sfzq -->
                <el-form-item label="是否正确" prop="sfzq"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="是否正确字段（根据得分自动判断）">
                  <el-tag :type="form.sfzq ? 'success' : 'danger'" size="large">
                    {{ form.sfzq ? '正确' : '错误' }}
                  </el-tag>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_yhsj -->
                <el-form-item label="答题用时(秒)" prop="yhsj"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="答题用时字段">
                  <el-input-number v-model="form.yhsj" disabled :min="0" style="width:100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="24">
                <!-- LC_DYNAMIC_START: relate_lc_stxx_xxnr -->
                <el-form-item label="用户选项"
                              data-lc-type="relate" data-lc-table="lc_stxx" data-lc-desc="关联试题选项表的选项内容展示">
                  <el-input v-model="form.yhd" disabled placeholder="用户选项（关联试题选项内容）" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_xxda -->
                <el-form-item label="选项答案" prop="xxda"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="选项答案字段">
                  <el-input v-model="form.xxda" disabled placeholder="选项答案" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="24">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_stnr -->
                <el-form-item label="答题内容" prop="stnr"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="答题内容富文本字段">
                  <Editor v-model="form.stnr" :disabled="true" :min-height="300" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 分组3：阅卷信息 -->
          <div class="section-group">
            <div class="section-header">
              <span class="section-icon"><i class="el-icon-s-check"></i></span>
              <span class="section-title">阅卷信息</span>
              <span class="section-toggle" @click="toggleSection('review')">
                <i :class="sectionCollapsed.review ? 'el-icon-arrow-right' : 'el-icon-arrow-down'"></i>
              </span>
            </div>
            <el-row v-show="!sectionCollapsed.review" :gutter="20">
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: relate_lc_djstjl_yjr -->
                <el-form-item label="阅卷人" prop="yjr"
                              data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="阅卷人相关用户字段">
                  <RelatedField v-model="form.yjr" table-name="sys_user" display-field="nick_name" placeholder="请选择阅卷人" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: options_lc_djstjl_yjzt -->
                <el-form-item label="阅卷状态" prop="yjzt"
                              data-lc-type="options" data-lc-desc="阅卷状态下拉选择">
                  <el-select v-model="form.yjzt" placeholder="请选择阅卷状态" style="width:100%">
                    <el-option label="待阅" :value="1" />
                    <el-option label="阅卷中" :value="2" />
                    <el-option label="已阅" :value="3" />
                    <el-option label="复核中" :value="4" />
                    <el-option label="已复核" :value="5" />
                  </el-select>
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="12">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_yjsj -->
                <el-form-item label="阅卷时间" prop="yjsj"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="阅卷时间日期字段">
                  <el-date-picker v-model="form.yjsj" type="date" value-format="YYYY-MM-DD"
                                  placeholder="选择阅卷日期" style="width:100%" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="24">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_yjpy -->
                <el-form-item label="阅卷评语" prop="yjpy"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="阅卷评语多行文本字段">
                  <el-input v-model="form.yjpy" type="textarea" :rows="3" placeholder="请输入阅卷评语" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
              <el-col :span="24">
                <!-- LC_DYNAMIC_START: form_lc_djstjl_yjbz -->
                <el-form-item label="阅卷备注" prop="yjbz"
                              data-lc-type="form" data-lc-table="lc_djstjl" data-lc-desc="阅卷备注多行文本字段">
                  <el-input v-model="form.yjbz" type="textarea" :rows="3" placeholder="请输入阅卷备注" />
                </el-form-item>
                <!-- LC_DYNAMIC_END -->
              </el-col>
            </el-row>
          </div>

          <!-- 表单底部按钮 -->
          <div class="form-footer">
            <el-button type="primary" :loading="saveLoading" @click="submitForm">
              <i class="el-icon-check"></i> 保存
            </el-button>
            <el-button @click="handleBack">
              <i class="el-icon-back"></i> 返回
            </el-button>
          </div>
        </el-form>
        <!-- LC_DYNAMIC_END -->
      </el-tab-pane>

      <!-- 第二个页签：关联信息 -->
      <el-tab-pane label="关联信息" name="related" lazy>
        <div class="related-container">
          <!-- 试题详情区块 -->
          <el-card class="related-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <span><i class="el-icon-collection"></i> 试题详情</span>
                <el-button type="primary" size="small" @click="openQuestionDetail">
                  <i class="el-icon-view"></i> 查看试题详情
                </el-button>
              </div>
            </template>
            <!-- LC_DYNAMIC_START: relate_lc_stgl_detail -->
            <el-descriptions :column="2" border
                              data-lc-type="relate" data-lc-table="lc_stgl" data-lc-desc="试题详情关联信息展示">
              <el-descriptions-item label="试题名称">{{ questionInfo.title || '-' }}</el-descriptions-item>
              <el-descriptions-item label="试题类型">
                <el-tag v-if="questionInfo.stlx">{{ getQuestionTypeLabel(questionInfo.stlx) }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="难度等级">{{ questionInfo.nddj || '-' }}</el-descriptions-item>
              <el-descriptions-item label="建议分数">{{ questionInfo.sjfs || '-' }}</el-descriptions-item>
              <el-descriptions-item label="是否启用">
                <el-tag :type="questionInfo.sfqy ? 'success' : 'info'">{{ questionInfo.sfqy ? '启用' : '停用' }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="试题分类">{{ questionInfo.category_id || '-' }}</el-descriptions-item>
              <el-descriptions-item label="参考答案" :span="2">
                <div v-html="questionInfo.da || '-'"></div>
              </el-descriptions-item>
              <el-descriptions-item label="解析" :span="2">
                <div v-html="questionInfo.jx || '-'"></div>
              </el-descriptions-item>
            </el-descriptions>
            <!-- LC_DYNAMIC_END -->
            <!-- LC_DYNAMIC_START: relate_lc_stxx_options -->
            <div class="options-highlight"
                 data-lc-type="relate" data-lc-table="lc_stxx" data-lc-desc="试题选项列表并高亮用户选择">
              <div class="options-title">试题选项</div>
              <div v-for="opt in optionList" :key="opt.id || opt.xxbh"
                   class="option-item"
                   :class="{ 'selected-option': isUserSelectedOption(opt.xxbh), 'correct-option': opt.sfzq }">
                <span class="option-badge">{{ opt.xxbh }}</span>
                <span class="option-content">{{ opt.xxnr }}</span>
                <el-tag v-if="opt.sfzq" type="success" size="small">正确答案</el-tag>
                <el-tag v-if="isUserSelectedOption(opt.xxbh)" type="warning" size="small">考生选择</el-tag>
              </div>
            </div>
            <!-- LC_DYNAMIC_END -->
          </el-card>

          <!-- 答卷大题记录区块 -->
          <el-card class="related-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <span><i class="el-icon-s-operation"></i> 答卷大题记录</span>
                <el-button type="primary" size="small" @click="openSectionRecord">
                  <i class="el-icon-view"></i> 查看大题记录
                </el-button>
              </div>
            </template>
            <!-- LC_DYNAMIC_START: relate_lc_djdtjl_detail -->
            <el-descriptions :column="2" border
                              data-lc-type="relate" data-lc-table="lc_djdtjl" data-lc-desc="答卷大题记录关联信息展示">
              <el-descriptions-item label="大题名称">{{ sectionRecord.dtmc || '-' }}</el-descriptions-item>
              <el-descriptions-item label="大题类型">{{ sectionRecord.category_id || '-' }}</el-descriptions-item>
              <el-descriptions-item label="满分">{{ sectionRecord.mrfz || '-' }}</el-descriptions-item>
              <el-descriptions-item label="得分">{{ sectionRecord.dtdf || '-' }}</el-descriptions-item>
              <el-descriptions-item label="答题状态">
                <el-tag :type="sectionRecord.dtzt === 3 ? 'success' : 'warning'">{{ getAnswerStatusLabel(sectionRecord.dtzt) }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="阅卷状态">{{ getReviewStatusLabel(sectionRecord.yjzt) }}</el-descriptions-item>
            </el-descriptions>
            <!-- LC_DYNAMIC_END -->
          </el-card>

          <!-- 答卷记录区块 -->
          <el-card class="related-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <span><i class="el-icon-s-data"></i> 答卷记录</span>
                <el-button type="primary" size="small" @click="openExamRecord">
                  <i class="el-icon-view"></i> 查看答卷记录
                </el-button>
              </div>
            </template>
            <!-- LC_DYNAMIC_START: relate_lc_djjl_detail -->
            <el-descriptions :column="2" border
                              data-lc-type="relate" data-lc-table="lc_djjl" data-lc-desc="答卷记录关联信息展示">
              <el-descriptions-item label="答卷编号/试卷ID">{{ examRecord.title || '-' }}</el-descriptions-item>
              <el-descriptions-item label="考生ID">{{ examRecord.ksid || '-' }}</el-descriptions-item>
              <el-descriptions-item label="考场ID">{{ examRecord.kcid || '-' }}</el-descriptions-item>
              <el-descriptions-item label="开始时间">{{ examRecord.kssj || '-' }}</el-descriptions-item>
              <el-descriptions-item label="结束时间">{{ examRecord.jssj || '-' }}</el-descriptions-item>
              <el-descriptions-item label="用时(分钟)">{{ examRecord.sysj || '-' }}</el-descriptions-item>
              <el-descriptions-item label="总分">{{ examRecord.zdf || '-' }}</el-descriptions-item>
              <el-descriptions-item label="得分">{{ examRecord.dqfz || '-' }}</el-descriptions-item>
              <el-descriptions-item label="是否及格">
                <el-tag :type="examRecord.sfjg ? 'success' : 'danger'">{{ examRecord.sfjg ? '及格' : '不及格' }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="阅卷状态">{{ getReviewStatusLabel(examRecord.yjzt) }}</el-descriptions-item>
            </el-descriptions>
            <!-- LC_DYNAMIC_END -->
          </el-card>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 试题详情弹窗 -->
    <el-dialog v-model="questionDialogVisible" title="试题详情" width="800px" destroy-on-close
               @close="handleDialogClose('question')">
      <!-- LC_DYNAMIC_START: relate_lc_stgl_dialog -->
      <div data-lc-type="relate" data-lc-table="lc_stgl" data-lc-desc="试题详情弹窗内容">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="试题名称">{{ questionInfo.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="试题编号">{{ questionInfo.stbh || '-' }}</el-descriptions-item>
          <el-descriptions-item label="试题类型">{{ getQuestionTypeLabel(questionInfo.stlx) }}</el-descriptions-item>
          <el-descriptions-item label="难度等级">{{ questionInfo.nddj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="建议分数">{{ questionInfo.sjfs || '-' }}</el-descriptions-item>
          <el-descriptions-item label="是否启用">
            <el-tag :type="questionInfo.sfqy ? 'success' : 'info'">{{ questionInfo.sfqy ? '启用' : '停用' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="试题内容" :span="2">
            <div v-html="questionInfo.stnr || '-'" style="max-height:300px;overflow-y:auto;"></div>
          </el-descriptions-item>
          <el-descriptions-item label="参考答案" :span="2">
            <div v-html="questionInfo.da || '-'"></div>
          </el-descriptions-item>
          <el-descriptions-item label="解析" :span="2">
            <div v-html="questionInfo.jx || '-'"></div>
          </el-descriptions-item>
        </el-descriptions>
        <div class="options-list-dialog">
          <div class="options-title">试题选项</div>
          <div v-for="opt in optionList" :key="opt.id || opt.xxbh"
               class="option-item"
               :class="{ 'selected-option': isUserSelectedOption(opt.xxbh), 'correct-option': opt.sfzq }">
            <span class="option-badge">{{ opt.xxbh }}</span>
            <span class="option-content">{{ opt.xxnr }}</span>
            <el-tag v-if="opt.sfzq" type="success" size="small">正确答案</el-tag>
            <el-tag v-if="isUserSelectedOption(opt.xxbh)" type="warning" size="small">考生选择</el-tag>
          </div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="questionDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 答卷大题记录详情弹窗 -->
    <el-dialog v-model="sectionDialogVisible" title="答卷大题记录详情" width="700px" destroy-on-close
               @close="handleDialogClose('section')">
      <!-- LC_DYNAMIC_START: relate_lc_djdtjl_dialog -->
      <div data-lc-type="relate" data-lc-table="lc_djdtjl" data-lc-desc="答卷大题记录详情弹窗内容">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="大题名称">{{ sectionRecord.dtmc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="大题类型">{{ sectionRecord.category_id || '-' }}</el-descriptions-item>
          <el-descriptions-item label="大题序号">{{ sectionRecord.dtpx || '-' }}</el-descriptions-item>
          <el-descriptions-item label="满分">{{ sectionRecord.mrfz || '-' }}</el-descriptions-item>
          <el-descriptions-item label="得分">{{ sectionRecord.dtdf || '-' }}</el-descriptions-item>
          <el-descriptions-item label="答题状态">{{ getAnswerStatusLabel(sectionRecord.dtzt) }}</el-descriptions-item>
          <el-descriptions-item label="阅卷人">{{ sectionRecord.yjr || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷状态">{{ getReviewStatusLabel(sectionRecord.yjzt) }}</el-descriptions-item>
          <el-descriptions-item label="阅卷时间">{{ sectionRecord.yjsj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷评语" :span="2">{{ sectionRecord.yjpy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷备注" :span="2">{{ sectionRecord.yjbz || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="sectionDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 答卷记录详情弹窗 -->
    <el-dialog v-model="examDialogVisible" title="答卷记录详情" width="700px" destroy-on-close
               @close="handleDialogClose('exam')">
      <!-- LC_DYNAMIC_START: relate_lc_djjl_dialog -->
      <div data-lc-type="relate" data-lc-table="lc_djjl" data-lc-desc="答卷记录详情弹窗内容">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="试卷ID/答卷编号">{{ examRecord.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="考生ID">{{ examRecord.ksid || '-' }}</el-descriptions-item>
          <el-descriptions-item label="考场ID">{{ examRecord.kcid || '-' }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ examRecord.kssj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ examRecord.jssj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="用时(分钟)">{{ examRecord.sysj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="总分">{{ examRecord.zdf || '-' }}</el-descriptions-item>
          <el-descriptions-item label="得分">{{ examRecord.dqfz || '-' }}</el-descriptions-item>
          <el-descriptions-item label="及格分">{{ examRecord.jgfz || '-' }}</el-descriptions-item>
          <el-descriptions-item label="是否及格">
            <el-tag :type="examRecord.sfjg ? 'success' : 'danger'">{{ examRecord.sfjg ? '及格' : '不及格' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="交卷时间">{{ examRecord.jjsj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷人">{{ examRecord.yjr || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷状态">{{ getReviewStatusLabel(examRecord.yjzt) }}</el-descriptions-item>
          <el-descriptions-item label="阅卷时间">{{ examRecord.yjsj || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷评语" :span="2">{{ examRecord.yjpy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="阅卷备注" :span="2">{{ examRecord.yjbz || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="examDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import Editor from '@/components/Editor';
import RelatedField from '@/components/RelatedField';

const route = useRoute();
const router = useRouter();

// 当前激活页签
const activeTab = ref('record');

// 表单数据
const formRef = ref(null);
const form = reactive({
  title: '',
  summary: '',
  category_id: null,
  attachment: '',
  dtid: '',
  stid: '',
  stpx: 1,
  mrfz: 0,
  yhd: '',
  xxda: '',
  sfzq: false,
  dtdf: 0,
  yhsj: 0,
  stnr: '',
  yjr: null,
  yjzt: null,
  yjsj: '',
  yjpy: '',
  yjbz: ''
});

// 关联信息
const relatedInfo = reactive({
  dtmc: '', // 大题名称
  djbh: '' // 答卷编号
});

const questionInfo = reactive({
  title: '',
  stbh: '',
  stlx: null,
  nddj: '',
  sjfs: 0,
  sfqy: true,
  category_id: null,
  stnr: '',
  da: '',
  jx: ''
});

const sectionRecord = reactive({
  dtmc: '',
  category_id: null,
  dtpx: 0,
  mrfz: 0,
  dtdf: 0,
  dtzt: null,
  yjr: null,
  yjzt: null,
  yjsj: '',
  yjpy: '',
  yjbz: ''
});

const examRecord = reactive({
  title: '',
  ksid: null,
  kcid: '',
  kssj: '',
  jssj: '',
  sysj: 0,
  zdf: 0,
  dqfz: 0,
  jgfz: 0,
  sfjg: false,
  jjsj: '',
  yjr: null,
  yjzt: null,
  yjsj: '',
  yjpy: '',
  yjbz: ''
});

// 试题选项列表
const optionList = ref([]);

// 分组折叠状态
const sectionCollapsed = reactive({
  basic: false,
  answer: false,
  review: false
});

// 弹窗状态
const questionDialogVisible = ref(false);
const sectionDialogVisible = ref(false);
const examDialogVisible = ref(false);

// 保存加载状态
const saveLoading = ref(false);

// 当前记录ID
const recordId = computed(() => route.query.id || route.params.id || '');

// 校验规则
const rules = {
  dtdf: [
    { required: true, message: '请输入得分', trigger: 'blur' },
    { type: 'number', min: 0, message: '得分不能为负数', trigger: 'blur' }
  ],
  yjzt: [
    { required: true, message: '请选择阅卷状态', trigger: 'change' }
  ],
  yjsj: [
    { required: false, message: '请选择阅卷时间', trigger: 'change' }
  ]
};

// 判断用户是否选择了该选项
const isUserSelectedOption = (optBh) => {
  if (!form.yhd) return false;
  const userChoices = form.yhd.split(/[,，、\s]+/).filter(Boolean);
  return userChoices.includes(optBh);
};

// 获取试题类型标签
const getQuestionTypeLabel = (val) => {
  const map = { 1: '单选题', 2: '多选题', 3: '判断题', 4: '填空题', 5: '简答题', 6: '综合题' };
  return map[val] || '-';
};

// 获取答题状态标签
const getAnswerStatusLabel = (val) => {
  const map = { 1: '未答', 2: '部分作答', 3: '已答', 4: '待批阅' };
  return map[val] || '-';
};

// 获取阅卷状态标签
const getReviewStatusLabel = (val) => {
  const map = { 1: '待阅', 2: '阅卷中', 3: '已阅', 4: '复核中', 5: '已复核' };
  return map[val] || '-';
};

// 切换分组展开收起
const toggleSection = (key) => {
  sectionCollapsed[key] = !sectionCollapsed[key];
};

// 得分变化时自动判断是否正确
const handleScoreChange = (val) => {
  form.sfzq = val > 0;
};

// 获取详情数据
const getDetail = async () => {
  if (!recordId.value) return;
  try {
    // 模拟获取主表数据
    await loadMockData();
    // 实际项目中调用API:
    // const res = await request.get(`/lowCode/data/lc_djstjl/${recordId.value}`);
    // if (res.code === 200) { Object.assign(form, res.data); }
  } catch (error) {
    console.error('获取详情失败:', error);
  }
};

// 加载模拟数据
const loadMockData = async () => {
  await new Promise(resolve => setTimeout(resolve, 300));

  // 主表数据
  Object.assign(form, {
    title: 'DJ-2026-0001',
    summary: '考生张三在2026年第一季度在线考试中的答卷试题记录',
    category_id: 1,
    attachment: '',
    dtid: 'DT-001',
    stid: 'ST-001',
    stpx: 1,
    mrfz: 10,
    yhd: 'A',
    xxda: 'A',
    sfzq: true,
    dtdf: 8,
    yhsj: 45,
    stnr: '<p>本题考查了计算机网络的基础知识，正确答案为A选项。</p><p><strong>考生作答分析：</strong>考生正确理解了题意，选择了正确的选项。</p>',
    yjr: 1001,
    yjzt: 3,
    yjsj: '2026-08-25',
    yjpy: '作答思路清晰，基础扎实，继续保持。',
    yjbz: '该题得分已确认，无需复核。'
  });

  // 关联大题信息
  Object.assign(relatedInfo, {
    dtmc: '第一大题：基础知识选择题',
    djbh: 'DJ-2026-0001'
  });

  // 试题详情
  Object.assign(questionInfo, {
    title: '计算机网络基础概念',
    stbh: 'ST-0001',
    stlx: 1,
    nddj: '简单',
    sjfs: 10,
    sfqy: true,
    category_id: 101,
    stnr: '<p>下列哪一项是计算机网络的主要功能？</p><p>A. 数据通信</p><p>B. 文件管理</p><p>C. 设备驱动</p><p>D. 进程调度</p>',
    da: '<p><strong>A</strong></p><p>解析：计算机网络的主要功能包括数据通信、资源共享、分布式处理等，其中数据通信是最基本的功能。</p>',
    jx: '<p>本题考查计算机网络的主要功能。选项B文件管理是操作系统的功能，选项C设备驱动是操作系统内核的功能，选项D进程调度也是操作系统的功能。正确答案为A。</p>'
  });

  // 试题选项列表
  optionList.value = [
    { id: 1, xxbh: 'A', xxnr: '数据通信', sfzq: true, xxpx: 1, summary: '' },
    { id: 2, xxbh: 'B', xxnr: '文件管理', sfzq: false, xxpx: 2, summary: '' },
    { id: 3, xxbh: 'C', xxnr: '设备驱动', sfzq: false, xxpx: 3, summary: '' },
    { id: 4, xxbh: 'D', xxnr: '进程调度', sfzq: false, xxpx: 4, summary: '' }
  ];

  // 答卷大题记录
  Object.assign(sectionRecord, {
    dtmc: '第一大题：基础知识选择题',
    category_id: 1,
    dtpx: 1,
    mrfz: 50,
    dtdf: 42,
    dtzt: 3,
    yjr: 1001,
    yjzt: 3,
    yjsj: '2026-08-25',
    yjpy: '大题整体作答情况良好。',
    yjbz: ''
  });

  // 答卷记录
  Object.assign(examRecord, {
    title: 'SJ-2026-001',
    ksid: 2001,
    kcid: 'KC-001',
    kssj: '2026-08-20 09:00:00',
    jssj: '2026-08-20 10:30:00',
    sysj: 90,
    zdf: 100,
    dqfz: 85,
    jgfz: 60,
    sfjg: true,
    jjsj: '2026-08-20 10:25:00',
    yjr: 1001,
    yjzt: 3,
    yjsj: '2026-08-25',
    yjpy: '整体表现优秀，基础扎实。',
    yjbz: ''
  });
};

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
    saveLoading.value = true;

    // 模拟API调用
    await new Promise(resolve => setTimeout(resolve, 500));

    // 实际项目中:
    // const res = await request.put(`/lowCode/data/lc_djstjl/${recordId.value}`, form);
    // if (res.code === 200) { ... }

    ElMessage.success('阅卷信息保存成功');

    // 联动更新答卷大题记录得分汇总
    await updateSectionScoreSummary();
    // 联动更新答卷记录总分和得分汇总
    await updateExamScoreSummary();
    // 检查错题记录
    await checkWrongQuestion();

    // 刷新详情
    await getDetail();
  } catch (error) {
    if (error !== false && error !== 'cancel') {
      ElMessage.error('保存失败，请稍后重试');
    }
  } finally {
    saveLoading.value = false;
  }
};

// 联动更新答卷大题记录得分汇总
const updateSectionScoreSummary = async () => {
  // 模拟API调用
  await new Promise(resolve => setTimeout(resolve, 200));
  console.log('联动更新答卷大题记录得分汇总:', { dtid: form.dtid, dtdf: form.dtdf });
};

// 联动更新答卷记录总分和得分汇总
const updateExamScoreSummary = async () => {
  // 模拟API调用
  await new Promise(resolve => setTimeout(resolve, 200));
  console.log('联动更新答卷记录总分:', { title: form.title, dtdf: form.dtdf });
};

// 检查错题记录
const checkWrongQuestion = async () => {
  if (form.dtdf === 0) {
    // 模拟API调用
    await new Promise(resolve => setTimeout(resolve, 200));
    console.log('检测到答错，自动新增错题记录');
    ElMessage.info('该题答错，已自动记录到错题管理');
  }
};

// 返回列表页
const handleBack = () => {
  router.push({ path: '/exam/answer-question-record', query: { noLayout: 1 } });
};

// 打开试题详情弹窗
const openQuestionDetail = () => {
  questionDialogVisible.value = true;
};

// 打开答卷大题记录弹窗
const openSectionRecord = () => {
  sectionDialogVisible.value = true;
};

// 打开答卷记录弹窗
const openExamRecord = () => {
  examDialogVisible.value = true;
};

// 弹窗关闭统一刷新
const handleDialogClose = (type) => {
  // 弹窗关闭后刷新关联数据
  getDetail();
  if (type === 'question') {
    // 试题详情弹窗关闭，刷新试题选项数据
    loadMockData();
  }
};

// 初始化
onMounted(() => {
  getDetail();
});
</script>

<style scoped>
.app-container {
  padding: 20px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

/* 分组样式 */
.section-group {
  margin-bottom: 24px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  overflow: hidden;
}

.section-header {
  display: flex;
  align-items: center;
  padding: 14px 20px;
  background: linear-gradient(135deg, #e8f4fd 0%, #f0f8ff 100%);
  border-bottom: 1px solid #dceefb;
  cursor: pointer;
  user-select: none;
}

.section-icon {
  margin-right: 10px;
  color: #409eff;
  font-size: 16px;
}

.section-title {
  flex: 1;
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}

.section-toggle {
  cursor: pointer;
  color: #909399;
  font-size: 14px;
  transition: color 0.3s;
}

.section-toggle:hover {
  color: #409eff;
}

.section-group .el-row {
  padding: 20px;
}

/* 表单底部按钮 */
.form-footer {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding: 20px 0;
  background: #fff;
  border-radius: 8px;
  margin-top: 8px;
}

/* 关联信息页签 */
.related-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 8px 0;
}

.related-card {
  border-radius: 8px;
}

.related-card .card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.related-card .card-header span {
  font-weight: 600;
  font-size: 15px;
}

.related-card .card-header span i {
  margin-right: 8px;
  color: #409eff;
}

/* 试题选项高亮 */
.options-highlight,
.options-list-dialog {
  margin-top: 16px;
  padding: 12px;
  background: #fafbfc;
  border-radius: 6px;
  border: 1px solid #ebeef5;
}

.options-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 10px;
  color: #303133;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  margin-bottom: 6px;
  border-radius: 4px;
  border: 1px solid #e4e7ed;
  background: #fff;
  transition: all 0.2s;
}

.option-item.selected-option {
  border-color: #e6a23c;
  background: #fdf6ec;
}

.option-item.correct-option {
  border-color: #67c23a;
  background: #f0f9eb;
}

.option-item.selected-option.correct-option {
  border-color: #409eff;
  background: #ecf5ff;
}

.option-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  font-weight: 600;
  font-size: 13px;
  flex-shrink: 0;
}

.option-content {
  flex: 1;
  font-size: 14px;
  color: #606266;
}

/* 富文本编辑器只读样式 */
:deep(.editor-container) {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

/* 描述列表样式 */
:deep(.el-descriptions__label) {
  font-weight: 600;
  background: #f5f7fa;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .section-group .el-col {
    margin-bottom: 8px;
  }
}

/* 滚动条优化 */
.related-container {
  scrollbar-width: thin;
}

.related-container::-webkit-scrollbar {
  width: 6px;
}

.related-container::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}
</style>


















































































































































































































































































































































































































































































































