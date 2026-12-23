<template>
  <section class="avatar-stage" :class="{ 'is-ready': started, 'is-fallback': fallback, 'is-background': background }">
    <div ref="containerRef" class="avatar-stage__media"></div>

    <template v-if="!background">
      <div v-if="!started" class="avatar-stage__placeholder">
        <div class="avatar-stage__orb">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M12 3a5 5 0 1 0 0 10 5 5 0 0 0 0-10Z" />
            <path d="M4 22a8 8 0 0 1 16 0" />
          </svg>
        </div>
        <strong>{{ fallback ? '文字讲解模式' : starting ? '正在连接数字人…' : '数字人教师待命' }}</strong>
        <span>{{ statusText }}</span>
        <button v-if="!starting" type="button" @click="start">{{ fallback ? '重新连接' : '启动数字人' }}</button>
      </div>

      <div class="avatar-stage__status">
        <span class="status-dot"></span>
        {{ recording ? '正在聆听' : started ? '数字人在线' : fallback ? '已降级' : '未连接' }}
      </div>
    </template>

    <template v-else>
      <div class="avatar-stage__bg-canvas" :style="{ backgroundImage: `url(${bgCanvas})` }"></div>

      <div v-if="!started" class="avatar-stage__bg-figure" :class="{ 'is-dim': hasMessages }">
        <div class="figure-avatar">
          <img src="@/assets/logoFold.png" alt="讯飞小弈" />
          <span class="figure-badge">AI</span>
        </div>
        <strong>课程数字人助教</strong>
        <span class="figure-caption">{{ bgStatusText }}</span>
        <button v-if="!starting" type="button" @click="start">{{ fallback ? '重新连接' : '连接数字人' }}</button>
        <span v-else class="figure-connecting">正在连接…</span>
      </div>

      <div class="avatar-stage__bg-status" :class="{ 'is-warn': fallback, 'is-live': started }">
        <span class="status-dot"></span>
        {{ bgStateText }}
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import AvatarPlatform, { PlayerEvents, RecorderEvents, SDKEvents } from '@/vm-sdk/avatar-sdk-web_3.1.1.1011/index.js'
import { getCourseAvatarTicket } from '@/api/courseDigitalHuman.js'
import bgCanvas from '@/assets/数字人交互背景.jpg'

const props = defineProps({
  digitalHumanId: { type: [String, Number], default: null },
  background: { type: Boolean, default: false },
  hasMessages: { type: Boolean, default: false },
})
const emit = defineEmits(['recognized-text', 'error', 'status-change'])

const containerRef = ref(null)
const starting = ref(false)
const started = ref(false)
const recording = ref(false)
const fallback = ref(false)
const lastError = ref('')
let platform = null
let instanceGeneration = 0

const statusText = computed(() => fallback.value
  ? '数字人暂不可用，课程问答仍可正常使用'
  : '连接后可进行数字人播报和语音提问')

// 背景模式下的占位文案：把"不可用"也明确显示出来，而不是隐藏成空白。
const bgStatusText = computed(() => {
  if (started.value) return '数字人在线，正在为你讲解'
  if (starting.value) return '正在连接数字人…'
  if (fallback.value) {
    const reason = lastError.value ? `（${lastError.value}）` : ''
    return `数字人暂不可用${reason} · 文字答疑正常`
  }
  return '点击右侧提问，数字人将为你讲解'
})
const bgStateText = computed(() => {
  if (recording.value) return '正在聆听'
  if (started.value) return '数字人在线'
  if (starting.value) return '连接中'
  if (fallback.value) return '文字讲解模式'
  return '待命'
})

function unwrapResponse(response) {
  return response?.data ?? response ?? {}
}

function normalizeTicket(response) {
  if (response?.code != null && response.code !== 200) {
    const detail = typeof response.data === 'string' ? response.data : ''
    throw new Error(detail || response.msg || '获取数字人签名票据失败')
  }
  const ticket = unwrapResponse(response)
  return {
    signedUrl: ticket.signedUrl || ticket.url,
    appId: ticket.appId || ticket.appid,
    sceneId: ticket.sceneId || ticket.sceneid,
    sceneVersion: ticket.sceneVersion || ticket.sceneversion,
    serverUrl: ticket.serverUrl || ticket.serverurl,
    avatarId: ticket.avatarId || ticket.avatar_id,
    vcn: ticket.vcn,
  }
}

function fail(error) {
  fallback.value = true
  started.value = false
  recording.value = false
  safelyDestroyPlatform()
  const err = error instanceof Error ? error : new Error(String(error || '数字人服务不可用'))
  lastError.value = err.message || '数字人服务不可用'
  console.warn('[CourseAvatar] 降级为文字模式:', err.message)
  emit('error', err)
}

function bindEvents(current, currentGeneration) {
  const active = () => platform === current && instanceGeneration === currentGeneration
  current
    .on(SDKEvents.stream_start, () => {
      if (!active()) return
      started.value = true
      fallback.value = false
      emit('status-change', 'ready')
    })
    .on(SDKEvents.asr, (payload) => {
      if (!active()) return
      const text = payload?.text?.trim()
      if (text) emit('recognized-text', text)
    })
    .on(SDKEvents.disconnected, (error) => {
      if (!active()) return
      started.value = false
      recording.value = false
      emit('status-change', 'disconnected')
      if (error) fail(error)
    })
    .on(SDKEvents.error, (error) => {
      if (!active() || error?.code === 22106) return
      fail(error)
    })

  current.recorder?.on(RecorderEvents.ended, () => {
    if (active()) recording.value = false
  }).on(RecorderEvents.error, (error) => {
    if (!active()) return
    recording.value = false
    emit('error', error)
  })
}

async function start() {
  if (started.value || starting.value) return true
  if (!props.digitalHumanId) {
    fail(new Error('缺少数字人 ID'))
    return false
  }

  starting.value = true
  fallback.value = false
  const currentGeneration = ++instanceGeneration
  try {
    const ticket = normalizeTicket(await getCourseAvatarTicket(props.digitalHumanId))
    if (instanceGeneration !== currentGeneration) return false
    const missingFields = ['signedUrl', 'appId', 'sceneId', 'avatarId'].filter(field => !ticket[field])
    if (missingFields.length) throw new Error(`数字人签名票据缺少：${missingFields.join('、')}`)
    if (!containerRef.value) throw new Error('数字人容器尚未挂载')

    const current = new AvatarPlatform()
    platform = current

    // 🔧 Monkey-patch writeAudio 确保口型同步
    // SDK 内部的 createRecorder 音频处理器不会自动转发 avatar_dispatch，
    // 但服务端需要 interactive_mode=1 才会让数字人配合 TTS 做口型同步 + 表情播报。
    if (!current._writeAudioPatched) {
      const _orig = current.writeAudio.bind(current)
      let _callCount = 0
      current.writeAudio = function (buffer, status, opts) {
        _callCount++
        const injectedOpts = {
          ...(opts || {}),
          avatar_dispatch: {
            interactive_mode: 1,
            enable_action_status: 1,
            ...(opts?.avatar_dispatch || {}),
          },
        }
        if (_callCount <= 3 || _callCount % 50 === 0) {
          console.log(
            `[CourseAvatar writeAudio #${_callCount}] status=${status}, ` +
            `buffer=${buffer?.byteLength || 0}bytes, ` +
            `nlp=${injectedOpts.nlp}, ` +
            `avatar_dispatch=${JSON.stringify(injectedOpts.avatar_dispatch)}`
          )
        }
        return _orig(buffer, status, injectedOpts)
      }
      current._writeAudioPatched = true
      console.log('🔧 [CourseAvatar] ✅ writeAudio 已打补丁（在 createRecorder 之前），avatar_dispatch 已注入')
    }

    current.createRecorder()
    bindEvents(current, currentGeneration)
    const player = current.createPlayer()
    player.on(PlayerEvents.playNotAllowed, () => player.resume?.())

    // 只使用服务端签发的短期 signedUrl，不在前端保存 apiKey/apiSecret。
    current.setApiInfo({
      appId: ticket.appId,
      signedUrl: ticket.signedUrl,
      ...(ticket.sceneId ? { sceneId: ticket.sceneId } : {}),
      ...(ticket.sceneVersion ? { sceneVersion: ticket.sceneVersion } : {}),
      ...(ticket.serverUrl ? { serverUrl: ticket.serverUrl } : {}),
    })
    current.setGlobalParams({
      stream: { protocol: 'xrtc', fps: 25, bitrate: 1500000, alpha: 0 },
      avatar: {
        avatar_id: ticket.avatarId,
        width: 1080,
        height: 1920,
        scale: 1,
        move_h: 0,
        move_v: 0,
        audio_format: 1,
      },
      tts: { vcn: ticket.vcn || 'x4_yiting', speed: 50, pitch: 50, volume: 100 },
      avatar_dispatch: { interactive_mode: 1, enable_action_status: 1, content_analysis: 1 },
      subtitle: { subtitle: 0, font_color: '#ffffff' },
    })
    await current.start({ wrapper: containerRef.value })
    if (instanceGeneration !== currentGeneration) {
      try { current.stop?.() } catch { /* 过期实例已断开时忽略 */ }
      try { current.destroy?.() } catch { /* 过期实例已断开时忽略 */ }
      return false
    }
    started.value = true
    emit('status-change', 'ready')
    return true
  } catch (error) {
    if (instanceGeneration === currentGeneration) {
      safelyDestroyPlatform()
      fail(error)
    }
    return false
  } finally {
    if (instanceGeneration === currentGeneration) starting.value = false
  }
}

async function speak(text) {
  const content = String(text || '').trim()
  if (!content) return false
  if (!started.value) {
    // 背景模式下已降级时保持静默，不反复重试、不弹连接错误，只保留文字回答。
    if (fallback.value && background.value) return false
    if (!(await start())) return false
  }
  try {
    await platform?.writeText(content, {
      avatar_dispatch: { interactive_mode: 1, enable_action_status: 1, content_analysis: 1 },
    })
    return true
  } catch (error) {
    fail(error)
    return false
  }
}

async function interrupt() {
  try {
    await platform?.interrupt()
  } catch (error) {
    emit('error', error)
  }
}

async function startAsr() {
  if (!started.value && !(await start())) return false
  try {
    // NLP 必须关闭：ASR 文本统一交给课程 SSE，避免 SDK NLP 与课程回答并发。
    await platform?.recorder?.startRecord(0, null, { nlp: false })
    recording.value = true
    return true
  } catch (error) {
    recording.value = false
    emit('error', error)
    return false
  }
}

async function stopAsr() {
  try {
    await platform?.recorder?.stopRecord()
  } catch (error) {
    emit('error', error)
  } finally {
    recording.value = false
  }
}

function safelyDestroyPlatform() {
  const current = platform
  platform = null
  try { current?.recorder?.stopRecord?.() } catch { /* SDK 已断开时忽略 */ }
  try { current?.stop?.() } catch { /* SDK 已断开时忽略 */ }
  try { current?.destroy?.() } catch { /* SDK 已断开时忽略 */ }
  started.value = false
  recording.value = false
}

function destroy() {
  instanceGeneration += 1
  safelyDestroyPlatform()
  starting.value = false
}

onBeforeUnmount(destroy)
defineExpose({ start, speak, interrupt, startAsr, stopAsr, destroy, started, recording, fallback })
</script>

<style scoped>
.avatar-stage { position: relative; min-height: 230px; overflow: hidden; border-radius: 16px; background: radial-gradient(circle at 50% 25%, #dbeafe 0, #eff6ff 42%, #f8fafc 100%); border: 1px solid rgba(148,163,184,.25); }
.avatar-stage__media { position: absolute; inset: 0; }
.avatar-stage__placeholder { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; padding: 24px; text-align: center; color: #64748b; }
.avatar-stage__placeholder strong { color: #0f172a; font-size: 16px; }
.avatar-stage__placeholder span { max-width: 260px; font-size: 12px; line-height: 1.6; }
.avatar-stage__placeholder button { margin-top: 8px; height: 36px; padding: 0 18px; border: 0; border-radius: 10px; color: #fff; background: linear-gradient(135deg,#3b82f6,#6366f1); cursor: pointer; box-shadow: 0 5px 14px rgba(59,130,246,.24); }
.avatar-stage__orb { width: 64px; height: 64px; display: grid; place-items: center; border-radius: 20px; color: #3b82f6; background: rgba(255,255,255,.72); box-shadow: 0 10px 30px rgba(59,130,246,.15); }
.avatar-stage__orb svg { width: 34px; height: 34px; }
.avatar-stage__status { position: absolute; top: 12px; left: 12px; display: flex; align-items: center; gap: 6px; padding: 5px 10px; border-radius: 999px; color: #475569; background: rgba(255,255,255,.82); backdrop-filter: blur(10px); font-size: 11px; }
.status-dot { width: 6px; height: 6px; border-radius: 50%; background: #94a3b8; }
.is-ready .status-dot { background: #10b981; box-shadow: 0 0 7px #10b981; }
.is-fallback .status-dot { background: #f59e0b; }

/* 背景模式：铺满聊天区，消息浮在上层；数字人连不上时清晰展示形象占位与状态 */
.avatar-stage.is-background { position: absolute; inset: 0; min-height: 0; border: 0; border-radius: 0; background: #f4f8ff; }
.avatar-stage.is-background .avatar-stage__media { opacity: .22; filter: saturate(.85); }
.avatar-stage__bg-canvas { position: absolute; inset: 0; background-size: cover; background-position: center; opacity: .5; pointer-events: none; }
.avatar-stage__bg-figure { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; padding: 24px; text-align: center; color: #475569; transition: opacity .3s ease; }
.avatar-stage__bg-figure.is-dim { opacity: .35; transform: scale(.9); }
.figure-avatar { position: relative; width: 92px; height: 92px; display: grid; place-items: center; border-radius: 28px; background: rgba(255,255,255,.92); box-shadow: 0 12px 30px rgba(59,130,246,.18); }
.figure-avatar img { width: 64px; height: 64px; object-fit: contain; }
.figure-badge { position: absolute; right: -6px; bottom: -4px; padding: 2px 7px; border-radius: 999px; color: #fff; background: linear-gradient(135deg,#3b82f6,#6366f1); font-size: 10px; font-weight: 700; }
.avatar-stage__bg-figure strong { color: #0f172a; font-size: 16px; }
.figure-caption { max-width: 260px; font-size: 12px; line-height: 1.6; color: #64748b; }
.avatar-stage__bg-figure button { margin-top: 4px; height: 34px; padding: 0 18px; border: 0; border-radius: 10px; color: #fff; background: linear-gradient(135deg,#3b82f6,#6366f1); font-size: 12px; font-weight: 600; cursor: pointer; box-shadow: 0 5px 14px rgba(59,130,246,.24); pointer-events: auto; }
.figure-connecting { margin-top: 4px; font-size: 12px; color: #3b82f6; }
.avatar-stage__bg-status { position: absolute; right: 14px; bottom: 10px; display: flex; align-items: center; gap: 5px; padding: 3px 9px; border-radius: 999px; color: #475569; background: rgba(255,255,255,.82); backdrop-filter: blur(6px); font-size: 10px; pointer-events: none; }
.avatar-stage__bg-status.is-warn .status-dot { background: #f59e0b; }
.avatar-stage__bg-status.is-live .status-dot { background: #10b981; box-shadow: 0 0 7px #10b981; }
</style>
