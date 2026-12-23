<template>
  <view class="xy-page xy-page--plain">
    <XyTopBar title="课程列表" />

    <view class="category-tabs">
      <button
        v-for="item in categories"
        :key="item"
        class="category-tabs__item"
        :class="{ 'category-tabs__item--active': activeCategory === item }"
        @tap="activeCategory = item"
      >
        {{ item }}
      </button>
    </view>

    <view class="course-search">
      <text class="course-search__icon">搜</text>
      <input v-model="keyword" placeholder="搜索课程名称、分类或知识点" confirm-type="search" />
      <button v-if="keyword" class="course-search__clear" @tap="keyword = ''">清</button>
    </view>

    <view v-if="filteredCourses.length" class="course-list">
      <XyCourseCard
        v-for="course in filteredCourses"
        :key="course.id"
        :course="course"
        @open="openCourse"
        @continue="openCourse"
      />
    </view>
    <XyEmptyState
      v-else
      title="暂无匹配课程"
      desc="可以切换分类或清空搜索词。"
      action-text="查看全部课程"
      @action="resetFilters"
    />

    <XyPrimaryFab @tap="navigateTo('/pages/assistant/index')" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyCourseCard from '../../components/XyCourseCard.vue'
import XyEmptyState from '../../components/XyEmptyState.vue'
import XyPrimaryFab from '../../components/XyPrimaryFab.vue'
import { getCourses } from '../../api/course.js'
import { filterCourseCatalog, normalizeCourseList } from '../../utils/courseCatalog.js'
import { navigateTo } from '../../utils/navigation.js'

const categories = computed(() => [
  '全部课程',
  ...Array.from(new Set(courses.value
    .flatMap((course) => [course.category, ...(course.tags || [])])
    .filter(Boolean)))
])
const activeCategory = ref('全部课程')
const keyword = ref('')
const courses = ref([])

onShow(async () => {
  const result = await getCourses()
  courses.value = normalizeCourseList(result)
})

const filteredCourses = computed(() => {
  return filterCourseCatalog(courses.value, {
    category: activeCategory.value,
    keyword: keyword.value
  })
})

function openCourse(course) {
  navigateTo(`/pages/course/workspace?courseId=${course.id}`)
}

function resetFilters() {
  activeCategory.value = '全部课程'
  keyword.value = ''
}
</script>

<style scoped>
.xy-page--plain {
  padding-top: 52rpx;
  background: #f8fafc;
}

:deep(.xy-topbar) {
  justify-content: center;
  min-height: 72rpx;
  margin-bottom: 24rpx;
}

:deep(.xy-title) {
  font-size: 34rpx;
  text-align: center;
}

.category-tabs {
  display: flex;
  gap: 34rpx;
  margin: 6rpx -28rpx 26rpx;
  padding: 0 28rpx 8rpx;
  overflow-x: auto;
  white-space: nowrap;
}

.category-tabs__item {
  position: relative;
  flex: 0 0 auto;
  min-height: 58rpx;
  color: #424b54;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1;
}

.category-tabs__item--active {
  color: #172026;
}

.category-tabs__item--active::after {
  position: absolute;
  left: 50%;
  bottom: 0;
  width: 34rpx;
  height: 8rpx;
  content: '';
  border-radius: 999rpx;
  background: #6c63ff;
  transform: translateX(-50%);
}

.course-search {
  display: flex;
  align-items: center;
  min-height: 78rpx;
  margin-bottom: 22rpx;
  padding: 0 22rpx;
  border-radius: 999rpx;
  background: #ffffff;
  box-shadow: 0 12rpx 30rpx rgba(31, 69, 92, 0.06);
}

.course-search__icon {
  margin-right: 12rpx;
  color: #b6bec6;
  font-size: 24rpx;
  font-weight: 900;
}

.course-search input {
  flex: 1;
  min-width: 0;
  color: #172026;
  font-size: 26rpx;
}

.course-search__clear {
  flex: 0 0 auto;
  width: 48rpx;
  height: 48rpx;
  border-radius: 999rpx;
  background: #edf1f4;
  color: #5e6a72;
  font-size: 20rpx;
  font-weight: 900;
}

.course-list {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

@media screen and (max-width: 340px) {
  .category-tabs {
    gap: 26rpx;
  }

  .category-tabs__item {
    font-size: 26rpx;
  }
}
</style>
