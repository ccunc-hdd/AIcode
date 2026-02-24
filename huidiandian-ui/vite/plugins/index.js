import veauryVitePlugins from 'veaury/vite/index.js'

import createAutoImport from './auto-import'
import createSvgIcon from './svg-icon'
import createCompression from './compression'
import createSetupExtend from './setup-extend'

import monacoEditorPlugin from 'vite-plugin-monaco-editor'

export default function createVitePlugins(viteEnv, isBuild = false) {
  const vitePlugins = [...veauryVitePlugins({ type: 'vue' })]
  vitePlugins.push(monacoEditorPlugin.default({}))
  vitePlugins.push(createAutoImport())
  vitePlugins.push(createSetupExtend())
  vitePlugins.push(createSvgIcon(isBuild))
  isBuild && vitePlugins.push(...createCompression(viteEnv))
  return vitePlugins
}
