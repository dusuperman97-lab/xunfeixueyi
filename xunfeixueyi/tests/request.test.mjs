import test from 'node:test'
import assert from 'node:assert/strict'

import {
  buildRequestOptions,
  normalizeResponse,
  shouldRetryRequest
} from '../src/services/request.js'

test('buildRequestOptions injects the compatible token header', () => {
  const options = buildRequestOptions({
    baseUrl: 'https://api.example.test',
    url: '/common/currentUser',
    method: 'GET',
    token: 'jwt-token',
    header: {
      'X-Trace-Id': 'trace-1'
    }
  })

  assert.equal(options.url, 'https://api.example.test/common/currentUser')
  assert.equal(options.method, 'GET')
  assert.equal(options.header.token, 'jwt-token')
  assert.equal(options.header.Authorization, undefined)
  assert.equal(options.header['X-Trace-Id'], 'trace-1')
})

test('normalizeResponse unwraps ResponseVO success payloads', () => {
  const payload = normalizeResponse({
    statusCode: 200,
    data: {
      code: 200,
      msg: 'success',
      data: {
        currentUser: {
          name: '学生'
        }
      }
    }
  })

  assert.deepEqual(payload, {
    currentUser: {
      name: '学生'
    }
  })
})

test('normalizeResponse throws stable app errors for unauthorized responses', () => {
  assert.throws(
    () => normalizeResponse({ statusCode: 401, data: { msg: 'token expired' } }),
    (error) => error.code === 'UNAUTHORIZED' && error.retryable === false
  )
})

test('normalizeResponse keeps backend business errors retry-aware', () => {
  assert.throws(
    () => normalizeResponse({ statusCode: 200, data: { code: 500, msg: '服务繁忙' } }),
    (error) => error.message === '服务繁忙' && error.retryable === true
  )
})

test('shouldRetryRequest only retries safe requests by default', () => {
  assert.equal(shouldRetryRequest({ method: 'GET', attempt: 0, maxRetries: 1 }), true)
  assert.equal(shouldRetryRequest({ method: 'POST', attempt: 0, maxRetries: 1 }), false)
  assert.equal(shouldRetryRequest({ method: 'GET', attempt: 1, maxRetries: 1 }), false)
})
