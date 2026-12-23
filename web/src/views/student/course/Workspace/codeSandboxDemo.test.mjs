import test from 'node:test'
import assert from 'node:assert/strict'
import {
  SANDBOX_LANGUAGES,
  SANDBOX_PROBLEMS,
  buildSandboxAnswerPayload,
  createAiGeneratedProblem,
  createSandboxDraft,
  evaluateSandboxSubmission,
  getSandboxProblem,
} from './codeSandboxDemo.js'

const SOLUTIONS = {
  'two-sum': `
function twoSum(nums, target) {
  const seen = new Map()
  for (let i = 0; i < nums.length; i += 1) {
    const need = target - nums[i]
    if (seen.has(need)) return [seen.get(need), i]
    seen.set(nums[i], i)
  }
  return []
}
`,
  'valid-parentheses': `
function isValidParentheses(s) {
  const stack = []
  const pairs = { ')': '(', ']': '[', '}': '{' }
  for (const ch of s) {
    if (ch === '(' || ch === '[' || ch === '{') stack.push(ch)
    else if (stack.pop() !== pairs[ch]) return false
  }
  return stack.length === 0
}
`,
  'merge-sorted-array': `
function mergeSortedArray(nums1, m, nums2, n) {
  let i = m - 1
  let j = n - 1
  let k = m + n - 1
  while (j >= 0) {
    if (i >= 0 && nums1[i] > nums2[j]) nums1[k--] = nums1[i--]
    else nums1[k--] = nums2[j--]
  }
  return nums1
}
`,
  'binary-search': `
function binarySearch(nums, target) {
  let left = 0
  let right = nums.length - 1
  while (left <= right) {
    const mid = Math.floor((left + right) / 2)
    if (nums[mid] === target) return mid
    if (nums[mid] < target) left = mid + 1
    else right = mid - 1
  }
  return -1
}
`,
  'reverse-linked-list': `
function reverseLinkedList(values) {
  const result = []
  for (let i = values.length - 1; i >= 0; i -= 1) result.push(values[i])
  return result
}
`,
  'climbing-stairs': `
function climbStairs(n) {
  let prev = 1
  let curr = 1
  for (let step = 2; step <= n; step += 1) {
    const next = prev + curr
    prev = curr
    curr = next
  }
  return curr
}
`,
  'max-subarray': `
function maxSubArray(nums) {
  let best = nums[0]
  let current = nums[0]
  for (let i = 1; i < nums.length; i += 1) {
    current = Math.max(nums[i], current + nums[i])
    best = Math.max(best, current)
  }
  return best
}
`,
  'merge-intervals': `
function mergeIntervals(intervals) {
  if (!intervals.length) return []
  intervals.sort((a, b) => a[0] - b[0])
  const merged = [intervals[0]]
  for (let i = 1; i < intervals.length; i += 1) {
    const last = merged[merged.length - 1]
    if (intervals[i][0] <= last[1]) last[1] = Math.max(last[1], intervals[i][1])
    else merged.push(intervals[i])
  }
  return merged
}
`,
  'queue-with-stacks': `
class MyQueue {
  constructor() {
    this.input = []
    this.output = []
  }
  push(x) {
    this.input.push(x)
  }
  shift() {
    if (!this.output.length) while (this.input.length) this.output.push(this.input.pop())
  }
  pop() {
    this.shift()
    return this.output.pop() ?? null
  }
  peek() {
    this.shift()
    return this.output[this.output.length - 1] ?? null
  }
  empty() {
    return this.input.length === 0 && this.output.length === 0
  }
}
`,
  'min-stack': `
class MinStack {
  constructor() {
    this.items = []
    this.mins = []
  }
  push(value) {
    this.items.push(value)
    this.mins.push(this.mins.length ? Math.min(value, this.mins[this.mins.length - 1]) : value)
  }
  pop() {
    if (!this.items.length) return
    this.mins.pop()
    this.items.pop()
  }
  top() {
    return this.items[this.items.length - 1] ?? null
  }
  getMin() {
    return this.mins[this.mins.length - 1] ?? null
  }
}
`,
}

test('ships 10 curated algorithm problems with JavaScript real-run templates', () => {
  assert.equal(SANDBOX_PROBLEMS.length, 10)
  assert.equal(new Set(SANDBOX_PROBLEMS.map((problem) => problem.id)).size, 10)
  assert.equal(SANDBOX_LANGUAGES.some((lang) => lang.value === 'javascript'), true)

  for (const problem of SANDBOX_PROBLEMS) {
    assert.ok(problem.title)
    assert.ok(problem.category)
    assert.ok(problem.functionName || problem.className)
    assert.ok(problem.starterCode.javascript.includes('TODO'))
    assert.ok(problem.testCases.length >= 4)
  }
})

test('creates a JavaScript draft for the selected curated problem', () => {
  const draft = createSandboxDraft('two-sum', 'javascript')

  assert.equal(draft.problemId, 'two-sum')
  assert.equal(draft.language, 'javascript')
  assert.match(draft.code, /function twoSum/)
})

test('runs real JavaScript test cases and rejects wrong output', async () => {
  const accepted = await evaluateSandboxSubmission({
    problemId: 'two-sum',
    language: 'javascript',
    code: SOLUTIONS['two-sum'],
  })

  assert.equal(accepted.verdict, 'accepted')
  assert.equal(accepted.passed, accepted.total)
  assert.equal(accepted.cases.every((item) => item.status === 'passed'), true)

  const wrong = await evaluateSandboxSubmission({
    problemId: 'two-sum',
    language: 'javascript',
    code: 'function twoSum() { return [0, 0] }',
  })

  assert.equal(wrong.verdict, 'wrong-answer')
  assert.equal(wrong.passed, 0)
  assert.match(wrong.cases[0].actual, /\[0,0\]/)
})

test('rejects constructor-chain sandbox escape attempts before running cases', async () => {
  const result = await evaluateSandboxSubmission({
    problemId: 'two-sum',
    language: 'javascript',
    code: 'function twoSum(nums, target) { const global = (() => {}).constructor("return this")(); return [0, 1] }',
  })

  assert.equal(result.verdict, 'wrong-answer')
  assert.equal(result.passed, 0)
  assert.match(result.cases[0].actual, /不允许/)
})

test('accepts reference implementations for all curated problems', async () => {
  for (const problem of SANDBOX_PROBLEMS) {
    const result = await evaluateSandboxSubmission({
      problemId: problem.id,
      language: 'javascript',
      code: SOLUTIONS[problem.id],
    })

    assert.equal(result.verdict, 'accepted', problem.id)
    assert.equal(result.passed, problem.testCases.length, problem.id)
    assert.equal(result.cases.every((item) => item.status === 'passed'), true, problem.id)
  }
})

test('creates a front-end-only AI generated algorithm problem without backend execution', async () => {
  const generated = createAiGeneratedProblem({ seed: 0, courseName: '算法训练' })

  assert.match(generated.id, /^ai-generated-/)
  assert.equal(generated.source, 'front-end-ai-placeholder')
  assert.equal(generated.backendExecution, false)
  assert.ok(generated.title.includes('AI'))
  assert.ok(generated.starterCode.javascript.includes(generated.functionName))

  const result = await evaluateSandboxSubmission({
    problem: generated,
    language: 'javascript',
    code: generated.referenceSolution.javascript,
  })

  assert.equal(result.verdict, 'accepted')
})

test('serializes a front-end-only answer payload for local display', async () => {
  const result = await evaluateSandboxSubmission({
    problemId: 'two-sum',
    language: 'javascript',
    code: 'function twoSum() { return [] }',
  })
  const payload = buildSandboxAnswerPayload({
    problemId: 'two-sum',
    language: 'javascript',
    code: 'function twoSum() { return [] }',
    result,
  })

  assert.equal(payload.questionType, 'CODE')
  assert.equal(payload.problemId, 'two-sum')
  assert.equal(payload.language, 'javascript')
  assert.equal(payload.backendExecution, false)
  assert.equal(payload.verdict, 'wrong-answer')
})
