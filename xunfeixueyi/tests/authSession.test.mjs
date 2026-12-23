import test from 'node:test'
import assert from 'node:assert/strict'

import {
  createAuthSession,
  makeLoginRedirect
} from '../src/stores/auth.js'

function createMemoryStorage(initial = {}) {
  const state = new Map(Object.entries(initial))
  return {
    getItem(key) {
      return state.get(key)
    },
    setItem(key, value) {
      state.set(key, value)
    },
    removeItem(key) {
      state.delete(key)
    },
    snapshot() {
      return Object.fromEntries(state.entries())
    }
  }
}

test('createAuthSession restores token and current user from storage', () => {
  const storage = createMemoryStorage({
    token: 'stored-token',
    currentUser: JSON.stringify({ id: 7, name: '林同学' })
  })
  const session = createAuthSession({ storage })

  assert.equal(session.state.token, 'stored-token')
  assert.deepEqual(session.state.currentUser, { id: 7, name: '林同学' })
  assert.equal(session.isAuthenticated(), true)
})

test('applyWechatLoginResult stores bound login state', () => {
  const storage = createMemoryStorage()
  const session = createAuthSession({ storage })

  session.applyWechatLoginResult({
    loginState: 'BOUND',
    token: 'new-token',
    currentUser: { id: 8, name: '周同学' }
  })

  assert.equal(session.state.token, 'new-token')
  assert.equal(storage.snapshot().token, 'new-token')
  assert.equal(session.state.bindTicket, '')
})

test('applyWechatLoginResult keeps bind ticket for unbound login', () => {
  const storage = createMemoryStorage()
  const session = createAuthSession({ storage })

  session.applyWechatLoginResult({
    loginState: 'UNBOUND',
    bindTicket: 'ticket-1'
  })

  assert.equal(session.state.token, '')
  assert.equal(session.state.bindTicket, 'ticket-1')
  assert.equal(storage.snapshot().bindTicket, 'ticket-1')
})

test('handleUnauthorized clears local session and redirects with attempted page', () => {
  const storage = createMemoryStorage({ token: 'expired' })
  const redirects = []
  const session = createAuthSession({
    storage,
    navigateTo: (url) => redirects.push(url)
  })

  session.handleUnauthorized('/pages/course/workspace?courseId=12')

  assert.equal(session.state.token, '')
  assert.deepEqual(storage.snapshot(), {})
  assert.deepEqual(redirects, [
    '/pages/login/index?redirect=%2Fpages%2Fcourse%2Fworkspace%3FcourseId%3D12'
  ])
})

test('makeLoginRedirect encodes optional redirect target', () => {
  assert.equal(
    makeLoginRedirect('/pages/path/index?stage=1'),
    '/pages/login/index?redirect=%2Fpages%2Fpath%2Findex%3Fstage%3D1'
  )
  assert.equal(makeLoginRedirect(), '/pages/login/index')
})
