# 解包用 lc-* 组件源码副本（vendored）

本目录由 `npm run sync-components` 从 `huidiandian-ui/src/components/lowCode` 同步而来。

- **运行时**：lowcode-build-service 与 huidiandian-ui 可在不同容器；解包只读本目录，不访问 UI 容器。
- **维护**：UI 侧改了 Lc*.vue / DynamicRenderer.vue 后，在 monorepo 执行一次 sync，再重新构建本服务镜像。
