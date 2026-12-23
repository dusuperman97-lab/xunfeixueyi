const ALL_COURSES = '全部课程'

export function normalizeCourseList(response) {
  if (Array.isArray(response)) {
    return response.map(normalizeCourseItem)
  }
  if (Array.isArray(response?.list)) {
    return response.list.map(normalizeCourseItem)
  }
  if (Array.isArray(response?.records)) {
    return response.records.map(normalizeCourseItem)
  }
  return []
}

/**
 * 将后端 CourseCompletionDTO 映射为前端课程卡片模型。
 * 后端返回字段：courseId, courseName, description, totalChapters, totalSections, completedSections, completionRate, completionStatus
 * 前端需要字段：id, title, description, category, ageRange, progress, latestSection, nextAction, coverTone, coverImage, tags
 */
export function normalizeCourseItem(item) {
  if (!item) return null
  return {
    id: item.courseId || item.id,
    title: item.courseName || item.title || '',
    description: item.description || '',
    category: item.category || '通用',
    ageRange: item.ageRange || '',
    progress: Math.round(item.completionRate || item.progress || 0),
    latestSection: item.latestSection || '',
    nextAction: item.completionStatus === 'COMPLETED' ? '已学完' : '继续学习',
    coverTone: item.coverTone || defaultCoverTone(item.courseId || item.id),
    coverImage: item.coverImage || item.imageUrl || '',
    tags: item.tags || [],
    // 保留原始字段供调试
    completionStatus: item.completionStatus || '',
    totalSections: item.totalSections || 0,
    completedSections: item.completedSections || 0
  }
}

const COVER_TONES = ['green', 'blue', 'orange', 'coral']

function defaultCoverTone(id) {
  if (id == null) return 'blue'
  return COVER_TONES[Math.abs(Number(id)) % COVER_TONES.length]
}

export function filterCourseCatalog(courses = [], filters = {}) {
  const keyword = normalize(filters.keyword)
  return courses.filter((course) => {
    return matchesCategory(course, filters.category) && matchesKeyword(course, keyword)
  })
}

function matchesCategory(course, category) {
  if (!category || category === ALL_COURSES || category === '全部') {
    return true
  }
  return [course.category, ...(course.tags || [])].filter(Boolean).some((value) => value === category)
}

function matchesKeyword(course, keyword) {
  if (!keyword) {
    return true
  }
  return [
    course.title,
    course.category,
    course.latestSection,
    course.ageRange,
    ...(course.tags || [])
  ]
    .filter(Boolean)
    .some((value) => normalize(value).includes(keyword))
}

function normalize(value) {
  return String(value || '').trim().toLowerCase()
}
