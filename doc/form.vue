<template>



<div class="report-workbench-page">
    <!-- 业务区域：报送基本信息栏 -->
    <!-- NATIVE_BLOCK: header_bar -->
    <div class="zone-header_bar">
      <div class="header-info-grid">
        <el-descriptions :column="4" border size="small" class="compact-descriptions">
          <el-descriptions-item label="报送名称">
            <span class="info-title">{{ headerInfo.title || '--' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="报送年度">{{ headerInfo.reportyear || '--' }}</el-descriptions-item>
          <el-descriptions-item label="报送类型">{{ headerInfo.infotype || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机构名称">{{ headerInfo.jgmc || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机构代码">{{ headerInfo.orgcode || '--' }}</el-descriptions-item>
          <el-descriptions-item label="提交状态">
            <el-tag :type="headerInfo.submit_time ? 'success' : 'info'" size="small">
              {{ headerInfo.submit_time ? '已提交' : '未提交' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="修改时间">{{ headerInfo.modifydate || '--' }}</el-descriptions-item>
          <el-descriptions-item label="报送进度">
            <span class="progress-text">已填模块 --/--</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
      <div class="header-actions">
        <!-- 业务区域：导出按钮 -->
        <!-- LC_BLOCK: header_bar -->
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

    <!-- 业务区域：模块编辑区 -->
    <!-- BLOCK: module_edit_area -->
    <div class="zone-module_edit_area">
      <!-- 业务区域：模块内容区域 -->
      <!-- LC_BLOCK: module_content -->
      <div ref="lc_lcrelateformlist_1" class="lc_lcrelateformlist-wrapper lc_lcrelateformlist_1-wrapper">
<!-- 解包自 lc-relate-form-list 实例 1 -->
<!-- LC_BLOCK: lc_lcrelateformlist_1 -->

<div class="lc-relate-form-list-container" :class="{ 'is-nav-top': lc_lcrelateformlist_1_useTopNav }" v-loading="lc_lcrelateformlist_1_loading">
    <div v-if="lc_lcrelateformlist_1_fieldConfigs.length > 0" class="relate-split-layout" :class="{ 'is-nav-top': lc_lcrelateformlist_1_useTopNav }">
      <!-- 嵌套/顶部：横向分组菜单；点击分组展开并切到该组首个模块 -->
      <aside v-if="lc_lcrelateformlist_1_useTopNav" class="relate-nav-panel relate-nav-panel--top">
        <el-menu v-if="lc_lcrelateformlist_1_activeTab"
          :key="`top-menu-${lc_lcrelateformlist_1_currentMainId || 'new'}-${lc_lcrelateformlist_1_fieldConfigs.length}`"
          class="relate-top-menu"
          mode="horizontal"
          menu-trigger="click"
          :ellipsis="false"
          :default-active="lc_lcrelateformlist_1_activeTab"
          @select="lc_lcrelateformlist_1_selectNavField"
          @open="lc_lcrelateformlist_1_onTopNavGroupOpen"
        >
          <el-sub-menu v-for="group in lc_lcrelateformlist_1_navGroups" :key="group.key" :index="group.key">
            <template #title>
              <el-icon class="relate-top-menu-icon"><component :is="lc_lcrelateformlist_1_getGroupIcon(group)" /></el-icon>
              <span>{{ group.label }}</span>
            </template>
            <el-menu-item
              v-for="field in group.fields"
              :key="field.columnName"
              :index="field.columnName"
              @click="lc_lcrelateformlist_1_selectNavField(field.columnName)"
            >
              <el-icon class="relate-top-menu-icon"><component :is="lc_lcrelateformlist_1_getFieldIcon(field)" /></el-icon>
              <span>{{ lc_lcrelateformlist_1_getFieldLabel(field) }}</span>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
      </aside>

      <!-- 顶层：左侧分组导航 -->
      <aside v-else class="relate-nav-panel">
        <div class="relate-nav-header">模块导航</div>
        <div class="relate-nav-scroll">
          <div v-for="group in lc_lcrelateformlist_1_navGroups" :key="group.key" class="relate-nav-group">
            <div
              class="relate-nav-group-title"
              :class="{ 'is-expanded': lc_lcrelateformlist_1_isGroupExpanded(group.key) }"
              @click="lc_lcrelateformlist_1_toggleNavGroup(group.key)"
            >
              <el-icon class="relate-nav-group-icon"><component :is="lc_lcrelateformlist_1_getGroupIcon(group)" /></el-icon>
              <span class="relate-nav-group-label">{{ group.label }}</span>
              <el-icon class="relate-nav-group-arrow"><ArrowDown /></el-icon>
            </div>
            <div v-show="lc_lcrelateformlist_1_isGroupExpanded(group.key)" class="relate-nav-group-body">
              <div
                v-for="field in group.fields"
                :key="field.columnName"
                class="relate-nav-item"
                :class="{ 'is-active': lc_lcrelateformlist_1_activeTab === field.columnName }"
                @click="lc_lcrelateformlist_1_selectNavField(field.columnName)"
              >
                <div class="relate-nav-item-left">
                  <el-icon class="relate-nav-item-icon"><component :is="lc_lcrelateformlist_1_getFieldIcon(field)" /></el-icon>
                  <span class="relate-nav-item-text">{{ lc_lcrelateformlist_1_getFieldLabel(field) }}</span>
                </div>
                <div class="relate-nav-item-right">
                  <el-tag v-if="lc_lcrelateformlist_1_getModuleStatus(field.columnName) === 'saved'" type="success" size="small" effect="plain">已保存</el-tag>
                  <el-tag v-else type="info" size="small" effect="plain">未填写</el-tag>
                </div>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <section class="relate-content-panel">
        <div v-if="lc_lcrelateformlist_1_activeField" class="relate-content-header">
          <div class="relate-content-title-wrap">
            <span class="relate-content-eyebrow">当前模块</span>
            <h3 class="relate-content-title">{{ lc_lcrelateformlist_1_getFieldLabel(lc_lcrelateformlist_1_activeField) }}</h3>
          </div>
        </div>
        <div v-if="lc_lcrelateformlist_1_activeField" :key="lc_lcrelateformlist_1_activeTab" class="tab-content-pane shared-relate-content">
          <template v-if="lc_lcrelateformlist_1_isOneToOne(lc_lcrelateformlist_1_activeField)">
            <div class="relate-single-form-wrapper animate-fade-in">
              <div ref="lc_lcform_1" class="lc_lcform-wrapper lc_lcform_1-wrapper">
<!-- 解包自 lc-form 实例 1 -->
<!-- LC_BLOCK: lc_lcform_1 -->

<div ref="rootRef" class="lc-form-wrapper" :class="`layout-${lc_lcform_1.layoutMode}`" v-loading="lc_lcform_1.loading">
    <!-- 查看页 Tabs：基础信息 / 相关信息 / 审核记录 / 流程图 -->
    <template v-if="lc_lcform_1.showViewTabs">
      <el-tabs v-model="lc_lcform_1.viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form :ref="(el) => { lc_lcform_1.formRef = el }" :model="lc_lcform_1.form" :rules="lc_lcform_1.rules" label-width="160px" class="lc-table-form">
            <el-row :gutter="0">
              <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构业务类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择机构业务类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="是否为关基单位" prop="sfwgjcssdw">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sfwgjcssdw, lc_lcform_1.form.sfwgjcssdw) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.sfwgjcssdw" placeholder="请选择是否为关基单位" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.sfwgjcssdw || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="信创机构类型" prop="xcjglx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xcjglx, lc_lcform_1.form.xcjglx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xcjglx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xcjglx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="所属城市" prop="sscs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sscs }}</span></template><template v-else><city-select v-model="lc_lcform_1.form.sscs" placeholder="请选择所属城市" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构代码" prop="jgdm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jgdm }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jgdm" placeholder="请输入机构代码" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="运行状态" prop="yxzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.yxzt, lc_lcform_1.form.yxzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.yxzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.yxzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="信创状态" prop="xczt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xczt, lc_lcform_1.form.xczt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xczt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xczt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统功能范围" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入系统功能范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类名称" prop="zyflmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zyflmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zyflmc" placeholder="请输入资源分类名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择资源分类" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="产品类型" prop="cplx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.cplx, lc_lcform_1.form.cplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.cplx" placeholder="请选择产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.cplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="数量" prop="sl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sl" placeholder="请输入数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="操作类型" prop="czlx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.czlx, lc_lcform_1.form.czlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.czlx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.czlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信创软硬件采购预算总金额" prop="xcrjyjss">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcrjyjss" placeholder="请输入信创软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息软硬件采购预算总金额" prop="xxrjyjss">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxrjyjss" placeholder="请输入信息软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创软硬件预算占比" prop="jhxcryjzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxcryjzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jhxcryjzb" placeholder="请输入计划信创软硬件预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度信创投入预算" prop="ndztxxjsys">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ndztxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ndztxxjsys" placeholder="请输入信息技术年度信创投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度整体投入预算" prop="xcxxjsys">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxxjsys" placeholder="请输入信息技术年度整体投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创信息技术预算占比" prop="jhxcxxjszb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxcxxjszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jhxcxxjszb" placeholder="请输入计划信创信息技术预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjysgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjydgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxcjhgzxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjyxczb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgyjdgsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtyjsgdssl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywgxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务替代率" prop="hxywxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdl" placeholder="请输入核心业务替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="平台类型" prop="platform_type">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.platform_type, lc_lcform_1.form.platform_type) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.platform_type"><el-radio v-for="opt in lc_lcform_1.fieldOptions.platform_type || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jhxtgzzt, lc_lcform_1.form.jhxtgzzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jhxtgzzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jhxtgzzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jhjsfs, lc_lcform_1.form.jhjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jhjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jhjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptgnmk" placeholder="请输入基础通用平台功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能点" prop="ptgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptgnd" placeholder="请输入基础通用平台功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptjhnx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptjhnx" placeholder="请输入基础通用平台计划性能" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptzmsfa" placeholder="请输入基础通用平台桌面适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptllsfa" placeholder="请输入基础通用平台浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.dqxtzt, lc_lcform_1.form.dqxtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.dqxtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.dqxtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxjhsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxjsfs, lc_lcform_1.form.zhybhxjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxbsfs, lc_lcform_1.form.zhybhxbsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxbsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxbsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="本地化部署" prop="local_deploy">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.local_deploy, lc_lcform_1.form.local_deploy) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.local_deploy" placeholder="请选择本地化部署" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.local_deploy || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxybspt, lc_lcform_1.form.zhybhxybspt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxybspt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxybspt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cloud_deploy_version }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cloud_deploy_version" placeholder="请输入云部署版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="混合部署" prop="hybrid_deploy_app">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hybrid_deploy_app }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.hybrid_deploy_app" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxgnmk" placeholder="请输入综合/一般/核心系统功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxgnd" placeholder="请输入综合/一般/核心系统功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxxnzb }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxxnzb" placeholder="请输入综合/一般/核心系统性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxczswlzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxzmsfa" placeholder="请输入综合/一般/核心系统桌面终端适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxllsfa" placeholder="请输入综合/一般/核心系统浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云平台品牌" prop="yptppmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yptppmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.yptppmc" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度推进情况" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入综合办公系统本季度推进情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统单轨上线数" prop="office_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_qtr_single_online" placeholder="请输入综合办公系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统上线总数" prop="office_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_qtr_total_online" placeholder="请输入综合办公系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统单轨上线数" prop="zhbgxtdgsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgsxsbn" placeholder="请输入综合办公系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统上线总数" prop="zhbgxtsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtsxsbn" placeholder="请输入综合办公系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtdgsxlj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgsxlj" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtsxslj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtsxslj" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统截止本季度存量系统替代率" prop="office_stock_replace_rate">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_stock_replace_rate" placeholder="请输入综合办公系统截止本季度存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统单轨上线数" prop="general_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.general_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.general_qtr_single_online" placeholder="请输入一般业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统上线总数" prop="general_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.general_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.general_qtr_total_online" placeholder="请输入一般业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统单轨上线数" prop="ybxtdgsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdgsxsbn" placeholder="请输入一般业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统上线总数" prop="ybxtsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtsxsbn" placeholder="请输入一般业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybxtdgsxlj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdgsxlj" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybxtsxslj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtsxslj" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统当前存量系统替代率" prop="ybxtcltdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtcltdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtcltdl" placeholder="请输入一般业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统截止本季度，大型机/小型机下移情况" prop="ybxtdxjxyqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ybxtdxjxyqk" placeholder="请输入一般业务系统截止本季度，大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统模块/功能域拆分情况" prop="hxxtgncfqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtgncfqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtgncfqk" placeholder="请输入核心业务系统模块/功能域拆分情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统单轨上线数" prop="core_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_qtr_single_online" placeholder="请输入核心业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统上线总数" prop="core_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_qtr_total_online" placeholder="请输入核心业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统单轨上线数" prop="hxywxtbndxtdgsxs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtbndxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtbndxtdgsxs" placeholder="请输入核心业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统上线总数" prop="hxywxtbndxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtbndxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtbndxtsxzs" placeholder="请输入核心业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgsxs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtdgsxs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统当前存量系统替代率" prop="core_stock_replace_rate">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_stock_replace_rate" placeholder="请输入核心业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创硬件环境网络流量承载占比" prop="xcwlllczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcwlllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcwlllczzb" placeholder="请输入核心业务系统信创硬件环境网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库网络流量承载占比" prop="xcsjkllczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcsjkllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcsjkllczzb" placeholder="请输入核心业务系统信创数据库网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库集群实际业务流量承载占比" prop="xcsjkjqllcz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcsjkjqllcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcsjkjqllcz" placeholder="请输入核心业务系统信创数据库集群实际业务流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统业务模块单轨数量占比" prop="ywmkdgslzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ywmkdgslzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ywmkdgslzb" placeholder="请输入核心业务系统业务模块单轨数量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创软硬件环境独立承载总业务量占比" prop="xcrjyhdlcz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcrjyhdlcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcrjyhdlcz" placeholder="请输入核心业务系统信创软硬件环境独立承载总业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务总体完成情况，替代难度" prop="hxxtzqwctd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtzqwctd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtzqwctd" placeholder="请输入核心业务总体完成情况，替代难度" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统大型机/小型机下移情况" prop="hxxtdxjxyqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtdxjxyqk" placeholder="请输入核心业务系统大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况技术攻关需求及进展" prop="jsgjxqjjz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsgjxqjjz }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jsgjxqjjz" placeholder="请输入产业贡献情况技术攻关需求及进展" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况兼容适配" prop="jrsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jrsj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jrsj" placeholder="请输入产业贡献情况兼容适配" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况产品迭代" prop="cpdd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cpdd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.cpdd" placeholder="请输入产业贡献情况产品迭代" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况开源生态共享" prop="kystgx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kystgx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.kystgx" placeholder="请输入产业贡献情况开源生态共享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况人才培育" prop="rcpy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.rcpy }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.rcpy" placeholder="请输入产业贡献情况人才培育" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况合作共建" prop="hzgj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hzgj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hzgj" placeholder="请输入产业贡献情况合作共建" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况经验分享" prop="jyfx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jyfx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jyfx" placeholder="请输入产业贡献情况经验分享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他存在的困难和问题" prop="ckndwt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ckndwt }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ckndwt" placeholder="请输入其他存在的困难和问题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他对产业侧的需求和建议" prop="dcyxqxjyj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dcyxqxjyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.dcyxqxjyj" placeholder="请输入其他对产业侧的需求和建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="技术路线" prop="jsll">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jsll, lc_lcform_1.form.jsll) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jsll"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jsll || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统状态" prop="xtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xtzt, lc_lcform_1.form.xtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="是否单轨" prop="sfdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sfdg, lc_lcform_1.form.sfdg) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.sfdg"><el-radio v-for="opt in lc_lcform_1.fieldOptions.sfdg || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jcywllzb" placeholder="请输入承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.single_track_date }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.single_track_date" placeholder="请输入(预计) 单轨时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="使用人数占比" prop="syrszb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.syrszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.syrszb" placeholder="请输入使用人数占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题出现时间" prop="wtcxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wtcxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.wtcxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="应用场景" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题等级" prop="wtdj">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtdj, lc_lcform_1.form.wtdj) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.wtdj" :options="lc_lcform_1.fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="所属产品类型" prop="sscplx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sscplx, lc_lcform_1.form.sscplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.sscplx" placeholder="请选择所属产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.sscplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cpmxjxbb }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题描述" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入问题描述" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提出单位" prop="wtctdw">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtctdw, lc_lcform_1.form.wtctdw) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.wtctdw" :options="lc_lcform_1.fieldOptions.wtctdw || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题提出单位" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提交用户" prop="wttjyh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wttjyh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wttjyh" placeholder="请输入问题提交用户" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="联系方式" prop="lxfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.lxfs }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.lxfs" placeholder="请输入联系方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="责任主体" prop="zrzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zrzt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zrzt" placeholder="请输入责任主体" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类别" prop="wtlb">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtlb, lc_lcform_1.form.wtlb) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.wtlb"><el-radio v-for="opt in lc_lcform_1.fieldOptions.wtlb || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="解决方法" prop="jjff">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jjff }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jjff" placeholder="请输入解决方法" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题状态" prop="wtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtzt, lc_lcform_1.form.wtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.wtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.wtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="机构名称" prop="jgh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jgh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jgh" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源数据库名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入开源数据库名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源中间件名称" prop="kyzjj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kyzjj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kyzjj" placeholder="请输入开源中间件名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源操作系统名称" prop="kyczxt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kyczxt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kyczxt" placeholder="请输入开源操作系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="应用场景" prop="yycj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yycj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.yycj" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="对产业侧需求建议" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入对产业侧需求建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="其他" prop="syyj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.syyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.syyj" placeholder="请输入其他" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="机构名称" prop="jggm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jggm }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jggm" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型名称" prop="cplxmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cplxmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cplxmc" placeholder="请输入产品类型名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="相关软硬件是否通过安全可靠测评" prop="aqkkcp">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.aqkkcp, lc_lcform_1.form.aqkkcp) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.aqkkcp"><el-radio v-for="opt in lc_lcform_1.fieldOptions.aqkkcp || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="采购产品数量（本季度）" prop="cgslbj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cgslbj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cgslbj" placeholder="请输入采购产品数量（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品采购金额（本季度）" prop="cgjebj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cgjebj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cgjebj" placeholder="请输入产品采购金额（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品数量（2026年以来，截至本季度）" prop="ljsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ljsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ljsl" placeholder="请输入累计采购产品数量（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品金额（2026年以来，截至本季度）" prop="ljje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ljje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ljje" placeholder="请输入累计采购产品金额（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="备注" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本季度信创软硬件产品采购金额" prop="quarterly_purchase_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.quarterly_purchase_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.quarterly_purchase_amount" placeholder="请输入本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本年截至本季度信创软硬件采购金额" prop="year_to_date_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.year_to_date_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.year_to_date_amount" placeholder="请输入本年截至本季度信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="2019年以来，截至本季度信创软硬件产品采购金额" prop="cumulative_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cumulative_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cumulative_amount" placeholder="请输入2019年以来，截至本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexcrjyjcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexxxrjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexcrjcgzeb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexccgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexxjscgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexccgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeybcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeyybrjcgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeyybcgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统总系统数" prop="qtxtzxts">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzxts" placeholder="请输入全体系统总系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtxcgzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzhbgxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzhbgxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtybywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtybywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxthxywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxthxywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtdgs" placeholder="请输入全体系统单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtsgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtsgs" placeholder="请输入全体系统双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtxczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtxczzb" placeholder="请输入全体系统信创总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制证明材料" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制是否完成" prop="yszrz">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.yszrz" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.yszrz" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队证明材料" prop="rccdcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.rccdcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.rccdcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.rccdsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.rccdsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况证明材料" prop="ldjcqkcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.ldjcqkcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.ldjcqkcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.ldjcqksfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.ldjcqksfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关证明材料" prop="yfygjcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.yfygjcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.yfygjcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.yfygjsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.yfygjsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估证明材料" prop="gmsmyjapcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.gmsmyjapcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.gmsmyjapcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.gmsmyjapsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.gmsmyjapsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入未完成系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="已完成模块" prop="ywcgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ywcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ywcgn" placeholder="请输入已完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成模块" prop="wwcgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wwcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wwcgn" placeholder="请输入未完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="相关原因" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入相关原因" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.sfcjzdj" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.sfcjzdj" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="相关情况记录" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入相关情况记录" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="CPU品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入CPU品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="操作系统品牌" prop="czxt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.czxt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.czxt" placeholder="请输入操作系统品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="数据库品牌" prop="sjk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjk }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sjk" placeholder="请输入数据库品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="中间件品牌" prop="zjj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zjj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zjj" placeholder="请输入中间件品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享形式" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入本年度信创经验分享形式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享参与次数" prop="xcjyfxcs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcjyfxcs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcjyfxcs" placeholder="请输入本年度信创经验分享参与次数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="详细说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入详细说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展部门" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入开展部门" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展时间" prop="kzsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kzsj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kzsj" placeholder="请输入开展时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="是否有审计报告 / 整改意见" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择是否有审计报告 / 整改意见" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="审计报告 / 整改意见详情" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入审计报告 / 整改意见详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.kyzlgh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.kyzlgh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划落实详情" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入开源治理纳入实施方案和规划落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.zdtx" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.zdtx" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略落实详情" prop="zdtxsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zdtxsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zdtxsm" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.sqzh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.sqzh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" prop="sqzhsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sqzhsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sqzhsm" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.gjfwpt" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.gjfwpt" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" prop="gjfwptsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.gjfwptsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.gjfwptsm" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="现有产品总量" prop="dwxycpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dwxycpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.dwxycpzl" placeholder="请输入现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品数量" prop="xccpsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xccpsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xccpsl" placeholder="请输入信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品占比" prop="xccpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xccpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xccpzb" placeholder="请输入信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有产品总量" prop="zmzdcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdcpzl" placeholder="请输入桌面终端本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有信创产品数量" prop="zmzdxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxccp" placeholder="请输入桌面终端本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端现有信创产品占比" prop="zmzdcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdcpzb" placeholder="请输入桌面终端现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有产品总量" prop="zmzdczxtcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtcpzl" placeholder="请输入桌面终端操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有信创产品数量" prop="zmzdczxtxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtxccp" placeholder="请输入桌面终端操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统现有信创产品占比" prop="zmzdczxtcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtcpzb" placeholder="请输入桌面终端操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有产品总量" prop="fwqcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqcpzl" placeholder="请输入服务器本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有信创产品数量" prop="fwqxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqxccp" placeholder="请输入服务器本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器现有信创产品占比" prop="fwqcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqcpzb" placeholder="请输入服务器现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有产品总量" prop="fwqczxtcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtcpzl" placeholder="请输入服务器操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有信创产品数量" prop="fwqczxtxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtxccp" placeholder="请输入服务器操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统现有信创产品占比" prop="fwqczxtcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtcpzb" placeholder="请输入服务器操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有产品总量" prop="sjkcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkcpzl" placeholder="请输入数据库本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有信创产品数量" prop="sjkxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkxccp" placeholder="请输入数据库本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库现有信创产品占比" prop="sjkcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkcpzb" placeholder="请输入数据库现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有产品总量" prop="wlsbcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbcpzl" placeholder="请输入网络设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有信创产品数量" prop="wlsbxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbxccp" placeholder="请输入网络设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备现有信创产品占比" prop="wlsbcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbcpzb" placeholder="请输入网络设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有产品总量" prop="ccsbcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbcpzl" placeholder="请输入存储设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有信创产品数量" prop="ccsbxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbxccp" placeholder="请输入存储设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备现有信创产品占比" prop="ccsbcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbcpzb" placeholder="请输入存储设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位现有数量" prop="dwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.dwxyxtsl" placeholder="请输入综合办公系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位信创改造数量" prop="xcxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxtsl" placeholder="请输入综合办公系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统信创改造系统占比" prop="xcxtzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxtzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxtzb" placeholder="请输入综合办公系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位现有数量" prop="ybywxtdwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdwxyxtsl" placeholder="请输入一般业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位信创改造数量" prop="ybywxtdwxtxcsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdwxtxcsl" placeholder="请输入一般业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统信创改造系统占比" prop="ybywxtxtxcgzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtxtxcgzbl" placeholder="请输入一般业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位现有数量" prop="hxywxtdwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdwxyxtsl" placeholder="请输入核心业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位信创改造数量" prop="hxywxtdwxtxcsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdwxtxcsl" placeholder="请输入核心业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统信创改造系统占比" prop="hxywxtxtxcgzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtxcgzbl" placeholder="请输入核心业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="平台类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择平台类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实施方案计划上线时间" prop="ssfaxtsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ssfaxtsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.ssfaxtsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际上线时间" prop="sjxssj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjxssj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.sjxssj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="单轨运行时间" prop="dgyxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dgyxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.dgyxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认建设方式" prop="sxsjqrjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sxsjqrjsfs, lc_lcform_1.form.sxsjqrjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.sxsjqrjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.sxsjqrjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqrzyypt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqryptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqryptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署类型" prop="bdhhbblx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.bdhhbblx, lc_lcform_1.form.bdhhbblx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.bdhhbblx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.bdhhbblx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云部署建设方式" prop="jctyptjsway">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jctyptjsway, lc_lcform_1.form.jctyptjsway) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.jctyptjsway" placeholder="请选择云部署建设方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.jctyptjsway || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台品牌" prop="jctyptyptpp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptyptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jctyptyptpp" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台版本号" prop="jctyptbbh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jctyptbbh" placeholder="请输入云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="混合部署" prop="hhbsyy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hhbsyy }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.hhbsyy" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="证明方式" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能模块" prop="jctyptjhwgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptjhwgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jctyptjhwgn" placeholder="请输入计划核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能点" prop="jhgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jhgn" placeholder="请输入计划核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wchxgnmk }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wchxgnmk" placeholder="请输入完成核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wchxgnd }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wchxgnd" placeholder="请输入完成核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能证明方式" prop="zjfsfj">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.zjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.zjfsfj" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="服务器计划替代范围" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入服务器计划替代范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能指标" prop="jhxn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jhxn" placeholder="请输入性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能场景" prop="sjgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sjgn" placeholder="请输入性能场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能情况" prop="sjxn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sjxn" placeholder="请输入性能情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际性能证明方式" prop="sjxnzjfsfj">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.sjxnzjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.sjxnzjfsfj" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端计划适配方案" prop="zmzdsjf">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zmzdsjf" placeholder="请输入桌面终端计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端实际适配情况" prop="zmzdsjsp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zmzdsjsp" placeholder="请输入桌面终端实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器计划适配方案" prop="llqsjsp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.llqsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.llqsjsp" placeholder="请输入浏览器计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器实际适配情况" prop="llqsjf">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.llqsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.llqsjf" placeholder="请输入浏览器实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="部署方式" prop="bsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.bsfs, lc_lcform_1.form.bsfs) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.bsfs" placeholder="请选择部署方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.bsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计采购总金额 (元)" prop="xcryjcpzsjcgzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcryjcpzsjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcryjcpzsjcgzje" placeholder="请输入信创软硬件产品总计采购总金额 (元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计证明方式" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计信创采购比例" prop="xcryjcpzsjxcrjcgbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcryjcpzsjxcrjcgbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcryjcpzsjxcrjcgbl" placeholder="请输入信创软硬件产品总计信创采购比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购桌面终端总数量" prop="zmzdxzcgsbzdzzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzcgsbzdzzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzcgsbzdzzsl" placeholder="请输入桌面终端新增采购桌面终端总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量" prop="zmzdxzxccgsbzdzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzxccgsbzdzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzxccgsbzdzsl" placeholder="请输入桌面终端新增采购信创桌面终端数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量比例" prop="zmzdxzxccgsbzdzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzxccgsbzdzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzxccgsbzdzbl" placeholder="请输入桌面终端新增采购信创桌面终端数量比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端证明方式" prop="zmzdzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.zmzdzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.zmzdzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购存储网络设备总金额" prop="ccwlsbxzcqccwlsbzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzcqccwlsbzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzcqccwlsbzje" placeholder="请输入存储、网络设备新增采购存储网络设备总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额" prop="ccwlsbxzxccqccwlsbje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzxccqccwlsbje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzxccqccwlsbje" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额比例" prop="ccwlsbxzxccqccwlsbbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzxccqccwlsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzxccqccwlsbbl" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备证明方式" prop="ccwlsbzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.ccwlsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.ccwlsbzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备总数量" prop="jsjwjsbxzcjsjwjsbzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzcjsjwjsbzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzcjsjwjsbzsl" placeholder="请输入计算机外接设备新增采购计算机外接设备总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购信创计算机外接设备数量" prop="jsjwjsbxzxccjsjwjsbsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzxccjsjwjsbsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzxccjsjwjsbsl" placeholder="请输入计算机外接设备新增采购信创计算机外接设备数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备金额比例" prop="jsjwjsbxzcjsjwjsbbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzcjsjwjsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzcjsjwjsbbl" placeholder="请输入计算机外接设备新增采购计算机外接设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备证明方式" prop="jsjwjsbzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.jsjwjsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.jsjwjsbzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtzt" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdg" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtzt" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdg" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统系统总数" prop="hxxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxxtzt" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxxtdg" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1.hasRelateFormCols" label="相关信息" name="relate" lazy>
          <div class="lc-form-relate-pane">
            <lc-relate-form-list
              :key="`nested-relate-${lc_lcform_1.tableName}-${lc_lcform_1.effectiveId || 'new'}`"
              :table-name="lc_lcform_1.tableName"
              :id="lc_lcform_1.effectiveId"
              nav-position="top"
            />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1.instanceId" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="lc_lcform_1.instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1.instanceId" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="lc_lcform_1.viewActiveTab === 'flowChart'" :instance-id="lc_lcform_1.instanceId" :key="lc_lcform_1.instanceId" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- 新增/编辑/复制/审批：全量表单（含 RelatedField） -->
    <el-form v-else :ref="(el) => { lc_lcform_1.formRef = el }" :model="lc_lcform_1.form" :rules="lc_lcform_1.rules" label-width="160px" class="lc-table-form">
      <el-row :gutter="0">
        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构业务类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择机构业务类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="是否为关基单位" prop="sfwgjcssdw">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sfwgjcssdw, lc_lcform_1.form.sfwgjcssdw) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.sfwgjcssdw" placeholder="请选择是否为关基单位" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.sfwgjcssdw || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="信创机构类型" prop="xcjglx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xcjglx, lc_lcform_1.form.xcjglx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xcjglx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xcjglx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="所属城市" prop="sscs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sscs }}</span></template><template v-else><city-select v-model="lc_lcform_1.form.sscs" placeholder="请选择所属城市" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构代码" prop="jgdm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jgdm }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jgdm" placeholder="请输入机构代码" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="运行状态" prop="yxzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.yxzt, lc_lcform_1.form.yxzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.yxzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.yxzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="信创状态" prop="xczt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xczt, lc_lcform_1.form.xczt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xczt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xczt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统功能范围" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入系统功能范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类名称" prop="zyflmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zyflmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zyflmc" placeholder="请输入资源分类名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择资源分类" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="产品类型" prop="cplx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.cplx, lc_lcform_1.form.cplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.cplx" placeholder="请选择产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.cplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="数量" prop="sl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sl" placeholder="请输入数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌型号" prop="resource_config_id">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.resource_config_id" :table-name="lc_lcform_1.tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.resource_config_id" :table-name="lc_lcform_1.tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" placeholder="请选择品牌型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="操作类型" prop="czlx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.czlx, lc_lcform_1.form.czlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.czlx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.czlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信创软硬件采购预算总金额" prop="xcrjyjss">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcrjyjss" placeholder="请输入信创软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息软硬件采购预算总金额" prop="xxrjyjss">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxrjyjss" placeholder="请输入信息软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创软硬件预算占比" prop="jhxcryjzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxcryjzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jhxcryjzb" placeholder="请输入计划信创软硬件预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度信创投入预算" prop="ndztxxjsys">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ndztxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ndztxxjsys" placeholder="请输入信息技术年度信创投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度整体投入预算" prop="xcxxjsys">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxxjsys" placeholder="请输入信息技术年度整体投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创信息技术预算占比" prop="jhxcxxjszb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxcxxjszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jhxcxxjszb" placeholder="请输入计划信创信息技术预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="服务器采购计划" prop="fwqcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.fwqcgjh" :table-name="lc_lcform_1.tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.fwqcgjh" :table-name="lc_lcform_1.tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="服务器操作系统采购计划" prop="fwqxtcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.fwqxtcgjh" :table-name="lc_lcform_1.tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.fwqxtcgjh" :table-name="lc_lcform_1.tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="桌面操作系统采购计划" prop="zmxtcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zmxtcgjh" :table-name="lc_lcform_1.tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zmxtcgjh" :table-name="lc_lcform_1.tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="数据库采购计划" prop="sjkcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.sjkcgjh" :table-name="lc_lcform_1.tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.sjkcgjh" :table-name="lc_lcform_1.tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" placeholder="请选择数据库采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计算机终端采购计划" prop="jsjzdjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jsjzdjh" :table-name="lc_lcform_1.tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jsjzdjh" :table-name="lc_lcform_1.tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" placeholder="请选择计算机终端采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="打印机采购计划" prop="dyjcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.dyjcgjh" :table-name="lc_lcform_1.tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.dyjcgjh" :table-name="lc_lcform_1.tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" placeholder="请选择打印机采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="中间件采购计划" prop="zjjcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zjjcgjh" :table-name="lc_lcform_1.tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zjjcgjh" :table-name="lc_lcform_1.tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" placeholder="请选择中间件采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="网络设备采购计划" prop="wlsbcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.wlsbcgjh" :table-name="lc_lcform_1.tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.wlsbcgjh" :table-name="lc_lcform_1.tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" placeholder="请选择网络设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="路由器采购计划" prop="lyqcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.lyqcgjh" :table-name="lc_lcform_1.tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.lyqcgjh" :table-name="lc_lcform_1.tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" placeholder="请选择路由器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="存储设备采购计划" prop="ccsbcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.ccsbcgjh" :table-name="lc_lcform_1.tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.ccsbcgjh" :table-name="lc_lcform_1.tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" placeholder="请选择存储设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="CPU采购计划" prop="CPUcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.CPUcgjh" :table-name="lc_lcform_1.tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.CPUcgjh" :table-name="lc_lcform_1.tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" placeholder="请选择CPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="GPU采购计划" prop="GPUcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.GPUcgjh" :table-name="lc_lcform_1.tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.GPUcgjh" :table-name="lc_lcform_1.tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" placeholder="请选择GPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="外接设备采购计划" prop="qtwjsbcgjh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.qtwjsbcgjh" :table-name="lc_lcform_1.tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.qtwjsbcgjh" :table-name="lc_lcform_1.tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" placeholder="请选择外接设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjysgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjydgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxcjhgzxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxjyxczb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgyjdgsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtyjsgdssl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywgxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务替代率" prop="hxywxtdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdl" placeholder="请输入核心业务替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="平台类型" prop="platform_type">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.platform_type, lc_lcform_1.form.platform_type) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.platform_type"><el-radio v-for="opt in lc_lcform_1.fieldOptions.platform_type || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jhxtgzzt, lc_lcform_1.form.jhxtgzzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jhxtgzzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jhxtgzzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jhjsfs, lc_lcform_1.form.jhjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jhjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jhjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划技术路线" prop="jctyptjslxid">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jctyptjslxid" :table-name="lc_lcform_1.tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jctyptjslxid" :table-name="lc_lcform_1.tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" placeholder="请选择基础通用平台计划技术路线" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptgnmk" placeholder="请输入基础通用平台功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能点" prop="ptgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptgnd" placeholder="请输入基础通用平台功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptjhnx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptjhnx" placeholder="请输入基础通用平台计划性能" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptzmsfa" placeholder="请输入基础通用平台桌面适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ptllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ptllsfa" placeholder="请输入基础通用平台浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.dqxtzt, lc_lcform_1.form.dqxtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.dqxtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.dqxtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxjhsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxjsfs, lc_lcform_1.form.zhybhxjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxbsfs, lc_lcform_1.form.zhybhxbsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxbsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxbsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="本地化部署" prop="local_deploy">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.local_deploy, lc_lcform_1.form.local_deploy) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.local_deploy" placeholder="请选择本地化部署" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.local_deploy || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.zhybhxybspt, lc_lcform_1.form.zhybhxybspt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.zhybhxybspt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.zhybhxybspt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cloud_deploy_version }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cloud_deploy_version" placeholder="请输入云部署版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="混合部署" prop="hybrid_deploy_app">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hybrid_deploy_app }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.hybrid_deploy_app" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="技术路线确认（本地化部署）" prop="jslxbsidbdh">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jslxbsidbdh" :table-name="lc_lcform_1.tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jslxbsidbdh" :table-name="lc_lcform_1.tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（本地化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="技术路线确认（云化部署）" prop="jslxbsidyhbs">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jslxbsidyhbs" :table-name="lc_lcform_1.tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jslxbsidyhbs" :table-name="lc_lcform_1.tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（云化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxgnmk" placeholder="请输入综合/一般/核心系统功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxgnd" placeholder="请输入综合/一般/核心系统功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxxnzb }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxxnzb" placeholder="请输入综合/一般/核心系统性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxczswlzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxzmsfa" placeholder="请输入综合/一般/核心系统桌面终端适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhybhxllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zhybhxllsfa" placeholder="请输入综合/一般/核心系统浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云平台品牌" prop="yptppmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yptppmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.yptppmc" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度推进情况" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入综合办公系统本季度推进情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统单轨上线数" prop="office_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_qtr_single_online" placeholder="请输入综合办公系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统上线总数" prop="office_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_qtr_total_online" placeholder="请输入综合办公系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统单轨上线数" prop="zhbgxtdgsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgsxsbn" placeholder="请输入综合办公系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统上线总数" prop="zhbgxtsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtsxsbn" placeholder="请输入综合办公系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtdgsxlj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgsxlj" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtsxslj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtsxslj" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统截止本季度存量系统替代率" prop="office_stock_replace_rate">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.office_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.office_stock_replace_rate" placeholder="请输入综合办公系统截止本季度存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统单轨上线数" prop="general_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.general_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.general_qtr_single_online" placeholder="请输入一般业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统上线总数" prop="general_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.general_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.general_qtr_total_online" placeholder="请输入一般业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统单轨上线数" prop="ybxtdgsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdgsxsbn" placeholder="请输入一般业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统上线总数" prop="ybxtsxsbn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtsxsbn" placeholder="请输入一般业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybxtdgsxlj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdgsxlj" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybxtsxslj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtsxslj" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统当前存量系统替代率" prop="ybxtcltdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtcltdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtcltdl" placeholder="请输入一般业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统截止本季度，大型机/小型机下移情况" prop="ybxtdxjxyqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ybxtdxjxyqk" placeholder="请输入一般业务系统截止本季度，大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统模块/功能域拆分情况" prop="hxxtgncfqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtgncfqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtgncfqk" placeholder="请输入核心业务系统模块/功能域拆分情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统单轨上线数" prop="core_qtr_single_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_qtr_single_online" placeholder="请输入核心业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统上线总数" prop="core_qtr_total_online">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_qtr_total_online" placeholder="请输入核心业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统单轨上线数" prop="hxywxtbndxtdgsxs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtbndxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtbndxtdgsxs" placeholder="请输入核心业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统上线总数" prop="hxywxtbndxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtbndxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtbndxtsxzs" placeholder="请输入核心业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgsxs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtdgsxs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统当前存量系统替代率" prop="core_stock_replace_rate">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.core_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.core_stock_replace_rate" placeholder="请输入核心业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创硬件环境网络流量承载占比" prop="xcwlllczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcwlllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcwlllczzb" placeholder="请输入核心业务系统信创硬件环境网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库网络流量承载占比" prop="xcsjkllczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcsjkllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcsjkllczzb" placeholder="请输入核心业务系统信创数据库网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库集群实际业务流量承载占比" prop="xcsjkjqllcz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcsjkjqllcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcsjkjqllcz" placeholder="请输入核心业务系统信创数据库集群实际业务流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统业务模块单轨数量占比" prop="ywmkdgslzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ywmkdgslzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ywmkdgslzb" placeholder="请输入核心业务系统业务模块单轨数量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创软硬件环境独立承载总业务量占比" prop="xcrjyhdlcz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcrjyhdlcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcrjyhdlcz" placeholder="请输入核心业务系统信创软硬件环境独立承载总业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务总体完成情况，替代难度" prop="hxxtzqwctd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtzqwctd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtzqwctd" placeholder="请输入核心业务总体完成情况，替代难度" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统大型机/小型机下移情况" prop="hxxtdxjxyqk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hxxtdxjxyqk" placeholder="请输入核心业务系统大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况技术攻关需求及进展" prop="jsgjxqjjz">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsgjxqjjz }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jsgjxqjjz" placeholder="请输入产业贡献情况技术攻关需求及进展" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况兼容适配" prop="jrsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jrsj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jrsj" placeholder="请输入产业贡献情况兼容适配" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况产品迭代" prop="cpdd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cpdd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.cpdd" placeholder="请输入产业贡献情况产品迭代" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况开源生态共享" prop="kystgx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kystgx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.kystgx" placeholder="请输入产业贡献情况开源生态共享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况人才培育" prop="rcpy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.rcpy }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.rcpy" placeholder="请输入产业贡献情况人才培育" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况合作共建" prop="hzgj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hzgj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.hzgj" placeholder="请输入产业贡献情况合作共建" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况经验分享" prop="jyfx">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jyfx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jyfx" placeholder="请输入产业贡献情况经验分享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他存在的困难和问题" prop="ckndwt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ckndwt }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.ckndwt" placeholder="请输入其他存在的困难和问题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他对产业侧的需求和建议" prop="dcyxqxjyj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dcyxqxjyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.dcyxqxjyj" placeholder="请输入其他对产业侧的需求和建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="技术路线" prop="jsll">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jsll, lc_lcform_1.form.jsll) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.jsll"><el-radio v-for="opt in lc_lcform_1.fieldOptions.jsll || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统状态" prop="xtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.xtzt, lc_lcform_1.form.xtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.xtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.xtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="是否单轨" prop="sfdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sfdg, lc_lcform_1.form.sfdg) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.sfdg"><el-radio v-for="opt in lc_lcform_1.fieldOptions.sfdg || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jcywllzb" placeholder="请输入承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.single_track_date }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.single_track_date" placeholder="请输入(预计) 单轨时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="使用人数占比" prop="syrszb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.syrszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.syrszb" placeholder="请输入使用人数占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题出现时间" prop="wtcxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wtcxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.wtcxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="应用场景" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题等级" prop="wtdj">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtdj, lc_lcform_1.form.wtdj) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.wtdj" :options="lc_lcform_1.fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="所属产品类型" prop="sscplx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sscplx, lc_lcform_1.form.sscplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.sscplx" placeholder="请选择所属产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.sscplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cpmxjxbb }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题描述" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入问题描述" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提出单位" prop="wtctdw">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtctdw, lc_lcform_1.form.wtctdw) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.wtctdw" :options="lc_lcform_1.fieldOptions.wtctdw || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题提出单位" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提交用户" prop="wttjyh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wttjyh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wttjyh" placeholder="请输入问题提交用户" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="联系方式" prop="lxfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.lxfs }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.lxfs" placeholder="请输入联系方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="责任主体" prop="zrzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zrzt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zrzt" placeholder="请输入责任主体" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类别" prop="wtlb">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtlb, lc_lcform_1.form.wtlb) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.wtlb"><el-radio v-for="opt in lc_lcform_1.fieldOptions.wtlb || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="解决方法" prop="jjff">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jjff }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jjff" placeholder="请输入解决方法" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题状态" prop="wtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.wtzt, lc_lcform_1.form.wtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.wtzt"><el-radio v-for="opt in lc_lcform_1.fieldOptions.wtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="机构名称" prop="jgh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jgh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jgh" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源数据库名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入开源数据库名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源中间件名称" prop="kyzjj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kyzjj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kyzjj" placeholder="请输入开源中间件名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源操作系统名称" prop="kyczxt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kyczxt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kyczxt" placeholder="请输入开源操作系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="应用场景" prop="yycj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.yycj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.yycj" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="对产业侧需求建议" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入对产业侧需求建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="其他" prop="syyj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.syyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.syyj" placeholder="请输入其他" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="机构名称" prop="jggm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jggm }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jggm" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型名称" prop="cplxmc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cplxmc }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.cplxmc" placeholder="请输入产品类型名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="相关软硬件是否通过安全可靠测评" prop="aqkkcp">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.aqkkcp, lc_lcform_1.form.aqkkcp) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.aqkkcp"><el-radio v-for="opt in lc_lcform_1.fieldOptions.aqkkcp || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="采购产品数量（本季度）" prop="cgslbj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cgslbj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cgslbj" placeholder="请输入采购产品数量（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品采购金额（本季度）" prop="cgjebj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cgjebj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cgjebj" placeholder="请输入产品采购金额（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品数量（2026年以来，截至本季度）" prop="ljsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ljsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ljsl" placeholder="请输入累计采购产品数量（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品金额（2026年以来，截至本季度）" prop="ljje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ljje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ljje" placeholder="请输入累计采购产品金额（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="备注" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入备注" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本季度信创软硬件产品采购金额" prop="quarterly_purchase_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.quarterly_purchase_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.quarterly_purchase_amount" placeholder="请输入本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本年截至本季度信创软硬件采购金额" prop="year_to_date_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.year_to_date_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.year_to_date_amount" placeholder="请输入本年截至本季度信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="2019年以来，截至本季度信创软硬件产品采购金额" prop="cumulative_amount">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.cumulative_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.cumulative_amount" placeholder="请输入2019年以来，截至本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="服务器" prop="server_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.server_purchase" :table-name="lc_lcform_1.tableName" column-name="server_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.server_purchase" :table-name="lc_lcform_1.tableName" column-name="server_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="服务器操作系统" prop="server_os_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.server_os_purchase" :table-name="lc_lcform_1.tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.server_os_purchase" :table-name="lc_lcform_1.tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="桌面操作系统" prop="desktop_os_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.desktop_os_purchase" :table-name="lc_lcform_1.tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.desktop_os_purchase" :table-name="lc_lcform_1.tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="数据库" prop="database_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.database_purchase" :table-name="lc_lcform_1.tableName" column-name="database_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.database_purchase" :table-name="lc_lcform_1.tableName" column-name="database_purchase" dialog-type="insert" show-type="table" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="计算机终端" prop="computer_terminal">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.computer_terminal" :table-name="lc_lcform_1.tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.computer_terminal" :table-name="lc_lcform_1.tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="金融机具（仅银行业机构填报）" prop="financial_equipment">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.financial_equipment" :table-name="lc_lcform_1.tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.financial_equipment" :table-name="lc_lcform_1.tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" placeholder="请选择金融机具（仅银行业机构填报）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="打印机" prop="printer_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.printer_purchase" :table-name="lc_lcform_1.tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.printer_purchase" :table-name="lc_lcform_1.tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="中间件" prop="middleware_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.middleware_purchase" :table-name="lc_lcform_1.tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.middleware_purchase" :table-name="lc_lcform_1.tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="网络设备" prop="network_device">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.network_device" :table-name="lc_lcform_1.tableName" column-name="network_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.network_device" :table-name="lc_lcform_1.tableName" column-name="network_device" dialog-type="insert" show-type="table" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="路由器" prop="router_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.router_purchase" :table-name="lc_lcform_1.tableName" column-name="router_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.router_purchase" :table-name="lc_lcform_1.tableName" column-name="router_purchase" dialog-type="insert" show-type="table" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="存储设备" prop="storage_device">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.storage_device" :table-name="lc_lcform_1.tableName" column-name="storage_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.storage_device" :table-name="lc_lcform_1.tableName" column-name="storage_device" dialog-type="insert" show-type="table" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="CPU" prop="cpu_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.cpu_purchase" :table-name="lc_lcform_1.tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.cpu_purchase" :table-name="lc_lcform_1.tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="GPU" prop="gpu_purchase">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.gpu_purchase" :table-name="lc_lcform_1.tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.gpu_purchase" :table-name="lc_lcform_1.tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="除打印机外的计算机外接设备" prop="other_peripheral">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.other_peripheral" :table-name="lc_lcform_1.tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.other_peripheral" :table-name="lc_lcform_1.tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexcrjyjcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexxxrjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ryjjexcrjcgzeb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexccgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexxjscgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xxjsjexccgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeybcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeyybrjcgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtjeyybcgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统总系统数" prop="qtxtzxts">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzxts" placeholder="请输入全体系统总系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtxcgzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzhbgxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtzhbgxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtybywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtybywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxthxywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxthxywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtdgs" placeholder="请输入全体系统单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtsgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtsgs" placeholder="请输入全体系统双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.qtxtxczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.qtxtxczzb" placeholder="请输入全体系统信创总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="服务器" prop="fws">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.fws" :table-name="lc_lcform_1.tableName" column-name="fws" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.fws" :table-name="lc_lcform_1.tableName" column-name="fws" dialog-type="select" show-type="title" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="服务器操作系统" prop="fwqczxt">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.fwqczxt" :table-name="lc_lcform_1.tableName" column-name="fwqczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.fwqczxt" :table-name="lc_lcform_1.tableName" column-name="fwqczxt" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="桌面操作系统" prop="zmczxt">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zmczxt" :table-name="lc_lcform_1.tableName" column-name="zmczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zmczxt" :table-name="lc_lcform_1.tableName" column-name="zmczxt" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="数据库" prop="sjk">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.sjk" :table-name="lc_lcform_1.tableName" column-name="sjk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.sjk" :table-name="lc_lcform_1.tableName" column-name="sjk" dialog-type="select" show-type="title" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="计算机终端" prop="jsjzd">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jsjzd" :table-name="lc_lcform_1.tableName" column-name="jsjzd" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jsjzd" :table-name="lc_lcform_1.tableName" column-name="jsjzd" dialog-type="select" show-type="title" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="打印机" prop="dyj">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.dyj" :table-name="lc_lcform_1.tableName" column-name="dyj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.dyj" :table-name="lc_lcform_1.tableName" column-name="dyj" dialog-type="select" show-type="title" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="中间件" prop="zjj">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zjj" :table-name="lc_lcform_1.tableName" column-name="zjj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zjj" :table-name="lc_lcform_1.tableName" column-name="zjj" dialog-type="select" show-type="title" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="网络设备" prop="wlsb">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.wlsb" :table-name="lc_lcform_1.tableName" column-name="wlsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.wlsb" :table-name="lc_lcform_1.tableName" column-name="wlsb" dialog-type="select" show-type="title" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="路由器" prop="lyq">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.lyq" :table-name="lc_lcform_1.tableName" column-name="lyq" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.lyq" :table-name="lc_lcform_1.tableName" column-name="lyq" dialog-type="select" show-type="title" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="存储设备" prop="ccsb">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.ccsb" :table-name="lc_lcform_1.tableName" column-name="ccsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.ccsb" :table-name="lc_lcform_1.tableName" column-name="ccsb" dialog-type="select" show-type="title" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="CPU" prop="cpu">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.cpu" :table-name="lc_lcform_1.tableName" column-name="cpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.cpu" :table-name="lc_lcform_1.tableName" column-name="cpu" dialog-type="select" show-type="title" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="GPU" prop="gpu">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.gpu" :table-name="lc_lcform_1.tableName" column-name="gpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.gpu" :table-name="lc_lcform_1.tableName" column-name="gpu" dialog-type="select" show-type="title" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="除打印机外的计算机外接设备" prop="qtwjsb">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.qtwjsb" :table-name="lc_lcform_1.tableName" column-name="qtwjsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.qtwjsb" :table-name="lc_lcform_1.tableName" column-name="qtwjsb" dialog-type="select" show-type="title" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制证明材料" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制是否完成" prop="yszrz">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.yszrz" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.yszrz" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队证明材料" prop="rccdcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.rccdcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.rccdcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.rccdsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.rccdsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况证明材料" prop="ldjcqkcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.ldjcqkcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.ldjcqkcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.ldjcqksfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.ldjcqksfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关证明材料" prop="yfygjcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.yfygjcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.yfygjcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.yfygjsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.yfygjsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估证明材料" prop="gmsmyjapcl">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.gmsmyjapcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.gmsmyjapcl" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.gmsmyjapsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.gmsmyjapsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入未完成系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="已完成模块" prop="ywcgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ywcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ywcgn" placeholder="请输入已完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成模块" prop="wwcgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wwcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wwcgn" placeholder="请输入未完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="相关原因" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入相关原因" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="综合办公系统上线情况" prop="zhbgxtsxqk">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zhbgxtsxqk" :table-name="lc_lcform_1.tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zhbgxtsxqk" :table-name="lc_lcform_1.tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" placeholder="请选择综合办公系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="一般业务系统上线情况" prop="ybywxtsxqk">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.ybywxtsxqk" :table-name="lc_lcform_1.tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.ybywxtsxqk" :table-name="lc_lcform_1.tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择一般业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="核心业务系统上线情况" prop="hxywxtsxqk">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.hxywxtsxqk" :table-name="lc_lcform_1.tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.hxywxtsxqk" :table-name="lc_lcform_1.tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择核心业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.sfcjzdj" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.sfcjzdj" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="相关情况记录" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入相关情况记录" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="CPU品牌" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入CPU品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="操作系统品牌" prop="czxt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.czxt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.czxt" placeholder="请输入操作系统品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="数据库品牌" prop="sjk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjk }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sjk" placeholder="请输入数据库品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="中间件品牌" prop="zjj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zjj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zjj" placeholder="请输入中间件品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享形式" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入本年度信创经验分享形式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享参与次数" prop="xcjyfxcs">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcjyfxcs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcjyfxcs" placeholder="请输入本年度信创经验分享参与次数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="详细说明" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入详细说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展部门" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入开展部门" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展时间" prop="kzsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.kzsj }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.kzsj" placeholder="请输入开展时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="是否有审计报告 / 整改意见" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择是否有审计报告 / 整改意见" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="审计报告 / 整改意见详情" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入审计报告 / 整改意见详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.kyzlgh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.kyzlgh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划落实详情" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入开源治理纳入实施方案和规划落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.zdtx" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.zdtx" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略落实详情" prop="zdtxsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zdtxsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zdtxsm" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.sqzh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.sqzh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" prop="sqzhsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sqzhsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sqzhsm" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt">
                            <template v-if="lc_lcform_1.isReadOnly"><el-switch v-model="lc_lcform_1.form.gjfwpt" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1.form.gjfwpt" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" prop="gjfwptsm">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.gjfwptsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.gjfwptsm" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="现有产品总量" prop="dwxycpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dwxycpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.dwxycpzl" placeholder="请输入现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品数量" prop="xccpsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xccpsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xccpsl" placeholder="请输入信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品占比" prop="xccpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xccpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xccpzb" placeholder="请输入信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有产品总量" prop="zmzdcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdcpzl" placeholder="请输入桌面终端本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有信创产品数量" prop="zmzdxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxccp" placeholder="请输入桌面终端本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端现有信创产品占比" prop="zmzdcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdcpzb" placeholder="请输入桌面终端现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有产品总量" prop="zmzdczxtcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtcpzl" placeholder="请输入桌面终端操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有信创产品数量" prop="zmzdczxtxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtxccp" placeholder="请输入桌面终端操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统现有信创产品占比" prop="zmzdczxtcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdczxtcpzb" placeholder="请输入桌面终端操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有产品总量" prop="fwqcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqcpzl" placeholder="请输入服务器本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有信创产品数量" prop="fwqxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqxccp" placeholder="请输入服务器本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器现有信创产品占比" prop="fwqcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqcpzb" placeholder="请输入服务器现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有产品总量" prop="fwqczxtcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtcpzl" placeholder="请输入服务器操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有信创产品数量" prop="fwqczxtxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtxccp" placeholder="请输入服务器操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统现有信创产品占比" prop="fwqczxtcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.fwqczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.fwqczxtcpzb" placeholder="请输入服务器操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有产品总量" prop="sjkcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkcpzl" placeholder="请输入数据库本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有信创产品数量" prop="sjkxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkxccp" placeholder="请输入数据库本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库现有信创产品占比" prop="sjkcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjkcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.sjkcpzb" placeholder="请输入数据库现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有产品总量" prop="wlsbcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbcpzl" placeholder="请输入网络设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有信创产品数量" prop="wlsbxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbxccp" placeholder="请输入网络设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备现有信创产品占比" prop="wlsbcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wlsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.wlsbcpzb" placeholder="请输入网络设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有产品总量" prop="ccsbcpzl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbcpzl" placeholder="请输入存储设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有信创产品数量" prop="ccsbxccp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbxccp" placeholder="请输入存储设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备现有信创产品占比" prop="ccsbcpzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccsbcpzb" placeholder="请输入存储设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="其他可自行补充产品" prop="other_product_info">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.other_product_info" :table-name="lc_lcform_1.tableName" column-name="other_product_info" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.other_product_info" :table-name="lc_lcform_1.tableName" column-name="other_product_info" dialog-type="insert" show-type="table" placeholder="请选择其他可自行补充产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位现有数量" prop="dwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.dwxyxtsl" placeholder="请输入综合办公系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位信创改造数量" prop="xcxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxtsl" placeholder="请输入综合办公系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统信创改造系统占比" prop="xcxtzb">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcxtzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcxtzb" placeholder="请输入综合办公系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位现有数量" prop="ybywxtdwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdwxyxtsl" placeholder="请输入一般业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位信创改造数量" prop="ybywxtdwxtxcsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtdwxtxcsl" placeholder="请输入一般业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统信创改造系统占比" prop="ybywxtxtxcgzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybywxtxtxcgzbl" placeholder="请输入一般业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位现有数量" prop="hxywxtdwxyxtsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdwxyxtsl" placeholder="请输入核心业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位信创改造数量" prop="hxywxtdwxtxcsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtdwxtxcsl" placeholder="请输入核心业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统信创改造系统占比" prop="hxywxtxtxcgzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxywxtxtxcgzbl" placeholder="请输入核心业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="平台类型" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择平台类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实施方案计划上线时间" prop="ssfaxtsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ssfaxtsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.ssfaxtsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际上线时间" prop="sjxssj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjxssj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.sjxssj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="单轨运行时间" prop="dgyxsj">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.dgyxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1.form.dgyxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认建设方式" prop="sxsjqrjsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.sxsjqrjsfs, lc_lcform_1.form.sxsjqrjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.sxsjqrjsfs"><el-radio v-for="opt in lc_lcform_1.fieldOptions.sxsjqrjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqrzyypt }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqryptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sxsjqryptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署类型" prop="bdhhbblx">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.bdhhbblx, lc_lcform_1.form.bdhhbblx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1.form.bdhhbblx"><el-radio v-for="opt in lc_lcform_1.fieldOptions.bdhhbblx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云部署建设方式" prop="jctyptjsway">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.jctyptjsway, lc_lcform_1.form.jctyptjsway) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.jctyptjsway" placeholder="请选择云部署建设方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.jctyptjsway || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台品牌" prop="jctyptyptpp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptyptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jctyptyptpp" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台版本号" prop="jctyptbbh">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jctyptbbh" placeholder="请输入云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="混合部署" prop="hhbsyy">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hhbsyy }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.hhbsyy" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="证明方式" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="基础平台技术路线确认" prop="jcptjslxqr">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.jcptjslxqr" :table-name="lc_lcform_1.tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.jcptjslxqr" :table-name="lc_lcform_1.tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" placeholder="请选择基础平台技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署技术路线确认" prop="bdhbsjslxqr">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.bdhbsjslxqr" :table-name="lc_lcform_1.tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.bdhbsjslxqr" :table-name="lc_lcform_1.tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择本地化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云化部署技术路线确认" prop="yhbsjslxqr">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.yhbsjslxqr" :table-name="lc_lcform_1.tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.yhbsjslxqr" :table-name="lc_lcform_1.tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择云化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能模块" prop="jctyptjhwgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jctyptjhwgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jctyptjhwgn" placeholder="请输入计划核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能点" prop="jhgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jhgn" placeholder="请输入计划核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wchxgnmk }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wchxgnmk" placeholder="请输入完成核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.wchxgnd }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.wchxgnd" placeholder="请输入完成核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能证明方式" prop="zjfsfj">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.zjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.zjfsfj" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="服务器计划替代范围" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入服务器计划替代范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能指标" prop="jhxn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jhxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.jhxn" placeholder="请输入性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能场景" prop="sjgn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sjgn" placeholder="请输入性能场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能情况" prop="sjxn">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.sjxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.sjxn" placeholder="请输入性能情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际性能证明方式" prop="sjxnzjfsfj">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.sjxnzjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.sjxnzjfsfj" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端计划适配方案" prop="zmzdsjf">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zmzdsjf" placeholder="请输入桌面终端计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端实际适配情况" prop="zmzdsjsp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.zmzdsjsp" placeholder="请输入桌面终端实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器计划适配方案" prop="llqsjsp">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.llqsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.llqsjsp" placeholder="请输入浏览器计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器实际适配情况" prop="llqsjf">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.llqsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.llqsjf" placeholder="请输入浏览器实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="部署方式" prop="bsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.bsfs, lc_lcform_1.form.bsfs) }}</span></template><template v-else><el-select v-model="lc_lcform_1.form.bsfs" placeholder="请选择部署方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1.fieldOptions.bsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="各采购产品" prop="gcgcp">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.gcgcp" :table-name="lc_lcform_1.tableName" column-name="gcgcp" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.gcgcp" :table-name="lc_lcform_1.tableName" column-name="gcgcp" dialog-type="select" show-type="title" placeholder="请选择各采购产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计采购总金额 (元)" prop="xcryjcpzsjcgzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcryjcpzsjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcryjcpzsjcgzje" placeholder="请输入信创软硬件产品总计采购总金额 (元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计证明方式" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计信创采购比例" prop="xcryjcpzsjxcrjcgbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.xcryjcpzsjxcrjcgbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.xcryjcpzsjxcrjcgbl" placeholder="请输入信创软硬件产品总计信创采购比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购桌面终端总数量" prop="zmzdxzcgsbzdzzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzcgsbzdzzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzcgsbzdzzsl" placeholder="请输入桌面终端新增采购桌面终端总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量" prop="zmzdxzxccgsbzdzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzxccgsbzdzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzxccgsbzdzsl" placeholder="请输入桌面终端新增采购信创桌面终端数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量比例" prop="zmzdxzxccgsbzdzbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxzxccgsbzdzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zmzdxzxccgsbzdzbl" placeholder="请输入桌面终端新增采购信创桌面终端数量比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端证明方式" prop="zmzdzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.zmzdzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.zmzdzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zmzdxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购存储网络设备总金额" prop="ccwlsbxzcqccwlsbzje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzcqccwlsbzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzcqccwlsbzje" placeholder="请输入存储、网络设备新增采购存储网络设备总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额" prop="ccwlsbxzxccqccwlsbje">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzxccqccwlsbje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzxccqccwlsbje" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额比例" prop="ccwlsbxzxccqccwlsbbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxzxccqccwlsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ccwlsbxzxccqccwlsbbl" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备证明方式" prop="ccwlsbzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.ccwlsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.ccwlsbzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ccwlsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备总数量" prop="jsjwjsbxzcjsjwjsbzsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzcjsjwjsbzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzcjsjwjsbzsl" placeholder="请输入计算机外接设备新增采购计算机外接设备总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购信创计算机外接设备数量" prop="jsjwjsbxzxccjsjwjsbsl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzxccjsjwjsbsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzxccjsjwjsbsl" placeholder="请输入计算机外接设备新增采购信创计算机外接设备数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备金额比例" prop="jsjwjsbxzcjsjwjsbbl">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxzcjsjwjsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.jsjwjsbxzcjsjwjsbbl" placeholder="请输入计算机外接设备新增采购计算机外接设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备证明方式" prop="jsjwjsbzmsfs">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.jsjwjsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.jsjwjsbzmsfs" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.jsjwjsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1.form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1.isReadOnly"><span>{{ lc_lcform_1.getLabel(lc_lcform_1.fieldOptions.category_id, lc_lcform_1.form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1.form.category_id" :options="lc_lcform_1.fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1.isReadOnly"><file-upload v-model="lc_lcform_1.form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1.form.attachment" :action="lc_lcform_1.getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="实施方案" prop="ssfa">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.ssfa" :table-name="lc_lcform_1.tableName" column-name="ssfa" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.ssfa" :table-name="lc_lcform_1.tableName" column-name="ssfa" dialog-type="select" show-type="title" placeholder="请选择实施方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="总结报告" prop="zjbg">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.zjbg" :table-name="lc_lcform_1.tableName" column-name="zjbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.zjbg" :table-name="lc_lcform_1.tableName" column-name="zjbg" dialog-type="select" show-type="title" placeholder="请选择总结报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="试运行报告" prop="syxbg">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.syxbg" :table-name="lc_lcform_1.tableName" column-name="syxbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.syxbg" :table-name="lc_lcform_1.tableName" column-name="syxbg" dialog-type="select" show-type="title" placeholder="请选择试运行报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" prop="kfwj">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.kfwj" :table-name="lc_lcform_1.tableName" column-name="kfwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.kfwj" :table-name="lc_lcform_1.tableName" column-name="kfwj" dialog-type="select" show-type="title" placeholder="请选择开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="产品文档（操作手册等）" prop="cpwj">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.cpwj" :table-name="lc_lcform_1.tableName" column-name="cpwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.cpwj" :table-name="lc_lcform_1.tableName" column-name="cpwj" dialog-type="select" show-type="title" placeholder="请选择产品文档（操作手册等）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="采购证明" prop="cgzm">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.cgzm" :table-name="lc_lcform_1.tableName" column-name="cgzm" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.cgzm" :table-name="lc_lcform_1.tableName" column-name="cgzm" dialog-type="select" show-type="title" placeholder="请选择采购证明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="其它文档(如进度管理文档、运维方案等)" prop="qtwj">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.qtwj" :table-name="lc_lcform_1.tableName" column-name="qtwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.qtwj" :table-name="lc_lcform_1.tableName" column-name="qtwj" dialog-type="select" show-type="title" placeholder="请选择其它文档(如进度管理文档、运维方案等)" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1.form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtzt" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.zhbgxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.zhbgxtdg" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtzt" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.ybxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.ybxtdg" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统系统总数" prop="hxxtzt">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxxtzt" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxxtdg">
                            <template v-if="lc_lcform_1.isReadOnly"><span class="text-detail">{{ lc_lcform_1.form.hxxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1.form.hxxtdg" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="单个系统信息" prop="dgxtxx">
                            <template v-if="lc_lcform_1.isReadOnly"><RelatedField v-model="lc_lcform_1.form.dgxtxx" :table-name="lc_lcform_1.tableName" column-name="dgxtxx" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1.form.dgxtxx" :table-name="lc_lcform_1.tableName" column-name="dgxtxx" dialog-type="select" show-type="title" placeholder="请选择单个系统信息" /></template>
                          </el-form-item>
                        </el-col>
      </el-row>
    </el-form>

    <!-- 3. 流程审批操作面板：有待办任务时可办（查看页 / audit 模式） -->
    <div v-if="lc_lcform_1.canShowAuditActions" class="audit-panel-area">
      <el-divider content-position="left">工作流审批处理</el-divider>
      <el-form :model="lc_lcform_1.auditForm" :ref="(el) => { lc_lcform_1.auditFormRef = el }" label-width="120px" style="margin-top: 15px;">
        <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
          <el-input type="textarea" :rows="3" v-model="lc_lcform_1.auditForm.message" placeholder="请在此输入审核审批处理意见..." />
        </el-form-item>
        <el-form-item>
          <div class="audit-actions">
            <el-button type="success" icon="Check" @click="lc_lcform_1.handleAuditApprove">审批通过</el-button>
            <el-button type="danger" icon="Close" @click="lc_lcform_1.handleAuditReject">审批驳回</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <!-- 3.5 audit 模式保留下方审核记录（查看页已迁入 Tab） -->
    <div v-if="lc_lcform_1.innerMode === 'audit' && lc_lcform_1.isWorkflowEnabled && lc_lcform_1.instanceId" class="audit-record-area">
      <el-divider content-position="left">审核记录</el-divider>
      <LcAuditRecord :instance-id="lc_lcform_1.instanceId" />
    </div>

    <!-- 4. 底部标准保存操作按钮 -->
    <div v-if="!lc_lcform_1.isReadOnly" class="form-footer-actions">
      <el-button type="primary" :loading="lc_lcform_1.submitLoading" @click="lc_lcform_1.handleSubmit">保存</el-button>
      <el-button @click="lc_lcform_1.handleCancel">取消</el-button>
    </div>
    <div v-else-if="lc_lcform_1.innerMode === 'detail' || lc_lcform_1.innerMode === 'view'" class="form-footer-actions">
      <el-button v-if="lc_lcform_1.canShowSubmitReview" type="success" icon="Promotion" :loading="lc_lcform_1.submitReviewLoading" @click="lc_lcform_1.handleSubmitReview">提交审核</el-button>
      <el-button v-if="lc_lcform_1.canShowEditInView" type="primary" icon="Edit" @click="lc_lcform_1.handleSwitchToEdit">修改</el-button>
      <el-button @click="lc_lcform_1.handleCancel">返回</el-button>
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

<div class="lc-list-container" :class="`layout-${lc_lclist_1.layoutMode}`">
    <div class="lc-list-layout">
      

      

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_1.queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1.showSearch && lc_lclist_1.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_1.queryColumns.filter(col => col.columnName !== lc_lclist_1.treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :options="lc_lclist_1.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_1.isOptionsField(col)"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_1.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_1.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_1.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_1.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_1.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_1.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_1.showAdvancedQuery = true" v-if="lc_lclist_1.showAdvanced && lc_lclist_1.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_1.showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_1.selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_1.handleAdd" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_1.selectedRows.length !== 1" @click="lc_lclist_1.handleToolbarCopy" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchDelete" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchSubmitReview" v-if="lc_lclist_1.canOperate && lc_lclist_1.hasAuditStatus && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_1.selectedRows.length === 0" @click="lc_lclist_1.handleBatchAudit" v-if="lc_lclist_1.canOperate && lc_lclist_1.hasAuditStatus && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_1.handleImport" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_1.handleExport" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_1.showBatchDialog = true" v-if="lc_lclist_1.canOperate && lc_lclist_1.getButtonTypes(lc_lclist_1.normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_1.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_1.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_1.dataList"
              :key="row.id"
              :xs="lc_lclist_1.layoutMode === 'compact' ? 24 : 24"
              :sm="lc_lclist_1.layoutMode === 'compact' ? 24 : 12"
              :md="lc_lclist_1.layoutMode === 'compact' ? 24 : 8"
              :lg="lc_lclist_1.layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1.isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_1.handleCardClick(row)" @dblclick.stop="lc_lclist_1.canOperate && lc_lclist_1.shouldShowRowButton('edit', row) && lc_lclist_1.handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_1.listColumns.length > 0 ? (lc_lclist_1.isOptionsField(lc_lclist_1.listColumns[0]) ? lc_lclist_1.getLabel(lc_lclist_1.fieldOptions[lc_lclist_1.listColumns[0].columnName], row[lc_lclist_1.listColumns[0].columnName]) : (row[lc_lclist_1.listColumns[0].columnName] !== null ? row[lc_lclist_1.listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in lc_lclist_1.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="lc_lclist_1.isOptionsField(col)">{{ lc_lclist_1.getLabel(lc_lclist_1.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_1.hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_1.canOperate && lc_lclist_1.shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_1.handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_1.normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_1.shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_1.getButtonType(btn.type || btn)"
                        :icon="lc_lclist_1.getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_1.getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_1.handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_1.getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_1.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_1.showPagination && lc_lclist_1.total > 0"
          :total="lc_lclist_1.total"
          v-model:page="lc_lclist_1.queryParams.pageNum"
          v-model:limit="lc_lclist_1.queryParams.pageSize"
          @pagination="lc_lclist_1.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_1.formOpenType === 'dialog'"
      v-model="lc_lclist_1.formDialog.open"
      :title="lc_lclist_1.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_1.getList"
    >
      <dynamic-renderer v-if="lc_lclist_1.formDialog.open"
        :path="lc_lclist_1.formDialog.path"
        :mode="lc_lclist_1.formDialog.mode"
        :id="lc_lclist_1.formDialog.id"
        :extra-data="lc_lclist_1.formDialog.extraData"
        @success="lc_lclist_1.handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="lc_lclist_1.importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="lc_lclist_1.downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          :ref="(el) => { lc_lclist_1.uploadRef = el }"
          :action="lc_lclist_1.importUploadUrl"
          :auto-upload="false"
          :on-change="lc_lclist_1.handleImportFileChange"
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
        <el-button @click="lc_lclist_1.importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1.handleImportSubmit" :loading="lc_lclist_1.importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_1.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_1.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_1.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_1.batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_1.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_1.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_1.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_1.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_1.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_1.isOptionsField(lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field))"
            v-model="lc_lclist_1.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1.fieldOptions[lc_lclist_1.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'date' || lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_1.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'datetime' || lc_lclist_1.getBatchFieldCol(lc_lclist_1.batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_1.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_1.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_1.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1.handleBatchSubmit" :loading="lc_lclist_1.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_1.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_1.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_1.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :options="lc_lclist_1.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_1.isOptionsField(col)"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="lc_lclist_1.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_1.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_1.hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_1.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_1.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_1.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
          </div>
        </div>
      </section>
    </div>

    <div v-if="!lc_lcrelateformlist_1_loading && lc_lcrelateformlist_1_fieldConfigs.length === 0" class="empty-wrapper">
      <el-empty description="暂无关联表单配置" />
    </div>
  </div>

<!-- /LC_BLOCK -->
</div>
      <!-- /LC_BLOCK -->
    </div>
    <!-- /BLOCK -->
  </div>



</template>

<script setup>

import request, { download } from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer.vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { ref, computed, onMounted, watch, nextTick, provide, inject, unref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getRelateFields } from '@/api/lowCode/model'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'

/* --- createLcListRuntime（全页一份） --- */
function createLcListRuntime(opts = {}) {
  const o = (key, fallback) => {
    const v = opts[key];
    if (v === undefined || v === null) {
      return fallback;
    }
    return unref(v);
  };
  const emit = (...args) => {
    if (typeof opts.emit === 'function') {
      opts.emit(...args);
    }
  };
  const router = opts.router;
  const customDetailRoutePath = ref('');
  const metadataStore = useMetadataStore();
  const mapTypeToComponent = type => {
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
  const loading = ref(false);
  const showSearch = ref(o('showSearch', true));
  const columns = ref([]);
  const dataList = ref([]);
  const total = ref(0);
  const selectedRows = ref([]);


  // 搜索表单条件模型
  const queryParams = reactive({
    pageNum: 1,
    pageSize: o('pageSize', 10)
  });

  // 内置表单弹窗的状态管理
  const formDialog = reactive({
    open: false,
    title: '表单详情',
    path: '',
    mode: 'view',
    id: null,
    extraData: {}
  });

  // #region unpack-feature:import
  // 导入相关状态
  const importDialogVisible = ref(false);
  const importLoading = ref(false);
  const uploadRef = ref(null);
  const importFile = ref(null);
  // #endregion unpack-feature:import

  // 批量操作状态
  const showBatchDialog = ref(false);
  const batchSubmitting = ref(false);
  const batchForm = reactive({
    field: '',
    scope: 'selected',
    value: ''
  });

  // #region unpack-feature:advanced
  // 高级搜索状态
  const showAdvancedQuery = ref(false);
  const advancedParams = reactive({});
  // #endregion unpack-feature:advanced

  // 审核状态判断
  const hasAuditStatus = computed(() => {
    return listColumns.value.some(col => col.columnName === 'audit_status') || columns.value.some(col => col.columnName === 'audit_status');
  });

  // 可进行批量修改的字段
  const batchFields = computed(() => {
    return listColumns.value.filter(col => {
      return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) && !['image-upload', 'upload'].includes(col.componentType);
    });
  });
  const getBatchFieldCol = fieldName => {
    return batchFields.value.find(c => c.columnName === fieldName) || {};
  };

  // #region unpack-feature:advanced
  // 可用于高级搜索的字段
  const advancedSearchFields = computed(() => {
    return queryColumns.value.filter(col => {
      return !['id', 'audit_status'].includes(col.columnName);
    });
  });
  // #endregion unpack-feature:advanced

  // 筛选出可用于过滤条件 (isQuery === 1) 的字段
  const queryColumns = ref([]);
  // 筛选出可在列表 (isList === 1) 中呈现的字段
  const listColumns = ref([]);
  // 各字段对应的备选项字典映射
  const fieldOptions = reactive({});

  // 处理 rowButtons，支持字符串数组和对象数组两种格式
  const normalizedRowButtons = computed(() => {
    if (!o('rowButtons')) return ['view', 'edit', 'delete', 'submit', 'audit'];
    if (!Array.isArray(o('rowButtons'))) return ['view', 'edit', 'delete', 'submit', 'audit'];
    return o('rowButtons').map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: getDefaultLabel(btn)
        };
      }
      return btn;
    });
  });

  // 处理 toolbarButtons，支持字符串数组和对象数组两种格式
  const normalizedToolbarButtons = computed(() => {
    if (!o('toolbarButtons')) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    if (!Array.isArray(o('toolbarButtons'))) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    return o('toolbarButtons').map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: getDefaultToolLabel(btn)
        };
      }
      return btn;
    });
  });

  // 获取按钮默认标签
  const getDefaultLabel = type => {
    const labels = {
      'view': '查看',
      'edit': '编辑',
      'delete': '删除',
      'submit': '提审',
      'audit': '审核'
    };
    return labels[type] || type;
  };
  const getDefaultToolLabel = type => {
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

  // 获取按钮类型列表（用于兼容）
  const getButtonTypes = normalizedButtons => {
    if (!Array.isArray(normalizedButtons)) return [];
    return normalizedButtons.map(btn => {
      if (typeof btn === 'object' && btn !== null) {
        return btn.type;
      }
      return btn;
    });
  };

  // 获取按钮类型对应的 Element Plus 类型
  const getButtonType = type => {
    const typeMap = {
      'view': 'primary',
      'edit': 'primary',
      'delete': 'danger',
      'submit': 'success',
      'audit': 'warning'
    };
    return typeMap[type] || 'primary';
  };

  // 获取按钮图标
  const getButtonIcon = type => {
    const iconMap = {
      'view': 'View',
      'edit': 'Edit',
      'delete': 'Delete',
      'submit': 'Promotion',
      'audit': 'Checked'
    };
    return iconMap[type] || 'View';
  };

  // 是否有增删改查对应实体的入口（opts 可能是 Ref/computed/字面量，统一 unref）
  const canOperate = computed(() => {
    if (opts.canOperate !== undefined) return !!unref(opts.canOperate);
    return !!(o('tableName') || o('formPath'));
  });

  // 判断行按钮是否应该显示
  const shouldShowRowButton = (type, row) => {
    if (type === 'view') return true;
    if (!canOperate.value) return false;
    if (type === 'edit' || type === 'delete') {
      if (hasAuditStatus.value && ['1', '2'].includes(row.audit_status)) {
        return false;
      }
      return true;
    }
    if (type === 'submit') {
      return hasAuditStatus.value && (row.audit_status == '0' || !row.audit_status);
    }
    if (type === 'audit') {
      return hasAuditStatus.value && row.audit_status == '1';
    }
    return true;
  };

  // 处理行按钮操作
  const handleRowAction = (type, row) => {
    switch (type) {
      case 'view':
        handleView(row);
        break;
      case 'edit':
        handleEdit(row);
        break;
      case 'delete':
        handleDelete(row);
        break;
      case 'submit':
        handleSubmit(row);
        break;
      case 'audit':
        handleAudit(row);
        break;
      default:
        // 自定义按钮可以通过事件监听
        emit('custom-action', {
          type,
          row
        });
    }
  };


  // 获取通用写/删接口的主物理表名
  const getActionTableName = () => {
    if (o('tableName')) return o('tableName');
    if (o('formPath')) {
      // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
      const match = o('formPath').match(/\/dynamic\/([a-zA-Z0-9_]+)/);
      if (match && match[1]) return match[1];

      // 如果形式就是表名，直接返回
      if (!o('formPath').includes('/')) return o('formPath');
    }
    return '';
  };

  // 自动补全应用级路由前缀 (低代码多租户应用支持)
  const getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };

  // 解析并格式化表单路径
  const resolveFormPath = (mode, row = {}) => {
    let path = o('formPath');

    // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
    if (!path) {
      if (customDetailRoutePath.value) {
        path = customDetailRoutePath.value;
      } else if (o('tableName')) {
        path = `/dynamic/${o('tableName')}/form`;
      }
    }
    if (!path) return '';

    // 2. 如果只是表名，自动包装为标准的低代码动态路由
    if (!path.includes('/')) {
      path = `/dynamic/${path}/form`;
    }

    // 3. 处理参数占位符替换
    let targetPath = path;
    if (targetPath.includes(':mode')) {
      targetPath = targetPath.replace(':mode', mode);
    }
    if (targetPath.includes(':id') && row.id) {
      targetPath = targetPath.replace(':id', row.id);
    }

    // 4. 若无问号，智能补全基础 Query
    if (!targetPath.includes('?')) {
      if (mode === 'add') {
        targetPath += `?mode=${mode}`;
      } else if (row.id) {
        targetPath += `?id=${row.id}&mode=${mode}`;
      }
    }
    return targetPath;
  };

  // 内置流程统一打开表单
  const openForm = (mode, row = {}) => {
    emit(mode, row);
    const path = resolveFormPath(mode, row);
    if (!path) return;
    if (o('formOpenType') === 'dialog') {
      const rendererPath = path.split('?')[0];
      formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情';
      formDialog.path = rendererPath;
      formDialog.mode = mode;
      formDialog.id = row.id || null;
      formDialog.extraData = o('extraFormData') || {};
      formDialog.open = true;
    } else if (o('formOpenType') === 'router') {
      router.push(getRoutePath(path));
    } else if (o('formOpenType') === '_blank') {
      const resolved = router.resolve(getRoutePath(path));
      window.open(resolved.href, '_blank');
    }
  };

  // 弹窗提交成功后自动回调刷新
  const handleFormSuccess = async recordId => {
    const ed = formDialog.extraData || {};
    // 反向关联绑定：新增模式下，自动在中间表建立主表→子表关联
    if (formDialog.mode === 'add' && recordId && ed._relateMainTable && ed._relateMainId && ed._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: ed._relateMainTable,
            mainId: ed._relateMainId,
            fieldName: ed._relateFieldName,
            relateTable: o('tableName'),
            relateIds: [recordId]
          }
        });
      } catch (e) {
        console.error('绑定反向关联失败:', e);
      }
    }
    formDialog.open = false;
  };

  // 判断是否是需要翻译的选项列
  const isOptionsField = col => {
    if (!col || !col.componentType) return false;
    if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
    return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
  };

  // 选项标签反查与逗号拼接
  const getLabel = (options, value) => {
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

  // 图片预览路径转换
  const getImgPreviewUrl = val => {
    if (!val) return '';
    const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
    const firstFile = val.split(',')[0];
    return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
  };

  // 选项列数据初始化获取（text 用 options，remote 用分类树）
  const loadFieldOptions = async col => {
    const optionType = col.optionType === 'text' ? 'text' : 'remote';
    if (optionType === 'text') {
      if (col.options) {
        try {
          const parsed = JSON.parse(col.options);
          if (Array.isArray(parsed)) {
            fieldOptions[col.columnName] = parsed;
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
          fieldOptions[col.columnName] = opts;
          return;
        }
      }
      fieldOptions[col.columnName] = [];
      return;
    }
    const categoryTable = getActionTableName() || 'dataService';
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
        fieldOptions[col.columnName] = Array.isArray(rootChildren) ? rootChildren : [rootChildren];
      }
    } catch (e) {
      console.error(`列表加载字段 ${col.columnName} 下拉选项失败:`, e);
    }
  };

  // 加载模型列表列及查询列配置元数据
  const loadMetadata = async () => {
    loading.value = true;
    try {
      // 1. 若外部有手动配置列及查询参数，直接使用外部配置
      if (o('customColumns')) {
        listColumns.value = o('customColumns');
      }
      if (o('customQueryColumns')) {
        queryColumns.value = o('customQueryColumns');
      }

      // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
      if (o('serviceCode') && (!o('customColumns') || !o('customQueryColumns'))) {
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}/config`,
          method: 'get'
        });
        if (res.code === 200 && res.data) {
          const config = res.data;

          // 解析请求参数绑定为查询项
          if (!o('customQueryColumns') && config.reqParamsJson) {
            try {
              const reqFields = JSON.parse(config.reqParamsJson);
              if (Array.isArray(reqFields)) {
                queryColumns.value = reqFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析请求参数定义 JSON 失败:", e);
            }
          }

          // 解析响应参数绑定为表格列
          if (!o('customColumns') && config.resParamsJson) {
            try {
              const resFields = JSON.parse(config.resParamsJson);
              if (Array.isArray(resFields)) {
                listColumns.value = resFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析响应参数定义 JSON 失败:", e);
            }
          }
        }
      }
      // 3. 传统物理表模式元数据加载
      else if (o('tableName') && !o('serviceCode')) {
        const columnsData = await metadataStore.getBusinessColumns(o('tableName'));
        if (columnsData) {
          columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          if (!o('customQueryColumns')) {
            queryColumns.value = columns.value.filter(col => col.isQuery === 1);
          }
          if (!o('customColumns')) {
            listColumns.value = columns.value.filter(col => col.isList === 1);
          }
        }
      }

      // 提取查询列模型对象初值并绑定
      queryColumns.value.forEach(col => {
        if (queryParams[col.columnName] === undefined) {
          queryParams[col.columnName] = '';
        }
      });


      // 异步加载所有有选项列的字典值
      for (const col of listColumns.value) {
        if (isOptionsField(col)) {
          await loadFieldOptions(col);
        }
      }
      for (const col of queryColumns.value) {
        if (isOptionsField(col) && !fieldOptions[col.columnName]) {
          await loadFieldOptions(col);
        }
      }

      // #region unpack-feature:advanced
      // 初始化高级搜索表单参数
      advancedSearchFields.value.forEach(col => {
        if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
          advancedParams[col.columnName + '_range'] = [];
        } else {
          advancedParams[col.columnName] = '';
        }
      });
      if (hasAuditStatus.value) {
        advancedParams.audit_status = '';
      }
      // #endregion unpack-feature:advanced
    } catch (e) {
      console.error('获取列表配置元数据失败:', e);
    } finally {
      loading.value = false;
    }
  };

  /** 空串/null/undefined 不参与合并，避免盖掉 defaultQueryParams（导航树/外层过滤） */
  const omitEmptyQueryValues = params => {
    const result = {};
    if (!params) return result;
    Object.keys(params).forEach(key => {
      const val = params[key];
      if (val !== '' && val !== null && val !== undefined) {
        result[key] = val;
      }
    });
    return result;
  };

  // 请求数据列表数据
  // 请求参数直接内联，避免局部变量与 handleExport 同名后被 dedupe/优化误删
  const getList = async () => {
    loading.value = true;
    try {
      // A. 数据服务接口模式
      if (o('serviceCode')) {
        const payload = {
          page: queryParams.pageNum,
          perPage: queryParams.pageSize,
          ...o('defaultQueryParams'),
          ...omitEmptyQueryValues(queryParams)
        };
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}`,
          method: 'post',
          data: payload
        });
        if (res.code === 200) {
          const rows = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          dataList.value = rows;
          total.value = res.total || res.data && res.data.total || (Array.isArray(res.data) ? res.data.length : 0) || 0;

          // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
          if (listColumns.value.length === 0 && rows.length > 0) {
            const firstRow = rows[0];
            listColumns.value = Object.keys(firstRow).filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key)).map(key => ({
              columnName: key,
              columnComment: o('labelsMap')[key] || key,
              componentType: 'text'
            }));
          }
        }
      }
      // B. 传统物理表 CRUD 模式
      else if (o('tableName')) {
        const res = await request({
          url: `/lowCode/data/${o('tableName')}/list`,
          method: 'get',
          params: {
            ...o('defaultQueryParams'),
            ...omitEmptyQueryValues(queryParams)
          }
        });
        if (res.code === 200) {
          dataList.value = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || res.data && res.data.total || 0;
        }
      }
    } catch (e) {
      console.error('获取列表数据失败:', e);
    } finally {
      loading.value = false;
    }
  };

  // 行勾选改变事件
  const handleSelectionChange = selection => {
    selectedRows.value = selection;
    emit('selection-change', selection);
  };

  // 判断卡片是否被选中
  const isSelected = row => {
    return selectedRows.value.some(item => item.id === row.id);
  };

  // 卡片点击事件（切换选中状态）
  const handleCardClick = row => {
    const index = selectedRows.value.findIndex(item => item.id === row.id);
    if (index !== -1) {
      // 已选中，取消选中
      selectedRows.value.splice(index, 1);
    } else {
      // 未选中，添加选中
      selectedRows.value.push(row);
    }
    emit('selection-change', [...selectedRows.value]);
    emit('row-click', row);
  };

  // 触发查询
  const handleQuery = () => {
    queryParams.pageNum = 1;
    getList();
  };

  // 重置查询
  const resetQuery = () => {
    queryColumns.value.forEach(col => {
      delete queryParams[col.columnName];
    });
    // #region unpack-feature:advanced
    handleAdvancedReset();
    // #endregion unpack-feature:advanced
    queryParams.pageNum = 1;
    getList();
  };

  // 工具栏/操作列行为抛出
  const handleAdd = () => openForm('add');
  const handleView = row => openForm('view', row);
  const handleEdit = row => openForm('edit', row);
  const handleCopy = row => openForm('copy', row);
  const handleToolbarCopy = () => {
    if (selectedRows.value.length === 1) {
      handleCopy(selectedRows.value[0]);
    }
  };

  // 行数据单条删除逻辑
  const handleDelete = async row => {
    const actionTable = getActionTableName();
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
        getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('删除单条数据失败:', e);
    }
  };

  // 批量数据删除逻辑
  const handleBatchDelete = async () => {
    const actionTable = getActionTableName();
    if (selectedRows.value.length === 0) {
      ElMessage.warning('请先勾选要删除的数据');
      return;
    }
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法批量删除');
      return;
    }
    const ids = selectedRows.value.map(row => row.id).filter(Boolean);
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
        selectedRows.value = [];
        getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('批量删除异常:', e);
    }
  };

  // 导出文件操作
  const handleExport = () => {
    const actionTable = getActionTableName();
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法导出');
      return;
    }
    download(`/lowCode/data/${actionTable}/export`, {
      ...(o('defaultQueryParams') || {}),
      ...omitEmptyQueryValues(queryParams)
    }, `列表_${Date.now()}.xlsx`, {
      method: 'get'
    });
  };

  // 获取自定义详情页信息
  const loadCustomDetailPage = async () => {
    const tableName = getActionTableName();
    if (!tableName) return;
    try {
      const res = await getCustomDetailPage({
        tableName,
        terminalType: 'pc'
      });
      if (res.code === 200 && res.data) {
        customDetailRoutePath.value = res.data;
      }
    } catch (e) {
      console.error('获取自定义详情页配置失败:', e);
    }
  };
  const applyColumnsAfterMeta = async () => {
    queryColumns.value.forEach(col => {
      if (queryParams[col.columnName] === undefined) {
        queryParams[col.columnName] = '';
      }
    });
    for (const col of listColumns.value) {
      if (isOptionsField(col)) {
        await loadFieldOptions(col);
      }
    }
    for (const col of queryColumns.value) {
      if (isOptionsField(col) && !fieldOptions[col.columnName]) {
        await loadFieldOptions(col);
      }
    }
    // #region unpack-feature:advanced
    advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        advancedParams[col.columnName + '_range'] = [];
      } else {
        advancedParams[col.columnName] = '';
      }
    });
    if (hasAuditStatus.value) {
      advancedParams.audit_status = '';
    }
    // #endregion unpack-feature:advanced
  };
  onMounted(async () => {
    const staticColumns = o('staticColumns');
    if (staticColumns && Array.isArray(staticColumns)) {
      loading.value = true;
      try {
        listColumns.value = staticColumns.filter(c => c.isList === 1);
        queryColumns.value = staticColumns.filter(c => c.isQuery === 1);
        columns.value = [...staticColumns];
        await applyColumnsAfterMeta();
      } catch (e) {
        console.error('应用静态列配置失败:', e);
      } finally {
        loading.value = false;
      }
    } else {
      await loadMetadata();
    }
    await getList();
    await loadCustomDetailPage();
  });

  // 监听外层传入默认过滤参数变化
  watch(() => o('defaultQueryParams'), () => {
    handleQuery();
  }, {
    deep: true
  });

  // 解包后共享单例：用 computed 追踪 opts getter（activeField.relate / columnName）
  const boundTableName = computed(() => o('tableName', '') || '');
  const boundInstanceKey = computed(() => {
    const k = o('key');
    return k == null || k === '' ? '' : String(k);
  });
  const reloadListForBind = async () => {
    const staticCols = o('staticColumns');
    if (staticCols && Array.isArray(staticCols)) {
      listColumns.value = staticCols.filter(c => c.isList === 1);
      queryColumns.value = staticCols.filter(c => c.isQuery === 1);
      columns.value = [...staticCols];
      await applyColumnsAfterMeta();
    } else {
      await loadMetadata();
    }
    await getList();
    await loadCustomDetailPage();
  };

  // 嵌套 relate 共享面板：tableName 随 activeTab 变化时重载（解包前靠 :key 重挂载）
  watch(boundTableName, async (table, prev) => {
    if (!table || table === prev) return;
    await reloadListForBind();
  });

  // 对齐解包前 <lc-list :key="list_${columnName}">：字段切换时强制重载元数据+列表
  watch(boundInstanceKey, async (k, prev) => {
    if (!k || k === prev) return;
    await reloadListForBind();
  });

  // customColumns 随 activeField.subColumns 变化（同表不同字段时 tableName 可能不变）
  watch(() => o('customColumns'), async (cols, prev) => {
    if (cols === prev) return;
    if (!boundTableName.value) return;
    await reloadListForBind();
  }, {
    deep: true
  });
  watch(() => o('showSearch'), val => {
    showSearch.value = val;
  });
  watch(() => o('pageSize'), val => {
    queryParams.pageSize = val || 10;
    handleQuery();
  });

  // #region unpack-feature:import
  // --- 导入功能实现 ---
  const importUploadUrl = computed(() => {
    const table = getActionTableName();
    const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
    return baseUrl + `/lowCode/data/${table}/import`;
  });
  const handleImport = () => {
    importFile.value = null;
    uploadRef.value?.clearFiles?.();
    importDialogVisible.value = true;
  };
  const downloadTemplate = () => {
    const table = getActionTableName();
    if (!table) {
      ElMessage.warning('未配置表名，无法下载导入模板');
      return;
    }
    download(`/lowCode/data/${table}/importTemplate`, {}, `导入模板_${Date.now()}.xlsx`, {
      method: 'get'
    });
  };
  const handleImportFileChange = file => {
    importFile.value = file.raw;
  };
  const handleImportSubmit = async () => {
    if (!importFile.value) {
      ElMessage.warning('请选择要导入的文件');
      return;
    }
    importLoading.value = true;
    try {
      const table = getActionTableName();
      if (!table) {
        ElMessage.warning('未配置表名，无法导入');
        return;
      }
      const formData = new FormData();
      formData.append('file', importFile.value);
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
        importDialogVisible.value = false;
        getList();
      } else {
        ElMessage.error(res.msg || '数据导入失败');
      }
    } catch (e) {
      console.error('导入数据出错:', e);
      ElMessage.error('导入失败');
    } finally {
      importLoading.value = false;
    }
  };
  // #endregion unpack-feature:import

  // --- 批量修改功能实现 ---
  const handleBatchSubmit = async () => {
    if (!batchForm.field) {
      ElMessage.warning('请选择要批量修改的字段');
      return;
    }
    if (batchForm.value === undefined || batchForm.value === '') {
      ElMessage.warning('请输入新值');
      return;
    }
    let targetIds = [];
    if (batchForm.scope === 'selected') {
      targetIds = selectedRows.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('请先选择要修改的数据行');
        return;
      }
    } else {
      targetIds = dataList.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('当前列表无数据');
        return;
      }
    }
    batchSubmitting.value = true;
    try {
      const table = getActionTableName();
      if (!table) {
        ElMessage.warning('未配置表名，无法批量修改');
        return;
      }
      const payload = targetIds.map(id => ({
        id,
        [batchForm.field]: batchForm.value
      }));
      const res = await request({
        url: `/lowCode/data/${table}/batch`,
        method: 'put',
        data: payload
      });
      if (res.code === 200) {
        ElMessage.success('批量更新成功');
        showBatchDialog.value = false;
        getList();
      } else {
        ElMessage.error(res.msg || '批量更新失败');
      }
    } catch (e) {
      console.error('批量修改发生异常:', e);
    } finally {
      batchSubmitting.value = false;
    }
  };

  // --- 审核/工作流审批功能实现 ---
  const getModelId = async () => {
    const table = getActionTableName();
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
  const showBatchFlowResult = (res, actionLabel) => {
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
    getList();
  };
  const handleSubmit = async row => {
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await getModelId();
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
        getList();
      } else {
        ElMessage.error(res.msg || '提交审核失败');
      }
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const handleAudit = row => {
    openForm('audit', row);
  };
  const handleBatchSubmitReview = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“待提交”状态的数据');
      return;
    }
    try {
      await ElMessageBox.confirm(`确认批量提交这 ${rows.length} 条数据进行审核吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await getModelId();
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
      showBatchFlowResult(res, '批量提审');
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const handleBatchAudit = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '1');
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“审核中”状态的数据');
      return;
    }
    try {
      const modelId = await getModelId();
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
      showBatchFlowResult(res, '批量审核');
    } catch (e) {
      if (e !== 'cancel') {
        console.error(e);
        ElMessage.error('获取待办任务失败或批量审核失败');
      }
    }
  };

  // #region unpack-feature:advanced
  // --- 高级搜索功能实现 ---
  const handleAdvancedQuery = () => {
    advancedSearchFields.value.forEach(col => {
      const rangeVal = advancedParams[col.columnName + '_range'];
      if ((col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) && Array.isArray(rangeVal) && rangeVal.length === 2) {
        queryParams[col.columnName] = `${rangeVal[0]},${rangeVal[1]}`;
      } else if (advancedParams[col.columnName] !== undefined && advancedParams[col.columnName] !== '') {
        queryParams[col.columnName] = advancedParams[col.columnName];
      } else {
        queryParams[col.columnName] = '';
      }
    });
    if (hasAuditStatus.value) {
      if (advancedParams.audit_status !== undefined && advancedParams.audit_status !== '') {
        queryParams.audit_status = advancedParams.audit_status;
      } else {
        queryParams.audit_status = '';
      }
    }
    showAdvancedQuery.value = false;
    queryParams.pageNum = 1;
    getList();
  };
  const handleAdvancedReset = () => {
    advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        advancedParams[col.columnName + '_range'] = [];
      } else {
        advancedParams[col.columnName] = '';
      }
      delete queryParams[col.columnName];
    });
    if (hasAuditStatus.value) {
      advancedParams.audit_status = '';
      delete queryParams.audit_status;
    }
  };
  // #endregion unpack-feature:advanced
  // 模板配置项：解包后绑 lc_lclist_N.xxx，与薄壳裸 props 对齐
  const layoutMode = computed(() => o('layoutMode', 'standard') || 'standard');
  const treeRelationField = computed(() => o('treeRelationField', 'categoryId') || 'categoryId');
  const formOpenType = computed(() => o('formOpenType', 'dialog') || 'dialog');
  const viewType = computed(() => o('viewType', 'card') || 'card');
  const showOperations = computed(() => !!o('showOperations', false));
  const showToolbar = computed(() => o('showToolbar', true) !== false);
  const showPagination = computed(() => o('showPagination', true) !== false);
  // #region unpack-feature:advanced
  const showAdvanced = computed(() => o('showAdvanced', true) !== false);
  // #endregion unpack-feature:advanced
  const extraFormData = computed(() => o('extraFormData', {}) || {});
  const hasCardActions = computed(() => {
    if (opts.hasOperationSlot) return true;
    if (o('showOperations')) return true;
    const buttons = o('rowButtons');
    if (!buttons || !Array.isArray(buttons)) return true;
    return buttons.length > 0;
  });
  return reactive({
    loading,
    showSearch,
    columns,
    dataList,
    total,
    selectedRows,
    queryParams,
    formDialog,
    // #region unpack-feature:import
    importDialogVisible,
    importLoading,
    uploadRef,
    importFile,
    // #endregion unpack-feature:import
    showBatchDialog,
    batchSubmitting,
    batchForm,
    // #region unpack-feature:advanced
    showAdvancedQuery,
    advancedParams,
    advancedSearchFields,
    // #endregion unpack-feature:advanced
    hasAuditStatus,
    batchFields,
    getBatchFieldCol,
    queryColumns,
    listColumns,
    fieldOptions,
    normalizedRowButtons,
    normalizedToolbarButtons,
    getDefaultLabel,
    getDefaultToolLabel,
    getButtonTypes,
    getButtonType,
    getButtonIcon,
    shouldShowRowButton,
    handleRowAction,
    canOperate,
    layoutMode,
    treeRelationField,
    formOpenType,
    viewType,
    showOperations,
    showToolbar,
    showPagination,
    // #region unpack-feature:advanced
    showAdvanced,
    handleAdvancedQuery,
    handleAdvancedReset,
    // #endregion unpack-feature:advanced
    extraFormData,
    hasCardActions,
    getActionTableName,
    getRoutePath,
    resolveFormPath,
    openForm,
    handleFormSuccess,
    isOptionsField,
    getLabel,
    getImgPreviewUrl,
    loadFieldOptions,
    loadMetadata,
    getList,
    handleSelectionChange,
    isSelected,
    handleCardClick,
    handleQuery,
    resetQuery,
    handleAdd,
    handleView,
    handleEdit,
    handleCopy,
    handleToolbarCopy,
    handleDelete,
    handleBatchDelete,
    handleExport,
    loadCustomDetailPage,
    // #region unpack-feature:import
    importUploadUrl,
    handleImport,
    downloadTemplate,
    handleImportFileChange,
    handleImportSubmit,
    // #endregion unpack-feature:import
    handleBatchSubmit,
    getModelId,
    handleSubmit,
    handleAudit,
    handleBatchSubmitReview,
    handleBatchAudit,
    customDetailRoutePath,
    reloadFromBind: reloadListForBind
  });
}

/* --- createLcFormRuntime（全页一份） --- */
function createLcFormRuntime(opts = {}) {
  const o = (key, fallback) => {
    const v = opts[key];
    if (v === undefined || v === null) {
      return fallback;
    }
    return unref(v);
  };
  const emit = (...args) => {
    if (typeof opts.emit === 'function') {
      opts.emit(...args);
    }
  };
  const route = opts.route || {};
  const metadataStore = useMetadataStore();
  function safeJsonParse(str) {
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
  function resolveRecordId(id) {
    if (id == null || id === '') return id;
    if (typeof id === 'object') return id.id ?? id.recordId ?? null;
    return id;
  }
  function resolveMode(mode) {
    if (mode == null || mode === '') return 'add';
    if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add');
    return String(mode);
  }
  const effectiveId = computed(() => resolveRecordId(o('id')));
  const loading = ref(false);
  const submitLoading = ref(false);
  const columns = ref([]);
  const form = reactive({});
  const formRef = ref(null);
  const auditForm = reactive({
    message: ''
  });
  const auditFormRef = ref(null);
  const modelId = ref(null);
  const isWorkflowEnabled = ref(false);
  const instanceId = ref(null);
  const resolvedTaskId = ref(null);
  const submitReviewLoading = ref(false);
  const innerMode = ref('add');
  watch(() => o('mode'), newVal => {
    innerMode.value = resolveMode(newVal);
  }, {
    immediate: true
  });
  const handleSwitchToEdit = () => {
    innerMode.value = 'edit';
    emit('edit');
  };
  const UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video'];
  const isReadOnly = computed(() => innerMode.value === 'detail' || innerMode.value === 'view' || innerMode.value === 'audit');
  const FULL_ROW_COMPONENT_TYPES = ['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark', 'upload-file', 'file', 'image', 'upload-image', 'input-relate', 'related', 'relate-user', 'relate-dept', ...UPLOAD_COMPONENTS];
  const isRelateFullRowCol = col => {
    const t = col.componentType || '';
    if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
    return !!(col.relate && String(col.relate).trim());
  };
  const isRelateFormCol = col => {
    const t = col.componentType || '';
    if (t === 'input-relate' || t === 'related') return true;
    return !!(col.relate && String(col.relate).trim());
  };
  const getColSpan = col => {
    if (isRelateFullRowCol(col)) return 24;
    if (FULL_ROW_COMPONENT_TYPES.includes(col.componentType)) return 24;
    if (col.span != null && col.span !== '') {
      const n = Number(col.span);
      if (!Number.isNaN(n) && n > 0) {
        return Math.min(24, Math.max(1, n));
      }
    }
    return 12;
  };
  const activeColumns = computed(() => {
    return columns.value.filter(col => {
      if (innerMode.value === 'add' || innerMode.value === 'copy') {
        return col.isInsert === 1;
      } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
        return col.isDetail === 1;
      } else if (innerMode.value === 'detail' || innerMode.value === 'view' || innerMode.value === 'audit') {
        return col.isDetail === 1;
      }
      return true;
    });
  });
  const baseInfoColumns = computed(() => activeColumns.value.filter(col => !isRelateFormCol(col)));
  const relateFormColumns = computed(() => activeColumns.value.filter(col => isRelateFormCol(col)));
  const hasRelateFormCols = computed(() => relateFormColumns.value.length > 0);
  const viewActiveTab = ref('base');
  const isViewMode = computed(() => innerMode.value === 'detail' || innerMode.value === 'view');
  const showViewTabs = computed(() => {
    return isViewMode.value && effectiveId.value != null && effectiveId.value !== '' && (hasRelateFormCols.value || !!instanceId.value);
  });
  const showViewRelateTabs = showViewTabs;
  const canShowSubmitReview = computed(() => {
    if (!isViewMode.value || !isWorkflowEnabled.value) return false;
    const status = form.audit_status;
    return status == '0' || status === 0 || status == null || status === '';
  });
  const canShowEditInView = computed(() => {
    const status = form.audit_status;
    return !['1', '2', 1, 2].includes(status);
  });
  const canShowAuditActions = computed(() => {
    if (!isWorkflowEnabled.value || !resolvedTaskId.value) return false;
    return isViewMode.value || innerMode.value === 'audit';
  });
  const rules = computed(() => {
    const r = {};
    activeColumns.value.forEach(col => {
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
  const fieldOptions = reactive({});
  const isOptionsField = col => {
    return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col.componentType);
  };
  const getLabel = (options, value) => {
    if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
    let valArr = value;
    if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try {
        valArr = safeJsonParse(value);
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
  const getUploadAction = () => `/lowCode/file/upload/${o('tableName')}`;
  const applyColumnsData = async columnsData => {
    if (!columnsData) return;
    const list = Array.isArray(columnsData) ? columnsData : columnsData.records || [];
    columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
    for (const col of columns.value) {
      if (isOptionsField(col)) {
        await loadFieldOptions(col);
      }
    }
  };
  const loadModelColumns = async () => {
    loading.value = true;
    try {
      const columnsData = await metadataStore.getBusinessColumns(o('tableName'));
      await applyColumnsData(columnsData);
    } catch (e) {
      console.error('加载低代码元数据失败:', e);
    } finally {
      loading.value = false;
    }
  };
  const applyStaticColumns = async () => {
    const staticColumns = o('staticColumns');
    if (!staticColumns || !Array.isArray(staticColumns)) return false;
    loading.value = true;
    try {
      await applyColumnsData(staticColumns);
    } catch (e) {
      console.error('应用静态列配置失败:', e);
    } finally {
      loading.value = false;
    }
    return true;
  };
  const loadFieldOptions = async col => {
    const optionType = col.optionType === 'text' ? 'text' : 'remote';
    if (optionType === 'text') {
      if (col.options) {
        try {
          const parsed = JSON.parse(col.options);
          if (Array.isArray(parsed)) {
            fieldOptions[col.columnName] = parsed;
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
          fieldOptions[col.columnName] = opts;
          return;
        }
      }
      fieldOptions[col.columnName] = [];
      return;
    }
    if (col.componentType === 'relate-dept' || col.componentType === 'dept') {
      try {
        const res = await request({
          url: '/system/user/deptTree',
          method: 'get'
        });
        if (res.code === 200 && res.data) {
          fieldOptions[col.columnName] = res.data;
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
          categoryType: `${o('tableName')}_${col.columnName}`
        }
      });
      if (res.code === 200 && res.data) {
        const data = res.data;
        if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes(col.componentType)) {
          fieldOptions[col.columnName] = data && data.length > 0 && data[0].children ? data[0].children : data || [];
        } else {
          fieldOptions[col.columnName] = data || [];
        }
      }
    } catch (e) {
      console.error(`加载字段 ${col.columnName} 下拉树失败:`, e);
    }
  };
  const loadRecordData = async () => {
    Object.keys(form).forEach(key => delete form[key]);
    if (!effectiveId.value || innerMode.value === 'add') return;
    loading.value = true;
    try {
      const res = await request({
        url: `/lowCode/data/${o('tableName')}/${effectiveId.value}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        const row = res.data;
        columns.value.forEach(col => {
          if (UPLOAD_COMPONENTS.includes(col.componentType)) {
            if (row[col.columnName] && typeof row[col.columnName] === 'string') {
              try {
                row[col.columnName] = safeJsonParse(row[col.columnName]);
              } catch (e) {
                row[col.columnName] = [];
              }
            } else if (!row[col.columnName]) {
              row[col.columnName] = [];
            }
          }
        });
        Object.assign(form, row);
        if (innerMode.value === 'copy') {
          if (form.id) delete form.id;
        }
      }
    } catch (e) {
      console.error('加载业务详情数据失败:', e);
    } finally {
      loading.value = false;
    }
  };
  const loadModelTableInfo = async () => {
    try {
      const res = await request({
        url: '/api/lc/model/table/page',
        method: 'get',
        params: {
          tableName: o('tableName')
        }
      });
      if (res.code === 200 && res.data) {
        const rows = res.data.rows || res.data.records || [];
        if (rows.length > 0) {
          modelId.value = rows[0].id;
          isWorkflowEnabled.value = rows[0].isWorkflowEnabled === '1';
        } else {
          modelId.value = null;
          isWorkflowEnabled.value = false;
        }
      }
    } catch (e) {
      console.error('查询模型表配置失败:', e);
    }
  };
  const loadInstanceId = async () => {
    if (!effectiveId.value || !isWorkflowEnabled.value || innerMode.value === 'add') {
      instanceId.value = null;
      return;
    }
    if (innerMode.value === 'audit' && route.query?.instanceId) {
      instanceId.value = route.query.instanceId;
      return;
    }
    try {
      const res = await request({
        url: '/api/lc/flow/instanceId',
        method: 'get',
        params: {
          tableName: o('tableName'),
          recordId: effectiveId.value
        }
      });
      if (res.code === 200 && res.data) {
        instanceId.value = res.data;
      } else {
        instanceId.value = null;
      }
    } catch (e) {
      console.error('获取工作流实例 ID 失败:', e);
      instanceId.value = null;
    }
  };
  const loadTodoTask = async () => {
    resolvedTaskId.value = null;
    if (!effectiveId.value || !modelId.value || !isWorkflowEnabled.value) return;
    if (innerMode.value === 'add' || innerMode.value === 'copy') return;
    try {
      const todoRes = await request({
        url: '/flow/execute/toDoPage',
        method: 'get',
        params: {
          pageNum: 1,
          pageSize: 999
        }
      });
      const businessId = `${modelId.value}:${effectiveId.value}`;
      const hit = (todoRes.rows || []).find(task => String(task.businessId) === businessId);
      if (hit) {
        resolvedTaskId.value = hit.id;
      }
    } catch (e) {
      console.error('匹配待办任务失败:', e);
      resolvedTaskId.value = null;
    }
  };
  const handleSubmit = async () => {
    if (!formRef.value) return;
    await formRef.value.validate(async valid => {
      if (!valid) return;
      submitLoading.value = true;
      try {
        const postData = {
          ...form,
          ...o('extraData', {})
        };
        columns.value.forEach(col => {
          if (UPLOAD_COMPONENTS.includes(col.componentType)) {
            if (Array.isArray(postData[col.columnName])) {
              postData[col.columnName] = JSON.stringify(postData[col.columnName]);
            }
          }
        });
        let res;
        if (innerMode.value === 'add' || innerMode.value === 'copy') {
          res = await request({
            url: `/lowCode/data/${o('tableName')}`,
            method: 'post',
            data: postData
          });
        } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
          res = await request({
            url: `/lowCode/data/${o('tableName')}/${effectiveId.value}`,
            method: 'put',
            data: postData
          });
        }
        if (res && res.code === 200) {
          ElMessage.success('保存成功');
          emit('success', res.data);
          emit('save-success', res.data);
        }
      } catch (e) {
        console.error('表单提交失败:', e);
      } finally {
        submitLoading.value = false;
      }
    });
  };
  const handleCancel = () => {
    emit('cancel');
    const rootEl = typeof opts.getRootEl === 'function' ? opts.getRootEl() : null;
    const dialogEl = rootEl && rootEl.closest('.el-dialog');
    const drawerEl = rootEl && rootEl.closest('.el-drawer');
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
    } else if (typeof opts.closePage === 'function') {
      opts.closePage(route);
    } else {
      window.history.back();
    }
  };
  const handleSubmitReview = async () => {
    if (!modelId.value || !effectiveId.value) {
      ElMessage.error('无法获取模型或记录信息，无法提审');
      return;
    }
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      submitReviewLoading.value = true;
      const res = await request({
        url: '/api/lc/flow/submit',
        method: 'post',
        data: {
          modelId: modelId.value,
          recordId: effectiveId.value
        }
      });
      if (res.code === 200) {
        ElMessage.success('提交审核成功');
        await loadRecordData();
        await loadInstanceId();
        await loadTodoTask();
        emit('success', res.data);
      } else {
        ElMessage.error(res.msg || '提交审核失败');
      }
    } catch (e) {
      if (e !== 'cancel') console.error('提交审核失败:', e);
    } finally {
      submitReviewLoading.value = false;
    }
  };
  const handleAuditApprove = async () => {
    if (!auditFormRef.value || !resolvedTaskId.value) return;
    await auditFormRef.value.validate(async valid => {
      if (!valid) return;
      loading.value = true;
      try {
        const res = await request({
          url: '/api/lc/flow/approve',
          method: 'post',
          data: {
            taskId: resolvedTaskId.value,
            modelId: modelId.value,
            recordId: effectiveId.value,
            message: auditForm.message,
            data: {}
          }
        });
        if (res.code === 200) {
          ElMessage.success('审批通过成功');
          await loadRecordData();
          await loadInstanceId();
          await loadTodoTask();
          emit('success');
        }
      } catch (e) {
        console.error('审批通过失败:', e);
      } finally {
        loading.value = false;
      }
    });
  };
  const handleAuditReject = async () => {
    if (!auditFormRef.value || !resolvedTaskId.value) return;
    await auditFormRef.value.validate(async valid => {
      if (!valid) return;
      loading.value = true;
      try {
        const res = await request({
          url: '/api/lc/flow/reject',
          method: 'post',
          data: {
            taskId: resolvedTaskId.value,
            modelId: modelId.value,
            recordId: effectiveId.value,
            message: auditForm.message
          }
        });
        if (res.code === 200) {
          ElMessage.success('审批驳回成功');
          await loadRecordData();
          await loadInstanceId();
          await loadTodoTask();
          emit('success');
        }
      } catch (e) {
        console.error('审批驳回失败:', e);
      } finally {
        loading.value = false;
      }
    });
  };
  const refreshAfterMeta = async () => {
    await loadModelTableInfo();
    await loadRecordData();
    await loadInstanceId();
    await loadTodoTask();
  };
  onMounted(async () => {
    const usedStatic = await applyStaticColumns();
    if (!usedStatic) {
      await loadModelColumns();
    }
    await refreshAfterMeta();
  });
  // 解包后共享单例：用 computed 保证追踪到 opts getter（activeField.relate 等）
  const tableName = computed(() => o('tableName', '') || '');
  const layoutMode = computed(() => o('layoutMode', 'standard') || 'standard');
  const extraData = computed(() => o('extraData', {}) || {});
  const id = computed(() => o('id', null));
  const mode = computed(() => resolveMode(o('mode', 'add')));
  const instanceKey = computed(() => {
    const k = o('key');
    return k == null || k === '' ? '' : String(k);
  });
  const reloadFormForBind = async forceMeta => {
    if (forceMeta || columns.value.length === 0) {
      const usedStatic = await applyStaticColumns();
      if (!usedStatic) {
        await loadModelColumns();
      }
      await loadModelTableInfo();
    }
    await loadRecordData();
    await loadInstanceId();
    await loadTodoTask();
  };
  watch([() => effectiveId.value, mode, tableName], async (newVal, oldVal) => {
    const [newId, newMode, newTableName] = newVal;
    const [oldId, oldMode, oldTableName] = oldVal || [];
    const forceMeta = newTableName !== oldTableName || columns.value.length === 0;
    await reloadFormForBind(forceMeta);
  }, {
    immediate: false
  });
  // 对齐解包前 <lc-form :key="formInstanceKey">：tab 切换时 key 变则整实例重载
  watch(instanceKey, async (k, prev) => {
    if (!k || k === prev) return;
    await reloadFormForBind(true);
  });
  // 嵌套 relate：staticColumns 随 activeTab 的 subColumns 变化
  watch(() => o('staticColumns'), async (cols, prev) => {
    if (!cols || !Array.isArray(cols)) return;
    if (cols === prev) return;
    await applyStaticColumns();
    await refreshAfterMeta();
  }, {
    deep: true
  });
  return reactive({
    loading,
    submitLoading,
    columns,
    form,
    formRef,
    auditForm,
    auditFormRef,
    modelId,
    isWorkflowEnabled,
    instanceId,
    resolvedTaskId,
    submitReviewLoading,
    innerMode,
    effectiveId,
    isReadOnly,
    activeColumns,
    baseInfoColumns,
    relateFormColumns,
    hasRelateFormCols,
    viewActiveTab,
    isViewMode,
    showViewTabs,
    showViewRelateTabs,
    canShowSubmitReview,
    canShowEditInView,
    canShowAuditActions,
    rules,
    fieldOptions,
    tableName,
    layoutMode,
    extraData,
    id,
    mode,
    getColSpan,
    isOptionsField,
    getLabel,
    getUploadAction,
    handleSwitchToEdit,
    handleSubmit,
    handleCancel,
    handleSubmitReview,
    handleAuditApprove,
    handleAuditReject,
    loadModelColumns,
    loadRecordData,
    loadModelTableInfo,
    loadInstanceId,
    loadTodoTask,
    reloadFromBind: reloadFormForBind
  });
}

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
  if (v && typeof v === 'object' && !Array.isArray(v) && Object.getPrototypeOf(v) === Object.prototype) {
    const out = {};
    for (const k of Object.keys(v)) {
      out[k] = unref(v[k]);
    }
    return out;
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
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const headerInfo = ref({});
onMounted(async () => {
  if (activeId.value) {
    try {
      const res = await request({
        url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        headerInfo.value = res.data;
      }
    } catch (e) {
      console.error('加载报送基本信息失败', e);
    }
  }
});

// --- 解包自 lc-button 实例 1 ---
const lc_lcbutton_1_prop_name = ref("导出");
const lc_lcbutton_1_prop_link = ref("");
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
    /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
  }
};

// --- 解包自 lc-relate-form-list 实例 1 ---
const lc_lcrelateformlist_1_prop_tableName = ref("lc_jcxxtbjd");
const lc_lcrelateformlist_1_prop_id = computed(() => __unpackNormalizeProp("id", activeId));
const lc_lcrelateformlist_1_prop_mainId = ref(null);
const lc_lcrelateformlist_1_prop_modelValue = ref('');
const lc_lcrelateformlist_1_prop_relateFields = ref('');
const lc_lcrelateformlist_1_prop_showListToolbar = ref(true);
const lc_lcrelateformlist_1_prop_showListOperations = ref(true);
const lc_lcrelateformlist_1_prop_listToolbarButtons = ref((() => ['add', 'edit', 'copy', 'batchDelete'])());
const lc_lcrelateformlist_1_prop_listRowButtons = ref((() => ['view', 'edit', 'delete'])());
const lc_lcrelateformlist_1_prop_viewType = ref('card');
const lc_lcrelateformlist_1_prop_customLabels = ref((() => ({}))());
const lc_lcrelateformlist_1_prop_navPosition = ref('auto');
/** 嵌套深度：外层 provide，内层 inject 后自动改为顶部导航 */
const lc_lcrelateformlist_1_RELATE_FORM_LIST_NEST_KEY = 'lcRelateFormListNestDepth';
const lc_lcrelateformlist_1_parentNestDepth = inject(lc_lcrelateformlist_1_RELATE_FORM_LIST_NEST_KEY, 0);
const lc_lcrelateformlist_1_nestDepth = lc_lcrelateformlist_1_parentNestDepth + 1;
provide(lc_lcrelateformlist_1_RELATE_FORM_LIST_NEST_KEY, lc_lcrelateformlist_1_nestDepth);

/** 嵌套实例默认顶部导航，避免左右双栏挤占 */
const lc_lcrelateformlist_1_useTopNav = computed(() => {
  if (lc_lcrelateformlist_1_prop_navPosition.value === 'top') return true;
  if (lc_lcrelateformlist_1_prop_navPosition.value === 'side') return false;
  return lc_lcrelateformlist_1_parentNestDepth > 0;
});
const lc_lcrelateformlist_1_metadataStore = useMetadataStore();
const lc_lcrelateformlist_1_appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的关联字段
const lc_lcrelateformlist_1_activeTab = ref('');
const lc_lcrelateformlist_1_loading = ref(false);

/** 左侧导航每组字段数 */
const lc_lcrelateformlist_1_NAV_GROUP_SIZE = 5;
/** 已展开的分组 key，如 group_1 */
const lc_lcrelateformlist_1_expandedGroupKeys = ref([]);

// 保存每个相关字段在中间表中的 relateIds 数组
const lc_lcrelateformlist_1_relateIdsMap = ref({});
/** 模块完成状态（与 relateIdsMap 分开存，用普通对象避免跨 const 箭头闭包触发 TDZ） */
const lc_lcrelateformlist_1_moduleStatusBag = Object.create(null);
function lc_lcrelateformlist_1_getModuleStatus(columnName) {
  if (!columnName) return 'unsaved';
  if (lc_lcrelateformlist_1_moduleStatusBag[columnName]) return lc_lcrelateformlist_1_moduleStatusBag[columnName];
  const ids = lc_lcrelateformlist_1_relateIdsMap.value[columnName];
  return ids && ids.length > 0 ? 'saved' : 'unsaved';
}
function lc_lcrelateformlist_1_updateModuleStatus(columnName, status) {
  if (!columnName) return;
  lc_lcrelateformlist_1_moduleStatusBag[columnName] = status === 'saved' ? 'saved' : 'unsaved';
}

// 字段配置列表
const lc_lcrelateformlist_1_fieldConfigs = ref([]);

// 实际的主记录 ID，支持 props.id 和 props.mainId
const lc_lcrelateformlist_1_currentMainId = computed(() => lc_lcrelateformlist_1_prop_id.value || lc_lcrelateformlist_1_prop_mainId.value);

/** 左侧导航：每 5 条一组，命名 分组1、分组2… */
const lc_lcrelateformlist_1_navGroups = computed(() => {
  const list = lc_lcrelateformlist_1_fieldConfigs.value || [];
  const groups = [];
  for (let i = 0; i < list.length; i += lc_lcrelateformlist_1_NAV_GROUP_SIZE) {
    const index = Math.floor(i / lc_lcrelateformlist_1_NAV_GROUP_SIZE) + 1;
    groups.push({
      key: `group_${index}`,
      label: `分组${index}`,
      fields: list.slice(i, i + lc_lcrelateformlist_1_NAV_GROUP_SIZE)
    });
  }
  return groups;
});
const lc_lcrelateformlist_1_isGroupExpanded = key => lc_lcrelateformlist_1_expandedGroupKeys.value.includes(key);
const lc_lcrelateformlist_1_toggleNavGroup = key => {
  if (lc_lcrelateformlist_1_expandedGroupKeys.value.includes(key)) {
    lc_lcrelateformlist_1_expandedGroupKeys.value = lc_lcrelateformlist_1_expandedGroupKeys.value.filter(k => k !== key);
  } else {
    lc_lcrelateformlist_1_expandedGroupKeys.value = [...lc_lcrelateformlist_1_expandedGroupKeys.value, key];
  }
};

/** 切换关联模块（侧栏点击 / 顶部 el-menu @select / menu-item @click） */
const lc_lcrelateformlist_1_selectNavField = async index => {
  const name = String(index || '').trim();
  if (!name || name === '[object MouseEvent]' || name === '[object PointerEvent]') return;
  // 顶栏点到分组 index 时，切到该组当前字段或首个字段
  if (name.startsWith('group_')) {
    await lc_lcrelateformlist_1_onTopNavGroupOpen(name);
    return;
  }
  if (lc_lcrelateformlist_1_activeTab.value === name) return;
  lc_lcrelateformlist_1_activeTab.value = name;
  lc_lcrelateformlist_1_syncContentBind();
  lc_lcrelateformlist_1_ensureGroupExpandedForField(name);
  /* TODO[unpack]: 原事件 emit('change', name)，请在宿主页面接入 */
  await nextTick();
  await lc_lcform_1.reloadFromBind?.(true);
  await lc_lclist_1.reloadFromBind?.();
};

/** 顶栏点击分组：切到该组第一个字段，保证下方内容跟着变 */
const lc_lcrelateformlist_1_onTopNavGroupOpen = async index => {
  const key = String(index || '').trim();
  if (!key.startsWith('group_')) return;
  const group = lc_lcrelateformlist_1_navGroups.value.find(g => g.key === key);
  if (!group || !group.fields || !group.fields.length) return;
  const first = String(group.fields[0].columnName || '').trim();
  if (!first) return;
  lc_lcrelateformlist_1_ensureGroupExpandedForField(first);
  if (lc_lcrelateformlist_1_activeTab.value === first) return;
  lc_lcrelateformlist_1_activeTab.value = first;
  lc_lcrelateformlist_1_syncContentBind();
  /* TODO[unpack]: 原事件 emit('change', first)，请在宿主页面接入 */
  await nextTick();
  await lc_lcform_1.reloadFromBind?.(true);
  await lc_lclist_1.reloadFromBind?.();
};

/** 确保包含指定字段的分组处于展开状态 */
const lc_lcrelateformlist_1_ensureGroupExpandedForField = columnName => {
  if (!columnName) return;
  const hit = lc_lcrelateformlist_1_navGroups.value.find(g => g.fields.some(f => f.columnName === columnName));
  if (hit && !lc_lcrelateformlist_1_expandedGroupKeys.value.includes(hit.key)) {
    lc_lcrelateformlist_1_expandedGroupKeys.value = [...lc_lcrelateformlist_1_expandedGroupKeys.value, hit.key];
  }
};

// 过滤计算出实际需要展示的相关字段名称数组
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

// 获取对应字段下的 relateId 列表
const lc_lcrelateformlist_1_getRelateIds = fieldName => {
  return lc_lcrelateformlist_1_relateIdsMap.value[fieldName] || [];
};

// 判断是否真正一对一（后端 selectLimit 可能是数字或字符串 "1"）
const lc_lcrelateformlist_1_isOneToOne = field => {
  return Number(field && field.selectLimit) === 1;
};

// 构建 LcList 新增表单所需的 extraFormData（建立子表→主表关联）
const lc_lcrelateformlist_1_extraFormDataForField = field => {
  if (!lc_lcrelateformlist_1_currentMainId.value) return {};
  return {
    _relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
    _relateMainId: lc_lcrelateformlist_1_currentMainId.value,
    _relateFieldName: field.columnName
  };
};

// 获取展示标签
const lc_lcrelateformlist_1_getFieldLabel = field => {
  const custom = lc_lcrelateformlist_1_prop_customLabels.value[field.columnName];
  if (custom) {
    if (typeof custom === 'string') return custom;
    if (typeof custom === 'object' && custom.label) return custom.label;
  }
  return field.columnComment || field.columnName;
};
const lc_lcrelateformlist_1_GROUP_ICONS = ['Star', 'Flag', 'Collection', 'Menu'];
const lc_lcrelateformlist_1_ITEM_ICONS = ['Document', 'Notebook', 'List', 'Tickets', 'Search', 'DataAnalysis'];
const lc_lcrelateformlist_1_getGroupIcon = group => {
  const idx = lc_lcrelateformlist_1_navGroups.value.findIndex(g => g.key === group.key);
  return lc_lcrelateformlist_1_GROUP_ICONS[(idx < 0 ? 0 : idx) % lc_lcrelateformlist_1_GROUP_ICONS.length];
};
const lc_lcrelateformlist_1_getFieldIcon = field => {
  const custom = lc_lcrelateformlist_1_prop_customLabels.value[field.columnName];
  if (custom && typeof custom === 'object' && custom.icon) {
    return custom.icon;
  }
  const idx = lc_lcrelateformlist_1_fieldConfigs.value.findIndex(f => f.columnName === field.columnName);
  return lc_lcrelateformlist_1_ITEM_ICONS[(idx < 0 ? 0 : idx) % lc_lcrelateformlist_1_ITEM_ICONS.length];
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

/** 解包共享单例的显式绑定：切 tab 时同步写入，避免 opts getter 依赖追踪失败 */
const lc_lcrelateformlist_1_bindTableName = ref('');
const lc_lcrelateformlist_1_bindColumnName = ref('');
const lc_lcrelateformlist_1_bindFormId = ref(null);
const lc_lcrelateformlist_1_bindFormMode = ref('add');
const lc_lcrelateformlist_1_bindSubColumns = ref([]);
const lc_lcrelateformlist_1_bindListKey = ref('list_');
const lc_lcrelateformlist_1_bindFormKey = ref('form');
function lc_lcrelateformlist_1_syncContentBind() {
  const field = lc_lcrelateformlist_1_activeField.value;
  if (!field) {
    lc_lcrelateformlist_1_bindTableName.value = '';
    lc_lcrelateformlist_1_bindColumnName.value = '';
    lc_lcrelateformlist_1_bindFormId.value = null;
    lc_lcrelateformlist_1_bindFormMode.value = 'add';
    lc_lcrelateformlist_1_bindSubColumns.value = [];
    lc_lcrelateformlist_1_bindListKey.value = 'list_';
    lc_lcrelateformlist_1_bindFormKey.value = 'form';
    return;
  }
  const ids = lc_lcrelateformlist_1_getRelateIds(field.columnName);
  const formId = ids.length > 0 ? ids[0] : null;
  const formMode = formId ? 'view' : 'add';
  lc_lcrelateformlist_1_bindTableName.value = field.relate || '';
  lc_lcrelateformlist_1_bindColumnName.value = field.columnName || '';
  lc_lcrelateformlist_1_bindFormId.value = formId;
  lc_lcrelateformlist_1_bindFormMode.value = formMode;
  lc_lcrelateformlist_1_bindSubColumns.value = Array.isArray(field.subColumns) ? field.subColumns : [];
  lc_lcrelateformlist_1_bindListKey.value = `list_${field.columnName || ''}`;
  lc_lcrelateformlist_1_bindFormKey.value = `form_${field.columnName}_${formMode}_${formId ?? 'new'}`;
}

// 1. 初始化，加载字段配置
async function lc_lcrelateformlist_1_initConfigs() {
  lc_lcrelateformlist_1_loading.value = true;
  let configs = [];
  try {
    const res = await getRelateFields(lc_lcrelateformlist_1_prop_tableName.value);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = lc_lcrelateformlist_1_targetFields.value.length > 0 ? allRelateColumns.filter(c => lc_lcrelateformlist_1_targetFields.value.includes(c.columnName)) : allRelateColumns;

      // 按 sortOrder 排序
      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      for (const col of relateColumns) {
        const cacheKey = `${lc_lcrelateformlist_1_appId.value || 'master'}:${lc_lcrelateformlist_1_prop_tableName.value}:${col.columnName}`;

        // 将后端一并带回的详细关联配置注入本地缓存中，消解接下来以及子组件调用的网络请求
        if (col.fieldConfig) {
          lc_lcrelateformlist_1_metadataStore.configCache.set(cacheKey, col.fieldConfig);
        }

        // 将子物理表关联列定义一并注入 columnsCache，彻底消解 LcList 挂载时的 businessSimple 网络请求
        if (col.relate && col.subColumns && col.subColumns.length > 0) {
          lc_lcrelateformlist_1_metadataStore.columnsCache.set(col.relate, col.subColumns);
        }

        // 优化：直接从已带回的属性或缓存中同步获取，避免在 for 循环中使用 await 产生的微任务挂起开销
        const config = col.fieldConfig || lc_lcrelateformlist_1_metadataStore.configCache.get(cacheKey);
        const finalCol = config ? {
          ...config,
          ...col
        } : col;

        // 使用后端返回已装配好的子表字段定义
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
      lc_lcrelateformlist_1_ensureGroupExpandedForField(lc_lcrelateformlist_1_activeTab.value || configs[0].columnName);
      lc_lcrelateformlist_1_syncContentBind();
    } else {
      lc_lcrelateformlist_1_activeTab.value = '';
      lc_lcrelateformlist_1_expandedGroupKeys.value = [];
      lc_lcrelateformlist_1_syncContentBind();
    }
  });

  // 加载数据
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

// 2. 加载指定字段的关联数据 IDs
async function lc_lcrelateformlist_1_loadRelations(fieldName) {
  if (lc_lcrelateformlist_1_currentMainId.value) {
    // A. 修改模式下，从中间表接口加载数据
    try {
      const res = await request({
        url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/${fieldName}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = res.data.map(item => item.relateId);
        lc_lcrelateformlist_1_updateModuleStatus(fieldName, lc_lcrelateformlist_1_relateIdsMap.value[fieldName].length > 0 ? 'saved' : 'unsaved');
      } else {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
        lc_lcrelateformlist_1_updateModuleStatus(fieldName, 'unsaved');
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      lc_lcrelateformlist_1_updateModuleStatus(fieldName, 'unsaved');
    }
  } else {
    // B. 新增模式下，直接获取 modelValue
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

// 2.1 批量加载指定字段的关联数据 IDs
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
        lc_lcrelateformlist_1_updateModuleStatus(fieldName, lc_lcrelateformlist_1_relateIdsMap.value[fieldName].length > 0 ? 'saved' : 'unsaved');
      });
    } else {
      fieldNames.forEach(fieldName => {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
        lc_lcrelateformlist_1_updateModuleStatus(fieldName, 'unsaved');
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      lc_lcrelateformlist_1_updateModuleStatus(fieldName, 'unsaved');
    });
  }
}

// 监听主ID和字段配置变化，重新加载数据
watch(() => lc_lcrelateformlist_1_currentMainId.value, () => {
  if (lc_lcrelateformlist_1_fieldConfigs.value.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      lc_lcrelateformlist_1_loadRelationsBatch(lc_lcrelateformlist_1_fieldConfigs.value.map(config => config.columnName));
    } else {
      lc_lcrelateformlist_1_fieldConfigs.value.forEach(config => {
        lc_lcrelateformlist_1_loadRelations(config.columnName);
      });
    }

    // 切换主 ID 时，重置并强行默认激活第一个，并在 nextTick 后执行以确保匹配成功
    nextTick(() => {
      lc_lcrelateformlist_1_activeTab.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      lc_lcrelateformlist_1_ensureGroupExpandedForField(lc_lcrelateformlist_1_activeTab.value);
    });
  }
});

// 嵌套在解包后的 lc-form 内时，tableName 可能晚于挂载才就绪/切换
watch(() => lc_lcrelateformlist_1_prop_tableName.value, (tn, prev) => {
  if (!tn || tn === prev) return;
  lc_lcrelateformlist_1_initConfigs();
});
watch(lc_lcrelateformlist_1_activeTab, name => {
  lc_lcrelateformlist_1_ensureGroupExpandedForField(name);
  lc_lcrelateformlist_1_syncContentBind();
});
watch(lc_lcrelateformlist_1_relateIdsMap, () => {
  lc_lcrelateformlist_1_syncContentBind();
}, { deep: true });
onMounted(() => {
  lc_lcrelateformlist_1_initConfigs();
});

// --- 解包自 lc-form 实例 1 ---
const lc_lcform_1 = createLcFormRuntime({
  instanceId: "lc_lcform_1",
  get key() { return lc_lcrelateformlist_1_bindFormKey.value },
  get tableName() { return lc_lcrelateformlist_1_bindTableName.value },
  get id() { return lc_lcrelateformlist_1_bindFormId.value },
  get mode() { return lc_lcrelateformlist_1_bindFormMode.value },
  layoutMode: "compact",
  get extraData() {
    const field = lc_lcrelateformlist_1_activeField.value;
    return field ? lc_lcrelateformlist_1_extraFormDataForField(field) : {};
  },
  get staticColumns() { return lc_lcrelateformlist_1_bindSubColumns.value || [] },
  route: useRoute(),
  getRootEl: () => document.querySelector(".lc_lcform_1-wrapper"),
  closePage: () => { window.history.back() }
})

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1 = createLcListRuntime({
  instanceId: "lc_lclist_1",
  get key() { return lc_lcrelateformlist_1_bindListKey.value },
  get tableName() { return lc_lcrelateformlist_1_bindTableName.value },
  get customColumns() {
    const cols = lc_lcrelateformlist_1_bindSubColumns.value;
    return cols && cols.length ? cols.filter(c => c.isList === 1) : null;
  },
  get defaultQueryParams() { return {
                relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
                relateMainId: lc_lcrelateformlist_1_currentMainId.value,
                relateFieldName: lc_lcrelateformlist_1_bindColumnName.value
              } },
  showSearch: true,
  get showToolbar() { return __unpackNormalizeProp("showToolbar", lc_lcrelateformlist_1_prop_showListToolbar.value) },
  get showOperations() { return __unpackNormalizeProp("showOperations", lc_lcrelateformlist_1_prop_showListOperations.value) },
  get toolbarButtons() { return __unpackNormalizeProp("toolbarButtons", lc_lcrelateformlist_1_prop_listToolbarButtons.value) },
  get rowButtons() { return __unpackNormalizeProp("rowButtons", lc_lcrelateformlist_1_prop_listRowButtons.value) },
  get extraFormData() {
    const field = lc_lcrelateformlist_1_activeField.value;
    return field ? lc_lcrelateformlist_1_extraFormDataForField(field) : {};
  },
  layoutMode: "compact",
  get viewType() { return __unpackNormalizeProp("viewType", lc_lcrelateformlist_1_prop_viewType.value) },
  showPagination: true,
  router: useRouter(),
  hasOperationSlot: false
})

</script>

<style scoped>

.report-workbench-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px);
  overflow: hidden;
  background-color: #f5f7fa;
}

/* 报送基本信息栏 */
.zone-header_bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 80px;
  padding: 0 20px;
  background-color: #ffffff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  flex-shrink: 0;
}

.header-info-grid {
  flex: 1;
  min-width: 0;
  margin-right: 20px;
}

.compact-descriptions :deep(.el-descriptions__body) {
  font-size: 12px;
}

.compact-descriptions :deep(.el-descriptions__label) {
  font-weight: 500;
  color: #606266;
  white-space: nowrap;
  padding: 8px 12px;
}

.compact-descriptions :deep(.el-descriptions__content) {
  color: #303133;
  padding: 8px 12px;
}

.info-title {
  font-weight: 700;
  color: #303133;
}

.progress-text {
  color: #909399;
  font-size: 12px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

/* 模块编辑区 */
.zone-module_edit_area {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 0;
}

/* lc-relate-form-list 内部自适应 */
.zone-module_edit_area :deep(.lc-relate-form-list-container) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.zone-module_edit_area :deep(.el-tabs) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.zone-module_edit_area :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.zone-module_edit_area :deep(.el-tab-pane) {
  height: 100%;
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
  padding: 0;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.lc_lcrelateformlist-wrapper .relate-split-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: row;
  align-items: stretch;
  gap: 0;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}
.lc_lcrelateformlist-wrapper .relate-split-layout.is-nav-top {
  flex-direction: column;
  /* 保持 overflow:hidden 以建立 flex 高度约束；子菜单 popper 默认 teleport 到 body，不会被裁切 */
  overflow: hidden;
}

.lc_lcrelateformlist-wrapper .relate-nav-panel {
  flex: 0 0 300px;
  width: 300px;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  border-right: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.lc_lcrelateformlist-wrapper .relate-nav-panel--top {
  flex: 0 0 auto;
  width: 100%;
  border-right: none;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: #fff;
  overflow: visible;
}

.lc_lcrelateformlist-wrapper .relate-top-menu {
  width: 100%;
  border-bottom: none !important;
  background: transparent;
  overflow-x: auto;
  overflow-y: hidden;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(> .el-sub-menu) {
  margin: 0 6px;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu__title),
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  padding: 0 18px;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu .el-sub-menu__icon-arrow) {
  position: static !important;
  margin-left: 6px;
  margin-top: 0 !important;
  display: inline-block !important;
  vertical-align: middle;
  color: #909399;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu.is-active .el-sub-menu__title),
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-menu-item.is-active) {
  color: var(--el-color-primary) !important;
  border-bottom-color: var(--el-color-primary) !important;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu.is-active .el-sub-menu__icon-arrow) {
  color: var(--el-color-primary);
}

.lc_lcrelateformlist-wrapper .relate-top-menu-icon {
  margin-right: 6px;
  vertical-align: middle;
}

.lc_lcrelateformlist-wrapper .relate-nav-header {
  flex-shrink: 0;
  padding: 16px 16px 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: #909399;
  text-transform: none;
}

.lc_lcrelateformlist-wrapper .relate-nav-scroll {
  flex: 1;
  min-height: 0;
  padding: 0 12px 14px;
  overflow-y: auto;
  overflow-x: hidden;
}
.lc_lcrelateformlist-wrapper .relate-nav-scroll::-webkit-scrollbar {
  width: 4px;
}
.lc_lcrelateformlist-wrapper .relate-nav-scroll::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 2px;
}

.lc_lcrelateformlist-wrapper .relate-nav-group {
  margin-bottom: 10px;
}
.lc_lcrelateformlist-wrapper .relate-nav-group:last-child {
  margin-bottom: 0;
}

.lc_lcrelateformlist-wrapper .relate-nav-group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 6px;
  border: 1px solid #b3d8ff;
  background: #ecf5ff;
  box-shadow: 0 1px 2px rgba(64, 158, 255, 0.08);
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  cursor: pointer;
  user-select: none;
  transition: border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;
}
.lc_lcrelateformlist-wrapper .relate-nav-group-title:hover {
  border-color: var(--el-color-primary);
  box-shadow: 0 2px 6px rgba(64, 158, 255, 0.12);
}
.lc_lcrelateformlist-wrapper .relate-nav-group-title.is-expanded .relate-nav-group-arrow {
  transform: rotate(0deg);
}

.lc_lcrelateformlist-wrapper .relate-nav-group-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: var(--el-color-primary);
}

.lc_lcrelateformlist-wrapper .relate-nav-group-label {
  flex: 1;
  min-width: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lcrelateformlist-wrapper .relate-nav-group-arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: #909399;
  transform: rotate(-90deg);
  transition: transform 0.2s ease;
}

.lc_lcrelateformlist-wrapper .relate-nav-group-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 8px;
  padding-left: 16px;
}

.lc_lcrelateformlist-wrapper .relate-nav-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  background: #fff;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
  font-size: 13px;
  font-weight: 400;
  color: #606266;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}
.lc_lcrelateformlist-wrapper .relate-nav-item:hover {
  color: #303133;
  border-color: #c0c4cc;
  background: #fafbfc;
}
.lc_lcrelateformlist-wrapper .relate-nav-item.is-active {
  color: var(--el-color-primary);
  font-weight: 500;
  background: #ecf5ff;
  border-color: var(--el-color-primary);
  box-shadow: 0 2px 6px rgba(64, 158, 255, 0.15);
}
.lc_lcrelateformlist-wrapper .relate-nav-item.is-active .relate-nav-item-icon {
  color: var(--el-color-primary);
}

.lc_lcrelateformlist-wrapper .relate-nav-item-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.lc_lcrelateformlist-wrapper .relate-nav-item-right {
  flex-shrink: 0;
}

.lc_lcrelateformlist-wrapper .relate-nav-item-icon {
  flex-shrink: 0;
  font-size: 15px;
  color: #909399;
  transition: color 0.2s ease;
}

.lc_lcrelateformlist-wrapper .relate-nav-item-text {
  flex: 1;
  min-width: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lcrelateformlist-wrapper .relate-content-panel {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
}

/* 顶部导航：内容区必须占满剩余高度，否则切换菜单后表单看起来「没变化」（高度坍成 0） */
.lc_lcrelateformlist-wrapper .relate-split-layout.is-nav-top .relate-content-panel {
  flex: 1 1 auto;
  min-height: 240px;
  overflow: hidden;
}

.lc_lcrelateformlist-wrapper .relate-split-layout.is-nav-top .shared-relate-content {
  flex: 1 1 auto;
  min-height: 180px;
}

.lc_lcrelateformlist-wrapper .relate-content-header {
  flex-shrink: 0;
  padding: 16px 24px 12px;
  border-bottom: 1px solid var(--el-border-color-extra-light, #f2f6fc);
}

.lc_lcrelateformlist-wrapper .relate-content-title-wrap {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.lc_lcrelateformlist-wrapper .relate-content-eyebrow {
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.04em;
}

.lc_lcrelateformlist-wrapper .relate-content-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.35;
}

.lc_lcrelateformlist-wrapper .tab-content-pane {
  min-height: 150px;
}

.lc_lcrelateformlist-wrapper .shared-relate-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  padding: 16px 24px 20px;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
  box-sizing: border-box;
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
  gap: 4px;
}
.lc_lcrelateformlist-wrapper .relate-single-form-wrapper :deep(.lc-form-wrapper) {
  padding: 0;
}
.lc_lcrelateformlist-wrapper .relate-single-form-wrapper :deep(.layout-compact .form-footer-actions) {
  margin-top: 8px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-extra-light, #f2f6fc);
  justify-content: flex-end;
  gap: 10px;
}

.lc_lcrelateformlist-wrapper .relate-list-wrapper {
  border-radius: 10px;
  overflow: visible;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: #fafbfc;
  min-height: 0;
  padding: 4px;
}

.lc_lcrelateformlist-wrapper .animate-fade-in {
  animation: lc_lcrelateformlist_relateFadeIn 0.28s ease-out;
}

@keyframes lc_lcrelateformlist_relateFadeIn {
  from {
    opacity: 0;
    transform: translateY(4px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.lc_lcrelateformlist-wrapper .empty-wrapper {
  padding: 48px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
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

/* 表格边框表单：灰底标签格 + 白底控件格 */
.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form) {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form > .el-row) {
  margin: 0 !important;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form > .el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form .el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form .el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form .el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.lc-table-form .el-input),.lc_lcform-wrapper 
.lc-form-wrapper :deep(.lc-table-form .el-select),.lc_lcform-wrapper 
.lc-form-wrapper :deep(.lc-table-form .el-cascader),.lc_lcform-wrapper 
.lc-form-wrapper :deep(.lc-table-form .el-date-editor),.lc_lcform-wrapper 
.lc-form-wrapper :deep(.lc-table-form .el-textarea) {
  width: 100%;
}

.lc_lcform-wrapper .text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}

.lc_lcform-wrapper .lc-form-wrapper :deep(.el-form-item.is-vertical) {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.lc_lcform-wrapper .lc-form-wrapper :deep(.el-form-item.is-vertical .el-form-item__label) {
  width: auto !important;
  text-align: left;
}
.lc_lcform-wrapper .lc-form-wrapper :deep(.el-form-item.is-vertical .el-form-item__content) {
  width: 100%;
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

.lc_lcform-wrapper .layout-compact :deep(.lc-table-form .el-form-item__label) {
  font-size: 13px;
  min-height: 40px;
  padding: 8px 10px;
}

.lc_lcform-wrapper .layout-compact :deep(.lc-table-form .el-form-item__content) {
  min-height: 40px;
  padding: 6px 10px;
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

/* 查看页：基础信息 / 相关信息 Tabs */
.lc_lcform-wrapper .lc-form-view-tabs {
  width: 100%;
}

.lc_lcform-wrapper .lc-form-view-tabs :deep(.el-tabs__content) {
  overflow: visible;
}

.lc_lcform-wrapper .lc-form-view-tabs :deep(.el-tab-pane) {
  outline: none;
}

.lc_lcform-wrapper .lc-form-relate-pane {
  min-height: 420px;
  height: calc(100vh - 280px);
  max-height: 720px;
  overflow: visible;
}

.lc_lcform-wrapper .lc-form-relate-pane :deep(.lc-relate-form-list-container) {
  height: 100%;
  min-height: 400px;
}

.lc_lcform-wrapper .lc-form-relate-pane :deep(.lc-relate-form-list-container.is-nav-top) {
  /* 与 LcRelateFormList 一致：保留高度链，子菜单靠 teleport 不被裁切 */
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.lc_lcform-wrapper .lc-form-flow-pane {
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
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
  min-width: 0;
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
  transition: all 0.3s ease;
}

.lc_lclist-wrapper .lc-card-item :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 14px 16px;
}

.lc_lclist-wrapper .card-content-click-area {
  flex: 1;
  cursor: pointer;
  min-height: 0;
}

.lc_lclist-wrapper .card-header-title {
  font-weight: 600;
  font-size: 15px;
  border-bottom: 1px solid var(--el-border-color-light);
  padding-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lclist-wrapper .card-fields {
  font-size: 13px;
  color: var(--el-text-color-regular);
  line-height: 1.8;
  margin-top: 10px;
}

.lc_lclist-wrapper .card-field-line {
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc_lclist-wrapper .card-field-label {
  font-weight: 500;
  color: var(--el-text-color-secondary);
}

.lc_lclist-wrapper .card-actions {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  align-items: center;
  gap: 6px;
}

.lc_lclist-wrapper .lc-card-item.card-selected {
  border: 2px solid var(--el-color-primary);
  box-shadow: 0 4px 12px rgba(64, 128, 255, 0.2);
}

.lc_lclist-wrapper .lc-card-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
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






</style>