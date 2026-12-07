/** 普通输入框：关联配置缺失或未知组件类型时兜底 */
function inputFieldHtml(col, prop, value, label) {
  return `
        <van-field ${prop} label="${label}" placeholder="请输入${label}" :readonly="isReadOnly" />`;
}

/** 关联字段触发器：展示回显名称，点击打开关联选择弹层（对齐电脑端 RelatedField） */
function relateFieldHtml(col, label) {
  const isRelateUser = !!(col && col.componentType === 'relate-user');
  if (!isRelateUser && (!col || !String(col.relate || '').trim())) {
    return inputFieldHtml(col, `v-model="form.${col.columnName}"`, `form.${col.columnName}`, label);
  }
  return `
        <van-field
          readonly
          :is-link="!isReadOnly"
          label="${label}"
          :model-value="getRelateLabel('${col.columnName}')"
          placeholder="请选择${label}"
          @click="!isReadOnly && openRelate('${col.columnName}')"
        />`;
}

/** 部门字段：deptTree 数据源 + 底部级联选择（对齐电脑端 relate-dept） */
function relateDeptFieldHtml(col, value, label) {
  return `
        <van-field
          readonly
          :is-link="!isReadOnly"
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}DeptPicker = true)"
        />
        <van-popup v-model:show="show${col.columnName}DeptPicker" position="bottom" round teleport="body">
          <van-cascader
            v-model="${value}"
            title="请选择${label}"
            :options="${col.columnName}Options"
            :field-names="{ text: 'name', value: 'id', children: 'children' }"
            @close="show${col.columnName}DeptPicker = false"
            @finish="show${col.columnName}DeptPicker = false"
          />
        </van-popup>`;
}

export const VANT_COMPONENTS_STRATEGY = {
  "textarea": (col, prop, value, label) => `
        <van-field ${prop} label="${label}" type="textarea" rows="3" autosize show-word-limit maxlength="200" placeholder="请输入${label}" :readonly="isReadOnly" />`,
  "switch": (col, prop, value, label) => `
        <van-field label="${label}" :readonly="isReadOnly">
          <template #input>
            <van-switch ${prop} size="20" :disabled="isReadOnly" />
          </template>
        </van-field>`,
  "select": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-picker
            :columns="${col.columnName}Options"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { ${value} = val.selectedValues[0]; show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "radio": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-picker
            :columns="${col.columnName}Options"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { ${value} = val.selectedValues[0]; show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "checkbox": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-picker
            :columns="${col.columnName}Options"
            :columns-field-names="{ text: 'name', value: 'id' }"
            @confirm="(val) => { ${value} = val.selectedValues[0]; show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "cascader": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" round teleport="body">
          <van-cascader
            v-model="${value}"
            title="请选择${label}"
            :options="${col.columnName}Options"
            :field-names="{ text: 'name', value: 'id', children: 'children' }"
            @close="show${col.columnName}Picker = false"
            @finish="({ selectedOptions }) => { show${col.columnName}Picker = false; }"
          />
        </van-popup>`,
  "tree-select": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="getLabel(${col.columnName}Options, ${value})"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" round teleport="body">
          <van-cascader
            v-model="${value}"
            title="请选择${label}"
            :options="${col.columnName}Options"
            :field-names="{ text: 'name', value: 'id', children: 'children' }"
            @close="show${col.columnName}Picker = false"
            @finish="({ selectedOptions }) => { show${col.columnName}Picker = false; }"
          />
        </van-popup>`,
  "date-picker": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="${value}"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-date-picker
            type="date"
            title="选择日期"
            :model-value="${value} ? String(${value}).substring(0, 10).split('-') : undefined"
            @confirm="(val) => { ${value} = val.selectedValues.join('-'); show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "time-picker": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="${value}"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-time-picker
            title="选择时间"
            @confirm="(val) => { ${value} = val.selectedValues.join(':'); show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "time-select": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="${value}"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-time-picker
            title="选择时间"
            @confirm="(val) => { ${value} = val.selectedValues.join(':'); show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "image-upload": (col, prop, value, label) => `
         <van-field label="${label}">
           <template #input>
             <van-uploader 
               ${prop} 
               accept="image/*"
               upload-icon="photograph"
               :disabled="isReadOnly"
               :deletable="!isReadOnly"
               ${col.isMultiple !== 0 ? 'multiple' : ''} 
               :max-count="${col.fileLimit || 9}" 
               :after-read="(file) => onAfterRead(file, '${col.columnName}', true)"
               @click-preview="(file) => onClickPreview(file, '${col.columnName}')"
               :preview-full-image="false"
             />
           </template>
         </van-field>`,
  "audio": (col, prop, value, label) => `
         <van-field label="${label}">
           <template #input>
             <div style="width: 100%">
               <van-uploader 
                 ${prop} 
                 accept="audio/*"
                 :disabled="isReadOnly"
                 :deletable="!isReadOnly"
                 ${col.isMultiple !== 0 ? 'multiple' : ''} 
                 :max-count="${col.fileLimit || 9}" 
                 :after-read="(file) => onAfterRead(file, '${col.columnName}', false)"
                 :preview-image="false"
               >
                 <van-button v-if="!isReadOnly" icon="music-o" type="primary" size="small" plain>上传音频</van-button>
               </van-uploader>
               <div v-if="${value} && ${value}.length > 0" class="mobile-file-list" style="margin-top: 8px;">
                 <div v-for="(f, idx) in ${value}" :key="idx" class="mobile-file-item" style="display: flex; align-items: center; justify-content: space-between; padding: 6px 0; border-bottom: 1px solid #f2f3f5;">
                   <div style="display: flex; align-items: center; flex: 1; overflow: hidden; margin-right: 8px;">
                     <van-icon name="music-o" style="font-size: 16px; color: #1989fa; margin-right: 6px;" />
                     <span style="font-size: 13px; color: #323233; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">{{ f.name || '音频附件' }}</span>
                   </div>
                   <div style="display: flex; align-items: center; gap: 6px;">
                     <audio v-if="f.url" :src="f.url" controls style="height: 30px; width: 140px;" />
                     <van-icon v-if="!isReadOnly" name="clear" style="font-size: 16px; color: #969799;" @click="${value}.splice(idx, 1)" />
                   </div>
                 </div>
               </div>
             </div>
           </template>
         </van-field>`,
  "video": (col, prop, value, label) => `
         <van-field label="${label}">
           <template #input>
             <div style="width: 100%">
               <van-uploader 
                 ${prop} 
                 accept="video/*"
                 :disabled="isReadOnly"
                 :deletable="!isReadOnly"
                 ${col.isMultiple !== 0 ? 'multiple' : ''} 
                 :max-count="${col.fileLimit || 9}" 
                 :after-read="(file) => onAfterRead(file, '${col.columnName}', false)"
                 :preview-image="false"
               >
                 <van-button v-if="!isReadOnly" icon="video-o" type="primary" size="small" plain>上传视频</van-button>
               </van-uploader>
               <div v-if="${value} && ${value}.length > 0" class="mobile-file-list" style="margin-top: 8px;">
                 <div v-for="(f, idx) in ${value}" :key="idx" class="mobile-file-item" style="display: flex; flex-direction: column; gap: 8px; padding: 10px 0; border-bottom: 1px solid #f2f3f5;">
                   <div style="display: flex; align-items: center; justify-content: space-between;">
                     <div style="display: flex; align-items: center; overflow: hidden; flex: 1; margin-right: 8px;">
                       <van-icon name="video-o" style="font-size: 16px; color: #1989fa; margin-right: 6px;" />
                       <span style="font-size: 13px; color: #323233; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">{{ f.name || '视频附件' }}</span>
                     </div>
                     <van-icon v-if="!isReadOnly" name="clear" style="font-size: 16px; color: #969799;" @click="${value}.splice(idx, 1)" />
                   </div>
                   <video v-if="f.url" :src="f.url" controls style="width: 100%; max-height: 140px; border-radius: 4px; background: #000;" />
                 </div>
               </div>
             </div>
           </template>
         </van-field>`,
  "upload": (col, prop, value, label) => `
        <van-field label="${label}">
          <template #input>
            <div style="width: 100%">
              <van-uploader 
                ${prop} 
                accept=".doc,.docx,.pdf,.xls,.xlsx,.txt,.zip"
                :disabled="isReadOnly"
                :deletable="!isReadOnly"
                ${col.isMultiple !== 0 ? 'multiple' : ''} 
                :max-count="${col.fileLimit || 9}" 
                :after-read="(file) => onAfterRead(file, '${col.columnName}', false)"
                :preview-image="false"
              >
                <van-button v-if="!isReadOnly" icon="plus" type="primary" size="small" plain>上传文档</van-button>
              </van-uploader>
              <div v-if="${value} && ${value}.length > 0" class="mobile-file-list">
                <div v-for="(f, idx) in ${value}" :key="idx" class="mobile-file-item">
                  <van-icon name="description" class="file-icon" />
                  <span class="file-name">{{ f.name || '附件' + (idx+1) }}</span>
                  <van-icon v-if="!isReadOnly" name="clear" class="file-delete" @click="${value}.splice(idx, 1)" />
                </div>
              </div>
            </div>
          </template>
        </van-field>`,
  "city-select": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="${value}"
          placeholder="请选择${label}"
          @click="!isReadOnly && (show${col.columnName}Picker = true)"
        />
        <van-popup v-model:show="show${col.columnName}Picker" position="bottom" teleport="body">
          <van-area
            title="选择省市区"
            :area-list="areaList"
            @confirm="(val) => { ${value} = val.selectedOptions.map(item => item.text).join('/'); show${col.columnName}Picker = false; }"
            @cancel="show${col.columnName}Picker = false"
          />
        </van-popup>`,
  "input-relate": (col, prop, value, label) => relateFieldHtml(col, label),
  "related": (col, prop, value, label) => relateFieldHtml(col, label),
  "relate-user": (col, prop, value, label) => relateFieldHtml(col, label),
  "relate-dept": (col, prop, value, label) => relateDeptFieldHtml(col, value, label),
  "map": (col, prop, value, label) => `
        <van-field
          readonly
          is-link
          label="${label}"
          :model-value="${value}"
          placeholder="点击选择位置"
          @click="!isReadOnly && onSelectLocation('${col.columnName}')"
        >
          <template #right-icon>
            <van-icon name="location-o" />
          </template>
        </van-field>`,
  "input": (col, prop, value, label) => `
        <van-field ${prop} label="${label}" placeholder="请输入${label}" :readonly="isReadOnly" />`,
  "remark": (col, prop, value, label) => `
        <div class="form-remark-header">
          <span class="form-remark-bar"></span>
          <van-icon name="notes-o" class="form-remark-icon" />
          <span class="form-remark-title">${label}</span>
        </div>`,
  "editor": (col, prop, value, label) => `
        <div class="form-editor-field">
          <div class="form-editor-label">${label}</div>
          <div v-if="isReadOnly" class="editor-content-view" v-html="${value}"></div>
          <Editor v-else ${prop} :min-height="200" />
        </div>`,
  "default": (col, prop, value, label) => inputFieldHtml(col, prop, value, label)
};

export const mapToVantTag = (col, tableName, modelId) => {
  const component = col.componentType || "input";
  const prop = `v-model="form.${col.columnName}"`;
  const value = `form.${col.columnName}`;
  const label = col.columnComment;
  
  const strategy = VANT_COMPONENTS_STRATEGY[component] || VANT_COMPONENTS_STRATEGY["default"];
  return strategy(col, prop, value, label, tableName, modelId).trim();
};
