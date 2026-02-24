import { FormPlugin } from 'amis-editor';

/**
 * 自定义修改了底层行为的 AMIS 表单编辑插件
 */
export class CustomFormPlugin extends FormPlugin {
    static id = 'FormPlugin';
    constructor(manager) {
        super(manager);
        this.name = '自定义高级表单';
        this.description = '支持表单名称绑定与已有模型字段复用的表单组件';
    }

    get scaffoldForm() {
        const defaultScaffold = super.scaffoldForm;

        // 插入我们要定制的配置项目
        const advancedFields = [
            {
                type: 'group',
                body: [
                    {
                        type: 'input-text',
                        name: 'lc_form_name',
                        label: '表单名称',
                        required: true,
                        placeholder: '输入中文名称',
                        onEvent: {
                            change: {
                                actions: [
                                    {
                                        actionType: 'custom',
                                        script: `
                      if (!event.data.lc_table_name_edited && window.pinyinPro && event.data.lc_form_name) {
                        const arr = window.pinyinPro.pinyin(event.data.lc_form_name, { toneType: 'none', type: 'array' });
                        const py = arr.map(s => s[0]).join('').toLowerCase();
                        event.setData({ ...event.data, lc_table_name: 'gen_t_' + py });
                      }
                    `
                                    }
                                ]
                            }
                        }
                    },
                    {
                        type: 'input-text',
                        name: 'lc_table_name',
                        label: '物理表名(tablename)',
                        required: true,
                        placeholder: '如: gen_t_xxx',
                        onEvent: {
                            change: {
                                actions: [
                                    {
                                        actionType: 'custom',
                                        script: 'event.setData({ ...event.data, lc_table_name_edited: true });'
                                    }
                                ]
                            }
                        }
                    }
                ]
            },
            {
                type: 'select',
                name: 'lc_reuse_table_id',
                label: '复用已创建的物理表',
                source: 'get:/api/lc/model/table/list',
                labelField: 'tableComment',
                valueField: 'id',
                searchable: true,
                clearable: true,
                placeholder: '【选填】选择后可读取现有字段'
            },
            {
                type: 'transfer',
                name: 'lc_reuse_column_ids',
                label: '选择要复用的已有字段',
                source: 'get:/api/lc/model/column/list?tableId=${lc_reuse_table_id}',
                labelField: 'columnComment',
                valueField: 'id',
                visibleOn: 'this.lc_reuse_table_id',
                searchable: true,
                selectMode: 'list'
            }
        ];

        if (defaultScaffold && Array.isArray(defaultScaffold.body)) {
            // 插入到原本配置界面的最上方
            defaultScaffold.body.unshift(...advancedFields);
        }

        return defaultScaffold;
    }
}
