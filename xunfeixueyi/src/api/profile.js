import { getApiClient } from '../services/apiClient.js'
import { shouldUseMockFallback } from '../config/env.js'
import { mockProfileSummary } from '../mock/learningData.js'

export async function getProfileSummary({ fallback = shouldUseMockFallback() } = {}) {
  try {
    const currentUser = await getApiClient().get('/common/currentUser')
    const profile = await getApiClient().get('/profile/get-student-profile')
    const dashboard = await getApiClient().get('/profile/dashboard')
    return normalizeProfileSummary({
      currentUser,
      profile,
      rawProfile: profile,
      dashboard
    })
  } catch (error) {
    if (!fallback || error.code === 'UNAUTHORIZED') {
      throw error
    }
    return normalizeProfileSummary(mockProfileSummary)
  }
}

export function normalizeProfileSummary(result = {}) {
  const profile = normalizeProfile(result.profile || {}, result.rawProfile)
  const bindStatus = result.bindStatus || result.bindingStatus || result.currentUser?.bindStatus || 'UNBOUND'
  const profileStatus = result.profileStatus || result.currentUser?.profileStatus || (result.profile ? 'READY' : 'MISSING')
  return {
    ...result,
    bindStatus,
    profileStatus,
    currentUser: normalizeCurrentUser(result.currentUser || {}, result.profile || {}, bindStatus, profileStatus),
    statistics: normalizeStatistics(result.statistics, result.dashboard, result.profile),
    profile
  }
}

function normalizeCurrentUser(user = {}, rawProfile = {}, bindStatus, profileStatus) {
  return {
    ...user,
    name: user.name || user.nickname || rawProfile.nickname || user.username || rawProfile.username || '学生',
    grade: user.grade || rawProfile.grade || '',
    studentNo: user.studentNo || user.studentNumber || user.username || rawProfile.username || user.id || '',
    bindStatus,
    profileStatus
  }
}

function normalizeStatistics(statistics = {}, dashboard = {}, rawProfile = {}) {
  const overview = dashboard?.statsOverview || {}
  return {
    learnedMinutes: Number(statistics.learnedMinutes ?? statistics.studyMinutes ?? overview.studyMinutes ?? rawProfile.avgDailyStudyMinutes ?? 0),
    completedSections: Number(statistics.completedSections ?? 0),
    wrongQuestions: Number(statistics.wrongQuestions ?? statistics.wrongQuestionCount ?? rawProfile.highFrequencyErrorCount ?? 0),
    masteredKnowledgePoints: Number(statistics.masteredKnowledgePoints ?? statistics.knowledgeMastery ?? overview.knowledgeMastery ?? 0)
  }
}

function normalizeProfile(profile = {}, rawProfile = {}) {
  const source = Object.keys(profile || {}).length ? profile : (rawProfile || {})
  return {
    ...source,
    suggestion: source.suggestion || source.cognitiveStyleSummary || source.learningGoal || source.interestSummary || '暂无画像建议',
    strengths: normalizeStringList(source.strengths || source.strongPoints || inferStrengths(source)),
    weaknesses: normalizeStringList(source.weaknesses || source.weaknessPoints || inferWeaknesses(source))
  }
}

function normalizeStringList(value) {
  if (Array.isArray(value)) {
    return value.map(String).filter(Boolean)
  }
  if (!value) return []
  if (typeof value !== 'string') return [String(value)]
  try {
    const parsed = JSON.parse(value)
    if (Array.isArray(parsed)) {
      return parsed.map((item) => typeof item === 'string' ? item : item.name || item.title || JSON.stringify(item)).filter(Boolean)
    }
  } catch {
    // fall through to delimiter splitting
  }
  return value.split(/[,，;；、\n]/).map((item) => item.trim()).filter(Boolean)
}

function inferStrengths(profile = {}) {
  return [
    ['概念清晰', profile.conceptClarity],
    ['记忆稳固', profile.memoryStability],
    ['迁移能力', profile.transferAbility],
    ['结构完整', profile.structuralIntegrity],
    ['知识深度', profile.knowledgeDepth]
  ].filter(([, score]) => Number(score) >= 80).map(([label]) => label)
}

function inferWeaknesses(profile = {}) {
  return [
    ['概念清晰度待提升', profile.conceptClarity],
    ['记忆稳固性待提升', profile.memoryStability],
    ['迁移能力待提升', profile.transferAbility],
    ['结构完整性待提升', profile.structuralIntegrity],
    ['知识深度待提升', profile.knowledgeDepth]
  ].filter(([, score]) => score != null && Number(score) < 60).map(([label]) => label)
}
