import axios from 'axios';
import React, { useState } from 'react';
import { Editor, ShortcutKey, registerEditorPlugin, BasePlugin, RendererEventContext, SubRendererInfo, BasicSubRenderInfo } from 'amis-editor';
import { inject, observer } from 'mobx-react';
import { RouteComponentProps } from 'react-router-dom';
import { toast, Select, Drawer, Button, Pagination, confirm } from 'amis';
import { currentLocale, setLocale } from 'i18n-runtime';
import { Icon } from '../icons/index';
import { IMainStore } from '../store';
import '../renderer/MyRenderer';

// 专门为表单编辑器定义的插件，用于管理全局属性和组件过滤
class FormOnlyFilterPlugin extends BasePlugin {
    constructor(manager: any) {
        super(manager);
    }
    order = 9999;

    buildSubRenderers(
        context: RendererEventContext,
        renderers: Array<SubRendererInfo>
    ): BasicSubRenderInfo | Array<BasicSubRenderInfo> | void {
        renderers.forEach(renderer => {
            const tags = renderer.tags;
            if (!tags) return;

            const isFormItem = Array.isArray(tags)
                ? (tags.includes('表单项') || tags.includes('已创建表单项'))
                : (tags === '表单项' || tags === '已创建表单项');

            if (!isFormItem) {
                // 如果不是表单项，禁用该组件的插件
                renderer.disabledRendererPlugin = true;
            }
        });
    }
}

// 已创建表单项插件 - 动态注册当前模型的业务字段
class CustomFieldsPlugin extends BasePlugin {
    fields: any[] = [];

    constructor(manager: any, fields: any[]) {
        super(manager);
        this.fields = fields || [];
    }

    buildSubRenderers(
        context: RendererEventContext,
        renderers: Array<SubRendererInfo>
    ): BasicSubRenderInfo | Array<BasicSubRenderInfo> | void {
        const subRenderers: BasicSubRenderInfo[] = [];
        console.log('CustomFieldsPlugin buildSubRenderers called, fields count:', this.fields.length);

        this.fields.forEach(field => {
            const label = field.label;
            const name = field.name;
            const type = field.type || 'input-text';

            subRenderers.push({
                name: label,
                type: type,
                tags: ['表单项', '已创建表单项'],
                group: '已创建表单项',
                scaffold: {
                    ...field,
                    type: type,
                    label: label,
                    name: name
                },
                previewSchema: {
                    type: type,
                    label: label
                }
            } as any);
        });

        return subRenderers;
    }
}

let currentIndex = -1;
let host = `${window.location.protocol}//${window.location.host}`;

if (/^\/amis-editor-demo/.test(window.location.pathname)) {
    host += '/amis-editor';
}

const schemaUrl = `${host}/schema.json`;

const editorLanguages = [
    {
        label: '简体中文',
        value: 'zh-CN'
    },
    {
        label: 'English',
        value: 'en-US'
    }
];

export default inject('store')(
    observer(function ({
        store,
        location,
        history,
        match
    }: { store: IMainStore } & RouteComponentProps<{ id: string }>) {
        const index: number = parseInt(match.params.id, 10);
        const curLanguage = currentLocale();

        if (index !== currentIndex) {
            currentIndex = index;
        }

        const [fields, setFields] = useState<any[]>([]);
        const [plugins, setPlugins] = useState<any[]>([FormOnlyFilterPlugin]);
        const [editorKey, setEditorKey] = useState(0);


        const loadSchema = async () => {
            try {
                const res = await axios.get(`/api/lc/page/detail?id=${index}`);
                if (res.data.code === 200 && res.data.data) {
                    const pageData = res.data.data;

                    // 1. 加载 Schema
                    if (pageData.schema) {
                        try {
                            const schema = JSON.parse(pageData.schema);
                            store.updateSchema(schema);
                        } catch (e) {
                            console.error('Parse schema failed', e);
                            toast.error('解析页面配置失败', '错误');
                        }
                    }
                }
            } catch (error) {
                console.error('Load schema error', error);
                toast.error('加载页面配置失败', '错误');
            }
        };

        React.useEffect(() => {
            loadSchema();
        }, [index]);

        const handleSaveClick = () => {
            save(false);
        };

        async function save(saveHistory: boolean = false) {
            try {
                const res = await axios.put('/api/lc/page/update', {
                    id: index,
                    schema: JSON.stringify(store.schema),
                    saveHistory
                });
                if (res.data.code === 200) {
                    toast.success('保存成功', '提示');
                } else {
                    toast.error(res.data.msg || '保存失败', '错误');
                }
            } catch (error) {
                console.error('Save error', error);
                toast.error('保存失败', '错误');
            }
        }

        const onChange = (value: any) => {
            store.updateSchema(value);
        };

        return (
            <div className="Editor-Demo">
                <div className="Editor-header">
                    <div className="Editor-title">表单项编辑器</div>
                    <div className="Editor-view-mode-group-container">
                        <div className="Editor-view-mode-group">
                            <div
                                className={`Editor-view-mode-btn editor-header-icon ${!store.isMobile ? 'is-active' : ''}`}
                                onClick={() => store.setIsMobile(false)}
                            >
                                <Icon icon="pc-preview" title="PC模式" />
                            </div>
                            <div
                                className={`Editor-view-mode-btn editor-header-icon ${store.isMobile ? 'is-active' : ''}`}
                                onClick={() => store.setIsMobile(true)}
                            >
                                <Icon icon="h5-preview" title="移动模式" />
                            </div>
                        </div>
                    </div>

                    <div className="Editor-header-actions">
                        <div className={`header-action-btn m-1`} onClick={handleSaveClick}>
                            保存
                        </div>
                    </div>
                </div>
                <div className="Editor-inner">
                    <Editor
                        key={`editor-${index}-${editorKey}`}
                        theme={'cxd'}
                        preview={store.preview}
                        isMobile={store.isMobile}
                        value={store.schema}
                        onChange={onChange}
                        onPreview={() => store.setPreview(true)}
                        onSave={handleSaveClick}
                        className="is-fixed"
                        $schemaUrl={schemaUrl}
                        showCustomRenderersPanel={false}
                        plugins={[...plugins]}
                        amisEnv={{
                            fetcher: store.fetcher,
                            notify: store.notify,
                            alert: store.alert,
                            confirm: store.confirm,
                            copy: store.copy
                        }}
                    />
                </div>
            </div>
        );
    })
);
