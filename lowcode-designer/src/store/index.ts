import {types, getEnv, applySnapshot, getSnapshot, flow} from 'mobx-state-tree';
import {PageStore} from './Page';
import {when, reaction} from 'mobx';
let pagIndex = 1;
export const MainStore = types
  .model('MainStore', {
    pages: types.optional(types.array(PageStore), [
      {
        id: `${pagIndex}`,
        path: 'hello-world',
        label: 'Hello world',
        icon: 'fa fa-file',
        schema: {
          type: 'page',
          title: 'Hello world',
          body: '初始页面'
        }
      }
    ]),
    theme: 'cxd',
    asideFixed: true,
    asideFolded: false,
    offScreen: false,
    addPageIsOpen: false,
    preview: false,
    isMobile: false,
    schema: types.frozen()
  })
  .views(self => ({
    get fetcher() {
      return getEnv(self).fetcher;
    },
    get notify() {
      return getEnv(self).notify;
    },
    get alert() {
      return getEnv(self).alert;
    },
    get copy() {
      return getEnv(self).copy;
    }
  }))
  .actions(self => {
    function toggleAsideFolded() {
      self.asideFolded = !self.asideFolded;
    }

    function toggleAsideFixed() {
      self.asideFixed = !self.asideFixed;
    }

    function toggleOffScreen() {
      self.offScreen = !self.offScreen;
    }

    function setAddPageIsOpen(isOpened: boolean) {
      self.addPageIsOpen = isOpened;
    }

    function updateSchema(value: any) {
      self.schema = value;
    }

    function setPreview(value: boolean) {
      self.preview = value;
    }

    function setIsMobile(value: boolean) {
      self.isMobile = value;
    }

    const fetcher = getEnv(self).fetcher;

    function setPages(pages: any[]) {
      self.pages = pages as any;
    }

    const fetchPages = flow(function* fetchPages() {
      try {
        const result: any = yield fetcher({
          url: '/api/lc/page/list',
          method: 'get',
          data: {
            size: 1000 // Get all for now or implement pagination
          }
        });

        if (result.data.code === 200) {
          const records = result.data.data.records;
          const mappedPages = records.map((item: any) => ({
            id: String(item.id),
            path: item.pagePath,
            label: item.pageName,
            icon: item.icon || 'fa fa-file',
            schema: item.schema ? JSON.parse(item.schema) : {}
          }));
          (self as any).setPages(mappedPages);
        }
      } catch (e) {
        console.error(e);
      }
    });

    const addPage = flow(function* addPage(data: {
      label: string;
      path: string;
      icon?: string;
      schema?: any;
    }) {
      const payload = {
        pageName: data.label,
        pagePath: data.path,
        icon: data.icon,
        schema: JSON.stringify(data.schema || {}),
        pageCode: data.path, // Use path as code for now
        status: 1
      };

      const result: any = yield fetcher({
        url: '/api/lc/page/save',
        method: 'post',
        data: payload
      });

      if (result.data.code === 200) {
        getEnv(self).notify('success', 'Page created successfully');
        yield fetchPages(); // Refresh list
      } else {
        getEnv(self).notify('error', result.data.msg || 'Create failed');
      }
    });

    const removePageAt = flow(function* removePageAt(index: number) {
      const page = self.pages[index];
      if (!page || !page.id) return;

      const result: any = yield fetcher({
        url: '/api/lc/page/delete',
        method: 'delete',
        data: {id: page.id}
      });

      if (result.data.code === 200) {
        self.pages.splice(index, 1);
        getEnv(self).notify('success', 'Page deleted');
      } else {
        getEnv(self).notify('error', result.data.msg || 'Delete failed');
      }
    });

    const updatePageSchemaAt = flow(function* updatePageSchemaAt(
      index: number
    ) {
      const page = self.pages[index];
      const schema = self.schema;

      const payload = {
        id: page.id,
        pageName: page.label,
        pagePath: page.path,
        icon: page.icon,
        schema: JSON.stringify(schema),
        pageCode: page.path
      };

      const result: any = yield fetcher({
        url: '/api/lc/page/update',
        method: 'put',
        data: payload
      });

      if (result.data.code === 200) {
        page.updateSchema(schema);
        getEnv(self).notify('success', 'Page saved');
      } else {
        getEnv(self).notify('error', result.data.msg || 'Save failed');
      }
    });

    return {
      toggleAsideFolded,
      toggleAsideFixed,
      toggleOffScreen,
      setAddPageIsOpen,
      addPage,
      removePageAt,
      updatePageSchemaAt,
      updateSchema,
      setPreview,
      setIsMobile,
      setPages,
      fetchPages,
      afterCreate() {
        fetchPages();
      }
    };
  });

export type IMainStore = typeof MainStore.Type;
