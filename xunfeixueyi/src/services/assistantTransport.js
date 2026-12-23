import { appConfig } from '../config/env.js'

export function createAssistantTransport({ requestStream, requestFinal }) {
  async function ask(payload, emit = () => {}) {
    const normalizedPayload = normalizePayload(payload)
    emit({ type: 'start', payload: normalizedPayload })

    try {
      const streamResult = await consumeStream(requestStream, normalizedPayload, emit)
      emit({ type: 'done', mode: 'stream', answer: streamResult.answer, meta: streamResult })
      return {
        mode: 'stream',
        ...streamResult
      }
    } catch (error) {
      emit({ type: 'fallback', error })
      const finalResult = await requestFinal(normalizedPayload)
      const answer = finalResult.answer || finalResult.content || ''
      emit({ type: 'done', mode: 'final', answer, meta: finalResult })
      return {
        mode: 'final',
        answer,
        conversationId: finalResult.conversationId || finalResult.memoryId || normalizedPayload.memoryId || ''
      }
    }
  }

  return {
    ask
  }
}

export function normalizePayload(payload = {}) {
  return {
    ...payload,
    message: String(payload.message || '').trim(),
    triggerSource: payload.triggerSource || 'MINIAPP_ASSISTANT',
    clientSource: appConfig.clientSource
  }
}

async function consumeStream(requestStream, payload, emit) {
  if (typeof requestStream !== 'function') {
    throw new Error('stream transport unavailable')
  }

  let answer = ''
  let conversationId = payload.memoryId || ''

  for await (const chunk of requestStream(payload)) {
    const delta = normalizeDelta(chunk)
    if (delta) {
      answer += delta
      emit({ type: 'delta', delta, chunk })
    }
    conversationId = chunk?.conversationId || chunk?.memoryId || conversationId
  }

  return {
    answer,
    conversationId
  }
}

function normalizeDelta(chunk) {
  if (!chunk) return ''
  if (typeof chunk === 'string') return chunk
  return chunk.delta || chunk.content || chunk.answer || ''
}
