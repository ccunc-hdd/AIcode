import test from 'node:test'
import assert from 'node:assert/strict'
import { toRegistryRoute } from '../src/utils/routeContext.js'

test('toRegistryRoute: 用户端目录段被剥离', () => {
  assert.equal(
    toRegistryRoute('/app/3q2of4/user-mode/my-work-portal/dynamic/role_portal/rwp_384033893751324672'),
    '/dynamic/role_portal/rwp_384033893751324672'
  )
})

test('toRegistryRoute: 用户端无目录段', () => {
  assert.equal(toRegistryRoute('/app/x/user-mode/dynamic/a/b'), '/dynamic/a/b')
})

test('toRegistryRoute: 手机端保留 /mobile 前缀', () => {
  assert.equal(toRegistryRoute('/app/x/mobile/dynamic/a/b'), '/mobile/dynamic/a/b')
  assert.equal(toRegistryRoute('/app/x/user-mode/dynamic/mobile/dynamic/a/b'), '/mobile/dynamic/a/b')
})

test('toRegistryRoute: 无前缀路径保持不变', () => {
  assert.equal(toRegistryRoute('/dynamic/a/b'), '/dynamic/a/b')
})

test('toRegistryRoute: 游客注册页维持原口径', () => {
  assert.equal(toRegistryRoute('/app/x/user-mode/register/abc'), '/register/abc')
})

test('toRegistryRoute: 去除尾斜杠', () => {
  assert.equal(toRegistryRoute('/app/x/user-mode/my-work-portal/dynamic/a/b/'), '/dynamic/a/b')
})

test('toRegistryRoute: 剥离 query 与 hash', () => {
  assert.equal(toRegistryRoute('/app/x/user-mode/dir/dynamic/a/b/?x=1#h'), '/dynamic/a/b')
})

test('toRegistryRoute: 幂等且容忍异常入参', () => {
  assert.equal(toRegistryRoute('/dynamic/a/b'), toRegistryRoute(toRegistryRoute('/dynamic/a/b')))
  assert.equal(toRegistryRoute(null), null)
  assert.equal(toRegistryRoute(undefined), undefined)
})
