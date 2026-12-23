import test from 'node:test'
import assert from 'node:assert/strict'

import {
  buildExamRecoveryRoute,
  normalizeActiveExamSession
} from '../src/utils/examSession.js'

test('normalizeActiveExamSession accepts active session shapes from summary or status APIs', () => {
  assert.deepEqual(
    normalizeActiveExamSession({
      activeSession: {
        id: 'exam-1',
        status: 'IN_PROGRESS',
        deadline: '2026-07-29T15:00:00+08:00',
        savedAnswers: {
          1: 'A'
        }
      }
    }),
    {
      id: 'exam-1',
      sessionId: 'exam-1',
      status: 'IN_PROGRESS',
      deadline: '2026-07-29T15:00:00+08:00',
      savedAnswers: {
        1: 'A'
      },
      questions: []
    }
  )
})

test('normalizeActiveExamSession rejects finished or missing sessions', () => {
  assert.equal(normalizeActiveExamSession({ activeSession: { id: 'exam-2', status: 'SUBMITTED' } }), null)
  assert.equal(normalizeActiveExamSession({}), null)
})

test('buildExamRecoveryRoute carries session, course and deadline into practice page', () => {
  assert.equal(
    buildExamRecoveryRoute({
      sessionId: 'exam-1',
      courseId: 3,
      deadline: '2026-07-29T15:00:00+08:00'
    }),
    '/pages/question-bank/practice?mode=exam&sessionId=exam-1&courseId=3&deadline=2026-07-29T15%3A00%3A00%2B08%3A00'
  )
})
