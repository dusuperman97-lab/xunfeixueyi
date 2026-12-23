import test from 'node:test'
import assert from 'node:assert/strict'
import { createApiProxyConfig, rewriteApiProxyPath } from './viteProxyConfig.js'

test('rewrites the local proxy api prefix without removing backend api mappings', () => {
  assert.equal(rewriteApiProxyPath('/api/learning-assistant/context'), '/learning-assistant/context')
  assert.equal(rewriteApiProxyPath('/api/api/knowledge-graph/build'), '/api/knowledge-graph/build')
  assert.equal(rewriteApiProxyPath('/api'), '/')
})

test('creates a local api proxy targeting the Spring Boot server', () => {
  const proxy = createApiProxyConfig('http://127.0.0.1:9000')

  assert.equal(proxy.target, 'http://127.0.0.1:9000')
  assert.equal(proxy.changeOrigin, true)
  assert.equal(proxy.rewrite('/api/learning-assistant/context'), '/learning-assistant/context')
})
