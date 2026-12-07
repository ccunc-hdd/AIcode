<template>
  <div class="model-page">
    <mobile-page-header title="表单管理">
      <template #right>
        <span v-hasPermi="['lowcode:model:add']" class="header-action" @click="handleAdd">
          <van-icon name="plus" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 查询条件 -->
      <div class="search-box">
        <van-field v-model="queryParams.moduleName" placeholder="请输入业务模块名" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.tableName" placeholder="请输入物理表名" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.tableComment" placeholder="请输入表描述" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button size="small" round plain class="search-btn" @click="resetQuery">重置</van-button>
          <van-button size="small" round type="primary" class="search-btn" @click="handleQuery">查询</van-button>
        </div>
      </div>

      <!-- 分类筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: !!queryParams.categoryId }" @click="openCategoryDrawer('filter')">
          <van-icon name="apps-o" /> 分类：{{ currentCategoryLabel }}
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="model-list">
          <div v-for="model in modelList" :key="model.id" class="model-card">
            <div class="card-head" @click="openColumnPanel(model)">
              <span class="card-name">{{ model.moduleName }}</span>
              <van-tag plain :type="model.isWorkflowEnabled === '1' ? 'success' : 'default'">
                {{ model.isWorkflowEnabled === '1' ? '工作流已启用' : '工作流未启用' }}
              </van-tag>
            </div>
            <div class="card-line" @click="openColumnPanel(model)">
              <span class="line-label">物理表名</span>
              <span class="line-value mono">{{ model.tableName || '-' }}</span>
            </div>
            <div class="card-line" @click="openColumnPanel(model)">
              <span class="line-label">模型描述</span>
              <span class="line-value">{{ model.tableComment || '-' }}</span>
            </div>
            <div class="card-line" @click="openColumnPanel(model)">
              <span class="line-label">绑定流程</span>
              <span class="line-value">{{ model.flowCode || '未绑定' }}</span>
            </div>
            <div class="card-meta" @click="openColumnPanel(model)">
              <span class="meta-item"><van-icon name="label-o" /> 选项卡：{{ getTabPositionLabel(model.tabPosition) }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(model.createTime) }}</span>
            </div>
            <div class="card-foot">
              <span v-if="canQueryColumn" class="op-btn" @click.stop="openColumnPanel(model)">
                <van-icon name="orders-o" /> 字段管理
              </span>
              <span v-hasPermi="['lowcode:model:edit']" class="op-btn" @click.stop="handleUpdate(model)">
                <van-icon name="edit" /> 修改
              </span>
              <span v-if="canShowMore" class="op-btn" @click.stop="openModelActions(model)">
                <van-icon name="ellipsis" /> 更多
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && modelList.length === 0" description="暂无表单模型" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && modelList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 模型更多操作 -->
    <van-action-sheet v-model:show="actionSheetVisible" :actions="actionSheetActions" cancel-text="取消"
      @select="handleActionSelect" />

    <!-- 模型分类抽屉 -->
    <van-popup v-model:show="categoryDrawerVisible" position="left" :style="{ width: '78%' }"
      @closed="categoryActiveId = null">
      <div class="drawer-panel">
        <div class="drawer-header">
          <h3>{{ categoryPickMode === 'form' ? '选择归属分类' : '选择模型分类' }}</h3>
          <span class="panel-action" @click="categoryDrawerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="drawer-body">
          <van-empty v-if="flatCategories.length === 0" description="暂无分类数据" />
          <div v-else class="tree-list">
            <div v-for="node in flatCategories" :key="node.id" class="tree-node"
              :class="{ active: categoryActiveId === node.id }" @click="categoryActiveId = node.id">
              <span class="tree-label" :style="{ paddingLeft: node.depth * 14 + 'px' }">{{ node.label }}</span>
              <van-icon v-if="categoryActiveId === node.id" name="success" color="#3B82F6" />
            </div>
          </div>
        </div>
        <div class="drawer-footer">
          <van-button round block plain class="footer-btn" @click="clearCategory">全部</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmCategory">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改模型表 -->
    <van-popup v-model:show="modelFormVisible" position="bottom" round :style="{ height: '90%' }"
      @closed="handleModelFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeModelForm)">
          <h3>{{ modelTitle }}</h3>
          <span class="panel-action" @click="closeModelForm">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="modelFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field label="归属分类" readonly is-link required :model-value="getCategoryLabel(form.categoryId)"
                placeholder="请选择所属分类" :rules="[{ required: true, message: '所属分类不能为空' }]"
                @click="openCategoryDrawer('form')" />
              <van-field v-model="form.moduleName" label="业务模块" placeholder="请输入业务模块名(如system)" required
                :rules="[{ required: true, message: '业务模块名不能为空' }]"
                @update:model-value="handleModuleInput" />
              <van-field v-model="form.tableName" label="物理名称" placeholder="请输入表名称(模块名拼音前缀)" required
                :disabled="form.id != null" :rules="[{ required: true, message: '表名称不能为空' }]" />
              <van-field v-model="form.tableComment" label="描述备注" type="textarea" rows="3" autosize
                placeholder="请输入描述内容" required :rules="[{ required: true, message: '表描述不能为空' }]" />
              <van-field label="启用工作流">
                <template #input>
                  <van-switch v-model="form.isWorkflowEnabled" size="22" active-value="1" inactive-value="0"
                    @change="handleWorkflowChange" />
                </template>
              </van-field>
              <van-field v-if="form.isWorkflowEnabled === '1'" label="关联流程" readonly is-link
                :model-value="form.flowCode" placeholder="请选择流程编码" @click="handleSelectFlow" />
              <van-field label="选项卡位置" readonly is-link :model-value="getTabPositionLabel(form.tabPosition)"
                placeholder="请选择选项卡位置" @click="tabPositionPickerVisible = true" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeModelForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="modelSaving" @click="submitModelForm">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选项卡位置选择 -->
    <van-popup v-model:show="tabPositionPickerVisible" position="bottom" round>
      <van-picker title="选择选项卡位置" :columns="tabPositionOptions" @confirm="onTabPositionConfirm"
        @cancel="tabPositionPickerVisible = false" />
    </van-popup>

    <!-- 选择流程 -->
    <van-popup v-model:show="flowPopupVisible" position="bottom" round :style="{ height: '78%' }">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeFlowPopup)">
          <h3>选择流程</h3>
          <span class="panel-action" @click="closeFlowPopup">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div v-for="flow in flowList" :key="flow.flowCode" class="flow-card" @click="handleFlowSelected(flow)">
            <div class="flow-body">
              <div class="flow-name">{{ flow.flowName }}</div>
              <div class="flow-code mono">{{ flow.flowCode }}</div>
            </div>
            <span class="flow-version">版本 {{ flow.version }}</span>
          </div>
          <van-loading v-if="flowLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!flowLoading && flowList.length === 0" description="暂无已发布流程" />
          <div v-if="flowHasMore && !flowLoading" class="load-more" @click="loadMoreFlow">加载更多</div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeFlowPopup">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 字段管理 -->
    <van-popup v-model:show="columnPanelVisible" position="bottom" round :style="{ height: '92%' }"
      @closed="handleColumnPanelClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeColumnPanel)">
          <h3>{{ currentModel.moduleName || '字段管理' }}</h3>
          <span class="panel-action" @click="closeColumnPanel">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-sub">
          <span class="mono">物理表名：{{ currentModel.tableName || '-' }}</span>
        </div>

        <div class="designer-tip" @click="showDesignerTip">
          <van-icon name="info-o" size="15" />
          <span>可视化字段设计器请在电脑上使用：低代码平台 - 表单管理 - 选中模型 - 可视化字段维护</span>
        </div>

        <div class="column-search">
          <van-field v-model="columnQueryParams.columnName" placeholder="请输入字段名称" clearable class="search-field"
            @keyup.enter="handleColumnQuery" />
          <van-field v-model="columnQueryParams.columnComment" placeholder="请输入表述描述" clearable class="search-field"
            @keyup.enter="handleColumnQuery" />
          <div class="search-actions">
            <van-button size="small" round plain class="search-btn" @click="resetColumnQuery">重置</van-button>
            <van-button size="small" round type="primary" class="search-btn" @click="handleColumnQuery">查询</van-button>
          </div>
        </div>

        <div class="panel-body">
          <div v-for="column in columnList" :key="column.id" class="column-card">
            <div class="column-head">
              <span class="column-name">{{ column.columnComment || column.columnName }}</span>
              <van-tag v-if="column.isRequired === 1" plain type="danger">必填</van-tag>
              <van-tag v-if="column.isQuery === 1" plain type="primary">查询</van-tag>
              <van-tag v-if="column.isList === 1" plain type="success">列表</van-tag>
            </div>
            <div class="column-sub mono">{{ column.columnName }}</div>
            <div class="column-meta">
              <span class="meta-item">控件：{{ getComponentLabel(column.componentType) }}</span>
              <span class="meta-item">SQL：{{ column.columnType || '-' }}</span>
            </div>
            <div class="column-meta">
              <span class="meta-item">排序：{{ column.sortOrder != null ? column.sortOrder : 0 }}</span>
              <span class="meta-item">唯一：{{ column.isUnique === 1 ? '是' : '否' }}</span>
            </div>
            <div class="card-foot">
              <span v-hasPermi="['lowcode:column:edit']" class="op-btn" @click="handleUpdateColumn(column)">
                <van-icon name="edit" /> 修改
              </span>
              <span v-hasPermi="['lowcode:column:remove']" class="op-btn danger" @click="openDelete(column, 'column')">
                <van-icon name="delete-o" /> 删除
              </span>
            </div>
          </div>

          <van-loading v-if="columnLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!columnLoading && columnList.length === 0" description="暂无字段数据" />
          <div v-if="columnHasMore && !columnLoading" class="load-more" @click="loadMoreColumn">加载更多</div>
          <div v-if="!columnHasMore && !columnLoading && columnList.length > 0" class="list-end">
            共 {{ columnTotal }} 条数据
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeColumnPanel">关闭</van-button>
          <van-button v-hasPermi="['lowcode:column:add']" round block type="primary" class="footer-btn"
            @click="handleAddColumn">新增字段</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改字段 -->
    <van-popup v-model:show="columnFormVisible" position="bottom" round :style="{ height: '92%' }"
      @closed="handleColumnFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeColumnForm)">
          <h3>{{ columnTitle }}</h3>
          <span class="panel-action" @click="closeColumnForm">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="columnFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="columnForm.columnComment" label="字段名称" placeholder="如 '年龄'" required
                :rules="[{ required: true, message: '列描述必填' }]" @update:model-value="handleCommentInput" />
              <van-field v-model="columnForm.columnName" label="物理名称" placeholder="只允许小写字母开头，含小写字母/数字/下划线"
                required :disabled="columnForm.id != null" :rules="columnNameRules" />
              <van-field label="控件类型" readonly is-link required
                :model-value="getComponentLabel(columnForm.componentType)" placeholder="请选择"
                :rules="[{ required: true, message: '绑定的控件类型需维护' }]"
                @click="componentPickerVisible = true" />
              <van-field label="SQL绑定类型" readonly :model-value="columnForm.columnType" placeholder="自动关联类型" />
              <van-field v-if="isRemoteDataComponent" label="数据源类型">
                <template #input>
                  <van-radio-group :model-value="resolveOptionType(columnForm)" direction="horizontal"
                    class="radio-group" @update:model-value="(value) => handleOptionSourceChange(columnForm, value)">
                    <van-radio name="text">文本选项</van-radio>
                    <van-radio name="remote">远程分类树</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="isRemoteDataComponent && resolveOptionType(columnForm) === 'text'" v-model="columnForm.options"
                label="选项内容" type="textarea" rows="3" autosize
                placeholder="格式：值:标签,值:标签 或 选项1,选项2；也可填 JSON 数组" />
              <van-field v-if="isRemoteDataComponent && resolveOptionType(columnForm) === 'remote'" label="分类配置">
                <template #input>
                  <van-button size="small" round type="primary" plain @click="handleEditCategory(columnForm)">
                    配置节点
                  </van-button>
                </template>
              </van-field>
              <van-field v-if="isTreeDisplayComponent && resolveOptionType(columnForm) === 'remote'" label="左树显示">
                <template #input>
                  <van-switch v-model="columnForm.isTree" size="22" :active-value="1" :inactive-value="0"
                    @change="handleIsTreeChange" />
                </template>
              </van-field>
              <van-field v-if="isDateComponent" v-model="columnForm.dateFormat" label="日期格式"
                placeholder="YYYY-MM-DD" />
              <van-field v-if="isNumberComponent" v-model="columnForm.minimum" type="number" label="最小值"
                placeholder="请输入最小值" />
              <van-field v-if="isNumberComponent" v-model="columnForm.maximum" type="number" label="最大值"
                placeholder="请输入最大值" />
              <van-field v-if="isTextComponent" v-model="columnForm.minLength" type="digit" label="最小长度"
                placeholder="请输入最小长度" />
              <van-field v-if="isTextComponent" v-model="columnForm.maxLength" type="digit" label="最大长度"
                placeholder="请输入最大长度" />
              <van-field v-if="isTextComponent" v-model="columnForm.matchRegExp" label="正则验证"
                placeholder="请输入正则表达式" />
              <van-field v-model="columnForm.shortHint" label="简短提示" placeholder="显示在输入区右侧，如：（万元）" />
              <van-field v-model="columnForm.tipText" label="提示说明" type="textarea" rows="2" autosize
                placeholder="添加/修改页校验不通过时弹出" />
              <van-field v-model="columnForm.remarkText" label="备注说明" type="textarea" rows="2" autosize
                placeholder="仅作字段备注，不在页面展示" />
              <van-field v-if="isAutoWriteComponent" label="启用自动编写">
                <template #input>
                  <van-switch v-model="columnForm.autoWrite" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field v-if="isAutoWriteComponent && Number(columnForm.autoWrite) === 1" label="提示词模板">
                <template #input>
                  <span class="auto-write-status" :class="{ warning: !columnForm.autoWritePromptId }">
                    {{ columnForm.autoWritePromptId
                      ? '已关联提示词（ID：' + columnForm.autoWritePromptId + '）'
                      : '尚未生成提示词模板，请在电脑端字段维护中生成' }}
                  </span>
                </template>
              </van-field>
              <van-field v-if="columnForm.componentType === 'input-relate'" label="关联模型" readonly is-link
                :model-value="columnForm.relate" placeholder="点击选择关联表" @click="handleSelectTable" />
              <van-field v-if="columnForm.componentType === 'input-relate'" label="选择类别" readonly is-link
                :model-value="getRelateTypeLabel(columnForm.relateType)" placeholder="请选择类别"
                @click="relateTypePickerVisible = true" />
              <van-field v-if="showRelateSearch" v-model="columnForm.relateSearch" label="搜索条件" type="textarea"
                rows="3" autosize placeholder="请输入搜索条件，例如：status=1,type=normal" />
              <van-field v-if="isUploadComponent || columnForm.componentType === 'input-relate'" label="数量限制">
                <template #input>
                  <van-stepper v-model="columnForm.selectLimit" :min="1" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field v-if="columnForm.componentType === 'map'" label="地图功能">
                <template #input>
                  <van-radio-group v-model="columnForm.options" direction="horizontal" class="radio-group"
                    @change="(v) => { if (v === 'path') { columnForm.columnType = 'TEXT'; } else { columnForm.columnType = 'VARCHAR(255)'; } }">
                    <van-radio name="picker">地点选点</van-radio>
                    <van-radio name="path">路线规划</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="显示排序">
                <template #input>
                  <van-stepper v-model="columnForm.sortOrder" :min="0" integer input-width="52px" button-size="28px" />
                </template>
              </van-field>
              <van-field label="是否唯一">
                <template #input>
                  <van-radio-group v-model="columnForm.isUnique" direction="horizontal" class="radio-group">
                    <van-radio :name="1">是</van-radio>
                    <van-radio :name="0">否</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
            </van-cell-group>

            <div class="form-section-title">页面显示配置</div>
            <van-cell-group :border="false">
              <van-field label="必填">
                <template #input>
                  <van-switch v-model="columnForm.isRequired" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="查询">
                <template #input>
                  <van-switch v-model="columnForm.isQuery" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="列表">
                <template #input>
                  <van-switch v-model="columnForm.isList" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="添加">
                <template #input>
                  <van-switch v-model="columnForm.isInsert" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="编辑">
                <template #input>
                  <van-switch v-model="columnForm.isEdit" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="详情">
                <template #input>
                  <van-switch v-model="columnForm.isDetail" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="导出">
                <template #input>
                  <van-switch v-model="columnForm.isExport" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
              <van-field label="导入">
                <template #input>
                  <van-switch v-model="columnForm.isImport" size="22" :active-value="1" :inactive-value="0" />
                </template>
              </van-field>
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeColumnForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="columnSaving" @click="submitColumnForm">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 控件类型选择 -->
    <van-popup v-model:show="componentPickerVisible" position="bottom" round>
      <van-picker title="选择控件类型" :columns="componentColumns" @confirm="handleComponentConfirm"
        @cancel="componentPickerVisible = false" />
    </van-popup>

    <!-- 选择类别 -->
    <van-popup v-model:show="relateTypePickerVisible" position="bottom" round>
      <van-picker title="选择类别" :columns="relateTypeOptions" @confirm="onRelateTypeConfirm"
        @cancel="relateTypePickerVisible = false" />
    </van-popup>

    <!-- 选择关联模型 -->
    <van-popup v-model:show="tableSelectVisible" position="bottom" round :style="{ height: '86%' }">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeTableSelect)">
          <h3>选择关联模型</h3>
          <span class="panel-action" @click="closeTableSelect">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="table-search">
          <van-field v-model="tableSelectQueryParams.tableName" placeholder="请输入物理表名" clearable class="search-field"
            @keyup.enter="handleTableQuery" />
          <van-field v-model="tableSelectQueryParams.tableComment" placeholder="请输入表描述" clearable class="search-field"
            @keyup.enter="handleTableQuery" />
          <div class="search-actions">
            <van-button size="small" round type="primary" class="search-btn" @click="handleTableQuery">搜索</van-button>
          </div>
        </div>

        <div class="panel-body">
          <div v-for="item in tableSelectList" :key="item.id" class="table-card"
            :class="{ active: isPendingTable(item) || isTableSelected(item) }" @click="handleTableSelect(item)">
            <div class="table-body">
              <div class="table-name">{{ item.moduleName }}</div>
              <div class="table-code mono">{{ item.tableName }}</div>
            </div>
            <van-checkbox v-if="isMultiModule" :model-value="isTableSelected(item)"
              @click.stop="toggleTableSelect(item)" />
            <van-icon v-else name="success" class="table-picked"
              :color="isPendingTable(item) ? '#3B82F6' : '#E2E8F0'" />
          </div>
          <van-loading v-if="tableLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!tableLoading && tableSelectList.length === 0" description="暂无模型数据" />
          <div v-if="tableSelectHasMore && !tableLoading" class="load-more" @click="loadMoreTable">加载更多</div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeTableSelect">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="submitTableSelection">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 删除方式选择 -->
    <van-popup v-model:show="deletePopupVisible" position="bottom" round @closed="handleDeletePopupClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDrag" @touchend="(e) => endDrag(e, closeDeletePopup)">
          <h3>{{ deleteTarget.type === 'model' ? '删除模型' : '删除字段' }}</h3>
          <span class="panel-action" @click="closeDeletePopup">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <p class="delete-target">
            请选择{{ deleteTarget.type === 'model' ? '模块' : '字段' }}「{{ deleteTargetName }}」的删除方式
          </p>
          <van-radio-group v-model="deleteType">
            <div class="delete-option" @click="deleteType = 'logical'">
              <van-radio name="logical">逻辑删除</van-radio>
              <p class="option-desc">{{ logicalDeleteDesc }}</p>
            </div>
            <div class="delete-option" @click="deleteType = 'physical'">
              <van-radio name="physical">物理删除</van-radio>
              <p class="option-desc danger">{{ physicalDeleteDesc }}</p>
            </div>
          </van-radio-group>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeDeletePopup">取消</van-button>
          <van-button round block type="danger" class="footer-btn" :loading="deleting" @click="confirmDelete">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileLowCodeModel">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listModelTable, getModelTable, addModelTable, updateModelTable, delModelTable,
  listModelColumn, getModelColumn, addModelColumn, updateModelColumn, delModelColumn
} from '@/api/lowCode/model'
import { listCategoryTree } from '@/api/system/categoryTree'
import { listDefinition } from '@/api/flow/definition'
import { checkPermi } from '@/utils/permission'
import { getAppPath } from '@/utils/huidiandian'
import { pinyin } from 'pinyin-pro'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const router = useRouter()
const { lc_component_to_mysql_type } = proxy.useDict('lc_component_to_mysql_type')

/** 与电脑版一致的控件类型分组 */
const REMOTE_DATA_COMPONENTS = ['select', 'cascader', 'checkbox', 'radio', 'tree-select', 'transfer', 'checkbox-group']
const UPLOAD_COMPONENTS = ['upload', 'image-upload']
const TREE_DISPLAY_COMPONENTS = ['select', 'radio', 'cascader', 'tree-select']
const AUTO_WRITE_COMPONENTS = ['editor', 'input-relate']

/** 权限码与电脑版保持一致 */
const canQueryColumn = checkPermi(['lowcode:column:query'])
const canShowMore = checkPermi(['lowcode:model:remove']) || canQueryColumn || checkPermi(['lowcode:design:list'])

const modelList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const pageSize = 15

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  tableName: undefined,
  moduleName: undefined,
  tableComment: undefined,
  categoryId: undefined
})

const hasMore = computed(() => modelList.value.length < total.value)

/* ===== 模型表单 ===== */
const modelFormVisible = ref(false)
const modelSaving = ref(false)
const modelTitle = ref('')
const modelFormRef = ref(null)
const form = ref({})

const tabPositionPickerVisible = ref(false)
const tabPositionOptions = [
  { text: '上方', value: 'top' },
  { text: '右侧', value: 'right' },
  { text: '下方', value: 'bottom' },
  { text: '左侧', value: 'left' }
]

/* ===== 分类树 ===== */
const categoryDrawerVisible = ref(false)
const categoryPickMode = ref('filter')
const categoryActiveId = ref(null)
const categoryOptions = ref([])
const flatCategories = computed(() => {
  const rows = []
  const walk = (nodes, depth) => {
    (nodes || []).forEach(node => {
      rows.push({ id: node.id, label: node.label, depth })
      walk(node.children, depth + 1)
    })
  }
  walk(categoryOptions.value, 0)
  return rows
})

/* ===== 流程选择 ===== */
const flowPopupVisible = ref(false)
const flowLoading = ref(false)
const flowList = ref([])
const flowTotal = ref(0)
const flowQueryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  flowCode: undefined,
  flowName: undefined
})
const flowHasMore = computed(() => flowList.value.length < flowTotal.value)

/* ===== 字段列表 ===== */
const columnPanelVisible = ref(false)
const currentModel = ref({})
const columnLoading = ref(true)
const columnList = ref([])
const columnTotal = ref(0)
const columnQueryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  tableId: undefined,
  columnName: undefined,
  columnComment: undefined
})
const columnHasMore = computed(() => columnList.value.length < columnTotal.value)

/* ===== 字段表单 ===== */
const columnFormVisible = ref(false)
const columnSaving = ref(false)
const columnTitle = ref('')
const columnFormRef = ref(null)
const columnForm = ref({})
const componentPickerVisible = ref(false)
const relateTypePickerVisible = ref(false)

const componentColumns = computed(() => (lc_component_to_mysql_type.value || []).map(dict => ({
  text: dict.remark || dict.label,
  value: dict.label
})))

/** 物理名称校验规则（与电脑版一致） */
const columnNameRules = [
  { required: true, message: '物理名称必填' },
  { pattern: /^[a-z][a-z0-9_]{0,63}$/, message: '物理名称必须以小写字母开头，且仅包含字母、数字、下划线，不超过64个字符' }
]

const relateTypeOptions = [
  { text: '选择他表数据', value: 'select' },
  { text: '部分填写', value: 'part_fill' },
  { text: '添加他表数据', value: 'insert' },
  { text: '多模块选择', value: 'multi_module' },
  { text: '快速添加', value: 'quick_add' }
]

const isRemoteDataComponent = computed(() => REMOTE_DATA_COMPONENTS.includes(columnForm.value.componentType))
const isTreeDisplayComponent = computed(() => TREE_DISPLAY_COMPONENTS.includes(columnForm.value.componentType))
const isAutoWriteComponent = computed(() => AUTO_WRITE_COMPONENTS.includes(columnForm.value.componentType))
const isUploadComponent = computed(() => UPLOAD_COMPONENTS.includes(columnForm.value.componentType))
const isDateComponent = computed(() => ['date-picker', 'time-picker', 'time-select'].includes(columnForm.value.componentType))
const isNumberComponent = computed(() => ['input-number', 'slider', 'rate'].includes(columnForm.value.componentType))
const isTextComponent = computed(() => ['input', 'textarea'].includes(columnForm.value.componentType))
const showRelateSearch = computed(() => ['input-relate', 'relate-user'].includes(columnForm.value.componentType))

/* ===== 关联模型选择 ===== */
const tableSelectVisible = ref(false)
const tableLoading = ref(false)
const tableSelectList = ref([])
const tableSelectTotal = ref(0)
const pendingTable = ref(null)
const multiTableSelection = ref([])
const tableSelectQueryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  tableName: undefined,
  tableComment: undefined
})
const isMultiModule = computed(() => columnForm.value.relateType === 'multi_module')
const tableSelectHasMore = computed(() => tableSelectList.value.length < tableSelectTotal.value)

/* ===== 删除方式 ===== */
const deletePopupVisible = ref(false)
const deleteTarget = ref({ type: '', row: null })
const deleteType = ref('logical')
const deleting = ref(false)

/* ===== 更多操作 ===== */
const actionSheetVisible = ref(false)
const actionSheetActions = ref([])
const actionModel = ref(null)

/** 查询模型列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = {
    page: queryParams.pageNum,
    size: queryParams.pageSize,
    tableName: queryParams.tableName,
    moduleName: queryParams.moduleName,
    tableComment: queryParams.tableComment,
    categoryId: queryParams.categoryId
  }
  listModelTable(params).then(response => {
    const dataObj = response.data || response
    const records = Array.isArray(dataObj.records) ? dataObj.records : []
    modelList.value = reset ? records : [...modelList.value, ...records]
    const totalRaw = dataObj.total !== undefined ? dataObj.total : 0
    total.value = typeof totalRaw === 'object' ? 0 : Number(totalRaw)
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function resetQuery() {
  queryParams.tableName = undefined
  queryParams.moduleName = undefined
  queryParams.tableComment = undefined
  queryParams.categoryId = undefined
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

function formatTime(time) {
  return time ? proxy.parseTime(time, '{y}-{m}-{d} {h}:{i}') : '-'
}

function getTabPositionLabel(value) {
  const option = tabPositionOptions.find(item => item.value === value)
  return option ? option.text : '上方'
}

/* ===== 分类树相关 ===== */

/** 查询分类树 */
function getCategoryTree() {
  listCategoryTree({ categoryType: 'module_type' }).then(response => {
    categoryOptions.value = proxy.handleTree(response.data, 'id')
  }).catch(() => {})
}

function findCategoryLabel(nodes, id) {
  for (const node of nodes || []) {
    if (node.id === id) return node.label
    const found = findCategoryLabel(node.children, id)
    if (found) return found
  }
  return ''
}

const currentCategoryLabel = computed(() => {
  if (!queryParams.categoryId) return '全部'
  return findCategoryLabel(categoryOptions.value, queryParams.categoryId) || '全部'
})

function getCategoryLabel(categoryId) {
  if (!categoryId) return ''
  return findCategoryLabel(categoryOptions.value, categoryId)
}

/** 打开分类抽屉：filter 用于列表筛选，form 用于表单归属分类 */
function openCategoryDrawer(mode) {
  categoryPickMode.value = mode
  categoryActiveId.value = mode === 'filter'
    ? (queryParams.categoryId || null)
    : (form.value.categoryId || null)
  categoryDrawerVisible.value = true
  if (categoryOptions.value.length === 0) {
    getCategoryTree()
  }
}

function applyCategory(categoryId) {
  if (categoryPickMode.value === 'filter') {
    queryParams.categoryId = categoryId
    categoryDrawerVisible.value = false
    handleQuery()
  } else {
    form.value.categoryId = categoryId
    categoryDrawerVisible.value = false
  }
}

function confirmCategory() {
  const activeId = categoryActiveId.value
  applyCategory(activeId === null || activeId === undefined || activeId === '' ? undefined : activeId)
}

function clearCategory() {
  categoryActiveId.value = null
  applyCategory(undefined)
}

/* ===== 模型新增 / 修改 ===== */

/** 表单重置 */
function resetModelForm() {
  form.value = {
    id: undefined,
    categoryId: undefined,
    tableName: undefined,
    moduleName: undefined,
    tableComment: undefined,
    flowCode: undefined,
    isWorkflowEnabled: '0',
    tabPosition: 'top'
  }
  if (modelFormRef.value) {
    modelFormRef.value.resetValidation()
  }
}

/** 新增按钮操作 */
function handleAdd() {
  resetModelForm()
  getCategoryTree()
  modelTitle.value = '添加模型表'
  modelFormVisible.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到模型编号')
    return
  }
  resetModelForm()
  getCategoryTree()
  getModelTable(id).then(response => {
    const detail = response.data || {}
    form.value = { ...detail, isWorkflowEnabled: detail.isWorkflowEnabled != null ? String(detail.isWorkflowEnabled) : '0' }
    modelTitle.value = '修改模型表备注属性'
    modelFormVisible.value = true
  }).catch(() => {
    showToast('模型数据加载失败')
  })
}

/** 模块名称输入联动生成物理表名 */
function handleModuleInput(value) {
  if (form.value.id == null && value) {
    const initials = pinyin(value, { pattern: 'first', type: 'array' }).join('').toLowerCase()
    const safeInitials = initials.replace(/[^a-z0-9]/g, '')
    form.value.tableName = safeInitials ? 'lc_' + safeInitials : ''
  }
}

/** 启用工作流开关切换事件 */
function handleWorkflowChange(value) {
  if (value === '0') {
    form.value.flowCode = undefined
  }
}

function onTabPositionConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    form.value.tabPosition = option.value
  }
  tabPositionPickerVisible.value = false
}

/** 提交模型表单 */
function submitModelForm() {
  modelFormRef.value.validate().then(() => {
    modelSaving.value = true
    const request = form.value.id != null ? updateModelTable(form.value) : addModelTable(form.value)
    request.then(() => {
      showSuccessToast(form.value.id != null ? '修改成功' : '新增成功')
      modelSaving.value = false
      modelFormVisible.value = false
    }).catch(() => {
      modelSaving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

function closeModelForm() {
  modelFormVisible.value = false
}

/** 表单弹层关闭：重置并刷新背后列表 */
function handleModelFormClosed() {
  resetModelForm()
  modelSaving.value = false
  tabPositionPickerVisible.value = false
  flowPopupVisible.value = false
  getList(true)
}

/* ===== 流程选择 ===== */

/** 查询发布流程列表 */
function getFlowList(reset = false) {
  if (reset) {
    flowQueryParams.pageNum = 1
  }
  flowLoading.value = true
  listDefinition({ ...flowQueryParams, isPublish: 1 }).then(response => {
    const rows = response.rows || []
    flowTotal.value = Number(response.total) || 0
    flowList.value = reset ? rows : [...flowList.value, ...rows]
    flowLoading.value = false
  }).catch(() => {
    flowLoading.value = false
  })
}

function handleSelectFlow() {
  flowPopupVisible.value = true
  getFlowList(true)
}

function handleFlowSelected(row) {
  form.value.flowCode = row.flowCode
  flowPopupVisible.value = false
  showSuccessToast('已选择流程')
}

function loadMoreFlow() {
  flowQueryParams.pageNum++
  getFlowList()
}

function closeFlowPopup() {
  flowPopupVisible.value = false
}

/* ===== 字段列表 ===== */

/** 打开字段管理 */
function openColumnPanel(model) {
  if (!model || !model.id) {
    showToast('未获取到模型编号')
    return
  }
  currentModel.value = model
  columnQueryParams.tableId = model.id
  columnQueryParams.columnName = undefined
  columnQueryParams.columnComment = undefined
  columnList.value = []
  columnPanelVisible.value = true
  getColumnList(true)
}

/** 查询字段列表 */
function getColumnList(reset = false) {
  if (reset) {
    columnQueryParams.pageNum = 1
  }
  columnLoading.value = true
  const params = {
    page: columnQueryParams.pageNum,
    size: columnQueryParams.pageSize,
    tableId: columnQueryParams.tableId,
    columnName: columnQueryParams.columnName,
    columnComment: columnQueryParams.columnComment,
    columnCategory: 'business'
  }
  listModelColumn(params).then(response => {
    const dataObj = response.data || {}
    const records = Array.isArray(dataObj.records) ? dataObj.records : []
    const rows = records.filter(item => item.columnCategory === 'business').map(item => ({
      ...item,
      isTree: item.isTree != null ? item.isTree : 0,
      isQuery: item.isQuery != null ? item.isQuery : 0,
      isRequired: item.isRequired != null ? item.isRequired : 0,
      isList: item.isList != null ? item.isList : 0,
      isInsert: item.isInsert != null ? item.isInsert : 0,
      isEdit: item.isEdit != null ? item.isEdit : 0,
      isDetail: item.isDetail != null ? item.isDetail : 0,
      isExport: item.isExport != null ? item.isExport : 0,
      isImport: item.isImport != null ? item.isImport : 0
    }))
    columnList.value = reset ? rows : [...columnList.value, ...rows]
    columnTotal.value = parseInt(dataObj.total) || 0
    columnLoading.value = false
  }).catch(() => {
    columnLoading.value = false
  })
}

function handleColumnQuery() {
  getColumnList(true)
}

function resetColumnQuery() {
  columnQueryParams.columnName = undefined
  columnQueryParams.columnComment = undefined
  handleColumnQuery()
}

function loadMoreColumn() {
  columnQueryParams.pageNum++
  getColumnList()
}

function closeColumnPanel() {
  columnPanelVisible.value = false
}

/** 字段面板关闭：刷新背后模型列表 */
function handleColumnPanelClosed() {
  columnList.value = []
  columnTotal.value = 0
  columnFormVisible.value = false
  getList(true)
}

/** 控件类型显示名称 */
function getComponentLabel(componentType) {
  if (!componentType) return ''
  const dict = (lc_component_to_mysql_type.value || []).find(item => item.label === componentType)
  return dict ? (dict.remark || componentType) : componentType
}

/** 可视化设计器提示（手机端不提供设计器） */
function showDesignerTip() {
  showConfirmDialog({
    title: '请在电脑上使用设计器配置',
    message: '可视化字段设计器仅在电脑端提供。\n电脑端路径：低代码平台 - 表单管理 - 选中模型 - 可视化字段维护。',
    showCancelButton: false,
    confirmButtonText: '我知道了'
  }).catch(() => {})
}

/* ===== 字段新增 / 修改 ===== */

/** 表单重置 */
function resetColumnForm() {
  columnForm.value = {
    id: undefined,
    columnName: undefined,
    columnComment: undefined,
    columnType: undefined,
    componentType: undefined,
    columnCategory: 'business',
    dateFormat: '',
    sortOrder: 0,
    isRequired: 0,
    isQuery: 0,
    isList: 1,
    isInsert: 1,
    isEdit: 1,
    isDetail: 1,
    isExport: 1,
    isImport: 1,
    isUnique: 0,
    selectLimit: 1,
    relate: undefined,
    relateType: undefined,
    minimum: undefined,
    maximum: undefined,
    minLength: undefined,
    maxLength: undefined,
    matchRegExp: undefined,
    isTree: 0,
    optionType: undefined,
    options: undefined,
    shortHint: undefined,
    tipText: undefined,
    remarkText: undefined,
    autoWrite: 0,
    autoWritePromptId: undefined
  }
  if (columnFormRef.value) {
    columnFormRef.value.resetValidation()
  }
}

/** 新增字段 */
function handleAddColumn() {
  resetColumnForm()
  columnForm.value.tableId = columnQueryParams.tableId
  columnTitle.value = '新增字段模型'
  columnFormVisible.value = true
}

/** 修改字段 */
function handleUpdateColumn(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到字段编号')
    return
  }
  resetColumnForm()
  getModelColumn(id).then(response => {
    const detail = response.data || {}
    columnForm.value = {
      ...detail,
      autoWrite: Number(detail.autoWrite) === 1 ? 1 : 0,
      isUnique: detail.isUnique != null ? detail.isUnique : 0,
      selectLimit: detail.selectLimit != null ? detail.selectLimit : 1,
      sortOrder: detail.sortOrder != null ? detail.sortOrder : 0
    }
    columnTitle.value = '修改字段名称'
    columnFormVisible.value = true
  }).catch(() => {
    showToast('字段数据加载失败')
  })
}

function handleComponentConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    columnForm.value.componentType = option.value
    handleComponentTypeChange(option.value)
  }
  componentPickerVisible.value = false
}

function onRelateTypeConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    columnForm.value.relateType = option.value
    if (option.value !== 'multi_module') {
      multiTableSelection.value = []
    }
  }
  relateTypePickerVisible.value = false
}

function getRelateTypeLabel(relateType) {
  const option = relateTypeOptions.find(item => item.value === relateType)
  return option ? option.text : ''
}

/** 自动根据控件类型填充 SQL 类型 */
function handleComponentTypeChange(val) {
  const dict = (lc_component_to_mysql_type.value || []).find(item => item.label === val)
  if (dict) {
    columnForm.value.columnType = dict.value
  }
  if (REMOTE_DATA_COMPONENTS.includes(val)) {
    if (!columnForm.value.optionType) {
      columnForm.value.optionType = 'text'
      if (columnForm.value.options == null) {
        columnForm.value.options = ''
      }
    }
    if (columnForm.value.optionType === 'text') {
      columnForm.value.columnType = 'VARCHAR(255)'
    }
  } else {
    columnForm.value.optionType = undefined
  }
  if (val === 'date-picker') {
    columnForm.value.dateFormat = 'YYYY-MM-DD'
  } else if (val === 'time-picker') {
    columnForm.value.dateFormat = 'HH:mm:ss'
  } else if (val === 'time-select') {
    columnForm.value.dateFormat = 'YYYY-MM-DD HH:mm:ss'
  }
}

/** 字段名称输入时自动生成物理名称 */
function handleCommentInput(value) {
  if (columnForm.value.id == null && value) {
    const initials = pinyin(value, { pattern: 'first', type: 'array' }).join('').toLowerCase()
    columnForm.value.columnName = initials.replace(/[^a-z0-9]/g, '')
  }
}

/** 左树显示切换：同一模块仅允许一个字段开启 */
function handleIsTreeChange() {
  if (columnForm.value.isTree === 1) {
    columnList.value.forEach(item => {
      if (item.id !== columnForm.value.id && item.isTree === 1) {
        item.isTree = 0
        if (columnPanelVisible.value) {
          updateModelColumn(item).catch(() => {})
        }
      }
    })
  }
}

/** 解析数据源类型：显式 optionType，空值默认为 text */
function resolveOptionType(field) {
  if (!field) return 'text'
  return field.optionType === 'remote' ? 'remote' : 'text'
}

/** 切换数据源类型（写入 optionType 并联动 SQL 类型） */
function handleOptionSourceChange(field, source) {
  field.optionType = source === 'text' ? 'text' : 'remote'
  if (source === 'text') {
    field.columnType = 'VARCHAR(255)'
    field.isTree = 0
    if (field.options == null) {
      field.options = ''
    }
  } else {
    const dict = (lc_component_to_mysql_type.value || []).find(item => item.label === field.componentType)
    field.columnType = dict ? dict.value : 'BIGINT'
  }
}

/** 分类节点配置：手机端仅提示电脑端路径 */
function handleEditCategory(field) {
  const tableName = currentModel.value && currentModel.value.tableName
  const categoryType = tableName && field.columnName ? `${tableName}_${field.columnName}` : ''
  if (!categoryType) {
    showToast('请先保存该字段配置')
    return
  }
  if (!field.id) {
    showToast('请先保存该字段配置，再到电脑端配置分类节点')
    return
  }
  showConfirmDialog({
    title: '请在电脑上配置分类节点',
    message: `类别标识：${categoryType}\n电脑端路径：低代码平台 - 表单管理 - 字段维护 - 分类配置。`,
    showCancelButton: false,
    confirmButtonText: '我知道了'
  }).catch(() => {})
}

/** 提交字段表单 */
function submitColumnForm() {
  columnFormRef.value.validate().then(() => {
    if (isAutoWriteComponent.value && Number(columnForm.value.autoWrite) === 1 && !columnForm.value.autoWritePromptId) {
      showToast('已启用自动编写，请在电脑端字段维护中生成提示词模板')
      return
    }
    if (REMOTE_DATA_COMPONENTS.includes(columnForm.value.componentType)) {
      columnForm.value.optionType = resolveOptionType(columnForm.value)
    }
    columnSaving.value = true
    const request = columnForm.value.id != null ? updateModelColumn(columnForm.value) : addModelColumn(columnForm.value)
    request.then(() => {
      showSuccessToast(columnForm.value.id != null ? '修改成功' : '新增成功')
      columnSaving.value = false
      columnFormVisible.value = false
    }).catch(() => {
      columnSaving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

function closeColumnForm() {
  columnFormVisible.value = false
}

/** 字段表单弹层关闭：重置并刷新背后字段列表 */
function handleColumnFormClosed() {
  resetColumnForm()
  columnSaving.value = false
  componentPickerVisible.value = false
  relateTypePickerVisible.value = false
  tableSelectVisible.value = false
  pendingTable.value = null
  multiTableSelection.value = []
  getColumnList(true)
}

/* ===== 关联模型选择 ===== */

/** 打开关联表选择弹窗 */
function handleSelectTable() {
  tableSelectVisible.value = true
  pendingTable.value = null
  multiTableSelection.value = []
  getTableSelectList(true)
}

/** 查询关联表列表（后端参数为 page/size，与模型列表页一致） */
function getTableSelectList(reset = false) {
  if (reset) {
    tableSelectQueryParams.pageNum = 1
  }
  tableLoading.value = true
  listModelTable({
    page: tableSelectQueryParams.pageNum,
    size: tableSelectQueryParams.pageSize,
    tableName: tableSelectQueryParams.tableName || undefined,
    tableComment: tableSelectQueryParams.tableComment || undefined
  }).then(response => {
    const dataObj = response.data || response
    const records = Array.isArray(dataObj.records) ? dataObj.records : []
    tableSelectList.value = reset ? records : [...tableSelectList.value, ...records]
    tableSelectTotal.value = Number(dataObj.total) || 0
    tableLoading.value = false
  }).catch(() => {
    tableLoading.value = false
  })
}

function handleTableQuery() {
  getTableSelectList(true)
}

function loadMoreTable() {
  tableSelectQueryParams.pageNum++
  getTableSelectList()
}

function isPendingTable(item) {
  return !!pendingTable.value && pendingTable.value.id === item.id
}

function isTableSelected(item) {
  return multiTableSelection.value.some(selected => selected.id === item.id)
}

/** 点击关联表：多模块多选，其他单选 */
function handleTableSelect(item) {
  if (isMultiModule.value) {
    toggleTableSelect(item)
  } else {
    pendingTable.value = item
  }
}

function toggleTableSelect(item) {
  const index = multiTableSelection.value.findIndex(selected => selected.id === item.id)
  if (index === -1) {
    multiTableSelection.value = [...multiTableSelection.value, item]
  } else {
    multiTableSelection.value = multiTableSelection.value.filter(selected => selected.id !== item.id)
  }
}

/** 确认选择关联模型 */
function submitTableSelection() {
  if (isMultiModule.value) {
    if (multiTableSelection.value.length === 0) {
      showToast('至少选择一个模块')
      return
    }
    columnForm.value.relate = multiTableSelection.value.map(item => item.tableName).join(',')
  } else {
    if (!pendingTable.value) {
      showToast('请选择关联模型')
      return
    }
    columnForm.value.relate = pendingTable.value.tableName
  }
  tableSelectVisible.value = false
  showSuccessToast('已选择关联模型')
}

function closeTableSelect() {
  tableSelectVisible.value = false
}

/* ===== 删除 ===== */

const deleteTargetName = computed(() => {
  const row = deleteTarget.value.row || {}
  if (deleteTarget.value.type === 'model') {
    return row.moduleName || row.tableName || ''
  }
  return row.columnComment || row.columnName || ''
})

const logicalDeleteDesc = computed(() => (deleteTarget.value.type === 'model'
  ? '仅将模块标记为已删除，保留数据库中的物理数据表及已有数据。'
  : '仅清除低代码配置，保留数据库中的物理字段和数据。'))

const physicalDeleteDesc = computed(() => (deleteTarget.value.type === 'model'
  ? '同时删除模块配置并在数据库中物理删掉数据表（DROP TABLE，不可恢复）。'
  : '同时删除配置以及数据库中的物理字段（不可恢复）。'))

function openDelete(row, type) {
  deleteTarget.value = { type, row }
  deleteType.value = 'logical'
  deletePopupVisible.value = true
}

function closeDeletePopup() {
  deletePopupVisible.value = false
}

function confirmDelete() {
  const { type, row } = deleteTarget.value
  if (!row || !row.id) {
    showToast('未获取到删除对象编号')
    return
  }
  const isPhysical = deleteType.value === 'physical'
  deleting.value = true
  const request = type === 'model' ? delModelTable(row.id, isPhysical) : delModelColumn(row.id, isPhysical)
  request.then(() => {
    showSuccessToast('删除成功')
    deleting.value = false
    deletePopupVisible.value = false
  }).catch(() => {
    deleting.value = false
  })
}

/** 删除弹层关闭：按对象类型刷新背后数据 */
function handleDeletePopupClosed() {
  const type = deleteTarget.value.type
  deleteTarget.value = { type: '', row: null }
  deleting.value = false
  if (type === 'model') {
    getList(true)
  } else if (type === 'column' && columnPanelVisible.value) {
    getColumnList(true)
  }
}

/* ===== 模型更多操作 ===== */

function openModelActions(model) {
  actionModel.value = model
  const actions = []
  if (checkPermi(['lowcode:column:query'])) {
    actions.push({ name: '可视化设计器', key: 'designer' })
  }
  if (checkPermi(['lowcode:design:list'])) {
    actions.push({ name: '动态页面管理', key: 'dynamicPage' })
  }
  if (checkPermi(['lowcode:model:remove'])) {
    actions.push({ name: '删除', key: 'delete', color: '#EF4444' })
  }
  actionSheetActions.value = actions
  actionSheetVisible.value = true
}

function handleActionSelect(action) {
  const model = actionModel.value
  if (!model) return
  if (action.key === 'designer') {
    showDesignerTip()
  } else if (action.key === 'dynamicPage') {
    router.push({ path: getAppPath('/lowcode/dynamicPage'), query: { modelId: model.id } })
  } else if (action.key === 'delete') {
    openDelete(model, 'model')
  }
}

/* ===== 弹层顶部下拉手势关闭 ===== */
const dragStartY = ref(0)

function startDrag(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDrag(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

onMounted(() => {
  getCategoryTree()
  getList(true)
})
</script>

<style lang="scss" scoped>
.model-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.header-action {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  min-width: 44px;
  min-height: 44px;
}

.page-body {
  padding: 12px;
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    gap: 10px;
    margin-top: 6px;
  }

  .search-btn {
    flex: 1;
    min-height: 44px;
    font-size: 14px;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 0 10px;

  .chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 36px;
    padding: 0 14px;
    border-radius: 18px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.model-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.model-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .card-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-line {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    margin-top: 8px;
    min-width: 0;
    font-size: 13px;

    .line-label {
      flex-shrink: 0;
      color: #94A3B8;
    }

    .line-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }

  .card-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 10px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }
  }

  .card-foot {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .op-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      min-height: 44px;
      padding: 0 14px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;
      font-weight: 600;

      &.danger {
        background: #FEF2F2;
        color: #EF4444;
      }
    }
  }
}

.mono {
  font-family: Consolas, Monaco, monospace;
  word-break: break-all;
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 弹层通用结构 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    color: #64748B;
  }
}

.panel-sub {
  flex-shrink: 0;
  padding: 8px 16px;
  background: #fff;
  font-size: 12px;
  color: #94A3B8;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 0;

  :deep(.van-field__body) {
    min-width: 0;
  }

  :deep(.van-field__control) {
    font-size: 14px;
  }

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}

.form-section-title {
  padding: 14px 16px 6px;
  font-size: 12px;
  color: #94A3B8;
  background: #F8FAFC;
}

.radio-group {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.auto-write-status {
  font-size: 12px;
  color: #16A34A;
  line-height: 1.6;
  word-break: break-all;

  &.warning {
    color: #D97706;
  }
}

/* 分类抽屉 */
.drawer-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 52px;
  padding: 0 12px;
  padding-top: env(safe-area-inset-top);
  background: #fff;
  flex-shrink: 0;

  h3 {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: center;
    min-width: 44px;
    min-height: 44px;
    color: #64748B;
  }
}

.drawer-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.tree-list {
  padding: 8px 0;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 12px;
  font-size: 14px;
  color: #334155;

  .tree-label {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &.active {
    background: #EFF6FF;
    color: #3B82F6;
    font-weight: 600;
  }
}

.drawer-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 14px;
  }
}

/* 流程列表 */
.flow-card {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;

  .flow-body {
    flex: 1;
    min-width: 0;
  }

  .flow-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
  }

  .flow-code {
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;
  }

  .flow-version {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }
}

/* 字段管理 */
.designer-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 0 12px 10px;
  padding: 10px 12px;
  background: #EFF6FF;
  border-radius: 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #3B82F6;
  flex-shrink: 0;
}

.column-search {
  margin: 0 12px 10px;
  padding: 6px 10px 10px;
  background: #fff;
  border-radius: 16px;
  flex-shrink: 0;

  .search-field {
    padding: 6px 0;
    background: transparent;
  }

  .search-actions {
    display: flex;
    gap: 10px;
    margin-top: 4px;
  }

  .search-btn {
    flex: 1;
    min-height: 44px;
    font-size: 14px;
  }
}

.column-card {
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .column-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    min-width: 0;

    .column-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .column-sub {
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;
  }

  .column-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      min-width: 0;
      word-break: break-all;
    }
  }

  .card-foot {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .op-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      min-height: 44px;
      padding: 0 14px;
      border-radius: 22px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;
      font-weight: 600;

      &.danger {
        background: #FEF2F2;
        color: #EF4444;
      }
    }
  }
}

/* 关联模型选择 */
.table-search {
  margin: 10px 12px;
  padding: 6px 10px 10px;
  background: #fff;
  border-radius: 16px;
  flex-shrink: 0;

  .search-field {
    padding: 6px 0;
    background: transparent;
  }

  .search-actions {
    display: flex;
    gap: 10px;
    margin-top: 4px;
  }

  .search-btn {
    flex: 1;
    min-height: 44px;
    font-size: 14px;
  }
}

.table-card {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid transparent;

  &.active {
    border-color: #BFDBFE;
    background: #F8FBFF;
  }

  .table-body {
    flex: 1;
    min-width: 0;
  }

  .table-name {
    font-size: 14px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .table-code {
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;
  }

  .table-picked {
    font-size: 18px;
    flex-shrink: 0;
  }
}

/* 删除方式 */
.delete-target {
  margin: 0 16px 12px;
  font-size: 14px;
  line-height: 1.6;
  color: #0F172A;
  word-break: break-all;
}

.delete-option {
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;

  .option-desc {
    margin: 6px 0 0;
    font-size: 12px;
    line-height: 1.6;
    color: #94A3B8;
    word-break: break-all;

    &.danger {
      color: #EF4444;
    }
  }
}
</style>
