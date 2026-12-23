import { createRequester } from './request.js'
import { getRuntimeEnv } from '../config/env.js'
import { authSession } from '../stores/auth.js'

let client

export function getApiClient() {
  if (client) {
    return client
  }

  client = createRequester({
    uniApi: getUniApi(),
    baseUrl: getRuntimeEnv().baseUrl,
    getToken: () => authSession.state.token,
    onUnauthorized: (redirectRoute) => authSession.handleUnauthorized(redirectRoute)
  })

  return client
}

export function resetApiClient() {
  client = null
}

function getUniApi() {
  if (typeof uni !== 'undefined') {
    return uni
  }

  return {
    request() {
      throw new Error('uni request API is unavailable')
    }
  }
}
