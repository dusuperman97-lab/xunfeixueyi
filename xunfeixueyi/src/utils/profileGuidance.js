const PROFILE_GUIDANCE_KEY = 'profileGuidanceDismissed'

export function shouldShowProfileGuidance(summary = {}, dismissed = false) {
  if (dismissed) {
    return false
  }

  const profileStatus = summary.profile?.status || summary.currentUser?.profileStatus || ''
  if (!profileStatus) {
    return true
  }

  return /待|缺失|未|pending|missing/i.test(String(profileStatus))
}

export function createProfileGuidanceController({ storage = createUniStorage() } = {}) {
  return {
    isDismissed: () => storage.getItem(PROFILE_GUIDANCE_KEY) === '1',
    dismiss: () => storage.setItem(PROFILE_GUIDANCE_KEY, '1')
  }
}

function createUniStorage() {
  return {
    getItem(key) {
      if (typeof uni === 'undefined') return ''
      return uni.getStorageSync(key)
    },
    setItem(key, value) {
      if (typeof uni !== 'undefined') uni.setStorageSync(key, value)
    }
  }
}
