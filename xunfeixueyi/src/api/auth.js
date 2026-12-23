import { getApiClient } from '../services/apiClient.js'

export function studentLogin({ username, password }) {
  return getApiClient().post('/common/login', {
    username,
    password,
    type: 'STUDENT'
  })
}

export function getCurrentUser() {
  return getApiClient().get('/common/currentUser').then(normalizeCurrentUser)
}

export function logoutSession() {
  return Promise.resolve()
}

function normalizeCurrentUser(user = {}) {
  return {
    ...user,
    name: user.name || user.nickname || user.username || '学生'
  }
}
