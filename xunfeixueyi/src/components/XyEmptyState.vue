<template>
  <view class="empty xy-card">
    <view class="empty__icon">{{ icon }}</view>
    <view class="empty__title">{{ title }}</view>
    <view class="empty__desc">{{ desc }}</view>
    <button v-if="actionText" class="xy-ghost-btn empty__action" @tap="$emit('action')">
      {{ actionText }}
    </button>
  </view>
</template>

<script setup>
defineEmits(['action'])

defineProps({
  icon: {
    type: String,
    default: '空'
  },
  title: {
    type: String,
    required: true
  },
  desc: {
    type: String,
    default: ''
  },
  actionText: {
    type: String,
    default: ''
  }
})
</script>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 44rpx 32rpx;
  text-align: center;
}

.empty__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96rpx;
  height: 96rpx;
  margin-bottom: 18rpx;
  border-radius: 28rpx;
  color: #2f6bff;
  font-size: 30rpx;
  font-weight: 900;
  background: #edf5ff;
}

.empty__title {
  font-size: 30rpx;
  font-weight: 800;
  color: #172026;
}

.empty__desc {
  max-width: 560rpx;
  margin-top: 12rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.55;
}

.empty__action {
  margin-top: 26rpx;
}
</style>
