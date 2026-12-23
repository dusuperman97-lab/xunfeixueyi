import { appConfig, getRuntimeEnv } from '../config/env.js'

export class AppRequestError extends Error {
  constructor(message, options = {}) {
    super(message)
    this.name = 'AppRequestError'
    this.code = options.code || 'REQUEST_ERROR'
    this.statusCode = options.statusCode || 0
    this.retryable = Boolean(options.retryable)
    this.raw = options.raw
  }
}

const SUCCESS_CODES = new Set([0, 200, '0', '200', 'SUCCESS', 'success'])
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS'])

export function joinUrl(baseUrl = '', url = '') {
  if (/^https?:\/\//.test(url)) {
    return url
  }
  return `${baseUrl.replace(/\/$/, '')}/${url.replace(/^\//, '')}`
}

export function buildRequestOptions(options) {
  const method = String(options.method || 'GET').toUpperCase()
  const header = {
    'content-type': 'application/json',
    ...(options.header || {})
  }

  if (options.token) {
    header.token = options.token
    delete header.Authorization
  }

  return {
    url: joinUrl(options.baseUrl || getRuntimeEnv().baseUrl, options.url),
    method,
    data: options.data || {},
    header,
    timeout: options.timeout || appConfig.requestTimeout
  }
}

export function shouldRetryRequest({ method = 'GET', attempt = 0, maxRetries = 1 }) {
  return SAFE_METHODS.has(String(method).toUpperCase()) && attempt < maxRetries
}

export function normalizeResponse(response) {
  const statusCode = Number(response.statusCode || 0)
  const body = response.data

  if (statusCode === 401 || statusCode === 403) {
    throw new AppRequestError('登录已失效，请重新登录', {
      code: 'UNAUTHORIZED',
      statusCode,
      retryable: false,
      raw: response
    })
  }

  if (statusCode < 200 || statusCode >= 300) {
    throw new AppRequestError(readMessage(body) || '网络请求失败', {
      code: 'HTTP_ERROR',
      statusCode,
      retryable: statusCode >= 500,
      raw: response
    })
  }

  if (body && typeof body === 'object' && 'code' in body) {
    if (SUCCESS_CODES.has(body.code)) {
      return 'data' in body ? body.data : body
    }

    throw new AppRequestError(readMessage(body) || '服务处理失败', {
      code: String(body.code || 'BUSINESS_ERROR'),
      statusCode,
      retryable: Number(body.code) >= 500,
      raw: response
    })
  }

  return body
}

export function createRequester({
  uniApi,
  getToken = () => '',
  onUnauthorized = () => {},
  baseUrl = getRuntimeEnv().baseUrl,
  maxRetries = 1
}) {
  if (!uniApi || typeof uniApi.request !== 'function') {
    throw new Error('createRequester requires a uni-compatible request API')
  }

  async function request(options, attempt = 0) {
    const requestOptions = buildRequestOptions({
      ...options,
      baseUrl,
      token: getToken()
    })

    try {
      const response = await requestByPromise(uniApi, requestOptions)
      return normalizeResponse(response)
    } catch (error) {
      if (error && error.code === 'UNAUTHORIZED') {
        onUnauthorized(options.redirectRoute)
        throw error
      }

      if (shouldRetryRequest({ method: requestOptions.method, attempt, maxRetries })) {
        return request(options, attempt + 1)
      }

      throw wrapNetworkError(error)
    }
  }

  return {
    request,
    get: (url, data, options = {}) => request({ ...options, url, data, method: 'GET' }),
    post: (url, data, options = {}) => request({ ...options, url, data, method: 'POST' }),
    put: (url, data, options = {}) => request({ ...options, url, data, method: 'PUT' }),
    delete: (url, data, options = {}) => request({ ...options, url, data, method: 'DELETE' })
  }
}

function requestByPromise(uniApi, options) {
  return new Promise((resolve, reject) => {
    uniApi.request({
      ...options,
      success: resolve,
      fail: reject
    })
  })
}

function wrapNetworkError(error) {
  if (error instanceof AppRequestError) {
    return error
  }
  return new AppRequestError(error?.message || '网络连接不可用', {
    code: 'NETWORK_ERROR',
    retryable: true,
    raw: error
  })
}

function readMessage(body) {
  if (!body) return ''
  if (typeof body === 'string') return body
  return body.msg || body.message || body.error || ''
}
