import test from 'node:test'
import assert from 'node:assert/strict'

import { buildHomeDashboard } from '../src/pages/home/dashboard.js'

test('buildHomeDashboard reports documented empty states independently', () => {
  const dashboard = buildHomeDashboard({
    currentUser: {
      profileStatus: '画像待生成'
    },
    currentCourse: null,
    latestLearningPathTask: null,
    latestWrongQuestionCount: 0,
    recentPracticeCount: 0
  })

  assert.deepEqual(
    dashboard.emptyStates.map((state) => state.key),
    ['noCourse', 'noLearningPath', 'noProfile', 'noRecentPractice']
  )
  assert.equal(dashboard.primaryAction.url, '/pages/course/list')
})

test('buildHomeDashboard keeps loaded modules when only one module is empty', () => {
  const dashboard = buildHomeDashboard({
    currentUser: {
      profileStatus: '已生成画像'
    },
    currentCourse: {
      id: 1,
      title: '数学思维提升',
      progress: 68
    },
    currentSection: {
      id: 101,
      title: '左右极限'
    },
    latestLearningPathTask: null,
    latestWrongQuestionCount: 5,
    recommendedNextAction: {
      text: '继续学习',
      url: '/pages/course/workspace?courseId=1&sectionId=101'
    }
  })

  assert.deepEqual(dashboard.emptyStates.map((state) => state.key), ['noLearningPath'])
  assert.equal(dashboard.primaryAction.url, '/pages/course/workspace?courseId=1&sectionId=101')
  assert.equal(dashboard.learningCards.currentCourse.title, '数学思维提升')
})
