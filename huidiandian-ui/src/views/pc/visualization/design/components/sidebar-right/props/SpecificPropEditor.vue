<template>
  <div class="specific-prop-editor">
    <el-form label-position="top" size="small" class="custom-form">

      <!-- ================= 1. 单行文本类 (input, string, link) ================= -->
      <template v-if="['input', 'string', 'link'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">文本框专有配置</div>

          <el-form-item label="一键清空 (clearable)">
            <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
          </el-form-item>

          <el-form-item label="密码显隐切换 (show-password)">
            <el-switch v-model="ensureProps().showPassword" active-text="开启" inactive-text="关闭" />
          </el-form-item>

          <el-form-item label="最大输入长度 (maxlength)">
            <el-input-number v-model="ensureProps().maxlength" :min="0" :max="500" placeholder="不限制" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="字数统计显示 (show-word-limit)">
            <el-switch v-model="ensureProps().showWordLimit" active-text="显示" inactive-text="隐藏" />
          </el-form-item>

          <el-form-item label="前缀提示文字/图标">
            <el-input v-model="ensureProps().prefixText" placeholder="例如：¥ 或 https://" clearable />
          </el-form-item>

          <el-form-item label="后缀提示文字/图标">
            <el-input v-model="ensureProps().suffixText" placeholder="例如：.com 或 个" clearable />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 2. 多行文本类 (textarea, text, clob) ================= -->
      <template v-else-if="['textarea', 'text', 'clob'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">多行文本专有配置</div>

          <el-form-item label="默认显示行数 (rows)">
            <el-slider v-model="ensureProps().rows" :min="2" :max="12" show-stops />
          </el-form-item>

          <el-form-item label="自适应高度 (autosize)">
            <el-switch v-model="ensureProps().autosize" active-text="自适应" inactive-text="固定高度" />
          </el-form-item>

          <el-form-item label="最大字数限制 (maxlength)">
            <el-input-number v-model="ensureProps().maxlength" :min="0" :max="2000" placeholder="例如 500" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="字数统计显示 (show-word-limit)">
            <el-switch v-model="ensureProps().showWordLimit" active-text="显示" inactive-text="隐藏" />
          </el-form-item>

          <el-form-item label="一键清空 (clearable)">
            <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 3. 数字计数器类 (input-number, number, int, float) ================= -->
      <template v-else-if="['input-number', 'number', 'int', 'float'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">数字计数器专有配置</div>

          <div class="grid-2col">
            <el-form-item label="最小值 (min)">
              <el-input-number v-model="ensureProps().min" style="width: 100%;" />
            </el-form-item>
            <el-form-item label="最大值 (max)">
              <el-input-number v-model="ensureProps().max" style="width: 100%;" />
            </el-form-item>
          </div>

          <div class="grid-2col">
            <el-form-item label="步长 (step)">
              <el-input-number v-model="ensureProps().step" :min="0.01" style="width: 100%;" />
            </el-form-item>
            <el-form-item label="数值精度 (precision)">
              <el-input-number v-model="ensureProps().precision" :min="0" :max="4" style="width: 100%;" />
            </el-form-item>
          </div>

          <el-form-item label="控制按钮位置 (controls-position)">
            <el-radio-group v-model="ensureProps().controlsPosition" size="small">
              <el-radio-button label="default">两侧</el-radio-button>
              <el-radio-button label="right">靠右</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="严格倍数步长 (step-strictly)">
            <el-switch v-model="ensureProps().stepStrictly" active-text="开启" inactive-text="关闭" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 4. 下拉选择器 (select) ================= -->
      <template v-else-if="item.displayType === 'select'">
        <div class="prop-sub-section">
          <div class="section-title">下拉选择器专有配置</div>

          <el-form-item label="多选模式 (multiple)">
            <el-switch v-model="ensureProps().multiple" active-text="开启多选" inactive-text="单选" />
          </el-form-item>

          <el-form-item v-if="ensureProps().multiple" label="折叠标签 (collapse-tags)">
            <el-switch v-model="ensureProps().collapseTags" active-text="折叠" inactive-text="全展" />
          </el-form-item>

          <el-form-item label="可搜索过滤 (filterable)">
            <el-switch v-model="ensureProps().filterable" active-text="允许搜索" inactive-text="普通" />
          </el-form-item>

          <el-form-item label="一键清空 (clearable)">
            <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
          </el-form-item>

          <el-form-item label="系统字典编码 (dictType)">
            <el-input v-model="ensureProps().dictType" placeholder="例如：sys_user_sex / sys_normal_disable" clearable />
          </el-form-item>

          <!-- 选项数据源管理卡片 -->
          <div class="options-manager-card">
            <div class="opt-header">
              <span class="opt-title">静态选项列表 ({{ ensureOptions().length }})</span>
              <el-button type="primary" link size="small" @click="addOption">
                <el-icon><Plus /></el-icon> 添加选项
              </el-button>
            </div>
            <div class="opt-list">
              <div v-for="(opt, idx) in ensureOptions()" :key="idx" class="opt-row">
                <el-input v-model="opt.label" placeholder="标签" size="small" class="opt-input-label" />
                <el-input v-model="opt.value" placeholder="键值" size="small" class="opt-input-value" />
                <el-button link type="danger" size="small" :disabled="ensureOptions().length <= 1" @click="removeOption(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 5. 单选框 (radio) ================= -->
      <template v-else-if="item.displayType === 'radio'">
        <div class="prop-sub-section">
          <div class="section-title">单选框专有配置</div>

          <el-form-item label="展现风格">
            <el-radio-group v-model="ensureProps().styleType" size="small">
              <el-radio-button label="default">经典圆圈</el-radio-button>
              <el-radio-button label="button">按钮风格</el-radio-button>
              <el-radio-button label="border">带边框</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="系统字典编码 (dictType)">
            <el-input v-model="ensureProps().dictType" placeholder="绑定数据字典键名" clearable />
          </el-form-item>

          <!-- 选项数据源管理卡片 -->
          <div class="options-manager-card">
            <div class="opt-header">
              <span class="opt-title">单选选项列表 ({{ ensureOptions().length }})</span>
              <el-button type="primary" link size="small" @click="addOption">
                <el-icon><Plus /></el-icon> 添加选项
              </el-button>
            </div>
            <div class="opt-list">
              <div v-for="(opt, idx) in ensureOptions()" :key="idx" class="opt-row">
                <el-input v-model="opt.label" placeholder="标签" size="small" class="opt-input-label" />
                <el-input v-model="opt.value" placeholder="键值" size="small" class="opt-input-value" />
                <el-button link type="danger" size="small" :disabled="ensureOptions().length <= 1" @click="removeOption(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 6. 复选框 (checkbox) ================= -->
      <template v-else-if="['checkbox', 'checkbox-group'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">复选框专有配置</div>

          <el-form-item label="展现风格">
            <el-radio-group v-model="ensureProps().styleType" size="small">
              <el-radio-button label="default">经典方框</el-radio-button>
              <el-radio-button label="button">按钮风格</el-radio-button>
              <el-radio-button label="border">带边框</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="最小勾选数 (min)">
              <el-input-number v-model="ensureProps().min" :min="0" style="width: 100%;" />
            </el-form-item>
            <el-form-item label="最大勾选数 (max)">
              <el-input-number v-model="ensureProps().max" :min="0" style="width: 100%;" />
            </el-form-item>
          </div>

          <!-- 选项数据源管理卡片 -->
          <div class="options-manager-card">
            <div class="opt-header">
              <span class="opt-title">复选选项列表 ({{ ensureOptions().length }})</span>
              <el-button type="primary" link size="small" @click="addOption">
                <el-icon><Plus /></el-icon> 添加选项
              </el-button>
            </div>
            <div class="opt-list">
              <div v-for="(opt, idx) in ensureOptions()" :key="idx" class="opt-row">
                <el-input v-model="opt.label" placeholder="标签" size="small" class="opt-input-label" />
                <el-input v-model="opt.value" placeholder="键值" size="small" class="opt-input-value" />
                <el-button link type="danger" size="small" :disabled="ensureOptions().length <= 1" @click="removeOption(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 7. 开关 (switch) ================= -->
      <template v-else-if="item.displayType === 'switch'">
        <div class="prop-sub-section">
          <div class="section-title">开关专有配置</div>

          <div class="grid-2col">
            <el-form-item label="开启描述文字 (active-text)">
              <el-input v-model="ensureProps().activeText" placeholder="例如：开启" />
            </el-form-item>
            <el-form-item label="关闭描述文字 (inactive-text)">
              <el-input v-model="ensureProps().inactiveText" placeholder="例如：关闭" />
            </el-form-item>
          </div>

          <div class="grid-2col">
            <el-form-item label="开启背景色">
              <el-color-picker v-model="ensureProps().activeColor" />
            </el-form-item>
            <el-form-item label="关闭背景色">
              <el-color-picker v-model="ensureProps().inactiveColor" />
            </el-form-item>
          </div>

          <div class="grid-2col">
            <el-form-item label="开启对应值 (active-value)">
              <el-input v-model="ensureProps().activeValue" placeholder="1 或 true" />
            </el-form-item>
            <el-form-item label="关闭对应值 (inactive-value)">
              <el-input v-model="ensureProps().inactiveValue" placeholder="0 或 false" />
            </el-form-item>
          </div>
        </div>
      </template>

      <!-- ================= 8. 评分 (rate) ================= -->
      <template v-else-if="item.displayType === 'rate'">
        <div class="prop-sub-section">
          <div class="section-title">评分专有配置</div>

          <el-form-item label="最大星星数量 (max)">
            <el-input-number v-model="ensureProps().max" :min="3" :max="10" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="允许半星选择 (allow-half)">
            <el-switch v-model="ensureProps().allowHalf" active-text="允许" inactive-text="仅整星" />
          </el-form-item>

          <el-form-item label="辅助文字显示 (show-text)">
            <el-switch v-model="ensureProps().showText" active-text="显示文案" inactive-text="仅星星" />
          </el-form-item>

          <el-form-item label="打分数值显示 (show-score)">
            <el-switch v-model="ensureProps().showScore" active-text="显示数字" inactive-text="隐藏" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 9. 滑块 (slider) ================= -->
      <template v-else-if="item.displayType === 'slider'">
        <div class="prop-sub-section">
          <div class="section-title">滑块专有配置</div>

          <div class="grid-2col">
            <el-form-item label="最小值 (min)">
              <el-input-number v-model="ensureProps().min" style="width: 100%;" />
            </el-form-item>
            <el-form-item label="最大值 (max)">
              <el-input-number v-model="ensureProps().max" style="width: 100%;" />
            </el-form-item>
          </div>

          <el-form-item label="步长 (step)">
            <el-input-number v-model="ensureProps().step" :min="1" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="显示间断刻度 (show-stops)">
            <el-switch v-model="ensureProps().showStops" active-text="显示" inactive-text="隐藏" />
          </el-form-item>

          <el-form-item label="伴随数字输入框 (show-input)">
            <el-switch v-model="ensureProps().showInput" active-text="显示" inactive-text="隐藏" />
          </el-form-item>

          <el-form-item label="范围选择模式 (range)">
            <el-switch v-model="ensureProps().range" active-text="双滑块范围" inactive-text="单点" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 10. 颜色选择器 (color-picker) ================= -->
      <template v-else-if="item.displayType === 'color-picker'">
        <div class="prop-sub-section">
          <div class="section-title">颜色选择器专有配置</div>

          <el-form-item label="支持透明度通道 (show-alpha)">
            <el-switch v-model="ensureProps().showAlpha" active-text="支持 (RGBA)" inactive-text="仅HEX" />
          </el-form-item>

          <el-form-item label="色彩格式 (color-format)">
            <el-radio-group v-model="ensureProps().colorFormat" size="small">
              <el-radio-button label="hex">HEX</el-radio-button>
              <el-radio-button label="rgb">RGB</el-radio-button>
              <el-radio-button label="hsl">HSL</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 11. 日期与时间类 (date-picker, datetime, time-picker) ================= -->
      <template v-else-if="['date-picker', 'date', 'datetime', 'time-picker', 'time-select'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">日期/时间专有配置</div>

          <el-form-item label="日期选择类型 (type)">
            <el-select v-model="ensureProps().type" placeholder="选择类型" style="width: 100%;">
              <el-option label="单一日期 (date)" value="date" />
              <el-option label="日期时间 (datetime)" value="datetime" />
              <el-option label="日期范围 (daterange)" value="daterange" />
              <el-option label="月份 (month)" value="month" />
              <el-option label="年份 (year)" value="year" />
            </el-select>
          </el-form-item>

          <el-form-item label="显示格式化 (format)">
            <el-input v-model="ensureProps().format" placeholder="例如：YYYY-MM-DD 或 YYYY-MM-DD HH:mm:ss" />
          </el-form-item>

          <el-form-item label="存储值格式化 (value-format)">
            <el-input v-model="ensureProps().valueFormat" placeholder="例如：YYYY-MM-DD" />
          </el-form-item>

          <el-form-item label="一键清空 (clearable)">
            <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 12. 文件与图片上传 (upload, image-upload) ================= -->
      <template v-else-if="['upload', 'file', 'files', 'image-upload', 'img', 'imgs'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">上传组件专有配置</div>

          <el-form-item label="最大允许上传文件数 (limit)">
            <el-input-number v-model="ensureProps().limit" :min="1" :max="20" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="单文件体积上限 (MB)">
            <el-input-number v-model="ensureProps().fileSize" :min="1" :max="200" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="支持的文件格式 (accept)">
            <el-input v-model="ensureProps().accept" placeholder="例如：.jpg,.png 或 .pdf,.doc,.xlsx" />
          </el-form-item>

          <el-form-item label="上传提示说明文案 (tip)">
            <el-input v-model="ensureProps().tip" placeholder="例如：请上传不超过10MB的证明材料" />
          </el-form-item>

          <el-form-item label="支持批量多选 (multiple)">
            <el-switch v-model="ensureProps().multiple" active-text="开启" inactive-text="关闭" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 13. 业务与关联类 (input-relate, relate-user, relate-dept, city-select) ================= -->
      <template v-else-if="['input-relate', 'relate', 'relate-user', 'relate-dept', 'city-select', 'map'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">业务关联专有配置</div>

          <el-form-item v-if="['input-relate', 'relate'].includes(item.displayType)" label="关联业务模型表名">
            <el-input v-model="ensureProps().targetTable" placeholder="例如：lc_customer" clearable />
          </el-form-item>

          <el-form-item label="弹出选择器标题">
            <el-input v-model="ensureProps().dialogTitle" placeholder="例如：选择关联客户" clearable />
          </el-form-item>

          <el-form-item v-if="['relate-user', 'relate-dept'].includes(item.displayType)" label="是否支持多选 (multiple)">
            <el-switch v-model="ensureProps().multiple" active-text="多选" inactive-text="单选" />
          </el-form-item>

          <el-form-item v-if="item.displayType === 'relate-dept'" label="严格父子不关联 (checkStrictly)">
            <el-switch v-model="ensureProps().checkStrictly" active-text="任意节点可选" inactive-text="仅叶子" />
          </el-form-item>

          <el-form-item v-if="['city-select', 'city'].includes(item.displayType)" label="选择层级精度">
            <el-radio-group v-model="ensureProps().cityLevel" size="small">
              <el-radio-button label="province">省</el-radio-button>
              <el-radio-button label="city">省-市</el-radio-button>
              <el-radio-button label="area">省-市-区</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 14. 按钮组 (buttons) ================= -->
      <template v-else-if="item.displayType === 'buttons'">
        <div class="prop-sub-section">
          <div class="section-title">按钮组件专有配置</div>

          <el-form-item label="主按钮文案">
            <el-input v-model="ensureProps().text" placeholder="例如：立即提交" />
          </el-form-item>

          <el-form-item label="按钮色彩类型 (type)">
            <el-select v-model="ensureProps().type" style="width: 100%;">
              <el-option label="主色蓝 (primary)" value="primary" />
              <el-option label="成功绿 (success)" value="success" />
              <el-option label="警示黄 (warning)" value="warning" />
              <el-option label="危险红 (danger)" value="danger" />
              <el-option label="信息灰 (info)" value="info" />
            </el-select>
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="朴素按钮 (plain)">
              <el-switch v-model="ensureProps().plain" />
            </el-form-item>
            <el-form-item label="圆角按钮 (round)">
              <el-switch v-model="ensureProps().round" />
            </el-form-item>
          </div>

          <el-form-item label="触发动作 (action)">
            <el-select v-model="ensureProps().action" style="width: 100%;">
              <el-option label="表单验证并提交 (submit)" value="submit" />
              <el-option label="重置表单内容 (reset)" value="reset" />
              <el-option label="自定义触发逻辑 (custom)" value="custom" />
            </el-select>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 15. 提示警告 (alert) ================= -->
      <template v-else-if="item.displayType === 'alert'">
        <div class="prop-sub-section">
          <div class="section-title">提示警告专有配置</div>

          <el-form-item label="提示标题 (title)">
            <el-input v-model="ensureProps().title" placeholder="提示标题" />
          </el-form-item>

          <el-form-item label="提示色彩类型 (type)">
            <el-select v-model="ensureProps().type" style="width: 100%;">
              <el-option label="信息 (info)" value="info" />
              <el-option label="成功 (success)" value="success" />
              <el-option label="警告 (warning)" value="warning" />
              <el-option label="错误 (error)" value="error" />
            </el-select>
          </el-form-item>

          <el-form-item label="辅助说明内容 (description)">
            <el-input v-model="ensureProps().description" type="textarea" :rows="2" placeholder="详细说明文案" />
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="显示图标 (show-icon)">
              <el-switch v-model="ensureProps().showIcon" />
            </el-form-item>
            <el-form-item label="允许关闭 (closable)">
              <el-switch v-model="ensureProps().closable" />
            </el-form-item>
          </div>
        </div>
      </template>

      <!-- ================= 16. 分割线 (divider) ================= -->
      <template v-else-if="item.displayType === 'divider'">
        <div class="prop-sub-section">
          <div class="section-title">分割线专有配置</div>

          <el-form-item label="文案位置 (content-position)">
            <el-radio-group v-model="ensureProps().contentPosition" size="small">
              <el-radio-button label="left">居左</el-radio-button>
              <el-radio-button label="center">居中</el-radio-button>
              <el-radio-button label="right">居右</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="虚线样式 (dashed)">
            <el-switch v-model="ensureProps().dashed" active-text="虚线" inactive-text="实线" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 17. 指标卡 (matrix) ================= -->
      <template v-else-if="item.displayType === 'matrix'">
        <div class="prop-sub-section">
          <div class="section-title">指标统计卡专有配置</div>

          <!-- 1. 数据来源模式切换 -->
          <el-form-item label="数据来源模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button label="mock">静态演示数据</el-radio-button>
              <el-radio-button label="service">动态数据服务</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- 2. 动态数据服务配置卡片 -->
          <div v-if="ensureProps().dataSourceMode === 'service'" class="ds-binding-card" style="margin-bottom: 12px;">
            <el-form-item label="绑定数据服务 (DataService)">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="请选择绑定的数据服务接口"
                filterable
                clearable
                style="width: 100%;"
                @change="handleDataServiceChange"
              >
                <el-option
                  v-for="ds in dataServiceOptions"
                  :key="ds.code"
                  :label="ds.name + ' (' + ds.code + ')'"
                  :value="ds.code"
                >
                  <div class="ds-opt-row">
                    <span class="ds-opt-name">{{ ds.name }}</span>
                    <span class="ds-opt-code">[{{ ds.code }}]</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>

            <!-- 数据接口测试与预览按钮 -->
            <div class="ds-test-action-bar">
              <el-button
                size="small"
                type="primary"
                plain
                :loading="dsTesting"
                :disabled="!ensureProps().serviceCode"
                @click="testDataServiceExecution"
              >
                <el-icon><Connection /></el-icon> 测试接口数据
              </el-button>
              <span v-if="ensureProps().serviceCode" class="bound-code-hint">当前: {{ ensureProps().serviceCode }}</span>
            </div>

            <!-- 数据测试结果就地展示 -->
            <div v-if="dsTestResult" class="ds-preview-box">
              <div class="ds-preview-header">
                <span class="preview-title">数据预览 (共 {{ dsTestResult.length }} 条)</span>
                <el-button link type="primary" size="small" @click="dsTestResult = null">收起</el-button>
              </div>
              <div v-if="detectedFields.length" class="ds-preview-fields">
                <span class="fields-label">点击填入数值列:</span>
                <el-tag
                  v-for="col in detectedFields"
                  :key="col"
                  size="small"
                  effect="plain"
                  class="field-tag"
                  style="cursor: pointer;"
                  @click="applyMatrixField(col)"
                >{{ col }}</el-tag>
              </div>
              <pre class="ds-json-view">{{ JSON.stringify(dsTestResult.slice(0, 3), null, 2) }}</pre>
            </div>

            <!-- 绑定字段映射 -->
            <el-form-item label="取值字段名 (valueField)">
              <el-input
                v-model="ensureProps().valueField"
                placeholder="例如：total_count 或 count，默认首列"
                clearable
              />
            </el-form-item>
          </div>

          <!-- 3. 基础指标文案 -->
          <el-form-item label="指标标题 (title)">
            <el-input v-model="ensureProps().title" placeholder="例如：累计销售额" />
          </el-form-item>

          <el-form-item v-if="(ensureProps().dataSourceMode || 'mock') === 'mock'" label="指标数值 (value)">
            <el-input v-model="ensureProps().value" placeholder="例如：128,900" />
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="数值单位/后缀 (suffix)">
              <el-input v-model="ensureProps().suffix" placeholder="例如：元 / 笔 / %" />
            </el-form-item>
            <el-form-item label="走势标记 (trend)">
              <el-select v-model="ensureProps().trend" style="width: 100%;">
                <el-option label="平稳 (none)" value="none" />
                <el-option label="上升 (up)" value="up" />
                <el-option label="下降 (down)" value="down" />
              </el-select>
            </el-form-item>
          </div>

          <!-- 指标数值颜色与卡片背景颜色 -->
          <el-form-item label="指标数值颜色 (color)">
            <div class="color-picker-row">
              <el-color-picker v-model="ensureProps().color" />
              <div class="palette-chips">
                <span
                  v-for="c in ['#1d4ed8', '#059669', '#d97706', '#dc2626', '#7c3aed', '#0f172a']"
                  :key="c"
                  class="color-chip"
                  :style="{ backgroundColor: c }"
                  :title="c"
                  @click="ensureProps().color = c"
                />
              </div>
            </div>
          </el-form-item>

          <el-form-item label="卡片背景颜色 (bgColor)">
            <div class="color-picker-row">
              <el-color-picker
                v-model="ensureProps().bgColor"
                show-alpha
                @change="(val) => syncMatrixBg(val)"
              />
              <div class="palette-chips">
                <span
                  v-for="c in ['#eff6ff', '#f0fdf4', '#fefce8', '#fef2f2', '#faf5ff', '#ffffff']"
                  :key="c"
                  class="color-chip"
                  :style="{ backgroundColor: c, border: c === '#ffffff' ? '1px solid #cbd5e1' : 'none' }"
                  :title="c"
                  @click="ensureProps().bgColor = c; syncMatrixBg(c)"
                />
              </div>
            </div>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 18. 图表统计 (barchart, linechart, piechart) ================= -->
      <template v-else-if="['barchart', 'linechart', 'piechart'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">图表与数据服务绑定配置</div>

          <!-- 1. 数据来源模式切换 -->
          <el-form-item label="数据来源模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button label="service">动态数据服务</el-radio-button>
              <el-radio-button label="mock">静态演示数据</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- 2. 绑定数据服务选择框 -->
          <div v-if="(ensureProps().dataSourceMode || 'service') === 'service'" class="ds-binding-card">
            <el-form-item label="绑定数据服务 (DataService)">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="请选择绑定的数据服务接口"
                filterable
                clearable
                style="width: 100%;"
                @change="handleDataServiceChange"
              >
                <el-option
                  v-for="ds in dataServiceOptions"
                  :key="ds.code"
                  :label="ds.name + ' (' + ds.code + ')'"
                  :value="ds.code"
                >
                  <div class="ds-opt-row">
                    <span class="ds-opt-name">{{ ds.name }}</span>
                    <span class="ds-opt-code">[{{ ds.code }}]</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>

            <!-- 数据接口测试与预览按钮 -->
            <div class="ds-test-action-bar">
              <el-button
                size="small"
                type="primary"
                plain
                :loading="dsTesting"
                :disabled="!ensureProps().serviceCode"
                @click="testDataServiceExecution"
              >
                <el-icon><Connection /></el-icon> 测试接口数据
              </el-button>
              <span v-if="ensureProps().serviceCode" class="bound-code-hint">当前绑定: {{ ensureProps().serviceCode }}</span>
            </div>

            <!-- 数据测试结果就地展示抽屉/折叠卡片 -->
            <div v-if="dsTestResult" class="ds-preview-box">
              <div class="ds-preview-header">
                <span class="preview-title">接口数据预览 (共 {{ dsTestResult.length }} 条)</span>
                <el-button link type="primary" size="small" @click="dsTestResult = null">收起</el-button>
              </div>
              <div v-if="detectedFields.length" class="ds-preview-fields">
                <span class="fields-label">检测到列:</span>
                <el-tag
                  v-for="col in detectedFields"
                  :key="col"
                  size="small"
                  effect="plain"
                  class="field-tag"
                >{{ col }}</el-tag>
              </div>
              <pre class="ds-json-view">{{ JSON.stringify(dsTestResult.slice(0, 3), null, 2) }}</pre>
            </div>

            <!-- 维度与指标字段映射配置 -->
            <div class="grid-2col" style="margin-top: 6px;">
              <el-form-item label="分类/X轴字段">
                <el-input
                  v-model="ensureProps().categoryField"
                  placeholder="默认自动识别文本列"
                  clearable
                />
              </el-form-item>
              <el-form-item label="数值/Y轴字段">
                <el-input
                  v-model="ensureProps().valueField"
                  placeholder="默认自动识别数值列"
                  clearable
                />
              </el-form-item>
            </div>
          </div>

          <!-- 3. 图表基础视觉与排版 -->
          <el-form-item label="图表主标题">
            <el-input v-model="ensureProps().title" placeholder="例如：月度业务增长走势" clearable />
          </el-form-item>

          <el-form-item label="图表副标题">
            <el-input v-model="ensureProps().subTitle" placeholder="例如：单位：万元" clearable />
          </el-form-item>

          <el-form-item label="图表高度 (px)">
            <el-slider
              v-model="ensureProps().height"
              :min="200"
              :max="500"
              :step="20"
              show-input
            />
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="图例位置">
              <el-select v-model="ensureProps().legendPosition" size="small" style="width: 100%;">
                <el-option label="顶部居中 (推荐)" value="top" />
                <el-option label="底部居中" value="bottom" />
                <el-option label="靠右垂直" value="right" />
                <el-option label="隐藏图例" value="none" />
              </el-select>
            </el-form-item>

            <el-form-item label="配色主题风格">
              <el-select v-model="ensureProps().chartTheme" size="small" style="width: 100%;">
                <el-option label="现代商务蓝" value="blue" />
                <el-option label="清新生态绿" value="green" />
                <el-option label="科技典雅紫" value="purple" />
                <el-option label="活力橙红" value="orange" />
              </el-select>
            </el-form-item>
          </div>
        </div>
      </template>

      <!-- ================= 19. 卡片容器 (cards) ================= -->
      <template v-else-if="item.displayType === 'cards'">
        <div class="prop-sub-section">
          <div class="section-title">卡片容器专有配置</div>

          <el-form-item label="卡片标题文案 (header)">
            <el-input v-model="ensureProps().header" placeholder="卡片标题" />
          </el-form-item>

          <el-form-item label="阴影显示时机 (shadow)">
            <el-radio-group v-model="ensureProps().shadow" size="small">
              <el-radio-button label="always">常驻阴影</el-radio-button>
              <el-radio-button label="hover">悬浮显示</el-radio-button>
              <el-radio-button label="never">无阴影</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 20. 标签页容器 (tabs) ================= -->
      <template v-else-if="item.displayType === 'tabs'">
        <div class="prop-sub-section">
          <div class="section-title">标签页专有配置</div>

          <el-form-item label="标签栏风格 (type)">
            <el-radio-group v-model="ensureProps().tabType" size="small">
              <el-radio-button label="default">经典</el-radio-button>
              <el-radio-button label="card">卡片</el-radio-button>
              <el-radio-button label="border-card">边框卡片</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="标签展示位置 (tab-position)">
            <el-radio-group v-model="ensureProps().tabPosition" size="small">
              <el-radio-button label="top">顶部</el-radio-button>
              <el-radio-button label="left">靠左</el-radio-button>
              <el-radio-button label="right">靠右</el-radio-button>
              <el-radio-button label="bottom">底部</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- Tab 页签增删管理 -->
          <div class="options-manager-card">
            <div class="opt-header">
              <span class="opt-title">页签列表 ({{ (item.tabs || []).length }})</span>
              <el-button type="primary" link size="small" @click="addTabItem">
                <el-icon><Plus /></el-icon> 新增页签
              </el-button>
            </div>
            <div class="opt-list">
              <div v-for="(t, idx) in item.tabs || []" :key="t.name || idx" class="opt-row">
                <el-input v-model="t.label" placeholder="页签名" size="small" class="opt-input-label" />
                <el-input v-model="t.name" placeholder="标识name" size="small" class="opt-input-value" />
                <el-button link type="danger" size="small" :disabled="(item.tabs || []).length <= 1" @click="removeTabItem(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 21. 折叠面板容器 (collapse) ================= -->
      <template v-else-if="item.displayType === 'collapse'">
        <div class="prop-sub-section">
          <div class="section-title">折叠面板专有配置</div>

          <el-form-item label="面板标题文案">
            <el-input v-model="ensureProps().title" placeholder="例如：基本信息" />
          </el-form-item>

          <el-form-item label="手风琴模式 (accordion)">
            <el-switch v-model="ensureProps().accordion" active-text="单项展开" inactive-text="多项展开" />
          </el-form-item>
        </div>
      </template>

      <!-- 兜底提示：当前控件暂无更多专有属性 -->
      <template v-else>
        <div class="empty-specific-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>当前【{{ item.nameDisplay }}】组件已包含全部属性，无需额外专有配置</span>
        </div>
      </template>

    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus, Delete, InfoFilled, Connection } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { listDataService, executeDataService } from '@/api/lowCode/dataService'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

// 数据服务相关状态
const dataServiceOptions = ref<any[]>([])
const dsTesting = ref(false)
const dsTestResult = ref<any[] | null>(null)
const detectedFields = ref<string[]>([])

async function fetchDataServiceOptions() {
  try {
    const res: any = await listDataService({ pageNum: 1, pageSize: 200 })
    const list = res.rows || res.data?.rows || (Array.isArray(res.data) ? res.data : [])
    dataServiceOptions.value = list
  } catch (e) {
    console.error('加载数据服务列表异常:', e)
  }
}

function handleDataServiceChange(val: string) {
  dsTestResult.value = null
  detectedFields.value = []
}

async function testDataServiceExecution() {
  const code = props.item.props?.serviceCode
  if (!code) {
    ElMessage.warning('请先选择数据服务')
    return
  }
  dsTesting.value = true
  dsTestResult.value = null
  detectedFields.value = []
  try {
    const res: any = await executeDataService(code, 'GET', {})
    const data = res.data || res.rows || (Array.isArray(res) ? res : [])
    if (Array.isArray(data)) {
      dsTestResult.value = data
      if (data.length > 0) {
        detectedFields.value = Object.keys(data[0])
      }
      ElMessage.success(`接口请求成功，返回 ${data.length} 条数据`)
    } else {
      ElMessage.info('接口执行完成，未返回列表型数据')
    }
  } catch (e: any) {
    ElMessage.error('测试数据服务失败: ' + (e?.message || '网络异常'))
  } finally {
    dsTesting.value = false
  }
}

onMounted(() => {
  fetchDataServiceOptions()
})

function ensureProps(): Record<string, any> {
  if (!props.item.props) {
    props.item.props = {}
  }
  return props.item.props
}

function ensureOptions(): any[] {
  if (!Array.isArray(props.item.optionsArray)) {
    props.item.optionsArray = [
      { label: '选项一', value: '1' },
      { label: '选项二', value: '2' }
    ]
  }
  return props.item.optionsArray
}

function syncMatrixBg(val: string) {
  if (!props.item.style) {
    props.item.style = {}
  }
  props.item.style['background-color'] = val
}

function applyMatrixField(col: string) {
  const p = ensureProps()
  p.valueField = col
  if (dsTestResult.value && dsTestResult.value.length > 0) {
    const val = dsTestResult.value[0][col]
    if (val !== undefined) {
      p.value = val
    }
  }
}

function addOption() {
  const opts = ensureOptions()
  const nextIdx = opts.length + 1
  opts.push({
    label: `选项${nextIdx}`,
    value: String(nextIdx)
  })
}

function removeOption(idx: number) {
  const opts = ensureOptions()
  if (opts.length > 1) {
    opts.splice(idx, 1)
  }
}

function addTabItem() {
  if (!Array.isArray(props.item.tabs)) {
    props.item.tabs = []
  }
  const nextNum = props.item.tabs.length + 1
  props.item.tabs.push({
    label: `页签${nextNum}`,
    name: `tab${Date.now().toString().slice(-4)}`,
    children: []
  })
}

function removeTabItem(idx: number) {
  if (props.item.tabs && props.item.tabs.length > 1) {
    props.item.tabs.splice(idx, 1)
  }
}
</script>

<style scoped>
.specific-prop-editor {
  padding: 4px 0;
}
.prop-sub-section {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.section-title {
  font-size: 12px;
  font-weight: 600;
  color: #4f46e5;
  background: #eef2ff;
  padding: 4px 8px;
  border-radius: 4px;
  margin-bottom: 8px;
  border-left: 3px solid #6366f1;
}
.grid-2col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.options-manager-card {
  margin-top: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
}
.opt-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.opt-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.opt-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.opt-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.opt-input-label {
  flex: 1.2;
}
.opt-input-value {
  flex: 1;
}
.empty-specific-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #94a3b8;
  padding: 12px 0;
  justify-content: center;
}

/* 数据服务绑定卡片 */
.ds-binding-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  margin-bottom: 10px;
}
.ds-opt-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.ds-opt-name {
  font-weight: 500;
  color: #1e293b;
}
.ds-opt-code {
  font-size: 11px;
  font-family: monospace;
  color: #6366f1;
}
.ds-test-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.bound-code-hint {
  font-size: 11px;
  color: #10b981;
  font-family: monospace;
  background: #ecfdf5;
  padding: 2px 6px;
  border-radius: 4px;
}
.ds-preview-box {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
}
.ds-preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.preview-title {
  font-size: 11px;
  font-weight: 600;
  color: #334155;
}
.ds-preview-fields {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: 6px;
}
.fields-label {
  font-size: 11px;
  color: #64748b;
}
.field-tag {
  font-size: 10px;
  height: 18px;
  line-height: 16px;
  padding: 0 4px;
}
.ds-json-view {
  margin: 0;
  background: #0f172a;
  color: #38bdf8;
  padding: 8px;
  border-radius: 4px;
  font-size: 11px;
  font-family: Consolas, monospace;
  max-height: 140px;
  overflow-y: auto;
}

/* 颜色选择器行与快捷调色芯片 */
.color-picker-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}
.palette-chips {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.color-chip {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.color-chip:hover {
  transform: scale(1.15);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.2);
}
</style>
