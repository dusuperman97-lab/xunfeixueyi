<template>
  <view class="xy-page xy-page--plain">
    <XyTopBar title="题库" subtitle="筛选、练习、考试恢复和错题复盘" />

    <view class="filters xy-card">
      <view class="filters__row">
        <input v-model="keyword" placeholder="搜索题目或知识点" />
      </view>
      <view class="filters__chips">
        <button
          v-for="item in courseFilters"
          :key="item.value"
          :class="{ active: activeCourse === item.value }"
          @tap="activeCourse = item.value"
        >
          {{ item.label }}
        </button>
      </view>
      <view class="filters__chips">
        <button
          v-for="item in knowledgeFilters"
          :key="item"
          :class="{ active: activeKnowledge === item }"
          @tap="activeKnowledge = item"
        >
          {{ item }}
        </button>
      </view>
      <view class="filters__chips">
        <button
          v-for="item in typeFilters"
          :key="item"
          :class="{ active: activeType === item }"
          @tap="activeType = item"
        >
          {{ item }}
        </button>
      </view>
    </view>

    <view class="bank-status">
      <view class="bank-status__item">
        <text>{{ summary.wrongQuestionCount || 0 }}</text>
        <text>错题</text>
      </view>
      <view class="bank-status__item">
        <text>{{ summary.weakPointCount || 0 }}</text>
        <text>薄弱点</text>
      </view>
      <view class="bank-status__item">
        <text>{{ summary.recentPracticeCount || 0 }}</text>
        <text>最近练习</text>
      </view>
    </view>

    <view class="entry-row">
      <button @tap="startPracticeRoute">开始练习</button>
      <button :class="{ 'entry-row__disabled': !activeExam }" @tap="resumeExam">
        {{ activeExam ? '恢复考试' : '暂无考试' }}
      </button>
      <button @tap="navigateTo('/pages/question-bank/wrong')">错题复盘</button>
    </view>

    <view class="question-list">
      <view v-for="question in filteredQuestions" :key="question.id" class="question xy-card">
        <view class="question__head">
          <XyStateTag :text="question.type" tone="blue" />
          <XyStateTag :text="question.knowledgePoint" tone="orange" />
        </view>
        <view class="question__title">{{ question.title }}</view>
        <button class="question__button" @tap="openPractice(question)">练这道题</button>
      </view>
    </view>

    <XyEmptyState
      v-if="!filteredQuestions.length"
      title="没有匹配题目"
      desc="换一个知识点，或从课程工作台进入随堂练习。"
    />

    <XyPrimaryFab @tap="navigateTo('/pages/assistant/index?triggerSource=QUESTION_BANK')" />
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import XyEmptyState from '../../components/XyEmptyState.vue'
import XyPrimaryFab from '../../components/XyPrimaryFab.vue'
import { getQuestionBankSummary } from '../../api/questionBank.js'
import { navigateTo, showToast } from '../../utils/navigation.js'
import { buildExamRecoveryRoute, normalizeActiveExamSession } from '../../utils/examSession.js'
import { filterQuestions } from '../../utils/questionFilters.js'

const activeCourse = ref('全部')
const activeKnowledge = ref('全部')
const activeType = ref('全部')
const keyword = ref('')
const summary = reactive(createEmptyQuestionSummary())
const activeExam = ref(null)

const courseFilters = computed(() => [
  { label: '全部课程', value: '全部' },
  ...uniqueBy(summary.questions || [], (question) => question.courseId)
    .filter((question) => question.courseId != null)
    .map((question) => ({
      label: question.courseTitle || question.courseName || `课程 ${question.courseId}`,
      value: question.courseId
    }))
])
const knowledgeFilters = computed(() => ['全部', ...uniqueValues((summary.questions || []).map((question) => question.knowledgePoint))])
const typeFilters = computed(() => ['全部', ...uniqueValues((summary.questions || []).map((question) => question.type))])

onShow(async () => {
  const result = await getQuestionBankSummary()
  Object.assign(summary, createEmptyQuestionSummary(), result)
  activeExam.value = normalizeActiveExamSession(result?.activeSession || result)
})

const filteredQuestions = computed(() => {
  return filterQuestions(summary.questions || [], {
    courseId: activeCourse.value,
    knowledgePoint: activeKnowledge.value,
    type: activeType.value,
    keyword: keyword.value
  })
})

function startPracticeRoute() {
  const firstQuestion = filteredQuestions.value[0] || summary.questions?.[0]
  const courseId = activeCourse.value !== '全部' ? activeCourse.value : firstQuestion?.courseId
  if (!courseId) {
    showToast('请先从课程工作台进入练习')
    return
  }
  navigateTo(`/pages/question-bank/practice?courseId=${courseId}&sectionId=${firstQuestion?.sectionId || ''}`)
}

function openPractice(question) {
  const query = [
    ['courseId', question.courseId],
    ['sectionId', question.sectionId],
    ['questionId', question.id]
  ]
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${key}=${encodeURIComponent(String(value))}`)
    .join('&')
  navigateTo(`/pages/question-bank/practice?${query}`)
}

function resumeExam() {
  if (!activeExam.value) {
    showToast('没有进行中的考试')
    return
  }
  navigateTo(buildExamRecoveryRoute(activeExam.value))
}

function createEmptyQuestionSummary() {
  return {
    weakPointCount: 0,
    wrongQuestionCount: 0,
    recentPracticeCount: 0,
    questions: [],
    activeSession: null
  }
}

function uniqueValues(values = []) {
  return Array.from(new Set(values.filter(Boolean)))
}

function uniqueBy(items = [], keyGetter) {
  const seen = new Set()
  return items.filter((item) => {
    const key = keyGetter(item)
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
}
</script>

<style scoped>
.filters__row input {
  width: 100%;
  min-height: 78rpx;
  padding: 0 22rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 26rpx;
  background: #f4f8fb;
}

.filters__chips {
  display: flex;
  gap: 12rpx;
  margin-top: 18rpx;
  overflow-x: auto;
}

.filters__chips button {
  flex: 0 0 auto;
  min-height: 58rpx;
  padding: 0 20rpx;
  border-radius: 999rpx;
  color: #5e6a72;
  font-size: 24rpx;
  font-weight: 800;
  background: #edf1f4;
}

.filters__chips button.active {
  color: #ffffff;
  background: #2f6bff;
}

.bank-status {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
  margin-top: 22rpx;
}

.bank-status__item {
  padding: 22rpx 16rpx;
  border-radius: 22rpx;
  text-align: center;
  background: #ffffff;
}

.bank-status__item text:first-child {
  display: block;
  color: #ff5a5f;
  font-size: 36rpx;
  font-weight: 900;
}

.bank-status__item text:last-child {
  display: block;
  margin-top: 6rpx;
  color: #5e6a72;
  font-size: 22rpx;
}

.entry-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12rpx;
  margin-top: 22rpx;
}

.entry-row button {
  min-height: 78rpx;
  border-radius: 20rpx;
  color: #2f6bff;
  font-size: 24rpx;
  font-weight: 900;
  background: #ffffff;
}

.entry-row__disabled {
  color: #9aa4ad !important;
  background: #eef1f4 !important;
}

.question-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 24rpx;
}

.question__head {
  display: flex;
  gap: 10rpx;
  flex-wrap: wrap;
}

.question__title {
  margin-top: 16rpx;
  color: #172026;
  font-size: 28rpx;
  font-weight: 800;
  line-height: 1.5;
}

.question__button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 64rpx;
  margin-top: 18rpx;
  padding: 0 22rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 24rpx;
  font-weight: 900;
  background: #13c2a3;
}
</style>
