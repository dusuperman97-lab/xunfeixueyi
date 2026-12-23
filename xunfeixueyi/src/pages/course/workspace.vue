<template>
  <view class="xy-page">
    <XyTopBar :title="workspace.course?.title || '课程工作台'" subtitle="围绕当前小节完成内容、练习和问答" />

    <view class="workspace-card xy-card">
      <view class="workspace-card__head">
        <view>
          <view class="workspace-card__label">当前小节</view>
          <view class="workspace-card__title">{{ workspace.currentSection?.title }}</view>
        </view>
        <XyStateTag :text="workspace.currentSection?.status || '进行中'" tone="green" />
      </view>
      <XyProgress :value="workspace.currentSection?.mastery || workspace.course?.progress || 0" />
      <view class="workspace-card__content">{{ workspace.currentSection?.content }}</view>
      <view class="tag-row">
        <XyStateTag
          v-for="tag in workspace.knowledgePointTags || []"
          :key="tag"
          :text="tag"
          tone="blue"
        />
      </view>
    </view>

    <view v-if="workspace.partialFailures?.length" class="aux-failure">
      {{ workspace.partialFailures[0].message }}
    </view>

    <view class="quick-actions">
      <button class="quick-actions__item" @tap="openPractice">练习</button>
      <button class="quick-actions__item" @tap="openAssistant">问 AI</button>
      <button class="quick-actions__item" @tap="openDigitalHuman">数字人</button>
      <button class="quick-actions__item" @tap="recordResource">资源</button>
    </view>
    <button class="complete-section" @tap="markSectionComplete">标记完成当前小节</button>

    <view class="xy-section">
      <view class="xy-section-title">章节小节</view>
      <view class="chapter-list">
        <view v-for="chapter in workspace.chapters || []" :key="chapter.id" class="chapter xy-card">
          <view class="chapter__title">{{ chapter.title }}</view>
          <button
            v-for="section in chapter.sections"
            :key="section.id"
            class="section-row"
            :class="{ 'section-row--active': section.id === workspace.currentSection?.id }"
            @tap="selectSection(section)"
          >
            <text>{{ section.title }}</text>
            <XyStateTag :text="section.completed ? '已完成' : '待学习'" :tone="section.completed ? 'green' : 'gray'" />
          </button>
        </view>
      </view>
    </view>

    <view class="next-card xy-card">
      <view>
        <view class="next-card__label">下一步建议</view>
        <view class="next-card__title">{{ workspace.nextAction?.text || '完成本小节练习' }}</view>
      </view>
      <button class="xy-primary-btn next-card__button" @tap="openNext">开始</button>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyProgress from '../../components/XyProgress.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import { completeSection, getCourseWorkspace, recordLearningEvent } from '../../api/course.js'
import { navigateTo, showToast } from '../../utils/navigation.js'
import { buildLearningEvent, workspaceEventTypes } from '../../utils/learningEvents.js'

const courseId = ref('')
const sectionId = ref('')
const workspace = reactive(createEmptyWorkspace())

function createEmptyWorkspace() {
  return {
    course: null,
    chapters: [],
    currentSection: null,
    sectionContent: '',
    knowledgePointTags: [],
    nextAction: null,
    digitalHumanEntry: null,
    partialFailures: []
  }
}

onLoad(async (query = {}) => {
  courseId.value = query.courseId || ''
  sectionId.value = query.sectionId || ''
  if (!courseId.value) {
    showToast('请先选择课程')
    return
  }
  Object.assign(
    workspace,
    createEmptyWorkspace(),
    await getCourseWorkspace({
      courseId: courseId.value,
      sectionId: sectionId.value,
      routeContext: {
        stage: query.stage,
        rationale: query.rationale
      }
    })
  )
  recordViewed()
})

async function selectSection(section) {
  sectionId.value = section.id
  try {
    Object.assign(workspace, createEmptyWorkspace(), await getCourseWorkspace({
      courseId: courseId.value,
      sectionId: section.id
    }))
    recordViewed()
  } catch (error) {
    showToast(error.message || '小节内容加载失败')
  }
}

function openPractice() {
  navigateTo(`/pages/question-bank/practice?courseId=${workspace.course?.id}&sectionId=${workspace.currentSection?.id}`)
}

function openAssistant() {
  recordEvent(workspaceEventTypes.aiExplanationRequested).catch(() => {})
  navigateTo(`/pages/assistant/index?courseId=${workspace.course?.id}&sectionId=${workspace.currentSection?.id}&triggerSource=COURSE_WORKSPACE`)
}

function openDigitalHuman() {
  recordEvent(workspaceEventTypes.digitalHumanOpened).catch(() => {})
  const digitalHumanId = workspace.digitalHumanEntry?.digitalHumanId || workspace.digitalHumanEntry?.id
  if (!digitalHumanId) {
    navigateTo(`/pages/digital-human/index?courseId=${workspace.course?.id || ''}&sectionId=${workspace.currentSection?.id || ''}`)
    return
  }
  navigateTo(`/pages/digital-human/detail?digitalHumanId=${digitalHumanId}&courseId=${workspace.course?.id}&sectionId=${workspace.currentSection?.id}`)
}

async function recordResource() {
  try {
    await recordEvent(workspaceEventTypes.resourceOpened)
    showToast('已记录资源学习')
  } catch {
    showToast('资源入口暂不可用')
  }
}

async function markSectionComplete() {
  try {
    await completeSection({
      courseId: workspace.course?.id,
      chapterId: workspace.currentSection?.chapterId,
      sectionId: workspace.currentSection?.id
    })
    workspace.currentSection.status = '已完成'
    workspace.currentSection.mastery = 100
    showToast('已完成当前小节', 'success')
  } catch {
    showToast('完成状态将在网络恢复后重试')
  }
}

function openNext() {
  navigateTo(workspace.nextAction?.url || '/pages/question-bank/practice')
}

function recordViewed() {
  recordEvent(workspaceEventTypes.sectionViewed).catch(() => {})
}

function recordEvent(eventType) {
  return recordLearningEvent(buildLearningEvent({
    eventType,
    courseId: workspace.course?.id,
    sectionId: workspace.currentSection?.id,
    pageRoute: '/pages/course/workspace'
  }))
}
</script>

<style scoped>
.workspace-card__head {
  display: flex;
  justify-content: space-between;
  gap: 20rpx;
  margin-bottom: 22rpx;
}

.workspace-card__label,
.next-card__label {
  color: #5e6a72;
  font-size: 24rpx;
}

.workspace-card__title,
.next-card__title {
  margin-top: 8rpx;
  color: #172026;
  font-size: 34rpx;
  font-weight: 900;
  line-height: 1.35;
}

.workspace-card__content {
  margin-top: 22rpx;
  color: #5e6a72;
  font-size: 26rpx;
  line-height: 1.65;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 22rpx;
}

.aux-failure {
  margin-top: 18rpx;
  padding: 18rpx 22rpx;
  border-radius: 16rpx;
  color: #9a6200;
  font-size: 24rpx;
  background: #fff3d8;
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14rpx;
  margin-top: 24rpx;
}

.quick-actions__item {
  min-height: 84rpx;
  border-radius: 22rpx;
  color: #2f6bff;
  font-size: 26rpx;
  font-weight: 900;
  background: #ffffff;
}

.complete-section {
  width: 100%;
  min-height: 78rpx;
  margin-top: 18rpx;
  border-radius: 22rpx;
  color: #ffffff;
  font-size: 26rpx;
  font-weight: 900;
  background: #13c2a3;
}

.chapter-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 18rpx;
}

.chapter__title {
  margin-bottom: 14rpx;
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
}

.section-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  width: 100%;
  min-height: 78rpx;
  padding: 0 18rpx;
  border-radius: 18rpx;
  color: #5e6a72;
  font-size: 25rpx;
  line-height: 1.35;
  text-align: left;
  background: #f5f8fb;
}

.section-row + .section-row {
  margin-top: 12rpx;
}

.section-row--active {
  color: #172026;
  background: #eaf7ff;
}

.section-row text {
  flex: 1;
}

.next-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-top: 28rpx;
}

.next-card__button {
  flex: 0 0 160rpx;
}
</style>
