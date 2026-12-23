export function normalizeAssistantSessions(response = {}) {
  const list = Array.isArray(response)
    ? response
    : response.list || response.records || response.sessions || []

  return list.map((item) => {
    const memoryId = item.memoryId || item.id || item.sessionId
    return {
      ...item,
      id: item.id || memoryId,
      memoryId,
      title: item.title || item.name || '未命名对话',
      updatedAt: item.updatedAt || item.updateTime || item.lastMessageTime || ''
    }
  })
}

export function normalizeAssistantMessages(response = {}) {
  const list = Array.isArray(response)
    ? response
    : response.list || response.records || response.messages || []

  return list.map((item, index) => ({
    id: item.id || `${item.role || 'message'}-${index}`,
    role: normalizeRole(item.role || item.sender),
    content: item.content || item.message || item.answer || ''
  }))
}

export function applyConversationRename(sessions = [], memoryId, title) {
  return sessions.map((session) => {
    if (session.memoryId !== memoryId && session.id !== memoryId) {
      return session
    }
    return {
      ...session,
      title
    }
  })
}

export function applyConversationDelete(sessions = [], memoryId) {
  return sessions.filter((session) => session.memoryId !== memoryId && session.id !== memoryId)
}

function normalizeRole(role) {
  const value = String(role || '').toLowerCase()
  if (value === 'user' || value === 'student') return 'user'
  return 'assistant'
}
