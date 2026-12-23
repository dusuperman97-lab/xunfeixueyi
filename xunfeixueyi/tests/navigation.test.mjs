import test from 'node:test'
import assert from 'node:assert/strict'

import {
  chooseLoginNavigation,
  isTabRoute,
  moduleEntries,
  primaryAction,
  tabBarItems
} from '../src/config/navigation.js'

test('tabBar keeps no more than five primary entries', () => {
  assert.equal(tabBarItems.length, 5)
  assert.deepEqual(
    tabBarItems.map((item) => item.text),
    ['首页', '课程', '路径', '题库', '我的']
  )
})

test('first-phase modules remain reachable from shortcut entries', () => {
  const routeByKey = new Map(moduleEntries.map((item) => [item.key, item.url]))

  for (const key of ['course', 'path', 'questionBank', 'assistant', 'digitalHuman', 'profile']) {
    assert.equal(typeof routeByKey.get(key), 'string')
    assert.equal(routeByKey.get(key).startsWith('/pages/'), true)
  }
})

test('primary action chooses ask AI while continue learning remains secondary', () => {
  assert.equal(primaryAction.key, 'assistant')
  assert.equal(primaryAction.text, '问 AI')
  assert.equal(moduleEntries.some((item) => item.key === 'continueLearning'), true)
})

test('isTabRoute recognizes all tab bar root pages', () => {
  assert.equal(isTabRoute('/pages/course/list'), true)
  assert.equal(isTabRoute('/pages/path/index'), true)
  assert.equal(isTabRoute('/pages/course/workspace?courseId=1'), false)
})

test('chooseLoginNavigation uses switchTab for tab routes and redirectTo for ordinary pages', () => {
  assert.deepEqual(chooseLoginNavigation('/pages/question-bank/index'), {
    method: 'switchTab',
    url: '/pages/question-bank/index'
  })
  assert.deepEqual(chooseLoginNavigation('/pages/course/workspace?courseId=1'), {
    method: 'redirectTo',
    url: '/pages/course/workspace?courseId=1'
  })
})
