export const mockUser = {
  id: 1001,
  name: '林同学',
  studentNo: 'S20260729',
  grade: '高一',
  profileStatus: '已生成画像',
  bindStatus: '已绑定微信'
}

export const catalogCategories = ['全部课程', '数学', '英语', '思维逻辑', '科学探究']

export const mockCourses = [
  {
    id: 2,
    title: '英语阅读表达提升',
    category: '英语',
    ageRange: '高一',
    progress: 42,
    latestSection: '主旨判断与证据定位',
    nextAction: '继续学习',
    coverTone: 'blue',
    coverImage: '/static/courses/english-world.png',
    tags: ['英语', '阅读理解']
  },
  {
    id: 3,
    title: '逻辑推理与问题拆解',
    category: '思维逻辑',
    ageRange: '高一',
    progress: 36,
    latestSection: '条件归纳专项训练',
    nextAction: '练习错题',
    coverTone: 'orange',
    coverImage: '/static/courses/logic-growth.png',
    tags: ['思维逻辑', '条件推理']
  },
  {
    id: 1,
    title: '数学函数极限补强',
    category: '数学',
    ageRange: '高一',
    progress: 68,
    latestSection: '函数极限的直观理解',
    nextAction: '问 AI',
    coverTone: 'green',
    coverImage: '/static/courses/math-thinking.png',
    tags: ['数学', '思维逻辑', '薄弱点']
  },
  {
    id: 4,
    title: '科学探究数据观察',
    category: '科学探究',
    ageRange: '高一',
    progress: 28,
    latestSection: '实验数据与函数图像',
    nextAction: '数字人讲解',
    coverTone: 'coral',
    coverImage: '',
    tags: ['科学探究', '数据图像']
  }
]

const currentCourse = mockCourses.find((course) => course.id === 1)

export const mockWorkspace = {
  course: currentCourse,
  currentSection: {
    id: 101,
    chapterId: 11,
    title: '函数极限的直观理解',
    content:
      '本小节用数轴、表格和图像理解函数值逐步靠近某个稳定值的过程。先判断趋势，再讨论左右两侧是否一致。',
    mastery: 72,
    status: '进行中'
  },
  chapters: [
    {
      id: 11,
      title: '第一章 函数基础',
      sections: [
        { id: 101, title: '函数极限的直观理解', completed: false },
        { id: 102, title: '左右极限与存在性', completed: false },
        { id: 103, title: '典型图像判断', completed: true }
      ]
    },
    {
      id: 12,
      title: '第二章 模型应用',
      sections: [
        { id: 201, title: '一次函数模型', completed: true },
        { id: 202, title: '二次函数模型', completed: false }
      ]
    }
  ],
  knowledgePointTags: ['极限趋势', '左右极限', '图像判断'],
  resourceSummary: {
    count: 3,
    failed: false
  },
  practiceSummary: {
    wrongCount: 5,
    weakPoints: ['左右极限', '图像读数']
  },
  nextAction: {
    text: '完成本小节练习',
    url: '/pages/question-bank/practice?courseId=1&sectionId=101'
  },
  digitalHumanEntry: {
    id: 'dh-1',
    name: '启智讲解员',
    available: true
  }
}

export const mockLearningPath = {
  summary: {
    title: '函数模型补强路线',
    stages: 3,
    courseCount: 4,
    highPriorityCount: 2,
    evidence: '基于最近 12 次练习、画像和课程进度生成'
  },
  stages: [
    {
      id: 'stage-1',
      title: '先补薄弱基础',
      goal: '稳定函数与图像判断',
      tasks: [
        {
          id: 'task-1',
          courseId: 1,
          sectionId: 101,
          courseTitle: '数学函数极限补强',
          priority: '高',
          rationale: '左右极限相关错题集中，建议先完成当前小节。',
          tags: ['左右极限', '图像判断']
        }
      ]
    },
    {
      id: 'stage-2',
      title: '再做综合应用',
      goal: '把函数模型和题目条件对应起来',
      tasks: [
        {
          id: 'task-2',
          courseId: 4,
          sectionId: 301,
          courseTitle: '科学探究数据观察',
          priority: '中',
          rationale: '实验数据图像和函数图像判断存在迁移价值。',
          tags: ['图像', '建模']
        }
      ]
    }
  ]
}

export const mockQuestions = [
  {
    id: 501,
    courseId: 1,
    type: '单选题',
    knowledgePoint: '左右极限',
    title: '当 x 从左侧靠近 1 时，函数值趋近 2；从右侧靠近 1 时趋近 3。该点极限是否存在？',
    options: ['存在，等于 2', '存在，等于 3', '不存在', '无法判断'],
    answer: 'C',
    explanation: '左右极限不相等，因此该点极限不存在。',
    wrongReason: '把单侧极限误当成整体极限'
  },
  {
    id: 502,
    courseId: 1,
    type: '判断题',
    knowledgePoint: '图像判断',
    title: '函数图像在某点断开时，该点极限一定不存在。',
    options: ['正确', '错误'],
    answer: 'B',
    explanation: '可去间断点处函数值不等于极限，但极限仍可能存在。',
    wrongReason: '混淆函数值和极限值'
  }
]

export const mockActiveExamSession = {
  id: 'exam-20260729-1',
  sessionId: 'exam-20260729-1',
  courseId: 1,
  sectionId: 101,
  status: 'IN_PROGRESS',
  deadline: '2026-07-29T21:30:00+08:00',
  savedAnswers: {
    501: 'C'
  },
  questions: mockQuestions
}

export const mockDigitalHumans = [
  {
    id: 'dh-1',
    name: '启智讲解员',
    role: '课程讲解',
    scene: '适合把抽象概念讲成步骤',
    availability: '可用',
    supportsMiniappAvatar: false,
    supportsAudio: true,
    supportsTextFallback: true,
    coverTone: 'blue'
  },
  {
    id: 'dh-2',
    name: '错题复盘师',
    role: '错因拆解',
    scene: '适合复盘薄弱知识点',
    availability: '文本兜底',
    supportsMiniappAvatar: false,
    supportsAudio: false,
    supportsTextFallback: true,
    coverTone: 'coral'
  }
]

export const mockHomeSummary = {
  currentUser: mockUser,
  todayLearningMinutes: 38,
  streakDays: 6,
  currentCourse,
  currentSection: mockWorkspace.currentSection,
  courseProgress: 68,
  weakPointCount: 7,
  recentPracticeCount: 12,
  latestWrongQuestionCount: 5,
  latestLearningPathTask: mockLearningPath.stages[0].tasks[0],
  recommendedNextAction: {
    text: '继续学习当前小节',
    url: '/pages/course/workspace?courseId=1&sectionId=101'
  },
  assistantPromptSuggestions: ['这道极限题错在哪里？', '帮我总结左右极限判断步骤'],
  digitalHumanEntry: mockWorkspace.digitalHumanEntry,
  recentCourses: mockCourses.slice(0, 2),
  recommendedResources: [
    {
      id: 'resource-1',
      title: '左右极限判断清单',
      desc: '用 4 个问题检查左右两侧趋势是否一致。',
      url: '/pages/course/workspace?courseId=1&sectionId=101'
    }
  ]
}

export const mockProfileSummary = {
  currentUser: mockUser,
  statistics: {
    learnedMinutes: 1260,
    completedSections: 34,
    wrongQuestions: 18,
    masteredKnowledgePoints: 46
  },
  profile: {
    status: '已生成',
    strengths: ['图像观察', '归纳总结'],
    weaknesses: ['左右极限', '单位换算'],
    suggestion: '建议每天完成 15 分钟错题复盘，并把关键步骤写成短句。'
  }
}
