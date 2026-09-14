<template>
  <div class="wb-detail" :class="{ 'wb-solo': soloMode }">
    
    <div class="wb-body">
      
      <div v-if="!soloMode" class="wb-left-nav">
        <div class="wb-nav-item" :class="{ active: activeNode === 'main' }" @click="selectNavNode('main')">
          <span>{{ mainModuleName }}</span>
        </div>
                <div class="wb-nav-group">
          <div class="wb-nav-group-title" :class="{ expanded: expandedGroups['cat_357720917176094720'] !== false }" @click="toggleGroup('cat_357720917176094720')">
            <span>123</span>
            <span class="wb-nav-caret">{{ expandedGroups['cat_357720917176094720'] === false ? '▸' : '▾' }}</span>
          </div>
          <div v-show="expandedGroups['cat_357720917176094720'] !== false" class="wb-nav-group-body">
            <div class="wb-nav-item" :class="{ active: activeNode === 'lc_zj' }" @click="selectNavNode('lc_zj')">
              <span>课程章节</span>
            </div>
          </div>
        </div>
        <div class="wb-nav-group">
          <div class="wb-nav-group-title" :class="{ expanded: expandedGroups['cat_357720917188677632'] !== false }" @click="toggleGroup('cat_357720917188677632')">
            <span>3333</span>
            <span class="wb-nav-caret">{{ expandedGroups['cat_357720917188677632'] === false ? '▸' : '▾' }}</span>
          </div>
          <div v-show="expandedGroups['cat_357720917188677632'] !== false" class="wb-nav-group-body">
            <div class="wb-nav-item" :class="{ active: activeNode === 'lc_kcsq' }" @click="selectNavNode('lc_kcsq')">
              <span>课程申请</span>
            </div>
          </div>
        </div>
        <div class="wb-left-list-panel"><div class="wb-left-list-head">
            <div class="wb-left-list-title">
              <el-icon><Grid /></el-icon>
              <span>在线考试考场管理</span>
            </div>
            <el-button v-if="modelPerms['lc_kcgl']?.canAdd === 1" type="primary" size="small" @click="openEditor('left', null)">
              添加在线考试考场管理
            </el-button>
          </div>
          <div v-loading="leftLoading" class="wb-left-cards">
            <div v-for="row in leftRows" :key="row?.id"
              class="wb-left-card"
              :class="{ active: String(selectedLeftId) === String(row?.id) }"
              @click="onLeftRowClick(row)">
              <div class="wb-left-card-ops" @click.stop>
                <el-button v-if="modelPerms['lc_kcgl']?.canEdit === 1" link type="primary" @click="openEditor('left', row, null, 'edit')">编辑</el-button>
                <el-button v-if="modelPerms['lc_kcgl']?.canDelete === 1" link type="danger" @click="removeLeftRow(row)">删除</el-button>
              </div>
              <div class="wb-left-card-top">
                <div class="wb-left-card-title" :title="(row && row['title'] != null ? row['title'] : '')">{{ (row && row['title'] != null ? row['title'] : '') || '-' }}</div>
              </div>
              <div class="wb-left-card-mid">
                <span class="wb-left-card-tag" :class="leftCardTagClass((row && row['category_id'] != null ? row['category_id'] : ''))">{{ (row && row['category_id'] != null ? row['category_id'] : '') }}</span>
                <span class="wb-left-card-progress">{{ leftCardProgress((row && row['kcbh'] != null ? row['kcbh'] : '')) }}</span>
              </div>
              <div class="wb-left-card-meta">{{ (row && row['sfjk'] != null ? row['sfjk'] : '') }}</div>
              <div class="wb-left-card-meta">{{ (row && row['sfxsda'] != null ? row['sfxsda'] : '') }}</div>
              <div class="wb-left-card-meta">{{ (row && row['sfqy'] != null ? row['sfqy'] : '') }}</div>
            </div>
            <el-empty v-if="!leftLoading && !(leftRows || []).length" :image-size="48" description="暂无数据" />
          </div>
          <el-pagination v-if="leftTotal > 0" class="wb-pager" small layout="prev, pager, next"
            :total="leftTotal" v-model:current-page="leftPage" :page-size="leftPageSize"
            @current-change="loadLeftList" /></div>
      </div>
      <div class="wb-content">
        
        <div v-show="activeNode === 'main'" class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else>
            <div class="wb-panel-head">
              <span>{{ mainModuleName }}</span>
              <div class="wb-panel-actions">
                <el-button v-if="modelPerms[mainTableName]?.canEdit === 1 && isFormReadOnly(mainTableName)" type="primary" size="small" @click="startEditForm(mainTableName)">修改</el-button>
                <template v-if="!isFormReadOnly(mainTableName)">
                  <el-button size="small" @click="cancelEditMainForm">取消</el-button>
                  <el-button v-if="modelPerms[mainTableName]?.canEdit === 1" type="primary" size="small" :loading="mainSaving" @click="saveMainForm">保存</el-button>
                </template>
              </div>
            </div>
            <el-form :model="mainForm" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly(mainTableName)">
              <el-row>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="title">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.title }}</span>
              <el-input v-else v-model="mainForm.title" placeholder="请输入课程名称" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习目标" prop="summary">
              <div v-if="isFormReadOnly('lc_kc')" style="white-space: pre-wrap">{{ mainForm.summary }}</div>
              <el-input v-else type="textarea" v-model="mainForm.summary" :rows="3" placeholder="请输入学习目标" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程分类" prop="category_id">
              <span v-if="isFormReadOnly('lc_kc')">{{ getLabel(lc_kc_category_idOptions, mainForm.category_id) }}</span>
              <el-cascader v-else v-model="mainForm.category_id" :options="lc_kc_category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择课程分类" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="mainForm.attachment" :action="getUploadAction('lc_kc')" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程编号" prop="course_no">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.course_no }}</span>
              <el-input v-else v-model="mainForm.course_no" placeholder="请输入课程编号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图" prop="cover">
              <image-upload v-model="mainForm.cover" :action="getUploadAction('lc_kc')" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程时长" prop="duration">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.duration }}</span>
              <el-input-number v-else v-model="mainForm.duration" placeholder="请输入课程时长" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="课程详情" prop="detail" class="is-vertical">
              <div v-if="isFormReadOnly('lc_kc')" v-html="mainForm.detail" class="editor-content-view"></div>
              <Editor v-else v-model="mainForm.detail" :min-height="500" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收费方式" prop="charge_type">
              <span v-if="isFormReadOnly('lc_kc')">{{ getLabel(lc_kc_charge_typeOptions, mainForm.charge_type) }}</span>
              <el-select v-else v-model="mainForm.charge_type" placeholder="请选择收费方式" style="width: 100%">
                <el-option v-for="item in lc_kc_charge_typeOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="价格" prop="price">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.price }}</span>
              <el-input-number v-else v-model="mainForm.price" placeholder="请输入价格" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="讲师" prop="teacher">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.teacher }}</span>
              <el-input v-else v-model="mainForm.teacher" placeholder="请输入讲师" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="负责人" prop="principal">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.principal }}</span>
              <el-input v-else v-model="mainForm.principal" placeholder="请输入负责人" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否公开" prop="is_pub">
              <el-switch v-model="mainForm.is_pub" active-value="1" inactive-value="0" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序值" prop="sort">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.sort }}</span>
              <el-input-number v-else v-model="mainForm.sort" placeholder="请输入排序值" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <span v-if="isFormReadOnly('lc_kc')">{{ getLabel(lc_kc_statusOptions, mainForm.status) }}</span>
              <el-select v-else v-model="mainForm.status" placeholder="请选择状态" style="width: 100%">
                <el-option v-for="item in lc_kc_statusOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="audit_state">
              <span v-if="isFormReadOnly('lc_kc')">{{ getLabel(lc_kc_audit_stateOptions, mainForm.audit_state) }}</span>
              <el-select v-else v-model="mainForm.audit_state" placeholder="请选择审核状态" style="width: 100%">
                <el-option v-for="item in lc_kc_audit_stateOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="热度评分" prop="hot_score">
              <el-rate v-model="mainForm.hot_score" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度等级" prop="diff_level">
              <el-slider v-model="mainForm.diff_level" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="有效期起" prop="valid_start">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.valid_start }}</span>
              <el-date-picker v-else v-model="mainForm.valid_start" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="有效期止" prop="valid_end">
              <span v-if="isFormReadOnly('lc_kc')">{{ mainForm.valid_end }}</span>
              <el-date-picker v-else v-model="mainForm.valid_end" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="课程章节" prop="chapter_ids">
              <RelatedField v-model="mainForm.chapter_ids" table-name="lc_kc" column-name="chapter_ids" dialog-type="select" show-type="title" placeholder="请选择课程章节" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="结业考试" prop="kcgl_id">
              <RelatedField v-model="mainForm.kcgl_id" table-name="lc_kc" column-name="kcgl_id" dialog-type="select" show-type="title" placeholder="请选择结业考试" :disabled="isFormReadOnly('lc_kc')" />
            </el-form-item>
          </el-col>
              </el-row>
            </el-form>
          </template>
        </div>
                    <div v-show="activeNode === 'lc_zj'" class="wb-tab-content">
              <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
              <template v-else>
              <div class="wb-panel-head">
                <span>课程章节</span>
                <div class="wb-panel-actions">
                  <el-button v-if="modelPerms['lc_zj']?.canEdit === 1 && isFormReadOnly('lc_zj')" type="primary" size="small" @click="startEditForm('lc_zj')">修改</el-button>
                  <template v-if="!isFormReadOnly('lc_zj')">
                    <el-button size="small" @click="cancelEditForm('lc_zj')">取消</el-button>
                    <el-button v-if="modelPerms['lc_zj']?.canEdit === 1" type="primary" size="small" :loading="subState['lc_zj']?.saving" @click="saveSubForm('lc_zj')">保存</el-button>
                  </template>
                </div>
              </div>
              <el-skeleton v-if="subState['lc_zj']?.loading" :rows="4" animated />
              <el-form v-else :model="subState['lc_zj'].form" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly('lc_zj')">
                <el-row>
          <el-col :span="12">
            <el-form-item label="章节标题" prop="title">
              <span v-if="isFormReadOnly('lc_zj')">{{ subState['lc_zj'].form.title }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.title" placeholder="请输入章节标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习目标" prop="summary">
              <div v-if="isFormReadOnly('lc_zj')" style="white-space: pre-wrap">{{ subState['lc_zj'].form.summary }}</div>
              <el-input v-else type="textarea" v-model="subState['lc_zj'].form.summary" :rows="3" placeholder="请输入学习目标" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节类型" prop="category_id">
              <span v-if="isFormReadOnly('lc_zj')">{{ getLabel(lc_zj_category_idOptions, subState['lc_zj'].form.category_id) }}</span>
              <el-cascader v-else v-model="subState['lc_zj'].form.category_id" :options="lc_zj_category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择章节类型" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习文件" prop="attachment">
              <file-upload v-model="subState['lc_zj'].form.attachment" :action="getUploadAction('lc_zj')" :disabled="isFormReadOnly('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="视频文件" prop="video_upload">
              <audio-upload v-model="subState['lc_zj'].form.video_upload" :action="getUploadAction('lc_zj')" :disabled="isFormReadOnly('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="音频文件" prop="audio_upload">
              <video-upload v-model="subState['lc_zj'].form.audio_upload" :action="getUploadAction('lc_zj')" :disabled="isFormReadOnly('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_num">
              <span v-if="isFormReadOnly('lc_zj')">{{ subState['lc_zj'].form.sort_num }}</span>
              <el-input-number v-else v-model="subState['lc_zj'].form.sort_num" placeholder="请输入排序号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节编码" prop="code">
              <span v-if="isFormReadOnly('lc_zj')">{{ subState['lc_zj'].form.code }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.code" placeholder="请输入章节编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否免费" prop="is_free">
              <el-switch v-model="subState['lc_zj'].form.is_free" active-value="1" inactive-value="0" :disabled="isFormReadOnly('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试看时长" prop="preview_duration">
              <span v-if="isFormReadOnly('lc_zj')">{{ subState['lc_zj'].form.preview_duration }}</span>
              <el-input-number v-else v-model="subState['lc_zj'].form.preview_duration" placeholder="请输入试看时长" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="外部链接" prop="external_link">
              <span v-if="isFormReadOnly('lc_zj')">{{ subState['lc_zj'].form.external_link }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.external_link" placeholder="请输入外部链接" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="参考资料" prop="reference">
              <file-upload v-model="subState['lc_zj'].form.reference" :action="getUploadAction('lc_zj')" :disabled="isFormReadOnly('lc_zj')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布状态" prop="publish_state">
              <span v-if="isFormReadOnly('lc_zj')">{{ getLabel(lc_zj_publish_stateOptions, subState['lc_zj'].form.publish_state) }}</span>
              <el-select v-else v-model="subState['lc_zj'].form.publish_state" placeholder="请选择发布状态" style="width: 100%">
                <el-option v-for="item in lc_zj_publish_stateOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="章节内容" prop="detail_content" class="is-vertical">
              <div v-if="isFormReadOnly('lc_zj')" v-html="subState['lc_zj'].form.detail_content" class="editor-content-view"></div>
              <Editor v-else v-model="subState['lc_zj'].form.detail_content" :min-height="500" />
            </el-form-item>
          </el-col>
                </el-row>
              </el-form>
              </template>
            </div>
        <div v-show="activeNode === 'lc_kcsq'" class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else>
            <div class="wb-list-toolbar">
              <div class="wb-query-row">
                <div class="wb-query-item">
                  <el-input v-model="subState['lc_kcsq'].query['title']" clearable placeholder="请输入课程名称" @keyup.enter="runSubQuery('lc_kcsq')" />
                </div>
                <div class="wb-query-item">
                  <el-select v-model="subState['lc_kcsq'].query['sfjj']" clearable placeholder="请选择是否加急" style="width: 100%"><el-option label="全部" value="" /></el-select>
                </div>
                <div class="wb-query-item">
                  <el-input v-model="subState['lc_kcsq'].query['lxr']" clearable placeholder="请输入联系人" @keyup.enter="runSubQuery('lc_kcsq')" />
                </div>
                <div class="wb-query-item">
                  <el-input v-model="subState['lc_kcsq'].query['lxdh']" clearable placeholder="请输入联系电话" @keyup.enter="runSubQuery('lc_kcsq')" />
                </div>
              </div>
              <div class="wb-btn-row">
                <el-button type="primary" icon="Search" @click="runSubQuery('lc_kcsq')">查询</el-button>
                <el-button icon="Refresh" @click="resetSubQuery('lc_kcsq')">重置</el-button>
                <el-button icon="Operation" @click="openAdvancedQuery('lc_kcsq')">高级查询</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canAdd === 1" type="primary" plain icon="Plus" @click="openEditor('sub', null, 'lc_kcsq')">添加</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canEdit === 1" plain icon="Edit" :disabled="!hasSingleSelection('lc_kcsq')" @click="editSelected('lc_kcsq')">修改</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canDelete === 1" type="danger" plain icon="Delete" :disabled="!hasSelection('lc_kcsq')" @click="removeSelected('lc_kcsq')">删除</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canView === 1" plain icon="View" :disabled="!hasSingleSelection('lc_kcsq')" @click="viewSelected('lc_kcsq')">查看</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canImport === 1" plain icon="Upload" @click="ElMessage.info('请在模块列表页使用导入')">导入</el-button>
                <el-button v-if="modelPerms['lc_kcsq']?.canExport === 1" plain icon="Download" @click="exportSubList('lc_kcsq')">导出</el-button>
              </div>
            </div>
            <el-table v-loading="subState['lc_kcsq']?.loading" :data="subState['lc_kcsq']?.rows || []"
              style="width: 100%" border @selection-change="rows => onSubSelectionChange('lc_kcsq', rows)">
              <el-table-column type="selection" width="48" align="center" />
              <el-table-column type="index" label="序号" width="55" align="center" />
              <el-table-column label="课程名称" min-width="120" show-overflow-tooltip>
                <template #default="{ row }">
                  <el-button v-if="modelPerms['lc_kcsq']?.canView === 1" link type="primary" @click="openDetailView('lc_kcsq', row)">{{ cellText("lc_kcsq", "title", "input", row) }}</el-button>
                  <span v-else>{{ cellText("lc_kcsq", "title", "input", row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="申请类型" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_kcsq", "category_id", "cascader", row) }}</template>
              </el-table-column>
              <el-table-column label="是否加急" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_kcsq", "sfjj", "switch", row) }}</template>
              </el-table-column>
              <el-table-column label="联系人" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_kcsq", "lxr", "input", row) }}</template>
              </el-table-column>
              <el-table-column label="联系电话" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_kcsq", "lxdh", "input", row) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="modelPerms['lc_kcsq']?.canEdit === 1" link type="primary" @click="openEditor('sub', row, 'lc_kcsq', 'edit')">修改</el-button>
                  <el-button v-if="modelPerms['lc_kcsq']?.canView === 1" link type="primary" @click="openEditor('sub', row, 'lc_kcsq', 'view')">查看</el-button>
                  <el-button v-if="modelPerms['lc_kcsq']?.canDelete === 1" link type="danger" @click="removeRow('lc_kcsq', row.id, () => loadSubList('lc_kcsq'))">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="(subState['lc_kcsq']?.total || 0) > 0" class="wb-pager"
              layout="total, prev, pager, next"
              :total="subState['lc_kcsq'].total"
              v-model:current-page="subState['lc_kcsq'].page"
              :page-size="subState['lc_kcsq'].pageSize"
              @current-change="() => loadSubList('lc_kcsq')" />
          </template>
        </div>
        <el-empty v-if="activeNode && !isKnownNode(activeNode)" description="未找到对应子模块面板" :image-size="72" />
        
        <div v-show="activeNode === 'lr_panel'" class="wb-tab-content wb-lr-right">
          
          <div class="wb-lr-right-head">
            <span>考场申请</span>
            <el-button v-if="selectedLeftId && modelPerms['lc_zxkskcsq']?.canAdd === 1" type="primary" size="small" @click="openEditor('right', null)">添加</el-button>
          </div>
          <template v-if="selectedLeftId">
            <el-table v-loading="rightLoading" :data="rightRows" style="width: 100%" border>
              <el-table-column label="申请名称" min-width="120" show-overflow-tooltip>
                <template #default="{ row }">
                  <el-button v-if="modelPerms['lc_zxkskcsq']?.canView === 1" link type="primary" @click="openDetailView('lc_zxkskcsq', row)">{{ cellText("lc_zxkskcsq", "title", "input", row) }}</el-button>
                  <span v-else>{{ cellText("lc_zxkskcsq", "title", "input", row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="考试类型" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_zxkskcsq", "category_id", "cascader", row) }}</template>
              </el-table-column>
              <el-table-column label="申请编号" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_zxkskcsq", "sqbh", "input", row) }}</template>
              </el-table-column>
              <el-table-column label="考试名称" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_zxkskcsq", "ksmc", "input", row) }}</template>
              </el-table-column>
              <el-table-column label="联系电话" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ cellText("lc_zxkskcsq", "lxdh", "input", row) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="modelPerms['lc_zxkskcsq']?.canEdit === 1" link type="primary" @click="openEditor('right', row, null, 'edit')">修改</el-button>
                  <el-button v-if="modelPerms['lc_zxkskcsq']?.canView === 1" link type="primary" @click="openEditor('right', row, null, 'view')">查看</el-button>
                  <el-button v-if="modelPerms['lc_zxkskcsq']?.canDelete === 1" link type="danger" @click="removeRow('lc_zxkskcsq', row.id, loadRightList)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="rightTotal > 0" class="wb-pager" layout="total, prev, pager, next"
              :total="rightTotal" v-model:current-page="rightPage" :page-size="rightPageSize"
              @current-change="loadRightList" />
          </template>
          
          <el-empty v-if="!selectedLeftId" description="请在左侧选择一条数据" :image-size="72" />
          
        </div>
        
      </div>
    </div>

        <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <div v-if="advancedTable === 'lc_kcsq'" class="wb-advanced-body">
        <div class="wb-advanced-item">
          <el-input v-model="subState['lc_kcsq'].query['title']" clearable placeholder="请输入课程名称" />
        </div>
        <div class="wb-advanced-item">
          <el-select v-model="subState['lc_kcsq'].query['sfjj']" clearable placeholder="请选择是否加急" style="width: 100%"><el-option label="全部" value="" /></el-select>
        </div>
        <div class="wb-advanced-item">
          <el-input v-model="subState['lc_kcsq'].query['lxr']" clearable placeholder="请输入联系人" />
        </div>
        <div class="wb-advanced-item">
          <el-input v-model="subState['lc_kcsq'].query['lxdh']" clearable placeholder="请输入联系电话" />
        </div>
        <div class="wb-advanced-actions">
          <el-button type="primary" @click="runSubQuery('lc_kcsq'); advancedVisible = false">查询</el-button>
          <el-button @click="resetSubQuery('lc_kcsq')">重置</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="formOpen" :title="formTitle" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleFormDialogClose">
      <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleFormSwitchMode" />
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, computed, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid } from '@element-plus/icons-vue'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

const SELECT_TYPES = ['select', 'cascader', 'checkbox', 'radio', 'tree-select', 'transfer', 'checkbox-group', 'select-multiple']
const UPLOAD_TYPES = ['upload', 'image-upload', 'audio', 'video']
const props = defineProps({
  id: { type: [String, Number], default: undefined }
})
const route = useRoute()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const workbenchName = 'test'
const mainModuleName = '课程管理'
const mainTableName = 'lc_kc'
const mainModelId = '347964852737806336'
const hasTopHeader = false
const currentId = computed(() => props.id ?? route.query?.id ?? route.query?.mainId ?? route.params?.id)
const lc_zj_category_idOptions = ref([])
const lc_zj_publish_stateOptions = ref([])
const lc_kc_category_idOptions = ref([])
const lc_kc_charge_typeOptions = ref([])
const lc_kc_statusOptions = ref([])
const lc_kc_audit_stateOptions = ref([])
const lc_kcgl_category_idOptions = ref([])

const getUploadAction = (tName) => '/lowCode/file/upload/' + tName
const modelPerms = reactive({})
const formModes = reactive({})
const queryNode = computed(() => {
  const q = route.query || {}
  const raw = q.node || q.panel || q.menu || ''
  return Array.isArray(raw) ? String(raw[0] || '') : String(raw || '')
})
const soloMode = computed(() => {
  const q = route.query || {}
  const raw = q.only ?? q.solo ?? q.embed
  const v = Array.isArray(raw) ? raw[0] : raw
  return v === true || v === 1 || v === '1' || v === 'true'
})
const activeNode = ref("lc_zj")
const mainRecord = ref({})
const mainForm = ref({})
const mainSaving = ref(false)
const lrEnabled = true
const leftTableName = "lc_kcgl"
const leftModuleName = "在线考试考场管理"
const leftModelId = "347973802824699904"
const leftListServiceCode = "api_wb_356324604433797120_list_lc_kcgl"
const leftLinkMode = "relation"
const leftRelateFieldName = "kcgl_id"
const leftFkColumnName = ""
const rightTableName = "lc_zxkskcsq"
const rightModuleName = "考场申请"
const rightModelId = "349379372941185024"
const rightListServiceCode = "api_wb_356324604433797120_list_lc_zxkskcsq_p_lc_kcgl"
const rightLinkMode = "reverse"
const rightRelateFieldName = "kcgl_id"
const rightFkColumnName = ""
const singleSubMode = false
const singleSubTableName = ""
const singleSubModuleName = ""
const singleSubListServiceCode = ""
const hasListCards = lrEnabled || singleSubMode
const selectedLeftId = ref(null)
const expandedGroups = reactive({})
const subState = reactive({})
const subSelection = reactive({})
const leftRows = ref([])
const leftLoading = ref(false)
const leftTotal = ref(0)
const leftPage = ref(1)
const leftPageSize = 8
const rightRows = ref([])
const rightLoading = ref(false)
const rightTotal = ref(0)
const rightPage = ref(1)
const rightPageSize = 10
const leftDetailForm = ref({})
const leftDetailSaving = ref(false)
const singleDetailForm = ref({})
const singleDetailSaving = ref(false)
const formOpen = ref(false)
const formTitle = ref('')
const formMode = ref('add')
const formId = ref(null)
const formTableName = ref('')
const formExtra = ref({})
const advancedVisible = ref(false)
const advancedTable = ref('')

const headerTitle = computed(() => {
  const v = cellText("lc_kc", "title", "input", mainRecord.value)
  if (v !== null && v !== undefined && v !== '' && v !== '—') return v
  return workbenchName || mainModuleName
})

const fieldOptions = reactive({})
function subOf(key) {
  const k = String(key || '')
  if (k === "lc_zj" || k === "课程章节" || k === "347964853102710784") return { tableName: "lc_zj", moduleName: "课程章节", id: "347964853102710784", oneToOne: true, listServiceCode: "", linkMode: "relation", relateFieldName: "chapter_ids", fkColumnName: "" }
  if (k === "lc_kcsq" || k === "课程申请" || k === "347968848542175232") return { tableName: "lc_kcsq", moduleName: "课程申请", id: "347968848542175232", oneToOne: false, listServiceCode: "api_wb_356324604433797120_list_lc_kcsq", linkMode: "reverse", relateFieldName: "course_id", fkColumnName: "" }
  return null
}
function groupKeyOf(node) {
  const k = String(node || '')
  if (k === "lc_zj") return "cat_357720917176094720"
  if (k === "lc_zj") return "cat_357720917176094720"
  if (k === "课程章节") return "cat_357720917176094720"
  if (k === "课程章节") return "cat_357720917176094720"
  if (k === "lc_kcsq") return "cat_357720917188677632"
  if (k === "lc_kcsq") return "cat_357720917188677632"
  if (k === "课程申请") return "cat_357720917188677632"
  if (k === "课程申请") return "cat_357720917188677632"
  return ''
}

function isKnownNode(key) {
  const k = String(key || '')
  if (!k) return false
  if (k === 'main' || k === 'lr_panel' || k === 'single_sub') return true
  return !!subOf(k)
}

function cellText(tableName, columnName, componentType, record) {
  if (!record) return '—'
  const raw = record[columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  if (SELECT_TYPES.includes(componentType)) {
    const label = getLabel(fieldOptions[String(tableName) + '.' + String(columnName)] || [], raw)
    return label == null || label === '' ? formatValue(raw) : label
  }
  return formatValue(raw)
}

function emptyPerm() {
  return { loaded: false, canView: 0, canAdd: 0, canEdit: 0, canDelete: 0, canImport: 0, canExport: 0 }
}

function hasPerm(tableName, key) {
  if (!tableName) return false
  const p = modelPerms[tableName]
  return !!(p && p.loaded && Number(p[key]) === 1)
}

function isFormReadOnly(tableName) {
  if (!tableName) return true
  return (formModes[tableName] || 'view') !== 'edit'
}

function startEditForm(tableName) {
  if (!tableName) return
  if (!hasPerm(tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  formModes[tableName] = 'edit'
}

async function cancelEditForm(tableName) {
  formModes[tableName] = 'view'
  const sub = subOf(tableName)
  if (sub?.oneToOne) await loadSubForm(tableName)
}

async function cancelEditMainForm() {
  formModes[mainTableName] = 'view'
  await loadMainRecord()
}

async function cancelEditLeftDetail() {
  if (leftTableName) formModes[leftTableName] = 'view'
  await loadLeftDetail()
}

async function cancelEditSingleDetail() {
  if (singleSubTableName) formModes[singleSubTableName] = 'view'
  await loadSingleDetail()
}

async function loadPermForModel(modelId, tableName) {
  if (!modelId || !tableName) return
  if (!modelPerms[tableName]) modelPerms[tableName] = emptyPerm()
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      const p = modelPerms[tableName]
      ;['canView', 'canAdd', 'canEdit', 'canDelete', 'canImport', 'canExport'].forEach(k => {
        if (res.data[k] !== undefined && res.data[k] !== null) {
          p[k] = Number(res.data[k]) === 1 ? 1 : 0
        }
      })
      if (res.data.canList != null && res.data.canView == null) {
        p.canView = Number(res.data.canList) === 1 ? 1 : 0
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e)
  } finally {
    modelPerms[tableName].loaded = true
  }
}

async function loadAllModelPermissions() {
  await Promise.all([
    loadPermForModel(mainModelId, mainTableName),
    loadPermForModel("347964853102710784", "lc_zj"),
    loadPermForModel("347968848542175232", "lc_kcsq"),
    loadPermForModel("347973802824699904", "lc_kcgl"),
    loadPermForModel("349379372941185024", "lc_zxkskcsq")
  ])
}

function isReadOnly() {
  const sub = subOf(activeNode.value)
  if (sub?.oneToOne && sub.tableName) return isFormReadOnly(sub.tableName)
  if (activeNode.value === 'main') return isFormReadOnly(mainTableName)
  if (activeNode.value === 'lr_panel' && leftTableName) return isFormReadOnly(leftTableName)
  if (activeNode.value === 'single_sub' && singleSubTableName) return isFormReadOnly(singleSubTableName)
  return true
}

function optionKey(tableName, columnName) {
  return String(tableName || '') + '.' + String(columnName || '')
}

function isSelectField(f) {
  return f && SELECT_TYPES.includes(f.componentType)
}

function parseTextOptions(raw) {
  if (raw == null) return []
  const text = String(raw).trim()
  if (!text || text === '[]') return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) {
      return parsed.map(item => {
        if (item == null || typeof item !== 'object') {
          const s = String(item)
          return { id: s, label: s, name: s }
        }
        const id = item.id ?? item.value ?? ''
        const label = item.label || item.name || String(id)
        const node = { id, label, name: item.name || label }
        if (Array.isArray(item.children) && item.children.length) {
          node.children = parseTextOptions(JSON.stringify(item.children))
        }
        return node
      })
    }
  } catch (e) { /* ignore */ }
  return text.split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label }
  }).filter(o => o.id !== '' || o.label !== '')
}

async function loadOneFieldOptions(tableName, field) {
  if (!isSelectField(field)) return
  const key = optionKey(tableName, field.columnName)
  const optionType = String(field.optionType || '').trim().toLowerCase()
  if (optionType === 'text') {
    fieldOptions[key] = parseTextOptions(field.options)
    return
  }
  try {
    const data = await metadataStore.getCategoryTree(tableName + '_' + field.columnName, appId.value)
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(field.componentType)) {
      fieldOptions[key] = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      fieldOptions[key] = data || []
    }
  } catch (e) {
    console.error(e)
    fieldOptions[key] = []
  }
}

async function loadAllFieldOptions() {
  try {
    const data = await metadataStore.getCategoryTree("lc_kc_category_id", appId.value)
    fieldOptions["lc_kc.category_id"] = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes("cascader")
      ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
      : (data || [])
  } catch (e) {
    fieldOptions["lc_kc.category_id"] = []
  }
  try {
    const data = await metadataStore.getCategoryTree("lc_zj_category_id", appId.value)
    fieldOptions["lc_zj.category_id"] = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes("cascader")
      ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
      : (data || [])
  } catch (e) {
    fieldOptions["lc_zj.category_id"] = []
  }
  try {
    const data = await metadataStore.getCategoryTree("lc_kcsq_category_id", appId.value)
    fieldOptions["lc_kcsq.category_id"] = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes("cascader")
      ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
      : (data || [])
  } catch (e) {
    fieldOptions["lc_kcsq.category_id"] = []
  }
  fieldOptions["lc_kcgl.category_id"] = parseTextOptions("正式考试,模拟考试,练习模式,竞赛模式")
  fieldOptions["lc_zxkskcsq.category_id"] = parseTextOptions("正式考试,模拟考试,补考,练习")
  await loadOneToOneFormOptions()
}

async function loadOneToOneFormOptions() {
  metadataStore.getCategoryTree('lc_zj_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('cascader')) {
      lc_zj_category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_zj_category_idOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_zj_publish_state', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('select')) {
      lc_zj_publish_stateOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_zj_publish_stateOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_kc_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('cascader')) {
      lc_kc_category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_kc_category_idOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_kc_charge_type', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('select')) {
      lc_kc_charge_typeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_kc_charge_typeOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_kc_status', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('select')) {
      lc_kc_statusOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_kc_statusOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_kc_audit_state', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('select')) {
      lc_kc_audit_stateOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_kc_audit_stateOptions.value = data || []
    }
  })
  lc_kcgl_category_idOptions.value = [{"id":"正式考试","label":"正式考试","name":"正式考试"},{"id":"模拟考试","label":"模拟考试","name":"模拟考试"},{"id":"练习模式","label":"练习模式","name":"练习模式"},{"id":"竞赛模式","label":"竞赛模式","name":"竞赛模式"}];
}

function normalizeLoadedForm(tableName, row) {
  const form = { ...(row || {}) }
    if (tableName === "lc_kc") {
    {
      const v = form["is_pub"]
      form["is_pub"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["attachment"]
      if (typeof v === 'string' && v) {
        try { form["attachment"] = JSON.parse(v) } catch (e) { form["attachment"] = [] }
      } else if (!v) {
        form["attachment"] = []
      }
    }
    {
      const v = form["cover"]
      if (typeof v === 'string' && v) {
        try { form["cover"] = JSON.parse(v) } catch (e) { form["cover"] = [] }
      } else if (!v) {
        form["cover"] = []
      }
    }
  } else   if (tableName === "lc_zj") {
    {
      const v = form["is_free"]
      form["is_free"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["attachment"]
      if (typeof v === 'string' && v) {
        try { form["attachment"] = JSON.parse(v) } catch (e) { form["attachment"] = [] }
      } else if (!v) {
        form["attachment"] = []
      }
    }
    {
      const v = form["video_upload"]
      if (typeof v === 'string' && v) {
        try { form["video_upload"] = JSON.parse(v) } catch (e) { form["video_upload"] = [] }
      } else if (!v) {
        form["video_upload"] = []
      }
    }
    {
      const v = form["audio_upload"]
      if (typeof v === 'string' && v) {
        try { form["audio_upload"] = JSON.parse(v) } catch (e) { form["audio_upload"] = [] }
      } else if (!v) {
        form["audio_upload"] = []
      }
    }
    {
      const v = form["reference"]
      if (typeof v === 'string' && v) {
        try { form["reference"] = JSON.parse(v) } catch (e) { form["reference"] = [] }
      } else if (!v) {
        form["reference"] = []
      }
    }
  } else   if (tableName === "lc_kcsq") {
    {
      const v = form["sfjj"]
      form["sfjj"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["attachment"]
      if (typeof v === 'string' && v) {
        try { form["attachment"] = JSON.parse(v) } catch (e) { form["attachment"] = [] }
      } else if (!v) {
        form["attachment"] = []
      }
    }
  } else   if (tableName === "lc_kcgl") {
    {
      const v = form["sfjk"]
      form["sfjk"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["sfxsda"]
      form["sfxsda"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["sfqy"]
      form["sfqy"] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }
    {
      const v = form["attachment"]
      if (typeof v === 'string' && v) {
        try { form["attachment"] = JSON.parse(v) } catch (e) { form["attachment"] = [] }
      } else if (!v) {
        form["attachment"] = []
      }
    }
  }
  return form
}

function normalizeSubmitForm(tableName, row) {
  const form = { ...(row || {}) }
    if (tableName === "lc_kc") {
    if (Array.isArray(form["attachment"])) form["attachment"] = JSON.stringify(form["attachment"])
    if (Array.isArray(form["cover"])) form["cover"] = JSON.stringify(form["cover"])
  } else   if (tableName === "lc_zj") {
    if (Array.isArray(form["attachment"])) form["attachment"] = JSON.stringify(form["attachment"])
    if (Array.isArray(form["video_upload"])) form["video_upload"] = JSON.stringify(form["video_upload"])
    if (Array.isArray(form["audio_upload"])) form["audio_upload"] = JSON.stringify(form["audio_upload"])
    if (Array.isArray(form["reference"])) form["reference"] = JSON.stringify(form["reference"])
  } else   if (tableName === "lc_kcsq") {
    if (Array.isArray(form["attachment"])) form["attachment"] = JSON.stringify(form["attachment"])
  } else   if (tableName === "lc_kcgl") {
    if (Array.isArray(form["attachment"])) form["attachment"] = JSON.stringify(form["attachment"])
  }
  return form
}

function getLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
  let valArr = value
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value) } catch (e) { valArr = value }
  }
  const getValueLabel = (val) => {
    const stack = [...options]
    while (stack.length > 0) {
      const node = stack.pop()
      if (!node || typeof node !== 'object') continue
      if (String(node.id ?? node.value) === String(val)) return node.name || node.label
      if (Array.isArray(node.children) && node.children.length > 0) {
        for (const child of node.children) {
          if (child != null) stack.push(child)
        }
      }
    }
    return val
  }
  if (Array.isArray(valArr)) return valArr.map(v => getValueLabel(v)).join(', ')
  return getValueLabel(valArr)
}

subState["lc_zj"] = { rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false, form: {}, query: {} }
subSelection["lc_zj"] = []
subState["lc_kcsq"] = { rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false, form: {}, query: {} }
subSelection["lc_kcsq"] = []

function selectNavNode(key) {
  const next = resolveNodeKey(key)
  activeNode.value = next
  const gk = groupKeyOf(next)
  if (gk) expandedGroups[gk] = true
  refreshActivePanel()
}

function resolveNodeKey(raw) {
  if (!raw && raw !== 0) return defaultNodeKey()
  const key = String(raw)
  const sub = subOf(key)
  if (sub) return sub.tableName
  if (lrEnabled && (key === leftTableName || key === leftModuleName || key === 'lr_panel')) return 'lr_panel'
  if (singleSubMode && (key === singleSubTableName || key === singleSubModuleName || key === 'single_sub')) return 'single_sub'
  if (key === 'main') return 'main'
  return defaultNodeKey()
}

function defaultNodeKey() {
  return "lc_zj"
}

function applyRouteNode() {
  const raw = queryNode.value
  if (!raw) {
    activeNode.value = defaultNodeKey()
    refreshActivePanel()
    return
  }
  selectNavNode(raw)
}

function toggleGroup(key) {
  expandedGroups[key] = expandedGroups[key] === false
}

function formatValue(v) {
  if (v === null || v === undefined || v === '') return '—'
  if (typeof v === 'object') { try { return JSON.stringify(v) } catch (e) { return String(v) } }
  return v
}

function buildRelateQuery(linkMode, fkColumn, relateField, parentId, parentTable) {
  // 无父级或无有效关联条件时，返回不可能命中的条件，禁止查全表
  const empty = { id: -1 }
  if (!parentId) return empty
  if (linkMode === 'fk' && fkColumn) {
    return { [fkColumn]: parentId }
  }
  // relation：走中间表（bind 只写中间表，不能靠父行字段拼 id）
  if (linkMode === 'relation' && relateField && parentTable) {
    return {
      relateMainTable: parentTable,
      relateMainId: parentId,
      relateFieldName: relateField
    }
  }
  return empty
}

/** 专用列表数据服务参数：mainId + 查询条件（不再走默认 /lowCode/data 列表） */
function buildListServiceParams(mainId, query) {
  if (!mainId) return null
  return { mainId, ...cleanQuery(query) }
}

/** 解析数据服务列表结果：AjaxResult.data 内为 TableDataInfo，兼容顶层 rows */
function normalizeServiceListResult(res) {
  if (!res) return { rows: [], total: 0 }
  let payload = res
  if (res.data != null && (Array.isArray(res.data) || Array.isArray(res.data.rows) || res.data.total != null)) {
    payload = res.data
  }
  let rows = []
  if (Array.isArray(payload)) {
    rows = payload
  } else if (Array.isArray(payload?.rows)) {
    rows = payload.rows
  } else if (Array.isArray(res.rows)) {
    rows = res.rows
  }
  rows = rows.filter(r => r != null)
  const total = Array.isArray(payload)
    ? rows.length
    : (Number(payload?.total ?? res.total) || rows.length || 0)
  return { rows, total }
}

async function fetchListByService(serviceCode, params, page, pageSize) {
  if (!serviceCode) {
    console.warn('缺少 listServiceCode，跳过默认全表查询')
    return { rows: [], total: 0 }
  }
  if (!params || params.mainId == null || params.mainId === '') {
    return { rows: [], total: 0 }
  }
  const res = await request({
    url: '/api/lc/data-service/' + serviceCode,
    method: 'get',
    params: { ...params, pageNum: page, pageSize }
  })
  if (res.code !== 200) throw new Error(res.msg || '查询失败')
  return normalizeServiceListResult(res)
}

async function fetchList(tableName, params, page, pageSize) {
  const res = await request({
    url: '/lowCode/data/' + tableName + '/list',
    method: 'get',
    params: { ...(params || {}), pageNum: page, pageSize }
  })
  if (res.code !== 200) throw new Error(res.msg || '查询失败')
  return { rows: res.rows || [], total: res.total || 0 }
}

async function loadMainRecord() {
  if (!currentId.value) {
    mainRecord.value = {}
    mainForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + mainTableName + '/' + currentId.value, method: 'get' })
    if (res.code === 200 && res.data) {
      mainRecord.value = res.data
      mainForm.value = normalizeLoadedForm(mainTableName, res.data)
    }
  } catch (e) { console.error(e) }
}

async function saveMainForm() {
  if (!currentId.value) return
  if (!hasPerm(mainTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  mainSaving.value = true
  try {
    const payload = normalizeSubmitForm(mainTableName, { ...mainForm.value, id: currentId.value })
    const res = await request({ url: '/lowCode/data/' + mainTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[mainTableName] = 'view'
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { mainSaving.value = false }
}

function cleanQuery(query) {
  const out = {}
  Object.keys(query || {}).forEach(k => {
    const v = query[k]
    if (v !== undefined && v !== null && v !== '') out[k] = v
  })
  return out
}

function asSub(tableName) {
  return subOf(tableName)
}

async function loadSubList(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.rows = []
    state.total = 0
    return
  }
  state.loading = true
  try {
    // 子模块列表必须按关联主模块过滤，只走专用数据服务，禁止 /lowCode/data/.../list
    const data = await fetchListByService(sub.listServiceCode, buildListServiceParams(currentId.value, state.query), state.page, state.pageSize)
    state.rows = data.rows
    state.total = data.total
  } catch (e) {
    console.error(e)
    state.rows = []
    state.total = 0
  } finally { state.loading = false }
}

async function loadSubForm(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.form = normalizeLoadedForm(sub.tableName, {})
    return
  }
  state.loading = true
  try {
    if (sub.linkMode === 'relation' && sub.relateFieldName) {
      const relRes = await request({
        url: '/lowCode/data/' + mainTableName + '/' + currentId.value + '/relations/' + sub.relateFieldName,
        method: 'get'
      })
      const relateId = (relRes.code === 200 && Array.isArray(relRes.data) && relRes.data[0])
        ? (relRes.data[0].relateId || relRes.data[0].relate_id)
        : null
      if (!relateId) {
        state.form = normalizeLoadedForm(sub.tableName, {})
        return
      }
      const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + relateId, method: 'get' })
      state.form = normalizeLoadedForm(sub.tableName, (res.code === 200 && res.data) ? res.data : {})
      return
    }
    const params = buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainTableName)
    const data = await fetchList(sub.tableName, params, 1, 1)
    state.form = normalizeLoadedForm(sub.tableName, data.rows[0] || {})
  } catch (e) {
    console.error(e)
    state.form = normalizeLoadedForm(sub.tableName, {})
  } finally { state.loading = false }
}

async function loadSubPanel(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!subState[sub.tableName]) {
    subState[sub.tableName] = {
      rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
      form: {}, query: {}
    }
    subSelection[sub.tableName] = []
  }
  formModes[sub.tableName] = 'view'
  if (sub.oneToOne) await loadSubForm(sub.tableName)
  else await loadSubList(sub.tableName)
}

async function saveSubForm(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  const state = subState[sub.tableName]
  if (!state) return
  state.saving = true
  try {
    const payload = normalizeSubmitForm(sub.tableName, state.form)
    const method = payload.id ? 'put' : 'post'
    if (!payload.id && sub.linkMode === 'fk' && sub.fkColumnName && currentId.value) {
      payload[sub.fkColumnName] = currentId.value
    }
    const res = await request({ url: '/lowCode/data/' + sub.tableName, method, data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[sub.tableName] = 'view'
      await loadSubForm(sub.tableName)
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { state.saving = false }
}

function runSubQuery(tableName) {
  const sub = asSub(tableName)
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) state.page = 1
  loadSubList(sub.tableName)
}

function resetSubQuery(tableName) {
  const sub = asSub(tableName)
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) {
    state.query = {}
    state.page = 1
  }
  loadSubList(sub.tableName)
}

function openAdvancedQuery(tableName) {
  advancedTable.value = tableName
  advancedVisible.value = true
}

function onSubSelectionChange(tableName, rows) {
  subSelection[tableName] = rows || []
}

function hasSingleSelection(tableName) {
  return (subSelection[tableName] || []).length === 1
}

function hasSelection(tableName) {
  return (subSelection[tableName] || []).length > 0
}

async function removeSelected(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canDelete')) {
    ElMessage.warning('没有删除权限')
    return
  }
  const rows = subSelection[sub.tableName] || []
  if (!rows.length) {
    ElMessage.warning('请选择要删除的数据')
    return
  }
  const ids = rows.map(r => r.id).filter(Boolean)
  if (!ids.length) return
  try {
    await ElMessageBox.confirm('确认删除选中的 ' + ids.length + ' 条记录？', '提示', { type: 'warning' })
    const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + ids.join(','), method: 'delete' })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      subSelection[sub.tableName] = []
      await loadSubList(sub.tableName)
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

function editSelected(tableName) {
  const row = (subSelection[tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, tableName, 'edit')
}

function viewSelected(tableName) {
  const row = (subSelection[tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, tableName, 'view')
}

function exportSubList(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canExport')) {
    ElMessage.warning('没有导出权限')
    return
  }
  if (!sub.listServiceCode || !currentId.value) {
    ElMessage.warning('暂无可导出的关联数据')
    return
  }
  const state = subState[sub.tableName]
  const params = new URLSearchParams({
    ...buildListServiceParams(currentId.value, state?.query),
    pageNum: 1,
    pageSize: 10000
  })
  window.open('/api/lc/data-service/' + sub.listServiceCode + '?' + params.toString(), '_blank')
}

async function openDetailView(tableName, row) {
  if (!tableName || !row?.id) return
  const sub = subOf(tableName)
  if (sub) {
    openEditor('sub', row, sub.tableName, 'view')
    return
  }
  if (rightTableName === tableName) {
    openEditor('right', row, null, 'view')
    return
  }
  if (leftTableName === tableName) {
    openEditor('left', row, null, 'view')
    return
  }
  ElMessage.warning('没有查看权限')
}

async function loadLeftList() {
  const tableName = lrEnabled ? leftTableName : singleSubTableName
  const serviceCode = lrEnabled ? leftListServiceCode : singleSubListServiceCode
  if (!tableName) return
  if (!currentId.value) {
    leftRows.value = []
    leftTotal.value = 0
    return
  }
  leftLoading.value = true
  try {
    const data = await fetchListByService(serviceCode, buildListServiceParams(currentId.value, {}), leftPage.value, leftPageSize)
    leftRows.value = data.rows
    leftTotal.value = data.total
    if (!selectedLeftId.value && data.rows.length) {
      onLeftRowClick(data.rows[0])
    }
  } catch (e) {
    console.error(e)
    leftRows.value = []
    leftTotal.value = 0
  } finally { leftLoading.value = false }
}

async function loadRightList() {
  if (!rightTableName || !selectedLeftId.value) {
    rightRows.value = []
    rightTotal.value = 0
    return
  }
  rightLoading.value = true
  try {
    const data = await fetchListByService(
      rightListServiceCode,
      buildListServiceParams(selectedLeftId.value, {}),
      rightPage.value,
      rightPageSize
    )
    rightRows.value = data.rows
    rightTotal.value = data.total
  } catch (e) {
    console.error(e)
    rightRows.value = []
    rightTotal.value = 0
  } finally { rightLoading.value = false }
}

async function loadLeftDetail() {
  if (!selectedLeftId.value || !leftTableName) {
    leftDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + leftTableName + '/' + selectedLeftId.value, method: 'get' })
    leftDetailForm.value = (res.code === 200 && res.data) ? normalizeLoadedForm(leftTableName, res.data) : {}
  } catch (e) {
    console.error(e)
    leftDetailForm.value = {}
  }
}

async function loadSingleDetail() {
  if (!selectedLeftId.value || !singleSubTableName) {
    singleDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + singleSubTableName + '/' + selectedLeftId.value, method: 'get' })
    singleDetailForm.value = (res.code === 200 && res.data) ? normalizeLoadedForm(singleSubTableName, res.data) : {}
  } catch (e) {
    console.error(e)
    singleDetailForm.value = {}
  }
}

async function saveLeftDetail() {
  if (!leftDetailForm.value?.id) return
  if (!hasPerm(leftTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  leftDetailSaving.value = true
  try {
    const payload = normalizeSubmitForm(leftTableName, leftDetailForm.value)
    const res = await request({ url: '/lowCode/data/' + leftTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[leftTableName] = 'view'
      await loadLeftList()
      await loadLeftDetail()
    }
  } catch (e) { console.error(e) }
  finally { leftDetailSaving.value = false }
}

async function saveSingleDetail() {
  if (!singleDetailForm.value?.id || !singleSubTableName) return
  if (!hasPerm(singleSubTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  singleDetailSaving.value = true
  try {
    const payload = normalizeSubmitForm(singleSubTableName, singleDetailForm.value)
    const res = await request({ url: '/lowCode/data/' + singleSubTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[singleSubTableName] = 'view'
      await loadLeftList()
      await loadSingleDetail()
    }
  } catch (e) { console.error(e) }
  finally { singleDetailSaving.value = false }
}

function onLeftRowClick(row) {
  selectedLeftId.value = row?.id
  if (lrEnabled && leftTableName) formModes[leftTableName] = 'view'
  if (singleSubTableName) formModes[singleSubTableName] = 'view'
  if (lrEnabled) {
    selectNavNode('lr_panel')
    rightPage.value = 1
    if (rightTableName) loadRightList()
    else loadLeftDetail()
  } else if (singleSubMode) {
    selectNavNode('single_sub')
    loadSingleDetail()
  }
}

function leftCardTagClass(v) {
  const s = v == null ? '' : String(v)
  if (/高|urgent|high/i.test(s)) return 'tag-high'
  if (/中|important|medium/i.test(s)) return 'tag-mid'
  if (/低|normal|low/i.test(s)) return 'tag-low'
  return 'tag-default'
}

function leftCardProgress(v) {
  const s = v == null ? '' : String(v)
  if (!s) return ''
  if (/%$/.test(s)) return s
  if (/^\d+(\.\d+)?$/.test(s)) return s + '%'
  return s
}

async function removeLeftRow(row) {
  const id = row?.id
  if (!id) return
  const tableName = lrEnabled ? leftTableName : singleSubTableName
  await removeRow(tableName, id, async () => {
    if (String(selectedLeftId.value) === String(id)) {
      selectedLeftId.value = null
      rightRows.value = []
      leftDetailForm.value = {}
      singleDetailForm.value = {}
    }
    await loadLeftList()
  })
}

function openEditor(mode, row, tableNameArg, pageMode) {
  let tableName = ''
  let title = '编辑'
  const extra = { _panelMode: mode }
  const sub = mode === 'sub' ? subOf(tableNameArg) : null
  if (mode === 'sub' && sub) {
    tableName = sub.tableName
    title = (row ? '修改' : '新增') + (sub.moduleName || '')
    extra._subTableName = sub.tableName
    if (!row && currentId.value) {
      if (sub.linkMode === 'fk' && sub.fkColumnName) {
        extra._fkColumn = sub.fkColumnName
        extra._fkValue = currentId.value
      } else if (sub.linkMode === 'relation' && sub.relateFieldName) {
        extra._relateMainTable = mainTableName
        extra._relateMainId = currentId.value
        extra._relateFieldName = sub.relateFieldName
      } else if (sub.linkMode === 'reverse' && sub.relateFieldName) {
        extra._reverseFieldName = sub.relateFieldName
        extra._reverseRelateTable = mainTableName
        extra._reverseRelateId = currentId.value
      }
    }
  } else if (mode === 'left') {
    tableName = leftTableName
    title = (row ? '修改' : '新增') + (leftModuleName || '')
    if (!row && currentId.value) {
      if (leftLinkMode === 'fk' && leftFkColumnName) {
        extra._fkColumn = leftFkColumnName
        extra._fkValue = currentId.value
      } else if (leftLinkMode === 'relation' && leftRelateFieldName) {
        extra._relateMainTable = mainTableName
        extra._relateMainId = currentId.value
        extra._relateFieldName = leftRelateFieldName
      } else if (leftLinkMode === 'reverse' && leftRelateFieldName) {
        extra._reverseFieldName = leftRelateFieldName
        extra._reverseRelateTable = mainTableName
        extra._reverseRelateId = currentId.value
      }
    }
  } else if (mode === 'right') {
    tableName = rightTableName
    title = (row ? '修改' : '新增') + (rightModuleName || '')
    if (!row && selectedLeftId.value) {
      if (rightLinkMode === 'fk' && rightFkColumnName) {
        extra._fkColumn = rightFkColumnName
        extra._fkValue = selectedLeftId.value
      } else if (rightLinkMode === 'relation' && rightRelateFieldName) {
        extra._relateMainTable = leftTableName
        extra._relateMainId = selectedLeftId.value
        extra._relateFieldName = rightRelateFieldName
      } else if (rightLinkMode === 'reverse' && rightRelateFieldName) {
        extra._reverseFieldName = rightRelateFieldName
        extra._reverseRelateTable = leftTableName
        extra._reverseRelateId = selectedLeftId.value
      }
    }
  }
  if (!tableName) {
    ElMessage.warning('未配置目标模块')
    return
  }
  if ((mode === 'sub' || mode === 'left') && !currentId.value) {
    ElMessage.warning('请先选择主数据')
    return
  }
  if (mode === 'right' && !selectedLeftId.value) {
    ElMessage.warning('请先选择左侧数据')
    return
  }
  const resolvedMode = pageMode || (row?.id ? 'edit' : 'add')
  if (resolvedMode === 'view') {
    if (!hasPerm(tableName, 'canView')) {
      ElMessage.warning('没有查看权限')
      return
    }
    title = '查看' + (title.replace(/^(修改|新增)/, '') || '')
  } else if (resolvedMode === 'edit') {
    if (!hasPerm(tableName, 'canEdit')) {
      ElMessage.warning('没有修改权限')
      return
    }
  } else if (!hasPerm(tableName, 'canAdd')) {
    ElMessage.warning('没有新增权限')
    return
  }
  formTableName.value = tableName
  formMode.value = resolvedMode
  formId.value = row?.id || null
  formTitle.value = title
  formExtra.value = extra
  formOpen.value = true
}

function getFormPath() {
  if (!formTableName.value) return ''
  const path = '/dynamic/' + formTableName.value + '/form'
  const aid = sessionStorage.getItem('App-Id')
  return aid ? ('/app/' + aid + path) : path
}

function handleFormSwitchMode(mode, id) {
  formMode.value = mode
  if (id) formId.value = id
}

async function reloadAfterForm(extra) {
  const ctx = extra || formExtra.value || {}
  if (ctx._panelMode === 'sub' && ctx._subTableName) {
    const sub = subOf(ctx._subTableName)
    if (sub) await loadSubPanel(sub.tableName)
    if (singleSubMode) await loadLeftList()
  } else if (ctx._panelMode === 'left') {
    await loadLeftList()
  } else if (ctx._panelMode === 'right') {
    await loadRightList()
  }
}

async function handleFormSuccess(entryId) {
  const extra = formExtra.value || {}
  const tableName = formTableName.value
  const wasAdd = formMode.value === 'add'
  formOpen.value = false
  if (wasAdd && entryId) {
    // relation：写入父模块关联（子→孙 时父=子模块；主→子 时父=主模块）
    if (extra._relateMainTable && extra._relateMainId && extra._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: extra._relateMainTable,
            mainId: extra._relateMainId,
            fieldName: extra._relateFieldName,
            relateTable: tableName,
            relateIds: [entryId]
          }
        })
      } catch (e) {
        console.error('绑定关联失败:', e)
      }
    }
    // 反向：相关字段在子表，中间表 main=新建子记录，relate=当前父记录
    if (extra._reverseFieldName && extra._reverseRelateTable && extra._reverseRelateId) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: tableName,
            mainId: entryId,
            fieldName: extra._reverseFieldName,
            relateTable: extra._reverseRelateTable,
            relateIds: [extra._reverseRelateId]
          }
        })
      } catch (e) {
        console.error('绑定反向关联失败:', e)
      }
    }
    // fk：回写子/孙表外键列
    if (extra._fkColumn && extra._fkValue) {
      try {
        await request({
          url: '/lowCode/data/' + tableName + '/' + entryId,
          method: 'put',
          data: { id: entryId, [extra._fkColumn]: extra._fkValue }
        })
      } catch (e) {
        console.error('回写外键失败:', e)
      }
    }
  }
  // 绑到主表时刷新主记录；绑到左侧子表时刷新右侧孙列表（走中间表查询）
  if (extra._relateMainTable && String(extra._relateMainTable) === String(mainTableName)) {
    await loadMainRecord()
  }
  await reloadAfterForm(extra)
}

async function handleFormDialogClose() {
  await reloadAfterForm(formExtra.value)
}

async function removeRow(tableName, id, reloadFn) {
  if (!tableName || !id) return
  if (!hasPerm(tableName, 'canDelete')) {
    ElMessage.warning('没有删除权限')
    return
  }
  try {
    await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' })
    const res = await request({ url: '/lowCode/data/' + tableName + '/' + id, method: 'delete' })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      if (typeof reloadFn === 'function') await reloadFn()
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

function refreshActivePanel() {
  const key = String(activeNode.value || '')
  if (!key || key === 'main') return
  if (key === 'lr_panel') {
    loadLeftList()
    if (selectedLeftId.value) {
      if (rightTableName) loadRightList()
      else loadLeftDetail()
    }
    return
  }
  if (key === 'single_sub') {
    loadLeftList()
    if (selectedLeftId.value) loadSingleDetail()
    return
  }
  const sub = subOf(key)
  if (sub) loadSubPanel(sub.tableName)
}

watch(currentId, async () => {
  selectedLeftId.value = null
  await loadMainRecord()
  if (hasListCards) await loadLeftList()
  refreshActivePanel()
})

onMounted(async () => {
  expandedGroups["cat_357720917176094720"] = true
  expandedGroups["cat_357720917188677632"] = true
  await loadAllModelPermissions()
  await loadAllFieldOptions()
  await loadMainRecord()
  applyRouteNode()
  if (hasListCards) await loadLeftList()
  refreshActivePanel()
})
</script>
<style scoped lang="scss">
.wb-detail { display: flex; flex-direction: column; height: 100%; overflow: hidden; box-sizing: border-box; background: #f0f2f5; }
.wb-detail.wb-solo { background: #fff; }
.wb-detail.wb-solo .wb-body { padding: 0; }
.wb-detail.wb-solo .wb-content { box-shadow: none; border-radius: 0; }
.wb-header { flex-shrink: 0; margin: 12px 16px 8px; background: #fff; border-radius: 8px; overflow: hidden; }
.wb-header-bar { padding: 10px 16px; height: 90px; box-sizing: border-box;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%); color: #fff;
  display: flex; flex-direction: column; justify-content: center; }
.wb-header-title-text { font-size: 16px; font-weight: 600; margin-bottom: 8px; line-height: 1.2;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-header-fields { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 4px 16px; }
.wb-info-item { display: flex; align-items: center; font-size: 13px; min-width: 0; }
.wb-info-label { color: rgba(255,255,255,.85); white-space: nowrap; margin-right: 4px; }
.wb-info-value { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-body { flex: 1; min-height: 0; display: flex; padding: 0 16px 16px; gap: 12px; }
.wb-left-nav { width: 300px; min-width: 300px; background: #fff; border-radius: 8px; padding: 12px 10px;
  overflow-y: auto; box-shadow: 0 2px 8px rgba(0,0,0,.06); display: flex; flex-direction: column; gap: 8px; }
.wb-nav-group { margin: 6px 4px; }
.wb-nav-group-title { display: flex; align-items: center; justify-content: space-between; height: 48px; padding: 0 14px;
  border-radius: 8px; background: #f0f5ff; border: 1px solid #d6e4ff; cursor: pointer; font-weight: 600; color: #606266;
  box-shadow: 0 2px 6px rgba(0,0,0,.06); margin: 4px 0; }
.wb-nav-group-title:hover, .wb-nav-group-title.expanded { background: #dbeafe; border-color: #409eff; }
.wb-nav-group-body { padding: 4px 0 4px 4px; }
.wb-nav-item { display: flex; align-items: center; height: 44px; padding: 0 14px; margin: 4px 6px; border-radius: 8px;
  cursor: pointer; color: #606266; border: 1px solid #ebeef5; background: #fff;
  box-shadow: 0 2px 6px rgba(0,0,0,.04); transition: all .2s; }
.wb-nav-item:hover { background: #eef4ff; border-color: #409eff; }
.wb-nav-item.active { background: #dbeafe; border-color: #409eff; font-weight: 600; box-shadow: 0 0 0 2px rgba(64,158,255,.25); }
.wb-left-list-panel { margin-top: 8px; border-top: 1px solid #ebeef5; padding-top: 12px; flex: 1; min-height: 0; display: flex; flex-direction: column; }
.wb-left-list-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.wb-left-list-title { display: flex; align-items: center; gap: 6px; font-size: 15px; font-weight: 600; color: #303133; min-width: 0; }
.wb-left-list-title span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-cards { display: flex; flex-direction: column; gap: 10px; min-height: 80px; }
.wb-left-card { position: relative; background: #fff; border: 1px solid #ebeef5; border-radius: 4px; padding: 12px 88px 12px 14px; cursor: pointer; transition: all .2s;
  margin: 0 2px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wb-left-card:hover { border-color: #c6e2ff; }
.wb-left-card.active { background: #e6f4ff; border-color: #409eff; }
.wb-left-card-top { display: flex; align-items: flex-start; margin-bottom: 8px; }
.wb-left-card-title { flex: 1; min-width: 0; font-size: 14px; font-weight: 600; color: #303133; line-height: 1.4;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-card-ops { position: absolute; top: 8px; right: 8px; z-index: 1; display: flex; align-items: center; }
.wb-left-card-ops .el-button { padding: 0 4px; height: 22px; }
.wb-left-card-mid { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 8px; }
.wb-left-card-tag { display: inline-block; padding: 0 6px; height: 20px; line-height: 20px; border-radius: 3px; font-size: 12px; }
.wb-left-card-tag.tag-high { background: #fef0f0; color: #f56c6c; }
.wb-left-card-tag.tag-mid { background: #fdf6ec; color: #e6a23c; }
.wb-left-card-tag.tag-low { background: #f0f9eb; color: #67c23a; }
.wb-left-card-tag.tag-default { background: #f4f4f5; color: #909399; }
.wb-left-card-progress { color: #409eff; font-size: 13px; font-weight: 500; }
.wb-left-card-meta { font-size: 12px; color: #909399; line-height: 1.6; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-content { flex: 1; min-width: 0; background: #fff; border-radius: 8px; padding: 12px 16px; overflow: auto;
  box-shadow: 0 2px 8px rgba(0,0,0,.06); }
.wb-top-tabs { margin-bottom: 12px; }
.wb-tab-content { min-height: 200px; }
.wb-panel-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; font-weight: 600; color: #303133; }
.wb-panel-actions { display: flex; align-items: center; gap: 8px; }
.wb-list-toolbar { margin-bottom: 12px; padding: 12px; background: #fafafa; border: 1px solid #ebeef5; border-radius: 6px; }
.wb-query-row { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-bottom: 10px; }
.wb-query-item { min-width: 0; }
.wb-btn-row { display: flex; flex-wrap: wrap; gap: 8px; }
.wb-advanced-body { display: flex; flex-direction: column; gap: 12px; padding: 4px 4px 16px; }
.wb-advanced-actions { display: flex; gap: 8px; margin-top: 8px; }
.wb-native-form { max-width: 100%; }
.wb-pager { margin-top: 12px; justify-content: flex-end; }
.wb-lr-right-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; font-weight: 600; }
.wb-lr-split { display: flex; gap: 12px; min-height: 360px; }
.wb-lr-split-left { width: 38%; min-width: 300px; border-right: 1px solid #ebeef5; padding-right: 12px; }
.wb-lr-split-right { flex: 1; min-width: 0; }
.form-dialog :deep(.el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  display: none;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
}
.form-dialog :deep(.app-container) {
  padding: 0 !important;
}
.form-dialog :deep(.el-card) {
  border: none;
}
/* 一对一表单样式对齐 pc-form（表格边框表单） */
.lc-table-form {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}
.lc-table-form :deep(.el-row) { margin: 0 !important; }
.lc-table-form :deep(.el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}
.lc-table-form :deep(.el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}
.lc-table-form :deep(.el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
  flex: 1;
  min-width: 0;
}
.lc-table-form :deep(.el-input),
.lc-table-form :deep(.el-select),
.lc-table-form :deep(.el-cascader),
.lc-table-form :deep(.el-date-editor),
.lc-table-form :deep(.el-textarea) { width: 100%; }
.form-group-header {
  display: flex; align-items: center; gap: 8px; width: 100%;
  padding: 8px 12px; margin: 4px 0 12px; border-radius: 4px;
  background: linear-gradient(90deg, #ecf5ff 0%, #f5f7fa 100%);
}
.form-group-bar { width: 3px; height: 16px; background: #409eff; border-radius: 2px; }
.form-group-icon { color: #409eff; }
.form-group-title { font-weight: 600; color: #303133; }
.lc-table-form :deep(.form-group-col) { margin-bottom: 4px; }
.lc-table-form :deep(.is-vertical) { flex-direction: column; align-items: stretch; }
.lc-table-form :deep(.is-vertical .el-form-item__label) {
  justify-content: flex-start; text-align: left; border-right: none;
  border-bottom: 1px solid #e4e7ed; width: 100% !important; max-width: 100% !important;
}
.lc-table-form :deep(.is-vertical .el-form-item__content) {
  width: 100%; max-width: 100%; margin-left: 0 !important;
}
</style>
