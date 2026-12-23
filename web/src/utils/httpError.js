function isAbsoluteUrl(url = '') {
  return /^[a-z][a-z\d+\-.]*:\/\//i.test(url)
}

function combineUrls(baseURL = '', url = '') {
  if (!baseURL || isAbsoluteUrl(url)) return url || baseURL
  return `${baseURL.replace(/\/+$/, '')}/${url.replace(/^\/+/, '')}`
}

export function getHttpErrorStatus(error) {
  const status = Number(error?.response?.status)
  return Number.isFinite(status) ? status : 0
}

export function summarizeHttpError(error) {
  const config = error?.config || {}
  return {
    status: getHttpErrorStatus(error),
    method: String(config.method || 'GET').toUpperCase(),
    url: combineUrls(config.baseURL, config.url),
    message: error?.message || 'HTTP request failed',
  }
}
