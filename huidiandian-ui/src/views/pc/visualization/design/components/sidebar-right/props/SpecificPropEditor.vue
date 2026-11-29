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

          <div class="grid-2col">
            <el-form-item label="多选模式 (multiple)">
              <el-switch v-model="ensureProps().multiple" active-text="多选" inactive-text="单选" />
            </el-form-item>
            <el-form-item label="可搜索 (filterable)">
              <el-switch v-model="ensureProps().filterable" active-text="允许" inactive-text="禁止" />
            </el-form-item>
          </div>

          <div class="grid-2col">
            <el-form-item label="一键清空 (clearable)">
              <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
            </el-form-item>
            <el-form-item v-if="ensureProps().multiple" label="折叠标签">
              <el-switch v-model="ensureProps().collapseTags" active-text="折叠" inactive-text="展开" />
            </el-form-item>
          </div>

          <!-- 统一选项数据源配置（静态/数据类别/第三方接口/字典） -->
          <DynamicOptionsConfigCard :item="item" />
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

          <!-- 统一选项数据源配置 -->
          <DynamicOptionsConfigCard :item="item" />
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

          <!-- 统一选项数据源配置 -->
          <DynamicOptionsConfigCard :item="item" />
        </div>
      </template>

      <!-- ================= 6b. 级联选择器 (cascader) ================= -->
      <template v-else-if="item.displayType === 'cascader'">
        <div class="prop-sub-section">
          <div class="section-title">级联选择器专有配置</div>

          <div class="grid-2col">
            <el-form-item label="可搜索 (filterable)">
              <el-switch v-model="ensureProps().filterable" active-text="允许" inactive-text="禁止" />
            </el-form-item>
            <el-form-item label="一键清空 (clearable)">
              <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
            </el-form-item>
          </div>

          <el-form-item label="严格父子不关联 (checkStrictly)">
            <el-switch v-model="ensureProps().checkStrictly" active-text="允许选任意一级节点" inactive-text="仅叶子节点" />
          </el-form-item>

          <!-- 级联选择器数据源配置（默认支持项目数据类别树接口，禁用数据服务） -->
          <DynamicOptionsConfigCard :item="item" :is-tree="true" />
        </div>
      </template>

      <!-- ================= 6c. 穿梭框 (transfer) ================= -->
      <template v-else-if="item.displayType === 'transfer'">
        <div class="prop-sub-section">
          <div class="section-title">穿梭框专有配置</div>

          <div class="grid-2col">
            <el-form-item label="左侧列表标题">
              <el-input v-model="ensureProps().leftTitle" placeholder="例如：待选择" />
            </el-form-item>
            <el-form-item label="右侧列表标题">
              <el-input v-model="ensureProps().rightTitle" placeholder="例如：已选择" />
            </el-form-item>
          </div>

          <!-- 统一穿梭框数据源配置 -->
          <DynamicOptionsConfigCard :item="item" />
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

          <!-- 部门机构组件专属提示与配置 -->
          <template v-if="item.displayType === 'relate-dept'">
            <div class="dept-info-card">
              <div class="tip-title">
                <el-icon><OfficeBuilding /></el-icon>
                <span>系统部门机构数据源</span>
              </div>
              <p class="tip-desc">自动连通系统组织架构接口 <code>/system/user/deptTree</code>，以树形层级实时加载部门数据，支持父子不互斥任意选择与搜索筛选。</p>
            </div>

            <div class="grid-2col">
              <el-form-item label="任意节点可选">
                <el-switch v-model="ensureProps().checkStrictly" active-text="允许" inactive-text="仅叶子" />
              </el-form-item>
              <el-form-item label="支持多选 (multiple)">
                <el-switch v-model="ensureProps().multiple" active-text="开启" inactive-text="单选" />
              </el-form-item>
            </div>

            <div class="grid-2col">
              <el-form-item label="一键清空">
                <el-switch v-model="ensureProps().clearable" active-text="允许" inactive-text="禁止" />
              </el-form-item>
              <el-form-item label="支持搜索 (filterable)">
                <el-switch v-model="ensureProps().filterable" active-text="允许" inactive-text="禁止" />
              </el-form-item>
            </div>
          </template>

          <!-- 相关用户与业务模型关联 -->
          <template v-else-if="['input-relate', 'relate', 'relate-user'].includes(item.displayType)">
            <el-form-item label="关联业务模型表名">
              <el-input
                v-model="ensureProps().targetTable"
                :placeholder="item.displayType === 'relate-user' ? '默认关联系统用户表 sys_user' : '例如：lc_customer'"
                clearable
              />
            </el-form-item>

            <el-form-item label="弹出选择器标题">
              <el-input
                v-model="ensureProps().dialogTitle"
                :placeholder="item.displayType === 'relate-user' ? '选择系统用户' : '选择关联业务数据'"
                clearable
              />
            </el-form-item>

            <el-form-item label="支持多选 (multiple)">
              <el-switch v-model="ensureProps().multiple" active-text="开启多选" inactive-text="单选" />
            </el-form-item>
          </template>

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

          <!-- 整体排版 -->
          <div class="grid-2col">
            <el-form-item label="对齐方式">
              <el-select v-model="ensureProps().align" placeholder="选择对齐方式">
                <el-option label="左对齐 (居左)" value="flex-start" />
                <el-option label="居中对齐" value="center" />
                <el-option label="右对齐 (居右)" value="flex-end" />
                <el-option label="两端分布" value="space-between" />
              </el-select>
            </el-form-item>
            <el-form-item label="按钮间距">
              <el-select v-model="ensureProps().gap" placeholder="间距">
                <el-option label="紧凑 (6px)" value="6px" />
                <el-option label="标准 (10px)" value="10px" />
                <el-option label="宽松 (16px)" value="16px" />
                <el-option label="超宽 (24px)" value="24px" />
              </el-select>
            </el-form-item>
          </div>

          <!-- 按钮项列表管理 -->
          <div class="btn-list-wrapper">
            <div class="btn-list-header">
              <span class="btn-list-title">按钮组列表 ({{ ensureBtnList().length }}个)</span>
              <el-button type="primary" size="small" :icon="Plus" @click="addButton">
                添加按钮
              </el-button>
            </div>

            <div class="btn-card-list">
              <div
                v-for="(btn, bIdx) in ensureBtnList()"
                :key="btn.id || bIdx"
                class="btn-config-card"
              >
                <!-- 卡片头部操作 -->
                <div class="btn-card-header">
                  <div class="btn-card-badge">
                    <span class="btn-seq">#{{ bIdx + 1 }}</span>
                    <el-tag size="small" :type="btn.type === 'default' ? 'info' : btn.type">
                      {{ btn.text || '未命名前缀' }}
                    </el-tag>
                    <el-tag v-if="btn.action" size="small" effect="plain" type="warning">
                      {{ getActionLabel(btn.action) }}
                    </el-tag>
                  </div>
                  <div class="btn-card-tools">
                    <el-button
                      link
                      type="primary"
                      size="small"
                      :disabled="bIdx === 0"
                      @click="moveButton(bIdx, 'up')"
                    >
                      <el-icon><ArrowUp /></el-icon>
                    </el-button>
                    <el-button
                      link
                      type="primary"
                      size="small"
                      :disabled="bIdx === ensureBtnList().length - 1"
                      @click="moveButton(bIdx, 'down')"
                    >
                      <el-icon><ArrowDown /></el-icon>
                    </el-button>
                    <el-button
                      link
                      type="danger"
                      size="small"
                      @click="removeButton(bIdx)"
                    >
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>

                <!-- 卡片内部详细表单配置 -->
                <div class="btn-card-body">
                  <div class="grid-2col">
                    <el-form-item label="按钮文案">
                      <el-input v-model="btn.text" placeholder="例如：查询/提交" clearable />
                    </el-form-item>
                    <el-form-item label="色彩风格">
                      <el-select v-model="btn.type" style="width: 100%;">
                        <el-option label="默认灰 (default)" value="default" />
                        <el-option label="主色蓝 (primary)" value="primary" />
                        <el-option label="成功绿 (success)" value="success" />
                        <el-option label="警示黄 (warning)" value="warning" />
                        <el-option label="危险红 (danger)" value="danger" />
                        <el-option label="信息浅 (info)" value="info" />
                      </el-select>
                    </el-form-item>
                  </div>

                  <div class="grid-2col">
                    <el-form-item label="触发动作 (action)">
                      <el-select v-model="btn.action" style="width: 100%;">
                        <el-option label="提交/保存 (submit)" value="submit" />
                        <el-option label="重置表单 (reset)" value="reset" />
                        <el-option label="自定义脚本 (custom)" value="custom" />
                        <el-option label="链接跳转 (link)" value="link" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="按钮图标 (icon)">
                      <el-select v-model="btn.icon" placeholder="可选图标" clearable filterable style="width: 100%;">
                        <el-option label="无图标" value="" />
                        <el-option label="勾选 (Check)" value="Check" />
                        <el-option label="新增 (Plus)" value="Plus" />
                        <el-option label="刷新 (Refresh)" value="Refresh" />
                        <el-option label="搜索 (Search)" value="Search" />
                        <el-option label="删除 (Delete)" value="Delete" />
                        <el-option label="编辑 (Edit)" value="Edit" />
                        <el-option label="下载 (Download)" value="Download" />
                        <el-option label="设置 (Setting)" value="Setting" />
                        <el-option label="链接 (Link)" value="Link" />
                        <el-option label="箭头 (ArrowRight)" value="ArrowRight" />
                      </el-select>
                    </el-form-item>
                  </div>

                  <div class="grid-2col">
                    <el-form-item label="朴素风格 (plain)">
                      <el-switch v-model="btn.plain" />
                    </el-form-item>
                    <el-form-item label="圆角样式 (round)">
                      <el-switch v-model="btn.round" />
                    </el-form-item>
                  </div>

                  <!-- 1. 提交/保存 (submit) 动作专属配置 -->
                  <div v-if="btn.action === 'submit'" class="btn-action-panel submit-panel">
                    <div class="action-panel-header">
                      <el-icon style="color: #10b981;"><CircleCheck /></el-icon>
                      <span class="action-panel-title">提交/保存动作配置</span>
                    </div>

                    <el-form-item label="提交目标业务表" style="margin-bottom: 8px;">
                      <el-select
                        v-model="btn.submitTargetTable"
                        placeholder="默认绑定当前主表"
                        filterable
                        clearable
                        style="width: 100%;"
                      >
                        <el-option
                          v-for="m in modelTableOptions"
                          :key="m.tableName"
                          :label="m.tableComment ? `${m.tableComment} (${m.tableName})` : m.tableName"
                          :value="m.tableName"
                        />
                      </el-select>
                      <div class="action-field-hint">未指定时自动提交至主表 ({{ store.template.tableName || '当前模块主表' }})</div>
                    </el-form-item>

                    <div class="grid-2col" style="margin-bottom: 0;">
                      <el-form-item label="保存成功后行为">
                        <el-select v-model="btn.submitSuccessAction" placeholder="选择行为" style="width: 100%;">
                          <el-option label="提示并留在当前页" value="stay" />
                          <el-option label="提示并重置清空表单" value="reset" />
                          <el-option label="提示并返回上一页" value="back" />
                        </el-select>
                      </el-form-item>
                      <el-form-item label="前置表单校验">
                        <el-switch v-model="btn.validateBeforeSubmit" active-text="强制" inactive-text="跳过" />
                      </el-form-item>
                    </div>
                  </div>

                  <!-- 2. 重置表单 (reset) 动作专属配置 -->
                  <div v-else-if="btn.action === 'reset'" class="btn-action-panel reset-panel">
                    <div class="action-panel-header">
                      <el-icon style="color: #6366f1;"><RefreshRight /></el-icon>
                      <span class="action-panel-title">重置表单配置</span>
                    </div>
                    <div class="action-panel-desc">
                      点击后将自动执行表单 <code>resetFields()</code>，清空全部输入字段并恢复初始值。
                    </div>
                    <el-form-item label="执行前二次确认" style="margin-bottom: 0;">
                      <el-switch v-model="btn.needConfirm" active-text="弹窗确认" inactive-text="直接重置" />
                    </el-form-item>
                  </div>

                  <!-- 3. 自定义脚本 (custom) 动作专属配置 -->
                  <div v-else-if="btn.action === 'custom'" class="btn-action-panel custom-panel">
                    <div class="action-panel-header">
                      <el-icon style="color: #f59e0b;"><Edit /></el-icon>
                      <span class="action-panel-title">自定义 JavaScript 逻辑</span>
                    </div>

                    <div class="custom-script-presets">
                      <span class="preset-label">快捷模板:</span>
                      <el-button link type="primary" size="small" @click="applyCustomScriptPreset(btn, 'draft')">暂存本地草稿</el-button>
                      <el-button link type="primary" size="small" @click="applyCustomScriptPreset(btn, 'log')">控制台打印</el-button>
                      <el-button link type="primary" size="small" @click="applyCustomScriptPreset(btn, 'notice')">消息提示</el-button>
                    </div>

                    <el-input
                      v-model="btn.customScript"
                      type="textarea"
                      :rows="4"
                      placeholder="// 编写点击逻辑，内置支持访问 formData, ElMessage 等&#10;console.log('当前表单数据:', formData);&#10;ElMessage.success('操作已执行');"
                      style="font-family: monospace; font-size: 12px;"
                    />
                  </div>

                  <!-- 4. 链接跳转 (link) 动作专属配置 -->
                  <div v-else-if="btn.action === 'link'" class="btn-action-panel link-panel">
                    <div class="action-panel-header">
                      <el-icon style="color: #3b82f6;"><Link /></el-icon>
                      <span class="action-panel-title">链接跳转配置</span>
                    </div>

                    <el-form-item label="目标地址 (URL / 路由路径)" style="margin-bottom: 8px;">
                      <el-input
                        v-model="btn.linkUrl"
                        placeholder="例如：/dynamic/lc_annual_plan_pl/edu-desk 或 https://..."
                        clearable
                      />
                    </el-form-item>

                    <div class="grid-2col" style="margin-bottom: 0;">
                      <el-form-item label="打开方式">
                        <el-select v-model="btn.linkTarget" style="width: 100%;">
                          <el-option label="当前页面跳转 (_self)" value="_self" />
                          <el-option label="新标签页打开 (_blank)" value="_blank" />
                        </el-select>
                      </el-form-item>
                      <el-form-item label="携带表单参数">
                        <el-switch v-model="btn.linkWithParams" active-text="是" inactive-text="否" />
                      </el-form-item>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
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
            <!-- 当前绑定状态与弹窗触发操作栏 -->
            <div class="ds-status-bar">
              <div class="ds-status-left">
                <span class="ds-card-title">绑定数据接口:</span>
                <el-tag v-if="ensureProps().serviceCode" type="success" size="small" effect="dark">已绑定</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未绑定</el-tag>
              </div>

              <div class="ds-status-actions">
                <el-button
                  type="primary"
                  size="small"
                  :icon="Search"
                  @click="openDsSelectDialog"
                >
                  {{ ensureProps().serviceCode ? '更换服务' : '选择服务' }}
                </el-button>
                <el-button
                  v-if="ensureProps().serviceCode"
                  type="danger"
                  link
                  size="small"
                  @click="unbindDataService"
                >
                  解绑
                </el-button>
              </div>
            </div>

            <!-- 服务详情展示区（通栏独占卡片，横向空间充裕不折行） -->
            <div v-if="ensureProps().serviceCode" class="ds-active-card">
              <div class="ds-active-name-row">
                <el-icon class="ds-active-icon"><Connection /></el-icon>
                <span class="ds-active-name" :title="getServiceDisplayName(ensureProps().serviceCode)">
                  {{ getServiceDisplayName(ensureProps().serviceCode) }}
                </span>
              </div>
              <div class="ds-active-code-row">
                <span class="ds-active-code">{{ ensureProps().serviceCode }}</span>
                <span class="ds-active-badge">SQL 数据服务</span>
              </div>
            </div>

            <!-- 快捷下拉切换 -->
            <el-form-item label="快捷切换服务" style="margin-top: 10px; margin-bottom: 8px;">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="可通过弹窗选择或下拉快速切换"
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
                type="success"
                plain
                :loading="dsTesting"
                :disabled="!ensureProps().serviceCode"
                @click="testDataServiceExecution"
              >
                <el-icon><Connection /></el-icon> 测试接口取数
              </el-button>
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

      <!-- ================= 18. 图表统计 (barchart, linechart, piechart, radarchart, scatterchart) ================= -->
      <template v-else-if="['barchart', 'linechart', 'piechart', 'radarchart', 'radar', 'scatterchart', 'scatter'].includes(item.displayType)">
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
            <!-- 当前绑定状态与弹窗触发操作栏 -->
            <div class="ds-status-bar">
              <div class="ds-status-left">
                <span class="ds-card-title">绑定数据接口:</span>
                <el-tag v-if="ensureProps().serviceCode" type="success" size="small" effect="dark">已绑定</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未绑定</el-tag>
              </div>

              <div class="ds-status-actions">
                <el-button
                  type="primary"
                  size="small"
                  :icon="Search"
                  @click="openDsSelectDialog"
                >
                  {{ ensureProps().serviceCode ? '更换服务' : '选择服务' }}
                </el-button>
                <el-button
                  v-if="ensureProps().serviceCode"
                  type="danger"
                  link
                  size="small"
                  @click="unbindDataService"
                >
                  解绑
                </el-button>
              </div>
            </div>

            <!-- 服务详情展示区（通栏独占卡片，横向空间充裕不折行） -->
            <div v-if="ensureProps().serviceCode" class="ds-active-card">
              <div class="ds-active-name-row">
                <el-icon class="ds-active-icon"><Connection /></el-icon>
                <span class="ds-active-name" :title="getServiceDisplayName(ensureProps().serviceCode)">
                  {{ getServiceDisplayName(ensureProps().serviceCode) }}
                </span>
              </div>
              <div class="ds-active-code-row">
                <span class="ds-active-code">{{ ensureProps().serviceCode }}</span>
                <span class="ds-active-badge">SQL 数据服务</span>
              </div>
            </div>

            <!-- 快捷下拉切换 -->
            <el-form-item label="快捷切换服务" style="margin-top: 10px; margin-bottom: 8px;">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="可通过弹窗选择或下拉快速切换"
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
                type="success"
                plain
                :loading="dsTesting"
                :disabled="!ensureProps().serviceCode"
                @click="testDataServiceExecution"
              >
                <el-icon><Connection /></el-icon> 测试接口取数
              </el-button>
            </div>

            <!-- 数据测试结果就地展示抽屉/折叠卡片 -->
            <div v-if="dsTestResult" class="ds-preview-box">
              <div class="ds-preview-header">
                <span class="preview-title">接口数据预览 (共 {{ dsTestResult.length }} 条)</span>
                <el-button link type="primary" size="small" @click="dsTestResult = null">收起</el-button>
              </div>
              <div v-if="detectedFields.length" class="ds-preview-fields">
                <span class="fields-label">检测到列 (点击快捷映射):</span>
                <el-tag
                  v-for="col in detectedFields"
                  :key="col"
                  size="small"
                  effect="plain"
                  class="field-tag"
                  style="cursor: pointer;"
                  @click="applyChartField(col)"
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

      <!-- ================= 18.5 图谱与图分析 (AntV 全矩阵组件) ================= -->
      <template v-else-if="['orgtree', 'datalineage', 'relationgraph', 'sankey', 'fishbone', 'radialtree', 'clustergraph', 'pipeline', 'flylinemap', 'heatmap', 'pivotsheet'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">图谱外观与布局配置</div>

          <el-form-item label="图谱标题">
            <el-input v-model="ensureProps().title" placeholder="请输入图谱卡片标题" clearable />
          </el-form-item>

          <el-form-item label="副标题/说明">
            <el-input v-model="ensureProps().subTitle" placeholder="可选副标题描述" clearable />
          </el-form-item>

          <el-form-item label="画布高度 (px)">
            <el-slider
              v-model="ensureProps().height"
              :min="240"
              :max="800"
              :step="20"
              show-input
            />
          </el-form-item>

          <el-form-item v-if="item.displayType === 'orgtree'" label="排版方向">
            <el-radio-group v-model="ensureProps().direction" size="small">
              <el-radio-button value="TB">从上到下 (TB)</el-radio-button>
              <el-radio-button value="LR">从左到右 (LR)</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="数据模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button value="mock">静态演示图谱</el-radio-button>
              <el-radio-button value="service">动态数据服务</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- 绑定数据服务 -->
          <div v-if="(ensureProps().dataSourceMode || 'mock') === 'service'" class="ds-binding-card">
            <div class="ds-status-bar">
              <div class="ds-status-left">
                <span class="ds-card-title">绑定数据接口:</span>
                <el-tag v-if="ensureProps().serviceCode" type="success" size="small" effect="dark">已绑定</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未绑定</el-tag>
              </div>
              <div class="ds-status-actions">
                <el-button type="primary" size="small" :icon="Search" @click="openDsSelectDialog">
                  {{ ensureProps().serviceCode ? '更换服务' : '选择服务' }}
                </el-button>
                <el-button v-if="ensureProps().serviceCode" type="danger" link size="small" @click="unbindDataService">
                  解绑
                </el-button>
              </div>
            </div>
            <div v-if="ensureProps().serviceCode" class="ds-active-card">
              <div class="ds-active-name-row">
                <el-icon class="ds-active-icon"><Connection /></el-icon>
                <span class="ds-active-name">{{ getServiceDisplayName(ensureProps().serviceCode) }}</span>
              </div>
              <div class="ds-active-code-row">
                <span class="ds-active-code">{{ ensureProps().serviceCode }}</span>
                <span class="ds-active-badge">SQL 数据服务</span>
              </div>
            </div>
          </div>

          <!-- 对应数据格式规范与协议 (JSON 契约) -->
          <div v-if="currentGraphContract" class="data-contract-card">
            <div class="contract-card-header">
              <div class="contract-title-left">
                <span class="contract-title">数据格式规范 (JSON 契约)</span>
                <el-tag size="small" type="primary" effect="plain">{{ currentGraphContract.category }}</el-tag>
              </div>
              <el-button
                type="primary"
                link
                size="small"
                :icon="DocumentCopy"
                @click="copyContractSampleJson"
              >
                复制示例 JSON
              </el-button>
            </div>

            <div class="contract-shape-row">
              <span class="shape-label">数据结构：</span>
              <span class="shape-desc">{{ currentGraphContract.shape }}</span>
            </div>

            <div class="contract-sql-tip">
              <el-icon color="#E6A23C"><InfoFilled /></el-icon>
              <span>{{ currentGraphContract.sqlTip }}</span>
            </div>

            <!-- 核心字段规范表格 -->
            <div class="contract-fields-wrap">
              <div class="fields-table-header">字段协议说明：</div>
              <el-table
                :data="currentGraphContract.fields"
                size="small"
                border
                stripe
                style="width: 100%; margin-top: 6px;"
              >
                <el-table-column prop="name" label="字段名称" min-width="95">
                  <template #default="{ row }">
                    <span class="contract-field-code">{{ row.name }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="type" label="类型" width="68">
                  <template #default="{ row }">
                    <el-tag size="small" type="info" effect="plain" class="type-tag">{{ row.type }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="required" label="必填" width="46" align="center">
                  <template #default="{ row }">
                    <span :class="row.required ? 'req-tag' : 'opt-tag'">{{ row.required ? '是' : '否' }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="desc" label="业务说明" min-width="110">
                  <template #default="{ row }">
                    <span class="contract-desc-text">{{ row.desc }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <!-- 标准示例数据预览 -->
            <el-collapse class="contract-sample-collapse" style="margin-top: 10px;">
              <el-collapse-item title="查看标准示例数据格式 (JSON)">
                <div class="contract-json-box">
                  <pre><code>{{ JSON.stringify(currentGraphContract.sample, null, 2) }}</code></pre>
                </div>
              </el-collapse-item>
            </el-collapse>
          </div>
        </div>
      </template>

      <!-- ================= 18.8 流程与规则组件 (audit, task, rule, spaceResource, timeResource) ================= -->
      <template v-else-if="['audit', 'task', 'rule', 'spaceResource', 'timeResource'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">流程与规则配置</div>

          <el-form-item label="组件标题">
            <el-input v-model="ensureProps().title" placeholder="请输入卡片标题" clearable />
          </el-form-item>

          <el-form-item label="副标题/说明">
            <el-input v-model="ensureProps().subTitle" placeholder="可选副标题说明" clearable />
          </el-form-item>

          <el-form-item v-if="['task', 'spaceResource', 'timeResource'].includes(item.displayType)" label="卡片高度 (px)">
            <el-slider
              v-model="ensureProps().height"
              :min="150"
              :max="600"
              :step="10"
              show-input
            />
          </el-form-item>

          <el-form-item v-if="item.displayType === 'audit'" label="当前流转步骤">
            <el-input-number v-model="ensureProps().currentStep" :min="1" :max="10" size="small" />
          </el-form-item>

          <el-form-item v-if="item.displayType === 'rule'" label="规则名称">
            <el-input v-model="ensureProps().ruleName" placeholder="如：表单数据白名单规则" clearable />
          </el-form-item>

          <!-- 数据模式切换 -->
          <el-form-item label="数据来源模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button label="service">动态数据服务</el-radio-button>
              <el-radio-button label="mock">静态演示数据</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- 绑定数据服务选择框 -->
          <div v-if="(ensureProps().dataSourceMode || 'service') === 'service'" class="ds-binding-card">
            <div class="ds-status-bar">
              <div class="ds-status-left">
                <span class="ds-card-title">绑定数据接口:</span>
                <el-tag v-if="ensureProps().serviceCode" type="success" size="small" effect="dark">已绑定</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未绑定</el-tag>
              </div>
              <div class="ds-status-actions">
                <el-button type="primary" size="small" :icon="Search" @click="openDsSelectDialog">
                  {{ ensureProps().serviceCode ? '更换服务' : '选择服务' }}
                </el-button>
                <el-button v-if="ensureProps().serviceCode" type="danger" link size="small" @click="unbindDataService">
                  解绑
                </el-button>
              </div>
            </div>

            <div v-if="ensureProps().serviceCode" class="ds-active-card">
              <div class="ds-active-name-row">
                <el-icon class="ds-active-icon"><Connection /></el-icon>
                <span class="ds-active-name" :title="getServiceDisplayName(ensureProps().serviceCode)">
                  {{ getServiceDisplayName(ensureProps().serviceCode) }}
                </span>
              </div>
              <div class="ds-active-code-row">
                <span class="ds-active-code">{{ ensureProps().serviceCode }}</span>
                <span class="ds-active-badge">SQL 数据服务</span>
              </div>
            </div>

            <el-form-item label="选择服务接口" class="ds-select-form-item">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="请选择或输入数据服务编码"
                filterable
                clearable
                style="width: 100%"
                @change="handleDataServiceChange"
              >
                <el-option
                  v-for="ds in dataServiceOptions"
                  :key="ds.code"
                  :label="`${ds.name} (${ds.code})`"
                  :value="ds.code"
                >
                  <div class="ds-opt-item">
                    <span class="ds-opt-name">{{ ds.name }}</span>
                    <span class="ds-opt-code">{{ ds.code }}</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>

            <div class="ds-action-btn-row">
              <el-button
                type="success"
                size="small"
                plain
                :icon="Check"
                :disabled="!ensureProps().serviceCode"
                @click="testDataServiceExecution"
              >
                测试数据服务执行
              </el-button>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 19. 数据列表 (datalist) ================= -->
      <template v-else-if="item.displayType === 'datalist'">
        <div class="prop-sub-section">
          <div class="section-title">数据列表与数据服务绑定</div>

          <el-form-item label="数据来源模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button label="service">动态数据服务</el-radio-button>
              <el-radio-button label="mock">静态演示数据</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <div v-if="(ensureProps().dataSourceMode || 'service') === 'service'" class="ds-binding-card">
            <div class="ds-status-bar">
              <div class="ds-status-left">
                <span class="ds-card-title">绑定数据接口:</span>
                <el-tag v-if="ensureProps().serviceCode" type="success" size="small" effect="dark">已绑定</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">未绑定</el-tag>
              </div>
              <div class="ds-status-actions">
                <el-button type="primary" size="small" :icon="Search" @click="openDsSelectDialog">
                  {{ ensureProps().serviceCode ? '更换服务' : '选择服务' }}
                </el-button>
                <el-button
                  v-if="ensureProps().serviceCode"
                  type="danger"
                  link
                  size="small"
                  @click="unbindDataService"
                >
                  解绑
                </el-button>
              </div>
            </div>

            <div v-if="ensureProps().serviceCode" class="ds-active-card">
              <div class="ds-active-name-row">
                <el-icon class="ds-active-icon"><Connection /></el-icon>
                <span class="ds-active-name" :title="getServiceDisplayName(ensureProps().serviceCode)">
                  {{ getServiceDisplayName(ensureProps().serviceCode) }}
                </span>
              </div>
              <div class="ds-active-code-row">
                <span class="ds-active-code">{{ ensureProps().serviceCode }}</span>
                <span class="ds-active-badge">SQL 数据服务</span>
              </div>
            </div>

            <el-form-item label="快捷切换服务" style="margin-top: 10px; margin-bottom: 8px;">
              <el-select
                v-model="ensureProps().serviceCode"
                placeholder="可通过弹窗选择或下拉快速切换"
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

            <div class="options-manager-card">
              <div class="opt-header">
                <span class="opt-title">查询体参数 ({{ ensureQueryBodyList().length }})</span>
                <el-button type="primary" link size="small" @click="addQueryBodyEntry">
                  <el-icon><Plus /></el-icon> 新增参数
                </el-button>
              </div>
              <div class="field-tip" style="margin-bottom: 6px;">
                以键值对配置 POST 请求体，例如 pageNum / pageSize / status。
              </div>
              <div v-if="!ensureQueryBodyList().length" class="field-tip" style="margin-bottom: 6px;">
                暂无参数，点击「新增参数」添加。
              </div>
              <div class="opt-list">
                <div
                  v-for="(row, idx) in ensureQueryBodyList()"
                  :key="'qb-' + idx"
                  class="opt-row col-config-row"
                >
                  <el-input
                    v-model="row.key"
                    placeholder="参数名"
                    size="small"
                    class="opt-input-value"
                    @input="syncQueryBodyParams"
                  />
                  <el-input
                    v-model="row.value"
                    placeholder="参数值"
                    size="small"
                    class="opt-input-label"
                    @input="syncQueryBodyParams"
                  />
                  <el-button link type="danger" size="small" @click="removeQueryBodyEntry(idx)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
              </div>
            </div>

            <div class="ds-test-action-bar">
              <el-button
                size="small"
                type="success"
                plain
                :loading="dsTesting"
                :disabled="!ensureProps().serviceCode"
                @click="testDataListServiceExecution"
              >
                <el-icon><Connection /></el-icon> 测试接口取数
              </el-button>
              <el-button
                size="small"
                type="primary"
                plain
                :disabled="!detectedFields.length"
                @click="applyDetectedFieldsToDataList"
              >
                一键填充列/详情字段
              </el-button>
            </div>

            <div v-if="dsTestResult" class="ds-preview-box">
              <div class="ds-preview-header">
                <span class="preview-title">接口数据预览 (共 {{ dsTestResult.length }} 条)</span>
                <el-button link type="primary" size="small" @click="dsTestResult = null">收起</el-button>
              </div>
              <div v-if="detectedFields.length" class="ds-preview-fields">
                <span class="fields-label">检测到列 (点击填入标题字段):</span>
                <el-tag
                  v-for="col in detectedFields"
                  :key="col"
                  size="small"
                  effect="plain"
                  class="field-tag"
                  style="cursor: pointer;"
                  @click="ensureProps().titleField = col"
                >{{ col }}</el-tag>
              </div>
              <pre class="ds-json-view">{{ JSON.stringify(dsTestResult.slice(0, 3), null, 2) }}</pre>
            </div>
          </div>

          <el-form-item label="数据样式">
            <el-select v-model="ensureProps().listStyle" style="width: 100%;">
              <el-option label="表格" value="table" />
              <el-option label="卡片" value="card" />
              <el-option label="折叠面板" value="collapse" />
              <el-option label="图文" value="imageText" />
              <el-option label="日历" value="calendar" />
              <el-option label="甘特图" value="gantt" />
              <el-option label="画廊" value="gallery" />
              <el-option label="地图" value="map" />
            </el-select>
          </el-form-item>

          <el-form-item label="列表标题">
            <el-input v-model="ensureProps().title" placeholder="数据列表标题" clearable />
          </el-form-item>

          <el-form-item label="区域高度 (px)">
            <el-slider v-model="ensureProps().height" :min="240" :max="720" :step="20" show-input />
          </el-form-item>

          <div class="grid-2col">
            <el-form-item label="标题字段">
              <el-input v-model="ensureProps().titleField" placeholder="title" clearable />
            </el-form-item>
            <el-form-item label="副标题字段">
              <el-input v-model="ensureProps().subtitleField" placeholder="subtitle" clearable />
            </el-form-item>
          </div>

          <template v-if="['imageText', 'gallery', 'card'].includes(ensureProps().listStyle || 'table')">
            <div class="grid-2col">
              <el-form-item label="图片字段">
                <el-input v-model="ensureProps().imageField" placeholder="image" clearable />
              </el-form-item>
              <el-form-item v-if="ensureProps().listStyle === 'imageText'" label="正文字段">
                <el-input v-model="ensureProps().contentField" placeholder="content" clearable />
              </el-form-item>
            </div>
          </template>

          <template v-if="ensureProps().listStyle === 'collapse'">
            <el-form-item label="分组字段">
              <el-input v-model="ensureProps().groupField" placeholder="留空则按标题首字分组" clearable />
            </el-form-item>
          </template>

          <template v-if="ensureProps().listStyle === 'calendar'">
            <el-form-item label="日期字段">
              <el-input v-model="ensureProps().dateField" placeholder="date" clearable />
            </el-form-item>
          </template>

          <template v-if="ensureProps().listStyle === 'gantt'">
            <div class="grid-2col">
              <el-form-item label="任务名字段">
                <el-input v-model="ensureProps().taskNameField" placeholder="taskName" clearable />
              </el-form-item>
              <el-form-item label="进度字段">
                <el-input v-model="ensureProps().progressField" placeholder="progress" clearable />
              </el-form-item>
              <el-form-item label="开始日期">
                <el-input v-model="ensureProps().startDateField" placeholder="startDate" clearable />
              </el-form-item>
              <el-form-item label="结束日期">
                <el-input v-model="ensureProps().endDateField" placeholder="endDate" clearable />
              </el-form-item>
            </div>
          </template>

          <template v-if="ensureProps().listStyle === 'map'">
            <div class="grid-2col">
              <el-form-item label="经度字段">
                <el-input v-model="ensureProps().lngField" placeholder="lng" clearable />
              </el-form-item>
              <el-form-item label="纬度字段">
                <el-input v-model="ensureProps().latField" placeholder="lat" clearable />
              </el-form-item>
              <el-form-item label="图标类型字段">
                <el-input v-model="ensureProps().iconField" placeholder="icon" clearable />
              </el-form-item>
            </div>
            <el-form-item label="图标映射 JSON">
              <el-input
                :model-value="iconMapJson"
                type="textarea"
                :rows="3"
                placeholder='{"事故":"/icons/accident.png","巡检":"/icons/inspect.png"}'
                @update:model-value="onIconMapJsonInput"
              />
            </el-form-item>
          </template>

          <!-- 列表列字段自定义（增删改、排序、改名） -->
          <div v-if="(ensureProps().listStyle || 'table') === 'table'" class="options-manager-card" style="margin-bottom: 12px;">
            <div class="opt-header">
              <span class="opt-title">表格操作列配置</span>
              <el-switch
                v-model="ensureProps().showActions"
                active-text="开启操作列"
                size="small"
              />
            </div>
            <div v-if="ensureProps().showActions" style="margin-top: 10px;">
              <el-form-item label="编辑/查看跳转路由">
                <el-input
                  v-model="ensureProps().editRoute"
                  placeholder="如 /dynamic/lc_test/v_star_form"
                  clearable
                />
              </el-form-item>
              <el-form-item label="关联业务表名">
                <el-select
                  v-model="ensureProps().tableName"
                  filterable
                  allow-create
                  default-first-option
                  placeholder="选择或输入物理表名（用于删除接口）"
                  style="width: 100%;"
                >
                  <el-option
                    v-for="m in modelTableOptions"
                    :key="m.tableName"
                    :label="m.tableComment ? `${m.tableComment} (${m.tableName})` : m.tableName"
                    :value="m.tableName"
                  />
                </el-select>
              </el-form-item>
              <div class="field-tip">
                开启后表格右侧显示固定操作列：<br/>
                · <b>编辑</b>：跳转至 <code>{editRoute}?id={row.id}</code><br/>
                · <b>查看</b>：跳转至 <code>{editRoute}?id={row.id}&mode=view</code><br/>
                · <b>删除</b>：弹窗确认后调用 <code>DELETE /lowCode/data/{tableName}/{id}</code> 局部刷新。
              </div>
            </div>
          </div>

          <!-- 列表列字段自定义（增删改、排序、改名） -->
          <div class="options-manager-card">
            <div class="opt-header">
              <span class="opt-title">列表列字段 ({{ (ensureProps().columns || []).length }})</span>
              <div class="opt-header-actions">
                <el-button
                  type="success"
                  link
                  size="small"
                  :disabled="!detectedFields.length"
                  @click="applyDetectedFieldsToDataList"
                >
                  从接口填充
                </el-button>
                <el-button type="primary" link size="small" @click="addDataListColumn">
                  <el-icon><Plus /></el-icon> 新增列
                </el-button>
              </div>
            </div>
            <div v-if="detectedFields.length" class="ds-preview-fields" style="margin-bottom: 8px;">
              <span class="fields-label">快捷追加检测列:</span>
              <el-tag
                v-for="col in detectedFields"
                :key="'add-col-' + col"
                size="small"
                effect="plain"
                class="field-tag"
                style="cursor: pointer;"
                @click="appendDetectedColumn(col)"
              >+ {{ col }}</el-tag>
            </div>
            <div v-if="!(ensureProps().columns || []).length" class="field-tip" style="margin-bottom: 6px;">
              暂无列配置。可点「从接口填充」或「新增列」；表格/卡片会按此处列展示。
            </div>
            <div class="opt-list">
              <div
                v-for="(col, idx) in ensureProps().columns || []"
                :key="'dl-col-' + idx"
                class="opt-row col-config-row"
              >
                <el-input
                  v-model="col.field"
                  placeholder="字段名 field"
                  size="small"
                  class="opt-input-value"
                />
                <el-input
                  v-model="col.label"
                  placeholder="显示名 label"
                  size="small"
                  class="opt-input-label"
                />
                <el-input
                  v-model="col.width"
                  placeholder="宽"
                  size="small"
                  class="opt-input-width"
                />
                <el-button
                  link
                  size="small"
                  :disabled="idx === 0"
                  @click="moveDataListColumn(idx, -1)"
                >
                  <el-icon><ArrowUp /></el-icon>
                </el-button>
                <el-button
                  link
                  size="small"
                  :disabled="idx >= (ensureProps().columns || []).length - 1"
                  @click="moveDataListColumn(idx, 1)"
                >
                  <el-icon><ArrowDown /></el-icon>
                </el-button>
                <el-button link type="danger" size="small" @click="removeDataListColumn(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>

          <!-- 详情字段同样可增删改 -->
          <div class="options-manager-card" style="margin-top: 10px;">
            <div class="opt-header">
              <span class="opt-title">详情展示字段 ({{ (ensureProps().detailFields || []).length }})</span>
              <div class="opt-header-actions">
                <el-button type="primary" link size="small" @click="syncDetailFieldsFromColumns">
                  同步自列表列
                </el-button>
                <el-button type="primary" link size="small" @click="addDataListDetailField">
                  <el-icon><Plus /></el-icon> 新增
                </el-button>
              </div>
            </div>
            <div v-if="!(ensureProps().detailFields || []).length" class="field-tip" style="margin-bottom: 6px;">
              未配置时详情抽屉展示当前行全部字段。
            </div>
            <div class="opt-list">
              <div
                v-for="(col, idx) in ensureProps().detailFields || []"
                :key="'dl-detail-' + idx"
                class="opt-row col-config-row"
              >
                <el-input
                  v-model="col.field"
                  placeholder="字段名 field"
                  size="small"
                  class="opt-input-value"
                />
                <el-input
                  v-model="col.label"
                  placeholder="显示名 label"
                  size="small"
                  class="opt-input-label"
                />
                <el-button
                  link
                  size="small"
                  :disabled="idx === 0"
                  @click="moveDataListDetailField(idx, -1)"
                >
                  <el-icon><ArrowUp /></el-icon>
                </el-button>
                <el-button
                  link
                  size="small"
                  :disabled="idx >= (ensureProps().detailFields || []).length - 1"
                  @click="moveDataListDetailField(idx, 1)"
                >
                  <el-icon><ArrowDown /></el-icon>
                </el-button>
                <el-button link type="danger" size="small" @click="removeDataListDetailField(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ================= 20. 卡片容器 (cards) ================= -->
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



      <!-- ================= 增补. 自定义循环体 (custom) ================= -->
      <template v-else-if="item.displayType === 'custom'">
        <div class="prop-sub-section">
          <div class="section-title">自定义循环体专有配置</div>

          <el-form-item label="数据源模式">
            <el-radio-group v-model="ensureProps().dataSourceMode" size="small">
              <el-radio-button label="mock">静态演示数据</el-radio-button>
              <el-radio-button label="service">低代码数据服务</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- 数据服务选择模式 -->
          <template v-if="ensureProps().dataSourceMode === 'service'">
            <el-form-item label="绑定数据服务 (SysLcDataService)">
              <div style="display: flex; gap: 8px;">
                <el-input v-model="ensureProps().serviceCode" placeholder="请输入或选择数据服务编码" clearable style="flex: 1;" />
                <el-button type="primary" @click="openDataServiceSelector">选择</el-button>
              </div>
            </el-form-item>
          </template>

          <!-- 容器排版参数 -->
          <div class="grid-2col">
            <el-form-item label="网格排列列数">
              <el-select v-model="ensureProps().columns" style="width: 100%;">
                <el-option label="1 列 (单列纵向列表)" :value="1" />
                <el-option label="2 列 (双列卡片流)" :value="2" />
                <el-option label="3 列 (三列矩阵流)" :value="3" />
                <el-option label="4 列 (四列大屏卡片)" :value="4" />
                <el-option label="6 列 (六列紧凑展示)" :value="6" />
              </el-select>
            </el-form-item>

            <el-form-item label="卡片间距 (px)">
              <el-input-number v-model="ensureProps().gap" :min="0" :max="40" :step="4" style="width: 100%;" />
            </el-form-item>
          </div>

          <!-- 循环体变量快捷药丸 -->
          <el-form-item label="快捷插入字段变量 (点击插入)">
            <div class="loop-var-pills">
              <el-tag
                v-for="v in ['{{ item.title }}', '{{ item.status }}', '{{ item.description }}', '{{ item.author }}', '{{ item.date }}', '{{ index + 1 }}']"
                :key="v"
                class="var-pill-tag"
                type="primary"
                effect="light"
                @click="appendVariableToTemplate(v)"
              >
                + {{ v }}
              </el-tag>
            </div>
          </el-form-item>

          <!-- 手写循环体 HTML 模板 -->
          <el-form-item label="手写循环体 HTML 模板">
            <template #label>
              <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
                <span>手写循环体 HTML 模板</span>
                <el-button link type="primary" size="small" @click="resetCustomTemplate">还原示例</el-button>
              </div>
            </template>
            <el-input
              v-model="ensureProps().loopTemplate"
              type="textarea"
              :rows="8"
              placeholder="在此手写单个循环项的 HTML 代码，支持内联样式与 {{ item.字段名 }} 插值"
              class="code-textarea"
            />
          </el-form-item>

          <!-- 静态 Mock 数据源 (JSON 数组) -->
          <template v-if="ensureProps().dataSourceMode !== 'service'">
            <el-form-item label="静态演示数据 (JSON 数组)">
              <template #label>
                <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
                  <span>静态演示数据 (JSON 数组)</span>
                  <el-button link type="primary" size="small" @click="formatMockJson">格式化</el-button>
                </div>
              </template>
              <el-input
                v-model="ensureProps().mockDataJson"
                type="textarea"
                :rows="6"
                placeholder="请输入标准 JSON 数组，如 [ { title: '...' } ]"
                class="code-textarea"
              />
            </el-form-item>
          </template>
        </div>
      </template>
      <!-- ================= 增补. 走马灯轮播 (carousel) ================= -->
      <template v-else-if="item.displayType === 'carousel'">
        <div class="prop-sub-section">
          <div class="section-title">走马灯轮播专有配置</div>

          <el-form-item label="幻灯片高度 (px)">
            <el-input-number v-model="ensureProps().height" :min="100" :max="800" :step="20" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="自动切换间隔 (ms)">
            <el-input-number v-model="ensureProps().interval" :min="1000" :max="20000" :step="500" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="自动轮播切换">
            <el-switch v-model="ensureProps().autoplay" active-text="开启" inactive-text="关闭" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 步骤条 (steps) ================= -->
      <template v-else-if="item.displayType === 'steps'">
        <div class="prop-sub-section">
          <div class="section-title">步骤条专有配置</div>

          <el-form-item label="当前激活步骤序号">
            <el-input-number v-model="ensureProps().active" :min="0" :max="10" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="完成状态标识 (finish-status)">
            <el-select v-model="ensureProps().finishStatus" placeholder="请选择" style="width: 100%;">
              <el-option label="成功 (success)" value="success" />
              <el-option label="处理中 (process)" value="process" />
              <el-option label="警告 (warning)" value="warning" />
              <el-option label="错误 (error)" value="error" />
            </el-select>
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 时间线 (timeline) ================= -->
      <template v-else-if="item.displayType === 'timeline'">
        <div class="prop-sub-section">
          <div class="section-title">时间线专有配置</div>

          <el-form-item label="时间倒序排列 (reverse)">
            <el-switch v-model="ensureProps().reverse" active-text="倒序" inactive-text="正序" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 进度条 (progress) ================= -->
      <template v-else-if="item.displayType === 'progress'">
        <div class="prop-sub-section">
          <div class="section-title">进度条专有配置</div>

          <el-form-item label="当前进度百分比 (%)">
            <el-slider v-model="item.defaultValue" :min="0" :max="100" show-input />
          </el-form-item>

          <el-form-item label="进度条线宽 (px)">
            <el-input-number v-model="ensureProps().strokeWidth" :min="4" :max="32" style="width: 100%;" />
          </el-form-item>

          <el-form-item label="进度状态主题">
            <el-select v-model="ensureProps().status" placeholder="默认状态" clearable style="width: 100%;">
              <el-option label="默认主要色 (primary)" value="primary" />
              <el-option label="成功 (success)" value="success" />
              <el-option label="警告 (warning)" value="warning" />
              <el-option label="异常 (exception)" value="exception" />
            </el-select>
          </el-form-item>

          <el-form-item label="显示百分比数值文本">
            <el-switch v-model="ensureProps().showText" active-text="显示" inactive-text="隐藏" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 内嵌网页 (iframe) ================= -->
      <template v-else-if="item.displayType === 'iframe'">
        <div class="prop-sub-section">
          <div class="section-title">Iframe 网页专有配置</div>

          <el-form-item label="目标嵌入网址 (URL)">
            <el-input v-model="ensureProps().src" placeholder="https://..." clearable />
          </el-form-item>

          <el-form-item label="容器展示高度 (px)">
            <el-input-number v-model="ensureProps().height" :min="120" :max="1200" :step="20" style="width: 100%;" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 自动编号 (autonumber) ================= -->
      <template v-else-if="['autonumber', 'autoNumber'].includes(item.displayType)">
        <div class="prop-sub-section">
          <div class="section-title">自动单据编号专有配置</div>

          <el-form-item label="编号前缀 (prefix)">
            <el-input v-model="ensureProps().prefix" placeholder="如 ORD, SN, TICKET" />
          </el-form-item>

          <el-form-item label="日期规则 (datePattern)">
            <el-select v-model="ensureProps().datePattern" style="width: 100%;">
              <el-option label="YYYYMMDD (年月日如 20261125)" value="YYYYMMDD" />
              <el-option label="YYYYMM (年月如 202611)" value="YYYYMM" />
              <el-option label="不包含日期" value="" />
            </el-select>
          </el-form-item>

          <el-form-item label="流水号自增位数 (digits)">
            <el-input-number v-model="ensureProps().digits" :min="3" :max="8" style="width: 100%;" />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 公式计算 (formula) ================= -->
      <template v-else-if="item.displayType === 'formula'">
        <div class="prop-sub-section">
          <div class="section-title">动态公式计算专有配置</div>

          <el-form-item label="计算表达式 (支持字段四则运算)">
            <el-input
              v-model="ensureProps().expression"
              type="textarea"
              :rows="3"
              placeholder="例如: 单价 * 数量 * (1 - 折扣/100)"
            />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 二维码/条码 (qrcode) ================= -->
      <template v-else-if="item.displayType === 'qrcode'">
        <div class="prop-sub-section">
          <div class="section-title">条码/二维码专有配置</div>

          <el-form-item label="生成码类型">
            <el-radio-group v-model="ensureProps().codeType" size="small">
              <el-radio-button label="qrcode">二维码</el-radio-button>
              <el-radio-button label="barcode">一维条形码</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="默认编码内容/绑定值">
            <el-input v-model="ensureProps().value" placeholder="输入用于生成编码的文本或编号" clearable />
          </el-form-item>
        </div>
      </template>

      <!-- ================= 增补. 导航菜单 (menu) ================= -->
      <template v-else-if="item.displayType === 'menu'">
        <div class="prop-sub-section">
          <div class="section-title">导航菜单专有配置</div>

          <el-form-item label="菜单排布模式">
            <el-radio-group v-model="ensureProps().mode" size="small">
              <el-radio-button label="horizontal">水平横向</el-radio-button>
              <el-radio-button label="vertical">垂直竖向</el-radio-button>
            </el-radio-group>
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

    <!-- 数据服务弹窗选择器（支持分页检索与新建数据服务） -->
    <DataServiceSelectDialog
      ref="dsSelectDialogRef"
      @select="handleDataServiceSelected"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import {
  Plus,
  Delete,
  InfoFilled,
  Connection,
  Search,
  ArrowUp,
  ArrowDown,
  OfficeBuilding,
  CircleCheck,
  RefreshRight,
  Edit,
  Link,
  DocumentCopy
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDataService, executeDataService } from '@/api/lowCode/dataService'
import { listModelTable } from '@/api/lowCode/model'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'
import type { ComponentItem } from '../../../types/designer'
import DataServiceSelectDialog from '../components/DataServiceSelectDialog.vue'
import DynamicOptionsConfigCard from '../components/DynamicOptionsConfigCard.vue'
import { GRAPH_DATA_CONTRACTS } from '../../../config/graphDataContracts'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()
const modelTableOptions = ref<any[]>([])

async function fetchModelTableOptions() {
  try {
    const res = await listModelTable({ page: 1, size: 200 })
    modelTableOptions.value = res.rows || res.data || []
  } catch (e) {
    console.error('获取业务模型列表失败:', e)
  }
}

// 数据服务弹窗引用
const dsSelectDialogRef = ref<any>(null)

// 数据服务相关状态
const dataServiceOptions = ref<any[]>([])
const dsTesting = ref(false)
const dsTestResult = ref<any[] | null>(null)
const detectedFields = ref<string[]>([])

// 弹窗选择数据服务
function openDsSelectDialog() {
  const currentCode = props.item.props?.serviceCode || ''
  dsSelectDialogRef.value?.open(currentCode)
}

// 选中数据服务回调
function handleDataServiceSelected(service: { code: string; name: string }) {
  const p = ensureProps()
  p.serviceCode = service.code
  p.serviceName = service.name
  // 若当前本地下拉列表中不存在，自动补充到下拉头部
  if (!dataServiceOptions.value.some((d: any) => d.code === service.code)) {
    dataServiceOptions.value.unshift(service)
  }
  handleDataServiceChange(service.code)
  ElMessage.success(`已成功绑定数据服务: ${service.name} (${service.code})`)
}

// 解除数据服务绑定
function unbindDataService() {
  const p = ensureProps()
  p.serviceCode = ''
  p.serviceName = ''
  dsTestResult.value = null
  detectedFields.value = []
  ElMessage.info('已解除数据服务绑定')
}

// 获取当前服务展示名称
function getServiceDisplayName(code: string): string {
  if (!code) return ''
  const p = ensureProps()
  if (p.serviceName) return p.serviceName
  const match = dataServiceOptions.value.find((d: any) => d.code === code)
  return match ? match.name : code
}

// 当前选中的可视化图谱组件对应的数据格式契约规范
const currentGraphContract = computed(() => {
  const type = (props.item.displayType || '').toLowerCase()
  return GRAPH_DATA_CONTRACTS[type] || null
})

// 复制标准示例 JSON 数据
function copyContractSampleJson() {
  if (!currentGraphContract.value?.sample) return
  const str = JSON.stringify(currentGraphContract.value.sample, null, 2)
  if (navigator?.clipboard?.writeText) {
    navigator.clipboard.writeText(str).then(() => {
      ElMessage.success('已复制示例数据格式 (JSON) 到剪贴板')
    }).catch(() => {
      copyFallback(str)
    })
  } else {
    copyFallback(str)
  }
}

function copyFallback(str: string) {
  const ta = document.createElement('textarea')
  ta.value = str
  ta.style.position = 'fixed'
  ta.style.opacity = '0'
  document.body.appendChild(ta)
  ta.select()
  try {
    document.execCommand('copy')
    ElMessage.success('已复制示例数据格式 (JSON) 到剪贴板')
  } catch (err) {
    ElMessage.error('复制失败，请手动展开复制')
  }
  document.body.removeChild(ta)
}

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
  if (val) {
    const match = dataServiceOptions.value.find((d: any) => d.code === val)
    if (match) {
      ensureProps().serviceName = match.name
    }
  }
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

const iconMapJson = computed(() => {
  const map = ensureProps().iconMap
  if (!map || typeof map !== 'object') return ''
  try {
    return JSON.stringify(map, null, 2)
  } catch (_) {
    return ''
  }
})

function onIconMapJsonInput(val: string) {
  const p = ensureProps()
  if (!val || !String(val).trim()) {
    p.iconMap = {}
    return
  }
  try {
    const parsed = JSON.parse(String(val))
    if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
      p.iconMap = parsed
    }
  } catch (_) {
    // 输入过程中允许暂时非法 JSON，失焦后再纠正由用户完成
  }
}

function coerceQueryBodyValue(raw: string) {
  const s = String(raw ?? '').trim()
  if (s === '') return ''
  if (s === 'true') return true
  if (s === 'false') return false
  if (s === 'null') return null
  if (/^-?\d+(\.\d+)?$/.test(s)) return Number(s)
  return raw
}

function ensureQueryBodyList(): Array<{ key: string; value: string }> {
  const p = ensureProps()
  if (!Array.isArray(p.queryBodyList)) {
    const params = (p.params && typeof p.params === 'object' && !Array.isArray(p.params)) ? p.params : {}
    p.queryBodyList = Object.keys(params).map((k) => ({
      key: k,
      value: params[k] === null || params[k] === undefined ? '' : String(params[k])
    }))
  }
  return p.queryBodyList
}

function syncQueryBodyParams() {
  const p = ensureProps()
  const list = ensureQueryBodyList()
  const obj: Record<string, any> = {}
  list.forEach((row) => {
    const key = String(row?.key || '').trim()
    if (!key) return
    obj[key] = coerceQueryBodyValue(row?.value)
  })
  p.params = obj
}

function addQueryBodyEntry() {
  ensureQueryBodyList().push({ key: '', value: '' })
  syncQueryBodyParams()
}

function removeQueryBodyEntry(idx: number) {
  const list = ensureQueryBodyList()
  if (idx < 0 || idx >= list.length) return
  list.splice(idx, 1)
  syncQueryBodyParams()
}

async function testDataListServiceExecution() {
  const code = props.item.props?.serviceCode
  if (!code) {
    ElMessage.warning('请先选择数据服务')
    return
  }
  syncQueryBodyParams()
  const body = (ensureProps().params && typeof ensureProps().params === 'object')
    ? ensureProps().params
    : {}
  dsTesting.value = true
  dsTestResult.value = null
  detectedFields.value = []
  try {
    const res: any = await executeDataService(code, 'POST', body)
    const raw = res.data || res.rows || (Array.isArray(res) ? res : [])
    const data = Array.isArray(raw)
      ? raw
      : (Array.isArray(raw?.records) ? raw.records
        : (Array.isArray(raw?.list) ? raw.list
          : (Array.isArray(raw?.rows) ? raw.rows : [])))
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

function applyDetectedFieldsToDataList() {
  if (!detectedFields.value.length) {
    ElMessage.warning('请先测试接口以检测字段')
    return
  }
  const p = ensureProps()
  const existingCols = Array.isArray(p.columns) ? p.columns : []
  const labelMap = new Map(
    existingCols
      .filter((c: any) => c && c.field)
      .map((c: any) => [String(c.field), c.label || c.field])
  )
  p.columns = detectedFields.value.map((f) => ({
    field: f,
    label: labelMap.get(f) || f,
    width: existingCols.find((c: any) => c?.field === f)?.width || ''
  }))
  if (!Array.isArray(p.detailFields) || !p.detailFields.length) {
    p.detailFields = p.columns.map((c: any) => ({ field: c.field, label: c.label }))
  }
  const prefer = (cands: string[], fallback: string) => {
    const hit = cands.find((c) => detectedFields.value.includes(c))
    return hit || fallback
  }
  if (!p.titleField) p.titleField = prefer(['title', 'name', 'taskName', 'label'], detectedFields.value[0])
  if (!p.dateField) p.dateField = prefer(['date', 'createTime', 'create_time', 'eventDate'], 'date')
  if (!p.lngField) p.lngField = prefer(['lng', 'longitude', 'lon'], 'lng')
  if (!p.latField) p.latField = prefer(['lat', 'latitude'], 'lat')
  if (!p.startDateField) p.startDateField = prefer(['startDate', 'start_date', 'beginDate'], 'startDate')
  if (!p.endDateField) p.endDateField = prefer(['endDate', 'end_date', 'finishDate'], 'endDate')
  ElMessage.success('已根据检测列填充列表列（已保留原有显示名）')
}

function ensureDataListColumns(): any[] {
  const p = ensureProps()
  if (!Array.isArray(p.columns)) {
    p.columns = []
  }
  return p.columns
}

function ensureDataListDetailFields(): any[] {
  const p = ensureProps()
  if (!Array.isArray(p.detailFields)) {
    p.detailFields = []
  }
  return p.detailFields
}

function addDataListColumn() {
  ensureDataListColumns().push({ field: '', label: '', width: '' })
}

function appendDetectedColumn(field: string) {
  if (!field) return
  const cols = ensureDataListColumns()
  if (cols.some((c: any) => c?.field === field)) {
    ElMessage.info(`列「${field}」已存在`)
    return
  }
  cols.push({ field, label: field, width: '' })
}

function removeDataListColumn(idx: number) {
  const cols = ensureDataListColumns()
  if (idx < 0 || idx >= cols.length) return
  cols.splice(idx, 1)
}

function moveDataListColumn(idx: number, delta: number) {
  const cols = ensureDataListColumns()
  const target = idx + delta
  if (target < 0 || target >= cols.length) return
  const tmp = cols[idx]
  cols[idx] = cols[target]
  cols[target] = tmp
}

function addDataListDetailField() {
  ensureDataListDetailFields().push({ field: '', label: '' })
}

function removeDataListDetailField(idx: number) {
  const list = ensureDataListDetailFields()
  if (idx < 0 || idx >= list.length) return
  list.splice(idx, 1)
}

function moveDataListDetailField(idx: number, delta: number) {
  const list = ensureDataListDetailFields()
  const target = idx + delta
  if (target < 0 || target >= list.length) return
  const tmp = list[idx]
  list[idx] = list[target]
  list[target] = tmp
}

function syncDetailFieldsFromColumns() {
  const cols = ensureDataListColumns()
  if (!cols.length) {
    ElMessage.warning('请先配置列表列字段')
    return
  }
  const p = ensureProps()
  p.detailFields = cols
    .filter((c: any) => c && c.field)
    .map((c: any) => ({ field: c.field, label: c.label || c.field }))
  ElMessage.success('已将列表列同步到详情字段')
}

onMounted(() => {
  fetchDataServiceOptions()
  fetchModelTableOptions()
})

function ensureProps(): Record<string, any> {
  if (!props.item.props) {
    props.item.props = {}
  }
  // 兜底兼容：若组件顶层存在 dataConfig 或直接挂在 item 上的 serviceCode，同步注入到 props 中
  if (!props.item.props.serviceCode) {
    if (props.item.dataConfig?.url) {
      props.item.props.serviceCode = props.item.dataConfig.url
    } else if ((props.item as any).serviceCode) {
      props.item.props.serviceCode = (props.item as any).serviceCode
    }
  }
  if (props.item.props.serviceCode && !props.item.props.dataSourceMode) {
    props.item.props.dataSourceMode = 'service'
  }
  return props.item.props
}

// ================= 按钮组多按钮管理 =================
interface ButtonItem {
  id: string
  text: string
  type: string
  action: string
  icon?: string
  plain?: boolean
  round?: boolean
  submitTargetTable?: string
  submitSuccessAction?: string
  validateBeforeSubmit?: boolean
  needConfirm?: boolean
  customScript?: string
  linkUrl?: string
  linkTarget?: string
  linkWithParams?: boolean
}

function applyCustomScriptPreset(btn: any, type: string) {
  if (type === 'draft') {
    btn.customScript = `// 暂存当前表单草稿至本地缓存\nlocalStorage.setItem('form_draft_' + Date.now(), JSON.stringify(formData));\nElMessage.success('表单草稿已成功暂存！');`
  } else if (type === 'log') {
    btn.customScript = `// 打印输出当前表单数据\nconsole.log('当前表单数据:', formData);\nElMessage.info('表单数据已输出至浏览器控制台 Console');`
  } else if (type === 'notice') {
    btn.customScript = `// 操作前提示或确认\nElMessageBox.alert('您正在执行该操作，请核对当前填写数据无误后再继续。', '温馨提示', {\n  confirmButtonText: '我知道了'\n});`
  }
}

function ensureBtnList(): ButtonItem[] {
  const p = ensureProps()
  if (!Array.isArray(p.btnList) || p.btnList.length === 0) {
    if (p.text) {
      p.btnList = [
        {
          id: 'btn_' + Date.now(),
          text: p.text,
          type: p.type || 'primary',
          action: p.action || 'submit',
          plain: !!p.plain,
          round: !!p.round
        }
      ]
    } else {
      p.btnList = [
        {
          id: 'btn_1',
          text: '查询',
          type: 'primary',
          action: 'submit',
          plain: false,
          round: false
        },
        {
          id: 'btn_2',
          text: '重置',
          type: 'default',
          action: 'reset',
          plain: false,
          round: false
        }
      ]
    }
  }
  return p.btnList
}

function addButton() {
  const list = ensureBtnList()
  const nextIdx = list.length + 1
  list.push({
    id: 'btn_' + Date.now(),
    text: `按钮${nextIdx}`,
    type: 'default',
    action: 'custom',
    plain: false,
    round: false,
    submitTargetTable: store.template.tableName || '',
    submitSuccessAction: 'stay',
    validateBeforeSubmit: true,
    needConfirm: false,
    customScript: '',
    linkUrl: '',
    linkTarget: '_self',
    linkWithParams: false
  })
}

function removeButton(index: number) {
  const list = ensureBtnList()
  if (list.length <= 1) {
    ElMessage.warning('按钮组至少保留一个按钮')
    return
  }
  list.splice(index, 1)
}

function moveButton(index: number, direction: 'up' | 'down') {
  const list = ensureBtnList()
  const targetIdx = direction === 'up' ? index - 1 : index + 1
  if (targetIdx < 0 || targetIdx >= list.length) return
  const temp = list[index]
  list[index] = list[targetIdx]
  list[targetIdx] = temp
}

function getActionLabel(action: string): string {
  switch (action) {
    case 'submit': return '提交/保存'
    case 'reset': return '重置表单'
    case 'link': return '链接跳转'
    case 'custom': return '自定义动作'
    default: return action || '未指定'
  }
}

// ================= 图表字段点选映射 =================
function applyChartField(col: string) {
  const p = ensureProps()
  if (!p.categoryField) {
    p.categoryField = col
    ElMessage.success(`已将 [${col}] 设为分类/X轴字段`)
  } else if (!p.valueField) {
    p.valueField = col
    ElMessage.success(`已将 [${col}] 设为数值/Y轴字段`)
  } else {
    // 轮换替换
    p.valueField = col
    ElMessage.success(`已更新数值/Y轴字段为 [${col}]`)
  }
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

function openDataServiceSelector() {
  dsSelectDialogRef.value?.open()
}

function appendVariableToTemplate(varText: string) {
  const p = ensureProps()
  p.loopTemplate = (p.loopTemplate || '') + varText
}

function resetCustomTemplate() {
  const p = ensureProps()
  p.loopTemplate = `<div style="background:#ffffff; border:1px solid #e2e8f0; border-radius:8px; padding:12px; box-shadow:0 1px 3px rgba(0,0,0,0.05);">
  <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
    <span style="font-weight:600; color:#1e293b; font-size:14px;">{{ item.title }}</span>
    <span style="background:#eff6ff; color:#2563eb; font-size:11px; padding:2px 8px; border-radius:12px; font-weight:500;">{{ item.status }}</span>
  </div>
  <p style="color:#64748b; font-size:12px; margin:4px 0 10px 0; line-height:1.5;">{{ item.description }}</p>
  <div style="font-size:11px; color:#94a3b8; display:flex; justify-content:space-between; border-top:1px dashed #f1f5f9; padding-top:8px;">
    <span>👤 负责人: {{ item.author }}</span>
    <span>📅 {{ item.date }}</span>
  </div>
</div>`
}

function formatMockJson() {
  const p = ensureProps()
  if (!p.mockDataJson) return
  try {
    const obj = JSON.parse(p.mockDataJson)
    p.mockDataJson = JSON.stringify(obj, null, 2)
  } catch (e) {
    // 忽略格式化错误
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
.opt-header-actions {
  display: flex;
  align-items: center;
  gap: 4px;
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
.col-config-row .opt-input-width {
  width: 64px;
  flex: 0 0 64px;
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
.field-tip {
  margin-top: 4px;
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.4;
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
/* 数据服务状态栏与卡片增强 */
.ds-status-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 8px;
  border-bottom: 1px dashed #cbd5e1;
  margin-bottom: 8px;
}
.ds-status-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.ds-card-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.ds-status-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}
.ds-active-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 10px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.ds-active-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
}
.ds-active-icon {
  font-size: 14px;
  color: #3b82f6;
  flex-shrink: 0;
}
.ds-active-name {
  font-size: 12px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.4;
  word-break: break-all;
}
.ds-active-code-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 2px;
}
.ds-active-code {
  font-size: 11px;
  color: #4f46e5;
  background-color: #eef2ff;
  padding: 1px 6px;
  border-radius: 4px;
  font-family: monospace;
}
.ds-active-badge {
  font-size: 10px;
  color: #94a3b8;
}

/* 按钮组列表管理样式 */
.btn-list-wrapper {
  margin-top: 6px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
}
.btn-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.btn-list-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.btn-card-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.btn-config-card {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  padding: 8px 10px;
  transition: all 0.2s ease;
}
.btn-config-card:hover {
  border-color: #94a3b8;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.05);
}
.btn-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid #f1f5f9;
}
.btn-card-badge {
  display: flex;
  align-items: center;
  gap: 6px;
}
.btn-seq {
  font-size: 11px;
  font-weight: bold;
  color: #64748b;
  background: #f1f5f9;
  padding: 2px 5px;
  border-radius: 3px;
}
.btn-card-tools {
  display: flex;
  align-items: center;
  gap: 2px;
}
.btn-card-body {
  padding-top: 2px;
}

/* 按钮动作专属配置面板 */
.btn-action-panel {
  margin-top: 8px;
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px dashed #cbd5e1;
  background-color: #f8fafc;
}
.btn-action-panel.submit-panel {
  background-color: #f0fdf4;
  border-color: #86efac;
}
.btn-action-panel.reset-panel {
  background-color: #f5f3ff;
  border-color: #c4b5fd;
}
.btn-action-panel.custom-panel {
  background-color: #fffbeb;
  border-color: #fde68a;
}
.btn-action-panel.link-panel {
  background-color: #eff6ff;
  border-color: #93c5fd;
}
.action-panel-header {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 6px;
}
.action-panel-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}
.action-panel-desc {
  font-size: 11px;
  color: #64748b;
  margin-bottom: 6px;
  line-height: 1.4;
}
.action-field-hint {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
  line-height: 1.3;
}
.custom-script-presets {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}
.preset-label {
  font-size: 11px;
  color: #64748b;
}
.dept-info-card {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 10px;
}
.dept-info-card .tip-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #15803d;
  margin-bottom: 4px;
}
.dept-info-card .tip-desc {
  font-size: 11px;
  color: #334155;
  margin: 0;
  line-height: 1.5;
}
.dept-info-card code {
  background: #dcfce7;
  color: #166534;
  padding: 1px 4px;
  border-radius: 3px;
  font-family: monospace;
}

/* ================= 可视化组件数据契约规范卡片样式 ================= */
.data-contract-card {
  margin-top: 14px;
  padding: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.contract-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid #f1f5f9;
}
.contract-title-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.contract-title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.contract-shape-row {
  display: flex;
  align-items: baseline;
  font-size: 12px;
  margin-bottom: 8px;
  line-height: 1.5;
}
.shape-label {
  font-weight: 600;
  color: #475569;
  flex-shrink: 0;
}
.shape-desc {
  color: #0284c7;
  font-family: monospace;
  background: #e0f2fe;
  padding: 1px 6px;
  border-radius: 4px;
}
.contract-sql-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  background: #fffbeb;
  border: 1px solid #fef3c7;
  padding: 8px 10px;
  border-radius: 6px;
  font-size: 11.5px;
  color: #92400e;
  line-height: 1.5;
  margin-bottom: 10px;
}
.contract-fields-wrap {
  margin-bottom: 8px;
}
.fields-table-header {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
  margin-bottom: 4px;
}
.contract-field-code {
  font-family: monospace;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 11px;
}
.contract-desc-text {
  font-size: 11px;
  color: #334155;
  line-height: 1.4;
  word-break: break-all;
}
.type-tag {
  font-family: monospace;
  font-size: 11px;
}
.req-tag {
  color: #ef4444;
  font-weight: 600;
  font-size: 11px;
}
.opt-tag {
  color: #94a3b8;
  font-size: 11px;
}
.contract-sample-collapse {
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  background: #ffffff;
  overflow: hidden;
}
.contract-sample-collapse :deep(.el-collapse-item__header) {
  padding-left: 10px;
  font-size: 12px;
  font-weight: 500;
  color: #475569;
  height: 36px;
  line-height: 36px;
  background: #f8fafc;
}
.contract-sample-collapse :deep(.el-collapse-item__content) {
  padding: 0;
}
.contract-json-box {
  background: #0f172a;
  padding: 10px;
  max-height: 240px;
  overflow: auto;
}
.contract-json-box pre {
  margin: 0;
}
.contract-json-box code {
  color: #38bdf8;
  font-family: monospace;
  font-size: 11px;
  line-height: 1.4;
  white-space: pre;
}

.loop-var-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.var-pill-tag {
  cursor: pointer;
  user-select: none;
  font-family: monospace;
  font-size: 11px;
}
.var-pill-tag:hover {
  opacity: 0.8;
  transform: translateY(-1px);
}
.code-textarea :deep(textarea) {
  font-family: Monaco, Menlo, Consolas, 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.4;
  background: #f8fafc;
  color: #0f172a;
}
</style>
