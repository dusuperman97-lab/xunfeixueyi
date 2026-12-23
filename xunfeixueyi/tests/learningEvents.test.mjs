import test from 'node:test'
import assert from 'node:assert/strict'

import {
  buildAiExplanationEvent,
  buildLearningEvent,
  buildPracticeSubmittedRefresh,
  workspaceEventTypes
} from '../src/utils/learningEvents.js'

test('workspaceEventTypes names all required mini program learning events', () => {
  assert.deepEqual(workspaceEventTypes, {
    sectionViewed: 'SECTION_VIEWED',
    sectionCompleted: 'SECTION_COMPLETED',
    resourceOpened: 'RESOURCE_OPENED',
    practiceSubmitted: 'PRACTICE_SUBMITTED',
    aiExplanationRequested: 'AI_EXPLANATION_REQUESTED',
    digitalHumanOpened: 'DIGITAL_HUMAN_OPENED'
  })
})

test('buildLearningEvent always attaches mini program client source', () => {
  assert.deepEqual(
    buildLearningEvent({
      eventType: workspaceEventTypes.aiExplanationRequested,
      courseId: 1,
      sectionId: 101,
      pageRoute: '/pages/course/workspace'
    }),
    {
      eventType: 'AI_EXPLANATION_REQUESTED',
      courseId: 1,
      sectionId: 101,
      pageRoute: '/pages/course/workspace',
      clientSource: 'WECHAT_MINIPROGRAM'
    }
  )
})

test('buildAiExplanationEvent records weak point context and tool type', () => {
  assert.deepEqual(
    buildAiExplanationEvent({
      courseId: 1,
      sectionId: 101,
      questionId: 501,
      weakKnowledgePoint: '左右极限',
      triggerSource: 'WRONG_QUESTION'
    }),
    {
      eventType: 'AI_EXPLANATION_REQUESTED',
      courseId: 1,
      sectionId: 101,
      knowledgePoint: '左右极限',
      weakKnowledgePoints: ['左右极限'],
      triggerSource: 'WRONG_QUESTION',
      payload: {
        questionId: 501,
        toolType: 'AI_ASSISTANT',
        pageRoute: '/pages/assistant/index'
      },
      clientSource: 'WECHAT_MINIPROGRAM'
    }
  )
})

test('buildPracticeSubmittedRefresh lists all context refresh targets', () => {
  assert.deepEqual(
    buildPracticeSubmittedRefresh({
      courseId: 1,
      sectionId: 101,
      weakKnowledgePoints: ['左右极限']
    }),
    {
      type: 'PRACTICE_SUBMITTED_REFRESH',
      courseId: 1,
      sectionId: 101,
      weakKnowledgePoints: ['左右极限'],
      refreshTargets: ['home', 'courseWorkspace', 'questionBank', 'assistantContext']
    }
  )
})
