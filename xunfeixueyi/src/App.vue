<script>
import { appConfig } from './config/env.js'
import { authSession } from './stores/auth.js'
import { shouldRefresh, markActive, updateResumeTime } from './stores/runtime.js'

export default {
  onLaunch() {
    markActive()
  },
  onShow() {
    updateResumeTime()
    if (!authSession.isAuthenticated()) {
      return
    }
    if (shouldRefresh(appConfig.staleTime)) {
      uni.$emit('miniapp:refresh')
    }
  },
  onHide() {
    markActive()
  }
}
</script>

<style lang="scss">
@import './uni.scss';
</style>
