const TOKEN_KEY = 'token'
const USER_KEY = 'currentUser'
const BIND_TICKET_KEY = 'bindTicket'

export function makeLoginRedirect(redirect) {
  if (!redirect) return '/pages/login/index'
  return `/pages/login/index?redirect=${encodeURIComponent(redirect)}`
}

export function createAuthSession({
  storage = createUniStorage(),
  navigateTo = defaultNavigateTo
} = {}) {
  const state = {
    token: readString(storage, TOKEN_KEY),
    currentUser: readJson(storage, USER_KEY),
    bindTicket: readString(storage, BIND_TICKET_KEY)
  }

  function persistBoundSession({ token, currentUser }) {
    state.token = token || ''
    state.currentUser = normalizeCurrentUser(currentUser)
    state.bindTicket = ''

    writeOrRemove(storage, TOKEN_KEY, state.token)
    writeOrRemove(storage, USER_KEY, state.currentUser ? JSON.stringify(state.currentUser) : '')
    writeOrRemove(storage, BIND_TICKET_KEY, '')
  }

  function applyWechatLoginResult(result = {}) {
    if (result.loginState === 'BOUND' || result.state === 'BOUND') {
      persistBoundSession({
        token: result.token,
        currentUser: result.currentUser || result.user
      })
      return 'BOUND'
    }

    if (result.loginState === 'UNBOUND' || result.bindRequired) {
      state.token = ''
      state.currentUser = null
      state.bindTicket = result.bindTicket || ''
      writeOrRemove(storage, TOKEN_KEY, '')
      writeOrRemove(storage, USER_KEY, '')
      writeOrRemove(storage, BIND_TICKET_KEY, state.bindTicket)
      return 'UNBOUND'
    }

    return 'UNKNOWN'
  }

  function clear() {
    state.token = ''
    state.currentUser = null
    state.bindTicket = ''
    writeOrRemove(storage, TOKEN_KEY, '')
    writeOrRemove(storage, USER_KEY, '')
    writeOrRemove(storage, BIND_TICKET_KEY, '')
  }

  function handleUnauthorized(redirectRoute) {
    clear()
    navigateTo(makeLoginRedirect(redirectRoute))
  }

  return {
    state,
    isAuthenticated: () => Boolean(state.token),
    applyWechatLoginResult,
    persistBoundSession,
    clear,
    handleUnauthorized
  }
}

export const authSession = createAuthSession()

function createUniStorage() {
  return {
    getItem(key) {
      if (typeof uni === 'undefined') return ''
      return uni.getStorageSync(key)
    },
    setItem(key, value) {
      if (typeof uni !== 'undefined') uni.setStorageSync(key, value)
    },
    removeItem(key) {
      if (typeof uni !== 'undefined') uni.removeStorageSync(key)
    }
  }
}

function defaultNavigateTo(url) {
  if (typeof uni === 'undefined') return
  uni.reLaunch({ url })
}

function readString(storage, key) {
  const value = storage.getItem(key)
  return typeof value === 'string' ? value : ''
}

function readJson(storage, key) {
  const value = storage.getItem(key)
  if (!value || typeof value !== 'string') return null
  try {
    return JSON.parse(value)
  } catch {
    return null
  }
}

function writeOrRemove(storage, key, value) {
  if (value) {
    storage.setItem(key, value)
  } else {
    storage.removeItem(key)
  }
}

function normalizeCurrentUser(user) {
  if (!user) return null
  return {
    ...user,
    name: user.name || user.nickname || user.username || '学生'
  }
}
