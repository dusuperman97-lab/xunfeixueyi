<template>
  <view class="grid">
    <button
      v-for="item in items"
      :key="item.key"
      class="grid__item"
      @tap="$emit('select', item)"
    >
      <view class="grid__icon" :class="`grid__icon--${item.tone || 'blue'}`">
        <text>{{ item.icon }}</text>
      </view>
      <view class="grid__text">{{ item.text }}</view>
      <view v-if="item.desc" class="grid__desc">{{ item.desc }}</view>
    </button>
  </view>
</template>

<script setup>
defineEmits(['select'])

defineProps({
  items: {
    type: Array,
    default: () => []
  }
})
</script>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18rpx 12rpx;
}

.grid__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: 150rpx;
  padding: 4rpx 4rpx 0;
}

.grid__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 84rpx;
  height: 84rpx;
  border-radius: 26rpx;
  font-size: 26rpx;
  font-weight: 900;
  box-shadow: 0 12rpx 28rpx rgba(31, 69, 92, 0.1);
}

.grid__icon--green {
  color: #087a67;
  background: linear-gradient(145deg, #dffbf4 0%, #bdf1e3 100%);
}

.grid__icon--blue {
  color: #2f6bff;
  background: linear-gradient(145deg, #eef5ff 0%, #d8e7ff 100%);
}

.grid__icon--violet {
  color: #6455d9;
  background: linear-gradient(145deg, #f0edff 0%, #ded8ff 100%);
}

.grid__icon--orange {
  color: #9a6200;
  background: linear-gradient(145deg, #fff6df 0%, #ffe2a3 100%);
}

.grid__icon--coral {
  color: #c9353d;
  background: linear-gradient(145deg, #fff0f0 0%, #ffd2d5 100%);
}

.grid__text {
  width: 100%;
  margin-top: 12rpx;
  color: #172026;
  font-size: 24rpx;
  font-weight: 800;
  line-height: 1.2;
  text-align: center;
}

.grid__desc {
  width: 100%;
  margin-top: 6rpx;
  color: #8a949c;
  font-size: 20rpx;
  line-height: 1.25;
  text-align: center;
}
</style>
