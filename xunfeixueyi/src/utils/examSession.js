const activeStatuses = new Set(['ACTIVE', 'IN_PROGRESS', 'STARTED', '进行中'])

export function normalizeActiveExamSession(response = {}) {
  const raw = response.activeSession || response.examSession || response.session || response
  if (!raw || !hasSessionIdentity(raw)) {
    return null
  }

  const status = raw.status || raw.sessionStatus || ''
  if (status && !activeStatuses.has(String(status).toUpperCase()) && status !== '进行中') {
    return null
  }

  const sessionId = raw.sessionId || raw.id || raw.testBatchNo
  return {
    ...raw,
    id: raw.id || sessionId,
    sessionId,
    ...(raw.testBatchNo ? { testBatchNo: raw.testBatchNo } : {}),
    status: status || 'IN_PROGRESS',
    deadline: raw.deadline || raw.deadlineAt || raw.endTime || '',
    savedAnswers: normalizeSavedAnswers(raw.savedAnswers || raw.answers || {}),
    questions: raw.questions || response.questions || response.questionList || []
  }
}

export function buildExamRecoveryRoute(session) {
  if (!session?.sessionId && !session?.id) {
    return ''
  }

  const query = [
    ['mode', 'exam'],
    ['sessionId', session.sessionId || session.id],
    ['testBatchNo', session.testBatchNo],
    ['courseId', session.courseId],
    ['sectionId', session.sectionId],
    ['deadline', session.deadline]
  ]
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${key}=${encodeURIComponent(String(value))}`)
    .join('&')

  return `/pages/question-bank/practice?${query}`
}

function hasSessionIdentity(raw = {}) {
  return Boolean(raw.id || raw.sessionId || raw.testBatchNo)
}

function normalizeSavedAnswers(savedAnswers) {
  if (Array.isArray(savedAnswers)) {
    return Object.fromEntries(savedAnswers
      .filter((item) => item && (item.questionId != null || item.id != null))
      .map((item) => [String(item.questionId ?? item.id), item.userAnswer ?? item.answer ?? '']))
  }
  return savedAnswers || {}
}
