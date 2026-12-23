import http from '@/utils/http.js'

/**
 * Token 消耗统计 API（仅当前登录用户）
 * 后端基础路径：/xunfei/token-usage
 */

/** 一次性获取看板全部数据 */
export function getTokenDashboard() {
    return http.get('/xunfei/token-usage/dashboard')
}

/** 总览 */
export function getTokenSummary() {
    return http.get('/xunfei/token-usage/summary')
}

/** 按业务场景聚合 */
export function getTokenByBizType() {
    return http.get('/xunfei/token-usage/by-biz-type')
}

/** 按会话聚合 */
export function getTokenBySession() {
    return http.get('/xunfei/token-usage/by-session')
}

/** 按日期趋势 */
export function getTokenByDay(days = 7) {
    return http.get('/xunfei/token-usage/by-day', { params: { days } })
}

/** 按模型聚合 */
export function getTokenByModel() {
    return http.get('/xunfei/token-usage/by-model')
}

/** 单次业务操作明细：一次对话/一节课消耗多少 token */
export function getTokenOperations(bizType, limit = 50) {
    return http.get('/xunfei/token-usage/operations', { params: { bizType, limit } })
}

/** 查询某小节消耗的 token（sectionId 作为 bizKey） */
export function getTokenByBizKey(bizKey) {
    return http.get('/xunfei/token-usage/by-biz-key', { params: { bizKey } })
}
