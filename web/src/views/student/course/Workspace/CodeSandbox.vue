<template>
  <div class="code-sandbox-root">
    <header class="sandbox-topbar">
      <div class="sandbox-brand">
        <span class="brand-mark"><SquareCode :size="18" /></span>
        <span class="brand-divider"></span>
        <button class="question-bank-btn" type="button">
          <ListChecks :size="17" />
          <span>题库</span>
        </button>
        <select v-model="problemId" class="problem-select" title="选择算法题">
          <option v-for="problem in availableProblems" :key="problem.id" :value="problem.id">
            {{ problem.title }}
          </option>
        </select>
      </div>

      <div class="topbar-actions">
        <button class="icon-action" type="button" title="生成一道前端 AI 算法题" @click="generateAiProblem">
          <Sparkles :size="18" />
        </button>
        <button class="run-action" type="button" title="运行测试用例" :disabled="isRunning" @click="runTests">
          <CirclePlay :size="16" />
          <span>{{ isRunning ? '运行中' : '运行' }}</span>
        </button>
        <button class="submit-action" type="button" title="提交本地答案" :disabled="isRunning" @click="submitLocally">
          <Send :size="16" />
          <span>提交</span>
        </button>
        <button class="icon-action" type="button" title="重置代码" @click="resetDraft">
          <RotateCcw :size="17" />
        </button>
        <button class="icon-action" type="button" title="保存草稿" @click="saveDraft">
          <Save :size="17" />
        </button>
      </div>
    </header>

    <div class="sandbox-workbench">
      <aside class="problem-panel">
        <nav class="problem-tabs" aria-label="题目详情">
          <button class="problem-tab active" type="button">
            <BookOpen :size="16" />
            <span>题目描述</span>
          </button>
          <button class="problem-tab" type="button">
            <Lightbulb :size="16" />
            <span>题解</span>
          </button>
          <button class="problem-tab" type="button">
            <History :size="16" />
            <span>提交记录</span>
          </button>
        </nav>

        <div class="problem-scroll">
          <section class="problem-title-block">
            <h3>{{ problemIndex }}. {{ selectedProblem.title }}</h3>
            <div class="problem-meta-row">
              <span class="difficulty-pill">{{ selectedProblem.difficulty }}</span>
              <span class="tag-pill"><Tags :size="14" /> 相关标签</span>
              <span class="tag-pill"><Timer :size="14" /> {{ selectedProblem.estimatedTime }}</span>
              <span class="tag-pill muted"><ShieldCheck :size="14" /> 前端本地判题</span>
            </div>
          </section>

          <section class="problem-copy">
            <p>{{ selectedProblem.objective }}</p>
            <p v-for="line in selectedProblem.description" :key="line">{{ line }}</p>
          </section>

          <section class="problem-section examples">
            <article v-for="(sample, index) in previewCases" :key="sample.id" class="example-block">
              <h4>示例 {{ index + 1 }}:</h4>
              <div class="example-code">
                <div>
                  <strong>输入:</strong>
                  <span>{{ sample.input.join(', ') }}</span>
                </div>
                <div>
                  <strong>输出:</strong>
                  <span>{{ sample.expected }}</span>
                </div>
              </div>
            </article>
          </section>

          <section class="problem-section">
            <h4>约束:</h4>
            <ul class="constraints-list">
              <li v-for="item in selectedProblem.constraints" :key="item">{{ item }}</li>
            </ul>
          </section>

          <section class="problem-section">
            <h4>提示:</h4>
            <div class="hint-box">{{ selectedProblem.testCases[0]?.hint }}</div>
          </section>
        </div>

        <footer class="problem-footer">
          <span class="online-dot"></span>
          <span>{{ selectedProblem.acceptanceRate }}% 通过率</span>
          <span>{{ selectedProblem.category }}</span>
        </footer>
      </aside>

      <main class="workspace-panel">
        <section class="editor-card">
          <div class="panel-titlebar">
            <div class="panel-title">
              <FileCode2 :size="18" />
              <span>代码</span>
            </div>
            <div class="editor-meta">
              <select v-model="language" class="language-select" title="选择语言">
                <option v-for="item in SANDBOX_LANGUAGES" :key="item.value" :value="item.value">
                  {{ item.label }}
                </option>
              </select>
              <span class="smart-mode">智能模式</span>
              <button class="icon-action compact" type="button" title="最大化编辑器">
                <Maximize2 :size="16" />
              </button>
            </div>
          </div>

          <div class="editor-frame">
            <div class="line-gutter" aria-hidden="true">
              <span v-for="line in lineNumbers" :key="line">{{ line }}</span>
            </div>
            <textarea
              v-model="code"
              class="code-input"
              spellcheck="false"
              autocomplete="off"
              autocorrect="off"
              autocapitalize="off"
            ></textarea>
          </div>

          <div class="editor-status">
            <span>{{ savedStateLabel }}</span>
            <span>{{ caretLabel }}</span>
          </div>
        </section>

        <section class="tests-card">
          <div class="tests-tabs" role="tablist" aria-label="测试区域">
            <button
              class="tests-tab"
              :class="{ active: resultTab === 'cases' }"
              type="button"
              role="tab"
              :aria-selected="resultTab === 'cases'"
              @click="resultTab = 'cases'"
            >
              <CheckCircle2 :size="16" />
              <span>测试用例</span>
            </button>
            <button
              class="tests-tab"
              :class="{ active: resultTab === 'result' }"
              type="button"
              role="tab"
              :aria-selected="resultTab === 'result'"
              @click="resultTab = 'result'"
            >
              <Terminal :size="16" />
              <span>测试结果</span>
            </button>
          </div>

          <div v-if="resultTab === 'cases'" class="testcase-grid">
            <button
              v-for="(item, index) in visibleCases"
              :key="item.id"
              class="testcase-pill"
              type="button"
              :class="[item.status || 'pending', { active: activeCaseIndex === index }]"
              @click="activeCaseIndex = index"
            >
              Case {{ index + 1 }}
            </button>
            <div class="case-detail" v-if="activeCase">
              <div class="case-detail-row">
                <span>输入</span>
                <code>{{ activeCase.input.join(' | ') }}</code>
              </div>
              <div class="case-detail-row">
                <span>期望</span>
                <code>{{ activeCase.expected }}</code>
              </div>
              <div class="case-detail-row">
                <span>实际</span>
                <code>{{ activeCase.actual || '请先执行代码' }}</code>
              </div>
              <p>{{ activeCase.message || activeCase.hint }}</p>
            </div>
          </div>

          <div v-else class="result-content">
            <div class="result-summary" :class="verdictClass">
              <div>
                <span class="result-label">测试结果</span>
                <strong>{{ verdictLabel }}</strong>
              </div>
              <div class="result-score">{{ passedCount }}/{{ selectedProblem.testCases.length }}</div>
            </div>
            <div class="result-progress">
              <div class="result-progress-fill" :style="{ width: passPercent + '%' }"></div>
            </div>
            <pre class="console-box">{{ consoleText }}</pre>
          </div>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  BookOpen,
  CheckCircle2,
  CirclePlay,
  FileCode2,
  History,
  Lightbulb,
  ListChecks,
  Maximize2,
  RotateCcw,
  Save,
  Send,
  ShieldCheck,
  Sparkles,
  SquareCode,
  Tags,
  Terminal,
  Timer,
} from '@lucide/vue'
import {
  SANDBOX_LANGUAGES,
  SANDBOX_PROBLEMS,
  buildSandboxAnswerPayload,
  createAiGeneratedProblem,
  createSandboxDraft,
  evaluateSandboxSubmission,
  getSandboxProblem,
} from './codeSandboxDemo.js'

const props = defineProps({
  course: { type: Object, default: null },
})

const problemId = ref('two-sum')
const generatedProblem = ref(null)
const language = ref('javascript')
const draft = createSandboxDraft(problemId.value, language.value)
const code = ref(draft.code)
const lastResult = ref(null)
const lastPayload = ref(null)
const resultTab = ref('cases')
const activeCaseIndex = ref(0)
const savedStateLabel = ref('已存储')
const isApplyingDraft = ref(false)
const isRunning = ref(false)

const availableProblems = computed(() => generatedProblem.value
  ? [generatedProblem.value, ...SANDBOX_PROBLEMS]
  : SANDBOX_PROBLEMS)
const selectedProblem = computed(() => {
  if (generatedProblem.value?.id === problemId.value) return generatedProblem.value
  return getSandboxProblem(problemId.value)
})
const selectedLanguage = computed(() => SANDBOX_LANGUAGES.find((item) => item.value === language.value) || SANDBOX_LANGUAGES[0])
const problemIndex = computed(() => {
  if (generatedProblem.value) return 'AI'
  return SANDBOX_PROBLEMS.findIndex((problem) => problem.id === selectedProblem.value.id) + 1
})
const previewCases = computed(() => selectedProblem.value.testCases.slice(0, 3))
const lineNumbers = computed(() => code.value.split('\n').map((_, index) => index + 1))
const visibleCases = computed(() => lastResult.value?.cases || selectedProblem.value.testCases.map((item) => ({ ...item })))
const activeCase = computed(() => visibleCases.value[activeCaseIndex.value] || visibleCases.value[0])
const passedCount = computed(() => lastResult.value?.passed || 0)
const passPercent = computed(() => Math.round((passedCount.value / selectedProblem.value.testCases.length) * 100))
const verdictClass = computed(() => lastResult.value?.verdict || 'idle')
const verdictLabel = computed(() => {
  if (!lastResult.value) return '请先执行代码'
  if (lastResult.value.verdict === 'accepted') return 'Accepted'
  if (lastResult.value.verdict === 'partial') return 'Partial'
  if (lastResult.value.verdict === 'unsupported') return 'Not Supported'
  return 'Wrong Answer'
})
const consoleText = computed(() => lastResult.value?.outputLog || '请先执行代码')
const storageKey = computed(() => `xueyi-code-sandbox:${selectedProblem.value.id}:${language.value}`)
const caretLabel = computed(() => `行 ${lineNumbers.value.length}，列 1`)

onMounted(() => {
  restoreDraft()
})

watch(problemId, () => {
  if (generatedProblem.value?.id !== problemId.value) {
    generatedProblem.value = null
  }
  restoreDraft()
  clearResult()
})

watch(language, () => {
  restoreDraft()
  clearResult()
})

watch(code, () => {
  if (!isApplyingDraft.value) {
    savedStateLabel.value = '未保存'
  }
})

async function runTests() {
  if (isRunning.value) return lastResult.value
  isRunning.value = true
  try {
    const result = await evaluateSandboxSubmission({
      problemId: selectedProblem.value.id,
      problem: generatedProblem.value,
      language: language.value,
      code: code.value,
    })
    lastResult.value = result
    lastPayload.value = buildSandboxAnswerPayload({
      problemId: selectedProblem.value.id,
      language: language.value,
      code: code.value,
      result,
    })
    resultTab.value = 'result'
    activeCaseIndex.value = result.cases.findIndex((item) => item.status === 'failed')
    if (activeCaseIndex.value < 0) activeCaseIndex.value = 0
    if (result.verdict === 'accepted') {
      ElMessage.success('本地测试用例已全部通过')
    } else if (result.verdict === 'unsupported') {
      ElMessage.warning('当前前端真实判题仅支持 JavaScript')
    } else {
      ElMessage.warning('测试用例未全部通过')
    }
    return result
  } finally {
    isRunning.value = false
  }
}

async function submitLocally() {
  const result = await runTests()
  if (result?.verdict === 'accepted') {
    ElMessage.success('已完成本地提交记录')
  }
}

function generateAiProblem() {
  const problem = createAiGeneratedProblem({
    seed: Date.now(),
    courseName: props.course?.courseName || '算法训练',
  })
  generatedProblem.value = problem
  problemId.value = problem.id
  language.value = 'javascript'
  setCode(createSandboxDraft(problem, language.value).code, '已生成')
  clearResult()
  ElMessage.success('已生成一道前端 AI 算法题')
}

function resetDraft() {
  setCode(createSandboxDraft(selectedProblem.value, language.value).code, '已重置')
  clearResult()
  ElMessage.info('已重置代码')
}

function saveDraft() {
  try {
    localStorage.setItem(storageKey.value, code.value)
    savedStateLabel.value = '已存储'
    ElMessage.success('草稿已保存在本机浏览器')
  } catch {
    ElMessage.warning('浏览器存储不可用')
  }
}

function restoreDraft() {
  try {
    const saved = localStorage.getItem(storageKey.value)
    setCode(saved || createSandboxDraft(selectedProblem.value, language.value).code, saved ? '已恢复草稿' : '已存储')
  } catch {
    setCode(createSandboxDraft(selectedProblem.value, language.value).code, '本地存储不可用')
  }
}

function clearResult() {
  lastResult.value = null
  lastPayload.value = null
  resultTab.value = 'cases'
  activeCaseIndex.value = 0
}

function setCode(nextCode, label) {
  isApplyingDraft.value = true
  code.value = nextCode
  savedStateLabel.value = label
  queueMicrotask(() => {
    isApplyingDraft.value = false
  })
}
</script>

<style scoped>
.code-sandbox-root {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  background: #f6f8fb;
  color: #0f172a;
  overflow: hidden;
}

.sandbox-topbar {
  min-height: 58px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  background: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.sandbox-brand,
.topbar-actions,
.question-bank-btn,
.run-action,
.submit-action,
.icon-action,
.problem-tab,
.tests-tab,
.editor-meta {
  display: inline-flex;
  align-items: center;
}

.sandbox-brand {
  gap: 12px;
  min-width: 0;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  color: #10b981;
  background: #ecfdf5;
  border: 1px solid #bbf7d0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.brand-divider {
  width: 1px;
  height: 24px;
  background: #e2e8f0;
}

.question-bank-btn {
  gap: 8px;
  height: 34px;
  border: none;
  background: transparent;
  color: #0f172a;
  font-size: 15px;
  font-weight: 760;
  cursor: pointer;
}

.problem-select {
  min-width: 190px;
  max-width: 260px;
  height: 34px;
  color: #334155;
  background: #f8fafc;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 0 10px;
  font-size: 13px;
  outline: none;
}

.topbar-actions {
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.icon-action,
.run-action,
.submit-action {
  height: 34px;
  border-radius: 8px;
  border: 1px solid #dbe3ee;
  background: #ffffff;
  color: #475569;
  justify-content: center;
  gap: 7px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 720;
  transition: background 0.15s ease, border-color 0.15s ease, transform 0.15s ease;
}

.icon-action {
  width: 38px;
  padding: 0;
}

.icon-action.compact {
  width: 32px;
  height: 30px;
}

.run-action,
.submit-action {
  padding: 0 14px;
}

.run-action {
  color: #047857;
  background: #ecfdf5;
  border-color: #a7f3d0;
}

.submit-action {
  color: #ffffff;
  background: #10b981;
  border-color: #10b981;
}

.icon-action:hover,
.run-action:hover,
.submit-action:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
  transform: translateY(-1px);
}

.submit-action:hover {
  color: #ffffff;
  background: #059669;
  border-color: #059669;
}

.icon-action:disabled,
.run-action:disabled,
.submit-action:disabled {
  cursor: not-allowed;
  opacity: 0.62;
  transform: none;
}

.sandbox-workbench {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(360px, 0.74fr) minmax(520px, 1fr);
  gap: 12px;
  padding: 12px 16px 16px;
}

.problem-panel,
.editor-card,
.tests-card {
  min-width: 0;
  min-height: 0;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.problem-panel {
  display: flex;
  flex-direction: column;
}

.problem-tabs,
.tests-tabs,
.panel-titlebar {
  min-height: 48px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  gap: 16px;
  background: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.problem-tab,
.tests-tab {
  height: 48px;
  gap: 7px;
  border: none;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: #64748b;
  font-size: 14px;
  font-weight: 720;
  cursor: pointer;
}

.problem-tab.active,
.tests-tab.active {
  color: #0f172a;
  border-bottom-color: #2563eb;
}

.problem-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 34px 28px 28px;
}

.problem-title-block h3 {
  margin: 0;
  font-size: 28px;
  line-height: 1.25;
  color: #0f172a;
  font-weight: 780;
}

.problem-meta-row {
  margin-top: 22px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.difficulty-pill,
.tag-pill {
  min-height: 31px;
  padding: 0 11px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #475569;
  background: #f1f5f9;
  font-size: 13px;
  font-weight: 720;
}

.difficulty-pill {
  color: #0f766e;
  background: #ccfbf1;
}

.tag-pill.muted {
  color: #b45309;
  background: #fffbeb;
}

.problem-copy {
  margin-top: 28px;
}

.problem-copy p,
.constraints-list li {
  color: #334155;
  font-size: 16px;
  line-height: 1.9;
  font-weight: 600;
}

.problem-copy p {
  margin: 0 0 18px;
}

.problem-section {
  margin-top: 36px;
}

.problem-section h4,
.example-block h4 {
  margin: 0 0 14px;
  color: #0f172a;
  font-size: 18px;
  font-weight: 780;
}

.example-block {
  margin-top: 28px;
}

.example-code {
  border-left: 3px solid #cbd5e1;
  padding-left: 18px;
  display: grid;
  gap: 8px;
  color: #475569;
  font-family: Consolas, 'SF Mono', 'Cascadia Code', monospace;
  font-size: 15px;
  line-height: 1.6;
}

.example-code div {
  min-width: 0;
  overflow-wrap: anywhere;
}

.example-code strong {
  color: #334155;
  margin-right: 8px;
}

.constraints-list {
  margin: 0;
  padding-left: 22px;
}

.hint-box {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #f8fafc;
  color: #475569;
  padding: 14px;
  line-height: 1.7;
  font-size: 14px;
}

.problem-footer {
  min-height: 48px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  color: #64748b;
  border-top: 1px solid #e2e8f0;
  background: #f8fafc;
  font-size: 13px;
  font-weight: 650;
  flex-shrink: 0;
}

.online-dot {
  width: 8px;
  height: 8px;
  border-radius: 99px;
  background: #22c55e;
}

.workspace-panel {
  min-width: 0;
  min-height: 0;
  display: grid;
  grid-template-rows: minmax(360px, 1fr) minmax(240px, 0.6fr);
  gap: 12px;
}

.editor-card,
.tests-card {
  display: flex;
  flex-direction: column;
}

.panel-titlebar {
  justify-content: space-between;
}

.panel-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #0f172a;
  font-size: 15px;
  font-weight: 780;
}

.panel-title svg {
  color: #10b981;
}

.editor-meta {
  gap: 12px;
}

.language-select {
  height: 30px;
  min-width: 110px;
  padding: 0 8px;
  color: #334155;
  background: #ffffff;
  border: 1px solid #dbe3ee;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
  font-weight: 650;
}

.smart-mode {
  color: #64748b;
  font-size: 14px;
  font-weight: 650;
}

.editor-frame {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr);
  background: #ffffff;
  overflow: hidden;
}

.line-gutter {
  padding: 18px 0;
  color: #94a3b8;
  background: #f1f5f9;
  border-right: 1px solid #e2e8f0;
  font-family: Consolas, 'SF Mono', monospace;
  font-size: 14px;
  line-height: 1.62;
  text-align: right;
  overflow: hidden;
}

.line-gutter span {
  display: block;
  height: 23px;
  padding-right: 16px;
}

.code-input {
  width: 100%;
  height: 100%;
  resize: none;
  border: none;
  outline: none;
  padding: 18px 22px;
  color: #1e293b;
  background: #ffffff;
  font-family: Consolas, 'SF Mono', 'Cascadia Code', monospace;
  font-size: 14px;
  line-height: 1.62;
  tab-size: 2;
  white-space: pre;
  overflow: auto;
}

.editor-status {
  min-height: 42px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #64748b;
  background: #f8fafc;
  border-top: 1px solid #e2e8f0;
  font-size: 13px;
  font-weight: 650;
}

.tests-tabs {
  gap: 24px;
}

.testcase-grid {
  flex: 1;
  min-height: 0;
  padding: 18px;
  display: grid;
  grid-template-columns: repeat(4, max-content);
  grid-auto-rows: max-content;
  gap: 12px;
  overflow-y: auto;
}

.testcase-pill {
  height: 34px;
  padding: 0 14px;
  border: 1px solid #dbe3ee;
  border-radius: 8px;
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
  font-weight: 720;
  cursor: pointer;
}

.testcase-pill.active {
  border-color: #2563eb;
  color: #2563eb;
  background: #eff6ff;
}

.testcase-pill.passed {
  border-color: #86efac;
  color: #15803d;
  background: #f0fdf4;
}

.testcase-pill.failed {
  border-color: #fecaca;
  color: #b91c1c;
  background: #fef2f2;
}

.case-detail {
  grid-column: 1 / -1;
  margin-top: 2px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #ffffff;
  padding: 14px;
  display: grid;
  gap: 10px;
}

.case-detail-row {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr);
  align-items: start;
  gap: 10px;
}

.case-detail-row span {
  color: #64748b;
  font-size: 13px;
  font-weight: 720;
}

.case-detail-row code {
  min-width: 0;
  overflow-wrap: anywhere;
  color: #1e293b;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 5px 8px;
  font-family: Consolas, 'SF Mono', monospace;
  font-size: 13px;
}

.case-detail p {
  margin: 2px 0 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.result-content {
  flex: 1;
  min-height: 0;
  padding: 18px;
  overflow-y: auto;
}

.result-summary {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  background: #ffffff;
}

.result-summary strong {
  display: block;
  margin-top: 4px;
  font-size: 24px;
  line-height: 1.1;
}

.result-summary.accepted {
  border-color: #86efac;
  color: #15803d;
  background: #f0fdf4;
}

.result-summary.partial {
  border-color: #fde68a;
  color: #b45309;
  background: #fffbeb;
}

.result-summary.wrong-answer,
.result-summary.unsupported {
  border-color: #fecaca;
  color: #b91c1c;
  background: #fef2f2;
}

.result-label {
  color: #64748b;
  font-size: 13px;
  font-weight: 720;
}

.result-score {
  font-size: 24px;
  font-weight: 820;
  font-variant-numeric: tabular-nums;
}

.result-progress {
  height: 8px;
  margin: 14px 0;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
}

.result-progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #16a34a, #22c55e);
  transition: width 0.22s ease;
}

.console-box {
  margin: 0;
  min-height: 92px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #f8fafc;
  color: #334155;
  padding: 14px;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: Consolas, 'SF Mono', monospace;
  font-size: 13px;
  line-height: 1.65;
}

@media (max-width: 1180px) {
  .sandbox-workbench {
    grid-template-columns: 1fr;
    overflow-y: auto;
  }

  .problem-panel {
    min-height: 520px;
  }

  .workspace-panel {
    min-height: 760px;
  }
}

@media (max-width: 720px) {
  .sandbox-topbar {
    align-items: stretch;
    flex-direction: column;
    padding: 10px;
  }

  .sandbox-brand,
  .topbar-actions {
    width: 100%;
  }

  .problem-select {
    flex: 1;
    min-width: 0;
    max-width: none;
  }

  .topbar-actions {
    justify-content: flex-start;
  }

  .sandbox-workbench {
    padding: 10px;
    gap: 10px;
  }

  .problem-scroll {
    padding: 24px 18px;
  }

  .problem-title-block h3 {
    font-size: 24px;
  }

  .problem-copy p,
  .constraints-list li {
    font-size: 15px;
  }

  .panel-titlebar,
  .tests-tabs,
  .problem-tabs {
    padding: 0 12px;
    gap: 10px;
    overflow-x: auto;
  }

  .editor-meta {
    gap: 6px;
  }

  .smart-mode {
    display: none;
  }

  .testcase-grid {
    grid-template-columns: repeat(2, max-content);
  }

  .editor-frame {
    grid-template-columns: 46px minmax(0, 1fr);
  }
}
</style>
