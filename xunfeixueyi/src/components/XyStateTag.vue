<template>
  <view class="xy-tag" :class="`xy-tag--${tone}`">
    <text>{{ text }}</text>
  </view>
</template>

<script setup>
defineProps({
  text: {
    type: String,
    required: true
  },
  tone: {
    type: String,
    default: 'blue'
  }
})
</script>

<style scoped>
.xy-tag {
  display: inline-flex;
  align-items: center;
  min-height: 40rpx;
  max-width: 100%;
  padding: 0 14rpx;
  border-radius: 10rpx;
  font-size: 22rpx;
  font-weight: 700;
  line-height: 1.2;
}

.xy-tag--green {
  color: #087a67;
  background: #ddf8f1;
}

.xy-tag--blue {
  color: #2f6bff;
  background: #eaf1ff;
}

.xy-tag--orange {
  color: #9a6200;
  background: #fff3d8;
}

.xy-tag--coral {
  color: #c9353d;
  background: #ffe7e8;
}

.xy-tag--gray {
  color: #5e6a72;
  background: #edf1f4;
}
</style>
