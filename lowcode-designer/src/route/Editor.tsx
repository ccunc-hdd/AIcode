import axios from 'axios';
import React from 'react';
import { Editor, ShortcutKey } from 'amis-editor';
import { inject, observer } from 'mobx-react';
import { RouteComponentProps } from 'react-router-dom';
import { toast, Select } from 'amis';
import { currentLocale, setLocale } from 'i18n-runtime';
import { Icon } from '../icons/index';
import { IMainStore } from '../store';
import '../editor/DisabledEditorPlugin'; // 用于隐藏一些不需要的Editor预置组件
import '../renderer/MyRenderer';
import '../editor/MyRenderer';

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

    // Load schema from backend
    const loadSchema = async () => {
      try {
        const res = await axios.get(`/api/lc/page/detail?id=${index}`);
        if (res.data.code === 200 && res.data.data && res.data.data.schema) {
          try {
            const schema = JSON.parse(res.data.data.schema);
            store.updateSchema(schema);
            store.updatePageSchemaAt(index); // Update local store state as well
          } catch (e) {
            console.error('Parse schema failed', e);
            toast.error('解析页面配置失败', '错误');
          }
        } else {
          // Fallback or just log if no schema found yet (new page)
          console.log('No schema found or error', res.data);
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

    async function save() {
      store.updatePageSchemaAt(index);
      try {
        const res = await axios.put('/api/lc/page/update', {
          id: index,
          schema: JSON.stringify(store.schema)
        });
        if (res.data.code === 200) {
          toast.success('保存成功', '提示');
          window.parent.postMessage({ type: 'schema-saved', schema: store.schema }, '*');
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
      store.updatePageSchemaAt(index);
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
              onClick={save}
            >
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
            theme={'cxd'}
            preview={store.preview}
            isMobile={store.isMobile}
            value={store.schema}
            onChange={onChange}
            onPreview={() => {
              store.setPreview(true);
            }}
            onSave={save}
            className="is-fixed"
            $schemaUrl={schemaUrl}
            showCustomRenderersPanel={true}
            amisEnv={{
              fetcher: store.fetcher,
              notify: store.notify,
              alert: store.alert,
              copy: store.copy
            }}
          />
        </div>
      </div>
    );
  })
);
