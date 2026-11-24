/**
 * 拼接上传组件的字段级限制属性。
 * null/undefined 表示未配置，交由组件自身默认值；0 与空串是「显式无限制」。
 */
function buildUploadProps(col) {
  const props = [];
  if (col.fileSize != null) {
    props.push(` :file-size="${col.fileSize}"`);
  }
  if (col.fileType != null) {
    const list = String(col.fileType).split(',').map(s => s.trim()).filter(Boolean);
    props.push(list.length ? ` :file-type="[${list.map(t => `'${t}'`).join(',')}]"` : ' :file-type="[]"');
  }
  if (col.fileTotalSize != null) {
    props.push(` :file-total-size="${col.fileTotalSize}"`);
  }
  return props.join('');
}

export const EL_COMPONENTS_STRATEGY = {
  "input": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input v-else ${prop} placeholder="请输入${col.columnComment}" />`,
  "textarea": (col, prop, value) => `
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ ${value} }}</div>
              <el-input v-else type="textarea" ${prop} :rows="3" placeholder="请输入${col.columnComment}" />`,
  "input-number": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input-number v-else ${prop} placeholder="请输入${col.columnComment}" />`,
  "select": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-select v-else ${prop} placeholder="请选择${col.columnComment}" style="width: 100%">
                <el-option v-for="item in ${col.columnName}Options" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>`,
  "cascader": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-cascader v-else ${prop} :options="${col.columnName}Options" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${col.columnComment}" style="width: 100%" />`,
  "tree-select": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-tree-select v-else ${prop} :data="${col.columnName}Options" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择${col.columnComment}" style="width: 100%" />`,
  "radio": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-radio-group v-else ${prop}>
                <el-radio v-for="item in ${col.columnName}Options" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>`,
  "checkbox": (col, prop, value) => `
              <el-checkbox ${prop} label="${col.columnComment}" :disabled="isReadOnly" />`,
  "checkbox-group": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-checkbox-group v-else ${prop}>
                <el-checkbox v-for="item in ${col.columnName}Options" :key="item.id" :label="item.id">{{ item.label }}</el-checkbox>
              </el-checkbox-group>`,
  "switch": (col, prop, value) => `
              <el-switch ${prop} active-value="1" inactive-value="0" :disabled="isReadOnly" />`,
  "date-picker": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-date-picker v-else ${prop} type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />`,
  "datetime": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-date-picker v-else ${prop} type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />`,
  "date": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-date-picker v-else ${prop} type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />`,
  "number": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input-number v-else ${prop} placeholder="请输入${col.columnComment}" />`,
  "time-picker": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-time-picker v-else ${prop} value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />`,
  "time-select": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-time-select v-else ${prop} value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />`,
  "rate": (col, prop, value) => `
              <el-rate ${prop} :disabled="isReadOnly" />`,
  "slider": (col, prop, value) => `
              <el-slider ${prop} :disabled="isReadOnly" />`,
  "color-picker": (col, prop, value) => `
              <el-color-picker ${prop} :disabled="isReadOnly" />`,
  "transfer": (col, prop, value) => `
              <div v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</div>
              <el-transfer v-else ${prop} :data="${col.columnName}Options" :props="{ label: 'label', key: 'id' }" />`,
  "editor": (col, prop, value) => {
      // prompt-id 使用静态属性（字符串），避免雪花ID作为JS数字字面量精度丢失
      const autoWriteTag = Number(col.autoWrite) === 1
          ? `<AutoWrite ${prop} mode="editor" field-comment="${col.columnComment}"${col.autoWritePromptId != null ? ` prompt-id="${col.autoWritePromptId}"` : ''} column-id="${col.id}" :module-id="modelId" :data-id="currentId" :form-data="form" :read-only="isReadOnly" />
              `
          : '';
      return `
              ${autoWriteTag}<div v-if="isReadOnly" v-html="${value}" class="editor-content-view"></div>
              <Editor v-else ${prop} :min-height="500" />`;
  },
  "code-editor": (col, prop, value) => `
              <MonacoEditor ${prop} language="javascript" height="500px" :read-only="isReadOnly" />`,
  "input-relate": (col, prop, value, tableName) => {
      const dialogType = col.relateType || 'select';
      const showType = dialogType === 'select' ? 'title' : 'table';
      // prompt-id 使用静态属性（字符串），避免雪花ID作为JS数字字面量精度丢失
      const autoWriteTag = Number(col.autoWrite) === 1
          ? `<AutoWrite ${prop} mode="relate" field-comment="${col.columnComment}"${col.autoWritePromptId != null ? ` prompt-id="${col.autoWritePromptId}"` : ''} column-id="${col.id}" :module-id="modelId" :data-id="currentId" table-name="${tableName}" column-name="${col.columnName}" :form-data="form" :read-only="isReadOnly" />
              `
          : '';
      return `${autoWriteTag}<RelatedField ${prop} table-name="${tableName}" column-name="${col.columnName}" dialog-type="${dialogType}" show-type="${showType}" placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`;
  },
  "image-upload": (col, prop, value, tableName) => `
              <image-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly"${buildUploadProps(col)} />`,
  "audio": (col, prop, value, tableName) => `
              <audio-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly"${buildUploadProps(col)} />`,
  "video": (col, prop, value, tableName) => `
              <video-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly"${buildUploadProps(col)} />`,
  "upload": (col, prop, value, tableName) => `
              <file-upload ${prop} :action="getUploadAction('${tableName}')" :disabled="isReadOnly"${buildUploadProps(col)} />`,
  "city-select": (col, prop, value) => `
              <city-select ${prop} placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`,
  "relate-dept": (col, prop, value) => `
              <span v-if="isReadOnly">{{ getLabel(${col.columnName}Options, ${value}) }}</span>
              <el-cascader v-else ${prop} :options="${col.columnName}Options" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${col.columnComment}" style="width: 100%" />`,
  "relate-user": (col, prop, value, tableName) => `
              <RelatedField ${prop} table-name="${tableName}" column-name="${col.columnName}" dialog-type="select" show-type="title" placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`,
  "map": (col, prop, value) => {
    const mode = col.options === 'path' ? 'path' : 'picker';
    return `
              <map-select ${prop} mode="${mode}" placeholder="请选择${col.columnComment}" :disabled="isReadOnly" />`;
  },
  "remark": (col, prop, value) => `
              <div class="remark-field" style="border-left: 3px solid #409eff; padding: 6px 0 6px 12px; margin-bottom: 4px;">
                <p style="margin: 0; color: #606266; font-size: 14px; line-height: 1.6;">{{ ${value} || '暂无说明' }}</p>
              </div>`,
  "default": (col, prop, value) => `
              <span v-if="isReadOnly">{{ ${value} }}</span>
              <el-input v-else ${prop} placeholder="请输入${col.columnComment}" />`
};

export const mapToElementTag = (col, tableName, modelId, bindOpts = {}) => {
  const formModel = (bindOpts && bindOpts.formModel) || 'form';
  const optionsRef = (bindOpts && bindOpts.optionsRef) || `${col.columnName}Options`;
  const component = col.componentType || "default";
  const prop = `v-model="${formModel}.${col.columnName}"`;
  const value = `${formModel}.${col.columnName}`;
  const strategy = EL_COMPONENTS_STRATEGY[component] || EL_COMPONENTS_STRATEGY["default"];
  let html = strategy(col, prop, value, tableName, modelId).trim();
  const defaultOpt = `${col.columnName}Options`;
  if (optionsRef !== defaultOpt && html.includes(defaultOpt)) {
    html = html.split(defaultOpt).join(optionsRef);
  }
  return html;
};
