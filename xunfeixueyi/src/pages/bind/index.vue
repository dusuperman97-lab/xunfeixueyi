<template>
  <view class="xy-page bind-page">
    <XyTopBar title="学生账号登录" subtitle="当前后端使用原学生账号体系，不再走微信绑定流程。" />

    <view class="xy-card bind-card">
      <view class="bind-field">
        <text class="bind-field__label">学号 / 用户名</text>
        <input v-model="form.account" class="bind-field__input" placeholder="请输入学号或用户名" />
      </view>
      <view class="bind-field">
        <text class="bind-field__label">密码</text>
        <input v-model="form.password" class="bind-field__input" password placeholder="请输入密码" />
      </view>
      <button class="xy-primary-btn bind-card__button" :disabled="loading" @tap="submitBind">
        {{ loading ? '登录中...' : '登录并进入学习' }}
      </button>
    </view>

    <view class="bind-note">
      登录由服务端 `/common/login` 校验账号，小程序只保存系统 token 和展示信息。
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import XyTopBar from '../../components/XyTopBar.vue'
import { getCurrentUser, studentLogin } from '../../api/auth.js'
import { authSession } from '../../stores/auth.js'

const loading = ref(false)
const form = reactive({
  account: '',
  password: ''
})

async function submitBind() {
  if (!form.account || !form.password) {
    uni.showToast({ title: '请填写账号和密码', icon: 'none' })
    return
  }

  loading.value = true
  try {
    const token = await studentLogin({
      username: form.account,
      password: form.password
    })
    authSession.persistBoundSession({
      token,
      currentUser: {
        username: form.account,
        name: form.account,
        type: 'STUDENT'
      }
    })
    const currentUser = await getCurrentUser().catch(() => null)
    if (currentUser) {
      authSession.persistBoundSession({ token, currentUser })
    }
    uni.switchTab({ url: '/pages/home/index' })
  } catch (error) {
    uni.showToast({ title: error.message || '登录失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.bind-card {
  margin-top: 36rpx;
}

.bind-field + .bind-field {
  margin-top: 28rpx;
}

.bind-field__label {
  display: block;
  margin-bottom: 12rpx;
  color: #172026;
  font-size: 26rpx;
  font-weight: 800;
}

.bind-field__input {
  min-height: 88rpx;
  padding: 0 24rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 28rpx;
  background: #f4f8fb;
}

.bind-card__button {
  width: 100%;
  margin-top: 36rpx;
}

.bind-note {
  margin-top: 28rpx;
  padding: 0 8rpx;
  color: #5e6a72;
  font-size: 24rpx;
  line-height: 1.55;
}
</style>
