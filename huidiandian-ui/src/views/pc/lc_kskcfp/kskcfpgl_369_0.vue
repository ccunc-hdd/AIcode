<template>
  <div class="app-container">
    <title>考试考场分配管理 - 在线学习考试系统</title>
    <meta name="keywords" content="考试考场分配,在线考试,考场管理,监考管理">
    <meta name="description" content="在线考试考场分配管理页面，支持按考场、用户、分配方式、监控状态等条件查询考试分配数据，实现试卷、考场与考生之间的批量关联匹配，支持增删改和导入导出操作。">

    <div class="layout-wrapper">
      <!-- 左侧树区域 -->
      <div class="left-tree-panel">
        <!-- LC_DYNAMIC_START: tree_lc_kcgl -->
        <div class="tree-header" data-lc-type="tree" data-lc-table="lc_kcgl" data-lc-desc="考场分类树">
          <i class="el-icon-office-building"></i>
          <span>考场导航</span>
        </div>
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="{ label: 'name', value: 'id', children: 'children' }"
          node-key="id"
          highlight-current
          default-expand-all
          :expand-on-click-node="false"
          @node-click="handleTreeNodeClick"
          class="exam-room-tree"
        >
          <template #default="{ data }">
            <div class="tree-node-card" :class="{ 'is-current': currentNodeKey === data.id }">
              <i :class="getTreeIcon(data)" class="tree-node-icon"></i>
              <span class="tree-node-label">{{ data.name }}</span>
            </div>
          </template>
        </el-tree>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 右侧业务区域 -->
      <div class="right-business-panel">
        <!-- 查询条件区 -->
        <!-- LC_DYNAMIC_START: query_lc_kskcfp -->
        <el-form :inline="true" :model="queryParams" data-lc-type="query" data-lc-desc="考试考场分配查询过滤" class="query-form">
          <el-form-item label="用户ID" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入用户ID" clearable style="width: 150px;" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="考场" prop="room_id">
            <el-select v-model="queryParams.room_id" placeholder="请选择考场" clearable style="width: 180px;">
              <el-option label="全部" :value="''" />
              <el-option v-for="room in roomList" :key="room.id" :label="room.title" :value="room.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="分配方式" prop="assign_type">
            <el-select v-model="queryParams.assign_type" placeholder="请选择分配方式" clearable style="width: 140px;">
              <el-option label="全部" :value="''" />
              <el-option label="人工分配" value="manual" />
              <el-option label="学员申请" value="application" />
              <el-option label="其他" value="other" />
            </el-select>
          </el-form-item>
          <el-form-item label="监控状态" prop="jkzt">
            <el-select v-model="queryParams.jkzt" placeholder="请选择监控状态" clearable style="width: 130px;">
              <el-option label="全部" :value="''" />
              <el-option label="在线" value="online" />
              <el-option label="离线" value="offline" />
              <el-option label="交卷" value="submitted" />
              <el-option label="异常" value="abnormal" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
            <el-button type="warning" plain icon="el-icon-more" @click="drawerVisible = true">高级查询</el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- 操作按钮区 -->
        <div class="action-bar">
          <el-button type="primary" icon="el-icon-plus" @click="handleAdd">添加</el-button>
          <el-button type="success" icon="el-icon-edit" @click="handleEdit" :disabled="!selectedRow">修改</el-button>
          <el-button type="info" icon="el-icon-view" @click="handleView" :disabled="!selectedRow">查看</el-button>
          <el-button type="danger" icon="el-icon-delete" @click="handleDelete" :disabled="!selectedRow">删除</el-button>
          <el-button type="warning" icon="el-icon-s-operation" @click="handleBatchAssign">分配考场</el-button>
          <el-button type="primary" plain icon="el-icon-upload2" @click="importVisible = true">导入</el-button>
          <el-button type="success" plain icon="el-icon-download" @click="handleExport">导出</el-button>
        </div>

        <!-- 表格区域 -->
        <!-- LC_DYNAMIC_START: table_lc_kskcfp -->
        <el-table
          ref="tableRef"
          :data="dataList"
          v-loading="loading"
          border
          stripe
          highlight-current-row
          data-lc-type="table"
          data-lc-table="lc_kskcfp"
          data-lc-desc="考试考场分配列表"
          style="width: 100%;"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" align="center" fixed="left" />
          <el-table-column type="index" label="序号" width="60" align="center" fixed="left" />
          <el-table-column prop="title" label="用户ID" min-width="120" align="center">
            <template #default="{ row }">
              <el-link type="primary" @click="handleViewByUser(row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="room_id" label="考场名称" width="200" align="center" :formatter="formatRoomName" />
          <el-table-column prop="assign_type" label="分配方式" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="getAssignTypeTag(row.assign_type)" size="small">{{ getAssignTypeLabel(row.assign_type) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="category_id" label="考试状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="getExamStatusTag(row.category_id)" size="small">{{ getExamStatusLabel(row.category_id) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="jkzt" label="监控状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getMonitorStatusTag(row.jkzt)" size="small">{{ getMonitorStatusLabel(row.jkzt) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="dqdf" label="当前得分" width="100" align="center">
            <template #default="{ row }">
              <span :style="{ color: row.dqdf >= 60 ? '#67c23a' : '#f56c6c', fontWeight: 'bold' }">{{ row.dqdf ?? '-' }}</span>
            </template>
          </el-table-column>
        </el-table>
        <!-- LC_DYNAMIC_END -->

        <!-- 分页 -->
        <div class="pagination-wrapper">
          <el-pagination
            :current-page="queryParams.pageNum"
            :page-size="queryParams.pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </div>
      </div>
    </div>

    <!-- 添加/修改/查看表单弹窗 -->
    <el-dialog
      v-model="formDialogVisible"
      :title="formDialogTitle"
      width="90%"
      top="5vh"
      destroy-on-close
      @close="handleDialogClose"
      class="form-dialog"
    >
      <!-- LC_DYNAMIC_START: form_lc_kskcfp -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        data-lc-type="form"
        data-lc-table="lc_kskcfp"
        data-lc-desc="考试考场分配保存表单"
        class="assign-form"
      >
        <el-row :gutter="16">
          <el-col :span="8">
            <!-- LC_DYNAMIC_START: relate_sys_user_title -->
            <el-form-item label="用户ID" prop="title" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="用户ID选择">
              <el-select v-model="form.title" placeholder="请选择用户" filterable clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option v-for="user in userList" :key="user.id" :label="`${user.user_name} (${user.nick_name})`" :value="user.user_name" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="8">
            <!-- LC_DYNAMIC_START: relate_lc_kcgl_room_id -->
            <el-form-item label="考场" prop="room_id" data-lc-type="relate" data-lc-table="lc_kcgl" data-lc-desc="考场选择">
              <el-select v-model="form.room_id" placeholder="请选择考场" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option v-for="room in roomList" :key="room.id" :label="room.title" :value="room.id" />
              </el-select>
            </el-form-item>
            <!-- LC_DYNAMIC_END -->
          </el-col>
          <el-col :span="8">
            <el-form-item label="考试状态" prop="category_id">
              <el-select v-model="form.category_id" placeholder="请选择考试状态" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option label="待考试" value="pending" />
                <el-option label="考试中" value="in_progress" />
                <el-option label="已交卷" value="submitted" />
                <el-option label="已完成" value="completed" />
                <el-option label="已取消" value="cancelled" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="分配方式" prop="assign_type">
              <el-select v-model="form.assign_type" placeholder="请选择分配方式" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option label="人工分配" value="manual" />
                <el-option label="学员申请" value="application" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="开始时间" prop="start_time">
              <el-date-picker v-model="form.start_time" type="datetime" placeholder="请选择开始时间" style="width: 100%;" :disabled="formMode === 'view'" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结束时间" prop="end_time">
              <el-date-picker v-model="form.end_time" type="datetime" placeholder="请选择结束时间" style="width: 100%;" :disabled="formMode === 'view'" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="课程ID" prop="course_id">
              <el-select v-model="form.course_id" placeholder="请选择课程" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option v-for="course in courseList" :key="course.id" :label="course.title" :value="course.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="培训班ID" prop="class_id">
              <el-select v-model="form.class_id" placeholder="请选择培训班" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option v-for="cls in classList" :key="cls.id" :label="cls.title" :value="cls.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="考试成绩" prop="score">
              <el-input-number v-model="form.score" :min="0" :max="1000" :precision="1" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="监控状态" prop="jkzt">
              <el-select v-model="form.jkzt" placeholder="请选择监控状态" clearable style="width: 100%;" :disabled="formMode === 'view'">
                <el-option label="在线" value="online" />
                <el-option label="离线" value="offline" />
                <el-option label="交卷" value="submitted" />
                <el-option label="异常" value="abnormal" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="进入时间" prop="jrsj">
              <el-date-picker v-model="form.jrsj" type="datetime" placeholder="请选择进入时间" style="width: 100%;" :disabled="formMode === 'view'" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="离开时间" prop="lksj">
              <el-date-picker v-model="form.lksj" type="datetime" placeholder="请选择离开时间" style="width: 100%;" :disabled="formMode === 'view'" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="交卷时间" prop="submit_time">
              <el-date-picker v-model="form.submit_time" type="datetime" placeholder="请选择交卷时间" style="width: 100%;" :disabled="formMode === 'view'" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="答题用时(分钟)" prop="answer_duration">
              <el-input-number v-model="form.answer_duration" :min="0" :max="999" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="当前得分" prop="dqdf">
              <el-input-number v-model="form.dqdf" :min="0" :max="1000" :precision="1" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="切屏次数" prop="qps">
              <el-input-number v-model="form.qps" :min="0" :max="999" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="离开次数" prop="lkcs">
              <el-input-number v-model="form.lkcs" :min="0" :max="999" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="已答数量" prop="ydsl">
              <el-input-number v-model="form.ydsl" :min="0" :max="999" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="总题数" prop="ztsl">
              <el-input-number v-model="form.ztsl" :min="0" :max="999" style="width: 100%;" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item label="开关状态">
              <el-space :size="20" wrap>
                <el-checkbox v-model="form.submit_flag" :disabled="formMode === 'view'">是否交卷</el-checkbox>
                <el-checkbox v-model="form.absent_flag" :disabled="formMode === 'view'">是否缺考</el-checkbox>
                <el-checkbox v-model="form.violation_flag" :disabled="formMode === 'view'">是否违纪</el-checkbox>
                <el-checkbox v-model="form.ycbs" :disabled="formMode === 'view'">异常标记</el-checkbox>
              </el-space>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="备注说明" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="请输入备注说明" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="监考备注" prop="bz">
              <el-input v-model="form.bz" type="textarea" :rows="2" placeholder="请输入监考备注" :disabled="formMode === 'view'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="附件资料" prop="attachment">
              <el-upload
                :disabled="formMode === 'view'"
                :auto-upload="false"
                :limit="3"
                list-type="text"
                accept=".pdf,.doc,.docx,.xls,.xlsx,.zip,.rar"
                style="width: 100%;"
              >
                <el-button size="small" :disabled="formMode === 'view'">选择文件</el-button>
                <template #tip>
                  <div class="el-upload__tip">支持PDF、Word、Excel、压缩包等格式，单个不超过50MB</div>
                </template>
              </el-upload>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button v-if="formMode !== 'view'" type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 分配考场弹窗 -->
    <el-dialog
      v-model="batchAssignVisible"
      title="分配考场"
      width="600px"
      top="15vh"
      destroy-on-close
      @close="handleDialogClose"
    >
      <!-- LC_DYNAMIC_START: form_lc_kskcfp_batch -->
      <el-form ref="batchAssignRef" :model="batchAssignForm" :rules="batchAssignRules" label-width="90px" data-lc-type="form" data-lc-table="lc_kskcfp" data-lc-desc="批量分配考场表单">
        <el-form-item label="选择用户" prop="userIds">
          <el-select v-model="batchAssignForm.userIds" multiple filterable placeholder="请选择用户（可多选）" style="width: 100%;" collapse-tags>
            <el-option v-for="user in userList" :key="user.id" :label="`${user.user_name} (${user.nick_name})`" :value="user.user_name" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择考场" prop="room_id">
          <el-select v-model="batchAssignForm.room_id" placeholder="请选择考场" clearable style="width: 100%;">
            <el-option v-for="room in roomList" :key="room.id" :label="room.title" :value="room.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分配方式" prop="assign_type">
          <el-select v-model="batchAssignForm.assign_type" placeholder="请选择分配方式" clearable style="width: 100%;">
            <el-option label="人工分配" value="manual" />
            <el-option label="学员申请" value="application" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="考试状态" prop="category_id">
          <el-select v-model="batchAssignForm.category_id" placeholder="请选择考试状态" clearable style="width: 100%;">
            <el-option label="待考试" value="pending" />
            <el-option label="考试中" value="in_progress" />
            <el-option label="已交卷" value="submitted" />
            <el-option label="已完成" value="completed" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="start_time">
          <el-date-picker v-model="batchAssignForm.start_time" type="datetime" placeholder="请选择开始时间" style="width: 100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间" prop="end_time">
          <el-date-picker v-model="batchAssignForm.end_time" type="datetime" placeholder="请选择结束时间" style="width: 100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="batchAssignVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchSubmitLoading" @click="handleBatchAssignSubmit">确定分配</el-button>
      </template>
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog
      v-model="importVisible"
      title="导入考试考场分配数据"
      width="500px"
      top="20vh"
      destroy-on-close
      @close="handleDialogClose"
    >
      <div class="import-content">
        <p class="import-tip">请先下载模板，填写数据后上传Excel文件进行导入。</p>
        <el-button type="primary" plain icon="el-icon-download" @click="handleDownloadTemplate">下载模板</el-button>
        <el-divider />
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          action="#"
          :on-change="handleImportFileChange"
          :file-list="importFileList"
          drag
        >
          <i class="el-icon-upload"></i>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx / .xls 格式，文件大小不超过10MB</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importLoading" @click="handleImportSubmit">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      direction="rtl"
      size="420px"
      :with-header="true"
    >
      <!-- LC_DYNAMIC_START: query_advanced_lc_kskcfp -->
      <el-form ref="advancedFormRef" :model="advancedParams" label-width="90px" data-lc-type="query" data-lc-desc="考试考场分配高级查询过滤" class="advanced-query-form">
        <el-form-item label="考试状态" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择考试状态" clearable style="width: 100%;">
            <el-option label="待考试" value="pending" />
            <el-option label="考试中" value="in_progress" />
            <el-option label="已交卷" value="submitted" />
            <el-option label="已完成" value="completed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="start_time">
          <el-date-picker v-model="advancedParams.start_time" type="datetime" placeholder="请选择开始时间" style="width: 100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间" prop="end_time">
          <el-date-picker v-model="advancedParams.end_time" type="datetime" placeholder="请选择结束时间" style="width: 100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="是否交卷" prop="submit_flag">
          <el-select v-model="advancedParams.submit_flag" placeholder="请选择" clearable style="width: 100%;">
            <el-option label="是" :value="true" />
            <el-option label="否" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否缺考" prop="absent_flag">
          <el-select v-model="advancedParams.absent_flag" placeholder="请选择" clearable style="width: 100%;">
            <el-option label="是" :value="true" />
            <el-option label="否" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否违纪" prop="violation_flag">
          <el-select v-model="advancedParams.violation_flag" placeholder="请选择" clearable style="width: 100%;">
            <el-option label="是" :value="true" />
            <el-option label="否" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleAdvancedQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleAdvancedReset">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

// ==================== 常量与模拟数据 ====================

const tableName = 'lc_kskcfp';

// 考场列表（模拟 lc_kcgl 数据）
const roomList = ref([
  { id: 1, title: '2026年期末考试考场A', category_id: 1, sfqy: true, kcbh: 'KCH2026001' },
  { id: 2, title: '2026年期末考试考场B', category_id: 1, sfqy: true, kcbh: 'KCH2026002' },
  { id: 3, title: '2026年模拟考试考场A', category_id: 2, sfqy: true, kcbh: 'KCH2026003' },
  { id: 4, title: '2026年模拟考试考场B', category_id: 2, sfqy: true, kcbh: 'KCH2026004' },
  { id: 5, title: '2026年练习模式考场A', category_id: 3, sfqy: true, kcbh: 'KCH2026005' },
  { id: 6, title: '2026年练习模式考场B', category_id: 3, sfqy: true, kcbh: 'KCH2026006' },
  { id: 7, title: '2026年竞赛模式考场A', category_id: 4, sfqy: true, kcbh: 'KCH2026007' },
  { id: 8, title: '2026年竞赛模式考场B', category_id: 4, sfqy: true, kcbh: 'KCH2026008' }
]);

// 用户列表（模拟 sys_user 数据）
const userList = ref([
  { id: 1, user_name: 'user001', nick_name: '张伟' },
  { id: 2, user_name: 'user002', nick_name: '李娜' },
  { id: 3, user_name: 'user003', nick_name: '王强' },
  { id: 4, user_name: 'user004', nick_name: '刘洋' },
  { id: 5, user_name: 'user005', nick_name: '陈静' },
  { id: 6, user_name: 'user006', nick_name: '杨帆' },
  { id: 7, user_name: 'user007', nick_name: '赵磊' },
  { id: 8, user_name: 'user008', nick_name: '孙丽' },
  { id: 9, user_name: 'user009', nick_name: '周杰' },
  { id: 10, user_name: 'user010', nick_name: '吴婷' },
  { id: 11, user_name: 'user011', nick_name: '郑浩' },
  { id: 12, user_name: 'user012', nick_name: '冯雪' }
]);

// 课程列表（模拟 lc_kc 数据）
const courseList = ref([
  { id: 1, title: 'Vue 3 实战开发' },
  { id: 2, title: 'Java 高级编程' },
  { id: 3, title: 'Python 数据分析' },
  { id: 4, title: 'MySQL 数据库设计' },
  { id: 5, title: 'Linux 运维基础' }
]);

// 培训班列表（模拟 lc_pxb 数据）
const classList = ref([
  { id: 1, title: '2026年春季前端培训班' },
  { id: 2, title: '2026年春季后端培训班' },
  { id: 3, title: '2026年夏季全栈培训班' },
  { id: 4, title: '2026年夏季数据科学培训班' }
]);

// 考试类型映射
const examTypeMap = { 1: '正式考试', 2: '模拟考试', 3: '练习模式', 4: '竞赛模式' };

// 树数据
const treeData = ref([]);
const currentNodeKey = ref(null);

const buildTreeData = () => {
  const typeGroups = {};
  roomList.value.forEach(room => {
    if (!typeGroups[room.category_id]) {
      typeGroups[room.category_id] = [];
    }
    typeGroups[room.category_id].push(room);
  });

  const children = Object.keys(typeGroups).map(typeId => {
    const typeNum = Number(typeId);
    return {
      id: `type_${typeId}`,
      name: examTypeMap[typeNum] || `类型${typeId}`,
      children: typeGroups[typeId].map(room => ({
        id: room.id,
        name: room.title
      }))
    };
  });

  treeData.value = [
    {
      id: 0,
      name: '全部考场',
      children
    }
  ];
};

// ==================== 查询参数 ====================

const queryParams = reactive({
  title: '',
  room_id: '',
  assign_type: '',
  jkzt: '',
  pageNum: 1,
  pageSize: 10
});

const advancedParams = reactive({
  category_id: '',
  start_time: '',
  end_time: '',
  submit_flag: '',
  absent_flag: '',
  violation_flag: ''
});

// ==================== 表格数据 ====================

const loading = ref(false);
const dataList = ref([]);
const total = ref(0);
const selectedRow = ref(null);
const selectedRows = ref([]);

// ==================== 表单弹窗 ====================

const formDialogVisible = ref(false);
const formDialogTitle = ref('');
const formMode = ref('add'); // add / edit / view
const submitLoading = ref(false);
const formRef = ref(null);

const form = reactive({
  id: null,
  title: '',
  summary: '',
  category_id: '',
  attachment: '',
  room_id: null,
  course_id: null,
  class_id: null,
  start_time: '',
  end_time: '',
  assign_type: '',
  score: null,
  submit_flag: false,
  absent_flag: false,
  submit_time: '',
  answer_duration: null,
  violation_flag: false,
  jrsj: '',
  lksj: '',
  jkzt: '',
  qps: 0,
  lkcs: 0,
  ydsl: 0,
  ztsl: 0,
  dqdf: null,
  ycbs: false,
  bz: ''
});

const rules = {
  title: [{ required: true, message: '请选择用户ID', trigger: 'change' }],
  room_id: [{ required: true, message: '请选择考场', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

// ==================== 分配考场弹窗 ====================

const batchAssignVisible = ref(false);
const batchSubmitLoading = ref(false);
const batchAssignRef = ref(null);

const batchAssignForm = reactive({
  userIds: [],
  room_id: null,
  assign_type: '',
  category_id: 'pending',
  start_time: '',
  end_time: ''
});

const batchAssignRules = {
  userIds: [{ required: true, message: '请至少选择一个用户', trigger: 'change', type: 'array' }],
  room_id: [{ required: true, message: '请选择考场', trigger: 'change' }],
  assign_type: [{ required: true, message: '请选择分配方式', trigger: 'change' }]
};

// ==================== 导入弹窗 ====================

const importVisible = ref(false);
const importLoading = ref(false);
const importFileList = ref([]);
const uploadRef = ref(null);

// ==================== 高级查询抽屉 ====================

const drawerVisible = ref(false);
const advancedFormRef = ref(null);

// ==================== 方法 ====================

const getTreeIcon = (data) => {
  if (data.id === 0) return 'el-icon-office-building';
  if (String(data.id).startsWith('type_')) {
    const typeNum = Number(String(data.id).replace('type_', ''));
    if (typeNum === 1) return 'el-icon-document';
    if (typeNum === 2) return 'el-icon-edit';
    if (typeNum === 3) return 'el-icon-s-management';
    return 'el-icon-trophy';
  }
  return 'el-icon-school';
};

const formatRoomName = (row) => {
  const room = roomList.value.find(r => r.id === row.room_id);
  return room ? room.title : '-';
};

const getAssignTypeLabel = (val) => {
  const map = { manual: '人工分配', application: '学员申请', other: '其他' };
  return map[val] || val || '-';
};

const getAssignTypeTag = (val) => {
  const map = { manual: 'primary', application: 'success', other: 'info' };
  return map[val] || 'info';
};

const getExamStatusLabel = (val) => {
  const map = { pending: '待考试', in_progress: '考试中', submitted: '已交卷', completed: '已完成', cancelled: '已取消' };
  return map[val] || val || '-';
};

const getExamStatusTag = (val) => {
  const map = { pending: 'info', in_progress: 'warning', submitted: 'primary', completed: 'success', cancelled: 'danger' };
  return map[val] || 'info';
};

const getMonitorStatusLabel = (val) => {
  const map = { online: '在线', offline: '离线', submitted: '交卷', abnormal: '异常' };
  return map[val] || val || '-';
};

const getMonitorStatusTag = (val) => {
  const map = { online: 'success', offline: 'info', submitted: 'primary', abnormal: 'danger' };
  return map[val] || 'info';
};

// 获取模拟列表数据
const generateMockData = () => {
  const mockList = [];
  const assignTypes = ['manual', 'application', 'other'];
  const examStatuses = ['pending', 'in_progress', 'submitted', 'completed'];
  const monitorStatuses = ['online', 'offline', 'submitted', 'abnormal'];
  const userNames = ['user001', 'user002', 'user003', 'user004', 'user005', 'user006', 'user007', 'user008', 'user009', 'user010', 'user011', 'user012'];

  for (let i = 1; i <= 25; i++) {
    const room = roomList.value[Math.floor(Math.random() * roomList.value.length)];
    const userIdx = Math.floor(Math.random() * userNames.length);
    const assignType = assignTypes[Math.floor(Math.random() * assignTypes.length)];
    const examStatus = examStatuses[Math.floor(Math.random() * examStatuses.length)];
    const monitorStatus = monitorStatuses[Math.floor(Math.random() * monitorStatuses.length)];
    const submitFlag = examStatus === 'submitted' || examStatus === 'completed';
    const absentFlag = Math.random() < 0.08;
    const violationFlag = Math.random() < 0.05;

    const startTime = new Date('2026-08-20T08:00:00');
    startTime.setDate(startTime.getDate() + Math.floor(Math.random() * 7));
    const endTime = new Date(startTime.getTime() + Math.floor(60 + Math.random() * 120) * 60000);
    const submitTime = submitFlag ? new Date(endTime.getTime() - Math.floor(Math.random() * 20) * 60000) : null;

    mockList.push({
      id: i,
      title: userNames[userIdx],
      summary: `第${i}条考试考场分配记录`,
      category_id: examStatus,
      attachment: '',
      room_id: room.id,
      course_id: Math.floor(Math.random() * 5) + 1,
      class_id: Math.floor(Math.random() * 4) + 1,
      start_time: startTime.toISOString().replace('T', ' ').substring(0, 19),
      end_time: endTime.toISOString().replace('T', ' ').substring(0, 19),
      assign_type: assignType,
      score: examStatus === 'completed' || examStatus === 'submitted' ? Math.floor(Math.random() * 30) + 70 : null,
      submit_flag: submitFlag,
      absent_flag: absentFlag,
      submit_time: submitTime ? submitTime.toISOString().replace('T', ' ').substring(0, 19) : null,
      answer_duration: submitFlag ? Math.floor(Math.random() * 100) + 30 : null,
      violation_flag: violationFlag,
      jrsj: startTime.toISOString().replace('T', ' ').substring(0, 19),
      lksj: submitFlag ? submitTime.toISOString().replace('T', ' ').substring(0, 19) : null,
      jkzt: monitorStatus,
      qps: Math.floor(Math.random() * 15),
      lkcs: Math.floor(Math.random() * 8),
      ydsl: Math.floor(Math.random() * 50),
      ztsl: 50,
      dqdf: examStatus === 'completed' || examStatus === 'submitted' ? Math.floor(Math.random() * 30) + 70 : Math.floor(Math.random() * 40) + 20,
      ycbs: violationFlag || Math.random() < 0.06,
      bz: violationFlag ? '考试过程中有异常行为记录' : ''
    });
  }

  return mockList;
};

// 过滤数据
const filterData = (list) => {
  const q = queryParams;
  const adv = advancedParams;
  return list.filter(item => {
    if (q.title && !item.title.includes(q.title)) return false;
    if (q.room_id && item.room_id !== q.room_id) return false;
    if (q.assign_type && item.assign_type !== q.assign_type) return false;
    if (q.jkzt && item.jkzt !== q.jkzt) return false;
    if (adv.category_id && item.category_id !== adv.category_id) return false;
    if (adv.start_time && item.start_time < adv.start_time) return false;
    if (adv.end_time && item.end_time > adv.end_time) return false;
    if (adv.submit_flag !== '' && adv.submit_flag !== null && adv.submit_flag !== undefined) {
      if (item.submit_flag !== adv.submit_flag) return false;
    }
    if (adv.absent_flag !== '' && adv.absent_flag !== null && adv.absent_flag !== undefined) {
      if (item.absent_flag !== adv.absent_flag) return false;
    }
    if (adv.violation_flag !== '' && adv.violation_flag !== null && adv.violation_flag !== undefined) {
      if (item.violation_flag !== adv.violation_flag) return false;
    }
    return true;
  });
};

// 加载列表
const getList = () => {
  loading.value = true;
  setTimeout(() => {
    const allData = generateMockData();
    const filtered = filterData(allData);
    total.value = filtered.length;
    const start = (queryParams.pageNum - 1) * queryParams.pageSize;
    dataList.value = filtered.slice(start, start + queryParams.pageSize);
    loading.value = false;
  }, 300);
};

// 查询
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

// 重置
const handleReset = () => {
  queryParams.title = '';
  queryParams.room_id = '';
  queryParams.assign_type = '';
  queryParams.jkzt = '';
  queryParams.pageNum = 1;
  getList();
};

// 高级查询
const handleAdvancedQuery = () => {
  queryParams.pageNum = 1;
  drawerVisible.value = false;
  getList();
};

// 高级重置
const handleAdvancedReset = () => {
  advancedParams.category_id = '';
  advancedParams.start_time = '';
  advancedParams.end_time = '';
  advancedParams.submit_flag = '';
  advancedParams.absent_flag = '';
  advancedParams.violation_flag = '';
  getList();
};

// 分页
const handleSizeChange = (val) => {
  queryParams.pageSize = val;
  getList();
};

const handleCurrentChange = (val) => {
  queryParams.pageNum = val;
  getList();
};

// 选择
const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
  selectedRow.value = rows.length > 0 ? rows[0] : null;
};

// 树节点点击
const handleTreeNodeClick = (data) => {
  currentNodeKey.value = data.id;
  queryParams.pageNum = 1;
  if (data.id === 0) {
    // 全部考场
    queryParams.room_id = '';
  } else if (String(data.id).startsWith('type_')) {
    // 考试类型节点
    const typeNum = Number(String(data.id).replace('type_', ''));
    const roomIds = roomList.value.filter(r => r.category_id === typeNum).map(r => r.id);
    if (roomIds.length > 0) {
      queryParams.room_id = roomIds[0]; // 默认选中该类型第一个考场
      // 实际过滤时需要支持多个考场，这里简化处理，通过临时存储类型过滤
      queryParams._typeFilter = typeNum;
    } else {
      queryParams.room_id = '';
      queryParams._typeFilter = typeNum;
    }
  } else {
    // 具体考场节点
    queryParams.room_id = data.id;
    queryParams._typeFilter = null;
  }
  getList();
};

// 添加
const handleAdd = () => {
  formMode.value = 'add';
  formDialogTitle.value = '添加考试考场分配';
  Object.assign(form, {
    id: null,
    title: '',
    summary: '',
    category_id: 'pending',
    attachment: '',
    room_id: null,
    course_id: null,
    class_id: null,
    start_time: '',
    end_time: '',
    assign_type: 'manual',
    score: null,
    submit_flag: false,
    absent_flag: false,
    submit_time: '',
    answer_duration: null,
    violation_flag: false,
    jrsj: '',
    lksj: '',
    jkzt: 'offline',
    qps: 0,
    lkcs: 0,
    ydsl: 0,
    ztsl: 50,
    dqdf: null,
    ycbs: false,
    bz: ''
  });
  formDialogVisible.value = true;
};

// 修改
const handleEdit = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  formMode.value = 'edit';
  formDialogTitle.value = '修改考试考场分配';
  Object.assign(form, selectedRow.value);
  formDialogVisible.value = true;
};

// 查看
const handleView = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  formMode.value = 'view';
  formDialogTitle.value = '查看考试考场分配';
  Object.assign(form, selectedRow.value);
  formDialogVisible.value = true;
};

// 查看（用户ID链接点击）
const handleViewByUser = (row) => {
  formMode.value = 'view';
  formDialogTitle.value = '查看考试考场分配';
  Object.assign(form, row);
  formDialogVisible.value = true;
};

// 删除
const handleDelete = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择一条数据');
    return;
  }
  ElMessageBox.confirm(`确认删除用户 ${selectedRow.value.title} 的考场分配记录吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 模拟删除请求
    setTimeout(() => {
      ElMessage.success('删除成功');
      getList();
    }, 300);
  }).catch(() => {});
};

// 分配考场
const handleBatchAssign = () => {
  Object.assign(batchAssignForm, {
    userIds: [],
    room_id: null,
    assign_type: 'manual',
    category_id: 'pending',
    start_time: '',
    end_time: ''
  });
  batchAssignVisible.value = true;
};

// 批量分配提交
const handleBatchAssignSubmit = async () => {
  if (!batchAssignRef.value) return;
  await batchAssignRef.value.validate();
  batchSubmitLoading.value = true;
  setTimeout(() => {
    ElMessage.success(`成功为 ${batchAssignForm.userIds.length} 位用户分配考场`);
    batchSubmitLoading.value = false;
    batchAssignVisible.value = false;
    getList();
  }, 300);
};

// 导入
const handleImportFileChange = (file) => {
  importFileList.value = [file];
};

const handleDownloadTemplate = () => {
  // 模拟下载模板
  ElMessage.success('模板下载已开始');
  // 实际调用：window.open(`/lowCode/data/${tableName}/importTemplate`, '_blank');
};

const handleImportSubmit = () => {
  if (importFileList.value.length === 0) {
    ElMessage.warning('请先选择要上传的文件');
    return;
  }
  importLoading.value = true;
  setTimeout(() => {
    ElMessage.success('导入成功');
    importLoading.value = false;
    importVisible.value = false;
    importFileList.value = [];
    getList();
  }, 500);
};

// 导出
const handleExport = () => {
  ElMessage.success('导出任务已开始，请稍候...');
  // 实际调用：window.open(`/lowCode/data/${tableName}/export?` + new URLSearchParams(queryParams).toString(), '_blank');
};

// 表单提交
const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate();
  submitLoading.value = true;
  setTimeout(() => {
    submitLoading.value = false;
    formDialogVisible.value = false;
    ElMessage.success(formMode.value === 'edit' ? '修改成功' : '添加成功');
    getList();
  }, 300);
};

// 弹窗关闭统一刷新
const handleDialogClose = () => {
  getList();
};

// ==================== 初始化 ====================

onMounted(() => {
  buildTreeData();
  getList();
});
</script>

<style scoped>
.app-container {
  padding: 16px;
  height: 100%;
  background: #f5f7fa;
  overflow: hidden;
}

.layout-wrapper {
  display: flex;
  gap: 16px;
  height: 100%;
}

/* 左侧树区域 */
.left-tree-panel {
  width: 20%;
  min-width: 220px;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow-y: auto;
  scrollbar-width: thin;
  height: 100%;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  font-size: 15px;
  color: #333;
  padding: 8px 12px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 10px;
  background: linear-gradient(90deg, #ecf5ff 0%, #f9fafc 100%);
  border-radius: 6px;
}

.tree-header i {
  color: #409eff;
  font-size: 18px;
}

.exam-room-tree {
  background: transparent;
}

.exam-room-tree :deep(.el-tree-node__content) {
  height: auto;
  min-height: 36px;
  padding: 4px 0;
  border-radius: 6px;
  margin: 2px 0;
  transition: all 0.2s;
}

.exam-room-tree :deep(.el-tree-node__content:hover) {
  background: #f0f7ff;
}

.tree-node-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  width: 100%;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  background: #fafbfc;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  transition: all 0.2s;
  cursor: pointer;
}

.tree-node-card.is-current {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.tree-node-icon {
  color: #409eff;
  font-size: 16px;
  flex-shrink: 0;
}

.tree-node-label {
  font-size: 13px;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 右侧业务区域 */
.right-business-panel {
  width: 80%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  height: 100%;
  overflow: hidden;
}

.query-form {
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.query-form :deep(.el-form-item) {
  margin-bottom: 8px;
  margin-right: 10px;
}

.action-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 4px 0;
}

.action-bar .el-button {
  margin: 0;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

/* 表单弹窗 */
.form-dialog :deep(.el-dialog__body) {
  padding: 16px 20px;
  max-height: calc(90vh - 120px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.assign-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.assign-form :deep(.el-input-number) {
  width: 100%;
}

/* 导入弹窗 */
.import-content {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.import-tip {
  color: #666;
  font-size: 13px;
  margin: 0;
}

/* 高级查询抽屉 */
.advanced-query-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.advanced-query-form :deep(.el-select) {
  width: 100%;
}

.advanced-query-form :deep(.el-date-picker) {
  width: 100%;
}
</style>


















































































































































































































































































































































































































































































































