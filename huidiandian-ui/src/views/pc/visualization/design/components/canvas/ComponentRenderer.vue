<template>
  <div
    class="component-wrapper"
    :class="{
      'is-selected': isSelected,
      'is-container': isContainer,
      'is-dragging': isSelfDragging,
      'drop-before': isDragOver && dropPosition === 'before',
      'drop-after': isDragOver && dropPosition === 'after'
    }"
    :style="wrapperStyle"
    :draggable="!isContainer && !store.previewMode"
    @dragstart.stop="handleSelfDragStart"
    @dragend.stop="handleSelfDragEnd"
    @click.stop="handleSelect"
    @dragover="handleDragOver"
    @dragleave="handleDragLeave"
    @drop="handleDrop"
  >
    <!-- 激活时的悬浮操作栏 -->
    <ComponentActions v-if="isSelected && !store.previewMode" :id="item.i || item.id" />

    <!-- 激活时右下角手柄：同时调宽度(栅格)与高度(行高) -->
    <div
      v-if="isSelected && !store.previewMode && !isFullWidth"
      class="resize-handle resize-handle--corner"
      title="拖拽：左右调栅格宽度，上下调组件高度"
      @mousedown.stop.prevent="(e) => handleResizeStart(e, 'both')"
    >
      <div class="resize-handle-icon" />
      <div v-if="isResizing && resizeMode === 'both'" class="resize-badge">
        {{ resizeTooltip }}
      </div>
    </div>

    <!-- 激活时底边手柄：仅上下拉伸高度（全宽组件也可用） -->
    <div
      v-if="isSelected && !store.previewMode"
      class="resize-handle resize-handle--bottom"
      title="上下拖拽调整组件高度"
      @mousedown.stop.prevent="(e) => handleResizeStart(e, 'vertical')"
    >
      <div class="resize-handle-bar" />
      <div v-if="isResizing && resizeMode === 'vertical'" class="resize-badge resize-badge--bottom">
        {{ resizeTooltip }}
      </div>
    </div>

    <!-- 容器类组件 -->
    <template v-if="item.displayType === 'canvas'">
      <CanvasContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CanvasContainer>
    </template>

    <template v-else-if="item.displayType === 'tabs'">
      <TabsContainer :item="item">
        <template #default="{ tabName }">
          <ComponentRenderer
            v-for="child in getTabChildren(tabName)"
            :key="child.i || child.id"
            :item="child"
          />
        </template>
      </TabsContainer>
    </template>

    <template v-else-if="item.displayType === 'cards'">
      <CardsContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CardsContainer>
    </template>

    <template v-else-if="item.displayType === 'collapse'">
      <CollapseContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CollapseContainer>
    </template>

    <!-- 输入型控件 -->
    <template v-else-if="['input', 'string', 'link'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '请输入'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="['textarea', 'text', 'clob'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input type="textarea" :rows="3" :placeholder="item.placeholder || '请输入详细内容'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="['input-number', 'number', 'int', 'float'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input-number :model-value="item.defaultValue || 0" :disabled="item.disabled === 1" style="width: 100%;" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'editor'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-editor-box">
          <div class="editor-mock-toolbar">
            <span class="tool-btn"><b>B</b></span>
            <span class="tool-btn"><i>I</i></span>
            <span class="tool-btn"><u>U</u></span>
            <span class="tool-btn">H1</span>
            <span class="tool-btn">列表</span>
            <span class="tool-btn">链接</span>
          </div>
          <div class="editor-mock-body">
            <p>{{ item.placeholder || '请输入富文本内容...' }}</p>
          </div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'remark'">
      <div class="mock-remark-field">
        <div class="remark-content">{{ item.defaultValue || item.placeholder || '这是一段业务说明提示文字' }}</div>
      </div>
    </template>

    <!-- 选择型控件 -->
    <template v-else-if="item.displayType === 'select'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-select :placeholder="item.placeholder || '请选择'" style="width: 100%;" :disabled="item.disabled === 1">
          <el-option
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'radio'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-radio-group :model-value="item.defaultValue || '1'" :disabled="item.disabled === 1">
          <el-radio
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.value"
          >{{ opt.label }}</el-radio>
        </el-radio-group>
      </el-form-item>
    </template>

    <template v-else-if="['checkbox', 'checkbox-group'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-checkbox-group :model-value="item.defaultValue || []" :disabled="item.disabled === 1">
          <el-checkbox
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.value"
          >{{ opt.label }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'cascader'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader
          :options="(item.optionsArray && item.optionsArray.length > 0) ? item.optionsArray : defaultCascaderOptions"
          :props="{
            value: item.props?.valueField || 'value',
            label: item.props?.labelField || 'label',
            children: item.props?.childrenField || 'children',
            emitPath: false,
            checkStrictly: item.props?.checkStrictly !== false
          }"
          :placeholder="item.placeholder || '请选择分类层级'"
          style="width: 100%;"
          :disabled="item.disabled === 1"
          clearable
          filterable
        />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'switch'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-switch :model-value="item.defaultValue !== false" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'rate'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-rate :model-value="item.defaultValue || 5" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'slider'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-slider :model-value="item.defaultValue || 50" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'color-picker'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-color-picker :model-value="item.defaultValue || '#409EFF'" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'transfer'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-transfer-box">
          <div class="transfer-panel"><span>待选列表 (3)</span></div>
          <div class="transfer-actions"><span>⇄</span></div>
          <div class="transfer-panel"><span>已选列表 (1)</span></div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="['date-picker', 'date'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-date-picker type="date" :placeholder="item.placeholder || '选择日期'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'datetime'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-date-picker type="datetime" :placeholder="item.placeholder || '选择日期时间'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'time-picker'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-time-picker :placeholder="item.placeholder || '选择时间'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'time-select'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-time-select :placeholder="item.placeholder || '选择固定时间点'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <!-- 文件与媒体 -->
    <template v-else-if="['upload', 'file', 'files'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-upload-file">
          <el-button type="primary" plain size="small"><el-icon><Upload /></el-icon> 上传文件</el-button>
          <span class="upload-tip">支持 doc, xls, pdf 等格式文件</span>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="['image-upload', 'img', 'imgs'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-image-upload">
          <div class="img-uploader-slot">
            <el-icon><Plus /></el-icon>
            <span>上传图片</span>
          </div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'audio'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-audio-box">
          <el-icon class="audio-icon"><Headset /></el-icon>
          <span class="audio-label">音频录制与上传控件 (mp3 / wav)</span>
          <el-button size="small" link type="primary">点击上传</el-button>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'video'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-video-box">
          <el-icon class="video-play-icon"><VideoPlay /></el-icon>
          <span class="video-tip">视频播放与上传控件 (mp4 / webm)</span>
        </div>
      </el-form-item>
    </template>

    <!-- 业务与关联组件 -->
    <template v-else-if="['input-relate', 'relate'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击选择关联数据'" readonly>
          <template #append><el-button><el-icon><Search /></el-icon> 选择</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'relate-user'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '请选择人员'" readonly>
          <template #prefix><el-icon><User /></el-icon></template>
          <template #append><el-button>选择用户</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'relate-dept'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader
          :options="sharedDeptOptions"
          :props="{
            value: 'id',
            label: 'label',
            children: 'children',
            emitPath: false,
            checkStrictly: item.props?.checkStrictly !== false
          }"
          :placeholder="item.placeholder || '请选择部门机构'"
          style="width: 100%;"
          :disabled="item.disabled === 1"
          clearable
          filterable
          @focus="loadSharedDeptTree"
        />
      </el-form-item>
    </template>

    <template v-else-if="['city-select', 'city'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader :placeholder="item.placeholder || '请选择省/市/区'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'map'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击在地图上选点定位'" readonly>
          <template #prefix><el-icon><MapLocation /></el-icon></template>
          <template #append><el-button><el-icon><Location /></el-icon> 地图定位</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'tree'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击选择分类树节点'" readonly>
          <template #append><el-button><el-icon><Search /></el-icon></el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'sign'">
      <el-form-item :label="item.nameDisplay">
        <div class="mock-sign-board">手写签名板区域</div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'autonumber'">
      <el-form-item :label="item.nameDisplay">
        <el-input value="AUTO-20261120-0001" disabled />
      </el-form-item>
    </template>



    <!-- 自定义循环体组件 (手写循环体 + 动态数据流) -->
    <template v-else-if="item.displayType === 'custom'">
      <div class="designer-custom-loop-card">
        <div class="custom-loop-top-bar">
          <div class="loop-title-wrap">
            <el-icon class="title-icon"><DataBoard /></el-icon>
            <span class="loop-title-text">{{ item.props?.title || item.nameDisplay || '自定义循环流' }}</span>
            <el-tag size="small" type="info" effect="plain">{{ item.props?.columns || 3 }} 列排布</el-tag>
          </div>
          <div class="loop-status-wrap">
            <el-tag v-if="item.props?.dataSourceMode === 'service' && item.props?.serviceCode" size="small" type="success" effect="plain">
              <el-icon><Connection /></el-icon>
              <span>数据服务: {{ item.props.serviceCode }}</span>
            </el-tag>
            <el-tag v-else size="small" type="warning" effect="plain">
              <span>Mock 数据: {{ getCustomLoopData(item).length }} 条</span>
            </el-tag>
          </div>
        </div>

        <!-- 循环网格渲染区 -->
        <div
          v-if="getCustomLoopData(item).length > 0 && item.props?.loopTemplate"
          class="custom-loop-grid-body"
          :style="{
            display: 'grid',
            gridTemplateColumns: 'repeat(' + (item.props?.columns || 3) + ', 1fr)',
            gap: (item.props?.gap || 12) + 'px'
          }"
        >
          <div
            v-for="(row, rIdx) in getCustomLoopData(item)"
            :key="rIdx"
            class="custom-loop-cell"
            v-html="renderCustomLoopHtml(item.props?.loopTemplate, row, rIdx)"
          />
        </div>

        <!-- 空态或模板缺省引导 -->
        <div v-else class="custom-loop-empty-tip">
          <el-icon :size="24" color="#94a3b8"><EditPen /></el-icon>
          <p>请在右侧属性面板手写循环体 HTML 模板并配置数据源</p>
        </div>
      </div>
    </template>
    <!-- 关键词标签 -->
    <template v-else-if="item.displayType === 'keywords'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-keywords-wrap">
          <el-tag
            v-for="(tag, tIdx) in (Array.isArray(item.defaultValue) ? item.defaultValue : ['研发', '重点', '协同'])"
            :key="tIdx"
            size="small"
            :type="item.props?.tagType || 'primary'"
            style="margin-right: 6px; margin-bottom: 4px;"
          >
            {{ tag }}
          </el-tag>
          <el-button size="small" class="button-new-tag">+ 新增标签</el-button>
        </div>
      </el-form-item>
    </template>

    <!-- 图形验证码 -->
    <template v-else-if="item.displayType === 'captcha'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div style="display: flex; gap: 8px; align-items: center;">
          <el-input :placeholder="item.placeholder || '请输入验证码'" readonly style="flex: 1;" />
          <div class="mock-captcha-box" title="点击刷新验证码">
            <span class="captcha-char">7</span>
            <span class="captcha-char">B</span>
            <span class="captcha-char">K</span>
            <span class="captcha-char">9</span>
          </div>
        </div>
      </el-form-item>
    </template>

    <!-- 进度条 -->
    <template v-else-if="item.displayType === 'progress'">
      <el-form-item :label="item.nameDisplay">
        <div style="width: 100%; padding: 6px 0;">
          <el-progress
            :percentage="item.defaultValue || 68"
            :stroke-width="item.props?.strokeWidth || 14"
            :status="item.props?.status === 'primary' ? '' : (item.props?.status || '')"
            :show-text="item.props?.showText !== false"
          />
        </div>
      </el-form-item>
    </template>

    <!-- 动态公式计算 -->
    <template v-else-if="item.displayType === 'formula'">
      <el-form-item :label="item.nameDisplay">
        <el-input :model-value="item.props?.expression || '公式计算结果'" readonly>
          <template #prepend><el-icon><Cpu /></el-icon> 动态公式</template>
        </el-input>
      </el-form-item>
    </template>

    <!-- 条码 / 二维码 -->
    <template v-else-if="item.displayType === 'qrcode'">
      <div class="mock-qrcode-card">
        <div class="qrcode-title">{{ item.nameDisplay }}</div>
        <div class="qrcode-body">
          <div v-if="item.props?.codeType === 'barcode'" class="mock-barcode-svg">
            <div class="barcode-lines"></div>
            <div class="barcode-text">{{ item.props?.value || 'SYS-SN-20261125' }}</div>
          </div>
          <div v-else class="mock-qrcode-matrix">
            <div class="qr-pattern">
              <div class="qr-eye tl"></div>
              <div class="qr-eye tr"></div>
              <div class="qr-eye bl"></div>
              <div class="qr-dots"></div>
            </div>
            <div class="qrcode-text">{{ item.props?.value || 'SYS-SN-20261125' }}</div>
          </div>
        </div>
      </div>
    </template>

    <!-- 导航菜单 -->
    <template v-else-if="item.displayType === 'menu'">
      <div class="designer-menu-card">
        <el-menu :mode="item.props?.mode || 'horizontal'" default-active="1" class="designer-el-menu">
          <el-menu-item
            v-for="m in (item.props?.menuItems || [{ label: '综合大屏', index: '1' }, { label: '业务大厅', index: '2' }, { label: '审批中心', index: '3' }, { label: '统计报表', index: '4' }])"
            :key="m.index"
            :index="m.index"
          >
            {{ m.label }}
          </el-menu-item>
        </el-menu>
      </div>
    </template>

    <!-- 走马灯轮播 -->
    <template v-else-if="item.displayType === 'carousel'">
      <div class="designer-carousel-card">
        <el-carousel :height="(item.props?.height || 180) + 'px'" :interval="item.props?.interval || 3500">
          <el-carousel-item v-for="cIdx in 3" :key="cIdx">
            <div class="mock-carousel-slide" :class="'slide-' + cIdx">
              <div class="slide-content">
                <h4>可视化运营焦点图 0{{ cIdx }}</h4>
                <p>实时态势感知与全要素协同看板展示</p>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </div>
    </template>

    <!-- 图片展板 -->
    <template v-else-if="item.displayType === 'img2'">
      <div class="designer-image-card" :style="{ height: '100%' }">
        <img
          :src="item.props?.src || 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=500&auto=format&fit=crop&q=60'"
          :style="{ objectFit: item.props?.fit || 'cover', width: '100%', height: '100%', minHeight: '120px', borderRadius: '6px' }"
          :alt="item.props?.alt || '图片展示'"
        />
      </div>
    </template>

    <!-- 步骤条 -->
    <template v-else-if="item.displayType === 'steps'">
      <div class="designer-steps-card">
        <el-steps :active="item.props?.active || 1" :finish-status="item.props?.finishStatus || 'success'" simple>
          <el-step
            v-for="(st, sIdx) in (item.props?.steps || [{ title: '填写申请' }, { title: '部门审核' }, { title: '办结归档' }])"
            :key="sIdx"
            :title="st.title"
            :description="st.desc"
          />
        </el-steps>
      </div>
    </template>

    <!-- 时间线 -->
    <template v-else-if="item.displayType === 'timeline'">
      <div class="designer-timeline-card">
        <div class="timeline-header">{{ item.nameDisplay }}</div>
        <el-timeline :reverse="item.props?.reverse">
          <el-timeline-item
            v-for="(act, aIdx) in (item.props?.activities || [{ timestamp: '10:00', content: '创建工单申请', type: 'primary' }, { timestamp: '11:30', content: '主管审核通过', type: 'success' }])"
            :key="aIdx"
            :timestamp="act.timestamp"
            :type="act.type || 'primary'"
            size="large"
          >
            {{ act.content }}
          </el-timeline-item>
        </el-timeline>
      </div>
    </template>

    <!-- 面包屑导航 -->
    <template v-else-if="item.displayType === 'breadcrumb'">
      <div class="designer-breadcrumb-bar">
        <el-breadcrumb :separator="item.props?.separator || '/'">
          <el-breadcrumb-item v-for="(b, bIdx) in (item.props?.items || ['首页', '运营看板', '实时态势'])" :key="bIdx">
            {{ b }}
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>
    </template>

    <!-- 徽标标记 -->
    <template v-else-if="item.displayType === 'badge'">
      <div class="designer-badge-card">
        <el-badge :value="item.props?.value || 12" :max="item.props?.max || 99" :type="item.props?.type || 'danger'" :is-dot="item.props?.isDot">
          <el-button type="primary" plain>{{ item.props?.text || item.nameDisplay }}</el-button>
        </el-badge>
      </div>
    </template>

    <!-- 搜索框 -->
    <template v-else-if="item.displayType === 'searchInput'">
      <div class="designer-search-input-wrap">
        <el-input :placeholder="item.props?.placeholder || '全站综合检索...'" class="search-input-mock">
          <template #append>
            <el-button type="primary"><el-icon><Search /></el-icon> {{ item.props?.buttonText || '搜索' }}</el-button>
          </template>
        </el-input>
      </div>
    </template>

    <!-- Iframe 网页 -->
    <template v-else-if="item.displayType === 'iframe'">
      <div class="designer-iframe-wrapper">
        <div class="iframe-bar">
          <el-icon><Monitor /></el-icon>
          <span class="iframe-url">{{ item.props?.src || 'https://external-report.local' }}</span>
        </div>
        <div class="mock-iframe-body" :style="{ height: (item.props?.height || 220) + 'px' }">
          <el-icon :size="36" color="#94a3b8"><Platform /></el-icon>
          <p>外部系统网页内嵌预览：{{ item.props?.src || '暂无外部链接' }}</p>
        </div>
      </div>
    </template>

    <!-- 模态弹窗触发卡片 -->
    <template v-else-if="item.displayType === 'dialog'">
      <div class="designer-dialog-trigger-card">
        <el-button type="primary" plain>
          <el-icon><ChatSquare /></el-icon>
          {{ item.props?.buttonText || '弹出详情模态框' }}
        </el-button>
        <span class="dialog-mock-hint">[{{ item.props?.title || '弹窗容器' }}]</span>
      </div>
    </template>

    <!-- 电话呼叫与快捷短信 -->
    <template v-else-if="item.displayType === 'phone'">
      <div class="designer-quick-action-card">
        <el-button type="success" plain round>
          <el-icon><Phone /></el-icon>
          {{ item.props?.text || '拨打服务热线' }} ({{ item.props?.phoneNumber || '400-888-9999' }})
        </el-button>
      </div>
    </template>
    <template v-else-if="item.displayType === 'sms'">
      <div class="designer-quick-action-card">
        <el-button type="warning" plain round>
          <el-icon><Message /></el-icon>
          {{ item.props?.text || '发送通知短信' }}
        </el-button>
      </div>
    </template>

    <!-- 门户公共顶部与页脚 -->
    <template v-else-if="item.displayType === 'theader'">
      <div class="designer-portal-header">
        <div class="portal-brand">
          <el-icon :size="20"><Platform /></el-icon>
          <span class="brand-text">{{ item.props?.logoText || '数字化协同运营门户' }}</span>
        </div>
        <div class="portal-nav-items">
          <span class="nav-item active">首页</span>
          <span class="nav-item">办事大厅</span>
          <span class="nav-item">政策动态</span>
          <span class="nav-item">帮助中心</span>
        </div>
        <div class="portal-user-slot">
          <el-avatar :size="28" icon="UserFilled" />
          <span>用户中心</span>
        </div>
      </div>
    </template>
    <template v-else-if="item.displayType === 'tfooter'">
      <div class="designer-portal-footer">
        <div class="footer-links">
          <span>关于我们</span> | <span>服务条款</span> | <span>隐私政策</span> | <span>联系客服</span>
        </div>
        <div class="footer-copy">
          {{ item.props?.copyright || '© 2026 数字化运营协同平台 版权所有' }}
        </div>
      </div>
    </template>

    <!-- 内嵌登录注册卡 -->
    <template v-else-if="item.displayType === 'loginAndRegister'">
      <div class="designer-login-card">
        <div class="login-card-title">{{ item.props?.title || '用户登录' }}</div>
        <div class="login-card-form">
          <el-input placeholder="请输入账号 / 手机号" readonly style="margin-bottom: 8px;" />
          <el-input placeholder="请输入登录密码" type="password" readonly style="margin-bottom: 12px;" />
          <el-button type="primary" style="width: 100%;">立 即 登 录</el-button>
        </div>
      </div>
    </template>

    <!-- 工作流进度 -->
    <template v-else-if="item.displayType === 'audit'">
      <div class="designer-audit-card">
        <div class="audit-header">
          <span class="audit-title">审批流转进展</span>
          <el-tag size="small" type="warning" effect="plain">审批中</el-tag>
        </div>
        <div class="audit-steps">
          <div class="step-node done"><span class="dot">✓</span> 提交申请</div>
          <div class="step-line active"></div>
          <div class="step-node active"><span class="dot">2</span> 部门主管审核</div>
          <div class="step-line"></div>
          <div class="step-node pending"><span class="dot">3</span> 分管领导签发</div>
          <div class="step-line"></div>
          <div class="step-node pending"><span class="dot">4</span> 办结归档</div>
        </div>
      </div>
    </template>

    <!-- 审核待办列表 -->
    <template v-else-if="item.displayType === 'task'">
      <div class="designer-task-card">
        <div class="task-header">
          <div class="task-title-wrap"><el-icon><Finished /></el-icon> <span>{{ item.props?.title || '待办审批任务' }}</span></div>
          <el-tag size="small" type="danger" round>3 条待办</el-tag>
        </div>
        <div class="task-mock-list">
          <div class="task-item">
            <div class="task-main"><span class="task-badge">紧急</span> [采购审批] IT设备采购申请</div>
            <div class="task-time">10分钟前</div>
          </div>
          <div class="task-item">
            <div class="task-main"><span class="task-badge normal">一般</span> [请假申请] 年假5天审批</div>
            <div class="task-time">1小时前</div>
          </div>
        </div>
      </div>
    </template>

    <!-- 业务规则卡 -->
    <template v-else-if="item.displayType === 'rule'">
      <div class="designer-rule-card">
        <div class="rule-header"><el-icon><Check /></el-icon> {{ item.nameDisplay }}</div>
        <div class="rule-content">
          <code>{{ item.props?.ruleName || '表单校验与联动规则: 校验通过' }}</code>
        </div>
      </div>
    </template>

    <!-- 空间资源网格 -->
    <template v-else-if="item.displayType === 'spaceResource'">
      <div class="designer-resource-card">
        <div class="resource-header">
          <span>{{ item.props?.title || '空间网格资源占用视图' }}</span>
          <div class="legend-tags">
            <span class="tag-occupied">已占用 (8)</span>
            <span class="tag-free">空闲 (16)</span>
          </div>
        </div>
        <div class="space-grid-demo">
          <div v-for="n in 12" :key="n" class="space-cell" :class="{ occupied: n % 3 === 0 }">
            工位 A-{{ n }}
          </div>
        </div>
      </div>
    </template>

    <!-- 时间资源排程 -->
    <template v-else-if="item.displayType === 'timeResource'">
      <div class="designer-resource-card">
        <div class="resource-header">
          <span>{{ item.props?.title || '日程排期时间甘特图' }}</span>
          <el-tag size="small" type="info">今日排程</el-tag>
        </div>
        <div class="time-schedule-demo">
          <div class="time-axis">
            <span>09:00</span><span>11:00</span><span>13:00</span><span>15:00</span><span>17:00</span>
          </div>
          <div class="time-track">
            <div class="time-block block-1">项目周例会 (9:30-11:00)</div>
            <div class="time-block block-2">客户方案评审 (14:00-16:00)</div>
          </div>
        </div>
      </div>
    </template>
    <!-- 展示与辅助类 -->
    <template v-else-if="item.displayType === 'buttons'">
      <div
        class="widget-btn-row"
        :style="{
          display: 'flex',
          justifyContent: item.props?.align || 'flex-start',
          gap: item.props?.gap || '10px',
          flexWrap: 'wrap',
          alignItems: 'center'
        }"
      >
        <template v-if="item.props?.btnList && item.props.btnList.length > 0">
          <el-button
            v-for="(btn, bIdx) in item.props.btnList"
            :key="btn.id || bIdx"
            :type="btn.type === 'default' ? '' : btn.type"
            :plain="btn.plain"
            :round="btn.round"
          >
            <el-icon v-if="btn.icon" style="margin-right: 4px;">
              <component :is="resolveIcon(btn.icon)" />
            </el-icon>
            {{ btn.text || '按钮' }}
          </el-button>
        </template>
        <template v-else>
          <el-button :type="item.props?.type || 'primary'" :plain="item.props?.plain" :round="item.props?.round">
            {{ item.props?.text || '查询' }}
          </el-button>
          <el-button>重置</el-button>
        </template>
      </div>
    </template>

    <template v-else-if="item.displayType === 'divider'">
      <el-divider content-position="left">{{ item.nameDisplay }}</el-divider>
    </template>

    <template v-else-if="item.displayType === 'alert'">
      <el-alert :title="item.props?.title || '提示信息'" :type="item.props?.type || 'info'" show-icon />
    </template>

    <template v-else-if="item.displayType === 'matrix'">
      <div class="mock-stat-card" :style="getMatrixCardStyle(item)">
        <div class="stat-title" :style="{ color: item.props?.titleColor || '#475569' }">
          {{ item.props?.title || '指标数据' }}
        </div>
        <div class="stat-value" :style="{ color: item.props?.color || '#1d4ed8' }">
          <span>{{ item.props?.value || 8888 }}</span>
          <span v-if="item.props?.suffix" class="stat-suffix">{{ item.props.suffix }}</span>
        </div>
      </div>
    </template>

    <!-- 图表类 (支持绑定数据服务动态实时呈现，或优雅演示数据) -->
    <template v-else-if="['barchart', 'linechart', 'piechart', 'radarchart', 'radar', 'scatterchart', 'scatter'].includes(item.displayType)">
      <DesignerChartRenderer :item="item" />
    </template>

    <!-- 数据列表（多样式 + 数据服务） -->
    <template v-else-if="item.displayType === 'datalist'">
      <DesignerDataListRenderer :item="item" />
    </template>

    <!-- 图谱与图分析类 (AntV G6 / L7 / S2) -->
    <template v-else-if="['orgtree', 'datalineage', 'relationgraph', 'sankey', 'fishbone', 'radialtree', 'clustergraph', 'pipeline', 'flylinemap', 'heatmap', 'pivotsheet'].includes(item.displayType)">
      <DesignerGraphRenderer :item="item" />
    </template>

    <!-- 兜底通用控件 -->
    <template v-else>
      <el-form-item :label="item.nameDisplay">
        <el-input :placeholder="item.placeholder || '通用控件'" />
      </el-form-item>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { ComponentItem } from '../../types/designer'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import ComponentActions from './ComponentActions.vue'
import CanvasContainer from './containers/CanvasContainer.vue'
import TabsContainer from './containers/TabsContainer.vue'
import CardsContainer from './containers/CardsContainer.vue'
import CollapseContainer from './containers/CollapseContainer.vue'
import DesignerChartRenderer from './DesignerChartRenderer.vue'
import DesignerDataListRenderer from './DesignerDataListRenderer.vue'
import DesignerGraphRenderer from './DesignerGraphRenderer.vue'
import {
  Box,
  Calendar,
  ChatSquare,
  Check,
  Compass,
  Cpu,
  EditPen,
  Film,
  Finished,
  Fold,
  FolderOpened,
  FullScreen,
  Headset,
  Key,
  Location,
  Lock,
  MagicStick,
  MapLocation,
  Message,
  Monitor,
  Odometer,
  OfficeBuilding,
  Phone,
  PictureRounded,
  PieChart,
  Platform,
  Plus,
  Search,
  Stamp,
  Ticket,
  Upload,
  User,
  UserFilled,
  VideoPlay
} from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { deptTreeSelect } from '@/api/system/user'

const sharedDeptOptions = ref<any[]>([])
let deptLoaded = false

const defaultCascaderOptions = [
  {
    value: 'cat_tech',
    label: '专业技术类',
    children: [
      { value: 'cat_front', label: '前端架构与工程化' },
      { value: 'cat_back', label: '微服务与分布式高可用' },
      { value: 'cat_data', label: '大数据与AI智能算法' }
    ]
  },
  {
    value: 'cat_mgmt',
    label: '管理干部类',
    children: [
      { value: 'cat_leader', label: '战略领导力' },
      { value: 'cat_proj', label: '敏捷项目实战' }
    ]
  }
]

function loadSharedDeptTree() {
  if (deptLoaded && sharedDeptOptions.value.length > 0) return
  deptLoaded = true
  deptTreeSelect().then((res: any) => {
    sharedDeptOptions.value = res.data || []
  }).catch((e: any) => {
    console.error('加载部门树失败:', e)
  })
}

// 初始化时如果包含部门组件则自动预加载
loadSharedDeptTree()

function resolveIcon(name?: string) {
  if (!name) return null
  return (ElementPlusIconsVue as any)[name] || null
}

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

const isSelected = computed(() => {
  const compId = props.item?.i || props.item?.id
  if (!store.selectedId || !compId) return false
  return store.selectedId === compId
})
const isContainer = computed(() => ['canvas', 'tabs', 'cards', 'collapse'].includes(props.item.displayType))
const fullWidthTypes = ['alert', 'divider', 'canvas', 'collapse', 'tabs']
const isFullWidth = computed(() => fullWidthTypes.includes(props.item?.displayType))

/** 设计态行高单位（px），与 item.h 相乘得到组件最小高度 */
const ROW_HEIGHT_PX = 40
const MIN_H = 2
const MAX_H = 40

const isResizing = ref(false)
const resizeMode = ref<'both' | 'vertical' | 'horizontal'>('both')
const resizeTooltip = ref('')

function syncInnerHeightFromRows(rows: number) {
  // 图表 / 数据列表等用 props.height 控制内部区域时，同步预览高度
  if (!props.item.props || typeof props.item.props !== 'object') return
  const dt = (props.item.displayType || '').toLowerCase()
  if (['barchart', 'linechart', 'piechart', 'datalist', 'orgtree', 'datalineage', 'relationgraph', 'sankey', 'fishbone', 'radialtree', 'clustergraph', 'pipeline', 'flylinemap', 'heatmap', 'pivotsheet'].includes(dt)) {
    props.item.props.height = Math.max(120, rows * ROW_HEIGHT_PX)
  }
}

function handleResizeStart(e: MouseEvent, mode: 'both' | 'vertical' | 'horizontal' = 'both') {
  if (store.previewMode) return
  if (mode !== 'vertical' && isFullWidth.value) return

  isResizing.value = true
  resizeMode.value = mode
  const startX = e.clientX
  const startY = e.clientY
  const startSpan = Number(props.item?.span ?? props.item?.w) || 12
  const startH = Math.max(MIN_H, Number(props.item?.h) || 4)

  const gridEl = (e.currentTarget as HTMLElement)?.closest('.canvas-flow-grid') as HTMLElement
  const containerWidth = gridEl ? gridEl.clientWidth : 1100
  const colWidth = containerWidth / 24

  document.body.style.cursor = mode === 'vertical' ? 'ns-resize' : (mode === 'horizontal' ? 'ew-resize' : 'nwse-resize')
  document.body.style.userSelect = 'none'

  const onMouseMove = (moveEvent: MouseEvent) => {
    const tips: string[] = []

    if (mode === 'both' || mode === 'horizontal') {
      const deltaX = moveEvent.clientX - startX
      const deltaSpan = Math.round(deltaX / colWidth)
      const newSpan = Math.min(24, Math.max(4, startSpan + deltaSpan))
      if (newSpan !== props.item.span) {
        props.item.span = newSpan
        props.item.w = newSpan
      }
      tips.push(`${newSpan}/24 宽`)
    }

    if (mode === 'both' || mode === 'vertical') {
      const deltaY = moveEvent.clientY - startY
      const deltaH = Math.round(deltaY / ROW_HEIGHT_PX)
      const newH = Math.min(MAX_H, Math.max(MIN_H, startH + deltaH))
      if (newH !== props.item.h) {
        props.item.h = newH
        syncInnerHeightFromRows(newH)
      }
      tips.push(`${newH} 行高 (${newH * ROW_HEIGHT_PX}px)`)
    }

    resizeTooltip.value = tips.join(' · ')
  }

  const onMouseUp = () => {
    isResizing.value = false
    resizeTooltip.value = ''
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    window.removeEventListener('mousemove', onMouseMove)
    window.removeEventListener('mouseup', onMouseUp)
    store.recordHistory()
  }

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
}

const isDragOver = ref(false)
const isSelfDragging = ref(false)
const dropPosition = ref<'before' | 'after' | 'inside'>('before')

function handleSelfDragStart(event: DragEvent) {
  if (isContainer.value || store.previewMode) return
  isSelfDragging.value = true
  if (event.dataTransfer) {
    const payload = JSON.stringify({
      isMove: true,
      sourceId: props.item.i || props.item.id
    })
    event.dataTransfer.setData('application/json', payload)
    event.dataTransfer.setData('text/plain', payload)
    event.dataTransfer.effectAllowed = 'all'
  }
}

function handleSelfDragEnd() {
  isSelfDragging.value = false
}

function handleDragOver(event: DragEvent) {
  event.preventDefault()
  if (event.dataTransfer) {
    event.dataTransfer.dropEffect = 'move'
  }
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  const offsetY = event.clientY - rect.top

  if (isContainer.value) {
    // 容器组件：边缘 12px 判定为同级外部插入，中间广大区域判定为容器内部放入
    if (offsetY <= 12) {
      dropPosition.value = 'before'
      isDragOver.value = true
    } else if (offsetY >= rect.height - 12) {
      dropPosition.value = 'after'
      isDragOver.value = true
    } else {
      dropPosition.value = 'inside'
      isDragOver.value = false
    }
  } else {
    const midY = rect.top + rect.height / 2
    dropPosition.value = event.clientY < midY ? 'before' : 'after'
    isDragOver.value = true
  }
}

function handleDragLeave() {
  isDragOver.value = false
}

function handleDrop(event: DragEvent) {
  const currentDropPos = dropPosition.value
  isDragOver.value = false
  const json = event.dataTransfer?.getData('application/json') || event.dataTransfer?.getData('text/plain')
  if (!json) return

  const targetId = props.item.i || props.item.id
  try {
    const data = JSON.parse(json)
    if (isContainer.value && currentDropPos === 'inside') {
      // 放入容器内部
      if (data.isMove && data.sourceId) {
        store.moveToContainer(data.sourceId, targetId)
      } else {
        store.addComponent(data, targetId)
      }
    } else {
      // 同级前后插入
      const pos = currentDropPos === 'after' ? 'after' : 'before'
      if (data.isMove && data.sourceId) {
        store.moveComponent(data.sourceId, targetId, pos)
      } else {
        store.insertComponent(data, targetId, pos)
      }
    }
  } catch (e) {
    console.error('组件拖放处理失败:', e)
  }
}

function getMatrixCardStyle(item: ComponentItem) {
  const bg = item.props?.bgColor || item.style?.['background-color'] || ''
  const br = item.style?.['border-radius'] || '8px'
  const bs = item.style?.['box-shadow'] || '0 1px 4px rgba(0,0,0,0.05)'
  const styleObj: Record<string, string> = {
    borderRadius: br,
    boxShadow: bs
  }
  if (bg) {
    styleObj.background = bg
  }
  return styleObj
}

const wrapperStyle = computed(() => {
  let rawH = Number(props.item?.h)
  if (!rawH || isNaN(rawH) || rawH < MIN_H) {
    rawH = 4
  }
  const safeH = Math.min(MAX_H, Math.max(MIN_H, Math.round(rawH)))
  const minHeight = `${safeH * ROW_HEIGHT_PX}px`

  if (isFullWidth.value) {
    return {
      width: 'calc(100% - 8px)',
      flex: '0 0 calc(100% - 8px)',
      alignSelf: 'flex-start',
      minHeight
    }
  }
  let raw = Number(props.item?.span ?? props.item?.w)
  if (!raw || isNaN(raw) || raw < 4) {
    raw = 12
  }
  const w = Math.min(24, Math.max(4, Math.round(raw)))
  const spanPercent = (w / 24) * 100
  return {
    width: `calc(${spanPercent}% - 8px)`,
    flex: `0 0 calc(${spanPercent}% - 8px)`,
    alignSelf: 'flex-start',
    minHeight
  }
})

function handleSelect() {
  const targetId = props.item.i || props.item.id
  if (targetId) {
    store.selectComponent(targetId)
  }
}

function getTabChildren(tabName: string) {
  if (!props.item.tabs) return []
  const target = props.item.tabs.find(t => t.name === tabName)
  return target?.children || []
}

// 自定义循环体数据与微模板安全渲染
function getCustomLoopData(compItem: ComponentItem): any[] {
  if (compItem.props?.dataSourceMode === 'service' && compItem.props?.serviceCode) {
    // 若后续挂接动态数据服务，可取已注入的数据缓存；未绑定时降级使用 Mock 数据
  }
  const raw = compItem.props?.mockDataJson
  if (!raw) return []
  try {
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(parsed) ? parsed : [parsed]
  } catch (e) {
    return [
      { title: '示例数据一', status: '进行中', description: '这是第一条循环示例内容', author: '管理员', date: '2026-11-20' },
      { title: '示例数据二', status: '已完成', description: '这是第二条循环示例内容', author: '审核员', date: '2026-11-22' }
    ]
  }
}

function renderCustomLoopHtml(templateStr?: string, row?: any, index: number = 0): string {
  if (!templateStr) return ''
  const safeRow = row || {}
  
  // 1. 替换 {{ index + 1 }} 与 {{ index }}
  let res = templateStr.replace(/\{\{\s*index\s*\+\s*1\s*\}\}/g, String(index + 1))
  res = res.replace(/\{\{\s*index\s*\}\}/g, String(index))
  
  // 2. 替换 {{ item.field }} 以及带有默认值的表达式
  res = res.replace(/\{\{\s*item\.([a-zA-Z0-9_]+)(?:\s*\|\|\s*['"]([^'"]*)['"])?\s*\}\}/g, (match, field, defaultVal) => {
    const val = safeRow[field]
    if (val !== undefined && val !== null && val !== '') {
      return String(val)
    }
    return defaultVal !== undefined ? defaultVal : ''
  })
  
  // 3. 兼容替换 {0}, {1} 索引占位符
  res = res.replace(/\{(\d+)\}/g, (match, idx) => {
    const keys = Object.keys(safeRow)
    const val = safeRow[keys[Number(idx)]]
    return val !== undefined ? String(val) : match
  })

  return res
}
</script>

<style scoped>
.component-wrapper {
  position: relative;
  box-sizing: border-box;
  padding: 8px;
  background-color: transparent;
  border: 1px dashed transparent;
  border-radius: 4px;
  transition: all 0.15s ease;
  cursor: default;
  flex: 0 0 auto;
  align-self: flex-start;
}
.component-wrapper:not(.is-container) {
  cursor: grab;
}
.component-wrapper.is-dragging {
  opacity: 0.45;
  border: 1px dashed #3b82f6;
}
.component-wrapper:hover {
  border-color: #93c5fd;
  background-color: rgba(239, 246, 255, 0.4);
}
.component-wrapper.is-selected {
  border-color: #3b82f6 !important;
  border-style: solid !important;
  background-color: rgba(239, 246, 255, 0.6);
  box-shadow: 0 0 0 1px #3b82f6;
}
.component-wrapper.drop-before::before {
  content: '';
  position: absolute;
  top: -3px;
  left: 0;
  right: 0;
  height: 4px;
  background-color: #2563eb;
  border-radius: 2px;
  z-index: 100;
  box-shadow: 0 0 8px rgba(37, 99, 235, 0.8);
  pointer-events: none;
}
.component-wrapper.drop-after::after {
  content: '';
  position: absolute;
  bottom: -3px;
  left: 0;
  right: 0;
  height: 4px;
  background-color: #2563eb;
  border-radius: 2px;
  z-index: 100;
  box-shadow: 0 0 8px rgba(37, 99, 235, 0.8);
  pointer-events: none;
}
.mock-sign-board {
  height: 80px;
  background-color: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 12px;
}
.mock-editor-box {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background-color: #ffffff;
  overflow: hidden;
}
.editor-mock-toolbar {
  display: flex;
  gap: 8px;
  padding: 6px 10px;
  background-color: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
}
.tool-btn {
  font-size: 12px;
  color: #64748b;
  padding: 2px 6px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 3px;
  cursor: default;
}
.editor-mock-body {
  min-height: 80px;
  padding: 8px 10px;
  color: #94a3b8;
  font-size: 13px;
}
.mock-remark-field {
  border-left: 3px solid #409eff;
  background-color: #ecf5ff;
  padding: 8px 12px;
  border-radius: 0 4px 4px 0;
  margin: 4px 0 12px 0;
}
.remark-content {
  color: #409eff;
  font-size: 13px;
  line-height: 1.5;
}
.mock-transfer-box {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
.transfer-panel {
  flex: 1;
  height: 90px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
}
.transfer-actions {
  font-size: 18px;
  color: #409eff;
  font-weight: bold;
}
.mock-upload-file {
  display: flex;
  align-items: center;
  gap: 12px;
}
.upload-tip {
  font-size: 12px;
  color: #94a3b8;
}
.mock-image-upload {
  display: flex;
  gap: 8px;
}
.img-uploader-slot {
  width: 78px;
  height: 78px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #8c939d;
  font-size: 12px;
  gap: 4px;
  background-color: #fafafa;
}
.mock-audio-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 6px;
}
.audio-icon {
  font-size: 20px;
  color: #16a34a;
}
.audio-label {
  flex: 1;
  font-size: 12px;
  color: #15803d;
}
.mock-video-box {
  height: 100px;
  background-color: #0f172a;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  gap: 6px;
}
.video-play-icon {
  font-size: 28px;
  color: #ffffff;
}
.video-tip {
  font-size: 12px;
  color: #cbd5e1;
}
.mock-stat-card {
  padding: 12px;
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  border-radius: 6px;
  text-align: center;
}
.stat-title {
  font-size: 12px;
  color: #475569;
}
.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: #1d4ed8;
  margin-top: 4px;
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
}
.stat-suffix {
  font-size: 13px;
  font-weight: normal;
  color: #64748b;
}
.mock-chart-container {
  height: 180px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  display: flex;
  flex-direction: column;
}
.chart-header {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}
.chart-mock-body {
  flex: 1;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 12px;
  gap: 6px;
}
.chart-icon {
  font-size: 28px;
  color: #60a5fa;
}
.widget-btn-row {
  display: flex;
  gap: 8px;
}
/* 拖拽拉伸手柄 */
.resize-handle {
  position: absolute;
  z-index: 60;
  background-color: #3b82f6;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.25);
  transition: transform 0.15s ease, background-color 0.15s ease;
}
.resize-handle:hover,
.resize-handle:active {
  background-color: #1d4ed8;
}
.resize-handle--corner {
  right: -2px;
  bottom: -2px;
  width: 16px;
  height: 16px;
  cursor: nwse-resize;
  border-radius: 4px 0 4px 0;
}
.resize-handle--corner:hover,
.resize-handle--corner:active {
  transform: scale(1.15);
}
.resize-handle--bottom {
  left: 50%;
  bottom: -5px;
  transform: translateX(-50%);
  width: 36px;
  height: 10px;
  cursor: ns-resize;
  border-radius: 6px;
}
.resize-handle--bottom:hover,
.resize-handle--bottom:active {
  transform: translateX(-50%) scale(1.08);
}
.resize-handle-icon {
  width: 6px;
  height: 6px;
  border-right: 2px solid #ffffff;
  border-bottom: 2px solid #ffffff;
}
.resize-handle-bar {
  width: 16px;
  height: 2px;
  border-radius: 1px;
  background: #ffffff;
}
.resize-badge {
  position: absolute;
  bottom: 22px;
  right: 0;
  background: #1e293b;
  color: #ffffff;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 4px;
  white-space: nowrap;
  pointer-events: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
  z-index: 70;
}
.resize-badge--bottom {
  right: auto;
  left: 50%;
  transform: translateX(-50%);
}

/* 增补可视化组件专属样式 */
.mock-keywords-wrap {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.mock-captcha-box {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  border-radius: 4px;
  padding: 4px 10px;
  cursor: pointer;
  user-select: none;
  font-family: monospace;
  font-weight: bold;
  letter-spacing: 4px;
  color: #1e293b;
}
.mock-qrcode-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  text-align: center;
}
.qrcode-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}
.mock-qrcode-matrix {
  display: inline-block;
  background: #f8fafc;
  border: 1px solid #cbd5e1;
  padding: 8px;
  border-radius: 4px;
}
.qr-pattern {
  width: 70px;
  height: 70px;
  background: #334155;
  margin: 0 auto;
  border-radius: 2px;
}
.qrcode-text {
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}
.mock-barcode-svg {
  display: inline-block;
}
.barcode-lines {
  height: 40px;
  width: 140px;
  background: repeating-linear-gradient(90deg, #1e293b, #1e293b 2px, transparent 2px, transparent 4px, #1e293b 4px, #1e293b 7px, transparent 7px, transparent 9px);
  margin: 0 auto;
}
.barcode-text {
  font-size: 12px;
  letter-spacing: 2px;
  color: #475569;
  margin-top: 4px;
}
.designer-menu-card {
  background: #ffffff;
  border-radius: 6px;
}
.designer-carousel-card {
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}
.mock-carousel-slide {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  text-align: center;
}
.slide-1 { background: linear-gradient(135deg, #3b82f6, #1d4ed8); }
.slide-2 { background: linear-gradient(135deg, #10b981, #059669); }
.slide-3 { background: linear-gradient(135deg, #8b5cf6, #6d28d9); }
.slide-content h4 { margin: 0 0 6px 0; font-size: 16px; font-weight: bold; }
.slide-content p { margin: 0; font-size: 12px; opacity: 0.9; }
.designer-steps-card, .designer-timeline-card, .designer-breadcrumb-bar, .designer-dialog-trigger-card, .designer-quick-action-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px 14px;
}
.timeline-header {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 12px;
}
.designer-badge-card {
  padding: 8px 0;
}
.designer-iframe-wrapper {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  overflow: hidden;
}
.iframe-bar {
  background: #f8fafc;
  padding: 6px 12px;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #64748b;
  border-bottom: 1px solid #e2e8f0;
}
.mock-iframe-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f1f5f9;
  color: #64748b;
  font-size: 13px;
}
.dialog-mock-hint {
  font-size: 12px;
  color: #94a3b8;
  margin-left: 8px;
}
.designer-portal-header {
  background: #1e293b;
  color: #f8fafc;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 18px;
  border-radius: 6px;
}
.portal-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: bold;
}
.portal-nav-items {
  display: flex;
  gap: 16px;
  font-size: 13px;
}
.portal-nav-items .nav-item {
  cursor: pointer;
  opacity: 0.8;
}
.portal-nav-items .nav-item.active {
  opacity: 1;
  color: #38bdf8;
  font-weight: bold;
}
.portal-user-slot {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}
.designer-portal-footer {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px;
  text-align: center;
  font-size: 12px;
  color: #64748b;
}
.footer-links {
  margin-bottom: 6px;
}
.designer-login-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}
.login-card-title {
  font-size: 15px;
  font-weight: bold;
  color: #1e293b;
  margin-bottom: 12px;
  text-align: center;
}
.designer-audit-card, .designer-task-card, .designer-rule-card, .designer-resource-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px 14px;
}
.audit-header, .task-header, .resource-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 13px;
  font-weight: bold;
}
.audit-steps {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}
.step-node {
  display: flex;
  align-items: center;
  gap: 4px;
}
.step-node .dot {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
}
.step-node.done .dot { background: #10b981; color: #fff; }
.step-node.active .dot { background: #3b82f6; color: #fff; }
.step-node.pending .dot { background: #e2e8f0; color: #94a3b8; }
.step-line {
  flex: 1;
  height: 2px;
  background: #e2e8f0;
}
.step-line.active { background: #3b82f6; }
.task-mock-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.task-item {
  display: flex;
  justify-content: space-between;
  padding: 6px 10px;
  background: #f8fafc;
  border-radius: 4px;
  font-size: 12px;
}
.task-badge {
  background: #fee2e2;
  color: #ef4444;
  padding: 1px 4px;
  border-radius: 2px;
  margin-right: 4px;
  font-size: 10px;
}
.task-badge.normal {
  background: #e0f2fe;
  color: #0284c7;
}
.task-time {
  color: #94a3b8;
}
.space-grid-demo {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}
.space-cell {
  background: #ecfdf5;
  border: 1px dashed #10b981;
  color: #065f46;
  padding: 8px;
  border-radius: 4px;
  text-align: center;
  font-size: 11px;
}
.space-cell.occupied {
  background: #fee2e2;
  border-color: #ef4444;
  color: #991b1b;
}
.time-schedule-demo {
  background: #f8fafc;
  border-radius: 4px;
  padding: 10px;
}
.time-axis {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 8px;
}
.time-track {
  position: relative;
  height: 48px;
  background: #f1f5f9;
  border-radius: 4px;
}
.time-block {
  position: absolute;
  top: 6px;
  height: 36px;
  line-height: 36px;
  padding: 0 10px;
  border-radius: 4px;
  font-size: 11px;
  color: #ffffff;
}
.block-1 { left: 10%; width: 35%; background: #3b82f6; }
.block-2 { left: 55%; width: 40%; background: #10b981; }

.designer-custom-loop-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 14px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}
.custom-loop-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px dashed #f1f5f9;
}
.loop-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}
.loop-title-wrap .title-icon {
  color: #0284c7;
}
.loop-title-text {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.loop-status-wrap {
  display: flex;
  align-items: center;
  gap: 6px;
}
.custom-loop-grid-body {
  width: 100%;
}
.custom-loop-cell {
  overflow: hidden;
}
.custom-loop-empty-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px 0;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 6px;
  color: #94a3b8;
  font-size: 12px;
  gap: 6px;
}
</style>
