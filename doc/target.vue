<template>
  <div class="wb-detail" :class="{ 'wb-solo': soloMode }">
    <div v-if="!soloMode" class="wb-header">
      <div class="wb-header-bar">
        <div class="wb-header-title-text">{{ headerTitle }}</div>
        <div class="wb-header-fields">
          <div v-for="f in headerInfoFields" :key="f.columnName" class="wb-info-item">
            <span class="wb-info-label">{{ f.columnComment }}：</span>
            <span class="wb-info-value">{{ formatValue(mainRecord[f.columnName]) }}</span>
          </div>
        </div>
      </div>
    </div>
    <div class="wb-body">
      
      <div v-if="!soloMode" class="wb-left-nav">
        
        <div v-for="group in navGroups" :key="group.key" class="wb-nav-group">
          <div class="wb-nav-group-title" :class="{ expanded: expandedGroups[group.key] !== false }"
               @click="toggleGroup(group.key)">
            <span>{{ group.label }}</span>
            <span class="wb-nav-caret">{{ expandedGroups[group.key] === false ? '▸' : '▾' }}</span>
          </div>
          <div v-show="expandedGroups[group.key] !== false" class="wb-nav-group-body">
            <div v-for="tab in group.tabs" :key="tab.key" class="wb-nav-item"
                 :class="{ active: isNavTabActive(tab) }" @click="selectNavNode(tab.key)">
              <span>{{ tab.label }}</span>
            </div>
          </div>
        </div>
        <template v-if="!navGroups.length && !singleSubMode">
          <div v-for="tab in flatTabs" :key="tab.key" class="wb-nav-item"
               :class="{ active: activeNode === tab.key }" @click="selectNavNode(tab.key)">
            <span>{{ tab.label }}</span>
          </div>
        </template>
        <div class="wb-left-list-panel"><div class="wb-left-list-head">
            <div class="wb-left-list-title">
              <el-icon><Grid /></el-icon>
              <span>{{ leftRight.leftModuleName || singleSub?.moduleName }}</span>
            </div>
            <el-button type="primary" size="small" @click="openEditor(leftRight.enabled ? 'left' : 'sub', null, leftRight.enabled ? null : singleSub)">
              添加{{ leftRight.leftModuleName || singleSub?.moduleName || '' }}
            </el-button>
          </div>
          <div v-loading="leftLoading" class="wb-left-cards">
            <div v-for="row in leftRows" :key="row.id"
              class="wb-left-card"
              :class="{ active: String(selectedLeftId) === String(row.id) }"
              @click="onLeftRowClick(row)">
              <div class="wb-left-card-top">
                <div class="wb-left-card-title" :title="leftCardValue(row, 0)">{{ leftCardValue(row, 0) || '-' }}</div>
                <div class="wb-left-card-ops" @click.stop>
                  <el-icon class="wb-left-card-op" title="编辑" @click="openEditor(leftRight.enabled ? 'left' : 'sub', row, leftRight.enabled ? null : singleSub)"><Edit /></el-icon>
                  <el-icon class="wb-left-card-op" title="删除" @click="removeLeftRow(row)"><Delete /></el-icon>
                </div>
              </div>
              <div v-if="leftCardColumns.length > 1" class="wb-left-card-mid">
                <span class="wb-left-card-tag" :class="leftCardTagClass(row)">{{ leftCardValue(row, 1) }}</span>
                <span v-if="leftCardColumns.length > 2" class="wb-left-card-progress">{{ leftCardProgress(row) }}</span>
              </div>
              <div v-for="c in leftCardColumns.slice(3)" :key="c.columnName" class="wb-left-card-meta">
                {{ row[c.columnName] }}
              </div>
            </div>
            <el-empty v-if="!leftLoading && !(leftRows || []).length" :image-size="48" description="暂无数据" />
          </div>
          <el-pagination v-if="leftTotal > 0" class="wb-pager" small layout="prev, pager, next"
            :total="leftTotal" v-model:current-page="leftPage" :page-size="leftPageSize"
            @current-change="loadLeftList" /></div>
      </div>
      <div class="wb-content">
        
        
        <div v-for="sub in navSubModels" :key="sub.tableName"
          v-show="String(activeNode) === String(sub.tableName) || String(activeNode) === String(sub.key)"
          class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else-if="sub.oneToOne">
            <div class="wb-panel-head">
              <span>{{ sub.moduleName }}</span>
              <el-button type="primary" size="small" :loading="subState[sub.tableName]?.saving" @click="saveSubForm(sub)">保存</el-button>
            </div>
            <el-skeleton v-if="subState[sub.tableName]?.loading" :rows="4" animated />
            <el-form v-else :model="subState[sub.tableName].form" label-width="120px" class="wb-native-form">
              <el-row :gutter="16">
                <el-col v-for="f in (sub.formFields || [])" :key="f.columnName" :span="f.componentType === 'textarea' ? 24 : 12">
                  <el-form-item :label="f.columnComment">
                    <el-input-number v-if="f.componentType === 'number'" v-model="subState[sub.tableName].form[f.columnName]" style="width: 100%" controls-position="right" />
                    <el-switch v-else-if="f.componentType === 'switch'" v-model="subState[sub.tableName].form[f.columnName]" />
                    <el-date-picker v-else-if="f.componentType === 'date'" v-model="subState[sub.tableName].form[f.columnName]" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
                    <el-date-picker v-else-if="f.componentType === 'datetime'" v-model="subState[sub.tableName].form[f.columnName]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
                    <el-input v-else-if="f.componentType === 'textarea'" v-model="subState[sub.tableName].form[f.columnName]" type="textarea" :rows="3" />
                    <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio'" v-model="subState[sub.tableName].form[f.columnName]" clearable style="width: 100%">
                      <el-option label="全部" value="" />
                    </el-select>
                    <el-input v-else v-model="subState[sub.tableName].form[f.columnName]" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </template>
          <template v-else>
            <div class="wb-list-toolbar">
              <div class="wb-query-row">
                <div v-for="f in quickQueryFields(sub)" :key="f.columnName" class="wb-query-item">
                  <el-date-picker v-if="f.componentType === 'date' || f.componentType === 'datetime'"
                v-model="subState[sub.tableName].query[f.columnName]" type="date" value-format="YYYY-MM-DD" clearable
                :placeholder="'请选择' + f.columnComment" style="width: 100%" />
              <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio' || f.componentType === 'switch'"
                v-model="subState[sub.tableName].query[f.columnName]" clearable :placeholder="'请选择' + f.columnComment" style="width: 100%">
                <el-option label="全部" value="" />
              </el-select>
              <el-input v-else v-model="subState[sub.tableName].query[f.columnName]" clearable
                :placeholder="'请输入' + f.columnComment" @keyup.enter="runSubQuery(sub)" />
                </div>
              </div>
              <div class="wb-btn-row">
                <el-button type="primary" icon="Search" @click="runSubQuery(sub)">查询</el-button>
                <el-button icon="Refresh" @click="resetSubQuery(sub)">重置</el-button>
                <el-button icon="Operation" @click="openAdvancedQuery(sub)">高级查询</el-button>
                <el-button type="primary" plain icon="Plus" @click="openEditor('sub', null, sub)">添加</el-button>
                <el-button plain icon="Edit" :disabled="!hasSingleSelection(sub)" @click="editSelected(sub)">修改</el-button>
                <el-button plain icon="View" :disabled="!hasSingleSelection(sub)" @click="viewSelected(sub)">查看</el-button>
                <el-button plain icon="Upload" @click="ElMessage.info('请在模块列表页使用导入')">导入</el-button>
                <el-button plain icon="Download" @click="exportSubList(sub)">导出</el-button>
              </div>
            </div>
            <el-table v-loading="subState[sub.tableName]?.loading" :data="subState[sub.tableName]?.rows || []"
              style="width: 100%" border @selection-change="rows => onSubSelectionChange(sub, rows)">
              <el-table-column type="selection" width="48" align="center" />
              <el-table-column type="index" label="序号" width="55" align="center" />
              <el-table-column v-for="(c, idx) in (sub.columns || []).slice(0, 6)" :key="c.columnName"
                :prop="c.columnName" :label="c.columnComment" min-width="110" show-overflow-tooltip>
                <template v-if="idx === 0" #default="{ row }">
                  <el-button link type="primary" @click="openDetailView(sub.tableName, row)">{{ row[c.columnName] }}</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="(subState[sub.tableName]?.total || 0) > 0" class="wb-pager"
              layout="total, prev, pager, next"
              :total="subState[sub.tableName].total"
              v-model:current-page="subState[sub.tableName].page"
              :page-size="subState[sub.tableName].pageSize"
              @current-change="() => loadSubList(sub)" />
          </template>
        </div>
        
        <div v-show="activeNode === 'lr_panel'" class="wb-tab-content wb-lr-right">
          
          <div class="wb-lr-right-head">
            <span>{{ leftRight.rightModuleName || leftRight.leftModuleName || '详情' }}</span>
            <el-button v-if="leftRight.rightTableName && selectedLeftId" type="primary" size="small"
              @click="openEditor('right', null)">添加</el-button>
          </div>
          <template v-if="leftRight.rightTableName && selectedLeftId">
            <el-table v-loading="rightLoading" :data="rightRows" style="width: 100%" border>
              <el-table-column v-for="(c, idx) in (leftRight.rightColumns || []).slice(0, 6)" :key="c.columnName"
                :prop="c.columnName" :label="c.columnComment" min-width="110" show-overflow-tooltip>
                <template v-if="idx === 0" #default="{ row }">
                  <el-button link type="primary" @click="openDetailView(leftRight.rightTableName, row)">{{ row[c.columnName] }}</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="rightTotal > 0" class="wb-pager" layout="total, prev, pager, next"
              :total="rightTotal" v-model:current-page="rightPage" :page-size="rightPageSize"
              @current-change="loadRightList" />
          </template>
          <el-form v-else-if="selectedLeftId && leftRight.leftTableName" :model="leftDetailForm" label-width="120px" class="wb-native-form">
            <el-row :gutter="16">
              <el-col v-for="f in (leftRight.leftFormFields || [])" :key="f.columnName" :span="f.componentType === 'textarea' ? 24 : 12">
                <el-form-item :label="f.columnComment">
                  <el-input-number v-if="f.componentType === 'number'" v-model="leftDetailForm[f.columnName]" style="width: 100%" controls-position="right" />
                    <el-switch v-else-if="f.componentType === 'switch'" v-model="leftDetailForm[f.columnName]" />
                    <el-date-picker v-else-if="f.componentType === 'date'" v-model="leftDetailForm[f.columnName]" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
                    <el-date-picker v-else-if="f.componentType === 'datetime'" v-model="leftDetailForm[f.columnName]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
                    <el-input v-else-if="f.componentType === 'textarea'" v-model="leftDetailForm[f.columnName]" type="textarea" :rows="3" />
                    <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio'" v-model="leftDetailForm[f.columnName]" clearable style="width: 100%">
                      <el-option label="全部" value="" />
                    </el-select>
                    <el-input v-else v-model="leftDetailForm[f.columnName]" clearable />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <el-button type="primary" :loading="leftDetailSaving" @click="saveLeftDetail">保存</el-button>
            </el-form-item>
          </el-form>
          <el-empty v-else description="请在左侧选择一条数据" :image-size="72" />
          
        </div>
        
      </div>
    </div>

    <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <div v-if="advancedSub" class="wb-advanced-body">
        <div v-for="f in (advancedSub.queryFields || [])" :key="f.columnName" class="wb-advanced-item">
          <el-date-picker v-if="f.componentType === 'date' || f.componentType === 'datetime'"
            v-model="subState[advancedSub.tableName].query[f.columnName]" type="date" value-format="YYYY-MM-DD"
            clearable :placeholder="'请选择' + f.columnComment" style="width: 100%" />
          <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio' || f.componentType === 'switch'"
            v-model="subState[advancedSub.tableName].query[f.columnName]" clearable :placeholder="'请选择' + f.columnComment" style="width: 100%">
            <el-option label="全部" value="" />
          </el-select>
          <el-input v-else v-model="subState[advancedSub.tableName].query[f.columnName]" clearable
            :placeholder="'请输入' + f.columnComment" />
        </div>
        <div class="wb-advanced-actions">
          <el-button type="primary" @click="runSubQuery(advancedSub); advancedVisible = false">查询</el-button>
          <el-button @click="resetSubQuery(advancedSub)">重置</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="detailVisible" :title="detailTitle" width="82%" top="5vh" append-to-body destroy-on-close>
      <el-form v-if="detailVisible" :model="detailForm" label-width="120px" class="wb-native-form" disabled>
        <el-row :gutter="16">
          <el-col v-for="f in detailFields" :key="f.columnName" :span="f.componentType === 'textarea' ? 24 : 12">
            <el-form-item :label="f.columnComment">
              <el-input v-model="detailForm[f.columnName]" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-dialog>

    <el-dialog v-model="editorVisible" :title="editorTitle" width="720px" append-to-body destroy-on-close>
      <el-form :model="editorForm" label-width="120px" class="wb-native-form">
        <el-row :gutter="16">
          <el-col v-for="f in editorFields" :key="f.columnName" :span="f.componentType === 'textarea' ? 24 : 12">
            <el-form-item :label="f.columnComment">
              <el-input-number v-if="f.componentType === 'number'" v-model="editorForm[f.columnName]" style="width: 100%" controls-position="right" />
                    <el-switch v-else-if="f.componentType === 'switch'" v-model="editorForm[f.columnName]" />
                    <el-date-picker v-else-if="f.componentType === 'date'" v-model="editorForm[f.columnName]" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
                    <el-date-picker v-else-if="f.componentType === 'datetime'" v-model="editorForm[f.columnName]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
                    <el-input v-else-if="f.componentType === 'textarea'" v-model="editorForm[f.columnName]" type="textarea" :rows="3" />
                    <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio'" v-model="editorForm[f.columnName]" clearable style="width: 100%">
                      <el-option label="全部" value="" />
                    </el-select>
                    <el-input v-else v-model="editorForm[f.columnName]" clearable />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取 消</el-button>
        <el-button type="primary" :loading="editorSaving" @click="submitEditor">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, computed, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid, Edit, Delete } from '@element-plus/icons-vue'
import request from '@/utils/request'

const props = defineProps({
  id: { type: [String, Number], default: undefined }
})
const route = useRoute()
const workbenchName = 'test'
const mainModuleName = '课程管理'
const mainTableName = 'lc_kc'
const hasTopHeader = true
const currentId = computed(() => props.id ?? route.query?.id ?? route.query?.mainId ?? route.params?.id)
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
const activeNode = ref(hasTopHeader ? '' : 'main')
const mainRecord = ref({})
const mainForm = ref({})
const mainSaving = ref(false)
const infoFields = [{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"课程分类","componentType":"input","required":false},{"columnName":"course_no","columnComment":"课程编号","componentType":"input","required":false},{"columnName":"teacher","columnComment":"讲师","componentType":"input","required":false},{"columnName":"principal","columnComment":"负责人","componentType":"input","required":false}]
const mainFormFields = [{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"课程分类","componentType":"input","required":false},{"columnName":"course_no","columnComment":"课程编号","componentType":"input","required":false},{"columnName":"duration","columnComment":"课程时长","componentType":"number","required":false},{"columnName":"charge_type","columnComment":"收费方式","componentType":"select","required":false},{"columnName":"price","columnComment":"价格","componentType":"number","required":false},{"columnName":"teacher","columnComment":"讲师","componentType":"input","required":false},{"columnName":"principal","columnComment":"负责人","componentType":"input","required":false},{"columnName":"is_pub","columnComment":"是否公开","componentType":"switch","required":false},{"columnName":"sort","columnComment":"排序值","componentType":"number","required":false},{"columnName":"status","columnComment":"状态","componentType":"select","required":false},{"columnName":"audit_state","columnComment":"审核状态","componentType":"select","required":false},{"columnName":"hot_score","columnComment":"热度评分","componentType":"input","required":false},{"columnName":"diff_level","columnComment":"难度等级","componentType":"input","required":false},{"columnName":"valid_start","columnComment":"有效期起","componentType":"input","required":false},{"columnName":"valid_end","columnComment":"有效期止","componentType":"input","required":false}]
const navSubModels = [{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","key":"lc_zj","label":"课程章节","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input","required":false},{"columnName":"category_id","columnComment":"章节类型","componentType":"input","required":false},{"columnName":"code","columnComment":"章节编码","componentType":"input","required":false},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","required":false},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","required":false}],"formFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input","required":false},{"columnName":"category_id","columnComment":"章节类型","componentType":"input","required":false},{"columnName":"video_upload","columnComment":"视频文件","componentType":"input","required":false},{"columnName":"audio_upload","columnComment":"音频文件","componentType":"input","required":false},{"columnName":"sort_num","columnComment":"排序号","componentType":"number","required":false},{"columnName":"code","columnComment":"章节编码","componentType":"input","required":false},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","required":false},{"columnName":"preview_duration","columnComment":"试看时长","componentType":"number","required":false},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","required":false},{"columnName":"publish_state","columnComment":"发布状态","componentType":"select","required":false}],"related":true,"linkMode":"relation","relateFieldName":"chapter_ids","fkColumnName":null,"oneToOne":true},{"id":"347968848542175232","tableName":"lc_kcsq","moduleName":"课程申请","key":"lc_kcsq","label":"课程申请","columns":[{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"申请类型","componentType":"input","required":false},{"columnName":"sfjj","columnComment":"是否加急","componentType":"switch","required":false},{"columnName":"lxr","columnComment":"联系人","componentType":"input","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false}],"formFields":[{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"申请类型","componentType":"input","required":false},{"columnName":"qwksrq","columnComment":"期望开始日期","componentType":"input","required":false},{"columnName":"qwjsrq","columnComment":"期望结束日期","componentType":"input","required":false},{"columnName":"sqks","columnComment":"申请课时","componentType":"number","required":false},{"columnName":"xxfs","columnComment":"学习方式","componentType":"radio","required":false},{"columnName":"jjcd","columnComment":"紧急程度","componentType":"radio","required":false},{"columnName":"sfjj","columnComment":"是否加急","componentType":"switch","required":false},{"columnName":"lxr","columnComment":"联系人","componentType":"input","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false},{"columnName":"shzt","columnComment":"审核状态","componentType":"radio","required":false}],"related":true,"linkMode":"fk","relateFieldName":null,"fkColumnName":"course_id","oneToOne":false}]
const categoryMeta = [{"key":"cat_356325858291617792","label":"123","tabs":[{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","key":"lc_zj","label":"课程章节","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input","required":false},{"columnName":"category_id","columnComment":"章节类型","componentType":"input","required":false},{"columnName":"code","columnComment":"章节编码","componentType":"input","required":false},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","required":false},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","required":false}],"formFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input","required":false},{"columnName":"category_id","columnComment":"章节类型","componentType":"input","required":false},{"columnName":"video_upload","columnComment":"视频文件","componentType":"input","required":false},{"columnName":"audio_upload","columnComment":"音频文件","componentType":"input","required":false},{"columnName":"sort_num","columnComment":"排序号","componentType":"number","required":false},{"columnName":"code","columnComment":"章节编码","componentType":"input","required":false},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","required":false},{"columnName":"preview_duration","columnComment":"试看时长","componentType":"number","required":false},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","required":false},{"columnName":"publish_state","columnComment":"发布状态","componentType":"select","required":false}],"related":true,"linkMode":"relation","relateFieldName":"chapter_ids","fkColumnName":null,"oneToOne":true}]},{"key":"cat_356325858312589312","label":"3333","tabs":[{"id":"347968848542175232","tableName":"lc_kcsq","moduleName":"课程申请","key":"lc_kcsq","label":"课程申请","columns":[{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"申请类型","componentType":"input","required":false},{"columnName":"sfjj","columnComment":"是否加急","componentType":"switch","required":false},{"columnName":"lxr","columnComment":"联系人","componentType":"input","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false}],"formFields":[{"columnName":"title","columnComment":"课程名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"申请类型","componentType":"input","required":false},{"columnName":"qwksrq","columnComment":"期望开始日期","componentType":"input","required":false},{"columnName":"qwjsrq","columnComment":"期望结束日期","componentType":"input","required":false},{"columnName":"sqks","columnComment":"申请课时","componentType":"number","required":false},{"columnName":"xxfs","columnComment":"学习方式","componentType":"radio","required":false},{"columnName":"jjcd","columnComment":"紧急程度","componentType":"radio","required":false},{"columnName":"sfjj","columnComment":"是否加急","componentType":"switch","required":false},{"columnName":"lxr","columnComment":"联系人","componentType":"input","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false},{"columnName":"shzt","columnComment":"审核状态","componentType":"radio","required":false}],"related":true,"linkMode":"fk","relateFieldName":null,"fkColumnName":"course_id","oneToOne":false}]}]
const leftRight = {"enabled":true,"leftModelId":"347973802824699904","rightModelId":"349379372941185024","leftTableName":"lc_kcgl","leftModuleName":"在线考试考场管理","leftColumns":[{"columnName":"title","columnComment":"考场名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"考试类型","componentType":"input","required":false},{"columnName":"kcbh","columnComment":"考场编号","componentType":"input","required":false},{"columnName":"sfjk","columnComment":"是否监考","componentType":"switch","required":false},{"columnName":"sfxsda","columnComment":"显示答案","componentType":"switch","required":false},{"columnName":"sfqy","columnComment":"是否启用","componentType":"switch","required":false}],"leftFormFields":[{"columnName":"title","columnComment":"考场名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"考试类型","componentType":"input","required":false},{"columnName":"kcbh","columnComment":"考场编号","componentType":"input","required":false},{"columnName":"kssj","columnComment":"开始时间","componentType":"input","required":false},{"columnName":"jssj","columnComment":"结束时间","componentType":"input","required":false},{"columnName":"kssc","columnComment":"考试时长","componentType":"number","required":false},{"columnName":"jgfz","columnComment":"及格分数","componentType":"number","required":false},{"columnName":"zgfz","columnComment":"总分","componentType":"number","required":false},{"columnName":"cjcs","columnComment":"参考次数","componentType":"number","required":false},{"columnName":"sfjk","columnComment":"是否监考","componentType":"switch","required":false},{"columnName":"sfxsda","columnComment":"显示答案","componentType":"switch","required":false},{"columnName":"sfqy","columnComment":"是否启用","componentType":"switch","required":false}],"leftLinkMode":"relation","leftRelateFieldName":"kcgl_id","leftFkColumnName":null,"rightTableName":"lc_zxkskcsq","rightModuleName":"考场申请","rightColumns":[{"columnName":"title","columnComment":"申请名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"考试类型","componentType":"input","required":false},{"columnName":"sqbh","columnComment":"申请编号","componentType":"input","required":false},{"columnName":"ksmc","columnComment":"考试名称","componentType":"input","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false}],"rightFormFields":[{"columnName":"title","columnComment":"申请名称","componentType":"input","required":false},{"columnName":"category_id","columnComment":"考试类型","componentType":"input","required":false},{"columnName":"sqbh","columnComment":"申请编号","componentType":"input","required":false},{"columnName":"ksmc","columnComment":"考试名称","componentType":"input","required":false},{"columnName":"shzt","columnComment":"审核状态","componentType":"select","required":false},{"columnName":"lxdh","columnComment":"联系电话","componentType":"input","required":false}],"rightLinkMode":"fk","rightRelateFieldName":null,"rightFkColumnName":"kcgl_id"}
const singleSubMode = false
const singleSub = navSubModels.length === 1 ? navSubModels[0] : null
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
const editorVisible = ref(false)
const editorSaving = ref(false)
const editorTitle = ref('')
const editorForm = ref({})
const editorFields = ref([])
const editorTableName = ref('')
const editorMode = ref('')
const editorSub = ref(null)
const advancedVisible = ref(false)
const advancedSub = ref(null)
const detailVisible = ref(false)
const detailTitle = ref('查看详情')
const detailForm = ref({})
const detailFields = ref([])

const leftCardColumns = computed(() => {
  if (leftRight.enabled) return leftRight.leftColumns || []
  return singleSub?.columns || []
})

const headerTitle = computed(() => {
  const first = (infoFields || [])[0]
  if (first) {
    const v = mainRecord.value?.[first.columnName]
    if (v !== null && v !== undefined && v !== '') return formatValue(v)
  }
  return workbenchName || mainModuleName
})
const headerInfoFields = computed(() => (infoFields || []).slice(1, 6))

;(navSubModels || []).forEach(sub => {
  subState[sub.tableName] = {
    rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
    form: {}, query: {}
  }
  subSelection[sub.tableName] = []
})

const navGroups = computed(() => {
  return (categoryMeta || []).map(g => ({
    key: g.key,
    label: g.label,
    tabs: (g.tabs || []).map(t => ({
      key: String(t.tableName || t.key || ''),
      tableName: t.tableName,
      label: t.label || t.moduleName
    })).filter(t => t.key)
  })).filter(g => g.tabs.length)
})

const flatTabs = computed(() => {
  if (navGroups.value.length) {
    const list = []
    for (const g of navGroups.value) list.push(...g.tabs)
    return list
  }
  return (navSubModels || []).map(s => ({
    key: String(s.tableName || s.key),
    tableName: s.tableName,
    label: s.moduleName || s.label
  }))
})

const validNodeKeys = computed(() => {
  const keys = new Set()
  if (!hasTopHeader) keys.add('main')
  for (const t of flatTabs.value) {
    keys.add(t.key)
    if (t.tableName) keys.add(String(t.tableName))
  }
  for (const s of navSubModels || []) {
    if (s.tableName) keys.add(String(s.tableName))
    if (s.key) keys.add(String(s.key))
  }
  if (leftRight.enabled) keys.add('lr_panel')
  if (singleSubMode) keys.add('single_sub')
  return keys
})

function quickQueryFields(sub) {
  return (sub.queryFields || []).slice(0, 4)
}

function findSubByNode(key) {
  const k = String(key || '')
  return (navSubModels || []).find(s =>
    String(s.tableName) === k || String(s.key || '') === k || String(s.moduleName || '') === k || String(s.id || '') === k
  ) || null
}

function isNavTabActive(tab) {
  const k = String(activeNode.value || '')
  if (!k || !tab) return false
  return k === String(tab.key || '') || k === String(tab.tableName || '')
}

function isSubActive(sub) {
  const k = String(activeNode.value || '')
  if (!k || !sub) return false
  return k === String(sub.tableName || '') || k === String(sub.key || '') || k === String(sub.moduleName || '') || k === String(sub.id || '')
}

function selectNavNode(key) {
  const next = resolveNodeKey(key)
  activeNode.value = next
  for (const g of categoryMeta || []) {
    const hit = (g.tabs || []).some(t => {
      const tk = String(t.tableName || t.key || '')
      return tk === String(next) || String(t.key || '') === String(next) || String(t.moduleName || '') === String(next)
    })
    if (hit) expandedGroups[g.key] = true
  }
  refreshActivePanel()
}

function resolveNodeKey(raw) {
  if (!raw && raw !== 0) return defaultNodeKey()
  const key = String(raw)
  if (validNodeKeys.value.has(key)) {
    const sub = findSubByNode(key)
    return sub ? String(sub.tableName || sub.key) : key
  }
  const byName = findSubByNode(key)
  if (byName) return String(byName.tableName || byName.key)
  if (leftRight.enabled && (key === leftRight.leftTableName || key === leftRight.leftModuleName)) return 'lr_panel'
  if (singleSubMode && singleSub && (key === singleSub.tableName || key === singleSub.moduleName)) return 'single_sub'
  return defaultNodeKey()
}

function defaultNodeKey() {
  if (!hasTopHeader) return 'main'
  if (singleSubMode) return 'single_sub'
  if (flatTabs.value.length) return flatTabs.value[0].key
  if (leftRight.enabled) return 'lr_panel'
  return 'main'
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

function buildRelateQuery(linkMode, fkColumn, relateField, parentId, parentRecord) {
  const p = {}
  if (!parentId) return p
  if (linkMode === 'fk' && fkColumn) {
    p[fkColumn] = parentId
    return p
  }
  if (linkMode === 'relation' && relateField && parentRecord) {
    const raw = parentRecord[relateField]
    if (raw === null || raw === undefined || raw === '') return { id: -1 }
    const ids = String(raw).split(',').map(s => s.trim()).filter(Boolean)
    if (ids.length === 1) p.id = ids[0]
    else if (ids.length > 1) p.id_in = ids.join(',')
    else p.id = -1
  }
  return p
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
      mainForm.value = { ...res.data }
    }
  } catch (e) { console.error(e) }
}

async function saveMainForm() {
  if (!currentId.value) return
  mainSaving.value = true
  try {
    const payload = { ...mainForm.value, id: currentId.value }
    const res = await request({ url: '/lowCode/data/' + mainTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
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

async function loadSubList(sub) {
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
    const params = {
      ...buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainRecord.value),
      ...cleanQuery(state.query)
    }
    const data = await fetchList(sub.tableName, params, state.page, state.pageSize)
    state.rows = data.rows
    state.total = data.total
  } catch (e) {
    console.error(e)
    state.rows = []
    state.total = 0
  } finally { state.loading = false }
}

async function loadSubForm(sub) {
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.form = {}
    return
  }
  state.loading = true
  try {
    if (sub.linkMode === 'relation' && sub.relateFieldName) {
      const raw = mainRecord.value?.[sub.relateFieldName]
      if (raw === null || raw === undefined || raw === '') {
        state.form = {}
        return
      }
      const id = String(raw).split(',').map(s => s.trim()).filter(Boolean)[0]
      if (!id) { state.form = {}; return }
      const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + id, method: 'get' })
      state.form = (res.code === 200 && res.data) ? { ...res.data } : {}
      return
    }
    const params = buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainRecord.value)
    const data = await fetchList(sub.tableName, params, 1, 1)
    state.form = data.rows[0] ? { ...data.rows[0] } : {}
  } catch (e) {
    console.error(e)
    state.form = {}
  } finally { state.loading = false }
}

async function loadSubPanel(sub) {
  if (!sub?.tableName) return
  if (!subState[sub.tableName]) {
    subState[sub.tableName] = {
      rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
      form: {}, query: {}
    }
    subSelection[sub.tableName] = []
  }
  if (sub.oneToOne) await loadSubForm(sub)
  else await loadSubList(sub)
}

async function saveSubForm(sub) {
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  state.saving = true
  try {
    const payload = { ...state.form }
    const method = payload.id ? 'put' : 'post'
    if (!payload.id && sub.linkMode === 'fk' && sub.fkColumnName && currentId.value) {
      payload[sub.fkColumnName] = currentId.value
    }
    const res = await request({ url: '/lowCode/data/' + sub.tableName, method, data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      await loadSubForm(sub)
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { state.saving = false }
}

function runSubQuery(sub) {
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) state.page = 1
  loadSubList(sub)
}

function resetSubQuery(sub) {
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) {
    state.query = {}
    state.page = 1
  }
  loadSubList(sub)
}

function openAdvancedQuery(sub) {
  advancedSub.value = sub
  advancedVisible.value = true
}

function onSubSelectionChange(sub, rows) {
  subSelection[sub.tableName] = rows || []
}

function hasSingleSelection(sub) {
  return (subSelection[sub.tableName] || []).length === 1
}

function editSelected(sub) {
  const row = (subSelection[sub.tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, sub)
}

function viewSelected(sub) {
  const row = (subSelection[sub.tableName] || [])[0]
  if (!row) return
  openDetailView(sub.tableName, row)
}

function exportSubList(sub) {
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  const params = new URLSearchParams({
    ...buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainRecord.value),
    ...cleanQuery(state?.query)
  })
  window.open('/lowCode/data/' + sub.tableName + '/export?' + params.toString(), '_blank')
}

async function openDetailView(tableName, row) {
  if (!tableName || !row?.id) return
  detailTitle.value = '查看详情'
  detailFields.value = []
  detailForm.value = { ...row }
  const sub = (navSubModels || []).find(s => s.tableName === tableName)
  if (sub) detailFields.value = sub.formFields || sub.columns || []
  else if (leftRight.rightTableName === tableName) detailFields.value = leftRight.rightFormFields || leftRight.rightColumns || []
  else if (leftRight.leftTableName === tableName) detailFields.value = leftRight.leftFormFields || leftRight.leftColumns || []
  else detailFields.value = Object.keys(row).filter(k => k !== 'id').slice(0, 12).map(k => ({ columnName: k, columnComment: k, componentType: 'input' }))
  try {
    const res = await request({ url: '/lowCode/data/' + tableName + '/' + row.id, method: 'get' })
    if (res.code === 200 && res.data) detailForm.value = { ...res.data }
  } catch (e) { console.error(e) }
  detailVisible.value = true
}

async function loadLeftList() {
  const tableName = leftRight.enabled ? leftRight.leftTableName : singleSub?.tableName
  const linkMode = leftRight.enabled ? leftRight.leftLinkMode : singleSub?.linkMode
  const fk = leftRight.enabled ? leftRight.leftFkColumnName : singleSub?.fkColumnName
  const relate = leftRight.enabled ? leftRight.leftRelateFieldName : singleSub?.relateFieldName
  if (!tableName) return
  if (!currentId.value) {
    leftRows.value = []
    leftTotal.value = 0
    return
  }
  leftLoading.value = true
  try {
    const params = buildRelateQuery(linkMode, fk, relate, currentId.value, mainRecord.value)
    const data = await fetchList(tableName, params, leftPage.value, leftPageSize)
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
  if (!leftRight.rightTableName || !selectedLeftId.value) {
    rightRows.value = []
    rightTotal.value = 0
    return
  }
  rightLoading.value = true
  try {
    const parent = leftRows.value.find(r => String(r.id) === String(selectedLeftId.value)) || {}
    const params = buildRelateQuery(leftRight.rightLinkMode, leftRight.rightFkColumnName, leftRight.rightRelateFieldName, selectedLeftId.value, parent)
    const data = await fetchList(leftRight.rightTableName, params, rightPage.value, rightPageSize)
    rightRows.value = data.rows
    rightTotal.value = data.total
  } catch (e) {
    console.error(e)
    rightRows.value = []
    rightTotal.value = 0
  } finally { rightLoading.value = false }
}

async function loadLeftDetail() {
  if (!selectedLeftId.value || !leftRight.leftTableName) {
    leftDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + leftRight.leftTableName + '/' + selectedLeftId.value, method: 'get' })
    leftDetailForm.value = (res.code === 200 && res.data) ? { ...res.data } : {}
  } catch (e) {
    console.error(e)
    leftDetailForm.value = {}
  }
}

async function loadSingleDetail() {
  if (!selectedLeftId.value || !singleSub?.tableName) {
    singleDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + singleSub.tableName + '/' + selectedLeftId.value, method: 'get' })
    singleDetailForm.value = (res.code === 200 && res.data) ? { ...res.data } : {}
  } catch (e) {
    console.error(e)
    singleDetailForm.value = {}
  }
}

async function saveLeftDetail() {
  if (!leftDetailForm.value?.id) return
  leftDetailSaving.value = true
  try {
    const payload = { ...leftDetailForm.value }
    const res = await request({ url: '/lowCode/data/' + leftRight.leftTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      await loadLeftList()
    }
  } catch (e) { console.error(e) }
  finally { leftDetailSaving.value = false }
}

async function saveSingleDetail() {
  if (!singleDetailForm.value?.id || !singleSub?.tableName) return
  singleDetailSaving.value = true
  try {
    const payload = { ...singleDetailForm.value }
    const res = await request({ url: '/lowCode/data/' + singleSub.tableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      await loadLeftList()
      await loadSingleDetail()
    }
  } catch (e) { console.error(e) }
  finally { singleDetailSaving.value = false }
}

function onLeftRowClick(row) {
  selectedLeftId.value = row?.id
  if (leftRight.enabled) {
    selectNavNode('lr_panel')
    rightPage.value = 1
    if (leftRight.rightTableName) loadRightList()
    else loadLeftDetail()
  } else if (singleSubMode) {
    selectNavNode('single_sub')
    loadSingleDetail()
  }
}

function leftCardValue(row, index) {
  const cols = leftCardColumns.value || []
  const col = cols[index]
  if (!col || !row) return ''
  const v = row[col.columnName]
  return v == null ? '' : String(v)
}

function leftCardTagClass(row) {
  const v = leftCardValue(row, 1)
  if (/高|urgent|high/i.test(v)) return 'tag-high'
  if (/中|important|medium/i.test(v)) return 'tag-mid'
  if (/低|normal|low/i.test(v)) return 'tag-low'
  return 'tag-default'
}

function leftCardProgress(row) {
  const v = leftCardValue(row, 2)
  if (!v) return ''
  if (/%$/.test(v)) return v
  if (/^\d+(\.\d+)?$/.test(v)) return v + '%'
  return v
}

async function removeLeftRow(row) {
  const id = row?.id
  if (!id) return
  const tableName = leftRight.enabled ? leftRight.leftTableName : singleSub?.tableName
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

function openEditor(mode, row, sub) {
  editorMode.value = mode
  editorSub.value = sub || null
  let tableName = ''
  let fields = []
  let title = '编辑'
  const extra = {}
  if (mode === 'sub' && sub) {
    tableName = sub.tableName
    fields = sub.formFields || []
    title = (row ? '编辑' : '新增') + (sub.moduleName || '')
    if (!row && sub.linkMode === 'fk' && sub.fkColumnName && currentId.value) {
      extra[sub.fkColumnName] = currentId.value
    }
  } else if (mode === 'left') {
    tableName = leftRight.leftTableName
    fields = leftRight.leftFormFields || []
    title = (row ? '编辑' : '新增') + (leftRight.leftModuleName || '')
    if (!row && leftRight.leftLinkMode === 'fk' && leftRight.leftFkColumnName && currentId.value) {
      extra[leftRight.leftFkColumnName] = currentId.value
    }
  } else if (mode === 'right') {
    tableName = leftRight.rightTableName
    fields = leftRight.rightFormFields || []
    title = (row ? '编辑' : '新增') + (leftRight.rightModuleName || '')
    if (!row && leftRight.rightLinkMode === 'fk' && leftRight.rightFkColumnName && selectedLeftId.value) {
      extra[leftRight.rightFkColumnName] = selectedLeftId.value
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
  editorTableName.value = tableName
  editorFields.value = fields
  editorTitle.value = title
  editorForm.value = row ? { ...row } : { ...extra }
  editorVisible.value = true
}

async function submitEditor() {
  if (!editorTableName.value) return
  editorSaving.value = true
  try {
    const payload = { ...editorForm.value }
    const method = payload.id ? 'put' : 'post'
    const res = await request({ url: '/lowCode/data/' + editorTableName.value, method, data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      editorVisible.value = false
      if (editorMode.value === 'sub' && editorSub.value) await loadSubPanel(editorSub.value)
      else if (editorMode.value === 'left' || (editorMode.value === 'sub' && singleSubMode)) await loadLeftList()
      else if (editorMode.value === 'right') await loadRightList()
    }
  } catch (e) { console.error(e) }
  finally { editorSaving.value = false }
}

async function removeRow(tableName, id, reloadFn) {
  if (!tableName || !id) return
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
      if (leftRight.rightTableName) loadRightList()
      else loadLeftDetail()
    }
    return
  }
  if (key === 'single_sub') {
    loadLeftList()
    if (selectedLeftId.value) loadSingleDetail()
    return
  }
  const sub = findSubByNode(key)
  if (sub) loadSubPanel(sub)
}

watch(currentId, async () => {
  selectedLeftId.value = null
  await loadMainRecord()
  if (leftRight.enabled || singleSubMode) await loadLeftList()
  refreshActivePanel()
})

onMounted(async () => {
  for (const g of categoryMeta || []) expandedGroups[g.key] = true
  await loadMainRecord()
  applyRouteNode()
  if (leftRight.enabled || singleSubMode) await loadLeftList()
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
.wb-left-card { background: #fff; border: 1px solid #ebeef5; border-radius: 4px; padding: 14px; cursor: pointer; transition: all .2s;
  margin: 0 2px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wb-left-card:hover { border-color: #c6e2ff; }
.wb-left-card.active { background: #e6f4ff; border-color: #409eff; }
.wb-left-card-top { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; margin-bottom: 8px; }
.wb-left-card-title { flex: 1; min-width: 0; font-size: 14px; font-weight: 600; color: #303133; line-height: 1.4;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-card-ops { display: flex; align-items: center; gap: 8px; flex-shrink: 0; color: #c0c4cc; }
.wb-left-card-op { cursor: pointer; font-size: 14px; }
.wb-left-card-op:hover { color: #409eff; }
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
</style>
