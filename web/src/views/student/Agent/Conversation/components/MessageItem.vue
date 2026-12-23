<template>
  <McBubble v-if="message.role === 'user'"
            align="right"
            avatarPosition="top"
            class="user-bubble"
  >
    <template #avatar>
      <div class="avatar-wrapper user-avatar">
        <img :src="userAvatar || '@/assets/logoFold.png'" alt="user" />
        <span>{{ userNickname || '你' }}</span>
      </div>
    </template>
    <div class="user-message-body">
      <div v-if="message.attachments && message.attachments.length" class="msg-attachments-preview">
        <div
            v-for="(att, aIdx) in message.attachments"
            :key="aIdx"
            class="msg-att-chip"
            :class="att.isImage ? 'is-image' : 'is-file'"
        >
          <img v-if="att.isImage" :src="att.previewUrl" :alt="att.name" class="msg-att-img" />
          <template v-else>
            <span class="msg-att-file-icon">{{ getFileIcon(att.name) }}</span>
            <span class="msg-att-name">{{ att.name }}</span>
          </template>
        </div>
      </div>
      <div class="user-text">{{ message.content }}</div>
    </div>
  </McBubble>

  <McBubble
      v-else
      class="assistant-message"
      :avatarConfig="modelAvatar"
      avatarPosition="top"
  >
    <template #avatar>
      <div class="avatar-wrapper model-avatar">
        <div class="agent-avatar-icon">
          <svg v-if="(message.mode === 'chat' || !message.mode) && (message.model === 'qwen' || !message.model)"
               class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-tongyi"></use>
          </svg>
          <svg v-else-if="(message.mode === 'chat' || !message.mode) && message.model === 'spark'"
               class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-xunfeichatgpt"></use>
          </svg>
          <svg v-else-if="message.mode === 'resource'"
               class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-icon_home_learningresources"></use>
          </svg>
          <svg v-else-if="message.mode === 'ppt'"
               class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-ppt"></use>
          </svg>
          <svg v-else-if="message.mode === 'mindmap'"
               class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-shezhi"></use>
          </svg>
          <svg v-else class="icon iconfont-svg agent-icon" aria-hidden="true">
            <use xlink:href="#icon-tongyi"></use>
          </svg>
        </div>
        <span>{{ agentName }}</span>
      </div>
    </template>

    <!-- ===== 思维链处理进度 ===== -->
    <ChainOfThought
        v-if="message.chainOfThought?.steps?.length"
        :steps="message.chainOfThought.steps"
        :sources="message.chainOfThought.sources"
        :initial-expanded="message.loading"
        class="cot-section"
    />

    <!-- 加载中占位 -->
    <div v-if="message.loading && !message.content && !message.resources" class="thinking-loading">
      <span class="dot-loader">
        <span class="dot"></span>
        <span class="dot"></span>
        <span class="dot"></span>
      </span>
      <span>思考中...</span>
    </div>

    <!-- 资源推荐消息 -->
    <div v-if="message.type === 'resource' && (message.content || message.resources || !message.loading)" class="resource-answer-wrapper">
      <!-- 打字中：渐进渲染文本内容 -->
      <MarkdownCardWithActions
          v-if="message.typing && message.content"
          :key="`resource-typing-${message.renderKey || ''}`"
          :content="message.content"
          :typing="true"
          :typingOptions="typingOptions"
          :enableMermaid="false"
          :theme="markdownTheme"
      />
      <!-- 打字完成：完整展示 -->
      <ResourceCard
          v-else
          :content="message.content"
          :resources="message.resources"
          :loading="message.loading"
          :markdown-theme="markdownTheme"
      />
      <McToolbar
          v-if="!message.loading && !message.typing"
          :items="toolbarItems"
          class="message-toolbar"
      />
    </div>

    <!-- 普通 AI 消息 -->
    <div v-if="message.type !== 'resource' && (message.content || !message.loading)" class="answer-content">
      <!-- 打字中：单个 McMarkdownCard，内容稳定追加，打字机不重置 -->
      <MarkdownCardWithActions
          v-if="message.typing && message.content"
          :key="`typing-${message.renderKey || ''}`"
          :content="message.content"
          :typing="true"
          :typingOptions="typingOptions"
          :enableMermaid="false"
          :theme="markdownTheme"
      />
      <!-- 打字完成：分段渲染，禁用 typing 使各组件直接展示完整内容 -->
      <template v-else v-for="(seg, si) in contentSegments" :key="`seg-${si}`">
        <MarkdownCardWithActions
            v-if="seg.type === 'text'"
            :content="seg.content"
            :typing="false"
            :typingOptions="typingOptions"
            :enableMermaid="false"
            :theme="markdownTheme"
        />
        <MermaidBlock
            v-else-if="seg.type === 'mermaid'"
            :code="seg.content"
            :theme="markdownTheme"
        />
        <HtmlPreviewBlock
            v-else-if="seg.type === 'code' && isRenderableHtml(seg.language, seg.content)"
            :code="seg.content"
            :theme="markdownTheme"
        />
        <CodeBlock
            v-else-if="seg.type === 'code'"
            :code="seg.content"
            :language="seg.language"
        />
        <DataTable
            v-else-if="seg.type === 'table'"
            :headers="seg.headers"
            :rows="seg.rows"
            :markdown-theme="markdownTheme"
        />
      </template>
      <div v-if="!message.typing && !contentSegments.length" class="assistant-empty">暂无可展示内容</div>
      <div class="message-footer">
        <McToolbar
            v-if="!message.loading && !message.typing"
            :items="toolbarItems"
            class="message-toolbar"
        />
        <span v-if="message.tokenUsage && message.tokenUsage.total != null" class="token-badge"
              :title="tokenTooltip">
          <svg class="token-icon" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" />
          </svg>
          本次 {{ formatNumber(message.tokenUsage.total) }} tokens
        </span>
      </div>
    </div>
  </McBubble>
</template>

<script setup>
import { computed } from 'vue';
import { McBubble, McToolbar } from '@matechat/core';
import ResourceCard from './ResourceCard.vue';
import ChainOfThought from './ChainOfThought.vue';
import CodeBlock from './CodeBlock.vue';
import HtmlPreviewBlock from './HtmlPreviewBlock.vue';
import DataTable from './DataTable.vue';
import MermaidBlock from './MermaidBlock.vue';
import MarkdownCardWithActions from './MarkdownCardWithActions.vue';
import { getAgentName, getFileIcon, isRenderableHtml, parseMarkdownSegments } from '../utils.js';

const props = defineProps({
  message: { type: Object, required: true },
  index: { type: Number, required: true },
  isPlaying: { type: Boolean, default: false },
  userAvatar: { type: String, default: '' },
  userNickname: { type: String, default: '' },
  markdownTheme: { type: String, default: 'light' },
  toolbarItems: { type: Array, default: () => [] },
});

const emit = defineEmits(['regenerate', 'toggle-voice']);

const modelAvatar = { src: '@/assets/logoFold.png', name: 'AI助手' };
const typingOptions = { style: 'gradient', interval: 30, step: [1, 3] };

const agentName = computed(() => getAgentName(props.message));

const tokenTooltip = computed(() => {
  const t = props.message.tokenUsage || {};
  return `本次对话消耗：输入 ${formatNumber(t.input)} / 输出 ${formatNumber(t.output)} / 合计 ${formatNumber(t.total)} tokens（模型调用 ${t.calls || 1} 次）`;
});

function formatNumber(n) {
  return Number(n || 0).toLocaleString('zh-CN');
}

// 将 Markdown 内容拆分为「文本段」「代码块段」「表格段」
const contentSegments = computed(() => {
  const md = typeof props.message.content === 'string' ? props.message.content : '';
  if (!md) return [];
  return parseMarkdownSegments(md);
});
</script>

<style scoped>
/* 用户消息附件 */
.user-message-body {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.msg-attachments-preview {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
  max-width: 420px;
}

.msg-att-chip {
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);

  &.is-image {
    width: 80px; height: 80px;
    .msg-att-img { width: 100%; height: 100%; object-fit: cover; display: block; }
  }

  &.is-file {
    display: flex;
    align-items: center;
    gap: 6px;
    background: rgba(255,255,255,0.9);
    border: 1px solid #e2e8f0;
    padding: 6px 10px;
    font-size: 12px;
    color: #475569;
    .msg-att-file-icon { font-size: 16px; }
    .msg-att-name { max-width: 120px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  }
}

/* 用户文本 */
.user-text {
  font-size: 15px;
  line-height: 1.7;
  color: #1e293b;
  white-space: pre-wrap;
}

/* 头像 */
.avatar-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  img { width: 36px; height: 36px; border-radius: 50%; object-fit: cover; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }
  span { font-size: 12px; color: #94a3b8; }
}

.agent-avatar-icon {
  width: 36px; height: 36px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid #e8ecf0;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 2px 8px rgba(0,0,0,0.07);
  flex-shrink: 0;
}

.agent-icon {
  width: 24px !important; height: 24px !important;
}

/* 思维链间距 */
.cot-section {
  margin-bottom: 8px;
}

/* 思考中动画 */
.thinking-loading {
  display: flex; align-items: center; gap: 12px;
  color: #64748b; font-size: 14px; padding: 8px 0;
}

.dot-loader .dot {
  display: inline-block; width: 6px; height: 6px;
  background: #3b82f6; border-radius: 50%; margin-right: 4px;
  animation: pulse 1.4s infinite ease-in-out;
}
.dot-loader .dot:nth-child(2) { animation-delay: 0.2s; }
.dot-loader .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes pulse {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1.2); opacity: 1; }
}

/* 回答内容 */
.answer-content {
  width: 830px;
  max-width: 100%;
  min-width: 830px;
}

.resource-answer-wrapper {
  width: 100%;
  max-width: 820px;
}

.answer-content :deep(.markdown-body) {
  font-size: 15.5px; line-height: 1.75; color: #0f172a;
  letter-spacing: 0.1px; max-width: 100% !important; background: transparent !important;
}

.answer-content :deep(ul),
.answer-content :deep(ol) { margin: 6px 0; padding-left: 22px; }
.answer-content :deep(li) { margin: 4px 0; line-height: 1.7; }

.assistant-empty {
  display: inline-flex;
  align-items: center;
  min-height: 36px;
  padding: 8px 12px;
  border-radius: 8px;
  background: #f8fafc;
  color: #64748b;
  font-size: 13px;
}

.message-toolbar { margin-top: 12px; opacity: 1 !important; transition: none; }

.message-footer { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; }
.token-badge {
  display: inline-flex; align-items: center; gap: 5px;
  margin-top: 12px; padding: 3px 9px; border-radius: 12px;
  background: #f1f5f9; color: #64748b; font-size: 12px;
  cursor: default; user-select: none;
}
.token-icon { width: 13px; height: 13px; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }

/* AI 消息 Bubble 覆盖 */
.assistant-message :deep(.mc-bubble__content),
.assistant-message :deep(.mc-bubble-content),
.assistant-message :deep(.bubble-content) {
  background: #ffffff !important; border: none !important;
}

.assistant-message :deep(p) { line-height: 1.7!important; margin: 6px 0 !important; }
.assistant-message :deep(li) { margin: 8px 0 !important; }
.assistant-message :deep(ol) { padding-left: 20px; margin: 8px 0; }

.assistant-message :deep(table) {
  width: 100%; border-collapse: collapse; margin: 16px 0; font-size: 13.5px; line-height: 1.6;
  border-radius: 12px; overflow: hidden; box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  border: 1px solid #e8ecf1;
}
.assistant-message :deep(thead) { background: #f8fafc; }
.assistant-message :deep(th) {
  text-align: left; font-weight: 600; font-size: 12.5px; padding: 11px 16px;
  color: #64748b; border-bottom: 2px solid #e8ecf1; white-space: nowrap;
}
.assistant-message :deep(td) { padding: 10px 16px; border-bottom: 1px solid #f4f6f8; color: #475569; }
.assistant-message :deep(tr:last-child td) { border-bottom: none; }
.assistant-message :deep(tbody tr:nth-child(even)) { background: rgba(248, 250, 252, 0.5); }
.assistant-message :deep(tbody tr:hover) { background: #f8fafc; }
.assistant-message :deep(td code) { background: #f1f5f9; padding: 2px 6px; border-radius: 6px; font-size: 12px; }

.iconfont-svg {
  width: 1em; height: 1em;
  vertical-align: -0.15em;
  fill: currentColor;
  overflow: hidden;
  flex-shrink: 0;
}
</style>
