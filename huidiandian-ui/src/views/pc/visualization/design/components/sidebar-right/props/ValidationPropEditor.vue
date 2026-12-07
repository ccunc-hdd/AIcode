<template>
  <div class="validation-prop-editor">
    <div class="control-tiles">
      <!-- 必填 -->
      <div class="tile-item" :class="{ active: item.required === 1 }">
        <div class="tile-info">
          <div class="tile-title">
            <span class="required-star">*</span>
            <span>设为必填项</span>
          </div>
          <div class="tile-desc">提交表单时必须输入有效值</div>
        </div>
        <el-switch
          :model-value="item.required === 1"
          active-color="#3b82f6"
          @update:model-value="item.required = $event ? 1 : 0"
        />
      </div>

      <!-- 禁用 -->
      <div class="tile-item" :class="{ active: item.disabled === 1 }">
        <div class="tile-info">
          <div class="tile-title">
            <span>禁用交互 (Disabled)</span>
          </div>
          <div class="tile-desc">用户不可聚焦且无法编辑</div>
        </div>
        <el-switch
          :model-value="item.disabled === 1"
          active-color="#3b82f6"
          @update:model-value="item.disabled = $event ? 1 : 0"
        />
      </div>

      <!-- 只读 -->
      <div class="tile-item" :class="{ active: item.readonly === 1 }">
        <div class="tile-info">
          <div class="tile-title">
            <span>只读显示 (Readonly)</span>
          </div>
          <div class="tile-desc">仅供浏览展示，不可修改值</div>
        </div>
        <el-switch
          :model-value="item.readonly === 1"
          active-color="#3b82f6"
          @update:model-value="item.readonly = $event ? 1 : 0"
        />
      </div>
    </div>

    <!-- 正则校验预设 (针对输入型控件) -->
    <template v-if="['input', 'string', 'textarea', 'text'].includes(item.displayType)">
      <div class="regex-section">
        <div class="regex-title">快捷格式校验规则</div>
        <el-select
          v-model="presetRegex"
          placeholder="选择常见格式校验 (可选)"
          clearable
          size="small"
          style="width: 100%;"
          @change="handleRegexChange"
        >
          <el-option label="手机号码 (11位)" value="phone" />
          <el-option label="电子邮箱 (Email)" value="email" />
          <el-option label="居民身份证号" value="idcard" />
          <el-option label="纯数字" value="number" />
          <el-option label="网址 URL" value="url" />
        </el-select>
        <div v-if="item.props?.regex" class="regex-display">
          <span class="regex-code">{{ item.props.regex }}</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const presetRegex = ref('')

const REGEX_MAP: Record<string, string> = {
  phone: '^1[3-9]\\d{9}$',
  email: '^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$',
  idcard: '^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$',
  number: '^[0-9]+$',
  url: '^https?://[\\w-]+(\\.[\\w-]+)+.*$'
}

function handleRegexChange(val: string) {
  if (!props.item.props) {
    props.item.props = {}
  }
  if (val && REGEX_MAP[val]) {
    props.item.props.regex = REGEX_MAP[val]
  } else {
    delete props.item.props.regex
  }
}
</script>

<style scoped>
.validation-prop-editor {
  padding: 4px 0;
}
.control-tiles {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.tile-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  transition: all 0.2s ease;
}
.tile-item:hover {
  background-color: #f1f5f9;
  border-color: #cbd5e1;
}
.tile-item.active {
  background-color: #eff6ff;
  border-color: #bfdbfe;
}
.tile-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.tile-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  display: flex;
  align-items: center;
  gap: 4px;
}
.required-star {
  color: #ef4444;
  font-weight: 700;
}
.tile-desc {
  font-size: 11px;
  color: #94a3b8;
}

/* 正则校验区 */
.regex-section {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px dashed #e2e8f0;
}
.regex-title {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
  margin-bottom: 8px;
}
.regex-display {
  margin-top: 6px;
  padding: 6px 8px;
  background-color: #f8fafc;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
}
.regex-code {
  font-family: monospace;
  font-size: 11px;
  color: #64748b;
  word-break: break-all;
}
</style>
