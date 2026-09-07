/**
 * 验证：远程 page.js 顶层解构 useRouter 在全局未就绪时的失败形态，
 * 以及 ensureLowcodeRuntimeGlobals 补挂后恢复为函数。
 *
 * 运行（在 huidiandian-ui 目录）：
 *   node src/utils/ensureLowcodeRuntimeGlobals.repro.mjs
 */
import { pathToFileURL, fileURLToPath } from 'node:url'
import path from 'node:path'

const __dirname = path.dirname(fileURLToPath(import.meta.url))

globalThis.window = globalThis.window || {}

function assert(cond, msg) {
  if (!cond) {
    console.error('FAIL:', msg)
    process.exit(1)
  }
}

// 1) 复现：未挂载时解构调用
delete window.__HC_VUE_ROUTER__
{
  const { useRouter } = window.__HC_VUE_ROUTER__ || {}
  let threw = false
  try {
    useRouter()
  } catch (e) {
    threw = e instanceof TypeError && /is not a function/.test(String(e.message))
    assert(threw, `expected TypeError about useRouter, got: ${e}`)
  }
  assert(threw, 'should throw when __HC_VUE_ROUTER__ missing')
  console.log('OK: reproduced TypeError when __HC_VUE_ROUTER__ missing')
}

// 2) 补挂后应为函数
{
  const { ensureLowcodeRuntimeGlobals } = await import(
    pathToFileURL(path.join(__dirname, 'ensureLowcodeRuntimeGlobals.js')).href
  )
  delete window.__HC_VUE_ROUTER__
  await ensureLowcodeRuntimeGlobals()
  assert(typeof window.__HC_VUE_ROUTER__?.useRouter === 'function', 'useRouter should be function after ensure')
  console.log('OK: ensureLowcodeRuntimeGlobals sets useRouter as function')
}

console.log('ALL PASSED')
