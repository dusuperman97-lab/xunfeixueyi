import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { mockDigitalHumans } from '../mock/learningData.js'

export async function getDigitalHumanList({ fallback = shouldUseMockFallback() } = {}) {
  try {
    return normalizeDigitalHumanList(await getApiClient().get('/digitalHuman/list'))
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeDigitalHumanList({
      list: mockDigitalHumans,
      total: mockDigitalHumans.length
    })
  }
}

export function getDigitalHumanTicket(payload) {
  return getApiClient().get('/course/digital-human/avatar-ticket', {
    digitalHumanId: payload.digitalHumanId
  })
}

export function askCourseDigitalHuman(payload) {
  return getApiClient().post('/course/digital-human/chat', compactQuery({
    message: payload.question || payload.message || '请讲解当前课程内容',
    digitalHumanId: payload.digitalHumanId,
    courseId: payload.courseId,
    chapterId: payload.chapterId,
    sectionId: payload.sectionId,
    type: resolveCourseDigitalHumanType(payload),
    selection: payload.selection,
    practice: payload.practice,
    memoryId: payload.memoryId
  })).then(normalizeDigitalHumanAnswer)
}

function normalizeDigitalHumanList(response = {}) {
  const list = Array.isArray(response) ? response : (response.list || response.records || [])
  return {
    ...(response && typeof response === 'object' && !Array.isArray(response) ? response : {}),
    list: list.map(normalizeDigitalHumanItem),
    total: response.total ?? list.length
  }
}

function normalizeDigitalHumanItem(item = {}) {
  return {
    ...item,
    digitalHumanId: item.digitalHumanId || item.id,
    name: item.name || '数字人',
    role: item.role || 'AI 助教',
    scene: item.scene || '课程讲解',
    availabilityState: item.availabilityState || '可用',
    capability: {
      supportsMiniappAvatar: Boolean(item.capability?.supportsMiniappAvatar ?? item.supportsMiniappAvatar),
      supportsAudio: Boolean(item.capability?.supportsAudio ?? item.supportsAudio),
      ...(item.capability || {})
    }
  }
}

function compactQuery(payload = {}) {
  return Object.fromEntries(Object.entries(payload).filter(([, value]) => value !== undefined && value !== null && value !== ''))
}

function resolveCourseDigitalHumanType(payload = {}) {
  const type = payload.type || payload.chatType
  if (type === 'COURSE_CONTEXT') return 'SECTION_LECTURE'
  if (type === 'GENERAL') return 'FREE_QA'
  return type || 'FREE_QA'
}

function normalizeDigitalHumanAnswer(response) {
  if (typeof response === 'string') {
    return {
      answer: response
    }
  }
  return response || {
    answer: ''
  }
}
