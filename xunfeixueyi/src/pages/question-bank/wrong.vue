<template>
  <view class="xy-page xy-page--plain">
    <XyTopBar title="错题复盘" subtitle="错题按当前登录学生读取，不在客户端传 userId" />

    <view class="wrong-list">
      <view v-for="question in questions" :key="question.id" class="wrong-card xy-card">
        <view class="wrong-card__head">
          <XyStateTag :text="question.knowledgePoint" tone="coral" />
          <XyStateTag :text="question.type" tone="blue" />
        </view>
        <view class="wrong-card__title">{{ question.title }}</view>
        <view class="wrong-card__reason">错因：{{ question.wrongReason }}</view>
        <view class="wrong-card__actions">
          <button @tap="practice(question)">重练</button>
          <button @tap="askAi(question)">问 AI 讲解</button>
        </view>
      </view>
    </view>

    <XyEmptyState v-if="!questions.length" title="暂无错题" desc="完成练习后会在这里形成复盘列表。" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import XyEmptyState from '../../components/XyEmptyState.vue'
import { getWrongQuestions, normalizeWrongQuestion } from '../../api/questionBank.js'
import { navigateTo } from '../../utils/navigation.js'

const questions = ref([])

onShow(async () => {
  const result = await getWrongQuestions()
  questions.value = (result.list || result.records || []).map(normalizeWrongQuestion)
})

function practice(question) {
  navigateTo(`/pages/question-bank/practice?questionId=${question.id}`)
}

function askAi(question) {
  navigateTo(
    `/pages/assistant/index?questionId=${question.id}&knowledgePoint=${encodeURIComponent(question.knowledgePoint)}&triggerSource=WRONG_QUESTION`
  )
}
</script>

<style scoped>
.wrong-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.wrong-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
}

.wrong-card__title {
  margin-top: 16rpx;
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1.5;
}

.wrong-card__reason {
  margin-top: 12rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.45;
}

.wrong-card__actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12rpx;
  margin-top: 20rpx;
}

.wrong-card__actions button {
  min-height: 72rpx;
  border-radius: 18rpx;
  color: #ffffff;
  font-size: 24rpx;
  font-weight: 900;
  background: #ff5a5f;
}

.wrong-card__actions button:first-child {
  color: #2f6bff;
  background: #eaf1ff;
}
</style>
