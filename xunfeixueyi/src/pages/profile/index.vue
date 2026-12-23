<template>
  <view class="xy-page">
    <XyTopBar title="我的" subtitle="学生身份、画像、学习统计和账号设置" />

    <view class="profile-card xy-card">
      <view class="profile-card__avatar">{{ summary.currentUser?.name?.slice(0, 1) || '学' }}</view>
      <view class="profile-card__body">
        <view class="profile-card__name">{{ summary.currentUser?.name || '学生' }}</view>
        <view class="profile-card__meta">
          {{ summary.currentUser?.grade || '未设置年级' }} · {{ summary.currentUser?.studentNo || '未绑定学号' }}
        </view>
        <view class="profile-card__tags">
          <XyStateTag :text="summary.currentUser?.bindStatus || '绑定状态待确认'" tone="green" />
          <XyStateTag :text="summary.currentUser?.profileStatus || '画像待生成'" tone="blue" />
        </view>
      </view>
    </view>

    <view v-if="showProfileGuide" class="guide-card xy-card">
      <view>
        <view class="guide-card__title">完善学习画像</view>
        <view class="guide-card__desc">画像会影响首页建议、学习路径和 AI 上下文。先查看当前画像状态，再决定是否补充。</view>
      </view>
      <view class="guide-card__actions">
        <button @tap="navigateTo('/pages/path/index')">生成路径</button>
        <button @tap="dismissGuide">稍后</button>
      </view>
    </view>

    <view class="stat-grid">
      <view class="stat-grid__item">
        <text>{{ summary.statistics?.learnedMinutes || 0 }}</text>
        <text>学习分钟</text>
      </view>
      <view class="stat-grid__item">
        <text>{{ summary.statistics?.completedSections || 0 }}</text>
        <text>完成小节</text>
      </view>
      <view class="stat-grid__item">
        <text>{{ summary.statistics?.wrongQuestions || 0 }}</text>
        <text>错题</text>
      </view>
      <view class="stat-grid__item">
        <text>{{ summary.statistics?.masteredKnowledgePoints || 0 }}</text>
        <text>掌握点</text>
      </view>
    </view>

    <view class="xy-section">
      <view class="xy-section-title">学习画像</view>
      <view class="portrait xy-card">
        <view class="portrait__desc">{{ summary.profile?.suggestion }}</view>
        <view class="portrait__tags">
          <XyStateTag v-for="item in summary.profile?.strengths || []" :key="item" :text="item" tone="green" />
          <XyStateTag v-for="item in summary.profile?.weaknesses || []" :key="item" :text="item" tone="coral" />
        </view>
      </view>
    </view>

    <view class="menu xy-card">
      <button @tap="navigateTo('/pages/profile/settings')">账号设置</button>
      <button @tap="navigateTo('/pages/path/index')">学习路径</button>
      <button @tap="navigateTo('/pages/question-bank/wrong')">错题记录</button>
      <button class="menu__logout" @tap="logout">退出登录</button>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import { getProfileSummary } from '../../api/profile.js'
import { authSession } from '../../stores/auth.js'
import { navigateTo } from '../../utils/navigation.js'
import { createProfileGuidanceController, shouldShowProfileGuidance } from '../../utils/profileGuidance.js'

const summary = reactive(createEmptyProfileSummary())
const guidanceController = createProfileGuidanceController()
const guideDismissed = ref(guidanceController.isDismissed())
const showProfileGuide = computed(() => shouldShowProfileGuidance(summary, guideDismissed.value))

onShow(async () => {
  Object.assign(summary, createEmptyProfileSummary(), await getProfileSummary())
})

function createEmptyProfileSummary() {
  return {
    currentUser: {},
    statistics: {
      learnedMinutes: 0,
      completedSections: 0,
      wrongQuestions: 0,
      masteredKnowledgePoints: 0
    },
    profile: {
      suggestion: '暂无画像建议',
      strengths: [],
      weaknesses: []
    },
    bindStatus: '',
    profileStatus: ''
  }
}

function dismissGuide() {
  guidanceController.dismiss()
  guideDismissed.value = true
}

function logout() {
  uni.showModal({
    title: '退出登录',
    content: '退出只会清除本地 token，不会解绑微信账号。',
    success: (res) => {
      if (!res.confirm) return
      authSession.clear()
      uni.reLaunch({ url: '/pages/login/index' })
    }
  })
}
</script>

<style scoped>
.profile-card {
  display: grid;
  grid-template-columns: 116rpx minmax(0, 1fr);
  gap: 22rpx;
  align-items: center;
}

.profile-card__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 116rpx;
  height: 116rpx;
  border-radius: 34rpx;
  color: #ffffff;
  font-size: 44rpx;
  font-weight: 900;
  background: linear-gradient(135deg, #13c2a3 0%, #2f6bff 100%);
}

.profile-card__name {
  color: #172026;
  font-size: 34rpx;
  font-weight: 900;
}

.profile-card__meta {
  margin-top: 8rpx;
  color: #5e6a72;
  font-size: 24rpx;
}

.profile-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 12rpx;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
  margin-top: 24rpx;
}

.guide-card {
  display: flex;
  justify-content: space-between;
  gap: 18rpx;
  margin-top: 24rpx;
  background: #fff8e8;
}

.guide-card__title {
  color: #9a6200;
  font-size: 28rpx;
  font-weight: 900;
}

.guide-card__desc {
  margin-top: 8rpx;
  color: #7a5d25;
  font-size: 23rpx;
  line-height: 1.45;
}

.guide-card__actions {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  flex: 0 0 136rpx;
}

.guide-card__actions button {
  min-height: 56rpx;
  border-radius: 16rpx;
  color: #ffffff;
  font-size: 22rpx;
  font-weight: 900;
  background: #ffb020;
}

.guide-card__actions button:last-child {
  color: #9a6200;
  background: #fff0c9;
}

.stat-grid__item {
  padding: 24rpx;
  border-radius: 22rpx;
  background: #ffffff;
}

.stat-grid__item text:first-child {
  display: block;
  color: #172026;
  font-size: 36rpx;
  font-weight: 900;
}

.stat-grid__item text:last-child {
  display: block;
  margin-top: 6rpx;
  color: #5e6a72;
  font-size: 22rpx;
}

.portrait {
  margin-top: 18rpx;
}

.portrait__desc {
  color: #5e6a72;
  font-size: 26rpx;
  line-height: 1.55;
}

.portrait__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 18rpx;
}

.menu {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  margin-top: 28rpx;
}

.menu button {
  width: 100%;
  min-height: 78rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 26rpx;
  font-weight: 800;
  text-align: left;
  background: #f4f8fb;
}

.menu__logout {
  color: #ff5a5f !important;
}
</style>
