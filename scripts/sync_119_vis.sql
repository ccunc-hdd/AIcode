-- 星级评审可视化与低代码配置同步脚本

-- 1. 模板配置 sys_visualization_template
INSERT INTO `sys_visualization_template` (`id`, `template_id`, `module_id`, `name`, `is_pc`, `is_template`, `page_name`, `show_type`, `configs`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`) VALUES ('vis_star_evaluation_form', NULL, '300865563570343936', '星级评审表单详情', 1, 0, 'v_star_form.vue', 1, '{"html": [{"id": "c_alert_form", "displayType": "alert", "nameDisplay": "表单星组件操作提示", "span": 24, "w": 24, "props": {"title": "【星级评审表单内容页】支持表单星组件（Rate）、多维表单型控件的动态录入、验证与更新回显", "type": "info"}}, {"id": "c_star_level", "displayType": "rate", "name": "star_level", "columnName": "star_level", "nameDisplay": "综合评审星级", "span": 12, "w": 12, "required": 1, "props": {"max": 5, "allowHalf": true, "showScore": true, "showText": true}}, {"id": "c_title", "displayType": "input", "name": "title", "columnName": "title", "nameDisplay": "评审项目名称", "placeholder": "请输入评审申报项目标题", "span": 12, "w": 12, "required": 1}, {"id": "c_category", "displayType": "select", "name": "category", "columnName": "category", "nameDisplay": "业务评审分类", "span": 12, "w": 12, "optionsArray": [{"label": "五星级卓越示范项目", "value": "五星标杆"}, {"label": "四星级重点扶持项目", "value": "四星培育"}, {"label": "三星级常规达标项目", "value": "三星达标"}]}, {"id": "c_score", "displayType": "input-number", "name": "score", "columnName": "score", "nameDisplay": "评审数值得分", "span": 12, "w": 12, "defaultValue": 95}, {"id": "c_priority", "displayType": "radio", "name": "priority", "columnName": "priority", "nameDisplay": "项目优先级", "span": 12, "w": 12, "optionsArray": [{"label": "特级加急", "value": "1"}, {"label": "重点关注", "value": "2"}, {"label": "常规流转", "value": "3"}]}, {"id": "c_is_active", "displayType": "switch", "name": "is_active", "columnName": "is_active", "nameDisplay": "生效发布状态", "span": 12, "w": 12, "defaultValue": true}, {"id": "c_progress", "displayType": "slider", "name": "progress", "columnName": "progress", "nameDisplay": "实施完成进度(%)", "span": 12, "w": 12, "defaultValue": 85}, {"id": "c_theme_color", "displayType": "color-picker", "name": "theme_color", "columnName": "theme_color", "nameDisplay": "星标主题色", "span": 12, "w": 12, "defaultValue": "#409EFF"}, {"id": "c_record_date", "displayType": "date-picker", "name": "record_date", "columnName": "record_date", "nameDisplay": "评审登记日期", "span": 12, "w": 12}, {"id": "c_summary", "displayType": "textarea", "name": "summary", "columnName": "summary", "nameDisplay": "评审专家综合意见", "placeholder": "请输入评审专家的详细综合评语和整改建议", "span": 24, "w": 24}, {"id": "c_btns", "displayType": "buttons", "span": 24, "w": 24, "props": {"align": "center", "btnList": [{"text": "保存提交评审", "type": "primary", "action": "submit", "submitTargetTable": "lc_test", "submitSuccessAction": "back"}, {"text": "重置填写", "type": "default", "action": "reset", "needConfirm": true}, {"text": "返回列表页", "type": "info", "action": "link", "linkUrl": "/dynamic/lc_test/v_star_list"}]}}], "form": {"tableName": "lc_test", "moduleId": "300865563570343936"}}', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:19:29', '0', NULL) ON DUPLICATE KEY UPDATE `template_id`=VALUES(`template_id`), `module_id`=VALUES(`module_id`), `name`=VALUES(`name`), `is_pc`=VALUES(`is_pc`), `is_template`=VALUES(`is_template`), `page_name`=VALUES(`page_name`), `show_type`=VALUES(`show_type`), `configs`=VALUES(`configs`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `del_flag`=VALUES(`del_flag`), `remark`=VALUES(`remark`);
INSERT INTO `sys_visualization_template` (`id`, `template_id`, `module_id`, `name`, `is_pc`, `is_template`, `page_name`, `show_type`, `configs`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`) VALUES ('vis_star_evaluation_list', NULL, '300865563570343936', '星级评审管理列表', 1, 0, 'v_star_list.vue', 1, '{"html": [{"id": "c_alert_list", "displayType": "alert", "nameDisplay": "评审列表通告", "span": 24, "w": 24, "props": {"title": "【星级评审管理中心】基于可视化设计器配置，实现对评审表的实时查询、指标卡统计、新增跳转、编辑详情与删除操作", "type": "success"}}, {"id": "c_matrix_total", "displayType": "matrix", "nameDisplay": "评审总记录数", "span": 8, "w": 8, "props": {"title": "评审申报总记录", "value": "26", "unit": "条", "color": "#1d4ed8", "bgColor": "#eff6ff"}}, {"id": "c_matrix_five_star", "displayType": "matrix", "nameDisplay": "五星示范项目", "span": 8, "w": 8, "props": {"title": "五星卓越标杆", "value": "18", "unit": "项", "color": "#059669", "bgColor": "#f0fdf4"}}, {"id": "c_matrix_avg_score", "displayType": "matrix", "nameDisplay": "平均打分", "span": 8, "w": 8, "props": {"title": "平均评审得分", "value": "95.8", "unit": "分", "color": "#d97706", "bgColor": "#fffbeb"}}, {"id": "c_query_divider", "displayType": "divider", "span": 24, "w": 24, "props": {"title": "数据检索筛选（查询体）"}}, {"id": "c_query_title", "displayType": "input", "name": "title", "columnName": "title", "nameDisplay": "项目名称", "placeholder": "请输入申报项目名称", "span": 6, "w": 6}, {"id": "c_query_star", "displayType": "select", "name": "star_level", "columnName": "star_level", "nameDisplay": "评审星级", "placeholder": "全部星级", "span": 6, "w": 6, "options": [{"label": "全部星级", "value": ""}, {"label": "五星 ★★★★★", "value": "5"}, {"label": "四星 ★★★★", "value": "4"}, {"label": "三星 ★★★", "value": "3"}]}, {"id": "c_query_category", "displayType": "select", "name": "category", "columnName": "category", "nameDisplay": "业务分类", "placeholder": "全部类别", "span": 6, "w": 6, "options": [{"label": "全部类别", "value": ""}, {"label": "五星标杆", "value": "五星标杆"}, {"label": "四星培育", "value": "四星培育"}, {"label": "三星达标", "value": "三星达标"}]}, {"id": "c_query_btns", "displayType": "buttons", "span": 6, "w": 6, "props": {"align": "flex-start", "btnList": [{"text": "查询", "type": "primary", "icon": "Search", "action": "search", "targetListId": "c_datalist_table"}, {"text": "重置", "type": "default", "icon": "Refresh", "action": "resetQuery", "targetListId": "c_datalist_table"}]}}, {"id": "c_action_bar", "displayType": "buttons", "span": 24, "w": 24, "props": {"align": "flex-start", "btnList": [{"text": "新增星级评审", "type": "primary", "icon": "Plus", "action": "link", "linkUrl": "/dynamic/lc_test/v_star_form"}, {"text": "刷新列表", "type": "default", "icon": "Refresh", "action": "custom", "customScript": "if (typeof dataListRef_c_datalist_table !== \'undefined\' && dataListRef_c_datalist_table.value) { dataListRef_c_datalist_table.value.refresh(); }\\nElMessage.success(\'已刷新最新评审数据\');"}]}}, {"id": "c_datalist_table", "displayType": "datalist", "nameDisplay": "星级评审明细数据表", "span": 24, "w": 24, "props": {"title": "星级评审明细列表（支持增删改查交互）", "listStyle": "table", "height": 450, "serviceCode": "ds_star_evaluation_list", "showActions": true, "editRoute": "/dynamic/lc_test/v_star_form", "tableName": "lc_test", "columns": [{"field": "id", "label": "评审ID", "width": 180}, {"field": "title", "label": "项目名称", "width": 200}, {"field": "star_level", "label": "综合星级", "width": 160, "type": "rate"}, {"field": "score", "label": "数值评分", "width": 110}, {"field": "category", "label": "评审分类", "width": 140}, {"field": "priority", "label": "重要程度", "width": 110}, {"field": "summary", "label": "评审意见", "width": 240}, {"field": "create_time", "label": "申报时间", "width": 170}]}}], "form": {"tableName": "lc_test", "moduleId": "300865563570343936", "onloadJs": "console.log(\'星级评审管理列表已装载\');"}}', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:19:29', '0', NULL) ON DUPLICATE KEY UPDATE `template_id`=VALUES(`template_id`), `module_id`=VALUES(`module_id`), `name`=VALUES(`name`), `is_pc`=VALUES(`is_pc`), `is_template`=VALUES(`is_template`), `page_name`=VALUES(`page_name`), `show_type`=VALUES(`show_type`), `configs`=VALUES(`configs`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `del_flag`=VALUES(`del_flag`), `remark`=VALUES(`remark`);

-- 2. 数据服务 sys_lc_data_service
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (670636340762149888, '星级评审数据列表服务', 'ds_star_evaluation_list', '2', 300865563570343936, NULL, 'SELECT 
            id, 
            title, 
            star_level, 
            score, 
            category, 
            priority, 
            summary, 
            is_active, 
            progress, 
            theme_color, 
            record_date, 
            create_time 
        FROM lc_test 
        WHERE del_flag = \'0\' 
          AND (:title IS NULL OR :title = \'\' OR title LIKE CONCAT(\'%\', :title, \'%\'))
          AND (:category IS NULL OR :category = \'\' OR category = :category)
          AND (:star_level IS NULL OR :star_level = \'\' OR star_level = :star_level)
        ORDER BY create_time DESC', '[{"name": "title", "type": "String", "required": false}, {"name": "category", "type": "String", "required": false}, {"name": "star_level", "type": "String", "required": false}]', '[]', '0', '0', 60, '0', 100, 60, 'admin', '2026-11-27 07:13:11', '', NULL, '0', '可视化星级评审列表专用', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `name`=VALUES(`name`), `code`=VALUES(`code`), `type`=VALUES(`type`), `model_id`=VALUES(`model_id`), `config_json`=VALUES(`config_json`), `custom_sql`=VALUES(`custom_sql`), `req_params_json`=VALUES(`req_params_json`), `res_params_json`=VALUES(`res_params_json`), `status`=VALUES(`status`), `is_cache`=VALUES(`is_cache`), `cache_time`=VALUES(`cache_time`), `is_limit`=VALUES(`is_limit`), `limit_count`=VALUES(`limit_count`), `limit_time`=VALUES(`limit_time`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `del_flag`=VALUES(`del_flag`), `remark`=VALUES(`remark`), `page_id`=VALUES(`page_id`), `requirement_desc`=VALUES(`requirement_desc`), `version`=VALUES(`version`);

-- 3. 动态页面源码 sys_lc_page_source
INSERT INTO `sys_lc_page_source` (`id`, `page_code`, `page_name`, `page_description`, `requirement_understanding`, `auto_demo_requirement`, `auto_demo_vue_source`, `vue_source`, `is_customized`, `status`, `model_id`, `terminal_type`, `page_category`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `page_function_type`, `page_type`, `version`, `binding_json`) VALUES (384602544904736768, 'v_star_form', '星级评审表单详情', NULL, NULL, NULL, NULL, '<template>
  <div class="visualization-dynamic-page">
    <el-form ref="elFormRef" :model="formData" label-position="right" label-width="120px">
      <el-row :gutter="15">
<el-col :span="24" class="col-24" style="margin-bottom: 12px;">
  <el-alert title="【星级评审表单内容页】支持表单星组件（Rate）、多维表单型控件的动态录入、验证与更新回显" type="info" show-icon />
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="综合评审星级" prop="star_level" :rules="[{ required: true, message: \'综合评审星级不能为空\', trigger: \'blur\' }]">
    <el-rate v-model="formData.star_level" allow-half show-score show-text />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="评审项目名称" prop="title" :rules="[{ required: true, message: \'评审项目名称不能为空\', trigger: \'blur\' }]">
    <el-input v-model="formData.title" placeholder="请输入评审申报项目标题" clearable />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="业务评审分类" prop="category">
    <el-select v-model="formData.category" placeholder="请输入" style="width:100%;" clearable><el-option label="五星级卓越示范项目" value="五星标杆" /><el-option label="四星级重点扶持项目" value="四星培育" /><el-option label="三星级常规达标项目" value="三星达标" /></el-select>
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="评审数值得分" prop="score">
    <el-input-number v-model="formData.score" :min="0" style="width:100%;" />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="项目优先级" prop="priority">
    <el-radio-group v-model="formData.priority"><el-radio label="1">特级加急</el-radio><el-radio label="2">重点关注</el-radio><el-radio label="3">常规流转</el-radio></el-radio-group>
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="生效发布状态" prop="is_active">
    <el-switch v-model="formData.is_active" />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="实施完成进度(%)" prop="progress">
    <el-slider v-model="formData.progress" />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="星标主题色" prop="theme_color">
    <el-color-picker v-model="formData.theme_color" />
  </el-form-item>
</el-col>
<el-col :span="12" class="form-item-col col-12">
  <el-form-item label="评审登记日期" prop="record_date">
    <el-date-picker v-model="formData.record_date" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width:100%;" />
  </el-form-item>
</el-col>
<el-col :span="24" class="form-item-col col-24">
  <el-form-item label="评审专家综合意见" prop="summary">
    <el-input type="textarea" :rows="3" v-model="formData.summary" placeholder="请输入评审专家的详细综合评语和整改建议" />
  </el-form-item>
</el-col>
<el-col :span="24" class="col-24" style="margin-bottom: 12px;">
  <div class="widget-buttons" style="display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; align-items: center;">
    <el-button type="primary" @click="handleSubmitForm">保存提交评审</el-button>
    <el-button @click="handleResetForm">重置填写</el-button>
    <el-button type="info" @click="handleLinkAction_2">返回列表页</el-button>
  </div>
</el-col>
      </el-row>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from \'vue\';
import { useRouter, useRoute } from \'vue-router\';
import { ElMessage, ElMessageBox } from \'element-plus\';
import request from \'@/utils/request\';

const router = useRouter();
const route = useRoute();
const elFormRef = ref();
const formData = reactive({});
formData.star_level = \'\';
formData.title = \'\';
formData.category = \'\';
formData.score = \'\';
formData.priority = \'\';
formData.is_active = \'\';
formData.progress = \'\';
formData.theme_color = \'\';
formData.record_date = \'\';
formData.summary = \'\';
// 【提交/保存】表单业务处理逻辑
const submitting = ref(false);
async function handleSubmitForm() {
  if (!elFormRef.value) return;
  await elFormRef.value.validate(async (valid) => {
    if (!valid) return;
    submitting.value = true;
    try {
      const targetUrl = \'/lowCode/data/lc_test\';
      const res = await request({
        url: targetUrl,
        method: \'post\',
        data: formData
      });
      if (res.code === 200 || res.code === 0) {
        ElMessage.success(\'数据保存成功\');
        router.back();
      } else {
        ElMessage.error(res.msg || \'保存失败\');
      }
    } catch (e) {
      console.error(\'提交失败:\', e);
      ElMessage.error(\'提交处理异常，请检查网络或配置\');
    } finally {
      submitting.value = false;
    }
  });
}

// 【重置表单】操作逻辑
function handleResetForm() {
  ElMessageBox.confirm(\'确定要清空并重置当前表单所有填写内容吗？\', \'重置确认\', {
    confirmButtonText: \'确定重置\',
    cancelButtonText: \'取消\',
    type: \'warning\'
  }).then(() => {
    if (elFormRef.value) { elFormRef.value.resetFields(); }
    ElMessage.info(\'表单已重置\');
  }).catch(() => {});
}

// 按钮 [返回列表页] 链接跳转动作
function handleLinkAction_2() {
  router.push(\'/visualization/star_evaluation_list\');
}


onMounted(async () => {
  // 若路由携带 id 参数，则加载该条记录详情实现数据回显 (查/改)
  const queryId = route.query.id || route.params.id;
  if (queryId) {
    try {
      const res = await request({ url: `/lowCode/data/lc_test/${queryId}`, method: \'get\' });
      if (res && (res.code === 200 || res.code === 0) && res.data) {
        Object.assign(formData, res.data);
      }
    } catch (e) {
      console.error(\'加载记录详情失败:\', e);
    }
  }
});
</script>

<style scoped>
.visualization-dynamic-page { padding: 15px; background: #fff; min-height: 100vh; }
</style>
', '0', '0', 300865563570343936, 'pc', NULL, 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:05:36', NULL, NULL, 'dynamic', 1, NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `page_name`=VALUES(`page_name`), `page_description`=VALUES(`page_description`), `requirement_understanding`=VALUES(`requirement_understanding`), `auto_demo_requirement`=VALUES(`auto_demo_requirement`), `auto_demo_vue_source`=VALUES(`auto_demo_vue_source`), `vue_source`=VALUES(`vue_source`), `is_customized`=VALUES(`is_customized`), `status`=VALUES(`status`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `page_function_type`=VALUES(`page_function_type`), `page_type`=VALUES(`page_type`), `version`=VALUES(`version`), `binding_json`=VALUES(`binding_json`);
INSERT INTO `sys_lc_page_source` (`id`, `page_code`, `page_name`, `page_description`, `requirement_understanding`, `auto_demo_requirement`, `auto_demo_vue_source`, `vue_source`, `is_customized`, `status`, `model_id`, `terminal_type`, `page_category`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `page_function_type`, `page_type`, `version`, `binding_json`) VALUES (384602546142056448, 'v_star_list', '星级评审管理列表', NULL, NULL, NULL, NULL, '<template>
  <div class="visualization-dynamic-page">
    <el-form ref="elFormRef" :model="formData" label-position="right" label-width="120px">
      <el-row :gutter="15">
<el-col :span="24" class="col-24" style="margin-bottom: 12px;">
  <el-alert title="【星级评审管理中心】基于可视化设计器配置，实现对评审表的实时查询、指标卡统计、新增跳转、编辑详情与删除操作" type="success" show-icon />
</el-col>
<el-col :span="8" class="col-8" style="margin-bottom: 12px;">
  <div class="widget-matrix-box" style="background: #eff6ff; border: 1px solid #e2e8f0; border-radius: 8px; padding: 14px 18px; box-shadow: 0 1px 4px rgba(0,0,0,0.05);">
    <el-statistic title="评审申报总记录" :value="26" :value-style="{ color: \'#1d4ed8\', fontWeight: \'bold\' }">
      <template #suffix><span style="font-size: 13px; color: #64748b; margin-left: 4px;">条</span></template>
    </el-statistic>
  </div>
</el-col>
<el-col :span="8" class="col-8" style="margin-bottom: 12px;">
  <div class="widget-matrix-box" style="background: #f0fdf4; border: 1px solid #e2e8f0; border-radius: 8px; padding: 14px 18px; box-shadow: 0 1px 4px rgba(0,0,0,0.05);">
    <el-statistic title="五星卓越标杆" :value="18" :value-style="{ color: \'#059669\', fontWeight: \'bold\' }">
      <template #suffix><span style="font-size: 13px; color: #64748b; margin-left: 4px;">项</span></template>
    </el-statistic>
  </div>
</el-col>
<el-col :span="8" class="col-8" style="margin-bottom: 12px;">
  <div class="widget-matrix-box" style="background: #fffbeb; border: 1px solid #e2e8f0; border-radius: 8px; padding: 14px 18px; box-shadow: 0 1px 4px rgba(0,0,0,0.05);">
    <el-statistic title="平均评审得分" :value="95.8" :value-style="{ color: \'#d97706\', fontWeight: \'bold\' }">
      <template #suffix><span style="font-size: 13px; color: #64748b; margin-left: 4px;">分</span></template>
    </el-statistic>
  </div>
</el-col>
<el-col :span="24" class="col-24" style="margin-bottom: 12px;">
  <el-divider content-position="left"><span style="font-weight:600;color:#334155;">数据检索筛选（查询体）</span></el-divider>
</el-col>
<el-col :span="6" class="form-item-col col-6">
  <el-form-item label="项目名称" prop="title">
    <el-input v-model="formData.title" placeholder="请输入申报项目名称" clearable />
  </el-form-item>
</el-col>
<el-col :span="6" class="form-item-col col-6">
  <el-form-item label="评审星级" prop="star_level">
    <el-select v-model="formData.star_level" placeholder="全部星级" style="width:100%;" clearable><el-option label="全部星级" value="" /><el-option label="五星 ★★★★★" value="5" /><el-option label="四星 ★★★★" value="4" /><el-option label="三星 ★★★" value="3" /></el-select>
  </el-form-item>
</el-col>
<el-col :span="6" class="form-item-col col-6">
  <el-form-item label="业务分类" prop="category">
    <el-select v-model="formData.category" placeholder="全部类别" style="width:100%;" clearable><el-option label="全部类别" value="" /><el-option label="五星标杆" value="五星标杆" /><el-option label="四星培育" value="四星培育" /><el-option label="三星达标" value="三星达标" /></el-select>
  </el-form-item>
</el-col>
<el-col :span="6" class="col-6" style="margin-bottom: 12px;">
  <div class="widget-buttons" style="display: flex; gap: 10px; justify-content: flex-start; flex-wrap: wrap; align-items: center;">
    <el-button type="primary" icon="Search" @click="handleSearchQuery_0">查询</el-button>
    <el-button icon="Refresh" @click="handleResetQuery_1">重置</el-button>
  </div>
</el-col>
<el-col :span="24" class="col-24" style="margin-bottom: 12px;">
  <div class="widget-buttons" style="display: flex; gap: 10px; justify-content: flex-start; flex-wrap: wrap; align-items: center;">
    <el-button type="primary" icon="Plus" @click="handleLinkAction_0">新增星级评审</el-button>
    <el-button icon="Refresh" @click="handleCustomAction_1">刷新列表</el-button>
  </div>
</el-col>
<el-col :span="24" class="col-24" style="margin-bottom: 16px;">
  <lc-data-list
    ref="dataListRef_c_datalist_table"
    service-code="ds_star_evaluation_list"
    list-style="table"
    title="星级评审明细列表（支持增删改查交互）"
    height="450px"
    title-field="title"
    image-field="image"
    content-field="content"
    date-field="date"
    task-name-field="taskName"
    start-date-field="startDate"
    end-date-field="endDate"
    progress-field="progress"
    lng-field="lng"
    lat-field="lat"
    icon-field="icon"
    :params="dataListParams_c_datalist_table"
    :columns="dataListColumns_c_datalist_table"
    :detail-fields="dataListDetailFields_c_datalist_table"
    :icon-map="dataListIconMap_c_datalist_table"
    :show-actions="true"
    edit-route="/dynamic/lc_test/v_star_form"
    table-name="lc_test"
  />
</el-col>
      </el-row>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from \'vue\';
import { useRouter, useRoute } from \'vue-router\';
import { ElMessage, ElMessageBox } from \'element-plus\';
import request from \'@/utils/request\';

const router = useRouter();
const route = useRoute();
const elFormRef = ref();
const formData = reactive({});
formData.title = \'\';
formData.star_level = \'\';
formData.category = \'\';
// 按钮 [查询] 【查询】操作逻辑
function handleSearchQuery_0() {
  const query = {};
  Object.keys(formData).forEach(k => {
    if (formData[k] !== undefined && formData[k] !== null && formData[k] !== \'\') {
      query[k] = formData[k];
    }
  });
  dataListParams_c_datalist_table.value = { ...query };
  ElMessage.success(\'已执行查询筛选\');
}

// 按钮 [重置] 【重置查询】操作逻辑
function handleResetQuery_1() {
  Object.keys(formData).forEach(k => { formData[k] = \'\'; });
  dataListParams_c_datalist_table.value = {};
  ElMessage.info(\'查询条件已重置\');
}

// 按钮 [新增星级评审] 链接跳转动作
function handleLinkAction_0() {
  router.push(\'/dynamic/lc_test/v_star_form\');
}

// 按钮 [刷新列表] 自定义脚本动作
function handleCustomAction_1() {
  if (typeof dataListRef_c_datalist_table !== \'undefined\' && dataListRef_c_datalist_table.value) { dataListRef_c_datalist_table.value.refresh(); }
  ElMessage.success(\'已刷新最新评审数据\');
}

const dataListRef_c_datalist_table = ref();
const dataListColumns_c_datalist_table = ref([{"field":"id","label":"评审ID","width":180},{"field":"title","label":"项目名称","width":200},{"field":"star_level","label":"综合星级","width":160,"type":"rate"},{"field":"score","label":"数值评分","width":110},{"field":"category","label":"评审分类","width":140},{"field":"priority","label":"重要程度","width":110},{"field":"summary","label":"评审意见","width":240},{"field":"create_time","label":"申报时间","width":170}]);
const dataListDetailFields_c_datalist_table = ref([]);
const dataListIconMap_c_datalist_table = ref({});
const dataListParams_c_datalist_table = ref({});

onMounted(async () => {
  // 若路由携带 id 参数，则加载该条记录详情实现数据回显 (查/改)
  const queryId = route.query.id || route.params.id;
  if (queryId) {
    try {
      const res = await request({ url: `/lowCode/data/lc_test/${queryId}`, method: \'get\' });
      if (res && (res.code === 200 || res.code === 0) && res.data) {
        Object.assign(formData, res.data);
      }
    } catch (e) {
      console.error(\'加载记录详情失败:\', e);
    }
  }
  // 用户自定义 onload 逻辑
  console.log(\'星级评审管理列表已装载\');
});
</script>

<style scoped>
.visualization-dynamic-page { padding: 15px; background: #fff; min-height: 100vh; }
</style>
', '0', '0', 300865563570343936, 'pc', NULL, 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:27:58', NULL, NULL, 'dynamic', 1, NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `page_name`=VALUES(`page_name`), `page_description`=VALUES(`page_description`), `requirement_understanding`=VALUES(`requirement_understanding`), `auto_demo_requirement`=VALUES(`auto_demo_requirement`), `auto_demo_vue_source`=VALUES(`auto_demo_vue_source`), `vue_source`=VALUES(`vue_source`), `is_customized`=VALUES(`is_customized`), `status`=VALUES(`status`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `page_function_type`=VALUES(`page_function_type`), `page_type`=VALUES(`page_type`), `version`=VALUES(`version`), `binding_json`=VALUES(`binding_json`);

-- 4. 页面注册表 sys_lc_page_registry
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (384605185575620608, 'v_star_form', '/mobile/dynamic/lc_test/v_star_form', 'v1.0.4', '0', 'admin', '2026-11-27 07:23:40', 'admin', '2026-11-27 09:05:37', NULL, 300865563570343936, 'mobile', NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `route_path`=VALUES(`route_path`), `current_version`=VALUES(`current_version`), `status`=VALUES(`status`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`);
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (384602545030565888, 'v_star_form', '/dynamic/lc_test/v_star_form', 'v1.0.4', '0', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 17:05:37', NULL, 300865563570343936, 'pc', NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `route_path`=VALUES(`route_path`), `current_version`=VALUES(`current_version`), `status`=VALUES(`status`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`);
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (384605189803479040, 'v_star_list', '/mobile/dynamic/lc_test/v_star_list', 'v1.0.5', '0', 'admin', '2026-11-27 07:23:41', 'admin', '2026-11-27 09:27:58', NULL, 300865563570343936, 'mobile', NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `route_path`=VALUES(`route_path`), `current_version`=VALUES(`current_version`), `status`=VALUES(`status`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`);
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (384602546204971008, 'v_star_list', '/dynamic/lc_test/v_star_list', 'v1.0.5', '0', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 17:27:59', NULL, 300865563570343936, 'pc', NULL) ON DUPLICATE KEY UPDATE `page_code`=VALUES(`page_code`), `route_path`=VALUES(`route_path`), `current_version`=VALUES(`current_version`), `status`=VALUES(`status`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `model_id`=VALUES(`model_id`), `terminal_type`=VALUES(`terminal_type`), `page_category`=VALUES(`page_category`);

-- 5. 菜单配置 sys_menu
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`) VALUES (384602544736964608, '星级评审表单详情', 300865694499737600, 1, '/dynamic/lc_test/v_star_form', 'lowCode/dynamicPage/renderer', NULL, 'dynamic_lc_test_v_star_form', 1, 0, 'C', '0', '0', 'lowcode:page:300865563570343936:v_star_form', 'form', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:05:37', '', '0', '1') ON DUPLICATE KEY UPDATE `menu_name`=VALUES(`menu_name`), `parent_id`=VALUES(`parent_id`), `order_num`=VALUES(`order_num`), `path`=VALUES(`path`), `component`=VALUES(`component`), `query`=VALUES(`query`), `route_name`=VALUES(`route_name`), `is_frame`=VALUES(`is_frame`), `is_cache`=VALUES(`is_cache`), `menu_type`=VALUES(`menu_type`), `visible`=VALUES(`visible`), `status`=VALUES(`status`), `perms`=VALUES(`perms`), `icon`=VALUES(`icon`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `display_range`=VALUES(`display_range`), `is_mobile`=VALUES(`is_mobile`);
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`) VALUES (384602546062364672, '星级评审管理列表', 300865694499737600, 1, '/dynamic/lc_test/v_star_list', 'lowCode/dynamicPage/renderer', NULL, 'dynamic_lc_test_v_star_list', 1, 0, 'C', '0', '0', 'lowcode:page:300865563570343936:v_star_list', 'form', 'admin', '2026-11-27 07:13:12', 'admin', '2026-11-27 09:27:58', '', '0', '1') ON DUPLICATE KEY UPDATE `menu_name`=VALUES(`menu_name`), `parent_id`=VALUES(`parent_id`), `order_num`=VALUES(`order_num`), `path`=VALUES(`path`), `component`=VALUES(`component`), `query`=VALUES(`query`), `route_name`=VALUES(`route_name`), `is_frame`=VALUES(`is_frame`), `is_cache`=VALUES(`is_cache`), `menu_type`=VALUES(`menu_type`), `visible`=VALUES(`visible`), `status`=VALUES(`status`), `perms`=VALUES(`perms`), `icon`=VALUES(`icon`), `update_by`=VALUES(`update_by`), `update_time`=VALUES(`update_time`), `remark`=VALUES(`remark`), `display_range`=VALUES(`display_range`), `is_mobile`=VALUES(`is_mobile`);
