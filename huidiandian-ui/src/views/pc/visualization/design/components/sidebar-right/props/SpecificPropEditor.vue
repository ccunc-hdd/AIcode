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

    <!-- 数据服务弹窗选择器（支持分页检索与新建数据服务） -->
    <DataServiceSelectDialog
      ref="dsSelectDialogRef"
      @select="handleDataServiceSelected"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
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
  Link
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDataService, executeDataService } from '@/api/lowCode/dataService'
import { listModelTable } from '@/api/lowCode/model'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'
import type { ComponentItem } from '../../../types/designer'
import DataServiceSelectDialog from '../components/DataServiceSelectDialog.vue'
import DynamicOptionsConfigCard from '../components/DynamicOptionsConfigCard.vue'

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

onMounted(() => {
  fetchDataServiceOptions()
  fetchModelTableOptions()
})

function ensureProps(): Record<string, any> {
  if (!props.item.props) {
    props.item.props = {}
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
</style>
