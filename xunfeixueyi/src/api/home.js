import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { authSession } from '../stores/auth.js'
import { mockHomeSummary } from '../mock/learningData.js'
import { normalizeCourseItem } from '../utils/courseCatalog.js'

export async function getHomeSummary({ fallback = shouldUseMockFallback() } = {}) {
  try {
    const client = getApiClient()
    const partialFailures = []
    const currentUser = await resolveCurrentUser(client)
    const userId = resolveUserId(currentUser)
    const profile = await loadHomeModule('profile', () => client.get('/profile/get-student-profile'), partialFailures, null)
    const dashboard = await loadHomeModule('dashboard', () => client.get('/profile/dashboard'), partialFailures, null)
    const recentCourses = await loadHomeModule('courses', () => client.get('/course/courses/completion'), partialFailures, [])
    const wrongQuestions = userId
      ? await loadHomeModule('questionBank', () => client.get('/api/test-record/wrong-questions', { userId }), partialFailures, [])
      : []
    const practiceRecords = userId
      ? await loadHomeModule('practiceRecords', () => client.get('/api/test-record/practice-records', { userId }), partialFailures, [])
      : []
    const learningPaths = await loadHomeModule('learningPath', () => client.get('/xunfei/learning-path/get', {
      pathType: 'personal'
    }), partialFailures, [])

    return normalizeHomeSummary({
      currentUser,
      profileStatus: profile ? 'READY' : 'MISSING',
      profile,
      dashboard,
      recentCourses,
      currentCourse: recentCourses[0] || null,
      courseProgress: recentCourses[0]?.completionRate || recentCourses[0]?.progress || 0,
      latestWrongQuestionCount: Array.isArray(wrongQuestions) ? wrongQuestions.length : 0,
      wrongQuestionCount: Array.isArray(wrongQuestions) ? wrongQuestions.length : 0,
      weakPointCount: countWeakPoints(wrongQuestions),
      recentPracticeCount: Array.isArray(practiceRecords) ? practiceRecords.length : 0,
      latestLearningPathTask: latestLearningPathTask(learningPaths, recentCourses),
      partialFailures
    })
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeHomeSummary({
      ...mockHomeSummary,
      partialFailures: [
        {
          module: 'home',
          message: '当前展示离线学习样例，后端聚合接口接通后自动刷新。'
        }
      ]
    })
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

async function loadHomeModule(module, loader, partialFailures, fallbackValue) {
  try {
    return await loader()
  } catch (error) {
    if (error.code === 'UNAUTHORIZED') {
      throw error
    }
    partialFailures.push({
      module,
      message: error.message || 'module unavailable'
    })
    return fallbackValue
  }
}

export function normalizeHomeSummary(summary = {}) {
  const currentCourse = normalizeCourseItem(summary.currentCourse)
  const recentCourses = Array.isArray(summary.recentCourses)
    ? summary.recentCourses.map(normalizeCourseItem).filter(Boolean)
    : []
  const currentUser = normalizeCurrentUser(summary.currentUser, summary.profileStatus)

  return {
    ...summary,
    currentUser,
    currentCourse,
    recentCourses,
    currentSection: summary.currentSection || null,
    latestLearningPathTask: summary.latestLearningPathTask || null,
    recommendedResources: Array.isArray(summary.recommendedResources) ? summary.recommendedResources : [],
    recommendedNextAction: normalizeRecommendedNextAction(summary.recommendedNextAction, currentCourse, summary.currentSection),
    partialFailures: Array.isArray(summary.partialFailures) ? summary.partialFailures : []
  }
}

function latestLearningPathTask(paths = [], courses = []) {
  const path = Array.isArray(paths) ? paths[0] : paths
  if (!path) return null
  const stages = Array.isArray(path.stages) ? path.stages : (Array.isArray(path.yearPlans) ? path.yearPlans : [])
  const courseIdsByName = new Map((Array.isArray(courses) ? courses : [])
    .filter((course) => (course.courseName || course.title) && (course.courseId || course.id))
    .map((course) => [course.courseName || course.title, course.courseId || course.id]))
  let fallback = null

  for (let stageIndex = 0; stageIndex < stages.length; stageIndex += 1) {
    const stage = stages[stageIndex]
    const tasks = Array.isArray(stage.tasks) ? stage.tasks : (Array.isArray(stage.courses) ? stage.courses : [])
    for (const task of tasks) {
      const mobileTask = {
        id: `path-${path.id || 'latest'}-stage-${stageIndex + 1}-${Math.abs(hashString(task.courseName || task.title || 'task'))}`,
        courseId: courseIdsByName.get(task.courseName || task.title),
        sectionId: task.sectionId || null,
        courseTitle: task.courseName || task.title || '',
        priority: task.priority || 'medium',
        rationale: task.reason || task.description || stage.description || '',
        stageTitle: stage.year || stage.title || `Stage ${stageIndex + 1}`,
        tags: [task.priority || 'medium']
      }
      if (!fallback) {
        fallback = mobileTask
      }
      if (isHighPriority(task.priority)) {
        return mobileTask
      }
    }
  }
  return fallback
}

function countWeakPoints(questions = []) {
  if (!Array.isArray(questions)) return 0
  return new Set(questions.map((question) => question.knowledgePoint).filter(Boolean)).size
}

function isHighPriority(priority) {
  return ['high', '高', '高优先'].includes(String(priority || '').toLowerCase())
}

function hashString(value) {
  return String(value).split('').reduce((hash, char) => ((hash << 5) - hash + char.charCodeAt(0)) | 0, 0)
}

function normalizeCurrentUser(user = {}, profileStatus) {
  return {
    ...user,
    name: user.name || user.nickname || user.username || '同学',
    profileStatus: user.profileStatus || profileStatus || ''
  }
}

function normalizeRecommendedNextAction(action = {}, currentCourse, currentSection) {
  const url = action.url || action.targetUrl || buildContinueUrl(currentCourse, currentSection)
  return {
    ...action,
    text: action.text || action.label || '继续学习',
    url
  }
}

function buildContinueUrl(course, section) {
  if (!course?.id) {
    return '/pages/course/list'
  }
  const sectionQuery = section?.id ? `&sectionId=${encodeURIComponent(String(section.id))}` : ''
  return `/pages/course/workspace?courseId=${encodeURIComponent(String(course.id))}${sectionQuery}`
}
