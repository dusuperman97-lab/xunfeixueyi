<template>
  <view class="xy-page">
    <XyTopBar title="数字人" subtitle="优先课程上下文，媒体不可用时保留文本讲解" />

    <view class="human-list">
      <view v-for="item in humans" :key="item.digitalHumanId || item.id" class="human xy-card">
        <view class="human__avatar" :class="`human__avatar--${item.coverTone || 'blue'}`">
          {{ item.name.slice(0, 1) }}
        </view>
        <view class="human__body">
          <view class="human__head">
            <view class="human__name">{{ item.name }}</view>
            <XyStateTag :text="item.availabilityState || '可用'" :tone="(item.capability && item.capability.supportsMiniappAvatar) ? 'green' : 'orange'" />
          </view>
          <view class="human__role">{{ item.role }} · {{ item.scene || '课程讲解' }}</view>
          <view class="human__caps">
            <XyStateTag :text="(item.capability && item.capability.supportsMiniappAvatar) ? '小程序形象' : '静态形象'" tone="blue" />
            <XyStateTag :text="(item.capability && item.capability.supportsAudio) ? '音频' : '文本兜底'" tone="green" />
          </view>
          <button class="human__button" @tap="openDetail(item)">打开讲解</button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import { getDigitalHumanList } from '../../api/digitalHuman.js'
import { navigateTo } from '../../utils/navigation.js'

const humans = ref([])

onShow(async () => {
  const result = await getDigitalHumanList()
  humans.value = result.list || result.records || []
})

function openDetail(item) {
  navigateTo(`/pages/digital-human/detail?digitalHumanId=${item.digitalHumanId || item.id}`)
}
</script>

<style scoped>
.human-list {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
}

.human {
  display: grid;
  grid-template-columns: 116rpx minmax(0, 1fr);
  gap: 22rpx;
}

.human__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 116rpx;
  height: 116rpx;
  border-radius: 34rpx;
  color: #ffffff;
  font-size: 42rpx;
  font-weight: 900;
}

.human__avatar--blue {
  background: linear-gradient(145deg, #2f6bff 0%, #45d4ff 100%);
}

.human__avatar--coral {
  background: linear-gradient(145deg, #ff5a5f 0%, #ff9a62 100%);
}

.human__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12rpx;
}

.human__name {
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
}

.human__role {
  margin-top: 10rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.45;
}

.human__caps {
  display: flex;
  gap: 8rpx;
  flex-wrap: wrap;
  margin-top: 12rpx;
}

.human__button {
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
  background: #2f6bff;
}
</style>
