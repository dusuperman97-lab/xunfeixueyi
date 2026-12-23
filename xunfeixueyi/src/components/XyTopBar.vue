<template>
  <view class="xy-topbar">
    <view>
      <view class="xy-title">{{ title }}</view>
      <view v-if="subtitle" class="xy-subtitle">{{ subtitle }}</view>
    </view>
    <slot name="right" />
  </view>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    required: true
  },
  subtitle: {
    type: String,
    default: ''
  }
})
</script>
