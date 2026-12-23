<template>
  <view class="xy-page home-page">
    <view class="home-top">
      <view>
        <view class="home-top__hello">你好，{{ summary.currentUser?.name || '同学' }}</view>
        <view class="home-top__desc">{{ loading ? '正在同步学习状态' : '今天从一个明确动作开始' }}</view>
      </view>
      <button class="home-top__ai" @tap="openAssistant">问 AI</button>
    </view>

    <view v-if="stale" class="state-strip state-strip--blue">
      学习数据可能已过期，正在刷新关键模块。
    </view>
    <view v-if="loadError" class="state-strip state-strip--coral">
      <text>{{ loadError }}</text>
      <button @tap="loadSummary">重试</button>
    </view>
    <view
      v-for="failure in summary.partialFailures || []"
      :key="`${failure.module || 'module'}-${failure.message}`"
      class="state-strip state-strip--yellow"
    >
      {{ failure.message }}
    </view>

    <view class="learning-card">
      <view class="learning-card__meta">今日学习</view>
      <view class="learning-card__title">
        {{ dashboard.learningCards.currentSection?.title || '选择一门课程开始学习' }}
      </view>
      <view class="learning-card__course">
        {{ dashboard.learningCards.currentCourse?.title || '暂无最近课程' }}
      </view>
      <view class="learning-card__stats">
        <view>
          <text>{{ dashboard.learningCards.todayLearningMinutes }}</text>
          <text>分钟</text>
        </view>
        <view>
          <text>{{ dashboard.learningCards.courseProgress }}</text>
          <text>进度%</text>
        </view>
        <view>
          <text>{{ dashboard.learningCards.weakPointCount }}</text>
          <text>薄弱点</text>
        </view>
      </view>
      <button class="learning-card__button" :disabled="loading" @tap="navigateTo(dashboard.primaryAction.url)">
        {{ loading ? '加载中' : dashboard.primaryAction.text || '继续学习' }}
      </button>
    </view>

    <view class="shortcut-grid">
      <button
        v-for="item in homeEntries"
        :key="item.key"
        class="shortcut-grid__item"
        @tap="openEntry(item)"
      >
        <view class="shortcut-grid__icon" :class="`shortcut-grid__icon--${item.tone || 'blue'}`">
          {{ item.icon }}
        </view>
        <text>{{ item.text }}</text>
      </button>
    </view>

    <view v-if="dashboard.emptyStates.length" class="xy-section">
      <view class="xy-section-head">
        <view class="xy-section-title">待补齐</view>
      </view>
      <view class="empty-flow">
        <XyEmptyState
          v-for="state in dashboard.emptyStates"
          :key="state.key"
          :title="state.title"
          :desc="state.desc"
          :action-text="state.actionText"
          @action="navigateTo(state.url)"
        />
      </view>
    </view>

    <view v-if="recentCourses.length" class="xy-section">
      <view class="xy-section-head">
        <view class="xy-section-title">最近课程</view>
        <button class="xy-link" @tap="navigateTo('/pages/course/list')">全部课程</button>
      </view>
      <view class="recent-course-list">
        <XyCourseCard
          v-for="course in recentCourses"
          :key="course.id"
          :course="course"
          @open="openCourse"
          @continue="openCourse"
        />
      </view>
    </view>

    <view class="xy-section two-column-flow">
      <button class="task-card xy-card" @tap="openPathTask">
        <view class="task-card__label">路径任务</view>
        <view class="task-card__title">
          {{ summary.latestLearningPathTask?.courseTitle || '生成个人学习路径' }}
        </view>
        <view class="task-card__desc">
          {{ summary.latestLearningPathTask?.rationale || '根据画像、课程进度和错题生成下一步任务。' }}
        </view>
      </button>
      <button class="task-card xy-card task-card--coral" @tap="navigateTo('/pages/question-bank/wrong')">
        <view class="task-card__label">错题复盘</view>
        <view class="task-card__title">{{ dashboard.learningCards.latestWrongQuestionCount }} 道待复盘</view>
        <view class="task-card__desc">优先处理薄弱知识点，再回到课程工作台。</view>
      </button>
    </view>

    <view v-if="summary.recommendedResources?.length" class="xy-section">
      <view class="xy-section-head">
        <view class="xy-section-title">推荐资源</view>
      </view>
      <button
        v-for="resource in summary.recommendedResources"
        :key="resource.id"
        class="resource-card xy-card"
        @tap="navigateTo(resource.url)"
      >
        <view class="resource-card__title">{{ resource.title }}</view>
        <view class="resource-card__desc">{{ resource.desc }}</view>
      </button>
    </view>

    <XyPrimaryFab @tap="openAssistant" />
  </view>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyCourseCard from '../../components/XyCourseCard.vue'
import XyEmptyState from '../../components/XyEmptyState.vue'
import XyPrimaryFab from '../../components/XyPrimaryFab.vue'
import { getHomeSummary } from '../../api/home.js'
import { moduleEntries } from '../../config/navigation.js'
import { navigateTo } from '../../utils/navigation.js'
import { buildHomeDashboard } from './dashboard.js'

const summary = reactive(createEmptyHomeSummary())
const loading = ref(false)
const loadError = ref('')
const stale = ref(false)

const dashboard = computed(() => buildHomeDashboard(summary))
const recentCourses = computed(() => summary.recentCourses || (summary.currentCourse ? [summary.currentCourse] : []))
const homeEntries = computed(() => moduleEntries.map(resolveEntry))

onShow(loadSummary)
onMounted(() => {
  if (typeof uni !== 'undefined') {
    uni.$on('miniapp:refresh', handleStaleRefresh)
  }
})
onUnmounted(() => {
  if (typeof uni !== 'undefined') {
    uni.$off('miniapp:refresh', handleStaleRefresh)
  }
})

async function loadSummary() {
  loading.value = true
  loadError.value = ''
  try {
    Object.assign(summary, createEmptyHomeSummary(), await getHomeSummary())
  } catch (error) {
    loadError.value = error.message || '首页学习概览加载失败'
  } finally {
    loading.value = false
    stale.value = false
  }
}

function handleStaleRefresh() {
  stale.value = true
  loadSummary()
}

function createEmptyHomeSummary() {
  return {
    currentUser: {},
    currentCourse: null,
    currentSection: null,
    recentCourses: [],
    latestLearningPathTask: null,
    recommendedResources: [],
    partialFailures: []
  }
}

function resolveEntry(item) {
  if (item.key !== 'continueLearning') {
    return item
  }
  return {
    ...item,
    url: dashboard.value.primaryAction.url,
    desc: dashboard.value.primaryAction.text || item.desc
  }
}

function openEntry(item) {
  navigateTo(item.url)
}

function openCourse(course) {
  navigateTo(`/pages/course/workspace?courseId=${course.id}`)
}

function openPathTask() {
  const task = summary.latestLearningPathTask
  if (!task) {
    navigateTo('/pages/path/index')
    return
  }
  navigateTo(
    `/pages/course/workspace?courseId=${task.courseId}&sectionId=${task.sectionId || ''}&stage=${encodeURIComponent('路径任务')}&rationale=${encodeURIComponent(task.rationale || '')}`
  )
}

function openAssistant() {
  navigateTo('/pages/assistant/index')
}
</script>

<style scoped>
.home-page {
  padding-top: 34rpx;
}

.home-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-bottom: 22rpx;
}

.home-top__hello {
  color: #172026;
  font-size: 36rpx;
  font-weight: 900;
}

.home-top__desc {
  margin-top: 8rpx;
  color: #5e6a72;
  font-size: 24rpx;
}

.home-top__ai {
  flex: 0 0 auto;
  min-height: 64rpx;
  padding: 0 24rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 24rpx;
  font-weight: 900;
  background: #2f6bff;
}

.state-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 16rpx;
  padding: 18rpx 22rpx;
  border-radius: 16rpx;
  font-size: 24rpx;
  line-height: 1.45;
}

.state-strip button {
  flex: 0 0 auto;
  min-height: 52rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 22rpx;
  font-weight: 900;
  background: #ff5a5f;
}

.state-strip--blue {
  color: #1749b8;
  background: #eaf1ff;
}

.state-strip--yellow {
  color: #9a6200;
  background: #fff3d8;
}

.state-strip--coral {
  color: #a63c42;
  background: #ffecef;
}

.learning-card {
  padding: 34rpx 30rpx;
  border-radius: 28rpx;
  color: #ffffff;
  background: linear-gradient(135deg, #13c2a3 0%, #2f6bff 100%);
  box-shadow: 0 22rpx 48rpx rgba(19, 194, 163, 0.22);
}

.learning-card__meta {
  font-size: 24rpx;
  font-weight: 800;
  opacity: 0.78;
}

.learning-card__title {
  margin-top: 14rpx;
  font-size: 38rpx;
  font-weight: 900;
  line-height: 1.28;
}

.learning-card__course {
  margin-top: 10rpx;
  font-size: 24rpx;
  line-height: 1.35;
  opacity: 0.82;
}

.learning-card__stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14rpx;
  margin-top: 28rpx;
}

.learning-card__stats view {
  padding: 16rpx 12rpx;
  border-radius: 18rpx;
  background: rgba(255, 255, 255, 0.16);
}

.learning-card__stats text:first-child {
  display: block;
  font-size: 34rpx;
  font-weight: 900;
}

.learning-card__stats text:last-child {
  display: block;
  margin-top: 4rpx;
  font-size: 20rpx;
  opacity: 0.78;
}

.learning-card__button {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 78rpx;
  margin-top: 28rpx;
  border-radius: 999rpx;
  color: #172026;
  font-size: 27rpx;
  font-weight: 900;
  background: #ffffff;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18rpx 12rpx;
  margin-top: 30rpx;
}

.shortcut-grid__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: 132rpx;
}

.shortcut-grid__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88rpx;
  height: 88rpx;
  border-radius: 26rpx;
  color: #ffffff;
  font-size: 26rpx;
  font-weight: 900;
  box-shadow: 0 16rpx 30rpx rgba(31, 69, 92, 0.13);
}

.shortcut-grid__icon--blue {
  background: linear-gradient(145deg, #45d4ff 0%, #2f6bff 100%);
}

.shortcut-grid__icon--green {
  background: linear-gradient(145deg, #20d7ac 0%, #67e27b 100%);
}

.shortcut-grid__icon--violet {
  background: linear-gradient(145deg, #7b7cff 0%, #2f6bff 100%);
}

.shortcut-grid__icon--orange {
  background: linear-gradient(145deg, #ffb020 0%, #ff7b54 100%);
}

.shortcut-grid__icon--coral {
  background: linear-gradient(145deg, #ff83a0 0%, #ff5a5f 100%);
}

.shortcut-grid__item text {
  margin-top: 14rpx;
  color: #172026;
  font-size: 24rpx;
  font-weight: 800;
  line-height: 1.2;
  text-align: center;
}

.empty-flow {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.recent-course-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.two-column-flow {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18rpx;
}

.task-card {
  min-height: 190rpx;
  text-align: left;
}

.task-card__label {
  color: #2f6bff;
  font-size: 22rpx;
  font-weight: 900;
}

.task-card--coral .task-card__label {
  color: #ff5a5f;
}

.task-card__title {
  margin-top: 10rpx;
  color: #172026;
  font-size: 29rpx;
  font-weight: 900;
  line-height: 1.35;
}

.task-card__desc {
  margin-top: 10rpx;
  color: #5e6a72;
  font-size: 23rpx;
  line-height: 1.45;
}

.resource-card {
  width: 100%;
  margin-bottom: 16rpx;
  text-align: left;
}

.resource-card__title {
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
}

.resource-card__desc {
  margin-top: 8rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.45;
}

@media screen and (max-width: 340px) {
  .two-column-flow {
    grid-template-columns: 1fr;
  }

  .learning-card__title {
    font-size: 34rpx;
  }
}
</style>
