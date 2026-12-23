import { getApiClient } from '../services/apiClient.js'
import { createAssistantTransport } from '../services/assistantTransport.js'
import { buildAiExplanationEvent } from '../utils/learningEvents.js'

export function getChatSessions() {
  return getApiClient().get('/xunfei/chat/sessions')
}

export function getChatMessages(memoryId) {
  return getApiClient().get('/xunfei/chat/messages', { memoryId })
}

export function renameChatSession(memoryId, title) {
  return getApiClient().put('/xunfei/chat/title', { memoryId, title })
}

export function deleteChatSession(memoryId) {
  return getApiClient().delete('/xunfei/chat/session', { memoryId })
}

export function recordAiExplanationEvent(payload) {
  return getApiClient().post('/learning-assistant/events', buildAiExplanationEvent(payload))
}

export function createMiniappAssistantTransport() {
  return createAssistantTransport({
    requestStream: requestAssistantStream,
    requestFinal: requestAssistantFinal
  })
}

async function requestAssistantFinal(payload) {
  const response = await getApiClient().post('/xunfei/chat/spark', toChatForm(payload))
  return normalizeAssistantResponse(response, payload)
}

async function* requestAssistantStream(payload) {
  const response = await getApiClient().post('/xunfei/chat/spark', toChatForm(payload))

  if (Array.isArray(response?.chunks)) {
    for (const chunk of response.chunks) {
      yield chunk
    }
    return
  }

  if (typeof response === 'string') {
    yield {
      delta: response,
      conversationId: payload.memoryId || ''
    }
    return
  }

  if (response?.answer || response?.content) {
    yield {
      delta: response.answer || response.content,
      conversationId: response.conversationId || response.memoryId
    }
    return
  }

  throw new Error('assistant stream response is empty')
}

function toChatForm(payload = {}) {
  return {
    memoryId: payload.memoryId || '',
    message: payload.message || ''
  }
}

function normalizeAssistantResponse(response, payload = {}) {
  if (typeof response === 'string') {
    return {
      answer: response,
      conversationId: payload.memoryId || ''
    }
  }
  return response || {
    answer: '',
    conversationId: payload.memoryId || ''
  }
}
