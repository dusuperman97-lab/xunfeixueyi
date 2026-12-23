<template>
  <view class="xy-page">
    <XyTopBar title="学习路径" subtitle="只读取已有路线，生成需要你主动触发" />

    <view v-if="path.summary" class="path-summary xy-card">
      <view class="path-summary__title">{{ path.summary.title }}</view>
      <view class="path-summary__evidence">{{ path.summary.evidence }}</view>
      <view class="path-summary__stats">
        <view>
          <text>{{ path.summary.stages }}</text>
          <text>阶段</text>
        </view>
        <view>
          <text>{{ path.summary.courseCount }}</text>
          <text>课程</text>
        </view>
        <view>
          <text>{{ path.summary.highPriorityCount }}</text>
          <text>高优先</text>
        </view>
      </view>
    </view>

    <XyEmptyState
      v-else
      title="还没有个人学习路径"
      desc="生成时会参考画像、课程进度、评估和知识点数据；不会在首页自动触发 AI 生成。"
      action-text="生成个人路径"
      @action="handleGenerate"
    />

    <view class="path-actions">
      <button class="xy-ghost-btn" @tap="loadPath">刷新路线</button>
      <button class="xy-primary-btn" @tap="handleGenerate">生成路径</button>
    </view>

    <view class="stage-list">
      <view v-for="stage in path.stages || []" :key="stage.id" class="stage xy-card">
        <view class="stage__title">{{ stage.title }}</view>
        <view class="stage__goal">{{ stage.goal }}</view>
        <view class="task-list">
          <view v-for="task in stage.tasks" :key="task.id" class="task">
            <view class="task__head">
              <view class="task__title">{{ task.courseTitle }}</view>
              <XyStateTag :text="`${task.priority}优先`" :tone="task.priority === '高' ? 'coral' : 'orange'" />
            </view>
            <view class="task__rationale">{{ task.rationale || '暂无详细理由，建议先完成相关课程内容。' }}</view>
            <view class="task__tags">
              <XyStateTag v-for="tag in task.tags || []" :key="tag" :text="tag" tone="blue" />
            </view>
            <view class="task__actions">
              <button @tap="openTask(task, stage)">打开课程</button>
              <button @tap="openPractice(task)">刷相关题</button>
              <button @tap="askAi(task)">问 AI</button>
            </view>
          </view>
        </view>
      </view>
    </view>

    <XyPrimaryFab @tap="navigateTo('/pages/assistant/index?triggerSource=PATH_PAGE')" />
  </view>
</template>

<script setup>
import { reactive } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import XyEmptyState from '../../components/XyEmptyState.vue'
import XyPrimaryFab from '../../components/XyPrimaryFab.vue'
import { generatePersonalPath, getLearningPath } from '../../api/learningPath.js'
import { navigateTo, showToast } from '../../utils/navigation.js'

const path = reactive(createEmptyLearningPath())

onShow(loadPath)

async function loadPath() {
  Object.assign(path, createEmptyLearningPath(), await getLearningPath())
}

function createEmptyLearningPath() {
  return {
    summary: null,
    stages: [],
    empty: true
  }
}

async function handleGenerate() {
  try {
    uni.showLoading({ title: '生成中', mask: true })
    const result = await generatePersonalPath()
    Object.assign(path, createEmptyLearningPath(), result || {})
    showToast('路径已更新', 'success')
  } catch (error) {
    showToast(error.message || '生成暂不可用')
  } finally {
    uni.hideLoading()
  }
}

function openTask(task, stage) {
  navigateTo(
    `/pages/course/workspace?courseId=${task.courseId}&sectionId=${task.sectionId || ''}&stage=${encodeURIComponent(stage.title)}&rationale=${encodeURIComponent(task.rationale || '')}`
  )
}

function openPractice(task) {
  navigateTo(`/pages/question-bank/practice?courseId=${task.courseId}&sectionId=${task.sectionId || ''}`)
}

function askAi(task) {
  navigateTo(
    `/pages/assistant/index?courseId=${task.courseId}&sectionId=${task.sectionId || ''}&triggerSource=PATH_TASK`
  )
}
</script>

<style scoped>
.path-summary__title {
  color: #172026;
  font-size: 36rpx;
  font-weight: 900;
}

.path-summary__evidence {
  margin-top: 12rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.5;
}

.path-summary__stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14rpx;
  margin-top: 24rpx;
}

.path-summary__stats view {
  padding: 18rpx;
  border-radius: 18rpx;
  background: #edf7ff;
}

.path-summary__stats text:first-child {
  display: block;
  color: #2f6bff;
  font-size: 34rpx;
  font-weight: 900;
}

.path-summary__stats text:last-child {
  display: block;
  margin-top: 4rpx;
  color: #5e6a72;
  font-size: 22rpx;
}

.path-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  margin-top: 24rpx;
}

.stage-list {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
  margin-top: 28rpx;
}

.stage__title {
  color: #172026;
  font-size: 32rpx;
  font-weight: 900;
}

.stage__goal {
  margin-top: 8rpx;
  color: #5e6a72;
  font-size: 24rpx;
}

.task-list {
  margin-top: 20rpx;
}

.task {
  padding: 20rpx;
  border-radius: 20rpx;
  background: #f6faf8;
}

.task + .task {
  margin-top: 16rpx;
}

.task__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.task__title {
  flex: 1;
  min-width: 0;
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1.35;
}

.task__rationale {
  margin-top: 12rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.5;
}

.task__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 14rpx;
}

.task__actions {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10rpx;
  margin-top: 18rpx;
}

.task__actions button {
  min-height: 64rpx;
  border-radius: 16rpx;
  color: #2f6bff;
  font-size: 23rpx;
  font-weight: 800;
  background: #eaf1ff;
}
</style>
