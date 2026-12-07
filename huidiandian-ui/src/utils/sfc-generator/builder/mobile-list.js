import { REMOTE_DATA_COMPONENTS, isTextOptionType, buildTextOptionsAssign, findLeftTreeColumn } from '../config';

const IMAGE_COMPONENTS = ['image-upload', 'video'];
const DATE_COMPONENTS = ['date-picker'];

/** 下划线列名转 PascalCase（用于生成 picker 状态名） */
function pascal(name) {
  return String(name || '').replace(/(^|_)(\w)/g, (m, p1, p2) => p2.toUpperCase());
}

/** 右侧高级查询抽屉内的查询控件（vant 4：picker/date-picker 需由 popup 承载） */
function genAdvancedFieldsHtml(cols) {
  return cols.map(c => {
    const cap = pascal(c.columnName);
    if (c.componentType && c.componentType.includes('-range')) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <div class="ml-adv-range">
            <van-field :model-value="queryParams.${c.columnName}_begin" readonly is-link placeholder="开始日期" @click="show${cap}Begin = true" />
            <span class="ml-adv-sep">至</span>
            <van-field :model-value="queryParams.${c.columnName}_end" readonly is-link placeholder="结束日期" @click="show${cap}End = true" />
          </div>
        </div>
        <van-popup v-model:show="show${cap}Begin" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}Begin" title="选择开始日期" @confirm="(val) => { queryParams.${c.columnName}_begin = val.selectedValues.join('-'); show${cap}Begin = false; }" @cancel="show${cap}Begin = false" />
        </van-popup>
        <van-popup v-model:show="show${cap}End" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}End" title="选择结束日期" @confirm="(val) => { queryParams.${c.columnName}_end = val.selectedValues.join('-'); show${cap}End = false; }" @cancel="show${cap}End = false" />
        </van-popup>`;
    }
    if (c.componentType === 'date-picker' || (c.componentType && c.componentType.includes('date'))) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field :model-value="queryParams.${c.columnName}" readonly is-link placeholder="请选择${c.columnComment}" @click="show${cap}Date = true" />
        </div>
        <van-popup v-model:show="show${cap}Date" position="bottom" round>
          <van-date-picker v-model="dateVal${cap}" :title="'选择${c.columnComment}'" @confirm="(val) => { queryParams.${c.columnName} = val.selectedValues.join('-'); show${cap}Date = false; }" @cancel="show${cap}Date = false" />
        </van-popup>`;
    }
    if (REMOTE_DATA_COMPONENTS.includes(c.componentType)) {
      return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field :model-value="getLabel(${c.columnName}Options, queryParams.${c.columnName})" readonly is-link placeholder="请选择${c.columnComment}" @click="show${cap}Picker = true" />
        </div>
        <van-popup v-model:show="show${cap}Picker" position="bottom" round>
          <van-picker :columns="pickerColumns${cap}" :title="'选择${c.columnComment}'" @confirm="(val) => { queryParams.${c.columnName} = val.selectedValues[0]; show${cap}Picker = false; }" @cancel="show${cap}Picker = false" />
        </van-popup>`;
    }
    return `        <div class="ml-adv-field">
          <div class="ml-adv-label">${c.columnComment}</div>
          <van-field v-model="queryParams.${c.columnName}" placeholder="请输入${c.columnComment}" />
        </div>`;
  }).join('\n');
}

/** 生成字段展示行（列表项字段明细；折叠面板展开区共用） */
function genFieldLines(cols) {
  return cols.map(col => {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      return `            <div class="custom-label">${col.columnComment}: {{ getLabel(${col.columnName}Options, item.${col.columnName}) || '无' }}</div>`;
    } else if (col.componentType === 'image-upload') {
      return `            <div class="custom-label">
              <div style="display:flex; align-items:center;">
                <span style="margin-right:8px">${col.columnComment}:</span>
                <div v-if="item.${col.columnName}">
                  <van-image v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" :src="getPreviewUrl(file)" width="35" height="35" radius="4" style="margin-right: 5px;" />
                </div>
                <span v-else>无</span>
              </div>
            </div>`;
    } else if (col.componentType === 'upload') {
      return `            <div class="custom-label">
              ${col.columnComment}: 
              <template v-if="item.${col.columnName}">
                <span v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" style="margin-right:8px; font-size:12px; color:#1989fa;">{{ file.name || '附件' }}</span>
              </template>
              <span v-else>无</span>
            </div>`;
    } else if (col.componentType === 'city-select' || col.componentType === 'input-relate') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    } else if (col.componentType === 'switch') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} ? '是' : '否' }}</div>`;
    } else {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    }
  }).join('\n');
}

/**
 * 特殊展示形式（题文/卡片/折叠面板/时间轴/日历/甘特图）的脚本逻辑
 * 无特殊模式时返回空串（不影响既有产物）
 */
function genSpecialLogic(ctx) {
  const { isTextOnly, isCollapse, isTimeline, isCalendar, isGantt, bizListCols, mainCol, dateColName, endDateColName } = ctx;
  const blocks = [];
  // 题文：摘要（优先大文本字段截断，否则拼接文本类字段）
  if (isTextOnly) {
    const bigTextCol = bizListCols.find(c => c.componentType === 'textarea' || c.componentType === 'editor');
    const simpleCols = bizListCols.filter(c =>
      c.columnName !== mainCol.columnName
      && (!bigTextCol || c.columnName !== bigTextCol.columnName)
      && ['input', 'input-number', 'city-select', 'input-relate', 'switch'].includes(c.componentType)
    ).slice(0, 4);
    const bigLine = bigTextCol ? `
  const big = item['${bigTextCol.columnName}'];
  if (big) return String(big).replace(/<[^>]*>/g, '').substring(0, 60);` : '';
    const fieldLines = simpleCols.map(c => {
      const label = String(c.columnComment || c.columnName).replace(/'/g, "\\'");
      if (c.componentType === 'switch') {
        return `  if (item['${c.columnName}'] != null && item['${c.columnName}'] !== '') parts.push('${label}: ' + (item['${c.columnName}'] ? '是' : '否'));`;
      }
      return `  if (item['${c.columnName}'] != null && item['${c.columnName}'] !== '') parts.push('${label}: ' + item['${c.columnName}']);`;
    }).join('\n');
    blocks.push(`// 题文摘要：优先大文本字段截断，否则拼接文本类字段
const getSummary = (item) => {${bigLine}
  const parts = [];
${fieldLines}
  return parts.join(' · ') || '暂无描述';
};`);
  }
  if (isCollapse) {
    blocks.push(`const activeCollapse = ref([]);`);
  }
  if (isTimeline || isCalendar || isGantt) {
    blocks.push(`// 时间字段解析（展示形式：时间轴/日历/甘特图）
const getDate = (item) => {
  const val = item && item['${dateColName}'];
  return val ? String(val).substring(0, 10) : '';
};`);
  }
  if (isCalendar || isGantt) {
    blocks.push(endDateColName ? `// 结束时间字段解析（日历/甘特图按时间段展示）
const getEndDate = (item) => {
  const val = item && item['${endDateColName}'];
  return val ? String(val).substring(0, 10) : '';
};` : `// 未配置结束时间字段：时间段解析恒为空
const getEndDate = () => '';`);
  }
  if (isCalendar) {
    const calendarEventsBody = endDateColName ? `item => {
  const start = getDate(item);
  const end = getEndDate(item);
  return {
    id: item.id,
    title: item['${mainCol.columnName}'] || '(无标题)',
    start: start || undefined,
    end: end && end > start ? nextDayStr(end) : undefined,
    allDay: true,
    backgroundColor: '#1989fa',
    borderColor: '#1989fa',
    textColor: '#fff',
    extendedProps: { ...item }
  };
}` : `item => ({
  id: item.id,
  title: item['${mainCol.columnName}'] || '(无标题)',
  start: getDate(item) || undefined,
  allDay: true,
  backgroundColor: '#1989fa',
  borderColor: '#1989fa',
  textColor: '#fff',
  extendedProps: { ...item }
})`;
    const calendarDateQuery = endDateColName
      ? `queryParams['${dateColName}_lt'] = endStr;
  queryParams['${endDateColName}_gte'] = startStr;`
      : `queryParams['${dateColName}'] = startStr + ',' + endStr;`;
    const calendarNextDayFn = endDateColName ? `
/** 结束日期次日日期串（FullCalendar 结束边界为排斥语义，闭区间末日需 +1 天） */
function nextDayStr(s) {
  if (!s) return '';
  const d = new Date(String(s).substring(0, 10));
  if (isNaN(d.getTime())) return '';
  d.setDate(d.getDate() + 1);
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
}` : '';
    blocks.push(`// 日历（FullCalendar 完整日历，与 PC 端形态一致）：按视窗日期范围加载数据
${calendarNextDayFn}
/** 将业务数据转换为 FullCalendar 事件格式 */
const calendarEvents = computed(() => {
  return dataList.value.map(${calendarEventsBody}).filter(e => e.start);
});

/** 日历视窗数据加载（请求序号防错乱：连续翻月仅采纳最新一次结果） */
let calReqSeq = 0;
const loadCalendarData = async () => {
  const seq = ++calReqSeq;
  loading.value = true;
  try {
    const res = await request({ url: \`/lowCode/data/\${tableName}/list\`, method: 'get', params: buildQueryParams() });
    if (seq !== calReqSeq) return;
    if (res.code === 200) {
      dataList.value = res.rows || [];
    }
  } finally {
    if (seq === calReqSeq) loading.value = false;
  }
};

/** FullCalendar 配置项（移动端适配；视窗变化时按日期范围查询） */
const calendarOptions = computed(() => ({
  plugins: [
    window?.FullCalendarPlugins?.dayGridPlugin,
    window?.FullCalendarPlugins?.timeGridPlugin,
    window?.FullCalendarPlugins?.interactionPlugin
  ].filter(Boolean),
  initialView: 'dayGridMonth',
  headerToolbar: {
    left: 'prev,next today',
    center: 'title',
    right: 'dayGridMonth,timeGridWeek,timeGridDay'
  },
  locale: zhCnLocale,
  events: calendarEvents.value,
  editable: false,
  height: 'auto',
  contentHeight: 'auto',
  dayMaxEvents: 2,
  moreLinkText: (num) => '+' + num + '个',
  eventClick: (info) => {
    handleView(info.event.extendedProps);
  },
  datesSet: (info) => {
    const start = new Date(info.start);
    const end = new Date(info.end);
    const startStr = start.getFullYear() + '-' + String(start.getMonth() + 1).padStart(2, '0') + '-' + String(start.getDate()).padStart(2, '0');
    const endStr = end.getFullYear() + '-' + String(end.getMonth() + 1).padStart(2, '0') + '-' + String(end.getDate()).padStart(2, '0');
    ${calendarDateQuery}
    queryParams.pageNum = 1;
    loadCalendarData();
  }
}));`);
  }
  if (isGantt) {
    const nextDayFn = endDateColName ? `
/** 结束日期次日日期串（dhtmlx 结束边界为排斥语义，闭区间末日需 +1 天） */
function nextDayStr(s) {
  if (!s) return '';
  const d = new Date(String(s).substring(0, 10));
  if (isNaN(d.getTime())) return '';
  d.setDate(d.getDate() + 1);
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
}
` : '';
    blocks.push(`// 甘特图（dhtmlx-gantt 完整形态）：一个图表内展示多条数据（与 PC 端一致）
const ganttContainer = ref(null);
let ganttReady = false;
${nextDayFn}
/** 将列表数据转换为 dhtmlx 任务（结束早于开始或缺结束时间时按 1 天工期） */
const buildGanttTasks = () => dataList.value.map(item => {
  const start = getDate(item);
  const end = getEndDate(item);
  const task = {
    id: item.id,
    text: item['${mainCol.columnName}'] || '业务单据',
    start_date: start || new Date().toISOString().substring(0, 10),
    duration: 1,
    progress: Math.random() * 0.8 + 0.1,
    open: true
  };
  if (end && end > start) task.end_date = nextDayStr(end);
  return task;
});

/** 容器高度按任务数自适应（页面滚动代替图表内嵌滚动） */
const resizeGantt = () => {
  if (!ganttContainer.value) return;
  const rows = Math.max(dataList.value.length, 1);
  ganttContainer.value.style.height = Math.max(240, rows * 36 + 80) + 'px';
  if (ganttReady && window.gantt) window.gantt.setSizes();
};

/** 勾选集合（复选框选中行；支持多选，与 dhtmlx 内部选中态双向同步） */
const ganttSelectedIds = ref([]);

/** 判断点击目标是否落在行复选框列（复选框本体或所在单元格内，扩大触控命中区） */
const inGanttCheckboxArea = (el) => {
  if (!el) return false;
  if (el.classList && el.classList.contains('gantt-row-checkbox')) return true;
  const cell = el.closest ? el.closest('.gantt_cell') : null;
  return !!(cell && cell.querySelector && cell.querySelector('input.gantt-row-checkbox'));
};

/** 按勾选集合同步 grid 行复选框 DOM（复选框仅作展示，状态以 ganttSelectedIds 为准） */
const syncGanttCheckboxes = () => {
  const gantt = window.gantt;
  if (!gantt || !ganttContainer.value) return;
  const sel = new Set(ganttSelectedIds.value.map(x => String(x)));
  dataList.value.forEach(r => {
    const rowNode = gantt.getTaskRowNode(String(r.id));
    const inp = rowNode ? rowNode.querySelector('input.gantt-row-checkbox') : null;
    if (inp) {
      const should = sel.has(String(r.id));
      if (inp.checked !== should) inp.checked = should;
    }
  });
};

/** 清空甘特图内部选中（多选插件下 unselectTask() 无参仅清最后一条，需按集合逐条清除） */
const clearGanttSelection = () => {
  const gantt = window.gantt;
  if (!gantt) return;
  if (typeof gantt.getSelectedTasks === 'function') {
    gantt.getSelectedTasks().slice().forEach((tid) => gantt.unselectTask(tid));
  }
  gantt.unselectTask();
};

/** 按勾选集合重建 dhtmlx 选中态（先全清再逐条追加，支持多选） */
const restoreGanttSelection = () => {
  const gantt = window.gantt;
  if (!gantt) return;
  clearGanttSelection();
  ganttSelectedIds.value.forEach((tid) => {
    if (gantt.isTaskExists(tid)) gantt.selectTask(tid);
  });
};

/** 长按菜单的操作对象：长按行已勾选时作用于整个勾选集合，否则仅长按行 */
const getGanttActionTargets = (row) => {
  if (!row) return [];
  const inSel = ganttSelectedIds.value.some(x => String(x) === String(row.id));
  if (!inSel) return [row];
  return dataList.value.filter(r => ganttSelectedIds.value.some(x => String(x) === String(r.id)));
};

/** 长按任务条（500ms）弹出操作菜单；滑动位移超过 10px 视为滚动取消 */
const actionSheetVisible = ref(false);
const actionSheetTitle = ref('');
const actionSheetRow = ref(null);
const actionSheetActions = computed(() => {
  const acts = [];
  const targets = getGanttActionTargets(actionSheetRow.value);
  const bulk = targets.length > 1;
  if (modelPerm.canEdit === 1 && !bulk) acts.push({ name: '修改', value: 'edit' });
  if (modelPerm.canDelete === 1) acts.push({ name: bulk ? '删除 ' + targets.length + ' 项' : '删除', value: 'delete', color: '#ee0a24' });
  return acts;
});
let longPressTimer = null;
let longPressStart = null;
let suppressTaskClickUntil = 0;
const cancelGanttLongPress = () => {
  if (longPressTimer) { clearTimeout(longPressTimer); longPressTimer = null; }
  longPressStart = null;
};
/** 从触摸事件定位任务（gantt.locate 返回任务 id） */
const findGanttRowByEvent = (e) => {
  const gantt = window.gantt;
  if (!gantt || !gantt.locate || !e) return null;
  const taskId = gantt.locate(e);
  if (taskId === undefined || taskId === null) return null;
  return dataList.value.find(r => String(r.id) === String(taskId)) || null;
};
const openGanttActionSheet = (row) => {
  if (modelPerm.canEdit !== 1 && modelPerm.canDelete !== 1) return;
  actionSheetRow.value = row;
  /** 长按已勾选行且勾选多行时，菜单作用于整个勾选集合（标题提示批量） */
  const inSel = ganttSelectedIds.value.some(x => String(x) === String(row.id));
  actionSheetTitle.value = inSel && ganttSelectedIds.value.length > 1
    ? '已选 ' + ganttSelectedIds.value.length + ' 项'
    : (row['${mainCol.columnName}'] || '操作');
  actionSheetVisible.value = true;
};
const onGanttTouchStart = (e) => {
  if (!e.touches || e.touches.length !== 1) return;
  const row = findGanttRowByEvent(e);
  if (!row) return;
  const t = e.touches[0];
  longPressStart = { x: t.clientX, y: t.clientY, row };
  longPressTimer = setTimeout(() => {
    longPressTimer = null;
    const pressed = longPressStart;
    longPressStart = null;
    if (!pressed) return;
    suppressTaskClickUntil = Date.now() + 900;
    openGanttActionSheet(pressed.row);
  }, 500);
};
const onGanttTouchMove = (e) => {
  if (!longPressStart || !e.touches || !e.touches.length) return;
  const t = e.touches[0];
  if (Math.abs(t.clientX - longPressStart.x) > 10 || Math.abs(t.clientY - longPressStart.y) > 10) cancelGanttLongPress();
};
const onGanttTouchEnd = () => { cancelGanttLongPress(); };

/** 批量删除勾选数据（顶部批量栏与长按菜单共用；未传参时作用于整个勾选集合） */
const handleBatchDelete = (targets) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    vant.showToast('没有删除权限');
    return;
  }
  const list = (targets && targets.length) ? targets : dataList.value.filter(r => ganttSelectedIds.value.some(x => String(x) === String(r.id)));
  if (!list.length) return;
  confirmMsg.value = '确定要删除选中的 ' + list.length + ' 项数据吗？';
  confirmAction.value = async () => {
    for (const it of list) {
      await request({ url: \`/lowCode/data/\${tableName}/\${it.id}\`, method: 'delete' });
    }
    const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
    if (success) success('删除成功');
    ganttSelectedIds.value = [];
    onRefresh();
  };
  confirmVisible.value = true;
};
const onActionSelect = (action) => {
  actionSheetVisible.value = false;
  const row = actionSheetRow.value;
  if (!row) return;
  if (action.value === 'edit') {
    handleUpdate(row);
  } else if (action.value === 'delete') {
    /** 勾选集合多行时批量删除（复用顶部批量栏逻辑） */
    const targets = getGanttActionTargets(row);
    if (targets.length > 1) {
      handleBatchDelete(targets);
    } else {
      handleDelete(row);
    }
  }
};

/** 初始化/刷新甘特图：只读展示，点击任务条查看详情 */
const renderGantt = () => {
  if (!ganttContainer.value) return;
  const gantt = window.gantt;
  if (!gantt) return;
  if (!ganttReady) {
    gantt.i18n.setLocale('cn');
    /** 只读展示：禁止拖动/拉伸任务条（时间编辑通过表单进行） */
    gantt.config.drag_move = false;
    gantt.config.drag_resize = false;
    gantt.config.drag_progress = false;
    gantt.config.drag_links = false;
    gantt.config.row_height = 36;
    gantt.config.min_column_width = 40;
    /** 启用多选插件：复选框可勾选多行（dhtmlx 多选需插件激活，config.multiselect 单独设置无效） */
    gantt.plugins({ multiselect: true });
    /** 点复选框列时阻止多选插件默认单选（改由 onTaskClick 中复选框切换逻辑接管） */
    gantt.attachEvent('onBeforeMultiSelect', (e) => {
      const hit = e && (e.target || e.srcElement);
      if (inGanttCheckboxArea(hit)) return false;
      return true;
    });
    /** 窄屏精简为「复选框 + 单列任务名」（时间轴横向滑动浏览） */
    gantt.config.columns = [
      { name: 'checkbox', label: '', width: 36, align: 'center', template: (obj) => (ganttSelectedIds.value.some(x => String(x) === String(obj.id)) ? "<input type='checkbox' class='gantt-row-checkbox' checked />" : "<input type='checkbox' class='gantt-row-checkbox' />") },
      { name: 'text', label: '任务名称', width: 110, tree: false }
    ];
    gantt.attachEvent('onTaskClick', (id, e) => {
      if (Date.now() < suppressTaskClickUntil) return false;
      const hit = e && (e.target || e.srcElement);
      /** 点复选框列：切换该行勾选（不打开详情） */
      if (inGanttCheckboxArea(hit)) {
        e.preventDefault();
        const cbRow = dataList.value.find(r => String(r.id) === String(id));
        if (!cbRow) return false;
        const exists = ganttSelectedIds.value.some(x => String(x) === String(id));
        if (exists) {
          ganttSelectedIds.value = ganttSelectedIds.value.filter(x => String(x) !== String(id));
          gantt.unselectTask(id);
        } else {
          ganttSelectedIds.value = ganttSelectedIds.value.concat([cbRow.id]);
          gantt.selectTask(id);
        }
        syncGanttCheckboxes();
        return false;
      }
      /** 点任务条打开详情（不联动勾选集合，避免查看详情时误清已勾选行） */
      const row = dataList.value.find(r => String(r.id) === String(id));
      if (row) handleView(row);
      return false;
    });
    /** 点击空白区域：清空勾选 */
    gantt.attachEvent('onEmptyClick', () => {
      ganttSelectedIds.value = [];
      clearGanttSelection();
      syncGanttCheckboxes();
    });
    resizeGantt();
    gantt.init(ganttContainer.value);
    ganttContainer.value.addEventListener('touchstart', onGanttTouchStart, { passive: true });
    ganttContainer.value.addEventListener('touchmove', onGanttTouchMove, { passive: true });
    ganttContainer.value.addEventListener('touchend', onGanttTouchEnd);
    ganttContainer.value.addEventListener('touchcancel', onGanttTouchEnd);
    ganttReady = true;
  }
  gantt.clearAll();
  gantt.parse({ data: buildGanttTasks(), links: [] });
  /** 重建后恢复选中高亮（clearAll 会清掉 dhtmlx 选中状态，与勾选集合保持同步；支持多选） */
  restoreGanttSelection();
  resizeGantt();
};

watch(dataList, () => {
  nextTick(() => {
    renderGantt();
    /** 数据刷新后同步勾选：已不在列表中的数据取消勾选 */
    const idSet = new Set(dataList.value.map(r => String(r.id)));
    const kept = ganttSelectedIds.value.filter(x => idSet.has(String(x)));
    if (kept.length !== ganttSelectedIds.value.length) {
      ganttSelectedIds.value = kept;
      restoreGanttSelection();
      syncGanttCheckboxes();
    }
  });
}, { deep: true });

onBeforeUnmount(() => { cancelGanttLongPress(); if (ganttReady && window.gantt) { window.gantt.clearAll(); } });`);
  }
  return blocks.length ? '\n' + blocks.join('\n\n') : '';
}

/**
 * 特殊展示形式的列表项渲染（移动端适配形态）
 * @param {Object} ctx 生成上下文（含各模式开关与字段名）
 * @param {Object} parts 已生成的片段（title/info/ops/明细）
 */
function genSpecialCells(ctx, { mainCol, infoHtml, opsHtml, detailHtml }) {
  const { isTextOnly, isCard, isCollapse, isTimeline, isCalendar, isGantt, imgColName, cardImgCol, cardImgIsVideo } = ctx;
  const titleLine = `          <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>`;
  const opsRow = `          <div class="ml-ops-row" @click.stop>
${opsHtml}
          </div>`;
  // 题文：标题 + 内容摘要（优先大文本字段）
  if (isTextOnly) {
    return `        <div v-for="item in dataList" :key="item.id" class="ml-flat-item ml-to-item" @click="handleView(item)">
${titleLine}
          <div class="ml-to-summary">{{ getSummary(item) }}</div>
${opsRow}
        </div>`;
  }
  // 卡片：可选封面（仅显式配置的图片/视频字段）+ 标题 + 字段信息
  if (isCard) {
    const coverHtml = !cardImgCol ? '' : cardImgIsVideo ? `          <div class="ml-card-cover">
            <template v-if="getFirstImage(item)">
              <video :src="getFirstImage(item)" muted playsinline preload="metadata" class="ml-card-cover-media"></video>
              <div class="ml-card-play"><van-icon name="play-circle-o" /></div>
            </template>
            <div v-else class="ml-card-cover-ph" :style="{ background: thumbGradient(item) }">
              <van-icon :name="thumbIcon(item)" class="ml-card-cover-ph-icon" />
            </div>
          </div>
` : `          <div class="ml-card-cover">
            <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-card-cover-media">
              <template #error>
                <div class="ml-card-cover-ph" :style="{ background: thumbGradient(item) }">
                  <van-icon :name="thumbIcon(item)" class="ml-card-cover-ph-icon" />
                </div>
              </template>
            </van-image>
            <div v-else class="ml-card-cover-ph" :style="{ background: thumbGradient(item) }">
              <van-icon :name="thumbIcon(item)" class="ml-card-cover-ph-icon" />
            </div>
          </div>
`;
    return `        <div v-for="item in dataList" :key="item.id" class="ml-flat-item ml-card-item" @click="handleView(item)">
${coverHtml}${titleLine}
${infoHtml}
${opsRow}
        </div>`;
  }
  // 折叠面板：标题行（缩略图+标题+字段信息）+ 展开字段明细与操作
  if (isCollapse) {
    const thumbHtml = !cardImgCol ? '' : cardImgIsVideo ? `                <div class="ml-collapse-thumb">
                  <video v-if="getFirstImage(item)" :src="getFirstImage(item)" muted playsinline preload="metadata" class="ml-collapse-thumb-media"></video>
                  <div v-else class="ml-collapse-thumb-ph" :style="{ background: thumbGradient(item) }">
                    <van-icon :name="thumbIcon(item)" class="ml-collapse-thumb-ph-icon" />
                  </div>
                </div>
` : `                <div class="ml-collapse-thumb">
                  <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-collapse-thumb-media">
                    <template #error>
                      <div class="ml-collapse-thumb-ph" :style="{ background: thumbGradient(item) }">
                        <van-icon :name="thumbIcon(item)" class="ml-collapse-thumb-ph-icon" />
                      </div>
                    </template>
                  </van-image>
                  <div v-else class="ml-collapse-thumb-ph" :style="{ background: thumbGradient(item) }">
                    <van-icon :name="thumbIcon(item)" class="ml-collapse-thumb-ph-icon" />
                  </div>
                </div>
`;
    return `        <van-collapse v-if="dataList.length" v-model="activeCollapse" class="ml-collapse">
          <van-collapse-item v-for="item in dataList" :key="item.id" :name="String(item.id)">
            <template #title>
              <div class="ml-collapse-head">
${thumbHtml}                <div class="ml-collapse-title-box">
${titleLine}
${infoHtml}
                </div>
              </div>
            </template>
            <div class="ml-collapse-body">
${detailHtml}
              <div class="ml-ops-row" @click.stop>
                <van-button size="mini" plain @click="handleView(item)">查看</van-button>
${opsHtml}
              </div>
            </div>
          </van-collapse-item>
        </van-collapse>`;
  }
  // 时间轴：左侧时间点线 + 右侧卡片（时间 + 缩略图 + 标题）
  if (isTimeline) {
    const tlThumbHtml = !imgColName ? '' : `                <div class="ml-tl-thumb">
                  <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-tl-thumb-img">
                    <template #error>
                      <div class="ml-tl-thumb-ph" :style="{ background: thumbGradient(item) }">
                        <van-icon :name="thumbIcon(item)" class="ml-tl-thumb-ph-icon" />
                      </div>
                    </template>
                  </van-image>
                  <div v-else class="ml-tl-thumb-ph" :style="{ background: thumbGradient(item) }">
                    <van-icon :name="thumbIcon(item)" class="ml-tl-thumb-ph-icon" />
                  </div>
                </div>
`;
    return `        <div class="ml-tl-list">
          <div v-for="item in dataList" :key="item.id" class="ml-tl-item" @click="handleView(item)">
            <div class="ml-tl-rail"><span class="ml-tl-dot"></span></div>
            <div class="ml-tl-body">
              <div class="ml-tl-time">{{ getDate(item) || '未设置时间' }}</div>
              <div class="ml-tl-main">
${tlThumbHtml}                <div class="ml-tl-text">
${titleLine}
${infoHtml}
                </div>
              </div>
${opsRow}
            </div>
          </div>
        </div>`;
  }
  // 日历：FullCalendar 完整日历（与 PC 端形态一致，一个日历内展示全部数据）
  if (isCalendar) {
    return `        <div class="ml-calendar-view">
          <FullCalendar :options="calendarOptions" />
        </div>`;
  }
  // 甘特图：dhtmlx 完整甘特图（与 PC 端形态一致，一个图表内展示多条数据）
  if (isGantt) {
    return `        <div ref="ganttContainer" class="ml-gantt-chart"></div>`;
  }
  return '';
}

function genTemplate(table, columns, ctx) {
  const { isFlow, mainCol, labelCols, bizListCols, queryCol, treeCol, advancedCols, isImageText, isGallery, isSpecial, isCalendar, isGantt, imgColName, cardImgCol, cardImgIsVideo } = ctx;

  const labelHtml = genFieldLines(labelCols);

  const fallbackLabel = labelCols.length === 0 ? `            <div class="custom-label">ID: {{ item.id }}</div>` : '';
  const infoHtml = [labelHtml, fallbackLabel].filter(Boolean).join('\n');

  const flowButtonHtml = isFlow 
    ? `              <van-button v-if="modelPerm.canEdit === 1 && (item.audit_status == '0' || !item.audit_status)" size="mini" type="success" plain @click="handleSubmit(item)">提交审核</van-button>\n`
    : '';

  // 顶部工具条按钮（分类 / 筛选）
  const treeButtonHtml = treeCol ? `
      <div class="ml-topbar-btn" @click="catDrawerVisible = true">
        <van-icon name="apps-o" />
        <span>分类</span>
      </div>` : '';
  const advButtonHtml = advancedCols.length ? `
      <div class="ml-topbar-btn" @click="advDrawerVisible = true">
        <van-icon name="filter-o" />
        <span>筛选</span>
      </div>` : '';

  // 左侧分类抽屉
  const catDrawerHtml = treeCol ? `
    <!-- 左侧分类抽屉 -->
    <van-popup v-model:show="catDrawerVisible" position="left" :style="{ width: '78%', height: '100%' }">
      <div class="ml-drawer-head">
        <span>分类筛选</span>
        <van-icon name="cross" @click="catDrawerVisible = false" />
      </div>
      <div class="ml-cat-list">
        <div class="ml-cat-item" :class="{ active: queryParams.${treeCol.columnName} === '' }" @click="selectCat('')">全部</div>
        <div v-for="cat in flatTreeOptions" :key="cat.id" class="ml-cat-item" :class="{ active: String(queryParams.${treeCol.columnName}) === String(cat.id) }" :style="{ paddingLeft: (14 + cat._depth * 16) + 'px' }" @click="selectCat(cat.id)">{{ cat.label }}</div>
        <div v-if="!flatTreeOptions.length" class="ml-cat-empty">暂无分类数据</div>
      </div>
    </van-popup>` : '';

  // 右侧高级查询抽屉
  const advDrawerHtml = advancedCols.length ? `
    <!-- 右侧高级查询抽屉 -->
    <van-popup v-model:show="advDrawerVisible" position="right" :style="{ width: '86%', height: '100%' }">
      <div class="ml-drawer-head">
        <span>高级查询</span>
        <van-icon name="cross" @click="advDrawerVisible = false" />
      </div>
      <div class="ml-adv-body">
${genAdvancedFieldsHtml(advancedCols)}
        <div class="ml-adv-actions">
          <van-button block plain @click="resetAdvanced">重置</van-button>
          <van-button block type="primary" @click="applyAdvanced">查询</van-button>
        </div>
      </div>
    </van-popup>` : '';

  // 标题区：图文模式为「左图位 + 右题文」，画廊模式为「全宽封面 + 下方题文」，否则纯标题
  const titleHtml = isImageText ? `            <div class="ml-card-row">
              <div class="ml-thumb">
                <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-thumb-img">
                  <template #error>
                    <div class="ml-thumb-ph" :style="{ background: thumbGradient(item) }">
                      <van-icon :name="thumbIcon(item)" class="ml-thumb-ph-icon" />
                    </div>
                  </template>
                </van-image>
                <div v-else class="ml-thumb-ph" :style="{ background: thumbGradient(item) }">
                  <van-icon :name="thumbIcon(item)" class="ml-thumb-ph-icon" />
                </div>
              </div>
              <div class="ml-card-main">
                <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>
${infoHtml}
              </div>
            </div>` : isGallery ? `            <div class="ml-gallery-card">
              <div class="ml-gallery-cover">
                <van-image v-if="getFirstImage(item)" :src="getFirstImage(item)" fit="cover" class="ml-gallery-cover-img">
                  <template #error>
                    <div class="ml-gallery-cover-ph" :style="{ background: thumbGradient(item) }">
                      <van-icon :name="thumbIcon(item)" class="ml-gallery-cover-ph-icon" />
                    </div>
                  </template>
                </van-image>
                <div v-else class="ml-gallery-cover-ph" :style="{ background: thumbGradient(item) }">
                  <van-icon :name="thumbIcon(item)" class="ml-gallery-cover-ph-icon" />
                </div>
              </div>
              <div class="ml-gallery-body">
                <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>
${infoHtml}
              </div>
            </div>` : `            <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>`;

  const labelSlotHtml = (isImageText || isGallery) ? '' : `          <template #label>
${infoHtml}
          </template>
`;

  // 操作按钮组（各展示形式共用：修改/删除/提交审核）
  const opsHtml = `            <div class="item-ops" @click.stop>
              <van-button v-if="modelPerm.canEdit === 1" size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>
              <van-button v-if="modelPerm.canDelete === 1" size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>
${flowButtonHtml}            </div>`;
  // 列表内容：特殊展示形式（移动端适配）与既有 van-cell 结构二选一
  const cellLoopHtml = isSpecial
    ? genSpecialCells(ctx, { mainCol, infoHtml, opsHtml, detailHtml: genFieldLines(bizListCols) || '            <div class="custom-label">暂无更多信息</div>' })
    : `        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">
          <template #title>
${titleHtml}
          </template>
${labelSlotHtml}          <template #value>
${opsHtml}
          </template>
        </van-cell>`;

  // 甘特图长按任务条操作菜单（仅甘特图形态渲染）
  const ganttSheetHtml = isGantt ? `
    <!-- 长按任务条操作菜单 -->
    <van-action-sheet v-model:show="actionSheetVisible" :title="actionSheetTitle" :actions="actionSheetActions" cancel-text="取消" :close-on-click-overlay="false" @select="onActionSelect" />` : '';

  // 甘特图批量删除栏（勾选数据后吸顶滑出，作用于整个勾选集合；仅甘特图形态渲染）
  const ganttBulkBarHtml = isGantt ? `
    <!-- 批量删除栏：勾选数据后吸顶显示，一键删除整个勾选集合 -->
    <div v-if="ganttSelectedIds.length && modelPerm.canDelete === 1" class="ml-gantt-bulk-bar">
      <span class="ml-gantt-bulk-text">已选 <em>{{ ganttSelectedIds.length }}</em> 项</span>
      <van-button type="danger" size="small" round icon="delete-o" class="ml-gantt-bulk-del" @click="handleBatchDelete()">删除</van-button>
    </div>` : '';

  // 日历模式：FullCalendar 直接置于下拉刷新容器内（不渲染 van-list，避免列表加载逻辑干扰日历）
  const listBodyHtml = isCalendar
    ? `    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
${cellLoopHtml}
    </van-pull-refresh>`
    : `    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">
${cellLoopHtml}
      </van-list>
    </van-pull-refresh>`;

  return `<template>
  <div class="mobile-list-container">
    <div class="ml-topbar">
      <van-search v-model="queryParams.${queryCol.columnName}" placeholder="请输入${queryCol.columnComment}" @search="onSearch" />${treeButtonHtml}${advButtonHtml}
    </div>${ganttBulkBarHtml}
${listBodyHtml}
    
    <van-button v-if="modelPerm.canAdd === 1" icon="plus" type="primary" round class="add-btn" @click="handleAdd" />
${catDrawerHtml}${advDrawerHtml}

    <!-- 侧边栏表单 -->
    <van-popup v-model:show="showDetail" position="right" :style="{ width: '100%', height: '100%' }">
      <dynamic-renderer v-if="showDetail" :path="getFormPath()" :id="currentId" :mode="formMode" @success="handleSuccess" @cancel="showDetail = false" @switch-mode="handleSwitchMode" />
    </van-popup>${ganttSheetHtml}
    <!-- 确认弹窗 -->
    <van-dialog 
      v-model:show="confirmVisible" 
      title="提示" 
      :message="confirmMsg" 
      show-cancel-button 
      @confirm="onConfirmAction" 
    />
  </div>
</template>`;
}

function genScript(table, columns, ctx) {
  const { isFlow, queryCol, treeCol, advancedCols, isImageText, isGallery, imgColName, mainCol, isCard, isCollapse, isTimeline, isCalendar, isGantt, dateColName, endDateColName } = ctx;

  const optionsInit = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => `const ${col.columnName}Options = ref([]);`)
    .join('\n');

  const optionsLoad = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => {
      if (isTextOptionType(col)) {
        return buildTextOptionsAssign(col);
      }
      return `  metadataStore.getCategoryTree(tableName + '_${col.columnName}', appId).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group'].includes('${col.componentType}')) {
      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${col.columnName}Options.value = data || [];
    }
  });`;
    })
    .join('\n');

  // 查询参数初始化行（顶部搜索 + 树字段 + 高级字段）
  const queryInitLines = [`  ${queryCol.columnName}: '',`];
  if (treeCol && treeCol.columnName !== queryCol.columnName) {
    queryInitLines.push(`  ${treeCol.columnName}: '',`);
  }
  advancedCols.forEach(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      queryInitLines.push(`  ${c.columnName}_begin: '',`);
      queryInitLines.push(`  ${c.columnName}_end: '',`);
    } else {
      queryInitLines.push(`  ${c.columnName}: '',`);
    }
  });
  // 日历模式：视窗日期范围参数占位（datesSet 时写入）
  if (isCalendar) {
    if (endDateColName) {
      queryInitLines.push(`  ${dateColName}_lt: '',`);
      queryInitLines.push(`  ${endDateColName}_gte: '',`);
    } else {
      queryInitLines.push(`  ${dateColName}: '',`);
    }
  }

  // 请求参数收集（空值不下发，范围字段拼为 begin,end）
  const collectLines = [];
  collectLines.push(`  if (queryParams.${queryCol.columnName} !== '' && queryParams.${queryCol.columnName} != null) params.${queryCol.columnName} = queryParams.${queryCol.columnName};`);
  if (treeCol && treeCol.columnName !== queryCol.columnName) {
    collectLines.push(`  if (queryParams.${treeCol.columnName} !== '' && queryParams.${treeCol.columnName} != null) params.${treeCol.columnName} = queryParams.${treeCol.columnName};`);
  }
  advancedCols.forEach(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      collectLines.push(`  if (queryParams.${c.columnName}_begin || queryParams.${c.columnName}_end) params.${c.columnName} = [queryParams.${c.columnName}_begin, queryParams.${c.columnName}_end].join(',');`);
    } else {
      collectLines.push(`  if (queryParams.${c.columnName} !== '' && queryParams.${c.columnName} != null) params.${c.columnName} = queryParams.${c.columnName};`);
    }
  });
  // 日历模式：视窗日期范围参数（配置结束字段时按「与视窗重叠」查询，否则按开始日期范围查询）
  if (isCalendar) {
    if (endDateColName) {
      collectLines.push(`  if (queryParams.${dateColName}_lt !== '' && queryParams.${dateColName}_lt != null) params.${dateColName}_lt = queryParams.${dateColName}_lt;`);
      collectLines.push(`  if (queryParams.${endDateColName}_gte !== '' && queryParams.${endDateColName}_gte != null) params.${endDateColName}_gte = queryParams.${endDateColName}_gte;`);
    } else {
      collectLines.push(`  if (queryParams.${dateColName} !== '' && queryParams.${dateColName} != null) params.${dateColName} = queryParams.${dateColName};`);
    }
  }

  // 高级查询重置
  const advResetLines = advancedCols.map(c => {
    if (c.componentType && c.componentType.includes('-range')) {
      return `  queryParams.${c.columnName}_begin = '';\n  queryParams.${c.columnName}_end = '';`;
    }
    return `  queryParams.${c.columnName} = '';`;
  }).join('\n');

  // 高级查询弹层状态（picker / 日期）
  const advStateDecls = advancedCols.map(c => {
    const cap = pascal(c.columnName);
    if (c.componentType && c.componentType.includes('-range')) {
      return `const show${cap}Begin = ref(false);
const show${cap}End = ref(false);
const dateVal${cap}Begin = ref(todayArr());
const dateVal${cap}End = ref(todayArr());`;
    }
    if (c.componentType === 'date-picker' || (c.componentType && c.componentType.includes('date'))) {
      return `const show${cap}Date = ref(false);
const dateVal${cap} = ref(todayArr());`;
    }
    if (REMOTE_DATA_COMPONENTS.includes(c.componentType)) {
      return `const show${cap}Picker = ref(false);
const pickerColumns${cap} = computed(() => flattenOptions(${c.columnName}Options.value).map(o => ({ text: o.label, value: o.id })));`;
    }
    return '';
  }).filter(Boolean).join('\n');

  // 左树抽屉逻辑
  const treeLogic = treeCol ? `
const catDrawerVisible = ref(false);
const flatTreeOptions = computed(() => flattenOptions(${treeCol.columnName}Options.value));
const selectCat = (id) => {
  queryParams.${treeCol.columnName} = id;
  catDrawerVisible.value = false;
  onRefresh();
};` : '';

  // 高级查询抽屉逻辑
  const advLogic = advancedCols.length ? `
const advDrawerVisible = ref(false);
${advStateDecls}
const applyAdvanced = () => {
  advDrawerVisible.value = false;
  onRefresh();
};
const resetAdvanced = () => {
${advResetLines}
};` : '';

  // 是否有日期类高级字段（决定是否生成 todayArr）
  const hasDateAdv = advancedCols.some(c => c.componentType && c.componentType.includes('date'));

  // 图文/画廊模式：图片提取 + 渐变占位
  const getFirstImageFn = imgColName
    ? `const getFirstImage = (item) => {
  const files = parseFiles(item.${imgColName});
  return files.length ? getPreviewUrl(files[0]) : '';
};`
    : `const getFirstImage = () => '';`;
  // 图片处理逻辑：图文/画廊始终生成；卡片/折叠面板（需显式配置字段）、时间轴（自动首个图片字段）按条件生成
  const needImageLogic = isImageText || isGallery
    || ((isCard || isCollapse) && !!ctx.cardImgCol) || (isTimeline && !!imgColName);
  const imageTextLogic = needImageLogic ? `
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)', 'linear-gradient(135deg, #9a3412, #ea580c)',
  'linear-gradient(135deg, #6b21a8, #9333ea)', 'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
];
const THUMB_ICONS = ['photo-o', 'records', 'description', 'notes-o', 'orders-o', 'flag-o', 'star-o', 'fire-o'];
function hashIdx(str) {
  let h = 0;
  const s = String(str == null ? '' : str);
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0;
  return h % GRADIENTS.length;
}
const thumbGradient = (item) => GRADIENTS[hashIdx(item.${mainCol.columnName} || item.id)];
const thumbIcon = (item) => THUMB_ICONS[hashIdx(item.${mainCol.columnName} || item.id) % THUMB_ICONS.length];
${getFirstImageFn}` : '';

  // 日历模式：下拉刷新走日历视窗数据加载（不经过 van-list 的 onLoad）
  const onRefreshBody = isCalendar
    ? `const onRefresh = () => {
  // 日历：下拉刷新重新拉取当前视窗数据
  queryParams.pageNum = 1;
  loadCalendarData().finally(() => {
    refreshing.value = false;
  });
};`
    : `const onRefresh = () => {
  // 已有请求在加载中（如首次 van-list 自动加载）时跳过，避免并发重复请求
  if (loading.value) {
    refreshing.value = false;
    return;
  }
  queryParams.pageNum = 1;
  finished.value = false;
  loading.value = true;
  onLoad();
};`;

  // 时间轴（必有日期字段）：全量加载 + 按配置的日期字段降序（与 PC 端一致）
  const timelineSortLogic = isTimeline && dateColName ? `      // 时间轴：按配置的日期字段降序（最新在前，空值沉底）
      dataList.value.sort((a, b) => {
        const va = a['${dateColName}'] == null ? '' : String(a['${dateColName}']);
        const vb = b['${dateColName}'] == null ? '' : String(b['${dateColName}']);
        if (!va && !vb) return 0;
        if (!va) return 1;
        if (!vb) return -1;
        return vb.localeCompare(va);
      });
` : '';

  const flowFinishedCheck = isFlow
    ? `      if (dataList.value.length >= res.total) finished.value = true;`
    : `      if (dataList.value.length >= (res.total || 0)) finished.value = true;`;

  const flowSubmitLogic = isFlow
    ? `const handleSubmit = (item) => {
  confirmMsg.value = '确认提交审核吗？';
  confirmAction.value = async () => {
    const res = await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: ${table.id}, recordId: item.id } });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('提交成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};` : '';

  // 特殊展示形式（题文/卡片/折叠面板/时间轴/日历/甘特图）的脚本逻辑
  const specialLogic = genSpecialLogic(ctx);

  // 甘特图模式需要 nextTick（图表刷新时机）与 onBeforeUnmount（组件卸载清理）
  const vueImports = ['ref', 'reactive', 'computed', 'onMounted', 'watch'];
  if (isGantt) vueImports.push('nextTick', 'onBeforeUnmount');

  // 日历模式需要 FullCalendar 中文语言包（FullCalendar 组件已由 main.js 全局注册）
  const calendarImport = isCalendar ? `import zhCnLocale from '@fullcalendar/core/locales/zh-cn';\n` : '';

  return `<script setup>
import { ${vueImports.join(', ')} } from 'vue';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { getToken } from '@/utils/auth';
import DynamicRenderer from '@/components/lowCode/DynamicRenderer';
${calendarImport}
const metadataStore = useMetadataStore();
const dataList = ref([]);
const loading = ref(false);
const finished = ref(false);
const refreshing = ref(false);
const queryParams = reactive({
${queryInitLines.join('\n')}
  pageNum: 1,
  pageSize: ${isCalendar || isTimeline ? 9999 : 20}
});

// 通用工具：把树形选项展平（分类抽屉 / 选择器共用）
const flattenOptions = (list, depth) => {
  const out = [];
  (list || []).forEach(n => {
    out.push({ id: n.id, label: n.name || n.label || n.id, _depth: depth || 0 });
    if (n.children && n.children.length) out.push(...flattenOptions(n.children, (depth || 0) + 1));
  });
  return out;
};
${hasDateAdv ? `const todayArr = () => {
  const d = new Date();
  return [String(d.getFullYear()), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')];
};` : ''}

${optionsInit}

const showDetail = ref(false);
const currentId = ref(null);
const formMode = ref('view');

const tableName = '${table.tableName}';
const modelId = '${table.id}';
// 默认无权，权限加载完成后再显示按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canView: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (key === 'loaded') return;
        if (res.data[key] !== undefined && res.data[key] !== null) {
          modelPerm[key] = Number(res.data[key]) === 1 ? 1 : 0;
        }
      });
      if (res.data.canList == null) {
        modelPerm.canList = Number(res.data.canView) === 1 ? 1 : 0;
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};

const confirmVisible = ref(false);
const confirmMsg = ref('');
const confirmAction = ref(null);

onMounted(async () => {
  const appId = sessionStorage.getItem('App-Id');
${optionsLoad}
  await loadModelPermission();
${isCalendar ? '  // 日历：首个数据请求由 FullCalendar 视窗确定（datesSet）后自动触发' : '  onRefresh();'}
});

/** 收集请求参数：空值不下发，范围字段拼为 begin,end */
const buildQueryParams = () => {
  const params = { pageNum: queryParams.pageNum, pageSize: queryParams.pageSize };
${collectLines.join('\n')}
  return params;
};

const onLoad = async () => {
  loading.value = true;
  if (queryParams.pageNum === 1) {
    dataList.value = [];
    refreshing.value = false;
  }
  try {
    const res = await request({ url: \`/lowCode/data/\${tableName}/list\`, method: 'get', params: buildQueryParams() });
    if (res.code === 200) {
      dataList.value.push(...res.rows);
${timelineSortLogic}${flowFinishedCheck}
      queryParams.pageNum++;
    }
  } finally {
    loading.value = false;
  }
};

const onSearch = () => {
  onRefresh();
};

${onRefreshBody}
${treeLogic}
${advLogic}
${imageTextLogic}${specialLogic}

const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    vant.showToast('没有新增权限');
    return;
  }
  currentId.value = null;
  formMode.value = 'add';
  showDetail.value = true;
};

const handleView = (item) => {
  if (!modelPerm.loaded || modelPerm.canView !== 1) {
    vant.showToast('没有查看详情权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'view';
  showDetail.value = true;
};

/** 详情弹窗内切换表单模式（如详情页点「编辑」） */
const handleSwitchMode = (mode) => {
  formMode.value = mode;
};

const handleUpdate = (item) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    vant.showToast('没有修改权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'edit';
  showDetail.value = true;
};

const handleDelete = (item) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    vant.showToast('没有删除权限');
    return;
  }
  confirmMsg.value = '确定要删除该数据吗？';
  confirmAction.value = async () => {
    const res = await request({ url: \`/lowCode/data/\${tableName}/\${item.id}\`, method: 'delete' });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('删除成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};

${flowSubmitLogic}

const onConfirmAction = () => {
  if (confirmAction.value) confirmAction.value();
};

const handleSuccess = () => {
  showDetail.value = false;
  onRefresh();
};

const getFormPath = () => {
  const path = \`/dynamic/\${tableName}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  const base = appId ? \`/app/\${appId}\` : '';
  return \`\${base}/mobile\${path}\`;
};

const getLabel = (options, value) => {
  if (!options || !Array.isArray(options) || value === undefined || value === null) return value;
  const findItem = (list, val) => {
    for (const item of list) {
      if (String(item.id) === String(val)) return item;
      if (item.children && item.children.length > 0) {
        const found = findItem(item.children, val);
        if (found) return found;
      }
    }
    return null;
  };
  const item = findItem(options, value);
  return item ? item.name : value;
};

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || file.value || (typeof file === 'string' ? file : null);
  if (file.url && file.url.startsWith('http')) return file.url;
  // 后端返回的 url 是预览页地址（viewer 页），不能直接作图片 src，优先用文件 ID 拼媒体流地址
  let url = id ? \`/lowCode/file/preview?id=\${id}\` : (file.url || '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  return url;
};

const parseFiles = (val) => {
  if (!val) return [];
  let list = [];
  if (typeof val === 'string') {
    if (val.startsWith('[')) {
      try { list = JSON.parse(val); } catch (e) { list = []; }
    } else {
      list = val.split(',').filter(Boolean).map(i => ({ id: i }));
    }
  } else {
    list = Array.isArray(val) ? val : [val];
  }
  return list.map(i => (typeof i === 'object' ? i : { id: i }));
};
</script>`;
}

/** 特殊展示形式（移动端适配）的样式（无特殊模式时返回空串） */
function genSpecialStyles(ctx) {
  const { isTextOnly, isCard, isCollapse, isTimeline, isCalendar, isGantt } = ctx;
  if (!isTextOnly && !isCard && !isCollapse && !isTimeline && !isCalendar && !isGantt) return '';
  const blocks = [`/* 通用：普通卡片容器与底部操作行 */
.ml-flat-item {
  position: relative;
  background: #fff;
  padding: 12px 16px;
  margin-bottom: 8px;
}
.ml-ops-row {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}`];
  if (isTextOnly) blocks.push(`/* 题文模式：标题 + 内容摘要（两行省略） */
.ml-to-summary {
  color: #969799;
  font-size: 13px;
  margin-top: 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}`);
  if (isCard) blocks.push(`/* 卡片模式：圆角卡片 + 可选封面 */
.ml-card-item {
  margin: 0 12px 10px;
  border-radius: 10px;
  padding: 12px 14px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
}
.ml-card-cover {
  position: relative;
  height: 150px;
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 10px;
  background: #eef2f8;
}
.ml-card-cover-media {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
.ml-card-cover-media :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-card-play {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  font-size: 40px;
  color: rgba(255, 255, 255, 0.9);
}
.ml-card-cover-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-card-cover-ph-icon {
  font-size: 34px;
  color: rgba(255, 255, 255, 0.85);
}`);
  if (isCollapse) blocks.push(`/* 折叠面板模式 */
.ml-collapse {
  margin: 0 12px 12px;
}
.ml-collapse-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.ml-collapse-thumb {
  width: 56px;
  height: 56px;
  border-radius: 6px;
  overflow: hidden;
  flex-shrink: 0;
  background: #eef2f8;
}
.ml-collapse-thumb-media {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
.ml-collapse-thumb-media :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-collapse-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-collapse-thumb-ph-icon {
  font-size: 22px;
  color: rgba(255, 255, 255, 0.85);
}
.ml-collapse-title-box {
  flex: 1;
  min-width: 0;
}`);
  if (isTimeline) blocks.push(`/* 时间轴模式：左侧时间点线 + 右侧卡片 */
.ml-tl-list {
  padding: 4px 12px 0;
}
.ml-tl-item {
  display: flex;
}
.ml-tl-rail {
  width: 22px;
  flex-shrink: 0;
  position: relative;
}
.ml-tl-rail::before {
  content: '';
  position: absolute;
  left: 50%;
  top: 0;
  bottom: 0;
  width: 2px;
  margin-left: -1px;
  background: #e5e8ef;
}
.ml-tl-dot {
  position: absolute;
  left: 50%;
  top: 16px;
  width: 10px;
  height: 10px;
  margin-left: -5px;
  border-radius: 50%;
  background: #1989fa;
  border: 2px solid #fff;
  box-shadow: 0 0 0 2px #cfe6ff;
}
.ml-tl-body {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 10px;
}
.ml-tl-time {
  font-size: 12px;
  color: #1989fa;
  margin-bottom: 4px;
}
.ml-tl-main {
  display: flex;
  gap: 10px;
}
.ml-tl-thumb {
  width: 60px;
  height: 60px;
  border-radius: 6px;
  overflow: hidden;
  flex-shrink: 0;
  background: #eef2f8;
}
.ml-tl-thumb-img {
  width: 100%;
  height: 100%;
  display: block;
}
.ml-tl-thumb-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-tl-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-tl-thumb-ph-icon {
  font-size: 22px;
  color: rgba(255, 255, 255, 0.85);
}
.ml-tl-text {
  flex: 1;
  min-width: 0;
}`);
  if (isCalendar) blocks.push(`/* 日历模式：FullCalendar 完整日历（移动端紧凑适配） */
.ml-calendar-view {
  padding: 8px 12px 12px;
}
.ml-calendar-view :deep(.fc) {
  background: #fff;
  border-radius: 12px;
  padding: 8px 8px 4px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  font-size: 12px;
}
.ml-calendar-view :deep(.fc-toolbar) {
  flex-wrap: wrap;
  gap: 6px;
  row-gap: 8px;
  margin-bottom: 10px;
}
.ml-calendar-view :deep(.fc-toolbar-title) {
  font-size: 16px;
  font-weight: 600;
}
.ml-calendar-view :deep(.fc-button) {
  height: 28px;
  padding: 0 8px;
  font-size: 12px;
  text-transform: none;
}
.ml-calendar-view :deep(.fc-button-primary) {
  background: #fff;
  border: 1px solid #d9d9d9;
  color: #323233;
  box-shadow: none;
  border-radius: 6px;
}
.ml-calendar-view :deep(.fc-button-primary:not(:disabled):hover) {
  background: #f7f8fa;
  border-color: #d9d9d9;
  color: #323233;
}
.ml-calendar-view :deep(.fc-button-primary:not(:disabled).fc-button-active),
.ml-calendar-view :deep(.fc-button-primary:not(:disabled):active) {
  background: #1989fa;
  border-color: #1989fa;
  color: #fff;
}
.ml-calendar-view :deep(.fc-col-header-cell) {
  font-size: 11px;
  color: #969799;
}
.ml-calendar-view :deep(.fc-daygrid-day) {
  min-height: 64px;
}
.ml-calendar-view :deep(.fc-daygrid-day-number) {
  font-size: 12px;
  color: #323233;
}
.ml-calendar-view :deep(.fc-day-today) {
  background: #eef7ff !important;
}
.ml-calendar-view :deep(.fc-event) {
  border-radius: 3px;
  padding: 0 3px;
  font-size: 10px;
  cursor: pointer;
}
.ml-calendar-view :deep(.fc-daygrid-more-link) {
  font-size: 10px;
}`);
  if (isGantt) blocks.push(`/* 甘特图模式：dhtmlx 完整甘特图容器（一个图表内展示多条数据，容器高度由脚本自适应） */
.ml-gantt-chart {
  background: #fff;
  min-height: 240px;
  margin-bottom: 10px;
  overflow: hidden;
}
.ml-gantt-chart :deep(.gantt_container) {
  border: none;
  font-size: 12px;
}
.ml-gantt-chart :deep(.gantt_grid_scale .gantt_grid_head_cell),
.ml-gantt-chart :deep(.gantt_task_scale .gantt_scale_cell) {
  font-size: 11px;
}
.ml-gantt-chart :deep(.gantt_task_content) {
  font-size: 11px;
}
/* 勾选行任务条高亮（与复选框勾选态联动，明确选中反馈） */
.ml-gantt-chart :deep(.gantt_task_line.gantt_selected) {
  box-shadow: 0 0 0 2px #1989fa, 0 0 8px rgba(25, 137, 250, 0.55) !important;
}
.ml-gantt-chart :deep(.gantt-row-checkbox) {
  width: 18px;
  height: 18px;
}
/* 批量删除栏：勾选后吸顶滑出（白卡片 + 红色渐变按钮 + 入场动画） */
.ml-gantt-bulk-bar {
  position: sticky;
  top: 0;
  z-index: 999;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 12px;
  padding: 8px 12px 8px 16px;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  -webkit-backdrop-filter: blur(8px);
  backdrop-filter: blur(8px);
  animation: mlBulkSlideIn 0.25s ease-out;
}
@keyframes mlBulkSlideIn {
  from { opacity: 0; transform: translateY(-8px); }
  to { opacity: 1; transform: translateY(0); }
}
.ml-gantt-bulk-text {
  font-size: 14px;
  color: #646566;
}
.ml-gantt-bulk-text em {
  font-style: normal;
  font-weight: 700;
  font-size: 16px;
  color: #ee0a24;
  margin: 0 2px;
}
.ml-gantt-bulk-del {
  height: 32px !important;
  padding: 0 16px !important;
  font-size: 13px !important;
  border: none !important;
  background: linear-gradient(135deg, #ff6034, #ee0a24) !important;
  box-shadow: 0 3px 8px rgba(238, 10, 36, 0.3) !important;
  transition: transform 0.15s ease, opacity 0.15s ease;
}
.ml-gantt-bulk-del:active {
  transform: scale(0.96);
  opacity: 0.9;
}`);
  return '\n' + blocks.join('\n');
}

function genStyle(ctx) {
  const specialStyles = genSpecialStyles(ctx);
  return `<style scoped>
.mobile-list-container {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 80px;
}
.list-item {
  position: relative;
  margin-bottom: 8px;
  /* 底部预留悬浮操作行，按钮浮于卡片右下角、不占内容横向空间 */
  padding-bottom: 44px;
  min-height: 92px;
}
.custom-title {
  display: block;
  font-weight: 500;
  font-size: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* flex 子项默认 min-width:auto 会被 nowrap 标题撑破容器，置 0 使省略号生效 */
.list-item :deep(.van-cell__title) {
  min-width: 0;
}
.custom-label {
  color: #969799;
  font-size: 13px;
  margin-top: 4px;
}
/* 操作按钮悬浮于卡片右下角：脱离文档流、不占内容横向空间（原左右两栏布局标题仅剩半屏） */
.list-item :deep(.van-cell__value) {
  position: absolute;
  right: 12px;
  bottom: 6px;
  top: auto;
  min-width: 0;
}
.item-ops {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}
.add-btn {
  position: fixed !important;
  right: 20px !important;
  left: auto !important;
  bottom: 100px !important;
  width: 56px !important;
  height: 56px !important;
  border-radius: 50% !important;
  padding: 0 !important;
  background: linear-gradient(135deg, #1989fa, #0570e1) !important;
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.4) !important;
  border: none !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  z-index: 2000 !important;
  cursor: pointer;
  transition: transform 0.2s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}
.add-btn:active {
  transform: scale(0.9);
  opacity: 0.9;
}
.add-btn :deep(.van-icon),
.add-btn :deep(.van-button__icon) {
  font-size: 28px !important;
  color: #ffffff !important;
  font-weight: bold !important;
}
/* 顶部工具条（搜索框 + 分类/筛选按钮） */
.ml-topbar {
  display: flex;
  align-items: center;
  background: #fff;
}
.ml-topbar :deep(.van-search) {
  flex: 1;
  min-width: 0;
}
.ml-topbar-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 4px 12px 4px 0;
  color: #646566;
  font-size: 11px;
  flex-shrink: 0;
}
.ml-topbar-btn .van-icon {
  font-size: 20px;
}
/* 抽屉头部 */
.ml-drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  font-size: 16px;
  font-weight: 600;
  color: #323233;
  border-bottom: 1px solid #f2f3f5;
}
/* 左侧分类抽屉 */
.ml-cat-list {
  padding: 8px 0;
  overflow-y: auto;
  height: calc(100% - 57px);
  box-sizing: border-box;
}
.ml-cat-item {
  padding: 12px 14px;
  font-size: 14px;
  color: #323233;
}
.ml-cat-item.active {
  color: #1989fa;
  font-weight: 600;
  background: #f0f7ff;
}
.ml-cat-empty {
  padding: 40px 0;
  text-align: center;
  color: #969799;
  font-size: 13px;
}
/* 右侧高级查询抽屉 */
.ml-adv-body {
  padding: 12px;
  overflow-y: auto;
  height: calc(100% - 57px);
  box-sizing: border-box;
}
.ml-adv-field {
  margin-bottom: 8px;
}
.ml-adv-label {
  font-size: 13px;
  color: #646566;
  margin-bottom: 6px;
}
.ml-adv-range {
  display: flex;
  align-items: center;
  gap: 6px;
}
.ml-adv-range :deep(.van-field) {
  flex: 1;
  min-width: 0;
  border-radius: 6px;
}
.ml-adv-sep {
  color: #969799;
  font-size: 12px;
  flex-shrink: 0;
}
.ml-adv-actions {
  display: flex;
  gap: 10px;
  padding: 12px 0 4px;
}
/* 图文模式：左图右题文 */
.ml-card-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.ml-thumb {
  width: 100px;
  height: 72px;
  border-radius: 8px;
  flex-shrink: 0;
  overflow: hidden;
  background: #eef2f8;
}
.ml-thumb-img {
  width: 100%;
  height: 100%;
  display: block;
}
.ml-thumb-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-thumb-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-thumb-ph-icon {
  font-size: 26px;
  color: rgba(255, 255, 255, 0.85);
}
.ml-card-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
/* 信息行单行展示，超长文本省略，避免撑高卡片 */
.ml-card-main .custom-label {
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 画廊模式：全宽封面 + 下方题文（负 margin 抵消 van-cell 内边距，使封面铺满卡片宽度） */
.ml-gallery-cover {
  width: calc(100% + var(--van-cell-horizontal-padding, 16px) * 2);
  height: 160px;
  margin: calc(var(--van-cell-vertical-padding, 10px) * -1) 0 10px calc(var(--van-cell-horizontal-padding, 16px) * -1);
  overflow: hidden;
  background: #eef2f8;
}
.ml-gallery-cover-img {
  width: 100%;
  height: 100%;
  display: block;
}
.ml-gallery-cover-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ml-gallery-cover-ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ml-gallery-cover-ph-icon {
  font-size: 40px;
  color: rgba(255, 255, 255, 0.85);
}
${specialStyles}</style>`;
}

export function buildMobileListSfcTemplate(table, columns) {
  const bizListCols = columns.filter(c => c.isList === 1 && c.columnCategory === 'business');
  const mainCol = bizListCols[0] || columns[0];
  const labelCols = bizListCols.slice(1, 4);
  const isFlow = table.isWorkflowEnabled === '1';

  // 左树字段（isTree=1 优先，回退首个查询类树字段）
  const treeCol = findLeftTreeColumn(columns);
  const queryCols = columns.filter(c => c.isQuery === 1 && c.columnCategory === 'business');
  // 顶部搜索字段：优先非树字段
  const queryCol = queryCols.find(c => !treeCol || c.columnName !== treeCol.columnName) || queryCols[0] || mainCol;
  // 高级查询字段：排除树字段与顶部搜索字段
  const advancedCols = queryCols.filter(c =>
    (!treeCol || c.columnName !== treeCol.columnName) && c.columnName !== queryCol.columnName
  );

  const displayType = table.listDisplayType || '';
  // 图文模式（listDisplayType==='image-text'）：左侧图片位字段（配置优先，否则首个图片/视频字段）
  // 画廊模式（listDisplayType==='gallery'）：全宽封面 + 下方题文，共用同一图片字段解析
  const isImageText = displayType === 'image-text';
  const isGallery = displayType === 'gallery';
  const imgCols = columns.filter(c => IMAGE_COMPONENTS.includes(c.componentType));
  const imgCol = (table.displayImageField && imgCols.find(c => c.columnName === table.displayImageField)) || imgCols[0];
  const imgColName = imgCol ? imgCol.columnName : null;

  // 特殊展示形式（移动端适配）；时间轴/日历/甘特图无日期字段时降级为默认列表
  const isTextOnly = displayType === 'text-only';
  const isCard = displayType === 'card';
  const isCollapse = displayType === 'collapse';
  const dateCols = columns.filter(c => DATE_COMPONENTS.includes(c.componentType));
  const isTimeline = displayType === 'timeline' && dateCols.length > 0;
  const isCalendar = displayType === 'calendar' && dateCols.length > 0;
  const isGantt = displayType === 'gantt' && dateCols.length > 0;
  const isSpecial = isTextOnly || isCard || isCollapse || isTimeline || isCalendar || isGantt;
  // 时间字段：配置优先（displayTimeField），回退首个日期字段；结束字段防自环
  const dateCol = (isTimeline || isCalendar || isGantt)
    ? ((table.displayTimeField && dateCols.find(c => c.columnName === table.displayTimeField)) || dateCols[0])
    : null;
  const endCol = (isCalendar || isGantt) && table.displayEndTimeField && table.displayEndTimeField !== dateCol.columnName
    ? dateCols.find(c => c.columnName === table.displayEndTimeField) || null
    : null;
  // 卡片/折叠面板：封面/缩略图仅取显式配置的图片/视频字段（与 PC 端 EXPLICIT_IMAGE_MODES 一致）
  const cardImgCol = (isCard || isCollapse) && table.displayImageField
    ? imgCols.find(c => c.columnName === table.displayImageField) || null
    : null;

  const ctx = {
    isFlow, mainCol, labelCols, bizListCols, queryCol, treeCol, advancedCols,
    isImageText, isGallery, imgColName,
    isTextOnly, isCard, isCollapse, isTimeline, isCalendar, isGantt, isSpecial,
    dateColName: dateCol ? dateCol.columnName : null,
    endDateColName: endCol ? endCol.columnName : null,
    cardImgCol,
    cardImgIsVideo: !!cardImgCol && cardImgCol.componentType === 'video'
  };

  return [
    genTemplate(table, columns, ctx),
    genScript(table, columns, ctx),
    genStyle(ctx)
  ].join('\n\n');
}