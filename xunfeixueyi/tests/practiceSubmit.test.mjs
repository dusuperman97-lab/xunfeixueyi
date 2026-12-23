import test from 'node:test'
import assert from 'node:assert/strict'

import { createPracticeSubmitController } from '../src/utils/practiceSubmit.js'

test('practice submit controller reuses one idempotency key and blocks duplicate in-flight submits', async () => {
  let calls = 0
  let release
  const firstSubmit = new Promise((resolve) => {
    release = resolve
  })
  const controller = createPracticeSubmitController({
    now: () => 123,
    random: () => 0.5,
    submit: async (payload) => {
      calls += 1
      await firstSubmit
      return payload
    }
  })

  const first = controller.submitOnce({ answers: { 1: 'A' } })
  const second = controller.submitOnce({ answers: { 1: 'A' } })

  assert.equal(second.duplicate, true)
  assert.equal(calls, 1)
  release()

  const result = await first
  assert.equal(result.idempotencyKey, 'practice-123-80000000')
  assert.equal(controller.isSubmitting(), false)
})
