const defaultEmptyStates = {
  noCourse: {
    key: 'noCourse',
    title: '还没有可继续的课程',
    desc: '先进入课程列表，选择一门适合当前阶段的课程开始学习。',
    actionText: '去看课程',
    url: '/pages/course/list'
  },
  noLearningPath: {
    key: 'noLearningPath',
    title: '还没有学习路径',
    desc: '生成路径会参考画像、课程进度、评估和知识点数据。',
    actionText: '生成路径',
    url: '/pages/path/index'
  },
  noProfile: {
    key: 'noProfile',
    title: '学习画像待完善',
    desc: '完善画像后，首页、路径和 AI 提问会更贴合你的薄弱点。',
    actionText: '查看画像',
    url: '/pages/profile/index'
  },
  noRecentPractice: {
    key: 'noRecentPractice',
    title: '最近还没有练习记录',
    desc: '完成一次随堂练习后，薄弱点和错题复盘会在这里更新。',
    actionText: '开始练习',
    url: '/pages/question-bank/index'
  }
}

export function buildHomeDashboard(summary = {}) {
  const currentCourse = summary.currentCourse || null
  const currentSection = summary.currentSection || null
  const latestLearningPathTask = summary.latestLearningPathTask || null
  const latestWrongQuestionCount = Number(summary.latestWrongQuestionCount || 0)
  const recentPracticeCount = Number(summary.recentPracticeCount || summary.recentPractice?.count || 0)
  const hasProfile = isProfileReady(summary)
  const emptyStates = []

  if (!currentCourse) emptyStates.push(defaultEmptyStates.noCourse)
  if (!latestLearningPathTask) emptyStates.push(defaultEmptyStates.noLearningPath)
  if (!hasProfile) emptyStates.push(defaultEmptyStates.noProfile)
  if (latestWrongQuestionCount <= 0 && recentPracticeCount <= 0) {
    emptyStates.push(defaultEmptyStates.noRecentPractice)
  }

  return {
    emptyStates,
    primaryAction: resolvePrimaryAction(summary, emptyStates),
    learningCards: {
      currentCourse,
      currentSection,
      latestLearningPathTask,
      latestWrongQuestionCount,
      weakPointCount: Number(summary.weakPointCount || 0),
      todayLearningMinutes: Number(summary.todayLearningMinutes || 0),
      streakDays: Number(summary.streakDays || 0),
      courseProgress: Number(summary.courseProgress || currentCourse?.progress || 0)
    }
  }
}

function resolvePrimaryAction(summary, emptyStates) {
  if (summary.recommendedNextAction?.url) {
    return summary.recommendedNextAction
  }

  if (emptyStates.length) {
    return {
      text: emptyStates[0].actionText,
      url: emptyStates[0].url
    }
  }

  return {
    text: '继续学习',
    url: '/pages/course/list'
  }
}

function isProfileReady(summary) {
  if (summary.profile && summary.profile.status && !isPendingText(summary.profile.status)) {
    return true
  }

  const profileStatus = summary.currentUser?.profileStatus || ''
  return Boolean(profileStatus) && !isPendingText(profileStatus)
}

function isPendingText(value) {
  return /待|缺失|未|pending|missing/i.test(String(value || ''))
}
