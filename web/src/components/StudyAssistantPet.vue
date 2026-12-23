<template>
  <div
      ref="hostRef"
      class="study-pet-host"
      :class="[{ 'is-open': expanded, 'is-dragging': isDragging }, moodClass, panelPlacementClass]"
      :style="hostStyle"
  >
    <transition name="study-pet-panel">
      <section v-if="expanded" class="study-pet-panel" aria-live="polite">
        <div class="panel-header">
          <div class="panel-title">
            <div class="panel-title-line">
              <span>学习助手</span>
              <em v-if="panelState.statusLabel">{{ panelState.statusLabel }}</em>
            </div>
            <strong>{{ panelState.greeting }}</strong>
          </div>
          <button class="icon-button" type="button" title="收起" aria-label="收起学习助手" @click="expanded = false">
            <X :size="15" />
          </button>
        </div>

        <div class="chat-feed" aria-label="今日任务聊天">
          <article
              v-for="bubble in chatMessages"
              :key="bubble.key"
              class="chat-bubble"
              :class="[`tone-${bubble.tone}`, { 'is-task': bubble.kind === 'task' }]"
          >
            <div class="bubble-copy">
              <strong>{{ bubble.title }}</strong>
              <span>{{ bubble.subtitle }}</span>
            </div>
            <div v-if="bubble.kind === 'task'" class="bubble-actions">
              <button
                  v-if="!bubble.done"
                  class="bubble-action done"
                  type="button"
                  title="标记完成"
                  aria-label="标记任务完成"
                  @click="completeDailyTask(bubble.taskId)"
              >
                <Check :size="16" />
              </button>
              <button
                  v-else
                  class="bubble-action"
                  type="button"
                  title="恢复待完成"
                  aria-label="恢复任务为待完成"
                  @click="reopenDailyTask(bubble.taskId)"
              >
                <Undo2 :size="16" />
              </button>
              <button
                  class="bubble-action danger"
                  type="button"
                  title="删除任务"
                  aria-label="删除任务"
                  @click="deleteDailyTask(bubble.taskId)"
              >
                <Trash2 :size="15" />
              </button>
            </div>
            <span v-else-if="bubble.tone === 'done'" class="bubble-status" aria-hidden="true">
              <Check :size="18" />
            </span>
          </article>
        </div>

        <form class="task-composer" @submit.prevent="addDailyTask">
          <input
              v-model="taskInput"
              type="text"
              maxlength="48"
              placeholder="设置今天要完成的任务"
              aria-label="设置今天要完成的任务"
          />
          <button type="submit" :disabled="!canAddTask" title="添加今日任务" aria-label="添加今日任务">
            <Plus :size="16" />
          </button>
        </form>

        <div class="tip-controls" aria-label="学习提示切换">
          <button class="tip-nav" type="button" title="上一条提示" aria-label="上一条学习提示" @click="shiftTip(-1)">
            <ChevronLeft :size="16" />
          </button>
          <span>{{ panelState.activeTip.source === 'backend' ? '后端建议' : '本地提示' }}</span>
          <button class="tip-nav" type="button" title="下一条提示" aria-label="下一条学习提示" @click="shiftTip(1)">
            <ChevronRight :size="16" />
          </button>
        </div>

        <div v-if="panelState.actions.length" class="action-row" aria-label="学习快捷动作">
          <button
              v-for="action in panelState.actions"
              :key="action.key"
              class="action-chip"
              type="button"
              :title="action.title"
              @click="applyAction(action)"
          >
            <component :is="action.iconComponent" :size="14" />
            <span>{{ action.label }}</span>
          </button>
        </div>

        <div class="pet-reply" :class="{ 'is-error': errorText }">{{ replyText }}</div>
      </section>
    </transition>

    <button
        class="study-pet-button"
        type="button"
        title="学习助手"
        aria-label="打开学习助手桌宠"
        :aria-expanded="expanded"
        @pointerdown="startPetDrag"
        @click="handlePetButtonClick"
    >
      <span class="pet-shadow" aria-hidden="true"></span>
      <span class="pet-sprite" aria-hidden="true">
        <span class="pet-cap">
          <span class="pet-cap-top"></span>
          <span class="pet-tassel"></span>
        </span>
        <span class="pet-ear pet-ear-left"></span>
        <span class="pet-ear pet-ear-right"></span>
        <span class="pet-head">
          <span class="pet-face">
            <span class="pet-eye pet-eye-left"></span>
            <span class="pet-eye pet-eye-right"></span>
            <span class="pet-mouth"></span>
          </span>
        </span>
        <span class="pet-arm pet-arm-left"></span>
        <span class="pet-arm pet-arm-right"></span>
        <span class="pet-body">
          <span class="pet-book">
            <span></span>
            <span></span>
          </span>
        </span>
        <span class="pet-foot pet-foot-left"></span>
        <span class="pet-foot pet-foot-right"></span>
      </span>
    </button>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BookOpen, Bot, Check, ChevronLeft, ChevronRight, Plus, RotateCcw, Target, Trash2, Undo2, X } from '@lucide/vue'
import { getStudyAssistantContext, recordStudyAssistantEvent } from '@/api/studyAssistant.js'
import {
  buildStudyAssistantActionEvent,
  buildStudyPetChatMessages,
  buildStudyPetDailyTask,
  buildStudyPetPanelState,
  buildStudyPetTaskSummary,
  clampStudyPetPosition,
  getNextStudyPetTipIndex,
  normalizeStudyAssistantContextResponse,
  normalizeStudyPetDailyTasks,
  normalizeStudyPetPosition,
  removeStudyPetDailyTask,
  resolveStudyAssistantContextQuery,
  STUDY_PET_TIPS,
  STUDY_PET_DAILY_TASK_LIMIT,
  STUDY_PET_DRAG_MARGIN,
  toggleStudyPetDailyTask,
} from './studyAssistantPetModel.js'

const STORAGE_KEY = 'study-assistant-learning-context'
const DAILY_TASK_STORAGE_KEY = 'study-assistant-daily-tasks-v1'
const POSITION_STORAGE_KEY = 'study-assistant-pet-position-v1'
const DRAG_CLICK_THRESHOLD = 5

const iconMap = {
  bot: Bot,
  target: Target,
  review: RotateCcw,
  continue: BookOpen,
}

const route = useRoute()
const router = useRouter()
const hostRef = ref(null)
const expanded = ref(false)
const tipIndex = ref(0)
const replyText = ref('今天先选一个小目标。')
const taskInput = ref('')
const dailyTasks = ref(readStoredDailyTasks())
const petPosition = ref(readStoredPetPosition())
const petMood = ref('idle')
const isDragging = ref(false)
const assistantContext = ref(null)
const liveLearningContext = ref(readStoredLearningContext())
const loading = ref(false)
const errorText = ref('')
let requestId = 0
let moodTimer = 0
let dragState = null
let suppressNextClick = false

const panelState = computed(() => {
  const state = buildStudyPetPanelState({
    tipIndex: tipIndex.value,
    assistantContext: assistantContext.value,
    loading: loading.value,
    error: errorText.value,
  })
  return {
    ...state,
    actions: state.actions.map((action) => ({
      ...action,
      iconComponent: iconMap[action.icon] || BookOpen,
    })),
  }
})

const actionContext = computed(() =>
  assistantContext.value?.learningContext || currentLiveLearningContext() || assistantContext.value || {}
)

const chatMessages = computed(() => buildStudyPetChatMessages({
  panelState: panelState.value,
  tasks: dailyTasks.value,
}))

const taskSummary = computed(() => buildStudyPetTaskSummary(dailyTasks.value))
const moodClass = computed(() => `is-${petMood.value}`)
const hostStyle = computed(() => {
  if (!petPosition.value) return null
  return {
    left: `${petPosition.value.x}px`,
    top: `${petPosition.value.y}px`,
    right: 'auto',
    bottom: 'auto',
  }
})
const panelPlacementClass = computed(() => {
  if (!petPosition.value || typeof window === 'undefined') return ''
  return [
    petPosition.value.x < 430 ? 'panel-opens-right' : '',
    petPosition.value.y < 340 ? 'panel-drops-down' : '',
  ].filter(Boolean)
})
const canAddTask = computed(() =>
  taskInput.value.trim().length > 0 && dailyTasks.value.length < STUDY_PET_DAILY_TASK_LIMIT
)

function handlePetButtonClick(event) {
  if (suppressNextClick) {
    event.preventDefault()
    event.stopPropagation()
    suppressNextClick = false
    return
  }
  expanded.value = !expanded.value
  if (expanded.value) {
    pulsePetMood('happy')
    refreshAssistantContext({ silent: true })
  }
}

function startPetDrag(event) {
  if (event.button !== undefined && event.button !== 0) return
  const rect = hostRef.value?.getBoundingClientRect()
  if (!rect) return
  const startPosition = petPosition.value || { x: rect.left, y: rect.top }
  dragState = {
    pointerId: event.pointerId,
    startClientX: event.clientX,
    startClientY: event.clientY,
    startX: startPosition.x,
    startY: startPosition.y,
    moved: false,
  }
  event.currentTarget?.setPointerCapture?.(event.pointerId)
  window.addEventListener('pointermove', handlePetDragMove)
  window.addEventListener('pointerup', finishPetDrag)
  window.addEventListener('pointercancel', finishPetDrag)
}

function handlePetDragMove(event) {
  if (!dragState || event.pointerId !== dragState.pointerId) return
  const dx = event.clientX - dragState.startClientX
  const dy = event.clientY - dragState.startClientY
  const distance = Math.hypot(dx, dy)
  if (distance < DRAG_CLICK_THRESHOLD && !dragState.moved) return

  dragState.moved = true
  suppressNextClick = true
  isDragging.value = true
  petPosition.value = clampStudyPetPosition(
    { x: dragState.startX + dx, y: dragState.startY + dy },
    getPositionClampOptions()
  )
}

function finishPetDrag(event) {
  if (!dragState || event.pointerId !== dragState.pointerId) return
  window.removeEventListener('pointermove', handlePetDragMove)
  window.removeEventListener('pointerup', finishPetDrag)
  window.removeEventListener('pointercancel', finishPetDrag)
  if (dragState.moved && petPosition.value) {
    persistPetPosition(petPosition.value)
    replyText.value = '位置已调整。'
  }
  dragState = null
  window.setTimeout(() => {
    isDragging.value = false
  }, 0)
}

function shiftTip(step) {
  tipIndex.value = getNextStudyPetTipIndex(
    tipIndex.value,
    step,
    panelState.value.tipsTotal || STUDY_PET_TIPS.length,
  )
  pulsePetMood('thinking')
}

async function applyAction(action) {
  replyText.value = action.response || action.label || '已收到学习动作。'
  pulsePetMood('working')
  if (action.source !== 'backend') return

  await persistAssistantAction(action)

  if (action.route) {
    router.push(action.route)
    return
  }

  window.dispatchEvent(new CustomEvent('study-assistant-action', {
    detail: {
      action,
      context: actionContext.value,
      assistantContext: assistantContext.value,
    },
  }))

  replyText.value = action.actionType === 'ASK_COURSE_AGENT'
    ? '已发送给课程数字人助教。'
    : '已按建议同步到学习工作区。'
  pulsePetMood('happy')
}

function setDailyTasks(tasks) {
  dailyTasks.value = normalizeStudyPetDailyTasks(tasks)
  persistDailyTasks(dailyTasks.value)
}

function addDailyTask() {
  const task = buildStudyPetDailyTask({ text: taskInput.value })
  if (!task) return
  if (dailyTasks.value.length >= STUDY_PET_DAILY_TASK_LIMIT) {
    replyText.value = `今天最多设置 ${STUDY_PET_DAILY_TASK_LIMIT} 个任务，先完成几个再加。`
    pulsePetMood('thinking')
    return
  }
  setDailyTasks([...dailyTasks.value, task])
  taskInput.value = ''
  replyText.value = `已加入今日任务：${task.text}`
  expanded.value = true
  pulsePetMood('working')
}

function completeDailyTask(taskId) {
  const task = dailyTasks.value.find((item) => item.id === taskId)
  const nextTasks = toggleStudyPetDailyTask(dailyTasks.value, taskId, true)
  setDailyTasks(nextTasks)
  const nextSummary = buildStudyPetTaskSummary(nextTasks)
  replyText.value = nextSummary.completed
    ? '今天的任务都完成了。'
    : `已完成：${task?.text || '今日任务'}`
  pulsePetMood(nextSummary.completed ? 'happy' : 'working')
}

function reopenDailyTask(taskId) {
  const task = dailyTasks.value.find((item) => item.id === taskId)
  setDailyTasks(toggleStudyPetDailyTask(dailyTasks.value, taskId, false))
  replyText.value = `已恢复待完成：${task?.text || '今日任务'}`
  pulsePetMood('thinking')
}

function deleteDailyTask(taskId) {
  const task = dailyTasks.value.find((item) => item.id === taskId)
  setDailyTasks(removeStudyPetDailyTask(dailyTasks.value, taskId))
  replyText.value = task ? `已移除：${task.text}` : '已移除任务。'
  pulsePetMood(taskSummary.value.pending ? 'thinking' : 'idle')
}

function pulsePetMood(mood) {
  petMood.value = mood
  window.clearTimeout(moodTimer)
  moodTimer = window.setTimeout(() => {
    petMood.value = 'idle'
  }, 1400)
}

async function persistAssistantAction(action) {
  const event = buildStudyAssistantActionEvent({
    action,
    context: actionContext.value,
  })
  if (!event.courseId || !event.sectionId) return
  try {
    await recordStudyAssistantEvent(event)
  } catch (error) {
    console.warn('[StudyAssistantPet] 学习助手事件记录失败:', error)
  }
}

function currentLiveLearningContext() {
  return route.name === 'student-course-workspace' ? liveLearningContext.value : null
}

async function refreshAssistantContext({ silent = false } = {}) {
  if (!localStorage.getItem('token')) return
  const currentRequestId = ++requestId
  if (!silent) loading.value = true
  errorText.value = ''
  try {
    const response = await getStudyAssistantContext(resolveStudyAssistantContextQuery({
      route,
      context: currentLiveLearningContext(),
    }))
    if (currentRequestId !== requestId) return
    assistantContext.value = normalizeStudyAssistantContextResponse(response)
    tipIndex.value = 0
    if (assistantContext.value?.tips?.[0]?.text) {
      replyText.value = assistantContext.value.tips[0].text
    }
  } catch (error) {
    if (currentRequestId !== requestId) return
    assistantContext.value = null
    errorText.value = '真实学习接口暂时不可用。'
    replyText.value = errorText.value
    console.warn('[StudyAssistantPet] 学习助手上下文加载失败:', error)
  } finally {
    if (currentRequestId === requestId) loading.value = false
  }
}

function readStoredLearningContext() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function readStoredDailyTasks() {
  try {
    const raw = localStorage.getItem(DAILY_TASK_STORAGE_KEY)
    const payload = raw ? JSON.parse(raw) : null
    return normalizeStudyPetDailyTasks(Array.isArray(payload) ? payload : payload?.tasks)
  } catch {
    return []
  }
}

function readStoredPetPosition() {
  if (typeof window === 'undefined') return null
  try {
    const raw = localStorage.getItem(POSITION_STORAGE_KEY)
    const payload = raw ? JSON.parse(raw) : null
    return normalizeStudyPetPosition(payload, getPositionClampOptions())
  } catch {
    return null
  }
}

function persistPetPosition(position) {
  try {
    localStorage.setItem(POSITION_STORAGE_KEY, JSON.stringify(position))
  } catch (error) {
    console.warn('[StudyAssistantPet] 桌宠位置保存失败:', error)
  }
}

function getViewportSize() {
  return {
    width: window.innerWidth || document.documentElement.clientWidth || 0,
    height: window.innerHeight || document.documentElement.clientHeight || 0,
  }
}

function getPetSize() {
  const rect = hostRef.value?.getBoundingClientRect()
  return {
    width: rect?.width || 96,
    height: rect?.height || 112,
  }
}

function getPositionClampOptions() {
  return {
    viewport: getViewportSize(),
    size: getPetSize(),
    margin: STUDY_PET_DRAG_MARGIN,
  }
}

function clampStoredPetPosition() {
  if (!petPosition.value) return
  const nextPosition = clampStudyPetPosition(petPosition.value, getPositionClampOptions())
  if (!nextPosition) return
  petPosition.value = nextPosition
  persistPetPosition(nextPosition)
}

function persistDailyTasks(tasks) {
  try {
    localStorage.setItem(DAILY_TASK_STORAGE_KEY, JSON.stringify({
      tasks,
      updatedAt: Date.now(),
    }))
  } catch (error) {
    console.warn('[StudyAssistantPet] 今日任务保存失败:', error)
  }
}

function handleLearningContextBroadcast(event) {
  liveLearningContext.value = event.detail || null
  refreshAssistantContext({ silent: true })
}

watch(() => route.fullPath, () => {
  if (route.name !== 'student-course-workspace') {
    liveLearningContext.value = null
  } else {
    liveLearningContext.value = readStoredLearningContext()
  }
  refreshAssistantContext()
}, { immediate: true })

onMounted(() => {
  window.addEventListener('study-assistant-context', handleLearningContextBroadcast)
  window.addEventListener('resize', clampStoredPetPosition)
  clampStoredPetPosition()
})

onUnmounted(() => {
  window.removeEventListener('study-assistant-context', handleLearningContextBroadcast)
  window.removeEventListener('resize', clampStoredPetPosition)
  window.removeEventListener('pointermove', handlePetDragMove)
  window.removeEventListener('pointerup', finishPetDrag)
  window.removeEventListener('pointercancel', finishPetDrag)
  window.clearTimeout(moodTimer)
})
</script>

<style scoped>
.study-pet-host,
.study-pet-host * {
  box-sizing: border-box;
}

.study-pet-host {
  position: fixed;
  right: 34px;
  bottom: 30px;
  z-index: 2200;
  width: 96px;
  height: 112px;
  pointer-events: none;
}

.study-pet-button,
.study-pet-panel {
  pointer-events: auto;
}

.study-pet-button {
  position: relative;
  width: 96px;
  height: 112px;
  border: 0;
  padding: 0;
  display: grid;
  place-items: end center;
  background: transparent;
  cursor: pointer;
  touch-action: none;
  -webkit-tap-highlight-color: transparent;
}

.study-pet-button:hover {
  cursor: grab;
}

.study-pet-host.is-dragging .study-pet-button,
.study-pet-host.is-dragging .study-pet-button:hover {
  cursor: grabbing;
}

.study-pet-button:focus-visible,
.icon-button:focus-visible,
.tip-nav:focus-visible,
.action-chip:focus-visible,
.bubble-action:focus-visible,
.task-composer input:focus,
.task-composer button:focus-visible {
  outline: 3px solid rgba(14, 165, 233, 0.4);
  outline-offset: 3px;
}

.pet-shadow {
  position: absolute;
  left: 17px;
  bottom: 3px;
  width: 62px;
  height: 13px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.22);
  filter: blur(5px);
}

.pet-sprite {
  position: relative;
  width: 88px;
  height: 102px;
  display: block;
  transform-origin: 50% 100%;
  image-rendering: pixelated;
  animation: study-pet-idle 3.8s ease-in-out infinite;
}

.pet-head,
.pet-ear,
.pet-body,
.pet-arm,
.pet-foot,
.pet-cap-top {
  position: absolute;
  border: 3px solid #11204f;
  box-shadow: 0 2px 0 rgba(17, 32, 79, 0.28);
}

.pet-cap {
  position: absolute;
  left: 17px;
  top: 5px;
  width: 56px;
  height: 25px;
  z-index: 6;
}

.pet-cap-top {
  left: 4px;
  top: 5px;
  width: 50px;
  height: 14px;
  border-radius: 4px;
  background: linear-gradient(180deg, #1e2d6d 0%, #17245a 100%);
  transform: rotate(-3deg);
}

.pet-cap-top::before {
  content: '';
  position: absolute;
  left: 15px;
  top: 8px;
  width: 22px;
  height: 9px;
  border: 3px solid #11204f;
  border-top: 0;
  border-radius: 0 0 4px 4px;
  background: #2c5cf3;
}

.pet-tassel {
  position: absolute;
  right: 7px;
  top: 18px;
  width: 3px;
  height: 18px;
  background: #ffd166;
  box-shadow: 0 0 0 2px #11204f;
}

.pet-tassel::after {
  content: '';
  position: absolute;
  left: -4px;
  bottom: -7px;
  width: 11px;
  height: 9px;
  border: 2px solid #11204f;
  border-radius: 3px;
  background: #ffd166;
}

.pet-head {
  left: 18px;
  top: 25px;
  width: 54px;
  height: 42px;
  z-index: 5;
  border-radius: 13px;
  background:
      linear-gradient(135deg, rgba(255, 255, 255, 0.24), transparent 42%),
      linear-gradient(180deg, #76a7ff 0%, #3c67ee 55%, #2546bb 100%);
}

.pet-head::before,
.pet-head::after {
  content: '';
  position: absolute;
  top: -9px;
  width: 16px;
  height: 16px;
  border: 3px solid #11204f;
  border-radius: 6px;
  background: #76a7ff;
}

.pet-head::before {
  left: 3px;
}

.pet-head::after {
  right: 3px;
}

.pet-ear {
  top: 39px;
  width: 14px;
  height: 22px;
  border-radius: 6px;
  background: #4d79f4;
  z-index: 3;
}

.pet-ear-left {
  left: 10px;
}

.pet-ear-right {
  right: 10px;
}

.pet-face {
  position: absolute;
  left: 9px;
  top: 10px;
  width: 31px;
  height: 20px;
  border: 3px solid #11204f;
  border-radius: 6px;
  background: #13245c;
  box-shadow: inset 0 0 10px rgba(88, 232, 255, 0.18);
}

.pet-eye {
  position: absolute;
  top: 6px;
  width: 7px;
  height: 4px;
  border-bottom: 3px solid #7cf6ff;
  border-radius: 0 0 7px 7px;
  animation: pet-blink 5.4s infinite;
}

.pet-eye-left {
  left: 5px;
}

.pet-eye-right {
  right: 5px;
}

.pet-mouth {
  position: absolute;
  left: 12px;
  bottom: 3px;
  width: 7px;
  height: 2px;
  background: #7cf6ff;
  opacity: 0.7;
}

.pet-body {
  left: 24px;
  top: 63px;
  width: 40px;
  height: 29px;
  z-index: 4;
  border-radius: 9px 9px 11px 11px;
  background: linear-gradient(180deg, #4f79fb 0%, #2d54d9 100%);
}

.pet-body::before {
  content: '';
  position: absolute;
  left: 17px;
  top: -4px;
  width: 6px;
  height: 5px;
  background: #11204f;
}

.pet-book {
  position: absolute;
  left: 9px;
  top: 10px;
  display: flex;
  gap: 2px;
}

.pet-book span {
  width: 9px;
  height: 8px;
  border: 2px solid #11204f;
  background: #dff7ff;
}

.pet-book span:first-child {
  border-radius: 2px 0 0 3px;
  transform: skewY(8deg);
}

.pet-book span:last-child {
  border-radius: 0 2px 3px 0;
  transform: skewY(-8deg);
}

.pet-arm {
  top: 68px;
  width: 15px;
  height: 27px;
  border-radius: 7px;
  background: #4976f4;
  z-index: 2;
}

.pet-arm-left {
  left: 15px;
  transform: rotate(18deg);
}

.pet-arm-right {
  right: 15px;
  transform: rotate(-18deg);
}

.pet-foot {
  top: 87px;
  width: 18px;
  height: 13px;
  border-radius: 5px;
  background: #365edc;
  z-index: 3;
}

.pet-foot-left {
  left: 22px;
  transform: rotate(-10deg);
}

.pet-foot-right {
  right: 22px;
  transform: rotate(10deg);
}

.study-pet-panel {
  position: absolute;
  right: calc(100% + 12px);
  bottom: 11px;
  width: min(382px, calc(100vw - 144px));
  padding: 14px;
  border: 1px solid rgba(148, 163, 184, 0.22);
  border-radius: 8px;
  background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 251, 255, 0.94)),
      radial-gradient(circle at 18% 0%, rgba(34, 211, 238, 0.14), transparent 38%);
  box-shadow:
      0 18px 46px rgba(15, 23, 42, 0.15),
      0 1px 0 rgba(255, 255, 255, 0.9) inset;
  backdrop-filter: blur(16px);
}

.study-pet-host.panel-opens-right .study-pet-panel {
  right: auto;
  left: calc(100% + 12px);
}

.study-pet-host.panel-drops-down .study-pet-panel {
  top: 0;
  bottom: auto;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.panel-title {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.panel-title-line {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
}

.panel-title-line span {
  font-size: 12px;
  font-weight: 700;
  color: #2563eb;
}

.panel-title-line em {
  padding: 2px 6px;
  border: 1px solid rgba(37, 99, 235, 0.16);
  border-radius: 999px;
  background: rgba(239, 246, 255, 0.8);
  color: #475569;
  font-size: 11px;
  line-height: 1.2;
  font-style: normal;
  font-weight: 700;
}

.panel-title strong {
  font-size: 15px;
  line-height: 1.35;
  color: #14213d;
  font-weight: 800;
}

.chat-feed {
  margin-top: 12px;
  display: grid;
  gap: 9px;
}

.chat-bubble {
  min-height: 58px;
  padding: 11px 12px 11px 16px;
  border: 1px solid rgba(226, 232, 240, 0.82);
  border-radius: 999px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow:
      0 12px 26px rgba(15, 23, 42, 0.11),
      inset 0 1px 0 rgba(255, 255, 255, 0.92);
}

.chat-bubble.tone-working {
  border-color: rgba(59, 130, 246, 0.22);
}

.chat-bubble.tone-pending {
  border-color: rgba(250, 204, 21, 0.32);
}

.chat-bubble.tone-done {
  border-color: rgba(34, 197, 94, 0.24);
}

.chat-bubble.tone-empty {
  border-style: dashed;
  background: rgba(248, 250, 252, 0.92);
}

.chat-bubble.tone-tip {
  min-height: 50px;
  background: rgba(239, 246, 255, 0.92);
  border-color: rgba(191, 219, 254, 0.86);
}

.bubble-copy {
  min-width: 0;
  display: grid;
  gap: 2px;
}

.bubble-copy strong {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #111827;
  font-size: 14px;
  line-height: 1.25;
  font-weight: 850;
}

.bubble-copy span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.25;
  font-weight: 650;
}

.bubble-actions {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.bubble-action,
.bubble-status {
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 999px;
  display: inline-grid;
  place-items: center;
  color: #64748b;
  background: #eef2f7;
}

.bubble-action {
  cursor: pointer;
  transition: transform 0.16s ease, background 0.16s ease, color 0.16s ease;
}

.bubble-action:hover {
  color: #1d4ed8;
  background: #dbeafe;
  transform: translateY(-1px);
}

.bubble-action.done,
.bubble-status {
  color: #16a34a;
  background: #dcfce7;
}

.bubble-action.danger:hover {
  color: #dc2626;
  background: #fee2e2;
}

.task-composer {
  margin-top: 12px;
  height: 42px;
  padding: 4px;
  border: 1px solid rgba(148, 163, 184, 0.24);
  border-radius: 8px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 34px;
  gap: 6px;
  background: #ffffff;
}

.task-composer input {
  min-width: 0;
  border: 0;
  padding: 0 9px;
  color: #1f2937;
  background: transparent;
  font-size: 13px;
  font-weight: 650;
}

.task-composer input::placeholder {
  color: #94a3b8;
}

.task-composer button {
  width: 34px;
  height: 32px;
  border: 0;
  border-radius: 7px;
  display: inline-grid;
  place-items: center;
  color: #ffffff;
  background: #2563eb;
  cursor: pointer;
}

.task-composer button:disabled {
  color: #94a3b8;
  background: #e2e8f0;
  cursor: not-allowed;
}

.tip-controls {
  margin-top: 10px;
  display: inline-grid;
  grid-template-columns: 28px auto 28px;
  align-items: center;
  gap: 8px;
}

.tip-controls span {
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
}

.icon-button,
.tip-nav {
  width: 28px;
  height: 28px;
  border: 1px solid rgba(148, 163, 184, 0.26);
  border-radius: 7px;
  display: inline-grid;
  place-items: center;
  color: #475569;
  background: rgba(255, 255, 255, 0.78);
  cursor: pointer;
  transition: transform 0.16s ease, border-color 0.16s ease, color 0.16s ease;
}

.icon-button:hover,
.tip-nav:hover {
  color: #1d4ed8;
  border-color: rgba(37, 99, 235, 0.32);
  transform: translateY(-1px);
}

.action-row {
  margin-top: 12px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.action-chip {
  min-width: 0;
  height: 34px;
  border: 1px solid rgba(148, 163, 184, 0.24);
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  color: #334155;
  background: #ffffff;
  font-size: 12px;
  font-weight: 750;
  cursor: pointer;
  transition: transform 0.16s ease, border-color 0.16s ease, color 0.16s ease, box-shadow 0.16s ease;
}

.action-chip span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.action-chip:hover {
  color: #1d4ed8;
  border-color: rgba(37, 99, 235, 0.35);
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.09);
  transform: translateY(-1px);
}

.pet-reply {
  margin-top: 11px;
  min-height: 34px;
  padding: 8px 10px;
  border-left: 3px solid #22c55e;
  border-radius: 6px;
  background: #f8fafc;
  color: #475569;
  font-size: 12px;
  line-height: 1.45;
  font-weight: 620;
}

.pet-reply.is-error {
  border-left-color: #ef4444;
  color: #991b1b;
  background: #fef2f2;
}

.study-pet-panel-enter-active,
.study-pet-panel-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.study-pet-panel-enter-from,
.study-pet-panel-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.96);
}

@keyframes study-pet-idle {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  45% {
    transform: translateY(-5px) rotate(-1deg);
  }
  70% {
    transform: translateY(-2px) rotate(1deg);
  }
}

@keyframes pet-blink {
  0%, 42%, 46%, 100% {
    height: 4px;
    border-bottom-width: 3px;
  }
  44% {
    height: 1px;
    border-bottom-width: 1px;
  }
}

.study-pet-host.is-happy .pet-sprite {
  animation: pet-hop 0.72s ease-in-out 2;
}

.study-pet-host.is-thinking .pet-sprite {
  animation: pet-think 1.05s ease-in-out infinite;
}

.study-pet-host.is-working .pet-arm-right {
  animation: pet-wave 0.58s ease-in-out 3;
  transform-origin: 50% 8%;
}

.study-pet-host.is-happy .pet-mouth {
  left: 10px;
  bottom: 1px;
  width: 12px;
  height: 7px;
  border-bottom: 3px solid #7cf6ff;
  border-radius: 0 0 12px 12px;
  background: transparent;
}

@keyframes pet-hop {
  0%, 100% {
    transform: translateY(0) rotate(0deg) scale(1);
  }
  45% {
    transform: translateY(-9px) rotate(-2deg) scale(1.03);
  }
}

@keyframes pet-think {
  0%, 100% {
    transform: translateY(0) rotate(-2deg);
  }
  50% {
    transform: translateY(-3px) rotate(2deg);
  }
}

@keyframes pet-wave {
  0%, 100% {
    transform: rotate(-18deg);
  }
  50% {
    transform: rotate(-42deg) translateY(-2px);
  }
}

@media (max-width: 720px) {
  .study-pet-host {
    right: 14px;
    bottom: 16px;
    width: 82px;
    height: 96px;
  }

  .study-pet-panel {
    right: 0;
    left: auto;
    top: auto;
    bottom: 101px;
    width: min(330px, calc(100vw - 28px));
  }

  .study-pet-host.panel-opens-right .study-pet-panel,
  .study-pet-host.panel-drops-down .study-pet-panel {
    right: 0;
    left: auto;
    top: auto;
    bottom: 101px;
  }

  .study-pet-button {
    width: 82px;
    height: 96px;
  }

  .pet-sprite {
    transform: scale(0.84);
  }

  .action-row {
    grid-template-columns: 1fr;
  }

  .chat-bubble {
    border-radius: 18px;
    grid-template-columns: minmax(0, 1fr);
  }

  .bubble-actions {
    justify-content: flex-end;
  }
}

@media (prefers-reduced-motion: reduce) {
  .pet-sprite,
  .pet-eye,
  .pet-arm-right,
  .study-pet-panel-enter-active,
  .study-pet-panel-leave-active {
    animation: none;
    transition: none;
  }
}
</style>
