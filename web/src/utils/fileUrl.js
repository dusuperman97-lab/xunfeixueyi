/**
 * 将头像/文件相对路径解析为当前环境可访问的完整 URL。
 *
 * 背景：后端上传接口会同时返回绝对 url（供富文本等服务端消费场景使用）
 * 与相对 path（/file/xxx.jpg，供前端展示使用）。数据库只存相对路径，
 * 展示时由本函数按当前前端环境拼前缀，从而与 host / 端口 / 协议解耦。
 *
 * - 已是绝对地址（老数据、外链、编辑器图片）：原样返回，向后兼容
 * - 相对路径：dev 拼 VITE_APP_API_URL(http://127.0.0.1:9000)，prod 走 /api 同源
 */
export function resolveFileUrl(path) {
  if (!path) return ''
  // 已是绝对地址（http/https/协议相对/blob/data）：原样返回
  if (/^https?:\/\//i.test(path) || path.startsWith('//') || path.startsWith('blob:') || path.startsWith('data:')) {
    return path
  }
  const base = import.meta.env.VITE_APP_API_URL || ''
  return path.startsWith('/') ? base + path : base + '/' + path
}

/**
 * 从任意形态的 URL（绝对 / 相对 / 老数据）中提取用于入库的相对路径 /file/xxx。
 * 老数据形如 http://localhost:9000/file/xxx.jpg → /file/xxx.jpg
 */
export function toRawFilePath(url) {
  if (!url) return url
  const idx = url.indexOf('/file/')
  return idx !== -1 ? url.slice(idx) : url
}

export default resolveFileUrl
