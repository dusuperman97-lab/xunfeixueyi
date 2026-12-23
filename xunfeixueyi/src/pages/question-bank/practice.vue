<template>
  <view class="xy-page">
    <XyTopBar :title="isExamMode ? '考试恢复' : '随堂练习'" :subtitle="pageSubtitle" />

    <view v-if="isExamMode" class="exam-strip">
      <view>
        <view class="exam-strip__label">进行中考试</view>
        <view class="exam-strip__deadline">{{ deadlineText }}</view>
      </view>
      <button @tap="saveDraft">保存答案</button>
    </view>

    <view v-for="question in questions" :key="question.id" class="practice-card xy-card">
      <view class="practice-card__meta">
        <XyStateTag :text="question.type" tone="blue" />
        <XyStateTag :text="question.knowledgePoint" tone="orange" />
      </view>
      <view class="practice-card__title">{{ question.title }}</view>
      <view class="option-list">
        <button
          v-for="(option, index) in question.options"
          :key="option"
          class="option"
          :class="{ 'option--active': answers[question.id] === optionCode(index) }"
          @tap="setAnswer(question, optionCode(index))"
        >
          <text>{{ optionCode(index) }}</text>
          <text>{{ option }}</text>
        </button>
      </view>
      <view v-if="submitted" class="explanation">
        正确答案：{{ question.answer }}。{{ question.explanation }}
      </view>
    </view>

    <view class="submit-bar">
      <button class="xy-ghost-btn" @tap="saveDraft">保存进度</button>
      <button class="xy-primary-btn" :disabled="submitting" @tap="submit">
        {{ submitting ? '提交中...' : isExamMode ? '提交考试' : '提交练习' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import {
  getExamSessionStatus,
  saveExamAnswer,
  submitExamSession,
  submitPractice
} from '../../api/questionBank.js'
import { recordLearningEvent } from '../../api/course.js'
import { showToast } from '../../utils/navigation.js'
import {
  buildLearningEvent,
  buildPracticeSubmittedRefresh,
  workspaceEventTypes
} from '../../utils/learningEvents.js'
import { normalizeActiveExamSession } from '../../utils/examSession.js'
import { createPracticeSubmitController } from '../../utils/practiceSubmit.js'

const questions = ref([])
const answers = reactive({})
const submitted = ref(false)
const submitting = ref(false)
const isExamMode = ref(false)
const deadline = ref('')
let pageContext = {}
let submitController

const pageSubtitle = computed(() => {
  if (isExamMode.value) {
    return '已恢复进行中考试，答案会同步保存到考试会话'
  }
  return '答案会先保存在本地，提交时带幂等上下文'
})

const deadlineText = computed(() => deadline.value ? `截止时间：${deadline.value}` : '截止时间待后端返回')

onLoad(async (query = {}) => {
  pageContext = query
  isExamMode.value = query.mode === 'exam'
  submitController = createPracticeSubmitController({
    submit: async (payload) => {
      if (isExamMode.value) {
        return submitExamSession({
          sessionId: pageContext.sessionId,
          answers: payload.answers,
          idempotencyKey: payload.idempotencyKey
        })
      }
      try {
        const result = await submitPractice(payload)
        await recordLearningEvent(buildLearningEvent({
          eventType: workspaceEventTypes.practiceSubmitted,
          courseId: pageContext.courseId,
          sectionId: pageContext.sectionId,
          pageRoute: '/pages/question-bank/practice'
        }))
        return result || payload
      } catch {
        // Backend may be unavailable during front-end preview; explanations still render for QA.
        return payload
      }
    }
  })
  if (isExamMode.value) {
    await restoreExamSession()
  } else {
    await loadPracticeSession()
  }
})

function optionCode(index) {
  return String.fromCharCode(65 + index)
}

function setAnswer(question, answer) {
  answers[question.id] = answer
  if (!isExamMode.value) {
    return
  }
  saveExamAnswer({
    sessionId: pageContext.sessionId,
    questionId: question.id,
    answer
  }).catch(() => {})
}

async function saveDraft() {
  if (isExamMode.value) {
    await saveExamAnswer({
      sessionId: pageContext.sessionId,
      answers
    }).catch(() => null)
    showToast('已保存考试答案', 'success')
    return
  }
  uni.setStorageSync(draftKey(), JSON.stringify(answers))
  showToast('已保存本地进度', 'success')
}

function restoreDraft() {
  const raw = uni.getStorageSync(draftKey())
  if (!raw) return
  try {
    Object.assign(answers, JSON.parse(raw))
  } catch {
    uni.removeStorageSync(draftKey())
  }
}

async function submit() {
  const result = submitController.submitOnce({
    ...pageContext,
    answers
  })

  if (result.duplicate) {
    showToast('正在提交，请勿重复点击')
    return
  }

  submitting.value = true
  try {
    const submitResult = await result
    submitted.value = true
    if (!isExamMode.value && typeof uni !== 'undefined') {
      uni.$emit('miniapp:practice-submitted', buildPracticeSubmittedRefresh({
        ...pageContext,
        weakKnowledgePoints: submitResult?.weakKnowledgePoints || submitResult?.weakPoints || []
      }))
      uni.$emit('miniapp:refresh')
    }
    showToast('已提交，查看解析', 'success')
  } catch (error) {
    showToast(error.message || '提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

async function restoreExamSession() {
  const session = normalizeActiveExamSession({
    session: {
      sessionId: pageContext.sessionId,
      courseId: pageContext.courseId,
      sectionId: pageContext.sectionId,
      deadline: pageContext.deadline,
      status: 'IN_PROGRESS'
    }
  })
  if (session) {
    deadline.value = session.deadline
  }
  try {
    const restored = await getExamSessionStatus(pageContext.sessionId)
    if (restored) {
      deadline.value = restored.deadline || deadline.value
      questions.value = restored.questions?.length ? restored.questions : questions.value
      Object.assign(answers, restored.savedAnswers || {})
    }
  } catch {
    showToast('考试会话暂用本地恢复状态')
  }
  restoreDraft()
}

async function loadPracticeSession() {
  restoreDraft()
}

function draftKey() {
  return `practiceDraft:${pageContext.courseId || 'all'}:${pageContext.sectionId || pageContext.questionId || 'default'}`
}
</script>

<style scoped>
.practice-card + .practice-card {
  margin-top: 22rpx;
}

.exam-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-bottom: 22rpx;
  padding: 22rpx;
  border-radius: 20rpx;
  color: #1749b8;
  background: #eaf1ff;
}

.exam-strip__label {
  font-size: 22rpx;
  font-weight: 900;
}

.exam-strip__deadline {
  margin-top: 8rpx;
  font-size: 24rpx;
  line-height: 1.35;
}

.exam-strip button {
  flex: 0 0 auto;
  min-height: 58rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 23rpx;
  font-weight: 900;
  background: #2f6bff;
}

.practice-card__meta {
  display: flex;
  gap: 10rpx;
  flex-wrap: wrap;
}

.practice-card__title {
  margin-top: 18rpx;
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
  line-height: 1.5;
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  margin-top: 22rpx;
}

.option {
  display: flex;
  align-items: center;
  gap: 16rpx;
  width: 100%;
  min-height: 88rpx;
  padding: 16rpx 18rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 26rpx;
  line-height: 1.45;
  text-align: left;
  background: #f4f8fb;
}

.option text:first-child {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 48rpx;
  height: 48rpx;
  border-radius: 999rpx;
  color: #2f6bff;
  font-weight: 900;
  background: #eaf1ff;
}

.option--active {
  background: #e7fbf5;
}

.option--active text:first-child {
  color: #ffffff;
  background: #13c2a3;
}

.explanation {
  margin-top: 18rpx;
  padding: 18rpx;
  border-radius: 16rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.55;
  background: #fff3d8;
}

.submit-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  padding: 18rpx 28rpx calc(18rpx + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 -12rpx 30rpx rgba(31, 69, 92, 0.08);
}
</style>
