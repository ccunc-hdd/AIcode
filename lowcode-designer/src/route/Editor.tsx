import axios from 'axios';
import React, { useState } from 'react';
import { Editor, ShortcutKey, BasePlugin, RendererEventContext, SubRendererInfo, BasicSubRenderInfo } from 'amis-editor';
import { inject, observer } from 'mobx-react';
import { RouteComponentProps } from 'react-router-dom';
import { toast, Select, Drawer, Button, Pagination, confirm } from 'amis';
import { currentLocale, setLocale } from 'i18n-runtime';
import { Icon } from '../icons/index';
import { IMainStore } from '../store';
import '../editor/DisabledEditorPlugin'; // 用于隐藏一些不需要的Editor预置组件
import '../renderer/MyRenderer';
import '../editor/MyRenderer';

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
        group: '已创建业务字段',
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

// 如果在 gh-pages 里面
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
    const curLanguage = currentLocale(); // 获取当前语料类型

    if (index !== currentIndex) {
      currentIndex = index;
      // store.updateSchema(store.pages[index].schema); // Don't use local store default
    }

    const [fields, setFields] = useState<any[]>([]);
    const [plugins, setPlugins] = useState<any[]>([]);
    const [editorKey, setEditorKey] = useState(0);

    // Load schema from backend
    const loadSchema = async () => {
      try {
        const res = await axios.get(`/api/lc/page/detail?id=${index}`);
        if (res.data.code === 200 && res.data.data) {
          const pageData = res.data.data;

          if (pageData.schema) {
            try {
              const schema = JSON.parse(pageData.schema);
              store.updateSchema(schema);
            } catch (e) {
              console.error('Parse schema failed', e);
              toast.error('解析页面配置失败', '错误');
            }
          }

          // 加载模型列信息
          if (pageData.modelId) {
            const columnRes = await axios.get(`/api/lc/model/column/listWithParam?tableId=${pageData.modelId}&columnCategory=business`);
            if (columnRes.data.code === 200) {
              const columns = (columnRes.data.data && columnRes.data.data.records) || [];
              setFields(columns);
              const DynamicCustomFieldsPlugin = class extends CustomFieldsPlugin {
                constructor(manager: any) {
                  super(manager, columns);
                }
              };
              setPlugins([DynamicCustomFieldsPlugin]);
              setEditorKey(k => k + 1);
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

    React.useEffect(() => {
      const handleMessage = (event: MessageEvent) => {
        // ... (existing message handling)
        const { type, schema } = event.data;
        if (type === 'update-schema' && schema) {
          store.updateSchema(schema);
        }
      };

      window.addEventListener('message', handleMessage);
      return () => {
        window.removeEventListener('message', handleMessage);
      };
    }, []);

    const handleSaveClick = () => {
      confirm('是否保存并同时写入历史记录？').then(
        (confirmed: boolean) => {
          save(confirmed);
        }
      );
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
          window.parent.postMessage(
            { type: 'schema-saved', schema: store.schema },
            '*'
          );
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

    // 历史版本列表和抽屉状态
    const [historyVisible, setHistoryVisible] = useState(false);
    const [historyList, setHistoryList] = useState<any[]>([]);
    const [historyPage, setHistoryPage] = useState(1);
    const [historyTotal, setHistoryTotal] = useState(0);

    const fetchHistory = async (page: number = 1) => {
      try {
        const res = await axios.get(
          `/api/lc/page/history/list?pageId=${index}&page=${page}&size=10`
        );
        if (res.data.code === 200) {
          const result = res.data.data;
          setHistoryList(result.records || []);
          setHistoryTotal(result.total || 0);
          setHistoryPage(page);
          setHistoryVisible(true);
        } else {
          toast.error(res.data.msg || '获取历史记录失败', '错误');
        }
      } catch (err) {
        toast.error('加载历史版本异常', '错误');
      }
    };

    const handleRestore = (schemaStr: string) => {
      try {
        const parsedSchema = JSON.parse(schemaStr);
        store.updateSchema(parsedSchema);
        store.updatePageSchemaAt(index);
        setHistoryVisible(false);
        toast.success('已应用历史版本，请点击保存将此版本作为最新版本', '成功');
      } catch (e) {
        toast.error('解析历史页面配置失败', '错误');
      }
    };

    // ... (rest of functions)

    return (
      <div className="Editor-Demo">
        <div className="Editor-header">
          {/* ... (title and view mode group) */}
          <div className="Editor-title">可视化编辑器</div>
          <div className="Editor-view-mode-group-container">
            <div className="Editor-view-mode-group">
              <div
                className={`Editor-view-mode-btn editor-header-icon ${!store.isMobile ? 'is-active' : ''
                  }`}
                onClick={() => {
                  store.setIsMobile(false);
                }}
              >
                <Icon icon="pc-preview" title="PC模式" />
              </div>
              <div
                className={`Editor-view-mode-btn editor-header-icon ${store.isMobile ? 'is-active' : ''
                  }`}
                onClick={() => {
                  store.setIsMobile(true);
                }}
              >
                <Icon icon="h5-preview" title="移动模式" />
              </div>
            </div>
          </div>

          <div className="Editor-header-actions">
            <ShortcutKey />
            <Select
              className="margin-left-space"
              options={editorLanguages}
              value={curLanguage}
              clearable={false}
              onChange={(e: any) => setLocale(e.value)}
            />
            <div
              className={`header-action-btn m-1`}
              onClick={() => {
                setHistoryPage(1);
                fetchHistory(1);
              }}
            >
              历史
            </div>
            <div className={`header-action-btn m-1`} onClick={handleSaveClick}>
              保存
            </div>
            <div
              className={`header-action-btn m-1 ${store.preview ? 'primary' : ''
                }`}
              onClick={() => {
                store.setPreview(!store.preview);
              }}
            >
              {store.preview ? '编辑' : '预览'}
            </div>
          </div>
        </div>
        <div className="Editor-inner">
          {/* ... (Editor component) */}
          <Editor
            key={`editor-${index}-${editorKey}`}
            theme={'cxd'}
            preview={store.preview}
            isMobile={store.isMobile}
            value={store.schema}
            onChange={onChange}
            onPreview={() => {
              store.setPreview(true);
            }}
            onSave={handleSaveClick}
            className="is-fixed"
            $schemaUrl={schemaUrl}
            showCustomRenderersPanel={true}
            plugins={plugins}
            amisEnv={{
              fetcher: store.fetcher,
              notify: store.notify,
              alert: store.alert,
              copy: store.copy
            }}
          />
        </div>

        {/* 历史记录抽屉 */}
        <Drawer
          position="right"
          size="md"
          title="页面历史记录"
          show={historyVisible}
          onHide={() => setHistoryVisible(false)}
        >
          {historyList.length === 0 ? (
            <div style={{ textAlign: 'center', marginTop: 50, color: '#999' }}>
              暂无历史记录
            </div>
          ) : (
            <div style={{ padding: '0 16px' }}>
              {historyList.map((item, idx) => (
                <div
                  key={item.id}
                  style={{
                    borderBottom: '1px solid #eee',
                    padding: '12px 0',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center'
                  }}
                >
                  <div>
                    <div style={{ fontSize: 14, color: '#333', marginBottom: 4 }}>
                      版本时间:{' '}
                      {item.createTime
                        ? new Date(item.createTime).toLocaleString()
                        : '未知时间'}
                    </div>
                    {item.createBy && (
                      <div style={{ fontSize: 12, color: '#666' }}>
                        操作人: {item.createBy}
                      </div>
                    )}
                    {item.remark && (
                      <div style={{ fontSize: 12, color: '#999' }}>
                        备注: {item.remark}
                      </div>
                    )}
                  </div>
                  <div>
                    <Button
                      level="link"
                      onClick={() => handleRestore(item.schema)}
                    >
                      恢复此版本
                    </Button>
                  </div>
                </div>
              ))}
              <div style={{ marginTop: 20, textAlign: 'right' }}>
                <Pagination
                  activePage={historyPage}
                  total={historyTotal}
                  perPage={10}
                  onPageChange={(page: number) => fetchHistory(page)}
                />
              </div>
            </div>
          )}
        </Drawer>
      </div>
    );
  })
);
