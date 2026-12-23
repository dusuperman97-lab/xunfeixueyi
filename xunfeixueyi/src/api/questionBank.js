import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { authSession } from '../stores/auth.js'
import { mockActiveExamSession, mockQuestions } from '../mock/learningData.js'
import { normalizeActiveExamSession } from '../utils/examSession.js'

export async function getQuestionBankSummary({ courseId, sectionId, fallback = shouldUseMockFallback() } = {}) {
  try {
    const client = getApiClient()
    const user = await resolveCurrentUser(client)
    const userId = resolveUserId(user)
    const wrongQuestions = userId
      ? await client.get('/api/test-record/wrong-questions', compactQuery({ userId, sectionId }))
      : []
    const practiceRecords = userId
      ? await client.get('/api/test-record/practice-records', { userId })
      : []
    const activeSession = courseId
      ? await client.get('/api/exam-session/active', compactQuery({ courseId, sectionId }))
      : null

    return normalizeQuestionBankSummary({
      weakPointCount: countWeakPoints(wrongQuestions),
      wrongQuestionCount: Array.isArray(wrongQuestions) ? wrongQuestions.length : 0,
      recentPracticeCount: Array.isArray(practiceRecords) ? practiceRecords.length : 0,
      activeSession,
      questions: wrongQuestions
    })
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeQuestionBankSummary({
      weakPointCount: 7,
      wrongQuestionCount: 18,
      recentPracticeCount: 12,
      activeSession: mockActiveExamSession,
      questions: mockQuestions
    })
  }
}

export async function getWrongQuestions({ fallback = shouldUseMockFallback() } = {}) {
  try {
    const client = getApiClient()
    const user = await resolveCurrentUser(client)
    const userId = resolveUserId(user)
    return client.get('/api/test-record/wrong-questions', compactQuery({ userId }))
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return {
      list: mockQuestions,
      total: mockQuestions.length
    }
  }
}

export async function startPractice(payload) {
  return normalizeActiveExamSession(await getApiClient().post('/api/exam-session/start', {
    examType: 'SECTION_PRACTICE',
    ...payload
  }))
}

export function submitPractice(payload) {
  return getApiClient().post('/api/test-record/save', normalizePracticeRecords(payload))
}

export async function getActiveExamSession(payload = {}, { fallback = shouldUseMockFallback() } = {}) {
  if (!payload.courseId) {
    return null
  }
  try {
    const result = await getApiClient().get('/api/exam-session/active', compactQuery(payload))
    return normalizeActiveExamSession(result)
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeActiveExamSession(mockActiveExamSession)
  }
}

export async function getExamSessionStatus(sessionId, { fallback = shouldUseMockFallback() } = {}) {
  try {
    const result = await getApiClient().get('/api/exam-session/status', {
      testBatchNo: sessionId
    })
    return normalizeExamSessionWithQuestions(result)
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeExamSessionWithQuestions(mockActiveExamSession)
  }
}

export function saveExamAnswer(payload) {
  return getApiClient().post('/api/exam-session/save-answer', toExamBatchPayload(payload))
}

export function submitExamSession(payload) {
  return getApiClient().post('/api/exam-session/submit', toExamBatchPayload(payload))
}

export function normalizeQuestionBankSummary(result = {}) {
  const questions = normalizeQuestions(result.questions || result.list || result.records || [])
  return {
    ...result,
    weakPointCount: Number(result.weakPointCount || 0),
    wrongQuestionCount: Number(result.wrongQuestionCount || 0),
    recentPracticeCount: Number(result.recentPracticeCount || 0),
    questions,
    activeSession: normalizeExamSessionWithQuestions(result.activeSession || result)
  }
}

export function normalizeExamSessionWithQuestions(result) {
  const session = normalizeActiveExamSession(result)
  if (!session) return null
  return {
    ...session,
    questions: normalizeQuestions(session.questions || [])
  }
}

export function normalizeQuestions(questions = [], normalizer = normalizePracticeQuestion) {
  return (Array.isArray(questions) ? questions : []).map(normalizer).filter((question) => question.id != null)
}

export function normalizePracticeQuestion(question = {}) {
  return {
    ...question,
    id: question.id ?? question.questionId,
    title: question.title || question.content || '',
    type: normalizeQuestionType(question.type || question.questionTypeLabel || question.questionType || '题目'),
    options: normalizeOptions(question.options),
    answer: question.answer ?? question.correctAnswer ?? '',
    explanation: question.explanation || question.analysis || '',
    knowledgePoint: question.knowledgePoint || '综合'
  }
}

export function normalizeWrongQuestion(record = {}) {
  const question = normalizePracticeQuestion(record)
  return {
    ...question,
    wrongReason: record.wrongReason || buildWrongReason(record),
    userAnswer: record.userAnswer ?? '',
    correctAnswer: record.correctAnswer ?? question.answer
  }
}

function toExamBatchPayload(payload = {}) {
  return {
    testBatchNo: payload.testBatchNo || payload.sessionId,
    answers: normalizeExamAnswers(payload)
  }
}

async function resolveCurrentUser(client) {
  if (authSession.state.currentUser) {
    return authSession.state.currentUser
  }
  return client.get('/common/currentUser')
}

function resolveUserId(user = {}) {
  return user.id || user.userId || user.studentId || ''
}

function normalizePracticeRecords(payload = {}) {
  if (Array.isArray(payload.records)) {
    return payload.records.map((record) => ({
      ...record,
      courseId: record.courseId ?? payload.courseId,
      sectionId: record.sectionId ?? payload.sectionId
    }))
  }
  if (!payload.answers || Array.isArray(payload.answers)) {
    return []
  }
  return Object.entries(payload.answers).map(([questionId, userAnswer]) => ({
    courseId: payload.courseId,
    sectionId: payload.sectionId,
    questionId: Number(questionId),
    userAnswer
  }))
}

function countWeakPoints(questions = []) {
  if (!Array.isArray(questions)) return 0
  return new Set(questions.map((question) => question.knowledgePoint).filter(Boolean)).size
}

function normalizeExamAnswers(payload) {
  if (payload.questionId != null) {
    return [
      {
        questionId: Number(payload.questionId),
        userAnswer: payload.answer ?? payload.userAnswer ?? ''
      }
    ]
  }
  if (!payload.answers || Array.isArray(payload.answers)) {
    return payload.answers || []
  }
  return Object.entries(payload.answers).map(([questionId, userAnswer]) => ({
    questionId: Number(questionId),
    userAnswer
  }))
}

function compactQuery(payload = {}) {
  return Object.fromEntries(Object.entries(payload).filter(([, value]) => value !== undefined && value !== null && value !== ''))
}

function normalizeOptions(options) {
  if (Array.isArray(options)) {
    return options
  }
  if (options && typeof options === 'object') {
    return Object.values(options)
  }
  if (typeof options !== 'string' || !options.trim()) {
    return []
  }
  try {
    const parsed = JSON.parse(options)
    if (Array.isArray(parsed)) {
      return parsed
    }
    if (parsed && typeof parsed === 'object') {
      return Object.values(parsed)
    }
  } catch {
    // fall through to delimiter splitting
  }
  return options.split(/\r?\n|[|]/).map((item) => item.trim()).filter(Boolean)
}

function normalizeQuestionType(type) {
  const value = String(type || '')
  const typeMap = {
    CHOICE: '单选题',
    SINGLE: '单选题',
    MULTIPLE: '多选题',
    JUDGE: '判断题',
    TRUE_FALSE: '判断题',
    FILL: '填空题',
    BLANK: '填空题'
  }
  return typeMap[value.toUpperCase()] || value || '题目'
}

function buildWrongReason(record = {}) {
  if (record.isCorrect === false) {
    return `你的答案 ${record.userAnswer || '未作答'}，正确答案 ${record.correctAnswer || record.answer || '待确认'}`
  }
  if (record.userAnswer || record.correctAnswer || record.answer) {
    return `答案对比：${record.userAnswer || '未作答'} / ${record.correctAnswer || record.answer || '待确认'}`
  }
  return '请结合解析复盘该题。'
}
