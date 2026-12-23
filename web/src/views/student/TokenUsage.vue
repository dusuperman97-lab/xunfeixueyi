<template>
  <div class="token-page">
    <div class="page-head">
      <div>
        <h2 class="title">Token 消耗统计</h2>
        <p class="subtitle">查看你在各项 AI 功能中的真实 Token 消耗明细</p>
      </div>
      <el-button :loading="loading" circle @click="loadData">
        <el-icon><Refresh /></el-icon>
      </el-button>
    </div>

    <!-- 总览卡片 -->
    <div class="stat-cards">
      <div class="stat-card primary">
        <div class="stat-label">累计消耗 Token</div>
        <div class="stat-value">{{ formatNum(summary.totalTokens) }}</div>
        <div class="stat-foot">今日 {{ formatNum(summary.todayTokens) }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">输入 / 输出</div>
        <div class="stat-value small">{{ formatNum(summary.inputTokens) }} / {{ formatNum(summary.outputTokens) }}</div>
        <div class="stat-foot">Prompt / Completion</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">业务操作次数</div>
        <div class="stat-value">{{ summary.operationCount || 0 }}</div>
        <div class="stat-foot">模型调用 {{ summary.callCount || 0 }} 次</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">单次操作平均</div>
        <div class="stat-value">{{ formatNum(summary.avgTokensPerOperation) }}</div>
        <div class="stat-foot">Token / 次</div>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="chart-row">
      <div class="panel">
        <div class="panel-title">近 7 天消耗趋势</div>
        <div ref="dayChart" class="chart"></div>
      </div>
      <div class="panel">
        <div class="panel-title">各功能消耗占比</div>
        <div ref="bizChart" class="chart"></div>
      </div>
    </div>

    <!-- 单次操作明细（重点：一次对话/一节课消耗多少） -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">单次操作明细 <span class="hint">一次对话 / 一节课消耗多少</span></div>
        <el-select v-model="filterBiz" placeholder="全部功能" clearable size="small" style="width: 150px" @change="loadOperations">
          <el-option v-for="opt in bizOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </div>
      <el-table :data="operations" v-loading="loading" size="small" stripe>
        <el-table-column prop="label" label="功能类型" width="140">
          <template #default="{ row }">
            <el-tag size="small" effect="light">{{ row.bizTypeName || row.bizType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sessionId" label="会话ID" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.sessionId || '—' }}</template>
        </el-table-column>
        <el-table-column prop="modelName" label="模型" width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.modelName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="callCount" label="调用次数" width="100" align="center" />
        <el-table-column prop="inputTokens" label="输入" width="110" align="right">
          <template #default="{ row }">{{ formatNum(row.inputTokens) }}</template>
        </el-table-column>
        <el-table-column prop="outputTokens" label="输出" width="110" align="right">
          <template #default="{ row }">{{ formatNum(row.outputTokens) }}</template>
        </el-table-column>
        <el-table-column prop="totalTokens" label="合计 Token" width="130" align="right">
          <template #default="{ row }"><span class="total-cell">{{ formatNum(row.totalTokens) }}</span></template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && operations.length === 0" description="暂无 Token 消耗记录，使用 AI 功能后即可看到统计" />
    </div>

    <!-- 会话与模型汇总 -->
    <div class="chart-row">
      <div class="panel">
        <div class="panel-title">按会话汇总</div>
        <el-table :data="bySession.slice(0, 8)" size="small" stripe>
          <el-table-column prop="sessionId" label="会话ID" min-width="180" show-overflow-tooltip />
          <el-table-column prop="callCount" label="调用次数" width="100" align="center" />
          <el-table-column prop="totalTokens" label="Token" width="120" align="right">
            <template #default="{ row }">{{ formatNum(row.totalTokens) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="bySession.length === 0" description="暂无会话数据" :image-size="60" />
      </div>
      <div class="panel">
        <div class="panel-title">按模型汇总</div>
        <el-table :data="byModel" size="small" stripe>
          <el-table-column prop="modelName" label="模型" min-width="180" show-overflow-tooltip />
          <el-table-column prop="callCount" label="调用次数" width="100" align="center" />
          <el-table-column prop="totalTokens" label="Token" width="120" align="right">
            <template #default="{ row }">{{ formatNum(row.totalTokens) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="byModel.length === 0" description="暂无模型数据" :image-size="60" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getTokenDashboard, getTokenOperations } from '@/api/tokenUsage.js'

const loading = ref(false)
const summary = reactive({
  totalTokens: 0, inputTokens: 0, outputTokens: 0,
  callCount: 0, operationCount: 0, todayTokens: 0, avgTokensPerOperation: 0
})
const byDay = ref([])
const byBizType = ref([])
const bySession = ref([])
const byModel = ref([])
const operations = ref([])
const filterBiz = ref('')

const bizOptions = [
  { value: 'CHAT', label: '大模型对话' },
  { value: 'IMMERSIVE_COURSE', label: '沉浸式课程' },
  { value: 'PPT', label: 'PPT生成' },
  { value: 'MINDMAP', label: '思维导图' },
  { value: 'RESOURCE', label: '资源推荐' },
  { value: 'VIRTUAL_TEACHER', label: '数字人教师' }
]

const dayChart = ref(null)
const bizChart = ref(null)
let dayChartInst = null
let bizChartInst = null

function formatNum(n) {
  const num = Number(n || 0)
  return num.toLocaleString('zh-CN')
}

function formatTime(t) {
  if (!t) return '—'
  const d = new Date(t)
  if (isNaN(d.getTime())) return t
  const pad = x => String(x).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function loadData() {
  loading.value = true
  try {
    const res = await getTokenDashboard()
    if (res && res.code === 200 && res.data) {
      const d = res.data
      Object.assign(summary, d.summary || {})
      byDay.value = d.byDay || []
      byBizType.value = d.byBizType || []
      bySession.value = d.bySession || []
      byModel.value = d.byModel || []
      operations.value = d.operations || []
      renderCharts()
    }
  } finally {
    loading.value = false
  }
}

async function loadOperations() {
  try {
    const res = await getTokenOperations(filterBiz.value || undefined, 50)
    if (res && res.code === 200) {
      operations.value = res.data || []
    }
  } catch (e) { /* 忽略 */ }
}

function renderCharts() {
  renderDayChart()
  renderBizChart()
}

function renderDayChart() {
  if (!dayChart.value) return
  if (!dayChartInst) dayChartInst = echarts.init(dayChart.value)
  const dates = byDay.value.map(x => x.statDate)
  const totals = byDay.value.map(x => Number(x.totalTokens || 0))
  dayChartInst.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', axisLabel: { fontSize: 11 } },
    series: [{
      name: 'Token', type: 'line', smooth: true, data: totals,
      areaStyle: { opacity: 0.15 }, itemStyle: { color: '#409eff' },
      lineStyle: { color: '#409eff' }
    }]
  }, true)
}

function renderBizChart() {
  if (!bizChart.value) return
  if (!bizChartInst) bizChartInst = echarts.init(bizChart.value)
  const pieData = byBizType.value.map(x => ({
    name: x.bizTypeName || x.bizType, value: Number(x.totalTokens || 0)
  }))
  bizChartInst.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll', textStyle: { fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
      data: pieData,
      label: { formatter: '{d}%', fontSize: 11 }
    }]
  }, true)
}

function handleResize() {
  dayChartInst?.resize?.()
  bizChartInst?.resize?.()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  dayChartInst?.dispose?.()
  bizChartInst?.dispose?.()
})
</script>

<style scoped>
.token-page { padding: 24px; max-width: 1500px; margin: 0 auto; }
.page-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title { margin: 0 0 4px; font-size: 22px; font-weight: 600; }
.subtitle { margin: 0; color: #909399; font-size: 13px; }
.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #fff; border: 1px solid #ebeef5; border-radius: 10px; padding: 18px 20px; }
.stat-card.primary { background: linear-gradient(135deg, #409eff, #337ecc); border-color: transparent; color: #fff; }
.stat-label { font-size: 13px; color: #909399; }
.stat-card.primary .stat-label, .stat-card.primary .stat-foot { color: rgba(255,255,255,0.85); }
.stat-value { font-size: 28px; font-weight: 700; margin: 8px 0 4px; }
.stat-value.small { font-size: 20px; }
.stat-foot { font-size: 12px; color: #a8abb2; }
.chart-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 20px; }
.panel { background: #fff; border: 1px solid #ebeef5; border-radius: 10px; padding: 16px 18px; margin-bottom: 20px; }
.chart-row .panel { margin-bottom: 0; }
.panel-title { font-size: 15px; font-weight: 600; margin-bottom: 14px; }
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.panel-head .panel-title { margin-bottom: 0; }
.hint { font-size: 12px; font-weight: 400; color: #909399; margin-left: 8px; }
.chart { height: 280px; }
.total-cell { font-weight: 700; color: #409eff; }
@media (max-width: 1100px) {
  .stat-cards { grid-template-columns: repeat(2, 1fr); }
  .chart-row { grid-template-columns: 1fr; }
}
</style>
