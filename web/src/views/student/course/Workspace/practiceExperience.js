function uniqueText(items = []) {
  const seen = new Set()
  const result = []
  for (const item of items) {
    const text = String(item || '').trim()
    if (!text || seen.has(text)) continue
    seen.add(text)
    result.push(text)
  }
  return result
}

function normalizeList(value) {
  if (Array.isArray(value)) return uniqueText(value.flatMap(normalizeList))
  if (typeof value === 'string') return uniqueText(value.split(/[,\uFF0C;；\n]/))
  if (value && typeof value === 'object') {
    return normalizeList(value.name || value.label || value.knowledgePoint || value.title)
  }
  return []
}

function normalizePercent(value) {
  if (value === undefined || value === null || value === '') return null
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) return null
  return Math.max(0, Math.min(100, Math.round(numeric)))
}

function answerIsBlank(value) {
  return value === undefined || value === null || value === ''
    || (Array.isArray(value) && value.length === 0)
}

function normalizeAnswer(value) {
  if (Array.isArray(value)) return value.map(item => String(item).trim()).filter(Boolean).sort()
  return String(value || '')
    .split(',')
    .map(item => item.trim())
    .filter(Boolean)
    .sort()
}

function isQuestionCorrect(question, userAnswer) {
  if (answerIsBlank(userAnswer)) return false
  const correct = String(question?.answer || question?.correctAnswer || '').trim()
  if (question?.questionType === 'MULTIPLE') {
    return JSON.stringify(normalizeAnswer(userAnswer)) === JSON.stringify(normalizeAnswer(correct))
  }
  return String(userAnswer).trim() === correct
}

export function getMasteryTone(value) {
  const progress = normalizePercent(value)
  if (progress === null) {
    return { label: '待诊断', tone: 'muted', progress: 0 }
  }
  if (progress >= 85) {
    return { label: '已掌握', tone: 'success', progress }
  }
  if (progress >= 70) {
    return { label: '较稳定', tone: 'info', progress }
  }
  if (progress >= 60) {
    return { label: '待巩固', tone: 'warning', progress }
  }
  return { label: '需复习', tone: 'danger', progress }
}

function averageAccuracy(historyList = []) {
  const rates = historyList
    .map(item => normalizePercent(item?.accuracyRate))
    .filter(rate => rate !== null)
  if (!rates.length) return null
  return Math.round(rates.reduce((sum, rate) => sum + rate, 0) / rates.length)
}

function sumNumbers(items = [], field) {
  return items.reduce((sum, item) => sum + (Number(item?.[field]) || 0), 0)
}

function buildTypePlan(questionTypeConfigs = [], totalCount = 0) {
  return questionTypeConfigs
    .filter(item => Number(item.value) > 0)
    .map(item => ({
      key: item.key,
      label: item.label,
      count: Number(item.value) || 0,
      color: item.color || '#64748b',
      percent: totalCount > 0 ? Math.round((Number(item.value) || 0) * 100 / totalCount) : 0,
    }))
}

function buildFocusTags({ weakPoints, selectedKnowledgePoints, activeKnowledgePoint, knowledgeList }) {
  return uniqueText([
    ...weakPoints,
    ...normalizeList(activeKnowledgePoint),
    ...selectedKnowledgePoints,
    ...knowledgeList,
  ]).slice(0, 8).map(label => ({
    label,
    source: weakPoints.includes(label) ? 'weak'
      : selectedKnowledgePoints.includes(label) ? 'selected'
        : 'context',
    tone: weakPoints.includes(label) ? 'danger'
      : selectedKnowledgePoints.includes(label) ? 'primary'
        : 'muted',
  }))
}

function buildKnowledgeDiagnostics({ focusTags, weakPoints, selectedKnowledgePoints, averageRate }) {
  return focusTags.map((tag) => {
    const isWeak = weakPoints.includes(tag.label)
    const isSelected = selectedKnowledgePoints.includes(tag.label)
    const estimatedRate = isWeak ? Math.min(55, averageRate ?? 45)
      : isSelected ? (averageRate ?? 72)
        : null
    const mastery = getMasteryTone(estimatedRate)
    return {
      name: tag.label,
      source: tag.source,
      label: mastery.label,
      tone: mastery.tone,
      progress: mastery.progress,
      evidence: isWeak ? '错题命中'
        : isSelected ? '本次范围'
          : '课程知识点',
    }
  })
}

function resolveStudentProfile(learningContext = null, studentProfile = null) {
  return studentProfile
    || learningContext?.studentProfile
    || learningContext?.profile
    || learningContext?.studentPortrait
    || learningContext?.portrait
    || null
}

function buildProfileSignals({ profile, weakPoints, historyList, averageRate, learningContext }) {
  const signals = []
  if (profile?.level || profile?.abilityLevel) {
    signals.push({ key: 'level', label: '画像水平', value: profile.level || profile.abilityLevel })
  }
  if (profile?.goal || profile?.learningGoal || profile?.examGoal) {
    signals.push({ key: 'goal', label: '学习目标', value: profile.goal || profile.learningGoal || profile.examGoal })
  }
  const abilityGaps = normalizeList(profile?.abilityGaps || profile?.weakAbilities || profile?.weaknesses)
  if (abilityGaps.length) {
    signals.push({ key: 'ability', label: '能力短板', value: abilityGaps.slice(0, 3).join('、') })
  }
  const preferredTypes = normalizeList(profile?.preferredQuestionTypes || profile?.preferredTypes || profile?.questionTypePreference)
  if (preferredTypes.length) {
    signals.push({ key: 'preference', label: '题型偏好', value: preferredTypes.slice(0, 3).join('、') })
  }
  if (weakPoints.length) {
    signals.push({ key: 'weak', label: '薄弱知识点', value: `${weakPoints.length} 个` })
  }
  if (historyList.length) {
    signals.push({ key: 'history', label: '历史作答', value: `${historyList.length} 次记录` })
  }
  if (averageRate !== null) {
    signals.push({ key: 'accuracy', label: '平均正确率', value: `${averageRate}%` })
  }
  if (learningContext?.recommendedNextAction?.label) {
    signals.push({ key: 'next', label: '推荐动作', value: learningContext.recommendedNextAction.label })
  }
  return signals
}

function buildProfileControls({ weakPoints, averageRate, totalCount }) {
  const selectedTarget = weakPoints.length || (averageRate !== null && averageRate < 70) ? 'weakness' : 'section'
  const standardCount = totalCount || 10
  return {
    volume: [
      { key: 'light', label: '少量', value: 6, desc: '快速热身' },
      { key: 'standard', label: '标准', value: standardCount, desc: `${standardCount} 道诊断`, selected: true },
      { key: 'intensive', label: '强化', value: Math.max(15, standardCount + 5), desc: '加密训练' },
    ],
    difficulty: [
      { key: 'auto', label: '自动', desc: '随画像浮动', selected: true },
      { key: 'steady', label: '稳扎稳打', desc: '先补基础' },
      { key: 'challenge', label: '挑战', desc: '提高迁移' },
    ],
    target: [
      { key: 'weakness', label: '补薄弱', desc: '优先错题和短板', selected: selectedTarget === 'weakness' },
      { key: 'section', label: '巩固本节', desc: '覆盖当前核心', selected: selectedTarget === 'section' },
      { key: 'exam', label: '备考试', desc: '限时综合卷' },
    ],
  }
}

function buildProfileQuestionTypePlan({ profile, questionTypeConfigs, totalCount }) {
  const basePlan = buildTypePlan(questionTypeConfigs, totalCount)
  if (!basePlan.length) return []
  const preferredTypes = normalizeList(profile?.preferredQuestionTypes || profile?.preferredTypes || profile?.questionTypePreference)
    .map(item => item.toUpperCase())
  const supportedPreferred = preferredTypes.filter(key => basePlan.some(item => item.key === key))
  if (!supportedPreferred.length) return basePlan

  const plan = basePlan.map(item => ({ ...item }))
  const total = totalCount || plan.reduce((sum, item) => sum + item.count, 0)
  const preferredMinimum = Math.max(2, Math.round(total * 0.3 / supportedPreferred.length))
  for (const preferredKey of supportedPreferred) {
    const preferred = plan.find(item => item.key === preferredKey)
    if (!preferred || preferred.count >= preferredMinimum) continue
    const delta = preferredMinimum - preferred.count
    preferred.count += delta
    const donor = plan
      .filter(item => item.key !== preferredKey)
      .sort((a, b) => b.count - a.count)[0]
    if (donor) donor.count = Math.max(0, donor.count - delta)
  }
  return plan.map(item => ({
    ...item,
    percent: total > 0 ? Math.round(item.count * 100 / total) : 0,
  }))
}

function buildProfilePlan({ learningContext, studentProfile, knowledgeList, weakPoints, historyList, averageRate, totalCount, questionTypeConfigs }) {
  const profile = resolveStudentProfile(learningContext, studentProfile)
  const activePoint = normalizeList(learningContext?.activeKnowledgePoint)
  const availablePoints = normalizeList([
    learningContext?.knowledgePoints,
    knowledgeList,
  ])
  const autoKnowledgePoints = uniqueText([
    ...weakPoints,
    ...activePoint,
    ...availablePoints,
  ]).slice(0, 10)
  const signals = buildProfileSignals({
    profile,
    weakPoints,
    historyList,
    averageRate,
    learningContext,
  })

  return {
    title: '画像智能组卷',
    subtitle: '自动读取学习画像、历史错题和当前进度，生成本次练习范围。',
    manualSelectionRequired: false,
    profileAvailable: Boolean(profile) || signals.length > 0,
    confidenceLabel: signals.length >= 4 ? '画像信号充足' : '画像信号较少',
    autoKnowledgePoints,
    signals,
    controls: buildProfileControls({ weakPoints, averageRate, totalCount }),
    questionTypePlan: buildProfileQuestionTypePlan({ profile, questionTypeConfigs, totalCount }),
  }
}

function buildBlueprint({ questionTypeConfigs, weakPoints, focusTags, profilePlan }) {
  const totalCount = questionTypeConfigs.reduce((sum, item) => sum + (Number(item.value) || 0), 0)
  const profileDriven = profilePlan?.manualSelectionRequired === false
  return {
    totalCount,
    title: profileDriven
      ? (weakPoints.length ? '画像薄弱点优先组卷' : '画像当前进度组卷')
      : (weakPoints.length ? '薄弱点优先组卷' : '当前小节诊断组卷'),
    segments: profileDriven
      ? [
          { key: 'portraitWeak', label: '画像薄弱点', percent: weakPoints.length ? 55 : 25, tone: 'danger' },
          { key: 'currentCore', label: '当前核心', percent: weakPoints.length ? 25 : 45, tone: 'primary' },
          { key: 'variant', label: '错题变式', percent: weakPoints.length ? 10 : 15, tone: 'warning' },
          { key: 'transfer', label: '迁移挑战', percent: weakPoints.length ? 10 : 15, tone: 'success' },
        ]
      : [
          { key: 'weak', label: '薄弱点回查', percent: weakPoints.length ? 50 : 20, tone: 'danger' },
          { key: 'core', label: '当前核心', percent: weakPoints.length ? 30 : 45, tone: 'primary' },
          { key: 'prerequisite', label: '前置知识', percent: 15, tone: 'warning' },
          { key: 'challenge', label: '拓展挑战', percent: weakPoints.length ? 5 : 20, tone: 'success' },
        ],
    typePlan: profilePlan?.questionTypePlan?.length
      ? profilePlan.questionTypePlan
      : buildTypePlan(questionTypeConfigs, totalCount),
    focusTags,
  }
}

function buildModeCards({ weakPoints, historyList, totalCount }) {
  const hasWeak = weakPoints.length > 0
  const hasHistory = historyList.length > 0
  return [
    {
      key: 'profile',
      label: '画像智能组卷',
      desc: '自动选择知识点、题型和难度，无需手动配置',
      metric: `${totalCount || 10} 题`,
      recommended: true,
      action: 'profile',
    },
    {
      key: 'exam',
      label: '考前冲刺',
      desc: '按考试目标和薄弱分布生成限时综合卷',
      metric: '限时',
      recommended: !hasWeak && hasHistory,
      action: 'exam',
    },
    {
      key: 'code',
      label: '代码能力训练',
      desc: '根据编程短板进入代码理解、调试与补全训练',
      metric: '沙箱',
      recommended: false,
      action: 'sandbox',
    },
    {
      key: 'review',
      label: '错题变式复刷',
      desc: hasHistory ? '从历史错题生成同类变式，不重复刷原题' : '完成一次练习后自动建立复刷计划',
      metric: hasHistory ? `${historyList.length} 次记录` : '待生成',
      recommended: hasWeak,
      action: 'review',
    },
  ]
}

export function buildPracticeDashboardModel({
  course = null,
  sectionInfo = null,
  learningContext = null,
  studentProfile = null,
  knowledgeList = [],
  selectedKnowledgePoints = [],
  questionTypeConfigs = [],
  historyList = [],
} = {}) {
  const weakPoints = normalizeList(learningContext?.weakKnowledgePoints)
  const selectedPoints = normalizeList(selectedKnowledgePoints)
  const availablePoints = normalizeList([
    knowledgeList,
    learningContext?.knowledgePoints,
    learningContext?.activeKnowledgePoint,
  ])
  const averageRate = averageAccuracy(historyList)
  const totalCount = questionTypeConfigs.reduce((sum, item) => sum + (Number(item.value) || 0), 0)
  const profilePlan = buildProfilePlan({
    learningContext,
    studentProfile,
    knowledgeList: availablePoints,
    weakPoints,
    historyList,
    averageRate,
    totalCount,
    questionTypeConfigs,
  })
  const focusTags = buildFocusTags({
    weakPoints,
    selectedKnowledgePoints: selectedPoints,
    activeKnowledgePoint: learningContext?.activeKnowledgePoint,
    knowledgeList: profilePlan.autoKnowledgePoints.length ? profilePlan.autoKnowledgePoints : availablePoints,
  })

  return {
    courseName: course?.courseName || course?.name || '当前课程',
    scopeTitle: sectionInfo?.sectionName || learningContext?.sectionName || learningContext?.activeKnowledgePoint || '当前小节',
    statusLabel: learningContext?.status?.label || getMasteryTone(averageRate).label,
    statusTone: learningContext?.status?.tone || getMasteryTone(averageRate).tone,
    recommendedAction: learningContext?.recommendedNextAction || null,
    summary: {
      averageAccuracy: averageRate ?? 0,
      weakCount: weakPoints.length,
      selectedCount: selectedPoints.length,
      historyCount: historyList.length,
      totalQuestionCount: sumNumbers(historyList, 'totalQuestions'),
      lastAccuracy: normalizePercent(historyList[0]?.accuracyRate) ?? 0,
      profileSignalCount: profilePlan.signals.length,
    },
    profilePlan,
    blueprint: buildBlueprint({ questionTypeConfigs, weakPoints, focusTags, profilePlan }),
    knowledgeDiagnostics: buildKnowledgeDiagnostics({
      focusTags,
      weakPoints,
      selectedKnowledgePoints: selectedPoints,
      averageRate,
    }),
    modeCards: buildModeCards({ weakPoints, historyList, totalCount }),
  }
}

function getCauseBucket(question, userAnswer) {
  if (answerIsBlank(userAnswer)) return '未作答'
  if (question?.questionType === 'MULTIPLE' && Array.isArray(userAnswer)) {
    const correct = normalizeAnswer(question?.answer || question?.correctAnswer)
    if (userAnswer.length < correct.length) return '多选漏选'
    if (userAnswer.length > correct.length) return '多选误选'
  }
  if (question?.questionType === 'FILL') return '记忆不牢'
  return '概念混淆'
}

export function buildPracticeReviewPlan({
  questions = [],
  userAnswers = {},
  learningContext = null,
} = {}) {
  const reviewItems = questions.map((question, index) => {
    const id = question.id ?? question.questionId
    const userAnswer = userAnswers[id]
    const correct = isQuestionCorrect(question, userAnswer)
    return {
      id,
      index: index + 1,
      knowledgePoint: question.knowledgePoint || question.knowledge_point || '未标注知识点',
      questionType: question.questionType,
      isCorrect: correct,
      cause: correct ? '已掌握' : getCauseBucket(question, userAnswer),
    }
  })
  const wrongItems = reviewItems.filter(item => !item.isCorrect)
  const correctCount = reviewItems.length - wrongItems.length
  const weakKnowledgePoints = uniqueText([
    ...normalizeList(learningContext?.weakKnowledgePoints),
    ...wrongItems.map(item => item.knowledgePoint),
  ])
  const causeMap = new Map()
  for (const item of wrongItems) {
    causeMap.set(item.cause, (causeMap.get(item.cause) || 0) + 1)
  }

  return {
    totalCount: reviewItems.length,
    correctCount,
    wrongCount: wrongItems.length,
    accuracy: reviewItems.length ? Math.round(correctCount * 100 / reviewItems.length) : 0,
    weakKnowledgePoints,
    reviewItems,
    causeBuckets: [...causeMap.entries()].map(([label, count]) => ({ label, count })),
    nextActions: [
      { key: 'resource', label: '查看补救资源', targetModule: 'resource' },
      { key: 'assistant', label: '让数字人讲错题', targetModule: 'learning' },
      { key: 'retry', label: '生成错题复刷卷', targetModule: 'exam' },
    ],
  }
}
