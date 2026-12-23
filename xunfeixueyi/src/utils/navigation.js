import { isTabRoute } from '../config/navigation.js'

export function navigateTo(url) {
  if (!url) return
  if (typeof uni === 'undefined') return

  if (isTabRoute(url)) {
    uni.switchTab({ url })
    return
  }

  uni.navigateTo({ url })
}

export function redirectTo(url) {
  if (!url || typeof uni === 'undefined') return
  uni.redirectTo({ url })
}

export function showToast(title, icon = 'none') {
  if (typeof uni === 'undefined') return
  uni.showToast({ title, icon })
}

export function showLoading(title = '加载中') {
  if (typeof uni === 'undefined') return
  uni.showLoading({ title, mask: true })
}

export function hideLoading() {
  if (typeof uni === 'undefined') return
  uni.hideLoading()
}
