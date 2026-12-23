<template>
  <view class="digital-detail">
    <view class="digital-stage">
        <view class="digital-stage__avatar">{{ humanName.slice(0, 1) }}</view>
        <view class="digital-stage__name">{{ humanName }}</view>
      <view class="digital-stage__desc">{{ stageDesc }}</view>
    </view>

    <view class="xy-page digital-content">
      <view class="ticket-card xy-card">
        <view class="ticket-card__title">移动播放能力</view>
        <view class="ticket-card__desc">{{ ticketState.available ? '已获取短期播放票据，可尝试移动端播放。' : ticketState.unavailableReason }}</view>
        <view class="ticket-card__meta">模式：{{ ticketState.mode }}</view>
        <button v-if="ticketState.playbackUrl" class="xy-ghost-btn" @tap="openPlayback">打开播放</button>
      </view>

      <view class="answer xy-card">
        <view class="answer__title">讲解内容</view>
        <view class="answer__body">{{ answer }}</view>
      </view>

      <view class="question-box xy-card">
        <textarea v-model="question" auto-height maxlength="300" placeholder="输入想让数字人讲解的问题" />
        <button class="xy-primary-btn" :disabled="loading" @tap="ask">
          {{ loading ? '讲解中...' : '开始讲解' }}
        </button>
        <button class="xy-ghost-btn" @tap="openAiFallback">用 AI 文本兜底</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { askCourseDigitalHuman, getDigitalHumanTicket } from '../../api/digitalHuman.js'
import { normalizeDigitalHumanTicket } from '../../utils/digitalHumanTicket.js'
import { navigateTo, showToast } from '../../utils/navigation.js'

const humanName = ref('启智讲解员')
const digitalHumanId = ref('dh-1')
const courseId = ref('')
const sectionId = ref('')
const question = ref('请用三步讲清楚当前小节的关键知识点')
const answer = ref('数字人会优先使用课程上下文回答；如果形象播放不可用，仍保留文本讲解和音频兜底入口。')
const loading = ref(false)
const ticketState = reactive(normalizeDigitalHumanTicket(null))

const stageDesc = computed(() => {
  if (ticketState.available) {
    return '已获取服务端短期票据；播放失败时仍保留文本讲解。'
  }
  return '当前使用静态头像 + 文本讲解兜底。短期票据可用后会启用音频或形象播放。'
})

onLoad(async (query = {}) => {
  digitalHumanId.value = query.digitalHumanId || query.id || 'dh-1'
  courseId.value = query.courseId || ''
  sectionId.value = query.sectionId || ''
  await loadTicket()
})

async function loadTicket() {
  try {
    Object.assign(ticketState, normalizeDigitalHumanTicket(await getDigitalHumanTicket({
      digitalHumanId: digitalHumanId.value,
      courseId: courseId.value,
      sectionId: sectionId.value
    })))
  } catch {
    Object.assign(ticketState, normalizeDigitalHumanTicket(null))
  }
}

async function ask() {
  if (!question.value.trim()) {
    showToast('请输入问题')
    return
  }
  loading.value = true
  try {
    const result = await askCourseDigitalHuman({
      digitalHumanId: digitalHumanId.value,
      courseId: courseId.value,
      sectionId: sectionId.value,
      chatType: courseId.value ? 'COURSE_CONTEXT' : 'GENERAL',
      question: question.value
    })
    answer.value = result.answer || result.content || answer.value
  } catch {
    answer.value = `文本兜底：先确认问题“${question.value}”对应的课程和知识点，再用概念、例题、错因三个层次讲解。`
  } finally {
    loading.value = false
  }
}

function openAiFallback() {
  navigateTo(`/pages/assistant/index?courseId=${courseId.value}&sectionId=${sectionId.value}&triggerSource=DIGITAL_HUMAN_FALLBACK`)
}

function openPlayback() {
  if (!ticketState.playbackUrl) {
    showToast('播放地址暂不可用')
    return
  }
  navigateTo(`/pages/assistant/index?courseId=${courseId.value}&sectionId=${sectionId.value}&triggerSource=DIGITAL_HUMAN_PLAYBACK_FALLBACK`)
}
</script>

<style scoped>
.digital-detail {
  min-height: 100vh;
  background: #f6faf8;
}

.digital-stage {
  padding: 38rpx 28rpx 42rpx;
  color: #ffffff;
  text-align: center;
  background: linear-gradient(135deg, #2f6bff 0%, #13c2a3 100%);
}

.digital-stage__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 156rpx;
  height: 156rpx;
  margin: 0 auto;
  border-radius: 50%;
  font-size: 58rpx;
  font-weight: 900;
  background: rgba(255, 255, 255, 0.22);
}

.digital-stage__name {
  margin-top: 22rpx;
  font-size: 36rpx;
  font-weight: 900;
}

.digital-stage__desc {
  max-width: 620rpx;
  margin: 12rpx auto 0;
  font-size: 24rpx;
  line-height: 1.5;
  opacity: 0.88;
}

.digital-content {
  min-height: auto;
}

.ticket-card {
  margin-bottom: 24rpx;
}

.ticket-card__title {
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
}

.ticket-card__desc {
  margin-top: 10rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.5;
}

.ticket-card__meta {
  margin: 12rpx 0;
  color: #2f6bff;
  font-size: 23rpx;
  font-weight: 900;
}

.answer__title {
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
}

.answer__body {
  margin-top: 14rpx;
  color: #5e6a72;
  font-size: 26rpx;
  line-height: 1.65;
}

.question-box {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 24rpx;
}

.question-box textarea {
  width: 100%;
  min-height: 128rpx;
  padding: 20rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 26rpx;
  line-height: 1.45;
  background: #f4f8fb;
}
</style>
