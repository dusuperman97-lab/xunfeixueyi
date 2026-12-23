import test from 'node:test'
import assert from 'node:assert/strict'

import {
  applyConversationDelete,
  applyConversationRename,
  normalizeAssistantSessions
} from '../src/utils/assistantConversation.js'

test('normalizeAssistantSessions accepts list and records response shapes', () => {
  assert.deepEqual(
    normalizeAssistantSessions({
      records: [
        {
          memoryId: 'm-1',
          title: '函数问题',
          updatedAt: '2026-07-29 10:00'
        }
      ]
    }),
    [
      {
        id: 'm-1',
        memoryId: 'm-1',
        title: '函数问题',
        updatedAt: '2026-07-29 10:00'
      }
    ]
  )
})

test('conversation rename and delete only affect the selected conversation', () => {
  const sessions = [
    { memoryId: 'm-1', title: '旧标题' },
    { memoryId: 'm-2', title: '保留标题' }
  ]

  assert.deepEqual(applyConversationRename(sessions, 'm-1', '新标题'), [
    { memoryId: 'm-1', title: '新标题' },
    { memoryId: 'm-2', title: '保留标题' }
  ])
  assert.deepEqual(applyConversationDelete(sessions, 'm-1'), [
    { memoryId: 'm-2', title: '保留标题' }
  ])
})
