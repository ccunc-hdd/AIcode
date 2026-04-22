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
  "default": (col, prop, value, label) => `
        <van-field ${prop} label="${label}" placeholder="请输入${label}" :readonly="isReadOnly" />`
};

export const mapToVantTag = (col, tableName, modelId) => {
  const component = col.componentType || "input";
  const prop = `v-model="form.${col.columnName}"`;
  const value = `form.${col.columnName}`;
  const label = col.columnComment;
  
  const strategy = VANT_COMPONENTS_STRATEGY[component] || VANT_COMPONENTS_STRATEGY["default"];
  return strategy(col, prop, value, label, tableName, modelId).trim();
};
