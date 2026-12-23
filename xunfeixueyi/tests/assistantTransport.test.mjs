import test from 'node:test'
import assert from 'node:assert/strict'

import { createAssistantTransport } from '../src/services/assistantTransport.js'

test('assistant transport falls back to final-answer mode when streaming fails', async () => {
  const events = []
  const transport = createAssistantTransport({
    requestStream: async function* () {
      throw new Error('stream unavailable')
    },
    requestFinal: async (payload) => ({
      answer: `最终答复：${payload.message}`,
      conversationId: 'c-1'
    })
  })

  const result = await transport.ask(
    {
      message: '函数极限怎么理解',
      courseId: 3,
      sectionId: 9
    },
    (event) => events.push(event)
  )

  assert.equal(result.mode, 'final')
  assert.equal(result.answer, '最终答复：函数极限怎么理解')
  assert.deepEqual(events.map((event) => event.type), ['start', 'fallback', 'done'])
  assert.equal(events[0].payload.clientSource, 'WECHAT_MINIPROGRAM')
  assert.equal(events[0].payload.triggerSource, 'MINIAPP_ASSISTANT')
})

test('assistant transport emits streaming deltas when chunks are available', async () => {
  const events = []
  const transport = createAssistantTransport({
    requestStream: async function* () {
      yield { delta: '第一段' }
      yield { delta: '第二段', conversationId: 'c-2' }
    },
    requestFinal: async () => {
      throw new Error('should not fallback')
    }
  })

  const result = await transport.ask({ message: '讲一下错题' }, (event) => events.push(event))

  assert.equal(result.mode, 'stream')
  assert.equal(result.answer, '第一段第二段')
  assert.equal(result.conversationId, 'c-2')
  assert.deepEqual(events.map((event) => event.type), ['start', 'delta', 'delta', 'done'])
})
