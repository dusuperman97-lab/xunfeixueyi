export const appConfig = {
  appName: '讯飞学弈',
  clientSource: 'WECHAT_MINIPROGRAM',
  requestTimeout: 15000,
  staleTime: 5 * 60 * 1000,
  environments: {
    development: {
      name: 'development',
      baseUrl: 'http://localhost:9090',
      uploadUrl: 'http://localhost:9090',
      mediaUrl: 'http://localhost:9090'
    },
    test: {
      name: 'test',
      baseUrl: 'https://test-api.example.com',
      uploadUrl: 'https://test-api.example.com',
      mediaUrl: 'https://test-media.example.com'
    },
    production: {
      name: 'production',
      baseUrl: 'https://api.example.com',
      uploadUrl: 'https://api.example.com',
      mediaUrl: 'https://media.example.com'
    }
  }
}

export function getRuntimeEnv() {
  const value = typeof process !== 'undefined' && process.env ? process.env.UNI_APP_ENV : ''
  return appConfig.environments[value] || appConfig.environments.development
}

export function shouldUseMockFallback(envName = getRuntimeEnv().name, explicitFlag) {
  const enabled = explicitFlag ?? (typeof process !== 'undefined' && process.env ? process.env.UNI_APP_ENABLE_MOCK_FALLBACK : '')
  if (String(enabled).toLowerCase() === 'true') {
    return true
  }
  return envName !== 'production'
}
