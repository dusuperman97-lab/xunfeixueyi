import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { mockLearningPath } from '../mock/learningData.js'

export async function getLearningPath({ fallback = shouldUseMockFallback() } = {}) {
  try {
    return normalizeLearningPath(await getApiClient().get('/xunfei/learning-path/get', {
      pathType: 'personal'
    }))
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeLearningPath(mockLearningPath)
  }
}

export async function generatePersonalPath() {
  return normalizeLearningPath(await getApiClient().post('/xunfei/learning-path/generate-personal', {
    clientSource: 'WECHAT_MINIPROGRAM',
    triggerSource: 'MINIAPP_PATH_PAGE'
  }))
}

export function normalizeLearningPath(path = {}) {
  const list = Array.isArray(path) ? path : null
  const source = list ? (list[0] || {}) : (path || {})
  const stages = normalizeStages(source.stages || source.yearPlans)
  const summary = normalizeSummary(source)

  return {
    ...(list ? { list } : {}),
    ...source,
    summary,
    stages,
    empty: Boolean(source.empty ?? !summary)
  }
}

function normalizeSummary(path = {}) {
  if (path.summary) {
    return {
      ...path.summary,
      title: path.summary.title || path.summary.pathName || path.pathName || path.title || ''
    }
  }
  if (!path.pathName && !path.title && !path.id) {
    return null
  }
  return {
    id: path.id,
    title: path.pathName || path.title || '',
    description: path.aiAnalysis || path.description || '',
    pathType: path.pathType || 'personal'
  }
}

function normalizeStages(stages = []) {
  return (Array.isArray(stages) ? stages : []).map((stage, index) => ({
    ...stage,
    id: stage.id || `stage-${index + 1}`,
    title: stage.title || stage.year || `Stage ${index + 1}`,
    tasks: Array.isArray(stage.tasks) ? stage.tasks : (Array.isArray(stage.courses) ? stage.courses : []),
    courses: Array.isArray(stage.courses) ? stage.courses : (Array.isArray(stage.tasks) ? stage.tasks : [])
  }))
}
