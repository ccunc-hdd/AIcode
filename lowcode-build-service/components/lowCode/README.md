# 解包用 lc-* 组件源码副本（vendored）

本目录由 `npm run sync-components` 从 `huidiandian-ui/src/components/lowCode` 同步而来。

- **运行时**：lowcode-build-service 与 huidiandian-ui 可在不同容器；解包只读本目录，不访问 UI 容器。
- **维护**：UI 侧改了 Lc*.vue / DynamicRenderer.vue / create*Runtime.js 后，在 monorepo 执行一次 sync，再重新构建本服务镜像。
- **Runtime**：解包瘦身用的业务工厂（`createLcListRuntime.js` / `createLcFormRuntime.js`）与组件一并 vendored；改 runtime 也必须 sync，否则 build 镜像仍用旧副本。
