<template>




<div class="report-workbench-page">
    <!-- 业务区域：报送基本信息栏 -->
    <!-- NATIVE_BLOCK: header_info -->
    <div class="zone-header_info">
      <div class="header-info-left">
        <div class="info-grid">
          <div class="info-item">
            <span class="info-label">报送名称</span>
            <span class="info-value info-title">{{ reportInfo.title || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">报送年度</span>
            <span class="info-value">{{ reportInfo.reportyear || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">报送类型</span>
            <span class="info-value">{{ reportInfo.infotype || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">机构名称</span>
            <span class="info-value">{{ reportInfo.jgmc || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">机构代码</span>
            <span class="info-value">{{ reportInfo.orgcode || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">提交状态</span>
            <span class="info-value">
              <el-tag :type="reportInfo.submit_time ? 'success' : 'info'" size="small">
                {{ reportInfo.submit_time ? '已提交' : '未提交' }}
              </el-tag>
            </span>
          </div>
          <div class="info-item">
            <span class="info-label">报送完成进度</span>
            <span class="info-value progress-text">{{ reportInfo.category_id || '0/0' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">修改时间</span>
            <span class="info-value">{{ reportInfo.modifydate || '-' }}</span>
          </div>
        </div>
      </div>
      <div class="header-info-right">
        <!-- 业务区域：导出操作区 -->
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

    <!-- 业务区域：模块内容区域 -->
    <!-- LC_BLOCK: main_content -->
    <div class="zone-main_content">
      <div ref="lc_lcrelateformlist_1" class="lc_lcrelateformlist-wrapper lc_lcrelateformlist_1-wrapper">
<!-- 解包自 lc-relate-form-list 实例 1 -->
<!-- LC_BLOCK: lc_lcrelateformlist_1 -->

<div class="lc-relate-form-list-container" :class="{ 'is-nav-top': lc_lcrelateformlist_1_useTopNav }" v-loading="lc_lcrelateformlist_1_loading">
    <div v-if="lc_lcrelateformlist_1_fieldConfigs.length > 0" class="relate-split-layout" :class="{ 'is-nav-top': lc_lcrelateformlist_1_useTopNav }">
      <!-- 嵌套/顶部：横向菜单 -->
      <aside v-if="lc_lcrelateformlist_1_useTopNav" class="relate-nav-panel relate-nav-panel--top">
        <el-menu v-if="lc_lcrelateformlist_1_activeTab"
          :key="`top-menu-${lc_lcrelateformlist_1_currentMainId || 'new'}-${lc_lcrelateformlist_1_fieldConfigs.length}`"
          class="relate-top-menu"
          mode="horizontal"
          :ellipsis="false"
          :default-active="lc_lcrelateformlist_1_activeTab"
          @select="lc_lcrelateformlist_1_selectNavField"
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

<div class="lc-form-wrapper" :class="`layout-${lc_lcform_1_prop_layoutMode}`" v-loading="lc_lcform_1_loading">
    <!-- 查看页 Tabs：基础信息 / 相关信息 / 审核记录 / 流程图 -->
    <template v-if="lc_lcform_1_showViewTabs">
      <el-tabs v-model="lc_lcform_1_viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form ref="lc_lcform_1_formRef" :model="lc_lcform_1_form" :rules="lc_lcform_1_rules" label-width="160px" class="lc-table-form">
            <el-row :gutter="0">
              <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构业务类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择机构业务类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="是否为关基单位" prop="sfwgjcssdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfwgjcssdw, lc_lcform_1_form.sfwgjcssdw) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sfwgjcssdw" placeholder="请选择是否为关基单位" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sfwgjcssdw || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="信创机构类型" prop="xcjglx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xcjglx, lc_lcform_1_form.xcjglx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xcjglx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xcjglx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="所属城市" prop="sscs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sscs }}</span></template><template v-else><city-select v-model="lc_lcform_1_form.sscs" placeholder="请选择所属城市" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构代码" prop="jgdm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgdm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgdm" placeholder="请输入机构代码" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="监管机构名称" prop="jgjgmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jgjgmc, lc_lcform_1_form.jgjgmc) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jgjgmc"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jgjgmc || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="运行状态" prop="yxzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.yxzt, lc_lcform_1_form.yxzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.yxzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.yxzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="信创状态" prop="xczt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xczt, lc_lcform_1_form.xczt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xczt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xczt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统功能范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入系统功能范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="保险系统类型" prop="bxxtlx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bxxtlx, lc_lcform_1_form.bxxtlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.bxxtlx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.bxxtlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类名称" prop="zyflmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zyflmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zyflmc" placeholder="请输入资源分类名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择资源分类" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="产品类型" prop="cplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.cplx, lc_lcform_1_form.cplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.cplx" placeholder="请选择产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.cplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="数量" prop="sl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sl" placeholder="请输入数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="操作类型" prop="czlx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.czlx, lc_lcform_1_form.czlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.czlx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.czlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_软硬件采购总体预算金额(万元)" prop="qtxt_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_cgysje" placeholder="请输入全体系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_信创软硬件采购总体预算金额(万元)" prop="qtxt_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_xccgysje" placeholder="请输入全体系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信创软硬件采购预算总金额" prop="xcrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyjss" placeholder="请输入信创软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_年度计划单轨数量" prop="qtxt_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_dgsl" placeholder="请输入全体系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息软硬件采购预算总金额" prop="xxrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxrjyjss" placeholder="请输入信息软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_年度计划双轨数量" prop="qtxt_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_sgsl" placeholder="请输入全体系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创软硬件预算占比" prop="jhxcryjzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcryjzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcryjzb" placeholder="请输入计划信创软硬件预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_计划存量替代数量" prop="qtxt_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_tdsldhsl" placeholder="请输入全体系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度信创投入预算" prop="ndztxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ndztxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ndztxxjsys" placeholder="请输入信息技术年度信创投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_系统总数" prop="qtxt_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_xtzs" placeholder="请输入全体系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度整体投入预算" prop="xcxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxxjsys" placeholder="请输入信息技术年度整体投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_预计存量系统替代率" prop="qtxt_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_yjtdxdgl" placeholder="请输入全体系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创信息技术预算占比" prop="jhxcxxjszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcxxjszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcxxjszb" placeholder="请输入计划信创信息技术预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_软硬件采购总体预算金额(万元)" prop="zhbg_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_cgysje" placeholder="请输入综合办公系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_信创软硬件采购总体预算金额(万元)" prop="zhbg_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_xccgysje" placeholder="请输入综合办公系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_年度计划单轨数量" prop="zhbg_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_dgsl" placeholder="请输入综合办公系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_年度计划双轨数量" prop="zhbg_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_sgsl" placeholder="请输入综合办公系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_计划存量替代数量" prop="zhbg_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_tdsldhsl" placeholder="请输入综合办公系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_系统总数" prop="zhbg_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_xtzs" placeholder="请输入综合办公系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_预计存量系统替代率" prop="zhbg_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_yjtdxdgl" placeholder="请输入综合办公系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_软硬件采购总体预算金额(万元)" prop="ybyw_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_cgysje" placeholder="请输入一般业务系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_信创软硬件采购总体预算金额(万元)" prop="ybyw_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_xccgysje" placeholder="请输入一般业务系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_年度计划单轨数量" prop="ybyw_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_dgsl" placeholder="请输入一般业务系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_年度计划双轨数量" prop="ybyw_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_sgsl" placeholder="请输入一般业务系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_计划存量替代数量" prop="ybyw_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_tdsldhsl" placeholder="请输入一般业务系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_系统总数" prop="ybyw_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_xtzs" placeholder="请输入一般业务系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_预计存量系统替代率" prop="ybyw_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_yjtdxdgl" placeholder="请输入一般业务系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_软硬件采购总体预算金额(万元)" prop="hxyw_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_cgysje" placeholder="请输入核心业务系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_信创软硬件采购总体预算金额(万元)" prop="hxyw_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_xccgysje" placeholder="请输入核心业务系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_年度计划单轨数量" prop="hxyw_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_dgsl" placeholder="请输入核心业务系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_年度计划双轨数量" prop="hxyw_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_sgsl" placeholder="请输入核心业务系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_计划存量替代数量" prop="hxyw_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_tdsldhsl" placeholder="请输入核心业务系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_系统总数" prop="hxyw_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_xtzs" placeholder="请输入核心业务系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_预计存量系统替代率" prop="hxyw_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_yjtdxdgl" placeholder="请输入核心业务系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjysgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjydgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcjhgzxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjyxczb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgyjdgsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjsgdssl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywgxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务替代率" prop="hxywxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdl" placeholder="请输入核心业务替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="平台类型" prop="platform_type">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.platform_type, lc_lcform_1_form.platform_type) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.platform_type"><el-radio v-for="opt in lc_lcform_1_fieldOptions.platform_type || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhxtgzzt, lc_lcform_1_form.jhxtgzzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhxtgzzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhxtgzzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhjsfs, lc_lcform_1_form.jhjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnmk" placeholder="请输入基础通用平台功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能点" prop="ptgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnd" placeholder="请输入基础通用平台功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptjhnx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptjhnx" placeholder="请输入基础通用平台计划性能" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptzmsfa" placeholder="请输入基础通用平台桌面适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptllsfa" placeholder="请输入基础通用平台浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.dqxtzt, lc_lcform_1_form.dqxtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.dqxtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.dqxtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxjhsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxjsfs, lc_lcform_1_form.zhybhxjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxbsfs, lc_lcform_1_form.zhybhxbsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxbsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxbsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="本地化部署" prop="local_deploy">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.local_deploy, lc_lcform_1_form.local_deploy) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.local_deploy" placeholder="请选择本地化部署" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.local_deploy || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxybspt, lc_lcform_1_form.zhybhxybspt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxybspt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxybspt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cloud_deploy_version }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cloud_deploy_version" placeholder="请输入云部署版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="混合部署" prop="hybrid_deploy_app">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hybrid_deploy_app }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hybrid_deploy_app" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnmk" placeholder="请输入综合/一般/核心系统功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnd" placeholder="请输入综合/一般/核心系统功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxxnzb }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxxnzb" placeholder="请输入综合/一般/核心系统性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxczswlzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxzmsfa" placeholder="请输入综合/一般/核心系统桌面终端适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxllsfa" placeholder="请输入综合/一般/核心系统浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云平台品牌" prop="yptppmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yptppmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yptppmc" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度推进情况" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入综合办公系统本季度推进情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统单轨上线数" prop="office_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_single_online" placeholder="请输入综合办公系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统上线总数" prop="office_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_total_online" placeholder="请输入综合办公系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统单轨上线数" prop="zhbgxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxsbn" placeholder="请输入综合办公系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统上线总数" prop="zhbgxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxsbn" placeholder="请输入综合办公系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxlj" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxslj" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统截止本季度存量系统替代率" prop="office_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_stock_replace_rate" placeholder="请输入综合办公系统截止本季度存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统单轨上线数" prop="general_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_single_online" placeholder="请输入一般业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统上线总数" prop="general_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_total_online" placeholder="请输入一般业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统单轨上线数" prop="ybxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxsbn" placeholder="请输入一般业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统上线总数" prop="ybxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxsbn" placeholder="请输入一般业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxlj" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxslj" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统当前存量系统替代率" prop="ybxtcltdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtcltdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtcltdl" placeholder="请输入一般业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统截止本季度，大型机/小型机下移情况" prop="ybxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ybxtdxjxyqk" placeholder="请输入一般业务系统截止本季度，大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统模块/功能域拆分情况" prop="hxxtgncfqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtgncfqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtgncfqk" placeholder="请输入核心业务系统模块/功能域拆分情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统单轨上线数" prop="core_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_single_online" placeholder="请输入核心业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统上线总数" prop="core_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_total_online" placeholder="请输入核心业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统单轨上线数" prop="hxywxtbndxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtdgsxs" placeholder="请输入核心业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统上线总数" prop="hxywxtbndxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtsxzs" placeholder="请输入核心业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgsxs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统当前存量系统替代率" prop="core_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_stock_replace_rate" placeholder="请输入核心业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创硬件环境网络流量承载占比" prop="xcwlllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcwlllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcwlllczzb" placeholder="请输入核心业务系统信创硬件环境网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库网络流量承载占比" prop="xcsjkllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkllczzb" placeholder="请输入核心业务系统信创数据库网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库集群实际业务流量承载占比" prop="xcsjkjqllcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkjqllcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkjqllcz" placeholder="请输入核心业务系统信创数据库集群实际业务流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统业务模块单轨数量占比" prop="ywmkdgslzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywmkdgslzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ywmkdgslzb" placeholder="请输入核心业务系统业务模块单轨数量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创软硬件环境独立承载总业务量占比" prop="xcrjyhdlcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyhdlcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyhdlcz" placeholder="请输入核心业务系统信创软硬件环境独立承载总业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务总体完成情况，替代难度" prop="hxxtzqwctd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzqwctd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtzqwctd" placeholder="请输入核心业务总体完成情况，替代难度" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统大型机/小型机下移情况" prop="hxxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtdxjxyqk" placeholder="请输入核心业务系统大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况技术攻关需求及进展" prop="jsgjxqjjz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsgjxqjjz }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jsgjxqjjz" placeholder="请输入产业贡献情况技术攻关需求及进展" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况兼容适配" prop="jrsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jrsj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jrsj" placeholder="请输入产业贡献情况兼容适配" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况产品迭代" prop="cpdd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpdd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.cpdd" placeholder="请输入产业贡献情况产品迭代" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况开源生态共享" prop="kystgx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kystgx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.kystgx" placeholder="请输入产业贡献情况开源生态共享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况人才培育" prop="rcpy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.rcpy }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.rcpy" placeholder="请输入产业贡献情况人才培育" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况合作共建" prop="hzgj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hzgj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hzgj" placeholder="请输入产业贡献情况合作共建" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况经验分享" prop="jyfx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jyfx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jyfx" placeholder="请输入产业贡献情况经验分享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他存在的困难和问题" prop="ckndwt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ckndwt }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ckndwt" placeholder="请输入其他存在的困难和问题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他对产业侧的需求和建议" prop="dcyxqxjyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dcyxqxjyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.dcyxqxjyj" placeholder="请输入其他对产业侧的需求和建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="技术路线" prop="jsll">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jsll, lc_lcform_1_form.jsll) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jsll"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jsll || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统状态" prop="xtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xtzt, lc_lcform_1_form.xtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="是否单轨" prop="sfdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfdg, lc_lcform_1_form.sfdg) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sfdg"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sfdg || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.single_track_date }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.single_track_date" placeholder="请输入(预计) 单轨时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="使用人数占比" prop="syrszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syrszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.syrszb" placeholder="请输入使用人数占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题出现时间" prop="wtcxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wtcxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.wtcxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="应用场景" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题等级" prop="wtdj">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtdj, lc_lcform_1_form.wtdj) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtdj" :options="lc_lcform_1_fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="所属产品类型" prop="sscplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sscplx, lc_lcform_1_form.sscplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sscplx" placeholder="请选择所属产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sscplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpmxjxbb }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题描述" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入问题描述" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提出单位" prop="wtctdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtctdw, lc_lcform_1_form.wtctdw) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtctdw" :options="lc_lcform_1_fieldOptions.wtctdw || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题提出单位" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提交用户" prop="wttjyh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wttjyh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wttjyh" placeholder="请输入问题提交用户" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="联系方式" prop="lxfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.lxfs }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.lxfs" placeholder="请输入联系方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="责任主体" prop="zrzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zrzt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zrzt" placeholder="请输入责任主体" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类别" prop="wtlb">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtlb, lc_lcform_1_form.wtlb) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtlb"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtlb || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="解决方法" prop="jjff">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jjff }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jjff" placeholder="请输入解决方法" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题状态" prop="wtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtzt, lc_lcform_1_form.wtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="机构名称" prop="jgh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgh" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源数据库名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开源数据库名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源中间件名称" prop="kyzjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyzjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyzjj" placeholder="请输入开源中间件名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源操作系统名称" prop="kyczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyczxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyczxt" placeholder="请输入开源操作系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="应用场景" prop="yycj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yycj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yycj" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="对产业侧需求建议" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入对产业侧需求建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="其他" prop="syyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.syyj" placeholder="请输入其他" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="机构名称" prop="jggm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jggm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jggm" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型名称" prop="cplxmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cplxmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cplxmc" placeholder="请输入产品类型名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="相关软硬件是否通过安全可靠测评" prop="aqkkcp">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.aqkkcp, lc_lcform_1_form.aqkkcp) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.aqkkcp"><el-radio v-for="opt in lc_lcform_1_fieldOptions.aqkkcp || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="采购产品数量（本季度）" prop="cgslbj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgslbj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgslbj" placeholder="请输入采购产品数量（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品采购金额（本季度）" prop="cgjebj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgjebj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgjebj" placeholder="请输入产品采购金额（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品数量（2026年以来，截至本季度）" prop="ljsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljsl" placeholder="请输入累计采购产品数量（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品金额（2026年以来，截至本季度）" prop="ljje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljje" placeholder="请输入累计采购产品金额（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="备注" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本季度信创软硬件产品采购金额" prop="quarterly_purchase_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.quarterly_purchase_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.quarterly_purchase_amount" placeholder="请输入本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本年截至本季度信创软硬件采购金额" prop="year_to_date_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.year_to_date_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.year_to_date_amount" placeholder="请输入本年截至本季度信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="2019年以来，截至本季度信创软硬件产品采购金额" prop="cumulative_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cumulative_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cumulative_amount" placeholder="请输入2019年以来，截至本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="完整性情况" prop="wzxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wzxqk, lc_lcform_1_form.wzxqk) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wzxqk"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wzxqk || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="文档名称" prop="wdmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wdmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wdmc" placeholder="请输入文档名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="证明方式" prop="zmfs1">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zmfs1" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zmfs1" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="证明方式" prop="zmfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmfs }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmfs" placeholder="请输入证明方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjyjcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexxxrjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjcgzeb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexxjscgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeybcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybrjcgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybcgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统总系统数" prop="qtxtzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzxts" placeholder="请输入全体系统总系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxcgzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtdgs" placeholder="请输入全体系统单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtsgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtsgs" placeholder="请输入全体系统双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxczzb" placeholder="请输入全体系统信创总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制证明材料" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制是否完成" prop="yszrz">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yszrz" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yszrz" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队证明材料" prop="rccdcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.rccdcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.rccdcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.rccdsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.rccdsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况证明材料" prop="ldjcqkcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关证明材料" prop="yfygjcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.yfygjcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.yfygjcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yfygjsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yfygjsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估证明材料" prop="gmsmyjapcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入未完成系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="已完成模块" prop="ywcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ywcgn" placeholder="请输入已完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成模块" prop="wwcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wwcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wwcgn" placeholder="请输入未完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="相关原因" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关原因" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sfcjzdj" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sfcjzdj" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="相关情况记录" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关情况记录" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="CPU品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入CPU品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="操作系统品牌" prop="czxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.czxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.czxt" placeholder="请输入操作系统品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="数据库品牌" prop="sjk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sjk" placeholder="请输入数据库品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="中间件品牌" prop="zjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zjj" placeholder="请输入中间件品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享形式" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入本年度信创经验分享形式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享参与次数" prop="xcjyfxcs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcjyfxcs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcjyfxcs" placeholder="请输入本年度信创经验分享参与次数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="详细说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入详细说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展部门" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开展部门" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展时间" prop="kzsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kzsj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kzsj" placeholder="请输入开展时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="是否有审计报告 / 整改意见" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择是否有审计报告 / 整改意见" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="审计报告 / 整改意见详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入审计报告 / 整改意见详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.kyzlgh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.kyzlgh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划落实详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入开源治理纳入实施方案和规划落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.zdtx" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.zdtx" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略落实详情" prop="zdtxsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zdtxsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zdtxsm" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sqzh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sqzh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" prop="sqzhsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sqzhsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sqzhsm" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gjfwpt" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gjfwpt" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" prop="gjfwptsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.gjfwptsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.gjfwptsm" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="现有产品总量" prop="dwxycpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxycpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxycpzl" placeholder="请输入现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品数量" prop="xccpsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpsl" placeholder="请输入信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品占比" prop="xccpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpzb" placeholder="请输入信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有产品总量" prop="zmzdcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzl" placeholder="请输入桌面终端本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有信创产品数量" prop="zmzdxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxccp" placeholder="请输入桌面终端本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端现有信创产品占比" prop="zmzdcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzb" placeholder="请输入桌面终端现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有产品总量" prop="zmzdczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzl" placeholder="请输入桌面终端操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有信创产品数量" prop="zmzdczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtxccp" placeholder="请输入桌面终端操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统现有信创产品占比" prop="zmzdczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzb" placeholder="请输入桌面终端操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有产品总量" prop="fwqcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzl" placeholder="请输入服务器本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有信创产品数量" prop="fwqxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqxccp" placeholder="请输入服务器本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器现有信创产品占比" prop="fwqcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzb" placeholder="请输入服务器现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有产品总量" prop="fwqczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzl" placeholder="请输入服务器操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有信创产品数量" prop="fwqczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtxccp" placeholder="请输入服务器操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统现有信创产品占比" prop="fwqczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzb" placeholder="请输入服务器操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有产品总量" prop="sjkcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzl" placeholder="请输入数据库本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有信创产品数量" prop="sjkxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkxccp" placeholder="请输入数据库本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库现有信创产品占比" prop="sjkcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzb" placeholder="请输入数据库现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有产品总量" prop="wlsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzl" placeholder="请输入网络设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有信创产品数量" prop="wlsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbxccp" placeholder="请输入网络设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备现有信创产品占比" prop="wlsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzb" placeholder="请输入网络设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有产品总量" prop="ccsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzl" placeholder="请输入存储设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有信创产品数量" prop="ccsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbxccp" placeholder="请输入存储设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备现有信创产品占比" prop="ccsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzb" placeholder="请输入存储设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位现有数量" prop="dwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxyxtsl" placeholder="请输入综合办公系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位信创改造数量" prop="xcxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtsl" placeholder="请输入综合办公系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统信创改造系统占比" prop="xcxtzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtzb" placeholder="请输入综合办公系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位现有数量" prop="ybywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxyxtsl" placeholder="请输入一般业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位信创改造数量" prop="ybywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxtxcsl" placeholder="请输入一般业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统信创改造系统占比" prop="ybywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtxcgzbl" placeholder="请输入一般业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位现有数量" prop="hxywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxyxtsl" placeholder="请输入核心业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位信创改造数量" prop="hxywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxtxcsl" placeholder="请输入核心业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统信创改造系统占比" prop="hxywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtxcgzbl" placeholder="请输入核心业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="平台类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择平台类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实施方案计划上线时间" prop="ssfaxtsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ssfaxtsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.ssfaxtsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际上线时间" prop="sjxssj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxssj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.sjxssj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="单轨运行时间" prop="dgyxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dgyxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.dgyxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认建设方式" prop="sxsjqrjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sxsjqrjsfs, lc_lcform_1_form.sxsjqrjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sxsjqrjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sxsjqrjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqrzyypt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署类型" prop="bdhhbblx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bdhhbblx, lc_lcform_1_form.bdhhbblx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.bdhhbblx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.bdhhbblx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云部署建设方式" prop="jctyptjsway">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jctyptjsway, lc_lcform_1_form.jctyptjsway) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.jctyptjsway" placeholder="请选择云部署建设方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.jctyptjsway || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台品牌" prop="jctyptyptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptyptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptyptpp" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台版本号" prop="jctyptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptbbh" placeholder="请输入云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="混合部署" prop="hhbsyy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hhbsyy }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hhbsyy" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能模块" prop="jctyptjhwgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptjhwgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jctyptjhwgn" placeholder="请输入计划核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能点" prop="jhgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhgn" placeholder="请输入计划核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnmk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnmk" placeholder="请输入完成核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnd }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnd" placeholder="请输入完成核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能证明方式" prop="zjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="服务器计划替代范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入服务器计划替代范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能指标" prop="jhxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhxn" placeholder="请输入性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能场景" prop="sjgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjgn" placeholder="请输入性能场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能情况" prop="sjxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjxn" placeholder="请输入性能情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际性能证明方式" prop="sjxnzjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端计划适配方案" prop="zmzdsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjf" placeholder="请输入桌面终端计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端实际适配情况" prop="zmzdsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjsp" placeholder="请输入桌面终端实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器计划适配方案" prop="llqsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjsp" placeholder="请输入浏览器计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器实际适配情况" prop="llqsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjf" placeholder="请输入浏览器实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="部署方式" prop="bsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bsfs, lc_lcform_1_form.bsfs) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.bsfs" placeholder="请选择部署方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.bsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计采购总金额 (元)" prop="xcryjcpzsjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjcgzje" placeholder="请输入信创软硬件产品总计采购总金额 (元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计信创采购比例" prop="xcryjcpzsjxcrjcgbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjxcrjcgbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjxcrjcgbl" placeholder="请输入信创软硬件产品总计信创采购比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购桌面终端总数量" prop="zmzdxzcgsbzdzzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzcgsbzdzzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzcgsbzdzzsl" placeholder="请输入桌面终端新增采购桌面终端总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量" prop="zmzdxzxccgsbzdzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzsl" placeholder="请输入桌面终端新增采购信创桌面终端数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量比例" prop="zmzdxzxccgsbzdzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzbl" placeholder="请输入桌面终端新增采购信创桌面终端数量比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端证明方式" prop="zmzdzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购存储网络设备总金额" prop="ccwlsbxzcqccwlsbzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzcqccwlsbzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzcqccwlsbzje" placeholder="请输入存储、网络设备新增采购存储网络设备总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额" prop="ccwlsbxzxccqccwlsbje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbje" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额比例" prop="ccwlsbxzxccqccwlsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbbl" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备证明方式" prop="ccwlsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备总数量" prop="jsjwjsbxzcjsjwjsbzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl" placeholder="请输入计算机外接设备新增采购计算机外接设备总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购信创计算机外接设备数量" prop="jsjwjsbxzxccjsjwjsbsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl" placeholder="请输入计算机外接设备新增采购信创计算机外接设备数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备金额比例" prop="jsjwjsbxzcjsjwjsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl" placeholder="请输入计算机外接设备新增采购计算机外接设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备证明方式" prop="jsjwjsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzt" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdg" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzt" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdg" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统系统总数" prop="hxxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtzt" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtdg" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="全体系统系统总数" prop="xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xtzs" placeholder="请输入全体系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="全体系统单轨运行数量" prop="dgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dgyxsl" placeholder="请输入全体系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1_hasRelateFormCols" label="相关信息" name="relate" lazy>
          <div class="lc-form-relate-pane">
            <LcRelateFormList :table-name="lc_lcform_1_prop_tableName" :id="lc_lcform_1_effectiveId" nav-position="top" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1_instanceId" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="lc_lcform_1_instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="lc_lcform_1_instanceId" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="lc_lcform_1_viewActiveTab === 'flowChart'" :instance-id="lc_lcform_1_instanceId" :key="lc_lcform_1_instanceId" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- 新增/编辑/复制/审批：全量表单（含 RelatedField） -->
    <el-form v-else ref="lc_lcform_1_formRef" :model="lc_lcform_1_form" :rules="lc_lcform_1_rules" label-width="160px" class="lc-table-form">
      <el-row :gutter="0">
        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构业务类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择机构业务类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="是否为关基单位" prop="sfwgjcssdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfwgjcssdw, lc_lcform_1_form.sfwgjcssdw) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sfwgjcssdw" placeholder="请选择是否为关基单位" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sfwgjcssdw || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="信创机构类型" prop="xcjglx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xcjglx, lc_lcform_1_form.xcjglx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xcjglx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xcjglx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="所属城市" prop="sscs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sscs }}</span></template><template v-else><city-select v-model="lc_lcform_1_form.sscs" placeholder="请选择所属城市" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="机构代码" prop="jgdm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgdm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgdm" placeholder="请输入机构代码" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'">
                          <el-form-item label="监管机构名称" prop="jgjgmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jgjgmc, lc_lcform_1_form.jgjgmc) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jgjgmc"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jgjgmc || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="运行状态" prop="yxzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.yxzt, lc_lcform_1_form.yxzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.yxzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.yxzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="信创状态" prop="xczt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xczt, lc_lcform_1_form.xczt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xczt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xczt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="系统功能范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入系统功能范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'">
                          <el-form-item label="保险系统类型" prop="bxxtlx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bxxtlx, lc_lcform_1_form.bxxtlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.bxxtlx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.bxxtlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类名称" prop="zyflmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zyflmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zyflmc" placeholder="请输入资源分类名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="资源分类" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择资源分类" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="产品类型" prop="cplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.cplx, lc_lcform_1_form.cplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.cplx" placeholder="请选择产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.cplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="数量" prop="sl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sl" placeholder="请输入数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="品牌型号" prop="resource_config_id">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.resource_config_id" :table-name="lc_lcform_1_prop_tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.resource_config_id" :table-name="lc_lcform_1_prop_tableName" column-name="resource_config_id" dialog-type="insert" show-type="table" placeholder="请选择品牌型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zyjcxx_ids'">
                          <el-form-item label="操作类型" prop="czlx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.czlx, lc_lcform_1_form.czlx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.czlx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.czlx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_软硬件采购总体预算金额(万元)" prop="qtxt_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_cgysje" placeholder="请输入全体系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_信创软硬件采购总体预算金额(万元)" prop="qtxt_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_xccgysje" placeholder="请输入全体系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信创软硬件采购预算总金额" prop="xcrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyjss" placeholder="请输入信创软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_年度计划单轨数量" prop="qtxt_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_dgsl" placeholder="请输入全体系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息软硬件采购预算总金额" prop="xxrjyjss">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxrjyjss }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxrjyjss" placeholder="请输入信息软硬件采购预算总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_年度计划双轨数量" prop="qtxt_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_sgsl" placeholder="请输入全体系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创软硬件预算占比" prop="jhxcryjzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcryjzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcryjzb" placeholder="请输入计划信创软硬件预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_计划存量替代数量" prop="qtxt_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_tdsldhsl" placeholder="请输入全体系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度信创投入预算" prop="ndztxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ndztxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ndztxxjsys" placeholder="请输入信息技术年度信创投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_系统总数" prop="qtxt_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_xtzs" placeholder="请输入全体系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="信息技术年度整体投入预算" prop="xcxxjsys">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxxjsys }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxxjsys" placeholder="请输入信息技术年度整体投入预算" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="全体系统_预计存量系统替代率" prop="qtxt_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxt_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxt_yjtdxdgl" placeholder="请输入全体系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计划信创信息技术预算占比" prop="jhxcxxjszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxcxxjszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jhxcxxjszb" placeholder="请输入计划信创信息技术预算占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_软硬件采购总体预算金额(万元)" prop="zhbg_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_cgysje" placeholder="请输入综合办公系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_信创软硬件采购总体预算金额(万元)" prop="zhbg_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_xccgysje" placeholder="请输入综合办公系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_年度计划单轨数量" prop="zhbg_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_dgsl" placeholder="请输入综合办公系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_年度计划双轨数量" prop="zhbg_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_sgsl" placeholder="请输入综合办公系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_计划存量替代数量" prop="zhbg_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_tdsldhsl" placeholder="请输入综合办公系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_系统总数" prop="zhbg_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_xtzs" placeholder="请输入综合办公系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="综合办公系统_预计存量系统替代率" prop="zhbg_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbg_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbg_yjtdxdgl" placeholder="请输入综合办公系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_软硬件采购总体预算金额(万元)" prop="ybyw_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_cgysje" placeholder="请输入一般业务系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_信创软硬件采购总体预算金额(万元)" prop="ybyw_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_xccgysje" placeholder="请输入一般业务系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_年度计划单轨数量" prop="ybyw_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_dgsl" placeholder="请输入一般业务系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_年度计划双轨数量" prop="ybyw_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_sgsl" placeholder="请输入一般业务系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_计划存量替代数量" prop="ybyw_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_tdsldhsl" placeholder="请输入一般业务系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_系统总数" prop="ybyw_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_xtzs" placeholder="请输入一般业务系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="一般业务系统_预计存量系统替代率" prop="ybyw_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybyw_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybyw_yjtdxdgl" placeholder="请输入一般业务系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_软硬件采购总体预算金额(万元)" prop="hxyw_cgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_cgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_cgysje" placeholder="请输入核心业务系统_软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_信创软硬件采购总体预算金额(万元)" prop="hxyw_xccgysje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_xccgysje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_xccgysje" placeholder="请输入核心业务系统_信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_年度计划单轨数量" prop="hxyw_dgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_dgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_dgsl" placeholder="请输入核心业务系统_年度计划单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_年度计划双轨数量" prop="hxyw_sgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_sgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_sgsl" placeholder="请输入核心业务系统_年度计划双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_计划存量替代数量" prop="hxyw_tdsldhsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_tdsldhsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_tdsldhsl" placeholder="请输入核心业务系统_计划存量替代数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="服务器采购计划" prop="fwqcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_系统总数" prop="hxyw_xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_xtzs" placeholder="请输入核心业务系统_系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="服务器操作系统采购计划" prop="fwqxtcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="fwqxtcgjh" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="核心业务系统_预计存量系统替代率" prop="hxyw_yjtdxdgl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxyw_yjtdxdgl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxyw_yjtdxdgl" placeholder="请输入核心业务系统_预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="桌面操作系统采购计划" prop="zmxtcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zmxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zmxtcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zmxtcgjh" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="数据库采购计划" prop="sjkcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.sjkcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.sjkcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="sjkcgjh" dialog-type="select" show-type="title" placeholder="请选择数据库采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="计算机终端采购计划" prop="jsjzdjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jsjzdjh" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jsjzdjh" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzdjh" dialog-type="select" show-type="title" placeholder="请选择计算机终端采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="打印机采购计划" prop="dyjcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dyjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dyjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="dyjcgjh" dialog-type="select" show-type="title" placeholder="请选择打印机采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="中间件采购计划" prop="zjjcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjjcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="zjjcgjh" dialog-type="select" show-type="title" placeholder="请选择中间件采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="网络设备采购计划" prop="wlsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.wlsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.wlsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="wlsbcgjh" dialog-type="select" show-type="title" placeholder="请选择网络设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="路由器采购计划" prop="lyqcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.lyqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.lyqcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="lyqcgjh" dialog-type="select" show-type="title" placeholder="请选择路由器采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="存储设备采购计划" prop="ccsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ccsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ccsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="ccsbcgjh" dialog-type="select" show-type="title" placeholder="请选择存储设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="CPU采购计划" prop="CPUcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.CPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.CPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="CPUcgjh" dialog-type="select" show-type="title" placeholder="请选择CPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="GPU采购计划" prop="GPUcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.GPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.GPUcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="GPUcgjh" dialog-type="select" show-type="title" placeholder="请选择GPU采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'trjh_id'">
                          <el-form-item label="外接设备采购计划" prop="qtwjsbcgjh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwjsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwjsbcgjh" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsbcgjh" dialog-type="select" show-type="title" placeholder="请选择外接设备采购计划" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="备注说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjysgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjydgsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxcjhgzxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxjyxczb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgyjdgsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjsgdssl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtyjcxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxcrjcgzjy }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywgxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="核心业务替代率" prop="hxywxtdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdl" placeholder="请输入核心业务替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="平台类型" prop="platform_type">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.platform_type, lc_lcform_1_form.platform_type) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.platform_type"><el-radio v-for="opt in lc_lcform_1_fieldOptions.platform_type || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhxtgzzt, lc_lcform_1_form.jhxtgzzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhxtgzzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhxtgzzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jhjsfs, lc_lcform_1_form.jhjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jhjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jhjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划技术路线" prop="jctyptjslxid">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jctyptjslxid" :table-name="lc_lcform_1_prop_tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jctyptjslxid" :table-name="lc_lcform_1_prop_tableName" column-name="jctyptjslxid" dialog-type="insert" show-type="table" placeholder="请选择基础通用平台计划技术路线" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnmk" placeholder="请输入基础通用平台功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台功能点" prop="ptgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptgnd" placeholder="请输入基础通用平台功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptjhnx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptjhnx" placeholder="请输入基础通用平台计划性能" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptzmsfa" placeholder="请输入基础通用平台桌面适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ptllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ptllsfa" placeholder="请输入基础通用平台浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.dqxtzt, lc_lcform_1_form.dqxtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.dqxtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.dqxtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxjhsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxdgsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxjsfs, lc_lcform_1_form.zhybhxjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxbsfs, lc_lcform_1_form.zhybhxbsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxbsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxbsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="本地化部署" prop="local_deploy">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.local_deploy, lc_lcform_1_form.local_deploy) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.local_deploy" placeholder="请选择本地化部署" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.local_deploy || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.zhybhxybspt, lc_lcform_1_form.zhybhxybspt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.zhybhxybspt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.zhybhxybspt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云部署版本号" prop="cloud_deploy_version">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cloud_deploy_version }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cloud_deploy_version" placeholder="请输入云部署版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="混合部署" prop="hybrid_deploy_app">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hybrid_deploy_app }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hybrid_deploy_app" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="技术路线确认（本地化部署）" prop="jslxbsidbdh">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jslxbsidbdh" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jslxbsidbdh" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（本地化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="技术路线确认（云化部署）" prop="jslxbsidyhbs">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jslxbsidyhbs" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jslxbsidyhbs" :table-name="lc_lcform_1_prop_tableName" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（云化部署）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnmk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnmk" placeholder="请输入综合/一般/核心系统功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxgnd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxgnd" placeholder="请输入综合/一般/核心系统功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxxnzb }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxxnzb" placeholder="请输入综合/一般/核心系统性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxczswlzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxzmsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxzmsfa" placeholder="请输入综合/一般/核心系统桌面终端适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhybhxllsfa }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zhybhxllsfa" placeholder="请输入综合/一般/核心系统浏览器适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xtgzjh_ids'">
                          <el-form-item label="云平台品牌" prop="yptppmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yptppmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yptppmc" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度推进情况" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入综合办公系统本季度推进情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统单轨上线数" prop="office_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_single_online" placeholder="请输入综合办公系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本季度系统上线总数" prop="office_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_qtr_total_online" placeholder="请输入综合办公系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统单轨上线数" prop="zhbgxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxsbn" placeholder="请输入综合办公系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统本年度系统上线总数" prop="zhbgxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxsbn" placeholder="请输入综合办公系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgsxlj" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtsxslj" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="综合办公系统截止本季度存量系统替代率" prop="office_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.office_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.office_stock_replace_rate" placeholder="请输入综合办公系统截止本季度存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统单轨上线数" prop="general_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_single_online" placeholder="请输入一般业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本季度系统上线总数" prop="general_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.general_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.general_qtr_total_online" placeholder="请输入一般业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统单轨上线数" prop="ybxtdgsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxsbn" placeholder="请输入一般业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统本年度系统上线总数" prop="ybxtsxsbn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxsbn }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxsbn" placeholder="请输入一般业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybxtdgsxlj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdgsxlj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdgsxlj" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybxtsxslj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtsxslj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtsxslj" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统当前存量系统替代率" prop="ybxtcltdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtcltdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtcltdl" placeholder="请输入一般业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="一般业务系统截止本季度，大型机/小型机下移情况" prop="ybxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ybxtdxjxyqk" placeholder="请输入一般业务系统截止本季度，大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统模块/功能域拆分情况" prop="hxxtgncfqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtgncfqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtgncfqk" placeholder="请输入核心业务系统模块/功能域拆分情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统单轨上线数" prop="core_qtr_single_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_single_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_single_online" placeholder="请输入核心业务系统本季度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本季度系统上线总数" prop="core_qtr_total_online">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_qtr_total_online }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_qtr_total_online" placeholder="请输入核心业务系统本季度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统单轨上线数" prop="hxywxtbndxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtdgsxs" placeholder="请输入核心业务系统本年度系统单轨上线数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统本年度系统上线总数" prop="hxywxtbndxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtbndxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtbndxtsxzs" placeholder="请输入核心业务系统本年度系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgsxs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgsxs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgsxs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统当前存量系统替代率" prop="core_stock_replace_rate">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.core_stock_replace_rate }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.core_stock_replace_rate" placeholder="请输入核心业务系统当前存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创硬件环境网络流量承载占比" prop="xcwlllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcwlllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcwlllczzb" placeholder="请输入核心业务系统信创硬件环境网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库网络流量承载占比" prop="xcsjkllczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkllczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkllczzb" placeholder="请输入核心业务系统信创数据库网络流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创数据库集群实际业务流量承载占比" prop="xcsjkjqllcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcsjkjqllcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcsjkjqllcz" placeholder="请输入核心业务系统信创数据库集群实际业务流量承载占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统业务模块单轨数量占比" prop="ywmkdgslzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywmkdgslzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ywmkdgslzb" placeholder="请输入核心业务系统业务模块单轨数量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统信创软硬件环境独立承载总业务量占比" prop="xcrjyhdlcz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcrjyhdlcz }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcrjyhdlcz" placeholder="请输入核心业务系统信创软硬件环境独立承载总业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务总体完成情况，替代难度" prop="hxxtzqwctd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzqwctd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtzqwctd" placeholder="请输入核心业务总体完成情况，替代难度" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="核心业务系统大型机/小型机下移情况" prop="hxxtdxjxyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdxjxyqk }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hxxtdxjxyqk" placeholder="请输入核心业务系统大型机/小型机下移情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况技术攻关需求及进展" prop="jsgjxqjjz">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsgjxqjjz }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jsgjxqjjz" placeholder="请输入产业贡献情况技术攻关需求及进展" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况兼容适配" prop="jrsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jrsj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jrsj" placeholder="请输入产业贡献情况兼容适配" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况产品迭代" prop="cpdd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpdd }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.cpdd" placeholder="请输入产业贡献情况产品迭代" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况开源生态共享" prop="kystgx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kystgx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.kystgx" placeholder="请输入产业贡献情况开源生态共享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况人才培育" prop="rcpy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.rcpy }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.rcpy" placeholder="请输入产业贡献情况人才培育" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况合作共建" prop="hzgj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hzgj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.hzgj" placeholder="请输入产业贡献情况合作共建" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="产业贡献情况经验分享" prop="jyfx">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jyfx }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jyfx" placeholder="请输入产业贡献情况经验分享" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他存在的困难和问题" prop="ckndwt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ckndwt }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.ckndwt" placeholder="请输入其他存在的困难和问题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztjz_id'">
                          <el-form-item label="其他对产业侧的需求和建议" prop="dcyxqxjyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dcyxqxjyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.dcyxqxjyj" placeholder="请输入其他对产业侧的需求和建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="技术路线" prop="jsll">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jsll, lc_lcform_1_form.jsll) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.jsll"><el-radio v-for="opt in lc_lcform_1_fieldOptions.jsll || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="系统状态" prop="xtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.xtzt, lc_lcform_1_form.xtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.xtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.xtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 上线时间" prop="yjsxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yjsxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="是否单轨" prop="sfdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sfdg, lc_lcform_1_form.sfdg) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sfdg"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sfdg || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="承载业务量占比" prop="jcywllzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jcywllzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jcywllzb" placeholder="请输入承载业务量占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="(预计) 单轨时间" prop="single_track_date">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.single_track_date }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.single_track_date" placeholder="请输入(预计) 单轨时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xttdqk_ids'">
                          <el-form-item label="使用人数占比" prop="syrszb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syrszb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.syrszb" placeholder="请输入使用人数占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题出现时间" prop="wtcxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wtcxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.wtcxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="应用场景" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题等级" prop="wtdj">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtdj, lc_lcform_1_form.wtdj) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtdj" :options="lc_lcform_1_fieldOptions.wtdj || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题等级" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="所属产品类型" prop="sscplx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sscplx, lc_lcform_1_form.sscplx) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.sscplx" placeholder="请选择所属产品类型" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.sscplx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="产品名称及型号 / 版本" prop="cpmxjxbb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cpmxjxbb }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cpmxjxbb" placeholder="请输入产品名称及型号 / 版本" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题描述" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入问题描述" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提出单位" prop="wtctdw">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtctdw, lc_lcform_1_form.wtctdw) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.wtctdw" :options="lc_lcform_1_fieldOptions.wtctdw || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择问题提出单位" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题提交用户" prop="wttjyh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wttjyh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wttjyh" placeholder="请输入问题提交用户" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="联系方式" prop="lxfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.lxfs }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.lxfs" placeholder="请输入联系方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="责任主体" prop="zrzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zrzt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zrzt" placeholder="请输入责任主体" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题类别" prop="wtlb">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtlb, lc_lcform_1_form.wtlb) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtlb"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtlb || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="解决方法" prop="jjff">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jjff }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jjff" placeholder="请输入解决方法" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="问题状态" prop="wtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wtzt, lc_lcform_1_form.wtzt) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wtzt"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wtzt || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cpsywttz_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="机构名称" prop="jgh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jgh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jgh" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源数据库名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开源数据库名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源中间件名称" prop="kyzjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyzjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyzjj" placeholder="请输入开源中间件名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="开源操作系统名称" prop="kyczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kyczxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kyczxt" placeholder="请输入开源操作系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="应用场景" prop="yycj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.yycj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.yycj" placeholder="请输入应用场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="对产业侧需求建议" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入对产业侧需求建议" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="其他" prop="syyj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.syyj }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.syyj" placeholder="请输入其他" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyjssyqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="机构名称" prop="jggm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jggm }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jggm" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品类型名称" prop="cplxmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cplxmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.cplxmc" placeholder="请输入产品类型名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="型号" prop="xh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.xh" placeholder="请输入型号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="相关软硬件是否通过安全可靠测评" prop="aqkkcp">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.aqkkcp, lc_lcform_1_form.aqkkcp) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.aqkkcp"><el-radio v-for="opt in lc_lcform_1_fieldOptions.aqkkcp || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="采购产品数量（本季度）" prop="cgslbj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgslbj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgslbj" placeholder="请输入采购产品数量（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="产品采购金额（本季度）" prop="cgjebj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cgjebj }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cgjebj" placeholder="请输入产品采购金额（本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品数量（2026年以来，截至本季度）" prop="ljsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljsl" placeholder="请输入累计采购产品数量（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="累计采购产品金额（2026年以来，截至本季度）" prop="ljje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ljje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ljje" placeholder="请输入累计采购产品金额（2026年以来，截至本季度）" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcryjcgtj_ids'">
                          <el-form-item label="备注" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入备注" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="机构名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入机构名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本季度信创软硬件产品采购金额" prop="quarterly_purchase_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.quarterly_purchase_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.quarterly_purchase_amount" placeholder="请输入本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="本年截至本季度信创软硬件采购金额" prop="year_to_date_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.year_to_date_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.year_to_date_amount" placeholder="请输入本年截至本季度信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xccpjdcgqk_id'">
                          <el-form-item label="2019年以来，截至本季度信创软硬件产品采购金额" prop="cumulative_amount">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.cumulative_amount }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.cumulative_amount" placeholder="请输入2019年以来，截至本季度信创软硬件产品采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="服务器" prop="server_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.server_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.server_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="服务器操作系统" prop="server_os_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.server_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.server_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="server_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="桌面操作系统" prop="desktop_os_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.desktop_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.desktop_os_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="desktop_os_purchase" dialog-type="insert" show-type="table" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="数据库" prop="database_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.database_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="database_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.database_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="database_purchase" dialog-type="insert" show-type="table" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="计算机终端" prop="computer_terminal">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.computer_terminal" :table-name="lc_lcform_1_prop_tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.computer_terminal" :table-name="lc_lcform_1_prop_tableName" column-name="computer_terminal" dialog-type="insert" show-type="table" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="金融机具（仅银行业机构填报）" prop="financial_equipment">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.financial_equipment" :table-name="lc_lcform_1_prop_tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.financial_equipment" :table-name="lc_lcform_1_prop_tableName" column-name="financial_equipment" dialog-type="insert" show-type="table" placeholder="请选择金融机具（仅银行业机构填报）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="打印机" prop="printer_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.printer_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.printer_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="printer_purchase" dialog-type="insert" show-type="table" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="中间件" prop="middleware_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.middleware_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.middleware_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="middleware_purchase" dialog-type="insert" show-type="table" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="网络设备" prop="network_device">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.network_device" :table-name="lc_lcform_1_prop_tableName" column-name="network_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.network_device" :table-name="lc_lcform_1_prop_tableName" column-name="network_device" dialog-type="insert" show-type="table" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="路由器" prop="router_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.router_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="router_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.router_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="router_purchase" dialog-type="insert" show-type="table" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="存储设备" prop="storage_device">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.storage_device" :table-name="lc_lcform_1_prop_tableName" column-name="storage_device" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.storage_device" :table-name="lc_lcform_1_prop_tableName" column-name="storage_device" dialog-type="insert" show-type="table" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="CPU" prop="cpu_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="cpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="GPU" prop="gpu_purchase">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gpu_purchase" :table-name="lc_lcform_1_prop_tableName" column-name="gpu_purchase" dialog-type="insert" show-type="table" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jzbjdxccpjdcgqk_id'">
                          <el-form-item label="除打印机外的计算机外接设备" prop="other_peripheral">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.other_peripheral" :table-name="lc_lcform_1_prop_tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.other_peripheral" :table-name="lc_lcform_1_prop_tableName" column-name="other_peripheral" dialog-type="insert" show-type="table" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="完整性情况" prop="wzxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.wzxqk, lc_lcform_1_form.wzxqk) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.wzxqk"><el-radio v-for="opt in lc_lcform_1_fieldOptions.wzxqk || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="文档名称" prop="wdmc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wdmc }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wdmc" placeholder="请输入文档名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="证明方式" prop="zmfs1">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zmfs1" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zmfs1" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="证明方式" prop="zmfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmfs }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmfs" placeholder="请输入证明方式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjyjcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexxxrjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ryjjexcrjcgzeb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexxjscgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xxjsjexccgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeybcgje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybrjcgze }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtjeyybcgzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统总系统数" prop="qtxtzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzxts" placeholder="请输入全体系统总系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxcgzxts }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtzhbgxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtybywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxthxywxtfxc }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtdgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtdgs" placeholder="请输入全体系统单轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtsgs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtsgs" placeholder="请输入全体系统双轨数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.qtxtxczzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.qtxtxczzb" placeholder="请输入全体系统信创总占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndjhgzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtndsjsxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtdgszs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtljxtsxzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtclxttdl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="服务器" prop="fws">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fws" :table-name="lc_lcform_1_prop_tableName" column-name="fws" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fws" :table-name="lc_lcform_1_prop_tableName" column-name="fws" dialog-type="select" show-type="title" placeholder="请选择服务器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="服务器操作系统" prop="fwqczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.fwqczxt" :table-name="lc_lcform_1_prop_tableName" column-name="fwqczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.fwqczxt" :table-name="lc_lcform_1_prop_tableName" column-name="fwqczxt" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="桌面操作系统" prop="zmczxt">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zmczxt" :table-name="lc_lcform_1_prop_tableName" column-name="zmczxt" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zmczxt" :table-name="lc_lcform_1_prop_tableName" column-name="zmczxt" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="数据库" prop="sjk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.sjk" :table-name="lc_lcform_1_prop_tableName" column-name="sjk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.sjk" :table-name="lc_lcform_1_prop_tableName" column-name="sjk" dialog-type="select" show-type="title" placeholder="请选择数据库" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="计算机终端" prop="jsjzd">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jsjzd" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzd" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jsjzd" :table-name="lc_lcform_1_prop_tableName" column-name="jsjzd" dialog-type="select" show-type="title" placeholder="请选择计算机终端" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="打印机" prop="dyj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dyj" :table-name="lc_lcform_1_prop_tableName" column-name="dyj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dyj" :table-name="lc_lcform_1_prop_tableName" column-name="dyj" dialog-type="select" show-type="title" placeholder="请选择打印机" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="中间件" prop="zjj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjj" :table-name="lc_lcform_1_prop_tableName" column-name="zjj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjj" :table-name="lc_lcform_1_prop_tableName" column-name="zjj" dialog-type="select" show-type="title" placeholder="请选择中间件" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="网络设备" prop="wlsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.wlsb" :table-name="lc_lcform_1_prop_tableName" column-name="wlsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.wlsb" :table-name="lc_lcform_1_prop_tableName" column-name="wlsb" dialog-type="select" show-type="title" placeholder="请选择网络设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="路由器" prop="lyq">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.lyq" :table-name="lc_lcform_1_prop_tableName" column-name="lyq" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.lyq" :table-name="lc_lcform_1_prop_tableName" column-name="lyq" dialog-type="select" show-type="title" placeholder="请选择路由器" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="存储设备" prop="ccsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ccsb" :table-name="lc_lcform_1_prop_tableName" column-name="ccsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ccsb" :table-name="lc_lcform_1_prop_tableName" column-name="ccsb" dialog-type="select" show-type="title" placeholder="请选择存储设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="CPU" prop="cpu">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpu" :table-name="lc_lcform_1_prop_tableName" column-name="cpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpu" :table-name="lc_lcform_1_prop_tableName" column-name="cpu" dialog-type="select" show-type="title" placeholder="请选择CPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="GPU" prop="gpu">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gpu" :table-name="lc_lcform_1_prop_tableName" column-name="gpu" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gpu" :table-name="lc_lcform_1_prop_tableName" column-name="gpu" dialog-type="select" show-type="title" placeholder="请选择GPU" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'">
                          <el-form-item label="除打印机外的计算机外接设备" prop="qtwjsb">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwjsb" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsb" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwjsb" :table-name="lc_lcform_1_prop_tableName" column-name="qtwjsb" dialog-type="select" show-type="title" placeholder="请选择除打印机外的计算机外接设备" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制证明材料" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="一把手责任制是否完成" prop="yszrz">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yszrz" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yszrz" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队证明材料" prop="rccdcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.rccdcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.rccdcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="人才团队是否完成" prop="rccdsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.rccdsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.rccdsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况证明材料" prop="ldjcqkcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ldjcqkcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="漏洞监测情况是否完成" prop="ldjcqksfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.ldjcqksfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关证明材料" prop="yfygjcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.yfygjcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.yfygjcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="自主研发攻关是否完成" prop="yfygjsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.yfygjsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.yfygjsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估证明材料" prop="gmsmyjapcl">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.gmsmyjapcl" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ndrwzbwcqk_id'">
                          <el-form-item label="国密安全评估是否完成" prop="gmsmyjapsfwc">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gmsmyjapsfwc" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入未完成系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="已完成模块" prop="ywcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ywcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ywcgn" placeholder="请输入已完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="未完成模块" prop="wwcgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wwcgn }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wwcgn" placeholder="请输入未完成模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="相关原因" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关原因" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ssfagzrwwwcqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="综合办公系统上线情况" prop="zhbgxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zhbgxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zhbgxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="zhbgxtsxqk" dialog-type="select" show-type="title" placeholder="请选择综合办公系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="一般业务系统上线情况" prop="ybywxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ybywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ybywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="ybywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择一般业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'sxqk_id'">
                          <el-form-item label="核心业务系统上线情况" prop="hxywxtsxqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.hxywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.hxywxtsxqk" :table-name="lc_lcform_1_prop_tableName" column-name="hxywxtsxqk" dialog-type="select" show-type="title" placeholder="请选择核心业务系统上线情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="是否存在以零元或明显低于市场合理价格的超低价中标的情况" prop="sfcjzdj">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sfcjzdj" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sfcjzdj" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="相关情况记录" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入相关情况记录" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'cgzbqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="CPU品牌" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入CPU品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="操作系统品牌" prop="czxt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.czxt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.czxt" placeholder="请输入操作系统品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="数据库品牌" prop="sjk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sjk" placeholder="请输入数据库品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="中间件品牌" prop="zjj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zjj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zjj" placeholder="请输入中间件品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xctdlxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享形式" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入本年度信创经验分享形式" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="本年度信创经验分享参与次数" prop="xcjyfxcs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcjyfxcs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcjyfxcs" placeholder="请输入本年度信创经验分享参与次数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="详细说明" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入详细说明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcjyfxqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展部门" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入开展部门" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="开展时间" prop="kzsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.kzsj }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.kzsj" placeholder="请输入开展时间" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="是否有审计报告 / 整改意见" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择是否有审计报告 / 整改意见" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="审计报告 / 整改意见详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入审计报告 / 整改意见详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xcsjqk_ids'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划是否落实" prop="kyzlgh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.kyzlgh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.kyzlgh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="开源治理纳入实施方案和规划落实详情" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入开源治理纳入实施方案和规划落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略是否落实" prop="zdtx">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.zdtx" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.zdtx" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源治理制度体系、制定开源治理应用策略落实详情" prop="zdtxsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zdtxsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zdtxsm" placeholder="请输入建立开源治理制度体系、制定开源治理应用策略落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献是否落实" prop="sqzh">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.sqzh" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.sqzh" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" prop="sqzhsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sqzhsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sqzhsm" placeholder="请输入参与开源社区、开源基金会等开源组织，具有开源技术成果贡献落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务是否落实" prop="gjfwpt">
                            <template v-if="lc_lcform_1_isReadOnly"><el-switch v-model="lc_lcform_1_form.gjfwpt" :disabled="true" /></template><template v-else><el-switch v-model="lc_lcform_1_form.gjfwpt" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" prop="gjfwptsm">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.gjfwptsm }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.gjfwptsm" placeholder="请输入建立开源技术公共服务平台，为行业机构提供开源治理服务落实详情" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'kyzllsqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="产品类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择产品类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="现有产品总量" prop="dwxycpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxycpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxycpzl" placeholder="请输入现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品数量" prop="xccpsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpsl" placeholder="请输入信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="信创产品占比" prop="xccpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xccpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xccpzb" placeholder="请输入信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有产品总量" prop="zmzdcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzl" placeholder="请输入桌面终端本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端本单位现有信创产品数量" prop="zmzdxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxccp" placeholder="请输入桌面终端本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端现有信创产品占比" prop="zmzdcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdcpzb" placeholder="请输入桌面终端现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有产品总量" prop="zmzdczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzl" placeholder="请输入桌面终端操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统本单位现有信创产品数量" prop="zmzdczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtxccp" placeholder="请输入桌面终端操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="桌面终端操作系统现有信创产品占比" prop="zmzdczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdczxtcpzb" placeholder="请输入桌面终端操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有产品总量" prop="fwqcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzl" placeholder="请输入服务器本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器本单位现有信创产品数量" prop="fwqxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqxccp" placeholder="请输入服务器本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器现有信创产品占比" prop="fwqcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqcpzb" placeholder="请输入服务器现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有产品总量" prop="fwqczxtcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzl" placeholder="请输入服务器操作系统本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统本单位现有信创产品数量" prop="fwqczxtxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtxccp" placeholder="请输入服务器操作系统本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="服务器操作系统现有信创产品占比" prop="fwqczxtcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.fwqczxtcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.fwqczxtcpzb" placeholder="请输入服务器操作系统现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有产品总量" prop="sjkcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzl" placeholder="请输入数据库本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库本单位现有信创产品数量" prop="sjkxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkxccp" placeholder="请输入数据库本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="数据库现有信创产品占比" prop="sjkcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjkcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.sjkcpzb" placeholder="请输入数据库现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有产品总量" prop="wlsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzl" placeholder="请输入网络设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备本单位现有信创产品数量" prop="wlsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbxccp" placeholder="请输入网络设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="网络设备现有信创产品占比" prop="wlsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wlsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.wlsbcpzb" placeholder="请输入网络设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有产品总量" prop="ccsbcpzl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzl" placeholder="请输入存储设备本单位现有产品总量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备本单位现有信创产品数量" prop="ccsbxccp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbxccp }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbxccp" placeholder="请输入存储设备本单位现有信创产品数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="存储设备现有信创产品占比" prop="ccsbcpzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccsbcpzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccsbcpzb" placeholder="请输入存储设备现有信创产品占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkcp_id'">
                          <el-form-item label="其他可自行补充产品" prop="other_product_info">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.other_product_info" :table-name="lc_lcform_1_prop_tableName" column-name="other_product_info" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.other_product_info" :table-name="lc_lcform_1_prop_tableName" column-name="other_product_info" dialog-type="insert" show-type="table" placeholder="请选择其他可自行补充产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="系统类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择系统类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位现有数量" prop="dwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dwxyxtsl" placeholder="请输入综合办公系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统本单位信创改造数量" prop="xcxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtsl" placeholder="请输入综合办公系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="综合办公系统信创改造系统占比" prop="xcxtzb">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcxtzb }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcxtzb" placeholder="请输入综合办公系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位现有数量" prop="ybywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxyxtsl" placeholder="请输入一般业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统本单位信创改造数量" prop="ybywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtdwxtxcsl" placeholder="请输入一般业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="一般业务系统信创改造系统占比" prop="ybywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybywxtxtxcgzbl" placeholder="请输入一般业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位现有数量" prop="hxywxtdwxyxtsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxyxtsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxyxtsl" placeholder="请输入核心业务系统本单位现有数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统本单位信创改造数量" prop="hxywxtdwxtxcsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtdwxtxcsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtdwxtxcsl" placeholder="请输入核心业务系统本单位信创改造数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'xczttjxgsjqkxt_id'">
                          <el-form-item label="核心业务系统信创改造系统占比" prop="hxywxtxtxcgzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxywxtxtxcgzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxywxtxtxcgzbl" placeholder="请输入核心业务系统信创改造系统占比" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="系统名称" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入系统名称" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="平台类型" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择平台类型" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实施方案计划上线时间" prop="ssfaxtsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ssfaxtsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.ssfaxtsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际上线时间" prop="sjxssj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxssj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.sjxssj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="单轨运行时间" prop="dgyxsj">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dgyxsj }}</span></template><template v-else><el-date-picker v-model="lc_lcform_1_form.dgyxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认建设方式" prop="sxsjqrjsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.sxsjqrjsfs, lc_lcform_1_form.sxsjqrjsfs) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.sxsjqrjsfs"><el-radio v-for="opt in lc_lcform_1_fieldOptions.sxsjqrjsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认自研云平台" prop="sxsjqrzyypt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqrzyypt }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqrzyypt" placeholder="请输入上线时间确认自研云平台" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台品牌" prop="sxsjqryptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptpp" placeholder="请输入上线时间确认云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="上线时间确认云平台版本号" prop="sxsjqryptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sxsjqryptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.sxsjqryptbbh" placeholder="请输入上线时间确认云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署类型" prop="bdhhbblx">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bdhhbblx, lc_lcform_1_form.bdhhbblx) }}</span></template><template v-else><el-radio-group v-model="lc_lcform_1_form.bdhhbblx"><el-radio v-for="opt in lc_lcform_1_fieldOptions.bdhhbblx || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云部署建设方式" prop="jctyptjsway">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.jctyptjsway, lc_lcform_1_form.jctyptjsway) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.jctyptjsway" placeholder="请选择云部署建设方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.jctyptjsway || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台品牌" prop="jctyptyptpp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptyptpp }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptyptpp" placeholder="请输入云平台品牌" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云平台版本号" prop="jctyptbbh">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptbbh }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jctyptbbh" placeholder="请输入云平台版本号" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="混合部署" prop="hhbsyy">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hhbsyy }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.hhbsyy" placeholder="请输入混合部署" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="基础平台技术路线确认" prop="jcptjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.jcptjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.jcptjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="jcptjslxqr" dialog-type="select" show-type="title" placeholder="请选择基础平台技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="本地化部署技术路线确认" prop="bdhbsjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.bdhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.bdhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="bdhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择本地化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="云化部署技术路线确认" prop="yhbsjslxqr">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.yhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.yhbsjslxqr" :table-name="lc_lcform_1_prop_tableName" column-name="yhbsjslxqr" dialog-type="select" show-type="title" placeholder="请选择云化部署技术路线确认" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能模块" prop="jctyptjhwgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jctyptjhwgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jctyptjhwgn" placeholder="请输入计划核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="计划核心功能功能点" prop="jhgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhgn" placeholder="请输入计划核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能模块" prop="wchxgnmk">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnmk }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnmk" placeholder="请输入完成核心功能功能模块" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能功能点" prop="wchxgnd">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.wchxgnd }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.wchxgnd" placeholder="请输入完成核心功能功能点" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="完成核心功能证明方式" prop="zjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="服务器计划替代范围" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入服务器计划替代范围" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能指标" prop="jhxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jhxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.jhxn" placeholder="请输入性能指标" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能场景" prop="sjgn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjgn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjgn" placeholder="请输入性能场景" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="性能情况" prop="sjxn">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.sjxn }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.sjxn" placeholder="请输入性能情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="实际性能证明方式" prop="sjxnzjfsfj">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.sjxnzjfsfj" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端计划适配方案" prop="zmzdsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjf" placeholder="请输入桌面终端计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="桌面终端实际适配情况" prop="zmzdsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.zmzdsjsp" placeholder="请输入桌面终端实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器计划适配方案" prop="llqsjsp">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjsp }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjsp" placeholder="请输入浏览器计划适配方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="浏览器实际适配情况" prop="llqsjf">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.llqsjf }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.llqsjf" placeholder="请输入浏览器实际适配情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="部署方式" prop="bsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.bsfs, lc_lcform_1_form.bsfs) }}</span></template><template v-else><el-select v-model="lc_lcform_1_form.bsfs" placeholder="请选择部署方式" style="width: 100%" clearable><el-option v-for="opt in lc_lcform_1_fieldOptions.bsfs || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="系统使用情况" prop="xtsyqk">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.xtsyqk" :table-name="lc_lcform_1_prop_tableName" column-name="xtsyqk" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.xtsyqk" :table-name="lc_lcform_1_prop_tableName" column-name="xtsyqk" dialog-type="insert" show-type="table" placeholder="请选择系统使用情况" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="试运行报告" prop="syxbg">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="insert" show-type="table" placeholder="请选择试运行报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="开发文档" prop="kfwd">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.kfwd" :table-name="lc_lcform_1_prop_tableName" column-name="kfwd" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.kfwd" :table-name="lc_lcform_1_prop_tableName" column-name="kfwd" dialog-type="insert" show-type="table" placeholder="请选择开发文档" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="产品文档" prop="cpwd">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpwd" :table-name="lc_lcform_1_prop_tableName" column-name="cpwd" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpwd" :table-name="lc_lcform_1_prop_tableName" column-name="cpwd" dialog-type="insert" show-type="table" placeholder="请选择产品文档" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="采购证明" prop="cgzm">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="insert" show-type="table" placeholder="请选择采购证明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'">
                          <el-form-item label="其它文档" prop="qtwd">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwd" :table-name="lc_lcform_1_prop_tableName" column-name="qtwd" dialog-type="insert" show-type="table" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwd" :table-name="lc_lcform_1_prop_tableName" column-name="qtwd" dialog-type="insert" show-type="table" placeholder="请选择其它文档" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="各采购产品" prop="gcgcp">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.gcgcp" :table-name="lc_lcform_1_prop_tableName" column-name="gcgcp" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.gcgcp" :table-name="lc_lcform_1_prop_tableName" column-name="gcgcp" dialog-type="select" show-type="title" placeholder="请选择各采购产品" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计采购总金额 (元)" prop="xcryjcpzsjcgzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjcgzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjcgzje" placeholder="请输入信创软硬件产品总计采购总金额 (元)" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计证明方式" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="信创软硬件产品总计信创采购比例" prop="xcryjcpzsjxcrjcgbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xcryjcpzsjxcrjcgbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xcryjcpzsjxcrjcgbl" placeholder="请输入信创软硬件产品总计信创采购比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购桌面终端总数量" prop="zmzdxzcgsbzdzzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzcgsbzdzzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzcgsbzdzzsl" placeholder="请输入桌面终端新增采购桌面终端总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量" prop="zmzdxzxccgsbzdzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzsl" placeholder="请输入桌面终端新增采购信创桌面终端数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增采购信创桌面终端数量比例" prop="zmzdxzxccgsbzdzbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxzxccgsbzdzbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zmzdxzxccgsbzdzbl" placeholder="请输入桌面终端新增采购信创桌面终端数量比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端证明方式" prop="zmzdzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.zmzdzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增总量数量指标数据来自" prop="zmzdxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxczslsjly" placeholder="请输入桌面终端新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="桌面终端新增信创数量指标数据来自" prop="zmzdxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zmzdxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.zmzdxcxcsjly" placeholder="请输入桌面终端新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购存储网络设备总金额" prop="ccwlsbxzcqccwlsbzje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzcqccwlsbzje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzcqccwlsbzje" placeholder="请输入存储、网络设备新增采购存储网络设备总金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额" prop="ccwlsbxzxccqccwlsbje">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbje }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbje" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增采购信创存储网络设备金额比例" prop="ccwlsbxzxccqccwlsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxzxccqccwlsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ccwlsbxzxccqccwlsbbl" placeholder="请输入存储、网络设备新增采购信创存储网络设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备证明方式" prop="ccwlsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.ccwlsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增总量数量指标数据来自" prop="ccwlsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxczslsjly" placeholder="请输入存储、网络设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="存储、网络设备新增信创数量指标数据来自" prop="ccwlsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ccwlsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.ccwlsbxcxcsjly" placeholder="请输入存储、网络设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备总数量" prop="jsjwjsbxzcjsjwjsbzsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbzsl" placeholder="请输入计算机外接设备新增采购计算机外接设备总数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购信创计算机外接设备数量" prop="jsjwjsbxzxccjsjwjsbsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzxccjsjwjsbsl" placeholder="请输入计算机外接设备新增采购信创计算机外接设备数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增采购计算机外接设备金额比例" prop="jsjwjsbxzcjsjwjsbbl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.jsjwjsbxzcjsjwjsbbl" placeholder="请输入计算机外接设备新增采购计算机外接设备金额比例" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备证明方式" prop="jsjwjsbzmsfs">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.jsjwjsbzmsfs" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增总量数量指标数据来自" prop="jsjwjsbxczslsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxczslsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxczslsjly" placeholder="请输入计算机外接设备新增总量数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'zbwcqk_id'">
                          <el-form-item label="计算机外接设备新增信创数量指标数据来自" prop="jsjwjsbxcxcsjly">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.jsjwjsbxcxcsjly }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.jsjwjsbxcxcsjly" placeholder="请输入计算机外接设备新增信创数量指标数据来自" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="摘要" prop="summary">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.summary }}</span></template><template v-else><el-input type="textarea" :rows="3" v-model="lc_lcform_1_form.summary" placeholder="请输入摘要" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="类别" prop="category_id">
                            <template v-if="lc_lcform_1_isReadOnly"><span>{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions.category_id, lc_lcform_1_form.category_id) }}</span></template><template v-else><el-cascader v-model="lc_lcform_1_form.category_id" :options="lc_lcform_1_fieldOptions.category_id || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" clearable /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="附件" prop="attachment">
                            <template v-if="lc_lcform_1_isReadOnly"><file-upload v-model="lc_lcform_1_form.attachment" :disabled="true" /></template><template v-else><file-upload v-model="lc_lcform_1_form.attachment" :action="lc_lcform_1_getUploadAction()" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="实施方案" prop="ssfa">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.ssfa" :table-name="lc_lcform_1_prop_tableName" column-name="ssfa" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.ssfa" :table-name="lc_lcform_1_prop_tableName" column-name="ssfa" dialog-type="select" show-type="title" placeholder="请选择实施方案" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="总结报告" prop="zjbg">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.zjbg" :table-name="lc_lcform_1_prop_tableName" column-name="zjbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.zjbg" :table-name="lc_lcform_1_prop_tableName" column-name="zjbg" dialog-type="select" show-type="title" placeholder="请选择总结报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="试运行报告" prop="syxbg">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.syxbg" :table-name="lc_lcform_1_prop_tableName" column-name="syxbg" dialog-type="select" show-type="title" placeholder="请选择试运行报告" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" prop="kfwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.kfwj" :table-name="lc_lcform_1_prop_tableName" column-name="kfwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.kfwj" :table-name="lc_lcform_1_prop_tableName" column-name="kfwj" dialog-type="select" show-type="title" placeholder="请选择开发文档（包括需求、功能、设计规格说明书，开发计划，安全和测试报告等" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="产品文档（操作手册等）" prop="cpwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cpwj" :table-name="lc_lcform_1_prop_tableName" column-name="cpwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cpwj" :table-name="lc_lcform_1_prop_tableName" column-name="cpwj" dialog-type="select" show-type="title" placeholder="请选择产品文档（操作手册等）" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="采购证明" prop="cgzm">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.cgzm" :table-name="lc_lcform_1_prop_tableName" column-name="cgzm" dialog-type="select" show-type="title" placeholder="请选择采购证明" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'wdwzxjcqk_id'">
                          <el-form-item label="其它文档(如进度管理文档、运维方案等)" prop="qtwj">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.qtwj" :table-name="lc_lcform_1_prop_tableName" column-name="qtwj" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.qtwj" :table-name="lc_lcform_1_prop_tableName" column-name="qtwj" dialog-type="select" show-type="title" placeholder="请选择其它文档(如进度管理文档、运维方案等)" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="标题" prop="title">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.title }}</span></template><template v-else><el-input v-model="lc_lcform_1_form.title" placeholder="请输入标题" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统系统总数" prop="zhbgxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtzt" placeholder="请输入综合办公系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.zhbgxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.zhbgxtdg" placeholder="请输入综合办公系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统系统总数" prop="ybxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtzt" placeholder="请输入一般业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="一般业务系统单轨运行数量" prop="ybxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.ybxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.ybxtdg" placeholder="请输入一般业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统系统总数" prop="hxxtzt">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtzt }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtzt" placeholder="请输入核心业务系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="核心业务系统单轨运行数量" prop="hxxtdg">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.hxxtdg }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.hxxtdg" placeholder="请输入核心业务系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="24" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="单个系统信息" prop="dgxtxx">
                            <template v-if="lc_lcform_1_isReadOnly"><RelatedField v-model="lc_lcform_1_form.dgxtxx" :table-name="lc_lcform_1_prop_tableName" column-name="dgxtxx" dialog-type="select" show-type="title" :disabled="true" /></template><template v-else><RelatedField v-model="lc_lcform_1_form.dgxtxx" :table-name="lc_lcform_1_prop_tableName" column-name="dgxtxx" dialog-type="select" show-type="title" placeholder="请选择单个系统信息" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="全体系统系统总数" prop="xtzs">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.xtzs }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.xtzs" placeholder="请输入全体系统系统总数" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'">
                          <el-form-item label="全体系统单轨运行数量" prop="dgyxsl">
                            <template v-if="lc_lcform_1_isReadOnly"><span class="text-detail">{{ lc_lcform_1_form.dgyxsl }}</span></template><template v-else><el-input-number v-model="lc_lcform_1_form.dgyxsl" placeholder="请输入全体系统单轨运行数量" style="width: 100%" /></template>
                          </el-form-item>
                        </el-col>
      </el-row>
    </el-form>

    <!-- 3. 流程审批操作面板：有待办任务时可办（查看页 / audit 模式） -->
    <div v-if="lc_lcform_1_canShowAuditActions" class="audit-panel-area">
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

    <!-- 3.5 audit 模式保留下方审核记录（查看页已迁入 Tab） -->
    <div v-if="lc_lcform_1_innerMode === 'audit' && lc_lcform_1_isWorkflowEnabled && lc_lcform_1_instanceId" class="audit-record-area">
      <el-divider content-position="left">审核记录</el-divider>
      <LcAuditRecord :instance-id="lc_lcform_1_instanceId" />
    </div>

    <!-- 4. 底部标准保存操作按钮 -->
    <div v-if="!lc_lcform_1_isReadOnly" class="form-footer-actions">
      <el-button type="primary" :loading="lc_lcform_1_submitLoading" @click="lc_lcform_1_handleSubmit">保存</el-button>
      <el-button @click="lc_lcform_1_handleCancel">取消</el-button>
    </div>
    <div v-else-if="lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view'" class="form-footer-actions">
      <el-button v-if="lc_lcform_1_canShowSubmitReview" type="success" icon="Promotion" :loading="lc_lcform_1_submitReviewLoading" @click="lc_lcform_1_handleSubmitReview">提交审核</el-button>
      <el-button v-if="lc_lcform_1_canShowEditInView" type="primary" icon="Edit" @click="lc_lcform_1_handleSwitchToEdit">修改</el-button>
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
      <!-- 0. 左侧分类/部门组织树 -->
        <div v-if="lc_lclist_1_prop_showTree" 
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

      <!-- 左树收缩展开拉手 -->
      <div v-if="lc_lclist_1_prop_showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
        @click="lc_lclist_1_isTreeCollapsed = !lc_lclist_1_isTreeCollapsed"
      >
        <el-icon><component :is="lc_lclist_1_isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_1_queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1_showSearch" class="query-form">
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

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_1_prop_showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_1_selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_1_handleAdd" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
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
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="lc_lclist_1_loading">
          <el-row :gutter="20" class="card-view-list">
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
                <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" @dblclick.stop="lc_lclist_1_canOperate && lc_lclist_1_shouldShowRowButton('edit', row) && lc_lclist_1_handleEdit(row)">
                  <div class="card-header-title">
                    {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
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
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jgjcxx_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">监管机构名称: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.jgjgmc, row.jgjgmc) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.category_id, row.category_id) }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统功能范围: </span>
                      <span>{{ row.summary !== undefined && row.summary !== null ? row.summary : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xtjcxx_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">保险系统类型: </span>
                      <span>{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions.bxxtlx, row.bxxtlx) }}</span>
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
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">标题: </span>
                      <span>{{ row.title !== undefined && row.title !== null ? row.title : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">文档名称: </span>
                      <span>{{ row.wdmc !== undefined && row.wdmc !== null ? row.wdmc : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">证明方式: </span>
                      <span>{{ row.zmfs1 !== undefined && row.zmfs1 !== null ? row.zmfs1 : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'xcgzwcqk_id'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">证明方式: </span>
                      <span>{{ row.zmfs !== undefined && row.zmfs !== null ? row.zmfs : '-' }}</span>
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
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">系统使用情况: </span>
                      <span>{{ row.xtsyqk !== undefined && row.xtsyqk !== null ? row.xtsyqk : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">试运行报告: </span>
                      <span>{{ row.syxbg !== undefined && row.syxbg !== null ? row.syxbg : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">开发文档: </span>
                      <span>{{ row.kfwd !== undefined && row.kfwd !== null ? row.kfwd : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">产品文档: </span>
                      <span>{{ row.cpwd !== undefined && row.cpwd !== null ? row.cpwd : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">采购证明: </span>
                      <span>{{ row.cgzm !== undefined && row.cgzm !== null ? row.cgzm : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'jswcqk_ids'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">其它文档: </span>
                      <span>{{ row.qtwd !== undefined && row.qtwd !== null ? row.qtwd : '-' }}</span>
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
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">全体系统系统总数: </span>
                      <span>{{ row.xtzs !== undefined && row.xtzs !== null ? row.xtzs : '-' }}</span>
                    </div>
                                    <div v-if="lc_lcrelateformlist_1_activeTab === 'ztxtxx'" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">全体系统单轨运行数量: </span>
                      <span>{{ row.dgyxsl !== undefined && row.dgyxsl !== null ? row.dgyxsl : '-' }}</span>
                    </div>
                  </div>
                </div>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="lc_lclist_1_hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button v-if="lc_lclist_1_canOperate && lc_lclist_1_shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_1_handleEdit(row)"
                    >
                      修改
                    </el-button>
                    <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                      <el-button v-if="(btn.type || btn) !== 'edit' && lc_lclist_1_shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="lc_lclist_1_getButtonType(btn.type || btn)"
                        :icon="lc_lclist_1_getButtonIcon(btn.type || btn)"
                        :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)"
                        @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_1_dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_1_prop_showPagination && lc_lclist_1_total > 0"
          :total="lc_lclist_1_total"
          v-model:page="lc_lclist_1_queryParams.pageNum"
          v-model:limit="lc_lclist_1_queryParams.pageSize"
          @pagination="lc_lclist_1_getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog v-if="lc_lclist_1_prop_formOpenType === 'dialog'"
      v-model="lc_lclist_1_formDialog.open"
      :title="lc_lclist_1_formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_1_getList"
    >
      <dynamic-renderer v-if="lc_lclist_1_formDialog.open"
        :path="lc_lclist_1_formDialog.path"
        :mode="lc_lclist_1_formDialog.mode"
        :id="lc_lclist_1_formDialog.id"
        :extra-data="lc_lclist_1_formDialog.extraData"
        @success="lc_lclist_1_handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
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

    <!-- 批量操作弹窗 -->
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
          <!-- 动态渲染该字段的输入组件 -->
          <el-select v-if="lc_lclist_1_isOptionsField(lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field))"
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

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_1_showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_1_advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_1_advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :options="lc_lclist_1_fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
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
          <!-- 日期范围选择 -->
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
          <!-- 日期时间范围选择 -->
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
          <!-- 时间范围选择 -->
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
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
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
      </section>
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
import { ref, computed, onMounted, watch, nextTick, provide, inject, unref, reactive, getCurrentInstance, useSlots } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getRelateFields, listBusinessColumnSimple } from '@/api/lowCode/model'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'

function __unpackSafeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = String(str).trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try { return JSON.parse(str); } catch (err) { return []; }
  }
}
function __unpackGetLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = __unpackSafeJsonParse(value); } catch (e) { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map((v) => resolve(v)).join(', ');
  return resolve(valArr);
}
function __unpackGetImgPreviewUrl(val) {
  if (!val) return '';
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
  const firstFile = String(val).split(',')[0];
  return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
}
function __unpackOmitEmptyQueryValues(params) {
  const result = {};
  if (!params) return result;
  Object.keys(params).forEach((key) => {
    const v = params[key];
    if (v !== '' && v !== null && v !== undefined) result[key] = v;
  });
  return result;
}
function __unpackGetButtonTypes(normalizedButtons) {
  if (!Array.isArray(normalizedButtons)) return [];
  return normalizedButtons.map((btn) => (typeof btn === 'object' && btn !== null ? btn.type : btn));
}
function __unpackGetButtonType(type) {
  const typeMap = { view: 'primary', edit: 'primary', delete: 'danger', submit: 'success', audit: 'warning' };
  return typeMap[type] || 'primary';
}
function __unpackGetButtonIcon(type) {
  const iconMap = { view: 'View', edit: 'Edit', delete: 'Delete', submit: 'Promotion', audit: 'Checked' };
  return iconMap[type] || 'View';
}
function __unpackIsOptionsFieldForm(col) {
  return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col && col.componentType);
}
function __unpackIsOptionsFieldList(col) {
  if (!col || !col.componentType) return false;
  if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
  return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
}
function __unpackIsFullRow(col) {
  const t = (col && col.componentType) || '';
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
  if (col && col.relate && String(col.relate).trim()) return true;
  return ['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark', 'upload', 'image-upload', 'audio', 'video', 'upload-image', 'image', 'upload-file', 'file'].includes(t);
}
function __unpackGetColSpan(col) {
  const t = (col && col.componentType) || '';
  // 相关字段 / 整行组件类型一律整行（忽略历史 span=12）
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24;
  if (col && col.relate && String(col.relate).trim()) return 24;
  if (__unpackIsFullRow(col)) return 24;
  if (col && col.span != null && col.span !== '') {
    const n = Number(col.span);
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n));
  }
  return 12;
}
function __unpackResolveRecordId(id) {
  if (id == null || id === '') return id;
  if (typeof id === 'object') return id.id ?? id.recordId ?? null;
  return id;
}
function __unpackResolveMode(mode) {
  if (mode == null || mode === '') return 'add';
  if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add');
  return String(mode);
}
function __unpackGetUploadAction(tableName) {
  return '/lowCode/file/upload/' + (tableName || '');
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
const activeId = computed(() => props.id || route.query.id || route.params.id || '');
const reportInfo = ref({});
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
    // 导出按钮：无 link 时触发导出逻辑
    lc_lcbutton_1_handleExport();
  }
};

// --- 解包自 lc-relate-form-list 实例 1 ---
const lc_lcrelateformlist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", 'lc_jcxxtbjd'));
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
/** 模块完成状态（普通对象，避免 const 箭头闭包在解包/构建后触发 TDZ） */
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

/** 切换关联模块（侧栏点击 / 顶部 el-menu @select） */
const lc_lcrelateformlist_1_selectNavField = index => {
  const name = String(index || '').trim();
  if (!name || name.startsWith('group_')) return;
  if (lc_lcrelateformlist_1_activeTab.value === name) return;
  lc_lcrelateformlist_1_activeTab.value = name;
  lc_lcrelateformlist_1_ensureGroupExpandedForField(name);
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

// 判断是否真正一对一：配置为1且实际数据≤1条（防止 selectLimit=1 但实际数据已有多条的情况）
const lc_lcrelateformlist_1_isOneToOne = field => {
  return field.selectLimit === 1;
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
    } else {
      lc_lcrelateformlist_1_activeTab.value = '';
      lc_lcrelateformlist_1_expandedGroupKeys.value = [];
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
      console.error(`请求字段 [${lc_lcrelateformlist_1_prop_tableName.value}] 关系数据异常:`, e);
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
watch(lc_lcrelateformlist_1_activeTab, name => {
  lc_lcrelateformlist_1_ensureGroupExpandedForField(name);
});
onMounted(() => {
  lc_lcrelateformlist_1_initConfigs();
});

// --- 解包自 lc-form 实例 1 ---
const lc_lcform_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate));
const lc_lcform_1_prop_id = computed(() => __unpackNormalizeProp("id", lc_lcrelateformlist_1_activeFormId));
const lc_lcform_1_prop_mode = computed(() => __unpackNormalizeProp("mode", lc_lcrelateformlist_1_activeFormMode));
const lc_lcform_1_prop_layoutMode = ref("compact");
const lc_lcform_1_prop_extraData = computed(() => __unpackNormalizeProp("extraData", typeof lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value) !== 'undefined' && lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value) != null ? lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value) : {}));
const lc_lcform_1_safeJsonParse = __unpackSafeJsonParse;
const {
  proxy: lc_lcform_1_proxy
} = getCurrentInstance();
const lc_lcform_1_metadataStore = useMetadataStore();

/** 将 id prop 规范为标量（兼容误传整行 row 对象） */
const lc_lcform_1_resolveRecordId = __unpackResolveRecordId;
/** 将 mode prop 规范为字符串（兼容误传 ref/对象） */
const lc_lcform_1_resolveMode = __unpackResolveMode;
const lc_lcform_1_effectiveId = computed(() => lc_lcform_1_resolveRecordId(lc_lcform_1_prop_id.value));

/**
 * 低代码自适应通用表单组件 LcForm
 * 
 * 用于快速根据表名渲染对应的新增、修改、查看只读表单，包含校验与上传支持。
 * 
 * Props 属性说明：
 * @property {String} tableName 必填。物理主表名（如 'lc_order'）
 * @property {String|Number} id 选填。单条业务数据的 ID（在修改、复制、详情、审批等模式下必填）
 * @property {String} mode 选填。模式选择，可选值：
 *   - 'add' (默认) - 新增模式
 *   - 'edit' / 'update' - 可编辑修改模式
 *   - 'copy' - 复制新增模式
 *   - 'detail' / 'view' - 详情只读模式
 *   - 'audit' - 工作流审批处理模式
 * @property {String} layoutMode 布局模式，可选：
 *   - 'standard' (默认) - 标准模式，适用于宽敞布局区域
 *   - 'compact' - 紧凑模式，适用于狭窄区域（如侧边栏、弹窗等）
 * 
 * Events 事件监听：
 * @event success / save-success 保存成功后派发此事件，携带返回的记录数据
 * @event cancel 点击"取消"按钮后触发
 * 
 * 核心逻辑机制：
 * 1. 字段自适应控制：新增时渲染 isInsert === 1 的字段；修改与查看时渲染 isDetail === 1 的字段。
 * 2. 智能取消逻辑：若组件处于 el-dialog 弹窗中，点击取消时会自动模拟点击关闭弹窗；若在系统路由下，则自动关闭当前多页签。
 * 
 * 【AI 使用指南 - layoutMode 选择规则】
 * 
 * 1. 使用 layout-mode="standard" 的场景（宽敞布局）：
 *    - 独立的表单页面，占据整个页面主内容区域
 *    - 全屏或接近全屏的展示
 *    - 有充足的水平空间（宽度 > 800px）
 *    - 示例：<LcForm :table-name="xxx" layout-mode="standard" />
 * 
 * 2. 使用 layout-mode="compact" 的场景（狭窄布局）：
 *    - 在弹窗（Dialog）中嵌入表单
 *    - 在侧边栏中展示表单
 *    - 在卡片（Card）组件中展示表单
 *    - 在分栏布局的窄列中展示
 *    - 水平空间有限的区域（宽度 < 600px）
 *    - 示例：<LcForm :table-name="xxx" layout-mode="compact" />
 * 
 * 3. 默认行为：
 *    - 如果不指定 layoutMode，默认为 'standard'
 *    - 但 AI 应根据实际布局场景主动选择合适的模式
 * 
 * 【AI 决策示例】
 * ✓ 正确：在弹窗中使用 <LcForm layout-mode="compact" />
 * ✓ 正确：在独立页面使用 <LcForm layout-mode="standard" />
 * ✗ 错误：在弹窗中使用 <LcForm layout-mode="standard" />（会导致内容拥挤）
 * ✗ 错误：在侧边栏中使用 <LcForm />（应显式指定为 compact）
 */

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
const lc_lcform_1_modelId = ref(null); // 表配置主键 ID
const lc_lcform_1_isWorkflowEnabled = ref(false);
const lc_lcform_1_instanceId = ref(null);
const lc_lcform_1_resolvedTaskId = ref(null); // 待办匹配到的 taskId
const lc_lcform_1_submitReviewLoading = ref(false);

// 内部模式管理，初始化为属性的模式，支持就地切换编辑态
const lc_lcform_1_innerMode = ref('add');
watch(() => lc_lcform_1_prop_mode.value, newVal => {
  lc_lcform_1_innerMode.value = lc_lcform_1_resolveMode(newVal);
}, {
  immediate: true
});
const lc_lcform_1_handleSwitchToEdit = () => {
  lc_lcform_1_innerMode.value = 'edit';
};

// 上传类组件类型列表
const lc_lcform_1_UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video'];

// 是否为只读模式 (详情及审批状态为只读)
const lc_lcform_1_isReadOnly = computed(() => lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view' || lc_lcform_1_innerMode.value === 'audit');

// 默认独占一行的组件类型（含关联型：相关字段）
const lc_lcform_1_FULL_ROW_COMPONENT_TYPES = ['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark', 'upload-file', 'file', 'image', 'upload-image', 'input-relate', 'related', 'relate-user', 'relate-dept', ...lc_lcform_1_UPLOAD_COMPONENTS];
const lc_lcform_1_isRelateFullRowCol = col => {
  const t = col.componentType || '';
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
  return !!(col.relate && String(col.relate).trim());
};

/** 查看页需迁入 lc-relate-form-list 的关联表字段（不含无关联表的 dept/user 选择器） */
const lc_lcform_1_isRelateFormCol = col => {
  const t = col.componentType || '';
  if (t === 'input-relate' || t === 'related') return true;
  return !!(col.relate && String(col.relate).trim());
};

// 解析列宽：相关字段 / 整行组件类型固定整行；其余优先元数据 span，默认 12
const lc_lcform_1_getColSpan = __unpackGetColSpan;

// 过滤当前模式下需要展示的字段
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

/** 查看页基础信息：去掉关联表字段 */
const lc_lcform_1_baseInfoColumns = computed(() => lc_lcform_1_activeColumns.value.filter(col => !lc_lcform_1_isRelateFormCol(col)));

/** 查看页可迁入相关信息 Tab 的关联字段 */
const lc_lcform_1_relateFormColumns = computed(() => lc_lcform_1_activeColumns.value.filter(col => lc_lcform_1_isRelateFormCol(col)));
const lc_lcform_1_hasRelateFormCols = computed(() => lc_lcform_1_relateFormColumns.value.length > 0);
const lc_lcform_1_viewActiveTab = ref('base');
const lc_lcform_1_isViewMode = computed(() => lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view');

/** detail/view：有关联字段或有流程实例时启用 Tabs */
const lc_lcform_1_showViewTabs = computed(() => {
  return lc_lcform_1_isViewMode.value && lc_lcform_1_effectiveId.value != null && lc_lcform_1_effectiveId.value !== '' && (lc_lcform_1_hasRelateFormCols.value || !!lc_lcform_1_instanceId.value);
});

/** 兼容旧名，供解包测试等引用 */
const lc_lcform_1_showViewRelateTabs = lc_lcform_1_showViewTabs;

/** 查看页：待提交时可提审 */
const lc_lcform_1_canShowSubmitReview = computed(() => {
  if (!lc_lcform_1_isViewMode.value || !lc_lcform_1_isWorkflowEnabled.value) return false;
  const status = lc_lcform_1_form.audit_status;
  return status == '0' || status === 0 || status == null || status === '';
});

/** 查看页：审核中/已通过时不允许就地改 */
const lc_lcform_1_canShowEditInView = computed(() => {
  const status = lc_lcform_1_form.audit_status;
  return !['1', '2', 1, 2].includes(status);
});

/** 有待办任务时可显示通过/驳回（查看页与 audit 模式） */
const lc_lcform_1_canShowAuditActions = computed(() => {
  if (!lc_lcform_1_isWorkflowEnabled.value || !lc_lcform_1_resolvedTaskId.value) return false;
  return lc_lcform_1_isViewMode.value || lc_lcform_1_innerMode.value === 'audit';
});

// 动态生成 Element Plus 校验规则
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

// 下拉等备选项存储对象
const lc_lcform_1_fieldOptions = reactive({});

// 判断是否是具有备选项 of 列
const lc_lcform_1_isOptionsField = __unpackIsOptionsFieldForm;

// 选项值翻译匹配逻辑
const lc_lcform_1_getLabel = __unpackGetLabel;

// 文件和图片上传 Action 地址
const lc_lcform_1_getUploadAction = () => __unpackGetUploadAction(lc_lcform_1_prop_tableName.value);

// 加载模型元数据及其对应的选项列表
const lc_lcform_1_loadModelColumns = async () => {
  lc_lcform_1_loading.value = true;
  try {
    const columnsData = (lc_lcrelateformlist_1_activeField.value?.subColumns || []);
    if (columnsData) {
      // 依 sortOrder 排序
      const list = Array.isArray(columnsData) ? columnsData : columnsData.records || [];
      lc_lcform_1_columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));

      // 遍历加载选项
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

// 加载指定字段的下拉备选项（text 用 options，remote 用分类树）
const lc_lcform_1_loadFieldOptions = async col => {
  const optionType = col.optionType === 'text' ? 'text' : 'remote';

  // 1. 文本选项：仅解析 options
  if (optionType === 'text') {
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
    lc_lcform_1_fieldOptions[col.columnName] = [];
    return;
  }

  // 2. 部门树接口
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

  // 3. 远程分类树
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

// 异步加载单条业务记录数据
const lc_lcform_1_loadRecordData = async () => {
  // 清空表单旧数据，避免切换或新增时数据残留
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

      // 处理上传组件的 JSON 数据转换 (将 JSON 字符串还原为组件所需的数组)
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

      // 复制模式清除主键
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

// 加载当前表主键配置 ID 及工作流启用状态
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

// 加载工作流实例 ID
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

/** 按 modelId:recordId 匹配当前用户待办，得到可办理的 taskId */
const lc_lcform_1_loadTodoTask = async () => {
  lc_lcform_1_resolvedTaskId.value = null;
  if (!lc_lcform_1_effectiveId.value || !lc_lcform_1_modelId.value || !lc_lcform_1_isWorkflowEnabled.value) return;
  if (lc_lcform_1_innerMode.value === 'add' || lc_lcform_1_innerMode.value === 'copy') return;
  try {
    const todoRes = await request({
      url: '/flow/execute/toDoPage',
      method: 'get',
      params: {
        pageNum: 1,
        pageSize: 999
      }
    });
    const businessId = `${lc_lcform_1_modelId.value}:${lc_lcform_1_effectiveId.value}`;
    const hit = (todoRes.rows || []).find(task => String(task.businessId) === businessId);
    if (hit) {
      lc_lcform_1_resolvedTaskId.value = hit.id;
    }
  } catch (e) {
    console.error('匹配待办任务失败:', e);
    lc_lcform_1_resolvedTaskId.value = null;
  }
};

// 提交保存操作
const lc_lcform_1_handleSubmit = async () => {
  if (!lc_lcform_1_formRef.value) return;
  await lc_lcform_1_formRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_submitLoading.value = true;
    try {
      // 浅拷贝 form 数据，避免序列化上传组件字段时直接修改表单绑定数据影响视图
      const postData = {
        ...lc_lcform_1_form,
        ...lc_lcform_1_prop_extraData.value
      };

      // 上传字段转换回 JSON 字符串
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
        // 更新模块完成状态
        if (lc_lcrelateformlist_1_activeField.value) {
          lc_lcrelateformlist_1_updateModuleStatus(lc_lcrelateformlist_1_activeField.value.columnName, 'saved');
        }
      }
    } catch (e) {
      console.error('表单提交失败:', e);
    } finally {
      lc_lcform_1_submitLoading.value = false;
    }
  });
};

// 取消操作
const lc_lcform_1_handleCancel = () => {
  // 检查是否在 dialog 或 drawer 中被引用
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

// 提交审核
const lc_lcform_1_handleSubmitReview = async () => {
  if (!lc_lcform_1_modelId.value || !lc_lcform_1_effectiveId.value) {
    ElMessage.error('无法获取模型或记录信息，无法提审');
    return;
  }
  try {
    await ElMessageBox.confirm('确认提交审核吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    lc_lcform_1_submitReviewLoading.value = true;
    const res = await request({
      url: '/api/lc/flow/submit',
      method: 'post',
      data: {
        modelId: lc_lcform_1_modelId.value,
        recordId: lc_lcform_1_effectiveId.value
      }
    });
    if (res.code === 200) {
      ElMessage.success('提交审核成功');
      await lc_lcform_1_loadRecordData();
      await lc_lcform_1_loadInstanceId();
      await lc_lcform_1_loadTodoTask();
    } else {
      ElMessage.error(res.msg || '提交审核失败');
    }
  } catch (e) {
    if (e !== 'cancel') console.error('提交审核失败:', e);
  } finally {
    lc_lcform_1_submitReviewLoading.value = false;
  }
};

// 审批同意
const lc_lcform_1_handleAuditApprove = async () => {
  if (!lc_lcform_1_auditFormRef.value || !lc_lcform_1_resolvedTaskId.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: lc_lcform_1_resolvedTaskId.value,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message,
          data: {}
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批通过成功');
        await lc_lcform_1_loadRecordData();
        await lc_lcform_1_loadInstanceId();
        await lc_lcform_1_loadTodoTask();
      }
    } catch (e) {
      console.error('审批通过失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

// 审批驳回
const lc_lcform_1_handleAuditReject = async () => {
  if (!lc_lcform_1_auditFormRef.value || !lc_lcform_1_resolvedTaskId.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: lc_lcform_1_resolvedTaskId.value,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批驳回成功');
        await lc_lcform_1_loadRecordData();
        await lc_lcform_1_loadInstanceId();
        await lc_lcform_1_loadTodoTask();
      }
    } catch (e) {
      console.error('审批驳回失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

// 初始化加载
onMounted(async () => {
  await lc_lcform_1_loadModelColumns();
  await lc_lcform_1_loadModelTableInfo();
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
  await lc_lcform_1_loadTodoTask();
});

// 监听 ID、模式或表名变化
watch(() => [lc_lcform_1_effectiveId.value, lc_lcform_1_prop_mode.value, lc_lcform_1_prop_tableName.value], async (newVal, oldVal) => {
  // 如果表名变化，需要重新加载模型列
  const [newId, newMode, newTableName] = newVal;
  const [oldId, oldMode, oldTableName] = oldVal || [];
  if (newTableName !== oldTableName || lc_lcform_1_columns.value.length === 0) {
    await lc_lcform_1_loadModelColumns();
    await lc_lcform_1_loadModelTableInfo();
  }
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
  await lc_lcform_1_loadTodoTask();
}, {
  immediate: false
});

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate));
const lc_lclist_1_prop_serviceCode = ref('');
const lc_lclist_1_prop_formPath = ref('');
const lc_lclist_1_prop_formOpenType = ref('dialog');
const lc_lclist_1_prop_showTree = ref(false);
const lc_lclist_1_prop_treeTableName = ref('');
const lc_lclist_1_prop_treeRelationField = ref('categoryId');
const lc_lclist_1_prop_treeProps = ref((() => ({
  label: 'label',
  children: 'children',
  value: 'id'
}))());
const lc_lclist_1_prop_treeTitle = ref('组织与分类架构');
const lc_lclist_1_prop_customColumns = computed(() => __unpackNormalizeProp("customColumns", lc_lcrelateformlist_1_activeField.value?.subColumns ? lc_lcrelateformlist_1_activeField.value?.subColumns.filter(c => c.isList === 1) : null));
const lc_lclist_1_prop_customQueryColumns = ref((() => null)());
const lc_lclist_1_prop_labelsMap = ref((() => ({}))());
const lc_lclist_1_prop_viewType = computed(() => __unpackNormalizeProp("viewType", lc_lcrelateformlist_1_prop_viewType.value));
const lc_lclist_1_prop_showOperations = computed(() => __unpackNormalizeProp("showOperations", lc_lcrelateformlist_1_prop_showListOperations.value));
const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp("defaultQueryParams", {
  relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
  relateMainId: lc_lcrelateformlist_1_currentMainId.value,
  relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName
}));
const lc_lclist_1_prop_toolbarButtons = computed(() => __unpackNormalizeProp("toolbarButtons", lc_lcrelateformlist_1_prop_listToolbarButtons.value));
const lc_lclist_1_prop_showAdvanced = ref(true);
const lc_lclist_1_prop_rowButtons = computed(() => __unpackNormalizeProp("rowButtons", lc_lcrelateformlist_1_prop_listRowButtons.value));
const lc_lclist_1_prop_showSearch = computed(() => __unpackNormalizeProp("showSearch", true));
const lc_lclist_1_prop_showToolbar = computed(() => __unpackNormalizeProp("showToolbar", lc_lcrelateformlist_1_prop_showListToolbar.value));
const lc_lclist_1_prop_showPagination = computed(() => __unpackNormalizeProp("showPagination", true));
const lc_lclist_1_prop_pageSize = ref(10);
const lc_lclist_1_prop_layoutMode = ref("compact");
const lc_lclist_1_prop_extraFormData = computed(() => __unpackNormalizeProp("extraFormData", lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)));
const lc_lclist_1_customDetailRoutePath = ref('');
const lc_lclist_1_metadataStore = useMetadataStore();
const lc_lclist_1_slots = useSlots();
/** 卡片底部操作区：有插槽 / showOperations / 或配置了 rowButtons 时展示 */
const lc_lclist_1_hasCardActions = computed(() => {
  if (lc_lclist_1_slots.operation) {
    return true;
  }
  if (lc_lclist_1_prop_showOperations.value) {
    return true;
  }
  const buttons = lc_lclist_1_prop_rowButtons.value;
  if (!buttons || !Array.isArray(buttons)) {
    return true;
  }
  return buttons.length > 0;
});

/**
 * 将数据类型映射为组件类型
 * @param {String} type - 数据类型 (String, number, Integer, Date, Boolean 等)
 * @returns {String} 对应的组件类型
 */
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

/**
 * 低代码自适应通用列表组件 LcList
 * 
 * 提供物理表自适应渲染、自定义 SQL 数据服务、左树联动过滤、顶部及高级搜索过滤、工具栏配置、弹窗挂载等完整列表表格模块功能。
 * 
 * Props 属性说明：
 * @property {String} tableName 物理主表名（如 'lc_order'）。传统物理表模式下必填。
 * @property {String} serviceCode 自定义 SQL 数据服务接口编码。自定义 SQL 接口模式下必填。
 * @property {String} formPath 表单操作关联的页面路径（如 '/dynamic/lc_cgd/form'）。
 * @property {String} formOpenType 表单打开方式：'dialog' (默认弹窗)、'router' (路由跳转)、'_blank' (新窗口打开)。
 * @property {Array} toolbarButtons 工具栏显示的按钮列表，可选值有：
 *   - 'add' - 新增
 *   - 'batchDelete' - 批量删除
 *   - 'batchSubmitReview' - 批量提审
 *   - 'batchAudit' - 批量审核
 *   - 'import' - 导入
 *   - 'export' - 导出
 *   - 'batchEdit' - 批量修改
 *   - 默认值：['add', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit', 'copy']
 * @property {Boolean} showTree 是否显示左侧分类/部门组织树面板（默认 false）。
 * @property {String} treeTableName 左侧分类树对应的后台表名（如 'sys_dept'）。
 * @property {String} treeRelationField 树节点选中时联动过滤右侧列表的参数键名（默认 'categoryId'）。
 * @property {Object} treeProps 树组件的 props 映射，默认 { label: 'label', children: 'children' }。
 * @property {String} treeTitle 左侧分类树面板顶端的中文标题（默认 '组织与分类架构'）。
 * @property {Array} customColumns 外部覆盖配置的列表展示列元数据。
 * @property {Array} customQueryColumns 外部覆盖配置的查询过滤列。
 * @property {Object} labelsMap 字段别名到中文标题的映射。
 * @property {String} viewType 列表展示风格（兼容保留）。当前固定为卡片网格（el-card），不再渲染 el-table。
 * @property {Boolean} showOperations 是否显示右侧行级操作按钮（默认 true）。
 * @property {Object} defaultQueryParams 默认附带的后台查询过滤条件参数对象。
 *   支持比较运算符后缀（物理列名+后缀）：
 *   - col / col=值：等于（远程选择类）或模糊（文本类）
 *   - col_ne：不等于（<>）；值为数组时为 NOT IN
 *   - col_gt / col_gte：大于 / 大于等于
 *   - col_lt / col_lte：小于 / 小于等于
 *   - col_start / col_end：大于等于 / 小于等于（区间，与 gte/lte 等价）
 *   示例：{ status_ne: '0', score_gte: 60, create_time_end: '2026-12-31' }
 * @property {String} layoutMode 布局模式，可选：
 *   - 'standard' (默认) - 标准模式，适用于宽敞布局区域
 *   - 'compact' - 紧凑模式，适用于狭窄区域（如侧边栏、弹窗等）
 * 
 * Events 事件监听：
 * @event add / edit / copy / view 相关的表单触发事件
 * @event selection-change 表格多选行改变时派发
 * 
 * 【AI 使用指南 - layoutMode 选择规则】
 * 
 * 1. 使用 layout-mode="standard" 的场景（宽敞布局）：
 *    - 独立的列表页面，占据整个页面主内容区域
 *    - 全屏或接近全屏的展示
 *    - 有充足的水平空间（宽度 > 800px）
 *    - 需要展示较多数据列
 *    - 示例：<LcList :table-name="xxx" layout-mode="standard" />
 * 
 * 2. 使用 layout-mode="compact" 的场景（狭窄布局）：
 *    - 在侧边栏中嵌入列表
 *    - 在弹窗（Dialog）中展示列表
 *    - 在卡片（Card）组件中展示列表
 *    - 在分栏布局的窄列中展示
 *    - 水平空间有限的区域（宽度 < 600px）
 *    - 示例：<LcList :table-name="xxx" layout-mode="compact" />
 * 
 * 3. 默认行为：
 *    - 如果不指定 layoutMode，默认为 'standard'
 *    - 但 AI 应根据实际布局场景主动选择合适的模式
 * 
 * 【AI 决策示例】
 * ✓ 正确：在侧边栏中使用 <LcList layout-mode="compact" />
 * ✓ 正确：在独立页面使用 <LcList layout-mode="standard" />
 * ✗ 错误：在侧边栏中使用 <LcList layout-mode="standard" />（会导致内容拥挤）
 * ✗ 错误：在弹窗中使用 <LcList />（应显式指定为 compact）
 */

const lc_lclist_1_router = useRouter();
const lc_lclist_1_loading = ref(false);
const lc_lclist_1_showSearch = ref(lc_lclist_1_prop_showSearch.value);
const lc_lclist_1_columns = ref([]);
const lc_lclist_1_dataList = ref([]);
const lc_lclist_1_total = ref(0);
const lc_lclist_1_selectedRows = ref([]);

// 左侧分类树相关状态
const lc_lclist_1_isTreeCollapsed = ref(false);
const lc_lclist_1_treeData = ref([]);
const lc_lclist_1_treeRef = ref(null);

// 搜索表单条件模型
const lc_lclist_1_queryParams = reactive({
  pageNum: 1,
  pageSize: lc_lclist_1_prop_pageSize.value
});

// 内置表单弹窗的状态管理
const lc_lclist_1_formDialog = reactive({
  open: false,
  title: '表单详情',
  path: '',
  mode: 'view',
  id: null,
  extraData: {}
});

// 导入相关状态
const lc_lclist_1_importDialogVisible = ref(false);
const lc_lclist_1_importLoading = ref(false);
const lc_lclist_1_uploadRef = ref(null);
const lc_lclist_1_importFile = ref(null);

// 批量操作状态
const lc_lclist_1_showBatchDialog = ref(false);
const lc_lclist_1_batchSubmitting = ref(false);
const lc_lclist_1_batchForm = reactive({
  field: '',
  scope: 'selected',
  value: ''
});

// 高级搜索状态
const lc_lclist_1_showAdvancedQuery = ref(false);
const lc_lclist_1_advancedParams = reactive({});

// 审核状态判断
const lc_lclist_1_hasAuditStatus = computed(() => {
  return lc_lclist_1_listColumns.value.some(col => col.columnName === 'audit_status') || lc_lclist_1_columns.value.some(col => col.columnName === 'audit_status');
});

// 可进行批量修改的字段
const lc_lclist_1_batchFields = computed(() => {
  return lc_lclist_1_listColumns.value.filter(col => {
    return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) && !['image-upload', 'upload'].includes(col.componentType);
  });
});
const lc_lclist_1_getBatchFieldCol = fieldName => {
  return lc_lclist_1_batchFields.value.find(c => c.columnName === fieldName) || {};
};

// 可用于高级搜索的字段
const lc_lclist_1_advancedSearchFields = computed(() => {
  return lc_lclist_1_queryColumns.value.filter(col => {
    return !['id', 'audit_status'].includes(col.columnName);
  });
});

// 筛选出可用于过滤条件 (isQuery === 1) 的字段
const lc_lclist_1_queryColumns = ref([]);
// 筛选出可在列表 (isList === 1) 中呈现的字段
const lc_lclist_1_listColumns = ref([]);
// 各字段对应的备选项字典映射
const lc_lclist_1_fieldOptions = reactive({});

// 处理 rowButtons，支持字符串数组和对象数组两种格式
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

// 处理 toolbarButtons，支持字符串数组和对象数组两种格式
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

// 获取按钮默认标签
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

// 获取按钮类型列表（用于兼容）
const lc_lclist_1_getButtonTypes = __unpackGetButtonTypes;

// 获取按钮类型对应的 Element Plus 类型
const lc_lclist_1_getButtonType = __unpackGetButtonType;

// 获取按钮图标
const lc_lclist_1_getButtonIcon = __unpackGetButtonIcon;

// 判断行按钮是否应该显示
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

// 处理行按钮操作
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
      // 自定义按钮可以通过事件监听
      /* TODO[unpack]: 原事件 emit('custom-action', {
        type,
        row
      })，请在宿主页面接入 */
      undefined;
  }
};

// 是否有增删改查对应实体的入口
const lc_lclist_1_canOperate = computed(() => {
  return !!(lc_lclist_1_prop_tableName.value || lc_lclist_1_prop_formPath.value);
});

// 左树节点点击联动逻辑：分类树节点结构为 { id, label, children }，列表过滤必须传 id
const lc_lclist_1_handleTreeNodeClick = nodeData => {
  if (!nodeData) return;
  const treeValKey = lc_lclist_1_prop_treeProps.value?.value;
  const selectedVal = treeValKey && treeValKey !== 'label' && nodeData[treeValKey] != null ? nodeData[treeValKey] : nodeData.id ?? nodeData.value;
  lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = selectedVal;
  lc_lclist_1_handleQuery();
};

// 获取左树分类数据（默认走 /system/categoryTree/tree，仅 sys_dept / api_* 例外）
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
      params = {
        categoryType: `${lc_lclist_1_treeSource}_${lc_lclist_1_prop_treeRelationField.value}`
      };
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

// 获取通用写/删接口的主物理表名
const lc_lclist_1_getActionTableName = () => {
  if (lc_lclist_1_prop_tableName.value) return lc_lclist_1_prop_tableName.value;
  if (lc_lclist_1_prop_formPath.value) {
    // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
    const match = lc_lclist_1_prop_formPath.value.match(/\/dynamic\/([a-zA-Z0-9_]+)/);
    if (match && match[1]) return match[1];

    // 如果形式就是表名，直接返回
    if (!lc_lclist_1_prop_formPath.value.includes('/')) return lc_lclist_1_prop_formPath.value;
  }
  return '';
};

// 自动补全应用级路由前缀 (低代码多租户应用支持)
const lc_lclist_1_getRoutePath = path => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};

// 解析并格式化表单路径
const lc_lclist_1_resolveFormPath = (mode, row = {}) => {
  let path = lc_lclist_1_prop_formPath.value;

  // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
  if (!path) {
    if (lc_lclist_1_customDetailRoutePath.value) {
      path = lc_lclist_1_customDetailRoutePath.value;
    } else if (lc_lclist_1_prop_tableName.value) {
      path = `/dynamic/${lc_lclist_1_prop_tableName.value}/form`;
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

// 弹窗提交成功后自动回调刷新
const lc_lclist_1_handleFormSuccess = async recordId => {
  const ed = lc_lclist_1_formDialog.extraData || {};
  // 反向关联绑定：新增模式下，自动在中间表建立主表→子表关联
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
};

// 判断是否是需要翻译的选项列
const lc_lclist_1_isOptionsField = __unpackIsOptionsFieldList;

// 选项标签反查与逗号拼接
const lc_lclist_1_getLabel = __unpackGetLabel;

// 图片预览路径转换
const lc_lclist_1_getImgPreviewUrl = __unpackGetImgPreviewUrl;

// 选项列数据初始化获取（text 用 options，remote 用分类树）
const lc_lclist_1_loadFieldOptions = async col => {
  const optionType = col.optionType === 'text' ? 'text' : 'remote';
  if (optionType === 'text') {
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
    lc_lclist_1_fieldOptions[col.columnName] = [];
    return;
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

// 加载模型列表列及查询列配置元数据
const lc_lclist_1_loadMetadata = async () => {
  lc_lclist_1_loading.value = true;
  try {
    // 1. 若外部有手动配置列及查询参数，直接使用外部配置
    if (lc_lclist_1_prop_customColumns.value) {
      lc_lclist_1_listColumns.value = lc_lclist_1_prop_customColumns.value;
    }
    if (lc_lclist_1_prop_customQueryColumns.value) {
      lc_lclist_1_queryColumns.value = lc_lclist_1_prop_customQueryColumns.value;
    }

    // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
    if (lc_lclist_1_prop_serviceCode.value && (!lc_lclist_1_prop_customColumns.value || !lc_lclist_1_prop_customQueryColumns.value)) {
      const res = await request({
        url: `/api/lc/data-service/${lc_lclist_1_prop_serviceCode.value}/config`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        const config = res.data;

        // 解析请求参数绑定为查询项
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

        // 解析响应参数绑定为表格列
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
    // 3. 传统物理表模式元数据加载
    else if (lc_lclist_1_prop_tableName.value && !lc_lclist_1_prop_serviceCode.value) {
      const columnsData = await lc_lclist_1_metadataStore.getBusinessColumns(lc_lclist_1_prop_tableName.value);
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

    // 提取查询列模型对象初值并绑定
    lc_lclist_1_queryColumns.value.forEach(col => {
      if (lc_lclist_1_queryParams[col.columnName] === undefined) {
        lc_lclist_1_queryParams[col.columnName] = '';
      }
    });

    // 如果启用了左树且指定了关联字段，把该字段预先注入查询模型中
    if (lc_lclist_1_prop_showTree.value && lc_lclist_1_prop_treeRelationField.value && lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] === undefined) {
      lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = '';
    }

    // 异步加载所有有选项列的字典值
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

    // 初始化高级搜索表单参数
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

/** 空串/null/undefined 不参与合并，避免盖掉 defaultQueryParams（导航树/外层过滤） */
const lc_lclist_1_omitEmptyQueryValues = __unpackOmitEmptyQueryValues;

// 请求数据列表数据
// 请求参数直接内联，避免局部变量与 handleExport 同名后被 dedupe/优化误删
const lc_lclist_1_getList = async () => {
  lc_lclist_1_loading.value = true;
  try {
    // A. 数据服务接口模式
    if (lc_lclist_1_prop_serviceCode.value) {
      const payload = {
        page: lc_lclist_1_queryParams.pageNum,
        perPage: lc_lclist_1_queryParams.pageSize,
        ...lc_lclist_1_prop_defaultQueryParams.value,
        ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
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

        // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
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
    // B. 传统物理表 CRUD 模式
    else if (lc_lclist_1_prop_tableName.value) {
      const res = await request({
        url: `/lowCode/data/${lc_lclist_1_prop_tableName.value}/list`,
        method: 'get',
        params: {
          ...lc_lclist_1_prop_defaultQueryParams.value,
          ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
        }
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

// 行勾选改变事件
const lc_lclist_1_handleSelectionChange = selection => {
  lc_lclist_1_selectedRows.value = selection;
};

// 判断卡片是否被选中
const lc_lclist_1_isSelected = row => {
  return lc_lclist_1_selectedRows.value.some(item => item.id === row.id);
};

// 卡片点击事件（切换选中状态）
const lc_lclist_1_handleCardClick = row => {
  const index = lc_lclist_1_selectedRows.value.findIndex(item => item.id === row.id);
  if (index !== -1) {
    // 已选中，取消选中
    lc_lclist_1_selectedRows.value.splice(index, 1);
  } else {
    // 未选中，添加选中
    lc_lclist_1_selectedRows.value.push(row);
  }

};

// 触发查询
const lc_lclist_1_handleQuery = () => {
  lc_lclist_1_queryParams.pageNum = 1;
  lc_lclist_1_getList();
};

// 重置查询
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

// 工具栏/操作列行为抛出
const lc_lclist_1_handleAdd = () => lc_lclist_1_openForm('add');
const lc_lclist_1_handleView = row => lc_lclist_1_openForm('view', row);
const lc_lclist_1_handleEdit = row => lc_lclist_1_openForm('edit', row);
const lc_lclist_1_handleCopy = row => lc_lclist_1_openForm('copy', row);
const lc_lclist_1_handleToolbarCopy = () => {
  if (lc_lclist_1_selectedRows.value.length === 1) {
    lc_lclist_1_handleCopy(lc_lclist_1_selectedRows.value[0]);
  }
};

// 行数据单条删除逻辑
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

// 批量数据删除逻辑
const lc_lclist_1_handleBatchDelete = async () => {
  const actionTable = lc_lclist_1_getActionTableName();
  if (lc_lclist_1_selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选要删除的数据');
    return;
  }
  if (!actionTable) {
    ElMessage.warning('未配置表名，无法批量删除');
    return;
  }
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

// 导出文件操作
const lc_lclist_1_handleExport = () => {
  const actionTable = lc_lclist_1_getActionTableName();
  if (!actionTable) {
    ElMessage.warning('未配置表名，无法导出');
    return;
  }
  download(`/lowCode/data/${actionTable}/export`, {
    ...(lc_lclist_1_prop_defaultQueryParams.value || {}),
    ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
  }, `列表_${Date.now()}.xlsx`, {
    method: 'get'
  });
};

// 获取自定义详情页信息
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
watch(() => lc_lclist_1_prop_tableName.value, async (table, prev) => {
  if (!table || table === prev) return;
  await lc_lclist_1_loadMetadata();
  await lc_lclist_1_getList();
  if (typeof lc_lclist_1_loadCustomDetailPage === 'function') {
    await lc_lclist_1_loadCustomDetailPage();
  }
});


// 监听外层传入默认过滤参数变化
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

// --- 导入功能实现 ---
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
  if (!table) {
    ElMessage.warning('未配置表名，无法下载导入模板');
    return;
  }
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
    if (!table) {
      ElMessage.warning('未配置表名，无法导入');
      return;
    }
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

// --- 批量修改功能实现 ---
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
    if (!table) {
      ElMessage.warning('未配置表名，无法批量修改');
      return;
    }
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

// --- 审核/工作流审批功能实现 ---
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
    ElMessage.warning('请勾选处于“待提交”状态的数据');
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
    ElMessage.warning('请勾选处于“审核中”状态的数据');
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

// --- 高级搜索功能实现 ---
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


.report-workbench-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px);
  overflow: hidden;
  background-color: #f5f7fa;
}

/* 报送基本信息栏 */
.zone-header_info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 80px;
  padding: 0 20px;
  background-color: #f0f5ff;
  border-bottom: 1px solid #d9e4f5;
  flex-shrink: 0;
  gap: 16px;
}

.header-info-left {
  flex: 1;
  min-width: 0;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px 16px;
  align-items: center;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  line-height: 1.5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.info-label {
  color: #606266;
  font-weight: 500;
  flex-shrink: 0;
}

.info-label::after {
  content: '：';
}

.info-value {
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
}

.info-title {
  font-weight: 700;
  color: #1d2129;
}

.progress-text {
  font-weight: 600;
  color: #409eff;
}

.header-info-right {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

/* 模块内容区域 */
.zone-main_content {
  flex: 1;
  overflow: hidden;
  padding: 8px;
  min-height: 0;
}

.zone-main_content :deep(.lc-relate-form-list-container) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.zone-main_content :deep(.el-tabs) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.zone-main_content :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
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
  overflow: visible;
}

.lc_lcrelateformlist-wrapper .relate-nav-panel {
  flex: 0 0 220px;
  width: 220px;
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
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu__title),.lc_lcrelateformlist-wrapper 
.relate-top-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  padding: 0 16px;
}
.lc_lcrelateformlist-wrapper .relate-top-menu :deep(.el-sub-menu.is-active .el-sub-menu__title),.lc_lcrelateformlist-wrapper 
.relate-top-menu :deep(.el-menu-item.is-active) {
  color: var(--el-color-primary) !important;
  border-bottom-color: var(--el-color-primary) !important;
}

.lc_lcrelateformlist-wrapper .relate-top-menu-icon {
  margin-right: 4px;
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
  overflow: visible;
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