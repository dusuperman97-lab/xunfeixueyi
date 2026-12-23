const ALL = '全部'

export function filterQuestions(questions = [], filters = {}) {
  const keyword = normalize(filters.keyword)
  return questions.filter((question) => {
    return (
      matchesOption(question.courseId, filters.courseId) &&
      matchesOption(question.knowledgePoint, filters.knowledgePoint) &&
      matchesOption(question.type, filters.type) &&
      matchesKeyword(question, keyword)
    )
  })
}

function matchesOption(value, expected) {
  if (!expected || expected === ALL) {
    return true
  }
  return String(value) === String(expected)
}

function matchesKeyword(question, keyword) {
  if (!keyword) {
    return true
  }
  return [question.title, question.knowledgePoint, question.type]
    .filter(Boolean)
    .some((value) => normalize(value).includes(keyword))
}

function normalize(value) {
  return String(value || '').trim().toLowerCase()
}
