import test from 'node:test'
import assert from 'node:assert/strict'

import {
  getCurrentUser,
  studentLogin
} from '../src/api/auth.js'
import {
  getCourses,
  getCourseWorkspace
} from '../src/api/course.js'
import {
  createMiniappAssistantTransport,
  deleteChatSession,
  recordAiExplanationEvent,
  renameChatSession
} from '../src/api/assistant.js'
import {
  askCourseDigitalHuman,
  getDigitalHumanList,
  getDigitalHumanTicket
} from '../src/api/digitalHuman.js'
import {
  generatePersonalPath,
  getLearningPath
} from '../src/api/learningPath.js'
import {
  getProfileSummary
} from '../src/api/profile.js'
import { authSession } from '../src/stores/auth.js'
import { resetApiClient } from '../src/services/apiClient.js'

function installUniMock(resolver) {
  const requests = []
  globalThis.uni = {
    request(options) {
      requests.push(options)
      const data = resolver(options, requests.length - 1)
      options.success({
        statusCode: 200,
        data: {
          code: 200,
          msg: '操作成功',
          data
        }
      })
    },
    getStorageSync() {
      return ''
    },
    setStorageSync() {},
    removeStorageSync() {}
  }
  resetApiClient()
  return requests
}

function cleanupUniMock() {
  delete globalThis.uni
  authSession.clear()
  resetApiClient()
}

test('student account login calls CommonController with STUDENT type', async () => {
  const requests = installUniMock((options) => {
    if (options.url.endsWith('/common/login')) return 'jwt-token'
    return { id: 9, username: 'stu001', nickname: '林同学', type: 'STUDENT' }
  })

  const token = await studentLogin({ username: 'stu001', password: 'secret' })
  const currentUser = await getCurrentUser()

  assert.equal(token, 'jwt-token')
  assert.match(requests[0].url, /\/common\/login$/)
  assert.deepEqual(requests[0].data, {
    username: 'stu001',
    password: 'secret',
    type: 'STUDENT'
  })
  assert.match(requests[1].url, /\/common\/currentUser$/)
  assert.equal(currentUser.name, '林同学')

  cleanupUniMock()
})

test('course APIs compose the direct course, chapter, section and workspace controllers', async () => {
  const requests = installUniMock((options) => {
    if (options.url.endsWith('/course/list')) {
      return [{ id: 10, courseName: '数学函数极限', description: '函数与极限', category: '数学' }]
    }
    if (options.url.endsWith('/course/selectById/10')) {
      return { id: 10, courseName: '数学函数极限', description: '函数与极限', progress: 32 }
    }
    if (options.url.endsWith('/chapter/listByCourseId/10')) {
      return [{ id: 20, chapterName: '函数基础', sections: [{ id: 30, sectionName: '左右极限' }] }]
    }
    if (options.url.endsWith('/section/selectById/30')) {
      return { id: 30, sectionName: '左右极限', content: '极限定义', chapterId: 20 }
    }
    if (options.url.endsWith('/learning-workspace/section/30/overview')) {
      return { progress: { mastery: 68 }, knowledgePoints: ['极限'], nextRecommendedAction: { label: '完成练习' } }
    }
    return {}
  })

  const courses = await getCourses({ fallback: false })
  const workspace = await getCourseWorkspace({ courseId: 10, sectionId: 30, fallback: false })

  assert.deepEqual(courses.list.map((course) => course.title), ['数学函数极限'])
  assert.deepEqual(requests.map((request) => request.url.replace(/^http:\/\/localhost:9090/, '')), [
    '/course/list',
    '/course/selectById/10',
    '/chapter/listByCourseId/10',
    '/section/selectById/30',
    '/learning-workspace/section/30/overview'
  ])
  assert.equal(workspace.course.title, '数学函数极限')
  assert.equal(workspace.currentSection.title, '左右极限')
  assert.equal(workspace.currentSection.mastery, 68)

  cleanupUniMock()
})

test('learning path APIs use direct xunfei learning path routes', async () => {
  const requests = installUniMock((options) => {
    if (options.url.endsWith('/xunfei/learning-path/get')) {
      return [{ id: 1, pathName: '函数补强路线', courses: [] }]
    }
    return { id: 2, pathName: '新路线', courses: [] }
  })

  const path = await getLearningPath({ fallback: false })
  const generated = await generatePersonalPath()

  assert.match(requests[0].url, /\/xunfei\/learning-path\/get$/)
  assert.equal(requests[0].data.pathType, 'personal')
  assert.match(requests[1].url, /\/xunfei\/learning-path\/generate-personal$/)
  assert.equal(path.summary.title, '函数补强路线')
  assert.equal(generated.summary.title, '新路线')

  cleanupUniMock()
})

test('assistant session mutations use direct chat controller routes', async () => {
  const requests = installUniMock(() => ({}))

  await renameChatSession('memory-1', '新标题')
  await deleteChatSession('memory-1')
  await recordAiExplanationEvent({ courseId: 10, sectionId: 30, knowledgePoint: '极限' })

  assert.equal(requests[0].method, 'PUT')
  assert.match(requests[0].url, /\/xunfei\/chat\/title$/)
  assert.deepEqual(requests[0].data, { memoryId: 'memory-1', title: '新标题' })
  assert.equal(requests[1].method, 'DELETE')
  assert.match(requests[1].url, /\/xunfei\/chat\/session$/)
  assert.deepEqual(requests[1].data, { memoryId: 'memory-1' })
  assert.match(requests[2].url, /\/learning-assistant\/events$/)
  assert.equal(requests[2].data.knowledgePoint, '极限')

  cleanupUniMock()
})

test('assistant transport sends questions to the direct spark chat controller', async () => {
  const requests = installUniMock(() => '流式文本答复')
  const transport = createMiniappAssistantTransport()

  const result = await transport.ask({ message: '讲一下极限', memoryId: 'memory-2' })

  assert.match(requests[0].url, /\/xunfei\/chat\/spark$/)
  assert.deepEqual(requests[0].data, {
    memoryId: 'memory-2',
    message: '讲一下极限'
  })
  assert.equal(result.answer, '流式文本答复')

  cleanupUniMock()
})

test('digital human APIs use direct digitalHuman and course avatar routes', async () => {
  const requests = installUniMock((options) => {
    if (options.url.endsWith('/digitalHuman/list')) {
      return [{ id: 7, name: '启智讲解员', role: '讲解员' }]
    }
    if (options.url.endsWith('/course/digital-human/avatar-ticket')) {
      return { ticket: 'ticket-1', expiresAt: 'soon' }
    }
    return { answer: '讲解内容' }
  })

  const list = await getDigitalHumanList({ fallback: false })
  const ticket = await getDigitalHumanTicket({ digitalHumanId: 7, courseId: 10, sectionId: 30 })
  const answer = await askCourseDigitalHuman({ digitalHumanId: 7, courseId: 10, sectionId: 30, question: '讲一下极限' })

  assert.match(requests[0].url, /\/digitalHuman\/list$/)
  assert.match(requests[1].url, /\/course\/digital-human\/avatar-ticket$/)
  assert.deepEqual(requests[1].data, { digitalHumanId: 7 })
  assert.match(requests[2].url, /\/course\/digital-human\/chat$/)
  assert.equal(requests[2].data.type, 'FREE_QA')
  assert.equal(list.list[0].digitalHumanId, 7)
  assert.equal(ticket.ticket, 'ticket-1')
  assert.equal(answer.answer, '讲解内容')

  cleanupUniMock()
})

test('digital human chat normalizes direct streaming text into answer shape', async () => {
  installUniMock(() => '数字人文本讲解')

  const answer = await askCourseDigitalHuman({ digitalHumanId: 7, question: '讲一下极限' })

  assert.deepEqual(answer, { answer: '数字人文本讲解' })

  cleanupUniMock()
})

test('profile summary composes current user, profile and dashboard controllers', async () => {
  authSession.persistBoundSession({ token: 'token', currentUser: { id: 9, username: 'stu001' } })
  const requests = installUniMock((options) => {
    if (options.url.endsWith('/common/currentUser')) {
      return { id: 9, username: 'stu001', nickname: '林同学', type: 'STUDENT' }
    }
    if (options.url.endsWith('/profile/get-student-profile')) {
      return { learningGoal: '补强函数', conceptClarity: 82, transferAbility: 45 }
    }
    if (options.url.endsWith('/profile/dashboard')) {
      return { statsOverview: { studyMinutes: 1260, knowledgeMastery: 46 } }
    }
    return {}
  })

  const summary = await getProfileSummary({ fallback: false })

  assert.deepEqual(requests.map((request) => request.url.replace(/^http:\/\/localhost:9090/, '')), [
    '/common/currentUser',
    '/profile/get-student-profile',
    '/profile/dashboard'
  ])
  assert.equal(summary.currentUser.name, '林同学')
  assert.equal(summary.statistics.learnedMinutes, 1260)
  assert.equal(summary.profile.suggestion, '补强函数')

  cleanupUniMock()
})
