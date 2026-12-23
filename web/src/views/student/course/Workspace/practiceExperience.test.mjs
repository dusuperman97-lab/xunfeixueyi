import test from 'node:test'
import assert from 'node:assert/strict'
import {
  buildPracticeDashboardModel,
  buildPracticeReviewPlan,
  getMasteryTone,
} from './practiceExperience.js'

const questionTypes = [
  { key: 'CHOICE', label: '单选题', value: 5, color: '#2563eb' },
  { key: 'MULTIPLE', label: '多选题', value: 2, color: '#0d9488' },
  { key: 'JUDGE', label: '判断题', value: 2, color: '#ea580c' },
  { key: 'FILL', label: '填空题', value: 1, color: '#64748b' },
]

test('builds a practice dashboard from weak points, selected scope and history', () => {
  const model = buildPracticeDashboardModel({
    course: { courseName: 'Python全栈开发' },
    sectionInfo: { sectionName: '迭代器与生成器' },
    learningContext: {
      activeKnowledgePoint: '生成器函数',
      weakKnowledgePoints: ['装饰器参数传递', '上下文管理协议'],
      knowledgePoints: ['生成器函数', '迭代器协议', '装饰器参数传递'],
      status: { label: '需复习', tone: 'danger' },
      recommendedNextAction: { label: '查看补救资源', targetModule: 'resource' },
    },
    knowledgeList: ['生成器函数', '迭代器协议', '装饰器参数传递', '上下文管理协议'],
    selectedKnowledgePoints: ['生成器函数', '装饰器参数传递'],
    questionTypeConfigs: questionTypes,
    historyList: [
      { accuracyRate: 92, correctQuestions: 9, totalQuestions: 10, wrongQuestions: 1 },
      { accuracyRate: 48, correctQuestions: 5, totalQuestions: 10, wrongQuestions: 5 },
    ],
  })

  assert.equal(model.scopeTitle, '迭代器与生成器')
  assert.equal(model.summary.averageAccuracy, 70)
  assert.equal(model.summary.weakCount, 2)
  assert.equal(model.summary.totalQuestionCount, 20)
  assert.equal(model.blueprint.totalCount, 10)
  assert.equal(model.blueprint.focusTags[0].label, '装饰器参数传递')
  assert.equal(model.modeCards[0].key, 'profile')
  assert.equal(model.modeCards[0].recommended, true)
  assert.equal(model.knowledgeDiagnostics[0].name, '装饰器参数传递')
  assert.equal(model.knowledgeDiagnostics[0].tone, 'danger')
})

test('builds a profile adaptive plan without manual knowledge selection', () => {
  const model = buildPracticeDashboardModel({
    course: { courseName: 'Python全栈开发' },
    sectionInfo: { sectionName: '迭代器与生成器' },
    learningContext: {
      activeKnowledgePoint: '生成器函数',
      weakKnowledgePoints: ['装饰器参数传递', '上下文管理协议'],
      knowledgePoints: ['生成器函数', '迭代器协议', '上下文管理协议'],
      studentProfile: {
        level: '进阶',
        goal: '备考冲刺',
        abilityGaps: ['代码调试', '概念迁移'],
        preferredQuestionTypes: ['FILL', 'CODE'],
      },
      recommendedNextAction: { label: '查看补救资源', targetModule: 'resource' },
    },
    knowledgeList: ['生成器函数', '迭代器协议', '上下文管理协议', '装饰器参数传递'],
    selectedKnowledgePoints: [],
    questionTypeConfigs: questionTypes,
    historyList: [
      { accuracyRate: 42, correctQuestions: 4, totalQuestions: 10, wrongQuestions: 6 },
      { accuracyRate: 68, correctQuestions: 7, totalQuestions: 10, wrongQuestions: 3 },
    ],
  })

  assert.equal(model.modeCards[0].key, 'profile')
  assert.equal(model.modeCards[0].label, '画像智能组卷')
  assert.equal(model.profilePlan.title, '画像智能组卷')
  assert.equal(model.profilePlan.manualSelectionRequired, false)
  assert.deepEqual(model.profilePlan.autoKnowledgePoints.slice(0, 3), [
    '装饰器参数传递',
    '上下文管理协议',
    '生成器函数',
  ])
  assert.equal(model.profilePlan.controls.volume.find(item => item.selected).label, '标准')
  assert.equal(model.profilePlan.controls.difficulty.find(item => item.selected).label, '自动')
  assert.equal(model.profilePlan.controls.target.find(item => item.selected).label, '补薄弱')
  assert.equal(model.profilePlan.questionTypePlan.find(item => item.key === 'FILL').count > 1, true)
  assert.equal(model.blueprint.title, '画像薄弱点优先组卷')
  assert.equal(model.blueprint.segments[0].label, '画像薄弱点')
  assert.equal(model.summary.profileSignalCount >= 4, true)
})

test('uses a fetched student profile when learning context has no profile payload', () => {
  const model = buildPracticeDashboardModel({
    learningContext: {
      activeKnowledgePoint: '迭代器协议',
      weakKnowledgePoints: [],
      knowledgePoints: ['迭代器协议'],
    },
    studentProfile: {
      learningGoal: '项目实战',
      weakAbilities: ['代码阅读'],
    },
    questionTypeConfigs: questionTypes,
  })

  assert.equal(model.profilePlan.profileAvailable, true)
  assert.deepEqual(model.profilePlan.signals.slice(0, 2).map(item => item.label), ['学习目标', '能力短板'])
})

test('builds a review plan with wrong-answer causes and next actions', () => {
  const plan = buildPracticeReviewPlan({
    questions: [
      { id: 1, questionType: 'CHOICE', knowledgePoint: '生成器函数', answer: 'B' },
      { id: 2, questionType: 'MULTIPLE', knowledgePoint: '上下文管理协议', answer: 'A,C' },
      { id: 3, questionType: 'FILL', knowledgePoint: '装饰器参数传递', answer: 'wraps' },
    ],
    userAnswers: {
      1: 'B',
      2: ['A'],
      3: '',
    },
    learningContext: {
      weakKnowledgePoints: ['上下文管理协议'],
      activeKnowledgePoint: '生成器函数',
    },
  })

  assert.equal(plan.correctCount, 1)
  assert.equal(plan.wrongCount, 2)
  assert.equal(plan.accuracy, 33)
  assert.deepEqual(plan.weakKnowledgePoints, ['上下文管理协议', '装饰器参数传递'])
  assert.equal(plan.causeBuckets[0].label, '多选漏选')
  assert.equal(plan.nextActions[0].targetModule, 'resource')
})

test('classifies blank multiple-choice answers as unanswered', () => {
  const plan = buildPracticeReviewPlan({
    questions: [
      { id: 1, questionType: 'MULTIPLE', knowledgePoint: '上下文管理协议', answer: 'A,C' },
    ],
    userAnswers: {
      1: [],
    },
  })

  assert.deepEqual(plan.causeBuckets, [{ label: '未作答', count: 1 }])
})

test('maps mastery tones to stable labels and progress values', () => {
  assert.deepEqual(getMasteryTone(95), {
    label: '已掌握',
    tone: 'success',
    progress: 95,
  })
  assert.deepEqual(getMasteryTone(55), {
    label: '需复习',
    tone: 'danger',
    progress: 55,
  })
  assert.deepEqual(getMasteryTone(undefined), {
    label: '待诊断',
    tone: 'muted',
    progress: 0,
  })
})
