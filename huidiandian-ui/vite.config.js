import { defineConfig, loadEnv } from 'vite'
import path from 'path'
import createVitePlugins from './vite/plugins'
import federation from '@originjs/vite-plugin-federation'
import { nodePolyfills } from 'vite-plugin-node-polyfills'

// 自定义插件：过滤掉 warm-flow-ui 目录的文件
function createWarmFlowExcludePlugin() {
  return {
    name: 'warm-flow-exclude',
    resolveId(id) {
      // 排除所有来自 warm-flow-ui 的文件
      if (id.includes('warm-flow-ui')) {
        return false
      }
      return null
    },
    load(id) {
      // 如果文件路径包含 warm-flow-ui，返回空内容
      if (id.includes('warm-flow-ui')) {
        return ''
      }
      return null
    },
    transform(code, id) {
      // 如果文件路径包含 warm-flow-ui，返回空内容
      if (id.includes('warm-flow-ui')) {
        return ''
      }
      return null
    }
  }
}

// 本地开发专用插件：多应用动态页面源码（_local 目录）的 dev-only glob。
// 源码中以 import.meta.glob('__LOCAL_DYNAMIC_GLOB_*__') 占位：
// - dev：在 vite:import-glob 处理前替换为真实 glob，扫描 src/views/**/dynamic/_local/** 并支持 HMR；
// - build：替换为空对象 {}，本地挂载（junction）的多应用源码绝不会进入 build:prod 产物。
function createLocalDynamicGlobPlugin(isBuild) {
  const DEV_GLOB_MAP = {
    __LOCAL_DYNAMIC_GLOB_PC__: '../../views/pc/dynamic/_local/**/*.vue',
    __LOCAL_DYNAMIC_GLOB_MOBILE__: '../../views/mobile/dynamic/_local/**/*.vue'
  }
  return {
    name: 'local-dynamic-glob',
    enforce: 'pre',
    transform(code) {
      if (!code.includes('__LOCAL_DYNAMIC_GLOB_')) return null
      let next = code
      for (const [token, globPattern] of Object.entries(DEV_GLOB_MAP)) {
        if (!next.includes(token)) continue
        const callPattern = new RegExp(`import\\.meta\\.glob\\(\\s*'${token}'\\s*\\)`, 'g')
        next = next.replace(callPattern, isBuild ? '{}' : `import.meta.glob('${globPattern}')`)
      }
      return { code: next, map: null }
    }
  }
}

// https://vitejs.dev/config/
export default defineConfig(({ mode, command }) => {
  const env = loadEnv(mode, process.cwd())
  const { VITE_APP_ENV } = env
  // 后端接口（dev/proxy）：不配置时默认本机 8080（保持原行为）
  const proxyTarget = env.VITE_PROXY_TARGET || 'http://localhost:8080'
  // HMR：支持通过环境变量覆盖（适用于用 IP/域名访问 dev server 的场景）
  const hmrHost = env.VITE_HMR_HOST || undefined
  const hmrClientPort = env.VITE_HMR_CLIENT_PORT ? Number(env.VITE_HMR_CLIENT_PORT) : undefined
  // 本地动态页面源码根目录（_local 的 junction 目标）：各机器路径不同，写在 .env.development.local（已被 .gitignore 忽略），不入库
  const localDynamicRoot = env.VITE_LOCAL_DYNAMIC_ROOT
  return {
    envPrefix: ['VITE_', 'VUE_APP_'],
    // 部署生产环境和开发环境下的URL。
    // 默认情况下，vite 会假设你的应用是被部署在一个域名的根路径上
    // 例如 https://www.huidiandian.com/。如果应用被部署在一个子路径上，你就需要用这个选项指定这个子路径。例如，如果你的应用被部署在 https://www.huidiandian.com/admin/，则设置 baseUrl 为 /admin/。
    base: VITE_APP_ENV === 'production' ? '/' : '/',
    plugins: [
      // 本地开发专用：_local 多应用动态页面源码的 dev-only glob（build 时自动置空，见插件实现）
      createLocalDynamicGlobPlugin(command === 'build'),
      // 首先添加排除插件，确保在其他插件之前执行
      createWarmFlowExcludePlugin(),
      // Node.js 内置模块 polyfill（如 axios 依赖的 stream）
      nodePolyfills({
        include: ['stream', 'util', 'http', 'https'],
        globals: {
          Buffer: true,
          global: true,
          process: true
        }
      }),
      federation({
        name: 'host_app',
        remotes: {}, // Dynamic remotes handled at runtime
        shared: {
          vue: { singleton: true },
          "vue-router": { singleton: true },
          pinia: { singleton: true },
          "element-plus": { singleton: true }
        }
      }),
      ...createVitePlugins(env, command === 'build')
    ],
    resolve: {
      // https://cn.vitejs.dev/config/#resolve-alias
      alias: {
        // 设置路径
        '~': path.resolve(__dirname, './'),
        // 设置别名
        '@': path.resolve(__dirname, './src'),
        'tslib': 'tslib/tslib.es6.js',
        'zlib': path.resolve(__dirname, './src/zlib-shim.js'),
        'vue': path.resolve(__dirname, './node_modules/vue/dist/vue.runtime.esm-bundler.js'),
        'vue-demi': path.resolve(__dirname, './node_modules/vue-demi/lib/index.mjs')
      },
      // https://cn.vitejs.dev/config/#resolve-extensions
      extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue'],
      // 限制扫描范围，避免扫描到同级目录
      conditions: [],
      mainFields: ['module', 'browser', 'jsnext:main', 'jsnext', 'main']
    },
    // 打包配置
    build: {
      target: 'esnext',
      // https://vite.dev/config/build-options.html
      sourcemap: command === 'build' ? false : 'inline',
      outDir: 'dist',
      assetsDir: 'assets',
      chunkSizeWarningLimit: 2000,
      commonjsOptions: {
        transformMixedEsModules: true,
        requireReturnsDefault: 'auto'
      },
      rollupOptions: {
        // 排除同级目录的 warm-flow-ui，避免打包时错误扫描
        external: [
          /^.*warm-flow-ui.*$/
        ],
        output: {
          chunkFileNames: 'static/js/[name]-[hash].js',
          entryFileNames: 'static/js/[name]-[hash].js',
          assetFileNames: 'static/[ext]/[name]-[hash].[ext]'
        }
      }
    },
    // 依赖预构建优化，避免开发端首次访问动态页面时由于 Vite 自动预构建导致动态导入挂起/卡死
    optimizeDeps: {
      include: [
        'vue',
        'vue-router',
        'pinia',
        'axios',
        'element-plus',
        '@element-plus/icons-vue',
        '@vueuse/core',
        'nprogress',
        'js-cookie',
        'echarts',
        'vue-echarts',
        '@antv/x6',
        'splitpanes',
        'vuedraggable',
        'jszip',
        'monaco-editor',
        'pako',
        'tslib',
        '@vue-office/excel',
        '@vue-office/docx',
        '@vue-office/pdf'
      ],
      // 排除同级目录的 warm-flow-ui，避免预构建时扫描到
      exclude: [
        '../warm-flow-ui/*'
      ],
      esbuildOptions: {
        plugins: [
          {
            name: 'externalize-warm-flow',
            setup(build) {
              // 匹配任何路径中包含 warm-flow-ui 的导入，将其标记为外部依赖 (external: true)
              build.onResolve({ filter: /warm-flow-ui/ }, (args) => {
                return { path: args.path, external: true }
              })
            }
          }
        ]
      }
    },
    // vite 相关配置
    server: {
      port: 81,
      host: true,
      open: true,
      // Z 盘为网络映射盘，chokidar 原生监听不可靠；改用轮询，确保动态页面新增/修改能被 Vite 感知
      watch: {
        usePolling: true
      },
      // 本地动态页面源码目录（junction 目标）在工程外，需显式放行；
      // 路径由 .env.development.local 的 VITE_LOCAL_DYNAMIC_ROOT 提供，未配置时只允许工程目录（不影响他人）
      fs: {
        allow: [
          path.resolve(__dirname),
          ...(localDynamicRoot ? [path.resolve(localDynamicRoot)] : [])
        ]
      },
      hmr: {
        host: hmrHost,
        clientPort: hmrClientPort
      },
      proxy: {
        // https://cn.vitejs.dev/config/#server-proxy
        [env.VITE_APP_BASE_API]: {
          target: proxyTarget,
          changeOrigin: true,
          rewrite: (p) => p.replace(new RegExp('^' + env.VITE_APP_BASE_API), '')
        },
        '/api': {
          target: proxyTarget,
          changeOrigin: true,
          rewrite: (p) => p.replace(/^\/api/, '')
        },
        // 本地上传静态资源（布局 Logo 等）；避免 /profile 被 SPA 回退成 index.html
        '/profile': {
          target: proxyTarget,
          changeOrigin: true
        },
        // 增加低代码资源文件的直接代理规则 (支持预览、上传等)
        '/lowCode/file': {
          target: proxyTarget,
          changeOrigin: true
        },
        // springdoc proxy
        '^/v3/api-docs/(.*)': {
          target: proxyTarget,
          changeOrigin: true,
        },
        // 应用开发：浏览器直连 DSH /integration/launch（同源代理，避 CORS）
        '/dsh': {
          target: env.VITE_DSH_PROXY_TARGET || 'http://localhost:3099',
          changeOrigin: true,
          rewrite: (p) => p.replace(/^\/dsh/, '')
        }
      }
    },
    css: {
      preprocessorOptions: {
        scss: {
          api: 'modern'
        }
      },
      postcss: {
        plugins: [
          {
            postcssPlugin: 'internal:charset-removal',
            AtRule: {
              charset: (atRule) => {
                if (atRule.name === 'charset') {
                  atRule.remove()
                }
              }
            }
          }
        ]
      }
    }
  }
})
