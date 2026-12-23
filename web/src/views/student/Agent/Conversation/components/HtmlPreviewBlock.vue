<template>
  <div class="html-code-block group">
    <!-- 代码块头部 -->
    <div class="html-code-header">
      <div class="html-code-title">
        <span class="html-code-dot"></span>
        <span class="html-code-filename">index.html</span>
      </div>
      <div class="html-code-actions">
        <button
            type="button"
            class="hpb-btn hpb-btn--preview"
            title="全屏预览 HTML 效果"
            @click="openPreview"
        >
          <PlayIcon :size="13" />
          <span>预览</span>
        </button>
        <span class="html-code-lang">HTML</span>
        <CodeBlockCopyButton @copy="copyCode" @error="(e) => $emit('error', e)" />
      </div>
    </div>

    <!-- 代码区（保留原代码展示） -->
    <div class="html-code-body">
      <pre class="html-code-pre"><code class="language-html">{{ code }}</code></pre>
    </div>
  </div>

  <!-- 全屏预览层 -->
  <Teleport to="body">
    <div
        v-if="showPreview"
        ref="overlayRef"
        class="hpb-overlay"
        :class="`hpb-overlay--${theme}`"
        role="dialog"
        aria-modal="true"
        aria-label="HTML 全屏预览"
    >
      <div class="hpb-overlay-header">
        <div class="hpb-overlay-title">
          <span class="hpb-overlay-dot"></span>
          <span>HTML 实时预览</span>
          <span class="hpb-overlay-filename">index.html</span>
        </div>
        <div class="hpb-overlay-tools">
          <button
              type="button"
              class="hpb-tool-btn"
              :class="{ 'is-active': viewMode === 'preview' }"
              title="预览效果"
              @click="viewMode = 'preview'"
          >
            <EyeIcon :size="15" />
            <span>预览</span>
          </button>
          <button
              type="button"
              class="hpb-tool-btn"
              :class="{ 'is-active': viewMode === 'source' }"
              title="查看源码"
              @click="viewMode = 'source'"
          >
            <Code2Icon :size="15" />
            <span>源码</span>
          </button>
          <span class="hpb-tool-divider"></span>
          <button type="button" class="hpb-tool-btn hpb-tool-btn--icon" title="刷新预览" @click="reloadPreview">
            <RefreshCwIcon :size="15" />
          </button>
          <button type="button" class="hpb-tool-btn hpb-tool-btn--icon" title="浏览器全屏切换" @click="toggleNativeFullscreen">
            <Minimize2Icon v-if="isNativeFullscreen" :size="15" />
            <Maximize2Icon v-else :size="15" />
          </button>
          <button type="button" class="hpb-tool-btn hpb-tool-btn--icon hpb-tool-btn--close" title="关闭（Esc）" @click="closePreview">
            <XIcon :size="16" />
          </button>
        </div>
      </div>

      <div class="hpb-overlay-content">
        <iframe
            v-show="viewMode === 'preview'"
            :key="iframeKey"
            :srcdoc="code"
            sandbox="allow-scripts"
            referrerpolicy="no-referrer"
            class="hpb-frame"
            title="HTML 预览内容"
        />
        <pre v-show="viewMode === 'source'" class="hpb-source"><code class="language-html">{{ code }}</code></pre>
      </div>

      <div class="hpb-overlay-footer">
        <span>隔离沙箱运行，脚本无法访问当前页面数据</span>
        <span>Esc 关闭</span>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { Code2Icon, EyeIcon, Maximize2Icon, Minimize2Icon, PlayIcon, RefreshCwIcon, XIcon } from '@lucide/vue';
import CodeBlockCopyButton from './CodeBlockCopyButton.vue';

const props = defineProps({
  code: { type: String, required: true },
  theme: { type: String, default: 'light' },
});

const emit = defineEmits(['copy', 'error']);

const overlayRef = ref(null);
const showPreview = ref(false);
const viewMode = ref('preview');
const iframeKey = ref(0);
const isNativeFullscreen = ref(false);

let previousOverflow = '';

function openPreview() {
  viewMode.value = 'preview';
  iframeKey.value += 1;
  showPreview.value = true;
  previousOverflow = document.body.style.overflow;
  document.body.style.overflow = 'hidden';
  nextTick(() => overlayRef.value?.focus?.());
}

function closePreview() {
  if (document.fullscreenElement === overlayRef.value) {
    document.exitFullscreen?.().catch(() => {});
  }
  showPreview.value = false;
  document.body.style.overflow = previousOverflow;
}

function reloadPreview() {
  iframeKey.value += 1;
}

function onKeydown(event) {
  if (event.key === 'Escape' && showPreview.value) {
    closePreview();
  }
}

function onFullscreenChange() {
  isNativeFullscreen.value = document.fullscreenElement === overlayRef.value;
}

async function toggleNativeFullscreen() {
  const target = overlayRef.value;
  if (!target) return;
  try {
    if (document.fullscreenElement === target) {
      await document.exitFullscreen();
    } else if (target.requestFullscreen) {
      await target.requestFullscreen();
    }
  } catch {
    // 浏览器拒绝全屏时忽略，fixed 覆盖层仍可用
  }
}

async function copyCode() {
  const text = props.code || '';
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
    } else {
      const textarea = document.createElement('textarea');
      textarea.value = text;
      textarea.style.position = 'fixed';
      textarea.style.opacity = '0';
      document.body.appendChild(textarea);
      textarea.select();
      document.execCommand('copy');
      document.body.removeChild(textarea);
    }
    emit('copy');
  } catch (error) {
    emit('error', error);
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKeydown);
  document.addEventListener('fullscreenchange', onFullscreenChange);
});

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown);
  document.removeEventListener('fullscreenchange', onFullscreenChange);
  if (showPreview.value) document.body.style.overflow = previousOverflow;
});
</script>

<style scoped>
/* ========== 内联代码块（与原 CodeBlock 视觉一致） ========== */
.html-code-block {
  margin: 16px 0;
  border: 1px solid #e5e9f0;
  border-radius: 12px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.025), 0 2px 6px rgba(0, 0, 0, 0.03);
}

.html-code-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 14px;
  background: #fafbfc;
  border-bottom: 1px solid #eff1f5;
  user-select: none;
}

.html-code-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.html-code-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  flex-shrink: 0;
  background: #e34c26;
  box-shadow: 0 0 6px rgba(227, 76, 38, 0.25);
}

.html-code-filename {
  font-size: 12px;
  font-weight: 520;
  color: #3b4557;
  font-family: 'SF Mono', 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.html-code-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  margin-left: 12px;
}

.html-code-lang {
  font-size: 10px;
  font-weight: 550;
  color: #6b758a;
  background: #f0f2f5;
  padding: 3px 8px;
  border-radius: 5px;
  letter-spacing: 0.03em;
}

.hpb-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 26px;
  padding: 0 10px;
  border: 1px solid #dbe3ed;
  border-radius: 6px;
  background: #ffffff;
  color: #334155;
  font-size: 11.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s ease;
}

.hpb-btn--preview {
  border-color: #bfdbfe;
  background: #eff6ff;
  color: #0f62fe;
}

.hpb-btn--preview:hover {
  border-color: #93c5fd;
  background: #dbeafe;
}

.hpb-btn--preview:active {
  transform: scale(0.96);
}

.html-code-body {
  overflow-x: auto;
  background: #fcfcfd;
}

.html-code-pre {
  margin: 0;
  padding: 16px 18px;
  overflow-x: auto;
  tab-size: 4;
}

.html-code-pre code {
  font-family: 'SF Mono', 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
  font-size: 13px;
  line-height: 1.7;
  color: #1e293b;
  white-space: pre;
}

/* ========== 全屏预览层 ========== */
.hpb-overlay {
  position: fixed;
  inset: 0;
  z-index: 9999;
  display: flex;
  flex-direction: column;
  background: #ffffff;
}

.hpb-overlay--dark {
  background: #2b2b2b;
}

.hpb-overlay-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-shrink: 0;
  padding: 10px 16px;
  background: #fafbfc;
  border-bottom: 1px solid #e5e9f0;
}

.hpb-overlay--dark .hpb-overlay-header {
  background: #34363a;
  border-bottom-color: #4e5057;
}

.hpb-overlay-title {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
  font-size: 13px;
  font-weight: 600;
  color: #3b4557;
}

.hpb-overlay--dark .hpb-overlay-title {
  color: #ced1db;
}

.hpb-overlay-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 6px rgba(16, 185, 129, 0.3);
  flex-shrink: 0;
}

.hpb-overlay-filename {
  font-family: 'SF Mono', 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
  font-size: 12px;
  color: #94a3b8;
  font-weight: 500;
}

.hpb-overlay-tools {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px;
  border: 1px solid #e3e8ef;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.94);
}

.hpb-overlay--dark .hpb-overlay-tools {
  border-color: #4e5057;
  background: rgba(43, 43, 43, 0.94);
}

.hpb-tool-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 30px;
  min-width: 30px;
  padding: 0 9px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
}

.hpb-overlay--dark .hpb-tool-btn {
  color: #d4d7dd;
}

.hpb-tool-btn:hover,
.hpb-tool-btn.is-active {
  background: #eef6ff;
  color: #0f62fe;
}

.hpb-overlay--dark .hpb-tool-btn:hover,
.hpb-overlay--dark .hpb-tool-btn.is-active {
  background: #3f4654;
  color: #8ec5ff;
}

.hpb-tool-btn--icon {
  padding: 0;
}

.hpb-tool-btn--close:hover {
  background: #fef2f2;
  color: #dc2626;
}

.hpb-tool-divider {
  width: 1px;
  height: 18px;
  margin: 0 2px;
  background: #e2e8f0;
}

.hpb-overlay--dark .hpb-tool-divider {
  background: #4e5057;
}

.hpb-overlay-content {
  flex: 1;
  min-height: 0;
  position: relative;
  overflow: hidden;
}

.hpb-frame {
  width: 100%;
  height: 100%;
  border: 0;
  background: #ffffff;
}

.hpb-source {
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 24px 28px;
  overflow: auto;
  background: #1e293b;
  color: #f8fafc;
}

.hpb-source code {
  font-family: 'SF Mono', 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre;
}

.hpb-overlay-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding: 7px 16px;
  background: #fafbfc;
  border-top: 1px solid #e5e9f0;
  color: #94a3b8;
  font-size: 11px;
}

.hpb-overlay--dark .hpb-overlay-footer {
  background: #34363a;
  border-top-color: #4e5057;
  color: #9ca3af;
}

.hpb-overlay:fullscreen {
  background: #ffffff;
}

.hpb-overlay--dark:fullscreen {
  background: #2b2b2b;
}

@media (max-width: 640px) {
  .html-code-block {
    margin: 12px 0;
    border-radius: 10px;
  }

  .html-code-header {
    padding: 7px 11px;
  }

  .html-code-pre {
    padding: 12px 14px;
  }

  .hpb-overlay-header {
    align-items: flex-start;
    flex-direction: column;
    padding: 8px 12px;
  }

  .hpb-overlay-tools {
    width: 100%;
    overflow-x: auto;
  }
}
</style>
