const DEFAULT_API_PROXY_TARGET = 'http://127.0.0.1:9000'

export function rewriteApiProxyPath(path) {
  return path.replace(/^\/api(?=\/|$)/, '') || '/'
}

export function createApiProxyConfig(target = process.env.VITE_PROXY_TARGET || DEFAULT_API_PROXY_TARGET) {
  return {
    target,
    changeOrigin: true,
    rewrite: rewriteApiProxyPath,
  }
}
