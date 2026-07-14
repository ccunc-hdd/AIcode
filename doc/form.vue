<template>

  <div class="workbench-root">
    <!-- NATIVE_BLOCK: header_info -->
    <div class="header-bar">
      <div class="header-left">
        <el-descriptions :column="4" size="small" border>
          <el-descriptions-item label="报送名称">
            <span class="header-title">{{ reportInfo.title || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="报送年度">{{ reportInfo.reportyear || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报送类型">{{ reportInfo.infotype || '-' }}</el-descriptions-item>
          <el-descriptions-item label="机构名称">{{ reportInfo.jgmc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="机构代码">{{ reportInfo.orgcode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="提交状态">
            <el-tag :type="reportInfo.submit_status === '1' ? 'success' : 'info'" size="small">
              {{ reportInfo.submit_status === '1' ? '已提交' : '未提交' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="完成进度">
            <span>{{ reportInfo.completed_modules || 0 }}/{{ reportInfo.total_modules || 0 }}</span>
            <el-progress
              :percentage="progressPercent"
              :stroke-width="6"
              style="width: 120px; margin-left: 8px; display: inline-flex;"
            />
          </el-descriptions-item>
          <el-descriptions-item label="修改时间">{{ reportInfo.modifydate || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <div class="header-right">
        <!-- LC_BLOCK: header_actions -->
        <div ref="lc_lcbutton_1" class="lc_lcbutton-wrapper lc_lcbutton_1-wrapper">
          <!-- 解包自 lc-button 实例 1 -->
          <!-- LC_BLOCK: lc_lcbutton_1 -->
          <el-button
            :type="lc_lcbutton_1_prop_type"
            :icon="lc_lcbutton_1_iconComponent"
            :plain="lc_lcbutton_1_prop_plain"
            :round="lc_lcbutton_1_prop_round"
            :circle="lc_lcbutton_1_prop_circle"
            :size="lc_lcbutton_1_prop_size"
            :disabled="lc_lcbutton_1_prop_disabled"
            :loading="lc_lcbutton_1_prop_loading"
            :autofocus="lc_lcbutton_1_prop_autofocus"
            :native-type="lc_lcbutton_1_prop_nativeType"
            class="lc-button"
            @click="lc_lcbutton_1_handleClick"
          >
            <slot>{{ lc_lcbutton_1_prop_name }}</slot>
          </el-button>
          <!-- /LC_BLOCK -->
        </div>
        <!-- /LC_BLOCK -->
      </div>
    </div>
    <!-- /NATIVE_BLOCK -->

    <!-- LC_BLOCK: main -->
    <div class="content-area">
      <div ref="lc_lcrelateformlist_1" class="lc_lcrelateformlist-wrapper lc_lcrelateformlist_1-wrapper">
        <!-- 解包自 lc-relate-form-list 实例 1 -->
        <!-- LC_BLOCK: lc_lcrelateformlist_1 -->
        <div class="lc-relate-form-list-container" v-loading="lc_lcrelateformlist_1_loading">
          <div class="relate-tabs-layout" :class="`is-${lc_lcrelateformlist_1_prop_tabPosition}`">
            <el-tabs
              v-if="lc_lcrelateformlist_1_fieldConfigs.length > 1 || (lc_lcrelateformlist_1_fieldConfigs.length === 1 && lc_lcrelateformlist_1_prop_alwaysShowTab)"
              v-model="lc_lcrelateformlist_1_activeTab"
              :tab-position="lc_lcrelateformlist_1_prop_tabPosition"
              :type="lc_lcrelateformlist_1_prop_tabType"
              class="custom-tabs nav-only-tabs"
            >
              <el-tab-pane
                v-for="field in lc_lcrelateformlist_1_fieldConfigs"
                :key="field.columnName"
                :label="lc_lcrelateformlist_1_getFieldLabel(field)"
                :name="field.columnName"
              />
            </el-tabs>

            <div v-if="lc_lcrelateformlist_1_activeField" class="tab-content-pane shared-relate-content">
              <template v-if="lc_lcrelateformlist_1_isOneToOne(lc_lcrelateformlist_1_activeField)">
                <div class="relate-single-form-wrapper animate-fade-in">
                  <div ref="lc_lcform_1" class="lc_lcform-wrapper lc_lcform_1-wrapper">
                    <!-- 解包自 lc-form 实例 1 -->
                    <!-- LC_BLOCK: lc_lcform_1 -->
                    <div class="lc-form-wrapper" :class="`layout-${lc_lcform_1_prop_layoutMode}`" v-loading="lc_lcform_1_loading">
                      <el-form ref="lc_lcform_1_formRef" :model="lc_lcform_1_form" :rules="lc_lcform_1_rules" label-width="120px">
                        <el-row :gutter="20">
                          <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构业务类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择机构业务类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="是否为关基单位" prop="sfwgjcssdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfwgjcssdw, lc_lcform_1_form.sfwgjcssdw) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sfwgjcssdw" placeholder="请选择是否为关基单位" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sfwgjcssdw || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创机构类型" prop="xcjglx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xcjglx, lc_lcform_1_form.xcjglx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xcjglx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xcjglx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="所属城市" prop="sscs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sscs }}</span></template><template v-else><city-select v-model="lc_lcform_1_form.sscs" placeholder="请选择所属城市" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jgjcxx_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构代码" prop="jgdm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgdm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgdm" placeholder="请输入机构代码" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="运行状态" prop="yxzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.yxzt, lc_lcform_1_form.yxzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.yxzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.yxzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创状态" prop="xczt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xczt, lc_lcform_1_form.xczt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xczt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xczt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统功能范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入系统功能范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="资源分类名称" prop="zyflmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zyflmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zyflmc" placeholder="请输入资源分类名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="资源分类" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择资源分类" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品类型" prop="cplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.cplx, lc_lcform_1_form.cplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.cplx" placeholder="请选择产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.cplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数量" prop="sl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sl" placeholder="请输入数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="品牌型号" prop="resource_config_id">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.resource_config_id" :table-name="lc_lcform_1_prop_tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.resource_config_id" :table-name="lc_lcform_1_prop_tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" placeholder="请选择品牌型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="操作类型" prop="czlx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.czlx, lc_lcform_1_form.czlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.czlx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.czlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创软硬件采购预算总金额" prop="xcrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyjss" placeholder="请输入信创软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息软硬件采购预算总金额" prop="xxrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxrjyjss" placeholder="请输入信息软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计划信创软硬件预算占比" prop="jhxcryjzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcryjzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcryjzb" placeholder="请输入计划信创软硬件预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息技术年度信创投入预算" prop="ndztxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ndztxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ndztxxjsys" placeholder="请输入信息技术年度信创投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息技术年度整体投入预算" prop="xcxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxxjsys" placeholder="请输入信息技术年度整体投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计划信创信息技术预算占比" prop="jhxcxxjszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcxxjszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcxxjszb" placeholder="请输入计划信创信息技术预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器采购计划" prop="fwqcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统采购计划" prop="fwqxtcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面操作系统采购计划" prop="zmxtcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zmxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zmxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库采购计划" prop="sjkcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.sjkcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.sjkcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" placeholder="请选择数据库采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机终端采购计划" prop="jsjzdjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jsjzdjh" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jsjzdjh" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" placeholder="请选择计算机终端采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="打印机采购计划" prop="dyjcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dyjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dyjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" placeholder="请选择打印机采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="中间件采购计划" prop="zjjcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" placeholder="请选择中间件采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备采购计划" prop="wlsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.wlsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.wlsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" placeholder="请选择网络设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="路由器采购计划" prop="lyqcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.lyqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.lyqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" placeholder="请选择路由器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备采购计划" prop="ccsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ccsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ccsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" placeholder="请选择存储设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="CPU采购计划" prop="CPUcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.CPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.CPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" placeholder="请选择CPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="GPU采购计划" prop="GPUcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.GPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.GPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" placeholder="请选择GPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'trjh_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="外接设备采购计划" prop="qtwjsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwjsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwjsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" placeholder="请选择外接设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjysgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjydgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcjhgzxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjyxczb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgyjdgsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjsgdssl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywgxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务替代率" prop="hxywxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdl" placeholder="请输入核心业务替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="平台类型" prop="platform_type">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.platform_type, lc_lcform_1_form.platform_type) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.platform_type"><el-radio v-for="opt in lc_lcform_1_fieldOptions.platform_type || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhxtgzzt, lc_lcform_1_form.jhxtgzzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhxtgzzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhxtgzzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhjsfs, lc_lcform_1_form.jhjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划技术路线" prop="jctyptjslxid">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jctyptjslxid" :table-name="lc_lcform_1_prop_tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jctyptjslxid" :table-name="lc_lcform_1_prop_tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" placeholder="请选择基础通用平台计划技术路线" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnmk" placeholder="请输入基础通用平台功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台功能点" prop="ptgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnd" placeholder="请输入基础通用平台功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptjhnx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptjhnx" placeholder="请输入基础通用平台计划性能" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptzmsfa" placeholder="请输入基础通用平台桌面适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptllsfa" placeholder="请输入基础通用平台浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.dqxtzt, lc_lcform_1_form.dqxtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.dqxtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.dqxtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxjhsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxjsfs, lc_lcform_1_form.zhybhxjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxbsfs, lc_lcform_1_form.zhybhxbsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxbsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxbsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本地化部署" prop="local_deploy">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.local_deploy, lc_lcform_1_form.local_deploy) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.local_deploy" placeholder="请选择本地化部署" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.local_deploy || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxybspt, lc_lcform_1_form.zhybhxybspt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxybspt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxybspt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cloud_deploy_version }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cloud_deploy_version" placeholder="请输入云部署版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="混合部署" prop="hybrid_deploy_app">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hybrid_deploy_app }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hybrid_deploy_app" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="技术路线确认（本地化部署）" prop="jslxbsidbdh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jslxbsidbdh" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jslxbsidbdh" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（本地化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="技术路线确认（云化部署）" prop="jslxbsidyhbs">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jslxbsidyhbs" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jslxbsidyhbs" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（云化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnmk" placeholder="请输入综合/一般/核心系统功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnd" placeholder="请输入综合/一般/核心系统功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxxnzb }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxxnzb" placeholder="请输入综合/一般/核心系统性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxczswlzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxzmsfa" placeholder="请输入综合/一般/核心系统桌面终端适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxllsfa" placeholder="请输入综合/一般/核心系统浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云平台品牌" prop="yptppmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yptppmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yptppmc" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本季度推进情况" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入综合办公系统本季度推进情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本季度系统单轨上线数" prop="office_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_single_online" placeholder="请输入综合办公系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本季度系统上线总数" prop="office_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_total_online" placeholder="请输入综合办公系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本年度系统单轨上线数" prop="zhbgxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxsbn" placeholder="请输入综合办公系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本年度系统上线总数" prop="zhbgxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxsbn" placeholder="请输入综合办公系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxlj" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxslj" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统截止本季度存量系统替代率" prop="office_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_stock_replace_rate" placeholder="请输入综合办公系统截止本季度存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本季度系统单轨上线数" prop="general_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_single_online" placeholder="请输入一般业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本季度系统上线总数" prop="general_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_total_online" placeholder="请输入一般业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本年度系统单轨上线数" prop="ybxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxsbn" placeholder="请输入一般业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本年度系统上线总数" prop="ybxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxsbn" placeholder="请输入一般业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxlj" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxslj" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统当前存量系统替代率" prop="ybxtcltdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtcltdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtcltdl" placeholder="请输入一般业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统截止本季度，大型机/小型机下移情况" prop="ybxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ybxtdxjxyqk" placeholder="请输入一般业务系统截止本季度，大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统模块/功能域拆分情况" prop="hxxtgncfqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtgncfqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtgncfqk" placeholder="请输入核心业务系统模块/功能域拆分情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本季度系统单轨上线数" prop="core_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_single_online" placeholder="请输入核心业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本季度系统上线总数" prop="core_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_total_online" placeholder="请输入核心业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本年度系统单轨上线数" prop="hxywxtbndxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtdgsxs" placeholder="请输入核心业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本年度系统上线总数" prop="hxywxtbndxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtsxzs" placeholder="请输入核心业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgsxs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统当前存量系统替代率" prop="core_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_stock_replace_rate" placeholder="请输入核心业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创硬件环境网络流量承载占比" prop="xcwlllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcwlllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcwlllczzb" placeholder="请输入核心业务系统信创硬件环境网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创数据库网络流量承载占比" prop="xcsjkllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkllczzb" placeholder="请输入核心业务系统信创数据库网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创数据库集群实际业务流量承载占比" prop="xcsjkjqllcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkjqllcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkjqllcz" placeholder="请输入核心业务系统信创数据库集群实际业务流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统业务模块单轨数量占比" prop="ywmkdgslzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywmkdgslzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ywmkdgslzb" placeholder="请输入核心业务系统业务模块单轨数量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创软硬件环境独立承载总业务量占比" prop="xcrjyhdlcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyhdlcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyhdlcz" placeholder="请输入核心业务系统信创软硬件环境独立承载总业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务总体完成情况，替代难度" prop="hxxtzqwctd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzqwctd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtzqwctd" placeholder="请输入核心业务总体完成情况，替代难度" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统大型机/小型机下移情况" prop="hxxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtdxjxyqk" placeholder="请输入核心业务系统大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况技术攻关需求及进展" prop="jsgjxqjjz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsgjxqjjz }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jsgjxqjjz" placeholder="请输入产业贡献情况技术攻关需求及进展" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况兼容适配" prop="jrsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jrsj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jrsj" placeholder="请输入产业贡献情况兼容适配" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况产品迭代" prop="cpdd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpdd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.cpdd" placeholder="请输入产业贡献情况产品迭代" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况开源生态共享" prop="kystgx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kystgx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.kystgx" placeholder="请输入产业贡献情况开源生态共享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况人才培育" prop="rcpy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.rcpy }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.rcpy" placeholder="请输入产业贡献情况人才培育" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况合作共建" prop="hzgj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hzgj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hzgj" placeholder="请输入产业贡献情况合作共建" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产业贡献情况经验分享" prop="jyfx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jyfx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jyfx" placeholder="请输入产业贡献情况经验分享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="其他存在的困难和问题" prop="ckndwt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ckndwt }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ckndwt" placeholder="请输入其他存在的困难和问题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ztjz_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="其他对产业侧的需求和建议" prop="dcyxqxjyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dcyxqxjyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.dcyxqxjyj" placeholder="请输入其他对产业侧的需求和建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="技术路线" prop="jsll">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jsll, lc_lcform_1_form.jsll) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jsll"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jsll || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统状态" prop="xtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xtzt, lc_lcform_1_form.xtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="(预计) 上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="是否单轨" prop="sfdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfdg, lc_lcform_1_form.sfdg) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sfdg"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sfdg || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.single_track_date }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.single_track_date" placeholder="请输入(预计) 单轨时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xttdqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="使用人数占比" prop="syrszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syrszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.syrszb" placeholder="请输入使用人数占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题出现时间" prop="wtcxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wtcxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.wtcxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="应用场景" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题等级" prop="wtdj">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtdj, lc_lcform_1_form.wtdj) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtdj" :options="lc_lcform_1_fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="所属产品类型" prop="sscplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sscplx, lc_lcform_1_form.sscplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sscplx" placeholder="请选择所属产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sscplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpmxjxbb }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题描述" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入问题描述" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题提出单位" prop="wtctdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtctdw, lc_lcform_1_form.wtctdw) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtctdw" :options="lc_lcform_1_fieldOptions.wtctdw || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题提出单位" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题提交用户" prop="wttjyh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wttjyh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wttjyh" placeholder="请输入问题提交用户" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="联系方式" prop="lxfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.lxfs }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.lxfs" placeholder="请输入联系方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="责任主体" prop="zrzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zrzt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zrzt" placeholder="请输入责任主体" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题类别" prop="wtlb">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtlb, lc_lcform_1_form.wtlb) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtlb"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtlb || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="解决方法" prop="jjff">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jjff }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jjff" placeholder="请输入解决方法" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="问题状态" prop="wtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtzt, lc_lcform_1_form.wtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构名称" prop="jgh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgh" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开源数据库名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开源数据库名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开源中间件名称" prop="kyzjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyzjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyzjj" placeholder="请输入开源中间件名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开源操作系统名称" prop="kyczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyczxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyczxt" placeholder="请输入开源操作系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="应用场景" prop="yycj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yycj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yycj" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="对产业侧需求建议" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入对产业侧需求建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="其他" prop="syyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.syyj" placeholder="请输入其他" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构名称" prop="jggm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jggm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jggm" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品类型名称" prop="cplxmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cplxmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cplxmc" placeholder="请输入产品类型名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="相关软硬件是否通过安全可靠测评" prop="aqkkcp">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.aqkkcp, lc_lcform_1_form.aqkkcp) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.aqkkcp"><el-radio v-for="opt in lc_lcform_1_fieldOptions.aqkkcp || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="采购产品数量（本季度）" prop="cgslbj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgslbj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgslbj" placeholder="请输入采购产品数量（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品采购金额（本季度）" prop="cgjebj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgjebj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgjebj" placeholder="请输入产品采购金额（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="累计采购产品数量（2026年以来，截至本季度）" prop="ljsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljsl" placeholder="请输入累计采购产品数量（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="累计采购产品金额（2026年以来，截至本季度）" prop="ljje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljje" placeholder="请输入累计采购产品金额（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="备注" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本季度信创软硬件产品采购金额" prop="quarterly_purchase_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.quarterly_purchase_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.quarterly_purchase_amount" placeholder="请输入本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本年截至本季度信创软硬件采购金额" prop="year_to_date_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.year_to_date_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.year_to_date_amount" placeholder="请输入本年截至本季度信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="2019年以来，截至本季度信创软硬件产品采购金额" prop="cumulative_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cumulative_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cumulative_amount" placeholder="请输入2019年以来，截至本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器" prop="server_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.server_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.server_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统" prop="server_os_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.server_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.server_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面操作系统" prop="desktop_os_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.desktop_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.desktop_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库" prop="database_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.database_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="database_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.database_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="database_purchase" dialog-type="insert" show-type="table" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机终端" prop="computer_terminal">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.computer_terminal" :table-name="lc_lcform_1_prop_tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.computer_terminal" :table-name="lc_lcform_1_prop_tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="金融机具（仅银行业机构填报）" prop="financial_equipment">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.financial_equipment" :table-name="lc_lcform_1_prop_tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.financial_equipment" :table-name="lc_lcform_1_prop_tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" placeholder="请选择金融机具（仅银行业机构填报）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="打印机" prop="printer_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.printer_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.printer_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="中间件" prop="middleware_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.middleware_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.middleware_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备" prop="network_device">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.network_device" :table-name="lc_lcform_1_prop_tableName" column-name="network_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.network_device" :table-name="lc_lcform_1_prop_tableName" column-name="network_device" dialog-type="insert" show-type="table" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="路由器" prop="router_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.router_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="router_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.router_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="router_purchase" dialog-type="insert" show-type="table" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备" prop="storage_device">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.storage_device" :table-name="lc_lcform_1_prop_tableName" column-name="storage_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.storage_device" :table-name="lc_lcform_1_prop_tableName" column-name="storage_device" dialog-type="insert" show-type="table" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="CPU" prop="cpu_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="GPU" prop="gpu_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="除打印机外的计算机外接设备" prop="other_peripheral">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.other_peripheral" :table-name="lc_lcform_1_prop_tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.other_peripheral" :table-name="lc_lcform_1_prop_tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjyjcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexxxrjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjcgzeb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexxjscgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeybcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybrjcgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybcgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统总系统数" prop="qtxtzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzxts" placeholder="请输入全体系统总系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxcgzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtdgs" placeholder="请输入全体系统单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtsgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtsgs" placeholder="请输入全体系统双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxczzb" placeholder="请输入全体系统信创总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器" prop="fws">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fws" :table-name="lc_lcform_1_prop_tableName" column-name="fws" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fws" :table-name="lc_lcform_1_prop_tableName" column-name="fws" dialog-type="select" show-type="title" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统" prop="fwqczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqczxt" :table-name="lc_lcform_1_prop_tableName" column-name="fwqczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqczxt" :table-name="lc_lcform_1_prop_tableName" column-name="fwqczxt" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面操作系统" prop="zmczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zmczxt" :table-name="lc_lcform_1_prop_tableName" column-name="zmczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zmczxt" :table-name="lc_lcform_1_prop_tableName" column-name="zmczxt" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库" prop="sjk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.sjk" :table-name="lc_lcform_1_prop_tableName" column-name="sjk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.sjk" :table-name="lc_lcform_1_prop_tableName" column-name="sjk" dialog-type="select" show-type="title" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机终端" prop="jsjzd">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jsjzd" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzd" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jsjzd" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzd" dialog-type="select" show-type="title" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="打印机" prop="dyj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dyj" :table-name="lc_lcform_1_prop_tableName" column-name="dyj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dyj" :table-name="lc_lcform_1_prop_tableName" column-name="dyj" dialog-type="select" show-type="title" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="中间件" prop="zjj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjj" :table-name="lc_lcform_1_prop_tableName" column-name="zjj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjj" :table-name="lc_lcform_1_prop_tableName" column-name="zjj" dialog-type="select" show-type="title" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备" prop="wlsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.wlsb" :table-name="lc_lcform_1_prop_tableName" column-name="wlsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.wlsb" :table-name="lc_lcform_1_prop_tableName" column-name="wlsb" dialog-type="select" show-type="title" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="路由器" prop="lyq">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.lyq" :table-name="lc_lcform_1_prop_tableName" column-name="lyq" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.lyq" :table-name="lc_lcform_1_prop_tableName" column-name="lyq" dialog-type="select" show-type="title" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备" prop="ccsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ccsb" :table-name="lc_lcform_1_prop_tableName" column-name="ccsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ccsb" :table-name="lc_lcform_1_prop_tableName" column-name="ccsb" dialog-type="select" show-type="title" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="CPU" prop="cpu">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpu" :table-name="lc_lcform_1_prop_tableName" column-name="cpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpu" :table-name="lc_lcform_1_prop_tableName" column-name="cpu" dialog-type="select" show-type="title" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="GPU" prop="gpu">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gpu" :table-name="lc_lcform_1_prop_tableName" column-name="gpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gpu" :table-name="lc_lcform_1_prop_tableName" column-name="gpu" dialog-type="select" show-type="title" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="除打印机外的计算机外接设备" prop="qtwjsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwjsb" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwjsb" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsb" dialog-type="select" show-type="title" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一把手责任制证明材料" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一把手责任制是否完成" prop="yszrz">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yszrz" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yszrz" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="人才团队证明材料" prop="rccdcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.rccdcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.rccdcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.rccdsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.rccdsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="漏洞监测情况证明材料" prop="ldjcqkcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="自主研发攻关证明材料" prop="yfygjcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.yfygjcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.yfygjcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yfygjsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yfygjsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="国密安全评估证明材料" prop="gmsmyjapcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="未完成系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入未完成系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="已完成模块" prop="ywcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ywcgn" placeholder="请输入已完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="未完成模块" prop="wwcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wwcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wwcgn" placeholder="请输入未完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="相关原因" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关原因" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'sxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'sxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统上线情况" prop="zhbgxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zhbgxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zhbgxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" placeholder="请选择综合办公系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'sxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统上线情况" prop="ybywxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ybywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ybywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择一般业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'sxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统上线情况" prop="hxywxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.hxywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.hxywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择核心业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cgzbqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sfcjzdj" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sfcjzdj" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'cgzbqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="相关情况记录" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关情况记录" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cgzbqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'cgzbqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'cgzbqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="CPU品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入CPU品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="操作系统品牌" prop="czxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.czxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.czxt" placeholder="请输入操作系统品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库品牌" prop="sjk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sjk" placeholder="请输入数据库品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="中间件品牌" prop="zjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zjj" placeholder="请输入中间件品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本年度信创经验分享形式" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入本年度信创经验分享形式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本年度信创经验分享参与次数" prop="xcjyfxcs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcjyfxcs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcjyfxcs" placeholder="请输入本年度信创经验分享参与次数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="详细说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入详细说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开展部门" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开展部门" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开展时间" prop="kzsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kzsj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kzsj" placeholder="请输入开展时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="是否有审计报告 / 整改意见" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择是否有审计报告 / 整改意见" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="审计报告 / 整改意见详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入审计报告 / 整改意见详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.kyzlgh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.kyzlgh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开源治理纳入实施方案和规划落实详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入开源治理纳入实施方案和规划落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.zdtx" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.zdtx" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略落实详情" prop="zdtxsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zdtxsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zdtxsm" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sqzh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sqzh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" prop="sqzhsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sqzhsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sqzhsm" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gjfwpt" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gjfwpt" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" prop="gjfwptsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.gjfwptsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.gjfwptsm" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="现有产品总量" prop="dwxycpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxycpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxycpzl" placeholder="请输入现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创产品数量" prop="xccpsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpsl" placeholder="请输入信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创产品占比" prop="xccpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpzb" placeholder="请输入信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端本单位现有产品总量" prop="zmzdcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzl" placeholder="请输入桌面终端本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端本单位现有信创产品数量" prop="zmzdxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxccp" placeholder="请输入桌面终端本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端现有信创产品占比" prop="zmzdcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzb" placeholder="请输入桌面终端现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端操作系统本单位现有产品总量" prop="zmzdczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzl" placeholder="请输入桌面终端操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端操作系统本单位现有信创产品数量" prop="zmzdczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtxccp" placeholder="请输入桌面终端操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端操作系统现有信创产品占比" prop="zmzdczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzb" placeholder="请输入桌面终端操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器本单位现有产品总量" prop="fwqcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzl" placeholder="请输入服务器本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器本单位现有信创产品数量" prop="fwqxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqxccp" placeholder="请输入服务器本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器现有信创产品占比" prop="fwqcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzb" placeholder="请输入服务器现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统本单位现有产品总量" prop="fwqczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzl" placeholder="请输入服务器操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统本单位现有信创产品数量" prop="fwqczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtxccp" placeholder="请输入服务器操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器操作系统现有信创产品占比" prop="fwqczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzb" placeholder="请输入服务器操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库本单位现有产品总量" prop="sjkcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzl" placeholder="请输入数据库本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库本单位现有信创产品数量" prop="sjkxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkxccp" placeholder="请输入数据库本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="数据库现有信创产品占比" prop="sjkcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzb" placeholder="请输入数据库现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备本单位现有产品总量" prop="wlsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzl" placeholder="请输入网络设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备本单位现有信创产品数量" prop="wlsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbxccp" placeholder="请输入网络设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="网络设备现有信创产品占比" prop="wlsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzb" placeholder="请输入网络设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备本单位现有产品总量" prop="ccsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzl" placeholder="请输入存储设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备本单位现有信创产品数量" prop="ccsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbxccp" placeholder="请输入存储设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储设备现有信创产品占比" prop="ccsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzb" placeholder="请输入存储设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="其他可自行补充产品" prop="other_product_info">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.other_product_info" :table-name="lc_lcform_1_prop_tableName" column-name="other_product_info" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.other_product_info" :table-name="lc_lcform_1_prop_tableName" column-name="other_product_info" dialog-type="insert" show-type="table" placeholder="请选择其他可自行补充产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本单位现有数量" prop="dwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxyxtsl" placeholder="请输入综合办公系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统本单位信创改造数量" prop="xcxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtsl" placeholder="请输入综合办公系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统信创改造系统占比" prop="xcxtzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtzb" placeholder="请输入综合办公系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本单位现有数量" prop="ybywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxyxtsl" placeholder="请输入一般业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统本单位信创改造数量" prop="ybywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxtxcsl" placeholder="请输入一般业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统信创改造系统占比" prop="ybywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtxcgzbl" placeholder="请输入一般业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本单位现有数量" prop="hxywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxyxtsl" placeholder="请输入核心业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统本单位信创改造数量" prop="hxywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxtxcsl" placeholder="请输入核心业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统信创改造系统占比" prop="hxywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtxcgzbl" placeholder="请输入核心业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="平台类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择平台类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="实施方案计划上线时间" prop="ssfaxtsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ssfaxtsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.ssfaxtsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="实际上线时间" prop="sjxssj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxssj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.sjxssj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="单轨运行时间" prop="dgyxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dgyxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.dgyxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="上线时间确认建设方式" prop="sxsjqrjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sxsjqrjsfs, lc_lcform_1_form.sxsjqrjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sxsjqrjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sxsjqrjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqrzyypt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本地化部署类型" prop="bdhhbblx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bdhhbblx, lc_lcform_1_form.bdhhbblx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.bdhhbblx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.bdhhbblx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云部署建设方式" prop="jctyptjsway">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jctyptjsway, lc_lcform_1_form.jctyptjsway) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.jctyptjsway" placeholder="请选择云部署建设方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.jctyptjsway || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云平台品牌" prop="jctyptyptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptyptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptyptpp" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云平台版本号" prop="jctyptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptbbh" placeholder="请输入云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="混合部署" prop="hhbsyy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hhbsyy }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hhbsyy" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="基础平台技术路线确认" prop="jcptjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jcptjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jcptjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" placeholder="请选择基础平台技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="本地化部署技术路线确认" prop="bdhbsjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.bdhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.bdhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择本地化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="云化部署技术路线确认" prop="yhbsjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.yhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.yhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择云化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计划核心功能功能模块" prop="jctyptjhwgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptjhwgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jctyptjhwgn" placeholder="请输入计划核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计划核心功能功能点" prop="jhgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhgn" placeholder="请输入计划核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnmk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnmk" placeholder="请输入完成核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnd }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnd" placeholder="请输入完成核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="完成核心功能证明方式" prop="zjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="服务器计划替代范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入服务器计划替代范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="性能指标" prop="jhxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhxn" placeholder="请输入性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="性能场景" prop="sjgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjgn" placeholder="请输入性能场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="性能情况" prop="sjxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjxn" placeholder="请输入性能情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="实际性能证明方式" prop="sjxnzjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端计划适配方案" prop="zmzdsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjf" placeholder="请输入桌面终端计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端实际适配情况" prop="zmzdsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjsp" placeholder="请输入桌面终端实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="浏览器计划适配方案" prop="llqsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjsp" placeholder="请输入浏览器计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="浏览器实际适配情况" prop="llqsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjf" placeholder="请输入浏览器实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'jswcqk_ids') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="部署方式" prop="bsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bsfs, lc_lcform_1_form.bsfs) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.bsfs" placeholder="请选择部署方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.bsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="各采购产品" prop="gcgcp">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gcgcp" :table-name="lc_lcform_1_prop_tableName" column-name="gcgcp" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gcgcp" :table-name="lc_lcform_1_prop_tableName" column-name="gcgcp" dialog-type="select" show-type="title" placeholder="请选择各采购产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创软硬件产品总计采购总金额 (元)" prop="xcryjcpzsjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjcgzje" placeholder="请输入信创软硬件产品总计采购总金额 (元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创软硬件产品总计证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="信创软硬件产品总计信创采购比例" prop="xcryjcpzsjxcrjcgbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjxcrjcgbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjxcrjcgbl" placeholder="请输入信创软硬件产品总计信创采购比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端新增采购桌面终端总数量" prop="zmzdxzcgsbzdzzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzcgsbzdzzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzcgsbzdzzsl" placeholder="请输入桌面终端新增采购桌面终端总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量" prop="zmzdxzxccgsbzdzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzsl" placeholder="请输入桌面终端新增采购信创桌面终端数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量比例" prop="zmzdxzxccgsbzdzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzbl" placeholder="请输入桌面终端新增采购信创桌面终端数量比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端证明方式" prop="zmzdzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备新增采购存储网络设备总金额" prop="ccwlsbxzcqccwlsbzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzcqccwlsbzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzcqccwlsbzje" placeholder="请输入存储、网络设备新增采购存储网络设备总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额" prop="ccwlsbxzxccqccwlsbje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbje" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额比例" prop="ccwlsbxzxccqccwlsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbbl" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备证明方式" prop="ccwlsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备总数量" prop="jsjwjsbxzcjsjwjsbzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl" placeholder="请输入计算机外接设备新增采购计算机外接设备总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备新增采购信创计算机外接设备数量" prop="jsjwjsbxzxccjsjwjsbsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl" placeholder="请输入计算机外接设备新增采购信创计算机外接设备数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备金额比例" prop="jsjwjsbxzcjsjwjsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl" placeholder="请输入计算机外接设备新增采购计算机外接设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备证明方式" prop="jsjwjsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'zbwcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="实施方案" prop="ssfa">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ssfa" :table-name="lc_lcform_1_prop_tableName" column-name="ssfa" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ssfa" :table-name="lc_lcform_1_prop_tableName" column-name="ssfa" dialog-type="select" show-type="title" placeholder="请选择实施方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="总结报告" prop="zjbg">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjbg" :table-name="lc_lcform_1_prop_tableName" column-name="zjbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjbg" :table-name="lc_lcform_1_prop_tableName" column-name="zjbg" dialog-type="select" show-type="title" placeholder="请选择总结报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="试运行报告" prop="syxbg">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="select" show-type="title" placeholder="请选择试运行报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" prop="kfwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.kfwj" :table-name="lc_lcform_1_prop_tableName" column-name="kfwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.kfwj" :table-name="lc_lcform_1_prop_tableName" column-name="kfwj" dialog-type="select" show-type="title" placeholder="请选择开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="产品文档（操作手册等）" prop="cpwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpwj" :table-name="lc_lcform_1_prop_tableName" column-name="cpwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpwj" :table-name="lc_lcform_1_prop_tableName" column-name="cpwj" dialog-type="select" show-type="title" placeholder="请选择产品文档（操作手册等）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="采购证明" prop="cgzm">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="select" show-type="title" placeholder="请选择采购证明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="其它文档(如进度管理文档、运维方案等)" prop="qtwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwj" :table-name="lc_lcform_1_prop_tableName" column-name="qtwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwj" :table-name="lc_lcform_1_prop_tableName" column-name="qtwj" dialog-type="select" show-type="title" placeholder="请选择其它文档(如进度管理文档、运维方案等)" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzt" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdg" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzt" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdg" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统系统总数" prop="hxxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtzt" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtdg" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="(lc_lcrelateformlist_1_activeTab === 'ztxtxx') && (((lc_lcform_1_innerMode === 'add' || lc_lcform_1_innerMode === 'copy') ? true : (lc_lcform_1_innerMode === 'edit' || lc_lcform_1_innerMode === 'update' || lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view' || lc_lcform_1_innerMode === 'audit') ? true : true))">
                          <el-form-item label="单个系统信息" prop="dgxtxx">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dgxtxx" :table-name="lc_lcform_1_prop_tableName" column-name="dgxtxx" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dgxtxx" :table-name="lc_lcform_1_prop_tableName" column-name="dgxtxx" dialog-type="select" show-type="title" placeholder="请选择单个系统信息" /></template>
                          </el-form-item>
                        </el-col>
                        </el-row>
                      </el-form>

                      <div v-if="lc_lcform_1_isWorkflowEnabled && lc_lcform_1_innerMode === 'audit'" class="audit-panel-area">
                        <el-divider content-position="left">工作流审批处理</el-divider>
                        <el-form :model="lc_lcform_1_auditForm" ref="lc_lcform_1_auditFormRef" label-width="120px" style="margin-top: 15px;">
                          <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
                            <el-input type="textarea" :rows="3" v-model="lc_lcform_1_auditForm.message" placeholder="请在此输入审核审批处理意见..." />
                          </el-form-item>
                          <el-form-item>
                            <div class="audit-actions">
                              <el-button type="success" icon="Check" @click="lc_lcform_1_handleAuditApprove">审批通过</el-button>
                              <el-button type="danger" icon="Close" @click="lc_lcform_1_handleAuditReject">审批驳回</el-button>
                            </div>
                          </el-form-item>
                        </el-form>
                      </div>

                      <div v-if="lc_lcform_1_isWorkflowEnabled && lc_lcform_1_instanceId" class="audit-record-area">
                        <el-divider content-position="left">审核记录</el-divider>
                        <LcAuditRecord :instance-id="lc_lcform_1_instanceId" />
                      </div>

                      <div v-if="!lc_lcform_1_isReadOnly" class="form-footer-actions">
                        <el-button type="primary" :loading="lc_lcform_1_submitLoading" @click="lc_lcform_1_handleSubmit">保存</el-button>
                        <el-button @click="lc_lcform_1_handleCancel">取消</el-button>
                      </div>
                      <div v-else-if="lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view'" class="form-footer-actions">
                        <el-button type="primary" icon="Edit" @click="lc_lcform_1_handleSwitchToEdit">修改</el-button>
                        <el-button @click="lc_lcform_1_handleCancel">返回</el-button>
                      </div>
                    </div>
                    <!-- /LC_BLOCK -->
                  </div>
                </div>
              </template>
              <div v-else class="relate-list-wrapper animate-fade-in">
                <div ref="lc_lclist_1" class="lc_lclist-wrapper lc_lclist_1-wrapper">
                  <!-- 解包自 lc-list 实例 1 -->
                  <!-- LC_BLOCK: lc_lclist_1 -->
                  <div class="lc-list-container" :class="`layout-${lc_lclist_1_prop_layoutMode}`">
                    <div class="lc-list-layout">
                      <div
                        v-if="lc_lclist_1_prop_showTree"
                        class="lc-tree-aside"
                        :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
                      >
                        <div class="tree-aside-header">
                          <span class="tree-aside-title">{{ lc_lclist_1_prop_treeTitle }}</span>
                        </div>
                        <div class="tree-aside-body">
                          <el-scrollbar>
                            <el-tree
                              ref="lc_lclist_1_treeRef"
                              :data="lc_lclist_1_treeData"
                              :props="lc_lclist_1_prop_treeProps"
                              node-key="id"
                              :expand-on-click-node="false"
                              highlight-current
                              default-expand-all
                              @node-click="lc_lclist_1_handleTreeNodeClick"
                              class="lc-tree-component"
                            />
                          </el-scrollbar>
                        </div>
                      </div>

                      <div
                        v-if="lc_lclist_1_prop_showTree"
                        class="tree-toggle-handle"
                        :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
                        @click="lc_lclist_1_isTreeCollapsed = !lc_lclist_1_isTreeCollapsed"
                      >
                        <el-icon><component :is="lc_lclist_1_isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
                      </div>

                      <div class="lc-list-main">
                        <el-form :model="lc_lclist_1_queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1_showSearch && lc_lclist_1_queryColumns.length > 0" class="query-form">
                          <el-form-item label="机构名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入机构名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="机构代码" prop="jgdm" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id' && 'jgdm' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jgdm" placeholder="请输入机构代码" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="系统名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="品牌" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="型号" prop="xh" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids' && 'xh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.xh" placeholder="请输入型号" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="系统名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids' && 'cloud_deploy_version' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.cloud_deploy_version" placeholder="请输入云部署版本号" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="云平台品牌" prop="yptppmc" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids' && 'yptppmc' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.yptppmc" placeholder="请输入云平台品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="系统名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids' && 'single_track_date' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.single_track_date" placeholder="请输入(预计) 单轨时间" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="应用场景" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入应用场景" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="问题等级" prop="wtdj" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'wtdj' !== lc_lclist_1_treeRelationField">
                            <el-cascader v-model="lc_lclist_1_queryParams.wtdj" :options="lc_lclist_1_fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" clearable style="width: 200px" />
                          </el-form-item>
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'cpmxjxbb' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="问题提交用户" prop="wttjyh" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'wttjyh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.wttjyh" placeholder="请输入问题提交用户" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="联系方式" prop="lxfs" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'lxfs' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.lxfs" placeholder="请输入联系方式" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="责任主体" prop="zrzt" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids' && 'zrzt' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.zrzt" placeholder="请输入责任主体" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="机构名称" prop="jgh" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids' && 'jgh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jgh" placeholder="请输入机构名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开源数据库名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入开源数据库名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开源中间件名称" prop="kyzjj" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids' && 'kyzjj' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.kyzjj" placeholder="请输入开源中间件名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开源操作系统名称" prop="kyczxt" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids' && 'kyczxt' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.kyczxt" placeholder="请输入开源操作系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="应用场景" prop="yycj" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids' && 'yycj' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.yycj" placeholder="请输入应用场景" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="机构名称" prop="jggm" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids' && 'jggm' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jggm" placeholder="请输入机构名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="品牌" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="型号" prop="xh" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids' && 'xh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.xh" placeholder="请输入型号" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="机构名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入机构名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="一把手责任制是否完成" prop="yszrz" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'yszrz' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.yszrz" placeholder="请输入一把手责任制是否完成" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'rccdsfwc' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.rccdsfwc" placeholder="请输入人才团队是否完成" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'ldjcqksfwc' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.ldjcqksfwc" placeholder="请输入漏洞监测情况是否完成" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'yfygjsfwc' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.yfygjsfwc" placeholder="请输入自主研发攻关是否完成" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id' && 'gmsmyjapsfwc' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.gmsmyjapsfwc" placeholder="请输入国密安全评估是否完成" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="未完成系统名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入未完成系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="已完成模块" prop="ywcgn" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids' && 'ywcgn' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.ywcgn" placeholder="请输入已完成模块" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="未完成模块" prop="wwcgn" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids' && 'wwcgn' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.wwcgn" placeholder="请输入未完成模块" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id' && 'sfcjzdj' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sfcjzdj" placeholder="请输入是否存在以零元或明显低于市场合理价格的超低价中标的情况" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="CPU品牌" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入CPU品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="操作系统品牌" prop="czxt" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id' && 'czxt' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.czxt" placeholder="请输入操作系统品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="数据库品牌" prop="sjk" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id' && 'sjk' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sjk" placeholder="请输入数据库品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="中间件品牌" prop="zjj" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id' && 'zjj' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.zjj" placeholder="请输入中间件品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="本年度信创经验分享形式" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入本年度信创经验分享形式" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开展部门" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入开展部门" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开展时间" prop="kzsj" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids' && 'kzsj' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.kzsj" placeholder="请输入开展时间" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id' && 'kyzlgh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.kyzlgh" placeholder="请输入开源治理纳入实施方案和规划是否落实" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id' && 'zdtx' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.zdtx" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略是否落实" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id' && 'sqzh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sqzh" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id' && 'gjfwpt' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.gjfwpt" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="系统名称" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入系统名称" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'sxsjqrzyypt' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'sxsjqryptpp' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'sxsjqryptbbh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="云平台品牌" prop="jctyptyptpp" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'jctyptyptpp' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jctyptyptpp" placeholder="请输入云平台品牌" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="云平台版本号" prop="jctyptbbh" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'jctyptbbh' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jctyptbbh" placeholder="请输入云平台版本号" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="混合部署" prop="hhbsyy" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'hhbsyy' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.hhbsyy" placeholder="请输入混合部署" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'wchxgnmk' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.wchxgnmk" placeholder="请输入完成核心功能功能模块" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids' && 'wchxgnd' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.wchxgnd" placeholder="请输入完成核心功能功能点" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'zmzdxczslsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'zmzdxcxcsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'ccwlsbxczslsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'ccwlsbxcxcsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'jsjwjsbxczslsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id' && 'jsjwjsbxcxcsjly' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item label="标题" prop="title" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx' && 'title' !== lc_lclist_1_treeRelationField">
                            <el-input v-model="lc_lclist_1_queryParams.title" placeholder="请输入标题" clearable style="width: 200px" @keyup.enter="lc_lclist_1_handleQuery" />
                          </el-form-item>
                          <el-form-item>
                            <el-button type="primary" icon="Search" @click="lc_lclist_1_handleQuery">搜索</el-button>
                            <el-button icon="Refresh" @click="lc_lclist_1_resetQuery">重置</el-button>
                            <el-button type="info" plain icon="Search" @click="lc_lclist_1_showAdvancedQuery = true" v-if="lc_lclist_1_prop_showAdvanced && lc_lclist_1_queryColumns.length > 3">高级搜索</el-button>
                          </el-form-item>
                        </el-form>

                        <div v-if="lc_lclist_1_prop_showToolbar" class="table-toolbar">
                          <div class="toolbar-left-actions">
                            <slot name="toolbar" :selectedRows="lc_lclist_1_selectedRows">
                              <el-button type="primary" icon="Plus" @click="lc_lclist_1_handleAdd" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('add')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
                              </el-button>
                              <el-button type="success" plain icon="Edit" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleEdit(lc_lclist_1_selectedRows[0])" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('edit')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'edit')?.label || '修改' }}
                              </el-button>
                              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleToolbarCopy" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('copy')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
                              </el-button>
                              <el-button type="danger" icon="Delete" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchDelete" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchDelete')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
                              </el-button>
                              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchSubmitReview" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchSubmitReview')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
                              </el-button>
                              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchAudit" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchAudit')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
                              </el-button>
                              <el-button type="info" plain icon="Upload" @click="lc_lclist_1_handleImport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('import')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
                              </el-button>
                              <el-button type="warning" icon="Download" @click="lc_lclist_1_handleExport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('export')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
                              </el-button>
                              <el-button type="primary" plain icon="Operation" @click="lc_lclist_1_showBatchDialog = true" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchEdit')">
                                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
                              </el-button>
                            </slot>
                          </div>
                          <right-toolbar v-model:showSearch="lc_lclist_1_showSearch" @queryTable="lc_lclist_1_getList" />
                        </div>

                        <div class="data-view-wrapper" v-loading="lc_lclist_1_loading">
                          <el-table
                            v-if="lc_lclist_1_prop_viewType === 'table'"
                            :data="lc_lclist_1_dataList"
                            @selection-change="lc_lclist_1_handleSelectionChange"
                            @row-click="lc_lclist_1_handleRowClick"
                            style="width: 100%"
                            border
                            :scroll="{ x: 'max-content' }"
                          >
                            <el-table-column type="selection" width="55" align="center" fixed="left" />
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" label="机构名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" label="备注说明" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" label="机构业务类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" label="机构代码" prop="jgdm" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jgdm" :row="scope.row">
                  <span>{{ scope.row.jgdm !== undefined && scope.row.jgdm !== null ? scope.row.jgdm : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" label="系统名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" label="系统类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" label="系统功能范围" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="资源分类名称" prop="zyflmc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zyflmc" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.zyflmc !== undefined && scope.row.zyflmc !== null ? scope.row.zyflmc : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="品牌" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="资源分类" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" label="型号" prop="xh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="xh" :row="scope.row">
                  <span>{{ scope.row.xh !== undefined && scope.row.xh !== null ? scope.row.xh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" label="备注说明" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" label="系统名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" label="云部署版本号" prop="cloud_deploy_version" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="cloud_deploy_version" :row="scope.row">
                  <span>{{ scope.row.cloud_deploy_version !== undefined && scope.row.cloud_deploy_version !== null ? scope.row.cloud_deploy_version : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" label="云平台品牌" prop="yptppmc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="yptppmc" :row="scope.row">
                  <span>{{ scope.row.yptppmc !== undefined && scope.row.yptppmc !== null ? scope.row.yptppmc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" label="综合办公系统本季度推进情况" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'" label="系统名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'" label="系统类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'" label="(预计) 单轨时间" prop="single_track_date" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="single_track_date" :row="scope.row">
                  <span>{{ scope.row.single_track_date !== undefined && scope.row.single_track_date !== null ? scope.row.single_track_date : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="问题类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="应用场景" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="问题等级" prop="wtdj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="wtdj" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.wtdj, scope.row.wtdj) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="产品名称及型号 / 版本" prop="cpmxjxbb" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="cpmxjxbb" :row="scope.row">
                  <span>{{ scope.row.cpmxjxbb !== undefined && scope.row.cpmxjxbb !== null ? scope.row.cpmxjxbb : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="问题描述" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="问题提交用户" prop="wttjyh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="wttjyh" :row="scope.row">
                  <span>{{ scope.row.wttjyh !== undefined && scope.row.wttjyh !== null ? scope.row.wttjyh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="联系方式" prop="lxfs" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="lxfs" :row="scope.row">
                  <span>{{ scope.row.lxfs !== undefined && scope.row.lxfs !== null ? scope.row.lxfs : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="责任主体" prop="zrzt" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zrzt" :row="scope.row">
                  <span>{{ scope.row.zrzt !== undefined && scope.row.zrzt !== null ? scope.row.zrzt : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="机构名称" prop="jgh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jgh" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.jgh !== undefined && scope.row.jgh !== null ? scope.row.jgh : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="开源数据库名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="开源中间件名称" prop="kyzjj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="kyzjj" :row="scope.row">
                  <span>{{ scope.row.kyzjj !== undefined && scope.row.kyzjj !== null ? scope.row.kyzjj : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="开源操作系统名称" prop="kyczxt" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="kyczxt" :row="scope.row">
                  <span>{{ scope.row.kyczxt !== undefined && scope.row.kyczxt !== null ? scope.row.kyczxt : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="产品类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="应用场景" prop="yycj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="yycj" :row="scope.row">
                  <span>{{ scope.row.yycj !== undefined && scope.row.yycj !== null ? scope.row.yycj : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="对产业侧需求建议" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="机构名称" prop="jggm" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jggm" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.jggm !== undefined && scope.row.jggm !== null ? scope.row.jggm : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="产品类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="产品类型名称" prop="cplxmc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="cplxmc" :row="scope.row">
                  <span>{{ scope.row.cplxmc !== undefined && scope.row.cplxmc !== null ? scope.row.cplxmc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="品牌" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="型号" prop="xh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="xh" :row="scope.row">
                  <span>{{ scope.row.xh !== undefined && scope.row.xh !== null ? scope.row.xh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" label="备注" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'" label="机构名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="一把手责任制证明材料" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="一把手责任制是否完成" prop="yszrz" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="yszrz" :row="scope.row">
                  <span>{{ scope.row.yszrz !== undefined && scope.row.yszrz !== null ? scope.row.yszrz : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="人才团队是否完成" prop="rccdsfwc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="rccdsfwc" :row="scope.row">
                  <span>{{ scope.row.rccdsfwc !== undefined && scope.row.rccdsfwc !== null ? scope.row.rccdsfwc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="漏洞监测情况是否完成" prop="ldjcqksfwc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="ldjcqksfwc" :row="scope.row">
                  <span>{{ scope.row.ldjcqksfwc !== undefined && scope.row.ldjcqksfwc !== null ? scope.row.ldjcqksfwc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="自主研发攻关是否完成" prop="yfygjsfwc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="yfygjsfwc" :row="scope.row">
                  <span>{{ scope.row.yfygjsfwc !== undefined && scope.row.yfygjsfwc !== null ? scope.row.yfygjsfwc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" label="国密安全评估是否完成" prop="gmsmyjapsfwc" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="gmsmyjapsfwc" :row="scope.row">
                  <span>{{ scope.row.gmsmyjapsfwc !== undefined && scope.row.gmsmyjapsfwc !== null ? scope.row.gmsmyjapsfwc : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="未完成系统名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="已完成模块" prop="ywcgn" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="ywcgn" :row="scope.row">
                  <span>{{ scope.row.ywcgn !== undefined && scope.row.ywcgn !== null ? scope.row.ywcgn : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="未完成模块" prop="wwcgn" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="wwcgn" :row="scope.row">
                  <span>{{ scope.row.wwcgn !== undefined && scope.row.wwcgn !== null ? scope.row.wwcgn : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="相关原因" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sfcjzdj" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.sfcjzdj !== undefined && scope.row.sfcjzdj !== null ? scope.row.sfcjzdj : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" label="相关情况记录" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" label="CPU品牌" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" label="操作系统品牌" prop="czxt" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="czxt" :row="scope.row">
                  <span>{{ scope.row.czxt !== undefined && scope.row.czxt !== null ? scope.row.czxt : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" label="数据库品牌" prop="sjk" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sjk" :row="scope.row">
                  <span>{{ scope.row.sjk !== undefined && scope.row.sjk !== null ? scope.row.sjk : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" label="中间件品牌" prop="zjj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zjj" :row="scope.row">
                  <span>{{ scope.row.zjj !== undefined && scope.row.zjj !== null ? scope.row.zjj : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'" label="本年度信创经验分享形式" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'" label="详细说明" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" label="开展部门" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" label="开展时间" prop="kzsj" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="kzsj" :row="scope.row">
                  <span>{{ scope.row.kzsj !== undefined && scope.row.kzsj !== null ? scope.row.kzsj : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" label="是否有审计报告 / 整改意见" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" label="审计报告 / 整改意见详情" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="kyzlgh" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.kyzlgh !== undefined && scope.row.kyzlgh !== null ? scope.row.kyzlgh : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="开源治理纳入实施方案和规划落实详情" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zdtx" :row="scope.row">
                  <span>{{ scope.row.zdtx !== undefined && scope.row.zdtx !== null ? scope.row.zdtx : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sqzh" :row="scope.row">
                  <span>{{ scope.row.sqzh !== undefined && scope.row.sqzh !== null ? scope.row.sqzh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="gjfwpt" :row="scope.row">
                  <span>{{ scope.row.gjfwpt !== undefined && scope.row.gjfwpt !== null ? scope.row.gjfwpt : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" label="产品类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" label="系统类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="系统名称" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="平台类型" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="上线时间确认自研云平台" prop="sxsjqrzyypt" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sxsjqrzyypt" :row="scope.row">
                  <span>{{ scope.row.sxsjqrzyypt !== undefined && scope.row.sxsjqrzyypt !== null ? scope.row.sxsjqrzyypt : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="上线时间确认云平台品牌" prop="sxsjqryptpp" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sxsjqryptpp" :row="scope.row">
                  <span>{{ scope.row.sxsjqryptpp !== undefined && scope.row.sxsjqryptpp !== null ? scope.row.sxsjqryptpp : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="上线时间确认云平台版本号" prop="sxsjqryptbbh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="sxsjqryptbbh" :row="scope.row">
                  <span>{{ scope.row.sxsjqryptbbh !== undefined && scope.row.sxsjqryptbbh !== null ? scope.row.sxsjqryptbbh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="云平台品牌" prop="jctyptyptpp" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jctyptyptpp" :row="scope.row">
                  <span>{{ scope.row.jctyptyptpp !== undefined && scope.row.jctyptyptpp !== null ? scope.row.jctyptyptpp : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="云平台版本号" prop="jctyptbbh" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jctyptbbh" :row="scope.row">
                  <span>{{ scope.row.jctyptbbh !== undefined && scope.row.jctyptbbh !== null ? scope.row.jctyptbbh : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="混合部署" prop="hhbsyy" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="hhbsyy" :row="scope.row">
                  <span>{{ scope.row.hhbsyy !== undefined && scope.row.hhbsyy !== null ? scope.row.hhbsyy : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="证明方式" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="完成核心功能功能模块" prop="wchxgnmk" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="wchxgnmk" :row="scope.row">
                  <span>{{ scope.row.wchxgnmk !== undefined && scope.row.wchxgnmk !== null ? scope.row.wchxgnmk : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="完成核心功能功能点" prop="wchxgnd" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="wchxgnd" :row="scope.row">
                  <span>{{ scope.row.wchxgnd !== undefined && scope.row.wchxgnd !== null ? scope.row.wchxgnd : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" label="服务器计划替代范围" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="信创软硬件产品总计证明方式" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zmzdxczslsjly" :row="scope.row">
                  <span>{{ scope.row.zmzdxczslsjly !== undefined && scope.row.zmzdxczslsjly !== null ? scope.row.zmzdxczslsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="zmzdxcxcsjly" :row="scope.row">
                  <span>{{ scope.row.zmzdxcxcsjly !== undefined && scope.row.zmzdxcxcsjly !== null ? scope.row.zmzdxcxcsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="ccwlsbxczslsjly" :row="scope.row">
                  <span>{{ scope.row.ccwlsbxczslsjly !== undefined && scope.row.ccwlsbxczslsjly !== null ? scope.row.ccwlsbxczslsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="ccwlsbxcxcsjly" :row="scope.row">
                  <span>{{ scope.row.ccwlsbxcxcsjly !== undefined && scope.row.ccwlsbxcxcsjly !== null ? scope.row.ccwlsbxcxcsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jsjwjsbxczslsjly" :row="scope.row">
                  <span>{{ scope.row.jsjwjsbxczslsjly !== undefined && scope.row.jsjwjsbxczslsjly !== null ? scope.row.jsjwjsbxczslsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="jsjwjsbxcxcsjly" :row="scope.row">
                  <span>{{ scope.row.jsjwjsbxcxcsjly !== undefined && scope.row.jsjwjsbxcxcsjly !== null ? scope.row.jsjwjsbxcxcsjly : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" label="摘要" prop="summary" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="summary" :row="scope.row">
                  <span>{{ scope.row.summary !== undefined && scope.row.summary !== null ? scope.row.summary : '-' }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" label="类别" prop="category_id" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="category_id" :row="scope.row">
                  <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, scope.row.category_id) }}</span>
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" label="附件" prop="attachment" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="attachment" :row="scope.row">
                  <file-upload :modelValue="scope.row.attachment" :disabled="true" />
                </slot>
              </template>
            </el-table-column>
                            <el-table-column v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'" label="标题" prop="title" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="title" :row="scope.row">
                  <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.title !== undefined && scope.row.title !== null ? scope.row.title : '-' }}</span></el-button>
                </slot>
              </template>
            </el-table-column>

                            <el-table-column
                              v-if="lc_lclist_1_hasOperation"
                              label="操作"
                              align="center"
                              class-name="small-padding fixed-width"
                              :width="lc_lclist_1_operationColumnWidth"
                              fixed="right"
                            >
                              <template #default="scope">
                                <slot name="operation" :row="scope.row">
                                  <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                                    <el-button
                                      link
                                      :type="lc_lclist_1_getButtonType(btn.type || btn)"
                                      :icon="lc_lclist_1_getButtonIcon(btn.type || btn)"
                                      :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)"
                                      @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, scope.row)"
                                      v-if="lc_lclist_1_shouldShowRowButton(btn.type || btn, scope.row)"
                                    >
                                      <span v-if="lc_lclist_1_prop_layoutMode !== 'compact'">{{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}</span>
                                    </el-button>
                                  </template>
                                </slot>
                              </template>
                            </el-table-column>
                          </el-table>

                          <el-row v-else :gutter="20" class="card-view-list">
                            <el-col
                              v-for="row in lc_lclist_1_dataList"
                              :key="row.id"
                              :xs="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 24"
                              :sm="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 12"
                              :md="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 8"
                              :lg="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 6"
                              style="margin-bottom: 20px;"
                            >
                              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1_isSelected(row) }">
                                <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" style="cursor: pointer;">
                                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                                    {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                                  </div>
                                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8; margin-top: 10px;">
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">备注说明: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">机构业务类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">机构代码: </span>
                      <span>{{ row.jgdm !== undefined && row.jgdm !== null ? row.jgdm : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统功能范围: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">品牌: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">资源分类: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">型号: </span>
                      <span>{{ row.xh !== undefined && row.xh !== null ? row.xh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统名称: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">云部署版本号: </span>
                      <span>{{ row.cloud_deploy_version !== undefined && row.cloud_deploy_version !== null ? row.cloud_deploy_version : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">云平台品牌: </span>
                      <span>{{ row.yptppmc !== undefined && row.yptppmc !== null ? row.yptppmc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">综合办公系统本季度推进情况: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">(预计) 单轨时间: </span>
                      <span>{{ row.single_track_date !== undefined && row.single_track_date !== null ? row.single_track_date : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">应用场景: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">问题等级: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.wtdj, row.wtdj) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品名称及型号 / 版本: </span>
                      <span>{{ row.cpmxjxbb !== undefined && row.cpmxjxbb !== null ? row.cpmxjxbb : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">问题描述: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">问题提交用户: </span>
                      <span>{{ row.wttjyh !== undefined && row.wttjyh !== null ? row.wttjyh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">联系方式: </span>
                      <span>{{ row.lxfs !== undefined && row.lxfs !== null ? row.lxfs : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">责任主体: </span>
                      <span>{{ row.zrzt !== undefined && row.zrzt !== null ? row.zrzt : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开源数据库名称: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开源中间件名称: </span>
                      <span>{{ row.kyzjj !== undefined && row.kyzjj !== null ? row.kyzjj : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开源操作系统名称: </span>
                      <span>{{ row.kyczxt !== undefined && row.kyczxt !== null ? row.kyczxt : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">应用场景: </span>
                      <span>{{ row.yycj !== undefined && row.yycj !== null ? row.yycj : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">对产业侧需求建议: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品类型名称: </span>
                      <span>{{ row.cplxmc !== undefined && row.cplxmc !== null ? row.cplxmc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">品牌: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">型号: </span>
                      <span>{{ row.xh !== undefined && row.xh !== null ? row.xh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">备注: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">一把手责任制证明材料: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">一把手责任制是否完成: </span>
                      <span>{{ row.yszrz !== undefined && row.yszrz !== null ? row.yszrz : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">人才团队是否完成: </span>
                      <span>{{ row.rccdsfwc !== undefined && row.rccdsfwc !== null ? row.rccdsfwc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">漏洞监测情况是否完成: </span>
                      <span>{{ row.ldjcqksfwc !== undefined && row.ldjcqksfwc !== null ? row.ldjcqksfwc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">自主研发攻关是否完成: </span>
                      <span>{{ row.yfygjsfwc !== undefined && row.yfygjsfwc !== null ? row.yfygjsfwc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">国密安全评估是否完成: </span>
                      <span>{{ row.gmsmyjapsfwc !== undefined && row.gmsmyjapsfwc !== null ? row.gmsmyjapsfwc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">已完成模块: </span>
                      <span>{{ row.ywcgn !== undefined && row.ywcgn !== null ? row.ywcgn : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">未完成模块: </span>
                      <span>{{ row.wwcgn !== undefined && row.wwcgn !== null ? row.wwcgn : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">相关原因: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">相关情况记录: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">标题: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">操作系统品牌: </span>
                      <span>{{ row.czxt !== undefined && row.czxt !== null ? row.czxt : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">数据库品牌: </span>
                      <span>{{ row.sjk !== undefined && row.sjk !== null ? row.sjk : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">中间件品牌: </span>
                      <span>{{ row.zjj !== undefined && row.zjj !== null ? row.zjj : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">详细说明: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开展时间: </span>
                      <span>{{ row.kzsj !== undefined && row.kzsj !== null ? row.kzsj : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">是否有审计报告 / 整改意见: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">审计报告 / 整改意见详情: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开源治理纳入实施方案和规划落实详情: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">建立开源治理制度体系、制定开源治理应用策略是否落实: </span>
                      <span>{{ row.zdtx !== undefined && row.zdtx !== null ? row.zdtx : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实: </span>
                      <span>{{ row.sqzh !== undefined && row.sqzh !== null ? row.sqzh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实: </span>
                      <span>{{ row.gjfwpt !== undefined && row.gjfwpt !== null ? row.gjfwpt : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">标题: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">平台类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">上线时间确认自研云平台: </span>
                      <span>{{ row.sxsjqrzyypt !== undefined && row.sxsjqrzyypt !== null ? row.sxsjqrzyypt : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">上线时间确认云平台品牌: </span>
                      <span>{{ row.sxsjqryptpp !== undefined && row.sxsjqryptpp !== null ? row.sxsjqryptpp : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">上线时间确认云平台版本号: </span>
                      <span>{{ row.sxsjqryptbbh !== undefined && row.sxsjqryptbbh !== null ? row.sxsjqryptbbh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">云平台品牌: </span>
                      <span>{{ row.jctyptyptpp !== undefined && row.jctyptyptpp !== null ? row.jctyptyptpp : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">云平台版本号: </span>
                      <span>{{ row.jctyptbbh !== undefined && row.jctyptbbh !== null ? row.jctyptbbh : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">混合部署: </span>
                      <span>{{ row.hhbsyy !== undefined && row.hhbsyy !== null ? row.hhbsyy : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">证明方式: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">完成核心功能功能模块: </span>
                      <span>{{ row.wchxgnmk !== undefined && row.wchxgnmk !== null ? row.wchxgnmk : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">完成核心功能功能点: </span>
                      <span>{{ row.wchxgnd !== undefined && row.wchxgnd !== null ? row.wchxgnd : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">服务器计划替代范围: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">信创软硬件产品总计证明方式: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">桌面终端新增总量数量指标数据来自: </span>
                      <span>{{ row.zmzdxczslsjly !== undefined && row.zmzdxczslsjly !== null ? row.zmzdxczslsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">桌面终端新增信创数量指标数据来自: </span>
                      <span>{{ row.zmzdxcxcsjly !== undefined && row.zmzdxcxcsjly !== null ? row.zmzdxcxcsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">存储、网络设备新增总量数量指标数据来自: </span>
                      <span>{{ row.ccwlsbxczslsjly !== undefined && row.ccwlsbxczslsjly !== null ? row.ccwlsbxczslsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">存储、网络设备新增信创数量指标数据来自: </span>
                      <span>{{ row.ccwlsbxcxcsjly !== undefined && row.ccwlsbxcxcsjly !== null ? row.ccwlsbxcxcsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">计算机外接设备新增总量数量指标数据来自: </span>
                      <span>{{ row.jsjwjsbxczslsjly !== undefined && row.jsjwjsbxczslsjly !== null ? row.jsjwjsbxczslsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">计算机外接设备新增信创数量指标数据来自: </span>
                      <span>{{ row.jsjwjsbxcxcsjly !== undefined && row.jsjwjsbxcxcsjly !== null ? row.jsjwjsbxcxcsjly : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">摘要: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">类别: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">附件: </span>
                      <span>{{ row.attachment !== undefined && row.attachment !== null ? row.attachment : '-' }}</span>
                    </div>
                                  </div>
                                </div>
                                <div v-if="lc_lclist_1_hasOperation" class="card-actions" style="margin-top: 15px; padding-top: 10px; border-top: 1px dashed var(--el-border-color-light); display: flex; justify-content: flex-end; gap: 8px;">
                                  <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                                    <el-button
                                      link
                                      :type="lc_lclist_1_getButtonType(btn.type || btn)"
                                      :icon="lc_lclist_1_getButtonIcon(btn.type || btn)"
                                      :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)"
                                      @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, row)"
                                      v-if="lc_lclist_1_shouldShowRowButton(btn.type || btn, row)"
                                    >
                                      {{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}
                                    </el-button>
                                  </template>
                                </div>
                              </el-card>
                            </el-col>
                            <el-col v-if="lc_lclist_1_dataList.length === 0" :span="24">
                              <el-empty description="暂无符合筛选条件的数据" />
                            </el-col>
                          </el-row>
                        </div>

                        <pagination
                          v-show="lc_lclist_1_prop_showPagination && lc_lclist_1_total > 0"
                          :total="lc_lclist_1_total"
                          v-model:page="lc_lclist_1_queryParams.pageNum"
                          v-model:limit="lc_lclist_1_queryParams.pageSize"
                          @pagination="lc_lclist_1_getList"
                        />
                      </div>
                    </div>

                    <el-dialog
                      v-if="lc_lclist_1_prop_formOpenType === 'dialog'"
                      v-model="lc_lclist_1_formDialog.open"
                      :title="lc_lclist_1_formDialog.title"
                      width="80%"
                      append-to-body
                      destroy-on-close
                      class="lc-form-dialog"
                      @close="lc_lclist_1_getList"
                    >
                      <dynamic-renderer
                        v-if="lc_lclist_1_formDialog.open"
                        :path="lc_lclist_1_formDialog.path"
                        :mode="lc_lclist_1_formDialog.mode"
                        :id="lc_lclist_1_formDialog.id"
                        :extra-data="lc_lclist_1_formDialog.extraData"
                        @success="lc_lclist_1_handleFormSuccess"
                      />
                    </el-dialog>

                    <el-dialog v-model="lc_lclist_1_importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
                      <div class="import-area" style="text-align: center; padding: 10px 0;">
                        <el-button icon="Download" @click="lc_lclist_1_downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
                        <el-upload
                          ref="lc_lclist_1_uploadRef"
                          :action="lc_lclist_1_importUploadUrl"
                          :auto-upload="false"
                          :on-change="lc_lclist_1_handleImportFileChange"
                          :limit="1"
                          accept=".xlsx,.xls,.csv"
                          drag
                        >
                          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
                          <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
                          <template #tip>
                            <div class="el-upload__tip text-center">支持 .xlsx .xls .csv 格式</div>
                          </template>
                        </el-upload>
                      </div>
                      <template #footer>
                        <el-button @click="lc_lclist_1_importDialogVisible = false">取消</el-button>
                        <el-button type="primary" @click="lc_lclist_1_handleImportSubmit" :loading="lc_lclist_1_importLoading">确认导入</el-button>
                      </template>
                    </el-dialog>

                    <el-dialog v-model="lc_lclist_1_showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
                      <el-form :model="lc_lclist_1_batchForm" label-width="110px">
                        <el-form-item label="选择字段">
                          <el-select v-model="lc_lclist_1_batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_1_batchForm.value = ''">
                            <el-option
                              v-for="col in lc_lclist_1_batchFields"
                              :key="col.columnName"
                              :label="col.columnComment"
                              :value="col.columnName"
                            />
                          </el-select>
                        </el-form-item>
                        <el-form-item label="数据范围">
                          <el-radio-group v-model="lc_lclist_1_batchForm.scope">
                            <el-radio value="selected">所选数据 ({{ lc_lclist_1_selectedRows.length }}条)</el-radio>
                            <el-radio value="all">全部数据 ({{ lc_lclist_1_total }}条)</el-radio>
                          </el-radio-group>
                        </el-form-item>
                        <el-form-item label="设置值" v-if="lc_lclist_1_batchForm.field">
                          <el-select
                            v-if="lc_lclist_1_isOptionsField(lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field))"
                            v-model="lc_lclist_1_batchForm.value"
                            placeholder="请选择"
                            style="width: 100%"
                          >
                            <el-option
                              v-for="opt in lc_lclist_1_fieldOptions[lc_lclist_1_batchForm.field] || []"
                              :key="opt.id !== undefined ? opt.id : opt.value"
                              :label="opt.label || opt.name"
                              :value="opt.id !== undefined ? opt.id : opt.value"
                            />
                          </el-select>
                          <el-date-picker
                            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date-picker'"
                            v-model="lc_lclist_1_batchForm.value"
                            type="date"
                            value-format="YYYY-MM-DD"
                            placeholder="选择日期"
                            style="width: 100%"
                          />
                          <el-date-picker
                            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime-picker'"
                            v-model="lc_lclist_1_batchForm.value"
                            type="datetime"
                            value-format="YYYY-MM-DD HH:mm:ss"
                            placeholder="选择日期时间"
                            style="width: 100%"
                          />
                          <el-input
                            v-else
                            v-model="lc_lclist_1_batchForm.value"
                            placeholder="请输入新值"
                            style="width: 100%"
                          />
                        </el-form-item>
                      </el-form>
                      <template #footer>
                        <el-button @click="lc_lclist_1_showBatchDialog = false">取消</el-button>
                        <el-button type="primary" @click="lc_lclist_1_handleBatchSubmit" :loading="lc_lclist_1_batchSubmitting">确认更新</el-button>
                      </template>
                    </el-dialog>

                    <el-drawer v-model="lc_lclist_1_showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
                      <el-form :model="lc_lclist_1_advancedParams" label-position="top" style="padding: 0 10px;">
                        <el-form-item
                          v-for="col in lc_lclist_1_advancedSearchFields"
                          :key="col.columnName"
                          :label="col.columnComment"
                        >
                          <el-cascader
                            v-if="col.componentType === 'cascader'"
                            v-model="lc_lclist_1_advancedParams[col.columnName]"
                            :options="lc_lclist_1_fieldOptions[col.columnName] || []"
                            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
                            :placeholder="'请选择' + col.columnComment"
                            clearable
                            style="width: 100%"
                          />
                          <el-select
                            v-else-if="lc_lclist_1_isOptionsField(col)"
                            v-model="lc_lclist_1_advancedParams[col.columnName]"
                            :placeholder="'请选择' + col.columnComment"
                            clearable
                            style="width: 100%"
                          >
                            <el-option
                              v-for="opt in lc_lclist_1_fieldOptions[col.columnName] || []"
                              :key="opt.id !== undefined ? opt.id : opt.value"
                              :label="opt.label || opt.name"
                              :value="opt.id !== undefined ? opt.id : opt.value"
                            />
                          </el-select>
                          <el-date-picker
                            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
                            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
                            type="daterange"
                            value-format="YYYY-MM-DD"
                            range-separator="至"
                            start-placeholder="开始日期"
                            end-placeholder="结束日期"
                            style="width: 100%"
                          />
                          <el-date-picker
                            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
                            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
                            type="datetimerange"
                            value-format="YYYY-MM-DD HH:mm:ss"
                            range-separator="至"
                            start-placeholder="开始时间"
                            end-placeholder="结束时间"
                            style="width: 100%"
                          />
                          <el-time-picker
                            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
                            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
                            is-range
                            value-format="HH:mm:ss"
                            range-separator="至"
                            start-placeholder="开始时间"
                            end-placeholder="结束时间"
                            style="width: 100%"
                          />
                          <el-time-select
                            v-else-if="col.componentType === 'time-select'"
                            v-model="lc_lclist_1_advancedParams[col.columnName]"
                            placeholder="选择时间"
                            style="width: 100%"
                          />
                          <el-input
                            v-else
                            v-model="lc_lclist_1_advancedParams[col.columnName]"
                            :placeholder="'请输入' + col.columnComment"
                            clearable
                            style="width: 100%"
                          />
                        </el-form-item>
                        <el-form-item v-if="lc_lclist_1_hasAuditStatus" label="审核状态">
                          <el-select v-model="lc_lclist_1_advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
                            <el-option label="待提交" value="0" />
                            <el-option label="审核中" value="1" />
                            <el-option label="已通过" value="2" />
                            <el-option label="已驳回" value="3" />
                          </el-select>
                        </el-form-item>
                      </el-form>
                      <template #footer>
                        <div style="flex: auto">
                          <el-button @click="lc_lclist_1_handleAdvancedReset">重置</el-button>
                          <el-button type="primary" @click="lc_lclist_1_handleAdvancedQuery">查询</el-button>
                        </div>
                      </template>
                    </el-drawer>
                  </div>
                  <!-- /LC_BLOCK -->
                </div>
              </div>
            </div>
          </div>
          <div v-if="!lc_lcrelateformlist_1_loading && lc_lcrelateformlist_1_fieldConfigs.length === 0" class="empty-wrapper">
            <el-empty description="暂无关联表单配置" />
          </div>
        </div>
        <!-- /LC_BLOCK -->
      </div>
    </div>
    <!-- /LC_BLOCK -->
  </div>

</template>

<script setup>

import request, { download } from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer.vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { ref, computed, onMounted, watch, nextTick, unref, reactive, getCurrentInstance, useSlots } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getLcData } from '@/api/lc/dataService'
import { getRelateFields, listBusinessColumnSimple } from '@/api/lowCode/model'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'

function __unpackNormalizeProp(propName, val) {
  const v = unref(val);
  if (v == null || v === '') return v;
  if (propName === 'id') {
    if (typeof v === 'object') return v.id ?? v.recordId ?? '';
    return v;
  }
  if (propName === 'mode') {
    if (typeof v === 'object') return String(v.mode ?? v.value ?? 'add');
    return String(v);
  }
  return v;
}
const props = defineProps({
  id: {
    type: [String, Number],
    default: undefined
  }
});
const route = useRoute();
const router = useRouter();
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const reportInfo = ref({});
const progressPercent = computed(() => {
  const total = Number(reportInfo.value.total_modules) || 1;
  const completed = Number(reportInfo.value.completed_modules) || 0;
  return Math.round(completed / total * 100);
});
onMounted(async () => {
  if (!activeId.value) return;
  try {
    const res = await request({
      url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      reportInfo.value = res.data;
    }
  } catch (e) {
    console.error('加载报送基本信息失败', e);
  }
  try {
    const progressRes = await getLcData('api_native_progress', {
      reportId: activeId.value
    });
    if (progressRes.code === 200 && progressRes.data) {
      const data = Array.isArray(progressRes.data) ? progressRes.data[0] : progressRes.data;
      if (data) {
        reportInfo.value = {
          ...reportInfo.value,
          ...data
        };
      }
    }
  } catch (e) {
    console.error('加载进度数据失败', e);
  }
});

// --- 解包自 lc-button 实例 1 ---
const lc_lcbutton_1_prop_name = ref("导出");
const lc_lcbutton_1_prop_link = ref("/dynamic/323310373891608576/jgbsgzt_4856_0");
const lc_lcbutton_1_prop_type = ref("primary");
const lc_lcbutton_1_prop_icon = ref("Download");
const lc_lcbutton_1_prop_plain = ref(false);
const lc_lcbutton_1_prop_round = ref(false);
const lc_lcbutton_1_prop_circle = ref(false);
const lc_lcbutton_1_prop_size = ref('');
const lc_lcbutton_1_prop_disabled = ref(false);
const lc_lcbutton_1_prop_loading = ref(false);
const lc_lcbutton_1_prop_autofocus = ref(false);
const lc_lcbutton_1_prop_nativeType = ref('button');
const lc_lcbutton_1_router = useRouter();
const lc_lcbutton_1_iconComponent = computed(() => {
  if (!lc_lcbutton_1_prop_icon.value) return undefined;
  const iconName = lc_lcbutton_1_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
  return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_1_prop_icon.value];
});
const lc_lcbutton_1_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};
const lc_lcbutton_1_handleClick = event => {
  if (lc_lcbutton_1_prop_link.value) {
    const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_1_prop_link.value);
    if (isExternal) {
      window.open(lc_lcbutton_1_prop_link.value, '_blank');
    } else {
      lc_lcbutton_1_router.push(lc_lcbutton_1_getRoutePath(lc_lcbutton_1_prop_link.value));
    }
  } else {
    ElMessage.info('导出功能已触发');
  }
};

// --- 解包自 lc-relate-form-list 实例 1 ---
const lc_lcrelateformlist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", 'lc_jcxxtbjd'));
const lc_lcrelateformlist_1_prop_id = computed(() => __unpackNormalizeProp("id", activeId));
const lc_lcrelateformlist_1_prop_mainId = ref(null);
const lc_lcrelateformlist_1_prop_modelValue = ref('');
const lc_lcrelateformlist_1_prop_relateFields = ref('');
const lc_lcrelateformlist_1_prop_tabPosition = ref('top');
const lc_lcrelateformlist_1_prop_tabType = ref('');
const lc_lcrelateformlist_1_prop_alwaysShowTab = ref(false);
const lc_lcrelateformlist_1_prop_displayMode = ref('tabs');
const lc_lcrelateformlist_1_prop_accordion = ref(false);
const lc_lcrelateformlist_1_prop_showListToolbar = ref(true);
const lc_lcrelateformlist_1_prop_showListOperations = ref(true);
const lc_lcrelateformlist_1_prop_listToolbarButtons = ref((() => ['add', 'edit', 'copy', 'batchDelete'])());
const lc_lcrelateformlist_1_prop_listRowButtons = ref((() => ['view', 'edit', 'delete'])());
const lc_lcrelateformlist_1_prop_viewType = ref('card');
const lc_lcrelateformlist_1_prop_customLabels = ref((() => ({}))());
const lc_lcrelateformlist_1_metadataStore = useMetadataStore();
const lc_lcrelateformlist_1_appId = computed(() => sessionStorage.getItem('App-Id'));

const lc_lcrelateformlist_1_activeTab = ref('');
const lc_lcrelateformlist_1_activeNames = ref([]);
const lc_lcrelateformlist_1_loading = ref(false);
const lc_lcrelateformlist_1_relateIdsMap = ref({});
const lc_lcrelateformlist_1_fieldConfigs = ref([]);
const lc_lcrelateformlist_1_currentMainId = computed(() => lc_lcrelateformlist_1_prop_id.value || lc_lcrelateformlist_1_prop_mainId.value);

const lc_lcrelateformlist_1_targetFields = computed(() => {
  if (!lc_lcrelateformlist_1_prop_relateFields.value) return [];
  if (Array.isArray(lc_lcrelateformlist_1_prop_relateFields.value)) {
    return lc_lcrelateformlist_1_prop_relateFields.value.map(f => String(f).trim()).filter(Boolean);
  }
  if (typeof lc_lcrelateformlist_1_prop_relateFields.value === 'string') {
    return lc_lcrelateformlist_1_prop_relateFields.value.split(',').map(f => f.trim()).filter(Boolean);
  }
  return [];
});

const lc_lcrelateformlist_1_getRelateIds = fieldName => {
  return lc_lcrelateformlist_1_relateIdsMap.value[fieldName] || [];
};

const lc_lcrelateformlist_1_isOneToOne = field => {
  return field.selectLimit === 1 && lc_lcrelateformlist_1_getRelateIds(field.columnName).length <= 1;
};

const lc_lcrelateformlist_1_extraFormDataForField = field => {
  if (!lc_lcrelateformlist_1_currentMainId.value) return {};
  return {
    _relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
    _relateMainId: lc_lcrelateformlist_1_currentMainId.value,
    _relateFieldName: field.columnName
  };
};

const lc_lcrelateformlist_1_getFieldLabel = field => {
  const custom = lc_lcrelateformlist_1_prop_customLabels.value[field.columnName];
  if (custom) {
    if (typeof custom === 'string') return custom;
    if (typeof custom === 'object' && custom.label) return custom.label;
  }
  return field.columnComment || field.columnName;
};

const lc_lcrelateformlist_1_activeField = computed(() => {
  if (!lc_lcrelateformlist_1_fieldConfigs.value.length) return null;
  const name = lc_lcrelateformlist_1_activeTab.value;
  return lc_lcrelateformlist_1_fieldConfigs.value.find(f => f.columnName === name) || lc_lcrelateformlist_1_fieldConfigs.value[0];
});
const lc_lcrelateformlist_1_activeFormId = computed(() => {
  if (!lc_lcrelateformlist_1_activeField.value) return null;
  const ids = lc_lcrelateformlist_1_getRelateIds(lc_lcrelateformlist_1_activeField.value.columnName);
  return ids.length > 0 ? ids[0] : null;
});
const lc_lcrelateformlist_1_activeFormMode = computed(() => lc_lcrelateformlist_1_activeFormId.value ? 'view' : 'add');
const lc_lcrelateformlist_1_formInstanceKey = computed(() => {
  if (!lc_lcrelateformlist_1_activeField.value) return 'form';
  return `form_${lc_lcrelateformlist_1_activeField.value.columnName}_${lc_lcrelateformlist_1_activeFormMode.value}_${lc_lcrelateformlist_1_activeFormId.value ?? 'new'}`;
});

async function lc_lcrelateformlist_1_initConfigs() {
  lc_lcrelateformlist_1_loading.value = true;
  let configs = [];
  try {
    const res = await getRelateFields(lc_lcrelateformlist_1_prop_tableName.value);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = lc_lcrelateformlist_1_targetFields.value.length > 0 ? allRelateColumns.filter(c => lc_lcrelateformlist_1_targetFields.value.includes(c.columnName)) : allRelateColumns;

      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      for (const col of relateColumns) {
        const cacheKey = `${lc_lcrelateformlist_1_appId.value || 'master'}:${lc_lcrelateformlist_1_prop_tableName.value}:${col.columnName}`;

        if (col.fieldConfig) {
          lc_lcrelateformlist_1_metadataStore.configCache.set(cacheKey, col.fieldConfig);
        }

        if (col.relate && col.subColumns && col.subColumns.length > 0) {
          lc_lcrelateformlist_1_metadataStore.columnsCache.set(col.relate, col.subColumns);
        }

        const config = col.fieldConfig || lc_lcrelateformlist_1_metadataStore.configCache.get(cacheKey);
        const finalCol = config ? {
          ...config,
          ...col
        } : col;

        if (!finalCol.subColumns) {
          finalCol.subColumns = col.subColumns || [];
        }
        configs.push(finalCol);
      }
    }
  } catch (e) {
    console.error(`加载表 [${lc_lcrelateformlist_1_prop_tableName.value}] 的相关字段定义失败:`, e);
  }
  lc_lcrelateformlist_1_fieldConfigs.value = configs;
  nextTick(() => {
    if (configs.length > 0) {
      const hasActiveTab = configs.some(c => c.columnName === lc_lcrelateformlist_1_activeTab.value);
      if (!hasActiveTab) {
        lc_lcrelateformlist_1_activeTab.value = configs[0].columnName;
      }
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = configs[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [configs[0].columnName];
      }
    } else {
      lc_lcrelateformlist_1_activeTab.value = '';
      lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_prop_accordion.value ? '' : [];
    }
  });

  if (configs.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      await lc_lcrelateformlist_1_loadRelationsBatch(configs.map(c => c.columnName));
    } else {
      for (const config of configs) {
        await lc_lcrelateformlist_1_loadRelations(config.columnName);
      }
    }
  }
  lc_lcrelateformlist_1_loading.value = false;
}

async function lc_lcrelateformlist_1_loadRelations(fieldName) {
  if (lc_lcrelateformlist_1_currentMainId.value) {
    try {
      const res = await request({
        url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/${fieldName}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = res.data.map(item => item.relateId);
      } else {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    }
  } else {
    let val = lc_lcrelateformlist_1_prop_modelValue.value;
    let ids = [];
    if (Array.isArray(val)) {
      ids = val.map(item => typeof item === 'object' && item !== null ? item.id : item);
    } else if (typeof val === 'string' && val.length > 0) {
      ids = val.split(',').map(s => s.trim()).filter(Boolean);
    } else if (val !== null && val !== undefined && val !== '') {
      ids = [val];
    }
    lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = ids.map(id => {
      if (typeof id === 'string' && id.includes(':')) {
        return Number(id.split(':')[1]);
      }
      return Number(id);
    });
  }
}

async function lc_lcrelateformlist_1_loadRelationsBatch(fieldNames) {
  if (!lc_lcrelateformlist_1_currentMainId.value || !fieldNames || fieldNames.length === 0) return;
  try {
    const res = await request({
      url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/batch`,
      method: 'get',
      params: {
        fieldNames: fieldNames.join(',')
      }
    });
    if (res.code === 200 && res.data) {
      fieldNames.forEach(fieldName => {
        const relations = res.data[fieldName] || [];
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = relations.map(item => item.relateId);
      });
    } else {
      fieldNames.forEach(fieldName => {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    });
  }
}

watch(() => lc_lcrelateformlist_1_currentMainId.value, () => {
  if (lc_lcrelateformlist_1_fieldConfigs.value.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      lc_lcrelateformlist_1_loadRelationsBatch(lc_lcrelateformlist_1_fieldConfigs.value.map(config => config.columnName));
    } else {
      lc_lcrelateformlist_1_fieldConfigs.value.forEach(config => {
        lc_lcrelateformlist_1_loadRelations(config.columnName);
      });
    }

    nextTick(() => {
      lc_lcrelateformlist_1_activeTab.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [lc_lcrelateformlist_1_fieldConfigs.value[0].columnName];
      }
    });
  }
});
onMounted(() => {
  lc_lcrelateformlist_1_initConfigs();
});

// --- 解包自 lc-form 实例 1 ---
const lc_lcform_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate))
const lc_lcform_1_prop_id = computed(() => __unpackNormalizeProp("id", lc_lcrelateformlist_1_activeFormId.value))
const lc_lcform_1_prop_mode = computed(() => __unpackNormalizeProp("mode", lc_lcrelateformlist_1_activeFormMode.value))
const lc_lcform_1_prop_layoutMode = ref("compact")
const lc_lcform_1_prop_extraData = computed(() => __unpackNormalizeProp("extraData", (typeof (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) !== 'undefined' && (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) != null ? (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) : {})))
function lc_lcform_1_safeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed.replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"').replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
}
const {
  proxy: lc_lcform_1_proxy
} = getCurrentInstance();
const lc_lcform_1_metadataStore = useMetadataStore();

function lc_lcform_1_resolveRecordId(id) {
  if (id == null || id === '') return id;
  if (typeof id === 'object') return id.id ?? id.recordId ?? null;
  return id;
}

function lc_lcform_1_resolveMode(mode) {
  if (mode == null || mode === '') return 'add';
  if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add');
  return String(mode);
}
const lc_lcform_1_effectiveId = computed(() => lc_lcform_1_resolveRecordId(lc_lcform_1_prop_id.value));

const lc_lcform_1_route = useRoute();
const lc_lcform_1_loading = ref(false);
const lc_lcform_1_submitLoading = ref(false);
const lc_lcform_1_columns = ref([]);
const lc_lcform_1_form = reactive({});
const lc_lcform_1_formRef = ref(null);
const lc_lcform_1_auditForm = reactive({
  message: ''
});
const lc_lcform_1_auditFormRef = ref(null);
const lc_lcform_1_modelId = ref(null);
const lc_lcform_1_isWorkflowEnabled = ref(false);
const lc_lcform_1_instanceId = ref(null);

const lc_lcform_1_innerMode = ref('add');
watch(() => lc_lcform_1_prop_mode.value, newVal => {
  lc_lcform_1_innerMode.value = lc_lcform_1_resolveMode(newVal);
}, {
  immediate: true
});
const lc_lcform_1_handleSwitchToEdit = () => {
  lc_lcform_1_innerMode.value = 'edit';
};

const lc_lcform_1_UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video'];

const lc_lcform_1_isReadOnly = computed(() => lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view' || lc_lcform_1_innerMode.value === 'audit');

const lc_lcform_1_isFullRow = col => {
  return ['textarea', 'editor', 'code-editor', 'transfer', 'input-realte', 'map', ...lc_lcform_1_UPLOAD_COMPONENTS].includes(col.componentType);
};

const lc_lcform_1_activeColumns = computed(() => {
  return lc_lcform_1_columns.value.filter(col => {
    if (lc_lcform_1_innerMode.value === 'add' || lc_lcform_1_innerMode.value === 'copy') {
      return col.isInsert === 1;
    } else if (lc_lcform_1_innerMode.value === 'edit' || lc_lcform_1_innerMode.value === 'update') {
      return col.isDetail === 1;
    } else if (lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view' || lc_lcform_1_innerMode.value === 'audit') {
      return col.isDetail === 1;
    }
    return true;
  });
});

const lc_lcform_1_rules = computed(() => {
  const r = {};
  lc_lcform_1_activeColumns.value.forEach(col => {
    const fieldRules = [];
    if (col.isRequired == 1 || col.isRequired === true) {
      const type = ['select', 'cascader', 'tree-select', 'radio', 'checkbox', 'transfer', 'date', 'datetime', 'date-picker', 'time-picker', 'time-select', 'input-relate', 'relate-user', 'relate-dept', 'dept'].includes(col.componentType) ? 'change' : 'blur';
      fieldRules.push({
        required: true,
        message: `请输入/选择 ${col.columnComment}`,
        trigger: type
      });
    }
    if (col.minLength) {
      fieldRules.push({
        min: col.minLength,
        message: `最小长度不能低于 ${col.minLength} 位`,
        trigger: 'blur'
      });
    }
    if (col.maxLength) {
      fieldRules.push({
        max: col.maxLength,
        message: `最大长度不能超过 ${col.maxLength} 位`,
        trigger: 'blur'
      });
    }
    if (fieldRules.length > 0) {
      r[col.columnName] = fieldRules;
    }
  });
  return r;
});

const lc_lcform_1_fieldOptions = reactive({});

const lc_lcform_1_isOptionsField = col => {
  return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col.componentType);
};

const lc_lcform_1_getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try {
      valArr = lc_lcform_1_safeJsonParse(value);
    } catch (e) {
      valArr = value;
    }
  }
  const resolve = val => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};

const lc_lcform_1_getUploadAction = () => `/lowCode/file/upload/${lc_lcform_1_prop_tableName.value}`;

const lc_lcform_1_loadModelColumns = async () => {
  lc_lcform_1_loading.value = true;
  try {
    const columnsData = (lc_lcrelateformlist_1_activeField.value?.subColumns || []);
    if (columnsData) {
      const list = Array.isArray(columnsData) ? columnsData : columnsData.records || [];
      lc_lcform_1_columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));

      for (const col of lc_lcform_1_columns.value) {
        if (lc_lcform_1_isOptionsField(col)) {
          await lc_lcform_1_loadFieldOptions(col);
        }
      }
    }
  } catch (e) {
    console.error('加载低代码元数据失败:', e);
  } finally {
    lc_lcform_1_loading.value = false;
  }
};

const lc_lcform_1_loadFieldOptions = async col => {
  if (col.options) {
    try {
      const parsed = JSON.parse(col.options);
      if (Array.isArray(parsed)) {
        lc_lcform_1_fieldOptions[col.columnName] = parsed;
        return;
      }
    } catch (e) {
      const opts = col.options.split(',').map(item => {
        const parts = item.split(':');
        return {
          id: parts[0],
          name: parts[1] || parts[0]
        };
      });
      lc_lcform_1_fieldOptions[col.columnName] = opts;
      return;
    }
  }

  if (col.componentType === 'relate-dept' || col.componentType === 'dept') {
    try {
      const res = await request({
        url: '/system/user/deptTree',
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcform_1_fieldOptions[col.columnName] = res.data;
      }
    } catch (e) {
      console.error('加载部门树失败:', e);
    }
    return;
  }

  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: {
        categoryType: `${lc_lcform_1_prop_tableName.value}_${col.columnName}`
      }
    });
    if (res.code === 200 && res.data) {
      const data = res.data;
      if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes(col.componentType)) {
        lc_lcform_1_fieldOptions[col.columnName] = data && data.length > 0 && data[0].children ? data[0].children : data || [];
      } else {
        lc_lcform_1_fieldOptions[col.columnName] = data || [];
      }
    }
  } catch (e) {
    console.error(`加载字段 ${col.columnName} 下拉树失败:`, e);
  }
};

const lc_lcform_1_loadRecordData = async () => {
  Object.keys(lc_lcform_1_form).forEach(key => delete lc_lcform_1_form[key]);
  if (!lc_lcform_1_effectiveId.value || lc_lcform_1_innerMode.value === 'add') return;
  lc_lcform_1_loading.value = true;
  try {
    const res = await request({
      url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}/${lc_lcform_1_effectiveId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;

      lc_lcform_1_columns.value.forEach(col => {
        if (lc_lcform_1_UPLOAD_COMPONENTS.includes(col.componentType)) {
          if (row[col.columnName] && typeof row[col.columnName] === 'string') {
            try {
              row[col.columnName] = lc_lcform_1_safeJsonParse(row[col.columnName]);
            } catch (e) {
              row[col.columnName] = [];
            }
          } else if (!row[col.columnName]) {
            row[col.columnName] = [];
          }
        }
      });
      Object.assign(lc_lcform_1_form, row);

      if (lc_lcform_1_innerMode.value === 'copy') {
        if (lc_lcform_1_form.id) delete lc_lcform_1_form.id;
      }
    }
  } catch (e) {
    console.error('加载业务详情数据失败:', e);
  } finally {
    lc_lcform_1_loading.value = false;
  }
};

const lc_lcform_1_loadModelTableInfo = async () => {
  try {
    const res = await request({
      url: '/api/lc/model/table/page',
      method: 'get',
      params: {
        tableName: lc_lcform_1_prop_tableName.value
      }
    });
    if (res.code === 200 && res.data) {
      const rows = res.data.rows || res.data.records || [];
      if (rows.length > 0) {
        lc_lcform_1_modelId.value = rows[0].id;
        lc_lcform_1_isWorkflowEnabled.value = rows[0].isWorkflowEnabled === '1';
      } else {
        lc_lcform_1_modelId.value = null;
        lc_lcform_1_isWorkflowEnabled.value = false;
      }
    }
  } catch (e) {
    console.error('查询模型表配置失败:', e);
  }
};

const lc_lcform_1_loadInstanceId = async () => {
  if (!lc_lcform_1_effectiveId.value || !lc_lcform_1_isWorkflowEnabled.value || lc_lcform_1_innerMode.value === 'add') {
    lc_lcform_1_instanceId.value = null;
    return;
  }
  if (lc_lcform_1_innerMode.value === 'audit' && lc_lcform_1_route.query?.instanceId) {
    lc_lcform_1_instanceId.value = lc_lcform_1_route.query.instanceId;
    return;
  }
  try {
    const res = await request({
      url: '/api/lc/flow/instanceId',
      method: 'get',
      params: {
        tableName: lc_lcform_1_prop_tableName.value,
        recordId: lc_lcform_1_effectiveId.value
      }
    });
    if (res.code === 200 && res.data) {
      lc_lcform_1_instanceId.value = res.data;
    } else {
      lc_lcform_1_instanceId.value = null;
    }
  } catch (e) {
    console.error('获取工作流实例 ID 失败:', e);
    lc_lcform_1_instanceId.value = null;
  }
};

const lc_lcform_1_handleSubmit = async () => {
  if (!lc_lcform_1_formRef.value) return;
  await lc_lcform_1_formRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_submitLoading.value = true;
    try {
      const postData = {
        ...lc_lcform_1_form,
        ...lc_lcform_1_prop_extraData.value
      };

      lc_lcform_1_columns.value.forEach(col => {
        if (lc_lcform_1_UPLOAD_COMPONENTS.includes(col.componentType)) {
          if (Array.isArray(postData[col.columnName])) {
            postData[col.columnName] = JSON.stringify(postData[col.columnName]);
          }
        }
      });
      let res;
      if (lc_lcform_1_innerMode.value === 'add' || lc_lcform_1_innerMode.value === 'copy') {
        res = await request({
          url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}`,
          method: 'post',
          data: postData
        });
      } else if (lc_lcform_1_innerMode.value === 'edit' || lc_lcform_1_innerMode.value === 'update') {
        res = await request({
          url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}/${lc_lcform_1_effectiveId.value}`,
          method: 'put',
          data: postData
        });
      }
      if (res && res.code === 200) {
        ElMessage.success('保存成功');
        lc_lcrelateformlist_1_initConfigs();
      }
    } catch (e) {
      console.error('表单提交失败:', e);
    } finally {
      lc_lcform_1_submitLoading.value = false;
    }
  });
};

const lc_lcform_1_handleCancel = () => {
  const wrapperEl = document.querySelector('.lc_lcform_1-wrapper');
  const dialogEl = wrapperEl?.closest('.el-dialog');
  const drawerEl = wrapperEl?.closest('.el-drawer');
  if (dialogEl) {
    const closeBtn = dialogEl.querySelector('.el-dialog__headerbtn');
    if (closeBtn) {
      closeBtn.click();
    }
  } else if (drawerEl) {
    const closeBtn = drawerEl.querySelector('.el-drawer__close-btn');
    if (closeBtn) {
      closeBtn.click();
    }
  } else {
    if (lc_lcform_1_proxy.$tab) {
      lc_lcform_1_proxy.$tab.closePage(lc_lcform_1_route);
    } else {
      window.history.back();
    }
  }
};

const lc_lcform_1_handleAuditApprove = async () => {
  if (!lc_lcform_1_auditFormRef.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: lc_lcform_1_route.query?.taskId,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message,
          data: {}
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批通过成功');
        lc_lcrelateformlist_1_initConfigs();
      }
    } catch (e) {
      console.error('审批通过失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

const lc_lcform_1_handleAuditReject = async () => {
  if (!lc_lcform_1_auditFormRef.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: lc_lcform_1_route.query?.taskId,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批驳回成功');
        lc_lcrelateformlist_1_initConfigs();
      }
    } catch (e) {
      console.error('审批驳回失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

onMounted(async () => {
  await lc_lcform_1_loadModelColumns();
  await lc_lcform_1_loadModelTableInfo();
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
});

watch(() => [lc_lcform_1_effectiveId.value, lc_lcform_1_prop_mode.value, lc_lcform_1_prop_tableName.value], async (newVal, oldVal) => {
  const [newId, newMode, newTableName] = newVal;
  const [oldId, oldMode, oldTableName] = oldVal || [];
  if (newTableName !== oldTableName || lc_lcform_1_columns.value.length === 0) {
    await lc_lcform_1_loadModelColumns();
    await lc_lcform_1_loadModelTableInfo();
  }
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
}, {
  immediate: false
});

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate))
const lc_lclist_1_prop_serviceCode = ref('')
const lc_lclist_1_prop_formPath = ref('')
const lc_lclist_1_prop_formOpenType = ref('dialog')
const lc_lclist_1_prop_showTree = ref(false)
const lc_lclist_1_prop_treeTableName = ref('')
const lc_lclist_1_prop_treeRelationField = ref('categoryId')
const lc_lclist_1_prop_treeProps = ref((() => ({
  label: 'label',
  children: 'children',
  value: 'id'
}))())
const lc_lclist_1_prop_treeTitle = ref('组织与分类架构')
const lc_lclist_1_prop_customColumns = computed(() => __unpackNormalizeProp("customColumns", lc_lcrelateformlist_1_activeField.value?.subColumns ? lc_lcrelateformlist_1_activeField.value.subColumns.filter(c => c.isList === 1) : null))
const lc_lclist_1_prop_customQueryColumns = ref((() => null)())
const lc_lclist_1_prop_labelsMap = ref((() => ({}))())
const lc_lclist_1_prop_viewType = computed(() => __unpackNormalizeProp("viewType", lc_lcrelateformlist_1_prop_viewType.value))
const lc_lclist_1_prop_showOperations = computed(() => __unpackNormalizeProp("showOperations", lc_lcrelateformlist_1_prop_showListOperations.value))
const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp("defaultQueryParams", {
  relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
  relateMainId: lc_lcrelateformlist_1_currentMainId.value,
  relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName
}))
const lc_lclist_1_prop_toolbarButtons = computed(() => __unpackNormalizeProp("toolbarButtons", lc_lcrelateformlist_1_prop_listToolbarButtons.value))
const lc_lclist_1_prop_showAdvanced = ref(true)
const lc_lclist_1_prop_rowButtons = computed(() => __unpackNormalizeProp("rowButtons", lc_lcrelateformlist_1_prop_listRowButtons.value))
const lc_lclist_1_prop_showSearch = ref(true)
const lc_lclist_1_prop_showToolbar = computed(() => __unpackNormalizeProp("showToolbar", lc_lcrelateformlist_1_prop_showListToolbar.value))
const lc_lclist_1_prop_showPagination = computed(() => __unpackNormalizeProp("showPagination", lc_lcrelateformlist_1_getRelateIds(lc_lcrelateformlist_1_activeField.value?.columnName).length > 10))
const lc_lclist_1_prop_pageSize = ref(10)
const lc_lclist_1_prop_layoutMode = ref("compact")
const lc_lclist_1_prop_extraFormData = computed(() => __unpackNormalizeProp("extraFormData", lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)))
const lc_lclist_1_customDetailRoutePath = ref('');
const lc_lclist_1_metadataStore = useMetadataStore();
const lc_lclist_1_slots = useSlots();
const lc_lclist_1_hasOperation = computed(() => lc_lclist_1_prop_showOperations.value || !!lc_lclist_1_slots.operation);

const lc_lclist_1_mapTypeToComponent = type => {
  if (!type) return 'input';
  const typeMap = {
    'String': 'input',
    'number': 'input-number',
    'Integer': 'input-number',
    'Long': 'input-number',
    'Double': 'input-number',
    'Float': 'input-number',
    'BigDecimal': 'input-number',
    'Date': 'date',
    'DateTime': 'datetime',
    'Timestamp': 'datetime',
    'Boolean': 'select'
  };
  return typeMap[type] || 'input';
};

const lc_lclist_1_router = useRouter();
const lc_lclist_1_loading = ref(false);
const lc_lclist_1_showSearch = ref(lc_lclist_1_prop_showSearch.value);
const lc_lclist_1_columns = ref([]);
const lc_lclist_1_dataList = ref([]);
const lc_lclist_1_total = ref(0);
const lc_lclist_1_selectedRows = ref([]);

const lc_lclist_1_isTreeCollapsed = ref(false);
const lc_lclist_1_treeData = ref([]);
const lc_lclist_1_treeRef = ref(null);

const lc_lclist_1_queryParams = reactive({
  pageNum: 1,
  pageSize: lc_lclist_1_prop_pageSize.value
});

const lc_lclist_1_formDialog = reactive({
  open: false,
  title: '表单详情',
  path: '',
  mode: 'view',
  id: null,
  extraData: {}
});

const lc_lclist_1_importDialogVisible = ref(false);
const lc_lclist_1_importLoading = ref(false);
const lc_lclist_1_uploadRef = ref(null);
const lc_lclist_1_importFile = ref(null);

const lc_lclist_1_showBatchDialog = ref(false);
const lc_lclist_1_batchSubmitting = ref(false);
const lc_lclist_1_batchForm = reactive({
  field: '',
  scope: 'selected',
  value: ''
});

const lc_lclist_1_showAdvancedQuery = ref(false);
const lc_lclist_1_advancedParams = reactive({});

const lc_lclist_1_hasAuditStatus = computed(() => {
  return lc_lclist_1_listColumns.value.some(col => col.columnName === 'audit_status') || lc_lclist_1_columns.value.some(col => col.columnName === 'audit_status');
});

const lc_lclist_1_batchFields = computed(() => {
  return lc_lclist_1_listColumns.value.filter(col => {
    return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) && !['image-upload', 'upload'].includes(col.componentType);
  });
});
const lc_lclist_1_getBatchFieldCol = fieldName => {
  return lc_lclist_1_batchFields.value.find(c => c.columnName === fieldName) || {};
};

const lc_lclist_1_advancedSearchFields = computed(() => {
  return lc_lclist_1_queryColumns.value.filter(col => {
    return !['id', 'audit_status'].includes(col.columnName);
  });
});

const lc_lclist_1_queryColumns = ref([]);
const lc_lclist_1_listColumns = ref([]);
const lc_lclist_1_fieldOptions = reactive({});

const lc_lclist_1_normalizedRowButtons = computed(() => {
  if (!lc_lclist_1_prop_rowButtons.value) return ['view', 'edit', 'delete', 'submit', 'audit'];
  if (!Array.isArray(lc_lclist_1_prop_rowButtons.value)) return ['view', 'edit', 'delete', 'submit', 'audit'];
  return lc_lclist_1_prop_rowButtons.value.map(btn => {
    if (typeof btn === 'string') {
      return {
        type: btn,
        label: lc_lclist_1_getDefaultLabel(btn)
      };
    }
    return btn;
  });
});

const lc_lclist_1_normalizedToolbarButtons = computed(() => {
  if (!lc_lclist_1_prop_toolbarButtons.value) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
  if (!Array.isArray(lc_lclist_1_prop_toolbarButtons.value)) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
  return lc_lclist_1_prop_toolbarButtons.value.map(btn => {
    if (typeof btn === 'string') {
      return {
        type: btn,
        label: lc_lclist_1_getDefaultToolLabel(btn)
      };
    }
    return btn;
  });
});

const lc_lclist_1_getDefaultLabel = type => {
  const labels = {
    'view': '查看',
    'edit': '编辑',
    'delete': '删除',
    'submit': '提审',
    'audit': '审核'
  };
  return labels[type] || type;
};
const lc_lclist_1_getDefaultToolLabel = type => {
  const labels = {
    'add': '新增',
    'edit': '修改',
    'batchDelete': '批量删除',
    'batchSubmitReview': '批量提审',
    'batchAudit': '批量审核',
    'import': '导入',
    'export': '导出',
    'batchEdit': '批量修改',
    'copy': '复制'
  };
  return labels[type] || type;
};

const lc_lclist_1_getButtonTypes = normalizedButtons => {
  if (!Array.isArray(normalizedButtons)) return [];
  return normalizedButtons.map(btn => {
    if (typeof btn === 'object' && btn !== null) {
      return btn.type;
    }
    return btn;
  });
};

const lc_lclist_1_getButtonType = type => {
  const typeMap = {
    'view': 'primary',
    'edit': 'primary',
    'delete': 'danger',
    'submit': 'success',
    'audit': 'warning'
  };
  return typeMap[type] || 'primary';
};

const lc_lclist_1_getButtonIcon = type => {
  const iconMap = {
    'view': 'View',
    'edit': 'Edit',
    'delete': 'Delete',
    'submit': 'Promotion',
    'audit': 'Checked'
  };
  return iconMap[type] || 'View';
};

const lc_lclist_1_shouldShowRowButton = (type, row) => {
  if (type === 'view') return true;
  if (!lc_lclist_1_canOperate) return false;
  if (type === 'edit' || type === 'delete') {
    if (lc_lclist_1_hasAuditStatus.value && ['1', '2'].includes(row.audit_status)) {
      return false;
    }
    return true;
  }
  if (type === 'submit') {
    return lc_lclist_1_hasAuditStatus.value && (row.audit_status == '0' || !row.audit_status);
  }
  if (type === 'audit') {
    return lc_lclist_1_hasAuditStatus.value && row.audit_status == '1';
  }
  return true;
};

const lc_lclist_1_handleRowAction = (type, row) => {
  switch (type) {
    case 'view':
      lc_lclist_1_handleView(row);
      break;
    case 'edit':
      lc_lclist_1_handleEdit(row);
      break;
    case 'delete':
      lc_lclist_1_handleDelete(row);
      break;
    case 'submit':
      lc_lclist_1_handleSubmit(row);
      break;
    case 'audit':
      lc_lclist_1_handleAudit(row);
      break;
    default:
      ElMessage.info(`自定义操作: ${type}`);
  }
};

const lc_lclist_1_operationColumnWidth = computed(() => {
  const buttonCount = lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedRowButtons).length;
  if (lc_lclist_1_prop_layoutMode.value === 'compact') {
    return Math.max(70, buttonCount * 32 + 10);
  }
  return Math.max(120, buttonCount * 60 + 20);
});

const lc_lclist_1_canOperate = computed(() => {
  return !!(lc_lclist_1_prop_tableName.value || lc_lclist_1_prop_formPath.value);
});

const lc_lclist_1_handleTreeNodeClick = (nodeData) => {
  if (!nodeData) return;
  const treeValKey = lc_lclist_1_prop_treeProps.value?.value;
  const selectedVal = (treeValKey && treeValKey !== 'label' && nodeData[treeValKey] != null)
    ? nodeData[treeValKey]
    : (nodeData.id ?? nodeData.value);
  lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = selectedVal;
  lc_lclist_1_handleQuery();
}

const lc_lclist_1_loadTreeData = async () => {
  if (!lc_lclist_1_prop_showTree.value) return;
  const lc_lclist_1_treeSource = lc_lclist_1_prop_treeTableName.value || lc_lclist_1_prop_tableName.value;
  if (!lc_lclist_1_treeSource) return;
  try {
    let url = '';
    let params = {};
    let method = 'get';
    if (lc_lclist_1_treeSource === 'sys_dept') {
      url = '/system/user/deptTree';
    } else if (lc_lclist_1_treeSource.startsWith('api_')) {
      url = `/api/lc/data-service/${lc_lclist_1_treeSource}`;
      method = 'post';
    } else {
      url = '/system/categoryTree/tree';
      params = { categoryType: `${lc_lclist_1_treeSource}_${lc_lclist_1_prop_treeRelationField.value}` };
    }
    const res = await request({
      url,
      method,
      params: method === 'get' ? params : undefined,
      data: method === 'post' ? params : undefined
    });
    if (res.code === 200) {
      let data = res.data || res.rows || [];
      lc_lclist_1_treeData.value = Array.isArray(data) ? data : [data];
    }
  } catch (e) {
    console.error('获取左侧分类树数据失败:', e);
  }
};

const lc_lclist_1_getActionTableName = () => {
  if (lc_lclist_1_prop_tableName.value) return lc_lclist_1_prop_tableName.value;
  if (lc_lclist_1_prop_formPath.value) {
    const match = lc_lclist_1_prop_formPath.value.match(/\/dynamic\/([a-zA-Z0-9_]+)/);
    if (match && match[1]) return match[1];
    if (!lc_lclist_1_prop_formPath.value.includes('/')) return lc_lclist_1_prop_formPath.value;
  }
  return '';
};

const lc_lclist_1_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};

const lc_lclist_1_resolveFormPath = (mode, row = {}) => {
  let path = lc_lclist_1_prop_formPath.value;

  if (!path) {
    if (lc_lclist_1_customDetailRoutePath.value) {
      path = lc_lclist_1_customDetailRoutePath.value;
    } else if (lc_lclist_1_prop_tableName.value) {
      path = `/dynamic/${lc_lclist_1_prop_tableName.value}/form`;
    }
  }
  if (!path) return '';

  if (!path.includes('/')) {
    path = `/dynamic/${path}/form`;
  }

  let targetPath = path;
  if (targetPath.includes(':mode')) {
    targetPath = targetPath.replace(':mode', mode);
  }
  if (targetPath.includes(':id') && row.id) {
    targetPath = targetPath.replace(':id', row.id);
  }

  if (!targetPath.includes('?')) {
    if (mode === 'add') {
      targetPath += `?mode=${mode}`;
    } else if (row.id) {
      targetPath += `?id=${row.id}&mode=${mode}`;
    }
  }
  return targetPath;
};

const lc_lclist_1_openForm = (mode, row = {}) => {
  const path = lc_lclist_1_resolveFormPath(mode, row);
  if (!path) return;
  if (lc_lclist_1_prop_formOpenType.value === 'dialog') {
    const rendererPath = path.split('?')[0];
    lc_lclist_1_formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情';
    lc_lclist_1_formDialog.path = rendererPath;
    lc_lclist_1_formDialog.mode = mode;
    lc_lclist_1_formDialog.id = row.id || null;
    lc_lclist_1_formDialog.extraData = lc_lclist_1_prop_extraFormData.value || {};
    lc_lclist_1_formDialog.open = true;
  } else if (lc_lclist_1_prop_formOpenType.value === 'router') {
    lc_lclist_1_router.push(lc_lclist_1_getRoutePath(path));
  } else if (lc_lclist_1_prop_formOpenType.value === '_blank') {
    const resolved = lc_lclist_1_router.resolve(lc_lclist_1_getRoutePath(path));
    window.open(resolved.href, '_blank');
  }
};

const lc_lclist_1_handleFormSuccess = async recordId => {
  const ed = lc_lclist_1_formDialog.extraData || {};
  if (lc_lclist_1_formDialog.mode === 'add' && recordId && ed._relateMainTable && ed._relateMainId && ed._relateFieldName) {
    try {
      await request({
        url: '/lowCode/data/relations/bind',
        method: 'post',
        data: {
          mainTable: ed._relateMainTable,
          mainId: ed._relateMainId,
          fieldName: ed._relateFieldName,
          relateTable: lc_lclist_1_prop_tableName.value,
          relateIds: [recordId]
        }
      });
    } catch (e) {
      console.error('绑定反向关联失败:', e);
    }
  }
  lc_lclist_1_formDialog.open = false;
  lc_lclist_1_getList();
};

const lc_lclist_1_isOptionsField = col => {
  if (!col || !col.componentType) return false;
  if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
  return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
};

const lc_lclist_1_getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try {
      valArr = JSON.parse(value);
    } catch (e) {
      valArr = value;
    }
  }
  const resolve = val => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};

const lc_lclist_1_getImgPreviewUrl = val => {
  if (!val) return '';
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
  const firstFile = val.split(',')[0];
  return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
};

const lc_lclist_1_loadFieldOptions = async col => {
  if (col.options) {
    try {
      const parsed = JSON.parse(col.options);
      if (Array.isArray(parsed)) {
        lc_lclist_1_fieldOptions[col.columnName] = parsed;
        return;
      }
    } catch (e) {
      const opts = col.options.split(',').map(item => {
        const parts = item.split(':');
        return {
          id: parts[0],
          label: parts[1] || parts[0]
        };
      });
      lc_lclist_1_fieldOptions[col.columnName] = opts;
      return;
    }
  }
  const categoryTable = lc_lclist_1_getActionTableName() || 'dataService';
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: {
        categoryType: `${categoryTable}_${col.columnName}`
      }
    });
    if (res.code === 200 && res.data) {
      const rootChildren = res.data[0]?.children || res.data;
      lc_lclist_1_fieldOptions[col.columnName] = Array.isArray(rootChildren) ? rootChildren : [rootChildren];
    }
  } catch (e) {
    console.error(`列表加载字段 ${col.columnName} 下拉选项失败:`, e);
  }
};

const lc_lclist_1_loadMetadata = async () => {
  lc_lclist_1_loading.value = true;
  try {
    if (lc_lclist_1_prop_customColumns.value) {
      lc_lclist_1_listColumns.value = lc_lclist_1_prop_customColumns.value;
    }
    if (lc_lclist_1_prop_customQueryColumns.value) {
      lc_lclist_1_queryColumns.value = lc_lclist_1_prop_customQueryColumns.value;
    }

    if (lc_lclist_1_prop_serviceCode.value && (!lc_lclist_1_prop_customColumns.value || !lc_lclist_1_prop_customQueryColumns.value)) {
      const res = await request({
        url: `/api/lc/data-service/${lc_lclist_1_prop_serviceCode.value}/config`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        const config = res.data;

        if (!lc_lclist_1_prop_customQueryColumns.value && config.reqParamsJson) {
          try {
            const reqFields = JSON.parse(config.reqParamsJson);
            if (Array.isArray(reqFields)) {
              lc_lclist_1_queryColumns.value = reqFields.map(item => ({
                columnName: item.name,
                columnComment: item.desc || item.name,
                componentType: lc_lclist_1_mapTypeToComponent(item.type),
                options: item.options
              }));
            }
          } catch (e) {
            console.error("解析请求参数定义 JSON 失败:", e);
          }
        }

        if (!lc_lclist_1_prop_customColumns.value && config.resParamsJson) {
          try {
            const resFields = JSON.parse(config.resParamsJson);
            if (Array.isArray(resFields)) {
              lc_lclist_1_listColumns.value = resFields.map(item => ({
                columnName: item.name,
                columnComment: item.desc || item.name,
                componentType: lc_lclist_1_mapTypeToComponent(item.type),
                options: item.options
              }));
            }
          } catch (e) {
            console.error("解析响应参数定义 JSON 失败:", e);
          }
        }
      }
    }
    else if (lc_lclist_1_prop_tableName.value && !lc_lclist_1_prop_serviceCode.value) {
      const columnsData = (lc_lcrelateformlist_1_activeField.value?.subColumns || []);
      if (columnsData) {
        lc_lclist_1_columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
        if (!lc_lclist_1_prop_customQueryColumns.value) {
          lc_lclist_1_queryColumns.value = lc_lclist_1_columns.value.filter(col => col.isQuery === 1);
        }
        if (!lc_lclist_1_prop_customColumns.value) {
          lc_lclist_1_listColumns.value = lc_lclist_1_columns.value.filter(col => col.isList === 1);
        }
      }
    }

    lc_lclist_1_queryColumns.value.forEach(col => {
      if (lc_lclist_1_queryParams[col.columnName] === undefined) {
        lc_lclist_1_queryParams[col.columnName] = '';
      }
    });

    if (lc_lclist_1_prop_showTree.value && lc_lclist_1_prop_treeRelationField.value && lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] === undefined) {
      lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = '';
    }

    for (const col of lc_lclist_1_listColumns.value) {
      if (lc_lclist_1_isOptionsField(col)) {
        await lc_lclist_1_loadFieldOptions(col);
      }
    }
    for (const col of lc_lclist_1_queryColumns.value) {
      if (lc_lclist_1_isOptionsField(col) && !lc_lclist_1_fieldOptions[col.columnName]) {
        await lc_lclist_1_loadFieldOptions(col);
      }
    }

    lc_lclist_1_advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        lc_lclist_1_advancedParams[col.columnName + '_range'] = [];
      } else {
        lc_lclist_1_advancedParams[col.columnName] = '';
      }
    });
    if (lc_lclist_1_hasAuditStatus.value) {
      lc_lclist_1_advancedParams.audit_status = '';
    }
  } catch (e) {
    console.error('获取列表配置元数据失败:', e);
  } finally {
    lc_lclist_1_loading.value = false;
  }
};

const lc_lclist_1_getList = async () => {
  lc_lclist_1_loading.value = true;
  try {
    const searchParams = {
      ...lc_lclist_1_queryParams,
      ...lc_lclist_1_prop_defaultQueryParams.value
    };

    if (lc_lclist_1_prop_serviceCode.value) {
      const payload = {
        page: lc_lclist_1_queryParams.pageNum,
        perPage: lc_lclist_1_queryParams.pageSize,
        ...searchParams
      };
      const res = await request({
        url: `/api/lc/data-service/${lc_lclist_1_prop_serviceCode.value}`,
        method: 'post',
        data: payload
      });
      if (res.code === 200) {
        const rows = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
        lc_lclist_1_dataList.value = rows;
        lc_lclist_1_total.value = res.total || res.data && res.data.total || (Array.isArray(res.data) ? res.data.length : 0) || 0;

        if (lc_lclist_1_listColumns.value.length === 0 && rows.length > 0) {
          const firstRow = rows[0];
          lc_lclist_1_listColumns.value = Object.keys(firstRow).filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key)).map(key => ({
            columnName: key,
            columnComment: lc_lclist_1_prop_labelsMap.value[key] || key,
            componentType: 'text'
          }));
        }
      }
    }
    else if (lc_lclist_1_prop_tableName.value) {
      const res = await request({
        url: `/lowCode/data/${lc_lclist_1_prop_tableName.value}/list`,
        method: 'get',
        params: searchParams
      });
      if (res.code === 200) {
        lc_lclist_1_dataList.value = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
        lc_lclist_1_total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || res.data && res.data.total || 0;
      }
    }
  } catch (e) {
    console.error('获取列表数据失败:', e);
  } finally {
    lc_lclist_1_loading.value = false;
  }
};

const lc_lclist_1_handleSelectionChange = selection => {
  lc_lclist_1_selectedRows.value = selection;
};

const lc_lclist_1_isSelected = row => {
  return lc_lclist_1_selectedRows.value.some(item => item.id === row.id);
};

const lc_lclist_1_handleCardClick = row => {
  const index = lc_lclist_1_selectedRows.value.findIndex(item => item.id === row.id);
  if (index !== -1) {
    lc_lclist_1_selectedRows.value.splice(index, 1);
  } else {
    lc_lclist_1_selectedRows.value.push(row);
  }
};

const lc_lclist_1_handleRowClick = (row) => {
  lc_lclist_1_handleView(row);
};

const lc_lclist_1_handleQuery = () => {
  lc_lclist_1_queryParams.pageNum = 1;
  lc_lclist_1_getList();
};

const lc_lclist_1_resetQuery = () => {
  lc_lclist_1_queryColumns.value.forEach(col => {
    delete lc_lclist_1_queryParams[col.columnName];
  });
  if (lc_lclist_1_prop_showTree.value && lc_lclist_1_prop_treeRelationField.value) {
    delete lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value];
    if (lc_lclist_1_treeRef.value) {
      lc_lclist_1_treeRef.value.setCurrentKey(null);
    }
  }
  lc_lclist_1_handleAdvancedReset();
  lc_lclist_1_queryParams.pageNum = 1;
  lc_lclist_1_getList();
};

const lc_lclist_1_handleAdd = () => lc_lclist_1_openForm('add');
const lc_lclist_1_handleView = row => lc_lclist_1_openForm('view', row);
const lc_lclist_1_handleEdit = row => lc_lclist_1_openForm('edit', row);
const lc_lclist_1_handleCopy = row => lc_lclist_1_openForm('copy', row);
const lc_lclist_1_handleToolbarCopy = () => {
  if (lc_lclist_1_selectedRows.value.length === 1) {
    lc_lclist_1_handleCopy(lc_lclist_1_selectedRows.value[0]);
  }
};

const lc_lclist_1_handleDelete = async row => {
  const actionTable = lc_lclist_1_getActionTableName();
  if (!row.id || !actionTable) return;
  try {
    await ElMessageBox.confirm('确认删除该记录吗？此操作不可逆。', '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/${actionTable}/${row.id}`,
      method: 'delete'
    });
    if (res.code === 200) {
      ElMessage.success('删除成功');
      lc_lclist_1_getList();
    }
  } catch (e) {
    if (e !== 'cancel') console.error('删除单条数据失败:', e);
  }
};

const lc_lclist_1_handleBatchDelete = async () => {
  const actionTable = lc_lclist_1_getActionTableName();
  if (lc_lclist_1_selectedRows.value.length === 0 || !actionTable) return;
  const ids = lc_lclist_1_selectedRows.value.map(row => row.id).filter(Boolean);
  try {
    await ElMessageBox.confirm(`确认批量删除选中的 ${ids.length} 条数据吗？`, '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: `/lowCode/data/${actionTable}/batchDelete`,
      method: 'post',
      data: ids
    });
    if (res.code === 200) {
      ElMessage.success('批量删除成功');
      lc_lclist_1_selectedRows.value = [];
      lc_lclist_1_getList();
    }
  } catch (e) {
    if (e !== 'cancel') console.error('批量删除异常:', e);
  }
};

const lc_lclist_1_handleExport = () => {
  const actionTable = lc_lclist_1_getActionTableName();
  if (!actionTable) return;
  const searchParams = {
    ...lc_lclist_1_queryParams,
    ...(lc_lclist_1_prop_defaultQueryParams.value || {})
  };
  download(`/lowCode/data/${actionTable}/export`, searchParams, `列表_${Date.now()}.xlsx`, {
    method: 'get'
  });
};

const lc_lclist_1_loadCustomDetailPage = async () => {
  const tableName = lc_lclist_1_getActionTableName();
  if (!tableName) return;
  try {
    const res = await getCustomDetailPage({
      tableName,
      terminalType: 'pc'
    });
    if (res.code === 200 && res.data) {
      lc_lclist_1_customDetailRoutePath.value = res.data;
    }
  } catch (e) {
    console.error('获取自定义详情页配置失败:', e);
  }
};
onMounted(async () => {
  await lc_lclist_1_loadMetadata();
  await lc_lclist_1_loadTreeData();
  await lc_lclist_1_getList();
  await lc_lclist_1_loadCustomDetailPage();
});

watch(() => lc_lclist_1_prop_defaultQueryParams.value, () => {
  lc_lclist_1_handleQuery();
}, {
  deep: true
});
watch(() => lc_lclist_1_prop_showSearch.value, val => {
  lc_lclist_1_showSearch.value = val;
});
watch(() => lc_lclist_1_prop_pageSize.value, val => {
  lc_lclist_1_queryParams.pageSize = val || 10;
  lc_lclist_1_handleQuery();
});

const lc_lclist_1_importUploadUrl = computed(() => {
  const table = lc_lclist_1_getActionTableName();
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
  return baseUrl + `/lowCode/data/${table}/import`;
});
const lc_lclist_1_handleImport = () => {
  lc_lclist_1_importFile.value = null;
  lc_lclist_1_uploadRef.value?.clearFiles?.();
  lc_lclist_1_importDialogVisible.value = true;
};
const lc_lclist_1_downloadTemplate = () => {
  const table = lc_lclist_1_getActionTableName();
  if (!table) return;
  download(`/lowCode/data/${table}/importTemplate`, {}, `导入模板_${Date.now()}.xlsx`, {
    method: 'get'
  });
};
const lc_lclist_1_handleImportFileChange = file => {
  lc_lclist_1_importFile.value = file.raw;
};
const lc_lclist_1_handleImportSubmit = async () => {
  if (!lc_lclist_1_importFile.value) {
    ElMessage.warning('请选择要导入的文件');
    return;
  }
  lc_lclist_1_importLoading.value = true;
  try {
    const table = lc_lclist_1_getActionTableName();
    const formData = new FormData();
    formData.append('file', lc_lclist_1_importFile.value);
    const res = await request({
      url: `/lowCode/data/${table}/import`,
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    });
    if (res.code === 200) {
      ElMessage.success('数据导入成功');
      lc_lclist_1_importDialogVisible.value = false;
      lc_lclist_1_getList();
    } else {
      ElMessage.error(res.msg || '数据导入失败');
    }
  } catch (e) {
    console.error('导入数据出错:', e);
    ElMessage.error('导入失败');
  } finally {
    lc_lclist_1_importLoading.value = false;
  }
};

const lc_lclist_1_handleBatchSubmit = async () => {
  if (!lc_lclist_1_batchForm.field) {
    ElMessage.warning('请选择要批量修改的字段');
    return;
  }
  if (lc_lclist_1_batchForm.value === undefined || lc_lclist_1_batchForm.value === '') {
    ElMessage.warning('请输入新值');
    return;
  }
  let targetIds = [];
  if (lc_lclist_1_batchForm.scope === 'selected') {
    targetIds = lc_lclist_1_selectedRows.value.map(row => row.id).filter(Boolean);
    if (targetIds.length === 0) {
      ElMessage.warning('请先选择要修改的数据行');
      return;
    }
  } else {
    targetIds = lc_lclist_1_dataList.value.map(row => row.id).filter(Boolean);
    if (targetIds.length === 0) {
      ElMessage.warning('当前列表无数据');
      return;
    }
  }
  lc_lclist_1_batchSubmitting.value = true;
  try {
    const table = lc_lclist_1_getActionTableName();
    const payload = targetIds.map(id => ({
      id,
      [lc_lclist_1_batchForm.field]: lc_lclist_1_batchForm.value
    }));
    const res = await request({
      url: `/lowCode/data/${table}/batch`,
      method: 'put',
      data: payload
    });
    if (res.code === 200) {
      ElMessage.success('批量更新成功');
      lc_lclist_1_showBatchDialog.value = false;
      lc_lclist_1_getList();
    } else {
      ElMessage.error(res.msg || '批量更新失败');
    }
  } catch (e) {
    console.error('批量修改发生异常:', e);
  } finally {
    lc_lclist_1_batchSubmitting.value = false;
  }
};

const lc_lclist_1_getModelId = async () => {
  const table = lc_lclist_1_getActionTableName();
  if (!table) return null;
  try {
    const res = await request({
      url: `/lowCode/model/table/info/${table}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      return res.data.id;
    }
  } catch (e) {
    console.error('获取模型信息失败:', e);
  }
  return null;
};
const lc_lclist_1_showBatchFlowResult = (res, actionLabel) => {
  if (res.code !== 200) {
    ElMessage.error(res.msg || `${actionLabel}失败`);
    return;
  }
  const result = res.data || {};
  const successCount = result.successCount || 0;
  const failCount = result.failCount || 0;
  if (failCount > 0) {
    ElMessage.warning(`${actionLabel}完成：成功 ${successCount} 条，失败 ${failCount} 条`);
  } else {
    ElMessage.success(`${actionLabel}成功，共 ${successCount} 条`);
  }
  lc_lclist_1_getList();
};
const lc_lclist_1_handleSubmit = async row => {
  try {
    await ElMessageBox.confirm('确认提交审核吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const modelId = await lc_lclist_1_getModelId();
    if (!modelId) {
      ElMessage.error('无法获取该低代码模块的模型ID，无法提审');
      return;
    }
    const res = await request({
      url: '/api/lc/flow/submit',
      method: 'post',
      data: {
        modelId,
        recordId: row.id
      }
    });
    if (res.code === 200) {
      ElMessage.success('提交审核成功');
      lc_lclist_1_getList();
    } else {
      ElMessage.error(res.msg || '提交审核失败');
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e);
  }
};
const lc_lclist_1_handleAudit = row => {
  lc_lclist_1_openForm('audit', row);
};
const lc_lclist_1_handleBatchSubmitReview = async () => {
  const rows = lc_lclist_1_selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
  if (rows.length === 0) {
    ElMessage.warning('请勾选处于"待提交"状态的数据');
    return;
  }
  try {
    await ElMessageBox.confirm(`确认批量提交这 ${rows.length} 条数据进行审核吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const modelId = await lc_lclist_1_getModelId();
    if (!modelId) {
      ElMessage.error('获取模型ID失败');
      return;
    }
    const res = await request({
      url: '/api/lc/flow/batchSubmit',
      method: 'post',
      data: {
        modelId,
        recordIds: rows.map(r => r.id)
      }
    });
    lc_lclist_1_showBatchFlowResult(res, '批量提审');
  } catch (e) {
    if (e !== 'cancel') console.error(e);
  }
};
const lc_lclist_1_handleBatchAudit = async () => {
  const rows = lc_lclist_1_selectedRows.value.filter(row => row.audit_status == '1');
  if (rows.length === 0) {
    ElMessage.warning('请勾选处于"审核中"状态的数据');
    return;
  }
  try {
    const modelId = await lc_lclist_1_getModelId();
    if (!modelId) {
      ElMessage.error('获取模型ID失败');
      return;
    }
    const todoRes = await request({
      url: '/flow/execute/toDoPage',
      method: 'get',
      params: {
        pageNum: 1,
        pageSize: 999
      }
    });
    const todoList = todoRes.rows || [];
    const businessIdSet = new Set(rows.map(row => `${modelId}:${row.id}`));
    const taskMap = new Map();
    todoList.forEach(task => {
      if (task.businessId && businessIdSet.has(task.businessId)) {
        taskMap.set(task.businessId, task.id);
      }
    });
    const paramsList = [];
    const missingIds = [];
    rows.forEach(row => {
      const businessId = `${modelId}:${row.id}`;
      const taskId = taskMap.get(businessId);
      if (taskId) {
        paramsList.push({
          modelId,
          recordId: row.id,
          taskId,
          message: '同意',
          data: {}
        });
      } else {
        missingIds.push(row.id);
      }
    });
    if (paramsList.length === 0) {
      ElMessage.warning('未找到对应的待审批任务，请确认您是否拥有该节点的审批权限');
      return;
    }
    const confirmMsg = missingIds.length > 0 ? `共勾选 ${rows.length} 条，可办理 ${paramsList.length} 条（有 ${missingIds.length} 条无待办任务将被跳过），确认批量审核通过吗？` : `确认批量审核通过这 ${paramsList.length} 条数据吗？`;
    await ElMessageBox.confirm(confirmMsg, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await request({
      url: '/api/lc/flow/batchApprove',
      method: 'post',
      data: paramsList
    });
    lc_lclist_1_showBatchFlowResult(res, '批量审核');
  } catch (e) {
    if (e !== 'cancel') {
      console.error(e);
      ElMessage.error('获取待办任务失败或批量审核失败');
    }
  }
};

const lc_lclist_1_handleAdvancedQuery = () => {
  lc_lclist_1_advancedSearchFields.value.forEach(col => {
    const rangeVal = lc_lclist_1_advancedParams[col.columnName + '_range'];
    if ((col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) && Array.isArray(rangeVal) && rangeVal.length === 2) {
      lc_lclist_1_queryParams[col.columnName] = `${rangeVal[0]},${rangeVal[1]}`;
    } else if (lc_lclist_1_advancedParams[col.columnName] !== undefined && lc_lclist_1_advancedParams[col.columnName] !== '') {
      lc_lclist_1_queryParams[col.columnName] = lc_lclist_1_advancedParams[col.columnName];
    } else {
      lc_lclist_1_queryParams[col.columnName] = '';
    }
  });
  if (lc_lclist_1_hasAuditStatus.value) {
    if (lc_lclist_1_advancedParams.audit_status !== undefined && lc_lclist_1_advancedParams.audit_status !== '') {
      lc_lclist_1_queryParams.audit_status = lc_lclist_1_advancedParams.audit_status;
    } else {
      lc_lclist_1_queryParams.audit_status = '';
    }
  }
  lc_lclist_1_showAdvancedQuery.value = false;
  lc_lclist_1_queryParams.pageNum = 1;
  lc_lclist_1_getList();
};
const lc_lclist_1_handleAdvancedReset = () => {
  lc_lclist_1_advancedSearchFields.value.forEach(col => {
    if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
      lc_lclist_1_advancedParams[col.columnName + '_range'] = [];
    } else {
      lc_lclist_1_advancedParams[col.columnName] = '';
    }
    delete lc_lclist_1_queryParams[col.columnName];
  });
  if (lc_lclist_1_hasAuditStatus.value) {
    lc_lclist_1_advancedParams.audit_status = '';
    delete lc_lclist_1_queryParams.audit_status;
  }
};

</script>

<style scoped>

.workbench-root {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
}

.header-bar {
  height: 80px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  padding: 0 20px;
  flex-shrink: 0;
}

.header-left {
  flex: 1;
  overflow: hidden;
}

.header-left :deep(.el-descriptions) {
  --el-descriptions-item-bordered-label-background: #fafafa;
}

.header-left :deep(.el-descriptions__body) {
  display: flex;
  flex-wrap: wrap;
}

.header-left :deep(.el-descriptions__table) {
  table-layout: auto;
}

.header-title {
  font-weight: 700;
  font-size: 14px;
  color: #303133;
}

.header-right {
  width: 120px;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  flex-shrink: 0;
}

.content-area {
  flex: 1;
  overflow: hidden;
  padding: 0;
}

/* --- 解包自 lc-lcbutton 类型 --- */
.lc_lcbutton-wrapper .lc-button {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

/* --- 解包自 lc-lcrelateformlist 类型 --- */
.lc_lcrelateformlist-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.lc_lcrelateformlist-wrapper > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}

.lc_lcrelateformlist-wrapper .lc-relate-form-list-container {
  flex: 1;
  width: 100%;
  min-height: 0;
  max-height: 100%;
  padding: 10px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

/* 高级选项卡样式 */
.lc_lcrelateformlist-wrapper .custom-tabs {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  max-height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.el-tabs--left,.lc_lcrelateformlist-wrapper  .custom-tabs.el-tabs--right {
  flex-direction: row;
}
.lc_lcrelateformlist-wrapper .custom-tabs {
  /**
   * 顶部 Tabs 数量过多时，避免标题被裁剪“消失”：
   * - top 模式启用横向滚动
   * - left/right 仍走下面的竖向滚动规则
   */
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap) {
  overflow-x: auto;
  overflow-y: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-scroll) {
  overflow: visible;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap::-webkit-scrollbar) {
  height: 4px;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap::-webkit-scrollbar-thumb) {
  background: #cbd5e1;
  border-radius: 2px;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header) {
  margin-bottom: 20px;
  border-bottom: 2px solid #e2e8f0;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item):hover {
  color: #3182ce;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item).is-active {
  color: #3182ce;
  font-weight: 600;
}

/* 左侧/右侧 Tab 布局 */
.lc_lcrelateformlist-wrapper .custom-tabs.is-left,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right {
  height: 100%;
  max-height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header) {
  margin-bottom: 0;
  margin-right: 20px;
  border-bottom: none;
  border-right: 2px solid #e2e8f0;
  height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-wrap) {
  height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll) {
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll)::-webkit-scrollbar,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll)::-webkit-scrollbar {
  width: 4px;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll)::-webkit-scrollbar-thumb,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll)::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 2px;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__content),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__content) {
  min-height: 300px;
}

/**
 * tabs 模式外层布局：
 * - top：导航在上、内容在下
 * - left/right：导航与内容左右并排，右侧内容区独立滚动
 * 避免 nav-only 拆分后内容落到下方，再被工作台 overflow:hidden 裁切。
 * 内层滚动由 .shared-relate-content 承担，勿对子组件强制 overflow:visible。
 */
.lc_lcrelateformlist-wrapper .relate-tabs-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left,.lc_lcrelateformlist-wrapper  .relate-tabs-layout.is-right {
  flex-direction: row;
  align-items: stretch;
}

/* 仅导航页签：隐藏空 pane 内容区，真实内容在 .shared-relate-content */
.lc_lcrelateformlist-wrapper .nav-only-tabs {
  flex: 0 0 auto;
  height: auto;
}
.lc_lcrelateformlist-wrapper .nav-only-tabs :deep(.el-tabs__content) {
  display: none;
  min-height: 0;
}
.lc_lcrelateformlist-wrapper .nav-only-tabs :deep(.el-tabs__header) {
  margin-bottom: 12px;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs,.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs {
  height: 100%;
  max-height: 100%;
  align-self: stretch;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__header),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
  height: 100%;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__nav-scroll),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__nav-scroll) {
  height: 100%;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__header) {
  margin-right: 0;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-right {
  flex-direction: row-reverse;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__header) {
  margin-left: 0;
}

/* 高级手风琴折叠面板样式 */
.lc_lcrelateformlist-wrapper .custom-collapse {
  border: none;
  background: transparent;
  flex: 1;
  height: 100%;
  min-height: 0;
  overflow-y: auto;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item) {
  margin-bottom: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #ffffff;
  overflow: visible;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.02);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item):hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item).is-active {
  border-color: #bee3f8;
  box-shadow: 0 4px 20px rgba(49, 130, 206, 0.05);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__header) {
  height: 52px;
  line-height: 52px;
  padding: 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: #2d3748;
  background: #f8fafc;
  border-bottom: 1px solid transparent;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__header).is-active {
  background: #f0f7ff;
  color: #2b6cb0;
  border-bottom: 1px solid #ebf8ff;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__wrap) {
  border-bottom: none;
  background: #ffffff;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__content) {
  padding: 16px;
}
.lc_lcrelateformlist-wrapper .custom-collapse .collapse-item-title {
  font-weight: 600;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-right :deep(.el-tabs__header) {
  margin-right: 0;
  margin-left: 20px;
  border-right: none;
  border-left: 2px solid #e2e8f0;
}

.lc_lcrelateformlist-wrapper .tab-content-pane {
  min-height: 150px;
}

.lc_lcrelateformlist-wrapper .shared-relate-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
}

/* compact 列表：由外层 .shared-relate-content 滚动 */
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-list-main),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-list-main) {
  flex: none;
  height: auto;
}
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-list-layout),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-list-layout) {
  height: auto;
}
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-tree-aside),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-tree-aside) {
  height: auto;
  max-height: 280px;
}

.lc_lcrelateformlist-wrapper .relate-single-form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.lc_lcrelateformlist-wrapper .relate-list-wrapper {
  border-radius: 8px;
  overflow: visible;
  border: 1px solid #e2e8f0;
  min-height: 0;
}

.lc_lcrelateformlist-wrapper .animate-fade-in {
  animation: lc_lcrelateformlist_fadeIn 0.4s ease-out;
}

@keyframes lc_lcrelateformlist_fadeIn {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
/* 按钮渐变系列 */
.lc_lcrelateformlist-wrapper .btn-gradient-primary {
  background: linear-gradient(90deg, #3182ce, #4299e1);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-primary:hover {
  background: linear-gradient(90deg, #2b6cb0, #3182ce);
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-primary:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-success {
  background: linear-gradient(90deg, #38a169, #48bb78);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-success:hover {
  background: linear-gradient(90deg, #2f855a, #38a169);
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-success:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-danger {
  background: linear-gradient(90deg, #e53e3e, #f56565);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-danger:hover {
  background: linear-gradient(90deg, #c53030, #e53e3e);
  box-shadow: 0 4px 12px rgba(229, 62, 62, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-danger:active {
  transform: translateY(0);
}

/* 自定义空状态 */
.lc_lcrelateformlist-wrapper .empty-wrapper {
  padding: 40px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 2px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.lc_lcrelateformlist-wrapper .custom-empty :deep(.el-empty__description) {
  font-size: 14px;
  color: #64748b;
  font-weight: 500;
}
.lc_lcrelateformlist-wrapper .custom-empty .empty-actions {
  display: flex;
  gap: 12px;
  margin-top: 15px;
}

/* 弹出表单弹窗 */
.lc_lcrelateformlist-wrapper .custom-form-dialog :deep(.el-dialog__header) {
  border-bottom: 1px solid #e2e8f0;
  padding-bottom: 15px;
  margin-right: 0;
}
.lc_lcrelateformlist-wrapper .custom-form-dialog .dialog-body-wrapper {
  padding: 10px 0;
}

.lc_lcrelateformlist-wrapper .pane-header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(135deg, #f0f7ff, #e6f0ff);
  border-radius: 8px;
  border-left: 4px solid #3182ce;
}
.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge {
  font-size: 13px;
  font-weight: 600;
  color: #2b6cb0;
  display: flex;
  align-items: center;
  gap: 6px;
}
.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge .badge-icon {
  font-size: 16px;
}

.lc_lcrelateformlist-wrapper .form-container-card {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.015);
}

.lc_lcrelateformlist-wrapper .tab-label-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.lc_lcrelateformlist-wrapper .tab-label-content .tab-icon {
  font-size: 16px;
  margin-top: 1px;
}

.lc_lcrelateformlist-wrapper .collapse-title-content {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.lc_lcrelateformlist-wrapper .collapse-title-content .collapse-icon {
  font-size: 16px;
  color: #3182ce;
}
/* 解包外层 wrapper 参与宿主 flex 高度链，避免 Tab 内容区空白 */
.lc_lcrelateformlist-wrapper {
  flex: 1;
  min-height: 0;
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lcrelateformlist-wrapper > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}

/* --- 解包自 lc-lcform 类型 --- */
/* 基础样式 */
.lc_lcform-wrapper .lc-form-wrapper {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.lc_lcform-wrapper .text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}

.lc_lcform-wrapper .editor-content-view {
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 12px;
  min-height: 150px;
  background: var(--el-fill-color-blank);
  width: 100%;
}

.lc_lcform-wrapper .audit-panel-area {
  margin-top: 30px;
  background: var(--el-fill-color-light);
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed var(--el-border-color);
}

.lc_lcform-wrapper .audit-record-area {
  margin-top: 30px;
}

.lc_lcform-wrapper .audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 15px;
}

.lc_lcform-wrapper .form-footer-actions {
  margin-top: 30px;
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  border-top: 1px solid var(--el-border-color-light);
  padding-top: 20px;
}

/* 紧凑模式样式 */
.lc_lcform-wrapper .layout-compact.lc-form-wrapper {
  padding: 6px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-form-item) {
  margin-bottom: 14px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-form-item__label) {
  font-size: 13px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-button) {
  padding: 7px 12px;
  font-size: 13px;
}

.lc_lcform-wrapper .layout-compact .audit-panel-area {
  margin-top: 20px;
  padding: 14px;
}

.lc_lcform-wrapper .layout-compact .audit-record-area {
  margin-top: 20px;
}

.lc_lcform-wrapper .layout-compact .audit-actions {
  gap: 8px;
  margin-top: 10px;
}

.lc_lcform-wrapper .layout-compact .form-footer-actions {
  margin-top: 20px;
  gap: 10px;
  padding-top: 14px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-row) {
  margin: 0 -8px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-col) {
  padding: 0 8px;
}

/* --- 解包自 lc-lclist 类型 --- */
/* ========== 基础样式 ========== */
.lc_lclist-wrapper .lc-list-container {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.lc_lclist-wrapper .lc-list-layout {
  display: flex;
  width: 100%;
  gap: 20px;
  position: relative;
}

.lc_lclist-wrapper .lc-tree-aside {
  width: 240px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  position: relative;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  flex-shrink: 0;
}

.lc_lclist-wrapper .lc-tree-aside.is-collapsed {
  width: 0;
  padding: 0;
  border: none;
  overflow: hidden;
}

.lc_lclist-wrapper .tree-aside-header {
  margin-bottom: 12px;
}

.lc_lclist-wrapper .tree-aside-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: block;
  margin-bottom: 8px;
}

.lc_lclist-wrapper .tree-search-input {
  width: 100%;
}

.lc_lclist-wrapper .tree-aside-body {
  flex: 1;
  overflow: hidden;
  margin-top: 10px;
}

.lc_lclist-wrapper .lc-tree-component {
  background: transparent;
}

.lc_lclist-wrapper .tree-toggle-handle {
  position: absolute;
  top: 50%;
  left: 228px;
  transform: translateY(-50%);
  width: 24px;
  height: 48px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-left: none;
  border-radius: 0 8px 8px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 10;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  color: var(--el-text-color-secondary);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.lc_lclist-wrapper .tree-toggle-handle.is-collapsed {
  left: -10px;
  border-left: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.lc_lclist-wrapper .tree-toggle-handle:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.lc_lclist-wrapper .lc-list-main {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

/* 紧凑模式：嵌入 lc-relate-form-list 等窄容器，高度随内容撑开，由外层滚动 */
.lc_lclist-wrapper .layout-compact .lc-list-main {
  flex: none;
  height: auto;
  overflow: visible;
}

.lc_lclist-wrapper .layout-compact .lc-tree-aside {
  height: auto;
  max-height: 280px;
}

.lc_lclist-wrapper .query-form {
  background: var(--el-fill-color-blank);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 18px 18px 0;
  margin-bottom: 15px;
}

.lc_lclist-wrapper :deep(.query-form .el-form-item) {
  margin-right: 18px;
  margin-bottom: 18px;
}

.lc_lclist-wrapper :deep(.query-form .el-form-item__label) {
  white-space: nowrap;
}

.lc_lclist-wrapper :deep(.query-form .el-input),.lc_lclist-wrapper 
:deep(.query-form .el-select),.lc_lclist-wrapper 
:deep(.query-form .el-cascader),.lc_lclist-wrapper 
:deep(.query-form .el-date-picker) {
  width: 180px;
}

.lc_lclist-wrapper .data-view-wrapper {
  overflow-x: auto;
}

.lc_lclist-wrapper :deep(.el-table th),.lc_lclist-wrapper 
:deep(.el-table td) {
  white-space: nowrap;
}

.lc_lclist-wrapper .table-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 15px;
}

.lc_lclist-wrapper .toolbar-left-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.lc_lclist-wrapper .lc-card-item {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  cursor: pointer;
  transition: all 0.3s ease;
}

.lc_lclist-wrapper .lc-card-item.card-selected {
  border: 2px solid var(--el-color-primary);
  box-shadow: 0 4px 12px rgba(64, 128, 255, 0.2);
}

.lc_lclist-wrapper .lc-card-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* ========== 标准模式 (layout-standard) ========== */
.lc_lclist-wrapper .layout-standard .lc-list-container {
  /* 标准模式：无特殊限制 */
}

/* ========== 紧凑模式 (layout-compact) - 适用于狭窄区域 ========== */
.lc_lclist-wrapper .layout-compact .lc-list-container {
  padding: 6px;
}

.lc_lclist-wrapper .layout-compact .lc-list-layout {
  gap: 10px;
}

.lc_lclist-wrapper .layout-compact .lc-tree-aside {
  width: 180px;
  padding: 10px;
}

.lc_lclist-wrapper .layout-compact .tree-toggle-handle {
  left: 168px;
}

.lc_lclist-wrapper .layout-compact .query-form {
  padding: 10px 10px 0;
  margin-bottom: 10px;
}

.lc_lclist-wrapper .layout-compact :deep(.query-form .el-form-item) {
  margin-right: 10px;
  margin-bottom: 10px;
}

.lc_lclist-wrapper .layout-compact :deep(.query-form .el-input),.lc_lclist-wrapper 
.layout-compact :deep(.query-form .el-select),.lc_lclist-wrapper 
.layout-compact :deep(.query-form .el-cascader),.lc_lclist-wrapper 
.layout-compact :deep(.query-form .el-date-picker) {
  width: 120px;
}

.lc_lclist-wrapper .layout-compact .table-toolbar {
  margin-bottom: 10px;
  gap: 6px;
}

.lc_lclist-wrapper .layout-compact .toolbar-left-actions {
  gap: 6px;
}

.lc_lclist-wrapper .layout-compact :deep(.el-button) {
  padding: 7px 12px;
  font-size: 13px;
}

.lc_lclist-wrapper .layout-compact :deep(.el-table) {
  font-size: 13px;
}

.lc_lclist-wrapper .layout-compact :deep(.el-table th),.lc_lclist-wrapper 
.layout-compact :deep(.el-table td) {
  padding: 8px 0;
}

.lc_lclist-wrapper .layout-compact :deep(.el-pagination) {
  padding: 8px 5px;
}

.lc_lclist-wrapper :deep(.lc-form-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
}

.lc_lclist-wrapper :deep(.lc-form-dialog .el-dialog__body) {
  flex: 1;
  overflow-y: auto;
}

/* 解包外层 wrapper 透传宿主固定高度，避免分页被裁切 */
.lc_lclist-wrapper {
  width: 100%;
  min-height: 0;
  box-sizing: border-box;
}
.lc_lclist-wrapper:has(> .lc-list-container.layout-standard) {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lclist-wrapper:has(> .lc-list-container.layout-standard) > .lc-list-container {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lclist-wrapper > .lc-list-container.layout-standard > .lc-list-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
}
.lc_lclist-wrapper .layout-standard > .lc-list-layout > .lc-list-main {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
  overflow: hidden;
}
.lc_lclist-wrapper .layout-standard .data-view-wrapper {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

</style>