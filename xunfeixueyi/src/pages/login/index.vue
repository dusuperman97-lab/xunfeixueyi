<template>
  <view class="xy-page login-page">
    <view class="login-hero">
      <view class="login-hero__badge">学生端小程序</view>
      <view class="login-hero__title">讯飞学弈</view>
      <view class="login-hero__desc">把课程、路径、错题和 AI 辅助放进同一个移动学习闭环。</view>
    </view>

    <view class="xy-card login-card">
      <view class="login-card__title">登录后继续学习</view>
      <view class="login-card__desc">
        使用学生账号登录，登录成功后只保存系统 token 和展示信息。
      </view>
      <view class="login-field">
        <text class="login-field__label">学号 / 用户名</text>
        <input v-model="form.username" class="login-field__input" placeholder="请输入学生账号" />
      </view>
      <view class="login-field">
        <text class="login-field__label">密码</text>
        <input v-model="form.password" class="login-field__input" password placeholder="请输入密码" />
      </view>
      <button class="xy-primary-btn login-card__button" :disabled="loading" @tap="handleStudentLogin">
        {{ loading ? '登录中...' : '学生账号登录' }}
      </button>
      <button class="login-card__secondary" @tap="enterDevMode">
        使用样例身份预览
      </button>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getCurrentUser, studentLogin } from '../../api/auth.js'
import { chooseLoginNavigation } from '../../config/navigation.js'
import { authSession } from '../../stores/auth.js'
import { mockUser } from '../../mock/learningData.js'

const loading = ref(false)
const redirect = ref('/pages/home/index')
const form = reactive({
  username: '',
  password: ''
})

onLoad((query = {}) => {
  redirect.value = query.redirect ? decodeURIComponent(query.redirect) : '/pages/home/index'
  if (authSession.isAuthenticated()) {
    goAfterLogin()
  }
})

async function handleStudentLogin() {
  if (!form.username.trim() || !form.password) {
    uni.showToast({
      title: '请输入账号和密码',
      icon: 'none'
    })
    return
  }

  loading.value = true
  try {
    const token = await studentLogin({
      username: form.username.trim(),
      password: form.password
    })
    authSession.persistBoundSession({
      token,
      currentUser: {
        username: form.username.trim(),
        name: form.username.trim(),
        type: 'STUDENT'
      }
    })
    const currentUser = await getCurrentUser().catch(() => null)
    if (currentUser) {
      authSession.persistBoundSession({ token, currentUser })
    }
    goAfterLogin()
  } catch (error) {
    uni.showToast({
      title: error.message || '登录失败，请重试',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
}

function enterDevMode() {
  authSession.persistBoundSession({
    token: 'mock-student-token',
    currentUser: mockUser
  })
  goAfterLogin()
}

function goAfterLogin() {
  const navigation = chooseLoginNavigation(redirect.value)
  uni[navigation.method]({ url: navigation.url })
}
</script>

<style scoped>
.login-page {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.login-hero {
  margin-bottom: 44rpx;
}

.login-hero__badge {
  display: inline-flex;
  align-items: center;
  min-height: 48rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  color: #087a67;
  font-size: 24rpx;
  font-weight: 800;
  background: #ddf8f1;
}

.login-hero__title {
  margin-top: 24rpx;
  color: #172026;
  font-size: 64rpx;
  font-weight: 900;
  line-height: 1.1;
}

.login-hero__desc {
  max-width: 560rpx;
  margin-top: 18rpx;
  color: #5e6a72;
  font-size: 28rpx;
  line-height: 1.55;
}

.login-card__title {
  font-size: 36rpx;
  font-weight: 900;
}

.login-card__desc {
  margin-top: 14rpx;
  color: #5e6a72;
  font-size: 26rpx;
  line-height: 1.55;
}

.login-field {
  margin-top: 26rpx;
}

.login-field__label {
  display: block;
  margin-bottom: 12rpx;
  color: #172026;
  font-size: 25rpx;
  font-weight: 900;
}

.login-field__input {
  min-height: 88rpx;
  padding: 0 24rpx;
  border-radius: 18rpx;
  color: #172026;
  font-size: 28rpx;
  background: #f4f8fb;
}

.login-card__button {
  width: 100%;
  margin-top: 36rpx;
}

.login-card__secondary {
  width: 100%;
  min-height: 80rpx;
  margin-top: 16rpx;
  color: #2f6bff;
  font-size: 26rpx;
  font-weight: 800;
}
</style>
