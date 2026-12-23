import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { mockCourses, mockWorkspace } from '../mock/learningData.js'
import { normalizeCourseList, normalizeCourseItem } from '../utils/courseCatalog.js'

export async function getCourses({ fallback = shouldUseMockFallback() } = {}) {
  try {
    return normalizeCourseResponse(await getApiClient().get('/course/list'))
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeCourseResponse({
      list: mockCourses,
      total: mockCourses.length,
      partialFailures: []
    })
  }
}

export async function getCourseWorkspace({ courseId, sectionId, routeContext, fallback = shouldUseMockFallback() }) {
  try {
    const client = getApiClient()
    const course = await client.get(`/course/selectById/${encodeURIComponent(String(courseId))}`)
    const chapters = await client.get(`/chapter/listByCourseId/${encodeURIComponent(String(courseId))}`)
    const currentSectionId = sectionId || firstSectionId(chapters)
    const currentSection = currentSectionId
      ? await client.get(`/section/selectById/${encodeURIComponent(String(currentSectionId))}`)
      : null
    const sectionOverview = currentSectionId
      ? await client.get(`/learning-workspace/section/${encodeURIComponent(String(currentSectionId))}/overview`, compactWorkspaceQuery({
        courseId,
        routeContext
      }))
      : null

    return normalizeCourseWorkspace({
      course,
      chapters,
      currentSection,
      sectionOverview
    })
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeCourseWorkspace({
      ...mockWorkspace,
      routeContext,
      partialFailures: [
        {
          module: 'workspace',
          message: '已使用本地样例展示课程工作台。'
        }
      ]
    })
  }
}

export function recordLearningEvent(payload) {
  return getApiClient().post('/learning-workspace/events', {
    ...payload,
    clientSource: 'WECHAT_MINIPROGRAM'
  })
}

export function completeSection(payload) {
  const sectionId = encodeURIComponent(String(payload.sectionId))
  return getApiClient().put(`/section/complete?sectionId=${sectionId}&isCompleted=true`, {})
}

export function normalizeCourseWorkspace(result = {}) {
  const course = normalizeWorkspaceCourse(result.course)
  const overview = result.sectionOverview || result.learningContext || {}
  const chapters = normalizeChapters(result.chapters)
  const currentSection = normalizeWorkspaceSection(result.currentSection, {
    content: result.sectionContent,
    overview,
    courseProgress: course?.progress
  })

  return {
    ...result,
    course,
    chapters,
    currentSection,
    sectionContent: currentSection?.content || result.sectionContent || '',
    knowledgePointTags: result.knowledgePointTags || extractKnowledgePointTags(overview),
    nextAction: normalizeNextAction(result.nextAction || overview.nextRecommendedAction, {
      courseId: course?.id,
      sectionId: currentSection?.id
    }),
    digitalHumanEntry: normalizeDigitalHumanEntry(result.digitalHumanEntry),
    partialFailures: Array.isArray(result.partialFailures) ? result.partialFailures : []
  }
}

function normalizeCourseResponse(response) {
  const list = normalizeCourseList(response)
  return {
    ...(response && typeof response === 'object' && !Array.isArray(response) ? response : {}),
    list,
    total: response?.total ?? response?.count ?? list.length
  }
}

function compactWorkspaceQuery({ courseId, sectionId, routeContext } = {}) {
  const query = {}
  if (courseId !== undefined && courseId !== null && courseId !== '') {
    query.courseId = courseId
  }
  if (sectionId !== undefined && sectionId !== null && sectionId !== '') {
    query.sectionId = sectionId
  }
  const activeModule = readRouteContextValue(routeContext, ['activeModule', 'module'])
  if (activeModule) {
    query.activeModule = activeModule
  }
  const activeKnowledgePoint = readRouteContextValue(routeContext, ['activeKnowledgePoint', 'knowledgePoint'])
  if (activeKnowledgePoint) {
    query.activeKnowledgePoint = activeKnowledgePoint
  }
  const serializedRouteContext = serializeRouteContext(routeContext)
  if (serializedRouteContext) {
    query.routeContext = serializedRouteContext
  }
  return query
}

function readRouteContextValue(routeContext, keys = []) {
  if (!routeContext || typeof routeContext !== 'object') return ''
  for (const key of keys) {
    if (routeContext[key] !== undefined && routeContext[key] !== null && routeContext[key] !== '') {
      return routeContext[key]
    }
  }
  return ''
}

function serializeRouteContext(routeContext) {
  if (!routeContext) return ''
  if (typeof routeContext === 'string') return routeContext
  const usefulContext = Object.fromEntries(
    Object.entries(routeContext).filter(([, value]) => value !== undefined && value !== null && value !== '')
  )
  return Object.keys(usefulContext).length ? JSON.stringify(usefulContext) : ''
}

function normalizeWorkspaceCourse(course) {
  if (!course) return null
  return {
    ...course,
    ...normalizeCourseItem(course),
    id: course.id || course.courseId,
    title: course.title || course.courseName || ''
  }
}

function firstSectionId(chapters = []) {
  const firstChapter = Array.isArray(chapters) ? chapters[0] : null
  const firstSection = firstChapter?.sections?.[0] || firstChapter?.sectionList?.[0]
  return firstSection?.id || firstSection?.sectionId || ''
}

function normalizeChapters(chapters = []) {
  return (Array.isArray(chapters) ? chapters : []).map((chapter) => ({
    ...chapter,
    id: chapter.id || chapter.chapterId,
    title: chapter.title || chapter.chapterName || '',
    sections: normalizeSections(chapter.sections || chapter.sectionList || [])
  }))
}

function normalizeSections(sections = []) {
  return (Array.isArray(sections) ? sections : []).map((section) => normalizeWorkspaceSection(section))
}

function normalizeWorkspaceSection(section, options = {}) {
  if (!section) return null
  const progress = options.overview?.progress || section.progress || {}
  const completed = Boolean(section.completed ?? section.isCompleted ?? section.complete ?? progress.completed)
  return {
    ...section,
    id: section.id || section.sectionId,
    title: section.title || section.sectionName || '',
    completed,
    status: section.status || (completed ? '已完成' : '进行中'),
    mastery: Number(section.mastery ?? resolveMastery(progress, completed, options.courseProgress)),
    content: section.content || options.content || '',
    chapterId: section.chapterId || options.overview?.chapterId
  }
}

function resolveMastery(progress = {}, completed = false, courseProgress = 0) {
  if (completed) return 100
  if (progress.mastery != null) return progress.mastery
  if (progress.masteryScore != null) return progress.masteryScore
  if (progress.practiceCompleted) return 80
  if (progress.contentViewed) return 40
  return courseProgress || 0
}

function extractKnowledgePointTags(overview = {}) {
  const knowledgePoints = Array.isArray(overview.knowledgePoints) ? overview.knowledgePoints : []
  const weakKnowledgePoints = Array.isArray(overview.weakKnowledgePoints) ? overview.weakKnowledgePoints : []
  return Array.from(new Set([
    ...knowledgePoints.map((item) => item.knowledgePoint || item.name || item.title || item).filter(Boolean),
    ...weakKnowledgePoints.filter(Boolean)
  ]))
}

function normalizeNextAction(action, context = {}) {
  if (!action) {
    return {
      text: '完成本小节练习',
      url: practiceUrl(context)
    }
  }
  return {
    ...action,
    text: action.text || action.label || '继续学习',
    url: action.url || action.targetUrl || resolveActionUrl(action, context)
  }
}

function resolveActionUrl(action = {}, context = {}) {
  const actionType = String(action.actionType || action.targetModule || '').toUpperCase()
  if (actionType.includes('ASSISTANT')) {
    return `/pages/assistant/index?courseId=${context.courseId || ''}&sectionId=${context.sectionId || ''}&triggerSource=COURSE_WORKSPACE`
  }
  if (actionType.includes('DIGITAL')) {
    return `/pages/digital-human/index?courseId=${context.courseId || ''}&sectionId=${context.sectionId || ''}`
  }
  if (actionType.includes('PRACTICE') || actionType.includes('QUESTION')) {
    return practiceUrl(context)
  }
  return context.courseId ? `/pages/course/workspace?courseId=${context.courseId}&sectionId=${context.sectionId || ''}` : '/pages/course/list'
}

function practiceUrl({ courseId, sectionId } = {}) {
  const query = [
    ['courseId', courseId],
    ['sectionId', sectionId]
  ]
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${key}=${encodeURIComponent(String(value))}`)
    .join('&')
  return query ? `/pages/question-bank/practice?${query}` : '/pages/question-bank/index'
}

function normalizeDigitalHumanEntry(entry) {
  if (!entry) {
    return {
      available: false,
      label: '数字人讲解'
    }
  }
  return entry
}
