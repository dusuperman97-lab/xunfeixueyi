import test from 'node:test'
import assert from 'node:assert/strict'

import { shouldUseMockFallback } from '../src/config/env.js'

test('mock fallback is disabled for production unless explicitly enabled', () => {
  assert.equal(shouldUseMockFallback('production', ''), false)
  assert.equal(shouldUseMockFallback('test', ''), true)
  assert.equal(shouldUseMockFallback('development', ''), true)
  assert.equal(shouldUseMockFallback('', ''), true)
  assert.equal(shouldUseMockFallback('production', 'true'), true)
})
