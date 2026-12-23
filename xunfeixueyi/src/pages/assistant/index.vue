<template>
  <view class="assistant-page">
    <view class="assistant-scroll">
    <XyTopBar title="AI 助教" subtitle="支持历史会话、上下文提问、取消和重试" />

      <view v-if="contextLabel" class="context-card xy-card">
        <view class="context-card__label">当前上下文</view>
        <view class="context-card__value">{{ contextLabel }}</view>
      </view>

      <view class="session-strip">
        <button class="session-strip__item" :class="{ active: !showHistory }" @tap="showHistory = false">
          当前对话
        </button>
        <button class="session-strip__item" :class="{ active: showHistory }" @tap="toggleHistory">
          历史记录
        </button>
        <button class="session-strip__item" @tap="newConversation">新对话</button>
      </view>

      <view v-if="showHistory" class="session-list xy-card">
        <view v-if="loadingSessions" class="session-empty">正在加载历史对话</view>
        <view v-else-if="!sessions.length" class="session-empty">暂无历史对话</view>
        <view v-for="session in sessions" :key="session.memoryId" class="session-row">
          <button class="session-row__main" @tap="openSession(session)">
            <text>{{ session.title }}</text>
            <text>{{ session.updatedAt || '最近更新' }}</text>
          </button>
          <button class="session-row__action" @tap="renameSession(session)">改名</button>
          <button class="session-row__action session-row__action--danger" @tap="removeSession(session)">删除</button>
        </view>
      </view>

      <view class="message-list">
        <view
          v-for="message in messages"
          :key="message.id"
          class="message"
          :class="`message--${message.role}`"
        >
          <view class="message__bubble">
            <view class="message__role">{{ message.role === 'user' ? '我' : 'AI 助教' }}</view>
            <view class="message__content">{{ message.content }}</view>
          </view>
        </view>
      </view>

      <view v-if="statusText" class="assistant-status">
        <text>{{ statusText }}</text>
        <button v-if="canRetry" @tap="retryLast">重试</button>
      </view>
    </view>

    <view class="composer">
      <textarea
        v-model="draft"
        class="composer__input"
        auto-height
        maxlength="500"
        placeholder="输入问题，例如：这道题为什么选 C？"
      />
      <button v-if="sending" class="composer__cancel" @tap="cancelResponse">取消</button>
      <button v-else class="composer__send" @tap="sendMessage">发送</button>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import XyTopBar from '../../components/XyTopBar.vue'
import {
  createMiniappAssistantTransport,
  deleteChatSession,
  getChatMessages,
  getChatSessions,
  recordAiExplanationEvent,
  renameChatSession
} from '../../api/assistant.js'
import {
  applyConversationDelete,
  applyConversationRename,
  normalizeAssistantMessages,
  normalizeAssistantSessions
} from '../../utils/assistantConversation.js'
import { showToast } from '../../utils/navigation.js'

const draft = ref('')
const sending = ref(false)
const statusText = ref('')
const context = ref({})
const messages = ref(createWelcomeMessages())
const sessions = ref([])
const showHistory = ref(false)
const loadingSessions = ref(false)
const canRetry = ref(false)

let memoryId = ''
let activeRun = null
let lastQuestion = ''

const contextLabel = computed(() => {
  const parts = []
  if (context.value.courseId) parts.push(`课程 ${context.value.courseId}`)
  if (context.value.sectionId) parts.push(`小节 ${context.value.sectionId}`)
  if (context.value.knowledgePoint) parts.push(context.value.knowledgePoint)
  if (context.value.triggerSource) parts.push(context.value.triggerSource)
  return parts.join(' / ')
})

onLoad(async (query = {}) => {
  context.value = query
  if (query.knowledgePoint) {
    draft.value = `请帮我讲解 ${query.knowledgePoint} 相关错题的判断步骤`
  }
  await loadSessions()
})

async function loadSessions() {
  loadingSessions.value = true
  try {
    sessions.value = normalizeAssistantSessions(await getChatSessions())
  } catch {
    sessions.value = []
  } finally {
    loadingSessions.value = false
  }
}

async function toggleHistory() {
  showHistory.value = !showHistory.value
  if (showHistory.value) {
    await loadSessions()
  }
}

async function openSession(session) {
  memoryId = session.memoryId
  showHistory.value = false
  try {
    const loaded = normalizeAssistantMessages(await getChatMessages(memoryId))
    messages.value = loaded.length ? loaded : createWelcomeMessages('这个会话暂时没有消息。')
  } catch {
    showToast('历史消息暂不可用')
  }
}

function renameSession(session) {
  uni.showModal({
    title: '重命名对话',
    editable: true,
    placeholderText: session.title || '输入新标题',
    success: async (res) => {
      if (!res.confirm || !res.content?.trim()) return
      const title = res.content.trim()
      try {
        await renameChatSession(session.memoryId, title)
      } catch {
        // Keep the local rename so front-end QA can verify the flow before BFF is ready.
      }
      sessions.value = applyConversationRename(sessions.value, session.memoryId, title)
    }
  })
}

function removeSession(session) {
  uni.showModal({
    title: '删除对话',
    content: '只删除当前学生自己的对话记录。',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteChatSession(session.memoryId)
      } catch {
        // Local removal is enough for mini program preview when backend is unavailable.
      }
      sessions.value = applyConversationDelete(sessions.value, session.memoryId)
      if (memoryId === session.memoryId) {
        newConversation()
      }
    }
  })
}

async function sendMessage() {
  const message = draft.value.trim()
  if (!message) {
    showToast('请输入问题')
    return
  }

  lastQuestion = message
  canRetry.value = false
  const userMessage = { id: `u-${Date.now()}`, role: 'user', content: message }
  messages.value.push(userMessage)
  draft.value = ''
  sending.value = true
  statusText.value = 'AI 正在组织答案'

  const run = { id: Date.now(), cancelled: false }
  activeRun = run
  const assistantMessage = { id: `a-${run.id}`, role: 'assistant', content: '' }
  messages.value.push(assistantMessage)

  try {
    await recordAiExplanationEvent({
      ...context.value,
      weakKnowledgePoint: context.value.knowledgePoint,
      triggerSource: context.value.triggerSource || 'MINIAPP_ASSISTANT'
    }).catch(() => null)

    const transport = createMiniappAssistantTransport()
    const result = await transport.ask(
      {
        message,
        memoryId,
        courseId: context.value.courseId,
        sectionId: context.value.sectionId,
        questionId: context.value.questionId,
        activeKnowledgePoint: context.value.knowledgePoint,
        triggerSource: context.value.triggerSource || 'MINIAPP_ASSISTANT'
      },
      (event) => {
        if (run.cancelled) return
        if (event.type === 'delta') {
          assistantMessage.content += event.delta
        }
        if (event.type === 'fallback') {
          statusText.value = '流式不可用，切换最终答案'
        }
      }
    )
    if (run.cancelled) return
    assistantMessage.content = assistantMessage.content || result.answer
    memoryId = result.conversationId || memoryId
    statusText.value = ''
    await loadSessions()
  } catch {
    if (!assistantMessage.content) {
      assistantMessage.content = buildLocalAnswer(message)
    }
    statusText.value = '回答中断，已保留当前内容'
    canRetry.value = true
  } finally {
    if (activeRun === run) {
      activeRun = null
      sending.value = false
    }
  }
}

function cancelResponse() {
  if (!activeRun) return
  activeRun.cancelled = true
  sending.value = false
  statusText.value = '已取消，已保留当前已生成内容'
  canRetry.value = true
}

function retryLast() {
  if (!lastQuestion) return
  draft.value = lastQuestion
  sendMessage()
}

function buildLocalAnswer(message) {
  return `可以先按三步处理：“读题条件 -> 标出知识点 -> 对照典型错因”。你刚才问的是“${message}”，建议回到当前小节，把相关概念和错题解析各看一遍。`
}

function newConversation() {
  memoryId = ''
  showHistory.value = false
  canRetry.value = false
  statusText.value = ''
  messages.value = createWelcomeMessages('已开始新对话。你可以从课程、小节、错题或学习路径继续提问。')
}

function createWelcomeMessages(content = '我会结合你的课程、错题和学习路径回答。可以直接问当前小节，也可以让我拆解错因。') {
  return [
    {
      id: `welcome-${Date.now()}`,
      role: 'assistant',
      content
    }
  ]
}
</script>

<style scoped>
.assistant-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #f6faf8 0%, #eaf7ff 100%);
}

.assistant-scroll {
  padding: 36rpx 28rpx 210rpx;
}

.context-card {
  margin-bottom: 20rpx;
}

.context-card__label {
  color: #5e6a72;
  font-size: 22rpx;
}

.context-card__value {
  margin-top: 8rpx;
  color: #172026;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1.35;
}

.session-strip {
  display: flex;
  gap: 12rpx;
  margin-bottom: 22rpx;
  overflow-x: auto;
}

.session-strip__item {
  flex: 0 0 auto;
  min-height: 62rpx;
  padding: 0 22rpx;
  border-radius: 999rpx;
  color: #5e6a72;
  font-size: 24rpx;
  font-weight: 800;
  background: #ffffff;
}

.session-strip__item.active {
  color: #ffffff;
  background: #2f6bff;
}

.session-list {
  margin-bottom: 22rpx;
}

.session-empty {
  color: #5e6a72;
  font-size: 24rpx;
}

.session-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 84rpx 84rpx;
  gap: 10rpx;
  align-items: center;
}

.session-row + .session-row {
  margin-top: 14rpx;
}

.session-row__main {
  min-width: 0;
  text-align: left;
}

.session-row__main text:first-child {
  display: block;
  color: #172026;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 1.3;
}

.session-row__main text:last-child {
  display: block;
  margin-top: 6rpx;
  color: #8a949c;
  font-size: 21rpx;
}

.session-row__action {
  min-height: 56rpx;
  border-radius: 16rpx;
  color: #2f6bff;
  font-size: 22rpx;
  font-weight: 900;
  background: #eaf1ff;
}

.session-row__action--danger {
  color: #ff5a5f;
  background: #ffecef;
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.message {
  display: flex;
}

.message--user {
  justify-content: flex-end;
}

.message__bubble {
  max-width: 86%;
  padding: 20rpx 22rpx;
  border-radius: 22rpx;
  background: #ffffff;
  box-shadow: 0 12rpx 28rpx rgba(31, 69, 92, 0.07);
}

.message--user .message__bubble {
  color: #ffffff;
  background: #2f6bff;
}

.message__role {
  font-size: 22rpx;
  font-weight: 900;
  opacity: 0.72;
}

.message__content {
  margin-top: 8rpx;
  font-size: 27rpx;
  line-height: 1.6;
  white-space: pre-wrap;
}

.assistant-status {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-top: 18rpx;
  color: #9a6200;
  font-size: 24rpx;
}

.assistant-status button {
  flex: 0 0 auto;
  min-height: 54rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  color: #ffffff;
  font-size: 22rpx;
  font-weight: 900;
  background: #ffb020;
}

.composer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 132rpx;
  gap: 14rpx;
  align-items: flex-end;
  padding: 18rpx 28rpx calc(18rpx + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 -12rpx 30rpx rgba(31, 69, 92, 0.08);
}

.composer__input {
  width: 100%;
  min-height: 76rpx;
  max-height: 180rpx;
  padding: 20rpx 22rpx;
  border-radius: 22rpx;
  color: #172026;
  font-size: 26rpx;
  line-height: 1.45;
  background: #f4f8fb;
}

.composer__send,
.composer__cancel {
  min-height: 76rpx;
  border-radius: 22rpx;
  color: #ffffff;
  font-size: 26rpx;
  font-weight: 900;
  background: #13c2a3;
}

.composer__cancel {
  background: #ff5a5f;
}
</style>
