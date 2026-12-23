<template>
  <view class="progress">
    <view class="progress__track">
      <view class="progress__bar" :style="{ width: safeValue + '%' }" />
    </view>
    <text class="progress__value">{{ safeValue }}%</text>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  value: {
    type: Number,
    default: 0
  }
})

const safeValue = computed(() => Math.max(0, Math.min(100, Math.round(props.value))))
</script>

<style scoped>
.progress {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.progress__track {
  flex: 1;
  height: 12rpx;
  overflow: hidden;
  border-radius: 999rpx;
  background: #e7eef4;
}

.progress__bar {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #13c2a3 0%, #2f6bff 100%);
}

.progress__value {
  min-width: 64rpx;
  font-size: 24rpx;
  font-weight: 800;
  color: #172026;
  text-align: right;
}
</style>
