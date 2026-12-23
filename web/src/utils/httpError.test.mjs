import test from 'node:test'
import assert from 'node:assert/strict'
import { getHttpErrorStatus, summarizeHttpError } from './httpError.js'

test('reads status from normal axios response errors', () => {
  assert.equal(getHttpErrorStatus({ response: { status: 500 } }), 500)
})

test('handles network and cors errors without an axios response', () => {
  const error = {
    message: 'Network Error',
    config: {
      method: 'get',
      baseURL: '/api',
      url: '/learning-assistant/context',
    },
  }

  assert.equal(getHttpErrorStatus(error), 0)
  assert.deepEqual(summarizeHttpError(error), {
    status: 0,
    method: 'GET',
    url: '/api/learning-assistant/context',
    message: 'Network Error',
  })
})
