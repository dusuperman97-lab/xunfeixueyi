<template>
  <view class="xy-page xy-page--plain">
    <XyTopBar title="账号设置" subtitle="管理登录态、绑定状态和小程序审核相关信息" />

    <view class="settings xy-card">
      <view class="settings__row">
        <view>
          <view class="settings__title">微信绑定</view>
          <view class="settings__desc">绑定关系由服务端审计，小程序端只展示状态。</view>
        </view>
        <XyStateTag text="已绑定" tone="green" />
      </view>
      <view class="settings__row">
        <view>
          <view class="settings__title">本地登录态</view>
          <view class="settings__desc">token 失效时会清空本地会话并返回登录页。</view>
        </view>
        <XyStateTag :text="authSession.state.token ? '有效' : '未登录'" :tone="authSession.state.token ? 'green' : 'gray'" />
      </view>
      <view class="settings__row">
        <view>
          <view class="settings__title">隐私与域名</view>
          <view class="settings__desc">正式发布前需配置 request/upload/download/media/web-view 域名。</view>
        </view>
        <XyStateTag text="待发布确认" tone="orange" />
      </view>
    </view>

    <view class="checklist xy-card">
      <view class="checklist__title">发布前检查</view>
      <view v-for="item in checklist" :key="item" class="checklist__item">{{ item }}</view>
    </view>
  </view>
</template>

<script setup>
import XyTopBar from '../../components/XyTopBar.vue'
import XyStateTag from '../../components/XyStateTag.vue'
import { authSession } from '../../stores/auth.js'

const checklist = [
  '服务端保存 appsecret、session_key、模型 key 和数字人凭证',
  '小程序 request 域名、上传下载域名、媒体域名进入微信白名单',
  'AI 和数字人不可用时保留文本兜底',
  '弱网下练习提交和学习事件需要幂等键'
]
</script>

<style scoped>
.settings {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.settings__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  min-height: 104rpx;
  padding-bottom: 18rpx;
  border-bottom: 1rpx solid #edf1f4;
}

.settings__row:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.settings__title {
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
}

.settings__desc {
  margin-top: 8rpx;
  color: #5e6a72;
  font-size: 23rpx;
  line-height: 1.4;
}

.checklist {
  margin-top: 24rpx;
}

.checklist__title {
  margin-bottom: 16rpx;
  color: #172026;
  font-size: 30rpx;
  font-weight: 900;
}

.checklist__item {
  position: relative;
  padding-left: 24rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.55;
}

.checklist__item + .checklist__item {
  margin-top: 12rpx;
}

.checklist__item::before {
  position: absolute;
  left: 0;
  top: 14rpx;
  width: 8rpx;
  height: 8rpx;
  content: '';
  border-radius: 50%;
  background: #13c2a3;
}
</style>
