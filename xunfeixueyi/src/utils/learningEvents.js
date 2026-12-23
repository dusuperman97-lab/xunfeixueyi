export const workspaceEventTypes = {
  sectionViewed: 'SECTION_VIEWED',
  sectionCompleted: 'SECTION_COMPLETED',
  resourceOpened: 'RESOURCE_OPENED',
  practiceSubmitted: 'PRACTICE_SUBMITTED',
  aiExplanationRequested: 'AI_EXPLANATION_REQUESTED',
  digitalHumanOpened: 'DIGITAL_HUMAN_OPENED'
}

export function buildLearningEvent(payload) {
  return {
    ...payload,
    clientSource: 'WECHAT_MINIPROGRAM'
  }
}

export function buildAiExplanationEvent(payload = {}) {
  const knowledgePoint = payload.weakKnowledgePoint || payload.activeKnowledgePoint || payload.knowledgePoint || ''
  return buildLearningEvent({
    eventType: workspaceEventTypes.aiExplanationRequested,
    courseId: payload.courseId,
    sectionId: payload.sectionId,
    knowledgePoint,
    weakKnowledgePoints: knowledgePoint ? [knowledgePoint] : [],
    triggerSource: payload.triggerSource || 'MINIAPP_ASSISTANT',
    payload: {
      questionId: payload.questionId,
      toolType: payload.toolType || 'AI_ASSISTANT',
      pageRoute: payload.pageRoute || '/pages/assistant/index'
    }
  })
}

export function buildPracticeSubmittedRefresh(payload = {}) {
  return {
    type: 'PRACTICE_SUBMITTED_REFRESH',
    courseId: payload.courseId || '',
    sectionId: payload.sectionId || '',
    weakKnowledgePoints: payload.weakKnowledgePoints || payload.weakPoints || [],
    refreshTargets: ['home', 'courseWorkspace', 'questionBank', 'assistantContext']
  }
}
