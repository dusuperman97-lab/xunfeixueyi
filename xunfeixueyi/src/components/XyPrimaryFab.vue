<template>
  <button class="fab" @tap="$emit('tap')">
    <text class="fab__icon">AI</text>
    <text class="fab__text">问 AI</text>
  </button>
</template>

<script setup>
defineEmits(['tap'])
</script>

<style scoped>
.fab {
  position: fixed;
  right: 28rpx;
  bottom: calc(122rpx + env(safe-area-inset-bottom));
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  min-width: 154rpx;
  min-height: 76rpx;
  padding: 0 24rpx;
  border-radius: 999rpx;
  color: #ffffff;
  background: linear-gradient(135deg, #2f6bff 0%, #13c2a3 100%);
  box-shadow: 0 18rpx 36rpx rgba(47, 107, 255, 0.28);
}

.fab__icon {
  font-size: 24rpx;
  font-weight: 900;
}

.fab__text {
  font-size: 24rpx;
  font-weight: 900;
}
</style>
