<template>
  <view class="course-card xy-card" :class="`course-card--${props.variant}`" @tap="$emit('open', course)">
    <view class="course-card__cover" :class="`course-card__cover--${course.coverTone || 'blue'}`">
      <image
        v-if="course.coverImage"
        class="course-card__image"
        :src="course.coverImage"
        mode="aspectFill"
      />
      <template v-else>
        <view class="course-card__cover-title">{{ course.category || '学习' }}</view>
        <view class="course-card__cover-subtitle">{{ course.latestSection || '继续学习' }}</view>
      </template>
    </view>
    <view class="course-card__body">
      <view class="course-card__title">{{ course.title }}</view>
      <view class="course-card__tags">
        <XyStateTag :text="course.ageRange || '学生'" tone="blue" />
        <XyStateTag
          v-for="tag in visibleTags"
          :key="tag"
          :text="tag"
          tone="green"
        />
      </view>
      <view class="course-card__meta">最近小节：{{ course.latestSection || '暂无学习记录' }}</view>
      <view v-if="props.showProgress" class="course-card__progress">
        <XyProgress :value="course.progress || 0" />
      </view>
      <button v-if="props.showAction" class="course-card__action" @tap.stop="$emit('continue', course)">
        {{ course.nextAction || '继续学习' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import XyProgress from './XyProgress.vue'
import XyStateTag from './XyStateTag.vue'

const props = defineProps({
  course: {
    type: Object,
    required: true
  },
  variant: {
    type: String,
    default: 'list'
  },
  showProgress: {
    type: Boolean,
    default: true
  },
  showAction: {
    type: Boolean,
    default: true
  }
})

defineEmits(['open', 'continue'])

const visibleTags = computed(() => (props.course.tags || []).slice(0, 2))
</script>

<style scoped>
.course-card {
  display: grid;
  grid-template-columns: 228rpx minmax(0, 1fr);
  gap: 22rpx;
  padding: 22rpx;
}

.course-card__cover {
  position: relative;
  min-height: 168rpx;
  padding: 20rpx;
  border-radius: 20rpx;
  color: #ffffff;
  overflow: hidden;
}

.course-card__image {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.course-card__cover--green {
  background: linear-gradient(140deg, #18c7a7 0%, #83de78 100%);
}

.course-card__cover--blue {
  background: linear-gradient(140deg, #2f6bff 0%, #45d4ff 100%);
}

.course-card__cover--orange {
  background: linear-gradient(140deg, #ffb020 0%, #ff7b54 100%);
}

.course-card__cover--coral {
  background: linear-gradient(140deg, #ff5a5f 0%, #ff9a62 100%);
}

.course-card__cover-title {
  position: relative;
  z-index: 1;
  font-size: 34rpx;
  font-weight: 900;
  line-height: 1.1;
}

.course-card__cover-subtitle {
  position: relative;
  z-index: 1;
  margin-top: 16rpx;
  font-size: 22rpx;
  line-height: 1.35;
  opacity: 0.92;
}

.course-card__body {
  min-width: 0;
}

.course-card__title {
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
  line-height: 1.35;
  word-break: break-all;
}

.course-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 12rpx;
}

.course-card__meta {
  margin: 14rpx 0;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.35;
}

.course-card__progress {
  margin-top: 14rpx;
}

.course-card__action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 58rpx;
  margin-top: 16rpx;
  padding: 0 22rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 24rpx;
  font-weight: 800;
  background: #13c2a3;
}

.course-card--grid {
  display: flex;
  flex-direction: column;
  gap: 0;
  padding: 0;
  overflow: hidden;
  box-shadow: 0 14rpx 34rpx rgba(31, 69, 92, 0.08);
}

.course-card--grid .course-card__cover {
  min-height: 196rpx;
  border-radius: 20rpx 20rpx 0 0;
}

.course-card--grid .course-card__body {
  padding: 18rpx 18rpx 20rpx;
}

.course-card--grid .course-card__title {
  min-height: 78rpx;
  font-size: 28rpx;
}

.course-card--grid .course-card__tags {
  margin-top: 8rpx;
}

@media screen and (max-width: 340px) {
  .course-card {
    grid-template-columns: 1fr;
  }

  .course-card--list {
    gap: 16rpx;
  }
}
</style>
