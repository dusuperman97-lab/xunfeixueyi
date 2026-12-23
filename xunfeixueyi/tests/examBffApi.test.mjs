import test from 'node:test'
import assert from 'node:assert/strict'

import {
  getExamSessionStatus,
  saveExamAnswer,
  submitExamSession
} from '../src/api/questionBank.js'
import { completeSection } from '../src/api/course.js'
import { resetApiClient } from '../src/services/apiClient.js'

test('exam APIs use direct controller routes and map sessionId to testBatchNo', async () => {
  const requests = []
  globalThis.uni = {
    request(options) {
      requests.push(options)
      options.success({
        statusCode: 200,
        data: {
          code: 200,
          data: {
            testBatchNo: 'batch-1',
            status: 'IN_PROGRESS'
          }
        }
      })
    }
  }
  resetApiClient()

  await getExamSessionStatus('batch-1', { fallback: false })
  await saveExamAnswer({ sessionId: 'batch-1', questionId: 501, answer: 'A' })
  await submitExamSession({ sessionId: 'batch-1', answers: { 501: 'A', 502: 'B' } })

  assert.match(requests[0].url, /\/api\/exam-session\/status$/)
  assert.equal(requests[0].data.testBatchNo, 'batch-1')
  assert.match(requests[1].url, /\/api\/exam-session\/save-answer$/)
  assert.equal(requests[1].data.testBatchNo, 'batch-1')
  assert.deepEqual(requests[1].data.answers, [{ questionId: 501, userAnswer: 'A' }])
  assert.match(requests[2].url, /\/api\/exam-session\/submit$/)
  assert.equal(requests[2].data.testBatchNo, 'batch-1')
  assert.deepEqual(requests[2].data.answers, [
    { questionId: 501, userAnswer: 'A' },
    { questionId: 502, userAnswer: 'B' }
  ])

  delete globalThis.uni
  resetApiClient()
})

test('completeSection uses the direct section completion controller', async () => {
  const requests = []
  globalThis.uni = {
    request(options) {
      requests.push(options)
      options.success({
        statusCode: 200,
        data: {
          code: 200,
          data: {}
        }
      })
    }
  }
  resetApiClient()

  await completeSection({ courseId: 10, chapterId: 20, sectionId: 30 })

  assert.equal(requests[0].method, 'PUT')
  assert.match(requests[0].url, /\/section\/complete\?sectionId=30&isCompleted=true$/)
  assert.deepEqual(requests[0].data, {})

  delete globalThis.uni
  resetApiClient()
})
